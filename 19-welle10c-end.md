# Welle 10c: das End

Teil 1 (0.15.0): Fundament und die fünf Arten aus Ring 1 und 2. Teil 2 (0.16.0): die fünf Arten aus Ring 3 und 4 (Abschnitte 4.6 bis 4.10). Der Letzte Erbauer steht in [20-letzter-erbauer.md](20-letzter-erbauer.md) (0.17.0). Grundlage ist [14-dimensionen.md](14-dimensionen.md), Abschnitt 4. Alle Zahlen sind Startwerte von Claude.

## 1. Ringe

Gemessen wird ab der Mitte der Dracheninsel (0, 0), nicht ab dem Weltspawn.

| Ring | Name | Distanz |
|---|---|---|
| 0 | Die Dracheninsel | 0–1.000 |
| 1 | Splitterland | 1.000–4.000 |
| 2 | Die Stille | 4.000–7.000 |
| 3 | Tiefe Leere | 7.000–10.000 |
| 4 | Das Vergessen | ab 10.000 |

- Auf der Dracheninsel leben keine Wesen der Fremde. Der Kampf gegen den Enderdrachen bleibt, wie er ist.
- Der **Flugbann gilt hier nicht**, und das Splitterland ist ohne Elytra zu schaffen.
- Die Arten wandern nicht. Der Schriftzug beim Ringwechsel hat eigene Namen und Farben.

## 2. Unruhe und Zivilisation

Beide zählen im End für sich, getrennt von Oberwelt und Nether. Voll bewohnt ist eine Gegend ab 30 Punkten, wie im Nether. Endstädte zählen nicht mit: Was zu einem Bauwerk der Welt gehört, macht niemanden zum Bewohner.

## 3. Spawnen

- **Auf den Inseln** nur auf natürlichem Endstein (`data/fremde/tags/block/endboden.json`). Auf Straßen, Plattformen und in Endstädten erscheint nie etwas.
- **In der Leere** zwischen den Inseln leben Treiber (Ort `leere`), 14 Blöcke unter bis 6 Blöcke über dem Spieler, immer zwischen Höhe 30 und 110. Nur 35 % dieser Orte zählen: Die Leere ist größer als alle Inseln zusammen, sonst nähmen ihre Bewohner den Inseln den Platz.
- Belebte Gegenden beim Laden, Lieblingsbiome und mehr Leben nach außen gelten wie im Nether ([18-nether-eigene.md](18-nether-eigene.md), Abschnitte 2 bis 4).

## 4. Die Gewandelten

Eigene Klasse im Bestiarium. Die Endenergie hat die Körper nicht umgefärbt, sondern auseinandergeschoben: Zwischen den Teilen sieht man die Leere.

| Art | Familie | Ring | Verhalten | Leben | Lieblingsbiom | Gruppe |
|---|---|---|---|---|---|---|
| **Blinkhase** | Versetzte Tiere | 1 | friedlich | 7 | Mittelland | 1–3 |
| **Chorusbock** | Versetzte Tiere | 1 | friedlich | 20 | Hochland | 3–5 |
| **Leerenqualle** | Leerentreiber | 1 | friedlich | 26 | kleine Endinseln | 1–3 |
| **Steinsetzer** | Alte Erbauer | 2 | neutral | 40 | Ödland | 1–2 |
| **Versatzwolf** | Versetzte Tiere | 2 | feindlich | 24 | Mittelland | 2–4 |
| **Leerenrochen** | Leerentreiber | 3 | friedlich | 30 | Mittelland | 1–2 |
| **Schalenwanderer** | Versetzte Tiere | 3 | neutral | 26 | Hochland | 1–3 |
| **Halbgesicht** | Alte Erbauer | 3 | neutral | 44 | Mittelland | 1 |
| **Vergessener** | Alte Erbauer | 4 | feindlich | 60 | Ödland | 1–2 |
| **Abgrundwal** | Leerentreiber | 4 | friedlich | 120 | kleine Endinseln | 1 |

### 4.1 Blinkhase

Hinterteil und Ohrspitzen schweben neben ihrer Stelle. Wer auf 8 Blöcke heranrennt oder auf 3,5 herangeht, verscheucht ihn: Er ist 4 bis 8 Blöcke weiter, ohne den Weg dazwischen zu nehmen, manchmal bis zu 15 und auf der nächsten Insel. An der alten Stelle verblasst knapp eine Sekunde lang sein **Nachbild**. Wer schleicht, darf heran. Fällt er von einer Insel, blinkt er zurück.

### 4.2 Chorusbock

Aus Rücken und Schädel wächst Chorus. Im Konzept versetzt sich beim ersten Schreck die ganze Herde. Das tut seit 0.13.0 schon der Wirrhirsch, deshalb hat der Chorusbock eine Stufe davor:

1. **Beim ersten Mal schickt er den Störenfried fort:** ein Stoß mit der Stirn in die Luft, und der andere steht 7 bis 11 Blöcke weiter, immer auf festem Boden und unverletzt. Das gilt auch für den Versatzwolf, der ihn jagt.
2. **Kommt er in den nächsten 15 Sekunden wieder, geht die Herde**, 10 bis 16 Blöcke weit.

Wer schleicht, darf heran und erntet mit der Schere 1 bis 2 Chorusknospen. Sie wachsen in knapp sieben Minuten nach.

### 4.3 Leerenqualle

Groß wie ein Boot, mit flacher Glocke. Sie treibt langsam zwischen den Inseln.

- **Landen:** kein Fallschaden, und sie wirft einen wieder hoch, 85 % der Fallhöhe und einen Dreiviertelblock dazu, höchstens 7 Blöcke. Wer schleicht, bleibt liegen.
- **Mitfahren:** Sie trägt einen mit rund 2 Blöcken je Sekunde in Blickrichtung, etwa halb so schnell wie zu Fuß, steigt vor einer Insel bis an die Kante und hält dort. Wer steil nach oben schaut, steigt.
- Sie wehrt sich nicht. Geschlagen treibt sie fünf Sekunden schneller davon.
- Auf einem Server mit `allow-flight=false` würde man auf ihr nach vier Sekunden hinausgeworfen, weil unter einem kein Block ist. Das fängt der Mod ab.

### 4.4 Steinsetzer

Der erste der drei Alten Erbauer: Kittel, Schürze, Kelle und Lot, aber Hände und Füße sind schon schwarz. Er setzt sechs Steine aufeinander, tritt zurück, und alles fällt um. **Der Turm ist nur ein Bild**, kein Block ändert sich.

- **Vier Endsteinziegel**, gereicht oder hingelegt, und der Turm steht. Er verneigt sich und schenkt etwas Altes (`gameplay/steinsetzer`): meist ein Altes Lot, Gold, Lapis, Enderperlen, Erfahrungsfläschchen, Amethyst, ein verzaubertes Buch, Diamanten oder Purpur, selten eine Schmiedevorlage.
- Danach ist er einen Spieltag lang zufrieden und nimmt nichts.
- Wer durch den Turm läuft, wirft ihn um. Böse wird er nur, wenn man ihn schlägt: 7 Schaden, eine halbe Sekunde Ausholen.

### 4.5 Versatzwolf

Drei Scheiben, die nicht in einer Linie stehen.

- **Man sieht ihn 1,2 Blöcke neben der Stelle, an der er steht**, quer zum Blick. Schatten und Trefferfläche stimmen, und unter ihm rieseln Funken, auch ohne Schatten zu sehen.
- Nach einem Treffer rückt sein Bild für **zwei Sekunden** zurecht.
- Das Rudel kreist, und **immer nur einer springt**: ducken (0,35 Sekunden, die Scheiben rücken zusammen), Satz, Biss mit 6 Schaden. Danach wartet er 1,5 bis 3 Sekunden.
- Er springt niemandem in die Leere nach.
- Jagt Blinkhasen und Chorusböcke. Elite: **Der Danebenläufer**.

### 4.6 Leerenrochen

Von oben sieht er aus wie Endstein, von unten wie Sternenhimmel. Er taucht unter den Inseln hindurch. Darunter legt er sich manchmal auf den Rücken und weidet die Unterseite ab.

Wer mit Elytren gleitet, den begleitet er bis zu 30 Sekunden lang wie ein Delfin ein Schiff, danach eine Minute lang nicht. In seinem **Sog** (bis 16 Blöcke hinter ihm) verliert man keine Höhe und wird etwas schneller. Man lenkt dabei selbst.

### 4.7 Schalenwanderer

Ein Einsiedlerkrebs in einer leeren Shulkerschale, in sieben Farben.

- **Umziehen:** Gib ihm eine Shulkerschale oder leg sie hin. Er steigt um, und zurück bleibt, was in der alten lag (`gameplay/schalenwanderer`). Danach ist er einen Spieltag lang zufrieden.
- **Tauschen:** Treffen sich zwei, tauschen sie manchmal ihre Schalen.
- **Zu:** Getroffen zieht er sich für drei Sekunden zurück. Dann kommen nur 20 % des Schadens durch, und Geschosse prallen ab. Danach zwickt er (5 Schaden).

### 4.8 Halbgesicht

Links noch Mensch, rechts schon Enderman.

- **Die menschliche Seite mag es nicht ansehen lassen.** Es dreht einem die schwarze zu. Wer trotzdem eine Sekunde lang hinsieht, hat es am Hals: Es springt hinter einen und schlägt mit 8 Schaden zu. Wer es zehn Sekunden lang nicht ansieht, den vergisst es.
- **Es klopft an Türen.** Steht in der Nähe eine geschlossene, geht es hin und klopft. Wer aufmacht, bekommt etwas geschenkt (`gameplay/halbgesicht`), höchstens einmal je Spieltag. Die Tür öffnet es nie selbst.

### 4.9 Vergessener

Länger als ein Enderman und ohne Augen. **Er hört.** Schritte, Blöcke, Türen und aufschlagende Geschosse locken ihn an, das jüngste Geräusch zählt. Wo es war, fegt er mit beiden Armen über den Boden (11 Schaden, 4 Blöcke weit, 0,7 Sekunden Ausholen). Danach bleibt er drei Sekunden stehen und lauscht, dabei klappt sein Schädel auf.

Wer schleicht, macht kein Geräusch. Ein Schneeball in die andere Richtung schickt ihn fort. Elite: **Der Lauscher**.

### 4.10 Abgrundwal

Das größte Wesen des Ends, mit einem Maul wie ein Kescher. Er zieht tief unter den Inseln dahin.

- **Auffangen:** Stürzt in 96 Blöcken Umkreis jemand in die Leere, taucht er unter ihm auf, fängt ihn und bringt ihn zur nächsten Insel, ohne Schaden. Gibt es keine, setzt er ihn dort ab, wo er zuletzt fest stand. Das hilft nur, wenn gerade ein Wal in der Nähe ist. Verlassen sollte sich niemand darauf.
- **Mitnehmen:** Auf das Abgrundhorn hin kommt er an die Kante und wartet 20 Sekunden. Mit Rechtsklick steigt man ein, und er trägt einen in Blickrichtung zur nächsten Insel, bis 128 Blöcke weit. Ist dort keine, sagt er es und setzt einen wieder ab.
- Einmal je Spieltag bleibt dem, den er trägt, etwas Abgrundtran hängen. Getötet werden muss er dafür nicht.

## 5. Materialien und Gegenstände

| Material | Von | Daraus wird | Wirkung |
|---|---|---|---|
| **Blinkfell** | Blinkhase | **Blinkpfote** (3 Blinkfell, Enderperle, Goldklumpen) | Der erste Klick lässt ein Nachbild zurück, der zweite holt dich innerhalb von 10 Sekunden dorthin zurück, aus bis zu 48 Blöcken. Alle 8 Sekunden, 64-mal |
| **Chorusknospe** | Chorusbock | **Ankerfrucht** (2 Knospen, Chorusfrucht, Goldklumpen: 2 Stück) | Essen merkt sich die Stelle für eine Minute. Wer in die Leere fällt, steht wieder dort |
| **Leerengallerte** | Leerenqualle | **Sprunggallerte** (Gallerte, Schleimball: 2 Stück) | Macht aus jedem Sturz einen Sprung, auch in der Luft. Verbraucht sich |
| **Altes Lot** | Steinsetzer, meist als Geschenk | **Alte Kelle** (Lot, 2 Eisenbarren, Holzstock) | Setzt bis zu fünf Blöcke aus der anderen Hand in einer Reihe. Jeder Block geht denselben Weg wie von Hand, Schutzgebiete gelten also |
| **Versatzzahn** | Versatzwolf | **Versatzkette** (3 Zähne, 2 Ketten, Enderperle) | Jedes fünfte Geschoss geht vorbei. Talisman oder Nebenhand |
| **Leerenhaut** | Leerenrochen | **Kantenband** (3 Leerenhaut, 2 Faden, Phantomhaut) | Wer über eine Kante rennt, läuft zwei Sekunden lang auf gleicher Höhe weiter. Talisman oder Nebenhand |
| **Schalenstück** | Schalenwanderer, auch als Geschenk | **Einsiedlerschale** (4 Schalenstücke, Kette) | Wer eine Sekunde lang still geduckt ist, nimmt 60 % weniger Schaden. Talisman oder Nebenhand |
| **Gesichtsscherbe** | Halbgesicht, auch als Geschenk | **Abgewandte Maske** (4 Scherben, Enderperle, Faden) | Endermen und Halbgesichter darf man ansehen. Talisman oder Nebenhand |
| **Hohlknochen** | Vergessener | **Vergessensstaub** (2 Hohlknochen, Amethystscherbe, Chorusfrucht: 2 Stück) | Das Werkzeug in der anderen Hand vergisst, wie oft es schon auf dem Amboss lag |
| **Abgrundtran** | Abgrundwal, auch fürs Mitfahren | **Abgrundhorn** (3 Tran, Bockshorn) | Ruft an einer Kante einen Wal aus bis zu 160 Blöcken, 48-mal |

## 6. Einstellungen

| Schlüssel | Standard |
|---|---|
| `end.aktiv` | an |
| `end.ringGrenzen` | 1000, 4000, 7000, 10000 |
| `end.wesenJeSpieler`, `feindeJeSpieler`, `wesenGesamt` | 10 / 4 / 80 |
| `end.zivilPunkteFuerVoll` | 30 |

## 7. Prüfen

- Automatisch: `EndWeltTests` (Ringe, Orte, Arten je Ring), `EndTiereTests` (Verhalten der fünf aus Ring 1 und 2), `EndAussenTests` (Ring 3 und 4), `EndschatzTests` (Gegenstände).
- **Nur im Spiel zu prüfen:** das Gefühl auf der Qualle (jeder Spieler bewegt sich selbst, der Test kann nur Tiere werfen und die Fahrt messen), das versetzte Bild des Wolfs, das Nachbild, der Turm, der Sog des Rochens, das Kantenband und die Fahrt im Walmaul. Im Testfeld gibt es keine echte Leere, deshalb prüfen die Tests Auffangen und Wegtragen nur einzeln.
- Testpläne: [testplans/fremde-welle10c.md](testplans/fremde-welle10c.md) (Ring 1 und 2), [testplans/fremde-welle10c-2.md](testplans/fremde-welle10c-2.md) (Ring 3 und 4)
- Behoben in 0.16.0: Der Steinsetzer kroch die letzten Schritte zum Bauplatz und gab oft auf.

## 8. Offene Fragen

- Passt es, dass der Chorusbock zuerst den Störenfried fortschickt und erst beim zweiten Mal die Herde geht?
- Ist ein Geschenk des Steinsetzers je Spieltag und Wesen richtig, oder zu oft?
- Ist die Qualle als Fähre schnell genug?
- Soll der Abgrundwal jeden in seiner Nähe auffangen, oder nur manchmal?
- Ist das Zurücksetzen der Ambosskosten zu stark?
