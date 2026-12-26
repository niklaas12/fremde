"""Traegt Texte in beide Sprachdateien ein. Je Zeile: schluessel | deutsch | englisch. Vorhandene Schluessel werden ersetzt, neue angehaengt.

  texte.py <<'ENDE'
  item.fremde.beispiel | Beispiel | Example
  ENDE
"""
import json
import os
import sys

LANG = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "src", "main", "resources", "assets", "fremde", "lang")


def main():
    sys.stdin.reconfigure(encoding="utf-8")
    sys.stdout.reconfigure(encoding="utf-8")
    zeilen = [[t.strip() for t in z.split(" | ")] for z in sys.stdin.read().splitlines() if z.strip()]
    falsch = [z for z in zeilen if len(z) != 3 or not all(z)]
    if falsch or not zeilen:
        sys.exit(f"Unvollstaendig: {falsch}" if falsch else __doc__)
    for spalte, datei in ((1, "de_de.json"), (2, "en_us.json")):
        pfad = os.path.join(LANG, datei)
        with open(pfad, encoding="utf-8", newline="") as f:
            roh = f.read()
        karte = json.loads(roh)
        neu = sum(z[0] not in karte for z in zeilen)
        karte.update({z[0]: z[spalte] for z in zeilen})
        text = json.dumps(karte, indent=2, ensure_ascii=False) + ("\n" if roh.endswith("\n") else "")
        with open(pfad, "w", encoding="utf-8", newline="") as f:
            f.write(text.replace("\n", "\r\n") if "\r\n" in roh else text)
        print(f"{datei}: {neu} neu, {len(zeilen) - neu} ersetzt, {len(karte)} gesamt")


if __name__ == "__main__":
    main()
