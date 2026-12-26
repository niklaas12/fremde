# Testplan – Wesen der Fremde: Welle 5b, Entrückung und drei Jenseitige (Stand 16.12.2026)

**Tester:** ____________  **Datum:** ____________  **Umgebung:** ____________

**Vorbereitung:** Testwelt mit OP-Rechten, nicht der Live-Server, Schwierigkeit „Normal“. Die Mod-Datei `fremde-1.21.1-0.1.0.jar` liegt im Ordner `mods` (der Spieltag der Fremde startet mit dem ersten Start). Alle Tests im **Überlebensmodus** (`/gamemode survival`) mit guter Rüstung, Schwert, Bogen, Essen, einem Boot und einem **Fernrohr**. Ein Ort im Unbekannten: `/tp @s 13500 100 0` (Ring 4), danach ein offenes Gelände suchen, weit weg von Dörfern und eigenen Bauten.

**Abkürzung:** Jenseitige haben kein Spawn-Ei. Man ruft sie mit `/fremde spawn fremde:<name>` an die eigene Position: `fahler_gast`, `horizontgaenger`, `tiefenchor`. So gerufene Wesen zählen nicht fürs Bestiarium (Ausnahme: Test 6). Die Unruhe stellt man mit `/fremde unruhe set <Wert>`: ab 55 Aufgewühlt.

## Tests

### 1. Entrückung

**Wo:** offenes Gelände, nachts (`/time set night`), ohne Fackeln in der Nähe — **Weg dorthin:** `/fremde spawn fremde:tiefenchor` an Land, sofort 10 Blöcke weggehen. Die Sänger ersticken an Land langsam, das ist hier egal

- [ ] Das soll passieren: Ein gelbes Effektsymbol „Entrückung II“ erscheint
- [ ] Ab und zu hört man Schritte, Türen oder Stimmen hinter sich, ohne dass dort etwas ist. Seit 17.12.2026 auch Kisten, Fässer, Falltüren, Wasser, Eimer, Abbauen, Aufheben, Ofenknistern und eine Glocke
- [ ] Etwa alle 30 Sekunden wird einem kurz übel (der Bildschirm wabert)
- [ ] Die Ferne verschwimmt in gelblichem Nebel
- [ ] Milch trinken: Die Entrückung bleibt
- [ ] Die Sänger töten (`/kill @e[type=fremde:tiefenchor]`), dann eine Fackel neben sich stellen: Nach etwa einer Minute sinkt die Stufe auf I, nach einer weiteren Minute ist sie weg
- [ ] Im Dunkeln ohne Fackel sinkt sie nicht vorzeitig, sie läuft nur aus

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 2. Fahler Gast

**Wo:** offenes Gelände — **Weg dorthin:** `/fremde spawn fremde:fahler_gast`, dann etwa 20 Blöcke weggehen

- [ ] Das soll passieren: Er folgt einem in etwa 20 Blöcken Abstand. Geht man auf ihn zu, weicht er zurück
- [ ] Näher als 16 Blöcke: Entrückung I
- [ ] Etwa alle 10 Sekunden verbeugt er sich tief
- [ ] Während er sich verbeugt, schleichen und ihn ansehen: Er verbeugt sich noch einmal, Meldung „Der Fahle Gast nickt und ist fort.“, er verschwindet in Asche
- [ ] Ein zweiter Gast: ihn schlagen. Er greift an (fester Schlag), ruft aber keine weiteren Gäste
- [ ] Erlegt: Gelbes Tuch

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 3. Horizontgänger

**Wo:** weites, flaches Gelände (Ebene, Wüste) — **Weg dorthin:** `/time set 12500` (Abenddämmerung), dann `/fremde spawn fremde:horizontgaenger`

- [ ] Das soll passieren: Er steht sofort weit weg, 70 bis 100 Blöcke entfernt, eine sehr hohe, dünne, dunkle Gestalt
- [ ] Auf ihn zugehen oder reiten: Er weicht zurück, man kommt nicht näher
- [ ] Ihn zwei Sekunden ansehen: Entrückung II für eine Minute
- [ ] Pfeile und Schläge (falls man ihn erreicht) verletzen ihn nicht
- [ ] Ein von selbst gekommener Horizontgänger (Test 6) verschwindet, wenn die Dämmerung vorbei ist

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 4. Tiefenchor

**Wo:** Tiefsee in Ring 4 (`/locate biome minecraft:deep_ocean`) — **Weg dorthin:** mit dem Boot hinaus, `/fremde spawn fremde:tiefenchor` direkt über tiefem Wasser

- [ ] Das soll passieren: Fünf blinde Sänger bilden einen langsam kreisenden Ring im Wasser
- [ ] Im Umkreis von 24 Blöcken Entrückung II, auch im Boot
- [ ] Ins Wasser springen: Man wird langsam zur Mitte gezogen, kann aber dagegen anschwimmen. Die Sänger greifen an
- [ ] Zurück ins Boot und ans Ufer: An Land greifen sie nicht an
- [ ] Einen Sänger töten: Danach nur noch Entrückung I. Zwei töten: keine mehr
- [ ] Erlegt: ab und zu ein Chorstein. Rechtsklick mit Entrückung nimmt eine Stufe, der Stein ist dann weg

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 5. Fahler Schleier und Gelbes Tuch

**Wo:** überall, mit Werkbank und Schmiedetisch — **Weg dorthin:** Gelbes Tuch und Nahtgarn aus dem Kreativmenü

- [ ] Rezept: 5 Gelbes Tuch in Helmform, Nahtgarn oben in der Mitte. Ergibt den Fahlen Schleier
- [ ] Den Schleier tragen und Test 3 wiederholen (zwei Sekunden hinsehen): Entrückung höchstens II. Mit dem Schleier steigt sie auch nicht auf III
- [ ] Gelbes Tuch ist im Schmiedetisch ein Besatz: gelbe Verzierung

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 6. Einbruch und Ruhe

**Wo:** Ring 4, weit weg von jeder Siedlung — **Weg dorthin:** `/fremde unruhe set 70`, länger herumlaufen, nachts und in der Dämmerung, auch auf dem Meer

- [ ] Sehr selten kommt von selbst ein Jenseitiger (Gast nachts, Horizontgänger in der Dämmerung, Chor in der Tiefsee). Das kann lange dauern
- [ ] Ein von selbst gekommener Horizontgänger: durchs Fernrohr ansehen, das Bestiarium meldet einen Fund
- [ ] `/fremde unruhe set 40` (Unruhig): Es kommen keine Jenseitigen mehr, Aberrationen schon
- [ ] Im Dorf oder in der eigenen Siedlung (`/fremde zivilisation` mindestens 30 %): keine Entrückung, auch wenn ein gerufener Jenseitiger daneben steht. Eine mitgebrachte Entrückung fällt sofort ab
- [ ] Danach `/fremde unruhe set 0`

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 7. Bestiarium und Aussehen

**Wo:** überall — **Weg dorthin:** `/fremde bestiarium freischalten @s alle`, dann das Bestiarium öffnen

- [ ] Eine neue Klasse „Jenseitige“ mit den Familien Hof von Karkosa (Fahler Gast) und Himmelsfremde (Horizontgänger, Tiefenchor)
- [ ] Bei allen drei steht „Außerhalb der Ringe“
- [ ] Im Kreativmenü gibt es für sie keine Spawn-Eier
- [ ] Modelle, Animationen (Verbeugung, Singen, Schlag) und Geräusche wirken stimmig, keine lila-schwarzen Texturen. Gelbes Tuch, Chorstein, Fahler Schleier und das Effektsymbol haben eigene Bilder

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

## Ergebnis

☐ Alles OK  ☐ Mit Mängeln (siehe Bemerkungen)

Unterschrift: ____________________
