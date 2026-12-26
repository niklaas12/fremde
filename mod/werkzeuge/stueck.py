"""
Baut die Buchdatei des Stuecks "Der Koenig in Gelb" aus der Quelle (ein Absatz je Zeile) mit Umbruch nach Pixelbreite.

Aufruf:  python werkzeuge/gen.py stueck
Quelle:  werkzeuge/stueck_koenig_in_gelb.txt
Ausgabe: src/main/resources/data/fremde/fremde/stueck/koenig_in_gelb.txt (Format: FORMATE.md, Abschnitt Stueck)

Format der Quelle:
  # ...            Anmerkung, wird oben in die Buchdatei uebernommen
  == Akt 1 ==      beginnt einen Akt
  ---              erzwingt eine neue Seite
  ROLLE:           Rolle, bleibt bei ihrem Text
  (...)            Regieanweisung, wird umbrochen, nie ueber zwei Seiten geteilt
  |text            Zeile genau so (Titel, Verse), ohne Umbruch
  sonst            gesprochener Text, wird umbrochen
  Leerzeile        trennt Bloecke. Ein Block bleibt auf einer Seite, wenn er passt; lange Reden werden geteilt.
"""
import os
import re
import sys

HIER = os.path.dirname(os.path.abspath(__file__))
MOD = os.path.dirname(HIER)
QUELLE = os.path.join(HIER, "stueck_koenig_in_gelb.txt")
ZIEL = os.path.join(MOD, "src", "main", "resources", "data", "fremde", "fremde", "stueck", "koenig_in_gelb.txt")

BREITE = 110          # Bildpunkte je Zeile (Buch: 114)
ZEILEN = 14           # Zeilen je Seite
SEITEN_MAX = 100      # ganzes Buch, Grenze von Minecraft

# Vorschub der Minecraft-Schrift (Zeichen + 1 Bildpunkt Abstand), alles andere 6
SCHMAL = {2: "!,.:;i|'", 3: "l`", 4: "It[] \"()*", 5: "fk<>{}", 7: "@~"}
VORSCHUB = {z: b for b, zs in SCHMAL.items() for z in zs}


def breite(text):
    return sum(VORSCHUB.get(z, 6) for z in text.replace("[", "").replace("]", ""))


def umbruch(text):
    zeilen, lauf = [], ""
    for wort in text.split():
        probe = (lauf + " " + wort) if lauf else wort
        if breite(probe) <= BREITE or not lauf:
            lauf = probe
        else:
            zeilen.append(lauf)
            lauf = wort
    if lauf:
        zeilen.append(lauf)
    return zeilen


def bloecke(zeilen):
    """Teilt die Quelle in Akte, darin Bloecke. Ein Block ist eine Liste von Teilen (art, [Zeilen])."""
    kopf, akte, block = [], [], []

    def schliesse():
        if block:
            akte[-1].append(list(block))
            block.clear()
    for roh in zeilen:
        z = roh.rstrip()
        if z.startswith("#"):
            if not akte:
                kopf.append(z)
            continue
        if z.startswith("== "):
            schliesse()
            akte.append([])
            continue
        if not akte:
            continue
        if z == "---":
            schliesse()
            akte[-1].append("SEITE")
        elif not z.strip():
            schliesse()
        elif z.startswith("|"):
            block.append(("fest", [z[1:]]))
        elif re.fullmatch(r"[A-ZÄÖÜ ]+:", z.strip()):
            block.append(("rolle", [z.strip()]))
        elif z.strip().startswith("("):
            block.append(("anweisung", umbruch(z.strip())))
        else:
            block.append(("text", umbruch(z.strip())))
    schliesse()
    return kopf, akte


def setze(akt):
    """Verteilt die Bloecke eines Akts auf Seiten."""
    seiten, seite = [], []

    def neu():
        nonlocal seite
        while seite and not seite[-1]:
            seite.pop()
        if seite:
            seiten.append(seite)
        seite = []
    for block in akt:
        if block == "SEITE":
            neu()
            continue
        zeilen = [z for _, teil in block for z in teil]
        luecke = 1 if seite else 0
        if len(seite) + luecke + len(zeilen) <= ZEILEN:
            seite += [""] * luecke + zeilen
            continue
        # Teilen: nur zwischen ganzen Teilen oder innerhalb gesprochenen Texts, nie in einer Anweisung
        reste = [(art, list(teil)) for art, teil in block]
        if ZEILEN - len(seite) - luecke < 4 or len(zeilen) <= 6:
            neu()
            luecke = 0
        else:
            seite += [""] * luecke
        while reste:
            art, teil = reste[0]
            frei = ZEILEN - len(seite)
            if len(teil) <= frei and not (art == "rolle" and len(reste) > 1 and frei - 1 < min(2, len(reste[1][1]))):
                seite += teil
                reste.pop(0)
            elif art == "text" and frei >= 2 and len(teil) - frei >= 2:
                seite += teil[:frei]
                reste[0] = (art, teil[frei:])
                neu()
            else:
                if not seite:
                    sys.exit(f"Teil passt auf keine Seite: {teil[:2]}")
                neu()
    neu()
    return seiten


def main():
    sys.stdout.reconfigure(encoding="utf-8")
    with open(QUELLE, encoding="utf-8") as f:
        kopf, akte = bloecke(f.read().splitlines())
    gesetzt = [setze(a) for a in akte]
    gesamt = sum(len(s) for s in gesetzt)
    for nr, seiten in enumerate(gesetzt, 1):
        for s in seiten:
            for z in s:
                if breite(z) > 114:
                    print(f"Warnung, Zeile zu breit ({breite(z)}): {z}")
        print(f"Akt {nr}: {len(seiten)} Seiten")
    if gesamt > SEITEN_MAX:
        sys.exit(f"Zu lang: {gesamt} Seiten, hoechstens {SEITEN_MAX}")
    aus = kopf + [""]
    for nr, seiten in enumerate(gesetzt, 1):
        aus.append(f"== Akt {nr} ==")
        aus.append("\n---\n".join("\n".join(s) for s in seiten))
        aus.append("")
    with open(ZIEL, "w", encoding="utf-8", newline="\n") as f:
        f.write("\n".join(aus).rstrip("\n") + "\n")
    print(f"Buch: {gesamt} Seiten")


if __name__ == "__main__":
    main()
