# Testplan – Wesen der Fremde: Rückmeldung aus dem ersten Spieltest (Stand 23.12.2026)

**Tester:** ____________  **Datum:** ____________  **Umgebung:** ____________

**Vorbereitung:** Testwelt mit OP-Rechten, nicht der Live-Server, Schwierigkeit „Normal“. Die neue Mod-Datei `fremde-1.21.1-0.1.1.jar` liegt im Ordner `mods`, die alte ist entfernt. Wo nichts anderes steht: Überlebensmodus. Ein Ort im Unbekannten: `/tp @s 13500 100 0` (Ring 4).

## Tests

### 1. Vögel und Eulen

**Wo:** Ebene oder Wald mit Bäumen und Zäunen, bei Tag, Eulen auch nachts — **Weg dorthin:** `/fremde spawn fremde:aschkraehen`, danach `fremde:glanzelster`, `fremde:nebeleule`, `fremde:eiskauz`

- [ ] Das soll passieren: Sie fliegen ruhig von Platz zu Platz und landen weich, statt abzustürzen
- [ ] Sie sitzen meist erhöht: auf Bäumen, Zäunen, Mauern oder Dächern
- [ ] Auf eine Nebeleule oder einen Eiskauz zulaufen: Sie fliegt davon und landet ein Stück weiter

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 2. Schmetterlinge und Hummeln

**Wo:** Wiese — **Weg dorthin:** `/fremde spawn fremde:glutfalter`, `fremde:frostmotte`, `fremde:wabenhummel`

- [ ] Das soll passieren: Sie flattern dicht über dem Boden und fallen nicht herunter

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 3. Gnom und Irrlicht

**Wo:** freies Feld, nachts — **Weg dorthin:** `/fremde spawn fremde:gnom`, dann ansehen. Danach `/fremde spawn fremde:irrlicht`

- [ ] Das soll passieren: Der Gnom steht als Stein völlig still, auch wenn man um ihn herumgeht
- [ ] Das Irrlicht ist eine starre Flamme. Es gleitet und flackert nur leicht

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 4. Moosbock

**Wo:** Wiese — **Weg dorthin:** `/fremde spawn fremde:moosbock`, auf ihn zulaufen

- [ ] Das soll passieren: Er galoppiert weg und schaut dabei nach vorn
- [ ] Beim ruhigen Gehen rutschen die Beine nicht mehr sichtbar

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 5. Glutwurm und Wilde Jagd

**Wo:** Wüste, danach Wald bei Nacht — **Weg dorthin:** `/fremde spawn fremde:glutwurm`, danach `/fremde spawn fremde:wilder_jaeger`

- [ ] Das soll passieren: Der Glutwurm kriecht in Schlangenlinien, taucht mit dem Kopf voran ab und schießt gerade wieder hoch
- [ ] Stehen Jäger und Hunde still, laufen ihre Beine nicht weiter

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 6. Neue und geänderte Modelle

**Wo:** egal, bei Tag — **Weg dorthin:** `/fremde spawn` mit `rindenhueter`, `kristallhaeuter`, `weidenmutter`, `fee`, `nebelkroete`, `unkenkoenig`, `klabautermann`, `elfentanz` (jeweils `fremde:` davor)

- [ ] Das soll passieren: Rindenhüter, Weidenmutter und Kristallhäuter passen zu den übrigen Wesen
- [ ] Die Fee hat keinen Bart mehr
- [ ] Nebelkröte und Unkenkönig haben runde, vorstehende Augen
- [ ] Der Klabautermann hält den Hammer am Stiel in der Faust
- [ ] Beim Elfentanz halten sich acht Elfen an den Händen, und die Hände bleiben beim Tanzen zusammen

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 7. Glockenweberin

**Wo:** Seeufer — **Weg dorthin:** `/fremde spawn fremde:glockenweberin` an Land

- [ ] Das soll passieren: Sie stirbt nicht und läuft zum Wasser zurück
- [ ] Im Wasser mindestens eine Minute zusehen: Sie nimmt keinen Schaden (behoben in 0.4.1)

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 8. Jagd

**Wo:** Wildnis, abseits von Siedlungen — **Weg dorthin:** `/fremde spawn fremde:frostwolf` und `/fremde spawn fremde:moosbock`, einige Blöcke auseinander, dann im Kreativmodus zusehen (kann bis zu 5 Minuten dauern)

- [ ] Das soll passieren: Der Bock weicht dem Wolf aus
- [ ] Irgendwann jagt der Wolf ihn und frisst ihn. Es bleibt nichts liegen
- [ ] Einen Bock mit einem Namensschild benennen: Ihn jagt niemand

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 9. Streit und Freundschaft

**Wo:** Wildnis, abseits von Siedlungen — **Weg dorthin:** `/fremde spawn fremde:rindenhueter` und `/fremde spawn fremde:stueckwerk`. Danach zweimal `fremde:schneehermelin`

- [ ] Das soll passieren: Rindenhüter und Stückwerk kämpfen. Wer schwer verletzt ist, zieht sich zurück
- [ ] Die Hermeline laufen zueinander und spielen Fangen
- [ ] Einschätzung bitte notieren: Ist zu viel, zu wenig oder genau richtig viel los?

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 10. Verhalten der neueren Wesen

**Wo:** Strand, Dunkelwald, Ebene — **Weg dorthin:** `fremde:strandlaeufer` (mehrere), `fremde:tanggraeber`, `fremde:buschgrossmutter`, `fremde:bilwis`

- [ ] Das soll passieren: Strandläufer rennen als Schwarm an der Wasserlinie entlang
- [ ] Der Tanggräber geht zum Graben ans Wasser
- [ ] Buschgroßmutter: Beim fünften gefällten Stamm warnt sie. Wer dann einen Setzling pflanzt, kann weiter fällen, ohne gleich verwirrt zu werden
- [ ] Der Bilwis mäht dort, wo hohes Gras steht

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 11. Drachenherz

**Wo:** Überlebensmodus, Drachenherz in der Nebenhand — **Weg dorthin:** tödlichen Schaden nehmen, zum Beispiel tief fallen

- [ ] Das soll passieren: Man überlebt mit 2 Herzen, ist 20 Sekunden schwach und kurz langsam
- [ ] Ein zweites Mal hilft es erst nach 5 Spieltagen

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 12. Fahler Gast und Einladung

**Wo:** Ring 4, nachts — **Weg dorthin:** `/fremde spawn fremde:fahler_gast`, warten, bis er sich verbeugt, dann schleichen und ihn ansehen

- [ ] Das soll passieren: Er nickt, verschwindet und gibt die Einladung
- [ ] Der Karte folgen: Am Ziel steht ein Knochenhort, darin liegt das Stück

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

## Ergebnis

☐ Alles OK  ☐ Mit Mängeln (siehe Bemerkungen)

Unterschrift: ____________________
