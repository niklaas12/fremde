"""
Lebensweise der Wesen: wer grast, trinkt, wann schlaeft, wie jagt (docs 02-wesen.md, Abschnitt 1.7).

Aufruf:  python werkzeuge/gen.py tagewerk      schreibt die Tags nach data/fremde/tags

Dieselbe Tabelle nutzt modelle.py: Jede Art bekommt daraus die Animationen misc.fressen (Kopf am Boden) und misc.ruhen (liegt),
berechnet aus ihrem Koerperbau (posen). Neue Art: hier eine Zeile, dann gen.py tagewerk und gen.py modelle <name>.
"""
import json
import os

HIER = os.path.dirname(os.path.abspath(__file__))
TAGS = os.path.join(HIER, "..", "src", "main", "resources", "data", "fremde", "tags")

# Was sie abweiden. Die Bloecke bleiben, wie sie sind.
GRAS = ["minecraft:grass_block", "minecraft:short_grass", "minecraft:tall_grass", "minecraft:fern", "minecraft:large_fern", "minecraft:moss_block", "minecraft:moss_carpet",
        "#minecraft:small_flowers"]
WALD = GRAS + ["minecraft:podzol", "minecraft:sweet_berry_bush", "minecraft:brown_mushroom", "minecraft:red_mushroom", "minecraft:rooted_dirt"]
FUTTER = {
    "gras": GRAS,
    "wald": WALD,
    "berg": GRAS + ["minecraft:snow", "minecraft:snow_block", "minecraft:podzol", "minecraft:gravel", "minecraft:coarse_dirt"],
    "wueste": GRAS + ["minecraft:sand", "minecraft:red_sand", "minecraft:dead_bush", "minecraft:coarse_dirt"],
    "sumpf": WALD + ["minecraft:mud", "minecraft:muddy_mangrove_roots", "minecraft:clay"],
    "strand": ["minecraft:sand", "minecraft:gravel", "minecraft:clay"],
    "beeren": ["minecraft:sweet_berry_bush", "minecraft:grass_block", "minecraft:podzol", "minecraft:moss_block", "minecraft:snow_block", "minecraft:mud"],
    "kristall": ["minecraft:amethyst_block", "minecraft:budding_amethyst", "minecraft:calcite", "minecraft:deepslate", "minecraft:tuff", "minecraft:stone"],
    "stein": ["minecraft:moss_block", "minecraft:glow_lichen", "#minecraft:base_stone_overworld", "minecraft:mossy_cobblestone", "minecraft:calcite"],
    # Netherrack gehoert dazu, sonst faende eine Herde in der Netherwueste nichts
    "nether": ["minecraft:crimson_nylium", "minecraft:warped_nylium", "minecraft:crimson_roots", "minecraft:warped_roots", "minecraft:nether_sprouts", "minecraft:crimson_fungus",
               "minecraft:warped_fungus", "minecraft:brown_mushroom", "minecraft:red_mushroom", "minecraft:netherrack"],
    "end": ["minecraft:end_stone", "minecraft:chorus_plant", "minecraft:chorus_flower"],
    "pilze": ["minecraft:crimson_fungus", "minecraft:warped_fungus", "minecraft:brown_mushroom", "minecraft:red_mushroom", "minecraft:crimson_nylium", "minecraft:warped_nylium",
              "minecraft:nether_wart_block", "minecraft:warped_wart_block"],
}

# Art: (Futter oder None, uebrige Merkmale)
# nachts, tags, mittags: Ruhezeit · trinkt · herde: haelt zusammen · lauert: schnappt nur, was nahe kommt · pirscht: schleicht sich an
# sonnt: liegt morgens in der Sonne · regenscheu: sucht bei Regen ein Dach · steigt_nachts: nachts oben im Wasser, tags in der Tiefe
# rastet: Flieger, landet zu seiner Ruhezeit und bei Regen · wurzelt: steht in Morgensonne, Regen und Nacht still
# regenfroh: bleibt im Regen stehen · schattig: sucht am Tag den Schatten
# schuebe: ruht ohne Tag und Nacht, jede Gegend zu ihrer eigenen Zeit (Nether) · waermt: legt sich dazu an die Lava
ARTEN = {
    # Hufwild, Mischwesen, Kleinpelze
    "moosbock": ("gras", "nachts trinkt herde"),
    "sporenhirsch": ("wald", "nachts trinkt herde"),
    "reifgams": ("berg", "nachts trinkt herde"),
    "horntraeger": ("gras", "nachts trinkt herde"),
    "mondhirsch": ("wald", "trinkt"),
    "rasselbock": ("wald", "tags regenscheu"),
    "wolpertinger": ("wald", "tags regenscheu"),
    "distelhase": ("gras", "nachts regenscheu"),
    "felsenmurmel": ("berg", "nachts sonnt regenscheu"),
    "schneehermelin": (None, "nachts trinkt pirscht regenscheu"),
    # Laufvoegel, Kraehen, Greife
    "staublaeufer": ("wueste", "nachts trinkt herde"),
    "riesenlaeufer": ("wueste", "nachts trinkt herde"),
    "moorlaeufer": ("sumpf", "nachts trinkt herde"),
    "strandlaeufer": ("strand", "nachts"),
    "aschkraehen": ("gras", "nachts trinkt"),
    "glanzelster": ("wald", "nachts trinkt"),
    "sturmfalke": (None, "nachts trinkt"),
    "nebeleule": (None, "tags"),
    "eiskauz": (None, "tags"),
    # Baeren
    "aschbaer": ("beeren", "nachts trinkt"),
    "moorbaer": ("beeren", "nachts trinkt"),
    "firnbaer": ("berg", "nachts trinkt"),
    "hoehlenbaer": ("beeren", "trinkt"),
    # Jaeger
    "frostwolf": (None, "mittags trinkt herde"),
    "glutschakal": (None, "mittags trinkt herde"),
    "duenenfuchs": (None, "mittags pirscht sonnt regenscheu"),
    "ziegensauger": (None, "tags pirscht"),
    "tatzelwurm": (None, "pirscht sonnt"),
    "basilisk": (None, "lauert sonnt"),
    "tiefenschleicher": (None, "pirscht"),
    "sandlaeufer": (None, "lauert"),
    "grubenweberin": (None, "lauert"),
    "nebelspinne": (None, "lauert"),
    "eisweber": (None, "lauert"),
    "glutsalamander": (None, "lauert"),
    "nebelkroete": (None, "lauert"),
    "knochensammler": (None, "nachts"),
    "grabwuehler": (None, "tags trinkt"),
    # Echsen, Schnecken, Kolosse
    "flugdrache": (None, "nachts trinkt sonnt regenscheu"),
    "schuppling": (None, "nachts"),
    "erzschnecke": ("stein", ""),
    "echoschnecke": ("stein", ""),
    "steinschild": ("stein", ""),
    "riese": (None, "nachts"),
    # Nachtraege 0.10.0
    "flusskiesler": (None, "nachts sonnt"),
    "bernsteinkaefer": ("wueste", "nachts sonnt"),
    "kristallhaeuter": ("kristall", "nachts"),
    "haintraeger": ("gras", "trinkt"),
    "tanggraeber": (None, "nachts"),
    "unkenkoenig": (None, "lauert"),
    # Fluginsekten
    "wabenhummel": (None, "nachts rastet"),
    "glutfalter": (None, "nachts rastet"),
    # Pflanzen und Pilze
    "dornling": (None, "wurzelt herde"),
    "rindenhueter": (None, "wurzelt"),
    "weidenmutter": (None, "wurzelt"),
    "pilzling": (None, "regenfroh schattig herde"),
    "bovistling": (None, "regenfroh schattig"),
    # Kleine Leute
    "holzweibel": (None, "regenscheu"),
    "klagling": (None, "regenscheu"),
    "buschgrossmutter": (None, "regenscheu"),
    # Meer
    "lichtqualle": (None, "steigt_nachts"),
    "glimmaal": (None, "steigt_nachts"),
    "tiefennautilus": (None, "steigt_nachts"),
    # Verfluchte im Nether
    "russbock": ("nether", "schuebe herde"),
    "kettenhund": (None, "schuebe herde waermt"),
    "pechkraehe": (None, "schuebe"),
    "aschenhase": ("nether", "schuebe"),
    "schwammbaer": ("pilze", "schuebe"),
    "wirrhirsch": ("nether", "schuebe herde"),
    # End
    "blinkhase": ("end", "schuebe"),
    "chorusbock": ("end", "schuebe herde"),
    "versatzwolf": (None, "schuebe herde"),
    "schalenwanderer": ("end", "schuebe"),
    "glutreiher": (None, "schuebe"),
}

# Ergaenzt die Beute, die schon in den Tags steht (handgepflegt, wird nicht ueberschrieben)
BEUTE = {
    "glutsalamander": ["minecraft:rabbit", "minecraft:chicken", "minecraft:frog", "minecraft:silverfish", "minecraft:endermite", "minecraft:cave_spider", "fremde:erzschnecke",
                       "fremde:glutmade", "fremde:glutfalter", "fremde:bernsteinkaefer", "fremde:distelhase", "fremde:schneehermelin"],
    "basilisk": ["minecraft:rabbit", "minecraft:chicken", "minecraft:frog", "fremde:distelhase", "fremde:erzschnecke"],
    "wyrm": ["minecraft:rabbit", "minecraft:camel", "fremde:staublaeufer", "fremde:riesenlaeufer"],
    "moorgaenger": ["minecraft:frog", "minecraft:salmon", "minecraft:cod", "fremde:moorlaeufer"],
    "nebelkroete": ["minecraft:silverfish", "minecraft:endermite"],
    "glockenweberin": ["minecraft:cod", "minecraft:salmon", "minecraft:squid", "fremde:lichtqualle"],
    "tiefennautilus": ["minecraft:cod"],
    "schuppling": ["minecraft:cod", "minecraft:salmon", "minecraft:frog"],
    "grabwuehler": ["minecraft:rabbit", "minecraft:silverfish"],
    "flusskiesler": ["minecraft:cod", "minecraft:salmon", "minecraft:tropical_fish"],
    "unkenkoenig": ["minecraft:silverfish", "minecraft:endermite"],
    # Vom Horst aus im Sturzflug (Horst.jagen)
    "sturmschwinge": ["minecraft:sheep", "minecraft:goat", "minecraft:rabbit", "fremde:reifgams", "fremde:moosbock", "fremde:felsenmurmel"],
    "windreisser": ["minecraft:rabbit", "minecraft:chicken", "fremde:distelhase", "fremde:felsenmurmel", "fremde:schneehermelin"],
    "kettenhund": ["fremde:russbock", "fremde:aschenhase", "fremde:wirrhirsch"],
    "schwammbaer": ["fremde:warzling"],
    "versatzwolf": ["fremde:blinkhase", "fremde:chorusbock"],
    "seelenschlinger": ["fremde:aschenhase"],
}
MODELL = {"aschkraehen": "aschkraehe"}

# Vorhandene Haltung als Ruhelage uebernehmen
OHNE_POSE = {"sturmschwinge", "windreisser", "seelenschlinger"}  # jagen im Flug oder unter dem Sand
VORLAGE = ("misc.sleep", "misc.schlafen")
# Schleifende Ketten: Haltung beim Fressen und Ruhen
SCHLEIFT = {"kettenhund": {"misc.fressen": {"kette_l1": (42, 0, -4), "kette_r1": (42, 0, 4), "kette_l2": (-54, 0, 0), "kette_r2": (-54, 0, 0)},
                           "misc.ruhen": {"kette_l1": (78, 0, -8), "kette_r1": (78, 0, 8), "kette_l2": (-78, 20, 0), "kette_r2": (-78, -20, 0)}}}
SITZT = {"eiskauz", "nebeleule", "sturmfalke", "staublaeufer", "moorlaeufer", "flugdrache"}


def merkmale():
    aus = {}
    for art, (_, liste) in ARTEN.items():
        for k in liste.split():
            aus.setdefault(k, []).append(art)
    return aus


def jaeger():
    ordner = os.path.join(TAGS, "entity_type", "beute")
    return {f[:-5] for f in os.listdir(ordner)} | set(BEUTE)


def schreibe(pfad, werte):
    os.makedirs(os.path.dirname(pfad), exist_ok=True)
    with open(pfad, "w", encoding="utf-8", newline="\n") as f:
        json.dump({"values": werte}, f, indent=2, ensure_ascii=False)
        f.write("\n")


# ---------------------------------------------------------------- Posen

def _lage(M, m, pose):
    """Je Knochen (Matrix, Versatz) wie in film.matrizen."""
    bones = {b["name"]: b for b in m.bones}
    fertig = {}

    def hole(n):
        if n not in fertig:
            b = bones[n]
            r, p = pose.get(n, ((0, 0, 0), (0, 0, 0)))
            r = [x + y for x, y in zip(b.get("rotation", (0, 0, 0)), r)]
            mat = M.rot_matrix(-r[0], -r[1], r[2])
            q = M.anwenden(mat, b["pivot"])
            v = [b["pivot"][i] + p[i] - q[i] for i in range(3)]
            if b.get("parent"):
                me, ve = hole(b["parent"])
                v = [a + c for a, c in zip(M.anwenden(me, v), ve)]
                mat = M.mat(me, mat)
            fertig[n] = (mat, v)
        return fertig[n]
    for n in bones:
        hole(n)
    return fertig


def _punkt(M, lage, bone, p):
    mat, v = lage[bone]
    return [a + b for a, b in zip(M.anwenden(mat, p), v)]


def _maul(m):
    """Vorderster Punkt in der Mitte des Kopfs, unten: Hoerner und Ohren sitzen seitlich."""
    mitte = [c for b, c, _ in m.wuerfel if b in ("head", "kiefer", "schnabel") and c["origin"][0] < 0.2 and c["origin"][0] + c["size"][0] > -0.2]
    if not mitte:
        mitte = [c for b, c, _ in m.wuerfel if b == "head"]
    c = min(mitte, key=lambda c: (round(c["origin"][2], 1), c["origin"][1]))
    return (0, c["origin"][1], c["origin"][2])


def _tiefster(M, m, lage, knochen):
    tief = 99.0
    for b, c, _ in m.wuerfel:
        if b in knochen:
            o, g = c["origin"], c["size"]
            for i in range(8):
                e = [o[k] + (g[k] if i >> k & 1 else 0) for k in range(3)]
                tief = min(tief, _punkt(M, lage, b, e)[1])
    return tief


def _still(m, L):
    """Alles, was nicht zur Pose gehoert, regt sich weiter wie im Stand (Ohren, Schwanz, angelegte Fluegel)."""
    idle = m.anims["misc.idle"]
    return L, {k: dict(v) for k, v in idle["bones"].items()}


def posen(M, m):
    """Legt misc.fressen und misc.ruhen an, wo die Art sie braucht."""
    arten = {MODELL.get(a, a): (a, *w) for a, w in ARTEN.items()}
    art, futter, liste = arten.get(m.name, (m.name, None, ""))
    liste = liste.split()
    frisst = futter or "trinkt" in liste or art in jaeger() - OHNE_POSE
    ruht = {"nachts", "tags", "mittags", "sonnt", "schuebe"} & set(liste)
    namen = {b["name"]: b for b in m.bones}
    if "rastet" in liste and "beine" in namen:
        # Sitzt am Boden schon in misc.idle
        ruht = set()
    if not (frisst or ruht) or "head" not in namen or "misc.idle" not in m.anims:
        return
    hals = []
    n = namen["head"].get("parent")
    while n and n not in ("body", "root"):
        hals.insert(0, n)
        n = namen[n].get("parent")
    beine = [n for n in namen if n.startswith("leg") and namen[n].get("parent") in ("root", "body")]
    am_leib = any(namen[n].get("parent") == "body" for n in beine)
    maul = _maul(m)
    L = m.anims["misc.idle"]["animation_length"]
    if frisst and "misc.fressen" not in m.anims:
        _fressen(M, m, L, hals, am_leib, maul)
    if ruht and "misc.ruhen" not in m.anims:
        vor = next((v for v in VORLAGE if v in m.anims), "misc.sit" if art in SITZT and "misc.sit" in m.anims else None)
        if vor:
            m.anims["misc.ruhen"] = m.anims[vor]
        else:
            _ruhen(M, m, L, hals, beine, am_leib, maul)
    # Was vom Leib auf den Boden haengt, legt sich nach hinten, wenn der Leib sinkt
    for anim, knochen in SCHLEIFT.get(m.name, {}).items():
        M.ergaenze(m, anim, {n: {"rotation": M.kf((0, w))} for n, w in knochen.items()})


def _kette(hals, summe, kopf):
    """Verteilt die Neigung auf die Halsglieder."""
    aus = {n: ((summe / len(hals), 0, 0), (0, 0, 0)) for n in hals}
    aus["head"] = ((kopf, 0, 0), (0, 0, 0))
    return aus


def _fressen(M, m, L, hals, am_leib, maul):
    bestes = None
    for leib in ((0,) if am_leib else (0, 5, 10, 15)):
        for senken in ((0,) if am_leib else (0, 1, 2)):
            for a in (range(0, 126, 9) if hals else (0,)):
                for k in (range(-60, 61, 10) if hals else range(0, 76, 6)):
                    pose = dict(_kette(hals, a, k), body=((leib, 0, 0), (0, -senken, 0)))
                    y = _punkt(M, _lage(M, m, pose), "head", maul)[1]
                    blick = leib + a + k
                    wert = abs(y - 0.8) + (6 if y < 0 else 0) + leib * 0.14 + senken * 0.5 + max(0, blick - 80) * 0.12 + max(0, 35 - blick) * 0.05 + abs(k) * 0.012
                    if bestes is None or wert < bestes[0]:
                        bestes = (wert, leib, senken, a, k, y)
    _, leib, senken, a, k, y = bestes
    L, b = _still(m, L)
    bisse = max(2, round(L * 1.6))
    b["body"] = {"rotation": M.kf((0, [leib, 0, 0])), "position": M.schwingung(L, ([0, 0.12, 0], 2, 0), mitte=(0, -senken, 0))}
    for n in hals:
        b[n] = {"rotation": M.schwingung(L, ([1.5, 2.5, 0], 1, 0), mitte=(a / len(hals), 0, 0))}
    b["head"] = {"rotation": M.schwingung(L, ([4, 0, 0], bisse, 0), ([0, 7, 0], 1, 0.2), mitte=(k, 0, 0))}
    for n in ("kiefer", "schnabel"):
        if any(x["name"] == n for x in m.bones):
            b[n] = {"rotation": M.schwingung(L, ([5, 0, 0], bisse, 0.25), mitte=(5, 0, 0))}
    m.anim("misc.fressen", L, b)
    m.tiefe_maul = y


def _ruhen(M, m, L, hals, beine, am_leib, maul):
    ruhe = _lage(M, m, {})
    # So tief sinkt der Leib, bis der Bauch aufliegt
    d = max(0.0, _tiefster(M, m, ruhe, {"body"}) - 0.2)
    L, b = _still(m, L)
    atem = max(1, round(L / 3))
    pose = {"body": ((0, 0, 0), (0, -d, 0))}
    b["body"] = {"rotation": M.kf((0, [0, 0, 0])), "position": M.kf((0, [0, -d, 0])),
                 "scale": M.schwingung(L, ([0.012, 0.03, 0], atem, 0), mitte=(1.01, 1.02, 1))}
    knochen = {x["name"]: x for x in m.bones}
    vorn = sum(knochen[n]["pivot"][2] for n in beine) / max(1, len(beine))
    for n in beine:
        px, py, pz = knochen[n]["pivot"]
        s = -1 if px < 0 else 1
        if len(beine) > 4 or d < 3.5:
            b[n] = {"position": M.kf((0, [0, d if am_leib else 0, 0]))}
            continue
        # Vorderlaeufe untergeschlagen, Hinterlaeufe nach vorn. Zweibeiner strecken beide nach vorn
        dreh = 84 if len(beine) == 4 and pz < vorn else -84
        hoch = max(0.0, 1.4 - (py - d))
        hoch = hoch if am_leib else hoch - d
        hoch += max(0.0, -_tiefster(M, m, _lage(M, m, dict(pose, **{n: ((dreh, 0, 0), (0, hoch, 0))})), {n}))
        b[n] = {"rotation": M.kf((0, [dreh, 0, 0])), "position": M.kf((0, [1.1 * s, round(hoch, 2), 0]))}
    # Arme und Schwaenze heben sich, bis sie auf dem Boden liegen statt darin
    for x in m.bones:
        n = x["name"]
        if x.get("parent") != "body" or n in beine or n in hals or n == "head" or n.startswith(("wing", "leg")):
            continue
        zweig = {n}
        for y in m.bones:
            if y.get("parent") in zweig:
                zweig.add(y["name"])
        grund = list(b.get(n, {}).get("rotation", {"0.0": (0, 0, 0)}).values())[0]
        vorher = _tiefster(M, m, _lage(M, m, {n: (grund, (0, 0, 0))}), zweig)
        for w in sorted(range(-90, 91, 5), key=abs):
            if _tiefster(M, m, _lage(M, m, dict(pose, **{n: ((grund[0] + w, grund[1], grund[2]), (0, 0, 0))})), zweig) > min(-0.4, vorher - 0.5):
                break
        else:
            continue
        if w:
            b[n] = dict(b.get(n, {}), rotation=M.kf((0, [grund[0] + w, grund[1], grund[2]])))
    bestes = None
    for a in (range(0, 121, 10) if hals else (0,)):
        for k in (range(-100, 41, 10) if hals else range(-20, 61, 5)):
            y = _punkt(M, _lage(M, m, dict(_kette(hals, a, k), **pose)), "head", maul)[1]
            wert = abs(y - 0.7) + (6 if y < 0 else 0) + abs(a + k - 8) * 0.05 + a * 0.01
            if bestes is None or wert < bestes[0]:
                bestes = (wert, a, k)
    _, a, k = bestes
    for n in hals:
        b[n] = {"rotation": M.kf((0, [a / len(hals), 12 / len(hals), 0]))}
    b["head"] = {"rotation": M.schwingung(L, ([1.2, 0, 0], atem, 0.1), mitte=(k, 20, 6))}
    for n in ("kiefer", "schnabel"):
        if n in knochen:
            b[n] = {"rotation": M.kf((0, [0, 0, 0]))}
    m.anim("misc.ruhen", L, b)


def main():
    for k, arten in merkmale().items():
        schreibe(os.path.join(TAGS, "entity_type", "lebensweise", k + ".json"), ["fremde:" + a for a in arten])
    for n, bloecke in FUTTER.items():
        schreibe(os.path.join(TAGS, "block", "futter", n + ".json"), bloecke)
    for art, (futter, _) in ARTEN.items():
        if futter:
            schreibe(os.path.join(TAGS, "block", "futter", "von", art + ".json"), ["#fremde:futter/" + futter])
    for art, beute in BEUTE.items():
        schreibe(os.path.join(TAGS, "entity_type", "beute", art + ".json"), beute)
    print(len(ARTEN), "Arten,", len(BEUTE), "mit neuer Beute")


if __name__ == "__main__":
    main()
