# Testplan – Wesen der Fremde: Welle 6a, Kryptiden des Waldes (Stand 18.12.2026)

**Tester:** ____________  **Datum:** ____________  **Umgebung:** ____________

**Vorbereitung:** Testwelt mit OP-Rechten, nicht der Live-Server, Schwierigkeit „Normal“. Die Mod-Datei `fremde-1.21.1-0.1.0.jar` liegt im Ordner `mods`. Alle Tests im **Überlebensmodus** (`/gamemode survival`). Ein Wald in der Wildnis: `/tp @s 5000 100 0` (etwa Ring 2), weit weg von Dörfern und eigenen Bauten.

**Abkürzung:** Wesen ruft man mit `/fremde spawn fremde:<name>`: `waldschrat`, `schratzel`, `holzweibel`, `klagling`, `wolpertinger`. So gerufene Wesen zählen nicht fürs Bestiarium; das Fernrohr (Test 2) braucht deshalb ein natürlich gespawntes Wesen.

## Tests

### 1. Scheu und Spuren

**Wo:** Wald auf Gras — **Weg dorthin:** `/fremde spawn fremde:holzweibel`, ein paar Schritte zurückgehen

- [ ] Das soll passieren: Wer das Holzweibel aus weniger als 16 Blöcken ansieht, dem läuft es davon
- [ ] Schleichend ansehen: Es bleibt
- [ ] Ein Wesen laufen lassen: Auf Gras oder Erde bleiben flache Fußabdrücke zurück, nicht dichter als alle 4 Blöcke
- [ ] Rechtsklick auf einen Abdruck: Unten steht „Spur: Holzweibel“
- [ ] Wegschauen und 30 Blöcke weggehen: Nach etwa 10 Sekunden ist das geflohene Wesen fort

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 2. Fernrohr

**Wo:** Wald in Ring 1 oder 2, nachts — **Weg dorthin:** warten, bis ein Kryptid natürlich erscheint (Spuren zeigen, wo eins ist)

- [ ] Das soll passieren: Durchs Fernrohr gesehen flieht es nicht, auch aus der Nähe nicht
- [ ] Drei Sekunden ansehen: Das Bestiarium meldet die Art als beobachtet

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 3. Waldschrat

**Wo:** Wald — **Weg dorthin:** `/fremde spawn fremde:waldschrat`

- [ ] Das soll passieren: Groß und zottig, flieht beim Ansehen
- [ ] Nachsetzen (näher als 12 Blöcke): Alle 2 Sekunden fliegt ein Ast, der wenig Schaden macht
- [ ] Ganz nah herangehen oder ihn schlagen: Er schlägt kräftig zu
- [ ] Erlegt: Schrathaar und Stöcke. Schrathaar in die Werkbank: 2 Faden
- [ ] Der Schneeschrat ist weiß (selten, nur natürlich)

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 4. Erdstall und Schratzeln

**Wo:** neu erkundetes Gelände in Wald, Ebene oder Bergen — **Weg dorthin:** einen schmalen Treppengang in den Boden suchen (etwa einer je 20 × 20 Chunks)

- [ ] Das soll passieren: Eine Treppe führt 4 bis 8 Blöcke hinab in enge Gänge mit Knicken und Mulden in den Wänden (Lichtnischen)
- [ ] Darin sitzen 2 bis 3 kleine graue Schratzeln, die vor Blicken davonhuschen, aber nicht verschwinden
- [ ] Brot in eine Lichtnische legen (Rechtsklick mit Brot) und weggehen: Später ist das Brot fort
- [ ] Nach dem nächsten Spieltag (`/fremde` zeigt den Spieltag) liegt eine Gegengabe darin. Rechtsklick mit leerer Hand nimmt sie heraus
- [ ] Drei Gaben innerhalb von sieben Spieltagen: Feuer, das in 24 Blöcken um die Nische entsteht, geht nach 2 Sekunden zischend aus
- [ ] Eine Lichtnische abbauen oder einen Schratzel töten: Effekt „Verlegt“, alle 3 Minuten tauschen zwei Inventarplätze
- [ ] Nach der dritten Gabe in sieben Spieltagen liegt am nächsten Spieltag statt der Gegengabe eine Lichtnische darin. Beim Herausnehmen steht in Gold im Chat, dass die Schratzeln sie schenken
- [ ] Weitere Gaben bringen demselben Spieler keine zweite Lichtnische
- [ ] Die eigene Nische zu Hause setzen: Sie nimmt Brot und gibt Gegengaben. Beim Abbauen fällt sie als Gegenstand, ohne „Verlegt“

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 5. Totenwache

**Wo:** Wildnis, nachts — **Weg dorthin:** dort sterben (`/kill @s`), zurückkehren

- [ ] Das soll passieren: In der folgenden Nacht sitzen 2 bis 3 Schratzeln still an der Stelle, sobald man auf 48 Blöcke herankommt
- [ ] Sie fliehen nicht. Bei Tagesanbruch sind sie fort
- [ ] An einem bewohnten Ort oder im Heimatland (Ring 0) passiert das nicht

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 6. Holzweibel und Kreuzstumpf

**Wo:** Wald bei Tag — **Weg dorthin:** `/fremde spawn fremde:holzweibel`

- [ ] Das soll passieren: Schleichend auf 4 Blöcke heran: Sie lässt Holzspäne fallen, einmal je Spieltag
- [ ] Nach dem nächsten Spieltag sind die Späne im Inventar zu Goldklumpen geworden. Weggeworfene Späne bleiben Späne
- [ ] Mit der Axt oben auf einen Baumstumpf (Stamm auf Erde, darüber frei): drei Kreuze, Kreuzstumpf
- [ ] In 16 Blöcken um den Kreuzstumpf flieht das Holzweibel nicht
- [ ] Wer sie schlägt, bekommt keine Späne mehr von ihr

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 7. Klagling

**Wo:** Taiga, Dämmerung — **Weg dorthin:** `/fremde spawn fremde:klagling`, Glasflasche in die Hand

- [ ] Das soll passieren: Man hört ihn schluchzen, er ist langsam und verweint
- [ ] Rechtsklick mit der Glasflasche: Er zerfließt, in der Flasche sind Klagtränen
- [ ] Getötet: Er zerfließt ohne Drop
- [ ] Mit Blindheit oder Übelkeit (z. B. `/effect give @s blindness 30`) Klagtränen trinken: Die Effekte vergehen, die Flasche bleibt

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 8. Wolpertinger

**Wo:** Wald, nachts — **Weg dorthin:** `/fremde spawn fremde:wolpertinger`, Laterne in die Nebenhand, Fangsack in die Haupthand

- [ ] Das soll passieren: Hase mit Geweih und Flügeln; ohne Laterne flieht er in Gleitsprüngen und nimmt keinen Fallschaden
- [ ] Mit Laterne in der Hand kommt er heran und flieht nicht
- [ ] Rechtsklick mit dem Fangsack: „Fangsack mit Wolpertinger“
- [ ] Voller Sack, Rechtsklick auf den Boden: Er ist frei, zahm, flieht nicht mehr und verschwindet nicht
- [ ] Ab dem nächsten Spieltag liegt einmal am Tag eine Feder, Beeren oder ein Pilz bei ihm, wenn ein Spieler in der Nähe ist
- [ ] Rezept Fangsack: oben Stock, Faden (oder Schrathaar), Stock; Mitte Leder, frei, Leder; unten drei Leder

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 9. Ruhe für Bauende

**Wo:** eigene Siedlung (ab 30 % Zivilisation) — **Weg dorthin:** längere Zeit dort sein

- [ ] Das soll passieren: Dort spawnen keine Kryptiden und es entstehen keine Spuren

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________
