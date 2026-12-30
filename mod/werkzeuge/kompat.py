"""
Erzeugt die Anbindungen an andere Mods im Pack (docs/fremde/11-kompatibilitaet.md): Getraenke und Tees (Bilder, Modelle, Rezepte),
Waffendaten fuer Better Combat, Koeder fuer Tide, Verzauberungswerte fuer Apothic Enchanting, Licht fuer LambDynamicLights, die Listen
der Wesen und die Wirkungen des Besatzes fuer TrimsEffects (Pack-Config Test2/config/trimseffects-config2.json).
Die Listen entstehen aus data/fremde/fremde/{wesen,selten}: Neue Wesen landen von selbst richtig, sobald der Generator laeuft.
Aufruf aus mod/: python werkzeuge/gen.py kompat
"""
import glob
import json
import os
import re

from PIL import Image, ImageDraw, ImageFont

from ausruestung import ASSETS, BILDER, DATEN, MOD, bild, f, js, male, zutat

# ------------------------------------------------------------------ Getraenke (Let's Do Brauerei)
# Die Werte zu Wirkung und Dauer stehen in kompat/Getraenk.java, hier Rezept und Aussehen.
# Bilder aus Rastern: f/F Schaum, l/L Fluessigkeit oder Etikett, k Zeichen darauf; Holz, Eisen, Glas und Korken sind fest.
HEFE = "farm_and_charm:yeast"
FEST = dict(o="#2e1c10", w="#7a5233", W="#8f6440", r="#44474c", R="#6a6e74", c="#8a6238", C="#a87c4c", g="#8fa8a0", G="#d4e4dc")
GETRAENKE = {
    # name: (Kessel, Zutaten, Farben, Form)
    "beer_fremdhonigmet": ("WOOD", ["fremdhonig", "brewery:dried_oat"], dict(f="#fff0c0", F="#e8cc84", l="#e0a030", L="#f4c458", k="#7a4a10")),
    "beer_glimmbraeu": ("WOOD", ["glimmsporen", "brewery:dried_barley"], dict(f="#d0fff0", F="#8ee0cc", l="#2a8a80", L="#4cc0ac", k="#c8fff0")),
    "beer_wolkenweizen": ("WOOD", ["wolkenflaum", "brewery:dried_wheat"], dict(f="#ffffff", F="#d4e0ec", l="#8fb4d8", L="#b8d4ec", k="#ffffff")),
    "beer_bernsteinbraeu": ("WOOD", ["bernsteinsplitter", "brewery:hops"], dict(f="#ffe8b8", F="#dcb070", l="#b0580c", L="#d88420", k="#ffd070")),
    "whiskey_glutbrand": ("COPPER", ["glutschleim", "brewery:dried_barley"], dict(l="#c83c10", L="#f07828", k="#ffd060")),
    "whiskey_frostkorn": ("COPPER", ["frostessenz", "brewery:dried_wheat"], dict(l="#7cb8dc", L="#b8e0f4", k="#ffffff")),
    "whiskey_theriakbitter": ("COPPER", ["tatzelwurmschuppe", "brewery:hops"], dict(l="#4c6428", L="#74903c", k="#d8d890")),
    "whiskey_mondschein": ("NETHERITE", ["mondsplitter", "brewery:dried_corn"], dict(l="#a8b4dc", L="#d8e0f8", k="#ffffff")),
    "whiskey_sternhagel": ("NETHERITE", ["sternstaub", "brewery:dried_oat"], dict(l="#222c6a", L="#4450a0", k="#ffe88c")),
    "whiskey_gelber_absinth": ("NETHERITE", ["gelbes_tuch", "minecraft:fern"], dict(l="#b8981c", L="#e0c83c", k="#4a3808")),
}
KRUG = ["................", "...ffff.fff.....", "..fFffffffFf....", "..fffFffffff....", "..oFfffffFfo....", "..oWfwFwwfwooo..", "..oRRrrrrrrowwo.",
        "..oWllllllwo.wo.", "..oWllkkllwo.wo.", "..oWllkkllwo.wo.", "..oWllllllwowwo.", "..oRRrrrrrrooo..", "..oWwwwwwwwo....", "..oWwwwwwwwo....",
        "...oooooooo.....", "................"]
FLASCHE = {
    "COPPER": ["................", "......oooo......", "......oCco......", "......occo......", ".....ogGggo.....", "......oggo......", ".....oGLlgo.....",
               "....oGLllllo....", "...oGLLllllgo...", "...oGLlkklllo...", "...oGllkkllgo...", "...oGLlkklllo...", "...oGLllllllo...", "...oglllllllo...",
               "....oooooooo....", "................"],
    "NETHERITE": [".......oo.......", "......oCco......", "......occo......", ".......gg.......", "......oGgo......", "......oGgo......", ".....oGLlgo.....",
                  "....oGLllllo....", "...oGLLllllgo...", "..oGLllkkllllo..", "..oGLlkkkkllgo..", "..oGLlkkkklllo..", "..ogLllkkllllo..", "...oglllllllo...",
                  "....oooooooo....", "................"],
}


def brett(farbe_a, farbe_b, w, h, streifen=3):
    """Senkrechte Bretter in zwei Tonen."""
    img = Image.new("RGBA", (w, h), f(farbe_a))
    for x in range(0, w, streifen):
        for y in range(h):
            img.putpixel((x, y), f(farbe_b))
    return img


def krug_textur(p):
    """Vorderseite und Schaum des Krugs (Aufteilung von brewery:block/beer_barley, Textur "1"): Schaum 0..6 x 0..6, Vorderseite 6..12 x 0..8."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    schaum = ["oooooo", "offffo", "ofFffo", "offfFo", "offffo", "owfwwo"]
    for y, z in enumerate(schaum):
        for x, c in enumerate(z):
            img.putpixel((x, y), f(p[c] if c in p else FEST["w"] if c in "wo" else p["f"]))
    vorn = ["RffrfR", "wwfwww", "wlLllw", "wlkklw", "wlkklw", "wllllw", "rRRrrr", "wWwWwW"]
    for y, z in enumerate(vorn):
        for x, c in enumerate(z):
            img.putpixel((6 + x, y), f(p.get(c) or FEST[c]))
    return img


def flasche_textur(p):
    """Bauch und Hals der Flasche (Aufteilung von brewery:block/whiskey_ak, Textur "1")."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    seite = ["gGgg", "GLll", "GLll", "gLll", "gLll", "gLll", "gLll", "gLll", "glll", "gggg"]
    vorn = ["gGgg", "GLlg", "LLLl", "Lkkl", "Lkkl", "Lkkl", "LLLl", "gLlg", "gllg", "gggg"]
    for x0, raster in ((8, seite), (12, vorn)):
        for y, z in enumerate(raster):
            for x, c in enumerate(z):
                img.putpixel((x0 + x, 6 + y), f(p.get(c) or FEST[c]))
        for y in range(4):
            for x in range(4):
                img.putpixel((x0 + x, 2 + y), f(FEST["g"] if x in (0, 3) or y in (0, 3) else p["l"]))
    for x in range(3):
        for y in range(6):
            img.putpixel((x, y), f(FEST["C" if x == 1 else "c"] if y < 4 else FEST["G" if x == 1 else "g"]))
    return img


def bedingt(modid, inhalt):
    """Rezept, das nur geladen wird, wenn die Mod da ist."""
    return {"neoforge:conditions": [{"type": "neoforge:mod_loaded", "modid": modid}], **inhalt}


def getraenke():
    bilder = []
    for name, (kessel, zutaten, farben) in GETRAENKE.items():
        p = {**FEST, **farben}
        krug = kessel == "WOOD"
        symbol = male(p, KRUG if krug else FLASCHE[kessel])
        block = krug_textur(farben) if krug else flasche_textur(farben)
        bild(symbol, "item", name)
        bild(block, "block", name)
        js(os.path.join(ASSETS, "models", "item", name + ".json"), {"parent": "minecraft:item/generated", "textures": {"layer0": "fremde:item/" + name}})
        eigene = {"1": "fremde:block/" + name}
        js(os.path.join(ASSETS, "models", "block", name + ".json"), {
            "parent": "brewery:block/beer_barley" if krug else "brewery:block/whiskey_ak",
            "textures": eigene if krug else {**eigene, "particle": "fremde:block/" + name}})
        js(os.path.join(ASSETS, "blockstates", name + ".json"), {"variants": {
            "fake_model=false": {"model": "fremde:block/" + name}, "fake_model=true": {"model": "brewery:block/transparent"}}})
        js(os.path.join(DATEN, "fremde", "recipe", "brauen", name + ".json"), bedingt("brewery", {
            "type": "brewery:brewing", "ingredients": [zutat(z) for z in zutaten + [HEFE]], "material": kessel, "result": {"id": "fremde:" + name}}))
        bilder += [(name, symbol), (name + " Block", block)]
    moeglich = lambda krug: [{"id": "fremde:" + n, "required": False} for n, g in GETRAENKE.items() if (g[0] == "WOOD") == krug]
    tag("brewery", "item", "beer", moeglich(True))
    tag("brewery", "item", "small_bottle", moeglich(False))
    tag("vinery", "item", "small_bottle", moeglich(False))
    return bilder


# ------------------------------------------------------------------ Tees (Let's Do Herbal Brews)
TEES = {
    # name: (Zutat, Menge, Wirkung, Dauer, Farben, weitere Wirkung)
    "hainbluetentee": ("hainbluete", 4, "minecraft:regeneration", 600, dict(l="#d88ab0", L="#f0b8d0", k="#e890b8", d="#b8b0a4"), None),
    "morcheltee": ("morchelsporen", 2, "fremde:genuegsamkeit", 6000, dict(l="#8a6238", L="#b08a58", k="#6a8a3a", d="#b8b0a4"), None),
    "ruebezahls_kraeutertee": ("ruebezahls_laub", 4, "fremde:kaelteschutz", 9600, dict(l="#6a8428", L="#a0b048", k="#d0a030", d="#b8b0a4"), "fremde:hitzeschutz"),
}
TASSE = ["................", ".....s...s......", "......s...s.....", ".....s...s......", "................", "...oooooooo.....", "..oLlllLllLooo..",
         "..owllllllwowo..", "..oWwwwwwwwo.o..", "..oWwkkwwwwowo..", "..oWwkkwwwwoo...", "...owwwwwwo.....", "....oooooo......", "..oWddddddddo...",
         "...ooooooooo....", "................"]
STEINGUT = dict(o="#4a4038", w="#d4ccbc", W="#ece6d8", s="#e8eef0")


def tee_textur(p):
    """Tasse: Wand 0..10 x 0..5, Tee 0..4 x 6..10, Unterteller und Boden 8..16 x 8..16."""
    q = {**STEINGUT, **p}
    raster = ["oooooooooo......", "WwwwwwWwww......", "WwkkwwWwww......", "WwkkwwWwww......", "dddddddddd......", "................", "lllll...........",
              "lLLll...........", "lLlll...........", "lllll...WwwwwwwW", "lllll...wwddddww", "........wdWWWWdw", "........wdWwwWdw", "........wdWwwWdw",
              "........wdWWWWdw", "........wwddddww"]
    return male(q, raster)


def tees():
    bilder = []
    seiten = ("north", "east", "south", "west")
    flaeche = lambda uv: {"uv": uv, "texture": "#0"}
    for name, (stoff, menge, wirkung, dauer, farben, zweite) in TEES.items():
        symbol, block = male({**STEINGUT, **farben}, TASSE), tee_textur(farben)
        bild(symbol, "item", name)
        bild(block, "block", name)
        js(os.path.join(ASSETS, "models", "item", name + ".json"), {"parent": "minecraft:item/generated", "textures": {"layer0": "fremde:item/" + name}})
        js(os.path.join(ASSETS, "models", "block", name + ".json"), {
            "parent": "minecraft:block/block", "render_type": "minecraft:cutout", "textures": {"0": "fremde:block/" + name, "particle": "fremde:block/" + name},
            "elements": [
                {"from": [4, 0, 4], "to": [12, 1, 12], "faces": {**{s: flaeche([8, 8, 16, 9]) for s in seiten}, "up": flaeche([8, 8, 16, 16]), "down": flaeche([8, 8, 16, 16])}},
                {"from": [5.5, 1, 5.5], "to": [10.5, 6, 10.5], "faces": {**{s: flaeche([0, 0, 5, 5]) for s in seiten}, "up": flaeche([0, 6, 5, 11])}},
                {"from": [10.5, 2, 7.5], "to": [12.5, 5, 8.5], "faces": {s: flaeche([6, 1, 8, 4]) for s in (*seiten, "up", "down")}}]})
        js(os.path.join(ASSETS, "blockstates", name + ".json"), {"variants": {
            "facing=" + r: ({"model": "fremde:block/" + name, "y": y} if y else {"model": "fremde:block/" + name})
            for r, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
        ergebnis = {"id": "fremde:" + name, "count": menge}
        if zweite:
            # Die zweite Wirkung bringt das Ergebnis selbst mit, der Kessel fuegt die erste hinzu
            ergebnis["components"] = {"minecraft:potion_contents": {"custom_effects": [{"id": zweite, "duration": dauer}]}}
        js(os.path.join(DATEN, "fremde", "recipe", "tee", name + ".json"), bedingt("herbalbrews", {
            "type": "herbalbrews:kettle_brewing", "experience": 0.8, "crafting_duration": 30, "fluid_amount": 15, "heat_amount": 40,
            "ingredients": [zutat(stoff), zutat("minecraft:glass_bottle")], "result": ergebnis, "effect": wirkung, "effect_duration": dauer}))
        bilder += [(name, symbol), (name + " Block", block)]
    return bilder


# ------------------------------------------------------------------ Waffen (Better Combat)
def schlag(form, schaden, winkel, bewegung, klang, ausholen=0.5):
    return {"hitbox": form, "damage_multiplier": schaden, "angle": winkel, "upswing": ausholen, "animation": "bettercombat:" + bewegung,
            "swing_sound": {"id": "bettercombat:" + klang}}


WAFFEN = {
    "geweihklinge": {"parent": "bettercombat:sword"},
    "frostklinge": {"parent": "bettercombat:sword"},
    "geweihaxt": {"parent": "bettercombat:axe"},
    "riesenhammer": {"parent": "bettercombat:hammer"},
    "wurmzahnspeer": {"parent": "bettercombat:spear"},
    "stacheldolch": {"parent": "bettercombat:dagger"},
    "riesenkeule": {"attributes": {"range_bonus": 0.25, "two_handed": True, "pose": "bettercombat:pose_two_handed_heavy", "category": "mace", "attacks": [
        schlag("HORIZONTAL_PLANE", 0.8, 150, "two_handed_slash_horizontal_right", "mace_slash"),
        schlag("HORIZONTAL_PLANE", 0.8, 150, "two_handed_slash_horizontal_left", "mace_slash"),
        schlag("FORWARD_BOX", 1.4, 0, "two_handed_slam_heavy", "hammer_slam", 0.6)]}},
    # Die Kette selbst gibt schon einen Block Reichweite. Der gerade Hieb trifft die ganze Linie, wie ohne Better Combat der zweite Treffer.
    "gliederkette": {"attributes": {"range_bonus": 0.5, "two_handed": False, "category": "whip", "attacks": [
        schlag("FORWARD_BOX", 1.0, 0, "one_handed_stab", "scythe_slash"),
        schlag("HORIZONTAL_PLANE", 0.7, 180, "one_handed_swipe_horizontal_right", "scythe_slash")]}},
}

# ------------------------------------------------------------------ Koeder (Tide) und Verzauberungstisch (Apothic Enchanting)
KOEDER = {"leuchtdruese": (0, 2), "glimmhaut": (1, 1), "glutschleim": (0, 1)}  # Glueck, Tempo; Vergleich: Tides Koeder 0 bis 2
VERZAUBERUNG = {"prismenkristall": (1, 2), "reiflaterne": (0, 0.5), "bernsteinblock": (0.5, 0.5), "knochenhort": (2, 0), "drachenhort": (3, 0)}  # Quanta, Arcana


def tag(namensraum, art, name, werte):
    js(os.path.join(DATEN, namensraum, "tags", art, name + ".json"), {"replace": False, "values": werte})


# ------------------------------------------------------------------ Wesen
FROST = {"firnbaer", "eisweber", "leitwolf", "frostwolf", "reifgams", "schneehermelin", "schneegeist", "frostmotte", "eiskauz"}
GLUT = {"glutfalter", "glutmade", "glutschakal", "glutwurm", "aschbaer", "flimmergeist", "glutsalamander"}
# Schleichen + Rechtsklick mit leerer Hand hat bei ihnen eine eigene Bedeutung (Schulter), Carry On nimmt dieselbe Geste
EIGENE_GESTE = {"flugdrache"}
# Teile, Gefolge und Geschosse ohne eigenen Eintrag im Bestiarium: nie tragbar
OHNE_ART = ["gliederwurm_glied", "brutling", "jagdhund", "dornenranke", "eisnetz", "wurzelgriff"]
# Wachen sollen den getarnten Wandler nicht verraten
TARNUNG = {"wandler"}
# Wandern nur ueber den Wolken, dort nimmt niemand Auftraege an
WOLKEN = {"schaefchenwolke", "wolkenotter", "wolkenwal"}


def wesen():
    """Alle Arten mit den Feldern, aus denen die Listen entstehen."""
    lies = lambda p: json.load(open(p, encoding="utf-8"))
    ordner = os.path.join(DATEN, "fremde", "fremde")
    klassen = {os.path.basename(p)[:-5]: lies(p)["klasse"] for p in glob.glob(os.path.join(ordner, "familien", "*.json"))}
    java = os.path.join(MOD, "src", "main", "java", "fantasyserver", "fremde", "entity")
    quelle = open(os.path.join(java, "FremdeEntities.java"), encoding="utf-8").read()
    masse = {n: (k, float(b), float(h)) for n, k, b, h in re.findall(r'wesen\("(\w+)", (\w+)::new, ([\d.]+)f, ([\d.]+)f', quelle)}
    arten = {}
    for art in ("wesen", "selten"):
        for p in sorted(glob.glob(os.path.join(ordner, art, "*.json"))):
            name, d = os.path.basename(p)[:-5], lies(p)
            if name not in masse:
                continue  # Farbschlag einer anderen Art
            klasse, breite, hoehe = masse[name]
            code = open(os.path.join(java, klasse + ".java"), encoding="utf-8").read() if os.path.exists(os.path.join(java, klasse + ".java")) else ""
            arten[name] = {
                "verhalten": d["verhalten"], "typ": d.get("typ", ""), "ring": d.get("heimatring", 9), "selten": art == "selten", "nether": d.get("welt", "oberwelt") != "oberwelt",
                "klasse": klassen[d["familie"].split(":")[1]], "einbruch": "einbruch" in d, "breite": breite, "hoehe": hoehe,
                "fuerst": re.search(r"extends (Fremdfuerst|EchterDrache)\b", code) is not None,
                "zahm": re.search(r"extends (Begleiter|Reittier)\b", code) is not None,
                "unverwundbar": re.search(r"return !quelle\.is\(DamageTypeTags\.BYPASSES_INVULNERABILITY\)", code) is not None}
    return arten


def listen(a):
    """Name der Liste -> Arten. Auch der Test prueft diese Regeln (KompatTests)."""
    v = lambda regel: ["fremde:" + n for n, w in a.items() if regel(n, w)]
    fuerst = lambda w: w["typ"] == "fuerst" or w["fuerst"]
    fremd = lambda w: w["einbruch"] or w["klasse"] in ("aberrationen", "jenseitige")
    besonders = lambda w: w["selten"] or fremd(w) or w["klasse"] == "kryptiden"
    tragbar = lambda w: w["verhalten"] == "passiv" and not besonders(w) and w["typ"] != "gross" and w["breite"] <= 1 and w["hoehe"] <= 1.3 and not w["unverwundbar"]
    ziel = lambda n, w: not besonders(w) and not w["nether"] and not fuerst(w) and w["typ"] != "gross" and w["ring"] <= 2 and not w["unverwundbar"] and w["klasse"] != "geistwesen" and n not in WOLKEN
    untragbar = v(lambda n, w: not tragbar(w)) + ["fremde:" + n for n in OHNE_ART + ["verwandter"]]
    return {
        ("carryon", "entity_blacklist"): untragbar + ["fremde:" + n for n in sorted(EIGENE_GESTE)],
        ("c", "capturing_not_supported"): untragbar,
        ("c", "bosses"): v(lambda n, w: fuerst(w) or w["klasse"] == "jenseitige"),
        # an die Oberwelt gebunden: Fuersten, Jenseitige und Abkoemmlinge wechseln nie die Dimension (Fremde.java, Rifts & Relics)
        ("c", "teleporting_not_supported"): v(lambda n, w: fuerst(w) or w["klasse"] == "jenseitige") + ["fremde:" + n for n in OHNE_ART],
        ("apothic_spawners", "blacklisted_from_spawners"): v(lambda n, w: besonders(w) or fuerst(w)),
        ("minecolonies", "hostile"): v(lambda n, w: w["verhalten"] == "feindlich" and not w["selten"] and not fuerst(w) and not fremd(w) and not w["unverwundbar"]
                                           # Wachen gehen nur nach der Art und wuerden auch gezaehmte angreifen
                                           and not w["zahm"] and n not in TARNUNG),
        ("wildernature", "bounty_huntable/aggressive"): v(lambda n, w: ziel(n, w) and w["verhalten"] == "feindlich"),
        ("wildernature", "bounty_huntable/defensive"): v(lambda n, w: ziel(n, w) and w["verhalten"] == "neutral"),
        ("wildernature", "bounty_huntable/neutral"): v(lambda n, w: ziel(n, w) and w["verhalten"] == "passiv"),
        ("wildernature", "bounty_huntable/boss"): v(lambda n, w: fuerst(w)),
        ("fremde", "nur_gezielt"): v(lambda n, w: w["verhalten"] != "feindlich" and not fremd(w)),
        ("fremde", "frostwesen"): v(lambda n, w: n in FROST),
        ("fremde", "glutwesen"): v(lambda n, w: n in GLUT),
    }


def vorschau(bilder):
    s, je = 5, 8
    bild_ = Image.new("RGB", (je * 150 + 16, (len(bilder) + je - 1) // je * 112 + 12), (32, 30, 28))
    d = ImageDraw.Draw(bild_)
    try:
        schrift = ImageFont.truetype("arial.ttf", 11)
    except OSError:
        schrift = ImageFont.load_default()
    for i, (name, img) in enumerate(bilder):
        x, y = 16 + (i % je) * 150, 12 + (i // je) * 112
        grund = Image.new("RGBA", (16 * s, 16 * s), (139, 139, 139, 255))
        grund.alpha_composite(img.resize((16 * s, 16 * s), Image.NEAREST))
        bild_.paste(grund.convert("RGB"), (x, y))
        d.text((x, y + 16 * s + 4), name, fill=(230, 225, 210), font=schrift)
    bild_.save(os.path.join(BILDER, "getraenke.png"))


# Gelber Rausch: Kelch mit gelber Neige und einem Auge, das zurueckschaut
RAUSCH = (dict(o="#3a2c08", y="#e0c83c", Y="#f8ec90", d="#a8841c", g="#cfd4c8", G="#f4f6ee", k="#1c1408"), [
    "..................", "..oooooooooooooo..", "..oGg........ggo..", "..oGyyyyyyyyyygo..", "..oGyYYYyyyyyygo..", "..oGyyyooooyyygo..", "..oGyyoGGGGoyygo..",
    "..oGyoGGkkGGoygo..", "...oyyoGGGGoyyo...", "...odyyooooyydo...", "....oddyyyyddo....", ".....oodddddo.....", ".......oggo.......", ".......oGgo.......",
    ".......oGgo.......", ".....ooGgggoo.....", "....oGggggggdo....", "....oooooooooo...."])


# ------------------------------------------------------------------ Licht (LambDynamicLights, nur Client)
# Startwerte, ausser Bergmoench, Leuchtdruese, Glimmhaut und Lichtgelee (02-wesen.md). Wesen: die, die ihr Renderer voll leuchtend zeichnet
# (client/FremdeClient), dazu der Bergmoench mit seiner Grubenlampe. Paar (trocken, nass): leuchtet im Regen
# und im Wasser schwaecher, wie die Lohe. Gegenstaende: leuchten in der Hand, als fallengelassener Gegenstand und im Rahmen.
# "block" heisst: so hell wie der Block selbst.
LICHT_WESEN = {"bergmoench": 14, "irrlicht": 12, "lichtqualle": 12, "neumondqualle": 15, "sternling": 10, "mondhirsch": 8, "glimmaal": 8, "echoschnecke": 6,
               "glutfalter": (10, 4), "fee": 6, "elfentanz": 8}
LICHT_DINGE = {"grubenlampe": "block", "falterlaterne": "block", "reiflaterne": "block", "glutglas": "block", "lichtgelee": "block", "glimmsporen": "block",
               "prismenkristall": "block", "lichtqualle_eimer": 12, "leuchtdruese": 12, "glimmhaut": 10, "sternstaub": 8, "mondsplitter": 6,
               "sternenschuppe": 6, "flimmerstaub": 5, "glutstaub": (8, True), "glutschleim": (6, True), "fee_im_glas": 10}


def licht():
    ordner = os.path.join(ASSETS, "dynamiclights")
    for name, wert in LICHT_WESEN.items():
        hell = {"type": "lambdynlights:wet_sensitive", "dry": wert[0], "wet": wert[1]} if isinstance(wert, tuple) else wert
        js(os.path.join(ordner, "entity", name + ".json"), {"match": {"type": "fremde:" + name}, "luminance": hell})
    for name, wert in LICHT_DINGE.items():
        hell, nass = wert if isinstance(wert, tuple) else (wert, False)
        daten = {"match": {"items": "fremde:" + name}, "luminance": {"type": "block_self"} if hell == "block" else hell}
        if nass:
            daten["water_sensitive"] = True
        js(os.path.join(ordner, "item", name + ".json"), daten)


# ------------------------------------------------------------------ Besatz (TrimsEffects)
# TrimsEffects liest nur seine Config im Pack, keine Daten aus Mods. Der Generator schreibt sie ganz: Standardwerte von TrimsEffects 2.1
# und je Besatzmaterial der Fremde eine Wirkung statt der des Musters. Ab 3 gleich besetzten Teilen Stufe 1, mit 4 Teilen Stufe 2.
# Startwerte, siehe 11-kompatibilitaet.md, Abschnitt 4a.
TRIM_WIRKUNG = {
    "silbermoos": "jump_boost",           # Silberbock, Kletterer im Gebirge
    "nordlichtfell": "fremde:kaelteschutz",  # Nordlichtwolf
    "bernstein": "resistance",            # Bernsteinkaefer, Panzer
    "kristall": "haste",                  # Kristallhaeuter, Hoehle
    "mond": "night_vision",               # Mondhirsch
    "tiefenperle": "water_breathing",     # aus der Tiefe
    "prachtfeder": "speed",               # Prachtlaeufer
    "nahtgarn": "regeneration",           # Stueckwerk, genaeht und geflickt
    "gelbes_tuch": "invisibility",        # Fahler Gast
    "mantelfetzen": "strength",           # Koenig in Gelb
}
TRIM_CONFIG = os.path.join(os.path.dirname(os.path.dirname(os.path.dirname(os.path.dirname(MOD)))), "config", "trimseffects-config2.json")


def besatz():
    materialien = sorted(os.path.basename(p)[:-5] for p in glob.glob(os.path.join(DATEN, "fremde", "trim_material", "*.json")))
    if sorted(TRIM_WIRKUNG) != materialien:
        raise SystemExit("TRIM_WIRKUNG passt nicht zu trim_material: " + str(sorted(set(materialien) ^ set(TRIM_WIRKUNG))))
    config = {
        "effects": {"sentry": ["resistance"], "dune": ["speed"], "coast": ["water_breathing"], "wild": ["hero_of_the_village"], "ward": ["absorption"],
                    "eye": ["regeneration"], "vex": ["invisibility"], "tide": ["conduit_power"], "snout": ["fire_resistance"], "rib": ["haste"],
                    "spire": ["strength"], "wayfinder": ["slow_falling"], "shaper": ["luck"], "silence": ["health_boost"], "raiser": ["saturation"],
                    "host": ["glowing"], "flow": ["jump_boost"], "bolt": ["dolphins_grace"]},
        "matchingEffectLevels": [0, 0, 1, 2],
        "materialEffectLevels": {},
        "materialEffectLevelsMinimumMatching": 4,
        "materialEffectOverrides": dict({"resin": ["night_vision"]}, **{"fremde:" + m: [w] for m, w in TRIM_WIRKUNG.items()}),
        "applyToMobs": True,
        "absorptionStunSeconds": 12.0,
    }
    text = ("// TrimsEffects v2.1.X configuration JSON file\n// Erzeugt von docs/fremde/fremde/mod/werkzeuge/kompat.py (TRIM_WIRKUNG). Dort aendern, nicht hier.\n"
            + json.dumps(config, indent=2, ensure_ascii=False) + "\n")
    if not os.path.isdir(os.path.dirname(TRIM_CONFIG)):
        print("  Pack-Config uebersprungen, Ordner fehlt: " + os.path.dirname(TRIM_CONFIG))
        return
    alt = open(TRIM_CONFIG, encoding="utf-8").read() if os.path.exists(TRIM_CONFIG) else None
    if alt != text:
        with open(TRIM_CONFIG, "w", encoding="utf-8", newline="\n") as datei:
            datei.write(text)
        print("  Pack-Config geschrieben: " + TRIM_CONFIG)


def main():
    bilder = getraenke() + tees()
    rausch = male(*RAUSCH, 18)
    bild(rausch, "mob_effect", "gelber_rausch")
    for name, daten in WAFFEN.items():
        js(os.path.join(DATEN, "fremde", "weapon_attributes", name + ".json"), daten)
    for name, (glueck, tempo) in KOEDER.items():
        js(os.path.join(DATEN, "tide", "bait", "fremde", name + ".json"), {"item": "fremde:" + name, "luck_bonus": glueck, "speed_bonus": tempo})
    for name, (quanta, arcana) in VERZAUBERUNG.items():
        js(os.path.join(DATEN, "fremde", "enchanting_stats", name + ".json"), {
            "block": "fremde:" + name, "stats": {"maxEterna": 0, "eterna": 0, "quanta": quanta, "arcana": arcana, "clues": 0}})
    for (raum, name), arten in listen(wesen()).items():
        tag(raum, "entity_type", name, arten)
    tag("carryon", "block", "block_blacklist", ["fremde:buessermal", "fremde:drachenaltar", "fremde:siegelstein", "fremde:greifenhorst", "fremde:schwingennest", "fremde:wyrmei", "fremde:drachenei", "fremde:drachenhort", "fremde:erddrachenei", "fremde:knochenhort", "fremde:lichtdrachenei", "fremde:lichtnische", "fremde:luftdrachenei", "fremde:schattendrachenei", "fremde:schuppentotem", "fremde:spur", "fremde:wasserdrachenei"])
    # LiteMiner: der Riesenhammer schlaegt schon selbst 3 mal 3
    tag("liteminer", "item", "excluded_tools", ["fremde:riesenhammer", "fremde:wyrmschaufel"])
    licht()
    besatz()
    vorschau(bilder + [("gelber_rausch", rausch.resize((16, 16), Image.NEAREST))])


if __name__ == "__main__":
    main()
