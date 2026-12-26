"""Legt alle Standardteile eines neuen Wesens an. Von Hand bleiben nur Modellfunktion, Verhalten und Tests.

  neu.py wesen datei.json     anlegen (vorher alles pruefen, Vorhandenes bleibt unveraendert)
  neu.py wesen -              dasselbe, Beschreibung aus der Standardeingabe
  neu.py vorlage              Beschreibung mit allen Feldern zum Kopieren
  neu.py test Nebel [name]    Testklasse NebelTests mit Helfern und einem Beispieltest anlegen
  neu.py pruefe [name]        fehlt etwas bei einem Wesen? (Texte, Modell, Loot, Klaenge, Zeichnung, Symbole)
  neu.py zahlen               Arten, Familien und Tests zaehlen und im README eintragen
"""
import glob
import json
import os
import re
import subprocess
import sys

HIER = os.path.dirname(os.path.abspath(__file__))
MOD = os.path.dirname(HIER)
JAVA = "src/main/java/fantasyserver/fremde/"
ASSETS = "src/main/resources/assets/fremde/"
DATEN = "src/main/resources/data/fremde/"

VORLAGE = """{
  "name": "nebelkuh", "de": "Nebelkuh", "en": "Fog Cow",
  "basis": "NeutralesWesen",
  "masse": [0.9, 1.4], "leben": 20, "tempo": 0.25, "schaden": 3, "xp": 5,
  "farben": ["#d8e0e8", "#667892"],
  "modell": "C:/.../nebelkuh.py",
  "bild": "Wildnis · neutral · kurzer Satz für das Vorschaubild", "zeichnung": 40,
  "schatten": 0.5, "kopf": true, "groesse": 1.0, "leuchtet": false,
  "sounds": {"ambient": ["mob/cow/say", 4, 0.8, 1.0], "hurt": ["mob/cow/hurt", 3, 0.8, 1.0], "death": ["mob/cow/hurt", 3, 0.6, 1.0]},
  "untertitel": {"ambient": ["Nebelkuh muht", "Fog Cow moos"]},
  "wesen": {"typ": "rudel", "verhalten": "neutral", "familie": "fremde:hufwild", "heimatring": 2, "wanderzeit": 60,
            "biome": {"basis": ["#fremde:wald"]}, "spawn": {"gruppe": [2, 4], "gewicht": 10}},
  "loot": {"fremde:nebelfell": [1, 2], "minecraft:leather": [1, 1, 0.5]},
  "items": {"nebelfell": {"de": "Nebelfell", "en": "Fog Hide", "seltenheit": "UNCOMMON", "reiter": "INGREDIENTS",
            "farben": {"o": "#4a5570", "a": "#c3d0e6"}, "raster": ["16 Zeilen mit je 16 Zeichen, Punkt = leer"]}},
  "buch": {"art": ["neutral", "neutral"], "lore": ["...", "..."], "lebensraum": ["...", "..."], "nutzen": ["...", "..."],
           "notiz": ["head", "kurze Randnotiz", "short margin note"]}
}
Pflicht: name, de, en, masse, bild, sounds, buch, und "wesen" oder "selten" (Felder: FORMATE.md).
basis: NeutralesWesen, SchwebeWesen, Wolkenwesen, Begleiter, Reittier -> legt ein Klassengeruest an. Weglassen, wenn die Klasse schon da ist.
farben weglassen = kein Spawn-Ei. modell: Datei mit der Funktion def <name>(), weglassen, wenn sie schon in modelle.py steht.
loot: [min, max] oder [min, max, Chance]. items mit "klasse": eigene Item-Klasse. renderer: eigener Renderer, z. B. "NebelkuhRenderer::new".
buch darf Markdown-frei beliebig lang sein. Fehlt ein Untertitel fuer hurt oder death, setzt neu.py einen Standardsatz ein."""

GERUEST = {
    "NeutralesWesen": ("PathfinderMob", ""),
    "SchwebeWesen": ("PathfinderMob", ""),
    "Wolkenwesen": ("PathfinderMob", '''
    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        if (Double.isNaN(hoehe))
        {
            hoehe = Math.max(getY(), WOLKENDECKE);
        }
        // Verhalten: getMoveControl().setWantedPosition(x, y, z, tempo)
    }
'''),
    "Begleiter": ("Animal", '''
    // Ziele (registerGoals) fehlen noch: Vorlage Staublaeufer

    @Override
    protected boolean zaehmfutter(final net.minecraft.world.item.ItemStack stack)
    {
        return stack.is(net.minecraft.world.item.Items.WHEAT);
    }

    @Override
    public boolean isFood(final net.minecraft.world.item.ItemStack stack)
    {
        return isTame() && zaehmfutter(stack);
    }

    @Override
    public net.minecraft.world.entity.AgeableMob getBreedOffspring(final net.minecraft.server.level.ServerLevel level,
                                                                   final net.minecraft.world.entity.AgeableMob partner)
    {
        return null;
    }
'''),
    "Reittier": (None, '''
    @Override
    protected boolean zaehmfutter(final net.minecraft.world.item.ItemStack stack)
    {
        return stack.is(net.minecraft.world.item.Items.WHEAT);
    }
'''),
}
STEUERUNG = {"NeutralesWesen": "Animationen.fliegenLaufen(this)", "Begleiter": "bewegung(false)"}


def lies(p):
    with open(os.path.join(MOD, p), encoding="utf-8", newline="") as f:
        return f.read()


def schreib(p, t):
    ziel = os.path.join(MOD, p)
    os.makedirs(os.path.dirname(ziel), exist_ok=True)
    crlf = "\r\n" in lies(p) if os.path.isfile(ziel) else p.endswith(".java")
    t = t.replace("\r\n", "\n")
    with open(ziel, "w", encoding="utf-8", newline="") as f:
        f.write(t.replace("\n", "\r\n") if crlf else t)


def js(p, inhalt):
    schreib(p, json.dumps(inhalt, indent=2, ensure_ascii=False) + "\n")


class Einbau:
    """Sammelt alle Aenderungen und schreibt sie erst, wenn nichts mehr fehlschlagen kann."""

    def __init__(self):
        self.texte, self.neu, self.da = {}, [], []

    def vor(self, p, anker, zeilen, schluessel):
        """Fuegt Zeilen vor dem Anker ein, wenn der Schluessel in der Datei noch fehlt."""
        t = self.texte.get(p) or lies(p).replace("\r\n", "\n")
        if schluessel in t:
            self.da.append(f"{os.path.basename(p)}: {schluessel}")
            return
        assert t.count(anker) == 1, f"Einfuegestelle '{anker.strip()}' fehlt in {p}"
        self.texte[p] = t.replace(anker, zeilen + anker)
        self.neu.append(os.path.basename(p))

    def datei(self, p, inhalt):
        if os.path.isfile(os.path.join(MOD, p)):
            self.da.append(p)
        else:
            self.texte[p] = inhalt if isinstance(inhalt, str) else json.dumps(inhalt, indent=2, ensure_ascii=False) + "\n"
            self.neu.append(p.split("/fremde/")[-1])

    def fertig(self):
        for p, t in self.texte.items():
            schreib(p, t)


def geruest(d, klasse):
    basis = d["basis"]
    attribute, rumpf = GERUEST[basis]
    if basis == "Reittier":
        start = "createBaseHorseAttributes()"
    else:
        start = f"net.minecraft.world.entity.{'animal.Animal' if attribute == 'Animal' else attribute}.createMobAttributes()"
    werte = [("MAX_HEALTH", d.get("leben", 20)), ("MOVEMENT_SPEED", d.get("tempo", 0.25))]
    if basis in ("SchwebeWesen", "Wolkenwesen"):
        werte.append(("FLYING_SPEED", d.get("flugtempo", 0.3)))
    if d.get("schaden") or basis == "NeutralesWesen":
        werte.append(("ATTACK_DAMAGE", d.get("schaden", 2)))
    werte.append(("FOLLOW_RANGE", d.get("sicht", 24)))
    kette = "".join(f"\n                .add(Attributes.{n}, {w})" for n, w in werte)
    if basis in STEUERUNG:
        rumpf += f'''
    @Override
    public void registerControllers(final software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar controllers)
    {{
        controllers.add({STEUERUNG[basis]});
    }}
'''
    return f'''package fantasyserver.fremde.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

/**
 * {klasse}. Beschreibung: docs/fremde/02-wesen.md.
 */
public class {klasse} extends {basis}
{{
    public {klasse}(final EntityType<? extends {klasse}> type, final Level level)
    {{
        super(type, level);
        xpReward = {d.get("xp", 5)};
    }}

    public static AttributeSupplier.Builder attribute()
    {{
        return {start}{kette};
    }}
{rumpf}}}
'''


def lootpool(item, werte):
    uniform = lambda a, b: {"type": "minecraft:uniform", "min": a, "max": b}
    pool = {"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:item", "name": item, "functions": [
        {"function": "minecraft:set_count", "count": uniform(*werte[:2])},
        {"function": "minecraft:enchanted_count_increase", "enchantment": "minecraft:looting", "count": uniform(0, 1)}]}]}
    if len(werte) > 2:
        pool["conditions"] = [{"condition": "minecraft:killed_by_player"}, {"condition": "minecraft:random_chance_with_enchanted_bonus", "enchantment": "minecraft:looting", "unenchanted_chance": werte[2],
                               "enchanted_chance": {"type": "minecraft:linear", "base": werte[2] + 0.03, "per_level_above_first": 0.03}}]
    return pool


def pruefe_angaben(d):
    fehler = [f"Feld '{k}' fehlt" for k in ("name", "de", "en", "masse", "bild", "sounds", "buch") if not d.get(k)]
    if fehler:
        sys.exit("\n".join(fehler))
    name = d["name"]
    if not re.fullmatch(r"[a-z][a-z0-9_]*", name):
        fehler.append("name: nur Kleinbuchstaben, ae statt ä")
    if ("wesen" in d) == ("selten" in d):
        fehler.append("genau eines von 'wesen' und 'selten' angeben")
    if d.get("basis") and d["basis"] not in GERUEST:
        fehler.append(f"basis '{d['basis']}' unbekannt, erlaubt: {', '.join(GERUEST)}")
    for teil in ("art", "lore", "lebensraum", "nutzen"):
        if len(d["buch"].get(teil, [])) != 2:
            fehler.append(f"buch.{teil}: [deutsch, englisch] fehlt")
    if len(d["buch"].get("notiz", [])) != 3:
        fehler.append("buch.notiz: [Bone, deutsch, englisch] fehlt (Randnotiz an der Zeichnung, 03 Abschnitt 1.3)")
    for s, w in d["sounds"].items():
        if len(w) != 4:
            fehler.append(f"sounds.{s}: [Datei, Anzahl oder null, Tonhoehe, Lautstaerke]")
        if s not in ("hurt", "death") and len(d.get("untertitel", {}).get(s, [])) != 2:
            fehler.append(f"untertitel.{s}: [deutsch, englisch] fehlt")
    for i, w in d.get("items", {}).items():
        if not w.get("de") or not w.get("en"):
            fehler.append(f"items.{i}: de und en fehlen")
        r = w.get("raster")
        if r and (len(r) != 16 or any(len(z) != 16 for z in r)):
            fehler.append(f"items.{i}.raster: 16 Zeilen mit je 16 Zeichen, sind {len(r)} mit {sorted({len(z) for z in r})}")
        elif r and set("".join(r)) - set(w.get("farben", {})) - {"."}:
            fehler.append(f"items.{i}.raster: Farben fehlen fuer {set(''.join(r)) - set(w.get('farben', {})) - {'.'}}")
        if w.get("reiter", "INGREDIENTS") not in ("INGREDIENTS", "TOOLS_AND_UTILITIES", "FOOD_AND_DRINKS"):
            fehler.append(f"items.{i}.reiter unbekannt")
    modelle = lies("werkzeuge/modelle.py")
    if f"\ndef {name}(" not in modelle:
        if not d.get("modell"):
            fehler.append(f"Modellfunktion def {name}() fehlt in modelle.py, oder 'modell' mit einer Datei angeben")
        elif f"def {name}(" not in open(d["modell"], encoding="utf-8").read():
            fehler.append(f"In {d['modell']} steht keine Funktion def {name}()")
    familie = (d.get("wesen") or d.get("selten") or {}).get("familie", "")
    if not os.path.isfile(os.path.join(MOD, DATEN, "fremde/familien", familie.split(":")[-1] + ".json")):
        fehler.append(f"familie '{familie}' unbekannt. Neue zuerst anlegen (FORMATE.md)")
    if fehler:
        sys.exit("\n".join(fehler))


def wesen(quelle):
    d = json.loads(sys.stdin.read() if quelle == "-" else open(quelle, encoding="utf-8").read())
    pruefe_angaben(d)
    name, e = d["name"], Einbau()
    klasse, gross = d.get("klasse") or name.replace("_", " ").title().replace(" ", ""), name.upper()
    if d.get("basis"):
        e.datei(JAVA + f"entity/{klasse}.java", geruest(d, klasse))
    f1, f2 = ("0x" + f.lstrip("#") for f in d["farben"]) if d.get("farben") else ("-1", "-1")
    e.vor(JAVA + "entity/FremdeEntities.java", "    // neu.py: Wesen\n",
          f"    public static final DeferredHolder<EntityType<?>, EntityType<{klasse}>> {gross} =\n"
          f'            wesen("{name}", {klasse}::new, {d["masse"][0]}f, {d["masse"][1]}f, {klasse}::attribute, {f1}, {f2});\n', f'wesen("{name}",')
    kopf, schatten, leuchtet = str(d.get("kopf", True)).lower(), d.get("schatten", 0.5), ", true" if d.get("leuchtet") else ""
    if d.get("renderer"):
        r = d["renderer"]
    elif d.get("groesse", 1) != 1:
        r = (f"ctx -> {{\n            final WesenRenderer<fantasyserver.fremde.entity.{klasse}> r = new WesenRenderer<>(ctx, \"{name}\", {kopf}, {schatten}f{leuchtet});\n"
             f"            r.withScale({d['groesse']}f);\n            return r;\n        }}")
    elif leuchtet:
        r = f'ctx -> new WesenRenderer<>(ctx, "{name}", {kopf}, {schatten}f, true)'
    else:
        r = f'ctx -> geo(ctx, "{name}", {kopf}, {schatten}f)'
    e.vor(JAVA + "client/FremdeClient.java", "        // neu.py: Renderer\n", f"        event.registerEntityRenderer(FremdeEntities.{gross}.get(), {r});\n", f"FremdeEntities.{gross}.get()")
    deutsch = {"ambient": "RUF", "hurt": "SCHMERZ", "death": "TOD"}
    texte = {f"entity.fremde.{name}": (d["de"], d["en"])}
    if d.get("farben"):
        texte[f"item.fremde.{name}_spawn_egg"] = (d.get("ei_de", d["de"] + "-Spawn-Ei"), d["en"] + " Spawn Egg")
        e.datei(ASSETS + f"models/item/{name}_spawn_egg.json", {"parent": "minecraft:item/template_spawn_egg"})
    texte.update({f"bestiarium.fremde.{name}.{t}": tuple(d["buch"][t]) for t in ("art", "lore", "lebensraum", "nutzen")})
    texte[f"bestiarium.fremde.{name}.notiz"] = tuple(d["buch"]["notiz"][1:])
    standard = {"hurt": (d["de"] + " wird verletzt", d["en"] + " hurts"), "death": (d["de"] + " stirbt", d["en"] + " dies")}
    for s, w in d["sounds"].items():
        e.vor(JAVA + "inhalt/FremdeSounds.java", "    // neu.py: Sounds\n",
              f'    public static final DeferredHolder<SoundEvent, SoundEvent> {gross}_{deutsch.get(s, s.upper())} = sound("entity.{name}.{s}");\n', f'"entity.{name}.{s}"')
        e.vor("werkzeuge/sounds.py", "}\n\n\ndef index", f'    "entity.{name}.{s}": ({json.dumps(w[0])}, {w[1]}, {float(w[2])}, {float(w[3])}),\n', f'"entity.{name}.{s}"')
        texte[f"subtitles.fremde.entity.{name}.{s}"] = tuple(d.get("untertitel", {}).get(s) or standard[s])
    if d.get("modell"):
        with open(d["modell"], encoding="utf-8") as f:
            e.vor("werkzeuge/modelle.py", "\nWESEN = [\n", "\n" + f.read().strip().replace("\r\n", "\n") + "\n\n", f"\ndef {name}(")
    e.vor("werkzeuge/modelle.py", "    # neu.py: Wesen\n",
          f'    ("{name}", {name}, {json.dumps(d["de"], ensure_ascii=False)}, {json.dumps(d["bild"], ensure_ascii=False)}),\n', f'    ("{name}", {name},')
    e.vor("werkzeuge/bestiarium.py", "}\n\n# Seltene Varianten", f'    "{name}": (modelle.{name}, {d.get("zeichnung", 40)}),\n', f'    "{name}": (')
    e.vor("werkzeuge/bestiarium.py", "}\n\n\n# ---------------------------------------------------------------- Zeichnungen",
          f'    "{name}": "{d["buch"]["notiz"][0]}",\n', f'    "{name}": "')
    art = "wesen" if "wesen" in d else "selten"
    e.datei(DATEN + f"fremde/{art}/{name}.json", d[art])
    e.datei(DATEN + f"loot_table/entities/{name}.json", {"type": "minecraft:entity", "pools": [lootpool(i, w) for i, w in d.get("loot", {}).items()],
                                                        "random_sequence": f"fremde:entities/{name}"})
    for i, w in d.get("items", {}).items():
        konstante, eig = i.upper(), "new Item.Properties()" + (f".rarity(Rarity.{w['seltenheit']})" if w.get("seltenheit") else "")
        typ, aufruf = (w["klasse"], f'registerItem("{i}", {w["klasse"]}::new, {eig})') if w.get("klasse") else ("Item", f'registerSimpleItem("{i}", {eig})')
        ziel = JAVA + "inhalt/FremdeItems.java"
        e.vor(ziel, "    // neu.py: Gegenstaende\n", f"    public static final DeferredItem<{typ}> {konstante} = ITEMS.{aufruf};\n", f'("{i}",')
        reiter = w.get("reiter", "INGREDIENTS")
        e.vor(ziel, f"                // neu.py: {reiter}\n", f"                event.accept({konstante});\n", f"accept({konstante})")
        e.vor(JAVA + "bestiarium/Bestiarium.java", "            // neu.py: Fundstuecke\n", f'            Map.entry(FremdeItems.{konstante}, "{name}"),\n', f"FremdeItems.{konstante},")
        texte[f"item.fremde.{i}"] = (w["de"], w["en"])
        if w.get("raster"):
            zeilen = ",\n".join("    " + json.dumps(z) for z in w["raster"])
            e.vor("werkzeuge/gegenstaende.py", "\n# neu.py: Gegenstaende\n", f'\nITEMS["{i}"] = ({json.dumps(w["farben"])}, [\n{zeilen}])\n', f'ITEMS["{i}"]')
    e.fertig()
    for spalte, sprache in enumerate(("de_de", "en_us")):
        p = ASSETS + f"lang/{sprache}.json"
        karte = json.loads(lies(p))
        karte.update({k: v[spalte] for k, v in texte.items() if k not in karte})
        js(p, karte)
    print(f"{name}: {len(e.neu)} Stellen und {len(texte)} Texte je Sprache angelegt.", f"Schon da: {', '.join(e.da)}" if e.da else "")
    laeufe = [["modelle", name], ["sounds"], ["bestiarium", name]] + ([["gegenstaende"]] if any(w.get("raster") for w in d.get("items", {}).values()) else [])
    for lauf in laeufe:
        aus = subprocess.run([sys.executable, os.path.join(HIER, "gen.py"), *lauf], cwd=MOD, capture_output=True, text=True, encoding="utf-8",
                             env={**os.environ, "PYTHONIOENCODING": "utf-8"})
        print(" ".join(lauf) + ":", "ok" if aus.returncode == 0 else "FEHLER\n" + (aus.stdout + aus.stderr)[-1500:])
        if aus.returncode:
            sys.exit(1)
    pruefe(name)
    print(f"Bild ansehen: ../bilder/modelle/{name}.png\nOffen: Verhalten in entity/{klasse}.java, Tests, Katalogeintrag (02, 03 oder 05), Testplan, 'neu.py zahlen'.")


def test(thema, name=None):
    ziel = f"src/gametest/java/fantasyserver/fremde/test/{thema}Tests.java"
    if os.path.isfile(os.path.join(MOD, ziel)):
        sys.exit("Gibt es schon: " + ziel)
    name = name or thema.lower()
    reg = dict(re.findall(r'EntityType<(\w+)>> \w+ =\s+wesen\("(\w+)"', lies(JAVA + "entity/FremdeEntities.java")))
    klasse = next((k for k, v in reg.items() if v == name), None)
    if not klasse:
        sys.exit(f"Kein Wesen {name}")
    konstante = re.search(r'>> (\w+) =\s+wesen\("' + name + '"', lies(JAVA + "entity/FremdeEntities.java"))[1]
    schreib(ziel, f'''package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.{klasse};
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.inhalt.FremdeItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.setze;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.starr;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.weg;

/** {thema}. */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class {thema}Tests
{{
    private static final String TEMPLATE = "leer";

    @GameTest(template = TEMPLATE, batch = "{thema.lower()}", timeoutTicks = 200)
    public static void {re.sub("_(.)", lambda m: m[1].upper(), name)}Grundlagen(final GameTestHelper h)
    {{
        final BlockPos p = plattform(h, 20, Blocks.STONE, 5, 4, true);
        sobaldGeladen(h, p, 8, () -> {{
            final ServerPlayer s = ueberlebender(h, p);
            final {klasse} w = starr(h, FremdeEntities.{konstante}.get(), p.east(2));
            h.assertTrue(w.isAlive(), "steht");
            weg(h, s);
            abbauen(h, p, 5, 4);
            h.succeed();
        }});
    }}
}}
''')
    print("Angelegt:", ziel)


def arten():
    """Name -> (Grundwesen, Daten). Varianten teilen Modell und Klasse mit dem Grundwesen."""
    aus = {}
    for p in sorted(glob.glob(os.path.join(MOD, DATEN, "fremde", "wesen", "*.json")) + glob.glob(os.path.join(MOD, DATEN, "fremde", "selten", "*.json"))):
        with open(p, encoding="utf-8") as f:
            d = json.load(f)
        n = os.path.basename(p)[:-5]
        aus[n] = (d.get("wesen", n).split(":")[-1], d)
        aus.update({v["id"]: (aus[n][0], d) for v in d.get("varianten", []) if not v.get("farbschlag")})
    return aus


# Absichtlich so: Irrlichter verloeschen statt zu sterben, die Aschkraehen nutzen das Modell einer einzelnen Kraehe
AUSNAHMEN = {"irrlicht: Loot-Tabelle", "gruenes_irrlicht: Loot-Tabelle", "irrlicht: Klang hurt", "irrlicht: Klang death", "aschkraehen: Modell"}


def pruefe(nur=None):
    texte = [json.loads(lies(ASSETS + f"lang/{s}.json")) for s in ("de_de", "en_us")]
    klaenge = json.loads(lies(ASSETS + "sounds.json"))
    reg = {m[0]: m[1] for m in re.findall(r'wesen\("(\w+)", (\w+)::new', lies(JAVA + "entity/FremdeEntities.java"))}
    soundklasse, alle = lies(JAVA + "inhalt/FremdeSounds.java"), arten()
    notizen = json.loads(lies(ASSETS + "bestiarium/notizen.json")) if os.path.isfile(os.path.join(MOD, ASSETS, "bestiarium/notizen.json")) else {}
    if nur and nur not in alle:
        sys.exit(f"Keine Art {nur}")
    fehlt = []
    for n, (grund, _) in alle.items():
        if nur and n != nur:
            continue
        def ja(ok, was):
            if not ok and f"{n}: {was}" not in AUSNAHMEN:
                fehlt.append(f"{n}: {was}")
        for t in texte:
            for k in [f"bestiarium.fremde.{n}.{x}" for x in ("art", "lore", "lebensraum", "nutzen", "notiz")] + ([f"entity.fremde.{n}"] if n == grund else []):
                ja(k in t, "Text " + k)
        datei = lambda p: os.path.isfile(os.path.join(MOD, p))
        ja(datei(ASSETS + f"textures/gui/bestiarium/{n}.png"), "Zeichnung im Bestiarium")
        ja(n in notizen, "Randnotiz in bestiarium/notizen.json (gen.py bestiarium)")
        ja(datei(DATEN + f"loot_table/entities/{n}.json"), "Loot-Tabelle")
        ja(grund in reg, "Registrierung in FremdeEntities")
        if n == grund:
            ja(datei(ASSETS + f"geo/entity/{n}.geo.json") or glob.glob(os.path.join(MOD, ASSETS, f"geo/entity/{n}*.geo.json")), "Modell")
            if grund in reg:
                for art in ("ambient", "hurt", "death"):
                    quelle = lies(JAVA + f"entity/{reg[n]}.java")
                    ja(f"entity.{n}.{art}" in klaenge or "SoundEvent get" + {"ambient": "Ambient", "hurt": "Hurt", "death": "Death"}[art] + "Sound" in quelle, "Klang " + art)
                ei = re.search(r'wesen\("' + n + r'",[^;]*, (-1|0x\w+), (-1|0x\w+)\)', lies(JAVA + "entity/FremdeEntities.java"))
                if ei and ei[1] != "-1":
                    ja(datei(ASSETS + f"models/item/{n}_spawn_egg.json"), "Modell des Spawn-Eis")
                    ja(f"item.fremde.{n}_spawn_egg" in texte[0], "Text des Spawn-Eis")
    for n, (grund, d) in alle.items():
        for v in d.get("varianten", []) if n == grund and (not nur or n == nur) else []:
            if v.get("farbschlag"):
                if not os.path.isfile(os.path.join(MOD, ASSETS, f"textures/entity/{v['id']}.png")):
                    fehlt.append(f"{v['id']}: Textur des Farbschlags")
                fehlt += [f"{v['id']}: Text variante.fremde.{v['id']}" for t in texte if f"variante.fremde.{v['id']}" not in t]
    for k, v in klaenge.items():
        if not nur or f".{nur}." in k:
            if f'"{k}"' not in soundklasse:
                fehlt.append(f"Klang {k}: nicht in FremdeSounds")
            fehlt += [f"Klang {k}: Untertitel fehlt ({s})" for s, t in zip(("de", "en"), texte) if v.get("subtitle") and v["subtitle"] not in t]
    if not nur:
        fehlt += [f"Text nur in einer Sprache: {k}" for k in sorted(set(texte[0]) ^ set(texte[1]))]
    print(f"Geprueft: {1 if nur else len(alle)} Arten.", "Vollstaendig." if not fehlt else f"{len(fehlt)} Luecken:\n  " + "\n  ".join(fehlt[:40]))
    return not fehlt


def zahlen():
    alle = arten()
    familien = len({d.get("familie") for _, d in alle.values()})
    tests = sum(len(re.findall(r"^\s*@GameTest\(", open(p, encoding="utf-8").read(), re.M)) for p in glob.glob(os.path.join(MOD, "src/gametest/java/**/*.java"), recursive=True))
    p = "../README.md"
    t = lies(p)
    neu, n = re.subn(r"\d+ Familien, \d+ Arten", f"{familien} Familien, {len(alle)} Arten", t)
    if neu != t:
        schreib(p, neu)
    print(f"{len(alle)} Arten, {familien} Familien, {tests} Tests. README: {'geaendert' if neu != t else 'aktuell' if n else 'Stelle nicht gefunden'}")


if __name__ == "__main__":
    sys.stdin.reconfigure(encoding="utf-8")
    sys.stdout.reconfigure(encoding="utf-8")
    befehl = sys.argv[1] if len(sys.argv) > 1 else ""
    if befehl == "wesen" and len(sys.argv) == 3:
        wesen(sys.argv[2])
    elif befehl == "vorlage":
        print(VORLAGE)
    elif befehl == "test" and len(sys.argv) > 2:
        test(*sys.argv[2:4])
    elif befehl == "pruefe":
        sys.exit(0 if pruefe(*sys.argv[2:3]) else 1)
    elif befehl == "zahlen":
        zahlen()
    else:
        sys.exit(__doc__)
