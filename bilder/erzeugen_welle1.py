"""Erzeugt Konzept-PNGs (Pixelstil) fuer Welle 1 (Grenzland) von 'Wesen der Fremde'.
Aufruf: python mobs_w1.py <zielordner>"""
import sys, os, random
from PIL import Image, ImageDraw, ImageFont

W, H, S = 64, 48, 8          # Pixel-Raster und Vergroesserung
OUT = sys.argv[1]
os.makedirs(OUT, exist_ok=True)
OUTLINE = (28, 24, 30, 255)


def new():
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    return img, ImageDraw.Draw(img)


def outline(img):
    px = img.load()
    src = img.copy().load()
    for y in range(H):
        for x in range(W):
            if src[x, y][3] == 0:
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    nx, ny = x + dx, y + dy
                    if 0 <= nx < W and 0 <= ny < H and src[nx, ny][3] > 200:
                        px[x, y] = OUTLINE
                        break
    return img


def speckle(img, box, colors, n, seed=1):
    r = random.Random(seed)
    px = img.load()
    x0, y0, x1, y1 = box
    for _ in range(n):
        x, y = r.randint(x0, x1), r.randint(y0, y1)
        if 0 <= x < W and 0 <= y < H and px[x, y][3] > 200 and px[x, y] != OUTLINE:
            px[x, y] = r.choice(colors)


def background(top, bottom, ground):
    bg = Image.new("RGBA", (W, H))
    d = ImageDraw.Draw(bg)
    for y in range(H):
        t = y / (H - 1)
        c = tuple(int(top[i] * (1 - t) + bottom[i] * t) for i in range(3)) + (255,)
        d.line([(0, y), (W, y)], fill=c)
    d.rectangle([0, 40, W, H], fill=ground)
    d.line([(0, 40), (W, 40)], fill=tuple(max(0, v - 25) for v in ground[:3]) + (255,))
    return bg


def save(sprite, name, unterzeile, bg=None, glow=None, datei=None):
    bg = bg or background((150, 180, 160), (205, 215, 190), (95, 120, 70, 255))
    comp = bg.copy()
    if glow:
        comp.alpha_composite(glow)
    comp.alpha_composite(outline(sprite))
    big = comp.resize((W * S, H * S), Image.NEAREST)
    final = Image.new("RGBA", (W * S, H * S + 70), (30, 28, 34, 255))
    final.paste(big, (0, 0))
    d = ImageDraw.Draw(final)
    try:
        f1, f2 = ImageFont.truetype("arialbd.ttf", 30), ImageFont.truetype("arial.ttf", 16)
    except OSError:
        f1 = f2 = ImageFont.load_default()
    d.text((16, H * S + 6), name, font=f1, fill=(240, 232, 210))
    d.text((16, H * S + 42), unterzeile, font=f2, fill=(180, 175, 165))
    fn = os.path.join(OUT, (datei or name.lower()) + ".png")
    final.convert("RGB").save(fn)
    print(fn)


# ---------------------------------------------------------------- Moosbock
img, d = new()
fur, dark, moss, moss2 = (120, 98, 70, 255), (88, 70, 50, 255), (92, 140, 60, 255), (70, 115, 45, 255)
for x in (22, 27, 38, 43):                                   # Beine
    d.rectangle([x, 31, x + 2, 39], fill=dark)
    d.rectangle([x, 38, x + 2, 39], fill=(50, 40, 32, 255))  # Hufe
d.ellipse([18, 20, 48, 34], fill=fur)                        # Rumpf
d.ellipse([20, 18, 46, 28], fill=moss)                       # Moosruecken
speckle(img, (20, 18, 46, 30), [moss2, (130, 170, 80, 255), fur], 60, 3)
d.rectangle([46, 16, 50, 26], fill=fur)                      # Hals
d.ellipse([46, 11, 56, 20], fill=fur)                        # Kopf
d.polygon([(55, 15), (59, 17), (55, 19)], fill=fur)          # Schnauze
d.point((52, 14), fill=(20, 20, 20, 255))                    # Auge
d.polygon([(50, 20), (53, 20), (51, 25)], fill=moss2)        # Moosbart
horn = (190, 175, 140, 255)
d.line([(49, 12), (47, 8), (44, 6), (41, 7), (40, 10)], fill=horn, width=2)   # Horn nach hinten gebogen
d.line([(52, 12), (51, 8), (48, 5)], fill=(165, 150, 118, 255), width=1)
d.rectangle([15, 22, 18, 25], fill=moss)                     # Schwanz
save(img, "Moosbock", "Ring 1 · passiv · Wald, Taiga · zähmbar, scherbar (Moosfell)")

# ---------------------------------------------------------------- Irrlicht (blau + rot)
img, d = new()
glow = Image.new("RGBA", (W, H), (0, 0, 0, 0))
g = ImageDraw.Draw(glow)
for cx, core, mid, halo in ((20, (225, 245, 255, 255), (110, 180, 255, 255), (80, 140, 255)),
                            (44, (255, 235, 220, 255), (255, 110, 80, 255), (255, 80, 60))):
    for r, a in ((12, 40), (9, 70), (6, 110)):
        g.ellipse([cx - r, 20 - r, cx + r, 20 + r], fill=halo + (a,))
    d.polygon([(cx - 3, 22), (cx + 3, 22), (cx + 1, 33), (cx - 2, 30)], fill=mid)  # Schweif
    d.ellipse([cx - 4, 16, cx + 4, 24], fill=mid)
    d.ellipse([cx - 2, 18, cx + 2, 22], fill=core)
bg = background((25, 30, 55), (55, 60, 80), (45, 60, 45, 255))
comp_sprite = img
save(comp_sprite, "Irrlicht", "Ring 1 · Zeichen · Sumpf, Wald · blau = Loot, rot = Gefahr", bg=bg, glow=glow)

# ---------------------------------------------------------------- Dornling
img, d = new()
vine, vine2, thorn = (70, 95, 45, 255), (95, 120, 55, 255), (200, 190, 150, 255)
for x in (26, 36):
    d.rectangle([x, 33, x + 2, 39], fill=vine)
d.ellipse([20, 18, 44, 36], fill=vine)
speckle(img, (20, 18, 44, 36), [vine2, (55, 75, 35, 255)], 70, 5)
for (x, y, dx, dy) in ((22, 20, -3, -3), (30, 17, 0, -4), (38, 18, 3, -3), (43, 25, 4, 0),
                       (19, 27, -4, 0), (41, 32, 3, 3), (24, 34, -3, 3), (34, 17, 1, -4)):
    d.line([(x, y), (x + dx, y + dy)], fill=thorn)
d.rectangle([33, 24, 35, 26], fill=(230, 60, 40, 255))       # Augen
d.rectangle([38, 24, 40, 26], fill=(230, 60, 40, 255))
d.point((34, 25), fill=(255, 200, 120, 255)); d.point((39, 25), fill=(255, 200, 120, 255))
d.ellipse([16, 14, 21, 18], fill=(220, 120, 160, 255))      # Bluete (Fruehling)
save(img, "Dornling", "Ring 1 · feindlich, Rudel · Wald, Wiese · Dornenfaser")

# ---------------------------------------------------------------- Distelhase
img, d = new()
fur, belly, thist = (165, 140, 110, 255), (215, 200, 175, 255), (150, 95, 170, 255)
d.ellipse([20, 26, 40, 38], fill=fur)                        # Rumpf
d.ellipse([16, 31, 28, 40], fill=fur)                        # Hinterlauf
d.rectangle([38, 35, 41, 39], fill=fur)                      # Vorderlauf
d.ellipse([22, 32, 36, 38], fill=belly)
d.ellipse([36, 22, 46, 32], fill=fur)                        # Kopf
d.polygon([(38, 23), (36, 6), (40, 6), (41, 22)], fill=fur)  # Ohren
d.polygon([(41, 23), (42, 7), (45, 8), (43, 23)], fill=(150, 125, 95, 255))
d.line([(38, 9), (38, 20)], fill=(210, 160, 160, 255))
d.point((43, 26), fill=(20, 20, 20, 255))
d.point((46, 28), fill=(200, 120, 120, 255))
for (x, y) in ((24, 25), (28, 24), (32, 25), (18, 33)):    # Disteln im Fell
    d.ellipse([x - 2, y - 2, x + 2, y + 1], fill=thist)
    d.line([(x - 2, y - 3), (x + 2, y - 3)], fill=(200, 150, 220, 255))
d.ellipse([16, 27, 21, 31], fill=belly)                      # Blume (Schwanz)
save(img, "Distelhase", "Ring 1 · passiv · Ebene, Savanne · Distelfell (Sprungstiefel)")

# ---------------------------------------------------------------- Aschkrähen (Schwarm)
img, d = new()
ash, ash2, ember = (85, 85, 92, 255), (120, 118, 125, 255), (255, 140, 40, 255)


def kraehe(x, y, flug):
    d.ellipse([x, y, x + 10, y + 6], fill=ash)                    # Rumpf
    d.ellipse([x + 8, y - 3, x + 14, y + 3], fill=ash)           # Kopf
    d.polygon([(x + 14, y - 1), (x + 18, y), (x + 14, y + 1)], fill=(60, 55, 50, 255))
    d.point((x + 12, y - 1), fill=ember)
    d.polygon([(x, y + 2), (x - 5, y + 1), (x - 5, y + 5)], fill=ash)  # Schwanz
    if flug:
        d.polygon([(x + 3, y + 1), (x + 9, y + 1), (x + 4, y - 7)], fill=ash2)
    else:
        d.polygon([(x + 2, y + 2), (x + 9, y + 2), (x + 4, y + 5)], fill=ash2)
        d.line([(x + 4, y + 6), (x + 4, y + 9)], fill=(60, 55, 50, 255))
        d.line([(x + 7, y + 6), (x + 7, y + 9)], fill=(60, 55, 50, 255))


kraehe(8, 12, True); kraehe(36, 8, True); kraehe(26, 30, False)
for p in ((20, 24), (50, 20), (15, 30), (44, 34)):
    d.point(p, fill=(255, 170, 70, 255))                           # Funken/Asche
bg = background((170, 160, 150), (215, 200, 170), (150, 130, 60, 255))
save(img, "Aschkrähen", "Ring 1 · neutral, Schwarm · Ebene, Felder · Federn, zähmbar", bg=bg, datei="aschkraehen")

# ---------------------------------------------------------------- Pilzling
img, d = new()
cap, cap2, stem = (120, 95, 60, 255), (95, 72, 45, 255), (200, 190, 160, 255)
d.rectangle([28, 33, 30, 39], fill=(160, 150, 120, 255))     # Wurzelbeine
d.rectangle([34, 33, 36, 39], fill=(160, 150, 120, 255))
d.point((27, 39), fill=(160, 150, 120, 255)); d.point((37, 39), fill=(160, 150, 120, 255))
d.polygon([(27, 34), (29, 18), (35, 18), (37, 34)], fill=stem)   # krummer Stiel
d.line([(28, 26), (23, 30), (22, 33)], fill=stem)              # duenne Arme
d.line([(36, 26), (41, 29)], fill=stem)
d.chord([14, 4, 50, 26], 180, 360, fill=cap)                    # flacher, breiter Hut
d.polygon([(14, 15), (50, 15), (46, 19), (18, 19)], fill=cap2)  # Hutunterseite
for x in range(19, 46, 3):
    d.line([(x, 16), (x + 1, 18)], fill=(170, 150, 110, 255))   # Lamellen
for (x, y) in ((22, 10), (31, 7), (40, 9), (27, 12), (44, 13)):
    d.point((x, y), fill=(150, 125, 85, 255)); d.point((x + 1, y), fill=(150, 125, 85, 255))  # Warzen
d.rectangle([30, 22, 31, 23], fill=(200, 230, 120, 255))      # leuchtende Augen
d.rectangle([33, 22, 34, 23], fill=(200, 230, 120, 255))
d.line([(30, 27), (34, 28)], fill=(120, 110, 90, 255))        # schiefer Mund
spores = Image.new("RGBA", (W, H), (0, 0, 0, 0))
sp = ImageDraw.Draw(spores)
r = random.Random(9)
for _ in range(40):
    x, y = r.randint(6, 58), r.randint(4, 36)
    sp.point((x, y), fill=(200, 220, 140, r.randint(120, 220)))
bg = background((60, 70, 60), (95, 100, 85), (60, 70, 45, 255))
save(img, "Pilzling", "Ring 1 · neutral · Dunkelwald, Höhlen · Sporenwolke · Sporenbeutel", bg=bg, glow=spores)

# ---------------------------------------------------------------- Knochensammler
img, d = new()
skin, skin2, sack = (110, 100, 95, 255), (85, 78, 75, 255), (140, 115, 75, 255)
d.line([(28, 30), (26, 39)], fill=skin, width=2)             # Beine
d.line([(34, 30), (37, 39)], fill=skin, width=2)
d.ellipse([24, 16, 38, 32], fill=skin)                       # gekruemmter Rumpf
d.ellipse([22, 14, 32, 24], fill=skin2)                      # Buckel
d.ellipse([34, 12, 44, 21], fill=skin)                       # Kopf (vorgestreckt)
d.polygon([(43, 15), (49, 17), (43, 19)], fill=(200, 190, 170, 255))  # knoechernes Maul
d.point((40, 15), fill=(230, 210, 90, 255))                  # Auge
d.line([(36, 22), (44, 30)], fill=skin, width=2)              # langer Arm
d.line([(44, 30), (46, 35)], fill=skin)
d.ellipse([12, 18, 26, 32], fill=sack)                        # Beutesack
d.line([(14, 20), (24, 20)], fill=(110, 90, 60, 255))
d.line([(13, 16), (18, 22)], fill=(230, 225, 205, 255), width=2)   # Knochen ragen heraus
d.line([(20, 15), (21, 21)], fill=(230, 225, 205, 255), width=2)
d.point((25, 27), fill=(240, 200, 60, 255))                   # Glanz (Beute)
bg = background((175, 165, 135), (215, 200, 160), (130, 120, 70, 255))
save(img, "Knochensammler", "Ring 1 · neutral · Ebene, Savanne · stiehlt Drops · Nest = Beutehort", bg=bg)
