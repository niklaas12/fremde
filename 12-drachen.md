# Drachen und Drakonoide

Stand 2026-12-23: **Die Wellen 7a, 7b und 7c sind gebaut** (Abschnitte 10 bis 12), dazu der Basilisk (Abschnitt 6). Der Hortdrache heißt seit Welle 8a Feuerdrache. Im Spiel ist noch nichts davon geprüft. Wie es weitergeht, steht im Konzept [13-echte-drachen.md](13-echte-drachen.md). Neue Klasse **Drachen** (*Draconia*) mit drei Drachenfamilien und den Drakonoiden. Alle Zahlen sind **Startwerte**. Die Entscheidungen stehen in Abschnitt 8.

## 1. Leitlinien

- **Sage vor Fantasy:** Jede Art hat eine Vorlage aus Sage, Wappenkunde oder Natur (Abschnitt 2). Bekannte Spielwelten werden nicht nachgebaut, auch nicht ihre Begriffe.
- **Server zuerst:** Drachen zerstören keine Blöcke. Feuer entsteht wie beim Glutwurm nur kurzlebig auf freiem, unbebautem Boden (02, Regel 1.2). An bewohnten Orten greifen sie nur an, wer sie bestohlen oder verletzt hat (01, Abschnitt 10a). Kein Drache verändert Weltzeit oder Wetter.
- **Je weiter draußen, desto größer:** Kleindrachen ab Ring 1, Lindwürmer in Ring 3, Schwingdrachen und Hortdrachen nur in Ring 4. Die großen wandern nicht (`wanderzeit` ohne Wert), sie bleiben im Unbekannten.
- **Flug bleibt gebannt:** Kein Drache wird zum Flugreittier, solange der Flugbann gilt (06). Der erwachsene Jungdrache ist reitbar, aber nur am Boden und im Gleiten (Abschnitt 8, Punkt 2).

## 2. Vorlagen

| Vorlage | Herkunft | Wird zu |
|---|---|---|
| Flugdrache (*Draco*) | echte Gleitechse Südostasiens, gleitet mit Hautsegeln von Baum zu Baum | **Flugdrache** |
| Salamander | Paracelsus: Elementargeist des Feuers, lebt in der Flamme | **Glutsalamander** |
| Lindwurm von Klagenfurt | Sage: Der Wurm im Sumpf wird mit einem angeketteten Stier an einem Widerhaken gefangen | **Lindwurm** |
| Wyvern | Wappenkunde: Drache mit zwei Beinen und Flügeln | **Schwingdrache** |
| Fafnir, Drachenfels | Nibelungen: Der Drache liegt auf dem Hort; Siegfried badet in seinem Blut, nur wo das Lindenblatt lag, bleibt er verwundbar | **Hortdrache**, Trank **Drachenblut** |
| Beowulf | Ein Dieb nimmt einen Becher aus dem Hort, und der Drache erwacht | Regel **Hortfrevel** |
| Grottenolm | Valvasor (1689): Olme galten als Drachenjunge | Lore-Brücke zum **Menschenfischlein** (schon im Mod) |
| Basilisk von Wien | Sage aus der Schönlaterngasse: Der Blick tötet, ein Spiegel besiegt ihn | **Basilisk** (optional, Abschnitt 6) |

Nicht verwendet: Der **Kobold** ist im deutschen Volksglauben ein Hausgeist, kein Drachenwesen. Er bleibt aus dieser Klasse heraus. Der **Feuerdrak** (Hausdrache, der Reichtum bringt) wurde schon in 10-kryptiden.md, Abschnitt 5 verworfen.

## 3. Klasse und Familien

| Klasse | Familie | Fachname | Arten |
|---|---|---|---|
| Drachen | *Kleindrachen* | *Dracunculidae* | *Flugdrache* 1, *Glutsalamander* 3 |
| Drachen | *Lindwürmer* | *Lindwormidae* | *Lindwurm* 3, *Schwingdrache* 4 |
| Drachen | *Hortdrachen* | *Draconidae* | *Hortdrache* 4 (L), *Jungdrache* (nur aus dem Ei) |
| Drachen | *Drakonoide* | *Draconoidae* | *Schuppling* 2, *Schuppenältester* 2 (S), *Hortwächter* 4 |

Damit wächst die Systematik auf **12 Klassen, 39 Familien und 154 Arten** (mit Basilisk 155). Der Tatzelwurm bleibt bei den Ungetümen (Kryptiden): Er ist ein Wesen der Sage ohne Flügel und Hort, die Lore verweist auf die Lindwürmer.

## 4. Die Arten

**Flugdrache** · passiv · Ring 1 · Dschungel, Bambus, Mangroven, Laubwald · Gruppe 1–3
- Handgroße Echse mit leuchtend gefärbten Hautsegeln. Gleitet von Baumkrone zu Baumkrone, sitzt an Stämmen, nickt mit der Kehlfahne.
- Erschreckt flieht er gleitend. Mit Insekten (Glutfalter, Spinnenauge) zähmbar als **Schulterbegleiter**: Er sitzt auf der Schulter und dämpft Fallschaden um 50 %.
- Drop: **Segelhaut** (Zutat für Langsamer-Fall-Tee oder Gleiter-Besatz, 07).

**Glutsalamander** · neutral · Ring 3 · Lavaseen an der Oberfläche und in Höhlen der Tiefen Fremde (nur Oberwelt, wie der ganze Mod) · einzeln
- Schwarzrote Echse, die in Lava schwimmt und im Feuer schläft. Löscht man das Feuer um sie, wird sie zornig.
- Feuerfest, nimmt Schaden durch Wasser und Schneebälle. Drop: **Salamanderhaut** für eine Feuerschutz-Rüstung oder einen Trank der Feuerresistenz mit längerer Dauer.

**Lindwurm** · feindlich · Ring 3 · Sümpfe, Mangroven, große Seen · einzeln, groß
- Flügelloser Drache mit langem Schlangenleib, zwei kurzen Vorderbeinen und einem Kamm. Lauert untergetaucht und zieht Schwimmer und Boote an Land.
- **Köder** (Sage von Klagenfurt): Ein Rind, das an einem Zaunpfosten mit Leine angebunden ist, lockt ihn innerhalb von 48 Blöcken aus dem Wasser. An Land ist er langsam und verwundbar, im Wasser schnell und gepanzert.
- Drop: **Lindwurmschuppe** (Rüstung mit Schwimm- und Rückstoßschutz), selten **Wurmzahn** (Harpune oder Speer).

**Schwingdrache** · feindlich · Ring 4 · Berge, Gipfel, Schluchten · einzeln, groß, **Himmelsjäger** (Grenze 2)
- Zwei Beine, lederne Schwingen, ein Schwanz mit Stachel. Nistet in Felswänden.
- Greift Spieler am Boden aus dem Sturzflug an und trägt sie bis zu 6 Blöcke hoch, bevor er sie fallen lässt. Ein Treffer befreit den Getragenen, und an bewohnten Orten packt er niemanden. Fliegende jagt er wie die Sturmschwinge und belegt sie mit Flugbann.
- Stachel macht Gift. Drop: **Schwingenleder** (Elytren-Ersatz ohne Flug: nur Gleiten, wenn der Gleitflug erlaubt ist), **Drachenstachel**.

**Hortdrache** · legendär · Ring 4 · in einer Höhle unter Bergen · nur einer je Region, **Fürsten-Profil** (01, Abschnitt 11)
- Vierbeiniger Drache mit Flügeln, bis 6 Blöcke lang. Liegt schlafend auf seinem **Hort** und erwacht nur durch Hortfrevel, Lärm (Graben in 12 Blöcken, wie beim Grundhünen) oder einen Schlag.
- Kampf in drei Phasen: Biss und Schwanzhieb, dann **Feuerodem** (Kegel, setzt Wesen in Brand, Feuer nur auf unbebautem Boden), zuletzt Flug durch die Höhle und Sturzangriffe. Ruft Hortwächter.
- Sieg: Die Unruhe der Region fällt auf 0 (wie bei den Fürsten). Drop immer: **Drachenherz**, 8–16 **Drachenschuppen**, 1–2 **Drachenblut**.
- Zieht nie weiter, solange der Hort steht. Ohne Ziel heilt er wie die Fürsten.

**Jungdrache** · nur aus dem **Drachenei**
- Das Ei liegt mit kleiner Chance im Hort. Es schlüpft nur neben Lava oder einem brennenden Lagerfeuer nach 3 Spieltagen.
- Begleiter, der über 20 Spieltage wächst (drei Größen). Speit kleine Flammen auf Gegner des Besitzers. Erwachsen ist er reitbar: am Boden, und von Höhen aus gleitet er (Abschnitt 8, Punkt 2).

**Schuppling** · neutral · Ring 2 · Sümpfe, Dschungel, Flussufer · Gruppe 3–5 mit **Lager**
- Aufrecht gehende Echsenwesen mit Speer und Schild aus Panzerplatten. Sie leben in einem kleinen Lager um ein **Schuppentotem** (Block).
- Tauschen Gold, Fisch und Eier gegen Segelhaut, Lindwurmschuppen und Wegweiser zum nächsten Hort (Karte wie beim Kartografen, nur in Ring 3 und 4).
- Wer einen angreift, macht das ganze Lager feindlich, für 3 Spieltage (wie der Groll der Gnome).

**Schuppenältester** · selten · Ring 2 · im Lager der Schupplinge
- Ein alter Schuppling mit Federschmuck. Tauscht als Einziger das **Drachenei** gegen ein Drachenherz (ein Hortdrache muss also schon gefallen sein).

**Hortwächter** · feindlich · Ring 4 · nur am Hort
- Gepanzerte Drakonoide, die den schlafenden Drachen bewachen. Sie schlafen mit ihm und wecken ihn, wenn sie kämpfen.
- Drop: Drachenschuppen 0–2, Goldklumpen.

## 5. Neue Systeme

**Drachenhort**
- Ein Behälter-Block wie das Nest des Knochensammlers (02, Abschnitt 1.2): echte Gegenstände aus einer Beutetabelle `hort/drache` (Gold, Edelsteine, verzauberte Bücher, Ausrüstung aus der Fremde, selten Drachenei). Kein Gegenstand, nicht abbaubar, solange der Drache lebt.
- Entsteht nicht mit der Welt, sondern als **Ereignis**: In einer Region von Ring 4 auf „Erwacht“ sucht sich ein Hortdrache eine große Höhle unter Bergen und legt den Hort an. So funktioniert es auch auf vorgenerierten Server-Welten.
- Das Fernrohr (10, Kryptiden) zeigt Rauch über einer Hortregion.

**Hortfrevel** (Beowulf)
- Wer etwas aus dem Hort nimmt, während der Drache lebt, weckt ihn. Der Drache verfolgt den Dieb bis zu 256 Blöcke weit.
- Auch an bewohnten Orten greift er den Dieb an, aber nur ihn, und die Unruhe der Region steigt (User, 2026-12-25; vorher kreiste er dort nur).
- Nach dem Sieg gehört der Hort dem Sieger: abbaubar, Inhalt bleibt.

**Drachenblut** (Siegfried)
- Trank aus Drachenblut: 5 Minuten Resistenz II und Feuerresistenz, dazu Verständnis der Vögel: Krähen und Elstern zeigen auf Verstecke in der Nähe.
- Das **Lindenblatt**: Treffer von hinten machen während der Wirkung 50 % mehr Schaden.

**Feuer ohne Brandschaden an Bauten**
- Feuerodem setzt nur Wesen in Brand und legt Feuer nur auf Gras, Sand und Stein im Freien, nie neben platzierten Blöcken. Das Feuer erlischt nach wenigen Sekunden, wie beim Glutwurm.

## 6. Basilisk (gebaut 2026-12-23, Startwerte)

Testplan: `testplans/fremde-basilisk.md`. Im Spiel noch nicht geprüft.

**Basilisk** · Ungetüme (Kryptiden) · feindlich · Ring 3 · in Höhlen aller Landschaften · einzeln, selten (Gewicht 2) · 45 Leben, Biss 7 mit Gift (3 Sekunden), Rüstung 4

- **Gestalt:** Hahn mit roter Krone, ledernen Schwingen und einem Schlangenschwanz.
- **Blick:** Wer ihn aus höchstens 12 Blöcken direkt ansieht (etwa 18 Grad um die Bildmitte), erstarrt: Langsamkeit IV und Abbaulähmung, bis gut eine Sekunde nach dem Wegsehen. Wände schützen. An bewohnten Orten wirkt der Blick nicht.
- **Spiegelschild:** Schild in der Mitte, vier Glasscheiben darum. Erhoben schützt er vor dem Blick und wirft ihn zurück. Nach 2 Sekunden wird der Basilisk zu Stein, nach 3 weiteren zerfällt er. Ein gewöhnlicher Schild hilft nicht.
- **Beute:** **Basiliskenauge**, versteinert immer, sonst zu 25 %. Benutzt lässt es ein angesehenes Wesen 5 Sekunden erstarren (12 Blöcke weit, 30 Sekunden Pause, 24 Anwendungen). Bosse, Spieler und zahme Tiere nicht.
- Er gehört zu den Kryptiden, nicht zu den Drachen, weil die Sage ihn als Ungetüm führt.
- **Abweichung vom Entwurf:** Er kommt in allen Höhlen vor statt nur in Kellern, Brunnen und Gemäuern. Alte Gemäuer sind in der Welt nicht verlässlich zu erkennen.

**Nach dem Spielen zu entscheiden:** Ist der Blick mit 18 Grad zu leicht oder zu schwer zu meiden? Soll es mehr Hinweise auf den Spiegel geben als den Bestiariumstext?

## 7. Anbindung

- **NeoOrigins (optional):** Spieler mit einer Drachen-Origin werden von Schupplingen und Hortwächtern nicht angegriffen, und der Hortdrache wacht erst beim Hortfrevel auf. Die genauen Origin-IDs sind noch zu prüfen. In der Kataklysmen-Doku stehen Draconic, Sea Dragon, Cave Dragon und Forest Dragon. Umsetzung wie bei den anderen optionalen Mods: `compileOnly` plus `ModList`-Prüfung, IDs als Config-Liste.
- **Ausrüstung (07):** Drachenschuppen-Rüstung (beste Feuer- und Geschossabwehr der Fremde), Wurmzahn-Speer, Drachenherz-Talisman (Curios, optional: alle 5 Spieltage tödlichen Schaden überleben).
- **Familienbelohnung (05):** Wer alle Drachen erforscht, bekommt einen Komfortbonus. Vorschlag: Feuer in der Nähe des eigenen Betts brennt keine Blöcke ab.
- **Kataklysmen (04):** Feuerausbrüche könnten Glutsalamander und Schwingdrachen vorschieben. Noch nicht umgesetzt, im Aschesommer stoßen Drachen bisher nicht vor.

## 8. Entscheidungen (2026-12-22)

Der User hat die sechs Fragen an Claude übergeben („Entscheide die Drachenfragen selbst“). Alles lässt sich noch ändern, solange die Welle nicht gebaut ist.

| Nr. | Frage | Entscheidung | Grund |
|---|---|---|---|
| 1 | Umfang | Alle drei Wellen, in der Reihenfolge 7a, 7b, 7c | 7c braucht die Schupplinge als Händler (Karte, Drachenei) |
| 2 | Reitdrache | Der erwachsene Jungdrache ist am Boden reitbar und gleitet von Höhen. Das Gleiten folgt der Regel für Gleitflug im Flugbann. Kein echter Flug | Ein Flugreittier würde den Flugbann (06) aushebeln |
| 3 | Hortdrache | Legendäres Einzelwesen ohne Jahreszeit | Die vier Fremdfürsten gehören fest zu den vier Jahreszeiten |
| 4 | Schupplinge | Mit Lager und Tausch, wie geplant | Das erste Volk der Fremde, mit dem man friedlich etwas anfangen kann |
| 5 | Basilisk | Ja, aber erst nach 7c | Er gehört zu den Kryptiden und braucht nichts aus den Drachenwellen |
| 6 | Schwingdrache | Trägt höchstens 6 Blöcke hoch, lässt bei einem Treffer los, packt an bewohnten Orten nur den Nesträuber | 6 Blöcke Fall kosten 1,5 Herzen statt 2,5 |

## 9. Umsetzung

| Welle | Inhalt | Neue Systeme | Stand |
|---|---|---|---|
| 7a | Flugdrache, Glutsalamander, Schuppling, Schuppenältester | Schuppentotem, Lager, Tausch, Schulterbegleiter | **gebaut 2026-12-22** |
| 7b | Lindwurm, Schwingdrache | Köder, Hochtragen, Schwingdrache als Himmelsjäger. Dazu: Tausch gegen Lindwurmschuppen | **gebaut 2026-12-22** |
| 7c | Hortdrache, Hortwächter, Jungdrache | Drachenhort als Ereignis, Hortfrevel, Drachenei, Drachenblut. Dazu: Karte zum nächsten Hort, Drachenei beim Ältesten, NeoOrigins | **gebaut 2026-12-23** |
| danach | Basilisk | Spiegelschild | **gebaut 2026-12-23** |

Jede Welle mit Modell, Animationen, Klängen, Bestiarium, Tests und Testplan nach der Arbeitskarte (CLAUDE.md, „Neues Wesen“).

## 10. Welle 7a, wie sie im Mod ist (Startwerte)

Testplan: `testplans/fremde-welle7a.md`. Im Spiel noch nicht geprüft.

### 10.1 Die Arten

| Art | Leben | Werte | Verhalten |
|---|---|---|---|
| **Flugdrache** | 6 | Ring 1, Dschungel, Wald, Mangrove, bei Tag, Gruppe 1–3 | Klettert Stämme hinauf (höchstens 6 Blöcke), haftet 5 bis 15 Sekunden und gleitet davon: 0,3 Blöcke je Tick voran, höchstens 0,1 hinunter. Kein Fallschaden. Wer sich ohne Schleichen auf 5 Blöcke nähert, erschreckt ihn |
| **Glutsalamander** | 24 | Ring 3, Untergrund, nur mit Lava in 8 Blöcken, Biss 5 | Lebt in der Lava. Alle 7 bis 13 Minuten geht er für 15 bis 30 Sekunden an Land, höchstens 6 Blöcke weit. **Im Sommer** alle 2 bis 4 Minuten, 1 bis 2 Minuten lang und bis 18 Blöcke weit (seit 0.9.0, Startwerte). Kleine Tiere in 7 Blöcken schnappt er sich. An Land schläft er 30 bis 60 Sekunden in einem Glutfeuer, das so lange brennt. Danach bleibt er mindestens eine Minute wach. Es entsteht nur auf freiem, unbebautem Boden. Löscht es jemand, greift er den nächsten Spieler in 8 Blöcken an. Der Biss brennt 4 Sekunden, ein Schneeball macht 3 Schaden, Wasser schadet, Regen nicht |
| **Schuppling** | 24 | Ring 2, Sumpf, Dschungel, Fluss, bei Tag, Gruppe 3–5, Stich 5, Rüstung 4 | Lebt im Lager und tauscht. Der Schild fängt Geschosse von vorn |
| **Schuppenältester** | 40 | verborgen, nur in neuen Lagern (20 %), Stich 6, Rüstung 4 | Tauscht günstiger und gibt als Einziger ein Schuppentotem her. Kein Schild |

Abweichung vom Plan: Glutsalamander kommen nur unter Tage vor, nicht an Lavaseen der Oberfläche.

### 10.2 Schulterbegleiter

- Zähmen mit Spinnenauge oder Glutstaub (1 zu 3), damit auch züchten.
- **Aufsteigen:** Schleichen und Rechtsklick mit leerer Hand. **Absetzen:** Schleichen und nach unten sehen (Blick steiler als 60 Grad). Er steigt auch ab, wenn der Besitzer schläft, stirbt oder in den Zuschauermodus wechselt.
- Auf der Schulter ist er unverwundbar und nicht anklickbar. Fallschaden wird halbiert.
- Technik: Er reitet als Passagier auf dem Spieler. Minecraft speichert solche Passagiere nicht, deshalb legt `drache/Schulter` beim Abmelden und beim Wechsel der Dimension eine Kopie in die Spielerdaten und setzt ihn danach wieder auf. Alle 30 Sekunden wird sie erneuert, falls der Server abstürzt.
- Carry On nimmt dieselbe Geste, deshalb steht er dort auf der Sperrliste. Fangmods dürfen ihn weiter fangen.

### 10.3 Lager und Schuppentotem

- Lager entstehen nicht mit der Welt, sondern wenn eine Gruppe auftaucht. So funktioniert es auch auf vorgenerierten Welten. Der erste Schuppling stellt auf natürlichem Boden ein **Schuppentotem** auf und legt bis zu drei Moosteppiche aus. Die anderen schließen sich an, höchstens 6 je Lager.
- Kein neues Lager näher als 128 Blöcke an einem anderen und keines an bewohnten Orten. Schupplinge aus dem Spawn-Ei gründen keines, schließen sich aber an.
- Bewohner bleiben im Umkreis von 14 Blöcken, verschwinden nicht und zählen nicht zur Obergrenze wilder Wesen.
- Ein **wildes** Totem lässt beim Abbau nur 2 bis 4 Stöcke fallen und bringt das Lager auf. Das **eigene** vom Ältesten kann man versetzen. Schupplinge, die im Umkreis von 32 Blöcken auftauchen, bleiben bei ihm.
- **Groll:** Wer einen angreift oder das wilde Totem abbaut, dem grollt das Lager 3 Spieltage. Alle in 24 Blöcken greifen an, und niemand tauscht mit ihm. Andere Spieler betrifft das nicht. Im Kreativmodus gibt es keinen Groll.

### 10.4 Tausch

Rechtsklick öffnet das Handelsfenster von Minecraft. Jeder Schuppling hat drei zufällige, feste Angebote, je viermal pro Spieltag. Weiter als 8 Blöcke weg schließt es sich.

| Schuppling (3 davon) | Ältester (alle) |
|---|---|
| 3 Goldbarren → Segelhaut | 2 Goldbarren → Segelhaut |
| 8 Kabeljau → Segelhaut | 5 Kabeljau → Segelhaut |
| 6 Lachse → Panzerplatte | 4 Lachse → Panzerplatte |
| 16 Eier → Panzerplatte | 5 Goldbarren → Salamanderhaut |
| 2 Goldbarren → Schlingerschuppe | 12 Goldbarren → Schuppentotem |
| 12 Eier → 4 Schleimbälle | 6 Goldbarren → Lindwurmschuppe (Welle 7b) |
| 3 Tropenfische → Goldbarren | |
| 8 Goldbarren → Salamanderhaut | |
| 9 Goldbarren → Lindwurmschuppe (Welle 7b) | |

### 10.5 Materialien

- **Segelhaut** (Flugdrache): Seltsamer Trank + Segelhaut ergibt einen Trank des Langsamen Falls, wie Wolkenhaut, aber schon aus dem Grenzland.
- **Salamanderhaut** (Glutsalamander): **Salamanderstiefel** aus Lederstiefeln und 3 Salamanderhäuten. Magmablöcke und Lagerfeuer verbrennen einen nicht, jedes andere Feuer macht 25 % weniger Schaden.

### 10.6 Nach dem Spielen zu entscheiden

1. Sitzt der Flugdrache in der Ich-Ansicht im Bild? Der Platz steht in `Flugdrache.getVehicleAttachmentPoint`.
2. Sind die Preise richtig? Tropenfische gegen Gold könnten mit einer Fischfarm zu viel abwerfen.
3. Sind Lager häufig genug zu finden (Gewicht 4, Abstand 128 Blöcke)?
4. Zähmt Glutstaub zu leicht? Glutfalter gibt es im selben Ring.

## 11. Welle 7b, wie sie im Mod ist (Startwerte)

Testplan: `testplans/fremde-welle7b.md`. Im Spiel noch nicht geprüft.

### 11.1 Die Arten

| Art | Leben | Werte | Vorkommen |
|---|---|---|---|
| **Lindwurm** | 100 | Biss 9, Rüstung an Land 2, im Wasser 16 | Ring 3, Grenze 2, wandert nicht. Sümpfe, Mangroven und Seen, mindestens zwei Blöcke tief und zu zwei Dritteln offen (17 × 17 Blöcke). Einzeln, selten (Gewicht 3) |
| **Schwingdrache** | 90 | Stich 8, Rüstung 8 | Ring 4, Grenze 2, wandert nicht. Berge und Schluchten der Badlands. Einzeln, selten (Gewicht 4) |

Beide können als Elite vorkommen (Uralter Lindwurm, Gratschrecken). Keiner zerstört Blöcke, und keiner greift Spieler an bewohnten Orten an.

### 11.2 Lindwurm

- **Lauert** auf dem Grund und jagt, wer schwimmt oder im Boot sitzt. An Land greift er von sich aus nur an, wer ihm auf 8 Blöcke nahe kommt.
- **Griff:** Er packt zu und schleppt die Beute zum nächsten Ufer (bis 28 Blöcke, höchstens 12 Sekunden). Schwimmer hängen im Maul und verlieren jede Sekunde 1 Herz. Boote zieht er hinter sich her und wirft den Fahrer am Ufer hinaus. Ohne Ufer in der Nähe beißt er nur.
- **Freikommen:** Jeder Treffer des Gehaltenen befreit. Schleichen hilft nicht, unten steht nach kurzer Zeit „Schlag zu, damit er loslässt!“. Danach packt er 12 Sekunden lang nicht mehr zu.
- **An Land** ist er langsam und verliert seinen Panzer. Nach 25 Sekunden Kampf lässt er ab und kriecht ins Wasser zurück. Wer vom Ufer auf ihn schießt, trifft auf den Panzer, und er kommt dafür nicht heraus.
- **Köder:** Eine Kuh oder Mooshroom, an einem Zaun angeleint, lockt ihn aus 48 Blöcken an Land (Tag `fremde:lindwurm_koeder`). Er schlägt sie, frisst 12 Sekunden und ist danach zwei Spieltage satt. An bewohnten Orten holt er keine, Weidevieh in Siedlungen ist also sicher.

### 11.3 Schwingdrache

- **Boden:** Er kreist über seinem Nest und stößt auf Spieler in 40 Blöcken herab, die unter freiem Himmel stehen. Ein Dach rettet: Dann kreist er noch 10 Sekunden und gibt auf. An bewohnten Orten jagt er nur den, der ihm das Junge genommen hat, 5 Minuten lang.
- **Hochtragen:** Der erste Stoß packt zu (2 Herzen). Er trägt die Beute höchstens 6 Blöcke hoch und lässt sie fallen. Jeder Treffer auf ihn befreit sofort, auch der Pfeil eines Freundes. Schleichen hilft nicht. Danach packt er 20 Sekunden nicht mehr zu.
- **Stachel:** Sonst sticht er. Das Gift wirkt 6 Sekunden.
- **Himmelsjäger:** Fliegende verfolgt er wie die Sturmschwinge, sein Stoß gibt 20 Sekunden Flugbann. Er kommt deshalb über beide Spawner: gerufen vom Flugbann, dann zieht er nach der Jagd ab, oder von selbst in den Bergen, dann bleibt er am Nest. Er zählt zu beiden Obergrenzen.

### 11.4 Materialien

| Material | Woher | Daraus |
|---|---|---|
| **Lindwurmschuppe** | Lindwurm 3 bis 5, Tausch bei den Schupplingen | **Lindwurm-Rüstung** aus Eisenteilen: Schutz 19, Härte 4. Je Teil 10 % schneller schwimmen und 10 % Standfestigkeit |
| **Wurmzahn** | Lindwurm, 25 % | **Wurmzahnspeer**: 8 Schaden, Reichweite +1 Block, im Wasser 4 Schaden mehr |
| **Schwingenleder** | Schwingdrache 2 bis 3 | **Lederschwingen** (6 Leder + Segelhaut): gleiten wie Elytren, Haltbarkeit 300. Raketen zünden dabei nicht, der Flugbann gilt |
| **Drachenstachel** | Schwingdrache, 50 % | **Stacheldolch**: 5 Schaden, schnell, jeder Treffer vergiftet 4 Sekunden |

Der Uferschlinger-Satz schwimmt weiter schneller (15 % je Teil), schützt aber viel weniger.

### 11.5 Technik

- Gehaltene und Getragene sind Passagiere des Drachen (`drache/Griff`). So folgen sie ruckelfrei. Das Absteigen durch Schleichen verhindert `Griff`, Abmelden und Tod nie.
- Ein Boot steuert sein Fahrer selbst. Deshalb bekommt es den Zug als Bewegung geschickt, wie bei einem Rückstoß. Das ist im Testserver nur zur Hälfte prüfbar.
- `"orte": ["himmel", "oberflaeche"]` heißt: Himmelsjäger, der auch über den normalen Spawner kommt.

### 11.6 Nach dem Spielen zu entscheiden

1. Zieht der Lindwurm Boote fühlbar ans Ufer, auch gegen den Fahrer?
2. Ist der Köder zu stark? Zwölf Sekunden an Land ohne Panzer reichen einer Gruppe vielleicht für den ganzen Kampf.
3. Sind Lederschwingen zu früh zu haben? Sie ersetzen Elytren ohne das Ende, brauchen aber zwei bis drei Schwingdrachen.
4. Sind 6 Blöcke Fall auf einem Grat noch fair? Er trägt senkrecht hoch, neben einem Abgrund kann der Fall tiefer sein.

## 12. Welle 7c, wie sie im Mod ist (Startwerte)

Testplan: `testplans/fremde-welle7c.md`. Im Spiel noch nicht geprüft.

**Seit Welle 8a** heißt der Hortdrache **Feuerdrache**, hat vier Stufen und bekam den Erddrachen zur Seite. Werte, Fähigkeiten, Hortbewohner und Beute stehen in [13-echte-drachen.md](13-echte-drachen.md), Abschnitt 12, und gehen den Zahlen hier vor. Schlaf, Hortfrevel, Wächter und Karte gelten unverändert für beide.

### 12.1 Die Arten

| Art | Leben | Werte | Vorkommen |
|---|---|---|---|
| **Feuerdrache** (legendär, früher Hortdrache) | 300 (erwachsen) | Biss 12, Rüstung 12 | Ring 4 am Hort, junge auch in Ring 3 |
| **Hortwächter** (verborgen) | 50 | Stich 9, Rüstung 12 | zwei bis drei je Hort |
| **Jungdrache** (verborgen) | 20 / 40 / 70 | Biss 3 / 5 / 8 | nur aus dem Drachenei |

Feuerdrache, Erddrache, Wasserdrache, Luftdrache, Lichtdrache, Schattendrache und Jungdrache bilden die Familie **Echte Drachen** (*Draconidae*), der Hortwächter gehört zu den Drakonoiden.

### 12.2 Drachenhort

- **Entstehen:** In einer Region von Ring 4 auf „Erwacht“, fern von bewohnten Orten. Je Spieler und Spawner-Durchgang 5 % Chance, dass 40 bis 112 Blöcke entfernt eine große Höhle unter Bergen gesucht wird. Zwei Horte liegen mindestens 512 Blöcke auseinander.
- **Hort:** Ein Goldhaufen mit 27 Plätzen. Solange der Drache lebt, ist er weder abbaubar noch sprengbar, und Trichter holen nichts heraus.
- **Rauch:** Durchs Fernrohr sieht man bis 256 Blöcke weit Rauch über dem Berg.
- **Nach dem Sieg** ist der Hort abbaubar, der Inhalt bleibt. In der Region entsteht 30 Spieltage lang kein neuer.
- **Schalter** (Config, Abschnitt `drachenhort`): `aktiv`, `chance`, `abklingTage`, `drachenHerkuenfte`.

### 12.3 Feuerdrache am Hort

- **Schlaf:** Ihn wecken Hortfrevel, zwölf abgebaute Blöcke in 12 Blöcken Umkreis, kämpfende Hortwächter und ein Schlag. Lärm klingt ab, alle 10 Sekunden um einen Block. Nach 20 Sekunden ohne Gegner kehrt er heim und schläft weiter.
- **Kampf:** Schwanzhieb (9) in jeder Phase. Unter zwei Dritteln Leben dazu Feuerodem (6 je Stoß, 10 Blöcke weit). Unter einem Drittel auch Flug und Sturz (14). Er ruft Hortwächter, höchstens vier auf einmal.
- **Feuer** entzündet nur natürlichen, unbebauten Boden und erlischt nach kurzer Zeit.
- **Hortfrevel:** Ansehen und Hineinlegen sind erlaubt. Wer etwas nimmt, wird verfolgt, höchstens 256 Blöcke weit vom Hort und höchstens 5 Minuten. Steht der Dieb mehr als 40 Blöcke entfernt unter freiem Himmel, erscheint der Drache über ihm. Er merkt sich den Dieb 3 Spieltage: Wer in dieser Zeit auf 32 Blöcke herankommt, weckt ihn.
- **Bewohnte Orte:** Dort greift er nur den Dieb an und jeden, der ihn verletzt. Nachbarn, Kolonisten und Vieh trifft auch sein Odem nicht. Junge Drachen ruft er dort nicht. Die Unruhe der Region steigt jede Minute um 2 (User, 2026-12-25: Zuhause ist kein Freifahrtschein, 01, Abschnitt 10a).
- **Beute:** ein Drachenherz, 8 bis 16 Drachenschuppen, 1 bis 2 Drachenblut. Die Unruhe der Region fällt auf 0.

### 12.4 Hortwächter

Sie schlafen mit dem Drachen. Wer aufrecht auf 7 Blöcke herankommt, weckt sie, wer schleicht, erst ab 2 Blöcken. Sobald einer trifft oder getroffen wird, wacht auch der Drache auf.

### 12.5 Drachenei und Jungdrache

**Überholt seit Welle 8b:** Der Jungdrache ist jetzt der eigene Drache mit Stufen und echtem Flug, und der Schuppenälteste verlangt für ein Ei das Herz eines alten Drachen. Es gilt [13-echte-drachen.md](13-echte-drachen.md), Abschnitt 13.

- **Ei:** mit 15 % Chance im Hort, oder beim Schuppenältesten gegen ein Drachenherz. Es reift nur neben Lava oder einem brennenden Lagerfeuer, solange ein Spieler in 32 Blöcken ist, im Mittel in 3 Spieltagen.
- **Wachsen:** 20 Spieltage in drei Größen (0,4 / 0,7 / 1,0). Die Zeit zählt nur, solange er geladen ist.
- **Kampf:** Er speit kleine Flammen auf Gegner seines Besitzers. Der Boden brennt nicht.
- **Reiten:** Erwachsen trägt er seinen Besitzer. Von Höhen gleitet er, steigt aber nie. Der Gleitritt zählt für den Flugbann wie Elytren, unter Flugbann fällt er. Fallschaden nimmt dabei niemand.

### 12.6 Materialien

| Material | Woher | Daraus |
|---|---|---|
| **Drachenschuppe** | Feuerdrache, Hortwächter 0 bis 2 | **Feuerdrachenrüstung** aus Diamantteilen (die der anderen Elemente: [13](13-echte-drachen.md), Abschnitt 17.6): Schutz 20, Härte 12. Je Teil 20 % weniger Feuerschaden und 10 % weniger Schaden durch Geschosse |
| **Drachenblut** | alle echten Drachen | Trinken: 5 Minuten Resistenz II und Feuerresistenz. Krähen, Elstern, Falken und Papageien zeigen auf Behälter, die noch niemand geöffnet hat. Treffer von hinten machen 50 % mehr Schaden (Lindenblatt) |
| **Drachenherz** | alle echten Drachen ab Erwachsen | Talisman oder Nebenhand: überlebt alle 5 Spieltage einmal tödlichen Schaden mit 2 Herzen. Danach 20 Sekunden Schwäche II, 5 Sekunden Langsamkeit und keine Regeneration (abgeschwächt 2026-12-23, vorher jeden Spieltag mit 4 Herzen). Oder Tausch gegen ein Drachenei |

**Karte:** In Ring 3 und 4 verkauft ein Schuppling eine Karte zum nächsten bewachten Hort (bis 2.048 Blöcke) gegen 12 Goldbarren und einen Kompass.

**NeoOrigins:** Mit einer Drachen-Herkunft (Draconic, Sea, Cave, Forest Dragon) greifen Schupplinge und Hortwächter nicht an, und der Drache wacht nur bei Hortfrevel oder einem Schlag auf.

### 12.7 Abweichungen vom Konzept

- Die Jagd endet nach 5 Minuten, statt bis zur Rückkehr des Diebs zu dauern. So bleibt die Heimsuchung einer Siedlung kurz.
- Der Drache fliegt nicht sichtbar aus der Höhle, sondern erscheint über dem Dieb. Ein so großes Wesen findet den Weg durch enge Gänge nicht.
- Die Belohnung für „alle Drachen erforscht“ (Abschnitt 7) ist nicht umgesetzt.

### 12.8 Nach dem Spielen zu entscheiden

1. Entstehen Horte oft genug? Eine Chance von 5 % und die Höhlensuche unter Bergen lassen sich nur im Spiel beurteilen.
2. Sind 300 Leben für eine Gruppe genug und allein noch zu schaffen?
3. Ist der gleitende Jungdrache zu nützlich gegenüber den Lederschwingen?
4. Soll es die Belohnung für alle erforschten Drachen geben, und welche?
5. Ist die Drachenrüstung mit vier Teilen (80 % weniger Feuerschaden) zu stark?
