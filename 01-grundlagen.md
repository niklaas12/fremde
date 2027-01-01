# Wesen der Fremde – Grundlagen (Stand 2026-12-14)

Dieses Dokument beschreibt die Systeme des Mods, unabhängig von den einzelnen Wesen. Der Wesen-Katalog folgt in `02-wesen.md`, das Zusammenspiel mit Kataklysmen in `04-kataklysmen.md`.

**Hinweise für die Umsetzung**
- Werte mit „Startwert“ sind Platzhalter. Sie gehören in Config oder Datapack, nicht in den Code.
- Punkte, die mit **offen** markiert sind, sind noch nicht entschieden. Sie werden mit einem einstellbaren Startwert umgesetzt.
- Gibt es zu einem Detail keine Vorgabe (Modelle, Texturen, Sounds), werden Platzhalter angelegt und nichts erfunden.
- Vor dem Einbau einer Fremd-API zuerst deren Klassen und Methoden in der Jar in `Test2\mods` prüfen.

## 1. Überblick

| Punkt | Vorgabe |
|---|---|
| Plattform | NeoForge 1.21.1, Mod-ID `fremde` |
| Abhängigkeiten (hart) | GeckoLib |
| Ecliptic Seasons 0.15.6 | Im Pack Pflicht. Technisch weich: Ohne den Mod gibt es keine Jahreszeit, alle Wesen sind aktiv und der Jahreszeiten-Vorstoß ist 0 |
| Abhängigkeiten (weich, die Funktion entfällt ohne den Mod) | MineColonies, Apotheosis, Kataklysmen (siehe [04-kataklysmen.md](04-kataklysmen.md)) |
| Dimension | Oberwelt, seit 0.11.0 der Nether und seit 0.15.0 das End (Ring 1 und 2), jeweils mit eigenen Ringen und Arten. Der weitere Ausbau steht in [14-dimensionen.md](14-dimensionen.md). |
| Aufteilung | Server: Zähler, Front, Unruhe, Zivilisation, Spawning, KI. Client: Modelle, Sounds, Atmosphäre. |
| Code | `_tools/fremde/mod/` im Modpack-Ordner (Wunsch des Users) |

**Drei Achsen und ein Filter**

| Achse | Wirkt | Bestimmt |
|---|---|---|
| Ferne (Ring) | Ort | Wo ein Wesen zu Hause ist, wie gefährlich der Ort ist |
| Wanderung (Front) | Welt, je Wesen | Wie weit ein Wesen Richtung Spawn vorgedrungen ist |
| Unruhe | Region | Wie viele Wesen kommen und wie oft |
| Filter: Jahreszeit, Biom, Zivilisation | Ort und Zeit | Verschieben die Front vorübergehend oder lokal |

## 2. Begriffe

| Begriff | Bedeutung |
|---|---|
| **Ring** | Distanzzone um den Weltspawn, von 0 (Spawn) bis 4 (Das Unbekannte) |
| **Heimatring** | Ring, in dem ein Wesen von Anfang an lebt |
| **Grundfront** | Innerster Ring, den ein Wesen durch Wanderung regulär erreicht hat. Gilt für die ganze Welt. |
| **Grenze** | Innerster Ring, den ein Wesen nie unterschreitet, auch nicht durch Vorstoß |
| **Vorstoß** | Verschiebung der Front in Ringen. **Plus heißt Richtung Spawn.** |
| **Effektive Front** | Grundfront nach Vorstoß und Zivilisation, gilt für einen bestimmten Ort und Zeitpunkt |
| **Unruhe** | Wert pro Region, der durch Taten der Spieler steigt (Kämpfe, Abbauen in der Wildnis) |
| **Zivilisation** | Wert pro Region aus Zivilisationsblöcken und Kolonien |
| **Spieltag** | Zähler, mit dem die Wanderung gemessen wird (Abschnitt 3) |

## 3. Spielzeit

- Ein **Spieltag** ist ein Minecraft-Tag (24.000 Ticks), in dessen Verlauf mindestens ein Spieler online war. Leerlauf ohne Spieler zählt nicht.
- **Tag 0 ist die Installation des Mods.** Das bisherige Weltalter wird nicht übernommen.
- Der Zähler liegt in einer `SavedData` der Oberwelt.
- `/time add` oder `/time set` darf den Zähler nicht verfälschen. Deshalb wird intern gezählt, wie viele Ticks mit Spielern online vergangen sind (`Level.getGameTime()`), und nicht die Tageszeit ausgewertet.

## 4. Ringe

Die Ringe messen die horizontale Distanz zum Weltspawn (`LevelData`-Spawnpunkt). Betten und Respawnpunkte zählen nicht.

Jeder Ring ist **3.000 Blöcke** breit (Startwert, einstellbar).

| Ring | Name | Distanz |
|---|---|---|
| 0 | Heimatland | 0–3.000 |
| 1 | Grenzland | 3.000–6.000 |
| 2 | Wildnis | 6.000–9.000 |
| 3 | Tiefe Fremde | 9.000–12.000 |
| 4 | Das Unbekannte | ab 12.000 |

- Config: `ringe.breite` setzt eine einheitliche Breite für alle Ringe. Optional überschreibt `ringe.grenzen` die vier Grenzen einzeln, etwa wenn die äußeren Ringe breiter sein sollen.
- Der Ring wird intern als Kommazahl geführt (zum Beispiel 2,35 bei 7.050 Blöcken). Das erlaubt einen weichen Übergang an den Ringgrenzen und die Bruchteil-Regel aus Abschnitt 5.
- **Ringbonus:** Je weiter außen ein Wesen entsteht, desto stärker ist es, und nach außen immer schneller (seit 0.6.0, vorher +10 % je Ring). Die Werte steigen auch innerhalb eines Rings (Tabelle unten). Ein Riese, der bis zum Spawn gewandert ist, bekommt dort keinen Bonus, ein Moosbock in Ring 4 dagegen schon. Apotheosis skaliert zusätzlich über die World Tiers (Abschnitt 11).

| Beginn von | Ring 1 | Ring 2 | Ring 3 | Ring 4 | Ende von Ring 4 |
|---|---|---|---|---|---|
| Leben | +10 % | +30 % | +65 % | +110 % | +160 % |
| Schaden | +10 % | +25 % | +50 % | +80 % | +110 % |

Wer weit außen zuhause ist, bringt seine Stärke schon mit und bekommt weniger davon: Heimat im Heimatland oder in Ring 1 den ganzen Bonus, Ring 2 80 %, Ring 3 65 %, Ring 4 die Hälfte. Bei seltenen Arten zählt ihr innerster Ring, bei echten Drachen Ring 4. Ein Drache hat an der Grenze zu Ring 4 also +55 % Leben und +40 % Schaden. Config: `ringe.bonusLeben`, `ringe.bonusSchaden`, `ringe.bonusAnteilHeimat`. Der alte Schalter verfällt.

**Nether (0.11.0, Startwerte):** Dort gibt es eigene Ringe. Ihr Mittelpunkt ist der Weltspawn geteilt durch 8, und die Arten wandern nicht. Unruhe und Zivilisation zählen getrennt von der Oberwelt. Einzelheiten in [15-welle10a-nether.md](15-welle10a-nether.md), Abschnitte 2 bis 4.

| Ring | Name im Nether | Distanz |
|---|---|---|
| 0 | Die Schwelle | 0–500 |
| 1 | Vorhölle | 500–1.500 |
| 2 | Aschenland | 1.500–2.500 |
| 3 | Tiefe Glut | 2.500–3.500 |
| 4 | Die Verdammnis | ab 3.500 |

**End (0.15.0, Startwerte):** Auch dort gibt es eigene Ringe ohne Wanderung, gemessen ab der Mitte der Dracheninsel: Die Dracheninsel (bis 1.000), Splitterland (bis 4.000), Die Stille (bis 7.000), Tiefe Leere (bis 10.000), Das Vergessen. Einzelheiten in [19-welle10c-end.md](19-welle10c-end.md).

## 5. Wanderung und Front

Jedes Wesen hat im Datapack einen **Heimatring**, eine **Wanderzeit** (Spieltage pro Ring) und optional eine **Grenze**.

**Grundfront**
- Start: Die Grundfront entspricht dem Heimatring.
- Alle Wanderzeiten wurden am 2026-12-25 auf ein Viertel verkürzt (User: Moosböcke sollen nach 2 bis 3 Stunden im Heimatland sein).
- Nach jeder vollen Wanderzeit rückt die Grundfront um einen Ring Richtung Spawn.
- Die Grenze wird nie unterschritten.
- Zurückdrängen (Abschnitt 9) schiebt die Grundfront wieder nach außen und startet die Wanderzeit neu.
- Die Grundfront gilt für die ganze Welt und wird pro Wesen in der `SavedData` gespeichert.

**Verbreitungsgebiet**
- Ein Wesen kommt von seiner effektiven Front (Abschnitt 6) nach außen bis Ring 4 vor.
- Liegt die effektive Front bei 5 oder mehr (jenseits von Ring 4), kommt das Wesen an diesem Ort gerade nicht vor. Zwischen 4 und 5 kommt es in Ring 4 nur anteilig vor.

**Häufigkeit**
- Im Heimatring ist ein Wesen am häufigsten.
- Mit jedem Ring Abstand zur Heimat sinkt die Häufigkeit. Startwert: −30 % pro Ring, multiplikativ (ein Ring Abstand 70 %, zwei Ringe 49 %, drei Ringe 34 %). So bleibt ein Riese am Spawn selten, aber möglich.
- **Einwanderung:** Erreicht die Front einen neuen Ring, spawnt das Wesen dort anfangs nur vereinzelt. Über die nächste Wanderzeit steigt die Häufigkeit linear auf den Normalwert.
- **Bruchteile:** Liegt die effektive Front bei 1,4, ist das Wesen zu 0,6 Ringen in Ring 1 vorgedrungen und kommt dort mit rund 60 % der normalen Häufigkeit vor. Bei 1,9 sind es nur noch rund 10 %.
- **Rand:** Einen Ring über die effektive Front hinaus kommt das Wesen extrem selten vor. Startwert: 3 % der normalen Häufigkeit bei ganzzahliger Front, bei Bruchteilen anteilig weniger. Weiter innen gar nicht.
- Die Einwanderung gilt auch für die Ringe, die ein Wesen nur durch Vorstoß erreicht.
- **Heimatland frei (User, 2026-12-25):** In Ring 0 kommt ein Wesen erst vor, wenn seine **Grundfront** dort angekommen ist. Rand und Vorstoß durch Jahreszeit oder Biom reichen nicht hinein. Am ersten Tag ist das Heimatland also leer, der erste Einwanderer ist der Moosbock ab Spieltag 7 (gut 2 Stunden), der erste feindliche der Dornling ab Spieltag 25 (gut 8 Stunden). Ausnahme ist nur ein Kataklysmus. Der Schutz gilt am Spawnort, also auch, wenn der Spieler knapp außerhalb steht. Eigene Regeln haben der Gnom (Felder bewohnter Orte) und die Schratzeln in Erdställen ([10-kryptiden.md](10-kryptiden.md)).
- **Im Heimatland zählt die Häufigkeit absolut:** 10 % eingewandert heißt, dass nur 10 % der Spawnversuche etwas bringen. In den übrigen Ringen bestimmt die Häufigkeit nur, welche Art kommt, nicht, ob eine kommt.
- Ein Wesen bleibt, was es ist. Ein Riese am Spawn ist ein echter Riese.

## 6. Vorstoß durch Jahreszeit und Biom

> **Effektive Front = Grundfront − Vorstoß (Jahreszeit) − Vorstoß (Biom) + Bremse (Zivilisation)**
>
> Das Ergebnis wird auf die Grenze des Wesens begrenzt.

**Jahreszeit**
- Die Jahreszeit kommt von Ecliptic Seasons (`getSeason()` über die API). Sind dort die Jahreszeiten abgeschaltet oder fehlt der Mod, gibt es keine Jahreszeit (siehe Abschnitt 1).
- In Jahreszeiten, die nicht unter `aktiv` stehen, spawnt das Wesen nicht.
- Jedes Wesen hat pro Jahreszeit einen Vorstoß. Er kann auch negativ sein, dann zieht sich das Wesen zurück.
- Beispiel Frostwolf: Winter +1,0, Herbst +0,3, Sommer −1,0.

**Biom**
- Jedes Wesen hat eine **Basis-Biomliste** als Tag.
- Optional gibt es pro Jahreszeit eine eigene Biomliste. Beispiel: Frostwölfe kommen außerhalb des Winters nur in kalten Biomen vor, im Winter in allen Biomen.
- Zusätzlich gibt es Biom-Vorstöße. Beispiel Frostwolf: in Schneebiomen (`#fremde:schnee`) +1,0. Dadurch kommen Frostwölfe in Schneebiomen weiter nach innen als anderswo, ins Heimatland aber erst durch die Wanderung (Abschnitt 5).
- Passen mehrere Biom-Vorstöße (z. B. `kalt` und `schnee`), zählt nur der mit dem größten Betrag. Überlappende Tags addieren sich nicht.
- Hat ein Wesen `orte` und passt das Biom nicht, kommt es nur an diesen Sonderorten vor (z. B. Pilzling außerhalb des Dunkelwalds nur unter Tage).

**Beispiel Frostwolf** (Grundfront 2,0, kein Rand berücksichtigt)

| Situation | Effektive Front | Vorkommen |
|---|---|---|
| Frühling, kaltes Biom | 2,0 | Ring 4 bis 2 |
| Sommer, kaltes Biom | 3,0 | Ring 4, 3 |
| Winter, beliebiges Biom | 1,0 | Ring 4 bis 1 |
| Winter, Schneebiom | 0,0 | Ring 4 bis 1, Ring 0 erst nach der Wanderung (Abschnitt 5) |

In Ring 4 ist der Frostwolf seltener als in seiner Heimat, Ring 3 (Abschnitt 5, Häufigkeit).

## 7. Unruhe

Die Oberwelt wird in **Regionen** eingeteilt. Startwert: 8×8 Chunks (128×128 Blöcke). Jede Region hat einen Unruhewert von 0 bis 100.

Umgebaut am 2026-12-25 (User): Unruhe entsteht durch **Taten**, nicht mehr durch Anwesenheit. Vorher wurde die eigene Basis unruhig, während Entdecker nie etwas davon merkten.

**Anstieg** (Startwerte, in Ring 4)

| Tat | Punkte | Von „Still“ bis „Erwacht“ |
|---|---|---|
| Rudelwesen getötet | 2 | 10 Rudel zu viert |
| Einzelwesen getötet | 6 | 14 Kills |
| Großwesen getötet | 12 | 7 Kills |
| Block abgebaut | 0,01, höchstens 0,25 je Spieler und Minute | über 5 Stunden, allein durch Abbauen |

- **Weiter außen zählt mehr:** Ring 1 40 %, Ring 2 60 %, Ring 3 80 %, Ring 4 100 %.
- **Im Heimatland und an bewohnten Orten steigt die Unruhe nie** (Abschnitt 10a), auch nicht als Nachbar. Bauen und bloßes Dasein zählen nirgends.
- **Ausnahme, Folgen eigener Taten:** Was sich ein Spieler selbst eingebrockt hat, folgt ihm nach Hause (Abschnitt 10a). Bei der Unruhe gilt das für den bestohlenen Drachen: Jagt er den Dieb an einem bewohnten Ort, steigt die Unruhe dort um 2 je Minute, höchstens 5 Minuten lang.
- Ein Kill zählt nach denselben Regeln wie beim Zurückdrängen (Abschnitt 9): durch einen Spieler, auch mit Geschossen, nur wilde Wesen, aber in jedem Ring. Aberrationen, Jenseitige und Fremdfürsten zählen nicht. Fällt ein Fürst, wird seine Region still.
- **Sie breitet sich aus** (seit 0.7.0): Die 8 Nachbarregionen bekommen je 50 % ab (vorher 25 %), die 16 dahinter je 20 % (vorher nichts). Bewohnte Orte und das Heimatland bleiben ausgenommen.
- Die Unruhe gibt es nur in der Oberwelt.

**Abklingen**
- **Schonfrist:** Nach der letzten Tat bleibt der Wert 1 Spieltag lang unverändert.
- Danach sinkt er mit einer **Halbwertszeit von 3 Spieltagen** (rund 1 Stunde Spielzeit), auch wenn noch Spieler da sind.
- Beispiel: Eine Region auf „Erwacht“ (80) ist 4 Spieltage nach dem letzten Kampf bei 40 („Unruhig“) und nach etwa 10 Spieltagen wieder „Still“.
- Das Abklingen wird erst beim Zugriff berechnet (gespeichert werden Wert, Zeitpunkt des Werts und letzte Tat). Es läuft also kein ständiger Tick über alle Regionen.
- Zeitbasis ist die aktive Spielzeit (Abschnitt 3). Ist niemand online, bleibt die Unruhe also eingefroren.
- Regionen, deren Wert unter 0,5 gefallen ist, werden vergessen. Das hält die Speicherdatei klein.

**Stufen**

| Stufe | Wert | Wirkung |
|---|---|---|
| Still | 0–9 | Basis-Spawnrate |
| Wachsam | 10–29 | Spawnrate leicht erhöht |
| Unruhig | 30–54 | Größere Rudel, Eliten möglich (nicht an bewohnten Orten) |
| Aufgewühlt | 55–79 | Feindliche Spawns auch bei Licht (nicht an bewohnten Orten), nächtliche Wellen |
| Erwacht | 80–100 | Maximalrate, in Ring 4 kann ein Fremdfürst erscheinen |

**Sichtbarkeit:** Die Unruhe ist nicht sichtbar. Es gibt keine Zahl, keine Anzeige und keine eigenen Signale. Spieler merken sie nur daran, dass mehr Wesen kommen. Nur `/fremde status` zeigt den Wert für Admins.

## 8. Zivilisation

Zivilisation wirkt **lokal pro Region** und hat zwei Effekte:
1. **Bremse für die Front:** Sie schiebt die effektive Front nach außen, um höchstens 1,5 Ringe (Startwert).
2. **Keine Unruhe an bewohnten Orten:** Ab 30 % Zivilisation steigt die Unruhe nicht mehr (Abschnitte 7 und 10a).

**Zivilisationsblöcke:** Sie stehen als Gruppen im Datapack (`data/<namespace>/fremde/zivilisation/<name>.json`). Jede Gruppe hat ein Gewicht, eine Kategorie und einen Deckel pro Chunk.

| Gruppe | Blöcke (Startliste) | Gewicht | Kategorie | Deckel pro Chunk |
|---|---|---|---|---|
| licht | Fackeln, Seelenfackeln, Laternen | 1 | Licht | 24 |
| feuer | Lagerfeuer, Seelenlagerfeuer | 6 | Licht | 4 |
| wege | Zäune, Zauntore, Trampelpfad | 1 | Wohnen | 32 |
| werkstatt | Werkbank, Öfen, Steinsäge, Webstuhl, Kartentisch, Bognertisch, Schmiedetisch, Schleifstein, Komposter | 3 | Werkstatt | 8 |
| meisterwerkstatt | Ambosse, Verzauberungstisch, Braustand | 6 | Werkstatt | 3 |
| wohnen | Betten, Türen, Truhen, Fässer, Ackerland | 3 | Wohnen | 12 |
| wahrzeichen | Glocke, Waystones | 6 | Wohnen | 3 |

```json
{ "bloecke": ["#minecraft:campfires"], "gewicht": 6, "kategorie": "licht", "deckel_pro_chunk": 4 }
```

**Rechnung pro Region** (dieselben Regionen wie bei der Unruhe)
1. Je Chunk zählen pro Gruppe höchstens so viele Blöcke wie der Deckel erlaubt.
2. **Abnehmender Nutzen:** Punkte einer Gruppe = Gewicht × Wurzel aus der Anzahl in der Region. 4 Fackeln geben 2 Punkte, 100 Fackeln nur 10.
3. **Mischung:** Eine Kategorie zählt 60 %, zwei 80 %, alle drei (Licht, Werkstatt, Wohnen) 100 %.
4. **Zivilisationsgrad** = Punkte × Mischung ÷ 60 (Startwert), höchstens 100 %.
5. Front-Bremse = Grad × 1,5 Ringe.

**Beispiele**

| Ort | Grad | Front | Unruhe steigt |
|---|---|---|---|
| Kleines Lager (10 Fackeln, Lagerfeuer, Werkbank, Ofen, Truhe, Bett, Tür) | rund 31 % | +0,47 Ringe | nein |
| 400 Fackeln und sonst nichts | 20 % | +0,3 Ringe | ja |
| Ausgebautes Dorf | 100 % | +1,5 Ringe | nein |

**MineColonies:** Im Koloniegebiet gilt mindestens der Kolonie-Grad: 50 % plus 10 % je Rathauslevel, also 100 % ab Rathaus 5. Das ist eine weiche Abhängigkeit, ohne MineColonies entfällt sie.

**Technik**
- Gezählt wird erst bei Bedarf (Spawner, Unruhe, Befehle) und nur in Chunk-Sektionen, deren Palette einen Zivilisationsblock enthalten kann.
- Setzen, Abbauen und Explosionen markieren den Chunk, er wird bei der nächsten Abfrage neu gezählt. Andere Änderungen (Kolben, Feuer, Mods) werden beim nächsten Laden des Chunks korrigiert. „Korrigiert“ heißt: Nach dem Laden wird der Chunk einmal neu gezählt.
- Die Zähler liegen im Speicher. Chunks mit Zivilisation behalten ihren Zähler auch entladen, leere Chunks werden verworfen. Nicht geladene, nie gezählte Chunks zählen 0.
- Bei der Unruhe gilt der Grad am Ort der Tat, bei den Nachbarregionen der in ihrer Mitte. In nicht geladenen Chunks wird keine Kolonie abgefragt, weil MineColonies den Chunk sonst sofort laden würde. Dort zählen nur die gemerkten Blöcke.

## 9. Zurückdrängen

- Gezählt werden Kills eines Wesens durch Spieler, die im Ring der **Grundfront** oder weiter innen fallen. Das „weiter innen“ betrifft Wesen, die durch Vorstoß (Jahreszeit, Biom) vor ihrer Grundfront auftauchen: Gerade dort ist das Jagen gewollt.
- Liegt die Grundfront im Heimatring, gibt es nichts zurückzudrängen, und Kills zählen nicht.
- Gezähmte und gezüchtete Wesen zählen nicht. Wer seine eigene Moosbock-Herde schlachtet, drängt die Art nicht zurück.
- Als Kill zählt, wenn ein Spieler das Wesen tötet, auch mit Pfeilen oder anderen Geschossen. Kills durch gezähmte Tiere, Fallen oder Umgebungsschaden zählen nicht. Ein Irrlicht, das ein Spieler durch Berührung zum Verlöschen bringt, zählt als Kill.
- Ist die Schwelle erreicht, rückt die Grundfront einen Ring nach außen, die Wanderzeit startet neu, und der Zähler beginnt wieder bei 0. Der Ring, in den das Wesen zurückweicht, ist sofort voll besiedelt (keine Einwanderung).
- Der Kill-Zähler zerfällt über die Zeit. Startwert: Halbwertszeit 30 Spieltage. Er wird erst beim Lesen berechnet.
- Die Zähler sind global und pro Wesen. Wer am Spawn jagt, schützt damit den ganzen Ring.
- Kills während eines Kataklysmus zählen normal, nicht doppelt.
- **Rückmeldung:** Spieler im frei gewordenen Ring hören einen tiefen Glockenton und sehen über der Schnellleiste „<Wesen> weicht zurück.“

**Chronik**
- Die Chronik hält fest, wann ein Wesen Richtung Spawn **vorrückt** und wann Spieler es **zurückgedrängt** haben, jeweils mit Spieltag und Ringen.
- Das Vorrücken wird bei jedem neuen Spieltag erkannt, auch nach `/fremde tag set`. Der erste Start, neu hinzugekommene Wesen und `/fremde front … set` erzeugen keinen Eintrag.
- Gespeichert werden die letzten 200 Einträge. Spieler lesen die letzten 10 mit `/fremde chronik`, das ist der einzige Befehl ohne Admin-Rechte. Die Unruhe bleibt dabei unsichtbar.
- **Chronik im Buch:** Seit M9 steht die Chronik auf den letzten Seiten des Bestiariums ([03-bestiarium.md](03-bestiarium.md)). Patchouli wird dafür nicht gebraucht. Der Befehl bleibt.

**Schwellen nach Gefahr** (Startwerte, im Datapack pro Wesen überschreibbar)

| Typ | Kills |
|---|---|
| Rudeljäger | 60 |
| Einzeljäger | 30 |
| Großwesen | 8 |
| Passive und neutrale Wesen | doppelt so viele wie ihr Typ (höhere Schwelle) |

## 10. Spawning

- Es gibt einen **eigenen Spawner** pro Spieler. Er läuft nicht über die Biom-Spawnlisten, die Vanilla-Spawns bleiben also unberührt. Alle Wesen sind in der Kategorie `MISC` registriert und zählen deshalb auch nicht zu den Vanilla-Mob-Caps.
- Alle 10 Sekunden (Startwert) gibt es je Spieler einen Spawnversuch. Weil die Ringe und Regionen groß sind, gelten Ring, Unruhe und Zivilisation am Spieler für den ganzen Bereich. Biom, Licht und Tageszeit zählen am Spawnort.
- **Seit 0.14.0** stehen Wesen auch schon da, wenn ein Chunk geladen wird, jede Art hat ein Lieblingsbiom, und nach außen werden es mehr. Einzelheiten und gültige Obergrenzen: [18-nether-eigene.md](18-nether-eigene.md), Abschnitte 2 bis 4.
- **Spawnort:** 24 bis 48 Blöcke vom Spieler entfernt (Startwerte), nie näher als 24 Blöcke an irgendeinem Spieler. Meist an der Oberfläche, in einem von vier Versuchen in einer Höhle darunter. Liegt an der Oberfläche Wasser, gilt der Ort als `wasser`.
- **Chance je Versuch nach Unruhe-Stufe:** Still 15 %, Wachsam 25 %, Unruhig 40 %, Aufgewühlt 55 %, Erwacht 75 %. Ab „Aufgewühlt“ steigt sie nachts um 30 % (nächtliche Wellen).
- **Caps:** höchstens 8 Wesen im Umkreis von 128 Blöcken um einen Spieler und 60 geladene Wesen in der Oberwelt. Gezähmte und gezüchtete Wesen zählen nicht mit, eine Herde auf dem Hof blockiert also keine Spawns. Die Spielregel `doMobSpawning` gilt auch für die Fremde.
- **Auswahl:** Alle Wesen, deren effektive Front, Biomliste, Jahreszeit, Lage, Licht und Tageszeit passen, kommen in Frage. Gewichtet wird nach Häufigkeit (Abschnitt 5) mal `spawn.gewicht`. Im Heimatland entscheidet die größte Häufigkeit zusätzlich, ob der Versuch überhaupt stattfindet.
- **Schwierigkeit „Friedlich“:** Feindliche Arten spawnen dann nicht und brechen auch nicht ein (Aberrationen). Neutrale und passive kommen weiter.
- **Boden:** Jedes Mitglied einer Gruppe braucht eigenen festen Boden, nie über Wasser, Lava oder einem Abgrund. Acker, Trampelpfad und tiefer Schnee zählen als fester Boden.
- **Licht:** `dunkel` heißt Lichtwert höchstens 7 (wie bei Vanilla-Monstern, nachts also auch an der Oberfläche), `hell` mindestens 8. Ab der Stufe „Aufgewühlt“ spawnen feindliche Wesen auch bei Licht, aber nie an bewohnten Orten (Abschnitt 10a). Gibt eine feindliche Art kein Licht vor, gilt an bewohnten Orten trotzdem: nur im Dunkeln.
- **Rudel:** Die Gruppengröße steht im Datapack. Rudelwesen bekommen ab „Unruhig“ einen, ab „Aufgewühlt“ zwei zusätzliche Mitglieder.
- **Despawn:** wie Vanilla-Monster, ab 32 Blöcken zufällig, ab 128 Blöcken sofort. Benannte und gezähmte Wesen despawnen nie. Ein Knochensammler mit Beute und eine Aschkrähe mit etwas im Schnabel despawnen auch nicht.
- Beim Spawn wird das `FinalizeSpawnEvent` ausgelöst, damit andere Mods eingreifen können, etwa die Apotheosis World Tiers. Der Spawner meldet die Spawns als `EVENT`, nicht als `NATURAL`. Dadurch löst Apotheosis an Spawns der Fremde keine zusätzlichen Invader-Bosse aus. Vanilla-Spawns bleiben dafür zuständig wie bisher.
- Danach werden der Ringbonus und gegebenenfalls die Elite gesetzt (Abschnitt 11).

## 10a. Ruhe für Bauende

**Grundsatz (User, 2026-12-25):** Wer nur bauen will, wird nicht durch Dinge außerhalb seiner Kontrolle zu etwas anderem gezwungen. Wer aktiv etwas ausgelöst hat (einen Drachen bestohlen, einen Fluch geweckt), spürt die Folgen auch in der Zivilisation. Zuhause zu sein ist kein Freifahrtschein.

**Was einem nach Hause folgt** (umgesetzt in 0.1.4):

| Tat | Folge zu Hause | Endet |
|---|---|---|
| Drachenhort bestohlen | Der Drache greift den Dieb an (12, Abschnitt 12) | nach 5 Minuten, über 256 Blöcke vom Hort oder mit dem Tod |
| Fremdfürsten oder Drachen verletzt | Er verfolgt den Angreifer, kommt aber ohne Gefolge | 5 Minuten nach dem letzten Treffer oder mit dem Tod |
| Zweiten Akt des Stücks gelesen | Der König kommt auch nach Hause, die Entrückung klingt nur normal ab (08) | mit dem Stück oder dem Tod |
| Junges des Schwingdrachen genommen | Die Alten verfolgen den Dieb, ein Dach rettet | nach 5 Minuten oder mit dem Tod |

- **Nur der Verursacher:** Nachbarn, Kolonisten und Tiere an bewohnten Orten sind kein Ziel und nehmen keinen Schaden, solange sie nicht selbst zuschlagen (Spieler). Blöcke bleiben heil.
- **Der Tod sühnt.** Sonst würde der Spieler am eigenen Bett immer wieder getötet.
- Ein Fürst, der ohne Ziel und ohne Groll an einem bewohnten Ort steht, zieht nach einer Minute weiter.
- Wer einem Fürsten oder einer Aberration nur begegnet und nach Hause flieht, ist dort weiterhin sicher.

Wer lieber baut als jagt, soll das in Ruhe tun können. Die Fremde eskaliert trotzdem, aber vor allem dort, wo Spieler unterwegs sind, nicht in ihrer Basis.

- **Bewohnt** ist ein Ort ab einem Zivilisationsgrad von 30 % (Startwert). Das erreicht schon ein kleines Lager mit Fackeln, Lagerfeuer, Werkbank, Ofen, Truhe, Bett und Tür (Abschnitt 8).
- An bewohnten Orten gilt:
  - **Keine Eliten.**
  - **Feindliche Wesen spawnen nur im Dunkeln**, auch auf den Stufen „Aufgewühlt“ und „Erwacht“. Wer seine Umgebung ausleuchtet, ist also wie bei Vanilla-Monstern geschützt.
  - **Die Unruhe steigt nicht** durch Kämpfen oder Abbauen, wohl aber als Folge eigener Taten (Abschnitt 7).
- **Feindliche Spawns werden mit der Zivilisation seltener:** Anteil = 1 − Grad × 1,5, mindestens 10 %. Ein kleines Lager (30 %) bekommt noch 55 % der feindlichen Spawns, ein ausgebautes Dorf oder eine Kolonie (ab 60 %) nur noch 10 %. Neutrale und passive Wesen sind davon nicht betroffen. Bewohnte Gegenden bleiben dadurch belebt, aber nicht gefährlich.
- **Höchstens 4 feindliche Wesen** gleichzeitig im Umkreis von 128 Blöcken um einen Spieler (von insgesamt 8 Wesen). Selbst auf „Erwacht“ gibt es also keine Übermacht.
- Wer jagen will, findet die Herausforderung draußen: in unbewohnten Gegenden, weiter außen und auf hohen Unruhe-Stufen.
- Unverändert gilt: Die Wanderung schreitet voran. Wer nur baut, bekommt also mit der Zeit neue, auch stärkere Wesen in der Umgebung zu sehen, meist aber neutrale und passive.

## 11. Stärke und Apotheosis

- Alle Monster im Pack skalieren mit den Apotheosis World Tiers, die Wesen der Fremde ebenso. Das geschieht über das `FinalizeSpawnEvent`.

**Welt-Stufen (umgesetzt)**
- Apotheosis kennt fünf Welt-Stufen: Haven, Frontier, Ascent, Summit, Pinnacle. Es gibt allen Monstern (jedem `Mob`) beim Betreten der Welt Rüstung, Rüstungsdurchschlag und Schadensminderung nach der Stufe des **nächsten Spielers**. Das gilt auch für die Wesen der Fremde und wird nicht doppelt gemacht. Leben und Schaden skaliert Apotheosis nicht. Das übernimmt der Mod (`Staerke.onJoin`).
- **Feindliche und neutrale Wesen** (auch Gefolge) bekommen beim ersten Betreten der Welt einen Zuschlag auf Leben und Schaden nach der Stufe des nächsten Spielers. Passive Wesen bleiben unverändert. Der Zuschlag wird im Wesen vermerkt und nie doppelt angewendet.

| Stufe | Leben | Schaden |
|---|---|---|
| Haven | +0 % | +0 % |
| Frontier | +25 % | +15 % |
| Ascent | +60 % | +35 % |
| Summit | +120 % | +70 % |
| Pinnacle | +250 % | +120 % |

- Der Ringbonus (Abschnitt 4) bleibt zusätzlich bestehen. Die Zuschläge addieren sich: Ein Dornling (12 Leben) am Beginn von Ring 4 auf Pinnacle hat 12 × (1 + 1,1 + 2,5) = 55,2 Leben.
- **Fremdfürsten** haben ein eigenes, viel härteres Profil: Vielfaches von Leben und Schaden, dazu zusätzlicher Rüstungs- und Schutzdurchschlag. Die Zahlen stehen in [02-wesen.md](02-wesen.md), Abschnitt „Fremdfürsten“.
- Config unter `weltstufen` (`aktiv`, `lebenZuschlag`, `schadenZuschlag`, `fuerstLebenFaktor`, `fuerstSchadenFaktor`, `fuerstRuestungsdurchschlag`, `fuerstSchutzdurchschlag`), je eine Liste mit fünf Werten von Haven bis Pinnacle. Alle Zahlen sind **Startwerte**.
- Ohne Apotheosis gibt es keine Welt-Stufen, und es bleibt bei den Grundwerten. Für Leben über 1024 braucht es Apothic Attributes (im Pack vorhanden), sonst deckelt Minecraft das Leben bei 1024.
- Es gilt die Stufe des nächsten Spielers beim ersten Betreten der Welt, wie bei Apotheosis. Wesen, die vor dieser Änderung entstanden sind, werden beim nächsten Laden einmal nachskaliert.
- Der eigene Ringbonus (Abschnitt 4) wird beim Spawn als Attribut-Modifikator gesetzt (+x % auf den Grundwert von Leben und Schaden), danach wird das Leben aufgefüllt.

**Eliten**
- Eliten sind **Apotheosis-Eliten**, es gibt also kein zweites, paralleles Elite-System. Elite-Wesen bekommen den Namen in Gold und die Werte aus ihrer Elite-Datei. Beim Tod geben sie die üblichen Apotheosis-Belohnungen.
- **Chance je Spawn** eines feindlichen oder neutralen Wesens: Unruhig 3 %, Aufgewühlt 6 %, Erwacht 10 %. Im Heimatland (Ring 0) die Hälfte. Darunter und an bewohnten Orten nie. Passive Wesen und das Irrlicht werden nie Elite.
- Die Elite-Dateien liegen unter `data/fremde/apothic_elites/<name>.json` im Apotheosis-Format. Darin steht `success_chance: 0`, damit Apotheosis die Wesen nicht nach eigenen Regeln zur Elite macht. Ob und wann es eine Elite gibt, würfelt der Mod. Er markiert das Wesen dann vor dem Spawnen mit den Schlüsseln, die Apotheosis selbst nutzt (`apoth.miniboss`), und Apotheosis verwandelt es.
- Es gibt **keine Code-Abhängigkeit** zu Apotheosis. Ohne Apotheosis gibt es keine Eliten, und die Elite-Dateien werden ignoriert.
- Welle 1: Alter Dornling, Glutkrähe, Sporenältester und Gierschlund. Sie haben mehr Leben (+4 bis +18), +20 bis +30 % Schaden und je eine Besonderheit (Rüstung, Fluggeschwindigkeit, Rückstoßfestigkeit, Tempo).

## 12. MineColonies

- Das Koloniegebiet ist Zivilisation (Abschnitt 8).
- Kolonisten dürfen nie dauerhaft betroffen sein. Bei Gefahr bleiben sie drinnen, wie bei schlechtem Wetter.
- Kolonie-Wachen kämpfen normal gegen feindliche Wesen.
- Fremde Wesen zerstören keine Blöcke im Koloniegebiet.

## 13. Datapack-Format

Pfad: `data/<namespace>/fremde/wesen/<name>.json`. Der Dateiname ist die ID des Wesens (z. B. `fremde:frostwolf`). Die Dateien lassen sich per KubeJS überschreiben. Ungültige Dateien werden mit einer Fehlermeldung im Log übersprungen.

```json
{
  "typ": "rudel",
  "verhalten": "feindlich",
  "heimatring": 2,
  "wanderzeit": 30,
  "grenze": 0,
  "aktiv": ["fruehling", "sommer", "herbst", "winter"],
  "biome": {
    "basis":  ["#fremde:kalt"],
    "saison": { "winter": ["#fremde:ueberall"] }
  },
  "vorstoss": {
    "saison": { "winter": 1.0, "herbst": 0.3, "sommer": -1.0 },
    "biom":   { "#fremde:schnee": 1.0 }
  },
  "spawn": { "licht": "egal", "tageszeit": "immer", "gruppe": [3, 6], "gewicht": 10 }
}
```

| Feld | Pflicht | Bedeutung |
|---|---|---|
| `wesen` | nein | Entity-Typ, der gespawnt wird. Standard: die ID der Datei |
| `typ` | ja | `rudel`, `einzel`, `gross`, `fuerst` (bestimmt die Kill-Schwelle) |
| `verhalten` | ja | `feindlich`, `neutral`, `passiv` |
| `heimatring` | ja | 0 bis 4 |
| `wanderzeit` | ja | Spieltage pro Ring, 0 = wandert nicht |
| `grenze` | nein | Innerster Ring, Standard 0, höchstens der Heimatring |
| `rueckdraengen_kills` | nein | Überschreibt die Kill-Schwelle des Typs |
| `aktiv` | nein | Jahreszeiten, in denen das Wesen spawnt (`fruehling`, `sommer`, `herbst`, `winter`). Standard: alle |
| `biome.basis` | ja, außer `orte` ist gesetzt | Liste von Biom-Tags oder Biomen |
| `biome.saison` | nein | Ersetzt die Biomliste in der genannten Jahreszeit |
| `orte` | nein | `wolken` (über der Wolkendecke, eigener Spawner, siehe 02, „Über den Wolken“), `untergrund`, `tiefer_untergrund`, `wasser` (Wasserwesen: nur im Wasser und nur dort, wo `biome.basis` passt), `himmel` (Himmelsjäger, nur über den Flugbann), `ereignis` (nur über ein Ereignis der Kryptiden, siehe 10, Abschnitt 6.3) |
| `orte_saison` | nein | Orte je Jahreszeit, z. B. `{"winter": ["untergrund"]}`. Die Liste ersetzt in dieser Jahreszeit alle Orte: Das Wesen kommt dann nur dort vor, an der Oberfläche nur, wenn `oberflaeche` in der Liste steht. Passt das Biom nicht, gelten die Orte wie bei `orte` als Sonderorte (Aschbär: im Winter nur schlafend im Untergrund, dann in jedem Biom) |
| `vorstoss.saison`, `vorstoss.biom` | nein | Vorstoß in Ringen, Plus heißt Richtung Spawn |
| `vorstoss.kataklysmus` | nein | Zusätzlicher Vorstoß in Ringen, solange ein Kataklysmus ausbricht, z. B. `{"ewiger_winter": 1.0}`. Schlüssel: `ewiger_winter`, `aschesommer`, `sturmfront`, `wucherung`, `ewige_nacht` ([04-kataklysmen.md](04-kataklysmen.md)) |
| `elite` | nein | ID der Apotheosis-Elite (z. B. `fremde:dornling`). Ohne Eintrag wird das Wesen nie Elite. Nicht erlaubt bei passiven Wesen |
| `einbruch` | nein | Macht das Wesen zu einem Wesen **außerhalb der Stufen** (Aberrationen, Jenseitige, siehe [08-aberrationen-und-jenseitige.md](08-aberrationen-und-jenseitige.md)): `{"chance": {"3": 0.005, "4": 0.01}, "ab": "unruhig"}` = Chance je Spawn-Wurf nach Ring, ab der genannten Unruhe-Stufe (Standard `unruhig`). Das Wesen kommt nie aus dem normalen Spawner, wandert nicht (`wanderzeit` 0 ist Pflicht), wird nie Elite, hat keine Varianten und zählt nicht fürs Zurückdrängen. Höchstens eines im Umkreis von 128 Blöcken um den Spieler, nie an bewohnten Orten und nie näher als 64 Blöcke daran. Nach einem Einbruch ruht die Region einen Spieltag. `heimatring` bleibt Pflicht, wirkt aber nicht |

Die Zivilisationsblöcke haben ein eigenes Format, siehe Abschnitt 8.
| `spawn.licht` | nein | `dunkel`, `hell`, `egal` (Standard) |
| `spawn.tageszeit` | nein | `tag`, `nacht`, `daemmerung` (Abend und Morgen), `immer` (Standard) |
| `spawn.gruppe` | nein | `[min, max]`, Standard `[1, 1]` |
| `spawn.gewicht` | nein | Gewicht bei der Auswahl, Standard 10 |
| `spawn.niederschlag` | nein | Faktor fürs Gewicht, solange es am Spawnort regnet oder schneit, Standard 1 (Schneegeist: 2) |

## 14. Config (Startwerte)

| Schlüssel | Startwert |
|---|---|
| `ringe.breite` | 3000 |
| `ringe.grenzen` | leer (dann gilt `ringe.breite`), sonst vier Grenzen |
| `ringe.bonusProRing` | 0,10 |
| `wanderung.haeufigkeitAbfallProRing` | 0,30 |
| `wanderung.randHaeufigkeit` | 0,03 |
| `unruhe.regionGroesseChunks` | 8 (Änderung erst nach Neustart, bestehende Werte passen danach nicht mehr zu den Orten) |
| `unruhe.punkteRudel`, `punkteEinzel`, `punkteGross` | 2 / 6 / 12 |
| `unruhe.punkteProBlock` | 0,01 |
| `unruhe.abbauMaxProMinute` | 0,25 |
| `unruhe.faktorProRing` | 0,4 / 0,6 / 0,8 / 1,0 (Ring 1 bis 4) |
| `unruhe.schonfristTage` | 1 |
| `unruhe.abklingHalbwertszeitTage` | 3 |
| `unruhe.stufen` | 10, 30, 55, 80 |
| `unruhe.anteilAngrenzend` | 0,5 (bis 0.6.0 `anteilNachbarn`, 0,25) |
| `unruhe.anteilDahinter` | 0,2 |
| `zivilisation.maxFrontBremse` | 1,5 |
| `zivilisation.punkteFuerVoll` | 60 |
| `zivilisation.kolonieBasis` | 0,5 |
| `zivilisation.kolonieProRathauslevel` | 0,1 |
| `eliten.chanceProStufe` | 0 / 0 / 0,03 / 0,06 / 0,10 |
| `eliten.faktorRing0` | 0,5 |
| `ruhe.bewohntAb` | 0,3 |
| `ruhe.feindAbschlagProGrad` | 1,5 |
| `ruhe.feindMinimum` | 0,1 |
| `ruhe.feindeJeSpieler` | 7 (bis 0.6.0 `feindeProSpieler`, 6) |
| `rueckdraengen.halbwertszeitTage` | 30 |
| `rueckdraengen.schwelleRudel` | 60 |
| `rueckdraengen.schwelleEinzel` | 30 |
| `rueckdraengen.schwelleGross` | 8 (Fremdfürsten wandern nicht, ihre Kills zählen deshalb nicht) |
| `rueckdraengen.faktorNeutralPassiv` | 2,0 |
| `kraehen.vogelscheucheRadius` | 16 |
| `kraehen.strohwaechterkopfRadius` | 48 |
| `selten.aktiv` | an |
| `selten.faktorVerborgen` | 1,0 |
| `selten.faktorLegenden` | 1,0 |
| `fuersten.aktiv` | an (aus: Fremdfürsten erscheinen nicht von selbst) |
| `fuersten.chance` | 0,05 (je Spieler und Durchgang des Spawners, wenn alle Bedingungen passen) |
| `fuersten.abklingTage` | 10 (Spieltage ohne Fürst in der Region nach einem Sieg) |
| `flugbann.aktiv` | an |
| `flugbann.gleitflug` | an (Elytra und Engelsflügel zählen als Fliegen) |
| `flugbann.dauerSekunden` | 15 |
| `flugbann.flugzeitSekunden` | 60 |
| `flugbann.jagdpauseSekunden` | 300 |
| `flugbann.bodenzeitReset` | 30 |
| `flugbann.hoechstensJaeger` | 2 |
| `ruhe.lebensweise` | an (Alltag der Wesen, [02-wesen.md](02-wesen.md), Abschnitt 1.7) |
| `bestiarium.fundAbstand` | 8 |
| `bestiarium.fundDauerTicks` | 20 (1 Sekunde) |
| `bestiarium.blickAbstand` | 24 |
| `bestiarium.beobachtenNah` | 12 |
| `bestiarium.beobachtenFernrohr` | 96 |
| `bestiarium.beobachtetAbSekunden` | 10 |
| `bestiarium.erforschtAbSekunden` | 60 |
| `bestiarium.hoechstensSekundenJeWesen` | 30 |
| `bestiarium.vertrautAbSekunden` | 600 |
| `bestiarium.koerperbauAbErlegten` | 6 / 4 / 2 / 2 (Rudel, Einzelwesen, Großwesen, Kryptiden) |
| `spawner.intervallSekunden` | 10 |
| `spawner.wesenJeSpieler` | 14 (bis 0.6.0 `wesenProSpieler`, 12) |
| `spawner.faktorJeRing` | 1 / 1,1 / 1,5 / 2,1 / 3 (Ring 0 bis 4), auf die Chance, halb so stark auf die Obergrenzen (bis 0.13.0 `faktorNachRing`, 1 / 1 / 1 / 1,2 / 1,7) |
| `spawner.belebungBeimLaden` | 0,17 |
| `spawner.heimatbiome` | an |
| `spawner.wesenWeltweit` | 160 (bis 0.6.0 `wesenGlobal`, 100) |
| `spawner.chanceNachUnruhe` | 0,35 / 0,5 / 0,7 / 0,85 / 1,0 (bis 0.6.0 `chanceJeStufe`, 0,25 / 0,4 / 0,6 / 0,75 / 0,9) |
| `spawner.abstandMin` | 24 |
| `spawner.abstandMax` | 48 |
| `nether.aktiv` | an |
| `nether.ringGrenzen` | 500, 1500, 2500, 3500 |
| `nether.wesenJeSpieler`, `feindeJeSpieler`, `wesenGesamt` | 10 / 4 / 80 |
| `nether.zivilPunkteFuerVoll` | 30 |
| `nether.kettenhundJagtNurRennende` | an |
| `nether.kraeheSuchweite` | 1 (Rasterfelder zu rund 430 Blöcken, 0 bis 3) |
| `end.aktiv` | an |
| `end.ringGrenzen` | 1000, 4000, 7000, 10000 |
| `end.wesenJeSpieler`, `feindeJeSpieler`, `wesenGesamt` | 10 / 4 / 80 |
| `end.zivilPunkteFuerVoll` | 30 |

## 15. Befehle

Alle Befehle außer `/fremde chronik` brauchen Admin-Rechte (Berechtigungsstufe 2).

| Befehl | Zweck |
|---|---|
| `/fremde chronik` | Für alle Spieler: die letzten 10 Einträge der Chronik |
| `/fremde kills <wesen> add <anzahl>` | Kills im Ring der Grundfront simulieren (Test). Zeigt Zähler, Schwelle und Front |
| `/fremde status` | Spieltag, Ring, Jahreszeit, Biom, Unruhe, Zivilisation und die Wesen am eigenen Standort mit Häufigkeit und effektiver Front. Dazu Spawner-Caps, Ruhe (bewohnt, Anteil feindlicher Spawns), Ringbonus und Elite-Chance |
| `/fremde zivilisation` | Zivilisationsgrad am Standort mit Punkten, Kategorien, Mischung und Kolonie |
| `/fremde flug` | Flugbann am eigenen Spieler: Flugzeit, Bodenzeit, Ring, freier Ort, Jagdchance, Himmelsjäger in der Nähe und laufender Bann ([06-flugbann.md](06-flugbann.md)) |
| `/fremde fuersten` | Ob am eigenen Standort ein Fremdfürst erscheinen kann, sonst der Grund. Dazu die Fürsten, die zu Biom und Jahreszeit passen |
| `/fremde fuersten bereit` | Abklingzeit der Fremdfürsten in der aktuellen Region löschen (Test) |
| `/fremde saison` | Aktuelle Jahreszeit und ihre Quelle |
| `/fremde saison set <jahreszeit\|auto>` | Jahreszeit für die Fremde erzwingen (Test). Gilt bis `auto` oder bis zum Serverneustart, Ecliptic Seasons bleibt unberührt |
| `/fremde wesen` | Alle Wesen mit Grundfront, Einwanderung und Kill-Zähler |
| `/fremde tag set <n>` | Spieltag setzen (Test) |
| `/fremde front <wesen> set <ring>` | Grundfront eines Wesens setzen |
| `/fremde unruhe` | Unruhe und Stufe der aktuellen Region, letzte Tat |
| `/fremde unruhe set <wert>` | Unruhe der aktuellen Region setzen (Test). Die Schonfrist startet neu |
| `/fremde spawn <wesen> [elite]` | Eine Gruppe des Wesens am Standort spawnen (Gruppengröße nach Datapack und Unruhe, ohne Orts- und Lichtregeln, mit Ringbonus). Mit `elite` ein einzelnes Elite-Wesen (braucht Apotheosis). Außerdem gibt es Spawn-Eier im Kreativmenü |

## 16. Offene Punkte

Für die Grundlagen ist nichts mehr offen. Alle Startwerte werden beim Testen abgestimmt.

## 17. Assets

Modelle, Texturen, Animationen und Sounds erstellt Claude.

| Asset | Format | Vorgehen |
|---|---|---|
| Modelle | GeckoLib `.geo.json` (Blockbench-kompatibel) | Aus Würfeln aufgebaut, im Vanilla-Stil, so dass sie sich später in Blockbench nachbearbeiten lassen |
| Animationen | GeckoLib `.animation.json` | Mindestens Idle, Laufen, Angriff, plus die Sonderanimationen pro Wesen (z. B. Eingraben, Verwandeln) |
| Texturen | PNG, Pixelstil passend zu Vanilla (16 px pro Block): flache Grundfarben, wenige Töne pro Material, Struktur nur über wenige zusammenhängende Flecken, Stufenverlauf und dunkle Unterkante. Kein Pixelrauschen, weil es im Spiel aus der Entfernung krisselig wirkt | Per Skript erzeugt und von Hand nachgebessert |
| Vorschau | PNG je Wesen in `bilder/modelle/`, oben rechts mit einer Spielansicht (2 Bildpunkte je Texel, etwa 20 Blöcke Entfernung) | Nach dem Modellieren gerendert (Wunsch des Users). Die Spielansicht dient zur Prüfung auf Krisseln |
| Sounds | OGG | Zuerst Vanilla-Sounds mit eigener Tonhöhe und Lautstärke über `sounds.json` (Generator `mod/werkzeuge/sounds.py`, prüft jede Datei gegen den Minecraft-Asset-Index). Eigene Aufnahmen lassen sich dort später eintragen, ohne den Code zu ändern |
| Gegenstände und Blöcke | PNG 16 × 16, gleicher flächiger Stil | Generator `mod/werkzeuge/gegenstaende.py`, Vorschau in `bilder/gegenstaende.png` |

Die Assets lassen sich jederzeit in Blockbench oder einem Grafikprogramm überarbeiten, ohne den Code zu ändern.

**Generator:** `mod/werkzeuge/modelle.py` erzeugt Modell, Animationen, Textur und Vorschaubild je Wesen. Ein erneuter Lauf überschreibt die Dateien. Wer in Blockbench nachbearbeitet, nimmt das Wesen danach aus dem Skript heraus.

## 18. Umsetzungsreihenfolge

Zuerst die Systeme (M1–M8), danach die Wesen in **Wellen von innen nach außen**: Grenzland zuerst, dann jeweils der nächste Ring.

**Systeme**

| Meilenstein | Inhalt | Abnahme |
|---|---|---|
| M1 | Projekt, Spieltag-Zähler, Ringberechnung, `/fremde status` | Status zeigt korrekten Ring und Spieltag, `/time add` ändert den Zähler nicht |
| M2 | Datapack-Loader für Wesen, Grundfront mit Wanderung | Mit `/fremde tag set` rückt die Front gemäß Wanderzeit vor, die Grenze wird eingehalten |
| M3 | Vorstoß durch Jahreszeit und Biom | Die Frostwolf-Tabelle aus Abschnitt 6 lässt sich per `/fremde status` nachvollziehen |
| M4 | Unruhe mit Anstieg, Schonfrist, Abbau und Stufen | Die Stufen steigen mit Kämpfen und fallen nach der Schonfrist |
| M5 | Zivilisation (Blöcke und MineColonies) | Die Bremse wirkt, Fackel-Spam ist gedeckelt |
| M6 | Spawner mit Caps und Rudeln | Wesen spawnen nach allen Regeln, Vanilla-Spawns bleiben unverändert |
| M7 | Zurückdrängen mit Kill-Zählern und Chronik | Die Front weicht bei Erreichen der Schwelle zurück |
| M8 | Ringbonus und Apotheosis-Anbindung | Die Werte stimmen, Eliten erscheinen ab „Unruhig“ |

M6 wird mit den ersten Wesen aus Welle 1 getestet, nicht mit Platzhaltern.

**Wellen** (Wesen siehe [02-wesen.md](02-wesen.md))

| Welle | Ring | Inhalt |
|---|---|---|
| W1 | 1 – Grenzland | Moosbock, Irrlicht, Dornling, Distelhase, Aschkrähen, Pilzling, Knochensammler. Danach M9 (Bestiarium) und M10 (seltene Arten) aus [03-bestiarium.md](03-bestiarium.md), mit den seltenen Arten des Grenzlands |
| W2 | 2 – Wildnis | Frostwolf, Sporenhirsch, Moorgänger, Glutfalter, Sandläufer, Steinschild, Rindenhüter, Uferschlinger, Lichtqualle und die neuen Ring-2-Arten aus [05-systematik.md](05-systematik.md). In vier Teilen: 2a Landwesen (fertig), 2b Trockenland und Untergrund (fertig), 2c Wasser (fertig), 2d seltene Arten der Wildnis (fertig). Dazu 2e: Windreißer und Flugbann ([06-flugbann.md](06-flugbann.md), fertig) |
| W3 | 3 – Tiefe Fremde | Hornträger, Flüsterer, Schneegeist, Weidenmutter, Tiefenschleicher, Bernsteinkäfer, Sturmfalke, Aschbär, Gezeitenschlinge und die neuen Ring-3-Arten aus [05-systematik.md](05-systematik.md), dazu der Wolkenrochen ([06-flugbann.md](06-flugbann.md)). In Teilen: 3a Landwesen (Hornträger, Aschbär, Bernsteinkäfer, Glutschakal, Glutmade; fertig), 3b Geister und Untergrund (Flüsterer, Schneegeist, Flimmergeist, Tiefenschleicher, Weidenmutter; fertig), 3c Wasser und Himmel (Gezeitenschlinge, Glimmaal, Sturmfalke, Wolkenrochen; fertig), danach die seltenen Arten |
| W4 | 4 – Das Unbekannte | Riese, Wandler, Riesenläufer, Eisweber, Wanderer der Weite, Schattenläufer, Kristallhäuter, der Firnbär aus [05-systematik.md](05-systematik.md), die Sturmschwinge ([06-flugbann.md](06-flugbann.md)), die 4 Fremdfürsten. In Teilen: 4a Landwesen (Riese, Riesenläufer, Wanderer der Weite, Firnbär; fertig), 4b Schemen und Tiefe (Wandler, Schattenläufer, Eisweber, Kristallhäuter; fertig), 4c Sturmschwinge (fertig), 4d seltene Arten (fertig), 4e Fremdfürsten (fertig) |

Jede Welle ist ein eigenes Release. Abnahme pro Wesen: Es spawnt nach seinen Regeln, Verhalten und Möglichkeit funktionieren wie in 02-wesen.md beschrieben, und Modell, Animationen und Sounds sind vorhanden.

## Nachtrag 27.12.2026 (Version 0.4.0)

- **Spawnrate:** In der Wildnis je nach Unruhe 20 bis 67 % mehr Versuche, höchstens 12 statt 8 Wesen je Spieler, davon 6 statt 4 feindliche (`ruhe.feindeProSpieler`). An bewohnten Orten gilt das 0,6-Fache der Chance und weiter höchstens 4 feindliche, damit Bauende Ruhe haben. Geänderte Einstellungen haben neue Namen, weil vorhandene Config-Dateien sonst die alten Werte behalten.
- **Schriftzug:** Wer 2 Sekunden in einem neuen Ring ist, sieht dessen Namen groß in der Bildschirmmitte, etwa 6 Sekunden lang. Derselbe Name erscheint frühestens nach einer Minute wieder, beim Einloggen gar nicht. Farbe je Ring. Abschaltbar mit `anzeige.ringSchriftzug`. Zum Ansehen: `/fremde schriftzug 0` bis `4`. Vorschau: `bilder/schriftzug.png` (`werkzeuge/schriftzug.py`).

## Nachtrag 29.12.2026 (Version 0.7.0)

Rückmeldung des Users, alle Zahlen sind Startwerte.

- **Spawnrate:** überall in der Wildnis etwas höher, je nach Unruhe 11 bis 40 % mehr Versuche. **Im Unbekannten leben die Fremden am dichtesten:** Dort kommt das 1,7-Fache dazu, und um einen Spieler dürfen 24 Wesen sein (12 davon feindlich) statt 12 (6). In Ring 3 gilt das 1,2-Fache.

| Ruhige Region | bis 0.6.0 | Ring 0 bis 2 | Ring 3 | Ring 4 |
|---|---|---|---|---|
| Versuche, die weitergehen, je Minute | 1,5 | 2,1 | 2,5 | 3,6 |

- **An bewohnten Orten** ändert sich nichts: höchstens dieselbe Chance wie bisher, 12 Wesen, 4 davon feindlich.
- **Unruhe:** Abschnitt 7. **Bestiarium:** [03-bestiarium.md](03-bestiarium.md), Abschnitt 1.4.

## Nachtrag 31.12.2026 (Version 0.14.0)

Die Tabelle von 0.7.0 gilt nicht mehr: Nach außen kommen deutlich mehr Wesen, neue Gegenden sind schon beim Laden belebt, und jede Art hält sich an ihr Lieblingsbiom ([18-nether-eigene.md](18-nether-eigene.md)).
