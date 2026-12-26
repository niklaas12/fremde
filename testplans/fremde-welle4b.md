# Testplan – Wesen der Fremde: Welle 4b, Schemen und Tiefe (Stand 15.12.2026)

**Tester:** ____________  **Datum:** ____________  **Umgebung:** ____________

**Vorbereitung:** Testwelt mit OP-Rechten, nicht der Live-Server. Die Mod-Datei `fremde-1.21.1-0.1.0.jar` liegt im Ordner `mods`. Alle Tests im **Überlebensmodus** (`/gamemode survival`), außer wo etwas anderes steht. Ein Ort im Unbekannten: `/tp @s 13500 100 0` (Ring 4), danach ein passendes Biom suchen.

**Abkürzung:** Wesen ruft man mit `/fremde spawn fremde:<name>` direkt an die eigene Position: `wandler`, `schattenlaeufer`, `eisweber`, `kristallhaeuter`. Mit `elite` dahinter kommt die Elite (nicht beim Wandler). So gerufene Wesen zählen nicht fürs Bestiarium. Die Jahreszeit setzt man mit `/fremde saison set <jahreszeit>` (zurück mit `/fremde saison set auto`).

## Tests

### 1. Wandler: die falsche Kuh

**Wo:** Wiese, am Tag — **Weg dorthin:** `/gamemode creative`, dann mehrmals `/fremde spawn fremde:wandler` und etwa 8 Blöcke weggehen. Dazu eine echte Kuh, ein echtes Schaf und ein echtes Pferd zum Vergleich (Spawn-Eier)

- [ ] Das soll passieren: Jeder Wandler erscheint als Kuh, Schaf oder Pferd, in Größe und Aussehen wie das echte Tier
- [ ] Ihn ansehen: Im Bestiarium erscheint kein Eintrag für den Wandler
- [ ] Zuhören: Die falsche Kuh blökt wie ein Schaf, das falsche Schaf muht, das falsche Pferd grunzt wie ein Schwein. Die Stimme klingt tiefer als beim echten Tier
- [ ] Um ihn herumgehen: Er dreht den Kopf und starrt einen unverwandt an, auf bis zu 16 Blöcke. Das echte Tier tut das nicht
- [ ] Er wirft keinen Schatten, das echte Tier schon
- [ ] Im Kreativmodus direkt neben ihn stellen: Er bleibt getarnt

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 2. Wandler: wahre Gestalt

**Wo:** Wiese — **Weg dorthin:** `/fremde spawn fremde:wandler`, etwa 10 Blöcke weggehen, dann `/gamemode survival`. Schwert und Rüstung mitnehmen

- [ ] Langsam herangehen: Auf etwa 4 Blöcke verwandelt er sich mit einem Geräusch in seine wahre Gestalt: hager, vornübergebeugt, grauviolette Haut mit hellen Flecken, ein Pferdemaul, lange Arme mit Knochenkrallen, fahle Augen
- [ ] Er greift sofort an. Jetzt erscheint er im Bestiarium
- [ ] Einen zweiten Wandler aus der Ferne mit einem Pfeil treffen: Er zeigt sich ebenso
- [ ] Einen dritten getarnten Wandler mit Rechtsklick anfassen: Er zeigt sich ebenso
- [ ] Einen gezeigten Wandler stehen lassen und mindestens 16 Blöcke weggehen, 30 Sekunden warten: Er hat sich neu getarnt (vielleicht als anderes Tier)
- [ ] Ihn erlegen: 1 bis 2 Wandlerhaut

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 3. Schattenläufer: Sprünge im Dunkeln

**Wo:** große, dunkle Höhle oder nachts unter freiem Himmel ohne Fackeln — **Weg dorthin:** `/time set night`, dann `/fremde spawn fremde:schattenlaeufer` und etwa 10 Blöcke weggehen. Schwert, Rüstung, ein Stapel Fackeln

- [ ] Das soll passieren: Eine dürre, tiefschwarze Gestalt mit langen Beinen und violettem Schimmer, ohne Gesicht außer zwei violett glühenden Augen, die Arme lösen sich in Rauch auf
- [ ] Er greift an und springt dabei immer wieder mit Rauch und Geräusch an eine dunkle Stelle nahe bei einem, gern in den Rücken
- [ ] Sein Treffer verdunkelt die Sicht (Effekt Dunkelheit, etwa 4 Sekunden)
- [ ] Ihn treffen: Ungefähr jedes zweite Mal springt er weg

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 4. Schattenläufer: Licht und Tag

**Wo:** wie in Test 3

- [ ] Rund um sich Fackeln setzen, sodass es hell ist: Kommt er ins Licht, nimmt er Schaden und springt sofort in den nächsten dunklen Fleck
- [ ] Er meidet beleuchtete Stellen bei seinen Sprüngen
- [ ] Draußen unter freiem Himmel `/time set day`: Er löst sich in Rauch auf
- [ ] Einen erlegen: Etwa jeder zweite lässt Schattenessenz fallen (nur wenn ein Spieler ihn tötet)
- [ ] `/fremde spawn fremde:schattenlaeufer elite`: Der Name lautet „Mitternachtsläufer“

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 5. Eisweber: Eisnetze

**Wo:** Schneebiom, nachts — **Weg dorthin:** `/fremde saison set winter`, `/time set night`, dann `/fremde spawn fremde:eisweber` und etwa 8 Blöcke weggehen. Feuerzeug, Lavaeimer, Rüstung

- [ ] Das soll passieren: Eine große Frostspinne mit weißblauem Hinterleib und Eiszacken, acht dünnen Beinen und eisblauen Augen
- [ ] Auf 3 bis 16 Blöcke verschießt er etwa alle 5 Sekunden ein Netz (sieht aus wie eine Spinnwebe im Flug)
- [ ] Getroffen: Ein durchscheinendes Netz aus Eisfäden umschließt einen. Laufen und Springen geht nicht mehr
- [ ] Nach etwa 4 Sekunden reißt das Netz von selbst
- [ ] Nochmal fangen lassen, dann dreimal auf das Netz schlagen: Es reißt sofort
- [ ] Nochmal fangen lassen, dann sich selbst anzünden oder in Lava treten: Das Netz schmilzt sofort
- [ ] Sein Biss verlangsamt stark (Langsamkeit II, etwa 3 Sekunden)

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 6. Eisweber: Klettern und Kälte

**Wo:** Schneebiom mit einer Mauer oder Klippe und etwas Pulverschnee — **Weg dorthin:** wie in Test 5

- [ ] Auf eine Mauer oder Klippe steigen: Er klettert hinterher wie eine Spinne
- [ ] Über Pulverschnee laufen: Er sinkt nicht ein und friert nicht
- [ ] Spinnweben in seinen Weg setzen: Er wird nicht langsamer
- [ ] Ihn erlegen: 1 bis 2 Frostseide, dazu manchmal Faden
- [ ] `/fremde saison set sommer`, dann etwa eine Stunde lang durch Schneebiome im Unbekannten ziehen: Es spawnen keine Eisweber (nur im Winter)
- [ ] `/fremde spawn fremde:eisweber elite`: Der Name lautet „Reifweberin“
- [ ] Danach `/fremde saison set auto`

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 7. Kristallhäuter: Spiegel aus Kristall

**Wo:** große Höhle unter Y 0 — **Weg dorthin:** `/fremde spawn fremde:kristallhaeuter`, etwa 12 Blöcke weggehen. Bogen, Pfeile, Schild, gute Rüstung

- [ ] Das soll passieren: Ein schwerer Höhlenkoloss auf vier Säulenbeinen, schiefergrau, auf dem Rücken Bündel violetter und türkiser Kristalle, zwei Kristallhörner, kleine violett glühende Augen. Um ihn glitzern Funken
- [ ] Neben ihm stehen bleiben: Er greift nicht an
- [ ] Einen Pfeil auf ihn schießen: Der Pfeil prallt mit Glanz und Klang ab und fliegt zurück zum Schützen. Er nimmt keinen Schaden
- [ ] Danach greift er an: langsam, aber harte Schläge mit Rückstoß. Er lässt sich kaum zurückstoßen
- [ ] Auch Schneebälle oder Dreizack prallen ab
- [ ] Im Nahkampf ist er zu besiegen (viel Leben, starke Panzerung). Drops: 2 bis 4 Kristallsplitter, 1 bis 3 Amethystscherben
- [ ] `/fremde spawn fremde:kristallhaeuter elite`: Der Name lautet „Spiegelkoloss“

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 8. Bestiarium und Aussehen

**Wo:** überall — **Weg dorthin:** `/fremde bestiarium freischalten @s alle`, dann das Bestiarium öffnen

- [ ] Alle vier Arten stehen mit Zeichnung und Text in ihrer Familie: Wandler und Schattenläufer bei den Schemen, Eisweber bei den Spinnentieren, Kristallhäuter bei den Tiefenwesen
- [ ] Das Inhaltsverzeichnis zählt insgesamt 74 Arten in 22 Familien
- [ ] Modelle, Animationen (Laufen, Verwandeln, Springen, Netzschuss, Biss, Abprallen) und Geräusche wirken stimmig, keine lila-schwarzen Texturen
- [ ] Gegenstände (Wandlerhaut, Frostseide, Schattenessenz, Kristallsplitter) haben eigene Bilder und Namen auf Deutsch und Englisch, die Schattenessenz hat einen farbigen Namen (selten)

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

## Ergebnis

☐ Alles OK  ☐ Mit Mängeln (siehe Bemerkungen)

Unterschrift: ____________________
