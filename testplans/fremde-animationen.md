# Testplan – Wesen der Fremde: Bewegungen aller Wesen (Stand 19.12.2026)

**Tester:** ____________  **Datum:** ____________  **Umgebung:** ____________

**Vorbereitung:** Testwelt mit OP-Rechten, nicht der Live-Server, Schwierigkeit „Normal“. Die neu gebaute Mod-Datei `fremde-1.21.1-0.1.0.jar` liegt im Ordner `mods`. Am besten im **Kreativmodus** auf einer ebenen Wiese, für die Angriffe im **Überlebensmodus** mit guter Rüstung.

**Abkürzung:** Wesen ruft man mit `/fremde spawn fremde:<name>` an die eigene Position. Zum Vergleich liegt zu jedem Wesen ein Bild mit allen Bewegungen in `bilder/animationen/<name>.png`.

## Tests

### 1. Gehen

**Wo:** ebene Wiese — **Weg dorthin:** nacheinander `firnbaer`, `riese`, `distelhase`, `erzschnecke`, `bernsteinkaefer` rufen

- [ ] Das soll passieren: Beim Losgehen und Anhalten geht eine Haltung weich in die andere über, nichts springt
- [ ] Auch ganz langsame Wesen (Erzschnecke, Riese) bewegen Beine oder Leib, statt stehend dahinzugleiten
- [ ] Die Füße passen ungefähr zum Tempo: Wer schneller läuft, macht schnellere Schritte. Kleine Beine zappeln nicht
- [ ] Zwei gleiche Wesen nebeneinander bewegen sich nicht im Gleichtakt

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 2. Kopf und Blick

**Wo:** ebene Wiese — **Weg dorthin:** `firnbaer`, `leitwolf`, `klagling` rufen und um sie herumgehen

- [ ] Das soll passieren: Der Kopf folgt dem Blick und nickt oder wittert dabei trotzdem weiter
- [ ] Der Kopf dreht sich nicht unnatürlich weit nach hinten

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 3. Fliegen, Schweben, Schwimmen

**Wo:** Wiese, danach ein See — **Weg dorthin:** `sturmfalke`, `sturmschwinge`, `schaefchenwolke`, `fluesterer`, im Wasser `glimmaal`, `lichtqualle`, `tiefennautilus`

- [ ] Das soll passieren: Im Steigen schlagen die Flügel schneller, im Sinken langsamer
- [ ] Quallen ziehen die Glocke zusammen und stoßen sich ab, die Fäden schwingen nach
- [ ] Beim Schweben auf der Stelle und beim Vorankommen sieht die Haltung verschieden aus

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 4. Angriffe

**Wo:** Wiese, Überlebensmodus — **Weg dorthin:** `aschbaer`, `windreisser`, `eisweber`, `knochensammler`, `riese` rufen

- [ ] Das soll passieren: Jeder Angriff holt sichtbar aus, trifft und läuft bis zum Ende durch
- [ ] Der Treffer fällt ungefähr mit dem Schaden zusammen
- [ ] Riese: Der Felsbrocken fliegt genau dann los, wenn die Arme nach vorn schnellen. Beim Stampfen kommen Schaden und Staub erst, wenn der Fuß aufschlägt
- [ ] Waldschrat (nach der Flucht auf unter 12 Blöcke nachsetzen): Der Ast verlässt die Hand mit dem Wurf
- [ ] Eisweber: Das Netz fliegt, wenn der Hinterleib nach vorn schnellt
- [ ] Bergmönch schlagen: Er holt erst Luft, beugt sich vor, dann kommen Rauch, Dunkelheit und Verdorren

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 5. Korrigierte Haltungen

**Wo:** Wiese — **Weg dorthin:** `schneehermelin` und `duenenfuchs` zähmen und sitzen lassen, dazu `dornling`, `holzweibel`, `grabwuehler`, `sandlaeufer`, `kristallhaeuter` rufen

- [ ] Das soll passieren: Schneehermelin macht Männchen, die Vorderpfoten hängen an der Brust. Beim Laufen bleiben die Beine am Leib
- [ ] Schneehermelin und Dünenfuchs: Der Schwanz liegt im Sitzen auf dem Boden, nicht darin
- [ ] Holzweibel: Die Schuhe schauen beim Gehen nur unter dem Rocksaum hervor
- [ ] Grabwühler: Nach dem Graben springen die Pfoten nicht
- [ ] Sandläufer steht mit den Füßen auf dem Boden
- [ ] Kristallhäuter: Beim Angriff und beim Zurückspiegeln flimmert nichts an den Beinen

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 6. Die unheimlichen Wesen

**Wo:** Wiese bei Nacht — **Weg dorthin:** `gliederwurm`, `wandler`, `zehrling`, `fahler_gast`, `kraehenfuerst`, `koenig_in_gelb`

- [ ] Das soll passieren: Sie bewegen sich bewusst ruckartig oder falsch, es wirkt aber gewollt und nicht wie ein Ruckeln des Spiels
- [ ] Mantel und Umhang schwingen hinter dem Leib und gehen nicht durch ihn hindurch
- [ ] Wandler: Das Verwandeln läuft ohne Sprung durch

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 7. Kosten

**Wo:** Wiese — **Weg dorthin:** etwa 30 Wesen rufen, F3 öffnen

- [ ] Das soll passieren: Die Bildrate bleibt ähnlich wie vorher

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

## Ergebnis

**Gesamt:** ☐ Bestanden  ☐ Nicht bestanden

**Anmerkungen:** ______________________________
