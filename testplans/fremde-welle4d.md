# Testplan – Wesen der Fremde: Welle 4d, seltene Arten des Unbekannten (Stand 16.12.2026)

**Tester:** ____________  **Datum:** ____________  **Umgebung:** ____________

**Vorbereitung:** Testwelt mit OP-Rechten, nicht der Live-Server. Die Mod-Datei `fremde-1.21.1-0.1.0.jar` liegt im Ordner `mods` (der Spieltag der Fremde startet mit dem ersten Start). Alle Tests im **Überlebensmodus** (`/gamemode survival`), außer wo etwas anderes steht. Ein Ort im Unbekannten: `/tp @s 13500 100 0` (Ring 4), danach ein passendes Biom suchen. Klarer Himmel: `/weather clear`.

**Abkürzung:** Seltene und verborgene Arten ruft man mit `/fremde selten fremde:<name>` direkt an die eigene Position: `prachtlaeufer`, `gletscherbaer`, `prismenhaeuter`, `bluetenwanderer`, `moosriese`, `eiskauz`, `echoschnecke`, `sternling`. Die Legende ruft man mit `/fremde legende fremde:sternenrochen`. So gerufene Wesen zählen nicht fürs Bestiarium.

## Tests

### 1. Prachtläufer: das schnellste Reittier

**Wo:** Ebene oder Savanne — **Weg dorthin:** `/fremde selten fremde:prachtlaeufer`, dazu `/fremde spawn fremde:riesenlaeufer` zum Vergleich. Melonenscheiben und zwei Sättel ins Inventar

- [ ] Das soll passieren: Ein großer Laufvogel mit türkisem Gefieder, rostroten Schwingen und langem Federschopf
- [ ] Schleichend oder mit Melonenscheiben in der Hand herangehen und füttern, bis Herzen erscheinen. Satteln und reiten: Er ist spürbar schneller als ein zahmer Riesenläufer und springt höher
- [ ] Einen zweiten rufen und erlegen: Es fallen 2 bis 4 Prachtfedern

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 2. Gletscherbär: Blaueis

**Wo:** Schnee-Biom — **Weg dorthin:** `/fremde selten fremde:gletscherbaer`

- [ ] Das soll passieren: Ein eisblauer Bär mit Eiszacken auf dem Rücken. Er greift nicht von sich aus an
- [ ] Ihn schlagen: Er wehrt sich
- [ ] Erlegt: Firnpelz und 2 bis 4 Blaueis

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 3. Prismenhäuter und Prismenkristall

**Wo:** in einer dunklen Höhle — **Weg dorthin:** `/fremde selten fremde:prismenhaeuter`, Bogen und Pfeile ins Inventar

- [ ] Das soll passieren: Seine Kristalle sind klar und schimmern bunt statt violett. Sie leuchten im Dunkeln
- [ ] Aus einigen Blöcken Abstand auf ihn schießen: Der Pfeil fliegt zurück
- [ ] Erlegt: Kristallsplitter und 1 bis 2 Prismenkristalle
- [ ] Den Prismenkristall setzen: Er macht die Umgebung hell. Mit der Spitzhacke abbauen: Er fällt als Block

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 4. Blütenwanderer: Blumen statt Saaten

**Wo:** offenes Gelände — **Weg dorthin:** `/fremde selten fremde:bluetenwanderer`

- [ ] Das soll passieren: Auf seinem Rücken blühen Kirschbäumchen und Azaleen
- [ ] Mit leerer Hand an die Flanke klicken: Man steht auf seinem Rücken, er bleibt stehen
- [ ] Oben mit Rechtsklick ernten: Es gibt Blumen oder Setzlinge, zum Beispiel Kirschsetzling, blühende Azalee oder Rosa Blütenblätter
- [ ] Gleich noch einmal ernten: Es gibt nichts. Nach 5 Minuten klappt es wieder

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 5. Moosriese: immer friedlich

**Wo:** Ebene oder Berge — **Weg dorthin:** `/fremde unruhe set 100`, dann `/fremde selten fremde:moosriese` und `/fremde spawn fremde:riese` zum Vergleich (Abstand halten)

- [ ] Das soll passieren: Moos, Farne und ein Bäumchen auf den Schultern, grünlicher Bart
- [ ] Der Riese greift an und wirft Felsbrocken. Der Moosriese tut nichts
- [ ] Den Moosriesen erlegen: Riesenknochen, Moosblöcke und Azaleen
- [ ] Danach `/fremde unruhe set 0`

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 6. Eiskauz: Nachtsicht vom Begleiter

**Wo:** Schnee-Biom, nachts — **Weg dorthin:** `/time set night`, `/fremde selten fremde:eiskauz`, etwa 15 Blöcke weggehen. Rohen Kabeljau oder Lachs ins Inventar

- [ ] Normal gehend herankommen. Bei etwa 10 Blöcken fliegt er lautlos davon und landet 10 bis 20 Blöcke weiter
- [ ] Schleichend oder mit dem Fisch in der Hand herankommen: Er bleibt sitzen
- [ ] Füttern, bis Herzen erscheinen: Er ist zahm
- [ ] Nachts in seiner Nähe: Man hat den Effekt Nachtsicht, er flackert nicht
- [ ] Mehr als 16 Blöcke weggehen oder `/time set day`: Die Nachtsicht endet nach spätestens 20 Sekunden

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 7. Echoschnecke: Echoscherbe

**Wo:** Höhle, am besten im Tiefen Dunkel — **Weg dorthin:** `/fremde selten fremde:echoschnecke`, einige Blöcke weggehen. Amethystscherben ins Inventar

- [ ] Das soll passieren: Eine dunkle Schnecke, deren Gehäuse türkis pulsiert
- [ ] Normal gehend herankommen: Bei etwa 4 Blöcken zieht sie sich ins Gehäuse zurück. Nach etwa 5 Sekunden ohne Störung kommt sie wieder hervor
- [ ] Sie im Gehäuse schlagen: Sie nimmt kaum Schaden
- [ ] Schleichend herankommen und mit einer Amethystscherbe anklicken: Eine Echoscherbe fällt
- [ ] Gleich noch einmal füttern: Meldung „Die Echoschnecke hat von dir schon gefressen.“, keine zweite Scherbe

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 8. Sternling: ein Wunsch

**Wo:** an der Oberfläche, nachts bei klarem Himmel — **Weg dorthin:** `/time set night`, `/weather clear`, `/fremde selten fremde:sternling`, etwa 12 Blöcke weggehen

- [ ] Normal gehend herankommen: Er flieht schnell
- [ ] Schleichend herankommen und mit leerer Hand anklicken: Im Chat steht in Gelb der Name einer Art, die im Bestiarium noch fehlt, mit Ring und Jahreszeit, dazu gibt es 1 bis 2 Sternstaub. Nur wenn keine Art mehr fehlt, gibt es stattdessen Glück (20 Minuten)
- [ ] Der Sternling steigt zum Himmel auf und verschwindet
- [ ] Einen neuen rufen, dann `/time set day`: Er zieht weiter (verschwindet)

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 9. Sternenrochen: Segen oder Haut

**Wo:** offenes Gelände, nachts bei klarem Himmel — **Weg dorthin:** `/time set night`, `/weather clear`, `/fremde legende fremde:sternenrochen`

- [ ] Das soll passieren: Ein riesiger nachtblauer Rochen (etwa 8 Blöcke breit) mit leuchtenden Sternen steigt auf und kreist hoch über einem. Er zieht einen funkelnden Schweif hinter sich her
- [ ] Still stehen und schleichen: Nach kurzer Zeit sinkt er bis knapp über den Kopf herab
- [ ] Aufstehen und herumlaufen: Er steigt wieder auf
- [ ] Noch einmal still stehen und schleichen, dann mit leerer Hand anklicken: Effekt Himmelssegen (20 Minuten) und eine Sternenschuppe
- [ ] Gleich noch einmal klicken: Meldung „Der Sternenrochen hat dich schon gesegnet.“
- [ ] Mit dem Segen aus großer Höhe springen: Kein Fallschaden
- [ ] Mit dem Segen fliegen (Trank des Fliegens oder Elytra) und in der Luft `/fremde spawn fremde:windreisser`: Er greift nicht an
- [ ] `/time set day`: Der Sternenrochen zieht weiter (verschwindet)
- [ ] Nachts einen neuen rufen und erlegen: Sternenhaut und 3 bis 6 Sternstaub. Die Region steht danach auf „Erwacht“ (`/fremde unruhe`)
- [ ] `/fremde legende`: Der Sternenrochen ist für diesen Spieler verwirkt
- [ ] Mit einem zweiten Spieler: `/fremde legende fremde:sternenrochen unterwegs`, dann in Ring 4 nachts warten. Bei Regen (`/weather rain`) erscheint er nicht, bei klarem Himmel nach einer Weile

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 10. Feste Werte der Reittiere

**Wo:** Ebene — **Weg dorthin:** drei Riesenläufer rufen (`/fremde spawn fremde:riesenlaeufer`), alle zähmen und satteln

- [ ] Alle drei sind gleich schnell, springen gleich hoch und haben gleich viele Herzen (15)

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 11. Bestiarium und Aussehen

**Wo:** überall — **Weg dorthin:** `/fremde bestiarium freischalten @s alle`, dann das Bestiarium öffnen

- [ ] Alle neun Arten stehen mit Zeichnung und Text in ihrer Familie: Prachtläufer bei den Laufvögeln, Gletscherbär bei den Bären, Prismenhäuter und Echoschnecke bei den Tiefenwesen, Blütenwanderer bei den Kolossen, Moosriese bei den Hünen, Eiskauz bei den Greifvögeln, Sternling bei den Lichtgeistern, Sternenrochen bei den Himmelsrochen
- [ ] Modelle, Animationen und Geräusche wirken stimmig, keine lila-schwarzen Texturen
- [ ] Gegenstände (Prachtfeder, Prismenkristall, Sternenschuppe, Sternenhaut) haben eigene Bilder und Namen auf Deutsch und Englisch

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

## Ergebnis

☐ Alles OK  ☐ Mit Mängeln (siehe Bemerkungen)

Unterschrift: ____________________
