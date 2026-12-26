# Testplan – Wesen der Fremde: Sumpf und Kryptiden (Stand 21.12.2026)

**Tester:** ____________  **Datum:** ____________  **Umgebung:** ____________

**Vorbereitung:** Testwelt mit OP-Rechten, nicht der Live-Server, Schwierigkeit „Normal“. Die Mod-Datei `fremde-1.21.1-0.1.0.jar` liegt im Ordner `mods` (der Spieltag der Fremde startet mit dem ersten Start). Alle Tests im **Überlebensmodus** (`/gamemode survival`) mit Rüstung, Schwert, Axt, Spitzhacke, Fackeln, einer Laterne, einem Fangsack und einem weißen Teppich.

**Abkürzung:** Wesen ruft man mit `/fremde spawn fremde:<name>` direkt an die eigene Position. So gerufene Wesen zählen nicht fürs Bestiarium. Kryptiden fliehen, wenn man sie aus der Nähe ansieht: dann kurz wegschauen.

## Tests

### 1. Moorbär

**Wo:** Sumpf, am Rand eines flachen Tümpels — **Weg dorthin:** `/fremde spawn fremde:moorbaer` ins knietiefe Wasser, dann aus 10 Blöcken Abstand 2 Minuten zusehen

- [ ] Das soll passieren: Ein dunkel olivbrauner Bär mit Algensträhnen, gebaut wie der Aschbär
- [ ] Er greift einen nicht von selbst an
- [ ] Im flachen Wasser schlägt er ab und zu ins Wasser, es spritzt, manchmal liegt danach ein Fisch am Ufer
- [ ] `/fremde spawn fremde:moorgaenger` in seiner Nähe: Der Bär geht auf den Moorgänger los
- [ ] Ihn schlagen: Er wehrt sich. Erlegt: Bärenfell, manchmal Kabeljau

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 2. Nebelspinne

**Wo:** Sumpf mit offenem Wasser, weit weg von Häusern — **Weg dorthin:** `/time set day`, `/weather clear`, dann `/fremde spawn fremde:nebelspinne`

- [ ] Am hellen Tag: Die Spinne ist nicht zu sehen (nur am Geräusch zu erkennen)
- [ ] `/time set night`: Eine nebelgraue Spinne mit roten Augen wird sichtbar
- [ ] Nachts 1 bis 2 Minuten aus 15 Blöcken zusehen: Dicht über dem Wasser hängen nach und nach Spinnennetze, höchstens 4
- [ ] Näher kommen: Sie greift an, ein Biss macht kurz langsam
- [ ] Danach `/time set day`

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 3. Moorschlinger

**Wo:** Sumpf, ein Tümpel mindestens 3 Blöcke tief — **Weg dorthin:** tauchen und `/fremde spawn fremde:moorschlinger`

- [ ] Das soll passieren: Ein schwarzbrauner Aal mit roten Augen und zwei Barteln bleibt an seinem Platz
- [ ] Näher als etwa 4 Blöcke heranschwimmen: Er beißt und zieht einen spürbar nach unten
- [ ] `/fremde spawn fremde:moorgaenger` ins Wasser neben ihn: Der Schlinger greift den Moorgänger an
- [ ] Erlegt: Schlingerschuppen

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 4. Moorläufer

**Wo:** Sumpf, am Tag — **Weg dorthin:** dreimal `/fremde spawn fremde:moorlaeufer`

- [ ] Das soll passieren: Braune Schnepfen mit sehr langem Schnabel, gebaut wie der Staubläufer
- [ ] Normal auf sie zugehen: Alle rennen weg. Schleichend: Sie bleiben
- [ ] Erlegt: Federn, manchmal rohes Hähnchen

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 5. Unkenkönig

**Wo:** Sumpf mit Moorgängern in der Nähe — **Weg dorthin:** `/fremde spawn fremde:unkenkoenig`, dann `/fremde spawn fremde:moorgaenger` 8 Blöcke daneben

- [ ] Das soll passieren: Eine dunkle Unke mit rotem Bauch und kleiner goldener Krone
- [ ] Der Moorgänger in seiner Nähe greift einen nicht an. Weiter als 16 Blöcke vom König entfernt schon
- [ ] Einen weißen Teppich neben ihm fallen lassen (Taste Q): Kurz darauf liegt eine **Unkenkrone** da, der Teppich ist fort
- [ ] Die Krone im Inventar: Der Effekt „Glück“ erscheint
- [ ] Ein zweiter Teppich: Er legt keine zweite Krone. Kurz darauf ist er fort
- [ ] Einen neuen Unkenkönig rufen und töten: Effekt „Pech“

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 6. Bilwis

**Wo:** Ebene mit hohem Gras, nachts, weit weg von Häusern — **Weg dorthin:** `/fremde spawn fremde:bilwis`, dann 2 bis 3 Minuten aus 20 Blöcken zusehen, ohne ihn direkt anzuschauen

- [ ] Das soll passieren: Ein kleiner, strohfarbener Schrat mit Ähren im Haar, gebaut wie der Waldschrat
- [ ] Ihn aus der Nähe ansehen: Er flieht
- [ ] Ab und zu läuft er schnurgerade und mäht dabei eine Schneise ins Gras. Getreidefelder und Blumen lässt er stehen
- [ ] Ihn schlagen: Er schlägt zurück. Erlegt: Weizen, manchmal Schrathaar

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 7. Rasselbock

**Wo:** Wald, nachts — **Weg dorthin:** `/fremde spawn fremde:rasselbock`, Laterne in die zweite Hand

- [ ] Das soll passieren: Ein graubrauner Hase mit kräftigem Geweih, ohne Flügel
- [ ] Mit Laterne kommt er näher. Rechtsklick mit dem Fangsack: Er ist gefangen
- [ ] Den Fangsack auf den Boden anwenden: Er ist wieder frei und bleibt in der Nähe
- [ ] Ohne Jahreszeiten-Mod nach etwa 8 Spieltagen (oder mit Jahreszeiten im Frühling) liegt ein **Rasselbockgeweih** bei ihm. In der Werkbank ergibt es 6 Knochenmehl

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 8. Buschgroßmutter

**Wo:** Dunkelwald, nachts, weit weg von Häusern — **Weg dorthin:** `/fremde spawn fremde:buschgrossmutter`, dann 10 Blöcke entfernt mit der Axt Stämme abbauen

- [ ] Das soll passieren: Eine alte Frau mit Moos-Kopftuch und langem Moos statt Bart, gebaut wie der Hemann
- [ ] Nach 8 abgebauten Stammblöcken: Schwindel, kurz schwarz, man steht plötzlich andersherum, man hört Kichern
- [ ] Neben einem Kreuzstumpf (Axt-Rechtsklick oben auf einen Stamm) weiterfällen: Nichts passiert
- [ ] Im Kreativmodus passiert nie etwas

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 9. Gütel

**Wo:** eine Höhle mit sichtbarem Erz in der Wand — **Weg dorthin:** `/fremde spawn fremde:guetel`, dann in der Nähe stehen bleiben

- [ ] Das soll passieren: Ein kleiner Geist in brauner Kutte mit roter Zipfelkappe und Grubenlicht, gebaut wie der Bergmönch
- [ ] Nach spätestens etwa 10 Sekunden geht er zu einem Erz in der Wand und klopft dreimal mit der Faust daran, man hört es klopfen
- [ ] Er flieht nicht, wenn man ihn ansieht
- [ ] Ihn schlagen: Er verschwindet in einer Staubwolke, ohne Drops

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 10. Bestiarium und Aussehen

**Wo:** überall — **Weg dorthin:** `/fremde bestiarium freischalten @s alle`, dann das Bestiarium öffnen

- [ ] Alle neun Wesen stehen mit Zeichnung und Text in ihrer Familie: Moorbär bei den Bären, Nebelspinne bei den Spinnentieren, Moorschlinger bei den Schlingern, Unkenkönig bei den Lurchen, Moorläufer bei den Laufvögeln, Bilwis bei den Schraten, Rasselbock bei den Mischwesen, Buschgroßmutter beim Waldspuk, Gütel bei den Berggeistern
- [ ] Jedes neue Wesen sieht erkennbar aus wie seine Familie
- [ ] Unkenkrone und Rasselbockgeweih haben eigene Bilder
- [ ] Im Kreativmenü haben die neun neuen Spawn-Eier ein richtiges Bild

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

## Ergebnis

☐ Alles OK  ☐ Mit Mängeln (siehe Bemerkungen)

Unterschrift: ____________________
