# Testplan – Wesen der Fremde: Welle 6c, Ungetüme (Stand 19.12.2026)

**Tester:** ____________  **Datum:** ____________  **Umgebung:** ____________

**Vorbereitung:** Testwelt mit OP-Rechten, nicht der Live-Server, Schwierigkeit „Normal“. Die Mod-Datei `fremde-1.21.1-0.1.0.jar` liegt im Ordner `mods`. Alle Tests im **Überlebensmodus** (`/gamemode survival`), weit weg von Dörfern und eigenen Bauten: `/tp @s 5000 100 0`.

**Abkürzung:** Wesen ruft man mit `/summon fremde:<name>`: `tatzelwurm`, `ziegensauger`, `seehals`.

## Tests

### 1. Tatzelwurm

**Wo:** ebene Fläche — **Weg dorthin:** `/summon fremde:tatzelwurm ~16 ~ ~`

- [ ] Das soll passieren: Wurm mit Katzenkopf und zwei Vorderbeinen. Er liegt still, solange man weiter als 12 Blöcke weg ist
- [ ] Näher herangehen: Er kommt auf einen zu, springt aus bis zu 8 Blöcken und beißt beim Aufprall
- [ ] Nahe bei ihm bleiben: Er holt sichtbar Luft, dann kommt eine grüne Wolke nach vorn. Man ist 4 Sekunden vergiftet
- [ ] Beim Luftholen zur Seite gehen: kein Gift
- [ ] Er lässt 1 oder 2 Tatzelwurmschuppen fallen

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 2. Theriak

**Wo:** Braustand — **Weg dorthin:** `/give @s fremde:tatzelwurmschuppe`, dazu ein seltsamer Trank

- [ ] Das soll passieren: Die Schuppe braut den seltsamen Trank zu Theriak, Redstone verlängert ihn auf 8 Minuten
- [ ] `/effect give @s poison 60`, dann trinken: Das Gift ist sofort weg
- [ ] Den Befehl noch einmal eingeben: Man wird nicht vergiftet
- [ ] Das Symbol „Giftfest“ ist im Inventar zu sehen

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 3. Ziegensauger und Herde

**Wo:** Wiese — **Weg dorthin:** `/summon minecraft:sheep ~10 ~ ~`, dann `/summon fremde:ziegensauger ~14 ~ ~`, bei Tag

- [ ] Das soll passieren: Hager, mit Stacheln auf dem Rücken. Nachts leuchten die roten Augen
- [ ] Er reißt das Schaf. Statt Wolle und Fleisch liegt ein Kadaver da, und er saugt kurz daran
- [ ] Rechtsklick auf den Kadaver: Meldung, dass es ein Ziegensauger war
- [ ] Neuer Ziegensauger und ein Schaf mit Namensschild: Er lässt es in Ruhe

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 4. Ziegensauger und Spieler

**Wo:** Wiese bei Nacht (`/time set midnight`) — **Weg dorthin:** `/summon fremde:ziegensauger ~14 ~ ~`

- [ ] Allein: Er greift an, der Biss macht 5 Sekunden schwach
- [ ] Ein zweiter Spieler kommt auf 32 Blöcke heran: Er lässt ab und läuft weg

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 5. Seehals

**Wo:** Ufer eines großen, tiefen Sees, in der Dämmerung (`/time set 12000`) — **Weg dorthin:** `/summon fremde:seehals ~45 62 ~`, wobei die Stelle mitten im Wasser liegen muss. So gerufen verhält er sich wie ein natürlicher und zählt fürs Bestiarium

- [ ] Das soll passieren: Der lange Hals ragt aus dem Wasser, der Rücken liegt knapp unter der Oberfläche. Er zieht ruhig seine Bahn und dreht vor dem Ufer ab
- [ ] 10 Sekunden durchs Fernrohr ansehen: Seine Seite im Bestiarium ist vollständig
- [ ] Mit dem Boot hinfahren: Bei etwa 32 Blöcken taucht er mit Geräusch und Spritzern ab und ist fort
- [ ] Noch einmal rufen und `/time set noon`: Er taucht ebenfalls ab
- [ ] Mit dem Spawn-Ei vom Boot aus gesetzt: Er taucht ab und kommt nach gut 20 Sekunden wieder hoch, sobald man weiter als 32 Blöcke weg ist

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 6. Natürliches Erscheinen (beim Spielen nebenbei)

- [ ] Tatzelwurm in Höhlen und Bergen von Ring 3, Ziegensauger nachts in Savanne und Tafelbergen von Ring 3, Seehals abends und morgens auf großen Seen von Ring 2
- [ ] Die eigenen Weidetiere in der Siedlung bleiben unversehrt

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 7. Bestiarium

**Weg dorthin:** Das Bestiarium öffnen

- [ ] Das soll passieren: Unter den Kryptiden steht die Familie Ungetüme mit drei Seiten. Zeichnungen und Randnotizen passen zu den Wesen

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

## Ergebnis

**Gesamt:** ☐ Bestanden  ☐ Nicht bestanden

**Anmerkungen:** ______________________________
