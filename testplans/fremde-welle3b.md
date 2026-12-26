# Testplan – Wesen der Fremde: Welle 3b, Geister und Untergrund der Tiefen Fremde (Stand 15.12.2026)

**Tester:** ____________  **Datum:** ____________  **Umgebung:** ____________

**Vorbereitung:** Testwelt mit OP-Rechten, nicht der Live-Server. Die Mod-Datei `fremde-1.21.1-0.1.0.jar` liegt im Ordner `mods` (der Spieltag der Fremde startet mit dem ersten Start). Alle Tests im **Überlebensmodus** (`/gamemode survival`), außer wo etwas anderes steht. Ein Ort in der Tiefen Fremde: `/tp @s 10000 100 0` (Ring 3), danach ein passendes Biom suchen.

**Abkürzung:** Statt auf den Zufall zu warten, ruft man die Wesen mit `/fremde spawn fremde:<name>` direkt an die eigene Position: `fluesterer`, `schneegeist`, `flimmergeist`, `tiefenschleicher`, `weidenmutter`. Die Tageszeit setzt man mit `/time set night` bzw. `/time set day`.

## Tests

### 1. Flüsterer: nur sichtbar, wenn man hinsieht

**Wo:** Ebene, nachts — **Weg dorthin:** `/time set night`, `/fremde spawn fremde:fluesterer`, dann ein paar Schritte weggehen

- [ ] Das soll passieren: Man sieht ihn nicht, solange man nicht genau zu ihm hinschaut. Schaut man direkt auf ihn (Fadenkreuz auf ihm), taucht eine dunkle Gestalt in Kutte auf
- [ ] Schaut man ihn an, weicht er zurück. Dreht man sich weg, kommt er von hinten näher
- [ ] Steht er hinter einem, hört man ein Flüstern. Man nimmt etwas Schaden, und das Bild wabert (Übelkeit)
- [ ] Flüsterstaub benutzen (Rechtsklick): Wesen und Monster in der Nähe leuchten etwa 10 Sekunden lang, auch durch Wände. Der Flüsterer ist in dieser Zeit immer zu sehen. Danach ist der Staub 20 Sekunden gesperrt
- [ ] `/time set day` unter freiem Himmel: Der Flüsterer verblasst in Rauch, ohne etwas fallen zu lassen
- [ ] Nachts erlegt: Manchmal fällt Flüsterstaub

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 2. Schneegeist: wer ihn stört, friert ein

**Wo:** Schneebiom — **Weg dorthin:** `/fremde spawn fremde:schneegeist`, keine Lederrüstung tragen

- [ ] Ohne Stören schwebt er friedlich umher, Schneeflocken rieseln von ihm
- [ ] Ihn schlagen. Das soll passieren: Er umkreist einen, der Bildschirmrand vereist wie im Pulverschnee, man wird langsamer und nimmt nach kurzer Zeit Frostschaden
- [ ] Weglaufen (mehr als 5 Blöcke): Das Eis taut langsam wieder
- [ ] Neuen Schneegeist rufen, Lederstiefel anziehen und ihn schlagen: Man friert nicht ein
- [ ] Nach etwa 20 Sekunden ohne neuen Treffer lässt er einen in Ruhe
- [ ] Mit einem Schwert mit Verbrennung oder mit Flammenpfeilen: Er nimmt deutlich mehr Schaden
- [ ] Beim Tod fallen Frostessenz und Schneebälle

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 3. Flimmergeist: Trugbilder

**Wo:** Wüste oder Badlands, tagsüber — **Weg dorthin:** `/time set day`, `/fremde spawn fremde:flimmergeist`, dann 1 bis 2 Minuten in der Nähe warten

- [ ] Das soll passieren: Ab und zu taucht in der Nähe ein Kaninchen oder Gürteltier aus flimmernder Luft auf. Schlägt man es, zerfällt es zu Staub und lässt nichts fallen
- [ ] Den Flimmergeist schlagen. Das soll passieren: Zwei gleich aussehende Flimmergeister erscheinen, und er springt ein Stück weg
- [ ] Die Trugbilder schlagen: Sie zerfallen beim ersten Treffer und machen selbst keinen Schaden
- [ ] Der echte Flimmergeist versengt einen aus der Nähe (man brennt kurz)
- [ ] Beim Tod des echten fällt Flimmerstaub

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 4. Tiefenschleicher: Licht lockt ihn an

**Wo:** in einer dunklen Höhle — **Weg dorthin:** `/fremde spawn fremde:tiefenschleicher`, etwa 15 Blöcke weggehen, Fackel und Leuchtdrüse ins Inventar (Leuchtdrüse vorher im Kreativmenü holen)

- [ ] Mit leeren Händen stillstehen: Er beachtet einen nicht
- [ ] Eine Fackel in die Hand nehmen. Das soll passieren: Er kommt sofort, auch um Ecken herum
- [ ] Fackel weglegen und wegschleichen: Nach einigen Sekunden gibt er auf
- [ ] Ohne Licht, aber normal gehend, auf 3 bis 4 Blöcke herangehen: Er hört einen und greift an. Schleichend kommt man näher heran
- [ ] Die Leuchtdrüse in der Hand halten: Sie leuchtet (wie eine Fackel in der Hand), aber der Tiefenschleicher kommt nicht
- [ ] Platzierte Fackeln an der Wand locken ihn nicht an
- [ ] Beim Tod fallen manchmal eine Leuchtdrüse und Knochen

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 5. Weidenmutter: Gefolge, Heilung, Weidenherz

**Wo:** Sumpf, weit weg von Häusern — **Weg dorthin:** `/fremde spawn fremde:weidenmutter`

- [ ] Das soll passieren: Mit ihr erscheinen zwei Moorgänger, wenn möglich im Wasser
- [ ] Einen Moorgänger verwunden: Grüne Funken zeigen, dass sie ihn heilt. Er hält spürbar mehr aus, solange sie lebt
- [ ] Danach greift auch die Weidenmutter an. Ihre Ranken bremsen einen stark
- [ ] Mit Feuer (Schwert mit Verbrennung, Flammenpfeile) nimmt sie mehr Schaden
- [ ] An der eigenen Basis oder in einem Dorf rufen: Dort kommt kein Gefolge mit
- [ ] Beim Tod fallen Stöcke, Ranken und in etwa jedem zweiten Fall ein Weidenherz
- [ ] Weidenherz in die Nebenhand oder in den Talisman-Slot (Curios): In Wald, Taiga, Sumpf, Ebene oder Savanne regeneriert man langsam. In Wüste oder Höhle nicht

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 6. Bestiarium und Aussehen

**Wo:** überall — **Weg dorthin:** Bestiarium in die Hand, in die Nähe jedes Wesens gehen

- [ ] Jedes der fünf Wesen erscheint nach kurzer Sichtung im Bestiarium, mit Zeichnung und Text
- [ ] Neue Familie im Inhaltsverzeichnis: Schemen (Flüsterer). Schneegeist und Flimmergeist stehen bei den Lichtgeistern, der Tiefenschleicher bei den Tiefenwesen, die Weidenmutter bei den Wandelgewächsen
- [ ] Modelle, Animationen (Schweben, Laufen, Angriff, Heilen) und Geräusche wirken stimmig, keine lila-schwarzen Texturen
- [ ] Schneegeist und Flimmergeist sind leicht durchscheinend und auch nachts gut zu erkennen

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

## Ergebnis

☐ Alles OK  ☐ Mit Mängeln (siehe Bemerkungen)

Unterschrift: ____________________
