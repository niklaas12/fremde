"""Vorschau des Schriftzugs beim Betreten eines Rings (client/RingSchriftzug.java) mit der Schrift aus Minecraft.

  python werkzeuge/schriftzug.py     schreibt bilder/schriftzug.png (Oberwelt) bilder/schriftzug_nether.png und bilder/schriftzug_end.png
Masse und Farben muessen zu RingSchriftzug.java passen.
"""
import io
import json
import os

from PIL import Image, ImageDraw

import vorschau_bloecke as vb

FARBEN = [(0xF4FFD8, 0x6FB04A), (0xFFF3C4, 0xD9912E), (0xDCFFF6, 0x2FA39A), (0xF1E2FF, 0x8A55D0), (0xFFE0D2, 0xC02A3A)]
NETHER = [(0xE8E2DE, 0x8A807C), (0xF2DCC4, 0xA8765A), (0xFFE0B0, 0xC8743A), (0xFFD08A, 0xE0561E), (0xFFB090, 0xC41E1E)]
END = [(0xFBF8DC, 0xB8AE74), (0xF4E8FF, 0xA47CD2), (0xDDEBF2, 0x6E93AC), (0xDCCBFF, 0x6A48B8), (0xF6DCFF, 0x8A3C96)]
HINTER_END = [((16, 12, 22), (190, 192, 140))] * 5
HINTER_NETHER = [((60, 22, 20), (92, 38, 36))] * 5
HINTER = [((120, 170, 225), (96, 150, 70)), ((150, 185, 225), (150, 140, 80)), ((120, 150, 170), (50, 85, 60)), ((70, 70, 110), (45, 50, 60)), ((225, 230, 240), (205, 215, 225))]
B, H, F = 480, 270, 2     # GUI-Punkte und Pixel je Punkt
rgb = lambda c: (c >> 16 & 255, c >> 8 & 255, c & 255)


def schrift():
    jar = vb.client_jar()
    zeichen = {}
    font = json.loads(jar.read("assets/minecraft/font/include/default.json"))
    for p in reversed([p for p in font["providers"] if p["type"] == "bitmap"]):
        bild = Image.open(io.BytesIO(jar.read("assets/minecraft/textures/" + p["file"].split(":")[1]))).convert("RGBA")
        zb, zh = bild.width // len(p["chars"][0]), bild.height // len(p["chars"])
        for j, reihe in enumerate(p["chars"]):
            for i, c in enumerate(reihe):
                if c in "\0 ":
                    continue
                maske = bild.crop((i * zb, j * zh, (i + 1) * zb, (j + 1) * zh)).getchannel("A")
                kasten = maske.getbbox()
                zeichen[c] = (maske, (kasten[2] if kasten else 0) + 1, 7 - p["ascent"])
    return zeichen


def text(ziel, z, s, x, y, gross, weite, farbe, alpha=255, oben=None, unten=None):
    ebene = Image.new("L", ziel.size)
    for c in s:
        if c == " ":
            x += (4 + weite) * gross
            continue
        maske, breit, dy = z[c]
        g = maske.resize((round(maske.width * gross * F), round(maske.height * gross * F)), Image.NEAREST)
        ebene.paste(g, (round(x * F), round((y + dy * gross) * F)), g)
        x += (breit + weite) * gross
    if oben is not None:
        d = ImageDraw.Draw(ebene)
        d.rectangle((0, 0, ziel.width, oben * F - 1), fill=0)
        d.rectangle((0, unten * F, ziel.width, ziel.height), fill=0)
    ziel.paste(Image.new("RGB", ziel.size, farbe), (0, 0), ebene.point(lambda v: v * alpha // 255))


def bild(z, farben, hinter, name, zeile):
    hell, satt = farben
    b = Image.new("RGB", (B * F, H * F), hinter[0])
    d = ImageDraw.Draw(b, "RGBA")
    d.rectangle((0, H * F * 6 // 10, B * F, H * F), fill=hinter[1])
    y, m = H // 2, B // 2
    streifen = Image.new("L", b.size)
    ds = ImageDraw.Draw(streifen)
    for py in range((y - 52) * F, (y + 52) * F):
        k = py / F - y
        ds.line((0, py, B * F, py), fill=int(110 * (1 if -14 <= k < 12 else (k + 52) / 38 if k < 0 else (52 - k) / 40)))
    b.paste(Image.new("RGB", b.size), (0, 0), streifen)
    laenge = lambda s, w: sum(4 if c == " " else z[c][1] for c in s) + w * (len(s) - 1)
    natur = laenge(name, 1.2)
    gross = min(4, B * 0.84 / natur)
    oben, links = y - 8 * gross + 2, m - natur * gross / 2
    for dx in (-1, 0, 1):
        for dy in (-1, 0, 1):
            if dx or dy:
                text(b, z, name, links + dx * 1.5, oben + dy * 1.5, gross, 1.2, (16, 12, 20), 153)
    for i in range(7):
        k = i / 6
        text(b, z, name, links, oben, gross, 1.2, tuple(round(p + (q - p) * k) for p, q in zip(rgb(hell), rgb(satt))), 255, round(oben + gross * i), round(oben + gross * (10 if i == 6 else i + 1)))
    d = ImageDraw.Draw(b, "RGBA")
    f = lambda x0, y0, x1, y1, c, a=255: d.rectangle((x0 * F, y0 * F, x1 * F - 1, y1 * F - 1), fill=rgb(c) + (a,))
    halb, linie = round(min(B * 0.4, natur * gross * 0.5 + 16)), y + 9
    for x in range(7, halb):
        a = round(255 * (1 - x / halb))
        f(m + x, linie, m + x + 1, linie + 1, hell, a)
        f(m - x, linie, m - x + 1, linie + 1, hell, a)
    for i in range(4):
        f(m - 3 + i, linie - i, m + 4 - i, linie + 1 + i, hell if i == 3 else satt)
    w = laenge(zeile, 0)
    text(b, z, zeile, m - w // 2 + 1, y + 21, 1, 0, tuple(v // 4 for v in rgb(hell)))
    text(b, z, zeile, m - w // 2, y + 20, 1, 0, rgb(hell))
    return b


def main():
    z = schrift()
    with open(os.path.join(vb.ASSETS, "lang", "de_de.json"), encoding="utf-8") as f:
        t = json.load(f)
    for welt, farben, hinter, datei in (("", FARBEN, HINTER, "schriftzug.png"), ("nether.", NETHER, HINTER_NETHER, "schriftzug_nether.png"), ("end.", END, HINTER_END, "schriftzug_end.png")):
        alle = Image.new("RGB", (B * F * 2 + 10, H * F * 3 + 20), (30, 30, 30))
        for r in range(5):
            alle.paste(bild(z, farben[r], hinter[r], t[f"ring.fremde.{welt}{r}"], t[f"ring.fremde.{welt}{r}.zeile"]), (r % 2 * (B * F + 10), r // 2 * (H * F + 10)))
        alle.save(os.path.join(vb.BILDER, "..", datei))


if __name__ == "__main__":
    main()
