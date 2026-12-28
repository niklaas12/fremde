"""
Vorschaubild fuer Blockmodelle des Mods (zur Zeit: Vogelscheuche).

Rendert das Blockmodell aus src/main/resources/assets/fremde/models/block/<name>.json in einer Schraegansicht
(Nord-, Ost- und Oberseite sichtbar) und legt das Bild unter docs/fremde/bilder/modelle/ ab. Vanilla-Texturen
werden direkt aus dem Minecraft-Client-Jar im Gradle-Cache gelesen.

Aufruf: python werkzeuge/vorschau_bloecke.py
"""
import glob
import io
import json
import math
import os
import zipfile

from PIL import Image, ImageDraw, ImageFont

HIER = os.path.dirname(os.path.abspath(__file__))
MOD = os.path.dirname(HIER)
ASSETS = os.path.join(MOD, "src", "main", "resources", "assets", "fremde")
BILDER = os.path.join(os.path.dirname(MOD), "bilder", "modelle")

BLOECKE = {
    "greifenhorst": ("Greifenhorst", "Nest der Windreißer auf Gipfeln und Baumkronen · sie verteidigen es"),
    "greifenhorst_gross": ("Greifenhorst der Sturmschwinge", "Größeres Nest im Unbekannten · abgebaut manchmal eine Sturmschwingenfeder"),
    "drachenaltar": ("Drachenaltar", "Ruft in Ring 4 einen Erstgeborenen · braucht drei Drachenherzen eines Elements und Drachenblut"),
    "trophaee_feuer": ("Haupt des Erstgeborenen Feuerdrachen", "Trophäe · brüllt bei Berührung"),
    "trophaee_erde": ("Haupt des Erstgeborenen Erddrachen", "Trophäe · brüllt bei Berührung"),
    "trophaee_wasser": ("Haupt des Erstgeborenen Wasserdrachen", "Trophäe · brüllt bei Berührung"),
    "trophaee_luft": ("Haupt des Erstgeborenen Luftdrachen", "Trophäe · brüllt bei Berührung"),
    "trophaee_licht": ("Haupt des Erstgeborenen Lichtdrachen", "Trophäe · brüllt bei Berührung"),
    "trophaee_dunkelheit": ("Haupt des Erstgeborenen Schattendrachen", "Trophäe · brüllt bei Berührung"),
    "drachenhort": ("Drachenhort", "Bett des Feuerdrachen · 27 Plätze, unzerstörbar, solange der Drache lebt"),
    "drachenei_1": ("Drachenei", "Reift neben Lava oder Lagerfeuer in der Nähe eines Spielers · daraus schlüpft ein Jungdrache"),
    "vogelscheuche": ("Vogelscheuche", "Block, hält Aschkrähen im Umkreis von 16 Blöcken von reifen Feldern fern"),
    "strohwaechterkopf": ("Strohwächterkopf", "Beute des Strohwächters · schützt Felder in 48 Blöcken Umkreis, dort keine Aschkrähen"),
    "glutglas": ("Glutglas", "In der Flasche gefangener Glutfalter · Lichtquelle (Licht 13)"),
    "lichtgelee": ("Lichtgelee", "Leuchtender Geleeklumpen · Licht 14, auch unter Wasser"),
    "falkennest_ei": ("Falkennest", "Baut der Sturmfalke beim Spawn · darin ein Falkenei, wer es nimmt, wird verfolgt"),
    "falkenei_1": ("Falkenei", "Platziert schlüpft es in der Nähe eines Spielers · das Küken ist ein zahmer Sturmfalke"),
    "falkennest_ei_weiss": ("Falkennest des Weißfalken", "Nest eines Weißfalken · darin ein Weißfalkenei"),
    "weissfalkenei_1": ("Weißfalkenei", "Daraus schlüpft ein zahmer Weißfalke"),
    "perlmutt": ("Perlmutt", "Deko-Block, Beute der Perlmuttschlinge"),
}


def laden(name):
    """Blockmodell mit Eltern aufloesen: eigene Eltern (fremde:block/...) und Vanillas cube_all."""
    with open(os.path.join(ASSETS, "models", "block", name + ".json"), encoding="utf-8") as f:
        modell = json.load(f)
    eltern = modell.get("parent", "")
    if eltern.startswith("fremde:block/"):
        basis = laden(eltern.split("/", 1)[1])
        basis["textures"] = dict(basis.get("textures", {}), **modell.get("textures", {}))
        return basis
    if eltern == "minecraft:block/cube_all":
        modell["elements"] = [{"from": [0, 0, 0], "to": [16, 16, 16],
                               "faces": {f: {"texture": "#all"} for f in ("north", "east", "south", "west", "up", "down")}}]
    return modell

SCHATTEN = {"up": 1.0, "north": 0.8, "east": 0.62}


def client_jar():
    kandidaten = glob.glob(os.path.expanduser("~/.gradle/caches/neoformruntime/artifacts/minecraft_*_client.jar"))
    if not kandidaten:
        raise SystemExit("Minecraft-Client-Jar nicht gefunden (einmal ./gradlew build ausfuehren)")
    return zipfile.ZipFile(sorted(kandidaten)[-1])


def textur(name, jar):
    ns, pfad = name.split(":") if ":" in name else ("minecraft", name)
    if ns == "fremde":
        return Image.open(os.path.join(ASSETS, "textures", pfad + ".png")).convert("RGBA")
    return Image.open(io.BytesIO(jar.read(f"assets/{ns}/textures/{pfad}.png"))).convert("RGBA")


def standard_uv(seite, von, bis):
    if seite == "north":
        return [16 - bis[0], 16 - bis[1], 16 - von[0], 16 - von[1]]
    if seite == "east":
        return [16 - bis[2], 16 - bis[1], 16 - von[2], 16 - von[1]]
    return [von[0], von[2], bis[0], bis[2]]  # up


def ecken(seite, von, bis):
    """Gibt P(a, b) zurueck: a laeuft entlang u (Texturbreite), b entlang v (Texturhoehe)."""
    x1, y1, z1 = von
    x2, y2, z2 = bis
    if seite == "north":
        return lambda a, b: (x2 - a * (x2 - x1), y2 - b * (y2 - y1), z1)
    if seite == "east":
        return lambda a, b: (x2, y2 - b * (y2 - y1), z2 - a * (z2 - z1))
    return lambda a, b: (x1 + a * (x2 - x1), y2, z1 + b * (z2 - z1))  # up


def projektion(s, ox, oy):
    def p(x, y, z):
        sx = (-x - z) / math.sqrt(2) * s
        sy = (-y * 0.82 + 0.35 * (x - z)) * s
        return ox + sx, oy + sy
    return p


def tiefe(x, y, z):
    return (x - z) / math.sqrt(2) * 0.8 + y * 0.6


def rendern(modell, jar, s):
    texturen = {k: v for k, v in modell["textures"].items()}

    def aufloesen(ref):
        while ref.startswith("#"):
            ref = texturen[ref[1:]]
        return ref

    cache = {}
    flaechen = []
    for el in modell["elements"]:
        von, bis = el["from"], el["to"]
        for seite in ("north", "east", "up"):
            f = el["faces"].get(seite)
            if not f:
                continue
            uv = f.get("uv") or standard_uv(seite, von, bis)
            mitte = ecken(seite, von, bis)(0.5, 0.5)
            flaechen.append((tiefe(*mitte), seite, von, bis, aufloesen(f["texture"]), uv))
    flaechen.sort(key=lambda t: t[0])

    breite, hoehe = int(44 * s), int(44 * s)
    bild = Image.new("RGBA", (breite, hoehe), (0, 0, 0, 0))
    d = ImageDraw.Draw(bild)
    p = projektion(s, breite * 0.5 + 8 * math.sqrt(2) * s, hoehe * 0.86)
    for _, seite, von, bis, tex, uv in flaechen:
        if tex not in cache:
            cache[tex] = textur(tex, jar)
        img = cache[tex]
        u1, v1, u2, v2 = uv
        n = max(1, round(abs(u2 - u1)))
        m = max(1, round(abs(v2 - v1)))
        P = ecken(seite, von, bis)
        for i in range(n):
            for j in range(m):
                u = u1 + (i + 0.5) / n * (u2 - u1)
                v = v1 + (j + 0.5) / m * (v2 - v1)
                px = img.getpixel((min(15, max(0, int(u * img.width / 16))), min(img.height - 1, max(0, int(v * img.width / 16)))))
                if px[3] < 128:
                    continue
                k = SCHATTEN[seite]
                farbe = (int(px[0] * k), int(px[1] * k), int(px[2] * k), 255)
                eck = [P(i / n, j / m), P((i + 1) / n, j / m), P((i + 1) / n, (j + 1) / m), P(i / n, (j + 1) / m)]
                d.polygon([p(*e) for e in eck], fill=farbe, outline=farbe)
    return bild.crop(bild.getbbox())


def main():
    jar = client_jar()
    os.makedirs(BILDER, exist_ok=True)
    try:
        schrift = ImageFont.truetype("arial.ttf", 22)
        klein = ImageFont.truetype("arial.ttf", 15)
    except OSError:
        schrift = klein = ImageFont.load_default()
    for name, (titel, info) in BLOECKE.items():
        modell = laden(name)
        gross = rendern(modell, jar, 14)
        bild = Image.new("RGB", (760, gross.height + 130), (58, 54, 50))
        bild.paste(gross, ((760 - gross.width) // 2 - 60, 30), gross)
        # Spielansicht: so gross wie aus etwa 20 Bloecken Entfernung
        spiel = rendern(modell, jar, 1.6)
        rahmen = Image.new("RGB", (110, 110), (120, 160, 205))
        rahmen.paste(spiel, ((110 - spiel.width) // 2, 105 - spiel.height), spiel)
        bild.paste(rahmen.resize((220, 220), Image.NEAREST), (760 - 240, 20))
        d = ImageDraw.Draw(bild)
        d.text((760 - 240, 245), "Spielansicht (ca. 20 Blöcke)", fill=(200, 195, 180), font=klein)
        d.text((24, gross.height + 60), titel, fill=(240, 235, 220), font=schrift)
        d.text((24, gross.height + 92), info, fill=(200, 195, 180), font=klein)
        ziel = os.path.join(BILDER, name + ".png")
        bild.save(ziel)
        print(ziel)


if __name__ == "__main__":
    main()
