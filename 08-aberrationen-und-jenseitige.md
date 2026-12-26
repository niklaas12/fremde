# Wesen der Fremde – Aberrationen und Jenseitige (Entwurf, Stand 2026-12-16)

Zwei neue Klassen für die späten Ringe. Beide stehen **außerhalb der normalen Stufen**: Sie gehören zu keinem Ring, wandern nicht und tauchen nur selten auf. Alles hier ist ein **Entwurf mit Startwerten**. Bestätigt (User, 2026-12-16): die Namen, der Fundort des Stücks und der Beginn ab Summit. Umgesetzt ist **Welle 5a** (Einbruch, die sechs Aberrationen und die Verwendung ihrer Materialien, Stand 2026-12-16, Startwerte in Abschnitt 4.1). Aus **Welle 5b** sind die Entrückung, Fahler Gast, Horizontgänger und Tiefenchor umgesetzt (Startwerte in Abschnitt 5.3). Aus **Welle 5c** sind Dunkelgestirn, Traumschläfer und Traumfänger umgesetzt (Abschnitt 5.4). Nur der König in Gelb ist noch Entwurf. Die Systeme dahinter (Welt-Stufen, Ruhe für Bauende, Bestiarium) sind in [01-grundlagen.md](01-grundlagen.md) und [05-systematik.md](05-systematik.md) beschrieben.

## 1. Namen

| Englisch | Deutsch (Vorschlag) | Gedanke dahinter |
|---|---|---|
| Aberrations | **Aberrationen** | Der Begriff ist im Deutschen geläufig („Abweichung, Fehlbildung“) und wird in deutschen Rollenspielen genauso verwendet. Passt zu Wesen, die schlicht falsch zusammengesetzt sind. |
| Eldritch | **Jenseitige** | „Eldritch“ heißt unheimlich, fremdweltlich. Das deutsche „unheimlich“ ist zu allgemein. „Jenseitige“ sagt, dass sie von außerhalb der Welt kommen, und lässt Platz für den kosmischen Schrecken. |

Verworfene Alternativen für die Jenseitigen: „Äußere“ (zu nah an Lovecrafts „Äußeren Göttern“), „Schauerwesen“, „Weltfremde“. **Bestätigt.** Fachnamen im Bestiarium bleiben erfundenes Latein.

## 2. Gemeinsame Regeln

Beide Klassen folgen denselben Grundsätzen. Abweichungen stehen bei den Klassen.

| Regel | Festlegung (Startwerte) |
|---|---|
| **Außerhalb der Stufen** | Kein Heimatring, keine Wanderung, keine Front. Im Datapack ein Feld `ausserhalb: true`: Das Wesen wandert nicht, bekommt keinen Ringbonus, zählt nicht fürs Zurückdrängen und hat eine eigene Einbruchs-Chance statt der normalen Spawn-Gewichte. |
| **Wo** | Nur Ring 3 (sehr selten) und Ring 4 (selten). Ring 0 bis 2 nie. |
| **Selten** | Eine Einbruchs-Chance je Spawn-Wurf, deutlich unter der normalen Spawnrate. Höchstens **ein** Wesen dieser beiden Klassen im Umkreis von 128 Blöcken um einen Spieler. Nach einem Erscheinen ruht die Gegend mindestens einen Spieltag. |
| **Ruhe für Bauende** | Nie an bewohnten Orten (ab 30 % Zivilisation) und nie im Umkreis von 64 Blöcken davon. Sie folgen auch niemandem dorthin: Wer an einem bewohnten Ort steht, ist kein Ziel, auch nicht zur Vergeltung, und wer sich dorthin rettet, wird innerhalb einer Sekunde vergessen. Brut, Zehren, Schwerefalte, Leerenpuls und Traumschlag treffen dort ebenfalls niemanden. Das gilt ohne Ausnahme, auch für die Jenseitigen. |
| **Keine Eliten** | Sie werden nie zu Apotheosis-Eliten. Sie sind schon die Ausnahme. |
| **Keine Blockveränderungen** | Wie überall (Abschnitt 1.2 in [02-wesen.md](02-wesen.md)). Nichts frisst Blöcke, nichts setzt Feuer oder Wasser. |
| **Stärke** | Eigene Grundwerte über denen von Ring 4. Welt-Stufen: Kleine Wesen nehmen das **Kämpfer-Profil** (Zuschlag auf Leben und Schaden, [01-grundlagen.md](01-grundlagen.md), Abschnitt 11), große und Bosse das **Fürsten-Profil** (Faktoren, Rüstungs- und Schutzdurchschlag). Beides steht bei jedem Wesen in der Spalte „Profil“. |
| **Bestiarium** | Jede Art hat einen Eintrag mit Zeichnung. Beide Klassen haben ihre eigenen Familien und gelten für die Vollständigkeit wie alle anderen ([05-systematik.md](05-systematik.md)). |
| **Spawn-Ei** | Im Kreativmenü nur für die Aberrationen. Die Jenseitigen nur per Befehl. |

Die Wesen dieses Dokuments sind **nicht 1 zu 1 aus Lovecrafts Werken** oder dem erweiterten Mythos übernommen. Es gibt keine bekannten Namen, Götter oder Orte daraus. Einzige Ausnahme ist der König in Gelb nach Robert W. Chambers (Abschnitt 5).

## 3. Entrückung (Effekt der Jenseitigen)

Die Jenseitigen töten selten selbst. Sie wirken auf den Verstand. Dafür gibt es einen neuen Effekt **Entrückung** mit drei Stufen. Er ist **kein Schaden**: Er macht unsicher, schwächt aber nie bis zum Tod.

| Stufe | Name | Wirkung |
|---|---|---|
| I | Flüstern | Falsche Geräusche aus der Umgebung (Schritte auf Kies, Stein, Gras, Holz und Sand, ferne Rufe, Türen, Falltüren, Kisten, Fässer, Wasser, Eimer, Abbauen, Aufheben, Ofen, Glocke). Nur Klang, keine Wirkung auf Werte. |
| II | Verzerrung | Alle 30 Sekunden kurze Übelkeit. Fernes sieht leicht verändert aus (Nebel, Farbstich). |
| III | Leere | Dauerhaft Schwäche I und alle 60 Sekunden 5 Sekunden Dunkelheit. |

- **Aufbau:** Ein Jenseitiger in Sichtweite oder Hörweite steigert die Entrückung (je Art unterschiedlich, siehe unten). Jede Art nennt ihre Stufe und Reichweite.
- **Abbau:** Eine Stufe je Minute bei Tageslicht oder Blocklicht ab 12 und sofort an bewohnten Orten. Hat man sie selbst verschuldet (zweiter Akt, Kampf gegen den König), klingt sie auch dort nur normal ab. Milch hilft nicht.
- **Schutz (bestätigt, User, 2026-12-19):** drei Stufen, siehe Abschnitt 6: der **Chorstein** nimmt einmalig eine Stufe, der **Fahle Schleier** (Helm) begrenzt auf Stufe II, die **Blasse Maske** (nur vom König) macht ganz unempfindlich.
- **Ruhe:** An bewohnten Orten gilt der Effekt nur für selbst Verschuldetes.

## 4. Aberrationen

*Seltsame, falsch zusammengesetzte Wesen. Kein Grauen, sondern Fehlformen der Natur. Sie wirken wie ein Kampf, den die Natur verloren hat.*

| Familie | Fachname | Arten |
|---|---|---|
| **Flickwesen** | *Consutidae* | Stückwerk, Gliederwurm, Tauschling |
| **Fehlformen** | *Malformidae* | Brutsack, Lotverderber, Zehrling |

| Wesen | Verhalten | Typ | Wo | Chance | Profil | Leben / Schaden (Haven) |
|---|---|---|---|---|---|---|
| Stückwerk | feindlich | Einzel | Ring 3 und 4, Oberfläche | 0,5 % / 1,0 % | Kämpfer | 60 / 9 |
| Gliederwurm | feindlich | Einzel | Ring 3 Untergrund, Ring 4 Sand und Terrakotta | 0,5 % / 1,0 % | Kämpfer | 80 / 10 |
| Tauschling | neutral | Einzel | Ring 3 und 4, Oberfläche | 0,5 % / 1,0 % | Kämpfer | 45 / 7 |
| Brutsack | neutral | Einzel | Ring 4, Oberfläche und Untergrund | 1,0 % | Kämpfer | 100 / – (Brut: 3) |
| Lotverderber | neutral | Einzel | Ring 4, schwebend | 0,7 % | Kämpfer | 50 / 6 |
| Zehrling | neutral | Einzel | Ring 4, schwebend, nachts | 0,7 % | Kämpfer | 70 / 5 |

Die Chancen sind je Spawn-Wurf in Ring 3 / Ring 4 und gelten ab Unruhe „Unruhig“. Alle Zahlen sind Startwerte.

**Stückwerk**
- Ein Körper aus Teilen anderer Wesen der Fremde: Frostwolf-Kopf, Dornen auf dem Rücken, Krähenflügel, Glutklauen. Er hat vier **Formen** und wechselt alle 20 Sekunden.
- Frostform: Bisse unterkühlen, immun gegen Frost, 50 % mehr Schaden durch Feuer. Glutform: Bisse setzen 3 Sekunden in Brand, immun gegen Feuer, 50 % mehr Schaden durch Wasser (Eimer, Regen zählt nicht). Dornform: Treffer verlangsamen, Rückstoß-Immunität. Krähenform: schnell, Treffer blenden kurz, 50 % mehr Schaden durch Pfeile.
- Herausforderung: Waffe und Taktik zum Formwechsel anpassen. Der Wechsel ist angekündigt (Farbe, Geräusch, eine Sekunde Pause).
- Drops: Nahtgarn (Zutat, Verwendung offen).

**Gliederwurm**
- Ein langer, gegliederter Wurm aus sechs Gliedern. Bei jedem Viertel seines Lebens löst sich ein Glied und kämpft 20 Sekunden als eigenes kleines Wesen weiter (15 Leben, Schaden 4). Höchstens vier Glieder. Der Kopf wird mit jedem verlorenen Glied schneller. Er stirbt nur, wenn der Kopf fällt, die Glieder vergehen dann sofort.
- Herausforderung: Schaden auf den Kopf konzentrieren und die Glieder ignorieren.
- Drops: Gliederknochen.

**Tauschling**
- Ein unruhiger Wirbel aus Haut und Gewebe. Alle 8 Sekunden vertauscht er den Platz mit seinem Ziel, wenn beide Orte sicher sind (nie Lava, Wasser, nie mehr als 3 Blöcke Fall). Er wird gereizt durch Treffer, nicht durch Nähe.
- Herausforderung: Fernkämpfer landen plötzlich im Nahkampf, Nahkämpfer in der Ferne.
- Drops: Tauschhaut.

**Brutsack**
- Ein pulsierender Sack, der festsitzt. Ab 12 Blöcken Nähe lässt er alle 6 Sekunden einen **Brutling** schlüpfen (2 Leben, Schaden 3, höchstens 6 zugleich). Die Brut vergeht, wenn der Sack fällt. Feuer und Schaden aus der Ferne wirken normal, der Sack ist langsam und hat keine eigenen Angriffe.
- Herausforderung: Bevor man ihn erreicht, muss man die Brut durchbrechen oder sie meiden. Die Rate steigt mit der Unruhe der Region.
- Drops: Brutdrüse.

**Lotverderber**
- Ein schwebender, schiefer Körper mit einer **Schwerefalte** (Radius 6). Wer darin ist, bekommt Langsamen Fall und wird sanft angehoben. Wer sie verlässt, hat 5 Sekunden Langsamen Fall, damit nichts Tödliches passiert. Neutral, bis man ihn trifft. Dann kehrt er die Falte kurz um (die Betroffenen werden zum Boden gedrückt, nie mit Fallschaden).
- Herausforderung: Kampf in der Luft, Distanz halten, Pfeile fliegen in der Falte unberechenbar.
- Drops: Schwerekern.

**Zehrling**
- Ein schwebender, mattgrauer Beutel mit vielen dünnen Fäden. Spieler im Umkreis von 8 Blöcken bekommen den Effekt Hunger und verlieren Sättigung, er heilt sich mit. Neutral, solange man Abstand hält (mehr als 8 Blöcke).
- Herausforderung: Schnell töten oder Abstand halten. Er flieht, wenn man ihn trifft, und kommt nach 30 Sekunden zurück.
- Drops: Zehrfaser.

### 4.1 Umsetzung (Welle 5a, 2026-12-16)

Umgesetzt mit den Werten aus der Tabelle oben. Wo das Konzept Spielraum ließ, gelten diese **Startwerte** (Bestätigung offen):

- **Einbruch:** Datenfeld `einbruch` (siehe [01-grundlagen.md](01-grundlagen.md), Abschnitt 13). Der Wurf findet bei jedem Spawn-Versuch statt, der die normale Spawnchance schon bestanden hat, vor der normalen Auswahl. Feindliche Aberrationen zählen zur Grenze feindlicher Wesen je Spieler (Ruhe für Bauende).
- **Licht:** Die Aberrationen brechen bei jedem Licht ein, nur der Zehrling nur nachts. Das Konzept nannte keine Lichtregel.
- **Gliederwurm:** In Ring 3 und 4 jeweils im Untergrund und in Wüste und Tafelland (das Konzept trennt: Ring 3 Untergrund, Ring 4 Sand und Terrakotta). Das abgelöste Glied ist keine Art im Bestiarium. Es bekommt keine Beute, wohl aber den Zuschlag der Welt-Stufen.
- **Stückwerk:** Die Formen wechseln in fester Reihenfolge Frost, Glut, Dorn, Krähe. Während der Ankündigung zittert es und flackert hell, die Form erkennt man an der Tönung (bläulich, orange, grünlich, dunkel). Glutform im Wasser (Eimer, kein Regen): 3 Schaden je Sekunde. Krähenform: 40 % schneller, Blindheit 2 Sekunden. Dornform: Langsamkeit II für 3 Sekunden.
- **Tauschling:** Tauscht nie in Flüssigkeiten, Feuer, Magma, Kakteen, Beerensträucher oder Pulverschnee und nie über mehr als 3 Blöcke Fall.
- **Brutsack:** Bei Aufgewühlt alle 4,5 Sekunden, bei Erwacht alle 3 Sekunden ein Brutling. Er bewegt sich nicht und lässt sich nicht schieben.
- **Lotverderber:** Hebt nur Spieler unter seiner eigenen Höhe an, mit Schwebe I. Kreative und Zuschauer sind nicht betroffen. Die Umkehr dauert 3 Sekunden, danach bekommen alle in der Falte 5 Sekunden Langsamen Fall.
- **Zehrling:** Hunger II für 3 Sekunden und 1 Sättigung je Sekunde, 1 Leben Heilung je gezehrtem Spieler. Nach der Flucht kehrt er an den Ort zurück, an dem er getroffen wurde. Er flieht 2 Blöcke über dem Ort des Treffers. Kommt er nach einer Minute nicht zurück, bleibt er, wo er ist (Startwerte).
- **Lotverderber und Zehrling** greifen nie selbst an. Der Schaden aus der Tabelle (6 und 5) wirkt deshalb nicht.
- **Verwendungen (Abschnitt 6.2):** Nahtgarn als Besatz, Gliederkette, Tauschband, Trank der Fülle, Lotstiefel, Trank der Genügsamkeit, beschrieben in [07-ausruestung.md](07-ausruestung.md). Das Nahtgarn als Reparaturmaterial und für den Fahlen Schleier folgt mit Welle 5b.

## 5. Jenseitige

*Wesen, die nicht hierher gehören. Sie wirken auf den Verstand und greifen selten an. Die Ruhe, die sie hinterlassen, ist das Beunruhigende.*

| Familie | Fachname | Arten |
|---|---|---|
| **Hof von Karkosa** | *Carcosidae* | König in Gelb, Fahler Gast |
| **Himmelsfremde** | *Aliastridae* | Horizontgänger, Dunkelgestirn, Tiefenchor, Traumschläfer |

| Wesen | Verhalten | Typ | Wo | Chance | Profil | Leben / Schaden (Haven) |
|---|---|---|---|---|---|---|
| König in Gelb | feindlich (nur im Stück) | Fürst | Ring 4, Oberfläche, durch Gegenstand gerufen | – | Fürst | 600 / 18 |
| Fahler Gast | neutral | Einzel | Ring 4, Oberfläche, nachts | 0,3 % | Kämpfer | 60 / 8 |
| Horizontgänger | nie feindlich | Einzel | Ring 4, Oberfläche, Dämmerung | 0,3 % | – | unverwundbar |
| Dunkelgestirn | neutral | Einzel | Ring 4, hoch über dem Boden | 0,2 % | Fürst | 150 / 10 |
| Tiefenchor | feindlich | Gruppe | Ring 4, tiefes Wasser | 0,2 % | Kämpfer | 5 × 80 / 8 |
| Traumschläfer | neutral (schläft) | Groß | Ring 4, Oberfläche | 0,1 % | Fürst | 500 / 30 |

Die Chancen gelten je Spawn-Wurf in Ring 4 ab Unruhe „Aufgewühlt“ und sind Startwerte.

### 5.1 Der König in Gelb

**Achtung:** Seit 0.1.2 gilt für Text, Werte, Kampf und Ende Abschnitt 5.6. Was unten davon abweicht, ist überholt.

Er ist **kein Monster, das irgendwo spawnt**. Er ist die Gestalt aus dem Theaterstück, das Menschen den Verstand raubt. Das ist die Vorlage bei Robert W. Chambers (1895): Man liest ein Buch, und danach lässt es einen nicht mehr los. Hier ist es ein Gegenstand, den man findet, und der König kommt, wenn man weiterliest.

**Aussehen und Name.** Eine zu hohe Gestalt mit zu schmalen Schultern, knapp 4 Blöcke mit Krone, der Oberkörper leicht gegen den Unterleib verdreht. Sie schwebt knapp über dem Boden und wirft keinen Schatten. Die fahlgelben Roben werden nach unten dunkel wie verrottet und enden in Fäden. Von den Schultern hängen lange Stoffbahnen. Die Kapuze fällt als Kragen über die Schultern, davon hängen zwei dunkelrote Bänder. Der Kopf hängt stark schief zur Seite, er sinkt langsam weiter und schnappt dann zurück. In der Kapuze ist Dunkelheit und eine kleine, leere, fahle Maske, schief eingesetzt. Darauf eine hohe, dunkle Zackenkrone mit dem Gelben Zeichen vorn und zwei hellen Geweihästen. Die Ärmel sind zu lang, die Hände bleiben darin verborgen, nur drei dunkle, gekrümmte Krallen ragen heraus und zucken einzeln. Fällt die Maske, ist unter der Kapuze nichts. Er schreitet nicht, er gleitet, lautlos. Um ihn liegt gelber Dunst. Sein Reich heißt **Karkosa**, dort stehen zwei Sonnen am Himmel und die Schatten werden lang.

**Das Stück (Gegenstand).** *Der König in Gelb* ist ein sehr seltenes Fundstück. Fundort (bestätigt): Truhen der blauen Irrlichter und Knochensammler-Horte in Ring 4, Chance höchstens 1 %. Das Stück hat weder Lootr-Sonderregel noch Spawn-Ei. Im Knochensammler-Hort liegt es als echter Gegenstand (er sammelt ihn also vorher ein).
- **Form (bestätigt):** Das Stück ist ein echtes Theaterstück in zwei Akten, als beschriebenes Buch (Seiten mit Rollen und Regieanweisungen). **Akt 1 steht in normalem, lesbarem Text.** **Akt 2 steht als gegarbelter Text**: Die Seiten sind verzerrt und nur teilweise lesbar (Minecraft-Formatierung „verschleiert“, lesbar bleiben nur wenige Wörter; seit 2026-12-17 nimmt die Verschleierung Seite um Seite zu, auch über die Regieanweisungen, damit sich der Wahnsinn breitmacht; seit 2026-12-18 schneller, und beide Akte stehen in einem Buch). Der Text ist geschrieben (2026-12-17), Aufbau und Quellen in [09-chambers-vorlage.md](09-chambers-vorlage.md), Abschnitt 7.
- **Akt 1** lässt sich immer lesen. Er ist harmlos: Text, Lore, Entrückung I für eine Minute. Er enthält das Lied der Cassilda in deutscher Fassung.
- **Akt 2** lässt sich nur lesen
  - unter freiem Himmel, nachts, in Ring 4 und weit weg von jeder Zivilisation,
  - als Spieler auf der Welt-Stufe **Summit oder Pinnacle** (bestätigt: erst ab Summit). Ohne Apotheosis gibt es keine Stufen, dann ist das Stück ein Buch ohne Wirkung.
  Sonst ist das Stück nur ein Buch (die Entrückung steigt auf Stufe III, der König kommt nicht).
- Wer Akt 2 liest (also den gegarbelten Text), erreicht sofort Entrückung III. Nach 90 Sekunden Dunst erscheint der König am Rand der Sicht. Er ist da, **das Stück beginnt**.

**Ablauf des Kampfs: drei Szenen** (jeweils ein Drittel seines Lebens; „Szene“ und nicht „Akt“, damit es nicht mit den zwei Akten des Stücks verwechselt wird).
- **Szene I, der Hof** (100 bis 66 %): Er steht still und greift nicht an. Er „liest“. Die **Fahlen Gäste** (maskiert, je 60 Leben) kommen in Wellen (3, später 5). Das **Gelbe Zeichen** markiert einen Spieler: ein leuchtendes Zeichen über dem Kopf. Wer darin Sichtkontakt zum König hat, nimmt durchschlagenden Schaden. Abhilfe: hinter einen Block treten. Je Szene wechselt die Markierung.
- **Szene II, die Maske** (66 bis 33 %): Er geht auf Spieler zu. **Zwei Sonnen** sind zwei Lichtstrahlen, die von entgegengesetzten Seiten über die Bühne wandern (Ansage, eine Sekunde Vorwarnung, durchschlagend). Die Gäste tragen identische Masken: Der König versteckt sich zeitweise unter ihnen. Nur der Treffer auf den Richtigen zählt (erkennbar am Dunst, am falschen Schatten).
- **Szene III, Karkosa** (33 bis 0 %): Alle Spieler nehmen Entrückung III. Die **Schatten wachsen**: Jeder Spieler wirft einen Schatten, der als Zone nachwächst und durchschlagenden Schaden macht, solange man darin steht. Die Maske reißt, darunter ist kein Gesicht, nur Dunkelheit. Jetzt trifft jeder Schlag.

**Werte (Startwerte).** Fürsten-Profil mit eigener Basis. Haven: 2400 Leben, 36 Schaden (bis 0.1.1: 600 und 18).

| Stufe | Leben | Nahkampf |
|---|---|---|
| Summit | 48 000 | 144 |
| Pinnacle | 108 000 | 252 |

Er reagiert nicht auf niedrigere Stufen (siehe Akt 2). Etwa die Hälfte seiner Fähigkeiten ist durchschlagend (Zeichen, Zwei Sonnen, Schatten), der Nahkampf nicht.

**Ruhe.** Ist kein Spieler mehr im Umkreis von 64 Blöcken, klappt er das Buch zu und verschwindet, ohne zu heilen. Wer ihn besiegt, bekommt: die **Blasse Maske** (immun gegen Entrückung, Talisman), das **Gelbe Zeichen** (Gegenstand, Verwendung offen), Mantelfetzen. Das Stück kommt nach einem Sieg nie zurück: Es zerfällt. Der König ist „nie ganz fort“, das Stück kann aber in 30 Spieltagen wieder gefunden werden (Startwert).

**Lied der Cassilda:** im Stück wörtlich nach Chambers übersetzt, alle vier Strophen (siehe [09-chambers-vorlage.md](09-chambers-vorlage.md), Abschnitt 7).

### 5.2 Die anderen Jenseitigen

**Fahler Gast**
- Eine hohe, höfliche Gestalt wie ein Höfling des Königs: verblichene, staubgelbe Robe, nach unten dunkel und zerrissen, hohe helle Halskrause, zu lange Ärmel mit langen grauen Fingern, eine Spange mit dem Gelben Zeichen. Keine Kapuze: ein kahler, dunkler Kopf, davor eine glatte, fahle Maske ganz ohne Gesicht. In der rechten Hand hält er eine gelbe Einladungskarte. Er folgt Spielern in 20 Blöcken Abstand und verbeugt sich. Wer sich ebenfalls verbeugt (Schleichen), dem hinterlässt er eine **Einladung** (siehe unten) und verschwindet. Wer ihn angreift, den greift er an und ruft keinen weiteren Gast.

**Die Einladung (bestätigt: garantiert den Hort).**
- **Ziel:** der nächste Knochensammler-Hort in Ring 4, mehr als 64 Blöcke von jeder Zivilisation entfernt (Ruhe für Bauende). Ist keiner bekannt, entsteht einer an einer ruhigen Stelle in Ring 4, sobald der Eingeladene in ihre Nähe kommt (2026-12-23). Der Gast gibt die Einladung also immer.
- **Garantie:** Im Ziel-Hort liegt das Stück sicher, genau einmal. Das Ziel wird beim Übergeben festgelegt und gilt nur für diesen Spieler. Zwei Einladungen führen nie zum selben Hort.
- **Hinweis:** Die Einladung ist eine gelbe Karte ohne Koordinaten. Sie nennt die Richtung als Himmelsrichtung („Gegen Abend“) und die Entfernung grob („Weit“, „Nah“). Unter 32 Blöcken zum Ziel leuchtet sie schwach gelb.
- **Text (Vorschlag):** „Ihr seid erwartet. In der Dämmerung, wo die Knochen schlafen.“ Der Name Karkosa fällt erst im Stück.
- **Verfall:** Die Karte verfällt, sobald der Hort geleert ist. Wer sie vorher verliert, bekommt keine zweite, es sei denn, er trifft den Gast erneut.
- **Stufen:** Das Stück wirkt erst ab Summit, die Einladung wird aber auf jeder Stufe vergeben. Sie zeigt früh den Weg, Akt 2 bleibt gesperrt.
- **Technik:** Der Hort bekommt eine Marke (Spieler-ID) im Gebiet des Knochensammlers. Ohne Marke wirft er das Stück nur mit der normalen Chance.
- Dazu die Gäste des Königs: Sie erscheinen nur im Stück.
- Entrückung I in 16 Blöcken. Drops: Gelbes Tuch.

**Horizontgänger**
- Eine sehr hohe, dünne Gestalt am Horizont, 70 bis 100 Blöcke entfernt, nur in der Dämmerung. Er greift nie an, ist nicht zu erreichen und weicht im gleichen Tempo zurück, wenn man auf ihn zugeht. Wer ihn zwei Sekunden lang ansieht, bekommt Entrückung II für eine Minute.
- Er zählt fürs Bestiarium als gesichtet, **wenn man ihn durch das Fernrohr ansieht**. Das ist die ganze Belohnung: Die Erkundung der Wesen ist hier der Inhalt.

**Dunkelgestirn**
- Eine schwarze Kugel, zwei Blöcke groß, die 8 bis 14 Blöcke über dem Boden schwebt. Sie saugt Licht: Im Umkreis von 24 Blöcken gilt für Spieler der Effekt Dunkelheit. Pfeile und fallengelassene Gegenstände werden langsam angezogen und kreisen um sie, sie gehen **nicht verloren** und fallen beim Tod des Gestirns herunter oder nach 5 Minuten.
- Neutral, bis man es trifft. Dann alle 4 Sekunden ein **Leerenpuls**: ein Ring, der durchschlagenden Schaden macht und nach innen zieht.
- Herausforderung: Es ist weit oben. Man braucht Fernwaffen oder einen Weg nach oben. Fürsten-Profil, weil es ein einzelner, schwer erreichbarer Gegner ist.

**Tiefenchor**
- Fünf blinde Sänger, die im tiefen Wasser einen Ring bilden. Ihr Lied bewirkt Entrückung II für alle Spieler im Umkreis von 24 Blöcken, auch über Wasser. Schwimmer werden langsam zur Mitte gezogen. Feindlich, nur gegen Spieler im Wasser oder auf Booten.
- Alle fünf müssen fallen. Jeder Sänger, der fällt, macht den Chor leiser und schwächt die Entrückung um eine Stufe.
- Drops: Chorstein.

**Traumschläfer**
- Ein riesiger, schlafender Koloss auf der Oberfläche, größer als der Riese. Er liegt still. **Er träumt:** Im Umkreis von 96 Blöcken erscheinen Aberrationen fünfmal so oft, ohne die Abklingzeit der Region (ein Spieltag) (User, 2026-12-17), und im Umkreis von 48 Blöcken gilt Entrückung I.
- Neutral. Er wacht nur auf, wenn man ihn trifft. Dann ein **Traumschlag** (Umkreis, Rückstoß, durchschlagend) und eine Stampf-Folge. Er heilt im Schlaf 5 % je Sekunde: Man muss ihn in einem Zug niederringen. Wacht niemand mehr in der Nähe, schläft er nach einer Minute wieder ein und heilt vollständig.
- Wer ihn erschlägt, beendet den Traum: In 96 Blöcken Umkreis gibt es 10 Spieltage lang keine Aberrationen mehr.
- Fürsten-Profil, Leben auf Pinnacle (Faktor 45) 22 500, Schaden 210. Drops: Traumkern.

### 5.3 Umsetzung (Welle 5b, 2026-12-16)

Umgesetzt sind die Entrückung, der Fahle Gast, der Horizontgänger, der Tiefenchor, der Fahle Schleier und der Chorstein. Wo das Konzept Spielraum ließ, gelten diese **Startwerte** (Bestätigung offen):

- **Entrückung:** Die Nähe eines Jenseitigen hält 10 Sekunden nach, der Blick auf den Horizontgänger eine Minute. Stufe I: etwa alle 8 Sekunden ein falsches Geräusch (Schritte, Türen, ein Dorfbewohner, Höhlenklang), nur für den Spieler hörbar. Stufe II: alle 30 Sekunden 5 Sekunden Übelkeit, Nebel nach 56 Blöcken mit gelblichem Stich. Stufe III: Schwäche I, alle 60 Sekunden 5 Sekunden Dunkelheit, Nebel nach 32 Blöcken. Abbau: eine Stufe je Minute bei Licht ab 12 am Kopf, im Dunkeln läuft nur die Dauer ab. An bewohnten Orten fällt sie sofort ab und baut sich nicht auf. Kreative sind nie betroffen.
- **Fahler Gast:** Er verbeugt sich alle 10 Sekunden für 3 Sekunden. Erwidern heißt: in dieser Zeit schleichen und ihn ansehen, aus höchstens 28 Blöcken. Dann nickt er und verschwindet. Das zählt im Bestiarium als beobachtet. Seit Welle 5d gibt er dabei die Einladung. Ein nachts eingebrochener Gast geht bei Tagesanbruch. Rüstung 4.
- **Horizontgänger:** Er weicht unter 75 Blöcken zurück, bis zu 0,6 Blöcke je Tick (schneller als ein Sprint). Findet er beim Erscheinen keinen Platz in 70 bis 100 Blöcken (Land, geladen), verschwindet er sofort. Er geht am Ende der Dämmerung. Das Fernrohr zählt ihn einmal je Spieler als Fund. Erforscht werden kann er nicht.
- **Tiefenchor:** Ring mit 4 Blöcken Halbmesser um die Stelle des ersten Sängers, der Ring dreht sich langsam. Sie entfernen sich höchstens 16 Blöcke von der Mitte. Zug zur Mitte: zusammen etwa 0,06 Blöcke alle 5 Ticks, gut zu überwinden. Ein Schlag alle 1,5 Sekunden. Jeder Sänger lässt mit 50 % einen Chorstein fallen. Tiefes Wasser heißt: Tiefsee-Biome.
- **Chance:** Einbruch nur in Ring 4 ab Aufgewühlt: Fahler Gast 0,3 % (nachts), Horizontgänger 0,3 % (Dämmerung), Tiefenchor 0,2 % (Tiefsee).
- **Ruhe für Bauende:** Der Fahle Gast folgt niemandem an einen bewohnten Ort, und der Horizontgänger erscheint dort nicht.
- **Fahler Schleier:** Schutz 1 wie ein Lederhelm, Haltbarkeit wie Leder. Rezept: Gelbes Tuch in Helmform mit Nahtgarn oben in der Mitte.

### 5.4 Umsetzung (Welle 5c, 2026-12-16)

Umgesetzt sind Dunkelgestirn, Traumschläfer und Traumfänger. Beide nehmen das Fürsten-Profil der Welt-Stufen (Schnittstelle `Jenseitiges`, ohne Typ `fuerst`, damit sie nicht als Fremdfürsten erscheinen). Beide zeigen eine Bossleiste, sobald sie kämpfen. **Startwerte** (Bestätigung offen):

- **Dunkelgestirn:** Dunkelheit in 24 Blöcken, auch wenn es ruhig ist. Es zieht bis zu 32 Gegenstände und Pfeile an, 0,15 Blöcke je Tick, und lässt sie in 3 Blöcken Abstand kreisen. Liegende Gegenstände verschwinden dabei nicht. Nach 5 Minuten oder beim Tod fallen sie, und sie liegen danach noch 10 Minuten. Der Leerenpuls kommt nur, solange es ein Ziel hat (20 Sekunden nach dem letzten Treffer): eine Sekunde Warnung, dann 60 % seines Schadens als durchschlagender Schaden in 12 Blöcken und ein Zug zum Gestirn. Es schwebt über seinem Ziel, zieht aber nie von außen an einen bewohnten Ort. Der Aufstieg vom Boden dauert einige Sekunden. Beute (im Konzept offen): 1 bis 3 Enderperlen und mit 50 % ein Echosplitter. Leben 150, Schaden 10, Typ `gross`.
- **Traumschläfer:** Er bewegt sich nie von der Stelle, Rüstung 10. Traumschlag alle 6 Sekunden (eine Sekunde Warnung): 40 % seines Schadens, durchschlagend, in 14 Blöcken, mit starkem Rückstoß. Alle 10 Sekunden eine Folge aus 3 Stampfern: 50 % seines Schadens (Rüstung zählt) in 7 Blöcken, nur für Spieler am Boden. Er holt 9 Ticks vorher sichtbar aus, und der Schaden fällt mit dem Aufschlag zusammen (Startwert). Steht gerade ein Traumschlag an, wartet der Stampfer bis danach. Wach bleibt er, solange ein Spieler in 32 Blöcken ist. Im Traum kommen Aberrationen fünfmal so oft, die Abklingzeit der Region (ein Spieltag) gilt weiter. Er selbst zählt nicht für die Regel „höchstens ein Wesen außerhalb der Stufen in 128 Blöcken“, sonst könnte er keine Aberrationen anlocken. Die Traumruhe nach seinem Tod gilt in 96 Blöcken um die Stelle, an der er starb.
- **Traumfänger:** Rezept Traumkern in der Mitte, 3 Fäden oben und an den Seiten, 2 Federn unten. Wirkt in der Nebenhand oder im Talisman-Slot.

### 5.5 Umsetzung (Welle 5d, 2026-12-16)

Umgesetzt sind das Stück, die Einladung, der König in Gelb mit seinen drei Szenen, die Blasse Maske, das Gelbe Zeichen und Mantelfetzen. **Der Text des Stücks** ist seit 2026-12-17 geschrieben, in gehobener Sprache: Akt 1 mit 59 Seiten, Akt 2 mit 30, beide in einem Buch (Aufbau in [09-chambers-vorlage.md](09-chambers-vorlage.md), Abschnitt 7). Er steht in `mod/src/main/resources/data/fremde/fremde/stueck/koenig_in_gelb.txt` (Format in [FORMATE.md](FORMATE.md), Abschnitt Stück) und lässt sich ohne Code ersetzen. **Startwerte** (Bestätigung offen):

- **Stück:** Ein Buch mit beiden Akten, der zweite folgt direkt auf den ersten (User, 2026-12-18; vorher: schleichend lesen). Aufschlagen heißt den ersten Akt lesen (Entrückung I für eine Minute). Wer bis zur ersten Seite des zweiten Akts weiterblättert, liest den zweiten (Entrückung III für zwei Minuten, einmal je Aufschlagen). Der König kommt nur, wenn alles zutrifft: Welt-Stufe ab Summit (ohne Apotheosis nie), Ring 4, Nacht, freier Himmel, Zivilisation unter 10 %, kein König in 128 Blöcken. Dann 90 Sekunden gelber Dunst (er verfliegt nur, wenn sich der Leser vorher in eine Welt ohne Himmel rettet; nach Hause folgt ihm der König, User, 2026-12-25), danach erscheint er 24 Blöcke entfernt, schräg zur Blickrichtung. Der Dunst übersteht keinen Neustart des Servers. Fundort: je 1 % in den Truhen der blauen Irrlichter in Ring 4 und in Knochenhorten in Ring 4 (Loot-Bedingung `fremde:stueck_moeglich`).
- **Einladung:** Knochenhorte melden sich beim Setzen und Laden und werden gespeichert. Ziel ist der nächste freie Hort in 2000 Blöcken, in Ring 4, mit weniger als 10 % Zivilisation an ihm und 64 Blöcke davon in alle vier Richtungen. Wer schon eingeladen ist, bekommt beim nächsten Gast eine neue Karte zum selben Hort. Die Karte nennt die Himmelsrichtung in acht Stufen (Mitternacht, Morgen, Mittag, Abend und dazwischen) und die Entfernung: „Nah“ unter 160 Blöcken, „Fern“ unter 640, sonst „Sehr weit“. Unter 32 Blöcken schimmert sie. Öffnet der Eingeladene den Hort, liegt das Stück darin, und die Karte zerfällt. Während das Stück ruht, gibt es keine Einladung. Seit 2026-12-23 gilt außerdem: Ist kein Hort bekannt, merkt sich der Gast eine ruhige Landstelle in Ring 4, 250 bis 700 Blöcke entfernt oder gleich hinter der Grenze zu Ring 4. Der Hort entsteht dort, wenn der Eingeladene auf 80 Blöcke herankommt. Auch Gäste aus Spawn-Ei oder Befehl laden ein, und sie verbeugen sich auch vor kreativen Spielern.
- **König:** Haven 600 Leben, 18 Schaden, Rüstung 8, Fürsten-Profil, Bossleiste. Die Szenen wechseln bei zwei und einem Drittel des Lebens und gehen nur vorwärts. Zuschlagen tut er erst ab Szene II.
  - Hof: alle 30 Sekunden eine Welle Fahler Gäste (erst 3, dann 5), höchstens 8 zugleich. Sie greifen an, lassen nichts fallen und vergehen ohne ihn.
  - Gelbes Zeichen: in allen drei Szenen, die Markierung wechselt mit jeder Szene. Der Markierte leuchtet und trägt ein gelbes Zeichen über dem Kopf. Alle 2 Sekunden nimmt er 25 % des Königsschadens, durchschlagend, wenn er Sicht auf den König hat.
  - Zwillingssonnen (Szene II): alle 15 Sekunden eine Ansage, eine Sekunde Warnung an den Rändern, dann wandern zwei Streifen in 3 Sekunden gegeneinander über 32 Blöcke. Wer getroffen wird, nimmt 50 %, durchschlagend, einmal je Durchgang.
  - Maskenspiel (Szene II): alle 20 Sekunden für 10 Sekunden, wenn mindestens 2 Gäste da sind. Er ist dann unsichtbar und nicht zu treffen, der Träger ist an gelbem Dunst und Rauch am Fuß zu erkennen. Ein Treffer auf den Träger gilt dem König und enthüllt ihn.
  - Karkosa (Szene III): alle 5 Sekunden Entrückung III für alle in 48 Blöcken. Alle 2 Sekunden wirft jeder Spieler einen Schatten. Er wächst in etwa 7 Sekunden auf 3 Blöcke und bleibt 15 Sekunden. Wer darin steht, nimmt jede Sekunde 20 %, durchschlagend. Die Maske fällt.
  - Ruhe: Ist 5 Sekunden lang niemand in 64 Blöcken, klappt er das Buch zu. Sein Leben bleibt gespeichert, beim nächsten Auftritt kommt er damit wieder, auch in der passenden Szene.
  - Sieg: Blasse Maske, Gelbes Zeichen, 2 bis 4 Mantelfetzen. Das Stück zerfällt bei allen in 64 Blöcken und beim Leser. 30 Spieltage lang finden **die Sieger** (alle auf der Bühne und der Leser) kein Stück und bekommen keine Einladung. Andere Spieler finden es weiter (User, 2026-12-17).
- **Blasse Maske:** Talisman (Nebenhand oder Curios). Entrückung bleibt bei 0, eine bestehende fällt sofort ab.
- **Gelbes Zeichen:** Talisman. Aberrationen und Jenseitige (außer dem König und seinem Hof) wählen den Träger nicht als Ziel, bis er sie angreift. Danach gilt das etwa 5 Sekunden lang nicht. Auch Fähigkeiten mit Fläche verschonen ihn, solange er das Wesen nicht angegriffen hat: Leerenpuls, Lied des Tiefenchors (Entrückung und Sog), Traumschlag und Stampfer (User, 2026-12-17). Preis: Solange er es trägt, hat er Entrückung I.
- **Mantelfetzen:** Besatz in Ocker am Schmiedetisch. Das Gelbe Gewand gibt es noch nicht.

### 5.6 Der König nach dem ersten Spieltest (0.1.2, 2026-12-23)

Der User hat gemeldet: Der zweite Akt ist zu gut lesbar, der König erscheint nicht, er soll das mächtigste Wesen des Mods sein, nach dem Sieg gehen statt sterben, und sein Kampf soll fremdartig wirken. Alle Zahlen sind **Startwerte**.

**Der zweite Akt** ist nahezu unleserlich. Auf der ersten Seite sind 97 % der Wörter verschleiert, ab der vierten alle. Lesbar bleiben nur die Überschrift, „Gelb“, „Karkosa“ und ein Satz am Ende: „Nur einer liest noch.“ Zusammen sind das unter 3 % der Zeichen.

**Warum er nicht kam.** Fehlte eine Bedingung, schwieg das Buch. Der Leser wusste also nicht, ob die Welt-Stufe, der Ring, die Nacht, der freie Himmel oder die Ruhe fehlt. Dazu verschwand der König nach 5 Sekunden wieder, wenn nur kreative Spieler da waren, und an Klippen konnte er außer Sicht erscheinen. Jetzt gilt:

- Fehlt etwas, sagt der Chat, was es ist. Der Leser schlägt das Buch dann einfach neu auf.
- Gelingt es, steigt sichtbar Dunst auf. Er dauert 45 statt 90 Sekunden, nach 30 Sekunden kommt eine zweite Zeile.
- Der König bleibt, solange jemand zusieht, auch im Kreativmodus. Kreativen schadet er nicht.
- Er erscheint höchstens 6 Blöcke höher oder tiefer als der Leser. Gibt es dort keinen Boden, schwebt er 8 Blöcke entfernt.
- Laub über dem Leser stört nicht mehr.
- `/fremde koenig` zeigt, was fehlt. `/fremde koenig ruf` holt ihn sofort.

**Werte.** Haven 2400 Leben, 36 Schaden, Rüstung 14, Härte 8, also mehr als jeder Erstgeborene (1800 und 32). Ein Treffer nimmt höchstens 1,5 % seines Lebens, er braucht also mindestens 67 Treffer. Erfahrung 6000. Der Hof kommt mit 4, dann 6 Gästen, höchstens 10 zugleich. Zeichen 18 %, Schatten 15 % seines Schadens, Sonnen unverändert 50 %.

**Was ihn fremd macht**

| Was | Wie |
|---|---|
| **Er geht nicht** | Ab Szene II steht er plötzlich hinter jemandem, der ihn nicht ansieht. Nur dieser Spieler hört es. Nach 0,8 Sekunden schlägt er zu, außer man dreht sich um und sieht ihn an |
| **Er sieht zurück** | Angesehen steht er völlig still. Nach 4 Sekunden springt der Blick des Betrachters herum, und der König steht wieder hinter ihm |
| **Regieanweisungen** | In allen Szenen, alle 13 bis 21 Sekunden. Groß im Bild steht, was geschehen muss: alle knien (schleichen), niemand rührt sich, alle wenden sich vom König ab, keiner erhebt die Hand. Nach 2,5 Sekunden gilt es für 2 Sekunden. Wer es bricht, nimmt 60 % seines Schadens, durchschlagend. Halten sich alle daran, **verliert er die Zeile**: 6 Sekunden lang steht er da, Treffer zählen das Anderthalbfache, und ein Treffer darf 3 % nehmen |
| **Platztausch** | In Karkosa alle 15 Sekunden: Ein Spieler steht, wo der König stand, und umgekehrt. Nur wenn er dort sicher steht |
| **Abbilder** | In Karkosa sieht jeder Spieler fünf blasse Könige, jeder andere und an anderen Stellen. Sie sind nur Bild. Treffen kann man nur den einen, der nicht blass ist |
| **Der falsche Vorhang** | Bei einem Sechstel seines Lebens fällt der Vorhang. Er ist fort, die Leiste auch, 6,5 Sekunden geschieht nichts. Dann steht er hinter dem Leser: „Nur einer liest noch.“ |
| **Die Leiste** | Sie zeigt nicht sein Leben, sondern wie weit das Stück ist. Sie füllt sich, darüber steht die Szene. Nach dem falschen Vorhang steht dort der Name des Lesers |
| **Bild und Ton** | Er bewegt sich ruckweise, 5 Bilder je Sekunde. Nebel schließt sich, erst gelb, in Karkosa schwarz. Der Blick neigt sich langsam (folgt der Einstellung „Verzerrungseffekte“). Musik und Wetter verstummen, in Karkosa auch alle Schritte |

**Das Ende.** Er stirbt nicht. Ist sein Leben verbraucht, hält alles inne. Der Hof verneigt sich und geht, der König verneigt sich, klappt das Buch zu, lässt Blasse Maske, Gelbes Zeichen, Mantelfetzen und Erfahrung da, dreht sich um und geht, ohne sich umzusehen. Nach knapp 10 Sekunden ist er fort. Der Eintrag im Bestiarium und die Ruhe des Stücks gelten wie bisher nach einem Sieg. `/kill` nimmt ihn ohne Auftritt und ohne Beute von der Bühne.

**Nach dem Spielen zu entscheiden**

1. Ist der Kampf auf Pinnacle zu lang? Leben, Trefferdeckel und die Zeit ohne Zeile lassen sich einzeln ändern.
2. Reichen 2,5 Sekunden, um eine Regieanweisung zu lesen und zu befolgen?
3. Ist die Neigung des Blicks angenehm oder stört sie?

## 6. Werte je Welt-Stufe und Materialien

### 6.1 Wesen mit Fürsten-Profil (Faktoren aus [02-wesen.md](02-wesen.md), Pinnacle-Profil)

Leben-Faktor Haven bis Pinnacle: 1 / 3 / 8 / 20 / 45, Schaden-Faktor 1 / 1,5 / 2,5 / 4 / 7.

| Wesen | Leben Summit | Leben Pinnacle | Schaden Summit | Schaden Pinnacle |
|---|---|---|---|---|
| König in Gelb | 48 000 | 108 000 | 144 | 252 |
| Traumschläfer | 10 000 | 22 500 | 120 | 210 |
| Dunkelgestirn | 3 000 | 6 750 | 40 | 70 |

Die Jenseitigen mit Kämpfer-Profil (Fahler Gast, Tiefenchor) und alle Aberrationen nehmen den Zuschlag aus [01-grundlagen.md](01-grundlagen.md): auf Pinnacle +250 % Leben und +120 % Schaden. Ein Stückwerk hat dort 60 × 3,5 = 210 Leben und 9 × 2,2 = rund 20 Schaden.

### 6.2 Verwendung der Materialien (Vorschlag)

Rezepte und Werte kämen nach [07-ausruestung.md](07-ausruestung.md). Alles Startwerte.

| Material | Von | Verwendung |
|---|---|---|
| Nahtgarn | Stückwerk | Reparaturmaterial und Besatz für Rüstungen der Fremde. Zutat für den Fahlen Schleier. |
| Gliederknochen | Gliederwurm | **Gliederkette** (Waffe, Reichweite +1, mittlerer Schaden, trifft auch den zweiten Gegner in der Linie). |
| Tauschhaut | Tauschling | **Tauschband** (Talisman): Schleichen und Rechtsklick auf ein eigenes zahmes Tier tauscht den Platz. Hilft, Reittiere und Haustiere aus Gefahr zu holen. |
| Brutdrüse | Brutsack | **Trank der Fülle** (Absorption II, 3 Minuten). |
| Schwerekern | Lotverderber | **Lotstiefel**: kein Fallschaden bis 10 Blöcke, Sprung leicht erhöht. |
| Zehrfaser | Zehrling | **Trank der Genügsamkeit**: 10 Minuten langsamerer Hunger. |
| Gelbes Tuch | Fahler Gast | Besatz, **Fahler Schleier** (Helm, Entrückung höchstens Stufe II). |
| Chorstein | Tiefenchor | **Chorstein** (Verbrauch): Rechtsklick nimmt eine Stufe Entrückung. |
| Traumkern | Traumschläfer | **Traumfänger** (Talisman): Entrückung dauert halb so lange. |
| Blasse Maske | König in Gelb | Talisman: immun gegen Entrückung. Sie ist das Fürsten-Item der Jenseitigen. |
| Gelbes Zeichen | König in Gelb | Talisman: Aberrationen und Jenseitige greifen den Träger nicht an, bis er sie angreift. Preis: dauerhaft Entrückung I. |
| Mantelfetzen | König in Gelb | Besatz für Gelbes Gewand (kosmetisch). |
| Einladung | Fahler Gast | Karte mit Richtung und grober Entfernung zu einem Knochensammler-Hort, in dem das Stück garantiert liegt (siehe 5.2). Verfällt nach dem Fund. |

## 7. Wechselwirkungen mit den Systemen

- **Unruhe:** Aberrationen und Jenseitige erhöhen die Unruhe nicht und senken sie nicht. Nur der Traumschläfer wirkt auf die Aberrationen seiner Umgebung (Abschnitt 5.2). Der Einbruch braucht „Unruhig“ (Aberrationen) bzw. „Aufgewühlt“ (Jenseitige).
- **Zurückdrängen, Front, Wanderung:** Entfallen (`ausserhalb`).
- **Flugbann:** Der Lotverderber hebt Spieler an. Das zählt nicht als Fliegen, Himmelsjäger beachten es nicht. Das Dunkelgestirn bannt nicht.
- **Kolonien und Bauende:** Nie im Umkreis von 64 Blöcken um bewohnte Orte, und das Stück lässt sich dort nicht beginnen (Akt 2 bringt dann nur Entrückung III). Wer es draußen begonnen hat, dem folgt der König nach Hause. Dort gehören nur der Leser und jeder, der mitkämpft, zum Stück. Kolonisten sind nie betroffen.
- **Irrlichter:** Rote Irrlichter führen nie zu Aberrationen oder Jenseitigen. Das Stück liegt nur in der Beute.
- **Wolken:** Das Dunkelgestirn bleibt unter der Wolkendecke (höchstens Höhe 180). Die Wesen über den Wolken sind nicht betroffen.
- **Apotheosis:** Keine Eliten. Beute läuft über eigene Loot-Tabellen, dazu die üblichen Apotheosis-Belohnungen bei Fürsten-Profil.
- **Kataklysmen:** Aberrationen und Jenseitige stoßen im Kataklysmus nicht vor. Ob Kataklysmen sie wecken sollen, ist offen ([04-kataklysmen.md](04-kataklysmen.md), Abschnitt 7).
- **Bestiarium:** Zeichnungen und Lore-Texte je Art. Die Horizontgänger-Seite wird nur mit dem Fernrohr freigeschaltet (Abschnitt 5.2).

## 8. Technik (Entwurf)

- **Datapack:** Feld `einbruch` mit Chance je Ring und Stufe (umgesetzt). Ist es gesetzt, steht das Wesen außerhalb der Stufen, ein eigenes Feld `ausserhalb` braucht es nicht. Neue Klassen und Familien in `data/fremde/fremde/familien`. Der Mod prüft beim Laden wie bisher auf Lücken.
- **Basisklassen:** Aberrationen nutzen die vorhandenen (`NeutralesWesen`, `SchwebeWesen`). Für die Jenseitigen kommt eine Schnittstelle `Jenseitiges` dazu, die die Entrückung auf Spieler in Reichweite aufbaut (ein gemeinsamer Takt, nicht je Wesen).
- **Welt-Stufen:** Das Kämpfer-Profil gilt automatisch (`Staerke.onJoin`). Für die Fürsten-Profile der Jenseitigen gilt `Staerke.fuerstProfil`, die Grundwerte stehen in der Klasse (wie bei den vier Fremdfürsten).
- **Durchschlagend:** Mit `Fremdfuerst.durchschlag` (Schaden wie Magie, Rüstung zählt nicht). Die Jenseitigen mit Fürsten-Profil erben davon.
- **Zurückdrängen, Ringbonus:** Entfallen (`ausserhalb`).

## 9. Umsetzungsreihenfolge und offene Fragen

**Reihenfolge (Vorschlag):** jeweils mit Modell, Textur, Animation, Sounds, Bestiarium, Tests und Testplan wie bei den bisherigen Wellen.
1. **5a Grundlagen und Aberrationen:** Einbruch, Klassen und Familien, die sechs Aberrationen. **Umgesetzt 2026-12-16**, Testplan `testplans/fremde-welle5a.md`.
2. **5b Entrückung, Fahler Gast, Horizontgänger, Tiefenchor:** Effekt Entrückung, Schutzgegenstände. **Umgesetzt 2026-12-16**, Testplan `testplans/fremde-welle5b.md`. Die Einladung des Gastes folgt mit 5d.
3. **5c Traumschläfer und Dunkelgestirn:** die beiden großen Einzelgegner mit Fürsten-Profil. **Umgesetzt 2026-12-16**, Testplan `testplans/fremde-welle5c.md`.
4. **5d König in Gelb:** das Stück, der Kampf in drei Szenen, Blasse Maske und Gelbes Zeichen. **Umgesetzt 2026-12-16**, Testplan `testplans/fremde-welle5d.md`. Der Text des Stücks ist seit 2026-12-17 geschrieben.

**Entschieden (User, 2026-12-19), alles bleibt wie umgesetzt:**
1. Die Verwendungen aus Abschnitt 6.2, auch das Gelbe Zeichen mit dem Preis Entrückung I.
2. Chorstein, Fahler Schleier und Traumfänger in dieser Form.
3. Der König zeigt auch auf Summit alle drei Szenen, nur die Werte unterscheiden sich.
4. Die Seltenheit der Jenseitigen.

Kampfwerte werden nach dem Spielen abgestimmt.

**Offen aus Welle 5a** (Startwerte, Abschnitt 4.1):
1. ~~Gliederwurm: Reicht „Untergrund und Wüste/Tafelland in Ring 3 und 4“, oder soll die Trennung nach Ring (Ring 3 Untergrund, Ring 4 Sand und Terrakotta) genau so kommen?~~ Bestätigt (User, 2026-12-17): bleibt wie umgesetzt.
2. ~~Sollen Lotverderber und Zehrling auch selbst zuschlagen (Schaden 6 und 5 aus der Tabelle), oder bleibt es bei Falte und Zehren?~~ Bestätigt (User, 2026-12-17): bleibt wie umgesetzt.
3. ~~Sollen die Aberrationen auch bei Tag einbrechen (jetzt: ja, außer Zehrling)?~~ Bestätigt (User, 2026-12-17): bleibt wie umgesetzt.
4. ~~Tauschband: in der Hand oder als Talisman (jetzt: beides)? Die Frage aus Punkt 1 oben gilt weiter.~~ Bestätigt (User, 2026-12-17): bleibt wie umgesetzt.

**Offen aus Welle 5b** (Startwerte, Abschnitt 5.3):
1. ~~Reicht es, dass der Fahle Gast nach der erwiderten Verbeugung bis 5d nur verschwindet (ohne Einladung)?~~ Erledigt mit 5d: Der Gast lässt jetzt eine Einladung da.
2. ~~Ist die Entrückung so richtig stark: Stufe II mit Übelkeit alle 30 Sekunden und Nebel, Stufe III mit Schwäche und Dunkelheit jede Minute?~~ Bestätigt (User, 2026-12-17): bleibt wie umgesetzt.
3. ~~Sollen die falschen Geräusche der Stufe I weitere Klänge bekommen, etwa Kisten, Schritte im Kies oder Wasser?~~ Umgesetzt (User, 2026-12-17): 13 weitere Klänge (Kisten, Fässer, Falltür, Schritte auf Gras, Holz und Sand, Wasser, Eimer, Abbauen, Aufheben, Ofen, Glocke).
4. ~~Soll der Tiefenchor auch in normalen Meeren vorkommen (jetzt: nur Tiefsee)?~~ Bestätigt (User, 2026-12-17): bleibt wie umgesetzt.

**Offen aus Welle 5c** (Startwerte, Abschnitt 5.4):
1. ~~Was lässt das Dunkelgestirn fallen? Das Konzept nennt nichts. Jetzt: Enderperlen und manchmal ein Echosplitter. Ein eigenes Material bräuchte eine Verwendung.~~ Bestätigt (User, 2026-12-17): bleibt wie umgesetzt.
2. ~~Soll der Traumschläfer auch Spieler weiter weg erreichen? Jetzt trifft er nur in 14 Blöcken. Wer weiter weg mit dem Bogen schießt, ist sicher.~~ Bestätigt (User, 2026-12-17): bleibt wie umgesetzt.
3. ~~Sollen im Traum mehr Aberrationen kommen, als die Abklingzeit der Region (ein Spieltag) zulässt?~~ Umgesetzt (User, 2026-12-17): Im Traum gilt die Abklingzeit der Region nicht, der Umkreis (ein Einbruch zur Zeit) und die Ruhe für Bauende gelten weiter.

**Offen aus Welle 5d** (Startwerte, Abschnitt 5.5):
1. ~~Der Text des Stücks fehlt noch.~~ Geschrieben 2026-12-17, offene Fragen dazu in [09-chambers-vorlage.md](09-chambers-vorlage.md), Abschnitt 7.
2. ~~Passt die Bedienung: Rechtsklick liest den ersten Akt, Schleichen und Rechtsklick den zweiten?~~ Erledigt (User, 2026-12-18): ein durchgehendes Buch.
3. ~~Soll das Gelbe Zeichen in allen drei Szenen treffen (jetzt: ja, neue Markierung je Szene) oder nur im Hof?~~ Bestätigt (User, 2026-12-17): bleibt wie umgesetzt.
4. ~~Ruht das Stück nach einem Sieg für die ganze Welt (jetzt) oder nur für die Sieger?~~ Umgesetzt (User, 2026-12-17): nur für die Sieger.
5. ~~Soll das Gelbe Zeichen auch vor Fähigkeiten mit Fläche schützen, etwa vor dem Leerenpuls?~~ Umgesetzt (User, 2026-12-17): ja, siehe Gelbes Zeichen in Abschnitt 5.5.
6. ~~Kommt das Gelbe Gewand als eigener Satz, oder bleiben die Mantelfetzen ein Besatz?~~ Bestätigt (User, 2026-12-17): bleibt wie umgesetzt.
