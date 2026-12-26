# Testplan – Wesen der Fremde: Welle 7c, Drachenhort, Feuerdrache und Jungdrache (Stand 23.12.2026)

**Tester:** ____________  **Datum:** ____________  **Umgebung:** ____________

**Vorbereitung:** Testwelt mit OP-Rechten, nicht der Live-Server, Schwierigkeit „Normal“. Die Mod-Datei `fremde-1.21.1-0.1.0.jar` liegt im Ordner `mods`. Alle Tests im **Überlebensmodus** (`/gamemode survival`), weit weg von Dörfern und eigenen Bauten: `/tp @s 5000 100 0`. Gute Rüstung und ein Bett in der Nähe helfen.

**Abkürzung:** `/fremde hort` legt einen fertigen Drachenhort an. Der Platz 10 Blöcke vor einem muss eben und frei sein.

## Tests

### 1. Hort finden und ansehen

**Wo:** ebene Fläche oder große Höhle — **Weg dorthin:** `/fremde hort`. Der Hort erscheint 10 Blöcke vor einem, der Drache schläft daneben

- [ ] Das soll passieren: Ein Goldhaufen, daneben ein schlafender roter Drache und zwei bis drei schlafende Wächter. Der Drache schnarcht und raucht leicht
- [ ] Der Goldhaufen lässt sich nicht abbauen
- [ ] Schleichend bis zum Gold gehen (mehr als 2 Blöcke Abstand zu den Wächtern) und es öffnen: Alle schlafen weiter
- [ ] Aufrecht auf einen Wächter zugehen: Er wacht auf. Sobald er trifft, wacht auch der Drache auf

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 2. Hortfrevel

**Wo:** neuer Hort (`/fremde hort`) — **Weg dorthin:** anschleichen, öffnen, etwas herausnehmen

- [ ] Das soll passieren: Unten steht „Etwas unter dem Berg hat mitgezählt.“, der Drache brüllt, wacht auf und greift an
- [ ] Mehr als 40 Blöcke weit ins Freie laufen: Der Drache erscheint in der Luft über einem
- [ ] In eine Siedlung mit Betten und Bauten laufen: Er kreist darüber, greift aber nicht an und zerstört nichts
- [ ] Nach spätestens 5 Minuten zieht er ab und schläft wieder am Hort

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 3. Kampf

**Wo:** neuer Hort im Freien, zu zweit oder mit guter Rüstung — **Weg dorthin:** den Drachen schlagen

- [ ] Das soll passieren: Oben erscheint seine Lebensleiste. Er beißt und fegt mit dem Schwanz
- [ ] Unter zwei Dritteln Leben speit er Feuer. Bauten aus Holz fangen dabei kein Feuer
- [ ] Unter einem Drittel fliegt er auf und stößt herab
- [ ] Er bleibt nicht in Wänden hängen und verschwindet nicht
- [ ] Nach dem Sieg: Drachenherz, Schuppen und Blut liegen da, der Goldhaufen ist jetzt abbaubar

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 4. Drachenei

**Wo:** sicherer Ort — **Weg dorthin:** `/give @s fremde:drachenei`, `/give @s campfire`. Ei direkt neben das brennende Lagerfeuer legen, danach `/gamerule randomTickSpeed 1000`

- [ ] Das soll passieren: Das Ei bekommt Risse, dann schlüpft ein kleiner Drache und folgt einem
- [ ] Ohne Feuer daneben passiert nichts
- [ ] Danach zurückstellen: `/gamerule randomTickSpeed 3`

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 5. Jungdrache

Entfällt. Der eigene Drache steht jetzt im Testplan `fremde-welle8b.md`.

### 6. Drachenblut, Drachenherz und Rüstung

**Wo:** beliebig — **Weg dorthin:** `/give @s fremde:drachenblut`, `/give @s fremde:drachenherz`, dazu `fremde:drachen_helm`, `_brust`, `_beine`, `_stiefel`

- [ ] Drachenblut trinken: Resistenz und Feuerschutz für 5 Minuten, eine leere Flasche bleibt
- [ ] Während der Wirkung neben einem Papagei stehen, eine ungeöffnete Truhe in einem Dorf oder Dungeon ist in der Nähe: Grüne Funken zeigen vom Vogel dorthin
- [ ] Drachenherz in die Nebenhand, dann aus großer Höhe fallen: Man überlebt mit 4 Herzen. Beim zweiten Mal am selben Spieltag stirbt man
- [ ] Die Drachenrüstung sitzt richtig am Körper, und Feuer tut deutlich weniger weh

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 7. Tausch und Karte

**Wo:** Lager der Schupplinge, für die Karte weit draußen — **Weg dorthin:** `/fremde lager`

- [ ] Der Älteste tauscht das Drachenherz eines alten Drachen gegen ein Drachenei und hat insgesamt neun Angebote
- [ ] In Ring 3 oder 4, mit einem Hort in höchstens 2.000 Blöcken: Ein Schuppling bietet eine Karte an (12 Goldbarren und ein Kompass). Das rote Kreuz liegt auf dem Hort

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 8. Natürliches Erscheinen (beim Spielen nebenbei)

- [ ] In unruhigen Bergregionen und Badlands weit draußen entsteht von selbst ein Hort in einer Höhle
- [ ] Durchs Fernrohr sieht man Rauch über dem Berg
- [ ] In der Nähe eigener Siedlungen entsteht keiner

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 9. Aussehen, Klänge und Bestiarium

- [ ] Schlafend liegt der Drache am Boden, Kopf und Flügel stecken nicht sichtbar in der Erde
- [ ] Fliegen, Feuerspeien und Schwanzhieb sehen flüssig aus
- [ ] Im Bestiarium steht die Familie Echte Drachen, Zeichnungen und Texte passen
- [ ] Schnarchen, Gebrüll und Feuer klingen passend und nicht zu laut

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

## Ergebnis

**Gesamt:** ☐ Bestanden  ☐ Nicht bestanden

**Anmerkungen:** ______________________________
