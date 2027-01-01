# Wesen der Fremde – Systematik: Klassen, Familien, Arten (Stand 2026-12-15)

Ab jetzt ordnen wir alle Wesen biologisch ein. Das Bestiarium wird dadurch zu einer kleinen Enzyklopädie der Fremde: Es ist nach Familien gegliedert, nicht mehr nach Ringen. Der Wesen-Katalog aus [02-wesen.md](02-wesen.md) gilt weiter. Diese Datei legt fest, zu welcher Familie jedes Wesen gehört, und ergänzt die Familien um neue Arten.

## 1. Aufbau

| Ebene | Bedeutung | Beispiel |
|---|---|---|
| **Klasse** | Grobe Gruppe, nur zur Einordnung (Überschrift auf der Familienseite) | Säuger |
| **Familie** | Verwandte Arten mit gemeinsamen Merkmalen. Hat einen deutschen Namen, einen Fachnamen und eine kurze Beschreibung. | Hufwild (*Silvungulidae*) |
| **Art** | Ein eigenes Wesen mit eigener Bestiarium-Seite: gewöhnliche, seltene, verborgene und legendäre Arten, Fremdfürsten | Moosbock, Silberbock, Mondhirsch |

**Regeln**
- Jede Art gehört zu genau einer Familie.
- Seltene, verborgene und legendäre Arten sowie Fremdfürsten sind eigene Arten ihrer Familie, gleichberechtigt mit den gewöhnlichen. Dass eine Art seltener ist, ist einfach so. Der Silberbock ist zum Beispiel keine Spielart des Moosbocks, sondern ein eigenes Tier aus derselben Familie. Es gibt kein eigenes Kapitel „Legenden“ oder „Fremdfürsten“ mehr. Ihre Seltenheit steht als Zusatz in der Artenliste.
- Reihenfolge in einer Familie: nach Heimatring (Fürsten zuletzt), bei gleichem Ring erst gewöhnliche, dann seltene, dann verborgene, dann legendäre Arten.
- Eine Familie gilt als **vollständig**, wenn alle ihre Arten mindestens gesichtet sind, die seltenen eingeschlossen.
- Technisch erscheint eine seltene Art wie der Silberbock mit kleiner Chance (1 %) anstelle einer verwandten Art und teilt deren Spawnregeln, Wanderung und Front (Feld `varianten` in der Wesen-Datei). Das ist nur die Umsetzung, im Bestiarium ist sie eine Art wie jede andere.
- Die Fachnamen sind erfundenes Latein der Fremde. Sie werden nicht übersetzt.

## 2. Klassen und Familien

Legende: **fett** = schon im Mod, *neu* = neue Art aus diesem Dokument (Details in Abschnitt 3), (S) = selten, (V) = verborgen, (L) = legendär, (Fürst) = Fremdfürst, (A) = außerhalb der Ringe, ohne Heimatring ([08-aberrationen-und-jenseitige.md](08-aberrationen-und-jenseitige.md)). Die Zahl ist der Heimatring.

| Klasse | Familie | Fachname | Arten |
|---|---|---|---|
| Pilze | **Pilzvolk** | *Fungambulae* | **Pilzling** 1, **Glimmpilzling** 1 (S), ***Bovistling*** 2, **Moosmorchel** 3 (V) |
| Gewächse | **Wandelgewächse** | *Phytambulidae* | **Dornling** 1, **Blütendornling** 1 (S), **Strohwächter** 1 (V), **Rindenhüter** 2, **Weidenmutter** 3, **Dornenkönigin** 4 (Fürst) |
| Säuger | **Hufwild** | *Silvungulidae* | **Moosbock** 1, **Silberbock** 1 (S), **Mondhirsch** 1–2 (L), **Sporenhirsch** 2, ***Reifgams*** 2, **Hornträger** 3, **Goldhorn** 3 (S) |
| Säuger | **Kleinpelze** | *Micropellidae* | **Distelhase** 1, **Flusskiesler** 1 (V), ***Schneehermelin*** 2, **Felsenmurmel** 3 (V) |
| Säuger | **Wolfsartige** | *Lupidae peregrinae* | **Frostwolf** 2, **Nordlichtwolf** 2 (S), **Dünenfuchs** 2 (V), ***Glutschakal*** 3, **Weißer Leitwolf** 4 (Fürst) |
| Säuger | **Bären** | *Cinerursidae* | **Aschbär** 3, **Honigbär** 3 (S), ***Firnbär*** 4, **Gletscherbär** 4 (S) |
| Säuger | **Aasgänger** | *Necrophagi* | **Knochensammler** 1, ***Grabwühler*** 2 |
| Säuger | **Wolkenzieher** | *Nubivagidae* | ***Schäfchenwolke*** 2, ***Wolkenwal*** 3, ***Wolkenotter*** 4 |
| Vögel | **Krähenvögel** | *Corvidae cinerei* | **Aschkrähen** 1, **Weiße Krähe** 1 (S), ***Glanzelster*** 2, **Krähenfürst** 4 (Fürst) |
| Vögel | **Greifvögel** | *Tempestaccipitridae* | ***Nebeleule*** 2, ***Windreißer*** 2, **Sturmfalke** 3, **Weißfalke** 3 (S), ***Sturmschwinge*** 4, **Eiskauz** 4 (V) |
| Vögel | **Laufvögel** | *Cursoravidae* | ***Staubläufer*** 2, **Riesenläufer** 4, **Prachtläufer** 4 (S) |
| Lurche und Fische | **Lurche** | *Amphibia palustris* | **Nebelkröte** 1–2 (V), **Moorgänger** 2 |
| Lurche und Fische | **Schlinger** | *Anguillidae* | **Uferschlinger** 2, ***Glimmaal*** 3 |
| Lurche und Fische | **Himmelsrochen** | *Aerobatidae* | ***Wolkenrochen*** 3, **Sternenrochen** 4 (L) |
| Wirbellose | **Fangarmwesen** | *Tentaculata* | **Lichtqualle** 2, **Gezeitenschlinge** 3, **Perlmuttschlinge** 3 (S), **Tiefennautilus** 3 (V), **Neumondqualle** 3 (L) |
| Wirbellose | **Kerfe** | *Insecta peregrina* | **Glutfalter** 2, ***Wabenhummel*** 2, **Königinhummel** 2 (S), **Sternfalter** 2 (S), **Frostmotte** 2 (V), **Bernsteinkäfer** 3, **Juwelkäfer** 3 (S) |
| Wirbellose | **Spinnentiere** | *Arachnida peregrina* | **Sandläufer** 2, **Eisweber** 4 |
| Wirbellose | **Wühlwürmer** | *Vermes ignei* | ***Glutmade*** 3, **Glutwurm** 4 (Fürst) |
| Urwesen | **Tiefenwesen** | *Troglobia* | ***Erzschnecke*** 2, **Kristallschnecke** 2 (S), **Tiefenschleicher** 3, **Kristallhäuter** 4, **Prismenhäuter** 4 (S), **Echoschnecke** 4 (V) |
| Urwesen | **Kolosse** | *Colossidae* | **Steinschild** 2, **Moosschild** 2 (S), **Hainträger** 2–3 (L), **Wanderer der Weite** 4, **Blütenwanderer** 4 (S) |
| Urwesen | **Hünen** | *Gigantes* | **Riese** 4, **Moosriese** 4 (S) |
| Geistwesen | **Lichtgeister** | *Spiritus lucidi* | **Irrlicht** 1, **Grünes Irrlicht** 1 (S), **Schneegeist** 3, ***Flimmergeist*** 3, **Sternling** 4 (V) |
| Geistwesen | **Schemen** | *Umbrae* | **Flüsterer** 3, **Wandler** 4, **Schattenläufer** 4 |
| Kryptiden | **Schrate** | *Satyridae silvestres* | **Waldschrat** 2, **Schneeschrat** 2 (S) |
| Kryptiden | **Wichtel** | *Homunculidae* | **Schratzel** 1, **Holzweibel** 1, **Klagling** 2, **Gnom** 0 |
| Kryptiden | **Feenvolk** | *Alfidae* | **Fee** 1, **Mahr** 1, **Klabautermann** 1, **Elfentanz** 1 |
| Kryptiden | **Mischwesen** | *Chimaeridae minores* | **Wolpertinger** 1, **Elwetritsch** 1 (S) |
| Kryptiden | **Ungetüme** | *Monstra* | **Seehals** 2, **Tatzelwurm** 3, **Ziegensauger** 3, **Basilisk** 3 |
| Kryptiden | **Vorboten** | *Portentidae* | **Schwarzer Hund** 1, **Hüttenmops** 1 (S), **Rotauge** 2, **Brockengespenst** 3 |
| Kryptiden | **Waldspuk** | *Larvae silvestres* | **Hemann** 2, **Wilder Jäger** 2 |
| Kryptiden | **Berggeister** | *Daemones montani* | **Bergmönch** 3 (L), **Rübezahl** 4 (L) |
| Drachen | **Kleindrachen** | *Dracunculidae* | **Flugdrache** 1, **Glutsalamander** 3 |
| Drachen | **Lindwürmer** | *Lindwormidae* | **Lindwurm** 3, **Schwingdrache** 4 |
| Drachen | **Drakonoide** | *Draconoidae* | **Schuppling** 2, **Schuppenältester** 2 (V), **Hortwächter** 4 (V) |
| Drachen | **Echte Drachen** | *Draconidae* | **Feuerdrache** 3 (L), **Erddrache** 3 (L), **Wasserdrache** 3 (L), **Luftdrache** 3 (L), **Lichtdrache** 3 (L), **Schattendrache** 3 (L), **Drachengefährte** (V, aus dem Ei oder bezwungen) |
| Aberrationen | **Flickwesen** | *Consutidae* | **Stückwerk** (A), **Gliederwurm** (A), **Tauschling** (A) |
| Aberrationen | **Fehlformen** | *Malformidae* | **Brutsack** (A), **Lotverderber** (A), **Zehrling** (A) |
| Jenseitige | **Hof von Karkosa** | *Carcosidae* | **Fahler Gast** (A), **König in Gelb** (nur durch das Stück) |
| Jenseitige | **Himmelsfremde** | *Aliastridae* | **Horizontgänger** (A), **Tiefenchor** (A), **Dunkelgestirn** (A), **Traumschläfer** (A) |
| Verfluchte | **Gefallene Tiere** | *Bestiae lapsae* | **Rußbock** 1, **Schlackenkröte** 1, **Kettenhund** 2, **Glutrochen** 3, **Säulengänger** 3, **Aschenhase** 1, **Schwammbär** 2, **Wirrhirsch** 3, **Seelenschlinger** 3 (Ringe des Nethers) |
| Verfluchte | **Rußgefieder** | *Alata fuliginosa* | **Pechkrähe** 1, **Rauchfalter** 2, **Glutreiher** 4 (Ringe des Nethers) |
| Verfluchte | **Schuldträger** | *Onerati* | **Büßer** 2, **Versunkener** 4, **Namenloser** 4, **Sündenbock** (Boss) 4 (Ringe des Nethers) |
| Verfluchte | **Wurzelwerk der Tiefe** | *Radices querulae* | **Klagewurz** 2, **Warzling** 2 (Ring des Nethers) |
| Verfluchte | **Höllenwerk** | *Opera inferni* | **Glutbalg** 1, **Flammenrad** 2, **Dreigesicht** 2, **Greifling** 3, **Kettenlaterne** 3, **Scherbenkern** 4 (Ringe des Nethers) |
| Gewandelte | **Versetzte Tiere** | *Displacidae* | **Blinkhase** 1, **Chorusbock** 1, **Versatzwolf** 2, **Schalenwanderer** 3 (Ringe des Ends) |
| Gewandelte | **Leerentreiber** | *Vacuonatantes* | **Leerenqualle** 1, **Leerenrochen** 3, **Abgrundwal** 4 (Ringe des Ends) |
| Gewandelte | **Alte Erbauer** | *Structores antiqui* | **Steinsetzer** 2, **Halbgesicht** 3, **Vergessener** 4, **Letzter Erbauer** 4, Boss (Ringe des Ends) |

Mit den Verfluchten aus dem Nether (0.11.0) sind es **13 Klassen, 43 Familien, 168 Arten**, mit denen aus 0.12.0 173, mit dem Nachschub aus 0.13.0 179, mit dem Höllenwerk aus 0.14.0 44 Familien und 185 Arten, mit den Gewandelten des Ends aus 0.15.0 14 Klassen, 47 Familien und 190 Arten, mit denen aus 0.16.0 195 Arten, mit dem Letzten Erbauer aus 0.17.0 **196 Arten**. Davor: **12 Klassen, 39 Familien, 160 Arten** (Stand 2026-12-23, mit den Wellen 7a bis 8d der Drachen und dem Basilisken, [12-drachen.md](12-drachen.md)). Aufteilung vor Höhle und Küste, Sumpf, Feenvolk und Drachen, bei 121 Arten: 52 gewöhnliche Arten, 23 seltene, 11 verborgene und 4 legendäre Arten, 4 Fremdfürsten, 6 Aberrationen (Welle 5a), 6 Jenseitige (Wellen 5b bis 5d) und 15 Kryptiden (Wellen 6a bis 6d, [10-kryptiden.md](10-kryptiden.md); Bergmönch und Rübezahl sind ebenfalls legendär). Alle sind im Mod. Die Beschreibungen der Familien stehen in den Sprachdateien (`familie.fremde.<familie>.lore`), zum Beispiel beim Hufwild: „Grasende Huftiere der Fremde. Auf Fell und Geweih wächst, was ihr Land hergibt: Moos, Sporen, Silber, Mondlicht.“

**Schärfungen am Katalog**, damit die Einordnung stimmt. Verhalten und Werte bleiben gleich, nur das Aussehen wird festgelegt, bevor die Wesen modelliert werden:
- **Sandläufer:** skorpionartig (Panzer, Scheren, Stachel). Er gehört deshalb zu den Spinnentieren.
- **Moorgänger:** ein großer Schwanzlurch, der im Sumpfwasser lauert. Er gehört zu den Lurchen. Dass er im Gefolge der Weidenmutter auftritt, ist eine Lebensgemeinschaft zweier Familien, keine Verwandtschaft.
- **Steinschild:** bleibt schildkrötenartig und gehört zu den Kolossen. Der **Wanderer der Weite** bekommt ebenfalls einen Rückenpanzer, auf dem die Pflanzen wachsen.
- **Glutmade und Glutwurm:** Die Glutmade ist die Larve des Glutwurms. Im Bestiarium sind es zwei Arten, die Lore verbindet sie.

## 3. Neue Arten

Die neuen Arten füllen die Familien auf und schließen Lücken, vor allem bei den Jahreszeiten (Glutschakal als Sommer-Gegenstück zum Frostwolf, Firnbär als Winter-Gegenstück zum Aschbär). Alle Werte sind Startwerte wie im Katalog. Sie kommen mit der Welle ihres Heimatrings, Ring 1 bleibt unverändert.

| Art | Familie | Ring | Verhalten, Typ | Grenze | Wanderzeit | Aktiv (Vorstoß) | Biome | Spawn |
|---|---|---|---|---|---|---|---|---|
| Bovistling | Pilzvolk | 2 | neutral, Rudel | 0 | 25 | Herbst +0,5 | dunkelwald, untergrund | dunkel, Gruppe 2–4 |
| Reifgams | Hufwild | 2 | passiv, Rudel | 0 | 22 | Winter +0,5, Herbst | berge, schnee | Tag, Herde 2–4 |
| Schneehermelin | Kleinpelze | 2 | passiv, Einzel | 0 | 17 | ganzjährig, Winter +0,5 | kalt, taiga, schnee | immer, einzeln |
| Grabwühler | Aasgänger | 2 | neutral, Einzel | 0 | 27 | ganzjährig | badlands, savanne | Nacht, einzeln |
| Glanzelster | Krähenvögel | 2 | neutral, Einzel | 0 | 22 | ganzjährig | wald, ebene | Tag, einzeln oder Paar |
| Nebeleule | Greifvögel | 2 | passiv, Einzel | 0 | 25 | Herbst +0,3, Winter | wald, altwald, taiga | Nacht, einzeln |
| Staubläufer | Laufvögel | 2 | passiv, Rudel | 0 | 20 | Sommer +0,5, Frühling | savanne, wueste | Tag, Herde 3–6 |
| Wabenhummel | Kerfe | 2 | neutral, Rudel | 0 | 22 | Frühling +0,5, Sommer | ebene, wald | Tag, Schwarm 3–6 |
| Erzschnecke | Tiefenwesen | 2 | passiv, Einzel | 0 | 30 | ganzjährig | untergrund | dunkel, einzeln |
| Glutschakal | Wolfsartige | 3 | feindlich, Rudel | 1 | 37 | Sommer +1,0, Winter −1,0 | wueste, badlands, savanne | immer, Rudel 3–5 |
| Glimmaal | Schlinger | 3 | passiv, Einzel | 1 | 40 | ganzjährig | tiefsee (wasser) | Nacht, einzeln |
| Glutmade | Wühlwürmer | 3 | feindlich, Rudel | 1 | 42 | Sommer +0,5 | wueste, badlands | immer, Gruppe 3–5 |
| Flimmergeist | Lichtgeister | 3 | neutral, Einzel | 1 | 45 | Sommer +0,5 | wueste, badlands | Tag, einzeln |
| Firnbär | Bären | 4 | neutral, Groß | 1 | 55 | Winter +0,5; Sommer: Sommerschlaf | schnee | immer, einzeln |

**Bovistling** (Pilzvolk)
- Ein runder Bovist auf kurzen Beinen. Wird er berührt oder getroffen, platzt er in eine dichte Sporenwolke (kurz Blindheit) und wächst nach einer Weile wieder zusammen.
- Möglichkeit: **Bovistpulver**, ein Wurfbeutel, der Wesen der Fremde in einer Wolke kurz die Sicht nimmt. Ein Fluchtmittel für Bauende, die nicht kämpfen wollen.

**Reifgams** (Hufwild)
- Eine Gämse mit bereiften Hörnern, die bei Gefahr steile Felsen hinaufflieht.
- Möglichkeit: zähmbar als **Reittier fürs Gebirge**. Sie überwindet ganze Blöcke ohne Sprung. Ihre Hornspäne werden zu **Steigeisen**: Stiefel, mit denen man einen Block hoch steigen kann, ohne zu springen.

**Schneehermelin** (Kleinpelze)
- Klein, flink, im Winter weiß und sonst braun. Das Fell wechselt mit der Jahreszeit, es bleibt aber eine einzige Art.
- Möglichkeit: zähmbar als Begleiter mit feiner Nase. Ist eine verborgene oder legendäre Art in 48 Blöcken Nähe, wird es unruhig und fiept. Das ist eine Hilfe für Sammler, ohne den Fundort zu verraten.

**Grabwühler** (Aasgänger)
- Ein dachsartiges Aaswesen, das nachts nach Knochen gräbt (nur Animation) und liegen gebliebenes Fleisch frisst.
- Möglichkeit: Knochenmehl und selten **Fossilsplitter**, eine Dekoration, die als Fund im Bestiarium vermerkt wird.

**Glanzelster** (Krähenvögel)
- Sammelt Glänzendes vom Boden (Nuggets, Edelsteine, Werkzeuge, keine Inventare) und trägt es mit sich.
- Möglichkeit: Fundstücke fallen beim Tod. Zahm (wie die Aschkrähe) bringt sie Glänzendes mit statt Kleinkram.

**Nebeleule** (Greifvögel)
- Fliegt lautlos. Man hört ihren Ruf nur, wenn man still steht.
- Möglichkeit: **Eulenfedern** für **Leise Sohlen**, Stiefel, mit denen Schleichen keine Vibrationen erzeugt (Sculk, Warden). Zahm sitzt sie in der Nähe und ruft, wenn sich feindliche Wesen nähern.

**Staubläufer** (Laufvögel)
- Der kleine Verwandte des Riesenläufers, schnell und scheu.
- Möglichkeit: ein **Nutztier**. Zahm und gezüchtet legt er Eier, aus denen große Eier zum Kochen werden (gebraten ergibt ein Ei ein Großes Spiegelei).

**Wabenhummel** (Kerfe)
- Große, pelzige Hummeln, die Blumen anfliegen. Wer eine schlägt, hat alle in 32 Blöcken gegen sich, auch wenn sie sofort stirbt (seit 0.6.0). Nach 30 Sekunden ohne neuen Schlag ist Ruhe.
- Möglichkeit: Füttert man sie mit **Dornenblüte** (vom Blütendornling), lassen sie **Fremdhonig** fallen, der kurz Regeneration gibt.

**Erzschnecke** (Tiefenwesen)
- Eine große Schnecke mit steinernem Haus, die an Erzadern kriecht. Sie frisst nichts ab.
- Möglichkeit: Ihre Schleimspur leuchtet kurz auf und zeigt die Richtung zur nächsten Erzader in 16 Blöcken. Ihr Haus enthält Erzkrümel.

**Glutschakal** (Wolfsartige)
- Das Sommer-Gegenstück zum Frostwolf: Rudeljäger der Wüste, Bisse setzen kurz in Brand.
- Möglichkeit: **Glutfell** für Kleidung gegen Hitze.

**Glimmaal** (Schlinger)
- Ein leuchtender Aal der Tiefsee. Erschreckt gibt er einen leichten Stromschlag ab.
- Möglichkeit: **Glimmhaut** als Lichtquelle unter Wasser.

**Glutmade** (Wühlwürmer)
- Die Larve des Glutwurms. Sie taucht in Gruppen aus dem Sand auf (nur Animation), wo der Boden heiß ist.
- Möglichkeit: **Glutschleim** als Brennstoff, der lange brennt.

**Flimmergeist** (Lichtgeister)
- Hitzeflimmern mit Willen. Er erzeugt Trugbilder harmloser Wesen, die verschwinden, sobald man sie trifft.
- Möglichkeit: **Flimmerstaub** als Zutat für einen Trank gegen Hitze-Effekte.

**Firnbär** (Bären)
- Das Winter-Gegenstück zum Aschbär: weiß, riesig und im Winter wach. Im Sommer schläft er in Schneehöhlen.
- Möglichkeit: **Firnpelz**, der stärkste Kälteschutz.

## 4. Belohnung für vollständige Familien (nur Komfort)

Auf Wunsch gibt es nur Komfort-Belohnungen, keine Kampfboni:

| Belohnung | Wann | Wirkung | Stand |
|---|---|---|---|
| **Siegel** | Familie vollständig | Rotes Wachssiegel auf der Familienseite, Meldung im Chat, die Familie steht im Inhaltsverzeichnis in Rot | umgesetzt |
| **Kennerblick** | Familie vollständig | Schaut man ein Wesen dieser Familie bis 24 Blöcke weit an, steht über der Schnellleiste, welche Art es ist. So erkennt man eine Weiße Krähe im Schwarm. Die Farbe des Irrlichts (rot oder blau) bleibt verborgen, sie ist Teil der Herausforderung. | umgesetzt |
| **Fährtenkunde** | Familie vollständig | Die Familienseite zeigt pro Art, in welchen Ringen und Jahreszeiten sie gerade vorkommt (aus der aktuellen Front). Die Unruhe bleibt unsichtbar. | umgesetzt |
| **Lesezeichen** | alle Familien einer Klasse vollständig | Lesezeichen am Buchrand, mit dem man direkt zur Klasse springt | umgesetzt |
| **Goldschnitt** | alle Familien vollständig | Das Bestiarium bekommt einen goldenen Schnitt und einen eigenen Titel auf der Titelseite | umgesetzt |

## 5. Umsetzung (Stand 2026-12-15)

Umgesetzt:
- **Datapack:**
  - Familien liegen in `data/<ns>/fremde/familien/<familie>.json`, mit `ordnung` (Reihenfolge im Buch), `klasse` und `fachname`. Namen und Beschreibung stehen in den Sprachdateien unter `familie.<ns>.<familie>` und `familie.<ns>.<familie>.lore`, die Klassen unter `klasse.<ns>.<klasse>`.
  - Wesen und seltene Arten haben das neue Feld `"familie": "fremde:hufwild"`. Fehlt es oder ist die Familie unbekannt, landet die Art in der Familie „Unbestimmt“ am Ende des Buchs.
  - Alle 21 Familien sind angelegt. Die 16 Arten aus dem Grenzland sind 8 Familien zugeordnet.
- **Bestiarium:**
  - Das Inhaltsverzeichnis listet die Familien mit „gefunden/gesamt“. Bei vielen Familien läuft es auf weiteren Seiten weiter.
  - Jede Familie hat eine Familienseite: links Klasse, Name, Fachname und Beschreibung, rechts die Liste ihrer Arten zum Anklicken, seltene Arten mit dem Zusatz „selten“. Unbekannte stehen als „? ? ?“ in der Liste.
  - Die Kopfzeile jeder Artseite zeigt Familie (anklickbar) und Heimatring.
  - Die Kapitel nach Ringen, „Fremdfürsten“ und „Legenden“ entfallen.
- **Siegel** für vollständige Familien (Abschnitt 4).
- **Befehl:** `/fremde bestiarium` zeigt „gefunden von gesamt“ je Familie und markiert vollständige Familien.
- **Tests:** 3 neue GameTests (jede Art hat eine bekannte Familie, Buchreihenfolge nach Familien, Vollständigkeit mit seltenen Arten). Insgesamt 73 GameTests, alle grün.
- **Vorschau:** `bilder/bestiarium/doppelseite_hufwild.png` (Familienseite mit Siegel). Die Doppelseite des Moosbocks zeigt jetzt „Hufwild · Ring 1“ in der Kopfzeile.

**Welle 2a:** Reifgams, Schneehermelin, Glanzelster, Nebeleule und Wabenhummel sind im Mod, zusammen mit Frostwolf, Sporenhirsch und Rindenhüter. Damit haben 11 Familien Arten im Buch, 24 Arten sind spielbar. Insgesamt 83 GameTests, alle grün.

**Welle 2b:** Bovistling, Grabwühler, Staubläufer und Erzschnecke sind im Mod, zusammen mit Glutfalter, Sandläufer und Steinschild. Damit haben 15 Familien Arten im Buch, 31 Arten sind spielbar. Insgesamt 92 GameTests, alle grün.

**Welle 2c:** Moorgänger, Uferschlinger und Lichtqualle sind im Mod. Damit haben 17 Familien Arten im Buch (neu: Schlinger und Fangarmwesen), 34 Arten sind spielbar. Insgesamt 98 GameTests, alle grün.

**Welle 2d:** Die seltenen Arten der Wildnis sind im Mod: Nordlichtwolf, Königinhummel, Kristallschnecke, Sternfalter und Moosschild (selten), Dünenfuchs und Frostmotte (verborgen), Hainträger (legendär). Damit sind 42 Arten in 17 Familien spielbar. Insgesamt 105 GameTests, alle grün.

**Welle 2e:** Der Windreißer ist im Mod, der erste Himmelsjäger ([06-flugbann.md](06-flugbann.md)). Damit sind 43 Arten in 17 Familien spielbar. Insgesamt 110 GameTests, alle grün.

**Welle 3a:** Hornträger, Aschbär, Bernsteinkäfer, Glutschakal und Glutmade sind im Mod (Festlegungen in [02-wesen.md](02-wesen.md), Ring 3). Neu im Buch sind die Familien Bären und Wühlwürmer. Damit sind 48 Arten in 19 Familien spielbar. Insgesamt 116 GameTests, alle grün.

**Welle 3b:** Flüsterer, Schneegeist, Flimmergeist, Tiefenschleicher und Weidenmutter sind im Mod (Festlegungen in [02-wesen.md](02-wesen.md), Ring 3). Neu im Buch ist die Familie Schemen. Damit sind 53 Arten in 20 Familien spielbar. Insgesamt 122 GameTests, alle grün.

**Welle 3c:** Gezeitenschlinge, Glimmaal, Sturmfalke und Wolkenrochen sind im Mod (Festlegungen in [02-wesen.md](02-wesen.md), Ring 3). Neu im Buch ist die Familie Himmelsrochen. Damit sind 57 Arten in 21 Familien spielbar. Insgesamt 128 GameTests, alle grün.

**Welle 3d:** Die seltenen Arten der Tiefen Fremde sind im Mod: Goldhorn, Honigbär, Juwelkäfer, Weißfalke und Perlmuttschlinge (selten), Felsenmurmel, Tiefennautilus und Moosmorchel (verborgen), Neumondqualle (legendär). Festlegungen in [03-bestiarium.md](03-bestiarium.md), Abschnitt 6.4. Damit sind 66 Arten in 21 Familien spielbar. Insgesamt 135 GameTests, alle grün.

**Welle 4a:** Riese, Riesenläufer, Wanderer der Weite und Firnbär sind im Mod (Festlegungen in [02-wesen.md](02-wesen.md), Ring 4). Neu im Buch ist die Familie Hünen. Damit sind 70 Arten in 22 Familien spielbar. Insgesamt 140 GameTests, alle grün.

**Welle 4b:** Wandler, Schattenläufer, Eisweber und Kristallhäuter sind im Mod (Festlegungen in [02-wesen.md](02-wesen.md), Ring 4). Neue Familien gibt es nicht. Damit sind 74 Arten in 22 Familien spielbar. Insgesamt 147 GameTests, alle grün.

**Welle 4c:** Die Sturmschwinge ist im Mod, der letzte Himmelsjäger (Festlegungen in [06-flugbann.md](06-flugbann.md), Abschnitt 7). Damit sind 75 Arten in 22 Familien spielbar. Insgesamt 150 GameTests, alle grün.

**Welle 4d:** Die seltenen Arten des Unbekannten sind im Mod: Prachtläufer, Gletscherbär, Prismenhäuter, Blütenwanderer und Moosriese (selten), Eiskauz, Echoschnecke und Sternling (verborgen), Sternenrochen (legendär). Festlegungen in [03-bestiarium.md](03-bestiarium.md), Abschnitt 6.5. Damit sind 84 Arten in 22 Familien spielbar. Insgesamt 156 GameTests, alle grün.

**Welle 4e:** Die vier Fremdfürsten sind im Mod: Dornenkönigin, Glutwurm, Krähenfürst und Weißer Leitwolf (Festlegungen in [02-wesen.md](02-wesen.md), Abschnitt „Fremdfürsten“). Neue Familien gibt es nicht. Damit sind alle 88 Arten in 22 Familien spielbar. Insgesamt 170 GameTests, alle grün.

**Ausrüstung:** Alle Materialien der Wesen haben eine Verwendung ([07-ausruestung.md](07-ausruestung.md)). Insgesamt 187 GameTests, alle grün.

**Über den Wolken:** Wolkenwal und Schäfchenwolke sind im Mod, dazu die neue Familie Wolkenzieher (Festlegungen in [02-wesen.md](02-wesen.md), Abschnitt „Über den Wolken“). Damit sind 90 Arten in 23 Familien spielbar. Insgesamt 195 GameTests, alle grün.

**Wolkenotter:** dritte Art der Wolkenzieher, Ring 4 (gleicher Abschnitt). Damit sind 91 Arten in 23 Familien spielbar. Insgesamt 197 GameTests, alle grün.

**Familienbelohnungen (2026-12-17):** Kennerblick, Fährtenkunde, Lesezeichen und Goldschnitt sind umgesetzt (Abschnitt 4). Damit sind alle Belohnungen aus Abschnitt 4 im Mod. Wo die Tabelle Spielraum ließ, gelten diese **Startwerte**. Fährte (alle aktiven Jahreszeiten zusammen, Rand mitgezählt) und Titel sind bestätigt (2026-12-17), der Rest auch (User, 2026-12-19). Nur das Aussehen des Goldschnitts wird nach dem Spielen beurteilt:
- **Kennerblick:** Der Server prüft zweimal pro Sekunde, welches Wesen man ansieht (das nächste im Blick, nicht durch Blöcke, bis 24 Blöcke). Die Anzeige lautet „Art · Familie“, etwa „Weiße Krähe · Krähenvögel“, und wird alle 2,5 Sekunden erneuert, solange man hinsieht. Getarnte und unsichtbare Wesen werden nicht erkannt. Die Anzeige teilt sich den Platz über der Schnellleiste mit anderen Meldungen, etwa „Neuer Eintrag im Bestiarium“.
- **Fährtenkunde:** Unter jeder Art steht eine kleine Zeile wie „Ring 2–4 · Herbst, Winter“. Die Ringe kommen aus der aktuellen Grundfront, mit dem Vorstoß jeder Jahreszeit, in der die Art aktiv ist, zusammengefasst. Der schwache Rand einen Ring vor der Front zählt mit, außer im Heimatland (01, Abschnitt 5). Der Vorstoß durch das Biom und die Bremse der Zivilisation zählen nicht, sie gelten nur an einem Ort. Seltene Formen folgen ihrer Grundart in ihren eigenen Jahreszeiten, verborgene und legendäre Arten zeigen ihre festen Ringe, Fremdfürsten Ring 4, Aberrationen und Jenseitige die Ringe ihres Einbruchs. Der König in Gelb steht als „nur auf besondere Weise“ da, weil er nur über das Stück kommt. Ohne Ecliptic Seasons steht überall „ganzjährig“. Die Fährte wird beim Öffnen des Buchs berechnet.
- **Lesezeichen:** Je Klasse ein farbiges Band am rechten Buchrand, an festem Platz in Buchreihenfolge. Mit der Maus darüber zeigt es den Namen der Klasse, ein Klick springt zur ersten Familie. Auf den Seiten der Klasse ragt es weiter heraus.
- **Goldschnitt:** Seitenschnitt unten und äußere Seitenränder golden. Die Titelseite heißt dann „Das Große Buch der Fremde“ in Goldbraun, darunter „Alle Familien erfasst“.
- **Meldungen:** Die Meldung zur vollständigen Familie nennt jetzt auch Fährten und Kennerblick. Wird damit eine Klasse vollständig, folgt eine Meldung zum Lesezeichen, ist alles erfasst, eine zum Goldschnitt (mit Klang).
- **Tests:** 3 neue GameTests (Kennerblick mit Blick, Reichweite und Wand; Fährten nur für vollständige Familien, Rechnung aus der Front, Fürst, Einbruch, König, verborgene Art, Paket; Lesezeichen und Goldschnitt). Insgesamt 227 GameTests, alle grün. Testplan: [testplans/fremde-familienbelohnung.md](testplans/fremde-familienbelohnung.md).

Entschieden (2026-12-17): Die Fährte zeigt weiter die Ringe aller aktiven Jahreszeiten zusammen, der schwache Rand vor der Front zählt mit, und der Titel „Das Große Buch der Fremde“ bleibt.

**Nicht im Spiel geprüft:** die neue Familienseite und das Inhaltsverzeichnis in der Minecraft-Schrift, dazu alle vier Familienbelohnungen (Testplan oben).
