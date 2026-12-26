# Testplan – Wesen der Fremde: Höhle und Küste (Stand 21.12.2026)

**Tester:** ____________  **Datum:** ____________  **Umgebung:** ____________

**Vorbereitung:** Testwelt mit OP-Rechten, nicht der Live-Server, Schwierigkeit „Normal“. Die Mod-Datei `fremde-1.21.1-0.1.0.jar` liegt im Ordner `mods` (der Spieltag der Fremde startet mit dem ersten Start). Alle Tests im **Überlebensmodus** (`/gamemode survival`) mit Rüstung, Schwert, Fackeln, Spitzhacke und einem Wassereimer.

**Abkürzung:** Wesen ruft man mit `/fremde spawn fremde:<name>` direkt an die eigene Position. So gerufene Wesen zählen nicht fürs Bestiarium. Aus dem Spawn-Ei gerufene Höhlenbären und Grundhünen sind wach, per `/fremde spawn` gerufene schlafen, wenn sie unter Dach stehen.

## Tests

### 1. Höhlenbär

**Wo:** eine Höhle — **Weg dorthin:** in die Höhle gehen, `/fremde spawn fremde:hoehlenbaer`

- [ ] Das soll passieren: Der Bär liegt schlafend da und schnarcht ab und zu
- [ ] Schleichend bis auf 2 Blöcke heran: Er schläft weiter
- [ ] Ohne zu schleichen neben ihm stehen bleiben: Nach einigen Sekunden wacht er brüllend auf und greift an
- [ ] Weglaufen und eine Minute außer Sicht bleiben: Er legt sich wieder schlafen
- [ ] Erlegt: Bärenfell und manchmal Knochen

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 2. Grubenweberin

**Wo:** eine dunkle Höhle, weit weg von Häusern — **Weg dorthin:** `/fremde spawn fremde:grubenweberin`, dann in Ruhe 1 bis 2 Minuten aus 15 Blöcken Abstand zusehen (nicht näher kommen)

- [ ] Das soll passieren: Sie klettert an Wänden hoch
- [ ] Nach und nach hängen Spinnennetze in den Gängen um sie herum, höchstens 4
- [ ] Näher kommen: Sie greift an. Ein Biss macht für kurze Zeit langsam
- [ ] Erlegt: Faden und manchmal Grubenseide
- [ ] In der Werkbank: 3 Grubenseide und 1 Faden (wie bei der Leine angeordnet) ergeben 2 Leinen

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 3. Höhlenaal

**Wo:** ein Wasserbecken in einer Höhle — **Weg dorthin:** `/fremde spawn fremde:hoehlenaal` im Wasser

- [ ] Das soll passieren: Ein blasser Aal ohne Augen schwimmt langsam umher
- [ ] Ins Wasser gehen und schleichend stillhalten: Er beachtet einen nicht
- [ ] Im Wasser schwimmen: Er kommt heran und beißt
- [ ] Erlegt: manchmal eine Schlingerschuppe

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 4. Grundhüne

**Wo:** tief unten in einer Höhle, unter Höhe 0 (Tiefenschiefer) — **Weg dorthin:** dort `/fremde spawn fremde:grundhuene`, dann 5 Blöcke Abstand halten

- [ ] Das soll passieren: Ein steinerner Riese sitzt schlafend da und rührt sich nicht
- [ ] Im Umkreis von 12 Blöcken 11 Blöcke abbauen: Er schläft weiter
- [ ] Den 12. Block abbauen: Er wacht mit lautem Grollen auf und greift an. Aus der Ferne wirft er Felsbrocken, aus der Nähe stampft er
- [ ] Weit weglaufen und eine Minute warten: Er setzt sich wieder und schläft
- [ ] Erlegt: Riesenknochen und manchmal Roheisen

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 5. Riffschlinger

**Wo:** ein warmes Meer mit Korallen — **Weg dorthin:** dort tauchen und `/fremde spawn fremde:riffschlinger`

- [ ] Das soll passieren: Eine grüne Muräne mit gelben Tupfen bleibt an ihrem Platz und schwimmt nicht umher
- [ ] Näher als etwa 4 Blöcke heranschwimmen: Sie schnellt vor und beißt
- [ ] Mehr als 8 Blöcke wegschwimmen: Sie kehrt an ihren Platz zurück
- [ ] Erlegt: Schlingerschuppen und manchmal ein Tropenfisch

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 6. Grundrochen

**Wo:** offenes Meer — **Weg dorthin:** im Wasser `/fremde spawn fremde:grundrochen`, dann `/weather thunder`

- [ ] Das soll passieren: Ein sandfarbener Rochen mit weißen Flecken gleitet über den Grund und weicht einem aus
- [ ] Bei Gewitter, aus dem Wasser zusehen: Nach spätestens einigen Minuten spritzt das Wasser auf, der Grundrochen ist fort und ein Wolkenrochen steigt in den Himmel
- [ ] Danach `/weather clear`

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 7. Strandläufer

**Wo:** Strand, am Tag — **Weg dorthin:** dreimal `/fremde spawn fremde:strandlaeufer`

- [ ] Das soll passieren: Kleine graue Vögel mit langem Hals, hohen schwarzen Beinen und einem kleinen Federschopf trippeln über den Sand und picken
- [ ] Normal auf sie zugehen: Alle rennen zugleich weg
- [ ] Schleichend nähern: Sie bleiben
- [ ] Erlegt: Federn und manchmal rohes Hähnchen

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 8. Tanggräber

**Wo:** Sandstrand — **Weg dorthin:** `/fremde spawn fremde:tanggraeber`, dann 1 bis 2 Minuten zusehen

- [ ] Das soll passieren: Ab und zu bleibt er stehen und gräbt mit den Vorderpfoten, Sand spritzt auf
- [ ] Danach liegt ein Fund auf dem Boden, meist Seetang, Knochen oder Faden, selten Eisen- oder Goldklumpen, Prismarin oder eine Nautilusschale
- [ ] Der Sand an der Stelle ist unverändert, es fehlt kein Block
- [ ] Ihn schlagen: Er beißt zurück

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 9. Glockenweberin und Seen

**Wo:** ein See oder Teich in Wald oder Ebene (kein Fluss, kein Meer) — **Weg dorthin:** `/fremde spawn fremde:glockenweberin` im Wasser

- [ ] Das soll passieren: Eine braune Spinne mit silbrig schimmerndem Hinterleib schwimmt langsam umher, unter ihr hängt eine kleine durchsichtige Luftglocke
- [ ] Tauchen, bis die Luftblasen fast leer sind, dann neben ihr bleiben: Die Luft füllt sich wieder auf
- [ ] Sie schlagen: Sie beißt (Gift), und neben ihr gibt es keine Luft mehr
- [ ] Erlegt: Glockenseide. In der Werkbank: 2 Glockenseide und 1 Glasflasche ergeben einen Trank der Wasseratmung
- [ ] Länger an einem See in Wald oder Ebene bleiben (Ring 2 oder weiter außen): Ab und zu kommt eine Glockenweberin von selbst. An einem Fluss oder im Meer nie

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 10. Menschenfischlein

**Wo:** eine Tropfsteinhöhle — **Weg dorthin:** `/fremde spawn fremde:menschenfischlein`, alle Fackeln aus den Händen legen

- [ ] Das soll passieren: Ein bleicher Olm mit roten Kiemenbüscheln kriecht umher, im Wasser schwimmt er
- [ ] Ohne Licht in der Hand näher kommen: Es bleibt und dreht den Kopf zu einem
- [ ] Eine Fackel in die Hand nehmen: Es flieht
- [ ] Es bleibt lange unter Wasser, ohne zu ertrinken
- [ ] Erlegt: Olmhaut. In der Werkbank: Olmhaut und Glasflasche ergeben einen Trank der Nachtsicht

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 11. Natürliches Vorkommen

**Wo:** Ring 3 oder weiter außen — **Weg dorthin:** `/fremde unruhe set 60`, dann eine Weile in Höhlen und an der Küste unterwegs sein

- [ ] Höhlenbären und Grubenweberinnen tauchen nur in Höhlen auf, nie an der Oberfläche
- [ ] Höhlenaale nur in Wasser unter Tage, nie in Seen unter freiem Himmel
- [ ] Grundhünen nur ganz tief unten (unter Höhe 0)
- [ ] Danach `/fremde unruhe set 0`

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 12. Bestiarium und Aussehen

**Wo:** überall — **Weg dorthin:** `/fremde bestiarium freischalten @s alle`, dann das Bestiarium öffnen

- [ ] Alle zehn Wesen stehen mit Zeichnung und Text in ihrer Familie: Höhlenbär bei den Bären, Grubenweberin und Glockenweberin bei den Spinnentieren, Höhlenaal und Riffschlinger bei den Schlingern, Menschenfischlein bei den Lurchen, Grundhüne bei den Hünen, Grundrochen bei den Himmelsrochen, Strandläufer bei den Laufvögeln, Tanggräber bei den Aasgängern
- [ ] Modelle, Animationen und Geräusche wirken stimmig, keine lila-schwarzen Texturen
- [ ] Jedes neue Wesen sieht erkennbar aus wie seine Familie: Grundhüne wie der Riese (Bart, Schurz, bemooste Brocken), Grundrochen wie ein kleiner sandfarbener Wolkenrochen, Strandläufer wie ein kleiner grauer Staubläufer, Tanggräber mit Kopfstreifen wie der Grabwühler
- [ ] Grubenseide, Glockenseide und Olmhaut haben eigene Bilder
- [ ] Im Kreativmenü haben die zehn neuen Spawn-Eier ein richtiges Bild

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

## Ergebnis

☐ Alles OK  ☐ Mit Mängeln (siehe Bemerkungen)

Unterschrift: ____________________
