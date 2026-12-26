# Testplan – Wesen der Fremde: Welle 6d, Berggeister (Stand 19.12.2026)

**Tester:** ____________  **Datum:** ____________  **Umgebung:** ____________

**Vorbereitung:** Testwelt mit OP-Rechten, nicht der Live-Server, Schwierigkeit „Normal“. Die Mod-Datei `fremde-1.21.1-0.1.0.jar` liegt im Ordner `mods`. Alle Tests im **Überlebensmodus** (`/gamemode survival`), weit weg von Dörfern und eigenen Bauten: `/tp @s 5000 100 0`.

**Abkürzung:** Wesen ruft man mit `/summon fremde:<name>`: `bergmoench`, `ruebezahl`. `/fremde tag` zeigt den Spieltag, `/fremde tag set <zahl>` springt zu einem anderen.

## Tests

### 1. Bergmönch: das Licht

**Wo:** große Höhle unter Höhe 0, mit einer Fackel im Inventar — **Weg dorthin:** `/summon fremde:bergmoench ~10 ~ ~`

- [ ] Das soll passieren: Riesige schwarze Kutte, Augen wie Teller, Grubenlampe in der Hand. Beim Ansehen erscheint „Weit hinten im Stollen steht ein Licht.“
- [ ] Auf 8 Blöcke herangehen: Es klopft, und er steht weit hinten, aber noch zu sehen
- [ ] 10 Sekunden um eine Ecke gehen: Danach steht er wieder irgendwo in Sicht

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 2. Bergmönch: die Grubenlampe

**Wo:** dunkle Höhle ohne Fackeln in der Nähe, leeres Inventar — **Weg dorthin:** `/clear @s`, dann `/summon fremde:bergmoench ~12 ~ ~`

- [ ] Das soll passieren: Nach wenigen Sekunden steht er vor einem, neben einem steht eine brennende Lampe
- [ ] Die Lampe abbauen und unter Wasser oder an eine Decke setzen: Sie brennt
- [ ] Noch einmal ohne Licht im Dunkeln stehen: Von ihm kommt keine zweite

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 3. Bergmönch: Angriff

**Wo:** Höhle — **Weg dorthin:** `/summon fremde:bergmoench ~4 ~ ~`, sofort mit Pfeil oder Schwert angreifen

- [ ] Das soll passieren: Er nimmt keinen Schaden und haucht einen an. 10 Sekunden Dunkelheit und Verdorren

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 4. Pfennigbrot

**Wo:** Höhle, dort wo der Bergmönch stand, als man ihn angesehen hat

- [ ] Brot auf den Boden werfen und ein paar Schritte weggehen: Nach wenigen Sekunden verschwindet ein Brot, es klopft einmal
- [ ] Am nächsten Spieltag wieder ein Brot: Es klopft zweimal
- [ ] Am dritten Spieltag: Rohes Eisen und rohes Gold liegen da, manchmal auch Diamanten

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 5. Rübezahl: der Wanderer

**Wo:** Wiese im Gebirge — **Weg dorthin:** `/summon fremde:ruebezahl ~8 ~ ~`, dazu `/give @s bread 2` und `/give @s spyglass`

- [ ] Das soll passieren: Ein grauer alter Mann mit Hut, Ranzen und Stock geht umher
- [ ] Durchs Fernrohr ansehen: Er ist ein Riese mit Sturmhaar und Felsen auf den Schultern. Ohne Fernrohr ist er wieder der Wanderer
- [ ] Rechtsklick mit Brot: Er gibt 8 Blätter Laub. Beim zweiten Brot winkt er ab und nimmt es nicht
- [ ] Am nächsten Spieltag ist das Laub im Inventar zu 8 Goldbarren geworden

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 6. Rübezahl: der Riese

**Wo:** offene Wiese mit einem Dach in der Nähe, gute Rüstung — **Weg dorthin:** `/summon fremde:ruebezahl ~8 ~ ~`, dann schlagen

- [ ] Das soll passieren: Er wächst auf 4 Blöcke, seine Augen leuchten, er schlägt zu
- [ ] Nach einigen Sekunden hebt er die Arme, dann fällt Hagel. Jeder Einschlag ist vorher als Ring am Boden zu sehen, und man kann ausweichen
- [ ] Unter dem Dach trifft einen kein Hagel
- [ ] Eine Rote Bete wegwerfen (Taste Q): Er lässt ab, geht hin und zählt. Nach 10 Sekunden oder einem Schlag geht es weiter
- [ ] Weglaufen und 15 Sekunden warten: Er schrumpft und ist wieder friedlich
- [ ] Besiegen: Er lacht, lässt Laub da und verschwindet, ohne umzufallen

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 7. Natürliches Erscheinen (beim Spielen nebenbei)

- [ ] Bergmönch beim Graben unter Höhe 0 in Ring 3 und 4, Rübezahl in den Bergen von Ring 4. Beide sind sehr selten

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 8. Bestiarium

**Weg dorthin:** Das Bestiarium öffnen

- [ ] Das soll passieren: Unter den Kryptiden steht die Familie Berggeister mit zwei Seiten. Zeichnungen und Randnotizen passen zu den Wesen

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

## Ergebnis

**Gesamt:** ☐ Bestanden  ☐ Nicht bestanden

**Anmerkungen:** ______________________________
