# Testplan – Wesen der Fremde: Verhalten überarbeitet (Stand 22.12.2026)

**Tester:** ____________  **Datum:** ____________  **Umgebung:** ____________

**Vorbereitung:** Testwelt mit OP-Rechten, nicht der Live-Server, Schwierigkeit „Normal“. Die Mod-Datei `fremde-1.21.1-0.1.0.jar` liegt im Ordner `mods` (der Spieltag der Fremde startet mit dem ersten Start). Alle Tests im **Überlebensmodus** (`/gamemode survival`) mit guter Rüstung, Schwert, Bogen und Essen. Ein Ort im Unbekannten: `/tp @s 13500 100 0` (Ring 4), weit weg von Dörfern.

**Worum es geht:** Es gibt keine neuen Wesen. Geprüft wird, ob die vorhandenen sich so verhalten, wie es gedacht ist. `/fremde spawn fremde:<name>` ruft ein Wesen direkt an die eigene Position.

## Tests

### 1. Uferschlinger und Gezeitenschlinge jagen

**Wo:** ein breiter Fluss, danach tiefes Meer — **Weg dorthin:** ins Wasser gehen, `/fremde spawn fremde:uferschlinger`. Im tiefen Meer das Gleiche mit `fremde:gezeitenschlinge`

- [ ] Das soll passieren: Der Uferschlinger schwimmt einem nach und beißt. Er treibt nicht auf der Stelle und nicht an die Oberfläche
- [ ] An Land gehen: Er lässt sofort ab und kommt nicht wieder, solange man an Land bleibt
- [ ] Mit einem Boot losfahren: Er rammt das Boot, es zerbricht und fällt als Gegenstand ins Wasser
- [ ] Die Gezeitenschlinge kommt aus der Tiefe, packt zu und zieht einen nach unten. Nach einem Treffer lässt sie los
- [ ] Zwischen zwei Bissen liegen etwa 2 Sekunden. Vom Fluss aus schafft man es damit noch ans Ufer
- [ ] Einschätzung bitte notieren: Sind die beiden zu stark, zu schwach oder passend?

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 2. Dunkelgestirn

**Wo:** freies Feld, abseits von Siedlungen — **Weg dorthin:** `/fremde spawn fremde:dunkelgestirn`

- [ ] Das soll passieren: Es steigt innerhalb einiger Sekunden vom Boden auf und schwebt etwa 8 bis 14 Blöcke hoch
- [ ] Es treibt langsam weiter und bleibt nicht starr an einer Stelle
- [ ] Einen Gegenstand darunter fallen lassen: Er wird angezogen und kreist um das Gestirn
- [ ] Rund 5 Minuten warten: Der Gegenstand fällt herunter und wird nicht wieder eingefangen
- [ ] Mit dem Bogen treffen: Es zieht über einen und schlägt alle 4 Sekunden mit einem Puls zu

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 3. Flüsterer

**Wo:** freies Feld bei Nacht — **Weg dorthin:** `/time set midnight`, dann `/fremde spawn fremde:fluesterer`. Einige Schritte weggehen und still stehen

- [ ] Das soll passieren: Er schleicht um einen herum und flüstert von hinten. Einem wird übel
- [ ] Sich umdrehen und ihn genau ansehen: Er weicht zurück und flüstert nicht

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 4. Zahme Aschkrähe und zahmer Frostwolf

**Wo:** freies Feld — **Weg dorthin:** `/fremde spawn fremde:aschkraehen` und mit Samen zähmen. `/fremde spawn fremde:frostwolf`: Nur Welpen lassen sich mit Fleisch zähmen

- [ ] Das soll passieren: Beide folgen einem. Die Krähe fliegt hinterher und bleibt nicht zurück
- [ ] Einen Gegenstand hinter Glas legen: Die Krähe versucht es etwa 10 Sekunden und lässt dann davon ab
- [ ] Ein wildes Tier schlagen: Der Wolf hilft. Ein gezähmtes Tier schlagen: Er greift es nicht an
- [ ] Den Wolf mitten im Kampf mit leerer Hand anklicken: Er setzt sich und bleibt sitzen
- [ ] Einen wilden Welpen schlagen: Das Rudel greift an, der Welpe selbst nicht

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 5. Klabautermann im Boot

**Wo:** Meer, abseits von Siedlungen, Ring 1 oder weiter — **Weg dorthin:** in ein Boot steigen und losfahren, dann `/fremde feenvolk klabautermann`

- [ ] Das soll passieren: Das Boot fährt spürbar schneller, zu sehen ist niemand
- [ ] `/fremde spawn fremde:uferschlinger`: Der Klabautermann klopft und ist kurz vorn am Bug zu sehen
- [ ] Aussteigen: Er ist fort

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 6. Moosmorchel

**Wo:** Wald — **Weg dorthin:** `/fremde spawn fremde:moosmorchel`, dicht herangehen, danach weggehen

- [ ] Das soll passieren: Sie versteckt sich, wenn man nahe kommt
- [ ] Nach dem Weggehen kommt sie von selbst wieder hervor

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 7. Moorbär fischt

**Wo:** Sumpf mit flachem Wasser — **Weg dorthin:** `/fremde spawn fremde:moorbaer` nahe am Ufer, etwa 2 Minuten zusehen

- [ ] Das soll passieren: Er geht ins flache Wasser und schlägt nach einem Fisch
- [ ] Er greift einen nicht an, solange man ihn in Ruhe lässt

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 8. Sturmfalke

**Wo:** Berge — **Weg dorthin:** `/fremde spawn fremde:sturmfalke`, ihn einmal mit dem Bogen treffen

- [ ] Das soll passieren: Er greift im Sturzflug an
- [ ] Unter ein Dach oder in eine Höhle gehen: Nach etwa 2 Sekunden lässt er ab und fliegt nicht gegen das Dach

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 9. Lichtnische

**Wo:** überall in der Oberwelt — **Weg dorthin:** Lichtnische aus dem Kreativmenü setzen, Brot hineinlegen und mehr als 8 Blöcke weggehen

- [ ] Das soll passieren: Nach dem Tageswechsel (`/time add 1d`) liegt eine Gegengabe darin
- [ ] Gegengabe nehmen und noch am selben Tag wieder Brot hineinlegen: Die Nische nimmt es nicht an

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 10. Ruhe an bewohnten Orten

**Wo:** ein Dorf oder die eigene Siedlung — **Weg dorthin:** `/fremde zivilisation` zeigt, wie bewohnt der Ort ist (nötig sind mindestens 30 %)

- [ ] Einen Fürsten rufen (`/fremde spawn fremde:leitwolf`): Er greift nicht an. Auch nicht, wenn man vom Dorf aus auf ihn schießt
- [ ] Ein Dunkelgestirn außerhalb rufen, treffen und ins Dorf laufen: Es folgt nicht ins Dorf
- [ ] Ein Stückwerk außerhalb rufen (`/fremde spawn fremde:stueckwerk`) und ins Dorf laufen: Spätestens nach einer Sekunde lässt es ab. Auch ein Schuss aus dem Dorf reizt es nicht
- [ ] Nachts einige Minuten im gut beleuchteten Dorf bleiben: Dort erscheinen keine feindlichen Wesen der Fremde

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 11. Schwierigkeit „Friedlich“

**Wo:** überall außerhalb des Heimatlands — **Weg dorthin:** `/difficulty peaceful`, danach wieder `/difficulty normal`

- [ ] Das soll passieren: Friedliche Wesen der Fremde erscheinen weiterhin, feindliche nicht
- [ ] Fliegen (Ring 1 oder weiter): Es taucht kein Himmelsjäger auf

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 12. Dornlinge umzingeln

**Wo:** freies, ebenes Feld, abseits von Siedlungen — **Weg dorthin:** `/fremde spawn fremde:dornling` (es kommt eine Gruppe), etwa 10 Blöcke weglaufen und stehen bleiben

- [ ] Das soll passieren: Einer greift gleich an, die anderen laufen im Bogen und kommen von verschiedenen Seiten
- [ ] Einen treffen, der gerade außen herum läuft: Er greift sofort geradeaus an

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 13. Kryptid verschwindet nicht vor den Augen

**Wo:** Wald, abseits von Siedlungen — **Weg dorthin:** ein Fernrohr in die Hand nehmen, `/fremde spawn fremde:holzweibel`, einige Schritte weggehen und es ansehen

- [ ] Das soll passieren: Es flieht
- [ ] Auf 30 bis 60 Blöcke Abstand gehen und es durchs Fernrohr beobachten: Es bleibt, solange man hinsieht
- [ ] Wegdrehen und etwa 15 Sekunden warten: Es ist fort

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 14. Spielregel `mobGriefing`

**Wo:** ein reifes Weizenfeld ohne Vogelscheuche in der Nähe, bei Tag — **Weg dorthin:** `/gamerule mobGriefing false`, dann am Feld `/fremde spawn fremde:aschkraehen` und einige Minuten zusehen

- [ ] Das soll passieren: Die Krähen lassen das Feld in Ruhe
- [ ] `/gamerule mobGriefing true`: Nach einiger Zeit picken sie am Feld, und die Pflanzen werden kleiner

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

## Ergebnis

☐ Alles OK  ☐ Mit Mängeln (siehe Bemerkungen)

Unterschrift: ____________________
