"""Die unfertige Stadt: die Arena des Letzten Erbauers (docs/fremde/20-letzter-erbauer.md).

Schreibt data/fremde/structure/unfertige_stadt.nbt (der Bauplatz) und letzter_bau.nbt (die Stadt, die nach dem Sieg einmal fertig dasteht), dazu
Bilder nach bilder/. Aufruf: python werkzeuge/gen.py bauplatz

Koordinaten im Entwurf: x 0 bis 46, z 0 (Eingang) bis 56 (Podest), begehbare Ebenen y = 0 (Keller), 7 (Bauplatz), 13 (Geruest). Die Vorlage liegt
um VERSATZ verschoben. Die Stellen, die das Spiel kennt (Grundstein, Platz, Feld), stehen in fuerst/Bauplatz.java: Beides zusammen aendern, ein
Test vergleicht sie.
"""
import gzip
import os
import random
import struct

from PIL import Image, ImageDraw

from bruch import LUFT, b, tag

HIER = os.path.dirname(os.path.abspath(__file__))
ORDNER = os.path.join(HIER, "..", "src", "main", "resources", "data", "fremde", "structure")
BILDER = os.path.join(HIER, "..", "..", "bilder")
BREITE, TIEFE, HOEHE = 47, 57, 32
VERSATZ = (1, 12, 7)
GROESSE = (BREITE + 2, HOEHE + 12, TIEFE + 8)
# Das Feld, auf dem er baut: 7 x 7 Parzellen zu je 5 x 5 Platten
FX, FZ, FELD, PARZELLE = 6, 12, 35, 5
Z = random.Random(1017)
B = {}


def setze(x, y, z, block):
    B[x, y, z] = block


def ziegel(x=0, y=0, z=0):
    r = Z.random()
    return b("end_stone_bricks") if r < 0.9 else b("end_stone")


def masse(x0, x1, z0, z1, unten, oben, decke=ziegel):
    """Gefuellt von unten bis knapp unter die begehbare Hoehe oben."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            for y in range(unten, oben):
                setze(x, y, z, decke() if y == oben - 1 else ziegel() if x in (x0, x1) or z in (z0, z1) else b("end_stone"))


def leer(x0, x1, z0, z1, y0, y1):
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            for y in range(y0, y1 + 1):
                setze(x, y, z, LUFT)


def treppe(x0, x1, z0, z1, unten, richtung, art="end_stone_brick_stairs"):
    """Je Feld eine Stufe, richtung = wohin es hinauf geht. Ueber den Stufen bleibt es frei."""
    for z in range(z0, z1 + 1):
        y = unten + (z1 - z if richtung == "north" else z - z0)
        for x in range(x0, x1 + 1):
            for h in range(unten, y):
                setze(x, h, z, ziegel())
            setze(x, y, z, b(art, facing=richtung, half="bottom", shape="straight", waterlogged=False))


def pfeiler(x, z, unten, oben, krone=True):
    for y in range(unten, oben):
        setze(x, y, z, b("purpur_block") if krone and y == oben - 1 else b("purpur_pillar", axis="y"))


def holz(x0, x1, y0, y1, z0, z1):
    achse = "x" if x1 > x0 else "z" if z1 > z0 else "y"
    for x in range(x0, x1 + 1):
        for y in range(y0, y1 + 1):
            for z in range(z0, z1 + 1):
                setze(x, y, z, b("stripped_birch_log", axis=achse))


def stab(x, y, z, facing="up"):
    setze(x, y, z, b("end_rod", facing=facing))


def stapel(x, z, y, breit, tief, hoch, block):
    """Baumaterial, oben schon angebrochen."""
    for dx in range(breit):
        for dz in range(tief):
            for dy in range(hoch):
                if dy < hoch - 1 or Z.random() < 0.55:
                    setze(x + dx, y + dy, z + dz, block)


def baue():
    # Alles frei
    leer(0, BREITE - 1, 0, TIEFE - 1, 0, HOEHE - 1)
    # Der Fels darunter laeuft nach unten ungleich zu
    for x in range(-1, BREITE + 1):
        for z in range(-1, TIEFE + 1):
            rand = min(x + 1, BREITE - x, z + 1, TIEFE - z)
            dick = min(11, 2 + int(rand * 0.55) + (x * 7 + z * 13 + (x // 4) * (z // 5)) % 3)
            for y in range(-dick - 1, 0):
                setze(x, y, z, b("end_stone"))
            setze(x, -1, z, b("end_stone_bricks") if Z.random() < 0.55 else b("end_stone"))
    # Sockel rund um den Keller
    masse(0, 46, 0, 11, 0, 7)
    masse(0, 46, 47, 56, 0, 7)
    masse(0, 5, 12, 46, 0, 7)
    masse(41, 46, 12, 46, 0, 7)
    # Keller: Stuempfe alter Mauern, Schutt, Licht im Boden
    for x in range(FX, FX + FELD):
        for z in range(FZ, FZ + FELD):
            setze(x, 6, z, b("fremde:bauplatte", zustand="fest"))
    for x, z, n, quer in ((11, 17, 6, True), (30, 20, 7, False), (16, 30, 5, False), (24, 38, 8, True), (34, 40, 4, False), (10, 41, 5, True), (22, 24, 4, True)):
        for i in range(n):
            for y in range(max(1, 3 - (i * 2 + x) % 4)):
                setze(x + (i if quer else 0), y, z + (0 if quer else i), ziegel())
    for x in range(8, 40, 8):
        for z in range(15, 46, 9):
            setze(x, -1, z, b("pearlescent_froglight", axis="y"))
    # Hinauf aus dem Keller: im Westen nach Norden, im Osten nach Sueden
    leer(1, 4, 14, 20, 0, 12)
    treppe(1, 4, 14, 20, 0, "north")
    leer(1, 5, 21, 23, 0, 4)
    leer(42, 45, 38, 44, 0, 12)
    treppe(42, 45, 38, 44, 0, "south")
    leer(41, 45, 35, 37, 0, 4)
    # Umfassung: ungleich hoch, mit Fenstern aus Glas und Pfeilern davor
    def mauer(x, z, hoch, n):
        for y in range(0, hoch):
            fenster = n % 6 in (2, 3) and y in (9, 10, 11) and hoch > 13
            setze(x, y, z, b("magenta_stained_glass") if fenster else b("purpur_block") if y == 7 or n % 6 == 5 and y > 7 and y % 5 == 0 else ziegel())
    west = [14, 17, 18, 21, 19, 22, 20, 17, 21, 18, 15]
    ost = [16, 19, 21, 18, 17, 12, 11, 13, 12, 11, 14]
    for z in range(-1, TIEFE + 1):
        n = min(10, max(0, z) // 6)
        mauer(-1, z, west[n] + (z * 5) % 2, z)
        mauer(BREITE, z, ost[n] + (z * 3) % 2, z)
    for x in range(-1, BREITE + 1):
        mauer(x, -1, [13, 15, 12, 17, 19, 16, 12, 11][min(7, max(0, x) // 6)] + (x * 5) % 2, x)
        mauer(x, TIEFE, [14, 16, 20, 23, 23, 21, 17, 12][min(7, max(0, x) // 6)] + (x * 7) % 2, x)
    # Eingang: hohes Tor mit Vorplatz
    for z in range(-7, 0):
        for x in range(18, 29):
            for y in range(5 if z < -3 else 2, 7):
                setze(x, y, z, ziegel() if y == 6 else b("end_stone"))
            for y in range(7, 15):
                setze(x, y, z, LUFT)
    for x in (18, 19, 27, 28):
        for y in range(7, 17):
            setze(x, y, -1, b("purpur_pillar", axis="y") if y < 16 else b("purpur_block"))
    for x in range(20, 27):
        setze(x, 15, -1, b("purpur_block"))
        setze(x, 16, -1, ziegel())
        if x in (20, 26):
            setze(x, 14, -1, b("purpur_stairs", facing="west" if x == 20 else "east", half="top", shape="straight", waterlogged=False))
        else:
            setze(x, 14, -1, LUFT)
    for x in (18, 28):
        setze(x, 7, -6, b("end_stone_brick_wall", up=True, north="none", south="none", east="none", west="none", waterlogged=False))
        stab(x, 8, -6)
    # Bodenmuster der Terrasse: eine Bahn vom Tor zum Feld
    for z in range(0, 12):
        for x in range(20, 27):
            if x in (20, 26) or z == 11:
                setze(x, 6, z, b("purpur_block"))
    # Geruest im Westen (13): Gang auf Pfeilern, hinauf geht es hinten
    for z in range(22, 47):
        for x in range(0, 6):
            setze(x, 12, z, b("purpur_block") if x == 5 else ziegel())
    for z in (22, 28, 34, 40, 46):
        pfeiler(5, z, 7, 12, False)
    treppe(1, 4, 47, 52, 7, "north")
    for z in (22, 23):
        for x in (0, 3, 4):
            setze(x, 12, z, LUFT)
    # Geruest im Osten (13): vorn hinauf, hinten noch nicht fertig, dort nur Bohlen auf Stangen
    for z in range(12, 31):
        for x in range(41, 47):
            setze(x, 12, z, b("purpur_block") if x == 41 else ziegel())
    for z in (12, 18, 24, 30):
        pfeiler(41, z, 7, 12, False)
    treppe(42, 45, 6, 11, 7, "south")
    for z in range(31, 37):
        for x in range(42, 46):
            if (x * 3 + z * 5) % 7:
                setze(x, 12, z, b("birch_planks"))
    for x in (42, 45):
        for z in (33, 36):
            for y in range(7, 12):
                setze(x, y, z, b("birch_fence", north=False, south=False, east=False, west=False, waterlogged=False))
    # Podest im Sueden: drei Stufen, dahinter das grosse Fenster, rechts schon wieder abgetragen
    masse(15, 31, 50, 56, 7, 10)
    for i, z in enumerate((47, 48, 49)):
        for x in range(15, 32):
            for y in range(7, 7 + i):
                setze(x, y, z, ziegel())
            setze(x, 7 + i, z, b("purpur_stairs", facing="south", half="bottom", shape="straight", waterlogged=False))
    for x0, hoch in ((12, 30), (30, 24)):
        for x in range(x0, x0 + 5):
            for z in (54, 55, 56):
                h = hoch - ((x * 5 + z * 3) % 4 if hoch < 30 else (x + z) % 2)
                for y in range(7, h):
                    ecke = x in (x0, x0 + 4)
                    setze(x, y, z, b("purpur_pillar", axis="y") if ecke and z == 54 else b("purpur_block") if y % 6 == 0 else ziegel())
    for x in range(17, 30):
        m = abs(x - 23)
        bogen = 25 - m * 5 // 4
        for y in range(10, 28 - (max(0, x - 23) * 3 // 4)):
            if y < 12 or y > bogen or m == 6:
                setze(x, y, 56, b("purpur_block") if y in (11, bogen + 1) else ziegel())
            else:
                setze(x, y, 56, b("purpur_pillar", axis="y") if m == 3 else b("purple_stained_glass") if (x + y // 3) % 3 else b("magenta_stained_glass"))
    for y in (16, 21):
        for x in range(18, 29):
            if B.get((x, y, 56), LUFT)[0].endswith("glass"):
                setze(x, y, 56, b("purpur_block"))
    # Sein Zeichentisch
    for x in (18, 19, 20):
        setze(x, 10, 53, b("birch_slab", type="top", waterlogged=False))
    setze(18, 11, 53, b("lectern", facing="north", has_book=False, powered=False))
    stab(20, 11, 53)
    # Kran auf dem hohen Turm
    holz(14, 14, 30, 31, 55, 55)
    holz(14, 25, 31, 31, 54, 54)
    for y in range(26, 31):
        setze(25, y, 54, b("chain", axis="y", waterlogged=False))
    for x in (24, 25, 26):
        setze(x, 25, 54, b("purpur_block"))
    # Material
    stapel(3, 2, 7, 3, 2, 3, b("end_stone_bricks"))
    stapel(8, 5, 7, 2, 3, 2, b("purpur_block"))
    stapel(33, 3, 7, 4, 2, 2, b("end_stone_bricks"))
    stapel(38, 8, 7, 2, 2, 3, b("purpur_pillar", axis="y"))
    stapel(35, 52, 7, 3, 3, 3, b("purpur_block"))
    stapel(8, 53, 7, 2, 2, 2, b("end_stone_bricks"))
    stapel(41, 50, 7, 3, 2, 2, b("birch_planks"))
    # Halbe Bogen zu beiden Seiten der Terrasse
    for x0 in (11, 34):
        pfeiler(x0, 9, 7, 15)
        pfeiler(x0, 3, 7, 12 if x0 == 34 else 15)
        if x0 == 11:
            for z in range(3, 10):
                setze(x0, 15, z, ziegel())
    # Licht
    for x, y, z in ((0, 7, 12), (0, 7, 30), (0, 7, 44), (46, 7, 24), (46, 7, 48), (46, 7, 4), (0, 7, 4), (15, 10, 51), (31, 10, 51), (0, 13, 30), (0, 13, 42), (46, 13, 16), (46, 13, 27), (11, 16, 9), (34, 15, 9)):
        if B.get((x, y - 1, z), LUFT) != LUFT:
            stab(x, y, z)
    for x, z in ((12, 0), (34, 0), (0, 9), (46, 9), (6, 56), (40, 56)):
        setze(x, 6, z, b("pearlescent_froglight", axis="y"))
    setze(23, 7, 8, b("fremde:grundstein", facing="north", zustand="wartet"))
    for x in (22, 23, 24):
        for z in (7, 8, 9):
            setze(x, 6, z, b("chiseled_bookshelf") if False else b("purpur_block"))


# ---------------------------------------------------------------- Die fertige Stadt

W = {}


def w(x, y, z, art):
    W[x, y, z] = b("fremde:bauwerk", art=art)


def turm(x0, z0, n, hoch, tor, torhoch, spitze):
    """Hohler Turm mit Toren auf allen vier Seiten und einem Dach in Stufen."""
    m = n // 2
    for i in range(n):
        for j in range(n):
            aussen = i in (0, n - 1) or j in (0, n - 1)
            if not aussen:
                continue
            k = j if i in (0, n - 1) else i
            ecke = i in (0, n - 1) and j in (0, n - 1)
            for y in range(hoch):
                d = abs(k - m)
                if not ecke and d <= tor and y < torhoch - (1 if d == tor else 0):
                    continue
                licht = not ecke and d == 0 and y > torhoch + 1 and y % 5 in (1, 2)
                w(x0 + i, 7 + y, z0 + j, "pfeiler" if ecke else "licht" if licht else "purpur" if y in (torhoch, hoch - 1) else "ziegel")
    y = 7 + hoch
    for s in range(-1, m + 1):
        for i in range(s, n - s):
            for j in range(s, n - s):
                if s < 0 or i in (s, n - 1 - s) or j in (s, n - 1 - s):
                    if 0 <= x0 + i < BREITE and (s >= 0 or not (0 <= i < n and 0 <= j < n)):
                        w(x0 + i, y, z0 + j, "dach")
        y += 1 if s < 0 else 1 if spitze < 2 else 2
        if spitze == 2 and s >= 0:
            for i in range(s + 1, n - s - 1):
                for j in range(s + 1, n - s - 1):
                    if i in (s + 1, n - 2 - s) or j in (s + 1, n - 2 - s):
                        w(x0 + i, y - 1, z0 + j, "dach")
    for i in range(3):
        w(x0 + m, y + i, z0 + m, "licht" if i == 2 else "pfeiler")


def gang(x0, z0, laenge, laengs):
    """Bogengang zwischen zwei Tuermen, oben begehbar mit Zinnen."""
    for i in range(laenge):
        for t in range(3):
            x, z = (x0 + i, z0 + t) if laengs else (x0 + t, z0 + i)
            k = i % 5
            for y in range(7):
                if y < 5 and (t == 1 or k not in (0,)):
                    continue
                if y == 5 and k in (2, 3) and t != 1:
                    continue
                w(x, 7 + y, z, "pfeiler" if y < 5 else "purpur" if y == 6 and t != 1 else "ziegel")
            if t != 1 and i % 2 == 0:
                w(x, 14, z, "ziegel")


def stadt():
    for x in (6, 32):
        for z in (12, 38):
            turm(x, z, 9, 14, 1, 5, 2)
    gang(15, 15, 17, True)
    gang(15, 41, 17, True)
    gang(9, 21, 17, False)
    gang(35, 21, 17, False)
    turm(17, 23, 13, 19, 2, 8, 1)
    for x, z in ((17, 23), (29, 23), (17, 35), (29, 35)):
        for y in range(19, 24):
            w(x, 7 + y, z, "pfeiler" if y < 23 else "licht")


# ---------------------------------------------------------------- NBT und Bild

def schreibe(name, bloecke, versatz, groesse):
    palette, nummer, liste = [], {}, []
    for (x, y, z), block in sorted(bloecke.items(), key=lambda e: (e[0][1], e[0][2], e[0][0])):
        if block not in nummer:
            nummer[block] = len(palette)
            palette.append({"Name": block[0], **({"Properties": dict(block[1])} if block[1] else {})})
        liste.append({"pos": [x + versatz[0], y + versatz[1], z + versatz[2]], "state": nummer[block]})
        assert all(0 <= p < g for p, g in zip(liste[-1]["pos"], groesse)), (name, x, y, z)
    wurzel = {"DataVersion": 3955, "size": list(groesse), "palette": palette, "blocks": liste, "entities": []}
    os.makedirs(ORDNER, exist_ok=True)
    daten = gzip.compress(b"\x0a\0\0" + tag(wurzel)[1], mtime=0)
    with open(os.path.join(ORDNER, name + ".nbt"), "wb") as f:
        f.write(daten)
    print(f"{name}.nbt: {len(liste)} Bloecke, {len(palette)} Arten, {len(daten) // 1024} KB")


FARBEN = {"end_stone": "#dcdda6", "end_stone_bricks": "#d6dba0", "end_stone_brick_stairs": "#c8cd92", "end_stone_brick_wall": "#d6dba0", "purpur_block": "#a67ba6", "purpur_pillar": "#ac82ac",
          "purpur_stairs": "#b48ab4", "magenta_stained_glass": "#c060d8", "purple_stained_glass": "#7a3ab0", "stripped_birch_log": "#c6b077", "birch_planks": "#c0af79", "birch_slab": "#c0af79",
          "birch_fence": "#b0a06c", "end_rod": "#fff4e0", "pearlescent_froglight": "#f4e6ee", "chain": "#4a4e5c", "lectern": "#a8884c", "bauplatte": "#cfd496", "grundstein": "#c868f0",
          "ziegel": "#d6dba0", "purpur": "#a67ba6", "pfeiler": "#b68cb6", "licht": "#ffe8fa", "dach": "#6a3d78"}


def bild(bloecke, ziel, s=8, ab=-3, offen=True):
    def name(block):
        return dict(block[1]).get("art") or block[0].split(":")[1]

    def farbe(block, f):
        h = FARBEN[name(block)]
        return tuple(min(255, int(int(h[i:i + 2], 16) * f)) for i in (1, 3, 5))
    # Blick von Nordwest oben, die nahen Waende fehlen
    zeigt = {p: v for p, v in bloecke.items() if v != LUFT and p[1] >= ab and not (offen and (p[0] < 0 or p[2] < 0))}
    hoch = max(p[1] for p in zeigt)
    im = Image.new("RGB", ((BREITE + TIEFE + 12) * s, int((BREITE + TIEFE + 8) * s / 2 + (hoch + 8) * s)), "#14101c")
    d = ImageDraw.Draw(im)

    def punkt(x, y, z):
        return ((x - z + TIEFE + 4) * s, (x + z) * s / 2 + (hoch + 3 - y) * s)
    # Von Suedost gesehen laegen Podest und Fenster verdeckt, deshalb ist das Bild gespiegelt: z laeuft nach hinten
    for (x, y, z), v in sorted(zeigt.items(), key=lambda e: (-(e[0][2]) - (BREITE - e[0][0]) + 200, e[0][1])):
        gx, gz = BREITE - 1 - x, TIEFE - 1 - z
        if (x - 1, y, z) in zeigt and (x, y + 1, z) in zeigt and (x, y, z - 1) in zeigt:
            continue
        o = [punkt(gx, y + 1, gz), punkt(gx + 1, y + 1, gz), punkt(gx + 1, y + 1, gz + 1), punkt(gx, y + 1, gz + 1)]
        u = [punkt(gx, y, gz + 1), punkt(gx + 1, y, gz + 1), punkt(gx + 1, y, gz)]
        if name(v) in ("chain", "end_rod", "birch_fence"):
            (x1, y1), (x2, y2) = punkt(gx + 0.5, y, gz + 0.5), punkt(gx + 0.5, y + 1, gz + 0.5)
            d.line((x1, y1, x2, y2), fill=farbe(v, 1), width=3 if name(v) == "end_rod" else 2)
            continue
        e = 0.82 + 0.018 * max(0, y)
        d.polygon(o, fill=farbe(v, 1.05 * e))
        d.polygon([o[3], o[2], u[1], u[0]], fill=farbe(v, 0.85 * e))
        d.polygon([o[1], o[2], u[1], u[2]], fill=farbe(v, 0.66 * e))
    im.save(os.path.join(BILDER, ziel))


if __name__ == "__main__":
    baue()
    schreibe("unfertige_stadt", B, VERSATZ, GROESSE)
    bild(B, "unfertige_stadt.png")
    stadt()
    hoechste = max(p[1] for p in W)
    print("Spitze", hoechste)
    schreibe("letzter_bau", W, (0, 0, 0), (BREITE, hoechste + 1, TIEFE))
    zusammen = {p: v for p, v in B.items()}
    zusammen.update(W)
    bild(zusammen, "letzter_bau.png")
