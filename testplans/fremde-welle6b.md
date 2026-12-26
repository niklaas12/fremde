# Testplan – Wesen der Fremde: Welle 6b, Vorboten und Waldspuk (Stand 19.12.2026)

**Tester:** ____________  **Datum:** ____________  **Umgebung:** ____________

**Vorbereitung:** Testwelt mit OP-Rechten, nicht der Live-Server, Schwierigkeit „Normal“. Die Mod-Datei `fremde-1.21.1-0.1.0.jar` liegt im Ordner `mods`. Alle Tests im **Überlebensmodus** (`/gamemode survival`). Ein Wald in der Wildnis: `/tp @s 5000 100 0` (etwa Ring 2), weit weg von Dörfern und eigenen Bauten. Nacht: `/time set midnight`.

**Abkürzung:** Wesen ruft man mit `/fremde spawn fremde:<name>`: `rotauge`, `schwarzer_hund`, `brockengespenst`, `hemann`, `wilder_jaeger`. So gerufene Wesen zählen nicht fürs Bestiarium und verschwinden nicht von selbst bei Tag.

## Tests

### 1. Rotauge

**Wo:** Wald bei Nacht — **Weg dorthin:** `/fremde spawn fremde:rotauge`, dann mindestens 20 Blöcke entfernt sein

- [ ] Das soll passieren: Große graue Gestalt mit Mottenflügeln, die roten Augen leuchten im Dunkeln
- [ ] 5 Sekunden genau ansehen (weiter als 16 Blöcke weg): Das Bild schwankt 6 Sekunden lang
- [ ] Näher als 16 Blöcke herangehen: Es fliegt schräg nach oben davon, die Flügel schlagen, dann ist es fort

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 2. Schwarzer Hund

**Wo:** Wald oder Ebene bei Nacht, allein — **Weg dorthin:** `/fremde spawn fremde:schwarzer_hund`

- [ ] Das soll passieren: Der große schwarze Hund mit glühenden Augen folgt in 8 bis 16 Blöcken Abstand und hält an, wenn man stehen bleibt
- [ ] Dazu `/fremde spawn fremde:dornling`: Der Dornling läuft weg, statt anzugreifen
- [ ] Vanilla-Monster greifen weiter an
- [ ] Den Hund schlagen: Effekt „Pech“ für 20 Minuten

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 3. Hüttenmops

**Wo:** im Freien — **Weg dorthin:** `/summon fremde:schwarzer_hund ~ ~ ~5 {Variante:"huettenmops"}`

- [ ] Das soll passieren: Dunkler, zottiger Pudel mit gelben Augen
- [ ] `/summon minecraft:lightning_bolt ~10 ~ ~`: Der Mops hebt den Kopf und heult, erst nach 3 Sekunden schlägt der Blitz ein

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 4. Brockengespenst

**Wo:** Berg — **Weg dorthin:** `/summon fremde:brockengespenst ~40 ~ ~`

- [ ] Das soll passieren: Durchscheinende graue Gestalt, etwa 8 Blöcke hoch, mit blassem Ring um den Kopf. Sie dreht sich zu einem hin
- [ ] Von hinten hört man schwere Schritte, immer wieder mit Pausen
- [ ] Pfeile und Schläge richten nichts aus
- [ ] Näher als 24 Blöcke herangehen: Sie löst sich in Nebel auf

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 5. Hemann

**Wo:** Wald bei Nacht, keine Fackel in der Nähe — **Weg dorthin:** `/summon fremde:hemann ~12 ~ ~`

- [ ] Das soll passieren: Nichts zu sehen, aber alle 8 bis 12 Sekunden ist ein Ruf zu hören
- [ ] Dem Ruf nachgehen: Er springt einem auf den Rücken (mit F5 von außen ansehen: Sitzt er richtig?), dazu Langsamkeit II und Hunger
- [ ] Eine Fackel setzen und danebenstehen: Er ist sofort fort, die Wirkungen enden nach 2 Sekunden
- [ ] Noch einmal, diesmal in ein Haus gehen: Auch dort ist er fort. Unter Bäumen bleibt er
- [ ] Mit ihm auf dem Rücken abmelden und wieder anmelden: Er ist fort

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 6. Wilde Jagd

**Wo:** Wald bei Nacht — **Weg dorthin:** `/summon fremde:wilder_jaeger ~40 ~ ~`, stehen bleiben

- [ ] Das soll passieren: Nach 2 Sekunden reitet er mit 4 bis 6 Geisterhunden gerade auf einen zu, Hufe und Ruf sind zu hören. Die Bewegung ist flüssig, Hufe am Boden, auch am Hang
- [ ] Im Weg stehen: Rund 4 Herzen Schaden (ohne Rüstung), man fliegt zur Seite und ist kurz langsam. Nur ein Treffer je Ritt
- [ ] Zur Seite gehen: Nichts geschieht
- [ ] `/fremde spawn fremde:holzweibel` auf den Weg stellen: Es wird mitgerissen
- [ ] Mit der Axt einen Kreuzstumpf in 16 Blöcken hauen: Weder Holzweibel noch Spieler werden getroffen
- [ ] Nach etwa 200 Blöcken vergeht die Jagd

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 7. Natürliches Erscheinen (beim Spielen nebenbei)

- [ ] Schwarzer Hund nachts in Ring 1, Hemann nachts im Wald von Ring 2
- [ ] Rotauge vor dem Einrücken neuer Arten, Brockengespenst auf hohen Bergen bei Regen, Wilde Jagd etwa in jeder zehnten Waldnacht. Vor der Jagd ertönt 5 Sekunden vorher der Ruf
- [ ] In der eigenen Siedlung kommt nichts davon

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 8. Bestiarium

**Weg dorthin:** Das Bestiarium öffnen

- [ ] Das soll passieren: Unter den Kryptiden stehen die Familien Vorboten und Waldspuk mit zusammen sechs Seiten. Zeichnungen und Randnotizen passen zu den Wesen

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

## Ergebnis

**Gesamt:** ☐ Bestanden  ☐ Nicht bestanden

**Anmerkungen:** ______________________________
