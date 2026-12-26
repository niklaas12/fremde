# Testplan – Wesen der Fremde: Welle 8d, Lichtdrache, Schattendrache und Kreis der Elemente (Stand 23.12.2026)

**Tester:** ____________  **Datum:** ____________  **Umgebung:** ____________

**Vorbereitung:** Testwelt mit OP-Rechten, nicht der Live-Server, Schwierigkeit „Normal“. Die Mod-Datei `fremde-1.21.1-0.1.0.jar` liegt im Ordner `mods`. Alle Tests im **Überlebensmodus** (`/gamemode survival`), weit weg von Dörfern und eigenen Bauten. Sehr gute Rüstung und ein Bett in der Nähe helfen.

**Hinweis:** Stufen, Drachenruf und Hort stehen im Testplan `fremde-welle8a.md`, Zähmen, Wachsen und Fliegen in `fremde-welle8b.md`.

## Tests

### 1. Lichtdrache im Kampf

**Wo:** ebene, freie Fläche — **Weg dorthin:** `/time set day`, `/fremde hort licht alt`, dann den Drachen schlagen

- [ ] Sein Strahl ist schmal, reicht weit und blendet kurz
- [ ] Drei leuchtende Stellen erscheinen am Boden, und der Drache bekommt Leben zurück
- [ ] Stellt man sich in eine Lichtstelle, erlischt sie. Ein daraufgesetzter Block löscht sie auch
- [ ] Nachts (`/time set midnight`) erscheinen keine Lichtstellen, und seine Treffer sind schwächer

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 2. Schattendrache im Kampf

**Wo:** freie Fläche bei Nacht, etwa 20 Fackeln dabei — **Weg dorthin:** `/time set midnight`, `/fremde hort dunkelheit alt`, dann den Drachen schlagen

- [ ] Seine Wolke nimmt kurz die Sicht
- [ ] Dunkler Rauch am Boden: Ohne Licht verliert man darin Leben, und der Drache steht plötzlich neben einem
- [ ] Neben einer Fackel passiert beides nicht
- [ ] Bei Tag (`/time set day`) nimmt er sichtbar mehr Schaden

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 3. Kreis der Elemente

**Wo:** freie Fläche — **Weg dorthin:** `/summon fremde:feuerdrache ~ ~ ~8 {Stufe:"jung"}`, `/give @s fremde:frostklinge`

- [ ] Schläge mit der Frostklinge lassen es am Feuerdrachen blau funkeln
- [ ] Mit einem gewöhnlichen Eisenschwert funkelt es nicht
- [ ] Ein Schwert mit Bann funkelt am Schattendrachen (`/summon fremde:schattendrache ~ ~ ~8 {Stufe:"jung"}`)
- [ ] Falls Iron's Spellbooks dabei ist: Ein Eiszauber funkelt am Feuerdrachen

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 4. Eier ausbrüten

**Wo:** offene Wiese und ein dunkler, geschlossener Raum — **Weg dorthin:** `/fremde drache vergessen`, `/give @s fremde:lichtdrachenei`, `/give @s fremde:schattendrachenei`, dann `/gamerule randomTickSpeed 1000`

- [ ] Das Lichtei brütet bei Tag unter freiem Himmel, nachts nicht
- [ ] Das Schattenei brütet nur ohne jedes Licht, neben einer Fackel nicht
- [ ] Danach zurückstellen: `/gamerule randomTickSpeed 3`

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 5. Auf dem Lichtdrachen

**Wo:** freie Fläche bei Nacht — **Weg dorthin:** `/fremde drache vergessen`, `/fremde drache licht erwachsen`, Rechtsklick mit leerer Hand

- [ ] Man sieht im Dunkeln klar
- [ ] `/effect give @s poison 60`: Im Sattel läuft die Zeit doppelt so schnell ab
- [ ] Taste R: Getroffene Monster leuchten

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 6. Auf dem Schattendrachen

**Wo:** freie Fläche bei Nacht mit Zombies — **Weg dorthin:** `/fremde drache vergessen`, `/fremde drache dunkelheit erwachsen`

- [ ] Zombies bemerken einen im Sattel deutlich später als zu Fuß
- [ ] Taste R: Trifft er Monster, bekommt er Leben zurück, wenn er verletzt ist

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 7. Tausch und Zaumzeug

**Wo:** Lager der Schupplinge — **Weg dorthin:** `/fremde lager`

- [ ] Der Schuppenälteste tauscht die neuen Schuppen und bietet beide Eier gegen das Herz eines alten Drachen desselben Elements an
- [ ] Das Drachenzaumzeug lässt sich auch mit den neuen Schuppen bauen

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 8. Aussehen, Klänge und Bestiarium

- [ ] Der Lichtdrache trägt Federmähne, Strahlenkranz und vier Flügel, der Schattendrache ist hager mit zerrissenen Flügeln
- [ ] Löcher in den Flügeln sind durchsichtig, nichts flackert
- [ ] Alle sechs Drachen klingen verschieden und nicht zu laut
- [ ] Im Bestiarium stehen beide unter „Echte Drachen“, Zeichnungen und Texte passen

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

## Ergebnis

**Gesamt:** ☐ Bestanden  ☐ Nicht bestanden

**Anmerkungen:** ______________________________
