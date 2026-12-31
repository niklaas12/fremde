"""Suendenbruch: die Arena des Suendenbocks (docs/fremde/16-welle10b-nether.md, Abschnitt 5).

Schreibt data/fremde/structure/suendenbruch.nbt und ein Schnittbild nach bilder/. Aufruf: python werkzeuge/gen.py bruch

Koordinaten im Entwurf: x 0 bis 40, z 0 (Eingang) bis 48 (Bock), begehbare Ebenen y = 0 (Sohle), 6 (Absatz), 12 (Kante). Die Vorlage liegt
um VERSATZ verschoben. Die Stellen, die das Spiel kennt (Schale, Bock, Kanzel, Rampen), stehen in fuerst/Bruch.java: Beides zusammen aendern,
ein Test vergleicht sie.
"""
import gzip
import os
import random
import struct

from PIL import Image, ImageDraw

HIER = os.path.dirname(os.path.abspath(__file__))
ZIEL = os.path.join(HIER, "..", "src", "main", "resources", "data", "fremde", "structure", "suendenbruch.nbt")
BILD = os.path.join(HIER, "..", "..", "bilder", "suendenbruch.png")
BREITE, TIEFE, HOEHE = 41, 49, 23
VERSATZ = (2, 3, 6)
GROESSE = (BREITE + 4, HOEHE + 5, TIEFE + 8)
Z = random.Random(5150)
B = {}

LUFT = ("minecraft:air", ())


def b(name, **werte):
    return ("minecraft:" + name if ":" not in name else name, tuple(sorted((k, str(v).lower()) for k, v in werte.items())))


def setze(x, y, z, block):
    B[x, y, z] = block


def fels(x, y, z):
    """Gewachsener Fels in Baenken, wie im Steinbruch: jede Bank hat ihren Ton, dazu Bruchstellen."""
    r = Z.random()
    bank = (y + 40) // 4 % 3
    if r < 0.05:
        return b("magma_block") if y > 0 and Z.random() < 0.2 else b("gilded_blackstone") if Z.random() < 0.12 else b("netherrack")
    if bank == 0:
        return b("smooth_basalt") if r < 0.85 else b("blackstone")
    if bank == 1:
        return b("blackstone") if r < 0.85 else b("basalt", axis="y")
    return b("basalt", axis="y") if r < 0.8 else b("smooth_basalt")


def boden():
    r = Z.random()
    return b("blackstone") if r < 0.62 else b("smooth_basalt") if r < 0.8 else b("cracked_polished_blackstone_bricks") if r < 0.93 else b("gravel")


def kante():
    """Behauene Raender: Hier steht man, dahinter geht es hinunter."""
    return b("polished_blackstone_bricks") if Z.random() < 0.7 else b("cracked_polished_blackstone_bricks")


def masse(x0, x1, z0, z1, oben):
    """Stehen gelassener Fels, begehbar auf Hoehe oben."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            for y in range(0, oben):
                setze(x, y, z, fels(x, y, z) if y < oben - 1 else boden())


def rampe(x0, x1, z0, z1, oben, richtung):
    """Treppe, sechs Stufen. richtung = wohin es hinauf geht."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            n = {"south": z1 - z, "north": z - z0, "west": x - x0, "east": x1 - x}[richtung]
            y = oben - 1 - n
            for h in range(oben - 6, y):
                setze(x, h, z, fels(x, h, z))
            setze(x, y, z, b("polished_blackstone_brick_stairs", facing=richtung, half="bottom", shape="straight", waterlogged=False))


def bruecke(x0, x1, z0, z1, oben):
    """Bohlen auf Balken, mit steinernen Raendern."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            rand = z in (z0, z1)
            setze(x, oben - 1, z, kante() if rand else b("crimson_planks"))
            if rand:
                setze(x, oben - 2, z, b("stripped_crimson_stem", axis="x"))


def pfeiler(x0, x1, z0, z1, unten, oben, bruch=False):
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            hoch = oben - (Z.randint(0, 3) if bruch else 0)
            for y in range(unten, hoch):
                ring = (y - unten) % 5 == 0 or not bruch and y == oben - 1
                setze(x, y, z, kante() if ring else b("polished_basalt", axis="y") if Z.random() < 0.75 else b("basalt", axis="y"))


def laterne(x, y, z, kette):
    """Haengt an kette Kettengliedern. y ist die Hoehe des Blocks, an dem sie haengt."""
    for i in range(1, kette + 1):
        setze(x, y - i, z, b("chain", axis="y", waterlogged=False))
    setze(x, y - kette - 1, z, b("soul_lantern", hanging=True, waterlogged=False))


def baue():
    # Huelle: innere Lage immer dicht (Lava bleibt draussen), aeussere mit Luecken, damit der Kasten von aussen nicht glatt ist
    for x in range(-2, BREITE + 2):
        for z in range(-2, TIEFE + 2):
            for y in range(-3, HOEHE + 2):
                innen = 0 <= x < BREITE and 0 <= z < TIEFE and 0 <= y < HOEHE
                dicht = -1 <= x <= BREITE and -1 <= z <= TIEFE and -2 <= y <= HOEHE
                if innen:
                    setze(x, y, z, LUFT)
                elif dicht or Z.random() < 0.6:
                    setze(x, y, z, boden() if y == -1 and 0 <= x < BREITE and 0 <= z < TIEFE else fels(x, y, z))
    # Zerklueftete Decke: Platten haengen verschieden tief
    for px in range(0, BREITE, 5):
        for pz in range(0, TIEFE, 6):
            t = Z.choice((0, 0, 1, 1, 2, 3))
            for x in range(px, min(px + 5, BREITE)):
                for z in range(pz, min(pz + 6, TIEFE)):
                    for y in range(HOEHE - t, HOEHE):
                        setze(x, y, z, fels(x, y, z))
    # Kante (12): Eingang im Norden (kleines z), Streifen im Westen
    masse(0, 40, 0, 8, 12)
    masse(0, 7, 9, 30, 12)
    # Galerie im Westen auf Hoehe des Absatzes
    for x in range(3, 8):
        for z in range(12, 25):
            for y in range(6, 11):
                setze(x, y, z, LUFT)
    for z in (13, 16):
        for y in range(6, 11):
            setze(7, y, z, b("polished_basalt", axis="y"))
    # Absatz (6): Osten und Suedwesten
    masse(32, 40, 15, 21, 6)
    masse(0, 9, 37, 48, 6)
    rampe(35, 40, 9, 14, 12, "north")
    for x in range(35, 41):
        for z in range(9, 15):
            for y in range(0, 6):
                setze(x, y, z, fels(x, y, z))
    rampe(35, 40, 22, 27, 6, "north")
    rampe(0, 5, 31, 36, 12, "north")
    for x in range(0, 6):
        for z in range(31, 37):
            for y in range(0, 6):
                setze(x, y, z, fels(x, y, z))
    rampe(8, 13, 21, 24, 6, "west")
    rampe(10, 15, 43, 47, 6, "west")
    # Bruecken und Kanzel
    bruecke(8, 31, 17, 20, 6)
    bruecke(8, 31, 25, 28, 12)
    for x in range(32, 41):
        for z in range(22, 33):
            setze(x, 10, z, b("stripped_crimson_stem", axis="x") if z % 4 == 2 else b("smooth_basalt"))
            setze(x, 11, z, kante() if x == 32 or z in (22, 32) else boden())
    pfeiler(32, 33, 31, 32, 0, 10)
    pfeiler(39, 40, 31, 32, 0, 10)
    pfeiler(32, 33, 22, 23, 0, 10)
    # Traeger und Deckung
    pfeiler(13, 14, 25, 28, 0, 10)
    pfeiler(26, 27, 25, 28, 0, 10)
    pfeiler(21, 22, 17, 20, 0, 4)
    pfeiler(12, 14, 33, 35, 0, HOEHE)
    pfeiler(27, 29, 34, 36, 0, 8, True)
    pfeiler(25, 27, 11, 13, 0, 5, True)
    pfeiler(13, 15, 11, 13, 0, HOEHE)
    # Einsturz im Suedosten: Schutt in Stufen bis fast unter die Kante
    for x in range(30, 41):
        for z in range(37, 49):
            d = (40 - x) + (48 - z)
            hoch = max(0, 8 - d // 2 - (1 if Z.random() < 0.25 else 0))
            for y in range(hoch):
                r = Z.random()
                setze(x, y, z, b("cobbled_deepslate") if r < 0.3 else b("blackstone") if r < 0.65 else b("basalt", axis=Z.choice("xyz")) if r < 0.85 else b("gravel") if y < hoch - 1 else b("netherrack"))
    for i in range(7):
        setze(32 + i, 6 - i // 2 if i < 4 else 7, 43, b("basalt", axis="x"))
    # Behauene Raender der Kante und der Absaetze
    for x in range(8, 35):
        setze(x, 11, 8, kante())
    for z in range(9, 31):
        setze(7, 11, z, kante())
    for z in range(15, 22):
        setze(32, 5, z, kante())
    for z in range(37, 49):
        setze(9, 5, z, kante())
    # Eingang: Gang durch die Huelle und ein Vorplatz davor
    for x in range(17, 24):
        for z in range(-6, 0):
            for y in range(11, 18):
                rand = x in (17, 23) or y == 17
                if y == 11:
                    setze(x, y, z, kante())
                elif not rand:
                    setze(x, y, z, LUFT)
                elif z >= -3:
                    setze(x, y, z, b("polished_blackstone_bricks") if y < 17 else b("chiseled_polished_blackstone"))
    for x in (18, 22):
        laterne(x, 17, -1, 0)
    # Kran auf der Kante: Ausleger ueber der Sohle, daran ein Block
    for y in range(12, 18):
        setze(27, y, 4, b("stripped_crimson_stem", axis="y"))
    for z in range(4, 13):
        setze(27, 18, z, b("stripped_crimson_stem", axis="z"))
    for y in range(12, 18):
        setze(27, y, 12, b("chain", axis="y", waterlogged=False))
    for x in (26, 27, 28):
        for z in (11, 12, 13):
            setze(x, 11, z, b("polished_blackstone"))
            setze(x, 10, z, b("polished_blackstone"))
    # Platz des Bocks: ausgemeisseltes Viereck, Schale davor, vier Ketten von der Decke
    for x in range(15, 27):
        for z in range(37, 46):
            if x in (15, 26) or z in (37, 45):
                setze(x, -1, z, b("chiseled_polished_blackstone") if (x + z) % 3 == 0 else b("polished_blackstone_bricks"))
    for x in (19, 20, 21):
        for z in (33, 34, 35):
            setze(x, -1, z, b("polished_blackstone"))
    setze(20, 0, 34, b("fremde:bussschale", zustand="schlaf"))
    # Licht
    for x, z, k in ((20, 40, 6), (10, 40, 4), (20, 30, 3), (30, 40, 5), (20, 14, 5), (10, 14, 4), (31, 12, 4), (24, 23, 3), (35, 18, 4)):
        y = HOEHE
        while B[x, y - 1, z] != LUFT:
            y -= 1
        laterne(x, y, z, k)
    for x, y, z in ((5, 11, 14), (5, 11, 19), (36, 10, 24), (36, 10, 30), (18, 10, 26), (23, 10, 27), (12, 4, 18), (28, 4, 19)):
        laterne(x, y, z, 0)
    for x, y, z in ((2, 12, 2), (38, 12, 2), (2, 12, 28), (38, 12, 30), (2, 6, 46), (39, 6, 16), (10, 12, 2), (31, 12, 2)):
        setze(x, y, z, b("polished_blackstone_wall", up=True, north="none", south="none", east="none", west="none", waterlogged=False))
        setze(x, y + 1, z, b("soul_lantern", hanging=False, waterlogged=False))


# ---------------------------------------------------------------- NBT

def tag(wert):
    """(Art, Bytes) fuer die wenigen Arten, die eine Vorlage braucht."""
    if isinstance(wert, int):
        return 3, struct.pack(">i", wert)
    if isinstance(wert, str):
        roh = wert.encode("utf-8")
        return 8, struct.pack(">H", len(roh)) + roh
    if isinstance(wert, dict):
        return 10, b"".join(struct.pack(">b", a) + struct.pack(">H", len(k)) + k.encode() + r for k, (a, r) in ((k, tag(v)) for k, v in wert.items())) + b"\0"
    teile = [tag(w) for w in wert]
    return 9, struct.pack(">bi", teile[0][0] if teile else 0, len(teile)) + b"".join(t[1] for t in teile)


def schreibe():
    palette, nummer, bloecke = [], {}, []
    for (x, y, z), block in sorted(B.items(), key=lambda e: (e[0][1], e[0][2], e[0][0])):
        if block not in nummer:
            nummer[block] = len(palette)
            palette.append({"Name": block[0], **({"Properties": dict(block[1])} if block[1] else {})})
        bloecke.append({"pos": [x + VERSATZ[0], y + VERSATZ[1], z + VERSATZ[2]], "state": nummer[block]})
        assert all(0 <= p < g for p, g in zip(bloecke[-1]["pos"], GROESSE)), (x, y, z)
    wurzel = {"DataVersion": 3955, "size": list(GROESSE), "palette": palette, "blocks": bloecke, "entities": []}
    os.makedirs(os.path.dirname(ZIEL), exist_ok=True)
    daten = gzip.compress(b"\x0a\0\0" + tag(wurzel)[1], mtime=0)
    with open(ZIEL, "wb") as f:
        f.write(daten)
    print(f"suendenbruch.nbt: {len(bloecke)} Bloecke, {len(palette)} Arten, {len(daten) // 1024} KB")


# ---------------------------------------------------------------- Bild

FARBEN = {"smooth_basalt": "#48484e", "basalt": "#55555c", "polished_basalt": "#6a6a70", "blackstone": "#2e2830", "polished_blackstone": "#3a3542", "gilded_blackstone": "#6a5030",
          "polished_blackstone_bricks": "#4a4452", "cracked_polished_blackstone_bricks": "#423c48", "chiseled_polished_blackstone": "#5a5464", "polished_blackstone_brick_stairs": "#7a7288",
          "gravel": "#6e6866", "netherrack": "#6a2a2a", "magma_block": "#d8601a", "crimson_planks": "#7e3a56", "stripped_crimson_stem": "#8e3a5e", "cobbled_deepslate": "#4e4e54",
          "chain": "#7a7a88", "soul_lantern": "#7af0f0", "bussschale": "#ffb040", "polished_blackstone_wall": "#5a5464"}


def bild(s=9):
    def farbe(block, f):
        h = FARBEN[block[0].split(":")[1]]
        return tuple(min(255, int(int(h[i:i + 2], 16) * f)) for i in (1, 3, 5))
    zeigt = {p: v for p, v in B.items() if v != LUFT and p[1] < HOEHE - 4 and 0 <= p[0] < BREITE + 1 and -6 <= p[2] < TIEFE + 1 and p[1] >= -1}
    breit = (BREITE + TIEFE + 10) * s
    im = Image.new("RGB", (breit, int((BREITE + TIEFE + 10) * s / 2 + 24 * s)), "#14161c")
    d = ImageDraw.Draw(im)
    # Blick von Westen oben: x waechst nach rechts oben, z nach rechts unten. Die Westwand (x < 0) und die Decke fehlen
    def punkt(x, y, z):
        return ((TIEFE - z + x) * s + 2 * s, (x + z) * s / 2 * 1.0 + (20 - y) * s)
    for (x, y, z), v in sorted(zeigt.items(), key=lambda e: (e[0][0] + e[0][2], e[0][1])):
        if x >= BREITE or z >= TIEFE:
            continue
        name = v[0].split(":")[1]
        o = [punkt(x, y + 1, z), punkt(x + 1, y + 1, z), punkt(x + 1, y + 1, z + 1), punkt(x, y + 1, z + 1)]
        u = [punkt(x, y, z + 1), punkt(x + 1, y, z + 1), punkt(x + 1, y, z)]
        ebene = 1.0 + 0.055 * max(0, y)
        if name in ("chain", "soul_lantern"):
            cx, cy = punkt(x + 0.5, y + 0.5, z + 0.5)
            r = 1.5 if name == "chain" else 3.5
            d.ellipse((cx - r, cy - r, cx + r, cy + r), fill=farbe(v, 1))
            continue
        if zeigt.get((x, y + 1, z)) is None or zeigt[x, y + 1, z][0].endswith(("chain", "lantern")):
            d.polygon(o, fill=farbe(v, 1.25 * ebene))
        d.polygon([o[3], o[2], u[1], u[0]], fill=farbe(v, 0.85 * ebene))
        d.polygon([o[1], o[2], u[1], u[2]], fill=farbe(v, 0.65 * ebene))
    im.save(BILD)


if __name__ == "__main__":
    baue()
    schreibe()
    bild()
