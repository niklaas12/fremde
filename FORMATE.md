# Formate zum Nachschlagen

Ersetzt das Nachlesen im Code. Nur den nötigen Abschnitt lesen: `python werkzeuge/zeig.py doku FORMATE Modell`.

## Wesen (`wesen`)

| Feld | Werte, Standard in Klammern |
|---|---|
| `typ`, `verhalten` | rudel, einzel, gross, fuerst · feindlich, neutral, passiv. Pflicht |
| `heimatring`, `wanderzeit` | 0 bis 4 · Spieltage, 0 = wandert nicht. Pflicht |
| `grenze` | innerster Ring (0) |
| `familie` | `fremde:<familie>` |
| `welt` | oberwelt, nether, end (oberwelt). Im Nether: `heimatring` mindestens 1, `wanderzeit` 0, kein `vorstoss`, keine Jahres- und Tageszeiten, kein `einbruch`. `orte` kennt dort `lavaufer` und `lavasee` (in der Lava). Im End gilt dasselbe, `orte` kennt dort `leere` (in der Luft zwischen den Inseln) |
| `herkunft` | Art der Oberwelt, von der es abstammt: `fremde:moosbock` (keine) |
| `biome` | `{"basis": ["#fremde:wald"], "saison": {"winter": [...]}, "heimat": ["#fremde:wald"]}`. `heimat`: Lieblingsbiom, muss sich mit `basis` überschneiden (erster Eintrag von `basis`). Für neue Einträge braucht es den Text `heimat.fremde.<tag>` |
| `orte`, `orte_saison` | untergrund (auch Oberfläche), tiefer_untergrund, hoehle (nie Oberfläche), wasser (Meer, Fluss, See), see (nur stehendes Wasser an Land), hoehlensee (Wasser unter Tage), himmel, wolken, ereignis (nur über `kryptid/Vorzeichen`, Schnittstelle `Ereigniswesen`). `orte_saison` ersetzt alles und kennt auch `oberflaeche`. In `orte` steht `oberflaeche` nur neben `himmel`: Himmelsjäger, der auch über den normalen Spawner kommt (Schwingdrache) |
| `aktiv` | Jahreszeiten fruehling, sommer, herbst, winter (alle) |
| `vorstoss` | `{"saison": {"winter": 0.5}, "biom": {}, "kataklysmus": {"ewiger_winter": 0.5}}` |
| `spawn` | `licht` dunkel, hell, egal (egal) · `tageszeit` tag, nacht, daemmerung, immer (immer) · `gruppe` ([1, 1]) · `gewicht` (10) · `niederschlag` (1.0) |
| `elite` | ID der Elite, nie bei passiven |
| `varianten` | `[{"id": "silberbock", "chance": 0.05, "aktiv": []}]`, dazu `VARIANTEN` in `modelle.py`. Nur andere Farbe: `"farbschlag": true`, `FARBSCHLAEGE` in `modelle.py` und Text `variante.fremde.<id>`, sonst nichts (03, Abschnitt 2.3). Die Klasse muss `Variantentraeger` sein |
| `einbruch` | außerhalb der Stufen (Aberrationen): `{"chance": {"3": 0.005, "4": 0.01}, "ab": "unruhig"}`. Dann `wanderzeit` 0, keine `elite`, keine `varianten`. Spawner: `spawn/Einbruch`. Jenseitige implementieren `Jenseitiges` (Entrückung). Chance 0: steht außerhalb, bricht aber nie ein (der König in Gelb kommt nur durch das Stück) |

## Seltene Art (`selten`)

Pflicht: `seltenheit` verborgen, legendaer · `verhalten` · `ringe` `[3]` · `biome`.
Frei: `familie`, `aktiv`, `zeit` tag, nacht, daemmerung, immer · `lage` oberflaeche, wasser, untergrund, tiefer_untergrund (unter Höhe 0) · `mondphase` voll, neu, egal · `wetter` regen, klar, egal · `max_unruhe` (wachsam) · `chance` (verborgen, z. B. 0.004; 0 = nie über den Spawner, nur durch ein eigenes System wie der Schuppenälteste) · `chance_pro_tag` und `abklingzeit_tage` (legendär, 20).

Biom-Tags `#fremde:`: altwald, badlands, berge, dschungel, dunkelwald, ebene, fluss, kalt, natur, ozean, savanne, schnee, strand, sumpf, taiga, tiefsee, ueberall, wald, wueste.

Familien: aasgaenger, baeren, berggeister, fangarmwesen, greifvoegel, himmelsrochen, huenen, hufwild, kerfe, kleinpelze, kolosse, kraehenvoegel, laufvoegel, lichtgeister, lurche, pilzvolk, schemen, schlinger, spinnentiere, tiefenwesen, wandelgewaechse, wolfsartige, wolkenzieher, wuehlwuermer.

Neue Familie: `data/fremde/fremde/familien/<name>.json` mit `ordnung` (Platz im Buch), `klasse` (pilze, gewaechse, saeuger, voegel, lurche_fische, wirbellose, urwesen, geistwesen), `fachname`. Dazu die Texte `familie.fremde.<name>` und `.lore`.

## Modell (`modelle.py`)

Maße in Pixeln, 16 = 1 Block. Boden bei y = 0, vorne ist -z, Ursprung in der Mitte.

```python
def nebelkuh():
    """Ein Satz zur Gestalt."""
    m = Modell("nebelkuh", 1.4, 1.3, 734)          # Breite und Höhe der Vorschau, Startwert Zufall
    fell = {"farbe": "#667892", "down": "#55657d", "kante": True, "flecken": ("#7c8ea8", 0.10, "gross")}
    m.bone("root")
    m.bone("body", "root", (0, 7, 0))              # Name, Eltern, Drehpunkt, (Drehung)
    m.cube("body", (-4, 4, -6), (8, 7, 12), fell)  # Knochen, Ecke, Größe, Stil, inflate=0
    m.bone("head", "body", (0, 9, -6))             # heißt "head", wenn der Kopf dem Blick folgen soll
    m.cube("head", (-2.5, 7, -11), (5, 5, 5), dict(fell, deko={"north": augen("#16202e", 1, 2)}))
    for n, x in (("leg_fl", -3), ("leg_fr", 1)):
        m.bone(n, "body", (x + 1, 4, -3))
        m.cube(n, (x, 0, -4), (2, 4, 2), fell)
    m.anim("misc.idle", 3.0, {"head": {"rotation": kf((0, [0, 0, 0]), (1.5, [6, 0, 0]), (3.0, [0, 0, 0]))}})
    m.anim("move.walk", 1.0, {"leg_fl": bein(25, 1.0), "leg_fr": bein(25, 1.0, True)})
    return m
```

- **Animationen:** `misc.idle`, `move.walk`, für Flieger `move.fly`. Einmalige: `m.anim("attack.x", 0.6, {...}, loop=False)`. Kanäle `rotation`, `position`, `scale`.
- **Bewegung (seit 2026-12-19):** Der Generator glättet alle Kurven beim Schreiben, Schleifen auch an der Naht. Wenige Keyframes genügen, ruckartig bleibt es nur mit kurzen Abständen (so gewollt bei Aberrationen). Nennt eine Schleife einen Knochen, den eine andere nicht nennt, ergänzt er ihn dort in Ruhe.
- **Kopf:** Im Modell weiter `head` animieren. In den Dateien liegt die Bewegung auf einem Gelenk `kopf` darüber, weil GeckoLib `head` mit dem Blick überschreibt. Ein eigener Knochen `hals` ist dafür nicht mehr nötig.
- **Vorzeichen:** Werte zählen zur Ruhedrehung dazu. X an hängenden Teilen (Arm, Bein, Umhang): negativ schwingt nach vorn, positiv nach hinten. X an Leib und Kopf: positiv neigt nach vorn. Position Z negativ geht nach vorn.
- **Einmalige:** mit `loop=False` und in Ruhe beginnen und enden. Was per `thenPlayAndHold` stehen bleibt, endet in der gehaltenen Pose und nennt alle Knochen, die die Schleifen bewegen.
- **Helfer:** `schwingung` (Wellen mit Versatz, für alles, was nachschwingt), `atmen`, `umschauen`, `gang4`, `gang2`, `schreiten`, `baerengang`, `insektengang`, `vogelgang`, `hoppeln`, `kriechen`, `schlagflug`, `quallenzug`, `biss4`, `vogelbiss`, `hieb`, `baerenhieb`, `sturzgriff`, `baerenbruellen`, `baerenschlaf`, `ergaenze` (vorhandene Animation erweitern). Parameter: `zeig.py python modelle <helfer>`.
- **Ansehen:** `python werkzeuge/film.py <wesen>` legt Filmstreifen nach `bilder/animationen/`, `--seite` zeigt die reine Seitenansicht (Füße, Umhang), `--gif` bewegte Bilder, `--pruefe` Zahlen.
- **Stil:** `farbe`, je Seite `up down north south east west`, `verlauf`, `kante`, `fell` (Striche), `flecken` (Farbe, Dichte, optional `"gross"`), `alpha`, `deko` (Seite → Funktion), `glatt` (ohne Grundstruktur, für Glas, Gelee, Leuchtflächen).
- **Grundstruktur (seit 2026-12-18):** Jedes undurchsichtige Material bekommt sie von selbst, damit alle Wesen denselben Detailgrad haben: weiche Unterkante ohne eigene Struktur, wenige große Flecken im eigenen Ton ohne eigene `flecken`, Tonwolken auch auf schmalen Gliedern, auf dunklen Tönen stärker. Mehr Struktur gibt es mit `deko`, etwa `fluegelrand`, `federn`.
- **Deko:** `augen(farbe, abstand, hoehe, breite)`, `vaugen(iris, licht, abstand, hoehe)` (Vanilla-Auge), `schnauze(nase)`, `punkte(farbe, [(x, y)])`, `unterkante(0.8)`, `fluegelrand(farbe, adern)`, `federn(farbe)`, `kombi(a, b)`.
- **Vorschau = Spiel (seit 2026-12-19):** GeckoLib spiegelt X. Der Generator schreibt deshalb X gespiegelt und die Textur je Seite, Vorschau und Film zeigen genau das Bild aus dem Spiel. Drehung Z, links (`_l`): an hängenden Armen negativ = nach außen, an Teilen nach oben positiv = nach außen, am Flügel negativ = nach oben. Rechts jeweils umgekehrt.
- **Seitenflächen malen:** Spalte 0 ist bei `east` hinten, bei `west` vorn, bei `north` rechts im Modell (hohes x). Reihe 0 ist oben, bei `up` vorn. Augen an den Seiten also bei `east` in den letzten, bei `west` in den ersten Spalten.
- **Flackern:** Liegen zwei Flächen in einer Ebene, macht `_entflimmern` den kleineren Würfel von selbst 0,06 größer. Das gilt nur für Knochen mit gleicher Drehung.
- **Zerrissene Säume:** Ist die unterste Reihe einer Seite durchsichtig, fällt der Boden des Würfels weg, und das Innere wird mitgezeichnet.
- **Formhelfer:** `bogen(seite, muster, farben, gespiegelt)` (flaches Blatt mit freiem Umriss: Falterflügel, Flosse, Schwimmhaut), `kugelaugen(m, knochen, x, y, z, farbe, g, licht)` (Augen von vorn und von der Seite zu sehen), `bauch(farbe, reihen, stufe)`, `schwungfedern()`, `zerrissen(muster)`.
- **Detailgrad (seit 2026-12-19):** Maßstab für neue Wesen: vorstehende Schnauze mit eigener Nase, vorstehende Augen statt gemalter Punkte, Pfoten oder Krallen statt Kastenfüßen, heller Bauch, freie Umrisse an Flügeln, Flossen und Stoff, dazu beweglicher Kiefer, Ohren, zweiteilige Arme und Schwänze, die nachlaufen. Aberrationen und Jenseitige bekommen eine sichtbar falsche Form, kein Paar leuchtender Punktaugen in einer dunklen Kapuze.
- **Bauhelfer:** `tatze(m, bein, x, z, b, t, farbe, krallen=...)` (Pfote mit Zehen), `fransen(m, knochen, x, y, z, breite, hoehe, farbe, tiefe=0, muster="1101")` (ausgefranster Saum, `y` ist die Oberkante, mit `tiefe` entlang z), `zucken(laenge, zeiten, winkel)` (Ohr, Schwanzspitze), `schnappen(laenge, *zeiten, auf=20)` (Kiefer), `baerenmimik(m)`.
- **Knochennamen:** Nur Beine am Boden heißen `leg…`, denn `Bewegung` behandelt sie besonders. Unterschenkel heißen `lauf_…` oder `schiene_…`.
- **Varianten:** Beim Umfärben gewinnt die genau gleiche Farbe, dann die Grundfarbe der Würfelseite. Neue Farben am Grundmodell in die Tabelle der Variante aufnehmen, sonst bleiben sie stehen.
- **Textur:** flächig, wenige Töne, kein Pixelrauschen. Augen mindestens so groß, dass sie in der Vorschau auffallen. Untertitel des Bildes kurz halten (etwa 80 Zeichen).

## Klänge, Gegenstände

- Klang: `"hurt": ["mob/sheep/say", 3, 1.5, 0.5]` = Vanilla-Datei, Anzahl der Dateien (`null` bei einer ohne Nummer), Tonhöhe, Lautstärke. Falsche Namen meldet der Generator.
- `ambient`, `hurt`, `death` spielen die Basisklassen selbst ab (`FremdeSounds.stimme`). Eigene Methoden nur für Abweichungen.
- Gegenstand: 16 × 16 Zeichen, Punkt = leer, `o` ist meist der Umriss. Licht und Schatten am Rand kommen automatisch dazu.
- Jedes Material braucht eine Verwendung, sonst schlägt `jedesMaterialHatEineVerwendung` fehl.

## Stück (`data/fremde/fremde/stueck/koenig_in_gelb.txt`)

- **Nicht von Hand ändern:** Die Datei baut `python werkzeuge/gen.py stueck` aus der Quelle `werkzeuge/stueck_koenig_in_gelb.txt` (ein Absatz je Zeile, Rollen `CASSILDA:`, Anweisungen `(...)`, feste Zeilen für Titel und Verse mit `|`, `---` erzwingt eine Seite). Das Werkzeug bricht nach Pixelbreite um, verteilt auf 14 Zeilen je Seite, teilt keine Anweisung und prüft höchstens 100 Seiten für das ganze Buch.
- Reiner Text, UTF-8. `== Akt 1 ==` und `== Akt 2 ==` beginnen die Akte, `---` beginnt eine neue Seite, Zeilen mit `#` sind Anmerkungen. Beide Akte stehen in einem Buch, der zweite folgt direkt auf den ersten. Wer seine erste Seite aufschlägt, liest ihn (der Client meldet das dem Server).
- Zeilen in runden Klammern sind Regieanweisungen (kursiv, grau). Eine Anweisung darf über mehrere Zeilen gehen: von der Zeile, die mit `(` beginnt, bis zur Zeile, die mit `)` endet. Zeilen aus Großbuchstaben mit Doppelpunkt (`CASSILDA:`) sind Rollen (fett).
- Der zweite Akt ist nahezu unleserlich: Auf der ersten Seite sind 97 % der Wörter verschleiert, ab der vierten alle, auch Rollen und Regieanweisungen (diese bleiben kursiv und grau). Welche Wörter es trifft, hängt fest an ihrer Stelle (Startwerte `WAHN_START`, `VOLL_AB` in `StueckText`). Lesbar sind nur Wörter in eckigen Klammern (`[Karkosa]`, dunkelrot), auch innerhalb einer Regieanweisung. Im ersten Akt fallen die Klammern einfach weg.
- Die Datei wird bei jedem Lesen neu geladen, ein Datapack kann sie ersetzen (`/reload`).

## Verhalten, Tests

- Animationen: Stehen, Laufen, Fliegen immer über `Animationen.laufen`, `schweben`, `fliegenLaufen`, `schwimmenLaufen` oder `new Bewegung<>(this, state -> ...)`, nie `DefaultAnimations.generic...`. `Bewegung` passt das Tempo der Beine dem Weg an und erkennt auch langsames Gehen. `SchwebeWesen` brauchen `move.fly`, Schwimmer `move.swim`. `AnimationTests` meldet fehlende Animationen und Sprünge.
- Fliegen ohne Wegfindung: `getMoveControl().setWantedPosition(x, y, z, tempo)` in `customServerAiStep` (`Flugsteuerung`, in `Wolkenwesen` schon gesetzt, dort auch `hoehe` und `kursWegVon`).
- Gespeicherte Werte: `addAdditionalSaveData`/`readAdditionalSaveData`. Für die Darstellung nötige: `SynchedEntityData`.
- Test: Gerüst mit `neu.py test`. `starr` für Wesen ohne eigenes Handeln, `setze` mit Handeln. Fähigkeiten als öffentliche Methode bauen und im Test direkt aufrufen. Am Ende `weg` und `abbauen`.
