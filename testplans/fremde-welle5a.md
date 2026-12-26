# Testplan – Wesen der Fremde: Welle 5a, Einbruch und Aberrationen (Stand 16.12.2026)

**Tester:** ____________  **Datum:** ____________  **Umgebung:** ____________

**Vorbereitung:** Testwelt mit OP-Rechten, nicht der Live-Server, Schwierigkeit „Normal“. Die Mod-Datei `fremde-1.21.1-0.1.0.jar` liegt im Ordner `mods` (der Spieltag der Fremde startet mit dem ersten Start). Alle Tests im **Überlebensmodus** (`/gamemode survival`) mit guter Rüstung, Schwert, Bogen, Pfeilen, einem Eimer Wasser und Essen. Ein Ort im Unbekannten: `/tp @s 13500 100 0` (Ring 4), danach ein offenes Gelände suchen, weit weg von Dörfern und eigenen Bauten.

**Abkürzung:** Aberrationen ruft man mit `/fremde spawn fremde:<name>` direkt an die eigene Position: `stueckwerk`, `gliederwurm`, `tauschling`, `brutsack`, `lotverderber`, `zehrling`. So gerufene Wesen zählen nicht fürs Bestiarium. Die Unruhe stellt man mit `/fremde unruhe set <Wert>`: ab 30 Unruhig, ab 55 Aufgewühlt, ab 80 Erwacht.

## Tests

### 1. Stückwerk

**Wo:** offenes Gelände in Ring 4 — **Weg dorthin:** `/fremde spawn fremde:stueckwerk`

- [ ] Das soll passieren: Es greift sofort an
- [ ] Etwa alle 20 Sekunden zittert es eine Sekunde lang und flackert hell, dann wechselt die Form. Während des Zitterns schlägt es nicht zu
- [ ] Die Formen sind an der Tönung zu erkennen: Frost (bläulich), Glut (orange), Dorn (grünlich), Krähe (dunkel)
- [ ] Frost: Treffer lassen einen frieren. Feuer (Flammen, Feuerzeug) schadet ihm deutlich mehr
- [ ] Glut: Treffer setzen einen in Brand. Es brennt selbst nicht. Mit dem Eimer Wasser darauf gießen: Es nimmt Schaden
- [ ] Dorn: Treffer verlangsamen stark, Schläge stoßen es kaum zurück
- [ ] Krähe: Es ist spürbar schneller, Treffer machen kurz blind. Pfeile schaden ihm deutlich mehr
- [ ] Erlegt: Nahtgarn

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 2. Gliederwurm

**Wo:** eine Höhle oder eine Wüste in Ring 4 — **Weg dorthin:** `/fremde spawn fremde:gliederwurm`

- [ ] Das soll passieren: Er greift an. Sein Körper besteht aus mehreren Gliedern
- [ ] Bei jedem Viertel verlorenen Lebens löst sich ein Glied vom Schwanz. Es kriecht als eigenes kleines Wesen weiter und greift an
- [ ] Mit jedem verlorenen Glied wird der Wurm sichtbar kürzer und schneller
- [ ] Ein Glied verschwindet nach etwa 20 Sekunden von selbst
- [ ] Erlegt: Gliederknochen. Alle noch lebenden Glieder verschwinden sofort und lassen nichts fallen

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 3. Tauschling

**Wo:** offenes Gelände, in der Nähe ein Lavasee oder eine Klippe — **Weg dorthin:** `/fremde spawn fremde:tauschling`, ihn einmal schlagen

- [ ] Das soll passieren: Ungeschlagen bleibt er friedlich. Nach dem Schlag greift er an
- [ ] Etwa alle 8 Sekunden tauscht er mit einem Geräusch den Platz mit einem
- [ ] Am Rand der Lava oder der Klippe kämpfen: Er tauscht nie so, dass man in Lava, Wasser, Feuer, Kakteen, Beerensträucher oder Pulverschnee landet oder mehr als 3 Blöcke tief fällt
- [ ] Erlegt: Tauschhaut

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 4. Brutsack

**Wo:** offenes Gelände — **Weg dorthin:** `/fremde unruhe set 40`, dann `/fremde spawn fremde:brutsack` und etwa 10 Blöcke zurücktreten

- [ ] Das soll passieren: Er bewegt sich nicht und lässt sich weder schieben noch wegschlagen
- [ ] Solange man in 12 Blöcken ist, schlüpft etwa alle 6 Sekunden ein Brutling und greift an
- [ ] Mehr als 6 Brutlinge gleichzeitig gibt es nicht
- [ ] `/fremde unruhe set 60`: Brutlinge schlüpfen schneller, etwa alle 4,5 Sekunden. `/fremde unruhe set 90`: etwa alle 3 Sekunden
- [ ] Mehr als 12 Blöcke weg gehen: Es schlüpfen keine neuen Brutlinge mehr
- [ ] Erlegt: Brutdrüse. Alle Brutlinge verschwinden sofort und lassen nichts fallen
- [ ] Danach `/fremde unruhe set 0`

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 5. Lotverderber

**Wo:** flaches Gelände — **Weg dorthin:** `/fremde spawn fremde:lotverderber`, etwa 3 Blöcke daneben stehen bleiben

- [ ] Das soll passieren: Er schwebt und greift nie selbst an
- [ ] In 6 Blöcken um ihn hebt es einen sanft an, solange man tiefer ist als er, und man fällt langsam
- [ ] Ihn schlagen: Für etwa 3 Sekunden kehrt sich die Falte um und drückt einen nach unten. Danach fällt man noch eine Weile langsam, man nimmt keinen Fallschaden
- [ ] Nach dem Weggehen fällt man noch etwa 5 Sekunden langsam
- [ ] Im Kreativmodus hebt er einen nicht an
- [ ] Erlegt: Schwerekern

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 6. Zehrling

**Wo:** offenes Gelände, nachts (`/time set night`) — **Weg dorthin:** `/fremde spawn fremde:zehrling`, satt herangehen

- [ ] Das soll passieren: Er greift nie an
- [ ] In 8 Blöcken bekommt man Hunger, die Hungerleiste sinkt schnell. Hat er Schaden genommen, heilt er sich dabei
- [ ] Ihn einmal schlagen: Er flieht etwa 30 Sekunden und kommt dann an die Stelle zurück, an der er getroffen wurde
- [ ] Erlegt: Zehrfaser

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 7. Einbruch in der Wildnis

**Wo:** offenes Gelände in Ring 4, weit weg von jeder Siedlung — **Weg dorthin:** `/fremde unruhe set 100`, `/time set night`, dann eine Weile herumlaufen

- [ ] `/fremde wesen` listet keine der sechs Aberrationen auf
- [ ] Bei hoher Unruhe kommt selten eine Aberration von selbst. Das kann dauern (etwa 1 % der Spawns in Ring 4)
- [ ] Es ist nie mehr als eine Aberration in der Nähe (128 Blöcke). Nach einem Einbruch kommt in dieser Gegend einen Spieltag lang keine neue
- [ ] Erlegt man eine von selbst gekommene Aberration, zählt sie fürs Bestiarium
- [ ] `/fremde unruhe set 20` (Wachsam): Es kommen keine Aberrationen mehr
- [ ] `/tp @s 7000 100 0` (Ring 2) mit Unruhe 100: Es kommen nie Aberrationen. In Ring 3 (`/tp @s 10000 100 0`) nur Stückwerk, Gliederwurm und Tauschling
- [ ] Danach `/fremde unruhe set 0`

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 8. Ruhe an bewohnten Orten

**Wo:** ein Dorf oder die eigene Siedlung in Ring 3 oder 4 — **Weg dorthin:** `/fremde zivilisation` zeigt, wie bewohnt der Ort ist (nötig sind mindestens 30 %). `/fremde unruhe set 100`

- [ ] Das soll passieren: Mitten im Ort und bis etwa 64 Blöcke davor kommt keine Aberration von selbst
- [ ] Danach `/fremde unruhe set 0`

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 9. Ausrüstung und Tränke

**Wo:** überall, mit Werkbank, Braustand, Schmiedetisch und einem zahmen Wolf — **Weg dorthin:** je ein paar Materialien der sechs Aberrationen ins Inventar (Kreativmenü)

- [ ] **Lotstiefel:** Schwerekern über Eisenstiefeln. Angezogen etwa 10 Blöcke tief springen: kein Schaden. Man springt etwas höher
- [ ] **Gliederkette:** 2 Gliederknochen über einer Kette. Man trifft einen Block weiter. Zwei Zombies hintereinander: Ein Schlag trifft beide. Steht ein Wolf oder Spieler dahinter, wird er nicht getroffen
- [ ] **Tauschband:** Tauschhaut mit 4 Fäden darum. In der Hand oder als Talisman (Curios): geduckt Rechtsklick auf den eigenen Wolf, man tauscht den Platz mit ihm. Danach 5 Sekunden Pause. Bei fremden oder wilden Tieren passiert nichts
- [ ] **Trank der Fülle:** Seltsamer Trank und Brutdrüse im Braustand. Gibt 4 goldene Herzen für 3 Minuten
- [ ] **Trank der Genügsamkeit:** Seltsamer Trank und Zehrfaser. 10 Minuten lang wächst der Hunger beim Rennen und Springen halb so schnell
- [ ] **Nahtgarn:** Im Schmiedetisch als Besatz mit einer Rüstungsvorlage: dunkelrote Verzierung

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 10. Bestiarium und Aussehen

**Wo:** überall — **Weg dorthin:** `/fremde bestiarium freischalten @s alle`, dann das Bestiarium öffnen

- [ ] Eine neue Klasse „Aberrationen“ mit den Familien Flickwesen (Stückwerk, Gliederwurm, Tauschling) und Fehlformen (Brutsack, Lotverderber, Zehrling)
- [ ] Bei den sechs steht statt eines Rings „Außerhalb der Ringe“
- [ ] Glied und Brutling stehen nicht im Bestiarium
- [ ] Modelle, Animationen und Geräusche wirken stimmig, keine lila-schwarzen Texturen. Die neuen Gegenstände und Spawn-Eier haben eigene Bilder

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

## Ergebnis

☐ Alles OK  ☐ Mit Mängeln (siehe Bemerkungen)

Unterschrift: ____________________
