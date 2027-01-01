# Der Letzte Erbauer

Boss des Ends, zweiter Teil von Welle 10c (0.17.0). Grundlage ist [14-dimensionen.md](14-dimensionen.md), Abschnitt 4.4. Alle Zahlen sind Startwerte von Claude.

## 1. Die unfertige Stadt

- **Wo:** nur im Vergessen (ab 10.000 Blöcken von der Dracheninsel), in neu erzeugten Chunks. Etwa jede dritte Stelle des Rasters taugt, im Mittel liegen also rund 750 Blöcke zwischen zwei Städten.
- **Wie man sie findet:** Ein **Altes Lot** zeigt per Rechtsklick Richtung und ungefähre Entfernung. Es kommt vom Steinsetzer, wenn man ihm beim Bauen hilft.
- **Standort:** Vor dem Tor liegt immer fester Boden. Der Rest darf über die Insel hinausragen, denn die Stadt bringt ihren eigenen Fels mit. Endstädten kommt sie nicht zu nahe.
- **Drei Ebenen:** Keller, Bauplatz und Gerüst. Blickpunkt ist das Podest mit dem großen Fenster und dem Kran. Zwei Treppen führen aus dem Keller, zwei aufs Gerüst.
- In der Stadt spawnt sonst nichts.

Gebaut wird sie von `mod/werkzeuge/bauplatz.py`, Bilder: `bilder/unfertige_stadt.png` und `bilder/letzter_bau.png`.

## 2. Ablauf

1. Er steht an seinem Tisch und rechnet. Solange trifft ihn nichts.
2. Wer ein Altes Lot an den **Grundstein** hält, weckt ihn. Das Lot ist verbraucht.
3. Er kämpft zu Fuß, geht immer wieder auf sein Podest und **baut den Platz um**. Danach kommt er herunter und ist kurz erschöpft.
4. Sind 30 Sekunden lang alle fort, hört er auf und ist wieder gesund. Das Lot ist trotzdem weg.
5. Nach seinem Ende steht die Stadt **einmal fertig** da, etwa eine Minute lang, dann zerfällt sie von oben.
6. Nach 7 Spieltagen holt ihn ein neues Lot zurück.

## 3. Umbauten

Vor jedem Umbau leuchtet der Grundriss: **helles Gitter ist sicher, rote Streifen nicht**. Der Unterschied ist auch ohne Farbe zu sehen. Jeder Plan hat zwei Karten, die auch gespiegelt vorkommen.

| Plan | Was geschieht | Wer falsch steht |
|---|---|---|
| **Mauern** | Mauern wachsen, dann geht ein Schlag über den Platz | 16 Schaden, Stoß |
| **Türme** | Türme heben jeden hoch, der hell steht. Unten steigt die Leere | 16 Schaden, wer unten bleibt |
| **Brücke** | Alles Rote fällt für 8 Sekunden weg | Sturz in den Keller, kein weiterer Schaden |
| **Decke** | Eine Decke entsteht und stürzt herab, hell sind ihre Lücken | 18 Schaden |

- **Ansage:** 3,2 / 2,8 / 2,5 Sekunden, je nach Phase. Beim ersten Mal erklärt eine Zeile, was zu tun ist.
- **Reihenfolge:** zuerst immer Mauern, nie zweimal hintereinander dasselbe, zuletzt oft die Brücke.
- **Blöcke von Spielern** bleiben immer stehen. Er baut nur in Luft, und was er baut, verschwindet von selbst, auch nach einem Neustart.

## 4. Kampf

460 Leben, Rüstung 8, drei Phasen. Mehrere Spieler geben ihm mehr Leben und Schaden wie bei den Erstgeborenen.

- **Hiebe:** quer mit der Kelle (12), dann von oben mit dem Lot (15). In Phase 3 trifft der erste rundum.
- **Wurf:** Steine von oben (9), jeder mit einem Ring am Boden. Kommt, wenn man weit weg oder hoch steht.
- **Versetzen:** Kommt er zu Fuß nicht hin, versetzt er sich. Wo er auftaucht, sieht man vorher.
- **Gute Zeit zum Zuschlagen:** Erschöpft nimmt er das 1,5-Fache, beim Zeichnen nur die Hälfte.

| Phase | Aussehen | Bauweise |
|---|---|---|
| 1 | noch ganz Mensch | sauber |
| 2 | rechte Hälfte Enderman | schief: Parzellen verrutschen, Mauern haben Scharten |
| 3 | ganz Enderman, lange Finger | Löcher: Platten fehlen im Weg, Stellen brechen weg |

## 5. Beute

- **Letzter Bauplan** (einmal je Sieg), 2–4 Hohlknochen, 2–4 Gesichtsscherben, 1–2 Alte Lote.

**Letzter Bauplan:** merkt sich ein kleines Bauwerk und baut es anderswo noch einmal.

- Zwei Ecken anklicken, höchstens 9 × 9 × 9 Blöcke. Dann irgendwohin klicken: Es entsteht dort, so gedreht, wie man steht.
- Jeder Block kostet sein Gegenstück aus dem eigenen Inventar. Fehlt etwas, entsteht der Rest beim nächsten Klick.
- Er ersetzt nichts und hält sich an Schutzgebiete.
- Behälter, Türen, Betten, gefüllte Kessel und Leuchtflechten nimmt er nicht auf.
- Geduckt in die Luft klicken leert ihn.

## 6. Offene Fragen

- Ist die Ansage lang genug, um den Grundriss zu lesen, auch mit Elytra und mehreren Spielern?
- Sind 7 Tage Pause richtig, oder soll er seltener wiederkommen?
- Darf der Bauplan größer werden?
