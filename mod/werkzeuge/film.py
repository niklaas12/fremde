"""
Filmstreifen der Animationen, damit man Bewegungen ohne Spiel ansehen kann.

Aufruf:  python werkzeuge/film.py leitwolf [firnbaer ...]      Streifen je Animation: ../bilder/animationen/<wesen>.png
         python werkzeuge/film.py --gif leitwolf               dazu ein bewegtes Bild je Animation (<wesen>_<animation>.gif)
         python werkzeuge/film.py --pruefe [leitwolf]          Zahlen: ruhende Knochen, Spruenge an der Schleife, fehlende Animationen
Optionen: --seite (reine Seitenansicht), --ordner PFAD, --nur misc.idle

Die Posen entstehen wie in GeckoLib: Werte der Animation zaehlen zur Ruhedrehung dazu, X- und Y-Drehung sind umgekehrt. Grundlage ist das
Modell, wie es in den Dateien steht (siehe Fertig), der Film zeigt also die Bewegung wie im Spiel.
"""
import math
import os
import sys

from PIL import Image, ImageDraw, ImageFont

import modelle as M

ORDNER = os.path.join(os.path.dirname(M.MOD), "bilder", "animationen")
BILDER = 8          # Bilder je Streifen
KACHEL = 150


class Fertig:
    """Das Wesen, wie GeckoLib es aus den Dateien liest: geglaettete Kurven, Kopfgelenk, X von Wuerfeln, Drehpunkten und Versatz umgekehrt."""

    def __init__(self, modell):
        self.name = modell.name
        self.bones, self.wuerfel = [], []
        reihe = iter([i for b in modell.bones for i, w in enumerate(modell.wuerfel) if w[0] == b["name"]])
        self.offen = []
        for b in modell.geo()["minecraft:geometry"][0]["bones"]:
            self.bones.append(dict(b, pivot=M.gespiegelt(b["pivot"])))
            for c in b.get("cubes", ()):
                o, g, i = c["origin"], c["size"], next(reihe)
                self.wuerfel.append((b["name"], dict(c, origin=[-o[0] - g[0], o[1], o[2]]), modell.wuerfel[i][2]))
                self.offen.append(modell.offen[i])
        self.anims = modell.animation()["animations"]
        for a in self.anims.values():
            for k in a["bones"].values():
                if "position" in k:
                    k["position"] = {t: M.gespiegelt(w) for t, w in k["position"].items()}


def seiten(c):
    """Textur je Seite wie M.flaechen_uv, aus der Datei gelesen."""
    aus = {}
    for n, f in c["uv"].items():
        (x, y), (w, h) = f["uv"], f["uv_size"]
        aus[n] = (min(x, x + w), min(y, y + h), abs(w), abs(h))
    return aus


def wert(kanal, t, null):
    """Wert eines Kanals zur Zeit t, gerade Verbindung zwischen den Keyframes."""
    if kanal is None:
        return null
    paare = sorted((float(k), v) for k, v in kanal.items())
    if t <= paare[0][0]:
        return paare[0][1]
    for (t0, a), (t1, b) in zip(paare, paare[1:]):
        if t <= t1:
            f = (t - t0) / (t1 - t0) if t1 > t0 else 1
            return [x + (y - x) * f for x, y in zip(a, b)]
    return paare[-1][1]


def haltung(modell, anim, t):
    """Pose aller Knochen: Name -> (Drehung, Versatz, Groesse)."""
    knochen = anim["bones"] if anim else {}
    aus = {}
    for b in modell.bones:
        k = knochen.get(b["name"], {})
        r = [x + y for x, y in zip(b.get("rotation", (0, 0, 0)), wert(k.get("rotation"), t, (0, 0, 0)))]
        aus[b["name"]] = (r, wert(k.get("position"), t, (0, 0, 0)), wert(k.get("scale"), t, (1, 1, 1)))
    return aus


def matrizen(modell, pose):
    """Je Knochen eine Abbildung (3x3, Verschiebung) von Modell- in Weltkoordinaten."""
    bones = {b["name"]: b for b in modell.bones}
    fertig = {}

    def hole(n):
        if n in fertig:
            return fertig[n]
        b = bones[n]
        r, p, s = pose[n]
        m = M.rot_matrix(-r[0], -r[1], r[2])
        m = [[m[i][k] * s[k] for k in range(3)] for i in range(3)]
        piv = b["pivot"]
        q = M.anwenden(m, piv)
        v = [piv[i] + p[i] - q[i] for i in range(3)]
        e = b.get("parent")
        if e:
            me, ve = hole(e)
            v = [a + c for a, c in zip(M.anwenden(me, v), ve)]
            m = M.mat(me, m)
        fertig[n] = (m, v)
        return fertig[n]
    for n in bones:
        hole(n)
    return fertig


def ausgeblendet(modell):
    """Knochen der zweiten Gestalt (Ruebezahl), samt ihren Kindern."""
    if modell.name == "letzter_erbauer":
        # --gestalt2 und --gestalt3: was in der Phase schon von ihm abgefallen ist (wie in FremdeClient)
        g = 3 if "--gestalt3" in sys.argv else 2 if "--gestalt2" in sys.argv else 1
        aus = {b["name"] for b in modell.bones if b["name"].startswith("mensch_") and (g == 3 or g == 2 and b["name"].endswith("_r"))}
        aus |= {n for n, ab in (("finger_r", 2), ("finger_l", 3)) if g < ab}
    elif modell.name == "ruebezahl":
        aus = set(M.RUEBEZAHL_WANDERER if "--riese" in sys.argv else M.RUEBEZAHL_RIESE)
    else:
        return set()
    for b in modell.bones:
        if b.get("parent") in aus:
            aus.add(b["name"])
    return aus


def flaechen(modell, pose, yaw=35, pitch=-22):
    """Wie modelle.flaechen, aber in einer Pose."""
    mats = matrizen(modell, pose)
    kamera = M.mat(M.rot_matrix(pitch, 0, 0), M.rot_matrix(0, yaw, 0))
    kamera = M.mat([[-1, 0, 0], [0, 1, 0], [0, 0, 1]], kamera)
    liste = []
    licht = {"up": 1.0, "north": 0.88, "south": 0.7, "east": 0.78, "west": 0.78, "down": 0.55}
    aus = ausgeblendet(modell)
    for (bname, c, stil), offen in zip(modell.wuerfel, modell.offen):
        if bname in aus:
            continue
        m, v = mats[bname]
        voll = M.mat(kamera, m)
        vv = M.anwenden(kamera, v)
        (x0, y0, z0), (w, h, d) = c["origin"], c["size"]
        i = c.get("inflate", 0)
        x0, y0, z0 = x0 - i, y0 - i, z0 - i
        x1, y1, z1 = x0 + w + 2 * i, y0 + h + 2 * i, z0 + d + 2 * i
        e = {}
        for xn, x in ((0, x0), (1, x1)):
            for yn, y in ((0, y0), (1, y1)):
                for zn, z in ((0, z0), (1, z1)):
                    e[xn, yn, zn] = [a + b for a, b in zip(M.anwenden(voll, (x, y, z)), vv)]
        reg = seiten(c)
        for name, pts in (("north", ((1, 1, 0), (0, 1, 0), (0, 0, 0), (1, 0, 0))), ("south", ((0, 1, 1), (1, 1, 1), (1, 0, 1), (0, 0, 1))),
                          ("east", ((1, 1, 1), (1, 1, 0), (1, 0, 0), (1, 0, 1))), ("west", ((0, 1, 0), (0, 1, 1), (0, 0, 1), (0, 0, 0))),
                          ("up", ((0, 1, 0), (1, 1, 0), (1, 1, 1), (0, 1, 1))), ("down", ((0, 0, 1), (1, 0, 1), (1, 0, 0), (0, 0, 0)))):
            welt = [e[p] for p in pts]
            a = [welt[1][k] - welt[0][k] for k in range(3)]
            b = [welt[3][k] - welt[0][k] for k in range(3)]
            if a[0] * b[1] - a[1] * b[0] >= 0 and not offen:
                continue
            liste.append((sum(p[2] for p in welt) / 4, welt, reg[name], licht[name]))
    liste.sort(key=lambda f: -f[0])
    return liste


def grenzen(listen):
    alle = [p for liste in listen for f in liste for p in f[1]]
    return min(p[0] for p in alle), max(p[0] for p in alle), min(-p[1] for p in alle), max(-p[1] for p in alle)


def schrift(g):
    try:
        return ImageFont.truetype("arial.ttf", g)
    except OSError:
        return ImageFont.load_default()


def bild_einer_pose(modell, liste, g, textur, kachel):
    minx, maxx, miny, maxy = g
    skala = min((kachel - 10) / max(1e-6, maxx - minx), (kachel - 10) / max(1e-6, maxy - miny))
    bild = Image.new("RGBA", (kachel, kachel), (44, 49, 56, 255))
    # Boden unter dem Wesen: daran sieht man Heben und Einsinken
    boden = kachel / 2 - (miny + maxy) / 2 * skala
    ImageDraw.Draw(bild).line([(0, boden), (kachel, boden)], fill=(84, 92, 80, 255))
    bild.alpha_composite(M.rendere(liste, g, textur, kachel, kachel, kachel - 10, kachel - 10, kachel / 2, skala=skala))
    return bild


def streifen(modell, textur, ordner, yaw=35, pitch=-22, nur=None, gif=False, n=BILDER, kachel=KACHEL):
    modell = Fertig(modell)
    zeilen = []
    for name, anim in modell.anims.items():
        if nur and name not in nur:
            continue
        L = anim["animation_length"]
        zeiten = [L * i / n for i in range(n)] if anim["loop"] else [L * i / (n - 1) for i in range(n)]
        zeilen.append((name, anim, [(t, flaechen(modell, haltung(modell, anim, t), yaw, pitch)) for t in zeiten]))
    if not zeilen:
        return None
    blatt = Image.new("RGBA", (n * kachel, len(zeilen) * (kachel + 16)), (22, 24, 28, 255))
    z = ImageDraw.Draw(blatt)
    os.makedirs(ordner, exist_ok=True)
    for j, (name, anim, bilder) in enumerate(zeilen):
        g = grenzen([b for _, b in bilder])
        y = j * (kachel + 16)
        z.text((4, y + 1), f"{modell.name}  {name}  {anim['animation_length']} s" + ("" if anim["loop"] else "  (einmal)"), font=schrift(12), fill=(230, 220, 190, 255))
        for i, (t, liste) in enumerate(bilder):
            blatt.paste(bild_einer_pose(modell, liste, g, textur, kachel), (i * kachel, y + 16))
            z.text((i * kachel + 4, y + 18), f"{t:.2f}", font=schrift(10), fill=(150, 150, 140, 255))
        if gif:
            L = anim["animation_length"]
            m = max(6, round(L * 20))
            listen = [flaechen(modell, haltung(modell, anim, L * i / m), yaw, pitch) for i in range(m)]
            g = grenzen(listen)
            folge = [bild_einer_pose(modell, li, g, textur, 240).convert("P", palette=Image.ADAPTIVE) for li in listen]
            folge[0].save(os.path.join(ordner, f"{modell.name}_{name.replace('.', '_')}.gif"), save_all=True, append_images=folge[1:],
                          duration=round(1000 * L / m), loop=0)
    datei = os.path.join(ordner, modell.name + ".png")
    blatt.convert("RGB").save(datei)
    return datei


def pruefe(modell):
    """Meldet ruhende Knochen mit Wuerfeln, Spruenge an der Schleife und Animationen mit wenig Bewegung."""
    belegt = {b for b, _, _ in modell.wuerfel} - {"root"}
    eltern = {b["name"]: b.get("parent") for b in modell.bones}
    aus = []
    for name, a in modell.anims.items():
        L = a["animation_length"]
        bewegt, sprung, weit, einfach = set(), [], 0.0, 0
        for kn, kanaele in a["bones"].items():
            if kn not in eltern:
                aus.append(f"  {name}: Knochen {kn} gibt es nicht")
            for art, k in kanaele.items():
                p = sorted((float(t), v) for t, v in k.items())
                spanne = max(max(v[i] for _, v in p) - min(v[i] for _, v in p) for i in range(3))
                if spanne > 0.01:
                    bewegt.add(kn)
                    weit = max(weit, spanne if art == "rotation" else spanne * 8)
                if a["loop"] and any(abs(x - y) > 0.05 for x, y in zip(p[0][1], p[-1][1])):
                    sprung.append(kn)
                if p[-1][0] > L + 1e-6:
                    aus.append(f"  {name}: {kn} laeuft ueber das Ende hinaus ({p[-1][0]} > {L})")
        still = sorted(belegt - bewegt)
        aus.append(f"  {name:22s} {L:4.1f} s  bewegt {len(bewegt & belegt):2d}/{len(belegt):2d}  groesster Ausschlag {weit:5.0f}"
                   + (f"  SPRUNG {sprung}" if sprung else "") + (f"  still: {', '.join(still)}" if still else ""))
    return aus


def main():
    sys.stdout.reconfigure(encoding="utf-8")
    args = sys.argv[1:]
    gif, seite, zahlen = (f in args for f in ("--gif", "--seite", "--pruefe"))
    ordner, nur = ORDNER, None
    if "--ordner" in args:
        i = args.index("--ordner")
        ordner = args[i + 1]
        del args[i:i + 2]
    if "--nur" in args:
        i = args.index("--nur")
        nur = args[i + 1].split(",")
        del args[i:i + 2]
    namen = [a for a in args if not a.startswith("--")]
    if not namen and not zahlen:
        sys.exit(__doc__)
    funktionen = {n: fn for n, fn, *_ in M.WESEN}
    funktionen["irrlicht"] = lambda: M.irrlicht("blau")
    for n in namen or funktionen:
        if n not in funktionen:
            sys.exit(f"Unbekanntes Wesen: {n}")
        m = funktionen[n]()
        if zahlen:
            print(n)
            print(*pruefe(m), sep="\n")
        else:
            m.baue()
            print(streifen(m, m.textur, ordner, *((90, 0) if seite else (35, -22)), nur=nur, gif=gif))


if __name__ == "__main__":
    main()
