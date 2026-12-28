# Wesen der Fremde – Kryptiden (Entwurf, Stand 2026-12-17)

Eine neue Klasse aus Sagen und Volksglauben: Wesen, von denen keiner sicher weiß, ob es sie gibt. Anders als Aberrationen und Jenseitige ([08-aberrationen-und-jenseitige.md](08-aberrationen-und-jenseitige.md)) leben sie **in den Ringen** wie gewöhnliche Wesen, sind aber scheu und selten. Bestätigt (User, 2026-12-17): die Auswahl der 15 Arten und 3 seltenen Varianten, die gemeinsame Mechanik mit Spuren und Fernrohr. Alle Zahlen sind **Startwerte**. Umsetzung in Welle 6 (Abschnitt 6). **Welle 6a ist im Mod** (Stand 2026-12-18, Abschnitt 6.1).

Quellen der Vorbilder: Sagen aus Bayern, Österreich und den Alpen (Schratzel, Tatzelwurm, Wolpertinger), aus dem Erzgebirge und Sachsen (Holzweibel, Wilder Jäger, Hemann, Bergmönch, Hüttenmops; vor allem Köhler, *Sagenbuch des Erzgebirges*, 1886), dem Riesengebirge (Rübezahl) sowie bekannte Kryptiden aus aller Welt unter eigenem Namen (Bigfoot, Nessie, Mothman, Black Shuck, Squonk, Chupacabra, Brockengespenst).

## 1. Klasse und Familien

Klasse **Kryptiden** (*Cryptozoa*). Legende wie in [05-systematik.md](05-systematik.md): (S) selten, (L) legendär, Zahl = Heimatring.

| Familie | Fachname | Arten |
|---|---|---|
| **Schrate** | *Satyridae silvestres* | Waldschrat 2, Schneeschrat 2 (S), Bilwis 1 |
| **Wichtel** | *Homunculidae* | Schratzel 1, Holzweibel 1, Klagling 2, Gnom 0 |
| **Mischwesen** | *Chimaeridae minores* | Wolpertinger 1, Elwetritsch 1 (S), Rasselbock 2 |
| **Ungetüme** | *Monstra* | Tatzelwurm 3, Ziegensauger 3, Seehals 2, Basilisk 3 |
| **Vorboten** | *Portentidae* | Rotauge 2, Schwarzer Hund 1, Hüttenmops 1 (S), Brockengespenst 3 |
| **Waldspuk** | *Larvae silvestres* | Hemann 2, Wilder Jäger 2, Buschgroßmutter 2 |
| **Berggeister** | *Genii montium* | Bergmönch 3 (L), Rübezahl 4 (L), Gütel 2 (S) |
| **Feenvolk** | *Alfidae* | Fee 1, Mahr 1, Klabautermann 1 |

Im Buch stehen die Familien zwischen den Schemen und den Aberrationen.

## 2. Gemeinsame Regeln

| Regel | Festlegung (Startwerte) |
|---|---|
| **Scheu** | Schaut ein Spieler ein Kryptid aus weniger als **16 Blöcken** an, flieht es. Ist danach 10 Sekunden lang kein Spieler in 24 Blöcken (auch nicht hinter einer Wand) und sieht auch von weiter weg keiner hin (bis 96 Blöcke, mit bloßem Auge oder Fernrohr), verschwindet es. Ausnahmen: die feindlichen Ungetüme (Tatzelwurm, Ziegensauger), der Wilde Jäger und die Berggeister. |
| **Fernrohr** | Wer ein Kryptid durch das Fernrohr bis **96 Blöcke** weit **3 Sekunden** lang ansieht, hat es *beobachtet* (Bestiarium Stufe 2). Durch das Fernrohr gesehen flieht es nicht. Die gewöhnliche Sichtung aus der Nähe zählt wie bei allen Wesen. |
| **Spuren** | Kryptiden, die laufen, hinterlassen alle 10 Sekunden einen Abdruck auf Gras, Erde, Sand, Schnee, Moos, Podsol oder Schlamm (höchstens einer je 4 Blöcke). Drei Formen: großer Fuß (Schrate), kleiner Fuß (Wichtel), Pfote (Mischwesen, Hunde). Ein Abdruck vergeht nach **einem Spieltag**. Rechtsklick auf einen Abdruck: Die Art gilt als *gesichtet*. Abdrücke haben keine Kollision und lassen sich mit der Hand entfernen. |
| **Ruhe für Bauende** | Kryptiden spawnen nie an bewohnten Orten (ab 30 % Zivilisation) und legen dort keine Spuren. Die Gaben der Wichtel und der Berggeister wirken auch dort. |
| **Selten** | Spawn-Gewicht 2 bis 4 (gewöhnliche Wesen 8 bis 12), meist einzeln. Keine Eliten. |
| **Bestiarium** | Eigene Klasse, Familien wie alle anderen. Fangen (Wolpertinger, Klagling) zählt wie Zähmen als *erforscht*. |

## 3. Arten

### 3.1 Schrate

**Waldschrat** (Bigfoot; Schrat aus deutschen Sagen) · neutral · Ring 2, Wanderzeit 37 · Wald, Taiga, Altwald, Dunkelwald · immer, einzeln, Gewicht 3
- Groß (1,0 × 2,6), zottig braun, lange Arme. 60 Leben, Schlag 8, Tempo 0,3.
- Flieht. Wer ihm nachsetzt (näher als 12 Blöcke, nachdem er geflohen ist), wird mit Ästen beworfen (3 Schaden, alle 2 Sekunden, nach 9 Ticks Ausholen). Wird er getroffen oder steht ein Spieler näher als 3 Blöcke, schlägt er zu.
- Drops: Schrathaar 1–2 (wird zu 2 Faden, Zutat für den Fangsack), Stöcke.
- **Schneeschrat** (S, Variante, 8 %, ganzjährig): weiß, sonst gleich.

**Bilwis** (Kornschrat aus Bayern und Franken, 2026-12-21) · neutral · Ring 1, Wanderzeit 30 · Ebene, Savanne · Nacht, einzeln, Gewicht 3
- Gebaut wie der Waldschrat, aber klein (0,6 × 1,6), strohfarben, Ähren im Haar, eine Sichel an jedem großen Zeh. 30 Leben, Sichelschlag 4, Tempo 0,32.
- Flieht. Wer ihn angreift, dem schlägt er mit den Sicheln zurück.
- **Bilwisschnitt:** Alle 80 bis 160 Sekunden läuft er 8 bis 16 Schritte schnurgerade und mäht dabei Gras und Farn, nie Getreide und keine Blumen. Nicht an bewohnten Orten, nur mit `mobGriefing`.
- Er schneidet in die Richtung mit dem meisten Gras und hört an einem Hindernis auf (2026-12-23).
- Drops: Schrathaar 0–1, Weizen 1–2.

### 3.2 Wichtel

**Schratzel** (Schratzl, Schrazel aus Bayern und Österreich) · passiv · Ring 1, Wanderzeit 30 · Wald, Ebene, Berge, Untergrund · dunkel, 1–2, Gewicht 2, dazu im Erdstall
- Klein (0,5 × 0,8), grau und vermummt, das Gesicht kaum zu sehen. 10 Leben, Tempo 0,3.
- **Erdstall** (neue Weltstruktur, Startwert etwa einer je 20 × 20 Chunks in Wald, Ebene und Bergen): 4 bis 8 Blöcke unter der Oberfläche, Gänge 1 breit und 2 hoch, 12 bis 24 Blöcke lang, mit Knicken, einer Sitznische und 2 bis 3 **Lichtnischen**. Ein enger Einstieg führt nach oben. Beim Entstehen sitzen 2–3 Schratzeln darin.
- **Gaben:** Wer Brot in eine Lichtnische legt und sich entfernt (kein Spieler näher als 8 Blöcke), findet beim nächsten Tageswechsel eine Gegengabe darin: Feuerstein, rohes Eisen oder Kupfer, Goldklumpen, selten ein Smaragd. Eine Gabe je Nische und Tag. Ein zweites Brot am selben Tag nimmt die Nische nicht an.
- **Gunst:** Drei Gaben in sieben Spieltagen geben der Nische Gunst. Solange sie gilt, gehen Feuer im Umkreis von **24 Blöcken** um die Nische nach 2 Sekunden aus (Sage von Eschlkam).
- **Zorn:** Wer einen Schratzel tötet oder eine Lichtnische abbaut, ist einen Spieltag lang *verlegt*: Alle 3 Minuten tauschen zwei Gegenstände im Inventar den Platz. Harmlos, aber lästig.
- **Totenwache:** Stirbt ein Spieler (Oberwelt, Ring 1 bis 4, nicht an bewohnten Orten), sitzen in der folgenden Nacht 2–3 Schratzeln still an der Stelle, sobald ein Spieler auf 48 Blöcke herankommt. Bei Tagesanbruch sind sie fort. Totenwachen fliehen nicht. Mehrere Tode in 8 Blöcken Umkreis ergeben nur eine Wache (Startwert).
- Drops: Faden 0–1. Keine eigenen Materialien.

**Holzweibel** (Holzweibel, Moos- und Buschweibchen aus dem Erzgebirge) · passiv · Ring 1, Wanderzeit 25 · Wald, Altwald, Dunkelwald · Tag, einzeln, Gewicht 3
- Klein (0,5 × 0,9), moosgrün und rindenbraun, Körbchen auf dem Rücken. 12 Leben, Tempo 0,28.
- **Späne:** Wer sich schleichend auf 4 Blöcke nähert, ohne sie angegriffen zu haben, bekommt 2 Holzspäne (einmal je Spieler und Spieltag). Beim nächsten Tageswechsel wird jeder Span im Inventar zu 2–4 Goldklumpen. Weggeworfene Späne bleiben Späne.
- **Kreuzstumpf:** Rechtsklick mit der Axt auf die Oberseite eines Stamms, über dem nichts ist und der auf Erde steht, haut drei Kreuze hinein. Im Umkreis von 16 Blöcken fliehen Holzweibel nicht. Seit Welle 6b schützt er sie und die Spieler dort vor dem Wilden Jäger.
- Drops: Stöcke, Moos.

**Klagling** (Squonk) · passiv · Ring 2, Wanderzeit 30 · Taiga, Dunkelwald · Dämmerung und Nacht, einzeln, Gewicht 3
- Klein und unförmig (0,7 × 0,8), faltige, warzige graurosa Haut, immer verweint. 8 Leben, Tempo 0,18. Man hört ihn schluchzen.
- **Fang:** Rechtsklick mit einer Glasflasche aus nächster Nähe: Er zerfließt, und in der Flasche sind **Klagtränen**. Wird er getötet, zerfließt er ebenfalls, ohne Drop.
- **Klagtränen:** Trinken entfernt Blindheit, Dunkelheit und Übelkeit („wer sie getrunken hat, sieht klar“).

### 3.3 Mischwesen

**Wolpertinger** (Bayern) · passiv · Ring 1, Wanderzeit 20 · Wald, Altwald, Ebene · Nacht, einzeln, Gewicht 3
- Hase mit Rehgeweih, Entenflügeln und Fangzähnen (0,6 × 0,7). 8 Leben, Tempo 0,4. Flieht mit Gleitsprüngen.
- **Fang (Elwetritschenjagd):** Wer eine Laterne in der Nebenhand hält, lockt ihn an. Rechtsklick mit dem **Fangsack** fängt ihn. Ein voller Sack lässt ihn mit Rechtsklick wieder frei; ein Freigelassener bleibt zahm in der Nähe, folgt nicht und bringt einmal je Spieltag eine Kleinigkeit (Abschnitt 6.2).
- Fangsack: 5 Leder, 1 Faden (oder Schrathaar), 2 Stöcke.
- Drops: Kaninchenfell, Feder.
- **Elwetritsch** (S, 10 %, Pfalz): Vogel mit Geweih und Schuppen, sonst gleich.

**Rasselbock** (Thüringen, 2026-12-21) · passiv · Ring 2, Wanderzeit 22 · Wald, Taiga, Berge · Nacht, einzeln, Gewicht 3
- Gebaut wie der Wolpertinger, aber ohne Flügel und Fänge: ein großer graubrauner Feldhase mit kräftigem, verzweigtem Rehgeweih (0,6 × 0,8). 10 Leben, Tempo 0,42. Gleitet nicht.
- **Fang** wie beim Wolpertinger: Laterne lockt, der Fangsack fängt, ein Freigelassener bringt einmal je Spieltag einen Fund.
- **Geweihabwurf:** Im Frühling wirft er sein Geweih ab (höchstens alle 20 Spieltage), ohne Jahreszeiten-Mod alle 8 Spieltage. Das **Rasselbockgeweih** gibt 6 Knochenmehl.
- Drops: Kaninchenfell, rohes Kaninchen 0–1.

### 3.4 Ungetüme (Welle 6c)

**Tatzelwurm** (Alpen) · feindlich · Ring 3 · Berge, Höhleneingänge · immer, einzeln, Gewicht 3
- Wurm mit Katzenkopf und zwei Vorderbeinen (0,8 × 0,8, 2,5 lang). 40 Leben, Biss 7. Lauert in Felsspalten, springt bis 8 Blöcke weit, Gifthauch (Gift II, 4 Sekunden, Kegel 4 Blöcke) alle 8 Sekunden.
- Drops: Tatzelwurmschuppe (Braustoff für Theriak, Abschnitt 6.4).

**Ziegensauger** (Chupacabra) · feindlich · Ring 3 · Savanne, Tafelberge · Nacht, einzeln, Gewicht 2
- Hager, stachliger Rücken, große Augen (0,8 × 1,2). 35 Leben, Biss 6 mit Schwäche. Saugt wilde Herden aus: Ein getötetes Tier bleibt als blutleerer Kadaver (Zierblock, vergeht nach einem Tag) und ist eine Spur. Greift Spieler an, die allein sind (kein anderer Spieler auf 32 Blöcke).

**Seehals** (Nessie) · passiv · Ring 2 · große Seen und breite Flüsse (Wasserfläche ab 20 × 20) · Dämmerung, einzeln, Gewicht 2
- Langer Hals über dem Wasser, Körper darunter (2,5 × 4 über Wasser). 120 Leben. Taucht ab, sobald ein Spieler oder Boot auf 32 Blöcke herankommt. Sichtung nur aus der Ferne oder mit dem Fernrohr.

**Basilisk** (Wien) · feindlich · Ring 3 · in Höhlen · im Mod seit 2026-12-23, alle Werte in [12-drachen.md](12-drachen.md), Abschnitt 6.

### 3.5 Vorboten (Welle 6b)

**Rotauge** (Mothman) · passiv · Ring 2–4 · nachts hoch auf Bäumen und Türmen · Gewicht 2
- Groß, grau, Mottenflügel, rote Augen. Erscheint in den ein bis zwei Nächten vor einem Vorstoß oder einem Fremdfürsten im Umkreis von 128 Blöcken. Fliegt davon, wenn man sich nähert. Wer ihn 5 Sekunden ansieht, bekommt 6 Sekunden Übelkeit.

**Schwarzer Hund** (Black Shuck, Kirchhofhund) · passiv · Ring 1 · Wege, Ebene, Wald · Nacht, einzeln, Gewicht 3
- Groß und schwarz, glühende Augen. Folgt einsamen Spielern auf 8–16 Blöcke. Feindliche Wesen der Fremde in 12 Blöcken um den Spieler fliehen vor ihm. Bei Tagesanbruch verschwindet er. Wer ihn angreift, hat einen Spieltag lang Pech.
- **Hüttenmops** (S, 10 %, Erzgebirge): schwarzer Pudel mit feurigen Augen. Heult, bevor im Umkreis von 32 Blöcken ein Feuer entsteht (Blitz, Lava). Startwert: heult bei Gewitter, bevor ein Blitz einschlägt.

**Brockengespenst** (Harz, Grauer Mann vom Ben Macdhui) · passiv · Ring 3 · Gipfel über Höhe 120 bei Regen oder Nebel · Gewicht 2
- Riesige graue Gestalt im Nebel (8 Blöcke hoch, durchscheinend), nicht greifbar. Man hört schwere Schritte hinter sich. Kommt man näher als 24 Blöcke, löst es sich auf.

### 3.6 Waldspuk (Welle 6b)

**Hemann** (Erzgebirge) · neutral · Ring 2 · Wald · Nacht, einzeln, Gewicht 3
- Grau gekleidet, unsichtbar bis zum Sprung. Man hört „He he, hu hu!“. Wer dem Ruf auf 6 Blöcke nachgeht, dem springt er auf den Rücken: Langsamkeit II und Hunger, bis der Spieler an einer Lichtquelle (Blocklicht ab 12) oder in einem Haus steht. Danach ist er fort.

**Wilder Jäger** (Wilde Jagd, wütendes Heer) · feindlich, Ereignis · Ring 2 · Wald · Nacht, selten
- Ein Reiter mit 4–6 Geisterhunden braust in gerader Linie 200 Blöcke durch den Wald, vorher hört man „Hu! hu! hu!“. Wer im Weg steht, nimmt 8 Schaden und wird umgeworfen. Holzweibel auf dem Weg werden mitgerissen, außer sie sind in 16 Blöcken um einen Kreuzstumpf. Nicht zu töten. Startwert: einmal in 10 Nächten je Spieler im Wald, nie an bewohnten Orten.

**Buschgroßmutter** (Königin der Holzweibel, Erzgebirge und Lausitz, 2026-12-21) · neutral · Ring 2 · Altwald, Dunkelwald · Nacht, dunkel, einzeln, Gewicht 2
- Gebaut wie der Hemann, aber eine alte Frau: graugrüner, bemooster Rock, Kopftuch aus Moos mit Tannenzweig, langes Moos statt Bart (0,6 × 1,7). 20 Leben.
- Scheu wie alle Kryptiden.
- **Baumfrevel:** Wer im Umkreis von 32 Blöcken 8 Stammblöcke abbaut, den verwirrt sie: 10 Sekunden Übelkeit, 2 Sekunden Blindheit, und er steht plötzlich andersherum. Danach zählt sie neu, nach 2 Minuten vergisst sie. Ein **Kreuzstumpf** in 16 Blöcken um den gefällten Stamm schützt (wie vor dem Wilden Jäger). Nicht an bewohnten Orten, nicht im Kreativmodus.
- Beim fünften Stamm warnt sie mit einem Kichern und einer Meldung. Jeder gepflanzte Setzling macht vier Stämme wett (2026-12-23, Startwerte).
- Drops: Moosteppich 1–2, Stöcke 0–2.

### 3.7 Berggeister (Welle 6d)

**Bergmönch** (Meister Hämmerling, Berggeist des Erzgebirges) · legendär · Ring 3–4 · tiefer Untergrund (unter Höhe 0)
- Riesig (1,4 × 3,5), schwarze Kutte, Augen wie Teller, große Grubenlampe. Man sieht meist nur sein Licht weit hinten. Wem die Fackeln ausgehen (keine im Inventar, Blocklicht unter 4), dem stellt er eine ewige Grubenlampe hin.
- **Pfennigbrot:** Wer drei Tage hintereinander Brot an dieselbe Stelle legt, an der er ihn gesehen hat, findet dort Erz (rohes Eisen, Gold, selten Diamant).
- Wer ihn angreift, den haucht er an: Er holt 18 Ticks lang Luft, dann Dunkelheit und Verdorren, 10 Sekunden. Wer bis dahin weiter als 24 Blöcke weg ist, bleibt verschont. Er ist nicht zu töten.

**Rübezahl** (Riesengebirge) · legendär · Ring 4 · Berge
- Zieht als grauer Wanderer mit Stock umher. Durch das Fernrohr oder wenn er gereizt wird, zeigt er sich als Riese (4 Blöcke).
- Wer ihm Brot gibt, bekommt Laub, das am nächsten Tag zu Gold wird.
- Wer ihn angreift: Sturm und Hagel im Umkreis, er wächst und schlägt zu (Fürsten-Profil, 300 Leben). Wer Rote Bete fallen lässt, auf den achtet er 10 Sekunden nicht: Er zählt die Rüben.

**Gütel** (kleiner Grubengeist aus dem Erzgebirge, 2026-12-21) · neutral, verborgen (0,5 % je Spawnversuch) · Ring 2–3 · Untergrund unter allen Biomen
- Gebaut wie der Bergmönch, aber zwergengroß (0,5 × 1,1), in brauner Kutte mit roter Zipfelkappe und Grubenlicht. Flieht nicht (Berggeister).
- **Klopfen:** Ist ein Spieler näher als 16 Blöcke, sucht er alle 10 Sekunden Erz in 6 Blöcken, das an Luft grenzt, geht hin und klopft dreimal an die Wand davor. Auch an bewohnten Orten.
- Nicht zu verletzen: Wer ihn schlägt, dem verschwindet er. Keine Drops.
- Statt des Venedigermännchens (Abschnitt 5, bleibt verworfen, Entscheidung des Users 2026-12-21).

### 3.8 Feenvolk und Gnom (2026-12-22)

Kleine Wesen aus Elfen- und Feensagen, für Orte, an denen bisher nichts geschah: Blumenwiese, Siedlung, Bett und Boot. Der Gnom gehört zu den Wichteln, Fee, Mahr, Klabautermann und Elfentanz bilden die neue Familie **Feenvolk** (*Alfidae*). Alle Zahlen sind **Startwerte**.

**Fee** (Pixie aus Cornwall, Feen allgemein) · neutral · Ring 1, Wanderzeit 20 · Blumenwald, Bergwiese, Kirschhain, Sonnenblumenebene · Frühling und Sommer, Tag, Schwarm 3–5, Gewicht 6
- Schwebt über Blumen. Jede Fee lässt alle 30 Sekunden eine Pflanze in 4 Blöcken Umkreis wachsen wie mit Knochenmehl (Feldfrucht, Ranke, Beerenstrauch, Setzling).
- Schlägt ein Spieler eine Fee, zwickt ihn der ganze Schwarm (1 Schaden, höchstens einmal pro Sekunde je Fee). Die Getroffene stiehlt ein Stück aus dem Inventar, nie aus der gerade geführten Hand und nie Rüstung, und fliegt davon. Sie bleibt in der Welt, bis man sie erlegt, dann lässt sie es fallen.
- Mit einer leeren Flasche fangbar (nicht, solange sie zornig ist oder Beute trägt): **Fee im Glas**. Leuchtet in der Hand (Licht 10). Rechtsklick auf einen Block lässt sie frei, die Flasche bleibt.
- Drop: **Feenstaub** 1–2. Auf eine Pflanze gestreut, wächst alles in 3 × 3 (auch eine Ebene höher und tiefer) wie mit Knochenmehl, ein Stück je Wurf.
- Keine Spuren (sie fliegt). Leuchtet schwach (Licht 6).

**Gnom** (Heinzelmännchen, Gartenzwerg) · friedlich · ohne Wanderung, auch im Heimatland · nur über `Feenvolk`
- Erscheint nachts an Feldern bewohnter Orte (ab 30 % Zivilisation): alle 10 Sekunden je Spieler mit 2 % Chance (im Schnitt etwa ein Gnom je Nacht), höchstens 2 Gnome in 48 Blöcken (seit 0.3.1, vorher 25 % und 3). Das Feld wird in 24 Blöcken Umkreis gesucht.
- Unbeobachtet erntet er reife Feldfrüchte in 12 Blöcken um sein Feld (nur mit der Spielregel `mobGriefing`), sät mit einem Samen aus der Ernte neu und legt den Rest in die nächste Truhe oder das nächste Fass in 32 Blöcken um sein Feld (8 hoch und tief, seit 0.3.1, vorher 8 Blöcke). Ist die nächste voll, nimmt er die übernächste. Findet er keine mit Platz, erntet er nicht. Truhen mit ungeöffneter Beute (Schatztruhen) rührt er nicht an. Pause 3 Sekunden je Feld. Ein Feld, das er nicht erreicht (Zaun, Graben), lässt er nach drei Versuchen aus. Doppeltruhen füllt er ganz.
- Schaut ihn jemand an (16 Blöcke, wie die Scheu der Kryptiden), erstarrt er zum Gartenzwerg aus Stein (eigene Textur). Zwei Sekunden nach dem letzten Blick bewegt er sich wieder.
- Schlägt ihn ein Spieler, verschwinden alle Gnome in 48 Blöcken, und die Region bleibt 3 Spieltage ohne Gnome. Der Groll gilt bis zum Neustart des Servers (nicht gespeichert).
- Bei Tag geht er, sobald niemand hinsieht. Drop: 1–3 Weizensamen. Kleine Spuren.

**Mahr** (Mahr, Drude, Alp) · scheu · Ring 1 · überall außerhalb bewohnter Orte · nur über `Feenvolk`
- Schläft ein Spieler außerhalb bewohnter Orte, kommt sie nach 3 Sekunden im Bett mit 25 % (mal Vorkommen am Ort), höchstens einmal je Spieler und Spieltag.
- Sie hockt sich auf das Bett und weckt ihn: Übelkeit 10 Sekunden, Schwäche 1 Minute, Meldung „Etwas sitzt auf deiner Brust …“. Auf einem Server heißt das: Er zählt nicht mehr als schlafend, die Nacht wird nicht übersprungen, solange er nicht erneut schläft.
- Nach 5 Sekunden oder beim ersten Schlag zerfällt sie zu Rauch. Kein Drop.
- Schutz: **Hühnergott** (Stein mit Loch) irgendwo im Inventar. Rezept: Feuerstein und Faden.

**Klabautermann** · scheu · Ring 1 · Meer · nur über `Feenvolk`
- Lenkt ein Spieler außerhalb bewohnter Orte ein Boot (kein Kistenboot) mit freiem Platz über dem Meer, steigt er alle 10 Sekunden mit 3 % (mal Vorkommen) unsichtbar zu, höchstens einmal je Spieler und Spieltag.
- An Bord schiebt er das Boot an: 4 % Schub je Tick bis zu 0,5 Blöcke je Tick (10 Blöcke pro Sekunde), nur auf dem Wasser.
- Zieht in den nächsten 2 Minuten ein Gewitter auf oder schwimmt ein feindliches Wesen in 24 Blöcken, klopft er an die Planken und ist 2 Sekunden zu sehen, danach eine Minute Pause.
- Wer ihn in diesen 2 Sekunden ansieht (16 Blöcke), bekommt 5 Minuten Pech, und er geht von Bord. Ein Schlag vertreibt ihn ebenfalls. Steigt der Spieler aus, verschwindet er. Er hockt vorn am Bug, damit man ihn beim Rudern sehen kann.

**Elfentanz** (Elfenreigen, Hexenring) · Ereignis · Ring 1 · Bergwiese, Blumenwald, Ebene, Sonnenblumenebene, Kirschhain · nur über `Feenvolk`
- Ein Pilzring (Radius 3 Blöcke), in dem acht Elfen Hand in Hand tanzen (Modell seit 2026-12-23 neu: das Gesicht zur Mitte, Kleider in vier Farben, Blütenkränze). Er leuchtet (Licht 8), spielt Flötenmusik und streut Notenpartikel.
- Erscheint nur nachts bei **Vollmond** außerhalb bewohnter Orte: alle 10 Sekunden je Spieler mit 2 % (mal Vorkommen am Ort), auf Gras 16 bis 28 Blöcke vom Spieler entfernt, höchstens ein Ring in 128 Blöcken und einer je Spieler und Nacht.
- Wer näher als 2,6 Blöcke an die Mitte kommt (Überlebens- und Abenteuermodus), tanzt mit: 30 Sekunden im Kreis, eine Runde in 8 Sekunden, Blick zur Mitte. Der Tänzer nimmt keinen Schaden und kann nichts tun: nicht abbauen, bauen, benutzen oder angreifen.
- **Herausziehen:** Ein Mitspieler, der selbst nicht tanzt, klickt den Tänzer im Vorbeidrehen mit Rechtsklick an. Dann geht nichts verloren, es gibt aber auch kein Geschenk.
- **Zu Ende getanzt:** Die verlorene Zeit trifft nur den Tänzer: Hunger und Sättigung leer, alle Effekte vorbei. Dafür sind alle Feldfrüchte, Kürbis- und Melonenranken, Beerensträucher, Kakao und Netherwarzen in 8 Blöcken um sein Bett (Wiedereinstiegspunkt, ±3 Höhe) reif. Dazu ein **Geschenk der Elfen** (Beutetabelle `gameplay/elfengeschenk`): 2–4 Feenstaub und eines von Goldkarotten, Smaragden, Fee im Glas oder einem goldenen Apfel.
- Die **Weltzeit bleibt unberührt**, deshalb trifft der Tanz auf einem Server niemanden außer dem Tänzer.
- Jeder Spieler tanzt in einem Ring nur einmal. Ist der letzte Tänzer fort, vergeht der Ring. Schlägt ein Spieler in den Ring, zerreißt der Reigen: Alle Tänzer sind frei wie herausgezogen. Bei Tag vergeht er von selbst. Kein Drop, keine Spuren.

## 4. Neue Gegenstände und Blöcke (6a)

| Name | Art | Verwendung |
|---|---|---|
| Spur | Block | Abdruck eines Kryptids, Rechtsklick: gesichtet |
| Lichtnische | Block (Erdstall) | Gabe und Gegengabe der Schratzeln |
| Kreuzstumpf | Block | Holzweibel fliehen nicht, Schutz vor der Wilden Jagd |
| Schrathaar | Material | 2 Faden, Zutat für den Fangsack |
| Holzspäne | Gabe | werden über Nacht zu Gold |
| Klagtränen | Trank | entfernt Blindheit, Dunkelheit, Übelkeit |
| Fangsack, voller Fangsack | Werkzeug | Wolpertinger und Elwetritsch fangen und freilassen |
| Verlegt | Effekt | Zorn der Schratzeln |
| Ewige Grubenlampe (6d) | Block | Geschenk des Bergmönchs, volles Licht, brennt auch unter Wasser |
| Rübezahls Laub (6d) | Gabe | je Blatt am nächsten Spieltag ein Goldbarren |

## 5. Verworfen

- Wendigo (zu nah an Zehrling und Entrückung), Hidebehind (Schattenläufer), Thunderbird (Sturmschwinge), Owlman (Nebeleule), Skinwalker, Rake, Flatwoods-Monster (eher Jenseitige).
- Venedigermännchen: 2026-12-21 erneut verworfen, statt dessen der Gütel (User).
- Querx (der Schratzel deckt den Zwerg ab), Feuerdrak (eher Lausitz; am Himmel gibt es genug), Mittagsfrau (stört Bauende auf ihren Feldern), Grubenlicht (passt zu den Irrlichtern), Nix (Seehals, Moorgänger, Uferschlinger), Venediger (Menschen, keine Wesen).

## 6. Umsetzung

| Welle | Inhalt | Stand |
|---|---|---|
| 6a | Gemeinsame Mechanik (Scheu, Fernrohr, Spuren), Schrate, Wichtel mit Erdstall, Mischwesen | im Mod (2026-12-18) |
| 6b | Vorboten, Waldspuk mit der Wilden Jagd | im Mod (2026-12-19) |
| 6c | Ungetüme | im Mod (2026-12-19) |
| 6d | Berggeister | im Mod (2026-12-19) |

### 6.1 Umsetzung Welle 6a (2026-12-18)

Im Mod: Waldschrat mit Schneeschrat, Schratzel, Holzweibel, Klagling, Wolpertinger mit Elwetritsch; Spur, Lichtnische, Kreuzstumpf, Erdstall, Fangsack, Holzspäne, Klagtränen, Schrathaar, Effekt *Verlegt*. Testplan: `testplans/fremde-welle6a.md`. Festlegungen und Abweichungen (Startwerte):
- **Spieltag** heißt hier wie überall der Spieltag der Fremde (aktive Zeit), nicht der Tag-Nacht-Wechsel. Ausnahmen: Spuren vergehen nach 24.000 Welt-Ticks, die Totenwache kommt in der nächsten echten Nacht und verfällt nach zwei Spieltagen.
- **Scheu:** Blickwinkel etwa 25 Grad, Flucht 5 Sekunden. Wesen mit Zuhause (Erdstall), zahme und dauerhafte verschwinden nicht. Der Waldschrat wirft Äste nur, nachdem er geflohen ist, und hört damit auf, sobald er kämpft.
- **Fernrohr und Spuren** zählen wie jede Sichtung nur bei natürlich gespawnten Wesen (nicht per Befehl oder Spawn-Ei). Spurboden: Gras, Erde, grobe Erde, Podsol, Wurzelerde, Myzel, Sand, roter Sand, Schneeblock, Moos, Schlamm.
- **Lichtnische:** Das Brot nimmt erst, wer niemand in 8 Blöcken ist. Gegengabe aus `fremde:gameplay/schratzel_gabe`: Feuerstein, rohes Eisen, rohes Kupfer, Goldklumpen, selten Smaragd oder Amethyst. Lässt beim Abbauen nichts fallen (nur ihren Inhalt) und bringt Zorn, außer es ist eine eigene (Abschnitt 6.2). Im Kreativmenü gibt es sie zum Bauen.
- **Feuer** gilt als gelöscht, wenn es binnen 24 Blöcken um eine Nische mit Gunst entsteht (gesetzt oder übergesprungen).
- **Verlegt:** alle 3 Minuten tauschen zwei Plätze im Hauptinventar.
- **Kreuzstumpf** lässt einen Eichenstamm fallen. Im Kreativmenü vorhanden.
- **Fangsack:** 5 Leder, 1 Faden oder Schrathaar, 2 Stöcke. Der volle Sack trägt das Wesen samt Variante. Schrathaar wird zu 2 Faden.
- **Erdstall** entsteht in allen Ringen (keine Ringprüfung bei der Weltgenerierung) und nur, wo der Gang ganz in festem Gestein liegt.

### 6.2 Eigene Nische und Funde (2026-12-19)

Auf Wunsch des Users umgesetzt, Einzelheiten sind Startwerte:
- **Eigene Lichtnische:** Hat eine Nische im Erdstall durch eine Gabe Gunst (drei Gaben in sieben Spieltagen), liegt am nächsten Spieltag statt der Gegengabe eine Lichtnische darin. Das gibt es einmal je Spieler, es zählt, wer das letzte Brot gelegt hat. Beim Herausnehmen erklärt eine Meldung das Geschenk.
- **Zu Hause:** Jede von einem Spieler gesetzte Nische gilt als eigene (Blockzustand `eigen`). Sie wirkt wie die im Erdstall (Gegengaben, Gunst, Feuerschutz), lässt sich ohne Zorn abbauen und fällt dabei als Gegenstand. Die Gunst hängt am Ort und beginnt nach dem Versetzen neu. Eigene Nischen verschenken keine weiteren.
- **Feuerschutz:** Er löscht auch absichtlich gelegtes Feuer, etwa auf Netherrack. Lagerfeuer nicht.
- **Wolpertinger:** Ein Freigelassener (auch Elwetritsch) bringt einmal je Spieltag Feder, Süßbeeren, Leuchtbeeren oder einen Pilz (`fremde:gameplay/wolpertinger_fund`), sobald ein Spieler in 16 Blöcken ist. Der erste Fund kommt am Tag nach dem Freilassen. Verpasste Tage sammeln sich nicht an.

### 6.3 Umsetzung Welle 6b (2026-12-19)

Im Mod: Rotauge, Schwarzer Hund mit Hüttenmops, Brockengespenst, Hemann und Wilder Jäger mit Meute. Testplan: `testplans/fremde-welle6b.md`. Alle Zahlen sind Startwerte.

**Zwei Wege in die Welt.** Schwarzer Hund und Hemann kommen über den normalen Spawner. Rotauge, Brockengespenst und Wilder Jäger bringt nur ein Ereignis (`"orte": ["ereignis"]`, Klasse `kryptid/Vorzeichen`, Prüfung alle 10 Sekunden in der Oberwelt). Front, Biom und Jahreszeit gelten auch für sie. An bewohnten Orten geschieht nichts. Zu den Obergrenzen des Spawners zählen sie nicht.

| Wesen | Festlegungen |
|---|---|
| **Rotauge** | Nachts, 5 % je Prüfung, höchstens eines je Spieler und Spieltag und nur eines in 128 Blöcken. Bedingung: Binnen 2 Spieltagen rückt eine feindliche Art neu in diesen Ring ein, oder ein Fremdfürst kann erscheinen (Ring 4, Unruhe ab „Aufgewühlt“, Region nicht in Ruhe). Es sitzt auf dem höchsten Punkt 24 bis 48 Blöcke entfernt. Es fliegt auf bei weniger als 16 Blöcken Abstand, bei einem Treffer und bei Tag. Übelkeit einmal je Begegnung, aus höchstens 64 Blöcken. |
| **Schwarzer Hund** | Einsam ist, wer in 32 Blöcken keinen Mitspieler hat. Feinde in 12 Blöcken um den Spieler laufen weg und nehmen ihn nicht aufs Korn. Das gilt nicht für Fremdfürsten, Jenseitige, Wesen außerhalb der Stufen und Vanilla-Monster. |
| **Hüttenmops** | Ein Naturblitz in 32 Blöcken um ihn schlägt erst 3 Sekunden später ein, in dieser Zeit heult er. Blitze aus einem Dreizack sind ausgenommen. Vor Lava heult er nicht. |
| **Brockengespenst** | Ab Höhe 120 in Bergen bei Regen, Schnee oder Frühnebel (kurz vor bis kurz nach Sonnenaufgang), 5 % je Prüfung, höchstens eines je Spieler und Spieltag, 40 bis 64 Blöcke entfernt. Die Schritte hört man bis 96 Blöcke, immer 6 Blöcke hinter sich und nur selbst. Es vergeht auch, wenn es aufklart, und spätestens nach 3 Minuten. |
| **Hemann** | Ruft alle 8 bis 12 Sekunden. Dach heißt: ein fester Block höchstens 8 Blöcke über dem Kopf, der weder Laub noch Stamm ist (Höhlen zählen also mit). Er lässt spätestens nach 3 Minuten los. Springt nicht auf Reitende, nicht an bewohnten Orten und nicht, wenn man schon im Licht steht. |
| **Wilde Jagd** | Nachts im Wald 0,19 % je Prüfung, das sind etwa 10 % je Nacht. 5 Sekunden vorher ertönt der Ruf aus der Richtung, aus der sie kommt. Sie reitet durch die Stelle, an der man beim Ruf stand: Wer zur Seite geht, dem geschieht nichts. Treffer einmal je Ritt, danach 2 Sekunden Langsamkeit. Die 8 Schaden hängen wie bei allen Monstern an der Schwierigkeit. Auf „Friedlich“ gibt es keine Jagd. |

**Abweichungen vom Konzept:**
- Der Schwarze Hund flieht nicht vor Blicken, obwohl er ein Kryptid ist. Er soll ja gesehen werden.
- Ein Kreuzstumpf schützt in 16 Blöcken auch Spieler vor der Wilden Jagd, nicht nur Holzweibel.
- Die Wilde Jagd endet, sobald sie einen bewohnten Ort oder nicht geladenes Gelände erreicht.

**Bestiarium:** Als *erforscht* gilt das Rotauge nach fünf Sekunden Blick, der Hund, wenn er einen bis zum Morgen begleitet hat, das Brockengespenst, wenn man ihm nahe kommt, der Hemann, wenn man ihn mit Licht oder Dach vertreibt, und der Wilde Jäger, wenn er einen getroffen hat.

### 6.4 Umsetzung Welle 6c (2026-12-19)

Im Mod: Tatzelwurm, Ziegensauger und Seehals. Testplan: `testplans/fremde-welle6c.md`. Alle Zahlen sind Startwerte. Alle drei kommen über den normalen Spawner.

| Wesen | Festlegungen |
|---|---|
| **Tatzelwurm** | Liegt reglos, bis ein Spieler auf 12 Blöcke heran ist. Springt aus 3 bis 8 Blöcken Abstand, höchstens alle 5 Sekunden, und beißt beim Aufprall. Vor dem Gifthauch holt er gut eine halbe Sekunde Luft und hält die Richtung: Wer zur Seite geht, dem geschieht nichts. Wie die anderen Höhlenwesen kommt er unter Tage in jedem Biom vor, oben nur in den Bergen. |
| **Theriak** | Trank aus seltsamem Trank und Tatzelwurmschuppe, 3 Minuten, mit Redstone 8 Minuten. Effekt *Giftfest*: heilt Gift und hält neues ab. Gegen Verdorren hilft er nicht. |
| **Ziegensauger** | Der Biss schwächt 5 Sekunden. Jagt Spieler nur nachts und nur Einsame. Kommt ein zweiter auf 32 Blöcke heran, lässt er ab und flieht, auch wenn man ihn geschlagen hat. Beute sind Ziegen, Schafe, Kühe, Schweine und Lamas (Tag `fremde:ziegensauger_beute`). Verschont bleiben Jungtiere, Tiere mit Namen, Leine oder Besitzer und alle Herden, wo die Zivilisation ab 10 % liegt. Nach einer Beute ist er 5 Minuten satt. |
| **Blutleerer Kadaver** | Liegt statt der Drops da. Rechtsklick verrät die Art. Er vergeht nach einem Tag, aus dem Kreativmenü gesetzte bleiben liegen. |
| **Seehals** | Nur in der Dämmerung, also abends 100 und morgens 75 Sekunden lang. Braucht offenes Wasser 10 Blöcke nach jeder Seite und mindestens 3 Blöcke Tiefe. Taucht ab bei Spielern in 32 Blöcken, bei einem Treffer und am Ende der Dämmerung, danach ist er fort. Mit Spawn-Ei oder `/fremde spawn` gerufene und solche mit Namensschild bleiben und kommen nach gut 20 Sekunden wieder hoch, wenn niemand nahe ist. |

**Neu im Datenformat:** `"tageszeit": "daemmerung"` gilt jetzt auch ohne Einbruch.

**Abweichungen vom Konzept:**
- Tatzelwurm und Ziegensauger fliehen nicht vor Blicken, wie in Abschnitt 2 vorgesehen.
- Der Ziegensauger reißt keine Herden in der Nähe von Siedlungen, damit niemand seine Tiere verliert.

**Bestiarium:** Den Seehals kann man kaum von nahem erforschen. Wer ihn aus höchstens 96 Blöcken ansieht, hat ihn *gesichtet*, 3 Sekunden Fernrohr machen ihn *beobachtet*, 10 Sekunden *erforscht*.

### 6.5 Umsetzung Welle 6d (2026-12-19)

Im Mod: Bergmönch und Rübezahl. Testplan: `testplans/fremde-welle6d.md`. Alle Zahlen sind Startwerte. Beide sind legendär und erscheinen wie Hainträger und Sternenrochen: 15 % je Spieltag, danach 20 Spieltage Pause, immer nur einer.

| Wesen | Festlegungen |
|---|---|
| **Bergmönch** | Erscheint nur, wenn der Spieler selbst höchstens auf Höhe 8 ist, sonst bekäme ihn niemand zu sehen. Sieht ihn 10 Sekunden lang niemand, geht er durch den Fels an eine Stelle 16 bis 32 Blöcke entfernt, zu der man freie Sicht hat. Dasselbe tut er, wenn ihm jemand auf 8 Blöcke nahe kommt. Findet er keine solche Stelle, bleibt er. |
| **Grubenlampe** | Er stellt sie in höchstens 48 Blöcken Entfernung hin, jedem Spieler einmal je Erscheinen. Als eigenes Licht zählt alles im Tag `fremde:grubenlicht`: Fackeln, Laternen, Kerzen, Leuchtsteine, Lavaeimer, Feuerzeug und ähnliches. |
| **Pfennigbrot** | Jede Stelle, an der ihn ein Spieler angesehen hat, gilt. Brot im Umkreis von 6 Blöcken auf den Boden werfen, der Berg nimmt eines je Spieltag und klopft. Am dritten Tag in Folge liegen 12 bis 20 rohes Eisen, 6 bis 10 rohes Gold und mit 25 % ein oder zwei Diamanten da, danach ist die Stelle vergessen. Ein ausgelassener Tag fängt von vorn an, nach 10 Tagen ohne Brot vergisst der Berg die Stelle. |
| **Hauch** | 10 Sekunden Dunkelheit und Verdorren, höchstens alle 3 Sekunden, bis 24 Blöcke weit. |
| **Rübezahl als Wanderer** | Brot (Rechtsklick) gibt 8 Blätter Laub, jedem Spieler einmal je Erscheinen. Daraus werden am nächsten Spieltag 8 Goldbarren. Durchs Fernrohr sieht man den Riesen. |
| **Rübezahl als Riese** | Der erste Schlag weckt ihn nur: Er wächst auf 4 Blöcke und hat volles Leben (300, Fürsten-Profil), egal wie stark der Schlag war. Er kämpft nur gegen die, die ihn geschlagen haben. Alle 10 Sekunden ruft er 5 Sekunden Sturm: Hagel fällt auf seine Gegner, jeder Einschlag kündigt sich eine Sekunde vorher am Boden an, dazu schiebt der Wind leicht. Unter einem Dach trifft nichts. Blöcke gehen nicht kaputt. |
| **Rüben** | Eine geworfene Rote Bete in 16 Blöcken: 10 Sekunden beachtet er den Werfer nicht, danach nimmt er sie mit. Schlägt ihn der Werfer, ist es sofort vorbei. Nach jeder Rübe wirkt 20 Sekunden lang keine neue. |

**Neu im Datenformat:** `"lage": ["tiefer_untergrund"]` bei seltenen und legendären Arten (unter Höhe 0).

**Abweichungen vom Konzept:**
- Rübezahl stirbt nicht. Besiegt lacht er, lässt 24 Blätter Laub und 150 Erfahrungspunkte da und geht. Er gilt nicht als erlegte Legende.
- Wer ihn 15 Sekunden in Ruhe lässt, hat wieder den Wanderer vor sich, geheilt und ohne Groll.
- Auf „Friedlich“ lacht er nach einem Schlag nur und zieht weiter.

**Bestiarium:** Den Bergmönch *erforscht*, wer die Lampe oder das Erz bekommt. Rübezahl *erforscht*, wer Laub bekommt oder ihn besiegt.

### 6.6 Bilwis, Rasselbock, Buschgroßmutter und Gütel (2026-12-21)

Im Mod, Testplan: [testplans/fremde-sumpf-kryptiden.md](testplans/fremde-sumpf-kryptiden.md). Alle Zahlen sind Startwerte. Jedes Modell ist aus dem eines Geschwisters abgeleitet (Waldschrat, Wolpertinger, Hemann, Bergmönch), damit die Familien zusammen aussehen. Der Rasselbock erbt vom Wolpertinger und ist deshalb mit Laterne und Fangsack zu fangen.

### 6.7 Feenvolk und Gnom (2026-12-22)

Im Mod, Testplan: [testplans/fremde-feenvolk.md](testplans/fremde-feenvolk.md). Code: `entity/Fee`, `Gnom`, `Mahr`, `Klabautermann`, `Elfentanz`, Auslöser in `kryptid/Feenvolk`, der Tanz in `kryptid/Reigen`, Gegenstände `inhalt/Feenstaub`, `FeeImGlas`, `Huehnergott`. Tests: `FeenvolkTests`.

## 7. Offene Fragen

**Entschieden (User, 2026-12-19):**
- Holzspäne: 2 bis 4 Goldklumpen je Span bleiben.
- Erdställe entstehen auch in Ring 0.
- Wolpertinger: Ein Freigelassener bringt einmal je Spieltag eine Kleinigkeit (Abschnitt 6.2).
- Lichtnische: Die im Erdstall lässt sich nicht mitnehmen, dafür schenken die Schratzeln jedem Spieler einmal eine eigene (Abschnitt 6.2).

**Offen, erst nach dem Spielen zu entscheiden:**
1. Passen die Startwerte der Scheu (16 Blöcke, verschwinden nach 10 Sekunden außer Sicht)?
2. Erdstall: Häufigkeit und Größe?
3. Gunst der Schratzeln: Reicht der Feuerschutz in 24 Blöcken um die Nische?
4. Rotauge: Kommt es oft genug und nicht zu oft? Es steht für *jede* feindliche Art, die in den Ring einrückt.
5. Wilde Jagd: Reichen 5 Sekunden Vorwarnung und 10 % je Nacht?
6. Schwarzer Hund: Ist die Nacht mit ihm zu sicher? Er hält alle gewöhnlichen Feinde der Fremde fern.
7. Seehals: Sieht man ihn oft genug? Er braucht die Dämmerung *und* einen großen See.
8. Ziegensauger: Reicht die Grenze von 10 % Zivilisation, um Weidetiere am Rand einer Siedlung zu schützen?
9. Tatzelwurm: Ist die halbe Sekunde Vorwarnung vor dem Hauch lang genug?
10. Bergmönch: Findet er in engen Höhlen oft genug eine Stelle, an der man sein Licht sieht?
11. Pfennigbrot: Lohnt sich das Erz für drei Tage Brot, oder darf es mehr sein?
12. Rübezahl: Passt der Lohn? Friedlich 8 Goldbarren für ein Brot, besiegt 24.
13. Fee: Ist Feenstaub zu stark (3 × 3 Knochenmehl je Stück)? Soll die Diebin auch verschwinden dürfen?
14. Gnom: Reichen 25 % alle 10 Sekunden? Soll der Groll gespeichert werden, damit er einen Neustart übersteht?
15. Mahr: Ist das Wecken auf einem Server zu lästig, weil es das Überspringen der Nacht verhindert? Alternative: Sie lässt den Schlaf zu, aber der Spieler wacht mit Übelkeit und Schwäche auf.
16. Klabautermann: Ist der Schub (bis 10 Blöcke pro Sekunde) zu viel?
17. Elfentanz (gebaut 2026-12-22, Abschnitt 3.8): Reichen 2 % je Prüfung bei Vollmond, oder soll er häufiger kommen? Ist das Geschenk den Hunger wert? Dreht sich der Tänzer in dieselbe Richtung wie die Elfen (im Spiel prüfen, sonst Vorzeichen in `Reigen.WINKEL_JE_TICK` umkehren)?
