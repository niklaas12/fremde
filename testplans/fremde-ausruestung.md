# Testplan – Wesen der Fremde: Ausrüstung und Rezepte (Stand 16.12.2026)

**Tester:** ____________  **Datum:** ____________  **Umgebung:** ____________

**Vorbereitung:** Testwelt mit OP-Rechten, nicht der Live-Server, Schwierigkeit „Normal“. Die Mod-Datei `fremde-1.21.1-0.1.0.jar` liegt im Ordner `mods` (der Spieltag der Fremde startet mit dem ersten Start). Gegenstände im Kreativmodus über die Suche im Inventar nehmen, dann zum Testen in den **Überlebensmodus** wechseln (`/gamemode survival`).

## Tests

### 1. Aussehen

**Wo:** Kreativmenü — **Weg dorthin:** `/gamemode creative`, Inventar öffnen, Suche: „fell“, „Dornen“, „Platten“, „Steinschuppen“, „Schlinger“, „Wandler“, „Frostseide“

- [ ] Alle Rüstungsteile haben ein eigenes Bild, keine lila-schwarzen Kacheln
- [ ] Je einen vollen Satz anziehen und mit F5 von außen ansehen: Die Rüstung sitzt richtig und wirkt flächig, nicht krisselig
- [ ] Mit der Maus über ein Teil fahren: Ein Hinweistext nennt die Wirkung

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 2. Rezepte an der Werkbank

**Wo:** Werkbank — **Weg dorthin:** Moosfell, Panzerplatten, Geweih, Stöcke, eine Lederkappe und einen Eisenbrustpanzer ins Inventar

- [ ] Moosfell, Lederkappe, Moosfell nebeneinander: Es entsteht eine Moosfellkappe
- [ ] Eisenbrustpanzer in die Mitte, je eine Panzerplatte links, rechts und darüber: Es entsteht ein Plattenpanzer
- [ ] Geweih und Stöcke wie bei einer Eisenspitzhacke legen: Es entsteht eine Geweihspitzhacke
- [ ] Ein Harz über einen Stock legen: Es entstehen 8 Fackeln

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 3. Rezepte am Schmiedetisch

**Wo:** Schmiedetisch — **Weg dorthin:** Elytren mit einer Verzauberung, Sternstaub und Sternenhaut ins Inventar

- [ ] Sternstaub in das erste Feld, Elytren in das zweite, Sternenhaut in das dritte: Es entstehen Sternenschwingen
- [ ] Die Verzauberung der Elytren ist noch da
- [ ] Sternenschwingen anziehen und gleiten: Man sieht eigene Flügel, sie fliegen wie Elytren

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 4. Schutz vor Kälte

**Wo:** Schnee-Biom — **Weg dorthin:** im Überlebensmodus `/effect give @s fremde:unterkuehlung 60`, jeweils ohne und mit Rüstung

- [ ] Ohne Rüstung: Die Unterkühlung dauert 60 Sekunden
- [ ] Mit vollem Bärenfell-Satz: Sie dauert nur etwa 12 Sekunden
- [ ] Mit vollem Firnpelz-Satz: Man bekommt sie gar nicht
- [ ] Mit einem Teil aus Moosfell in Pulverschnee stehen: Man erfriert nicht

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 5. Rüstungen mit Wirkung

**Wo:** überall — **Weg dorthin:** jeweils den genannten Satz vollständig anziehen

- [ ] Dornen: Von einem Zombie schlagen lassen. Der Zombie nimmt Schaden
- [ ] Glutfell: Durch Feuer laufen. Man verliert deutlich weniger Leben als mit einer Eisenrüstung
- [ ] Schlinger: Im Wasser schwimmt man spürbar schneller
- [ ] Wandler: Ein Zombie bemerkt einen erst aus deutlich kürzerer Entfernung
- [ ] Frostseide: Man läuft etwas schneller

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 6. Stiefel

**Wo:** unebenes Gelände — **Weg dorthin:** die Stiefel nacheinander anziehen

- [ ] Distelstiefel: Man springt fast zwei Blöcke hoch
- [ ] Steigeisen: Man läuft ohne zu springen eine Stufe von einem Block hinauf
- [ ] Leise Sohlen: Neben einem Sculk-Sensor laufen, ohne zu schleichen. Der Sensor reagiert nicht

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 7. Unter Wasser

**Wo:** tiefes Wasser — **Weg dorthin:** im Überlebensmodus, eine Spitzhacke in der Hand

- [ ] Gezeitenhelm: Die Luftblasen halten viel länger. Stein lässt sich unter Wasser so schnell abbauen wie an Land
- [ ] Quallenhelm: Die Luft geht nicht aus, und im dunklen Wasser sieht man gut
- [ ] Mit dem Quallenhelm an Land gehen: Die Nachtsicht endet nach höchstens 15 Sekunden

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 8. Riesenhammer und Riesenkeule

**Wo:** eine Steinwand — **Weg dorthin:** im Überlebensmodus, Riesenhammer in der Hand

- [ ] Einen Block in der Wand abbauen: 3 × 3 Blöcke verschwinden und fallen als Gegenstände herunter
- [ ] Dasselbe geduckt: Nur ein Block wird abgebaut
- [ ] In die Wand ein Brett und eine Truhe setzen und daneben abbauen: Brett und Truhe bleiben stehen
- [ ] Mit der Riesenkeule ein Monster schlagen: Es fliegt weit zurück

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 9. Frostwaffen und Pfeile

**Wo:** überall — **Weg dorthin:** im Überlebensmodus, einige Zombies rufen (`/summon minecraft:zombie`)

- [ ] Einen Zombie mit der Frostklinge schlagen: Er wird für etwa 4 Sekunden langsamer
- [ ] Einen Zombie mit dem Frostbogen treffen: ebenso. Beim Spannen bewegt sich die Sehne
- [ ] Gerade nach vorn schießen, erst mit normalem Pfeil, dann mit Krähenfederpfeil, dann mit Windfederpfeil: Jeder fliegt weiter als der vorige
- [ ] Die Pfeile lassen sich wieder aufheben

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 10. Schattenstein und Sturmfächer

**Wo:** freies Feld mit einer Wand — **Weg dorthin:** im Überlebensmodus, den Gegenstand in die Hand nehmen und rechtsklicken

- [ ] Schattenstein auf freiem Feld: Man steht etwa 8 Blöcke weiter vorn
- [ ] Schattenstein mit Blick auf eine Wand in 4 Blöcken Entfernung: Man landet vor der Wand, nicht darin oder dahinter
- [ ] Gleich noch einmal klicken: Es passiert nichts, erst nach 5 Sekunden wieder
- [ ] Sturmfächer neben Zombies und einer Kuh: Die Zombies fliegen zurück, ohne Schaden. Die Kuh bleibt stehen

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 11. Amulette

**Wo:** überall — **Weg dorthin:** im Überlebensmodus, das Amulett in die Nebenhand, danach in den Talisman-Slot

- [ ] Mondgeweih-Amulett, `/time set night`, unter freiem Himmel: Man sieht im Dunkeln
- [ ] In eine Höhle gehen: Die Nachtsicht endet nach höchstens 15 Sekunden
- [ ] Sternenamulett: Von einem 20 Blöcke hohen Turm springen. Man nimmt keinen Schaden
- [ ] Beide wirken auch im Talisman-Slot

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 12. Stachelfalle

**Wo:** Wiese — **Weg dorthin:** einige Stachelfallen auf den Boden setzen, nachts oder mit `/summon minecraft:husk`

- [ ] Ein Monster läuft hindurch: Es wird langsamer und nimmt Schaden
- [ ] Selbst hindurchlaufen: Man nimmt keinen Schaden und wird nicht langsamer
- [ ] Ein gezähmter Wolf läuft hindurch: Er nimmt keinen Schaden

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 13. Tränke

**Wo:** Braustand — **Weg dorthin:** Seltsame Tränke einlegen, oben Frostessenz oder Flimmerstaub

- [ ] Mit Frostessenz entsteht ein Trank des Kälteschutzes, mit Flimmerstaub ein Trank des Hitzeschutzes, beide 3 Minuten
- [ ] Redstone dazu: Der Trank hält 8 Minuten
- [ ] Kälteschutz trinken und in Pulverschnee stehen: Man erfriert nicht
- [ ] Hitzeschutz trinken und auf einem Magmablock stehen: Man nimmt keinen Schaden

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 14. Hitzschlag (nur wenn es im Spiel Jahreszeiten gibt)

**Wo:** Wüste im Sommer, mittags — **Weg dorthin:** im Überlebensmodus warten, bis ohne Schutz ein Hitzschlag auftritt

- [ ] Mit der Glutfellkapuze auf dem Kopf: Es tritt kein Hitzschlag auf
- [ ] Ohne Kapuze, aber mit Trank des Hitzeschutzes: ebenso

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 15. Besatz am Schmiedetisch

**Wo:** Schmiedetisch — **Weg dorthin:** eine beliebige Schmiedevorlage für Rüstungsbesatz, einen Eisenbrustpanzer und nacheinander Silbermoos, Nordlichtfell, Bernsteinsplitter, Kristallsplitter, Mondsplitter, Tiefenperle und Prachtfeder bereitlegen

- [ ] Jedes der sieben Materialien wird angenommen und ergibt ein Muster in eigener Farbe
- [ ] Angezogen ist das Muster zu sehen, ohne lila-schwarze Flächen
- [ ] Ein Teil aus Frostseide lässt sich ebenso verzieren

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 16. Schmuck (nur wenn es im Spiel eine Werkbank für Schmuck gibt)

**Wo:** Werkbank für Schmuck — **Weg dorthin:** Bernsteinsplitter, Kristallsplitter, Mondsplitter und Tiefenperle ins Inventar

- [ ] Alle vier lassen sich als Edelstein einsetzen
- [ ] Der fertige Schmuck hat eine eigene Farbe und einen lesbaren deutschen Namen
- [ ] Der Schmuck lässt sich anlegen, und sein Text nennt eine Wirkung

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

## Ergebnis

☐ Alles OK  ☐ Mit Mängeln (siehe Bemerkungen)

Unterschrift: ____________________
