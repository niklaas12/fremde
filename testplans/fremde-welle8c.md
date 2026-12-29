# Testplan – Wesen der Fremde: Welle 8c, Wasserdrache und Luftdrache (Stand 23.12.2026)

**Tester:** ____________  **Datum:** ____________  **Umgebung:** ____________

**Vorbereitung:** Testwelt mit OP-Rechten, nicht der Live-Server, Schwierigkeit „Normal“. Die Mod-Datei `fremde-1.21.1-0.1.0.jar` liegt im Ordner `mods`. Alle Tests im **Überlebensmodus** (`/gamemode survival`), weit weg von Dörfern und eigenen Bauten. Sehr gute Rüstung und ein Bett in der Nähe helfen.

**Hinweis:** Stufen, Drachenruf und Hort stehen im Testplan `fremde-welle8a.md`, Zähmen, Wachsen und Fliegen in `fremde-welle8b.md`.

## Tests

### 1. Wasserdrache im Kampf

**Wo:** flaches Ufer an tiefem Wasser — **Weg dorthin:** `/fremde hort wasser alt`, dann den Drachen schlagen

- [ ] Sein Wasserstrahl stößt einen weit zurück und löscht, wenn man brennt
- [ ] Vorher `/effect give @s speed 60` eingeben: Der Strahl spült die Wirkung ab
- [ ] Nebel steigt auf. Darin sinken die Luftblasen, danach verliert man Leben. Außerhalb erholt man sich
- [ ] Mit Wasseratmung (`/effect give @s water_breathing 60`) schadet der Nebel nicht
- [ ] Lockt man ihn vom Wasser weg, wird er nach etwa 10 Sekunden langsamer und läuft zum Wasser zurück

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 2. Luftdrache im Kampf

**Wo:** freie Fläche — **Weg dorthin:** `/fremde hort luft alt`, dann den Drachen schlagen

- [ ] Sein Sturmstoß wirft einen in die Höhe
- [ ] Er fliegt früher und öfter als der Feuerdrache
- [ ] Fallwinde: Es pfeift, eine Sekunde später kommt eine Böe. Wer sich duckt, bleibt stehen, wer aufrecht steht, wird fortgeschleudert
- [ ] Wer mit Elytren darüber fliegt, stürzt (seit 0.7.1 ohne Langsamen Fall) und kann kurz nicht fliegen
- [ ] Setzt man ihn in der Luft in Brand, zum Beispiel mit einem Flammenbogen, kommt er herunter und bleibt etwa 10 Sekunden am Boden

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 3. Junge Drachen

**Wo:** freie Fläche — **Weg dorthin:** `/summon fremde:wasserdrache ~ ~ ~25 {Stufe:"jung"}`, danach dasselbe mit `fremde:luftdrache`

- [ ] Beide beachten einen erst aus der Nähe und fliehen mit wenig Leben
- [ ] Mit dem Drachenzaumzeug lassen sie sich bezwingen, wenn sie fliehen

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 4. Eier ausbrüten

**Wo:** ein See und ein hoher Turm oder Berg ab Höhe 160 — **Weg dorthin:** `/fremde drache vergessen`, `/give @s fremde:wasserdrachenei`, `/give @s fremde:luftdrachenei`, dann `/gamerule randomTickSpeed 1000`

- [ ] Das Wasserei schlüpft unter Wasser, an Land nicht
- [ ] Das Luftei schlüpft hoch oben unter freiem Himmel, unten nicht
- [ ] Danach zurückstellen: `/gamerule randomTickSpeed 3`

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 5. Auf dem Wasserdrachen

**Wo:** tiefer See oder Meer — **Weg dorthin:** `/fremde drache vergessen`, `/fremde drache wasser erwachsen`, Rechtsklick mit leerer Hand

- [ ] Er taucht dorthin, wo man hinsieht, etwa so schnell wie im Flug. Die Leertaste steigt
- [ ] Man ertrinkt nicht und sieht unter Wasser klar
- [ ] Der Ausdauerbalken sinkt beim Tauchen nicht
- [ ] Aus dem Wasser heraus kann man direkt losfliegen
- [ ] Taste R: Der Strahl stößt Monster zurück

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 6. Auf dem Luftdrachen

**Wo:** freie Fläche mit Weitsicht — **Weg dorthin:** `/fremde drache vergessen`, `/fremde drache luft erwachsen`

- [ ] Er fliegt rund zwei Minuten, bevor die Ausdauer leer ist
- [ ] Taste R: Der Sturmstoß wirft Monster in die Höhe

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 7. Tausch und Zaumzeug

**Wo:** Lager der Schupplinge — **Weg dorthin:** `/fremde lager`

- [ ] Der Schuppenälteste tauscht Wasser- und Luftdrachenschuppen gegen Drachenschuppen
- [ ] Er bietet beide Eier an, jeweils gegen das Herz eines alten Drachen desselben Elements
- [ ] Das Drachenzaumzeug lässt sich auch mit den neuen Schuppen bauen

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 8. Aussehen, Klänge und Bestiarium

- [ ] Der Wasserdrache hat Flossen und ein Rückensegel, der Luftdrache ist schlank mit großen Schwingen und Federn
- [ ] Beim Schlafen und Sitzen liegen die Schwingen an und stecken nicht auffällig im Boden
- [ ] Beide klingen anders als Feuer- und Erddrache und nicht zu laut
- [ ] Im Bestiarium stehen beide unter „Echte Drachen“, Zeichnungen und Texte passen

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

## Ergebnis

**Gesamt:** ☐ Bestanden  ☐ Nicht bestanden

**Anmerkungen:** ______________________________
