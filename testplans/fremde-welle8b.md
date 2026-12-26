# Testplan – Wesen der Fremde: Welle 8b, der eigene Drache (Stand 23.12.2026)

**Tester:** ____________  **Datum:** ____________  **Umgebung:** ____________

**Vorbereitung:** Testwelt mit OP-Rechten, nicht der Live-Server, Schwierigkeit „Normal“. Die Mod-Datei `fremde-1.21.1-0.1.0.jar` liegt im Ordner `mods`. Alle Tests im **Überlebensmodus** (`/gamemode survival`), weit weg von Dörfern und eigenen Bauten: `/tp @s 5000 100 0`.

**Abkürzung:** `/fremde drache feuer erwachsen` gibt einem einen fertigen Drachen. Man darf nur einen haben. Vor jedem neuen Weg zum Drachen deshalb `/fremde drache vergessen` eingeben.

## Tests

### 1. Jungen Drachen bezwingen

**Wo:** freie Fläche — **Weg dorthin:** `/give @s fremde:drachenzaumzeug`, dann `/summon fremde:feuerdrache ~ ~ ~15 {Stufe:"jung",Health:50f}`

- [ ] Das soll passieren: Der Drache läuft weg, sobald er einen bemerkt. Rechtsklick mit dem Zaumzeug: Man sitzt auf ihm
- [ ] Er brüllt, unten steht „Er bäumt sich auf. Spring, um dich zu halten!“. Leertaste drücken: Man bleibt oben
- [ ] Nach viermal gehört er einem, und das Zaumzeug ist weg
- [ ] Wer nicht springt oder die Leertaste dauerhaft hält, wird abgeworfen. Das Zaumzeug bleibt
- [ ] Bei einem gesunden oder erwachsenen Drachen sagt eine Meldung, warum es nicht geht

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 2. Ei ausbrüten

**Wo:** für Feuer ein sicherer Ort, für Erde eine Höhle unter Höhe 0 — **Weg dorthin:** `/give @s fremde:drachenei` neben ein brennendes Lagerfeuer, `/give @s fremde:erddrachenei` tief unter der Erde ablegen, dann `/gamerule randomTickSpeed 1000`

- [ ] Das Ei bekommt Risse, dann schlüpft ein kleiner Drache des passenden Elements und folgt einem
- [ ] Das Feuerei ohne Feuer und das Erdei an der Oberfläche brüten nicht
- [ ] Hat man schon einen Drachen, brütet kein weiteres Ei
- [ ] Danach zurückstellen: `/gamerule randomTickSpeed 3`

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 3. Wachsen

**Wo:** beliebig — **Weg dorthin:** `/fremde drache feuer schluepfling`, danach mit `/fremde drache feuer erwachsen`. Herzen: `/give @s fremde:drachenherz[fremde:drachenherz={element:"feuer",stufe:"alt"}]`

- [ ] Rechtsklick mit dem Zaumzeug zeigt Stufe, Herkunft und was ihm noch fehlt
- [ ] Der Schlüpfling frisst Fleisch, satt lehnt er ab
- [ ] Der erwachsene frisst das Herz eines alten Feuerdrachen, wird sichtbar größer und heißt „Alter Feuerdrache“
- [ ] Ein Herz des falschen Elements (`erde`) lehnt er ab, es bleibt in der Hand

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 4. Fliegen

**Wo:** freie Fläche mit Weitsicht — **Weg dorthin:** `/fremde drache feuer erwachsen`, Rechtsklick mit leerer Hand

- [ ] Leertaste: Er hebt ab. Vorwärts fliegt er dorthin, wo man hinsieht, ohne Taste steht er in der Luft
- [ ] Der blaue Balken über der Schnellleiste nimmt ab, beim Sinken nicht. Am Boden füllt er sich wieder
- [ ] Ist der Balken leer, gleitet er zu Boden. Die Landung tut nicht weh
- [ ] Mehr als eine Minute in der Luft: Man wird nicht vom Server geworfen, und nichts ruckelt
- [ ] Man sitzt richtig auf dem Rücken, auch aus der Sicht von außen (Taste F5)

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 5. Odem und Sturzangriff

**Wo:** freie Fläche mit Monstern — **Weg dorthin:** fliegend, vorher `/summon minecraft:zombie` und `/summon minecraft:cow`

- [ ] Taste R: Er speit in Blickrichtung. Der Zombie nimmt Schaden, die Kuh nicht, der Boden brennt nicht
- [ ] Taste G in der Luft: Er stößt hinab und trifft Monster auf dem Weg
- [ ] Beide Tasten stehen in den Einstellungen unter „Wesen der Fremde“ und stören im normalen Spiel nicht

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 6. Himmelsjäger und Flugbann

**Wo:** weit draußen, Ring 1 oder weiter (`/fremde flug` zeigt den Stand) — **Weg dorthin:** mit einem erwachsenen, dann mit einem alten Drachen etwa eine Minute fliegen

- [ ] Den erwachsenen greifen irgendwann Himmelsjäger an, den alten nicht
- [ ] Nach einem Treffer gleitet er zu Boden und kann kurz nicht steigen

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 7. Erddrache

**Wo:** beliebig — **Weg dorthin:** `/fremde drache erde erwachsen`, `/give @s chest`

- [ ] Er hat keine Flügel und fliegt nicht. Er läuft schneller als der Feuerdrache, die Leertaste ist ein weiter Sprung
- [ ] Rechtsklick mit der Truhe hängt sie ihm um. Sitzt er, öffnet Schleichen und Rechtsklick das Gepäck
- [ ] Im Sattel wirft einen kein Schlag zurück

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 8. Kampf, Tod und Rückkehr

**Wo:** freie Fläche — **Weg dorthin:** ein Monster angreifen, danach `/kill @e[type=fremde:jungdrache]`

- [ ] Er hilft im Kampf und verletzt dabei weder Spieler noch zahme Tiere
- [ ] Nach seinem Tod steht im Chat, wann er zurückkommt
- [ ] Nach 5 Spieltagen erscheint er unter freiem Himmel wieder, mit Stufe und Gepäck (zum Abkürzen `ruheTage` in der Config auf 0 stellen)

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 9. Freilassen, Aussehen und Bestiarium

**Wo:** beliebig — **Weg dorthin:** eigener Drache, Zaumzeug in der Hand

- [ ] Zweimal schleichend Rechtsklick lässt ihn frei. Beim ersten Mal fragt er nach
- [ ] Sitzend, laufend und fliegend sehen beide Drachen richtig aus, nichts steckt im Boden
- [ ] Im Bestiarium steht der „Drachengefährte“ unter „Echte Drachen“

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

## Ergebnis

**Gesamt:** ☐ Bestanden  ☐ Nicht bestanden

**Anmerkungen:** ______________________________
