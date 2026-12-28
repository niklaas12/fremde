"""Zauber und Deko von Fremde.

    python werkzeuge/zauberdeko/inhalt.py [--bild vorschau.png]
"""
from bau import Bild, Modell, Symbol, Werkstatt, laterne, schuppen, ton, ziegel

ENDER = ["#0b0616", "#23104a", "#4a1f8a", "#8b3fd0", "#d48bff", "#fbe6ff"]
GIFT = ["#0e1408", "#23300f", "#47611a", "#7f9c2b", "#c4dc5c", "#fbffd0"]
HEILIG = ["#1c1206", "#4a3010", "#8f6420", "#d8a83c", "#ffe08a", "#fffbe6"]
GEIST = ["#07131a", "#0f2c3a", "#1c5468", "#3b98ac", "#93e0e4", "#f0ffff"]
MOND = ["#080c22", "#141d4a", "#2a3d84", "#5e80cc", "#b5d0f7", "#ffffff"]

w = Werkstatt("fremde")

s = Symbol(ENDER, 3)
s.strich([(2, 9), (3, 5), (7, 3), (12, 4)], 0.8, 0.6, 0.45).strich([(9, 1.5), (12.5, 4), (9.5, 7)], 0.95, 0.6, 0.5)
s.strich([(13, 6), (12, 11), (8, 13), (3, 12)], 0.8, 0.6, 0.45).strich([(6, 14.5), (2.5, 12), (5.5, 9)], 0.95, 0.6, 0.5)
w.zauber("tauschgriff", "Tauschgriff", "Swapping Grasp", "Du tauschst den Platz mit dem Ziel. Es taumelt einen Moment, Feinde nehmen dabei Schaden. Bosse stehen zu fest.",
         "You trade places with the target. It staggers for a moment, enemies also take damage. Bosses stand too firm.", s)

s = Symbol(GIFT, 5)
s.hell(((s.x - 7.5) / 7.4) ** 2 + ((s.y - 7.5) / 4.6) ** 2 <= 1, 0.62).hell(((s.x - 7.5) / 6.2) ** 2 + ((s.y - 7.5) / 3.6) ** 2 <= 1, 0.8)
s.kreis(7.5, 7.5, 3.4, 0.95).setze((abs(s.x - 7.5) < 1.1) & (abs(s.y - 7.5) < 3.4), 0.03).setze((abs(s.x - 7.5) < 0.6) & (abs(s.y - 7.5) < 4.2), 0.03)
s.strich([(1, 3), (4, 2), (8, 1.5)], 0.45, 0.5).strich([(15, 12), (12, 13.5), (7, 14)], 0.45, 0.5)
w.zauber("basiliskenblick", "Basiliskenblick", "Basilisk's Gaze", "Dein Blick verletzt und macht schwer. Hältst du ihn lange genug auf demselben Feind, versteinert er für einen Moment.",
         "Your gaze wounds and weighs down. Hold it on the same enemy long enough and it turns to stone for a moment.", s)

s = Symbol(GEIST, 7)
s.kreis(7.5, 7.5, 6.6, 0.45, 5.9)
for x, y in ((3, 5), (12, 4), (8, 12)):
    s.kreis(x, y, 2.6, 0.58).kreis(x, y, 1.6, 0.8).kreis(x, y, 0.8, 0.99).strich([(x, y - 2), (x + 1, y - 4)], 0.7, 0.4)
w.zauber("irrlichtreigen", "Irrlichtreigen", "Dance of the Wisps", "Lichter kreisen um dich. Kommt ein Feind nah genug, stürzt sich eines nach dem anderen auf ihn.",
         "Lights circle around you. When an enemy comes close enough, they dive at it one after another.", s)

s = Symbol(GEIST, 9, glanz=(4, 8))
s.muster(["..........##..", ".........####.", ".#......######", "##..########.#", "############..", ".###########..", "..#########...", "..##.....##...", ".##.......##..", ".#.........##."], {"#": 0.72}, 1, 3)
s.muster(["#"], {"#": 0.99}, 12, 4).strich([(1, 14), (7, 14)], 0.4, 0.4).strich([(0, 2), (5, 2)], 0.4, 0.4).strich([(3, 12.5), (13, 12.5)], 0.55, 0.3)
w.zauber("wilde_jagd", "Wilde Jagd", "The Wild Hunt", "Geisterhunde hetzen neben dir los, reißen Feinde um und verschwinden in der Ferne.",
         "Ghost hounds rush forth beside you, tear enemies down and vanish into the distance.", s)

s = Symbol(MOND, 11, glanz=(8, 6))
s.kreis(7.5, 6.5, 5.2, 0.95).setze((s.x - 10.2) ** 2 + (s.y - 5) ** 2 <= 19, 0.18)
s.hell(((s.x - 7.5) / 7.5) ** 2 + ((s.y - 13.5) / 1.6) ** 2 <= 1, 0.6)
for x, y in ((12, 3), (14, 7), (11, 9), (2, 2)):
    s.kreis(x, y, 0.5, 0.99)
w.zauber("mondlichtung", "Mondlichtung", "Moonlit Glade", "Ein Kreis aus Mondlicht heilt dich und deine Freunde. Monster darin vergessen, wen sie jagen. Nachts heilt er mehr.",
         "A circle of moonlight heals you and your friends. Monsters inside forget whom they hunt. It heals more at night.", s)
w.zeilen("schaden", "weite", "dauer", "lichter", "laenge", "heilung", "radius")

# ------------------------------------------------------------------------------------------------ Schuppen und Ziegel

for i, (n, de, en, farbe, stoff) in enumerate((
        ("feuerschuppen", "Feuerdrachenschuppen", "Fire Dragon Scales", "#a8322a", "drachenschuppe"), ("wasserschuppen", "Wasserdrachenschuppen", "Water Dragon Scales", "#2f6f9f", "wasserschuppe"),
        ("luftschuppen", "Luftdrachenschuppen", "Air Dragon Scales", "#b9cbd6", "luftschuppe"), ("erdschuppen", "Erddrachenschuppen", "Earth Dragon Scales", "#7a5f3c", "erdschuppe"),
        ("lichtschuppen", "Lichtdrachenschuppen", "Light Dragon Scales", "#dcb95a", "lichtschuppe"), ("schattenschuppen", "Schattendrachenschuppen", "Shadow Dragon Scales", "#43315f", "schattenschuppe"))):
    w.bausatz(n, de, en, schuppen(farbe, 60 + i))
    w.rezept(n, ["###", "#x#", "###"], {"#": "minecraft:deepslate_tiles", "x": "fremde:" + stoff}, 8)
w.bausatz("perlmuttziegel", "Perlmuttziegel", "Nacre Bricks", ziegel("#e2dbe6", "#b5a6c4", 71, 0.07, lambda b, r: [b.p(x, y, c) for x, y, c in (
    (3, 2, "#cfe9ea"), (4, 2, "#cfe9ea"), (5, 3, "#cfe9ea"), (11, 4, "#f3cfe0"), (12, 4, "#f3cfe0"), (6, 11, "#f3cfe0"), (7, 11, "#f3cfe0"), (2, 12, "#cfe9ea"), (13, 10, "#cfe9ea"), (12, 11, "#cfe9ea"))]), mauer=True)
w.rezept("perlmuttziegel", ["pp", "pp"], {"p": "fremde:perlmutt"}, 4)

# ------------------------------------------------------------------------------------------------ Lampen

w.laterne("mondlaterne", "Mondlaterne", "Moon Lantern", laterne("#6d7ea6", "#b5d0f7", "#ffffff"))
w.rezept("mondlaterne", ["nnn", "nxn", "nnn"], {"n": "minecraft:iron_nugget", "x": "fremde:mondsplitter"}, 2)
w.laterne("glimmpilzlaterne", "Glimmpilzlaterne", "Glowcap Lantern", laterne("#6a4a34", "#4fbfa0", "#d5ffe6", "#9a6a48"))
w.rezept("glimmpilzlaterne", ["nnn", "nxn", "nnn"], {"n": "minecraft:stick", "x": "fremde:glimmsporen"}, 2)

HOLZ, KUPFER = "minecraft:block/stripped_spruce_log", "minecraft:block/cut_copper"
b = Bild(16, 16, "#e08a24").flecken(80, 0.13).muster(["..aa......b.....", ".aaaa....bb.....", ".aaa......b..aa.", "............aaaa", "...bb........aa.", "...b.....aa.....", "........aaaa....", ".aa......aa..b..", "aaaa........bb.."],
                                                    {"a": "#ffc95a", "b": "#a85a14"}, 0, 3)
w.textur("bernsteinglas_an", b)
b2 = Bild(16, 16)
b2.a[:] = b.a
for y in range(16):
    for x in range(16):
        b2.p(x, y, ton(b.a[y, x], -0.34))
w.textur("bernsteinglas_aus", b2)


def bernstein(an):
    t = "bernsteinglas_an" if an else "bernsteinglas_aus"
    m = Modell(KUPFER)
    m.q((3, 0, 3), (13, 2, 13), KUPFER).q((4, 2, 4), (12, 11, 12), t, hell=an).q((3, 11, 3), (13, 12, 13), KUPFER).q((5, 12, 5), (11, 14, 11), KUPFER)
    for x in (3.5, 11.5):
        for z in (3.5, 11.5):
            m.q((x, 2, z), (x + 1, 11, z + 1), KUPFER)
    return m


w.deko("bernsteinlampe", "Bernsteinlampe", "Amber Lamp", bernstein(True), "pickaxe", aus=bernstein(False))
w.rezept("bernsteinlampe", [" c ", "cbc", " c "], {"c": "minecraft:copper_ingot", "b": "fremde:bernsteinblock"})

KNOCHEN, KETTE = "minecraft:block/bone_block_side", "minecraft:block/chain"
w.textur("geweihhorn", Bild(16, 16, "#c9b18a").flecken(83, 0.12).feld(0, 0, 15, 0, "#dcc9a6").feld(0, 15, 15, 15, "#8f7450"))
w.textur("kerzenwachs", Bild(16, 16, "#efe4c6").flecken(84, 0.05).feld(0, 0, 15, 1, "#fff6dc"))
w.textur("kerzenflamme", Bild(16, 16).muster([".y.", "yoy", "yoy", ".r."], {"y": "#ffe27a", "o": "#fff8d8", "r": "#ff9a2e"}, 6, 0))


def leuchter(an):
    m = Modell("geweihhorn", "cutout")
    m.q((7.5, 9, 7.5), (8.5, 16, 8.5), KETTE, uv=(0, 0, 3, 8)).q((6, 5, 6), (10, 9, 10), HOLZ).q((7, 4, 7), (9, 5, 9), "geweihhorn")
    for achse in (0, 1):
        for s in (-1, 1):
            def t(x0, y0, z0, x1, y1, z1):
                a, e = (8 + s * x0, 8 + s * x1)
                a, e = min(a, e), max(a, e)
                return ((a, y0, z0), (e, y1, z1)) if achse == 0 else ((z0, y0, a), (z1, y1, e))
            m.q(*t(2, 6, 7.25, 7, 7.5, 8.75), "geweihhorn").q(*t(5.5, 4, 7.25, 7, 6, 8.75), "geweihhorn").q(*t(3.5, 7.5, 7.5, 4.5, 11, 8.5), "geweihhorn").q(*t(4.5, 3, 7.5, 5.5, 5, 8.5), "geweihhorn")
            m.q(*t(4.75, 7.5, 6.75, 7.25, 8, 9.25), HOLZ).q(*t(5.25, 8, 7.25, 6.75, 11, 8.75), "kerzenwachs")
            if an:
                von, bis = t(5, 11, 8, 7, 14, 8)
                m.q(von, bis, "kerzenflamme", uv=(6, 0, 9, 4), hell=True, nur=("north", "south") if achse == 0 else ("east", "west"))
    return m


w.deko("geweihleuchter", "Geweihleuchter", "Antler Chandelier", leuchter(True), "axe", aus=leuchter(False))
w.rezept("geweihleuchter", [" k ", "wgw", "gwg"], {"k": "minecraft:chain", "g": "fremde:geweih", "w": "minecraft:candle"})

# ------------------------------------------------------------------------------------------------ Einzelstuecke

FELL = Bild(16, 16, "#5e4330").flecken(86, 0.13, 3, 0.4)
w.textur("baerenteppich", FELL)
w.textur("baerenschnauze", Bild(16, 16, "#8a6a4c").flecken(87, 0.08).feld(6, 3, 9, 4, "#1c1512").p(4, 1, "#15100e").p(11, 1, "#15100e"))
m = Modell("baerenteppich")
m.q((2, 0, 3), (14, 1, 15), "baerenteppich").q((0, 0, 3), (3, 0.8, 6), "baerenteppich").q((13, 0, 3), (16, 0.8, 6), "baerenteppich").q((0, 0, 12), (3, 0.8, 15), "baerenteppich").q((13, 0, 12), (16, 0.8, 15), "baerenteppich")
m.q((5, 0, 0), (11, 3.5, 5), "baerenteppich").q((6, 0, -2), (10, 2, 0), {"north": "baerenschnauze", "up": "baerenschnauze", "alle": "baerenteppich"}, uv={"north": (5, 2, 11, 6), "up": (4, 8, 12, 12), "alle": (0, 0, 8, 4)})
m.q((4, 3, 3), (6, 4.5, 4.5), "baerenteppich").q((10, 3, 3), (12, 4.5, 4.5), "baerenteppich")
m.q((5.6, 2, -0.1), (6.4, 2.8, 0.2), "minecraft:block/black_concrete").q((9.6, 2, -0.1), (10.4, 2.8, 0.2), "minecraft:block/black_concrete")
w.deko("baerenteppich", "Bärenfellteppich", "Bearskin Rug", m, "axe")
w.rezept("baerenteppich", ["fff"], {"f": "fremde:baerenfell"}, 2)

m = Modell(HOLZ, "cutout")
m.q((7.5, 13, 7.5), (8.5, 16, 8.5), KETTE, uv=(0, 0, 3, 3)).q((3, 12, 3), (13, 13, 13), HOLZ)
for x, z, l in ((4, 4, 6), (11, 5, 8), (5, 11, 9), (10.5, 11, 5), (7.5, 7.5, 7)):
    m.q((x + .25, 10.5, z + .25), (x + .75, 12, z + .75), "minecraft:block/white_wool").q((x, 11 - l, z), (x + 1, 11, z + 1), KNOCHEN).q((x - .5, 10.3 - l, z - .5), (x + 1.5, 11.3 - l, z + 1.5), KNOCHEN).q((x - .5, 10, z - .5), (x + 1.5, 11, z + 1.5), KNOCHEN)
w.deko("knochenspiel", "Knochenwindspiel", "Bone Chime", m, "axe")
w.rezept("knochenspiel", [" s ", "ppp", "bkb"], {"s": "minecraft:string", "p": "minecraft:stick", "b": "minecraft:bone", "k": "fremde:riesenknochen"})

w.textur("wolke", Bild(16, 16, "#f3f7fb").flecken(88, 0.06, 5).flecken(89, 0.03, 8))
m = Modell("wolke")
m.q((1, 0, 2), (15, 5, 14), "wolke").q((2, 0, 1), (14, 4, 15), "wolke").q((3, 5, 3), (10, 7, 10), "wolke").q((8, 4, 7), (13, 6, 13), "wolke")
w.deko("wolkenkissen", "Wolkenkissen", "Cloud Cushion", m, "axe")
w.rezept("wolkenkissen", ["ff", "ww"], {"f": "fremde:wolkenflaum", "w": "minecraft:white_wool"}, 2)

GOLD = "minecraft:block/gold_block"
m = Modell("feuerschuppen")
m.q((2, 5, 14), (14, 15, 15.5), "feuerschuppen").q((3, 3, 14), (13, 5, 15.5), "feuerschuppen").q((5, 1, 14), (11, 3, 15.5), "feuerschuppen")
m.q((1, 4, 13.5), (2, 16, 16), GOLD).q((14, 4, 13.5), (15, 16, 16), GOLD).q((2, 15, 13.5), (14, 16, 16), GOLD).q((2, 2, 13.5), (3, 4, 16), GOLD).q((13, 2, 13.5), (14, 4, 16), GOLD).q((3, 1, 13.5), (5, 2, 16), GOLD).q((11, 1, 13.5), (13, 2, 16), GOLD).q((5, 0, 13.5), (11, 1, 16), GOLD)
m.q((6, 7, 13), (10, 11, 14), GOLD).q((7, 8, 12.5), (9, 10, 13), "minecraft:block/redstone_block", hell=True)
m.q((4, 11, 13), (6, 14, 14), "geweihhorn", ("z", 22.5, (5, 11, 13))).q((10, 11, 13), (12, 14, 14), "geweihhorn", ("z", -22.5, (11, 11, 13)))
w.deko("drachenschild", "Drachenschild", "Dragon Shield", m, "pickaxe")
w.rezept("drachenschild", ["gsg", "sxs", "gsg"], {"g": "minecraft:gold_nugget", "s": "fremde:drachenschuppe", "x": "minecraft:shield"})
w.ende()
