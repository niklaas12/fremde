# Wesen der Fremde – Bestiarium und seltene Arten (Stand 2026-12-14)

Dieses Dokument ergänzt die Grundlagen ([01-grundlagen.md](01-grundlagen.md)) und den Wesen-Katalog ([02-wesen.md](02-wesen.md)) um zwei Dinge:
- das **Bestiarium**, ein Notizbuch, das alle gefundenen Wesen festhält
- **seltene Arten** in drei Stufen: seltene, verborgene und legendäre Arten

Die Kataklysmen stehen in [04-kataklysmen.md](04-kataklysmen.md).

Alle Zahlen sind Startwerte und werden beim Testen abgestimmt. Punkte, die ich ergänzt habe, sind mit **Vorschlag** markiert. Das Bestiarium (M9) ist mit diesen Vorschlägen umgesetzt, sie lassen sich weiterhin ändern. Stand der Umsetzung: Abschnitt 6.1.

## 1. Bestiarium

### 1.1 Was es ist

Ein kleines Notizbuch, in dem jeder Spieler die Wesen festhält, die er in der Fremde gefunden hat. Es soll sich anfühlen wie das Feldbuch eines Naturforschers: bräunliches Papier, Tintenzeichnungen und handschriftliche Notizen.

- **Pro Spieler:** Jeder Spieler hat sein eigenes Bestiarium. Was ein anderer gefunden hat, zählt nicht für dich.
- **Wissen hängt am Spieler, nicht am Buch:** Geht das Buch verloren, zeigt ein neues Buch denselben Stand. Der Fortschritt bleibt auch nach dem Tod erhalten.
- **Gegenstand:** `fremde:bestiarium`. **Vorschlag:** herstellbar aus Buch, Leder und Kohle. Zusätzlich bekommt jeder Spieler das Buch einmalig, sobald er sein erstes Wesen gefunden hat, damit niemand das System übersieht.

### 1.2 Wann ein Wesen als gefunden gilt

Ein Wesen gilt als gefunden, wenn der Spieler ihm nahe genug kommt. Seit 0.8.0 reicht es auch, es bis 24 Blöcke weit oder durchs Fernrohr anzusehen (Abschnitt 1.4). Aus der Nähe gilt:
- **Abstand:** höchstens 8 Blöcke (Config `bestiarium.fundAbstand`)
- **Sichtlinie:** Der Spieler muss das Wesen sehen können, durch Wände zählt es nicht.
- **Dauer:** mindestens 1 Sekunde in dieser Nähe, damit ein kurzes Vorbeirennen am Rand nicht reicht.
- **Kein Buch nötig:** Das Finden funktioniert auch ohne Buch im Inventar.

Beim ersten Fund erscheint über der Schnellleiste „Neuer Eintrag im Bestiarium: Moosbock“, dazu ein leises Blätter-Geräusch. Bei seltenen Arten ist die Meldung golden, bei legendären gibt es zusätzlich einen eigenen Klang.

Ausgenommen sind Wesen, die per Befehl oder Spawn-Ei erzeugt wurden. Sonst ließe sich das Buch im Kreativmodus füllen. Admins können Einträge per Befehl freischalten (Abschnitt 4).

### 1.3 Aussehen

Das Buch öffnet sich als Doppelseite, ähnlich wie ein Vanilla-Buch, aber kleiner und gestaltet wie ein abgegriffenes Notizbuch:
- **Papier:** bräunlich, mit leicht dunkleren Rändern und Stockflecken
- **Einband:** dunkles Leder mit Lesebändchen
- **Schrift:** dunkelbraune „Tinte“ statt Schwarz
- **Zeichnung:** links eine Zeichnung des Wesens im Stil alter Feldbücher. Es gibt nur Tintenlinien und Schraffur in Sepia, keine Farbflächen. Daneben stehen kleine Randnotizen, zum Beispiel ein Pfeil zum Geweih mit „Moos wächst nach“.
- **Text:** rechts Name, Lore und Beobachtungen

**Aufbau des Buchs**

| Teil | Inhalt |
|---|---|
| Titelseite | „Aufzeichnungen aus der Fremde“, Name des Spielers, Anzahl der gefundenen Einträge |
| Inhaltsverzeichnis | Ein Kapitel pro Familie, jedes mit einer Familienseite (seit 2026-12-15, siehe [05-systematik.md](05-systematik.md)) |
| Wesen-Seiten | Eine Doppelseite pro Wesen, Seltenes auf eigenen Seiten |
| Chronik | Die Einträge aus `/fremde chronik`, als handschriftliche Notizen. Damit ist das zurückgestellte Chronik-Buch aus M7 erledigt (**Vorschlag**). |

**Noch nicht gefundene Wesen** stehen als leere Seite mit einem Fragezeichen im Verzeichnis. Seltene und legendäre Arten tauchen dort erst auf, wenn sie gefunden sind. Dass es sie gibt, soll eine Überraschung bleiben.

### 1.4 Inhalt einer Wesen-Seite

**Seit 0.8.0** (Auftrag des Users vom 29.12.2026) bringt jeder Weg anderes Wissen. Vorher führten alle Wege dieselbe Leiter hinauf, und Töten war der schnellste. Alle Zahlen sind Startwerte (Config `bestiarium`).

| Weg | Wie | Was dazukommt |
|---|---|---|
| **Ansehen** (gesichtet) | 1 Sekunde in 8 Blöcken Nähe, oder im Blick bis 24 Blöcke, oder im Fernrohr bis 96 | Nur das Nötigste: Zeichnung, Name, Verhalten, der erste Satz der Notiz |
| **Beobachten** (beobachtet) | insgesamt 10 Sekunden den Blick auf der Art, aus höchstens 12 Blöcken oder durchs Fernrohr bis 96 | Lebensraum, Heimatring, die ganze Notiz, Randnotiz |
| **Länger beobachten** (erforscht) | insgesamt 60 Sekunden | Umgang: wie es kämpft, was es mag, wozu es taugt, ob es sich zähmen lässt |
| **Erlegen** (Anatomie) | das erste; mehrere (Tabelle unten) | beim ersten nur die Beute; danach der Körperbau: Leben, Rüstung, Angriff, feuerfest |
| **Zähmen** | eines zähmen | sofort der Umgang |
| **Zusammenleben** (vertraut) | 10 Minuten mit einem eigenen Tier in 16 Blöcken Nähe | alles: Anatomie, ohne eines zu töten, dazu die Fährte (wo die Art zurzeit lebt, auch ohne vollständige Familie), und der Kennerblick erkennt sie |

- **Ein einzelnes Wesen** bringt höchstens 30 Sekunden Beobachtung, dann braucht es ein anderes. Das gilt nicht für seltene Arten, Fremdfürsten, Aberrationen und Jenseitige.
- **Durchs Fernrohr** steht der Fortschritt über der Schnellleiste, aus der Nähe nicht, das würde im Kampf stören. Im Buch steht er immer.
- **Berühren** (scheren, füttern, Rechtsklick) zählt je Wesen einmal wie 5 Sekunden Beobachtung.
- **Aufgehobene Gegenstände** einer schon gesichteten Art verraten ihre Beute, sonst nichts.
- **Wesen, die man füttern oder berühren, aber nicht behalten kann,** bringen jedes Mal ein Fünftel der Vertrautheit, verborgene und legendäre gleich alles.
- **Moosbock und zahme Kryptiden** merken sich keinen Besitzer. Sie zählen für jeden, der schon eines gezähmt hat.
- **Eigene Wege der Kryptiden** (3 Sekunden Fernrohr, besondere Begegnungen) gelten weiter.
- **Alte Bücher** behalten alles: Was erforscht war, bleibt es, mitsamt der Anatomie.

| Art | So viele erlegen bis zum Körperbau |
|---|---|
| Rudelwesen | 6 |
| Einzelwesen | 4 |
| Großwesen, Kryptiden | 2 |
| Seltene, verborgene und legendäre Arten, Fremdfürsten, Aberrationen und Jenseitige | 1 |

Die Werte beim Körperbau sind Grundwerte, weiter außen sind die Wesen stärker ([01-grundlagen.md](01-grundlagen.md), Abschnitt 4).

**Familien** stehen erst im Buch, wenn mindestens ein Vertreter gefunden ist (User, 29.12.2026). Ihre übrigen Arten stehen dann als „? ? ?“ darin.

Die Angaben zum Lebensraum zeigen die **Heimat** des Wesens, nicht die aktuelle Front. Dass Wesen wandern, sollen Spieler selbst bemerken. Die Chronik hält es fest.

### 1.5 Lore

Die Texte sind Notizen eines namenlosen Grenzgängers, der vor den Spielern in der Fremde unterwegs war. Sie sind kurz (3 bis 5 Sätze), beobachtend und ein wenig unheimlich. Sie erklären keine Spielmechanik, geben aber Hinweise. Beispiel Moosbock:

> *Die Böcke grasen am Waldrand, als hätten sie nie einen Menschen gesehen. Das Moos auf ihrem Rücken ist echt, es wächst und blüht im Frühjahr. Wer leise ist und Moos in der Hand hält, kommt nah heran. Geschoren wachsen sie in wenigen Tagen wieder zu. Das Fell hält wärmer als Wolle.*

Die Lore steht in den Sprachdateien (Deutsch und Englisch). Claude schreibt sie für jedes Wesen.

### 1.6 Zeichnungen

Die Zeichnungen erstellt Claude als PNG mit 128 × 128 Bildpunkten pro Wesen. Sie entstehen per Skript aus dem 3D-Modell: Umriss und Kanten als Tintenlinien, dazu Schraffur für Schatten. Danach werden sie von Hand nachgebessert. Seltene Arten bekommen eine eigene Zeichnung.

Für die Bilder gilt dasselbe wie bei den Modellen: Nach dem Erstellen lege ich eine Vorschau als PNG in `bilder/bestiarium/` ab.

## 2. Seltene Arten

Seltene Arten geben Erkundung einen eigenen Reiz: Wer viel unterwegs ist, findet Dinge, die andere nie zu sehen bekommen. Es gibt drei Stufen.

| Stufe | Was es ist | Wo | Wie selten | Wandert |
|---|---|---|---|---|
| **Selten** | Eigene Art derselben Familie wie ein bekanntes Wesen (anderes Aussehen, eigene Drops), ähnliches Verhalten | wo die verwandte Art vorkommt | etwa 1 von 100 Spawns der verwandten Art | wie die verwandte Art |
| **Verborgen** | Eigene Art mit eigenem Modell | nur in bestimmten Biomen **und** bestimmten Ringen, teils mit Jahreszeit oder Tageszeit | etwa 1 bis 2 Mal pro Spielwoche, wenn man die richtige Gegend absucht | nein, feste Ringe |
| **Legendär** | Einzigartiges Wesen mit besonderen Eigenschaften und Drops | eng begrenzt, mit besonderer Bedingung (z. B. Vollmond) | höchstens eines gleichzeitig in der Welt, danach lange Abklingzeit | nein |

### 2.1 Gemeinsame Regeln

- **Bestiarium:** Jede seltene Art hat einen eigenen Eintrag mit eigener Zeichnung. Alle seltenen Arten sind gleichberechtigte Arten ihrer Familie und zählen für deren Vollständigkeit ([05-systematik.md](05-systematik.md)).
- **Erkundung statt Lager:** Verborgene und legendäre Arten erscheinen nur in Regionen mit **wenig Unruhe** („Still“ oder „Wach“) und nie in bewohnten Gegenden. Wer neue Gegenden erkundet, hat bessere Chancen als jemand, der an einem Ort lange kämpft. Das passt zur Regel „Ruhe für Bauende“, weil Seltene niemanden bedrängen.
- **Keine Eliten:** Seltene Arten werden nie zu Apotheosis-Eliten.
- **Zurückdrängen:** Kills seltener Arten zählen nicht fürs Zurückdrängen. Seltene Arten wie der Silberbock zählen für die verwandte Art, mit der sie erscheinen.
- **Despawn:** Verborgene und legendäre Arten verschwinden nicht, solange ein Spieler in der Nähe ist. Nach 10 Minuten ohne Spieler in der Nähe ziehen sie weiter (sie verschwinden).
- **Kein Spawn-Ei im Kreativmenü** für legendäre Arten, nur per Admin-Befehl.

### 2.2 Spawn-Regeln (Technik)

- **Seltene Arten:** Beim Spawn der verwandten Art wird gewürfelt, ob stattdessen die seltene Art erscheint. Technisch ist sie eine Eigenschaft des Wesens (wie die Farbe beim Irrlicht) mit eigener Textur und eigener Loot-Tabelle.
- **Verborgene Arten:** Der Spawner macht pro Spieler einen eigenen, seltenen Wurf, zusätzlich zu den normalen Spawns. Er zählt nicht zu den normalen Obergrenzen. Pro Region gibt es höchstens eins gleichzeitig.
- **Legendäre Arten:** Der Server würfelt einmal pro Spieltag, ob eine legendäre Art „unterwegs“ ist. Wenn ja, erscheint sie beim nächsten Spieler, der die Bedingungen erfüllt. Danach gilt eine Abklingzeit (Startwert 20 Spieltage), egal ob sie gefunden, getötet oder verpasst wurde.
- **Datapack:** Alles steht in den Wesen-Dateien (Abschnitt 3).

### 2.3 Farbschläge (2026-12-19)

Ein Farbschlag ist dieselbe Art in einer seltenen Farbe, zum Beispiel ein Albino. Anders als die seltenen Arten hat er keine eigenen Drops, kein eigenes Verhalten und keinen eigenen Eintrag. Er zählt als Fund der Grundform und nicht für die Vollständigkeit der Familie.

| Farbschlag | Grundform | Aussehen |
|---|---|---|
| **Albino-Grabwühler** | Grabwühler | cremeweiß, rosa Augen, blasse Streifen |
| **Albino-Staubläufer** | Staubläufer | weißes Gefieder, rosa Beine und Schnabel |
| **Kohlgams** | Reifgams | fast schwarz, helles Gesicht |
| **Rußeule** | Nebeleule | rußschwarz, gelbe Augen |
| **Zimtelster** | Glanzelster | zimtbraun, verblasstes Blau |

- **Häufigkeit (Startwert):** 1 % je Spawn der Grundform, zu jeder Jahreszeit. Farbschläge werden wie seltene Arten nie zur Elite.
- **Bestiarium:** Beim ersten Sehen erscheint eine goldene Meldung im Chat. Auf der Seite der Grundform steht danach „Farbschlag gesehen: Kohlgams“.
- **Zähmen:** Ein gezähmtes Tier behält seine Farbe. Vererbt wird sie nicht (Startwert).
- **Datapack:** `"farbschlag": true` im Eintrag unter `varianten`. Textur `textures/entity/<id>.png`, Name `variante.<ns>.<id>`. Eine Loot-Tabelle braucht es nicht.
- **Befehl:** `/fremde selten fremde:kohlgams` (zählt nicht fürs Bestiarium).
- **Vorschau:** `bilder/modelle/`. **Nicht im Spiel geprüft.** Testplan: [testplans/fremde-farbschlaege.md](testplans/fremde-farbschlaege.md).

## 3. Datapack-Erweiterung

**Seltene Art** in der Datei der verwandten Art (`data/<ns>/fremde/wesen/<wesen>.json`). Die Loot-Tabelle heißt immer `<ns>:entities/<variante>`, die Textur `textures/entity/<variante>.png`:

```json
"varianten": [
  { "id": "bluetendornling", "chance": 0.01, "aktiv": ["fruehling"] }
]
```

`aktiv` ist optional (Standard: alle Jahreszeiten). Pro Spawn wird höchstens eine seltene Art gewürfelt. Sie wird nie zusätzlich zur Elite.

**Verborgene und legendäre Arten** liegen in einem eigenen Ordner `data/<ns>/fremde/selten/<art>.json`, getrennt von den wandernden Wesen:

```json
{
  "seltenheit": "verborgen",
  "verhalten": "neutral",
  "ringe": [1],
  "biome": ["#fremde:ebene"],
  "aktiv": ["herbst"],
  "zeit": "daemmerung",
  "chance": 0.02
}
```

```json
{
  "seltenheit": "legendaer",
  "verhalten": "passiv",
  "ringe": [1, 2],
  "biome": ["#fremde:wald", "#fremde:altwald"],
  "zeit": "nacht",
  "mondphase": "voll",
  "chance_pro_tag": 0.15,
  "abklingzeit_tage": 20
}
```

| Feld | Bedeutung | Standard |
|---|---|---|
| `wesen` | Entity, falls sie anders heißt als die Datei | Dateiname |
| `seltenheit` | `verborgen` oder `legendaer` | – |
| `ringe`, `biome`, `aktiv` | Wo und in welcher Jahreszeit | alle Jahreszeiten |
| `zeit` | `tag`, `nacht`, `daemmerung` oder `immer` | `immer` |
| `lage` | `oberflaeche` und/oder `wasser` | `oberflaeche` |
| `mondphase` | `voll` oder `egal` | `egal` |
| `wetter` | `regen` oder `egal` | `egal` |
| `max_unruhe` | höchste Unruhe-Stufe, in der die Art noch erscheint | `wachsam` |
| `chance` | verborgen: Chance pro Spawnversuch und Spieler | – |
| `chance_pro_tag` | legendär: Chance je Spieltag, dass sie „unterwegs“ ist | – |
| `abklingzeit_tage` | legendär: Pause nach jedem Erscheinen | 20 |

Felder wie `heimatring`, `wanderzeit` und `grenze` gibt es bei verborgenen und legendären Arten nicht, weil sie nicht wandern.

## 4. Befehle (Ergänzung)

| Befehl | Wer | Zweck |
|---|---|---|
| `/fremde bestiarium` | alle | Anzahl gefundener Einträge je Familie, vollständige Familien markiert (falls das Buch fehlt) |
| `/fremde bestiarium freischalten <spieler> <wesen\|alle>` | Admin | Einträge freischalten, z. B. nach einem Fehler |
| `/fremde bestiarium zuruecksetzen <spieler>` | Admin | Bestiarium eines Spielers leeren |
| `/fremde selten <art>` | Admin | Seltene, verborgene oder legendäre Art am eigenen Standort spawnen (zählt nicht fürs Bestiarium) |
| `/fremde legende` | Admin | Stand aller Legenden: unterwegs, Abklingzeit, Anzahl Spieler, für die sie verwirkt ist |
| `/fremde legende <art>` | Admin | Legendäre Art beim eigenen Standort erscheinen lassen |
| `/fremde legende <art> unterwegs` | Admin | Legende sofort „unterwegs“ setzen, sie erscheint dann beim nächsten passenden Spieler |

## 5. Seltene Arten im Grenzland (Welle 1)

Pro Welle kommen ungefähr 5 seltene Arten, 2 bis 3 verborgene Arten und eine legendäre Art dazu. Für das Grenzland sind die folgenden Arten mit M10 umgesetzt (Stand in Abschnitt 6.2).

### 5.1 Seltene Arten

| Art | Erscheint mit | Aussehen | Besonderheit |
|---|---|---|---|
| **Silberbock** | Moosbock | Weißes Fell, silbriges Moos | Geschoren liefert er **Silbermoos**, ein Farbstoff und Zutat für schönere Moosfell-Kleidung |
| **Blütendornling** | Dornling (nur im Frühling) | Dornen voller roter Blüten | Lässt **Dornenblüte** fallen, die Bienen anlockt. Er ist feindlich wie jeder Dornling. |
| **Weiße Krähe** | Aschkrähen | Ganz weiß, helle Augen | Führt ihren Schwarm an. Zahm bringt sie öfter etwas mit, und es ist öfter Wertvolles dabei. |
| **Glimmpilzling** | Pilzling | Leuchtender, bläulicher Hut | Leuchtet im Dunkeln. Lässt **Glimmsporen** fallen, eine kleine Lichtquelle, die man aufstellen kann. |
| **Grünes Irrlicht** | Irrlicht | Grün statt blau oder rot | Führt immer zu einem Versteck mit besserer Beute (eigene Loot-Tabelle) |

### 5.2 Verborgene Arten

Verborgene Arten sind eigene Wesen, die nur an bestimmten Orten leben: in bestimmten Biomen und Ringen, teils nur zu einer Jahreszeit oder Tageszeit. Man findet sie nur, wenn man gezielt danach sucht.

| Art | Wo und wann | Verhalten | Herausforderung | Möglichkeit |
|---|---|---|---|---|
| **Strohwächter** | Ring 1, Ebene, Herbst, in der Dämmerung | neutral | Eine lebendige Vogelscheuche. Sie steht reglos auf Feldern und dreht nur den Kopf. Wer sie angreift, wird mit Krähen beworfen (sie ruft Aschkrähen). | **Strohwächterkopf**: eine bessere Vogelscheuche. Er schützt Felder im Umkreis von 48 statt 16 Blöcken, und in diesem Umkreis spawnen keine Aschkrähen |
| **Nebelkröte** | Ring 1 und 2, Sumpf, Frühling und Sommer, nachts | passiv | Eine große Kröte, die beim Quaken Nebel ausstößt. Im Nebel sieht man kaum etwas. Sie taucht ab, wenn man sich nähert, man muss leise sein (schleichen). | **Nebeldrüse**: Braut-Zutat für einen Trank, der Wesen der Fremde eine Weile nicht auf dich aufmerksam werden lässt |
| **Flusskiesler** | Ring 1, Fluss und Strand, tagsüber | passiv | Ein kleines, otterähnliches Wesen, das taucht und Steine sammelt. Es ist sehr scheu und schnell im Wasser. | Füttert man es mit Fisch, legt es einen **Flusskiesel** ab. Ein Flusskiesel enthält mit kleiner Chance ein Erz-Nugget oder einen Edelstein. Zähmbar. |

### 5.3 Legendäre Art

**Mondhirsch**
- **Wo und wann:** Ring 1 und 2, Wald und Altwald, nur nachts bei Vollmond.
- **Aussehen:** Ein großer, heller Hirsch, dessen Geweih silbrig leuchtet. Er hinterlässt beim Gehen schwach leuchtende Spuren, die nach kurzer Zeit verblassen. Die Spuren sind ein Hinweis, dass er in der Nähe ist.
- **Verhalten:** passiv und sehr scheu. Läuft ein Spieler auf ihn zu, verschwindet er in einem Lichtschimmer und taucht ein Stück weiter wieder auf. Nur wer sich schleichend nähert, kommt heran.
- **Die Wahl:**
  - **Berühren** (Rechtsklick, mit leerer Hand): Der Hirsch senkt den Kopf und gibt dir den **Mondsegen**. Das ist ein Tag Nachtsicht und Glück, und Wesen der Fremde sind für diese Zeit dir gegenüber friedlicher (feindliche Wesen greifen erst an, wenn du sie angreifst). Dazu fällt ein **Mondsplitter**, ein seltenes Schmuck- und Verzauberungsmaterial. Pro Spieler gibt es das nur einmal pro Erscheinen.
  - **Erlegen:** Er ist schwer zu treffen, weil er bei Treffern springt. Wer es schafft, bekommt das **Mondgeweih**, ein mächtiges Material, zum Beispiel für ein Curios-Amulett mit Nachtsicht und mehr Schaden gegen Wesen der Fremde. Der Preis: Die Region fällt sofort auf „Erwacht“, und der Mondhirsch kehrt für diesen Spieler nie wieder.
- **Abklingzeit:** 20 Spieltage nach jedem Erscheinen.

## 5b. Seltene Arten der Wildnis (Welle 2d)

Für die Wildnis (Ring 2) kommen 5 seltene Arten, 2 verborgene Arten und eine legendäre Art dazu. Sie folgen denselben Regeln wie im Grenzland (Abschnitte 2 und 3). Alle Werte sind Startwerte und im Datapack änderbar.

### 5b.1 Seltene Arten

| Art | Familie | Erscheint mit | Aussehen | Besonderheit |
|---|---|---|---|---|
| **Nordlichtwolf** | Wolfsartige | Frostwolf (nur im Winter) | Dunkles Fell, das grün und violett schimmert, leuchtet schwach | Lässt **Nordlichtfell** fallen (Farbstoff: grün und violett, Zutat für spätere Winterkleidung). Welpen lassen sich wie Frostwolf-Welpen zähmen. |
| **Königinhummel** | Kerfe | Wabenhummel | Größer, goldgelb, mit Krone aus Härchen | Mit Dornenblüte gefüttert gibt sie **Gelée royale** statt Fremdhonig: eine Speise, die stark sättigt und kurz Regeneration gibt |
| **Kristallschnecke** | Tiefenwesen | Erzschnecke | Gehäuse aus Amethyst | Ihre Spur zeigt nicht zu gewöhnlichem Erz, sondern zu **Diamant, Smaragd und Amethyst**. Ihr Gehäuse enthält Amethystsplitter. |
| **Sternfalter** | Kerfe | Glutfalter | Nachtblaue Flügel mit hellen Punkten, leuchtet | Setzt kein Glutfeuer. Lässt **Sternstaub** fallen (ergibt Glowstonestaub). |
| **Moosschild** | Kolosse | Steinschild | Panzer dicht mit Moos und Blüten bewachsen | Lässt Moosblöcke und Blumen fallen statt nur Steinschuppen |

### 5b.2 Verborgene Arten

| Art | Familie | Wo und wann | Verhalten | Herausforderung | Möglichkeit |
|---|---|---|---|---|---|
| **Dünenfuchs** | Wolfsartige | Ring 2, Wüste und Badlands, nachts | passiv | Ein kleiner Fuchs mit sehr großen Ohren. Er ist scheu und flieht vor Spielern, die nicht schleichen. | Zähmbar mit Kaninchen. Zahm hört er eingegrabene Sandläufer: In 16 Blöcken leuchten sie auf. Alle paar Minuten gräbt er ein **Fundstück** aus (Töpferscherben, Goldnuggets, Knochen, selten etwas Besseres). |
| **Frostmotte** | Kerfe | Ring 2, kalte und verschneite Biome, Winter, nachts | passiv | Eine große, weiße Motte, die zu Lichtquellen fliegt und sie umkreist. Fliegt davon, wenn man sich schnell nähert. | Lässt **Reifstaub** fallen. Daraus wird die **Reiflaterne**: kaltes Licht (Stufe 11), bei dem Schnee und Eis nicht schmelzen. |

### 5b.3 Legendäre Art

**Hainträger**
- **Familie:** Kolosse.
- **Wo und wann:** Ring 2 und 3, Ebene, Wald und Berge, nur tagsüber bei Regen.
- **Aussehen:** Ein riesiger, uralter Panzerkoloss. Auf seinem Panzer wächst ein kleiner Hain mit Moos, Farnen und einem blühenden Baum.
- **Verhalten:** passiv, sehr langsam, zieht ruhig durch die Landschaft. Wenn der Regen aufhört, zieht er weiter (verschwindet).
- **Die Wahl:**
  - **Pflücken** (Rechtsklick mit leerer Hand): Du bekommst eine **Hainblüte**. Pro Spieler gibt es das nur einmal pro Erscheinen. Eingepflanzt lässt sie Feldfrüchte und Setzlinge im Umkreis von 4 Blöcken schneller wachsen. Das ist eine Belohnung für Bauende.
  - **Erlegen:** Er hat sehr viel Leben und eine starke Rüstung, Pfeile prallen ab. Wer es schafft, bekommt den **Uraltpanzer**, ein Material für spätere Rüstung. Der Preis: Die Region fällt sofort auf „Erwacht“, und der Hainträger kehrt für diesen Spieler nie wieder.
- **Abklingzeit:** 20 Spieltage nach jedem Erscheinen.

**Neues Feld im Datapack:** `wetter` mit `regen` oder `egal` (Standard). Bei `regen` erscheint die Art nur, wenn es am Spieler regnet.

## 5c. Seltene Arten der Tiefen Fremde (Welle 3d)

**Stand:** Vorschlag vom 2026-12-15, umgesetzt mit den Startwerten unten (Stand in Abschnitt 6.4). Für die Tiefe Fremde (Ring 3) kommen 5 seltene Arten, 3 verborgene Arten und eine legendäre Art dazu. Sie folgen denselben Regeln wie in Grenzland und Wildnis (Abschnitte 2 und 3). Alle Zahlen sind Startwerte und im Datapack änderbar. Die Belohnungen sind bewusst Komfort, Material oder Deko, keine Kampfboni.

### 5c.1 Seltene Arten

| Art | Familie | Erscheint mit | Aussehen | Besonderheit |
|---|---|---|---|---|
| **Goldhorn** | Hufwild | Hornträger | Sandfarbenes Fell, goldglänzende Hörner | Zahm schneller und sprungkräftiger als ein Hornträger, mit gleich großer Truhe. Lässt **Goldhornspäne** fallen (ergeben je 2 Goldnuggets). |
| **Honigbär** | Bären | Aschbär | Goldbraunes Fell, heller Bauch | Im Winter liegt neben ihm ein großer **Honigvorrat**: immer mit Honigflasche, manchmal mit Gelée royale. Im Frühling ist er nicht hungrig, er bleibt neutral. |
| **Juwelkäfer** | Kerfe | Bernsteinkäfer | Panzer wie geschliffener Smaragd | Zahm gibt er statt Erz-Nuggets Lapislazuli, Quarz und selten einen Smaragd (gleiche Chance von 5 % je Bruchstein). |
| **Weißfalke** | Greifvögel | Sturmfalke (als einer des Paars) | Schneeweißes Gefieder, dunkle Flügelspitzen | Das Ei aus seinem Nest schlüpft als Weißfalke. Zahm markiert er in 32 statt 24 Blöcken und lässt auch verborgene Arten leuchten. |
| **Perlmuttschlinge** | Fangarmwesen | Gezeitenschlinge | Perlmuttschimmernder Leib, helle Saugnäpfe | Feindlich wie jede Gezeitenschlinge. Lässt 2 bis 3 Gezeitenperlen fallen und den Deko-Block **Perlmutt**. |

### 5c.2 Verborgene Arten

| Art | Familie | Wo und wann | Verhalten | Herausforderung | Möglichkeit |
|---|---|---|---|---|---|
| **Felsenmurmel** | Kleinpelze | Ring 3, Berge und Bergwiesen, Sommer, tagsüber | passiv | Ein murmeltierartiges Wesen, das auf Felsen Wache hält. Sieht es einen Spieler, der nicht schleicht, pfeift es und verschwindet in seinem Bau (es wird unsichtbar und taucht ein Stück weiter wieder auf). | Zähmbar mit Süßbeeren. Zahm pfeift es, wenn sich ein feindliches Wesen der Fremde auf 16 Blöcke nähert. Das ist eine Frühwarnung für Bauende. |
| **Tiefennautilus** | Fangarmwesen | Ring 3, Tiefsee, nachts | passiv | Ein Kopffüßer mit spiralförmigem Gehäuse, der tief unten schwebt. Bei Gefahr zieht er sich in sein Gehäuse zurück und sinkt ab. Im Dunkeln findet man ihn nur mit Licht unter Wasser, zum Beispiel mit Glimmhaut. | Füttert man ihn mit Fisch, lässt er eine **Nautilusschale** zurück (Vanilla-Gegenstand, Zutat für den Aquisitor). Höchstens einmal pro Spieler und Begegnung. |
| **Moosmorchel** | Pilzvolk | Ring 3, Üppige Höhlen, immer | passiv | Ein kleines Pilzwesen, das Leuchtbeeren und Moos pflegt. Es versteckt sich bei Gefahr im Moos (wird zum Moosblock und erst bei Ruhe wieder lebendig). | Lässt **Morchelsporen** fallen. Auf Moos gestreut lassen sie dort nach und nach Leuchtbeeren, Azaleen und Moosteppich wachsen. Damit kann man Höhlen begrünen. |

### 5c.3 Legendäre Art

**Neumondqualle**
- **Familie:** Fangarmwesen.
- **Wo und wann:** Ring 3, Tiefsee, nur nachts bei Neumond. Das Gegenstück zum Mondhirsch, der bei Vollmond erscheint.
- **Aussehen:** Eine riesige, durchscheinende Qualle, etwa 5 Blöcke breit, mit langen, leuchtenden Fangfäden. Lichtringe laufen durch ihren Schirm. Über ihr steigen leuchtende Bläschen zur Oberfläche auf. Das ist der Hinweis, dass sie in der Nähe ist.
- **Verhalten:** passiv. Sie schwebt langsam in der Tiefe und steigt hin und wieder fast bis zur Oberfläche auf. Wer ihre Fangfäden berührt, wird genesselt wie von einer Lichtqualle. Wer schleichend heranschwimmt, kommt gefahrlos zu ihrem Schirm.
- **Die Wahl:**
  - **Berühren** (Rechtsklick auf den Schirm, mit leerer Hand): Du bekommst den **Tiefensegen**. Er hält einen Tag lang und gibt Wasseratmung und Unterwassersicht, und Wesen der Fremde im Wasser sind dir gegenüber friedlicher (sie greifen erst an, wenn du sie angreifst). Dazu fällt eine **Tiefenperle**, ein seltenes Schmuck- und Verzauberungsmaterial. Pro Spieler gibt es das nur einmal pro Erscheinen.
  - **Erlegen:** Unter Wasser schwer, ihre Fangfäden nesseln jeden, der zu nah kommt, und sie sinkt bei Treffern ab. Wer es schafft, bekommt die **Quallenkrone**, das Material für den Quallenhelm mit Wasseratmung ([07-ausruestung.md](07-ausruestung.md)). Der Preis: Die Region fällt sofort auf „Erwacht“, und die Neumondqualle kehrt für diesen Spieler nie wieder.
- **Abklingzeit:** 20 Spieltage nach jedem Erscheinen. Tageswurf 15 %, wie bei Mondhirsch und Hainträger.

### 5c.4 Was technisch dazukommt

- **Datapack:** `mondphase` bekommt den Wert `neu` (bisher `voll` und `egal`). Die Lage verborgener Arten bekommt `untergrund` (bisher `oberflaeche` und `wasser`), für die Moosmorchel.
- **Seltene Arten tragen:** Hornträger und Gezeitenschlinge können bisher keine seltene Art tragen. Das rüste ich nach, wie in Welle 2d bei Frostwolf und Erzschnecke. Aschbär, Bernsteinkäfer und Sturmfalke können es schon.
- **Weißfalke:** Er ersetzt mit 1 % einen Falken des Paars. Das Ei in seinem Nest ist dann ein Weißfalken-Ei.
- **Neue Gegenstände:** Goldhornspäne, Perlmutt (Block), Morchelsporen, Tiefenperle, Quallenkrone. Die Nautilusschale ist ein Vanilla-Gegenstand.
- **Bestiarium:** Danach sind es 66 Arten. Pilzvolk, Kleinpelze, Hufwild, Bären, Kerfe und Greifvögel bekommen je eine Art, die Fangarmwesen drei.

### 5c.5 Offene Fragen

Umgesetzt ist jeweils der Vorschlag: Neumondqualle in der Tiefsee, der Weißfalke markiert auch verborgene Arten, die Felsenmurmel warnt nur vor Wesen der Fremde. Alles lässt sich noch ändern.

1. **Neumondqualle oder ein anderes Thema?** Die Legende der Tiefen Fremde könnte auch an Land leben, zum Beispiel in den Bergen bei Gewitter. Ich habe die Tiefsee gewählt, weil sie zum Ring passt und den Vollmond-Hirsch spiegelt.
2. **Weißfalke markiert verborgene Arten:** Das erleichtert die Suche nach Seltenem. Ist dir das zu stark, markiert er nur feindliche Wesen wie der Sturmfalke.
3. **Felsenmurmel als Frühwarnung:** passt zu „Ruhe für Bauende“. Soll es auch vor Vanilla-Monstern warnen oder nur vor Wesen der Fremde?

## 5d. Seltene Arten des Unbekannten (Welle 4d)

**Stand:** Vorschlag vom 2026-12-15, umgesetzt mit den Startwerten aus Abschnitt 6.5. Für das Unbekannte (Ring 4) kommen 5 seltene Arten, 3 verborgene Arten und eine legendäre Art dazu. Sie folgen denselben Regeln wie in den inneren Ringen (Abschnitte 2 und 3). Alle Zahlen sind Startwerte und im Datapack änderbar. Die Belohnungen sind Komfort, Material oder Deko, keine Kampfboni.

### 5d.1 Seltene Arten

| Art | Familie | Erscheint mit | Aussehen | Besonderheit |
|---|---|---|---|---|
| **Prachtläufer** | Laufvögel | Riesenläufer | Türkises Gefieder mit rostroten Schwingen, langer Federschopf | Zahm noch schneller als ein Riesenläufer und sprungkräftiger. Lässt **Prachtfedern** fallen (türkiser Farbstoff und Rüstungsbesatz). |
| **Gletscherbär** | Bären | Firnbär | Eisblaues, fast durchscheinendes Fell, Eiszacken auf dem Rücken | Verhält sich wie ein Firnbär. Lässt zusätzlich **Blaueis** fallen (Vanilla, für Eisstraßen). |
| **Prismenhäuter** | Tiefenwesen | Kristallhäuter | Klare Kristalle mit Regenbogenschimmer statt violetter | Spiegelt wie jeder Kristallhäuter. Lässt den Deko-Block **Prismenkristall** fallen, der leuchtet. |
| **Blütenwanderer** | Kolosse | Wanderer der Weite | Auf seinem Rücken blühen Kirschbäumchen und Azaleen | Die Ernte auf seinem Rücken gibt Blumen und Setzlinge statt Saaten: Kirschsetzlinge, blühende Azaleen, Sporenblüten, Kannenpflanzen-Kapseln. |
| **Moosriese** | Hünen | Riese | Moosbewachsen, Farne und ein Bäumchen auf den Schultern, grünlicher Bart | Wird auch bei Unruhe nie feindlich und wirft nie. Lässt Moosblöcke und Azaleen fallen, dazu Riesenknochen. |

### 5d.2 Verborgene Arten

| Art | Familie | Wo und wann | Verhalten | Herausforderung | Möglichkeit |
|---|---|---|---|---|---|
| **Eiskauz** | Greifvögel | Ring 4, Schnee-Biome, nachts | passiv | Ein kleiner, schneeweißer Kauz, der reglos auf verschneiten Ästen sitzt. Nur seine gelben Augen verraten ihn. Kommt ein Spieler heran, ohne zu schleichen, fliegt er lautlos davon und landet ein Stück weiter. | Zähmbar mit rohem Kabeljau oder Lachs. Zahm schenkt er seinem Besitzer nachts **Nachtsicht**, solange er in der Nähe ist. |
| **Echoschnecke** | Tiefenwesen | Ring 4, Tiefes Dunkel, immer | passiv | Eine dunkle Schnecke mit einem Gehäuse aus Sculk, das türkis pulsiert. Sie lebt dort, wo der Wärter wacht. Erschreckt zieht sie sich in ihr Gehäuse zurück. | Füttert man sie mit Amethystscherben, lässt sie eine **Echoscherbe** zurück (Vanilla, Zutat für den Bergungskompass). Einmal pro Spieler und Begegnung. |
| **Sternling** | Lichtgeister | Ring 4, überall an der Oberfläche, nachts bei klarem Himmel | passiv | Ein kleines Lichtwesen, das wie eine Sternschnuppe vom Himmel fällt. Es hüpft umher und flieht schnell vor jedem, der nicht schleicht. | Wer ihn schleichend erreicht und berührt, darf sich etwas wünschen: Er verrät eine Art, die im Bestiarium noch fehlt (Abschnitt 5d.5), und gibt etwas Sternstaub. Fehlt keine mehr: **Sternenglück** (Glück für einen Spieltag). Danach steigt er zum Himmel auf. |

### 5d.3 Legendäre Art

**Sternenrochen**
- **Familie:** Himmelsrochen. Das Gegenstück zum Wolkenrochen: Er bannt nicht, er schützt.
- **Wo und wann:** Ring 4, überall an der Oberfläche, nur nachts bei klarem Himmel.
- **Aussehen:** Ein riesiger Rochen, etwa 8 Blöcke breit, nachtblau mit einem Muster aus leuchtenden Sternen. Er zieht einen Schweif aus Sternenstaub hinter sich her. Das ist der Hinweis, dass er in der Nähe ist.
- **Verhalten:** passiv. Er gleitet in weiten Kreisen hoch über dem Land. Wer still steht und schleicht, weckt seine Neugier: Er sinkt herab, bis man ihn berühren kann. Wer sich aufrecht bewegt, verscheucht ihn, er steigt wieder auf.
- **Die Wahl:**
  - **Berühren** (Rechtsklick mit leerer Hand): Du bekommst den **Himmelssegen**. Er hält einen Tag lang: Himmelsjäger beachten dich nicht, Bannfelder wirken nicht auf dich, und Stürze tun dir nichts. Dazu fällt eine **Sternenschuppe**, ein seltenes Material. Pro Spieler einmal je Erscheinen.
  - **Erlegen:** Er hat viel Leben und steigt bei Treffern auf. Wer es schafft, bekommt die **Sternenhaut**, das Material für die Sternenschwingen, Elytren mit doppelter Haltbarkeit ([07-ausruestung.md](07-ausruestung.md)). Der Preis: Die Region fällt sofort auf „Erwacht“, und der Sternenrochen kehrt für diesen Spieler nie wieder.
- **Abklingzeit:** 20 Spieltage nach jedem Erscheinen. Tageswurf 15 %, wie bei den anderen Legenden. Bei Tagesanbruch zieht er weiter.

### 5d.4 Was technisch dazukommt

- **Datapack:** `wetter` bekommt den Wert `klar` (bisher `regen` und `egal`), für Sternling und Sternenrochen.
- **Seltene Arten tragen:** Riesenläufer (und damit alle Reittiere) und der Wanderer der Weite können bisher keine seltene Art tragen. Das rüste ich nach. Riese, Firnbär und Kristallhäuter können es schon.
- **Neue Gegenstände:** Prachtfeder, Prismenkristall (Block), Sternenschuppe, Sternenhaut. Blaueis und Echoscherbe sind Vanilla.
- **Neuer Effekt:** Himmelssegen.
- **Bestiarium:** Danach sind es 84 Arten. Laufvögel, Bären, Kolosse, Hünen, Greifvögel, Lichtgeister und Himmelsrochen bekommen je eine Art, die Tiefenwesen zwei.

### 5d.5 Entschieden (User, 2026-12-19)

1. **Himmelssegen:** bleibt, ein Spieltag ohne Flugbann.
2. **Echoscherbe:** bleibt als Gabe der Echoschnecke.
3. **Sternling:** bekommt eine eigene Belohnung. Er verrät eine Art, die im Bestiarium noch fehlt, mit Ring und Jahreszeit (Meldung im Chat). Er wählt zufällig, bevorzugt Arten, die gerade irgendwo von selbst vorkommen. Fehlt keine mehr, gibt er weiter Glück für einen Spieltag. Sternstaub gibt es immer.

## 5e. Seltene Art der Höhlen (2026-12-21)

| Art | Familie | Wo und wann | Verhalten | Beschreibung | Besonderheit |
|---|---|---|---|---|---|
| **Menschenfischlein** | Lurche | Ring 2 und 3, Tropfstein- und üppige Höhlen, immer | passiv, verborgen (0,6 % je Spawnversuch) | Ein bleicher, blinder Grottenolm mit roten Kiemenbüscheln, im Volk Menschenfischlein genannt. Lebt im Wasser wie an Land und ertrinkt nicht. | Flieht vor Spielern mit einer Lichtquelle in der Hand (8 Blöcke), wer im Dunkeln kommt, wird nur beschnuppert. Lässt **Olmhaut** fallen: mit einer Glasflasche ein langer Trank der Nachtsicht. |

Alle Werte sind Startwerte. Wie alle seltenen Arten zieht es nach einer Weile ohne Spieler in der Nähe weiter.

## 5f. Seltene Arten aus Sumpf und Stollen (2026-12-21)

| Art | Familie | Wo und wann | Verhalten | Beschreibung | Besonderheit |
|---|---|---|---|---|---|
| **Unkenkönig** | Lurche | Ring 1 und 2, Sumpf, Dämmerung, an Land und im Wasser | passiv, verborgen (0,4 % je Spawnversuch) | Eine Unke, gebaut wie die Nebelkröte: dunkel graugrüner Rücken, feuerroter Bauch mit schwarzen Flecken, goldene Augen und eine kleine goldene Krone. | Solange er lebt, greifen Moorgänger in 16 Blöcken keine Spieler an. Wer ein weißes Tuch (weißer Teppich oder weiße Wolle) neben ihm fallen lässt, auf das legt er seine **Unkenkrone** und zieht kurz darauf weiter, einmal je König. Wer die Krone bei sich trägt, hat Glück (Effekt Glück). Wer ihn tötet, hat einen Spieltag lang Pech. |
| **Gütel** | Berggeister (Kryptiden) | Ring 2 und 3, Untergrund unter allen Biomen | neutral, verborgen (0,5 % je Spawnversuch) | Ein kleiner Grubengeist, gebaut wie der Bergmönch, aber zwergengroß, in brauner Kutte mit roter Zipfelkappe und Grubenlicht. | Siehe [10-kryptiden.md](10-kryptiden.md), Abschnitt 3.7: klopft an die Wand, wo Erz liegt. Nicht zu verletzen. |

Alle Werte sind Startwerte. Wie alle seltenen Arten ziehen beide nach einer Weile ohne Spieler in der Nähe weiter.

## 6. Umsetzung

Das Bestiarium und die seltenen Arten bekommen zwei eigene Meilensteine. Sie kommen nach dem Rest von Welle 1. Die seltenen Arten des Grenzlands gehören danach zu Welle 1.

| Meilenstein | Inhalt | Abnahme |
|---|---|---|
| M9 | Bestiarium: Gegenstand, Fund-Erkennung, Speicherung pro Spieler, Notizbuch-Oberfläche, Wissensstufen, Chronik-Seiten. Zeichnungen und Lore für die 7 Grenzland-Wesen | Ein Wesen in 8 Blöcken Nähe wird nach 1 Sekunde eingetragen. Das Buch zeigt Zeichnung und Lore. Spawn-Eier tragen nichts ein. |
| M10 | Seltene Arten: seltene Arten mit Wurf beim Spawn der verwandten Art, eigener Wurf für verborgene Arten, Legenden mit Abklingzeit. Die Grenzland-Arten aus Abschnitt 5 | Die Arten erscheinen nur unter ihren Bedingungen, nie in bewohnten oder unruhigen Gegenden, und landen im Bestiarium |

Danach bekommt jede weitere Welle ihre Bestiarium-Einträge und seltenen Arten gleich mit.

### 6.1 Stand M9 (Bestiarium, 2026-12-14)

Umgesetzt mit den Vorschlägen aus Abschnitt 1:
- **Gegenstand** `fremde:bestiarium`: formlos herstellbar aus Buch, Leder und Kohle (oder Holzkohle). Jeder Spieler bekommt es einmalig beim ersten Fund geschenkt. Ist das Inventar voll, fällt es vor ihm auf den Boden.
- **Finden:**
  - Bedingungen: höchstens 8 Blöcke Abstand, Sichtlinie, mindestens 1 Sekunde in Sicht.
  - Jedes einzelne Wesen zählt pro Spieler nur einmal. Die Zählung prüft alle 10 Ticks.
  - Wesen aus Spawn-Ei, `/summon`, `/fremde spawn`, Spender oder Eimer zählen für nichts im Bestiarium, auch nicht beim Erlegen.
- **Wissensstufen:**
  - **Gesichtet:** Zeichnung, Name, Art und Lore.
  - **Beobachtet:** zusätzlich der Lebensraum. Erreicht nach 5 Funden oder einer Interaktion (Rechtsklick, Scheren, Füttern).
  - **Erforscht:** zusätzlich der Nutzen. Erreicht durch Erlegen, Zähmen oder Aufheben eines typischen Gegenstands (Moosfell, Dornenfaser, Distelfell, Krähenfeder, Sporenbeutel). Das Aufheben zählt nur, wenn das Wesen schon gesichtet ist. Ein Gegenstand verrät also kein unbekanntes Wesen.
  - Erlegen oder Zähmen eines unbekannten Wesens trägt es direkt als erforscht ein.
- **Meldung:** über der Schnellleiste, dazu ein Blätter-Geräusch („Neuer Eintrag im Bestiarium: Moosbock“, „Bestiarium ergänzt: Moosbock (Lebensraum)“).
- **Speicherung:** am Spieler (Attachment), bleibt nach dem Tod erhalten.
- **Buch:**
  - Titelseite mit Name, Anzahl und Spieltag.
  - Inhaltsverzeichnis mit anklickbaren Kapiteln und „gefunden/gesamt“. Seit 2026-12-15 ist ein Kapitel eine Familie ([05-systematik.md](05-systematik.md)).
  - Eine Doppelseite pro Wesen, unbekannte Wesen als Fragezeichen ohne Namen.
  - Am Ende die Chronik (die letzten 40 Einträge).
  - Blättern mit den Pfeilen, mit den Pfeiltasten oder Bild auf/ab. „Inhalt“ oben links springt zum Verzeichnis.
  - Das Buch hält das Spiel im Einzelspieler nicht an.
- **Grafik:**
  - Die Zeichnungen erzeugt `werkzeuge/bestiarium.py` aus den 3D-Modellen: Umriss und Kanten als Linien, Farbwechsel der Textur als feine Linien, Schatten als Schraffur.
  - Das Buch hat bräunliches Papier mit Stockflecken, einen Ledereinband und ein rotes Lesebändchen am rechten Rand.
  - Vorschau: `bilder/bestiarium/doppelseite_moosbock.png` und `bilder/bestiarium/zeichnungen.png`. Die Vorschau setzt den Text mit einer Serifenschrift, im Spiel steht er in der Minecraft-Schrift.
  - Die Randnotizen an den Zeichnungen (Abschnitt 1.3) sind seit 2026-12-17 umgesetzt, siehe Abschnitt 6.6.
- **Lore:** für die 7 Grenzland-Wesen auf Deutsch und Englisch, in den Sprachdateien unter `bestiarium.fremde.<wesen>.{art,lore,lebensraum,nutzen}`.
- **Befehle:** `/fremde bestiarium` für alle, dazu für Admins `/fremde bestiarium freischalten <spieler> <wesen|alle>` (setzt auf „erforscht“) und `/fremde bestiarium zuruecksetzen <spieler>`.
- **Config:** `bestiarium.fundAbstand`, `bestiarium.fundDauerTicks`; seit 0.8.0 dazu die Werte aus Abschnitt 1.4 (Liste in [01-grundlagen.md](01-grundlagen.md)).
- **Tests:** 5 neue GameTests:
  - Fund nach 1 Sekunde, zu weit weg zählt nicht
  - Spawn-Ei und Befehl zählen nicht
  - Wissensstufen
  - Buchinhalt, Netzwerkpaket und Speichern
- **Nicht im Spiel geprüft:** die Buchoberfläche selbst. Den Client kann ich hier nicht starten. Die Tests decken den Server-Teil und das Paket ab.

### 6.2 Stand M10 (seltene Arten, 2026-12-15)

Umgesetzt wie in Abschnitt 5 vorgeschlagen:
- **5 seltene Arten** (je 1 % pro Spawn der verwandten Art): Silberbock, Blütendornling (nur im Frühling), Weiße Krähe, Glimmpilzling, Grünes Irrlicht. Eigene Textur, eigene Loot-Tabelle (Grundbeute plus Extra), eigener Bestiarium-Eintrag in der Familie.
- **3 verborgene Arten:** Strohwächter, Nebelkröte, Flusskiesler. Eigener Wurf pro Spawnversuch und Spieler, unabhängig vom normalen Spawner.
- **Legende Mondhirsch:** Tageswurf 15 % auf „unterwegs“, erscheint dann beim nächsten Spieler, für den alle Bedingungen passen. Danach 20 Spieltage Abklingzeit.
- **Gemeinsame Regeln:**
  - Nie in bewohnten Gegenden (Zivilisation ab 30 %) und nie über der Unruhe-Stufe „Wachsam“.
  - Höchstens eine seltene Art gleichzeitig pro Region.
  - Ohne Spieler in 64 Blöcken ziehen verborgene und legendäre Arten nach einem halben Spieltag weiter (Rauchwölkchen). Benannte bleiben.
  - Sie zählen weder für die Spawn-Obergrenzen noch fürs Zurückdrängen.
- **Neue Gegenstände:** Silbermoos (→ 2 weißer Farbstoff), Dornenblüte (→ 2 rosa Farbstoff, Bienenfutter), Glimmsporen (aufstellbar, Lichtstufe 9), Strohwächterkopf (Block), Nebeldrüse, Flusskiesel (Rechtsklick: aufbrechen), Mondsplitter, Mondgeweih.
- **Trank der Unbemerktheit:** Seltsamer Trank + Nebeldrüse (3 Minuten), mit Redstone 8 Minuten. Feindliche und neutrale Wesen der Fremde nehmen dich nicht ins Visier, bis du eines angreifst. Der Mondsegen wirkt genauso, dazu +1 Glück und Nachtsicht für einen Tag.
- **Bestiarium:** Die seltenen Arten standen zuerst im Kapitel „Legenden“ bzw. im Kapitel ihres Rings. Seit 2026-12-15 stehen sie in ihrer Familie ([05-systematik.md](05-systematik.md)). Den Mondhirsch zu berühren trägt ihn als „erforscht“ ein.
- **Config:** `selten.aktiv`, `selten.faktorVerborgen`, `selten.faktorLegenden`, `kraehen.strohwaechterkopfRadius`.
- **Tests:** 11 neue GameTests (seltene Arten, Bedingungen, Legenden-Abklingzeit, Segen, Erlegen, Trank, Flusskiesler, Strohwächter und -kopf, Bestiarium).
- **Vorschau:** `bilder/modelle/` (neue Wesen und seltene Arten, `strohwaechterkopf.png`), `bilder/gegenstaende.png`, `bilder/bestiarium/zeichnungen.png`.

**Selbst festgelegt** (alles im Datapack oder in der Config änderbar):
- Chancen: Strohwächter 2 %, Nebelkröte und Flusskiesler je 0,4 % pro Spawnversuch.
- Nebel der Nebelkröte: Blindheit für 4 Sekunden bei nicht schleichenden Spielern im Umkreis von 6 Blöcken, alle 10 bis 20 Sekunden.
- Mondhirsch: weicht Treffern zu 50 % mit einem Sprung aus, verschwindet bei Tagesanbruch. Nur durch Spieler-Kill verwirkt.
- Flusskiesler: Fisch (Kabeljau, Lachs), ein Kiesel höchstens alle 5 Minuten, Zähmchance wie beim Moosbock; nicht züchtbar.
- Grünes Versteck: Beute wie Ring 2 mit mehr Ziehungen. Weiße Krähe: halbe Wartezeit zwischen Mitbringseln, eigene wertvollere Tabelle.

Randnotizen: Abschnitt 6.6. Mondgeweih-Amulett und Silbermoos: siehe [07-ausruestung.md](07-ausruestung.md).

**Nicht im Spiel geprüft:** Aussehen und Animationen, Schwimmen und Abtauchen, die Sprünge des Mondhirschs, Sounds.

### 6.3 Stand Welle 2d (seltene Arten der Wildnis, 2026-12-15)

Umgesetzt wie in Abschnitt 5b beschrieben:
- **5 seltene Arten** (je 1 % pro Spawn der verwandten Art): Nordlichtwolf (nur im Winter), Königinhummel, Kristallschnecke, Sternfalter, Moosschild. Frostwolf und Erzschnecke können dafür jetzt seltene Arten tragen, wie vorher schon die neutralen Wesen.
- **2 verborgene Arten:** Dünenfuchs (Chance 0,4 % je Spawnversuch) und Frostmotte (0,6 %).
- **Legende Hainträger:** Tageswurf 15 %, erscheint nur tagsüber bei Regen. 30 Sekunden nach dem Ende des Regens zieht er weiter, damit er bei kurzen Regenpausen nicht sofort verschwindet.
- **Neues Datapack-Feld** `wetter` (`regen` oder `egal`).
- **Neue Gegenstände:** Nordlichtfell (→ 2 grüner Farbstoff, mit Knochenmehl 2 violetter), Gelée royale (Nahrung 8, Regeneration II für 8 Sekunden), Sternstaub (→ 2 Glowstonestaub), Reifstaub, Reiflaterne (Licht 11, Rezept wie eine Laterne mit Reifstaub statt Fackel), Hainblüte, Uraltpanzer.
- **Hainblüte:** Bei jedem ihrer Zufallsticks bekommen alle Feldfrüchte und Setzlinge im Umkreis von 4 Blöcken (eine Ebene darüber und darunter) einen zusätzlichen Zufallstick. Sie wachsen dadurch etwa doppelt so schnell. Licht und andere Bedingungen gelten weiter.
- **Dünenfuchs:** zahm prüft er alle 2 Sekunden, ob eingegrabene Sandläufer in 16 Blöcken sind (Leuchten für 3 Sekunden), und gräbt alle 5 Minuten ein Fundstück aus (Töpferscherben, Goldnuggets, Knochen, selten Smaragd oder Diamant). Zahme Füchse sperren keine Region für andere seltene Arten und lassen das Schneehermelin nicht fiepen. Das gilt jetzt auch für zahme Flusskiesler.
- **Frostmotte:** sucht alle 2 Sekunden die nächste Lichtquelle ab Stufe 10 in 12 Blöcken und umkreist sie. Flieht vor Spielern in 5 Blöcken, die nicht schleichen.
- **Hainträger:** 300 Leben, Rüstung 16, Geschosse prallen ab. Erlegt: Uraltpanzer, Moos und Setzlinge.
- **Tests:** 7 neue GameTests. Den bestehenden Test, der alle Wesen spawnt, habe ich auf ein kompaktes Raster umgestellt. Die lange Reihe ragte je nach Lage des Tests in nicht geladene Chunks.
- **Vorschau:** `bilder/modelle/` (duenenfuchs, frostmotte, haintraeger und die fünf seltenen Arten), `bilder/gegenstaende.png`, `bilder/bestiarium/zeichnungen.png`.

**Selbst festgelegt:** alle oben genannten Chancen, Werte und Rezepte.

**Ausrüstung:** Uralter Harnisch und Besatz aus Nordlichtfell, siehe [07-ausruestung.md](07-ausruestung.md).

**Nicht im Spiel geprüft:** Aussehen und Animationen, das Kreisen der Frostmotte, das Folgen des Fuchses, die Größe des Hainträgers im Gelände, die Laterne als hängende Variante.

### 6.4 Stand Welle 3d (seltene Arten der Tiefen Fremde, 2026-12-15)

Umgesetzt wie in Abschnitt 5c beschrieben:
- **5 seltene Arten** (je 1 % pro Spawn der verwandten Art): Goldhorn, Honigbär, Juwelkäfer, Weißfalke, Perlmuttschlinge. Hornträger und Gezeitenschlinge können dafür jetzt seltene Arten tragen.
- **3 verborgene Arten:** Felsenmurmel (0,4 % je Spawnversuch), Tiefennautilus (0,4 %), Moosmorchel (0,6 %).
- **Legende Neumondqualle:** Tageswurf 15 %, erscheint nur nachts bei Neumond in der Tiefsee. Bei Tagesanbruch zieht sie weiter. 20 Spieltage Abklingzeit.
- **Neue Datapack-Werte:** `mondphase: neu` und die Lage `untergrund`.
- **Neue Gegenstände:** Goldhornspäne (→ 2 Goldnuggets), Perlmutt (Deko-Block, mit Spitzhacke abbaubar), Weißfalken-Ei, Morchelsporen, Tiefenperle, Quallenkrone.

**Selbst festgelegt** (alles im Datapack oder in der Config änderbar):
- **Goldhorn:** Tempo 0,27 statt 0,2, Sprungkraft 0,95. Gleiche Truhe (15 Plätze). Drops wie beim Hornträger, dazu Goldhornspäne.
- **Honigbär:** Sein Honigvorrat ist „groß“: immer eine Honigflasche, dazu mit 35 % Gelée royale. Im Frühling bleibt er neutral.
- **Juwelkäfer:** Gleiche Fundchance wie der Bernsteinkäfer (5 % je Bruchstein). Ein Fund ist zu 45 % Lapislazuli, zu 45 % Quarz und zu 10 % ein Smaragd.
- **Weißfalke:** Er macht sein Nest zum Weißfalken-Nest, das Ei darin schlüpft als Weißfalke. Zahm markiert er in 32 Blöcken, auch wilde verborgene Arten (keine Legenden, keine zahmen Tiere).
- **Perlmuttschlinge:** 2 bis 3 Gezeitenperlen (plus Plünderung), Tintenbeutel und ein Perlmutt-Block.
- **Felsenmurmel:** 12 Leben. Kommt ein Spieler auf 10 Blöcke heran, ohne zu schleichen und ohne Süßbeeren in der Hand, pfeift es und taucht 8 bis 16 Blöcke weiter wieder auf. Zähmen mit Süßbeeren (1 zu 3). Zahm pfeift es, wenn ein feindliches Wesen der Fremde auf 16 Blöcke herankommt, danach 10 Sekunden Ruhe. Vanilla-Monster meldet es nicht.
- **Tiefennautilus:** 14 Leben. Ein Spieler in 4 Blöcken, der nicht schleicht, oder ein Treffer lässt ihn 5 Sekunden ins Gehäuse zurückziehen: Er sinkt ab und nimmt nur ein Viertel Schaden. Mit Fisch gefüttert gibt er eine Nautilusschale, einmal pro Spieler und Begegnung.
- **Moosmorchel:** 8 Leben. Ein Spieler in 8 Blöcken, der nicht schleicht, lässt sie zum Moosblock werden. Sie kommt wieder hervor nach 5 Sekunden ohne solchen Spieler in 10 Blöcken oder wenn man sie trifft (dann flieht sie).
- **Morchelsporen:** Auf Moos gestreut wachsen im Umkreis von 3 Blöcken Moosteppich und Azaleen, unter Moosdecken hängen Leuchtbeeren herab. Anders als Knochenmehl breiten sie das Moos nicht aus.
- **Neumondqualle:** 120 Leben. Ihre Fangfäden nesseln mit 3 Schaden und Gift, nicht bei schleichenden Spielern und nicht bei Wesen der Fremde. Getroffen sinkt sie ab. Der Tiefensegen hält einen Spieltag, so lange wie der Mondsegen. Erlegt: Quallenkrone und Leuchttintenbeutel.

**Tests:** 7 neue GameTests (Daten und Regeln, Verhalten der seltenen Arten, Weißfalken-Nest und -Ei, Felsenmurmel, Moosmorchel und Sporen, Tiefennautilus, Segen und Erlegen der Neumondqualle). Insgesamt 135, alle grün.

**Vorschau:** `bilder/modelle/` (die neun Arten, Perlmutt, Weißfalken-Ei), `bilder/gegenstaende.png`, `bilder/bestiarium/zeichnungen.png`.

**Ausrüstung:** Quallenhelm, Besatz und Schmuck aus Tiefenperle, siehe [07-ausruestung.md](07-ausruestung.md). Perlmutt bleibt ein Zierblock.

**Nicht im Spiel geprüft:** Aussehen und Animationen, das Verschwinden im Bau, die Moosmorchel als Moosblock, das Absinken von Nautilus und Qualle, die Größe der Neumondqualle unter Wasser, die Lichtringe und Bläschen.

### 6.5 Stand Welle 4d (seltene Arten des Unbekannten, 2026-12-15)

Umgesetzt wie in Abschnitt 5d beschrieben:
- **5 seltene Arten** (je 1 % pro Spawn der verwandten Art): Prachtläufer, Gletscherbär, Prismenhäuter, Blütenwanderer, Moosriese. Reittiere (also auch der Riesenläufer) und der Wanderer der Weite können dafür jetzt seltene Arten tragen.
- **3 verborgene Arten:** Eiskauz (0,4 % je Spawnversuch), Echoschnecke (0,6 %), Sternling (0,4 %).
- **Legende Sternenrochen:** Tageswurf 15 %, erscheint nur nachts bei klarem Himmel. Bei Tagesanbruch oder Regen zieht er weiter. 20 Spieltage Abklingzeit.
- **Neuer Datapack-Wert:** `wetter: klar` (kein Regen, kein Schneefall, kein Gewitter).
- **Neue Gegenstände:** Prachtfeder, Prismenkristall (leuchtender Deko-Block, Lichtstufe 12, mit Spitzhacke abbaubar), Sternenschuppe, Sternenhaut.
- **Neuer Effekt:** Himmelssegen.
- **Fehler behoben:** Reittiere haben beim Spawnen Tempo, Sprungkraft und Leben wie ein Pferd zufällig neu ausgewürfelt. Dadurch galten die festen Werte von Riesenläufer, Sporenhirsch und Reifgams nicht. Jetzt gelten sie.

**Selbst festgelegt** (alles im Datapack oder in der Config änderbar):
- **Prachtläufer:** Tempo 0,40 statt 0,36, Sprungkraft 0,9 statt 0,75. Drops wie beim Riesenläufer, dazu 2 bis 4 Prachtfedern.
- **Gletscherbär:** Drops wie beim Firnbären, dazu 2 bis 4 Blaueis.
- **Prismenhäuter:** Leuchtet im Dunkeln wie Glimmpilzling und Nordlichtwolf. Drops wie beim Kristallhäuter, dazu 1 bis 2 Prismenkristalle.
- **Blütenwanderer:** Eine Ernte gibt 1 bis 2 Stück aus Kirschsetzling, blühender Azalee, Sporenblüte und Kannenpflanzen-Kapsel, dazu Rosa Blütenblätter, Azaleen, Moosteppich oder Fackellilien-Samen. Getötet: Moos, Stöcke, blühende Azaleen, Rosa Blütenblätter, Sporenblüten.
- **Moosriese:** Drops wie beim Riesen, dazu 4 bis 8 Moosblöcke und Azaleen.
- **Eiskauz:** 8 Leben. Kommt ein Spieler auf 10 Blöcke heran, ohne zu schleichen und ohne Kabeljau oder Lachs in der Hand, fliegt er davon und landet 10 bis 20 Blöcke weiter. Zähmen mit rohem Kabeljau oder Lachs (1 zu 3). Zahm gibt er seinem Besitzer nachts Nachtsicht, solange der höchstens 16 Blöcke entfernt ist. Die Nachtsicht wird jede Sekunde auf 20 Sekunden aufgefrischt und flackert deshalb nicht.
- **Echoschnecke:** 16 Leben, Rüstung 4. Ein Spieler in 4 Blöcken, der nicht schleicht, oder ein Treffer lässt sie 5 Sekunden ins Gehäuse zurückziehen: Sie bewegt sich nicht und nimmt nur ein Viertel Schaden. Mit einer Amethystscherbe gefüttert gibt sie eine Echoscherbe, einmal pro Spieler und Begegnung. Drops: Sculk.
- **Sternling:** 6 Leben. Flieht vor jedem in 8 Blöcken, der nicht schleicht. Schleichend mit leerer Hand berührt: Er verrät eine fehlende Art (Abschnitt 5d.5, sonst Glück für einen Spieltag) und gibt 1 bis 2 Sternstaub. Dann steigt er in 2 Sekunden auf und verschwindet. Bei Tagesanbruch oder Regen zieht er weiter.
- **Sternenrochen:** 120 Leben, Rüstung 4, kein Rückstoß. Er kreist 24 Blöcke über dem Ort, an dem er erschienen ist. Wer in 48 Blöcken schleicht und eine Sekunde lang still steht, zu dem sinkt er herab, bis er 2,5 Blöcke über dessen Kopf schwebt. Ein Spieler in 10 Blöcken, der nicht schleicht, oder ein Treffer lässt ihn 5 Sekunden aufsteigen. Der Himmelssegen hält einen Spieltag. Erlegt: Sternenhaut und 3 bis 6 Sternstaub. Das Modell ist doppelt so groß gerendert, etwa 8 Blöcke Spannweite.

**Tests:** 6 neue GameTests (Daten und Regeln, Verhalten der seltenen Arten, Eiskauz, Echoschnecke, Sternling, Segen, Neugier und Erlegen des Sternenrochens). Insgesamt 156, alle grün.

**Vorschau:** `bilder/modelle/` (die neun Arten), `bilder/gegenstaende.png`, `bilder/bestiarium/zeichnungen.png`.

Prachtfeder, Sternenschuppe und Sternenhaut: siehe [07-ausruestung.md](07-ausruestung.md).

**Nicht im Spiel geprüft:** Aussehen und Animationen, das Leuchten von Prismenhäuter, Echoschnecke, Sternling und Sternenrochen, die Größe des Sternenrochens am Himmel, sein Herabsinken und der Sternenschweif, das Aufsteigen des Sternlings.

### 6.6 Randnotizen an den Zeichnungen (2026-12-17)

Jede der 103 Zeichnungen hat eine Randnotiz (Abschnitt 1.3), etwa „Moos wächst nach“ mit einem gepunkteten Strich zum Rücken des Moosbocks. Wo die Vorgabe Spielraum ließ, gelten diese **Startwerte** (Bestätigung offen, außer Zeitpunkt und Anzahl):
- **Wann (bestätigt 2026-12-17):** ab der Stufe „beobachtet“, zusammen mit dem Lebensraum. Beim ersten Sichten steht nur die Zeichnung da.
- **Eine Notiz pro Art (bestätigt 2026-12-17, „reicht erstmal“)**, 2 bis 5 Wörter, im Ton des Grenzgängers. Sie gibt einen Hinweis aus der Lore („Licht lockt es“, „eine Fackel hält ihn fern“), aber keine Zahlen.
- **Aussehen:** kleine blasse Schrift (70 %), höchstens etwas mehr als die halbe Zeichnung breit. Ein gepunkteter Strich führt zu einem Tintenpunkt auf dem Körperteil.
- **Lage:** Das Skript `werkzeuge/bestiarium.py` sucht den sichtbaren Teil des Körperteils im 3D-Modell (Bone in `NOTIZEN`) und setzt den Punkt dorthin. Den Text stellt es an die Stelle mit der wenigsten Tinte, oben, in der Mitte oder unten, links oder rechts. Er darf bis zu 12 Bildpunkte in den Seitenrand ragen. Ergebnis: `assets/fremde/bestiarium/notizen.json`, die Texte unter `bestiarium.fremde.<art>.notiz`.
- **Neue Arten:** `neu.py wesen` verlangt im Feld `buch` die Angabe `"notiz": [Bone, deutsch, englisch]`. `neu.py pruefe` meldet fehlende Notizen.
- **Vorschau:** `bilder/bestiarium/randnotizen.png` (alle Zeichnungen mit Notiz) und `doppelseite_moosbock.png`. Die Vorschau ersetzt die Minecraft-Schrift durch eine ähnlich breite Schrift.
- **Nicht im Spiel geprüft.** Testplan: [testplans/fremde-randnotizen.md](testplans/fremde-randnotizen.md).

Entschieden (User, 2026-12-17): Die Notiz erscheint erst bei „beobachtet“. Eine Notiz pro Art reicht vorerst, eine zweite bei „erforscht“ bleibt eine Idee für später.

## 7. Offene Punkte

1. **Bestiarium beschaffen:** Umgesetzt wie vorgeschlagen (herstellbar und einmalig geschenkt). Änderung möglich.
2. **Wissensstufen:** Umgesetzt wie vorgeschlagen (gesichtet, beobachtet, erforscht). Änderung möglich.
3. **Chronik:** Umgesetzt im Bestiarium, kein Patchouli-Buch.
4. **Belohnung:** Entschieden: nur Komfort, keine Kampfboni. Belohnt wird eine vollständige Familie. Siegel, Kennerblick, Fährtenkunde, Lesezeichen und Goldschnitt sind umgesetzt, siehe [05-systematik.md](05-systematik.md), Abschnitte 4 und 5.
5. **Seltene Arten im Grenzland:** Umgesetzt wie vorgeschlagen (Abschnitt 6.2), auch die Wahl beim Mondhirsch. Änderung möglich.
6. **Seltene Arten des Unbekannten:** Umgesetzt wie vorgeschlagen (Abschnitt 6.5). Die drei Fragen aus Abschnitt 5d.5 sind entschieden (User, 2026-12-19).
