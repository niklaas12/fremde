"""Teilchen des Drachenodems (docs 13-echte-drachen.md, Abschnitt 21): Graustufen, die Farbe gibt OdemPartikel.

Aufruf: python werkzeuge/odem.py    schreibt textures/particle/odem_<art>_<0-7>.png und particles/odem_<art>.json
Acht Bilder je Art, 16 x 16: erst ein dichter Schwaden, dann Loecher und Fetzen.
"""
import json
import math
import os
import random

from PIL import Image

ASSETS = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "src/main/resources/assets/fremde")
N, BILDER = 16, 8


def rauschen(rnd, raster):
    """Weiches Rauschen, 0 bis 1."""
    g = [[rnd.random() for _ in range(raster + 2)] for _ in range(raster + 2)]

    def wert(x, y):
        x, y = x / N * raster, y / N * raster
        i, j = int(x), int(y)
        a, b = x - i, y - j
        a, b = a * a * (3 - 2 * a), b * b * (3 - 2 * b)
        return (g[j][i] * (1 - a) + g[j][i + 1] * a) * (1 - b) + (g[j + 1][i] * (1 - a) + g[j + 1][i + 1] * a) * b
    return wert


def bild(art, k, grob, fein):
    t = k / (BILDER - 1)
    im = Image.new("RGBA", (N, N), (0, 0, 0, 0))
    for y in range(N):
        for x in range(N):
            dx, dy = (x + 0.5) / N * 2 - 1, (y + 0.5) / N * 2 - 1
            r, w = math.hypot(dx, dy), math.atan2(dy, dx)
            n = grob(x, y) * 0.6 + fein(x, y) * 0.4
            if art == "flamme":
                # Zungen am Rand
                rand = 0.62 + 0.22 * math.sin(w * 5 + grob(x, y) * 5) + 0.25 * (n - 0.5)
            elif art == "wolke":
                rand = 0.8 + 0.1 * math.cos(w * 6 + 1) + 0.2 * (n - 0.5)
            else:
                # Vierstrahliger Glanz
                rand = 0.4 + 0.55 * abs(math.cos(w * 2)) ** 6 + 0.1 * (n - 0.5)
            kern = 1 - r / max(0.05, rand)
            if kern <= 0 or n < (t - 0.25) * 0.85 * (1.25 - kern * 0.5):
                continue
            # Vier Helligkeiten: Minecraft kennt keine weichen Verlaeufe. Licht kommt von oben
            hell = min(3, int((kern * 0.75 + n * 0.45 - dy * 0.12) * 4))
            v = (150, 190, 225, 255)[max(0, hell)]
            im.putpixel((x, y), (v, v, v, 255))
    return im


def main():
    os.makedirs(os.path.join(ASSETS, "textures/particle"), exist_ok=True)
    os.makedirs(os.path.join(ASSETS, "particles"), exist_ok=True)
    for art, saat in (("flamme", 11), ("wolke", 23), ("glanz", 37)):
        rnd = random.Random(saat)
        grob, fein = rauschen(rnd, 3), rauschen(rnd, 7)
        for k in range(BILDER):
            bild(art, k, grob, fein).save(os.path.join(ASSETS, f"textures/particle/odem_{art}_{k}.png"))
        with open(os.path.join(ASSETS, f"particles/odem_{art}.json"), "w", encoding="utf-8", newline="") as f:
            f.write(json.dumps({"textures": [f"fremde:odem_{art}_{k}" for k in range(BILDER)]}, indent=2) + "\n")


if __name__ == "__main__":
    main()
