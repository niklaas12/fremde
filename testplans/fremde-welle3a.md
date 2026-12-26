# Testplan – Wesen der Fremde: Welle 3a, Landwesen der Tiefen Fremde (Stand 15.12.2026)

**Tester:** ____________  **Datum:** ____________  **Umgebung:** ____________

**Vorbereitung:** Testwelt mit OP-Rechten, nicht der Live-Server. Die Mod-Datei `fremde-1.21.1-0.1.0.jar` liegt im Ordner `mods` (der Spieltag der Fremde startet mit dem ersten Start). Alle Tests im **Überlebensmodus** (`/gamemode survival`), außer wo etwas anderes steht. Ein Ort in der Tiefen Fremde: `/tp @s 10000 100 0` (Ring 3), danach ein passendes Biom suchen.

**Abkürzung:** Statt auf den Zufall zu warten, ruft man die Wesen mit `/fremde spawn fremde:<name>` direkt an die eigene Position: `horntraeger`, `aschbaer`, `bernsteinkaefer`, `glutschakal`, `glutmade`. Die Jahreszeit setzt man mit `/fremde saison set winter` (zurück mit `/fremde saison set auto`).

## Tests

### 1. Hornträger: Ansturm und Lasttier

**Wo:** Ebene oder Savanne — **Weg dorthin:** `/fremde spawn fremde:horntraeger`, Schild in die Nebenhand, Heuballen und Truhe ins Inventar

- [ ] Ohne Reizen bleibt die Herde friedlich, auch wenn man direkt daneben steht
- [ ] Einen Hornträger schlagen. Das soll passieren: Er scharrt kurz mit dem Vorderhuf und stürmt dann los, die anderen der Herde kommen mit
- [ ] Den Ansturm mit erhobenem Schild abfangen. Das soll passieren: Der Schild senkt sich und ist etwa 5 Sekunden gesperrt (graue Abklingzeit)
- [ ] Einen anderen, ungereizten Hornträger mehrmals mit Heuballen füttern. Nach einigen Versuchen erscheinen Herzen, er ist zahm
- [ ] Zahmen Hornträger mit einer Truhe anklicken, dann schleichend anklicken: Ein Inventar mit 15 Plätzen öffnet sich
- [ ] Sattel anlegen und reiten: Er lässt sich lenken

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 2. Aschbär: Frühlingshunger

**Wo:** Wald oder Taiga, weit weg von Häusern — **Weg dorthin:** `/fremde saison set fruehling`, dann `/fremde spawn fremde:aschbaer`

- [ ] Das soll passieren: Der Bär greift an, sobald man ihm nahe kommt
- [ ] `/fremde saison set sommer`, neuen Bär rufen: Er lässt einen in Ruhe, bis man ihn schlägt
- [ ] Im Frühling in einem Dorf oder an der eigenen Basis einen Bär rufen. Das soll passieren: Dort greift er nicht von sich aus an
- [ ] Beim Tod fällt Bärenfell

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 3. Aschbär: Winterschlaf und Honigvorrat

**Wo:** in einer Höhle (fester Block über dem Kopf) — **Weg dorthin:** `/fremde saison set winter`, dann in der Höhle `/fremde spawn fremde:aschbaer`

- [ ] Das soll passieren: Der Bär liegt schlafend am Boden, schnarcht ab und zu. Daneben liegt ein Haufen Honigwaben (Honigvorrat)
- [ ] Schleichend den Honigvorrat anklicken. Er zerfällt und lässt Honigwaben und Fremdhonig fallen. Meist schläft der Bär weiter
- [ ] Neuen Bär rufen, den Vorrat diesmal ohne Schleichen plündern. Meist wacht der Bär auf, brüllt und greift an. Er ist schneller und schlägt härter
- [ ] Einen schlafenden Bär schlagen: Er wacht immer auf und ist wütend
- [ ] Mit einem schlafenden Bär in der Nähe `/fremde saison set fruehling`. Nach einigen Sekunden steht er auf, ohne zu brüllen
- [ ] Das darf nicht passieren: Ein schlafender Bär läuft herum oder greift an, ohne geweckt zu sein

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 4. Bernsteinkäfer: zähmen und füttern

**Wo:** Wüste oder Badlands — **Weg dorthin:** `/fremde spawn fremde:bernsteinkaefer`, einen Stapel Bruchstein in die Hand

- [ ] Einen Käfer schlagen. Das soll passieren: Er zieht Beine und Kopf ein, bleibt kurz stehen und flieht dann
- [ ] Einen anderen Käfer mehrmals mit Bruchstein anklicken, bis Herzen erscheinen. Er ist zahm und folgt
- [ ] Den zahmen Käfer mit Bruchstein anklicken: Er frisst einen Stein. Ein zweiter Klick direkt danach verbraucht keinen Stein und setzt auch keinen Block
- [ ] Mehrere Minuten lang alle 30 Sekunden füttern. Ab und zu fällt ein Eisen- oder Goldnugget, und falls ein Mod im Pack Kupfernuggets hat, auch ein Kupfernugget
- [ ] Mit leerer Hand anklicken: Er setzt sich bzw. steht auf

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 5. Glutschakal: Rudel aus der Wüste

**Wo:** Wüste — **Weg dorthin:** `/fremde spawn fremde:glutschakal` (ruft ein ganzes Rudel)

- [ ] Das soll passieren: Das Rudel greift an. Jeder Schakal beißt und springt danach kurz zurück, die anderen greifen abwechselnd an
- [ ] Nach einem Biss brennt man kurz
- [ ] Lava oder Feuer schadet den Schakalen nicht
- [ ] Beim Tod fallen Glutfell und manchmal Knochen

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 6. Glutmade: Hinterhalt im Sand

**Wo:** Wüste, auf Sand — **Weg dorthin:** im Kreativmodus `/fremde spawn fremde:glutmade` (ruft eine Gruppe), dann etwa 10 Blöcke weggehen und 10 Sekunden warten

- [ ] Das soll passieren: Die Maden graben sich ein, nur noch der Rücken schaut aus dem Sand
- [ ] `/gamemode survival` und langsam herangehen. Bei etwa 6 Blöcken bricht eine Made hervor, und mit ihr die ganze Gruppe
- [ ] Bisse setzen kurz in Brand
- [ ] Wasser auf die Maden schütten: Sie nehmen Schaden
- [ ] Beim Tod fällt Glutschleim. Im Ofen brennt ein Glutschleim so lange wie zwei Kohle (16 Gegenstände)

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 7. Bestiarium und Aussehen

**Wo:** überall — **Weg dorthin:** Bestiarium in die Hand, in die Nähe jedes Wesens gehen

- [ ] Jedes der fünf Wesen erscheint nach kurzer Sichtung im Bestiarium, mit Zeichnung und Text
- [ ] Neue Familien im Inhaltsverzeichnis: Bären (Aschbär) und Wühlwürmer (Glutmade). Der Hornträger steht beim Hufwild, der Glutschakal bei den Wolfsartigen, der Bernsteinkäfer bei den Kerfen
- [ ] Modelle, Animationen (Laufen, Angriff, Schlaf, Eingraben) und Geräusche wirken stimmig, keine lila-schwarzen Texturen
- [ ] Die Effekte Unterkühlung (Frostwolf), Benebelt (Bovistpulver), Mondsegen und Unbemerkt zeigen jetzt ein eigenes Symbol statt eines lila-schwarzen Quadrats

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

## Ergebnis

☐ Alles OK  ☐ Mit Mängeln (siehe Bemerkungen)

Unterschrift: ____________________
