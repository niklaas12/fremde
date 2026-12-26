# Testplan – Wesen der Fremde: Welle 5c, Dunkelgestirn und Traumschläfer (Stand 16.12.2026)

**Tester:** ____________  **Datum:** ____________  **Umgebung:** ____________

**Vorbereitung:** Testwelt mit OP-Rechten, nicht der Live-Server, Schwierigkeit „Normal“. Die Mod-Datei `fremde-1.21.1-0.1.0.jar` liegt im Ordner `mods` (der Spieltag der Fremde startet mit dem ersten Start). Alle Tests im **Überlebensmodus** (`/gamemode survival`) mit sehr guter Rüstung, Schwert, Bogen mit vielen Pfeilen, Essen und Heiltränken. Ein Ort im Unbekannten: `/tp @s 13500 100 0` (Ring 4), danach ein offenes, flaches Gelände suchen, weit weg von Dörfern und eigenen Bauten. Mit Apotheosis werden beide auf höheren Welt-Stufen sehr viel stärker; für den ersten Test reicht Haven.

**Abkürzung:** Beide haben kein Spawn-Ei: `/fremde spawn fremde:dunkelgestirn` und `/fremde spawn fremde:traumschlaefer`. So gerufene Wesen zählen nicht fürs Bestiarium. Die Unruhe stellt man mit `/fremde unruhe set <Wert>`: ab 55 Aufgewühlt.

## Tests

### 1. Dunkelgestirn: Licht und Sog

**Wo:** offenes Gelände, tagsüber — **Weg dorthin:** `/fremde spawn fremde:dunkelgestirn`, etwa 10 Blöcke zurücktreten

- [ ] Das soll passieren: Es steigt auf 8 bis 14 Blöcke über dem Boden und treibt langsam umher
- [ ] In 24 Blöcken wird es dunkel (Effekt Dunkelheit), auch am hellen Tag
- [ ] Ein paar Steine fallen lassen und einen Pfeil daneben schießen: Sie werden langsam nach oben gezogen und kreisen um die Kugel
- [ ] Die Steine verschwinden nicht von selbst
- [ ] Es greift nicht an, solange man es nicht trifft

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 2. Dunkelgestirn: Kampf

**Wo:** wie Test 1 — **Weg dorthin:** mit dem Bogen auf das Gestirn schießen

- [ ] Das soll passieren: Oben erscheint eine violette Leiste „Dunkelgestirn“
- [ ] Es zieht über einen hinweg
- [ ] Etwa alle 4 Sekunden lädt es hörbar auf und schickt einen Leerenpuls: violetter Ring, Schaden trotz Rüstung, man wird zur Kugel gezogen. Wer weiter als 12 Blöcke weg ist, bleibt verschont
- [ ] 20 Sekunden nicht mehr treffen: Es beruhigt sich, die Leiste verschwindet
- [ ] Erlegt: Die kreisenden Steine und Pfeile fallen herunter. Beute: Enderperlen, manchmal ein Echosplitter

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 3. Traumschläfer: Schlaf und Traum

**Wo:** flaches Gelände — **Weg dorthin:** `/fremde spawn fremde:traumschlaefer`, etwa 15 Blöcke zurücktreten

- [ ] Das soll passieren: Ein riesiger Koloss liegt auf dem Rücken, atmet langsam, über seinem Kopf steigt violetter Dunst auf
- [ ] In 48 Blöcken bekommt man Entrückung I
- [ ] Mit `/fremde unruhe set 55` und etwas Warten: Aberrationen brechen im Traum mehrmals am selben Spieltag in derselben Gegend ein, sobald die vorige weg ist (sonst ruht die Region einen Spieltag)
- [ ] Er bewegt sich nicht und lässt sich nicht schieben

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 4. Traumschläfer: Kampf

**Wo:** wie Test 3 — **Weg dorthin:** ihn schlagen oder anschießen

- [ ] Das soll passieren: Er brüllt, richtet sich halb auf, oben erscheint eine violette Leiste „Traumschläfer“
- [ ] Etwa alle 6 Sekunden ein Traumschlag (eine Sekunde vorher ein Brüllen): Schaden trotz Rüstung in 14 Blöcken, man fliegt weg
- [ ] Etwa alle 10 Sekunden drei Stampfer kurz hintereinander: Wer in 7 Blöcken am Boden steht, nimmt Schaden. Wer im Moment des Stampfers springt, bleibt verschont. Der Arm schlägt genau dann auf, wenn der Schaden kommt
- [ ] Weiter als 32 Blöcke weggehen und eine Minute warten: Er legt sich wieder hin, die Leiste verschwindet, er ist wieder ganz heil
- [ ] Erneut kämpfen und erlegen: Beute ist ein Traumkern

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 5. Traum und Traumruhe

**Wo:** Ring 4, weit weg von jeder Siedlung — **Weg dorthin:** `/fremde unruhe set 60`, `/fremde spawn fremde:traumschlaefer`, dann einige Spieltage in 50 bis 90 Blöcken um ihn herumlaufen, ohne ihn zu wecken

- [ ] Aberrationen kommen dort spürbar öfter als anderswo (höchstens eine je Spieltag und Gegend)
- [ ] Ihn erlegen, dann in derselben Gegend weiter umherlaufen: 10 Spieltage lang keine Aberrationen in 96 Blöcken um die Stelle
- [ ] Danach `/fremde unruhe set 0`

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 6. Traumfänger

**Wo:** überall, mit Werkbank — **Weg dorthin:** Traumkern, Fäden und Federn aus dem Kreativmenü

- [ ] Rezept: Traumkern in der Mitte, ein Faden darüber und je einer links und rechts, zwei Federn unten in den Ecken. Ergibt den Traumfänger mit Hinweistext
- [ ] In die Nebenhand nehmen und Test 3 wiederholen: Die Entrückung hält nach dem Weggehen nur halb so lange
- [ ] Mit Curios: Er passt in den Talisman-Slot und wirkt dort genauso

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 7. Bestiarium und Aussehen

**Wo:** überall — **Weg dorthin:** `/fremde bestiarium freischalten @s alle`, dann das Bestiarium öffnen

- [ ] Bei den Himmelsfremden stehen jetzt auch Dunkelgestirn und Traumschläfer, beide „Außerhalb der Ringe“
- [ ] Modelle und Animationen wirken stimmig (Kugel mit kreisendem Staubring, Koloss mit Aufrichten, Schlag und Stampfer), keine lila-schwarzen Texturen. Traumkern und Traumfänger haben eigene Bilder

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

## Ergebnis

☐ Alles OK  ☐ Mit Mängeln (siehe Bemerkungen)

Unterschrift: ____________________
