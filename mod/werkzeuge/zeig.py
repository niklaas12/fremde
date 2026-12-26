"""Gezielt lesen statt ganze Dateien ausgeben (spart Tokens). Laeuft aus jedem Ordner.

  zeig.py klasse Leitwolf [Filter]      Felder und Methoden mit Zeilennummern
  zeig.py methode Leitwolf.kampf        eine Methode samt Kommentar (auch ueberladene)
                                        beides geht auch mit Klassen aus Minecraft, z. B. methode LivingEntity.knockback
  zeig.py python modelle leitwolf       eine Funktion oder einen Eintrag aus einem Generator
  zeig.py wesen leitwolf                alle Stellen eines Wesens oder Gegenstands im Projekt, nach Dateien
  zeig.py doku                          Gliederung aller Dokumente
  zeig.py doku 02 Fremdfürsten          ein Abschnitt (Dokumentnummer und Teil der Ueberschrift)
  zeig.py doku FORMATE Modell           Formatreferenz, ein Abschnitt
  zeig.py text leitwolf                 Texte (deutsch) mit diesem Schluesselteil
  zeig.py tests [Teil]                  GameTests nach Klassen, mit Zeilen
"""
import glob
import json
import os
import re
import sys
import zipfile

HIER = os.path.dirname(os.path.abspath(__file__))
MOD = os.path.dirname(HIER)
DOKU = os.path.dirname(MOD)
MAIN = os.path.join(MOD, "src", "main", "java", "fantasyserver", "fremde")
TESTS = os.path.join(MOD, "src", "gametest", "java", "fantasyserver", "fremde", "test")
RES = os.path.join(MOD, "src", "main", "resources")
# Beginn einer Methode, eines Konstruktors oder Feldes auf Klassenebene (4 Leerzeichen, auch in inneren Typen 8)
GLIED = re.compile(r"^(    |        )(?:(?:public|protected|private|static|final|abstract|default|synchronized)\s+)+[\w<>\[\],.?&@ ]+[(;={]?")


def lies(pfad):
    with open(pfad, encoding="utf-8") as f:
        return f.read().split("\n")


def rel(pfad):
    return os.path.relpath(pfad, MOD).replace("\\", "/")


def java(name):
    treffer = [p for w in (MAIN, TESTS) for p in glob.glob(os.path.join(w, "**", "*.java"), recursive=True)
               if os.path.basename(p)[:-5].lower() == name.lower()]
    return treffer[0] if treffer else minecraft(name)


def minecraft(name):
    """Klasse aus den Minecraft- und NeoForge-Quellen, einmal nach build/mc entpackt."""
    for jar in glob.glob(os.path.join(MOD, "build", "moddev", "artifacts", "*-sources.jar")):
        with zipfile.ZipFile(jar) as z:
            for n in z.namelist():
                if n.lower().endswith("/" + name.lower() + ".java"):
                    ziel = os.path.join(MOD, "build", "mc", os.path.basename(n))
                    os.makedirs(os.path.dirname(ziel), exist_ok=True)
                    with open(ziel, "wb") as f:
                        f.write(z.read(n).replace(b"\r\n", b"\n"))
                    return ziel
    sys.exit("Keine Klasse " + name)


def ende(zeilen, i):
    """Letzte Zeile des Gliedes ab Zeile i: passende Klammer oder Semikolon. Zeichen in Texten zaehlen nicht mit."""
    tiefe, offen = 0, False
    for j in range(i, len(zeilen)):
        z = re.sub(r'"(\\.|[^"\\])*"|\'(\\.|[^\'\\])\'|//.*', "", zeilen[j])
        for c in z:
            if c == "{":
                tiefe, offen = tiefe + 1, True
            elif c == "}":
                tiefe -= 1
        if tiefe == 0 and (offen or z.rstrip().endswith(";")):
            return j
    return len(zeilen) - 1


def klasse(name, teil=""):
    pfad = java(name)
    zeilen = lies(pfad)
    print(rel(pfad), len(zeilen), "Zeilen")
    for i, z in enumerate(zeilen):
        if re.match(r"^(public |abstract |final |sealed )*(class|interface|enum|record) ", z) or GLIED.match(z) and teil.lower() in z.lower():
            print(f"{i + 1}: {z.strip()[:170]}")


def methode(angabe):
    name, _, m = angabe.partition(".")
    pfad = java(name)
    zeilen = lies(pfad)
    gefunden = False
    for i, z in enumerate(zeilen):
        if GLIED.match(z) and re.search(r"\b" + re.escape(m) + r"\s*[(=;]", z, re.I) and not z.strip().startswith("return"):
            a = i
            while a > 0 and re.match(r"^\s*(@|\*|/\*\*)", zeilen[a - 1]):
                a -= 1
            print(f"{rel(pfad)}:{a + 1}")
            print("\n".join(zeilen[a:ende(zeilen, i) + 1]))
            gefunden = True
    if not gefunden:
        sys.exit(f"Keine Methode {m} in {rel(pfad)}. Uebersicht: zeig.py klasse {name}")


def python(datei, name):
    zeilen = lies(os.path.join(HIER, datei + ".py"))
    for i, z in enumerate(zeilen):
        if re.match(r"def " + re.escape(name) + r"\(", z):
            j = i + 1
            while j < len(zeilen) and (not zeilen[j].strip() or zeilen[j][0] in " )"):
                j += 1
            print(f"{datei}.py:{i + 1}\n" + "\n".join(zeilen[i:j]).rstrip())
        elif re.match(r"(?:[A-Z_]+\[|\s*[(\[{]?)[\"']" + re.escape(name) + r"[\"']", z):
            j, tiefe = i, 0
            while j < len(zeilen):
                t = re.sub(r"\"[^\"]*\"", "", zeilen[j])
                tiefe += sum(t.count(c) for c in "([{") - sum(t.count(c) for c in ")]}")
                if tiefe <= 0:
                    break
                j += 1
            print(f"{datei}.py:{i + 1}\n" + "\n".join(zeilen[i:min(j, i + 60) + 1]))


def wesen(name):
    muster = re.compile(re.escape(name), re.I)
    wurzeln = [os.path.join(MOD, "src"), HIER, DOKU + "/*.md"]
    dateien = [p for w in wurzeln for p in (glob.glob(w) if "*" in w else glob.glob(os.path.join(w, "**", "*.*"), recursive=True))]
    nur_name = []
    for p in sorted(dateien):
        if "__pycache__" in p or not os.path.isfile(p):
            continue
        if muster.search(os.path.basename(p)):
            nur_name.append(rel(p))
        elif p.endswith((".java", ".py", ".json", ".md")):
            treffer = [i + 1 for i, z in enumerate(lies(p)) if muster.search(z)]
            if treffer:
                print(f"{rel(p)}: {', '.join(map(str, treffer[:12]))}{' ...' if len(treffer) > 12 else ''}")
    print("Eigene Dateien:", *nur_name, sep="\n  ")


def doku(nummer=None, *teil):
    for p in sorted(glob.glob(os.path.join(DOKU, "[0-9]*.md"))) + [os.path.join(DOKU, "FORMATE.md")]:
        if nummer and not os.path.basename(p).startswith(nummer):
            continue
        zeilen = lies(p)
        koepfe = [(i, len(z) - len(z.lstrip("#")), z) for i, z in enumerate(zeilen) if re.match(r"#{1,4} ", z)]
        if not teil:
            print(os.path.basename(p))
            for i, stufe, z in koepfe:
                if stufe > 1 and (nummer or stufe == 2):
                    print(f"  {i + 1}: {z}")
            continue
        such = " ".join(teil).lower()
        treffer = [(i, s) for i, s, z in koepfe if such in z.lower()]
        for i, stufe in treffer:
            schluss = next((j for j, s, _ in koepfe if j > i and s <= stufe), len(zeilen))
            print(f"{os.path.basename(p)}:{i + 1}\n" + "\n".join(zeilen[i:schluss]).rstrip())
        if not treffer:
            zeilen_mit = [f"  {i + 1}: {z[:200]}" for i, z in enumerate(zeilen) if such in z.lower()]
            print(f"Keine Ueberschrift mit '{such}'. Zeilen in {os.path.basename(p)}:", *zeilen_mit[:15], sep="\n")


def text(teil):
    with open(os.path.join(RES, "assets", "fremde", "lang", "de_de.json"), encoding="utf-8") as f:
        for k, v in json.load(f).items():
            if teil.lower() in k.lower() and not k.startswith("subtitles"):
                print(f"{k}: {v}")


def tests(teil=""):
    for p in sorted(glob.glob(os.path.join(TESTS, "*Tests.java"))):
        namen = [(i + 1, m.group(1)) for i, z in enumerate(lies(p)) for m in [re.search(r"public static void (\w+)\(", z)] if m]
        namen = [(i, n) for i, n in namen if teil.lower() in n.lower() or teil.lower() in os.path.basename(p).lower()]
        if namen:
            print(os.path.basename(p)[:-5] + ": " + ", ".join(f"{n}:{i}" for i, n in namen))


BEFEHLE = {"klasse": klasse, "methode": methode, "python": python, "wesen": wesen, "doku": doku, "text": text, "tests": tests}

if __name__ == "__main__":
    sys.stdout.reconfigure(encoding="utf-8")
    if len(sys.argv) < 2 or sys.argv[1] not in BEFEHLE:
        sys.exit(__doc__)
    try:
        BEFEHLE[sys.argv[1]](*sys.argv[2:])
    except TypeError:
        sys.exit(__doc__)
