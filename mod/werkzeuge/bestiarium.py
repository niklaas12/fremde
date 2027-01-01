"""
Grafiken fuer das Bestiarium (docs/fremde/03-bestiarium.md, Abschnitt 1.3 und 1.6).

- Tintenzeichnungen der Wesen (128 x 128, Sepia auf transparentem Grund) aus den 3D-Modellen von modelle.py:
  Umriss und Kanten als Linien, Schatten als Schraffur, dunkle Stellen (Augen) als Tintenflecken.
- Buchtextur: Doppelseite eines abgegriffenen Notizbuchs mit bräunlichem Papier, Ledereinband und Lesebändchen.
- Randnotizen: Ziel und Textecke je Wesen nach assets/fremde/bestiarium/notizen.json (NOTIZEN, anker()).
- Vorschau unter docs/fremde/bilder/bestiarium/ (randnotizen.png: alle Zeichnungen mit Notiz).

Aufruf: python werkzeuge/bestiarium.py            (alle Zeichnungen)
        python werkzeuge/bestiarium.py riese ...  (nur diese neu zeichnen, die anderen aus den Dateien uebernehmen)
"""
import json
import os
import random
import sys

from PIL import Image, ImageDraw, ImageFilter, ImageFont

import modelle

HIER = os.path.dirname(os.path.abspath(__file__))
MOD = os.path.dirname(HIER)
ASSETS = os.path.join(MOD, "src", "main", "resources", "assets", "fremde")
GUI = os.path.join(ASSETS, "textures", "gui")
BILDER = os.path.join(os.path.dirname(MOD), "bilder", "bestiarium")

TINTE = (62, 40, 20)
BUCH_B, BUCH_H = 330, 210

# Wesen-ID (Datapack) -> Modellfunktion und Blickwinkel
WESEN = {
    "moosbock": (modelle.moosbock, 58),
    "irrlicht": (lambda: modelle.irrlicht("blau"), 40),
    "dornling": (modelle.dornling, 40),
    "distelhase": (modelle.distelhase, 62),
    "aschkraehen": (modelle.aschkraehe, 60),
    "pilzling": (modelle.pilzling, 35),
    "knochensammler": (modelle.knochensammler, 55),
    "strohwaechter": (modelle.strohwaechter, 30),
    "nebelkroete": (modelle.nebelkroete, 40),
    "flusskiesler": (modelle.flusskiesler, 60),
    "mondhirsch": (modelle.mondhirsch, 55),
    "gruenes_irrlicht": (lambda: modelle.irrlicht("gruen"), 40),
    "frostwolf": (modelle.frostwolf, 58),
    "sporenhirsch": (modelle.sporenhirsch, 55),
    "reifgams": (modelle.reifgams, 55),
    "rindenhueter": (modelle.rindenhueter, 30),
    "schneehermelin": (modelle.schneehermelin, 60),
    "glanzelster": (modelle.glanzelster, 60),
    "nebeleule": (modelle.nebeleule, 30),
    "wabenhummel": (modelle.wabenhummel, 45),
    "glutfalter": (modelle.glutfalter, 30),
    "sandlaeufer": (modelle.sandlaeufer, 40),
    "steinschild": (modelle.steinschild, 40),
    "grabwuehler": (modelle.grabwuehler, 55),
    "staublaeufer": (modelle.staublaeufer, 55),
    "erzschnecke": (modelle.erzschnecke, 60),
    "bovistling": (modelle.bovistling, 35),
    "moorgaenger": (modelle.moorgaenger, 55),
    "uferschlinger": (modelle.uferschlinger, 60),
    "lichtqualle": (modelle.lichtqualle, 35),
    "duenenfuchs": (modelle.duenenfuchs, 35),
    "frostmotte": (modelle.frostmotte, 40),
    "haintraeger": (modelle.haintraeger, 80),
    "windreisser": (modelle.windreisser, 30),
    "horntraeger": (modelle.horntraeger, 50),
    "aschbaer": (modelle.aschbaer, 55),
    "bernsteinkaefer": (modelle.bernsteinkaefer, 45),
    "glutschakal": (modelle.glutschakal, 58),
    "glutmade": (modelle.glutmade, 50),
    "fluesterer": (modelle.fluesterer, 30),
    "schneegeist": (modelle.schneegeist, 35),
    "flimmergeist": (modelle.flimmergeist, 35),
    "tiefenschleicher": (modelle.tiefenschleicher, 55),
    "weidenmutter": (modelle.weidenmutter, 35),
    "gezeitenschlinge": (modelle.gezeitenschlinge, 35),
    "glimmaal": (modelle.glimmaal, 55),
    "sturmfalke": (modelle.sturmfalke, 28),
    "wolkenrochen": (modelle.wolkenrochen, 18),
    "felsenmurmel": (modelle.felsenmurmel, 60),
    "tiefennautilus": (modelle.tiefennautilus, 45),
    "moosmorchel": (modelle.moosmorchel, 50),
    "neumondqualle": (modelle.neumondqualle, 17),
    "riese": (modelle.riese, 30),
    "riesenlaeufer": (modelle.riesenlaeufer, 55),
    "wanderer": (modelle.wanderer, 40),
    "firnbaer": (modelle.firnbaer, 55),
    "wandler": (modelle.wandler, 30),
    "schattenlaeufer": (modelle.schattenlaeufer, 35),
    "eisweber": (modelle.eisweber, 50),
    "kristallhaeuter": (modelle.kristallhaeuter, 55),
    "sturmschwinge": (modelle.sturmschwinge, 70),
    "eiskauz": (modelle.eiskauz, 35),
    "echoschnecke": (modelle.echoschnecke, 60),
    "sternling": (modelle.sternling, 35),
    "sternenrochen": (modelle.sternenrochen, 30),
    "dornenkoenigin": (modelle.dornenkoenigin, 30),
    "glutwurm": (modelle.glutwurm, 35),
    "kraehenfuerst": (modelle.kraehenfuerst, 45),
    "leitwolf": (modelle.leitwolf, 50),
    "wolkenwal": (modelle.wolkenwal, 42),
    "schaefchenwolke": (modelle.schaefchenwolke, 40),
    "wolkenotter": (modelle.wolkenotter, 50),
    "stueckwerk": (modelle.stueckwerk, 44),
    "gliederwurm": (modelle.gliederwurm, 44),
    "tauschling": (modelle.tauschling, 40),
    "brutsack": (modelle.brutsack, 40),
    "lotverderber": (modelle.lotverderber, 40),
    "zehrling": (modelle.zehrling, 40),
    "fahler_gast": (modelle.fahler_gast, 40),
    "horizontgaenger": (modelle.horizontgaenger, 40),
    "tiefenchor": (modelle.tiefenchor, 40),
    "dunkelgestirn": (modelle.dunkelgestirn, 40),
    "traumschlaefer": (modelle.traumschlaefer, 40),
    "koenig_in_gelb": (modelle.koenig_in_gelb, 40),
    "waldschrat": (modelle.waldschrat, 40),
    "schratzel": (modelle.schratzel, 40),
    "holzweibel": (modelle.holzweibel, 40),
    "klagling": (modelle.klagling, 40),
    "wolpertinger": (modelle.wolpertinger, 40),
    "rotauge": (modelle.rotauge, 36),
    "schwarzer_hund": (modelle.schwarzer_hund, 40),
    "brockengespenst": (modelle.brockengespenst, 40),
    "hemann": (modelle.hemann, 40),
    "wilder_jaeger": (modelle.wilder_jaeger, 40),
    "tatzelwurm": (modelle.tatzelwurm, 40),
    "ziegensauger": (modelle.ziegensauger, 40),
    "seehals": (modelle.seehals, 40),
    "bergmoench": (modelle.bergmoench, 32),
    "ruebezahl": (modelle.ruebezahl, 32),
    "hoehlenbaer": (modelle.hoehlenbaer, 40),
    "grubenweberin": (modelle.grubenweberin, 50),
    "hoehlenaal": (modelle.hoehlenaal, 55),
    "grundhuene": (modelle.grundhuene, 35),
    "riffschlinger": (modelle.riffschlinger, 50),
    "grundrochen": (modelle.grundrochen, 45),
    "strandlaeufer": (modelle.strandlaeufer, 60),
    "tanggraeber": (modelle.tanggraeber, 55),
    "glockenweberin": (modelle.glockenweberin, 55),
    "menschenfischlein": (modelle.menschenfischlein, 60),
    "moorbaer": (modelle.moorbaer, 45),
    "nebelspinne": (modelle.nebelspinne, 50),
    "moorschlinger": (modelle.moorschlinger, 55),
    "unkenkoenig": (modelle.unkenkoenig, 60),
    "moorlaeufer": (modelle.moorlaeufer, 50),
    "bilwis": (modelle.bilwis, 45),
    "rasselbock": (modelle.rasselbock, 50),
    "buschgrossmutter": (modelle.buschgrossmutter, 45),
    "guetel": (modelle.guetel, 45),
    "fee": (modelle.fee, 30),
    "gnom": (modelle.gnom, 34),
    "mahr": (modelle.mahr, 34),
    "klabautermann": (modelle.klabautermann, 34),
    "elfentanz": (modelle.elfentanz, 35),
    "flugdrache": (modelle.flugdrache, 44),
    "glutsalamander": (modelle.glutsalamander, 46),
    "schuppling": (modelle.schuppling, 40),
    "schuppenaeltester": (modelle.schuppenaeltester, 38),
    "lindwurm": (modelle.lindwurm, 34),
    "schwingdrache": (modelle.schwingdrache, 32),
    "feuerdrache": (modelle.feuerdrache, 26),
    "hortwaechter": (modelle.hortwaechter, 38),
    "jungdrache": (modelle.jungdrache, 34),
    "basilisk": (modelle.basilisk, 44),
    "erddrache": (modelle.erddrache, 26),
    "wasserdrache": (modelle.wasserdrache, 26),
    "luftdrache": (modelle.luftdrache, 26),
    "lichtdrache": (modelle.lichtdrache, 26),
    "schattendrache": (modelle.schattendrache, 26),
    "wyrm": (modelle.wyrm, 32),
    "russbock": (modelle.russbock, 58),
    "kettenhund": (modelle.kettenhund, 50),
    "schlackenkroete": (modelle.schlackenkroete, 52),
    "pechkraehe": (modelle.pechkraehe, 60),
    "rauchfalter": (modelle.rauchfalter, 60),
    "klagewurz": (modelle.klagewurz, 48),
    "buesser": (modelle.buesser, 40),
    "glutrochen": (modelle.glutrochen, 35),
    "saeulengaenger": (modelle.saeulengaenger, 25),
    "versunkener": (modelle.versunkener, 35),
    "namenloser": (modelle.namenloser, 42),
    "suendenbock": (modelle.suendenbock, 30),
    "aschenhase": (modelle.aschenhase, 62),
    "warzling": (modelle.warzling, 50),
    "schwammbaer": (modelle.schwammbaer, 30),
    "wirrhirsch": (modelle.wirrhirsch, 32),
    "seelenschlinger": (modelle.seelenschlinger, 34),
    "glutreiher": (modelle.glutreiher, 27),
    "glutbalg": (modelle.glutbalg, 30),
    "flammenrad": (modelle.flammenrad, 70),
    "dreigesicht": (modelle.dreigesicht, 42),
    "kettenlaterne": (modelle.kettenlaterne, 40),
    "scherbenkern": (modelle.scherbenkern, 28),
    "greifling": (modelle.greifling, 34),
    "blinkhase": (modelle.blinkhase, 45),
    "chorusbock": (modelle.chorusbock, 60),
    "leerenqualle": (modelle.leerenqualle, 35),
    "steinsetzer": (modelle.steinsetzer, 80),
    "versatzwolf": (modelle.versatzwolf, 95),
    "leerenrochen": (modelle.leerenrochen, 40),
    "schalenwanderer": (modelle.schalenwanderer, 55),
    "halbgesicht": (modelle.halbgesicht, 75),
    "vergessener": (modelle.vergessener, 100),
    "abgrundwal": (modelle.abgrundwal, 35),
    "letzter_erbauer": (modelle.letzter_erbauer, 35),
}

# Seltene Varianten: Grundmodell, umgefaerbt wie in modelle.VARIANTEN
for _name, (_fn, _tab, _t, _u) in modelle.VARIANTEN.items():
    WESEN[_name] = ((lambda fn=_fn, tab=_tab: _umgefaerbt(fn, tab)), {"silberbock": 58, "bluetendornling": 40,
                                                                    "weisse_kraehe": 60, "glimmpilzling": 35,
                                                                    "nordlichtwolf": 50, "koeniginhummel": 35, "kristallschnecke": 60,
                                                                    "sternfalter": 40, "moosschild": 70, "goldhorn": 50,
                                                                    "honigbaer": 55, "juwelkaefer": 45, "weissfalke": 28,
                                                                    "perlmuttschlinge": 35, "prachtlaeufer": 55,
                                                                    "gletscherbaer": 55, "prismenhaeuter": 55,
                                                                    "bluetenwanderer": 40, "moosriese": 30, "schneeschrat": 40,
                                                                    "elwetritsch": 40}.get(_name, 40))


def _umgefaerbt(fn, tabelle):
    m = fn()
    m.baue()
    m.textur = modelle.umfaerben(m.textur, tabelle, modell=m)
    m.baue = lambda: None
    return m


# Randnotizen (03, Abschnitt 1.3): Wesen -> Bone, auf den der Strich zeigt. Der Text steht in den Sprachdateien unter
# bestiarium.fremde.<wesen>.notiz. Lage von Ziel und Text rechnet anker() aus dem Modell und schreibt sie nach
# assets/fremde/bestiarium/notizen.json.
AUSSEN = 12
NOTIZEN = {
    "moosbock": "body", "irrlicht": "core", "dornling": "body", "distelhase": "body", "aschkraehen": "head",
    "pilzling": "cap", "knochensammler": "arm_r", "strohwaechter": "head", "nebelkroete": "throat", "flusskiesler": "head",
    "mondhirsch": "head", "gruenes_irrlicht": "core", "frostwolf": "head", "sporenhirsch": "head", "reifgams": "head",
    "rindenhueter": "body", "schneehermelin": "body", "glanzelster": "head", "nebeleule": "wing_l", "wabenhummel": "abdomen",
    "glutfalter": "wing_l", "sandlaeufer": "tail3", "steinschild": "body", "grabwuehler": "leg_fl", "staublaeufer": "leg_l",
    "erzschnecke": "shell", "bovistling": "body", "moorgaenger": "head", "uferschlinger": "seg1", "lichtqualle": "arm5",
    "duenenfuchs": "head", "frostmotte": "wing_l", "haintraeger": "grove", "windreisser": "wing_l", "horntraeger": "head",
    "aschbaer": "head", "bernsteinkaefer": "head", "glutschakal": "head", "glutmade": "head", "fluesterer": "head",
    "schneegeist": "arm_r", "flimmergeist": "head", "tiefenschleicher": "ear_l", "weidenmutter": "arm_r",
    "gezeitenschlinge": "arm2", "glimmaal": "seg2", "sturmfalke": "wing_l", "wolkenrochen": "wing_l", "felsenmurmel": "head",
    "tiefennautilus": "arm2", "moosmorchel": "head", "neumondqualle": "bell", "riese": "arm_r", "riesenlaeufer": "leg_l",
    "wanderer": "acker", "firnbaer": "head", "wandler": "head", "schattenlaeufer": "head", "eisweber": "abdomen",
    "kristallhaeuter": "kristalle", "sturmschwinge": "wing_l", "eiskauz": "head", "echoschnecke": "shell",
    "sternling": "strahl_o", "sternenrochen": "wing_l", "dornenkoenigin": "head", "glutwurm": "head",
    "kraehenfuerst": "mantel", "leitwolf": "head", "wolkenwal": "head", "schaefchenwolke": "flaum", "wolkenotter": "head",
    "stueckwerk": "head", "gliederwurm": "head", "tauschling": "kern", "brutsack": "sack", "lotverderber": "zipfel",
    "zehrling": "faden3", "fahler_gast": "head", "horizontgaenger": "head", "tiefenchor": "head", "dunkelgestirn": "ring",
    "traumschlaefer": "head", "koenig_in_gelb": "maske", "silberbock": "body", "bluetendornling": "body",
    "weisse_kraehe": "head", "glimmpilzling": "cap", "nordlichtwolf": "body", "koeniginhummel": "abdomen",
    "kristallschnecke": "shell", "sternfalter": "wing_l", "goldhorn": "head", "honigbaer": "head", "juwelkaefer": "head",
    "weissfalke": "wing_l", "perlmuttschlinge": "arm2", "moosschild": "body", "prachtlaeufer": "wing_r",
    "gletscherbaer": "body", "prismenhaeuter": "kristalle", "bluetenwanderer": "acker", "moosriese": "head",
    "waldschrat": "head",
    "schratzel": "head",
    "holzweibel": "head",
    "klagling": "head",
    "wolpertinger": "head",
    "schneeschrat": "head",
    "elwetritsch": "head",
    "huettenmops": "head",
    "rotauge": "head",
    "schwarzer_hund": "head",
    "brockengespenst": "head",
    "hemann": "head",
    "wilder_jaeger": "neck",
    "tatzelwurm": "head",
    "ziegensauger": "head",
    "seehals": "head",
    "bergmoench": "head",
    "ruebezahl": "head",
    "hoehlenbaer": "head",
    "grubenweberin": "abdomen",
    "hoehlenaal": "seg2",
    "grundhuene": "head",
    "riffschlinger": "seg1",
    "grundrochen": "wing_l",
    "strandlaeufer": "head",
    "tanggraeber": "head",
    "glockenweberin": "glocke",
    "menschenfischlein": "head",
    "moorbaer": "head",
    "nebelspinne": "head",
    "moorschlinger": "body",
    "unkenkoenig": "head",
    "moorlaeufer": "head",
    "bilwis": "head",
    "rasselbock": "head",
    "buschgrossmutter": "head",
    "guetel": "head",
    "fee": "head",
    "gnom": "head",
    "mahr": "head",
    "klabautermann": "head",
    "elfentanz": "elf0",
    "flugdrache": "wing_l",
    "glutsalamander": "tail",
    "schuppling": "schild",
    "schuppenaeltester": "federn",
    "lindwurm": "glied3",
    "schwingdrache": "stachel",
    "feuerdrache": "head",
    "hortwaechter": "head",
    "jungdrache": "head",
    "basilisk": "head",
    "erddrache": "body",
    "wasserdrache": "head",
    "luftdrache": "head",
    "lichtdrache": "head",
    "schattendrache": "head",
    "wyrm": "head",
    "russbock": "body",
    "kettenhund": "head",
    "schlackenkroete": "body",
    "pechkraehe": "head",
    "rauchfalter": "body",
    "klagewurz": "head",
    "buesser": "body",
    "glutrochen": "body",
    "saeulengaenger": "head",
    "versunkener": "arm_r",
    "namenloser": "head",
    "suendenbock": "last_neid",
    "aschenhase": "ear_l",
    "warzling": "cap",
    "schwammbaer": "pilze",
    "wirrhirsch": "geweih",
    "seelenschlinger": "kiefer",
    "glutreiher": "schnabel",
    "glutbalg": "duese",
    "flammenrad": "wirbel1",
    "dreigesicht": "lacht",
    "kettenlaterne": "ka2",
    "scherbenkern": "platte1",
    "greifling": "f2b",
    "blinkhase": "hinten",
    "chorusbock": "trieb1",
    "leerenqualle": "bell",
    "steinsetzer": "stein",
    "versatzwolf": "scheibe2",
    "leerenrochen": "body",
    "schalenwanderer": "schale",
    "halbgesicht": "head",
    "vergessener": "haelfte_l",
    "abgrundwal": "kiefer",
    "letzter_erbauer": "head",
}


# ---------------------------------------------------------------- Zeichnungen

def zeichnung(modell, yaw, gross=288, ziel=128):
    liste, grenzen = modelle.flaechen(modell, yaw=yaw, pitch=-14)
    rand = int(gross * 0.08)
    farbe = modelle.rendere(liste, grenzen, modell.textur, gross, gross, gross - 2 * rand, gross - 2 * rand, gross / 2)
    ids = modelle.rendere(liste, grenzen, modell.textur, gross, gross, gross - 2 * rand, gross - 2 * rand, gross / 2, ids=True)
    fp, ip = farbe.load(), ids.load()

    def lum(x, y):
        r, g, b, a = fp[x, y]
        return (0.3 * r + 0.59 * g + 0.11 * b) / 255

    innen = [[fp[x, y][3] > 100 for y in range(gross)] for x in range(gross)]
    werte = sorted(lum(x, y) for x in range(gross) for y in range(gross) if innen[x][y])
    lo, hi = werte[len(werte) // 20], werte[-len(werte) // 20 - 1]

    tinte = Image.new("L", (gross, grosse := gross), 0)
    tp = tinte.load()
    for x in range(gross):
        for y in range(gross):
            if not innen[x][y]:
                continue
            l_roh = lum(x, y)
            n = (l_roh - lo) / max(1e-6, hi - lo)
            a = 16  # leichte Lavierung
            if n < 0.45 and (x + y) % 7 == 0:
                a = 140
            if n < 0.22 and (x - y) % 7 == 0:
                a = 140
            if l_roh < 0.12:
                # sehr dunkle Stellen dicht schraffieren statt fuellen (sonst wird eine schwarze Kraehe zum Klecks)
                a = 200 if (x + y) % 3 == 0 or (x - y) % 3 == 0 else 70
            for dx, dy in ((1, 0), (0, 1)):
                nx, ny = x + dx, y + dy
                if nx >= gross or ny >= grosse or not innen[nx][ny]:
                    continue
                if ip[nx, ny][:2] != ip[x, y][:2]:
                    a = max(a, 200)  # Kante zwischen zwei Flaechen
                else:
                    c1, c2 = fp[x, y], fp[nx, ny]
                    if abs(c1[0] - c2[0]) + abs(c1[1] - c2[1]) + abs(c1[2] - c2[2]) > 90:
                        a = max(a, 150)  # Zeichnung in der Textur (Augen, Flecken)
            tp[x, y] = a
    # Umriss: kraeftig und zwei Bildpunkte breit
    maske = Image.new("L", (gross, gross), 0)
    mp = maske.load()
    for x in range(gross):
        for y in range(gross):
            mp[x, y] = 255 if innen[x][y] else 0
    aussen = maske.filter(ImageFilter.MaxFilter(5))
    ap = aussen.load()
    for x in range(gross):
        for y in range(gross):
            if ap[x, y] and not innen[x][y]:
                tp[x, y] = 245
    tinte = tinte.resize((ziel, ziel), Image.LANCZOS)
    bild = Image.new("RGBA", (ziel, ziel), TINTE + (0,))
    bild.putalpha(tinte)
    return bild


def anker(modell, yaw, bone, bild, gross=288):
    """Ziel und Textecke einer Randnotiz. Ziel: sichtbarer Punkt des Bones (eigene Wuerfel, ohne eigene: mit Kindern),
    nahe seiner Mitte. Ecke: oben, Mitte oder unten, links oder rechts (ol, ml, ul, or, mr, ur), der Platz mit der
    wenigsten Tinte, bei Gleichstand der naehere. Der Text darf AUSSEN (12 von 104 Bildpunkten) in den Seitenrand ragen.
    Koordinaten als Anteil 0 bis 1 der Zeichnung."""
    namen = {b["name"] for b in modell.bones}
    if bone not in namen:
        raise SystemExit(f"Randnotiz: Bone '{bone}' fehlt, vorhanden: {sorted(namen)}")
    ziel = {bone}
    if not any(w[0] == bone for w in modell.wuerfel):
        neu = True
        while neu:
            neu = {b["name"] for b in modell.bones if b.get("parent") in ziel} - ziel
            ziel |= neu
    liste, grenzen = modelle.flaechen(modell, yaw=yaw, pitch=-14)
    alle, offen = modell.wuerfel, modell.offen
    try:
        modell.wuerfel, modell.offen = zip(*((w, o) for w, o in zip(alle, offen) if w[0] in ziel))
        teil, _ = modelle.flaechen(modell, yaw=yaw, pitch=-14)
    finally:
        modell.wuerfel, modell.offen = alle, offen

    def schluessel(welt):
        return tuple(round(k, 5) for p in welt for k in p)

    eigene = {schluessel(f[1]) for f in teil}
    nummern = {nr + 1 for nr, f in enumerate(liste) if schluessel(f[1]) in eigene}
    rand = int(gross * 0.08)
    ids = modelle.rendere(liste, grenzen, modell.textur, gross, gross, gross - 2 * rand, gross - 2 * rand, gross / 2, ids=True)
    ip = ids.load()
    punkte = [(x, y) for x in range(gross) for y in range(gross) if ip[x, y][3] and ip[x, y][0] + 256 * ip[x, y][1] in nummern]
    if not punkte:
        raise SystemExit(f"Randnotiz: Bone '{bone}' ist in der Zeichnung nicht zu sehen")
    mx = sum(p[0] for p in punkte) / len(punkte)
    my = sum(p[1] for p in punkte) / len(punkte)
    px, py = min(punkte, key=lambda p: (p[0] - mx) ** 2 + (p[1] - my) ** 2)
    ax, ay = px / gross, py / gross

    ap = bild.getchannel("A").load()
    n = bild.size[0]
    breite, hoehe, aus = int(n * 0.55), int(n * 0.2), round(n * AUSSEN / 104)

    def tinte(x0, y0):
        return sum(ap[x, y] for x in range(max(0, x0), min(n, x0 + breite)) for y in range(y0, y0 + hoehe)) / (breite * hoehe * 255)

    ecken = {}
    for v, y0 in (("o", 0), ("m", (n - hoehe) // 2), ("u", n - hoehe)):
        ecken[v + "l"] = (-aus, y0)
        ecken[v + "r"] = (n - breite + aus, y0)
    beste = min(ecken, key=lambda e: (round(tinte(*ecken[e]), 2),
                                      ((ecken[e][0] + breite / 2) / n - ax) ** 2 + ((ecken[e][1] + hoehe / 2) / n - ay) ** 2))
    return {"x": round(ax, 3), "y": round(ay, 3), "ecke": beste}


# ---------------------------------------------------------------- Buch

def buch():
    rnd = random.Random(7)
    img = Image.new("RGBA", (512, 256), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    # Einband
    d.rounded_rectangle([0, 0, BUCH_B - 1, BUCH_H - 1], radius=8, fill=(74, 46, 28, 255), outline=(44, 27, 16, 255), width=2)
    d.rounded_rectangle([3, 3, BUCH_B - 4, BUCH_H - 4], radius=6, outline=(98, 64, 40, 255), width=1)
    # Seitenschnitt unten (Papierstapel)
    for i, c in enumerate([(160, 136, 96), (184, 160, 118), (170, 146, 106)]):
        d.rectangle([10, 198 + i, BUCH_B - 11, 198 + i], fill=c + (255,))
    # Papier
    papier = Image.new("RGBA", (BUCH_B, BUCH_H), (0, 0, 0, 0))
    pp = papier.load()
    seiten = [(10, 7, 163, 197), (167, 7, 320, 197)]
    for (x1, y1, x2, y2) in seiten:
        for x in range(x1, x2 + 1):
            for y in range(y1, y2 + 1):
                # Abstand zum Rand (aussen dunkler) und zum Falz (Schatten)
                rx = min(x - x1, x2 - x) / 14
                ry = min(y - y1, y2 - y) / 12
                rand = min(1.0, rx, ry)
                falz = abs(x - (BUCH_B / 2)) / 18
                schatten = min(1.0, falz)
                f = 0.84 + 0.16 * rand
                f *= 0.8 + 0.2 * schatten
                pp[x, y] = (int(222 * f), int(204 * f), int(160 * f), 255)
    # Stockflecken: wenige, weich
    flecken = Image.new("RGBA", (BUCH_B, BUCH_H), (0, 0, 0, 0))
    fd = ImageDraw.Draw(flecken)
    for _ in range(14):
        sx, sy, x1, y1, x2, y2 = None, None, *seiten[rnd.randrange(2)]
        r = rnd.uniform(2, 6)
        sx, sy = rnd.uniform(x1 + 6, x2 - 6), rnd.uniform(y1 + 6, y2 - 6)
        fd.ellipse([sx - r, sy - r, sx + r, sy + r], fill=(150, 108, 60, rnd.randint(18, 34)))
    flecken = flecken.filter(ImageFilter.GaussianBlur(2))
    papier.alpha_composite(flecken)
    img.alpha_composite(papier)
    # Falz
    d.line([(BUCH_B // 2, 7), (BUCH_B // 2, 197)], fill=(120, 92, 58, 255), width=1)
    # Lesebändchen
    bx = 311
    d.rectangle([bx, 0, bx + 4, 204], fill=(128, 34, 28, 255))
    d.line([(bx + 4, 0), (bx + 4, 204)], fill=(92, 22, 18, 255))
    d.polygon([(bx, 204), (bx + 4, 204), (bx + 4, 209), (bx + 2, 206), (bx, 209)], fill=(128, 34, 28, 255))
    return img


def item_symbol():
    """16 x 16: kleines Notizbuch mit Lederriemen und Lesebändchen."""
    p = {"a": (74, 46, 28), "b": (98, 64, 40), "c": (44, 27, 16), "s": (222, 204, 160), "r": (128, 34, 28), "g": (190, 160, 90)}
    raster = [
        "................",
        "..cccccccccc....",
        "..cbbbbbbbbacs..",
        "..cbaaaaaaaacs..",
        "..cbaaaaaaaacs..",
        "..cbaagggaaacs..",
        "..cbaagaaaaacs..",
        "..cbaaggaaaacs..",
        "..ccccccccccccc.",
        "..cbaaaaaaaacs..",
        "..cbaaaaaaaacs..",
        "..cbaaaaaaaacs..",
        "..cbaaaaaaaacs..",
        "..cccccccrccs...",
        ".........r......",
        "................"]
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    for y, z in enumerate(raster):
        for x, c in enumerate(z):
            if c in p:
                px[x, y] = p[c] + (255,)
    return img


# ---------------------------------------------------------------- Vorschau

def notiz_zeichnen(seite, ox, oy, groesse, notiz, text, blass, tinte):
    """Randnotiz in der Vorschau, aufgebaut wie im Spiel (BestiariumScreen.randnotiz): Schrift 0,7, Text hoechstens 55 %
    der Zeichnung breit, gepunkteter Strich zum Ziel. Consolas ersetzt die Minecraft-Schrift (6 Einheiten je Zeichen)."""
    f = groesse / 104
    try:
        schrift = ImageFont.truetype("consola.ttf", max(6, round(6 * 0.7 * f / 0.55)))
    except OSError:
        schrift = ImageFont.load_default()
    d = ImageDraw.Draw(seite)
    zeilen, zeile = [], ""
    for w in text.split():
        probe = (zeile + " " + w).strip()
        if zeile and d.textlength(probe, font=schrift) > groesse * 0.55:
            zeilen.append(zeile)
            zeile = w
        else:
            zeile = probe
    zeilen.append(zeile)
    hoch = 9 * 0.7 * f
    breite = max(d.textlength(z, font=schrift) for z in zeilen)
    rechts, lage = notiz["ecke"].endswith("r"), notiz["ecke"][0]
    aus = AUSSEN * f
    tx = ox + groesse + aus - breite if rechts else ox - aus
    ty = {"o": oy, "m": oy + (groesse - hoch * len(zeilen)) / 2, "u": oy + groesse - hoch * len(zeilen)}[lage]
    for i, z in enumerate(zeilen):
        lx = ox + groesse + aus - d.textlength(z, font=schrift) if rechts else ox - aus
        d.text((lx, ty + i * hoch), z, font=schrift, fill=blass)
    zx, zy = ox + notiz["x"] * groesse, oy + notiz["y"] * groesse
    if lage == "m":
        sx, sy = (tx - 2 * f, ty + hoch * len(zeilen) / 2) if rechts else (tx + breite + f, ty + hoch * len(zeilen) / 2)
    else:
        sx = max(tx, min(tx + breite, zx))
        sy = ty - 2 * f if lage == "u" else ty + hoch * len(zeilen) + f
    schritte = max(abs(zx - sx), abs(zy - sy)) / f
    i = 0
    while i < schritte - 2:
        px, py = sx + (zx - sx) * i / schritte, sy + (zy - sy) * i / schritte
        d.rectangle((px, py, px + f - 1, py + f - 1), fill=blass)
        i += 2
    d.rectangle((zx - f, zy - f, zx + f - 1, zy + f - 1), fill=tinte)


def vorschau(buchbild, zeichnungen, texte, notizen):
    os.makedirs(BILDER, exist_ok=True)
    try:
        f_titel = ImageFont.truetype("georgiab.ttf", 22)
        f_text = ImageFont.truetype("georgiai.ttf", 15)
        f_klein = ImageFont.truetype("georgia.ttf", 14)
    except OSError:
        f_titel = f_text = f_klein = ImageFont.load_default()
    s = 3
    # Doppelseite Moosbock, so wie sie im Spiel aufgebaut ist (Schrift im Spiel: Minecraft-Schrift)
    seite = buchbild.crop((0, 0, BUCH_B, BUCH_H)).resize((BUCH_B * s, BUCH_H * s), Image.NEAREST)
    z = zeichnungen["moosbock"].resize((104 * s, 104 * s), Image.NEAREST)
    lx, rx, oben = 22 * s, 176 * s, 16 * s
    seite.alpha_composite(z, (lx + (132 - 104) // 2 * s, oben + 4 * s))
    d = ImageDraw.Draw(seite)
    tinte, blass, rot = (62, 40, 20), (140, 112, 82), (122, 42, 24)
    notiz_zeichnen(seite, lx + (132 - 104) // 2 * s, oben + 4 * s, 104 * s, notizen["moosbock"], texte["moosbock.notiz"], blass, tinte)

    def absatz(text, x, y, schrift, farbe, breite=132 * s):
        woerter, zeile = text.split(), ""
        for w in woerter:
            probe = (zeile + " " + w).strip()
            if d.textlength(probe, font=schrift) > breite:
                d.text((x, y), zeile, font=schrift, fill=farbe)
                y += schrift.size + 5
                zeile = w
            else:
                zeile = probe
        if zeile:
            d.text((x, y), zeile, font=schrift, fill=farbe)
            y += schrift.size + 5
        return y

    d.text((lx, 8 * s), "Inhalt", font=f_klein, fill=tinte)
    d.text((rx, 9 * s), "Hufwild · Ring 1", font=f_klein, fill=blass)
    y = oben + 114 * s
    d.text((lx, y), texte["moosbock.art"] + " · erforscht", font=f_klein, fill=rot)
    d.text((lx, y + 11 * s), "Lebensraum", font=f_klein, fill=tinte)
    absatz(texte["moosbock.lebensraum"], lx, y + 20 * s, f_klein, tinte)
    d.text((rx, oben + 4 * s), "Moosbock", font=f_titel, fill=tinte)
    y = absatz(texte["moosbock.lore"], rx, oben + 22 * s, f_text, tinte) + 6 * s
    d.text((rx, y), "Nutzen", font=f_klein, fill=tinte)
    absatz(texte["moosbock.nutzen"], rx, y + 9 * s, f_klein, tinte)
    d.text(((176 + 66) * s - 14, (BUCH_H - 22) * s), "2 / 9", font=f_klein, fill=blass)
    seite.convert("RGB").save(os.path.join(BILDER, "doppelseite_moosbock.png"))

    # Familienseite Hufwild (Beispiel: alle drei Arten gefunden, Familie vollstaendig)
    seite = buchbild.crop((0, 0, BUCH_B, BUCH_H)).resize((BUCH_B * s, BUCH_H * s), Image.NEAREST)
    d = ImageDraw.Draw(seite)
    mitte = lx + 66 * s

    def zentriert(text, y, schrift, farbe):
        d.text((mitte - d.textlength(text, font=schrift) / 2, y), text, font=schrift, fill=farbe)

    d.text((lx, 8 * s), "Inhalt", font=f_klein, fill=tinte)
    zentriert(texte["@klasse.fremde.saeuger"], oben + 6 * s, f_klein, blass)
    zentriert(texte["@familie.fremde.hufwild"], oben + 16 * s, f_titel, tinte)
    zentriert("Silvungulidae", oben + 33 * s, f_text, rot)
    d.line((mitte - 40 * s, oben + 45 * s, mitte + 40 * s, oben + 45 * s), fill=blass, width=2)
    absatz(texte["@familie.fremde.hufwild.lore"], lx, oben + 52 * s, f_text, tinte)
    sx, sy, r = lx + 110 * s, (184 - 26) * s, 13 * s
    d.ellipse((sx - r, sy - r, sx + r, sy + r), fill=rot, outline=(106, 34, 20), width=4)
    d.text((sx - d.textlength("Vollständig", font=f_klein) / 2, sy - 8), "Vollständig", font=f_klein, fill=(232, 201, 160))
    d.text((rx, oben + 4 * s), "Arten", font=f_titel, fill=tinte)
    d.text((rx + 120 * s, oben + 6 * s), "3/3", font=f_klein, fill=blass)
    y = oben + 20 * s
    for name, einr, zusatz, farbe in (("Moosbock", 0, "", tinte), ("Silberbock", 0, "selten", tinte), ("Mondhirsch", 0, "Legende", tinte)):
        d.text((rx + einr * s, y), name, font=f_klein, fill=farbe)
        if zusatz:
            d.text((rx + 132 * s - d.textlength(zusatz, font=f_klein), y), zusatz, font=f_klein, fill=blass)
        y += 10 * s
    seite.convert("RGB").save(os.path.join(BILDER, "doppelseite_hufwild.png"))

    # Alle Zeichnungen auf Papier
    n = len(zeichnungen)
    spalten = min(n, 6)
    zeilen = (n + spalten - 1) // spalten
    blatt = Image.new("RGBA", (spalten * 270 + 30, zeilen * 320 + 10), (222, 204, 160, 255))
    bd = ImageDraw.Draw(blatt)
    for i, (name, bild) in enumerate(zeichnungen.items()):
        x, y = 20 + (i % spalten) * 270, 14 + (i // spalten) * 320
        blatt.alpha_composite(bild.resize((256, 256), Image.NEAREST), (x, y))
        bd.text((x + 4, y + 270), name, font=f_titel, fill=tinte)
    blatt.convert("RGB").save(os.path.join(BILDER, "zeichnungen.png"))

    # Alle Zeichnungen mit Randnotiz, so gross wie im Spiel mal 2, mit Seitenrand fuer die Notizen
    blatt = Image.new("RGBA", (spalten * 270 + 30, zeilen * 300 + 10), (222, 204, 160, 255))
    bd = ImageDraw.Draw(blatt)
    for i, (name, bild) in enumerate(zeichnungen.items()):
        x, y = 30 + (i % spalten) * 270, 14 + (i // spalten) * 300
        blatt.alpha_composite(bild.resize((210, 210), Image.LANCZOS), (x, y))
        if name in notizen and name + ".notiz" in texte:
            notiz_zeichnen(blatt, x, y, 210, notizen[name], texte[name + ".notiz"], (140, 112, 82), (62, 40, 20))
        bd.text((x + 4, y + 240), name, font=f_klein, fill=(122, 42, 24))
    blatt.convert("RGB").save(os.path.join(BILDER, "randnotizen.png"))


def main():
    os.makedirs(os.path.join(GUI, "bestiarium"), exist_ok=True)
    zeichnungen, nur = {}, set(sys.argv[1:])
    for name, (fn, yaw) in WESEN.items():
        datei = os.path.join(GUI, "bestiarium", name + ".png")
        if nur and name not in nur and os.path.isfile(datei):
            zeichnungen[name] = Image.open(datei).convert("RGBA")
            continue
        m = fn()
        m.baue()
        bild = zeichnung(m, yaw)
        bild.save(datei)
        zeichnungen[name] = bild
        print(name)
    notizen_datei = os.path.join(ASSETS, "bestiarium", "notizen.json")
    os.makedirs(os.path.dirname(notizen_datei), exist_ok=True)
    notizen = {}
    for name, bone in NOTIZEN.items():
        fn, yaw = WESEN[name]
        m = fn()
        m.baue()
        notizen[name] = anker(m, yaw, bone, zeichnungen[name])
    with open(notizen_datei, "w", encoding="utf-8", newline="\n") as f:
        json.dump(notizen, f, indent=1, sort_keys=True)
        f.write("\n")
    buchbild = buch()
    buchbild.save(os.path.join(GUI, "bestiarium.png"))
    item_symbol().save(os.path.join(ASSETS, "textures", "item", "bestiarium.png"))
    with open(os.path.join(ASSETS, "models", "item", "bestiarium.json"), "w", encoding="utf-8") as f:
        json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": "fremde:item/bestiarium"}}, f, indent=2)
    with open(os.path.join(ASSETS, "lang", "de_de.json"), encoding="utf-8") as f:
        lang = json.load(f)
    texte = {k[len("bestiarium.fremde."):]: v for k, v in lang.items() if k.startswith("bestiarium.fremde.")}
    texte.update({"@" + k: v for k, v in lang.items() if k.startswith(("familie.", "klasse."))})
    vorschau(buchbild, zeichnungen, texte, notizen)


if __name__ == "__main__":
    main()
