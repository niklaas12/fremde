# Höllenwerk, belebte Gegenden und Lieblingsbiome (0.14.0)

Auftrag vom 31.12.2026: einzigartige Nether-Kreaturen, die keine Varianten von Oberwelt-Wesen sind, Wesen schon beim Laden der Chunks, ein bevorzugtes Biom je Art und mehr Wesen, je weiter man vom Heimatland weg ist. Alle Zahlen sind Startwerte.

## 1. Das Höllenwerk

Neue Familie der Verfluchten. Diese Wesen waren nie Tiere: Etwas hat sie gebaut, oder sie sind aus dem Gestein gestiegen. Deshalb wirkt **Seelenbalsam** bei ihnen nicht, und die Sühneglocke auch nicht.

| Art | Ring | Lieblingsbiom | Verhalten | Leben | Schaden |
|---|---|---|---|---|---|
| **Glutbalg** | 1 | Netherödnis | passiv, 1–2 | 22 | – |
| **Flammenrad** | 2 | Netherödnis | feindlich, 1–2 | 38 | 9 |
| **Dreigesicht** | 2 | Wirrwald | neutral, einzeln | 54 | 9 |
| **Greifling** | 3 | Karmesinwald | feindlich, 1–2 | 52 | 8, dann 2 je halbe Sekunde |
| **Kettenlaterne** | 3 | Seelensandtal | feindlich, 1–2 | 32 | 5 |
| **Scherbenkern** | 4 | Basaltdeltas | feindlich, einzeln | 60 | 14 mit allen Platten |

### 1.1 Glutbalg

Ein lebender Blasebalg. Wer auf ihn losrennt oder ihn schlägt, den pustet er fort: eine Sekunde Luft holen, dann ein Stoß über 7 Blöcke. Er verletzt niemanden und lenkt Geschosse um. Brennt im Umkreis von 8 Blöcken ein **Ofen**, stellt er sich davor und facht ihn alle 10 Sekunden an, der Ofen läuft dabei 5 Sekunden vor und verbraucht entsprechend mehr Brennstoff. An der **Leine** kommt er mit nach Hause und bleibt dort.

### 1.2 Flammenrad

Es kann nur geradeaus. Eine Sekunde dreht es auf der Stelle durch, die letzten 0,3 Sekunden steht die Richtung fest. Dann rollt es los, und wer im Weg steht, wird getroffen und brennt. Kracht es gegen eine **Wand**, liegt es 3 Sekunden da und nimmt **doppelten Schaden**. Vor Abgründen und Lava hält es an. **Elite:** Das Nimmerstill.

### 1.3 Dreigesicht

Drei Köpfe auf einem Pfahl, nur einer ist wach. Die Laune wechselt alle 20 bis 40 Sekunden.

- **Weint:** löscht Brennende und heilt, wer in 5 Blöcken bei ihm steht.
- **Lacht:** nimmt einen **Goldbarren** und wirft etwas aus dem Nether zurück (Quarz, Glowstone, Netherwarze, Magmacreme, Obsidian, Enderperlen, Lohenstaub, Materialien der Verfluchten, sehr selten Netheritplatten).
- **Zürnt:** geht auf jeden Spieler los. Ein Schlag macht es sofort 30 Sekunden lang wütend.

### 1.4 Greifling

Eine Hand, die auf den Fingern läuft. Sie bäumt sich gut eine halbe Sekunde auf und greift dann zu, 2,8 Blöcke weit. Hat sie jemanden, drückt sie eine Sekunde und wirft ihn fort. Ein Treffer ab 5 Schaden, auch von Freunden, und sie lässt vorher los. **Elite:** Die Linke.

### 1.5 Kettenlaterne

Ein schwebender Käfig mit einer Seele darin. Sie wirft ihre Ketten 14 Blöcke weit und zieht ihr Opfer langsam heran, höchstens 6 Sekunden lang. Hinter einer Ecke findet die Kette kein Ziel. **Jeder Treffer auf den Käfig sprengt sie**, danach taumelt die Laterne 2 Sekunden. Zerbricht der Käfig, dankt die Seele dem Befreier mit 6 Leben. **Elite:** Kerkermeisterin.

### 1.6 Scherbenkern

Um einen glühenden Kern kreisen sechs Basaltplatten. Jeder Treffer, egal wie stark, kostet **eine Platte statt Leben**. Viele schnelle Treffer helfen also mehr als ein harter. Sind alle weg, liegt der Kern 8 Sekunden frei und flieht, dann sammelt er alle wieder ein. Zieht er die Platten zusammen, birst er 0,9 Sekunden später und trifft alle in 4,5 Blöcken, je mehr Platten, desto stärker. **Elite:** Herz der Tiefe.

### 1.7 Materialien und Gegenstände

| Material | Von | Daraus wird | Wirkung |
|---|---|---|---|
| **Balgleder** | Glutbalg | **Handblasebalg** (3 Balgleder, 2 Holzstöcke, Goldbarren) | Pustet weg, was 6 Blöcke vor einem steht, und lenkt Geschosse um. Auf einen brennenden Ofen gerichtet, läuft er 3 Sekunden vor. Alle 2 Sekunden |
| **Seelendocht** | Kettenlaterne | **Kettenhaken** (Docht, 2 Ketten, Haken) | Zieht das anvisierte Wesen oder einen Gegenstand heran, 18 Blöcke weit. Bosse und Spieler nicht. Alle 3 Sekunden |
| **Radspeiche** | Flammenrad | **Radsporn** (4 Speichen, Eisenbarren) | Je länger man rennt, desto schneller, nach 3 Sekunden 30 % |
| **Steinnagel** | Greifling | **Steingriff** (4 Nägel, 2 Leder) | Blöcke 1,5 Blöcke weiter weg setzen und abbauen |
| **Maskensplitter** | Dreigesicht | **Launenmaske** (5 Splitter, Ghastträne, Goldbarren) | Unter 30 % Leben: löscht und heilt 6 Sekunden lang. Alle 90 Sekunden |
| **Kernsplitter** | Scherbenkern | **Scherbenkranz** (4 Splitter, Magmacreme) | Halbiert alle 20 Sekunden einen Schlag |

Die letzten vier sind Talismane, sie wirken in der Nebenhand oder im Talisman-Slot.

## 2. Belebte Gegenden

Bisher kamen Wesen nur 24 bis 48 Blöcke um einen Spieler dazu, eine neue Gegend war also erst leer. Jetzt entstehen sie schon mit dem Laden der Chunks (`spawn/Belebung`), in der Oberwelt und im Nether.

- Jeder geladene Chunk **würfelt einmal je Spieltag**. Die Chance ist 17 % der Spawnchance dieses Orts: in ruhigen Gegenden 6 % in Ring 1 und 18 % in Ring 4.
- Es gelten dieselben Regeln wie sonst: Ring, Unruhe, Biom, Licht, Tageszeit.
- **Angestrebt** sind 60 % der Obergrenze, gerechnet auf 64 Blöcke Umkreis: zwei bis vier Wesen, oder eine ganze Herde. Den Rest füllt der Spawner nach.
- Näher als 40 Blöcke an einem Spieler entsteht so nichts, weiter als 144 Blöcke wartet der Chunk.
- **Ansässige bleiben:** Wer so entsteht, verschwindet erst jenseits von 176 Blöcken, waagerecht gemessen. Kommt man zurück, solange die Gegend geladen ist, steht die Herde noch da.
- **Ausgenommen:** das Heimatland, solange dort niemand zugewandert ist, bewohnte Orte, Kryptiden, Himmelsjäger, Einbrüche und Fremdfürsten.

## 3. Lieblingsbiome

Fast jede Art hat ein Lieblingsbiom (Feld `biome.heimat`, sonst das erste ihrer Biome). `wesen/Heimat` regelt drei Dinge:

- **Dichte:** Im Lieblingsbiom kommt eine Art 2,5-mal so oft vor wie am Rand (bis 40 Blöcke daneben), weit davon weg nur 0,4-mal so oft.
- **Heimkehr:** Wer sich mehr als 14 Blöcke daraus entfernt hat, geht in Ruhe zurück, wenn es höchstens 96 Blöcke weit ist. Gezähmte, benannte, angeleinte und mitgebrachte Wesen nicht: **Wer einmal an der Leine war, bleibt, wo man ihn hinbringt.** Friedliche verschwinden dann auch nicht mehr. Wen ein Kataklysmus treibt, der zieht weiter und kehrt erst danach heim.
- **Buch:** Unter Lebensraum steht die Zeile „Am liebsten: …“.

Keins haben Himmelsjäger, Wolkenbewohner, Ereigniswesen, Fremdfürsten, Einbrüche und Arten, die überall leben.

## 4. Mehr Leben nach außen

| | Ring 0 | Ring 1 | Ring 2 | Ring 3 | Ring 4 |
|---|---|---|---|---|---|
| Faktor auf die Chance, bis 0.13 | 1 | 1 | 1 | 1,2 | 1,7 |
| Faktor auf die Chance, **jetzt** | 1 | 1,1 | 1,5 | 2,1 | 3 |
| Spawns je Minute, ruhige Gegend | 2,1 | 2,3 | 3,2 | 4,4 | 6,3 |
| Wesen je Spieler, Oberwelt (davon feindlich) | 14 (7) | 15 (7) | 18 (9) | 22 (11) | 28 (14) |
| Wesen je Spieler, Nether (davon feindlich) | 10 (4) | 11 (4) | 13 (5) | 16 (6) | 20 (8) |

- Die Obergrenzen wachsen halb so stark wie die Chance.
- **Himmelsjäger (Flugbann) und Einbrüche** bleiben so häufig wie vorher.
- **Bewohnte Orte** bleiben, wie sie sind: höchstens die alte Chance und 12 Wesen, 4 davon feindlich.

## 5. Einstellungen

| Schlüssel | Startwert |
|---|---|
| `spawner.faktorJeRing` (vorher `faktorNachRing`) | 1 / 1,1 / 1,5 / 2,1 / 3 |
| `spawner.belebungBeimLaden` | 0,17 (0 schaltet es ab) |
| `spawner.heimatbiome` | an |

## 6. Prüfen

Automatische Tests: `HoellenwerkTests`, `BelebungTests`. Von Hand: [testplans/fremde-nether-eigene.md](testplans/fremde-nether-eigene.md).
