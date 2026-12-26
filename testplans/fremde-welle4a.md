# Testplan – Wesen der Fremde: Welle 4a, Landwesen des Unbekannten (Stand 15.12.2026)

**Tester:** ____________  **Datum:** ____________  **Umgebung:** ____________

**Vorbereitung:** Testwelt mit OP-Rechten, nicht der Live-Server. Die Mod-Datei `fremde-1.21.1-0.1.0.jar` liegt im Ordner `mods` (der Spieltag der Fremde startet mit dem ersten Start). Alle Tests im **Überlebensmodus** (`/gamemode survival`), außer wo etwas anderes steht. Ein Ort im Unbekannten: `/tp @s 13500 100 0` (Ring 4), danach ein passendes Biom suchen.

**Abkürzung:** Wesen ruft man mit `/fremde spawn fremde:<name>` direkt an die eigene Position: `riese`, `riesenlaeufer`, `wanderer`, `firnbaer`. Mit `elite` dahinter kommt die Elite. So gerufene Wesen zählen nicht fürs Bestiarium. Die Jahreszeit setzt man mit `/fremde saison set <jahreszeit>` (zurück mit `/fremde saison set auto`), die Unruhe der Region mit `/fremde unruhe set <wert>` (0 = Still, ab 30 = Unruhig).

## Tests

### 1. Riese: friedlich bei Ruhe

**Wo:** Berge oder Ebene, weit weg von Häusern — **Weg dorthin:** `/fremde unruhe set 0`, dann `/fremde spawn fremde:riese`

- [ ] Das soll passieren: Eine riesige, menschenähnliche Gestalt (etwa 5 Blöcke hoch) mit grauem Bart, Fellschurz und bemoosten Felsbrocken auf den Schultern läuft langsam umher
- [ ] Neben ihm stehen bleiben: Er greift nicht an
- [ ] Ihn einmal schlagen: Er wehrt sich (Schlag oder Stampfen)

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 2. Riese: Felswurf und Stampfen ab „Unruhig“

**Wo:** offene Ebene, weit weg von Häusern — **Weg dorthin:** `/fremde unruhe set 40`, dann `/fremde spawn fremde:riese`, etwa 15 Blöcke weggehen. Schild und gute Rüstung mitnehmen

- [ ] Nach höchstens 5 Sekunden greift er an, ohne dass man ihn trifft
- [ ] Auf 7 bis 28 Blöcke wirft er alle 5 Sekunden einen Felsbrocken im Bogen. Ein Treffer macht Schaden und stößt zurück. Wo der Brocken einschlägt, bleiben alle Blöcke heil
- [ ] Nah herangehen (unter 4,5 Blöcke): Er stampft, Staub fliegt, man wird weit zurückgeschleudert
- [ ] `/fremde spawn fremde:riesenlaeufer` neben den Riesen: Stampfen und Felsbrocken treffen den Riesenläufer nicht
- [ ] In ein Dorf oder eine eigene Siedlung gehen (bewohnter Ort, `/fremde zivilisation`), dort einen Riesen rufen: Er greift trotz Unruhe nicht an
- [ ] Danach `/fremde unruhe set 0`

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 3. Riesenknochen

**Wo:** überall — **Weg dorthin:** einen Riesen erlegen (`/fremde spawn fremde:riese`, mit `/gamemode creative` ist es schneller), dann zurück in den Überlebensmodus

- [ ] Drops: 2 bis 4 Riesenknochen, dazu Knochen
- [ ] Werkbank: 4 Riesenknochen (2×2) ergeben einen Riesenknochenblock. Der Block lässt sich wie ein Baumstamm in drei Richtungen setzen
- [ ] Den Block mit der Spitzhacke abbauen: Er droppt sich selbst. Von Hand abgebaut droppt er nichts
- [ ] Werkbank: 1 Riesenknochenblock ergibt 4 Riesenknochen, 1 Riesenknochen ergibt 6 Knochenmehl
- [ ] `/fremde spawn fremde:riese elite`: Der Name lautet „Bergbrecher“, er hat deutlich mehr Leben

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 4. Riesenläufer: scheue Herde

**Wo:** Savanne oder Wüste, am Tag — **Weg dorthin:** dreimal `/fremde spawn fremde:riesenlaeufer`, dann etwa 10 Blöcke weggehen. Melonenscheiben ins Inventar, aber nicht in die Hand

- [ ] Das soll passieren: Große, langbeinige Laufvögel mit sandfarbenem, gebändertem Gefieder und blaugrauem Kamm, etwa so hoch wie ein Reiter
- [ ] Aufrecht auf sie zugehen: Sie fliehen schon auf 16 Blöcke, sehr schnell
- [ ] Schleichend oder mit Melonenscheiben in der Hand: Sie bleiben stehen

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 5. Riesenläufer: schnellstes Reittier

**Wo:** Savanne oder Wüste — **Weg dorthin:** `/fremde spawn fremde:riesenlaeufer`. Melonenscheiben in der Hand, Sattel im Inventar. Zum Vergleich ein schnelles Pferd oder ein zahmes Goldhorn

- [ ] Mit Melonenscheiben füttern, bis Herzen erscheinen (im Mittel jede vierte Scheibe)
- [ ] Ohne Futter rechtsklicken, solange er wild ist: Man steigt nicht auf (kein Zureiten wie beim Pferd)
- [ ] Gezähmt: Sattel aufsetzen und reiten. Er ist spürbar schneller als das Pferd oder das Goldhorn
- [ ] Von 5 Blöcken Höhe springen: kein Fallschaden
- [ ] Zwei gezähmte Riesenläufer mit Melonen füttern: Sie vermehren sich nicht

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 6. Wanderer der Weite: hinaufklettern

**Wo:** Ebene oder Savanne, am Tag — **Weg dorthin:** `/fremde spawn fremde:wanderer`

- [ ] Das soll passieren: Ein riesiges Wesen (etwa 4 Blöcke breit) mit flachem Rückenpanzer, auf dem ein kleiner Acker mit Feldfrüchten und Büschen wächst. Es zieht sehr langsam umher
- [ ] Gegen ihn laufen: Er ist fest wie ein Block, schiebt nicht und lässt sich nicht schieben
- [ ] Mit leerer Hand an seiner Flanke rechtsklicken: Man steht auf seinem Rücken
- [ ] Oben stehen bleiben: Er bleibt stehen, solange man oben ist. Wieder herunterspringen: Er zieht weiter
- [ ] Aus mehr als 3 Blöcken Abstand rechtsklicken: Man klettert nicht hinauf

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 7. Wanderer der Weite: seltene Saaten

**Wo:** auf seinem Rücken — **Weg dorthin:** wie in Test 6

- [ ] Oben mit leerer Hand rechtsklicken: Meldung „Du erntest Saaten vom Rücken des Wanderers.“, 1 bis 2 Gegenstände landen im Inventar, grüne Funken
- [ ] Gleich noch einmal: Meldung „Hier ist schon geerntet. Die Pflanzen wachsen nach.“, nichts kommt dazu
- [ ] Ein zweiter Spieler erntet sofort danach: Er bekommt eigene Saaten
- [ ] Mehrmals über `/fremde spawn fremde:wanderer` ernten: Neben gewöhnlichen Samen und Beeren kommen seltene Saaten, etwa Fackellilien-Samen, Kannenpflanzen-Kapseln oder Feldfrüchte aus den Mods des Packs (Reis, Mais, Kaffeebohnen, Brokkoli-Samen usw.)
- [ ] Ihn eine Weile schlagen: Das Leben sinkt kaum, er heilt schnell und wird nicht zurückgestoßen. Er greift nie an

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 8. Firnbär: wach im Winter

**Wo:** Schneebiom, weit weg von Häusern — **Weg dorthin:** `/fremde saison set winter`, dann `/fremde spawn fremde:firnbaer`

- [ ] Das soll passieren: Ein großer, weißer Bär, größer als der Aschbär
- [ ] Neben ihm stehen bleiben: Er greift nicht an, auch nicht im Frühling (`/fremde saison set fruehling`)
- [ ] Ihn schlagen: Er wehrt sich. Nach einem Prankenhieb erscheint der Effekt Unterkühlung (etwa 8 Sekunden)
- [ ] Ihn in Pulverschnee locken: Er sinkt nicht ein und friert nicht
- [ ] `/fremde spawn fremde:firnbaer elite`: Der Name lautet „Weißpranke“

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 9. Firnbär: Sommerschlaf

**Wo:** in einer Höhle (fester Block über dem Kopf), weit weg von Häusern — **Weg dorthin:** `/fremde saison set sommer`, dann in der Höhle `/fremde spawn fremde:firnbaer`, sofort schleichen

- [ ] Er liegt schlafend da, ohne Honigvorrat daneben. Man hört ihn schnarchen
- [ ] Schleichend bis direkt an ihn heran: Er schläft weiter
- [ ] Aufrecht auf 6 Blöcke herangehen und warten: Nach einigen Sekunden wacht er brüllend auf und greift an
- [ ] Neu rufen und schlafend anschlagen: Er wacht sofort wütend auf
- [ ] Neu rufen, dann `/fremde saison set herbst`: Er wacht friedlich auf und greift nicht an
- [ ] Danach `/fremde saison set auto`

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 10. Bestiarium und Aussehen

**Wo:** überall — **Weg dorthin:** `/fremde bestiarium freischalten @s alle`, dann das Bestiarium öffnen

- [ ] Alle vier Arten stehen mit Zeichnung und Text in ihrer Familie: Riese bei den Hünen (neue Familie), Riesenläufer bei den Laufvögeln, Wanderer der Weite bei den Kolossen, Firnbär bei den Bären
- [ ] Das Inhaltsverzeichnis zählt insgesamt 70 Arten in 22 Familien
- [ ] Modelle, Animationen (Laufen, Werfen, Stampfen, Ernten, Schlafen) und Geräusche wirken stimmig, keine lila-schwarzen Texturen
- [ ] Gegenstände (Riesenknochen, Riesenknochenblock, Firnpelz) haben eigene Bilder und Namen auf Deutsch und Englisch

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

## Ergebnis

☐ Alles OK  ☐ Mit Mängeln (siehe Bemerkungen)

Unterschrift: ____________________
