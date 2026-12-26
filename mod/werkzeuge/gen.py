"""Fuehrt einen Generator aus und meldet nur, was sich wirklich geaendert hat.

  gen.py modelle leitwolf       nur dieses Wesen (modelle.py nimmt Namen an)
  gen.py gegenstaende           alle Gegenstaende

Die Generatoren schreiben auch unveraenderte Dateien neu. gen.py stellt Dateien mit gleichem Inhalt (gleiche Pixel, gleiches JSON)
wieder her, so bleiben Aenderungen von Hand an der Formatierung und der Zeitstempel erhalten.
"""
import io
import json
import os
import subprocess
import sys
from concurrent.futures import ThreadPoolExecutor

from PIL import Image

HIER = os.path.dirname(os.path.abspath(__file__))
MOD = os.path.dirname(HIER)
ORDNER = [os.path.join(MOD, "src", "main", "resources"), os.path.join(os.path.dirname(MOD), "bilder")]


def stand():
    def lies(p):
        with open(p, "rb") as f:
            return p, (f.read(), os.stat(p).st_mtime_ns)
    pfade = [os.path.join(wurzel, d) for o in ORDNER for wurzel, _, dateien in os.walk(o) for d in dateien]
    with ThreadPoolExecutor(32) as pool:
        return dict(pool.map(lies, pfade))


def gleich(pfad, a, b):
    if a == b:
        return True
    try:
        if pfad.endswith(".json"):
            # Reihenfolge der Schluessel zaehlt mit (Texte sind geordnet)
            return json.dumps(json.loads(a)) == json.dumps(json.loads(b))
        if pfad.endswith(".png"):
            x, y = (Image.open(io.BytesIO(i)).convert("RGBA") for i in (a, b))
            return x.size == y.size and x.tobytes() == y.tobytes()
    except (ValueError, OSError):
        pass
    return False


def main():
    sys.stdout.reconfigure(encoding="utf-8")
    if len(sys.argv) < 2 or not os.path.isfile(os.path.join(HIER, sys.argv[1] + ".py")):
        sys.exit(__doc__)
    vorher = stand()
    lauf = subprocess.run([sys.executable, os.path.join(HIER, sys.argv[1] + ".py"), *sys.argv[2:]], cwd=MOD, capture_output=True, text=True,
                          encoding="utf-8", errors="replace", env={**os.environ, "PYTHONIOENCODING": "utf-8"})
    if lauf.returncode:
        print(lauf.stderr[-2000:])
        sys.exit("Generator fehlgeschlagen")
    neu, anders = [], []
    for p, (inhalt, zeit) in stand().items():
        kurz = os.path.relpath(p, os.path.dirname(MOD)).replace("\\", "/")
        if p not in vorher:
            neu.append(kurz)
        elif (inhalt, zeit) == vorher[p]:
            continue  # nicht angefasst: nie zurueckschreiben, sonst verliert ein gleichzeitig laufender Generator seine Aenderung
        elif gleich(p, vorher[p][0], inhalt):
            with open(p, "rb") as f:
                if f.read() != inhalt:
                    continue  # inzwischen von einem anderen Generator geaendert
            with open(p, "wb") as f:
                f.write(vorher[p][0])
            os.utime(p, ns=(vorher[p][1], vorher[p][1]))
        else:
            anders.append(kurz)
    for titel, liste in (("Neu", neu), ("Geaendert", anders)):
        print(f"{titel}: {len(liste)}", *sorted(liste)[:40], sep="\n  ")


if __name__ == "__main__":
    main()
