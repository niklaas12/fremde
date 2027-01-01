"""
Erzeugt alles zur Ausruestung aus den Materialien (docs/fremde/07-ausruestung.md): Symbole, Ruestungsschichten, Modelle,
Besatz- und Schmuckpaletten, Rezepte und Tags, dazu die Vorschau docs/fremde/bilder/ausruestung.png.
Schreibt nur eigene Dateien. Aufruf aus mod/: python werkzeuge/ausruestung.py
Stil wie ueberall: flaechig, wenige Farbtoene je Material, kein Pixelrauschen.
"""
import json
import os

from PIL import Image, ImageDraw, ImageFont

HIER = os.path.dirname(os.path.abspath(__file__))
MOD = os.path.dirname(HIER)
RES = os.path.join(MOD, "src", "main", "resources")
ASSETS = os.path.join(RES, "assets", "fremde")
DATEN = os.path.join(RES, "data")
BILDER = os.path.join(os.path.dirname(MOD), "bilder")


def f(h):
    h = h.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), 255)


# ------------------------------------------------------------------ Farben je Material
# o Umriss, d dunkel, b Grund, h hell, a Besatz dunkel, A Besatz hell; Form: fell oder platte; Muster der Ruestungsschicht
SAETZE = {
    "moosfell": (dict(o="#2e2418", d="#56472f", b="#6b5a45", h="#85735a", a="#4f7a2a", A="#6a9e3a"), "fell", "straehnen"),
    "dornen": (dict(o="#1e2412", d="#2f3a1a", b="#46562a", h="#5c6e30", a="#a89a6a", A="#d8cfa8"), "platte", "dornen"),
    "platten": (dict(o="#3a2a14", d="#8a6a3a", b="#b08c50", h="#d0ac6c", a="#6a4e28", A="#8a6a3a"), "platte", "baender"),
    "steinschuppen": (dict(o="#26282c", d="#4e545c", b="#6c747e", h="#8e98a2", a="#5a7a3e", A="#7a9c54"), "platte", "schuppen"),
    "schlinger": (dict(o="#10262a", d="#1e4a50", b="#2e6a70", h="#4a9296", a="#b8d8a0", A="#dcf0c4"), "platte", "schuppen"),
    "baerenfell": (dict(o="#2a2624", d="#4a4440", b="#665e58", h="#827870", a="#b4a894", A="#d4c8b4"), "fell", "straehnen"),
    "glutfell": (dict(o="#3a140a", d="#7a2e14", b="#a84820", h="#cc6a30", a="#ffb040", A="#ffd880"), "fell", "straehnen"),
    "firnpelz": (dict(o="#4a5a6c", d="#a4b8cc", b="#cfdfec", h="#f0f8ff", a="#7aa8d0", A="#a4cbe8"), "fell", "straehnen"),
    "wandler": (dict(o="#241e28", d="#4a3e4e", b="#6a5a6c", h="#8a788a", a="#b89a80", A="#d8bea0"), "fell", "flecken"),
    "frostseide": (dict(o="#3e5a78", d="#8cb4d4", b="#b4d8ee", h="#e0f4ff", a="#6a8cc8", A="#96b4e6"), "fell", "falten"),
    "lindwurm": (dict(o="#1a2414", d="#33442a", b="#4a5e36", h="#6a824a", a="#a8442a", A="#d8743a"), "platte", "schuppen"),
    "drachen": (dict(o="#2c0e10", d="#5a1c1c", b="#8c2e26", h="#b8483a", a="#c08a2c", A="#f0c858"), "platte", "schuppen"),
    "erddrachen": (dict(o="#241e14", d="#4a4234", b="#7a6a4e", h="#a89878", a="#5a8a34", A="#8ae04a"), "platte", "schuppen"),
    "wasserdrachen": (dict(o="#0e2430", d="#1d4656", b="#2f6f80", h="#5aa8ac", a="#8ed4c8", A="#d8f4e4"), "platte", "schuppen"),
    "luftdrachen": (dict(o="#3c4c60", d="#7890a6", b="#b4c6d2", h="#eef2ee", a="#3c9cc8", A="#58c8f0"), "platte", "schuppen"),
    "lichtdrachen": (dict(o="#6a4e1c", d="#d0b478", b="#ecdcae", h="#fffaf0", a="#d0a030", A="#ffd860"), "platte", "schuppen"),
    "schattendrachen": (dict(o="#0c0a14", d="#1e1a2a", b="#38304a", h="#5e4c78", a="#7a38b0", A="#c060ff"), "platte", "schuppen"),
    "distel": (dict(o="#4a3a26", d="#8e7650", b="#b89c70", h="#ccb488", a="#7a46a8", A="#b07cd8"), "fell", "straehnen"),
    "steigeisen": (dict(o="#141210", d="#2a2622", b="#4a4440", h="#6a625c", a="#a8b4bc", A="#e8f4fa"), "platte", "baender"),
    "leise": (dict(o="#2e2a30", d="#5e5660", b="#80767e", h="#a49aa0", a="#d8d0c4", A="#f4eee4"), "fell", "falten"),
    "gezeiten": (dict(o="#12283c", d="#1e4a66", b="#2e6c8c", h="#509ab4", a="#c8a0d8", A="#f0d8f8"), "platte", "schuppen"),
    "qualle": (dict(o="#141a3c", d="#2a3474", b="#4450a4", h="#6c7cd0", a="#7ae0f0", A="#d0fcff"), "platte", "falten"),
    "uralt": (dict(o="#1e2016", d="#3e4430", b="#5a6246", h="#7c8662", a="#4e8a34", A="#80bc54"), "platte", "schuppen"),
    "lot": (dict(o="#1a1238", d="#3a2878", b="#5a5a7c", h="#7a7a9c", a="#6a4ac8", A="#b8a8ff"), "platte", "baender"),
    "salamander": (dict(o="#1c0e08", d="#3a1c10", b="#5a2c18", h="#7c4426", a="#e07818", A="#ffc048"), "fell", "flecken"),
    "asche": (dict(o="#120e0d", d="#2c2624", b="#3e3734", h="#5a504b", a="#8c847c", A="#ff8a2a"), "fell", "flecken"),
    "horn": (dict(o="#141012", d="#2e2826", b="#463e3a", h="#625852", a="#8a7a64", A="#c4b294"), "platte", "baender"),
    "schleier": (dict(o="#4a3a10", d="#a8841c", b="#d8b030", h="#f0d468", a="#e8e4d8", A="#fafaf0"), "fell", "falten"),
}

HELM = ["................",
        "................",
        ".....oooooo.....",
        "...oohhhhbboo...",
        "..ohhhbbbbbbdo..",
        "..ohhbbbbbbbdo..",
        "..ohbbbbbbbbdo..",
        "..oAAAaaaaaaao..",
        "..obboooooobdo..",
        "..obo......odo..",
        "..obo......odo..",
        "..oao......oao..",
        "...o........o...",
        "................",
        "................",
        "................"]
KAPUZE = ["................",
          "......oooo......",
          "....oohhbboo....",
          "...ohhbbbbbdo...",
          "..ohhbbbbbbbdo..",
          "..ohbbAAaabbdo..",
          "..obbAooooabdo..",
          "..obAooooooado..",
          "..obAooooooado..",
          "..obAooooooado..",
          "..obbAooooabdo..",
          "...obbAAaabdo...",
          "...oobbbbbdoo...",
          ".....oooooo.....",
          "................",
          "................"]
PANZER = ["................",
          "..oooo....oooo..",
          ".ohhbbo..obbbdo.",
          ".ohbbAAooaabbdo.",
          ".ohbbbAAaabbbdo.",
          ".obohbbbbbbdodo.",
          "..ooohbbbbbdoo..",
          "...oohbbbbbdo...",
          "....oAAaaaao....",
          "....ohbbbbdo....",
          "....ohbbbbdo....",
          "....obbbbbdo....",
          ".....oAaaao.....",
          "......oooo......",
          "................",
          "................"]
MANTEL = ["................",
          "..oooAAaaoooo...",
          ".ohhbbAAaabbdo..",
          ".ohbbbbAabbbdo..",
          ".ohbbbbAabbbdo..",
          ".obohbbAabbdodo.",
          ".obohbbAabbdodo.",
          ".oaohbbAabbdoao.",
          "..oohbbAabbdoo..",
          "...ohbbAabbdo...",
          "...ohbbAabbdo...",
          "...ohbbAabbdo...",
          "...oAAAAaaaao...",
          "....oooooooo....",
          "................",
          "................"]
BEINE = ["................",
         "...oooooooooo...",
         "...oAAAaaaaao...",
         "...ohbbbbbbdo...",
         "...ohbbbbbbdo...",
         "...ohbbddbbdo...",
         "...ohbdoodbdo...",
         "...ohbdoobbdo...",
         "...ohbo..obdo...",
         "...ohbo..obdo...",
         "...ohbo..obdo...",
         "...ohbo..obdo...",
         "...oAao..oaao...",
         "...oooo..oooo...",
         "................",
         "................"]
STIEFEL = ["................",
           "................",
           "................",
           "...oooo..oooo...",
           "...oAao..oAao...",
           "...ohbo..ohdo...",
           "...ohbo..ohdo...",
           "...ohbo..ohdo...",
           "..ohhbo..ohbdo..",
           ".ohhbbo..ohbbdo.",
           ".obbbdo..obbbdo.",
           ".oaaaao..oaaaao.",
           ".oooooo..oooooo.",
           "................",
           "................",
           "................"]
FORMEN = {"fell": {"helm": KAPUZE, "brust": MANTEL, "beine": BEINE, "stiefel": STIEFEL},
          "platte": {"helm": HELM, "brust": PANZER, "beine": BEINE, "stiefel": STIEFEL}}

VOLLE = ["moosfell", "dornen", "platten", "steinschuppen", "schlinger", "baerenfell", "glutfell", "firnpelz", "wandler", "frostseide", "lindwurm", "drachen",
         "erddrachen", "wasserdrachen", "luftdrachen", "lichtdrachen", "schattendrachen"]


def male(pal, raster, gr=16):
    assert len(raster) == gr and all(len(z) == gr for z in raster), [(i, len(z)) for i, z in enumerate(raster) if len(z) != gr] or len(raster)
    img = Image.new("RGBA", (gr, gr), (0, 0, 0, 0))
    px = img.load()
    for y, zeile in enumerate(raster):
        for x, c in enumerate(zeile):
            if c != ".":
                px[x, y] = f(pal[c])
    return img


def umriss(img, farbe):
    """Dunkler Rand um alle gesetzten Pixel (nur gerade Nachbarn), wie bei Vanilla-Werkzeugen."""
    aus = img.copy()
    p, q = img.load(), aus.load()
    w, h = img.size
    for y in range(h):
        for x in range(w):
            if p[x, y][3] == 0 and any(0 <= x + a < w and 0 <= y + b < h and p[x + a, y + b][3] for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                q[x, y] = f(farbe)
    return aus


# ------------------------------------------------------------------ Einzelne Symbole (ohne Umriss gezeichnet, der kommt dazu)
G = dict(s="#6a4a2c", S="#8a6640", b="#8a7650", h="#b09a6c", w="#d0bc8c", g="#5a8a3a")
K = dict(s="#5a4630", S="#7a6244", b="#d4c8a8", h="#f0e8d0", d="#a89a78", r="#8a7a5c")
FR = dict(s="#3e5a78", S="#5c80a4", b="#8cc8ec", h="#d8f4ff", w="#ffffff", d="#5a98c8")
SYMBOLE = {
    "traumfaenger": (dict(r="#8a6a44", R="#b08c5c", s="#e8e0d0", k="#b8a8e0", K="#ece4ff", f="#f4f4f4", F="#c8c8d0"), "#3a2a1a", [
        "................",
        ".....rrRRrr.....",
        "....r.s..s.r....",
        "...R..s..s..R...",
        "...r.sssssss.r..",
        "...R..s.kK.s.R..",
        "...r.sss.KkssR..",
        "....r..s..s.r...",
        ".....rrRRrr.....",
        "......s...s.....",
        "......s...s.....",
        ".....fF...fF....",
        ".....fF...fF....",
        "......F....F....",
        "................",
        "................"]),
    "gliederkette": (dict(b="#e2d8c4", h="#f4ecdc", d="#b8a88c", k="#6a6a74", K="#9a9aa4", r="#7a2e2e"), "#3a2a20", [
        "................",
        "............hb..",
        "...........hbd..",
        "..........rbd...",
        ".........hbd....",
        "........hbr.....",
        ".......rbd......",
        "......hbd.......",
        ".....kbr........",
        "....K.k.........",
        "...k.K..........",
        "..K.k...........",
        ".k.K............",
        "K.k.............",
        ".K..............",
        "................"]),
    "blasse_maske": (dict(M="#fffaf0", m="#ece8dc", s="#c8c0b0", e="#2a2620", b="#d0a830"), "#6a6050", [
        "................",
        "................",
        ".....MMMMMM.....",
        "....MmmmmmmM....",
        "...Mmmmmmmmms...",
        "...mmmmmmmmms...",
        "..bmeemmmeemsb..",
        "..bmmmmmmmmmsb..",
        "...mmmmmmmmms...",
        "...mmmmmmmmms...",
        "...smmmmmmmss...",
        "....smmmmmss....",
        ".....sssss......",
        "................",
        "................",
        "................"]),
    "gelbes_zeichen": (dict(g="#e0b830", G="#fff0a0", d="#9a7820"), "#3a2a08", [
        "................",
        ".......gG.......",
        "......g..g......",
        "......g...g.....",
        ".......gg.g.....",
        "..........g.....",
        "....gggg..g.....",
        "...g...gggg.....",
        "...g..g...ggg...",
        "....gg...g...g..",
        ".........g...g..",
        "........g...g...",
        ".......g..gg....",
        "......g.........",
        ".....gG.........",
        "................"]),
    "tauschband": (dict(l="#8a7a5c", s="#d8b8a8", h="#ecd4c4", d="#b89888", e="#f4ece0", p="#3a1a2a"), "#5a3a30", [
        "................",
        ".....llllll.....",
        "....l......l....",
        "...l........l...",
        "...l........l...",
        "....l......l....",
        ".....l....l.....",
        "....hsssssd.....",
        "...hssepssdd....",
        "...hsssssssd....",
        "...sssepsssd....",
        "....dsssssd.....",
        ".....ddddd......",
        "................",
        "................",
        "................"]),
    "geweihklinge": (G, "#2e2216", [
        "................",
        ".............w..",
        "............wh..",
        "...........wh...",
        ".........hwhb...",
        "........whb.....",
        ".......whb......",
        "......whb.......",
        "..b..whbh.......",
        "..bbwhb.........",
        "...bbb..........",
        "...Sbbb.........",
        "..S...b.........",
        ".s..............",
        "................",
        "................"]),
    "geweihspitzhacke": (G, "#2e2216", [
        "................",
        "....w.whhb......",
        "...whwhbbbbS....",
        "..........Sbb...",
        ".........S.bbh..",
        "........Ss..bb..",
        ".......Ss...bbh.",
        "......Ss....bb..",
        ".....Ss.....bh..",
        "....Ss.......h..",
        "...Ss........w..",
        "..Ss............",
        ".Ss.............",
        "................",
        "................",
        "................"]),
    "geweihaxt": (G, "#2e2216", [
        "................",
        ".......wh.......",
        "......whhbS.....",
        ".....whhbbSb....",
        ".....whbbSbb....",
        ".....whbSsbb....",
        "......hSsbb.....",
        "......Ss........",
        ".....Ss.........",
        "....Ss..........",
        "...Ss...........",
        "..Ss............",
        ".Ss.............",
        "................",
        "................",
        "................"]),
    "wyrmschaufel": (dict(s="#6a4a2c", S="#8a6640", b="#c89a5c", h="#ecd29a", d="#94643a", r="#5c3a24"), "#24140a", [
        "................",
        "............hh..",
        "..........hhhb..",
        ".........hhbbbd.",
        ".........hbbrbd.",
        ".........hbrbbd.",
        ".........Sbbbd..",
        "........Ssddd...",
        ".......Ss.......",
        "......Ss........",
        ".....Ss.........",
        "....Ss..........",
        "...Ss...........",
        "..Ss............",
        "..s.............",
        "................"]),
    "geweihschaufel": (G, "#2e2216", [
        "................",
        "...........whh..",
        "..........whhbb.",
        "..........whbbb.",
        "..........hbbb..",
        ".........Ssbb...",
        "........Ss......",
        ".......Ss.......",
        "......Ss........",
        ".....Ss.........",
        "....Ss..........",
        "...Ss...........",
        "..Ss............",
        ".Ss.............",
        "................",
        "................"]),
    "geweihhacke": (G, "#2e2216", [
        "................",
        ".....w..........",
        ".....whhbb......",
        "......whhbbS....",
        ".........Sbb....",
        "........Ssbh....",
        ".......Ss..h....",
        "......Ss........",
        ".....Ss.........",
        "....Ss..........",
        "...Ss...........",
        "..Ss............",
        ".Ss.............",
        "................",
        "................",
        "................"]),
    "riesenhammer": (K, "#3a3020", [
        "................",
        "......hhb.......",
        ".....hhbbb......",
        "....hhbbbbb.....",
        "....hbbrbbbb....",
        ".....bbrrbbbd...",
        "......bbbSbbbd..",
        ".......bbbbbbd..",
        "......Ssbbbbdd..",
        ".....Ss..bbdd...",
        "....Ss....dd....",
        "...Ss...........",
        "..Ss............",
        ".Ss.............",
        "................",
        "................"]),
    "riesenkeule": (K, "#3a3020", [
        "................",
        ".........hh.hh..",
        "........hhbhhbb.",
        "........hbbbbbb.",
        ".........bbbbbd.",
        "........hbbbbd..",
        ".......hbbbdd...",
        "......hbbd......",
        ".....hbbd.......",
        "....hbbd........",
        "...rrbd.........",
        "..Srrr..........",
        ".Ssr............",
        ".ss.............",
        "................",
        "................"]),
    "frostklinge": (FR, "#1e3450", [
        "................",
        ".............ww.",
        "............whh.",
        "...........whb..",
        "..........whb...",
        ".........whb....",
        "........whb.....",
        ".......whb......",
        "..d...whb.......",
        "..dd.whb........",
        "...ddhb.........",
        "....ddd.........",
        "...S..dd........",
        "..Ss............",
        ".Ss.............",
        "................"]),
    "kraehenpfeil": (dict(s="#8a6640", k="#2a2a2e", h="#55555f", r="#ff8a2a", i="#e0e0e0", e="#a0a4a8"), "#141418", [
        "................",
        "............iii.",
        "............eii.",
        "...........s.ei.",
        "..........s.....",
        ".........s......",
        "........s.......",
        ".......s........",
        "......s.........",
        ".....s..........",
        "..h.s...........",
        "..hks...........",
        "..rkkhh.........",
        "...rkk..........",
        "................",
        "................"]),
    "windpfeil": (dict(s="#8a6640", k="#a8c8dc", h="#e8f6ff", r="#6a94b4", i="#e0e0e0", e="#a0a4a8"), "#34485a", [
        "................",
        "............iii.",
        "............eii.",
        "...........s.ei.",
        "..........s.....",
        ".........s......",
        "........s.......",
        ".......s........",
        "......s.........",
        ".....s..........",
        "..h.s...........",
        "..hks...........",
        "..rkkhh.........",
        "...rkk..........",
        "................",
        "................"]),
    "pechpfeil": (dict(s="#8a6640", k="#1a181f", h="#565064", r="#6d6052", i="#3a3440", e="#1a181f"), "#0e0c11", [
        "................",
        "...........iiii.",
        "...........eiii.",
        "...........seii.",
        "..........s.ee..",
        ".........s......",
        "........s.......",
        ".......s........",
        "......s.........",
        ".....s..........",
        "..h.s...........",
        "..hks...........",
        "..rkkhh.........",
        "...rkk..........",
        "................",
        "................"]),
    "kettenleine": (dict(k="#4a4442", h="#948c88", m="#6c6562", l="#8a6640", d="#6a4a2c"), "#1e1a19", [
        "................",
        "....llll........",
        "...ld..dl.......",
        "...l....l.......",
        "...ld..dl.......",
        "....llhm........",
        "......mkh.......",
        ".......hk.......",
        "........mhm.....",
        "........h.k.....",
        "........mkhm....",
        "...........hk...",
        "...........mkh..",
        "............mk..",
        "................",
        "................"]),
    "wurzelpfeife": (dict(b="#8a8078", h="#b0a598", d="#5e564f", s="#8a6640", k="#231f1c", n="#6a4a2c"), "#231f1c", [
        "................",
        "...........hh...",
        "..........hbbh..",
        ".........hbkbd..",
        "........hbbbd...",
        ".......hbkbd....",
        "......nsnbd.....",
        ".....hbsnd......",
        "....hbkbd.......",
        "...hbbbd........",
        "...bbbd.........",
        "..sbbd..........",
        ".s.dd...........",
        "s...............",
        "................",
        "................"]),
    "glutsalbe": (dict(b="#6a4a2c", h="#8a6640", d="#4a3220", g="#ff7a2a", l="#ffc060", r="#c84a1a", s="#4d4341"), "#231a12", [
        "................",
        "................",
        "................",
        "................",
        ".....gglgg......",
        "...gglllglrg....",
        "..rgllgglsggrr..",
        ".hhrrgsggggrrhh.",
        ".bhhhrrrrrrhhhd.",
        ".bbbhhhhhhhhbbd.",
        "..bbbbbbbbbbdd..",
        "..dbbbbbbbbddd..",
        "...ddbbbbbddd...",
        ".....dddddd.....",
        "................",
        "................"]),
    "saeulenherz": (dict(k="#6c6562", n="#4a4442", s="#525158", h="#68676d", d="#3a393e", g="#ff7a2a", l="#ffc060"), "#1c1b1f", [
        "...kk......kk...",
        "..k..n....n..k..",
        "..k...n..n...k..",
        "...n..k..k..n...",
        "....nnkhhknn....",
        ".....hhhhhs.....",
        ".....hsssss.....",
        ".....dggggd.....",
        ".....dgllgd.....",
        ".....dgllgd.....",
        ".....dggggd.....",
        ".....ssssss.....",
        ".....ssdsds.....",
        ".....dsddsd.....",
        "......dddd......",
        "................"]),
    "rauchbeutel": (dict(b="#5f585a", h="#8c8480", d="#3f3a3c", s="#c8b890", g="#ff7a2a"), "#1e1b1c", [
        "................",
        "......b..b......",
        ".....bhb.hb.....",
        "......bhhb......",
        "......ssss......",
        ".....s.hb.s.....",
        ".....bhhbb......",
        "....bhhbbbb.....",
        "...bhhbbbbbd....",
        "...hhbbbgbbd....",
        "...hbbbbbbbd....",
        "...bbbgbbbdd....",
        "...dbbbbbbdd....",
        "....dddbddd.....",
        "................",
        "................"]),
    "sporenduenger": (dict(r="#c03a2c", l="#ffb35a", w="#f0dcc8", d="#8a1f24"), "#3a1012", [
        "................",
        "................",
        "................",
        ".......l........",
        "......rrl.......",
        ".....rlrrr......",
        "....rrrwrrr.....",
        "...rwrrrrlrr....",
        "...rrrlrrrrw....",
        "..drrrrrwrrrd...",
        "..drlrrrrrlrdd..",
        "..ddrrwrrrrddd..",
        "...dddrrrdddd...",
        ".....dddddd.....",
        "................",
        "................"]),
    "schwammsuppe": (dict(b="#6a4a2c", h="#8a6640", d="#4a3220", g="#b8704a", l="#e0a070", r="#d8562c", w="#ffd8a0"), "#231a12", [
        "................",
        "................",
        "................",
        ".......rr.......",
        "....rr.rwrr.....",
        "...rwrrrrrrlg...",
        "..grrrgglgrrgg..",
        ".hhggglggggghhh.",
        ".bhhhggggggghhd.",
        ".bbbhhhhhhhhbbd.",
        "..bbbbbbbbbbdd..",
        "..dbbbbbbbbddd..",
        "...ddbbbbbddd...",
        ".....dddddd.....",
        "................",
        "................"]),
    "wirrpfeil": (dict(s="#8a6640", t="#2a8a82", h="#6ff0dc", f="#e0e4e4", g="#a0a8a8"), "#0e2c2e", [
        "................",
        "..........t..t..",
        "...........h.th.",
        "..........t.th..",
        "...........shht.",
        "..........s.tt..",
        ".........s......",
        "........s.......",
        ".......s........",
        "......s.........",
        ".....s..........",
        "..f.s...........",
        "..fgs...........",
        "..ggfff.........",
        "...ggf..........",
        "................"]),
    "spuerzahn": (dict(c="#8a6640", t="#b08850", n="#6a4a2c", w="#f0e8d8", h="#c8bca4", d="#8a7c68"), "#2a221c", [
        "................",
        "...c.......c....",
        "..c.........c...",
        "..c.........c...",
        "..c.........c...",
        "...c.......c....",
        "....cc...cc.....",
        "......ctc.......",
        "......tnt.......",
        ".....wwwhh......",
        ".....wwwhd......",
        ".....wwhhd......",
        "......wwhd......",
        "......wwd.......",
        ".......w........",
        "................"]),
    "blinkpfote": (dict(f="#dedeaa", h="#f4f4d6", d="#b4b27c", k="#c8b04a", n="#1e1434", s="#e488ff", p="#a465c4"), "#55532f", [
        ".......kk.......",
        "......k..k......",
        "......kkkk......",
        ".....kdffdk.....",
        ".....dffffd.....",
        ".....fhfffd.....",
        ".....fhfffd.....",
        ".....nnsnnn.....",
        "................",
        "....nnnnsnn.....",
        "....fhhfffd.....",
        "...fhhffffdd....",
        "...fhfffffdd....",
        "...pf.pf.pfd....",
        "...p..p..p......",
        "................"]),
    "ankerfrucht": (dict(r="#8b6590", k="#a77fab", h="#d8b0dc", d="#5b3f60", l="#f3d2ff", g="#c8b04a"), "#2e1a32", [
        ".......g........",
        "......gdg.......",
        ".......g........",
        ".....kkgkk......",
        "....khhgkkk.....",
        "...khhkgkkkr....",
        "...khkkgkkkr....",
        "..gkkkkgkkkrg...",
        "..gkklkgklkrg...",
        "..ggkkkgkkkgg...",
        "...ggkkgkkgg....",
        "....ggggggg.....",
        ".....rrgrr......",
        "......rgr.......",
        ".......g........",
        "................"]),
    "sprunggallerte": (dict(t="#2a1a50", m="#4a2f86", r="#8c62d6", s="#f3d2ff", p="#2fb0a8", q="#4fd0c4"), "#140b28", [
        "................",
        ".......s........",
        "......sss.......",
        ".....s.s.s......",
        ".......s........",
        "................",
        "....mmmmmmm.....",
        "..mmrrmmmmmmm...",
        ".mmrrmmsmmmmmm..",
        ".mmrmmmmmmsmmm..",
        ".tmmmmmmmmmmmt..",
        ".ttmmsmmmmmmtt..",
        "..ttttttmttttt..",
        "...pqtttttqp....",
        "....p.pqp.p.....",
        "................"]),
    "alte_kelle": (dict(s="#a8b0b8", h="#d0d8e0", d="#788088", b="#8a6a48", e="#6b4a30", g="#c8b04a"), "#2c2620", [
        "................",
        "..ss............",
        ".shhss..........",
        ".shhhhss........",
        "..shhhhhss......",
        "..shhhhhhdd.....",
        "...shhhhddd.....",
        "...shhhddsd.....",
        "....shddd..d....",
        "....sddd...dd...",
        ".....dd...gggb..",
        "..........ggbbe.",
        "...........gbbbe",
        "............bbbe",
        ".............bee",
        "................"]),
    "versatzkette": (dict(k="#8a8f98", c="#5c6068", z="#dcdaa4", h="#f4f2d0", d="#aeab74", n="#1e1434", l="#c35cf0"), "#24212c", [
        "....kckckck.....",
        "..kc.......ck...",
        ".k...........k..",
        ".c...........c..",
        ".k...........k..",
        ".c...........c..",
        "..k.........k...",
        "..c.........c...",
        "...kc.....ck....",
        ".....zzhzz......",
        ".....zzhzd......",
        ".....nnlnn......",
        "................",
        "......nnlnn.....",
        ".......zhd......",
        ".......zd......."]),
    "kantenband": (dict(f="#dcdca4", d="#b9b97c", n="#1e1434", m="#33235a", s="#e488ff", k="#8a8f98"), "#3c3a26", [
        "................",
        "......kkk.......",
        ".....k...k......",
        ".....k...k......",
        "..ffffkkkffff...",
        ".ffddffffddfff..",
        ".fnnnnnnnnnnff..",
        ".dnsnnmmnnsndf..",
        ".ffnnnnnnnnfff..",
        "..dfff.fffffd...",
        "...df...ffd.....",
        "...ffd..dff.....",
        "....ff...ffd....",
        "....dnn...nnd...",
        ".....s.....s....",
        "................"]),
    "einsiedlerschale": (dict(w="#efe6f2", r="#cdbfd2", d="#a894b0", n="#1e1434", l="#c868f0", k="#8a8f98"), "#4a3a54", [
        ".....kkkkk......",
        "....k.....k.....",
        "....k.....k.....",
        ".....k...k......",
        "....rrwwwrr.....",
        "...wwwrrrwww....",
        "..wwwwwwwwwww...",
        "..wrrwwwwwrrw...",
        "..wwwwwwwwwww...",
        "..nnlnnnnnlnn...",
        "..rwwrrwrrwwr...",
        "..rwwwwwwwwwr...",
        "..drrwwwwwrrd...",
        "...ddrrrrrdd....",
        ".....ddddd......",
        "................"]),
    "abgewandte_maske": (dict(h="#b39a8a", l="#cdb6a6", d="#8a746c", a="#f4ecdc", b="#4a6a8c", s="#1d1922", t="#2e2636", v="#c868f0", k="#5f5076"), "#161218", [
        "................",
        "....hhhhsss.....",
        "...llhhhsssss...",
        "..llhhhhssstss..",
        "..lhhhhhssssts..",
        "k.hdddhhsssss.k.",
        ".khaabhhsvvvsk..",
        "..hhhhhdsvvvs...",
        "..hhhhhdsssss...",
        "..hhhhddsssss...",
        "...hhhhhssss....",
        "...hhddhssts....",
        "....hhhhsss.....",
        ".....hhhss......",
        "......hhs.......",
        "................"]),
    "vergessensstaub": (dict(g="#8a8296", l="#b8b0c6", d="#584c66", n="#3a3244", s="#e488ff", b="#8a6a48", e="#6b4a30"), "#231c2a", [
        "................",
        ".....s....s.....",
        "..........l.....",
        ".......s.ll.....",
        "....l...lll.s...",
        ".......lggl.....",
        "..s...lgggll....",
        ".....lggdggll...",
        "...llggdgsgggl..",
        "..bbgggggggggbb.",
        "..ebbbbbbbbbbbe.",
        "...ebbbbbbbbbe..",
        "....ebbbbbbbe...",
        ".....eeeeeee....",
        "................",
        "................"]),
    "abgrundhorn": (dict(f="#6a5596", d="#342a5c", h="#8d78b6", l="#c868f0", w="#ffe0ff", g="#c8b04a", k="#d8cfe8"), "#14102a", [
        "................",
        ".............gg.",
        "............ghg.",
        "...........dhg..",
        "..........dhf...",
        ".........dhff...",
        "........dhfd....",
        ".......ghfd.....",
        "......gghg......",
        ".....dhgg.......",
        "..ddhhffd.......",
        ".dlwhffd........",
        ".dllhfd.........",
        ".dwlld..........",
        "..ddd...........",
        "................"]),
    "letzter_bauplan": (dict(p="#e9dfc2", s="#cbbd94", d="#9a8a60", l="#9a5ac0", v="#c868f0", r="#8a3a5a", g="#d2b04c"), "#2a2036", [
        "................",
        "..ddddddddddd...",
        ".dssssssssssgd..",
        ".ddddddddddddd..",
        "..pppppppppps...",
        "..pllllllllps...",
        "..plppplppl.s...".replace(".s", "ps"),
        "..plpvplppvps...",
        "..plvvvllllps...",
        "..plpvppplpps...",
        "..plppppplpps...",
        "..plllllllpps...",
        "..ppppppppprr...",
        ".dddddddddrrrd..",
        ".dsssssssssrgd..",
        "..ddddddddddd..."]),
    "handblasebalg": (dict(h="#5c2a35", i="#7a3c48", l="#8a4630", d="#6a3422", m="#c8963c", g="#ff8a2a"), "#1e0e12", [
        "................",
        "..hh........hh..",
        "..hih......hih..",
        "...hih....hih...",
        "....hihhhhih....",
        "....hiiiiiih....",
        "...mmmmmmmmmm...",
        "...llllllllll...",
        "...dddddddddd...",
        "...llllllllll...",
        "...dddddddddd...",
        "...mmmmmmmmmm...",
        ".....hmmmmh.....",
        "......mmmm......",
        ".......mm.......",
        ".......gg......."]),
    "kettenhaken": (dict(e="#5c6470", h="#8a94a2", d="#3a4048", s="#58d8e8", l="#d8ffff"), "#14181e", [
        "................",
        "..........hhh...",
        ".........h..ee..",
        ".........h...e..",
        "..........hhe...",
        ".........e......",
        "........h.e.....",
        "........e.h.....",
        ".......e.e......",
        "......h.e.......",
        "......e.h.......",
        "..s...hee.......",
        "..ls..dd........",
        "..sddddd........",
        "...dddd.........",
        "................"]),
    "radsporn": (dict(k="#d8c8a8", h="#f0e6cc", d="#a08a68", g="#ff7a2a", l="#ffd060"), "#3a2c1c", [
        "................",
        ".......l........",
        "...g..khk..g....",
        "....kkhkkkk.....",
        "...khk.d.kkk....",
        "...kk..d..kk....",
        "..khk..d..kkk...",
        ".lkkddd.dddkkl..",
        "..kkk..d..kkk...",
        "...kk..d..kk....",
        "...kkk.d.kkk....",
        "....kkkkkkd.....",
        "...g..kkd..g....",
        ".......l........",
        "................",
        "................"]),
    "steingriff": (dict(s="#6a3a3e", h="#86504e", d="#4e2a30", n="#1e1418", g="#ff6a2a"), "#180c0e", [
        "................",
        "...nn..nn.......",
        "...hs..hs.nn....",
        "...hs..hs.hs....",
        "...hs..hs.hs.nn.",
        "...hs..hs.hs.hs.",
        "...hsshhsshs.hs.",
        "...hhhhhhhhs.hs.",
        ".nnhsssgsshsshs.",
        ".hssssgggssssd..",
        "..hssssgssssd...",
        "...hssssssdd....",
        "....hssssd......",
        "....ddddd.......",
        "....hsssd.......",
        "................"]),
    "launenmaske": (dict(t="#2f7a74", r="#8a3040", g="#d8a83a", s="#3c3036", l="#8fe8f0", w="#f0e0c0"), "#120c10", [
        "................",
        "................",
        "...tttttttttt...",
        "..tttttttttttt..",
        "..tt..tttt..tt..",
        "..t....tt....t..",
        "..tttttttttttt..",
        "..tltttrrttttt..",
        "..tltttrrttltt..",
        "..tlttttttttlt..",
        "..ttt......ttt..",
        "...t..tttt..t...",
        "...gtttttttt.g..",
        "....gggggggg....",
        "......gggg......",
        "................"]),
    "scherbenkranz": (dict(s="#4b4a50", h="#68676d", d="#36353a", g="#ff6a1e", l="#ffb040", w="#fff0b0"), "#1e1d22", [
        "................",
        "......hhh.......",
        "......hss.......",
        "..hh..dsd..hh...",
        ".hss.......hss..",
        ".dsd..ggg..dsd..",
        ".....glllg......",
        "....gllwllg.....",
        "....glwwwlg.....",
        "....gllwllg.....",
        ".hh..glllg..hh..",
        ".hss..ggg..hss..",
        ".dsd.......dsd..",
        "......hhh.......",
        "......hss.......",
        "......dsd......."]),
    "reiherfaecher": (dict(l="#ffd060", g="#ff8a3a", r="#c8441c", s="#5a2a20", h="#8a4a34"), "#2a1412", [
        "................",
        ".......gg.......",
        "...gg..gl..gg...",
        "...glr.gl.rlg...",
        "....glrglrlg....",
        ".gg..glglglg.gg.",
        ".glr.rglglr.rlg.",
        "..glr.rglr.rlg..",
        "...glrrglrrlg...",
        "....rlrgrrlr....",
        ".....rrsrrr.....",
        ".......ss.......",
        ".......sh.......",
        ".......ss.......",
        ".......sh.......",
        "................"]),
    "suehneglocke": (dict(k="#6c6562", K="#8a827e", g="#a8843a", h="#e0c070", d="#6e5220", n="#4a3614", r="#ff7a2a"), "#1e160c", [
        "................",
        "......kKKk......",
        "......k..k......",
        "......kKKk......",
        ".......hg.......",
        ".....hhggdd.....",
        "....hhggggdd....",
        "....hhggrgdd....",
        "....hggrgggd....",
        "....hgggrggd....",
        "...hhgrgggddd...",
        "...hggggggggd...",
        "..hhhggggggddd..",
        "..nnnnnnnnnnnn..",
        ".......KK.......",
        "................"]),
    "rettungsanker": (dict(k="#6c6562", h="#5a5258", s="#3e383e", d="#2a2226", g="#ff7a2a", r="#a83a16", l="#ffc060"), "#120e10", [
        "......kkkk......",
        ".....k....k.....",
        ".....k....k.....",
        "......kkkk......",
        ".......hs.......",
        "....hhhhssss....",
        "....dddhsddd....",
        ".......hs.......",
        ".......hs.......",
        "..h....hs....s..",
        ".hhs...hs...hss.",
        ".hs....gr....ss.",
        ".hss..gllg..sss.",
        "..hssgglrggsss..",
        "...ddsgrrgsdd...",
        ".....dddddd....."]),
    "seelenbalsam": (dict(k="#8a6640", K="#5e4428", g="#b8a878", l="#e8c868", w="#fff4c8", s="#6ac8c0", d="#8a7a50"), "#3a2a1c", [
        "................",
        ".....kkkkkk.....",
        ".....kKKKKk.....",
        "......gggg......",
        ".....glllld.....",
        "....gllwlllg....",
        "...gllwwlslld...",
        "...glwwllsslg...",
        "...gllllssslg...",
        "...glsllsslld...",
        "...glssllllsd...",
        "...gllsslllsd...",
        "....gllllllg....",
        ".....dddddd.....",
        "................",
        "................"]),
    "schattenstein": (dict(d="#1a1424", b="#2e2440", h="#4a3a66", v="#8a5cd8", w="#d0b4ff"), "#0a0810", [
        "................",
        "................",
        "......hhhh......",
        "....hhhbbbbb....",
        "...hhbbbbbbbd...",
        "...hbbbvvbbbd...",
        "..hbbbvwwvbbbd..",
        "..hbbvwddwvbbd..",
        "..hbbbvwwvbbbd..",
        "..bbbbbvvbbbdd..",
        "...bbbbbbbbbd...",
        "...bbbbbbbbdd...",
        "....dbbbbddd....",
        "......dddd......",
        "................",
        "................"]),
    "sturmfaecher": (dict(s="#6a4a2c", a="#3c4a68", b="#5c7098", h="#8ca4cc", w="#dce8fc", y="#ffd84a"), "#1a2238", [
        "................",
        ".......ww.......",
        "....w.whhw.w....",
        "...whwhhhhwhw...",
        "..whhwhbbhwhhw..",
        ".whhbhhbbhhbhhw.",
        ".whbbbhbbhbbbhw.",
        "..hbbbhbbhbbbh..",
        "..habbbaabbbah..",
        "...aabbaabbaa...",
        "....aabaabaa....",
        ".....aayyaa.....",
        "......yyyy......",
        ".......ss.......",
        ".......ss.......",
        "................"]),
    "mondamulett": (dict(l="#6a4a30", w="#f4faff", b="#d0e0f0", d="#a8b8cc", m="#9ac8ff", M="#d8ecff"), "#3a4660", [
        "................",
        "....l......l....",
        "...l........l...",
        "...l........l...",
        "...l........l...",
        "....l......l....",
        "..w..l.ll.l..w..",
        "..wb..lwwl..wb..",
        "..wbb.wbbw.wbb..",
        "...wbbwmMwbbd...",
        "....wbmMMmbd....",
        ".....bmMMmd.....",
        "......bmmd......",
        ".......bd.......",
        "................",
        "................"]),
    "sternenamulett": (dict(l="#8a7a5c", n="#1c2460", b="#34409a", h="#5c6cd0", w="#ffffff", y="#ffe89a"), "#0c1030", [
        "................",
        "....l......l....",
        "...l........l...",
        "...l........l...",
        "...l........l...",
        "....l......l....",
        ".....l.yy.l.....",
        "......lyyl......",
        ".....hhbbbn.....",
        "....hhwbbbbn....",
        "....hbbbywbn....",
        "....bbybbbbn....",
        ".....bbbwnn.....",
        "......bbnn......",
        ".......nn.......",
        "................"]),
    "lederschwingen": (dict(k="#74493a", d="#8a4430", g="#a8583c", h="#c47850", w="#cdbf9c"), "#38201a", [
        "................",
        "...w........w...",
        "...kk......kk...",
        "..kkhk....khkk..",
        "..khgk....kghk..",
        ".kkhggk..kgghkk.",
        ".khggdk..kdgghk.",
        ".khgkgk..kgkghk.",
        ".khgkgd..dgkghk.",
        ".kggkgd..dgkggk.",
        ".kgdkgd..dgkdgk.",
        ".kg.kgd..dgk.gk.",
        ".k..kd....dk..k.",
        "....k......k....",
        "................",
        "................"]),
    "wurmzahnspeer": (dict(z="#f4ecd0", b="#dccfa0", d="#b09c6a", s="#6a4a2c", S="#8a6640", r="#a8442a"), "#2a1e10", [
        "................",
        ".............zz.",
        "............zbz.",
        "...........zbd..",
        "..........zbbd..",
        "..........bbd...",
        ".........rdd....",
        "........Srr.....",
        ".......Ss.r.....",
        "......Ss........",
        ".....Ss.........",
        "....Ss..........",
        "...Ss...........",
        "..Ss............",
        ".Ss.............",
        "................"]),
    "stacheldolch": (dict(b="#2a1a18", h="#5a3c34", g="#7a9a2c", G="#b8e03c", s="#6a4a2c", S="#8a6640", k="#cdbf9c"), "#0c0806", [
        "................",
        "................",
        "...........GG...",
        "..........Ggg...",
        ".........hgg....",
        "........hhb.....",
        ".......hhb......",
        "......hhb.......",
        "...k.hbb........",
        "....kbb.........",
        "....Skk.........",
        "...Ss..k........",
        "..Ss............",
        "..s.............",
        "................",
        "................"]),
    "sternenschwingen": (dict(n="#1c2460", b="#2c3888", h="#5060c0", w="#ffffff", y="#ffe89a"), "#0c1030", [
        "................",
        "................",
        "....hh....hh....",
        "...hbbh..hbbh...",
        "..hbbbb..bbbbh..",
        ".hbbwbb..bbbbbh.",
        ".hbbbbb..bbybbh.",
        ".hbbbbn..nbbbbh.",
        ".hbybbn..nbbwbh.",
        ".hbbbbn..nbbbbh.",
        ".hbbwn....nbbbh.",
        ".hbbbn....nybbh.",
        "..hbn......nbh..",
        "..hbn......nbh..",
        "................",
        "................"]),
}
# Steigeisen: Stiefel mit Zacken an der Sohle
STEIG = STIEFEL[:11] + [".oaaaao..oaaaao.", ".AoAoA...AoAoA..", ".A.A.A...A.A.A..", "................", "................"]

BOGEN = dict(s="#6a94b8", h="#b4d8ee", w="#f0fbff", d="#3e5a78", f="#dff2ff", p="#8a6640", i="#e0e0e0", k="#f4f4f4")
BOEGEN = {
    "frostbogen": [
        "................",
        ".......hwhhhh...",
        ".....hhsssssff..",
        "....hss....df...",
        "...hsd....f.....",
        "...hs....f......",
        "..hs....f.......",
        "..hs...f........",
        "..hs..f.........",
        "..hs.f..........",
        "..hsf...........",
        "..hd............",
        "..hf............",
        "..f.............",
        "................",
        "................"],
    "frostbogen_ziehen_0": [
        "................",
        "..i....hwhhhh...",
        "..ip.hhsssssff..",
        "....pss....df...",
        "...hsp.....f....",
        "...hs.p...f.....",
        "..hs...p..f.....",
        "..hs....p.f.....",
        "..hs.....pf.....",
        "..hs....ffk.....",
        "..hs.fff........",
        "..hdf...........",
        "..hf............",
        "..f.............",
        "................",
        "................"],
    "frostbogen_ziehen_1": [
        "................",
        "...i...hwhhhh...",
        "...ip.hsssssff..",
        "....phs....df...",
        "...hsdp....f....",
        "...hs..p...f....",
        "..hs....p...f...",
        "..hs.....p..f...",
        "..hs......p.f...",
        "..hs.......pf...",
        "..hs....fffk....",
        "..hd.fff........",
        "..hff...........",
        "..f.............",
        "................",
        "................"],
    "frostbogen_ziehen_2": [
        "................",
        "....i..hwhhhh...",
        "....iphsssssff..",
        "....hps....df...",
        "...hsdp....f....",
        "...hs..p....f...",
        "..hs....p...f...",
        "..hs.....p...f..",
        "..hs......p..f..",
        "..hs.......p.f..",
        "..hs........pf..",
        "..hd....ffffk...",
        "..hffff.........",
        "..f.............",
        "................",
        "................"],
}

EFFEKTE = {
    "entrueckung": (dict(o="#3a2c08", g="#a8841c", h="#d8b030", l="#f0d468", w="#e8e4d8"), [
        "..................",
        ".......oooo.......",
        ".....oollllooo....",
        "....olhhhhhhllo...",
        "...olhgggggghhlo..",
        "..olhgoooooogghlo.",
        "..olhgo....oghlo..",
        ".olhgo..oo..oghlo.",
        ".olhgo.owwo.oghlo.",
        ".olhgo.owwo..ohlo.",
        ".olhgo..ooo.oghlo.",
        "..olhgo....oghlo..",
        "..olhggooooghlo...",
        "...olhhgggghlo....",
        "....ollhhhhlo.....",
        ".....oolllloo.....",
        ".......oooo.......",
        ".................."]),
    "genuegsamkeit": (dict(o="#3a3834", g="#8a8680", h="#b0aca4", l="#d8d4c8", r="#8a2a3a", R="#c8506a"), [
        "..................",
        "......oooooo......",
        "....oorrrrrroo....",
        "...orrRRrrrrrro...",
        "...orRRrrrrrrro...",
        "..orrrrrrrrrrrro..",
        "..orrrrrrrrrrrro..",
        "..oorrrrrrrrrroo..",
        "...oorrrrrrrroo...",
        "....oooooooooo....",
        ".....l.h..h.l.....",
        ".....l.h..h.l.....",
        "....l..h..h..l....",
        "....l.h....h.l....",
        "...l..h....h..l...",
        "...g.g......g.g...",
        "..................",
        ".................."]),
    "kaelteschutz": (dict(o="#1e3450", s="#5a98c8", h="#8cc8ec", w="#ffffff", m="#85735a", M="#6a5a45"), [
        "..................",
        "...oooooooooooo...",
        "..osssssssssssso..",
        "..oshhhhwwhhhhso..",
        "..oshwhhwwhhwhso..",
        "..oshhwhwwhwhhso..",
        "..oshhhwwwwhhhso..",
        "..oswwwwwwwwwwso..",
        "..oswwwwwwwwwwso..",
        "..oshhhwwwwhhhso..",
        "..oshhwhwwhwhhso..",
        "...oshhhwwhhhso...",
        "...oshhhwwhhhso...",
        "....oshhhhhhso....",
        ".....oshhhhso.....",
        "......osssso......",
        ".......oooo.......",
        ".................."]),
    "hitzeschutz": (dict(o="#4a2008", s="#b8641a", h="#e8983a", w="#fff0b0", y="#ffd060"), [
        "..................",
        "...oooooooooooo...",
        "..osssssssssssso..",
        "..oshhhhyyhhhhso..",
        "..oshyhhhhhhyhso..",
        "..oshhhyyyyhhhso..",
        "..oshhywwwwyhhso..",
        "..osyhywwwwyhyso..",
        "..osyhywwwwyhyso..",
        "..oshhywwwwyhhso..",
        "..oshhhyyyyhhhso..",
        "...osyhhhhhhyso...",
        "...oshhhyyhhhso...",
        "....oshhyyhhso....",
        ".....oshhhhso.....",
        "......osssso......",
        ".......oooo.......",
        ".................."]),
}


# ------------------------------------------------------------------ Ruestungsschichten (64x32, Vanilla-Aufteilung)
def flaechen(u, v, w, h, d):
    """Seitenflaechen eines Quaders im Vanilla-Aufbau: Name -> (x, y, breite, hoehe)."""
    return {"oben": (u + d, v, w, d), "unten": (u + d + w, v, w, d), "rechts": (u, v + d, d, h), "vorn": (u + d, v + d, w, h),
            "links": (u + d + w, v + d, d, h), "hinten": (u + 2 * d + w, v + d, w, h)}


def ton(muster, x, y, w, h):
    """Farbzeichen einer Stelle: ruhige Flaechen mit einem einfachen Muster."""
    if muster == "straehnen":
        # wenige lange Haarstraehnen
        return "h" if (x * 3 + 1) % 8 == 0 and y % 5 < 3 else "d" if (x * 3 + 5) % 8 == 0 and y % 5 > 2 else "b"
    if muster == "schuppen":
        return "d" if (x + (y // 3) * 2) % 4 == 0 or y % 3 == 2 and (x + (y // 3) * 2) % 4 != 2 else "h" if y % 3 == 0 and (x + (y // 3) * 2) % 4 == 2 else "b"
    if muster == "baender":
        return "h" if y % 4 == 0 else "d" if y % 4 == 3 else "b"
    if muster == "falten":
        return "h" if x % 4 == 1 else "d" if x % 4 == 3 else "b"
    if muster == "flecken":
        return "a" if (x // 2 + y // 3) % 4 == 0 else "b" if (x // 2 + y // 3) % 4 != 2 else "d"
    if muster == "dornen":
        return "A" if x % 4 == 1 and y % 4 == 1 else "d" if x % 4 == 1 and y % 4 == 2 else "h" if x % 4 == 3 and y % 4 == 3 else "b"
    return "b"


def schicht(name, zweite):
    pal, form, muster = SAETZE[name]
    img = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    px = img.load()

    def fuelle(rechteck, von=0, bis=99, saum_oben=False, saum_unten=False, frei=None):
        x0, y0, w, h = rechteck
        bis = min(bis, h)
        for y in range(von, bis):
            for x in range(w):
                if frei and frei(x, y):
                    continue
                c = ton(muster, x, y, w, h)
                if saum_unten and y == bis - 1 or saum_oben and y == von:
                    c = "A" if x % 2 == 0 and form == "fell" else "a"
                elif y == bis - 1:
                    c = "d"
                px[x0 + x, y0 + y] = f(pal[c])

    if not zweite:
        kopf = flaechen(0, 0, 8, 8, 8)
        offen = (lambda x, y: 1 <= x <= 6 and 2 <= y <= 6) if form == "fell" else (lambda x, y: y >= 3 and 1 <= x <= 6 or y >= 6)
        fuelle(kopf["oben"])
        fuelle(kopf["hinten"], bis=8 if form == "fell" else 6, saum_unten=True)
        for seite in ("rechts", "links"):
            fuelle(kopf[seite], bis=8 if form == "fell" else 6, saum_unten=True)
        fuelle(kopf["vorn"], frei=offen, saum_unten=form == "fell")
        x0, y0, _, _ = kopf["vorn"]
        # Rand der Oeffnung
        for x in range(8):
            if px[x0 + x, y0 + (1 if form == "fell" else 2)][3]:
                px[x0 + x, y0 + (1 if form == "fell" else 2)] = f(pal["A" if x % 2 == 0 else "a"])
        rumpf = flaechen(16, 16, 8, 12, 4)
        for seite in ("rechts", "links", "hinten", "vorn"):
            fuelle(rumpf[seite], bis=12 if form == "fell" else 11, saum_unten=True)
        fuelle(rumpf["oben"])
        x0, y0, _, _ = rumpf["vorn"]
        for y in range(0, 11):
            if form == "fell":
                px[x0 + 3, y0 + y] = f(pal["A"])
                px[x0 + 4, y0 + y] = f(pal["a"])
            elif y == 1:
                for x in range(1, 7):
                    px[x0 + x, y0 + y] = f(pal["A" if 2 < x < 5 else "a"])
        arm = flaechen(40, 16, 4, 12, 4)
        fuelle(arm["oben"])
        for seite in ("rechts", "links", "hinten", "vorn"):
            fuelle(arm[seite], bis=9 if form == "fell" else 5, saum_unten=True)
        bein = flaechen(0, 16, 4, 12, 4)
        for seite in ("rechts", "links", "hinten", "vorn"):
            fuelle(bein[seite], von=7, saum_oben=True)
        fuelle(bein["unten"])
        if name == "steigeisen":
            for seite in ("rechts", "links", "hinten", "vorn"):
                x0, y0, w, h = bein[seite]
                for x in range(0, w, 2):
                    px[x0 + x, y0 + 11] = f(pal["A"])
    else:
        rumpf = flaechen(16, 16, 8, 12, 4)
        for seite in ("rechts", "links", "hinten", "vorn"):
            fuelle(rumpf[seite], von=8, saum_oben=True)
        bein = flaechen(0, 16, 4, 12, 4)
        for seite in ("rechts", "links", "hinten", "vorn"):
            fuelle(bein[seite], bis=10, saum_unten=True)
        fuelle(bein["oben"])
    return img


def elytren():
    """Ein Fluegel wie bei Vanilla nur auf der Rueckseite (36, 2), dazu die schmale Aussenkante (22). Nachtblau mit Sternen."""
    img = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    px = img.load()
    blau = ["#1c2460", "#243074", "#2c3888", "#3a489c", "#5060c0"]
    for x in range(31, 40):
        px[x, 0] = f(blau[0 if x < 34 else 3])
    for y in range(20):
        links, rechts = max(0, (y - 7) // 4), min(9, 6 + y // 2)
        for x in range(links, rechts + 1):
            px[36 + x, 2 + y] = f(blau[4 if x == rechts and y > 5 else min(3, y // 5)])
        if y > 8:
            px[22, 2 + y] = f(blau[4])
    for x, y, c in ((2, 3, "#ffffff"), (5, 5, "#ffe89a"), (2, 8, "#ffe89a"), (6, 10, "#ffffff"), (4, 13, "#ffffff"), (7, 15, "#ffe89a"), (5, 18, "#ffffff")):
        px[36 + x, 2 + y] = f(c)
    return img


def lederfluegel():
    """Fluegel des Schwingdrachen im Aufbau von elytren(): rostrote Haut mit hellen Fingerknochen, der Saum haengt dazwischen durch."""
    img = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    px = img.load()
    for x in range(31, 40):
        px[x, 0] = f("#5a3a2e" if x < 34 else "#8a5c46")
    for y in range(20):
        links, rechts = max(0, (y - 7) // 4), min(9, 6 + y // 2)
        for x in range(links, rechts + 1):
            saum = (20, 18, 17, 18, 20, 18, 16, 17, 19, 20)[x]
            if y >= saum:
                continue
            finger = x == rechts and y > 4 or x == 4 + y // 9 or x == links and y > 6
            px[36 + x, 2 + y] = f("#74493a" if finger else "#5a2c22" if y == saum - 1 else "#c47850" if y > saum - 4 else "#8a4430" if y < 4 else "#a8583c")
        if y > 8:
            px[22, 2 + y] = f("#74493a")
    return img


def pfeil(feder, hell, dunkel):
    """Pfeil im Vanilla-Aufbau: Seitenansicht (16x5) und Rueckansicht (5x5)."""
    img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    px = img.load()
    for x in range(1, 13):
        px[x, 2] = f("#8a6640" if x % 4 else "#6a4a2c")
    for x, y, c in ((13, 1, "#e0e0e0"), (13, 2, "#ffffff"), (13, 3, "#a0a4a8"), (14, 2, "#e0e0e0"), (12, 2, "#a0a4a8"), (15, 2, "#c8ccd0")):
        px[x, y] = f(c)
    for x in range(0, 4):
        px[x, 1] = f(hell)
        px[x, 3] = f(feder)
    for x in range(0, 3):
        px[x, 0] = f(feder)
        px[x, 4] = f(dunkel)
    px[0, 2] = f("#6a4a2c")
    for i in range(5):
        px[i, 7] = f(feder)
        px[2, 5 + i] = f(hell)
    px[2, 7] = f("#8a6640")
    return img


# ------------------------------------------------------------------ Besatz (Schmiedevorlagen) und Schmuck (Iron's Jewelry)
# Farben von hell nach dunkel
BESATZ = {
    "silbermoos": ("silbermoos", "#dfe9e6", ["#ffffff", "#e6eeec", "#d4e0dc", "#c4d2ce", "#a8b8b4", "#8a9a96", "#6e7c78", "#5a6260"]),
    "nordlichtfell": ("nordlichtfell", "#6ae0a8", ["#d8ffe8", "#a0f4c8", "#6ae0a8", "#4ac0a0", "#5c94c0", "#7a6cc8", "#6a48a8", "#48307c"]),
    "bernstein": ("bernsteinsplitter", "#f0a020", ["#fff0b0", "#ffd870", "#f8bc40", "#f0a020", "#d08010", "#a86008", "#804406", "#5a2e04"]),
    "kristall": ("kristallsplitter", "#b48cf0", ["#f8f0ff", "#e4d0ff", "#ccacff", "#b48cf0", "#9468d4", "#744cb0", "#563688", "#3c2464"]),
    "mond": ("mondsplitter", "#9ac8ff", ["#ffffff", "#ecf6ff", "#d8ecff", "#bcdcff", "#9ac8ff", "#6a98d8", "#4a70a8", "#324c78"]),
    "tiefenperle": ("tiefenperle", "#5a78c8", ["#e8f0ff", "#b8c8f4", "#8ca4e4", "#6a88d4", "#5070bc", "#3c549c", "#2c3c78", "#1e2854"]),
    "gelbes_tuch": ("gelbes_tuch", "#d8b030", ["#fff4c0", "#fae8a0", "#f0d468", "#d8b030", "#c09a24", "#a8841c", "#806414", "#5a4410"]),
    "mantelfetzen": ("mantelfetzen", "#b89a50", ["#f4ecc8", "#e4d4a0", "#ccb878", "#b89a50", "#9a7e3c", "#7a6230", "#5a4824", "#3e3018"]),
    "nahtgarn": ("nahtgarn", "#8a2a3a", ["#f0b0b8", "#d87888", "#b84a5a", "#8a2a3a", "#702030", "#561826", "#3e101c", "#2a0a12"]),
    "prachtfeder": ("prachtfeder", "#2ac8c0", ["#d0fff8", "#90f0e4", "#54dcd0", "#2ac8c0", "#1ca0a4", "#147c88", "#0e5a68", "#0a3e4a"]),
}
MUSTER = ["coast", "sentry", "dune", "wild", "ward", "eye", "vex", "tide", "snout", "rib", "spire", "wayfinder", "shaper", "silence", "raiser", "host",
          "flow", "bolt"]
# Name: Zutat, Attribut, Wert, Rechenart, guter Effekt, schlechter Effekt
SCHMUCK = {
    "bernstein": ("bernsteinsplitter", "minecraft:generic.armor", 1.5, "add_value", "minecraft:resistance", "minecraft:slowness"),
    "kristall": ("kristallsplitter", "minecraft:generic.armor_toughness", 2.0, "add_value", "minecraft:absorption", "minecraft:mining_fatigue"),
    "mond": ("mondsplitter", "minecraft:generic.luck", 1.0, "add_value", "minecraft:night_vision", "minecraft:glowing"),
    "tiefenperle": ("tiefenperle", "minecraft:generic.oxygen_bonus", 2.0, "add_value", "minecraft:water_breathing", "minecraft:darkness"),
}


def js(pfad, inhalt):
    os.makedirs(os.path.dirname(pfad), exist_ok=True)
    with open(pfad, "w", encoding="utf-8", newline="\n") as d:
        json.dump(inhalt, d, indent=2, ensure_ascii=False)
        d.write("\n")


def bild(img, *pfad):
    ziel = os.path.join(ASSETS, "textures", *pfad) + ".png"
    os.makedirs(os.path.dirname(ziel), exist_ok=True)
    img.save(ziel)


# ------------------------------------------------------------------ Rezepte
def zutat(z):
    if z.startswith("#"):
        return {"tag": z[1:]}
    return {"item": z if ":" in z else "fremde:" + z}


def geformt(name, muster, zeichen, anzahl=1, ergebnis=None, art="equipment"):
    js(os.path.join(DATEN, "fremde", "recipe", name + ".json"), {
        "type": "minecraft:crafting_shaped", "category": art, "pattern": muster, "key": {k: zutat(z) for k, z in zeichen.items()},
        "result": {"id": ergebnis if ergebnis and ":" in ergebnis else "fremde:" + (ergebnis or name), "count": anzahl}})


def formlos(name, zutaten, anzahl=1, ergebnis=None, art="misc"):
    js(os.path.join(DATEN, "fremde", "recipe", name + ".json"), {
        "type": "minecraft:crafting_shapeless", "category": art, "ingredients": [zutat(z) for z in zutaten],
        "result": {"id": ergebnis if ergebnis and ":" in ergebnis else "fremde:" + (ergebnis or name), "count": anzahl}})


def schmieden(name, vorlage, grund, zusatz):
    """Schmiedetisch: Verzauberungen und Besatz bleiben erhalten."""
    js(os.path.join(DATEN, "fremde", "recipe", name + ".json"), {
        "type": "minecraft:smithing_transform", "template": zutat(vorlage), "base": zutat(grund), "addition": zutat(zusatz),
        "result": {"id": "fremde:" + name, "count": 1}})


# Satz: Material, Grundruestung, Material je Teil (Helm, Brust, Beine, Stiefel)
REZEPT_SAETZE = {
    "moosfell": ("moosfell", "leather", (2, 3, 3, 2)), "dornen": ("dornenfaser", "leather", (3, 3, 3, 3)),
    "platten": ("panzerplatte", "iron", (2, 3, 3, 2)), "steinschuppen": ("steinschuppe", "iron", (2, 3, 3, 2)),
    "schlinger": ("schlingerschuppe", "leather", (2, 3, 3, 2)), "baerenfell": ("baerenfell", "leather", (2, 3, 3, 2)),
    "glutfell": ("glutfell", "leather", (2, 3, 3, 2)), "firnpelz": ("firnpelz", "leather", (2, 3, 3, 2)),
    "wandler": ("wandlerhaut", "leather", (2, 3, 3, 2)), "frostseide": ("frostseide", "leather", (2, 3, 3, 2)),
    "lindwurm": ("lindwurmschuppe", "iron", (2, 3, 3, 2)), "drachen": ("drachenschuppe", "diamond", (2, 3, 3, 2)),
    **{e + "drachen": (e + "schuppe", "diamond", (2, 3, 3, 2)) for e in ("wasser", "luft", "licht", "schatten")}, "erddrachen": ("erdschuppe", "diamond", (2, 3, 3, 2))}
VANILLA = {"helm": "helmet", "brust": "chestplate", "beine": "leggings", "stiefel": "boots"}


# Urschuppe eingearbeitet (13-echte-drachen.md, Abschnitt 19): Farben der Ruestung, Element der Schuppe
UR = {"drachen": ("feuer", dict(o="#0c0808", d="#1a1012", b="#2a1a18", h="#46302c", a="#d8480e", A="#ff9a30")),
      "erddrachen": ("erde", dict(o="#0a0c08", d="#181a14", b="#2a2a22", h="#46463a", a="#3e9a22", A="#86e03a")),
      "wasserdrachen": ("wasser", dict(o="#060c12", d="#0c1a24", b="#122a36", h="#24485a", a="#1480b8", A="#38d8f0")),
      "luftdrachen": ("luft", dict(o="#0e121a", d="#1c2430", b="#2c3646", h="#4a586e", a="#7ab4e8", A="#d8f0ff")),
      "lichtdrachen": ("licht", dict(o="#16120a", d="#2a241a", b="#40382a", h="#625640", a="#e8a820", A="#fff0a8")),
      "schattendrachen": ("dunkelheit", dict(o="#06040a", d="#100c18", b="#1c1428", h="#342648", a="#7020c0", A="#c050ff"))}


def urruestung(symbol):
    """Aussehen und Schmiederezepte. Das Ergebnis ist dasselbe Ruestungsteil mit den Komponenten urkraft und unbreakable."""
    for satz, (element, pal) in UR.items():
        SAETZE[satz + "_ur"] = (pal,) + SAETZE[satz][1:]
        for lage, innen in ((1, False), (2, True)):
            bild(schicht(satz + "_ur", innen), "models", "armor", satz + "_ur_layer_" + str(lage))
        for teil in VANILLA:
            name = satz + "_" + teil
            symbol(name + "_ur", male(pal, FORMEN[SAETZE[satz][1]][teil]))
            js(os.path.join(ASSETS, "models", "item", name + ".json"), {"parent": "minecraft:item/generated", "textures": {"layer0": "fremde:item/" + name},
                                                                       "overrides": [{"predicate": {"fremde:ur": 1}, "model": "fremde:item/" + name + "_ur"}]})
            js(os.path.join(DATEN, "fremde", "recipe", name + "_ur.json"), {
                "type": "minecraft:smithing_transform", "template": zutat("drachenblut"), "base": zutat(name),
                "addition": {"type": "neoforge:components", "items": "fremde:urschuppe", "components": {"fremde:urschuppe": element}},
                "result": {"id": "fremde:" + name, "count": 1, "components": {"fremde:urkraft": True, "minecraft:unbreakable": {}}}})
        del SAETZE[satz + "_ur"]


def rezepte():
    geformt("drachenaltar", ["GBG", " S ", "PPP"], {"G": "minecraft:gold_block", "B": "drachenblut", "S": "minecraft:deepslate_bricks", "P": "minecraft:polished_deepslate"})
    for satz, (material, grund, mengen) in REZEPT_SAETZE.items():
        for teil, menge in zip(("helm", "brust", "beine", "stiefel"), mengen):
            geformt(satz + "_" + teil, {2: ["MGM"], 3: [" M ", "MGM"]}[menge], {"M": material, "G": "minecraft:" + grund + "_" + VANILLA[teil]})
    geformt("distelstiefel", ["MGM"], {"M": "distelfell", "G": "minecraft:leather_boots"})
    geformt("steigeisen", [" G ", "MMM"], {"M": "hornspaene", "G": "minecraft:iron_boots"})
    geformt("leise_sohlen", ["MGM", " M "], {"M": "eulenfeder", "G": "minecraft:leather_boots"})
    geformt("lotstiefel", ["K", "G"], {"K": "schwerekern", "G": "minecraft:iron_boots"})
    geformt("salamanderstiefel", ["MGM", " M "], {"M": "salamanderhaut", "G": "minecraft:leather_boots"})
    geformt("aschentreter", ["MGM", "M M"], {"M": "russfell", "G": "minecraft:leather_boots"})
    geformt("krustenschild", [" K ", "KSK"], {"K": "schlackenkruste", "S": "minecraft:shield"})
    geformt("pechpfeil", ["F", "S", "K"], {"F": "minecraft:flint", "S": "#c:rods/wooden", "K": "pechfeder"}, 4)
    geformt("kettenleine", [" K ", "KLK", " K "], {"K": "kettenglied", "L": "minecraft:lead"})
    geformt("wurzelpfeife", ["W", "S", "S"], {"W": "klagewurzel", "S": "#c:rods/wooden"})
    geformt("falterlaterne", ["R", "L", "R"], {"R": "rauchstaub", "L": "minecraft:lantern"}, art="misc")
    geformt("glutsalbe", ["H", "M", "B"], {"H": "gluthaut", "M": "minecraft:magma_cream", "B": "minecraft:bowl"}, art="misc")
    geformt("rettungsanker", [" K ", "IKI", " S "], {"K": "kettenglied", "I": "minecraft:iron_ingot", "S": "schwarzglut"})
    formlos("seelenbalsam", ["bussstein", "pechfeder", "minecraft:honey_bottle", "minecraft:glowstone_dust"], 2)
    formlos("rauchbeutel", ["aschenflaum", "minecraft:charcoal", "minecraft:string"], 2)
    formlos("sporenduenger", ["glutspore", "minecraft:bone_meal", "minecraft:bone_meal"], 4)
    formlos("schwammsuppe", ["rueckenpilz", "rueckenpilz", "minecraft:bowl"])
    geformt("wirrpfeil", ["G", "S", "F"], {"G": "wirrgeweih", "S": "#c:rods/wooden", "F": "minecraft:feather"}, 6)
    geformt("spuerzahn", [" T ", "T T", " Z "], {"T": "minecraft:string", "Z": "schlingerzahn"})
    geformt("handblasebalg", ["S S", "BBB", " G "], {"S": "#c:rods/wooden", "B": "balgleder", "G": "#c:ingots/gold"})
    geformt("kettenhaken", ["  C", " C ", "DH "], {"C": "minecraft:chain", "D": "seelendocht", "H": "minecraft:tripwire_hook"})
    geformt("radsporn", [" S ", "SIS", " S "], {"S": "radspeiche", "I": "#c:ingots/iron"})
    geformt("steingriff", ["N N", "NLN", " L "], {"N": "steinnagel", "L": "minecraft:leather"})
    geformt("launenmaske", ["MMM", "MTM", " G "], {"M": "maskensplitter", "T": "minecraft:ghast_tear", "G": "#c:ingots/gold"})
    geformt("scherbenkranz", [" K ", "KCK", " K "], {"K": "kernsplitter", "C": "minecraft:magma_cream"})
    geformt("blinkpfote", [" G ", "FPF", " F "], {"G": "#c:nuggets/gold", "F": "blinkfell", "P": "minecraft:ender_pearl"})
    formlos("ankerfrucht", ["chorusknospe", "chorusknospe", "minecraft:chorus_fruit", "#c:nuggets/gold"], 2)
    formlos("sprunggallerte", ["leerengallerte", "minecraft:slime_ball"], 2)
    geformt("alte_kelle", ["I  ", "IL ", "  S"], {"I": "#c:ingots/iron", "L": "altes_lot", "S": "#c:rods/wooden"})
    geformt("versatzkette", ["K K", "ZPZ", " Z "], {"K": "minecraft:chain", "Z": "versatzzahn", "P": "minecraft:ender_pearl"})
    geformt("kantenband", [" P ", "LLL", "F F"], {"P": "minecraft:phantom_membrane", "L": "leerenhaut", "F": "#c:strings"})
    geformt("einsiedlerschale", [" K ", "SSS", " S "], {"K": "minecraft:chain", "S": "schalenstueck"})
    geformt("abgewandte_maske", ["G G", "GPG", " F "], {"G": "gesichtsscherbe", "P": "minecraft:ender_pearl", "F": "#c:strings"})
    formlos("vergessensstaub", ["hohlknochen", "hohlknochen", "#c:gems/amethyst", "minecraft:chorus_fruit"], 2)
    geformt("abgrundhorn", [" T ", "THT"], {"T": "abgrundtran", "H": "minecraft:goat_horn"})
    geformt("reiherfaecher", ["FFF", " S "], {"F": "glutfeder", "S": "#c:rods/wooden"})
    formlos("stimmenglas", ["geliehene_stimme", "minecraft:glass_bottle"])
    geformt("saeulenherz", ["K K", " B "], {"K": "minecraft:chain", "B": "basaltkern"})
    geformt("fahler_schleier", ["TNT", "T T"], {"T": "gelbes_tuch", "N": "nahtgarn"})
    geformt("gezeitenhelm", ["SPS", "SGS"], {"S": "schlingerschuppe", "P": "gezeitenperle", "G": "minecraft:iron_helmet"})
    # Wer die Neumondqualle erlegt, bekommt keine Tiefenperle, deshalb die Gezeitenperle
    schmieden("quallenhelm", "gezeitenperle", "gezeitenhelm", "quallenkrone")
    schmieden("uralter_harnisch", "steinschuppe", "steinschuppen_brust", "uraltpanzer")
    schmieden("sternenschwingen", "sternstaub", "minecraft:elytra", "sternenhaut")
    stock = "#c:rods/wooden"
    geformt("geweihklinge", ["G", "G", "S"], {"G": "geweih", "S": stock})
    geformt("geweihspitzhacke", ["GSG", " S "], {"G": "geweih", "S": stock})
    geformt("geweihaxt", ["GG", "GS", " S"], {"G": "geweih", "S": stock})
    geformt("geweihschaufel", ["G", "S", "S"], {"G": "geweih", "S": stock})
    geformt("geweihhacke", ["GG", " S", " S"], {"G": "geweih", "S": stock})
    geformt("riesenhammer", ["KBK", " S ", " S "], {"K": "riesenknochen", "B": "riesenknochenblock", "S": stock})
    geformt("riesenkeule", ["B", "K", "S"], {"B": "riesenknochenblock", "K": "riesenknochen", "S": stock})
    geformt("frostklinge", ["E", "G", "E"], {"E": "frostessenz", "G": "minecraft:diamond_sword"})
    geformt("wurmzahnspeer", ["Z", "S", "S"], {"Z": "wurmzahn", "S": stock})
    geformt("wyrmschaufel", ["WWW", " S ", " S "], {"W": "wyrmkralle", "S": stock})
    geformt("stacheldolch", ["D", "S"], {"D": "drachenstachel", "S": stock})
    geformt("spiegelschild", [" G ", "GSG", " G "], {"G": "minecraft:glass_pane", "S": "minecraft:shield"})
    geformt("lederschwingen", ["LSL", "L L", "L L"], {"L": "schwingenleder", "S": "segelhaut"})
    geformt("frostbogen", [" ST", "E T", " ST"], {"S": stock, "T": "frostseide", "E": "frostessenz"})
    geformt("kraehenpfeil", ["F", "S", "K"], {"F": "minecraft:flint", "S": stock, "K": "kraehenfeder"}, 4)
    geformt("windpfeil", ["F", "S", "K"], {"F": "minecraft:flint", "S": stock, "K": "windfeder"}, 4)
    geformt("schattenstein", [" E ", "EPE", " O "], {"E": "schattenessenz", "P": "minecraft:ender_pearl", "O": "minecraft:obsidian"})
    geformt("sturmfaecher", ["WFW", " S "], {"W": "windfeder", "F": "sturmschwingenfeder", "S": stock})
    geformt("mondamulett", [" T ", "T T", " G "], {"T": "minecraft:string", "G": "mondgeweih"})
    geformt("sternenamulett", [" T ", "T T", " G "], {"T": "minecraft:string", "G": "sternenschuppe"})
    geformt("gliederkette", ["G", "G", "K"], {"G": "gliederknochen", "K": "minecraft:chain"})
    geformt("tauschband", [" T ", "THT", " T "], {"T": "minecraft:string", "H": "tauschhaut"})
    geformt("traumfaenger", [" S ", "SKS", "F F"], {"S": "minecraft:string", "K": "traumkern", "F": "minecraft:feather"})
    geformt("stachelfalle", ["F F", "FSF"], {"F": "dornenfaser", "S": stock}, 4, art="misc")
    geformt("bernsteinblock", ["BB", "BB"], {"B": "bernsteinsplitter"}, art="building")
    formlos("bernsteinsplitter_aus_block", ["bernsteinblock"], 4, "bernsteinsplitter")
    # Harz: Pech fuer Fackeln, Kleber statt Schleim
    geformt("harz_fackeln", ["H", "S"], {"H": "harz", "S": stock}, 8, "minecraft:torch", art="misc")
    geformt("harz_klebriger_kolben", ["H", "P"], {"H": "harz", "P": "minecraft:piston"}, 1, "minecraft:sticky_piston", art="redstone")
    geformt("harz_leine", ["FF ", "FH ", "  F"], {"H": "harz", "F": "minecraft:string"}, 2, "minecraft:lead", art="misc")
    formlos("kristall_erfahrung", ["kristallsplitter", "kristallsplitter", "minecraft:glass_bottle"], 1, "minecraft:experience_bottle")
    formlos("prachtfeder_farbstoff", ["prachtfeder"], 2, "minecraft:cyan_dye")
    # Beide leuchten schon in der Hand, das hier ist fuer den Ueberschuss
    formlos("leuchtdruese_leuchtsteinstaub", ["leuchtdruese"], 2, "minecraft:glowstone_dust")
    formlos("glimmhaut_leuchttinte", ["glimmhaut", "minecraft:ink_sac"], 1, "minecraft:glow_ink_sac")
    formlos("bernstein_farbstoff", ["bernsteinsplitter"], 2, "minecraft:orange_dye")


def ergaenze_tag(*pfad, werte):
    """Haengt Werte an einen Tag an und laesst vorhandene stehen."""
    datei = os.path.join(DATEN, *pfad) + ".json"
    alt = {"replace": False, "values": []}
    if os.path.exists(datei):
        with open(datei, encoding="utf-8") as d:
            alt = json.load(d)
    neu = [w for w in werte if w not in alt["values"]]
    if neu or not os.path.exists(datei):
        alt["values"] += neu
        js(datei, alt)


def tags():
    it = ("minecraft", "tags", "item")
    v = lambda *n: ["fremde:" + x for x in n]
    helme = [s + "_helm" for s in VOLLE] + ["gezeitenhelm", "quallenhelm", "fahler_schleier", "hornhelm"]
    stiefel = [s + "_stiefel" for s in VOLLE] + ["distelstiefel", "steigeisen", "leise_sohlen", "lotstiefel", "salamanderstiefel", "aschentreter"]
    ergaenze_tag(*it, "head_armor", werte=v(*helme))
    ergaenze_tag(*it, "chest_armor", werte=v(*[s + "_brust" for s in VOLLE], "uralter_harnisch"))
    ergaenze_tag(*it, "leg_armor", werte=v(*[s + "_beine" for s in VOLLE]))
    ergaenze_tag(*it, "foot_armor", werte=v(*stiefel))
    ergaenze_tag(*it, "trimmable_armor", werte=v(*helme, *[s + "_brust" for s in VOLLE], "uralter_harnisch", *[s + "_beine" for s in VOLLE], *stiefel))
    ergaenze_tag(*it, "freeze_immune_wearables", werte=v(*[s + "_" + t for s in ("moosfell", "baerenfell", "firnpelz") for t in VANILLA]))
    ergaenze_tag(*it, "swords", werte=v("geweihklinge", "riesenkeule", "frostklinge", "gliederkette", "wurmzahnspeer", "stacheldolch"))
    ergaenze_tag(*it, "pickaxes", werte=v("geweihspitzhacke", "riesenhammer"))
    ergaenze_tag(*it, "axes", werte=v("geweihaxt"))
    ergaenze_tag(*it, "shovels", werte=v("geweihschaufel", "wyrmschaufel"))
    ergaenze_tag(*it, "hoes", werte=v("geweihhacke"))
    ergaenze_tag(*it, "arrows", werte=v("kraehenpfeil", "windpfeil", "pechpfeil", "wirrpfeil"))
    ergaenze_tag(*it, "enchantable", "bow", werte=v("frostbogen"))
    ergaenze_tag(*it, "enchantable", "durability", werte=v("frostbogen", "sternenschwingen", "lederschwingen", "schattenstein", "sturmfaecher"))
    ergaenze_tag(*it, "enchantable", "durability", werte=v("spiegelschild", "krustenschild", "basiliskenauge", "wurzelpfeife", "reiherfaecher", "handblasebalg", "kettenhaken", "blinkpfote", "alte_kelle", "abgrundhorn"))
    ergaenze_tag("c", "tags", "item", "tools", "shield", werte=v("spiegelschild", "krustenschild"))
    ergaenze_tag(*it, "enchantable", "equippable", werte=v("sternenschwingen", "lederschwingen"))
    ergaenze_tag(*it, "trim_materials", werte=v(*[z for z, _, _ in BESATZ.values()]))
    ergaenze_tag("c", "tags", "item", "tools", "bow", werte=v("frostbogen"))
    ergaenze_tag("minecraft", "tags", "entity_type", "arrows", werte=v("kraehenpfeil", "windpfeil", "pechpfeil", "wirrpfeil"))
    ergaenze_tag("curios", "tags", "item", "charm", werte=v("mondamulett", "sternenamulett", "tauschband", "traumfaenger", "blasse_maske", "gelbes_zeichen", "drachenherz", "bussstein", "saeulenherz", "spuerzahn", "radsporn", "steingriff", "launenmaske", "scherbenkranz", "versatzkette", "kantenband", "einsiedlerschale", "abgewandte_maske"))
    ergaenze_tag("minecraft", "tags", "block", "mineable", "pickaxe", werte=v("bernsteinblock", "drachenaltar"))
    # Ecliptic Seasons: Glutfellkapuze und Hitzeschutz verhindern den Hitzschlag (ohne die Mod wirkungslos)
    ergaenze_tag("eclipticseasons", "tags", "item", "heat_protective_helmets", werte=v("glutfell_helm"))
    ergaenze_tag("eclipticseasons", "tags", "mob_effect", "heatstroke_resistant", werte=v("hitzeschutz"))
    # Iron's Jewelry: Edelsteine (ohne die Mod wirkungslos)
    ergaenze_tag("irons_jewelry", "tags", "irons_jewelry", "material", "gem", werte=v(*SCHMUCK))
    brennstoff = os.path.join(DATEN, "neoforge", "data_maps", "item", "furnace_fuels.json")
    with open(brennstoff, encoding="utf-8") as d:
        karte = json.load(d)
    # Schlackenkruste: 12 Schmelzvorgaenge
    neu = {"fremde:" + n: {"burn_time": t} for n, t in (("harz", 1200), ("schlackenkruste", 2400)) if "fremde:" + n not in karte["values"]}
    if neu:
        karte["values"].update(neu)
        js(brennstoff, karte)


def verzierung():
    for name, (material, farbe, toene) in BESATZ.items():
        palette = Image.new("RGBA", (8, 1))
        for i, c in enumerate(toene):
            palette.putpixel((i, 0), f(c))
        bild(palette, "trims", "color_palettes", name)
        js(os.path.join(DATEN, "fremde", "trim_material", name + ".json"), {
            "asset_name": "fremde_" + name, "description": {"color": farbe, "translate": "trim_material.fremde." + name},
            "ingredient": "fremde:" + material, "item_model_index": 0.05})
    js(os.path.join(RES, "assets", "minecraft", "atlases", "armor_trims.json"), {"sources": [{
        "type": "paletted_permutations",
        "textures": ["trims/models/armor/" + m + e for m in MUSTER for e in ("", "_leggings")],
        "palette_key": "trims/color_palettes/trim_palette",
        "permutations": {"fremde_" + n: "fremde:trims/color_palettes/" + n for n in BESATZ}}]})
    for name, (material, attribut, wert, art, gut, schlecht) in SCHMUCK.items():
        toene = BESATZ[name][2]
        palette = Image.new("RGBA", (7, 1))
        for i, c in enumerate((toene[7], toene[6], toene[4], toene[3], toene[2], toene[1], toene[1])):
            palette.putpixel((i, 0), f(c))
        bild(palette, "palettes", name)
        js(os.path.join(DATEN, "fremde", "irons_jewelry", "material", name + ".json"), {
            "bonusParameters": {
                "irons_jewelry:attribute": {"amount": wert, "attribute": attribut, "operation": art},
                "irons_jewelry:positive_effect": {"effect": gut},
                "irons_jewelry:negative_effect": {"effect": schlecht}},
            "descriptionId": "material.fremde." + name,
            "ingredient": {"item": "fremde:" + material},
            "paletteLocation": "fremde:palettes/" + name,
            "quality": 2.0})


def main():
    vorschau_bilder = []

    def symbol(name, img, eltern="minecraft:item/generated", modell=True):
        bild(img, "item", name)
        if modell:
            js(os.path.join(ASSETS, "models", "item", name + ".json"), {"parent": eltern, "textures": {"layer0": "fremde:item/" + name}})
        vorschau_bilder.append((name, img))

    schichten = []
    for satz, (pal, form, _) in SAETZE.items():
        eins = schicht(satz, False)
        bild(eins, "models", "armor", satz + "_layer_1")
        zwei = schicht(satz, True)
        if satz in VOLLE:
            bild(zwei, "models", "armor", satz + "_layer_2")
            for teil in VANILLA:
                symbol(satz + "_" + teil, male(pal, FORMEN[form][teil]))
        schichten.append((satz, eins, zwei if satz in VOLLE else None))
    urruestung(symbol)
    symbol("distelstiefel", male(SAETZE["distel"][0], STIEFEL))
    symbol("steigeisen", male(SAETZE["steigeisen"][0], STEIG))
    symbol("leise_sohlen", male(SAETZE["leise"][0], STIEFEL))
    symbol("lotstiefel", male(SAETZE["lot"][0], STIEFEL))
    symbol("salamanderstiefel", male(SAETZE["salamander"][0], STIEFEL))
    symbol("aschentreter", male(SAETZE["asche"][0], STIEFEL))
    symbol("fahler_schleier", male(SAETZE["schleier"][0], KAPUZE))
    symbol("gezeitenhelm", male(SAETZE["gezeiten"][0], HELM))
    symbol("quallenhelm", male(SAETZE["qualle"][0], HELM[:11] + ["..oAo......oAo..", "..AoA......AoA..", "..A..........A..", "................", "................"]))
    # Geschwungene Hoerner links und rechts, sie reichen ueber den Rand des Helms
    symbol("hornhelm", male(SAETZE["horn"][0], [
        "................",
        ".oo..........oo.",
        "oAAo.oooooo.oAAo",
        "oAao.hhhbbb.oaAo",
        "oaaoohhbbbbooaao",
        ".oaahhbbbbbbaao.",
        "..oohbbbbbbdoo..",
        "..oAAAaaaaaaao..",
        "..obboooooobdo..",
        "..obo......odo..",
        "..obo......odo..",
        "..oao......oao..",
        "...o........o...",
        "................",
        "................",
        "................"]))
    symbol("uralter_harnisch", male(SAETZE["uralt"][0], PANZER))
    for name, (pal, rand, raster) in SYMBOLE.items():
        hand = name.startswith("geweih") or name in ("riesenhammer", "riesenkeule", "frostklinge", "sturmfaecher", "gliederkette", "wurmzahnspeer", "stacheldolch")
        symbol(name, umriss(male(pal, raster), rand), "minecraft:item/handheld" if hand else "minecraft:item/generated")
    for name, raster in BOEGEN.items():
        img = male(BOGEN, raster)
        bild(img, "item", name)
        if name != "frostbogen":
            js(os.path.join(ASSETS, "models", "item", name + ".json"), {"parent": "fremde:item/frostbogen", "textures": {"layer0": "fremde:item/" + name}})
        vorschau_bilder.append((name, img))
    js(os.path.join(ASSETS, "models", "item", "frostbogen.json"), {
        "parent": "minecraft:item/bow", "textures": {"layer0": "fremde:item/frostbogen"},
        "overrides": [{"predicate": {"pulling": 1}, "model": "fremde:item/frostbogen_ziehen_0"},
                      {"predicate": {"pulling": 1, "pull": 0.65}, "model": "fremde:item/frostbogen_ziehen_1"},
                      {"predicate": {"pulling": 1, "pull": 0.9}, "model": "fremde:item/frostbogen_ziehen_2"}]})
    for name, (pal, raster) in EFFEKTE.items():
        img = male(pal, raster, 18)
        bild(img, "mob_effect", name)
        vorschau_bilder.append((name, img))
    fluegel = elytren()
    bild(fluegel, "entity", "sternenschwingen")
    bild(lederfluegel(), "entity", "lederschwingen")
    bild(pfeil("#2a2a2e", "#55555f", "#141418"), "entity", "projectiles", "kraehenpfeil")
    bild(pfeil("#a8c8dc", "#e8f6ff", "#6a94b4"), "entity", "projectiles", "windpfeil")
    bild(pfeil("#1a181f", "#565064", "#0e0c11"), "entity", "projectiles", "pechpfeil")
    bild(pfeil("#e0e4e4", "#ffffff", "#a0a8a8"), "entity", "projectiles", "wirrpfeil")
    # Stachelfalle: Dornengeflecht, flach am Boden, mit gekreuzten Dornen darueber
    dornen = dict(g="#46562a", d="#2f3a1a", l="#5c6e30", t="#a89a6a", w="#d8cfa8")
    geflecht = male(dornen, [
        "g..l....g...d..l", ".gl....dg..dg.l.", "..gd..dg..dg.l..", ".l.gddg..dg.gl..", "l...dgl.dg...gd.", "...dg.gldg....gd",
        "..dg...glg...dg.", "ddg...dg.gl.dg..", "gg...dg...gldg..", "..l.dg.....ggl..", "...lg.....dg.gl.", "..dggl...dg...gl",
        ".dg..gl.dg...dg.", "dg....gddg..dg..", "g....dggl.gdg...", "....dg...l.gl..."])
    spitzen = male(dornen, ["................"] * 10 + [
        "...w......w.....", "...t...w..t...w.", ".w.t...t.tt...t.", ".t.tt..t.gt..tt.", ".tggt.tggdg.tgg.", "dggdggdggdgggdgg"])
    bild(geflecht, "block", "stachelfalle")
    bild(spitzen, "block", "stachelfalle_spitzen")
    ebene = lambda tex: {"texture": tex, "uv": [0, 0, 16, 16]}
    js(os.path.join(ASSETS, "models", "block", "stachelfalle.json"), {
        "parent": "minecraft:block/block", "render_type": "minecraft:cutout", "ambientocclusion": False,
        "textures": {"particle": "fremde:block/stachelfalle", "netz": "fremde:block/stachelfalle", "spitzen": "fremde:block/stachelfalle_spitzen"},
        "elements": [{"from": [0, 0.5, 0], "to": [16, 0.5, 16], "shade": False, "faces": {"up": ebene("#netz"), "down": ebene("#netz")}},
                     *[{"from": [0, 0, z], "to": [16, 16, z], "shade": False, "faces": {"north": ebene("#spitzen"), "south": ebene("#spitzen")}}
                       for z in (4, 12)],
                     *[{"from": [x, 0, 0], "to": [x, 16, 16], "shade": False, "faces": {"west": ebene("#spitzen"), "east": ebene("#spitzen")}}
                       for x in (4, 12)]]})
    js(os.path.join(ASSETS, "blockstates", "stachelfalle.json"), {"variants": {"": {"model": "fremde:block/stachelfalle"}}})
    js(os.path.join(ASSETS, "models", "item", "stachelfalle.json"), {"parent": "fremde:block/stachelfalle"})
    bernstein = male(dict(d="#a86008", b="#d08010", h="#f0a020", l="#f8bc40", w="#ffe090"), [
        "dddddddddddddddd", "dhhhhhhhhhhhhhbd", "dhllhhhhhhhhhhbd", "dhlwlhhhhhhhhhbd", "dhhllhhhhbbhhhbd", "dhhhhhhhbbbbhhbd", "dhhhhhhhbddbhhbd",
        "dhhhhhhhbbbbhhbd", "dhhbbhhhhbbhhhbd", "dhbbbbhhhhhhhhbd", "dhhbbhhhhhhlhhbd", "dhhhhhhhhhlwlhbd", "dhhhhhhhhhhlhhbd", "dhhhhhhhhhhhhhbd",
        "dbbbbbbbbbbbbbbd", "dddddddddddddddd"])
    bild(bernstein, "block", "bernsteinblock")
    js(os.path.join(ASSETS, "models", "block", "bernsteinblock.json"), {"parent": "minecraft:block/cube_all", "textures": {"all": "fremde:block/bernsteinblock"}})
    js(os.path.join(ASSETS, "blockstates", "bernsteinblock.json"), {"variants": {"": {"model": "fremde:block/bernsteinblock"}}})
    js(os.path.join(ASSETS, "models", "item", "bernsteinblock.json"), {"parent": "fremde:block/bernsteinblock"})
    vorschau_bilder += [("stachelfalle", geflecht), ("stachelfalle_spitzen", spitzen), ("bernsteinblock", bernstein)]
    for block in ("stachelfalle", "bernsteinblock"):
        js(os.path.join(DATEN, "fremde", "loot_table", "blocks", block + ".json"), {
            "type": "minecraft:block", "pools": [{"rolls": 1, "bonus_rolls": 0, "entries": [{"type": "minecraft:item", "name": "fremde:" + block}],
                                                 "conditions": [{"condition": "minecraft:survives_explosion"}]}],
            "random_sequence": "fremde:blocks/" + block})
    rezepte()
    tags()
    verzierung()
    vorschau(vorschau_bilder, schichten, fluegel)


# ------------------------------------------------------------------ Vorschau: Symbole und getragene Ruestung von vorn
def puppe(eins, zwei, s=6):
    """Vorderansicht einer Figur mit angelegter Ruestung (Haut als graue Flaeche darunter)."""
    bild_ = Image.new("RGBA", (16 * s + 2 * s, 32 * s + 2 * s), (0, 0, 0, 0))
    haut = ImageDraw.Draw(bild_)
    plaetze = [((4, 0), flaechen(0, 0, 8, 8, 8)["vorn"], "#b08a70"), ((4, 8), flaechen(16, 16, 8, 12, 4)["vorn"], "#4a6a7a"),
               ((0, 8), flaechen(40, 16, 4, 12, 4)["vorn"], "#b08a70"), ((12, 8), flaechen(40, 16, 4, 12, 4)["vorn"], "#b08a70"),
               ((4, 20), flaechen(0, 16, 4, 12, 4)["vorn"], "#3a4668"), ((8, 20), flaechen(0, 16, 4, 12, 4)["vorn"], "#3a4668")]
    for (x, y), (_, _, w, h), farbe in plaetze:
        haut.rectangle((s + x * s, s + y * s, s + (x + w) * s - 1, s + (y + h) * s - 1), fill=f(farbe))
    for ebene, dick in ((zwei, 0), (eins, s // 3)):
        if ebene is None:
            continue
        for (x, y), (u, v, w, h), _ in plaetze:
            stueck = ebene.crop((u, v, u + w, v + h)).resize((w * s + 2 * dick, h * s + 2 * dick), Image.NEAREST)
            bild_.alpha_composite(stueck, (s + x * s - dick, s + y * s - dick))
    return bild_


def vorschau(bilder, schichten, fluegel):
    s, je = 5, 14
    zeilen = (len(bilder) + je - 1) // je
    breite = je * 118 + 24
    puppen = [(n, puppe(a, b)) for n, a, b in schichten]
    hoehe = 250
    bild_ = Image.new("RGB", (breite, zeilen * 116 + 2 * hoehe + 30), (32, 30, 28))
    d = ImageDraw.Draw(bild_)
    try:
        schrift = ImageFont.truetype("arial.ttf", 11)
    except OSError:
        schrift = ImageFont.load_default()
    for i, (name, img) in enumerate(bilder):
        x, y = 24 + (i % je) * 118, 14 + (i // je) * 116
        hinter = Image.new("RGBA", (16 * s, 16 * s), (139, 139, 139, 255))
        hinter.alpha_composite(img.resize((16 * s, 16 * s), Image.NEAREST))
        bild_.paste(hinter.convert("RGB"), (x, y))
        d.text((x, y + 16 * s + 4), name, fill=(230, 225, 210), font=schrift)
    unten = zeilen * 116 + 20
    for i, (name, img) in enumerate(puppen):
        x, y = 24 + (i % 10) * 150, unten + (i // 10) * hoehe
        bild_.paste(img, (x, y), img)
        d.text((x, y + 34 * 6 + 4), name, fill=(230, 225, 210), font=schrift)
    fl = fluegel.crop((22, 0, 46, 22)).resize((24 * 7, 22 * 7), Image.NEAREST)
    bild_.paste(fl, (24 + 7 * 150, unten + hoehe), fl)
    bild_.save(os.path.join(BILDER, "ausruestung.png"))


if __name__ == "__main__":
    main()
