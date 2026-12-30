# Wesen der Fremde – Welle 10a: Nether, Ring 1 und 2 (Stand 2026-12-30)

**Gebaut:** Alle sieben Schritte sind umgesetzt und automatisch getestet (0.11.0), aber weder installiert noch im Spiel geprüft ([Testplan](testplans/fremde-welle10a.md)). Grundlage ist [14-dimensionen.md](14-dimensionen.md), Abschnitte 2 und 3 (vom User am 2026-12-30 angenommen). Die Einzelheiten hier sind Vorschläge, alle Zahlen **Startwerte**. Der Code wurde für diesen Plan am 2026-12-30 (Version 0.10.0) nachgesehen.

## 1. Umfang

**Zielversion 0.11.0.** Danach kann man im Nether Vorhölle und Aschenland erkunden.

| Dabei | Nicht dabei (Welle 10b) |
|---|---|
| Ringe und Schriftzüge im Nether | Arten der Tiefen Glut und der Verdammnis |
| Eigener Spawner für Höhlenwelten | Erlösen mit Seelenbalsam |
| 7 Arten mit Alltag, Klang, Beute und Bestiarium | Sündenbock |
| 7 Materialien mit je einer Verwendung | |

Bis 10b leben die sieben Arten auch in Ring 3 und 4, nach außen seltener, mit dem dortigen Stärkebonus. Leer sind diese Ringe also nicht.

## 2. Was am Mod geändert wird

| System | Heute | Neu |
|---|---|---|
| **Ringe** (`Ringe`) | Entfernung zum Weltspawn, eine Grenzliste | Jede Welt hat Mittelpunkt, Grenzen und Namen. Nether: Weltspawn geteilt durch 8, Grenzen 500, 1.500, 2.500, 3.500 |
| **Wesen-Dateien** | Kein Feld für die Welt | Neues Feld `"welt": "nether"`. Ohne Angabe gilt die Oberwelt, alle vorhandenen Dateien bleiben unverändert |
| **Front** | Wandert, wird durch Zivilisation, Jahreszeit und Biom verschoben | Im Nether immer gleich dem Heimatring. Keine Verschiebung, kein Rand nach innen, keine Einwanderung |
| **Spawner** | Läuft nur in der Oberwelt | Läuft auch im Nether, mit eigener Ortssuche (Abschnitt 3) und eigener Obergrenze |
| **Unruhe** | Werte je Region, ohne Welt | Werte je Welt und Region. Vorhandene Werte gelten als Oberwelt und bleiben erhalten |
| **Zivilisation** | Zählt nur Chunks der Oberwelt, Schlüssel ohne Welt | Zählt je Welt. Eigene Regeln für den Nether (Abschnitt 4) |
| **Kills** | Lösen Unruhe und Zurückdrängen in einem Schritt aus, nur in der Oberwelt | Getrennt: Unruhe auch im Nether, Zurückdrängen nur in der Oberwelt |
| **Schriftzug beim Ringwechsel** | Schickt nur die Ringnummer | Schickt auch die Welt. Fünf neue Namen, eigene Farben von Rußgrau bis Glutrot |
| **Alltag** (`Lebensweise`) | Ruht nach der Uhr. Im Nether steht sie still, dort schliefe nie jemand | Eigener Rhythmus (Abschnitt 3) |
| **Befehle** | `/fremde ring` und Verwandte nur in der Oberwelt | Auch im Nether, mit dem Namen der Welt |

**Kein Weg durchs Portal:** Wesen des Nethers gehen nicht durch Portale. Die der Oberwelt dürfen es weiterhin, zum Beispiel als zahme Begleiter.

Die Änderungen sind so gebaut, dass End und Himmel später nur eine weitere Welt eintragen. Mehr wird für sie jetzt nicht vorbereitet.

## 3. Spawnen und Alltag

**Ortssuche.** In der Oberwelt sucht der Spawner von oben die Oberfläche. Im Nether wäre das immer die Bedrockdecke. Deshalb neu:

1. Eine Stelle 24 bis 48 Blöcke vom Spieler entfernt wählen, wie bisher.
2. Von einer zufälligen Höhe bis 24 Blöcke über oder unter dem Spieler aus nach festem Boden mit Platz darüber suchen, immer unterhalb der Bedrockdecke.
3. **Nur natürlicher Boden** zählt: Netherrack, Nylium, Seelensand und Seelenerde, Basalt, Schwarzstein, Magma, Kies, Warzenblöcke. Auf gebautem Boden spawnt nie etwas.
4. Nicht an oder über Lava, außer bei der Schlackenkröte, die gerade ein Lavaufer braucht.

Wer auf der Netherdecke unterwegs ist, trifft keine Wesen der Fremde.

**Wie viele.** Chancen nach Unruhe wie in der Oberwelt. Im Nether ist für Minecraft immer Nacht, der Nachtzuschlag bei hoher Unruhe entfällt deshalb. Höchstens 10 Wesen in 128 Blöcken um einen Spieler, davon 4 feindliche. Höchstens 80 im ganzen Nether, sie nehmen der Oberwelt keinen Platz weg. Auf der Schwelle keines.

**Rhythmus.** Jede Herde ruht rund 5 von 20 Minuten. Der Zeitpunkt hängt vom Ort ab, an dem sie lebt, benachbarte Herden schlafen also versetzt. Eines hält Wache, wie bei den Herden der Oberwelt.

**Wer frisst wen.** Kettenhund jagt Rußbock. Schlackenkröte schnappt Rauchfalter. Pechkrähen sammeln sich, wo ein Kettenhund gejagt hat. Rauchfalter warnen vor allen.

## 4. Ruhe für Bauende im Nether

Im ersten Konzept stand, eine beleuchtete Nether-Autobahn sei automatisch ruhig. **Das stimmt mit der heutigen Rechnung nicht:** Eine Straße mit 32 Laternen in der Region kommt auf rund 6 %, nötig sind 30 %. Umgekehrt zählen Netherziegelzäune als Zäune, eine große Festung könnte deshalb als bewohnt gelten. Deshalb im Nether:

- **Gebauter Boden ist sicher** (Abschnitt 3, Punkt 3). Das schützt Straßen und Basen, ohne dass man etwas dafür tun muss. Hineinlaufen kann ein Wesen trotzdem.
- **Bewohnt** ist ein Ort schon mit halb so vielen Punkten (30 statt 60).
- **Neu zählen:** ein aktives Portal (10 Punkte) und Schienen (1 Punkt je Stück, höchstens 32 je Chunk).
- **Nicht zählen:** alles, was innerhalb der Teile eines erzeugten Bauwerks steht (Festung, Bastion), außer Portal und Schienen. Geplant war nur eine Ausnahme für Netherziegelzäune, aber die Festungen von YUNG kamen durch ihre Laternen und Truhen trotzdem auf 67 bis 86 %.
- **An bewohnten Orten** gilt sonst alles wie in der Oberwelt: keine Eliten, wenig Feindliches und das nur im Dunkeln.

| Beispiel (Region 128 × 128 Blöcke) | Grad |
|---|---|
| Portal mit 9 Lampen | 35 %, bewohnt |
| Gleis durch die Region mit 32 Lampen | 45 %, bewohnt |
| 100 Fackeln auf der Erkundung | 20 %, nicht bewohnt |
| Festungen und Bastionen | gemessen 0 bis 5 % |

## 5. Die Arten

| Art | Ring | Verhalten | Biome | Gruppe | Gewicht | Leben | Schaden | Tempo | Größe (B × H) |
|---|---|---|---|---|---|---|---|---|---|
| **Rußbock** | 1 | passiv, Herde | Netherwüste, Karmesinwald, Wirrwald | 3–5 | 10 | 16 | – | 0,23 | 0,9 × 1,6 |
| **Schlackenkröte** | 1 | neutral | Netherwüste, Basaltdeltas, nur am Lavaufer | 1–2 | 8 | 24, Rüstung 6 | 5 und Feuer | 0,18 | 1,1 × 0,8 |
| **Pechkrähe** | 1 | neutral, Schwarm | alle außer Seelensandtal | 3–5 | 7 | 8 | 2 | 0,25, fliegt | 0,5 × 0,6 |
| **Kettenhund** | 2 | feindlich, Rudel | Netherwüste, Seelensandtal, Basaltdeltas | 2–4 | 8 | 22 | 5 | 0,33 | 0,8 × 1,0 |
| **Büßer** | 2 | neutral, Zug | alle | 4–6 | 4 | 20 | – | 0,15 | 0,6 × 1,9 |
| **Klagewurz** | 2 | feindlich, sitzt fest | Seelensandtal, Karmesinwald | 1 | 7 | 26, Rüstung 2 | 4 | – | 0,9 × 1,2 |
| **Rauchfalter** | 2 | passiv, Schwarm | alle | 4–7 | 7 | 3 | – | 0,25, fliegt | 0,5 × 0,5 |

Terralith bringt keine eigenen Netherbiome mit, es bleibt bei den fünf von Minecraft. Alle Arten sind unempfindlich gegen Feuer. Ringbonus und Welt-Stufen kommen wie gewohnt dazu. Eliten gibt es von Kettenhund und Klagewurz.

### 5.1 Rußbock

*Herkunft: Moosbock.* Der bekannte Körper, aber hager, das Fell verklumpt und rußschwarz, die Hörner gesprungen, in den Rissen ein schwaches Glimmen.

- **Alltag:** Die Herde zieht umher und weidet Wurzeln, Sprossen, Pilze und Nylium ab (die Blöcke bleiben), ruht gemeinsam, eines wacht.
- **Rußwolke:** Erschrickt eines, schüttelt es sich. Für 4 Sekunden steht eine Wolke von 5 Blöcken Halbmesser in der Luft, die Herde läuft darin auseinander. Wer sie jagt, verliert sie aus den Augen, auch Kettenhunde. Der Spieler sieht schlecht hindurch, bekommt aber keinen Effekt.
- **Nutzen:** Man kann die Wolke für sich verwenden und Verfolger darin abhängen.
- **Beute:** 1–2 **Rußfell**, 1–2 **Rauchfleisch** (6 Hunger, schon gar).

### 5.2 Schlackenkröte

*Herkunft: Nebelkröte.* Breit und flach, von erkalteter Schlacke überzogen. Geschlossen sieht sie aus wie ein Haufen Magma.

- **Alltag:** Sitzt stundenlang am Ufer. Fliegt ein Rauchfalter vorbei, schnellt die Zunge heraus.
- **Erkennen:** Die Risse glühen im Takt des Atems. Ab 4 Blöcken öffnet sie die Augen.
- **Kruste:** drei Schichten, jede gibt 2 der 6 Punkte Rüstung. Ein Treffer ab 4 Schaden schlägt eine ab. An der Lava wächst alle 20 Sekunden eine nach. Man lockt sie also besser vom Ufer weg.
- **Angriff:** nur, wenn man sie schlägt oder auf sie tritt. Ein Satz nach vorn mit 5 Schaden, dazu 3 Sekunden Feuer, solange noch Kruste da ist.
- **Beute:** 1–2 **Schlackenkruste**, mit 40 % eine Magmacreme.

### 5.3 Pechkrähe

*Herkunft: Aschkrähe.* Das Gefieder klebt in Strähnen zusammen und glänzt wie Teer, die Augen sind goldgelb.

- **Alltag:** Hüpft in kleinen Gruppen herum, streitet um Funde, sitzt auf Glowstone und an den Resten einer Jagd.
- **Gold:** Hebt auf, was an Gold am Boden liegt, nie aus Truhen oder Taschen. Erlegt gibt sie es wieder her.
- **Führen:** Wirft man ihr einen **Goldklumpen** hin, fliegt sie voraus zur nächsten Festung oder Bastion und wartet, wenn man zurückbleibt. Sie bleibt nach 250 Blöcken sitzen und zeigt mit dem Schnabel weiter. Einmal je Spieler alle 10 Minuten. Kennt sie keinen Ort in der Nähe, legt sie den Klumpen wieder hin.
- **Angriff:** Schlägt man eine, wehrt sich der Schwarm für 15 Sekunden.
- **Beute:** 0–2 **Pechfeder**, mit 30 % ein Goldklumpen.

### 5.4 Kettenhund

*Herkunft: Frostwolf.* Größer als ein Wolf, das Fell versengt, um Hals und Brust glühende Ketten, die über den Boden schleifen.

- **Alltag:** Das Rudel streift umher, jagt Rußböcke und liegt danach an der Lava.
- **Ankündigung:** Das Schleifen hört man ab 24 Blöcken, immer bevor man etwas sieht.
- **Regel:** **Er jagt, was rennt.** Bemerkt das Rudel jemanden, umkreist es ihn im Abstand von 8 Blöcken. Wer steht oder geht, dem tun sie nichts, nach 30 Sekunden verlieren sie das Interesse. Wer sprintet, reitet oder zuschlägt, wird angegriffen, dann vom ganzen Rudel.
- **Entkommen:** Stehenbleiben beendet die Jagd nach 5 Sekunden, falls man nicht selbst zugeschlagen hat. Eine Rußwolke beendet sie sofort.
- **Kettenzug:** alle 8 Sekunden wirft er die Kette und zieht das Ziel 3 Blöcke heran. Er holt 0,6 Sekunden sichtbar aus. Nie, wenn dabei Lava oder ein Abgrund im Weg liegt.
- **Beute:** 1–2 **Kettenglied**, 0–2 Knochen. **Elite:** Leithund.

### 5.5 Büßer

*Herkunft: unbekannt.* Schmale, verhüllte Gestalten, das Gesicht im Schatten der Kapuze, jede trägt einen Stein vor der Brust.

- **Alltag:** Sie gehen hintereinander, langsam, ohne sich umzusehen. Gelegentlich hält der Zug, und einer nimmt dem anderen den Stein ab.
- **Mitgehen:** Wer im Abstand von höchstens 6 Blöcken **schleichend** mitgeht, den führen sie an einen vergessenen Ort, 45 bis 75 Blöcke weit, etwa eine Minute. Dort legen sie die Steine nieder und knien. Es bleibt ein **Büßermal**, ein kleiner Steinhaufen mit einem Fund darin.
- **Büßermal:** steht nur auf natürlichem Boden und nie an bewohnten Orten. Geleert oder nach 5 Minuten zerfällt es. Je Spieler höchstens einmal je Spieltag. Fund: Gold, Glowstone, Quarz, manchmal eine alte Rüstung, immer ein **Bußstein**.
- **Wer einen schlägt:** Sie wehren sich nicht. Der Getroffene legt dem Angreifer seinen Stein auf: eine Minute lang kein Sprinten und langsamer. Im Aschenland mit Kettenhunden ist das eine Strafe, die man sich selbst eingebrockt hat.
- **Beute:** keine, nur der Stein fällt zu Boden und zerbricht.

### 5.6 Klagewurz

*Herkunft: Dornling.* Ein Büschel grauer Wurzeln, das halb im Seelensand steckt. Oben eine Blüte, die wie ein offener Mund geformt ist.

- **Alltag:** Wiegt sich langsam. Ist niemand da, zieht sie die Blüte ein und schläft.
- **Rufen:** Aus 16 bis 24 Blöcken hört man Schaf, Kuh, Schwein oder Dorfbewohner. **Das ist der Hinweis:** Im Nether gibt es keins davon.
- **Fangen:** Kommt jemand auf 3,5 Blöcke heran, leuchten 2 Sekunden lang Wurzeln im Boden auf. Wer dann noch dort steht, wird 3 Sekunden festgehalten und geschlagen.
- **Loskommen:** Ein Treffer auf die Pflanze oder eine Schere in der Hand löst den Griff sofort. Zwischen zwei Griffen vergehen 6 Sekunden.
- **Beute:** 1–2 **Klagewurzel**, manchmal Seelensand. **Elite:** Alte Klagewurz. Nie zwei näher als 24 Blöcke beieinander.

### 5.7 Rauchfalter

*Herkunft: Glutfalter.* Flügel wie dünner Rauch, die an den Rändern ausfransen, ein Körper wie ein erloschener Docht.

- **Alltag:** Der Schwarm tanzt um Glowstone, Pilzlichter und Laternen. Trägt jemand eine Fackel oder Laterne in der Hand, begleiten ihn einige.
- **Warnen:** Nähert sich etwas Feindliches auf 20 Blöcke, erstarrt der Schwarm eine Sekunde und stiebt dann in die Gegenrichtung davon. Vor Spielern weicht er nur ruhig aus. Der Unterschied ist die Botschaft.
- **Beute:** mit 50 % ein **Rauchstaub**.

### 5.8 Beim Bau festgelegt (Startwerte)

- **Rhythmus:** Ohne Tag und Nacht ruht jede Gegend (128 × 128 Blöcke) zu ihrer eigenen Zeit, 5 Minuten je Spieltag von 20 Minuten. Wer zu einer Herde stößt, übernimmt ihren Rhythmus. Kettenhunde suchen dafür einen Platz an der Lava.
- **Rußbock:** Weidet auch Netherrack, sonst fände er in der Netherwüste nichts. Erschrickt, wenn man ihn schlägt, jagt oder näher als 6 Blöcke an ihm vorbeisprintet. Danach hat die Herde 20 Sekunden keinen Ruß. Nur jede zweite Jagd der Kettenhunde bemerkt er rechtzeitig, sonst würden die Rudel nie satt.
- **Rußwolke:** Bosse lassen sich nicht täuschen.
- **Kettenhund:** Ein kurzer Sprint zählt noch nicht, erst nach etwa 0,75 Sekunden greift das Rudel an. Steht der Gejagte 1 Sekunde, beißen sie nicht mehr und kreisen nur noch, nach 5 Sekunden ist die Jagd vorbei. Danach beachtet das Rudel eine Minute lang niemanden. Auch wer gleitet oder fährt, gilt als rennend.
- **Kettenzug:** Geprüft wird ein Block mehr, als er zieht, in voller Breite. Lava, Feuer, Magma oder eine Lücke von mehr als 3 Blöcken Tiefe: Er wirft nicht. Im Rudel werfen nie zwei gleichzeitig.
- **Kleine Rezepte zusätzlich:** 2 Kettenglieder ergeben eine Kette, 1 Rußfell ergibt 2 schwarzen Farbstoff.
- **Schlackenkröte:** Weggelockt kriecht sie an die Lava zurück. Ihr Satz trifft höchstens einmal, davor duckt sie sich sichtbar.
- **Klagewurz:** Im Griff schlägt sie zweimal zu. An bewohnten Orten greift sie niemanden.
- **Rauchfalter:** Als feindlich gilt auch, was hinter einer Wand steht. Ruhige Zombifizierte Piglins und Endermen zählen erst, wenn sie jemanden angreifen. Nach einer Flucht erschrickt der Schwarm 10 Sekunden lang nicht wieder. Zwei von drei begleiten einen Lichtträger.
- **Pechkrähe:** Sie rechnet das Ziel allein aus dem Weltsamen aus und lädt dafür keine Chunks. Bei 40 Blöcken Abstand ist sie fertig. Bleibt man eine Minute zurück, bricht sie ab. Einen Klumpen, der gerade nichts bewirkt, lässt sie liegen.
- **Büßer:** Nach 3 Sekunden schleichend im Zug führen sie. Der Weg endet nach 45 Blöcken Luftlinie, 75 gelaufenen Blöcken oder spätestens nach 100 Sekunden. Einer von vier geht ohne Stein. Nur wo der Boden natürlich und der Ort unbewohnt ist, bleibt ein Mal. Die Last bremst um 15 %.
- **Eliten:** Leithund (12 bis 18 Leben mehr, 30 % mehr Schaden, 10 % schneller) und Alte Klagewurz (15 bis 25 Leben mehr, 4 Rüstung), nur im Nether.
- **Krustenschild:** nur gegen Nahkampf, Haltbarkeit 380, flicken mit Schlackenkruste.
- **Pechpfeil:** bremst um 90 %, wirkt nicht auf Bosse, fliegt wie ein gewöhnlicher Pfeil.
- **Kettenleine:** Ab 7 Blöcken zieht sie das Tier heran. Kommt es gar nicht hinterher, wird es zu seinem Führer geholt. Am Zaun, beim Abnehmen und beim Tod verhält sie sich wie jede Leine und fällt selbst zu Boden.
- **Wurzelpfeife:** 96 Rufe, flicken mit Klagewurzel. Wer gelockt ist, wehrt sich trotzdem, wenn man ihn schlägt.
- **Falterlaterne:** ruhig 15, flackernd 12 bis 10. Sie bleibt also hell genug, dass in ihrer Nähe nichts spawnt.
- **Bußstein:** Gleiten und Fahren sind ebenfalls geschützt. Ein Stein reicht für immer.

## 6. Materialien

Jedes Material hat eine Verwendung, wie es der vorhandene Test verlangt. Keins davon ist eine stärkere Waffe oder Rüstung.

| Material | Daraus wird | Wirkung |
|---|---|---|
| **Rußfell** | **Aschentreter** (Lederstiefel und 4 Rußfell) | Magmablöcke und Lagerfeuer verbrennen einen nicht |
| **Schlackenkruste** | **Krustenschild** (Schild und 3 Krusten), dazu Brennstoff für 12 Schmelzvorgänge | Wer in den erhobenen Schild schlägt, brennt 2 Sekunden |
| **Pechfeder** | **Pechpfeil** (4 Stück aus Feder, Stock, Feuerstein) | Das Ziel klebt 3 Sekunden fest und ist sehr langsam. Kein Mehrschaden |
| **Kettenglied** | **Kettenleine** (4 Glieder und Leine) | Reißt nicht, auch nicht im Galopp |
| **Bußstein** | wird selbst getragen (Nebenhand oder Talisman) | Kettenhunde beachten den Träger nicht, wenn er rennt. Wer sie schlägt, verliert den Schutz für diesen Kampf |
| **Klagewurzel** | **Wurzelpfeife** (Wurzel, 2 Stöcke) | Ruft an der angesehenen Stelle bis 16 Blöcke entfernt. Feindliche in der Nähe gehen 6 Sekunden lang dorthin. Alle 30 Sekunden, nicht bei Bossen |
| **Rauchstaub** | **Falterlaterne** (Laterne und 2 Rauchstaub) | Eine Laterne für zu Hause. Sie wird dunkler und flackert, wenn etwas Feindliches in 16 Blöcken ist |

Ab Welle 10b kommt für Bußstein und Pechfeder der Seelenbalsam dazu.

## 7. Bestiarium

- **Neue Klasse „Verfluchte“** am Ende des Buchs. Sie erscheint wie jede Familie erst, wenn man ein Mitglied entdeckt hat. Ein eigenes Kapitelsystem braucht es nicht.
- **Vier Familien:** Gefallene Tiere (Rußbock, Schlackenkröte, Kettenhund), Rußgefieder (Pechkrähe, Rauchfalter), Schuldträger (Büßer), Wurzelwerk der Tiefe (Klagewurz).
- **Herkunft:** eine neue Zeile auf der Seite, zum Beispiel „Stammt ab von: Moosbock“. Sie erscheint, wenn man beide Arten beobachtet hat. Gespeichert wird das im Feld `herkunft` der Wesen-Datei.
- **Ringe:** Auf den Seiten steht „Vorhölle“ statt „Ring 1“.
- Zeichnungen, Randnotizen und Texte für alle sieben, dazu Belohnungen für vollständige Familien erst mit 10b, wenn die Familien vollständig sind.

## 8. Reihenfolge

Nach jedem Schritt laufen die Tests. Erst wenn die Oberwelt nachweislich unverändert ist, kommen Wesen dazu.

| Schritt | Inhalt | Fertig, wenn |
|---|---|---|
| 1 | Ringe, Feld `welt`, Front, Unruhe und Zivilisation je Welt, Schriftzug, Befehle | alle vorhandenen Tests grün, ein alter Spielstand lädt mit seiner Unruhe |
| 2 | Ortssuche, Spawner im Nether, Regeln für Bauende, Messung in einem echt erzeugten Nether | Messwerte aus Abschnitt 9 stimmen |
| 3 | Rußbock und Kettenhund, Rhythmus ohne Tag und Nacht | Jagd, Rußwolke und die Regel „jagt, was rennt“. **Gebaut am 2026-12-30** |
| 4 | Schlackenkröte, Klagewurz, Rauchfalter | **Gebaut am 2026-12-30** |
| 5 | Pechkrähe und Büßer mit Büßermal | Führen und Mitgehen in echtem Gelände. **Gebaut am 2026-12-30,** in echtem Gelände noch nicht geprüft |
| 6 | Materialien, Rezepte, Herkunft im Bestiarium, Eliten | Prüfung auf Lücken ohne Befund. **Gebaut am 2026-12-30** |
| 7 | Doku, Testplan, voller Lauf aller Testreihen | Jar 0.11.0 liegt bereit, installiert wird erst auf dein Wort. **Erledigt am 2026-12-30** |

Nach Schritt 3 zeige ich Bilder von Modell und Bewegungen, bevor die übrigen fünf entstehen. Dann lässt sich der Stil noch ohne viel Verlust ändern.

## 9. Prüfen

**Automatisch,** etwa 40 neue Tests in vier Gruppen: Ringe und Daten je Welt, Spawnregeln, Verhalten je Art, Gegenstände. Besonders wichtig sind die Zusagen an die Spieler:

- Auf der Schwelle, auf gebautem Boden und auf der Netherdecke spawnt nichts.
- Wesen der Oberwelt kommen nicht im Nether vor und umgekehrt.
- Kettenhunde greifen niemanden an, der nur geht oder steht.
- Der Kettenzug zieht niemanden in Lava.
- Alte Unruhewerte bleiben nach dem Update erhalten.

**Gemessen** in einem echt erzeugten Nether, einmal vor Schritt 3:

| Was | Ziel |
|---|---|
| Anteil der Versuche, die in 6 Anläufen einen Platz finden | über 60 % in jedem Biom. **Gemessen: 88 bis 100 %** |
| Zivilisationsgrad von je 5 Festungen und Bastionen | unter 30 %. **Gemessen: 0 bis 5 %** |
| Dauer der Suche nach der nächsten Festung oder Bastion | unter 50 ms, sonst wird die Suche verteilt oder verkleinert. **Gemessen: 0,1 bis 1,5 ms.** Die Pechkrähe rechnet nur, wo ein Bauwerk stehen müsste, und lädt keine Chunks |

**Im Spiel** durch dich: Testplan `fremde-welle10a.md` zu Stimmung, Klang, Fairness des Kettenhunds und Tempo der Büßer.

## 10. Einstellungen

| Schlüssel | Startwert |
|---|---|
| `nether.aktiv` | true |
| `nether.ringGrenzen` | 500, 1500, 2500, 3500 |
| `nether.wesenJeSpieler`, `nether.feindeJeSpieler`, `nether.wesenGesamt` | 10, 4, 80 |
| `nether.zivilPunkteFuerVoll` | 30 |
| `nether.kettenhundJagtNurRennende` | true |
| `nether.kraeheSuchweite` | 1 Rasterfeld von Minecraft, rund 430 Blöcke |

## 11. Risiken

1. **Festungssuche:** Minecraft kann dafür Chunks vorbereiten, und das kann kurz ruckeln. Deshalb die kleine Suchweite, ein Gedächtnis je Region und die Messung in Schritt 2.
2. **YUNG's Better Nether Fortresses** ersetzt die Festungen durch eigene. Die Pechkrähe sucht deshalb über eine Liste, in der beide stehen.
3. **Wegfindung** zwischen Lavaseen und Abgründen ist im Nether schwieriger. Am empfindlichsten sind die Büßer. Finden sie keinen Weg, legen sie die Steine dort nieder, wo sie gerade sind.
4. **Schon erkundeter Nether** ist kein Problem, es werden keine Bauwerke erzeugt.
5. **Server und alle Mitspieler** brauchen dieselbe neue Version.

## 12. Entschieden (User, 2026-12-30): Ja zu allen Vorschlägen

| Nr. | Frage | Vorschlag |
|---|---|---|
| 1 | Kettenhund: sicher, wer nur geht oder steht? | Ja. Er ist dann furchteinflößend, aber lesbar |
| 2 | Büßer: Strafe von einer Minute ohne Sprinten, wenn man einen schlägt? | Ja |
| 3 | Gefallen die sieben Gegenstände aus Abschnitt 6? | Wie beschrieben |
