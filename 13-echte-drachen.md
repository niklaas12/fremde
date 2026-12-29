# Echte Drachen und Drachenverwandte

Stand 2026-12-23. **Alle Wellen, 8a bis 8g, sind gebaut** (Abschnitte 12 bis 19), im Spiel aber noch nicht geprüft. Die Abschnitte 1 bis 11 sind das Konzept, Abweichungen stehen bei der jeweiligen Welle. Grundlage ist der Wunsch des Users: zähmbare und reitbare Drachen, sehr starke echte Drachen in sechs Elementen, sechs Stufen von „Jung“ bis zum absoluten Endgegner. Alle Zahlen sind **Vorschläge**. Was zu entscheiden ist, steht in Abschnitt 11. Was es schon gibt, steht in [12-drachen.md](12-drachen.md).

## 1. Kurzfassung

- **Zwei Gruppen:** Echte Drachen sind Bosse mit Element und Stufe. Drachenverwandte (Lindwurm, Schwingdrache und andere) sind starke, aber gewöhnliche Wesen.
- **Sechs Elemente:** Feuer, Wasser, Erde, Luft, Licht, Dunkelheit. Jedes hat eigenen Odem, eigene Kampfregel, eigene Heimat und eigene Gabe für den Reiter.
- **Sechs Stufen:** Jung, Erwachsen, Alt, Uralt, Heilig, **Erstgeboren** (für „Primordial“). Erwachsen entspricht einem Fremdfürsten.
- **Zähmen und Reiten:** Man zieht einen echten Drachen aus dem Ei auf oder bezwingt einen jungen in der Wildnis. Das Ei ist schwerer zu bekommen, dafür wird dieser Drache bis zu **Heilig**. Ein bezwungener wird höchstens **Alt**. Ab „Erwachsen“ trägt er seinen Reiter, auch in der Luft.

## 2. Die Begriffe

Das gesuchte Wort hängt davon ab, welche Wesen gemeint sind:

| Begriff | Bedeutung hier | Wer dazugehört |
|---|---|---|
| **Echte Drachen** | vier Beine, je nach Element keine, zwei oder vier Flügel, ein Element, werden immer älter und stärker | die sechs Elementdrachen, darunter der frühere Hortdrache |
| **Drachenverwandte** | drachenartige Tiere ohne Element und ohne Stufen | Lindwurm, Schwingdrache (deutsch für Wyvern), Flugdrache, Glutsalamander, später der Wyrm |
| **Drakonoide** | aufrecht gehende, denkende Echsenwesen | Schuppling, Schuppenältester, Hortwächter |

„Drakoniden“ heißen in vielen Spielen die menschenähnlichen Drachenwesen, nicht Wyvern und Wyrm. Da es die Familie **Drakonoide** im Mod schon gibt, wäre dasselbe Wort für Wyvern verwirrend. Deshalb der Vorschlag **Drachenverwandte**.

## 3. Die sechs Stufen

Der Maßstab ist der Durchschnitt der vier Fremdfürsten: 290 Leben, 11,5 Schaden auf Haven. Echte Drachen nutzen dasselbe Fürstenprofil der Welt-Stufen (auf Pinnacle Leben × 45, Schaden × 7).

| Stufe | Gegen einen Fürsten | Leben Haven | Leben Pinnacle | Biss Haven | Biss Pinnacle | Größe |
|---|---|---|---|---|---|---|
| **Jung** | etwas schwächer | 220 | 9.900 | 9 | 63 | 0,7 |
| **Erwachsen** | gleich stark | 300 | 13.500 | 12 | 84 | 1,2 |
| **Alt** | × 1,5 | 450 | 20.250 | 15 | 105 | 1,5 |
| **Uralt** | × 2,3 | 675 | 30.375 | 19 | 133 | 1,85 |
| **Heilig** | × 3,3 | 975 | 43.875 | 24 | 168 | 2,2 |
| **Erstgeboren** | × 6 | 1.800 | 81.000 | 32 | 224 | 3,0 |

Zum Vergleich: Der König in Gelb hat 600 Leben und 18 Schaden, er läge zwischen Alt und Uralt.

Eine höhere Stufe bringt nicht nur Zahlen, sondern jedes Mal eine neue Fähigkeit:

| Stufe | Neu im Kampf | Wo man ihn trifft |
|---|---|---|
| **Jung** | Biss, Schwanzhieb, kurzer Odem, Flug (seit 0.6.0). Flieht unter einem Viertel Leben | Ring 3 und 4, streift umher, kein Hort |
| **Erwachsen** | voller Odem, drei Phasen | Ring 4, eigener Hort mit Wächtern |
| **Alt** | Elementarfeld: prägt den Kampfplatz (Abschnitt 4) | Ring 4, reicherer Hort |
| **Uralt** | Drachenruf: eine Schockwelle, vor der man in Deckung muss. Ruft einen jungen Drachen | Ring 4, höchstens einer je 1.024 Blöcke |
| **Heilig** | Schuppen heilen, solange sein Siegel nicht gebrochen ist | an einem **Drachenheiligtum**, greift nicht von selbst an |
| **Erstgeboren** | eigener Kampf mit fünf Phasen (Abschnitt 7) | nur durch ein Ritual, je Element höchstens einer zugleich |

**Name für „Primordial“.** Empfehlung: **Erstgeboren**. Es klingt nach Sage, ist kein Fachwort und passt vor jeden Namen: „Erstgeborener Feuerdrache“.

| Vorschlag | Dafür | Dagegen |
|---|---|---|
| **Erstgeboren** | eindeutig stärker als „Uralt“, erzählt eine Geschichte: der erste seines Elements | – |
| Urzeitlich | nächste Übersetzung | klingt fast wie „Uralt“ und nach Dinosaurier |
| Urgewaltig | klingt mächtig | sagt nichts über das Alter |
| Urdrache | kurz | kein Beiwort, passt nicht zu den anderen Stufen |

**„Heilig“ bei der Dunkelheit** heißt „von den Drakonoiden verehrt“, nicht „gut“. So passt die Stufe zu allen sechs Elementen.

## 4. Die sechs Elemente

| Element | Heimat | Odem | Elementarfeld (ab Alt) | Schwäche |
|---|---|---|---|---|
| **Feuer** | Berge, Badlands, Lavahöhlen | Flammenkegel, zündet Wesen an | Glutboden: Stehenbleiben verbrennt | Wasser: nass speit er 5 Sekunden nicht |
| **Wasser** | große Seen, Küste, Ozean | Druckstrahl, stößt weit zurück, löscht Effekte | steigender Nebel, darin ist er schneller | Erde: außerhalb des Wassers langsam und ohne Nebel |
| **Erde** | tiefe Höhlen, Steinwüste | Steinsplitter, senkt die Rüstung für 5 Sekunden | Beben: wer am Boden steht, stolpert | Luft: Treffer von oben gehen durch den Panzer |
| **Luft** | Gipfel, über den Wolken | Sturmstoß, wirft in die Höhe | Fallwinde drücken Fliegende zu Boden | Feuer: mit brennenden Schwingen fliegt er 10 Sekunden nicht |
| **Licht** | Blütenhaine, helle Hochebenen | Strahl, blendet kurz | Lichtinseln heilen ihn, bis man sie verdeckt | Dunkelheit: nachts schwächer |
| **Dunkelheit** | Dunkelwald, tiefste Höhlen | Schattenwolke, nimmt die Sicht und zehrt Leben | Lichtquellen verblassen, er springt von Schatten zu Schatten | Licht: in hellem Licht nimmt er mehr Schaden |

- **Kreis der Elemente:** Wasser schlägt Feuer, Feuer schlägt Luft, Luft schlägt Erde, Erde schlägt Wasser. Licht und Dunkelheit schlagen einander. Wer mit dem richtigen Element angreift (Waffe, eigener Drache, später Zauber aus Iron's Spellbooks), macht 25 % mehr Schaden. Mehr nicht, damit niemand ein bestimmtes Element braucht.
- **Aussehen:** Jedes Element hat eine eigene Grundform, damit man sie von Weitem unterscheidet (Abschnitt 16).
- **Regeln des Mods gelten weiter:** Kein Drache zerstört Blöcke, ändert Wetter oder Weltzeit oder greift an bewohnten Orten Unbeteiligte an. Felder und Beben wirken nur auf Wesen und verschwinden nach dem Kampf.

## 5. Zähmen

**Echte Drachen**

1. **Aus dem Ei:** Jeder Hort kann ein Ei seines Elements enthalten. Es schlüpft nur an einem passenden Ort: Feuer an Lava, Wasser unter Wasser, Erde tief unter der Erde, Luft hoch oben, Licht unter freiem Himmel am Tag, Dunkelheit in völliger Finsternis.
2. **Bezwingen:** Ein wilder Drache der Stufe Jung flieht unter einem Viertel Leben, statt zu sterben. Wer ihn dann nicht tötet, sondern ein **Drachenzaumzeug** anlegt und sich einige Sekunden im Sattel hält, gewinnt ihn. Eine Gruppe kann helfen, der Sattel gehört einem.
3. Ab der Stufe Erwachsen lässt sich ein wilder Drache nicht mehr zähmen.

**Ei oder bezwungener Jungdrache** (Entscheidung des Users, 2026-12-23)

| | Aus dem Ei | Bezwungener Jungdrache |
|---|---|---|
| Zu bekommen | schwer | leichter |
| Beginnt als | Schlüpfling | Jung |
| Höchste Stufe | **Heilig** | **Alt** |

Der User nannte für den bezwungenen „maximal erwachsen oder alt“. Geplant ist **Alt** als Startwert, in der Config auf Erwachsen änderbar. Der Drache merkt sich seine Herkunft, sie steht in seiner Anzeige.

**Das Ei muss wirklich schwer zu bekommen sein.** Bis 8a tauschte der Schuppenälteste ein Drachenei gegen jedes Drachenherz, ein einziger Sieg brachte also sicher ein Ei. Seit 8b verlangt er das Herz eines **Alten**.

**Wachsen**

| Stufe des eigenen Drachen | Voraussetzung |
|---|---|
| Schlüpfling → Jung (nur aus dem Ei) | 5 Spieltage, regelmäßig gefüttert |
| Jung → Erwachsen | 15 weitere Spieltage |
| Erwachsen → Alt | das **Drachenherz** eines Alten desselben Elements |
| Alt → Uralt (nur aus dem Ei) | das Drachenherz eines Uralten desselben Elements und 30 Spieltage |
| Uralt → Heilig (nur aus dem Ei) | das Drachenherz eines Heiligen desselben Elements und 30 Spieltage |
| Erstgeboren | nicht erreichbar |

- **Stärke des eigenen Drachen:** Er erreicht ein Drittel des Lebens und die Hälfte des Schadens eines wilden Drachen seiner Stufe. Auf Pinnacle hätte ein eigener Uralter damit rund 10.000 Leben, ein eigener Heiliger rund 14.600. Er ist ein sehr starker Gefährte, besiegt aber keinen gleich alten Drachen allein.
- **Tod:** Er stirbt nicht endgültig. Er zieht sich zurück und kehrt nach 5 Spieltagen zu seinem Besitzer zurück, seine Stufe bleibt.
- **Grenze:** ein echter Drache je Spieler (Config). Das schont den Server.

**Drachenverwandte** werden leichter zahm, können dafür nur eine Sache gut:

| Art | Zähmen | Als Reittier |
|---|---|---|
| **Schwingdrache** (Wyvern) | Jungtier aus dem Nest | schnell in der Luft, wenig Leben, ein Reiter |
| **Lindwurm** | satt gefüttert am Köder | schnelles Wassertier, zieht Boote |
| **Wyrm** (neu) | Ei aus Wüstenruinen | gräbt sich mit dem Reiter kurze Strecken durch Sand und Erde, ohne Blöcke zu ändern |

## 6. Reiten und Fliegen

Bisher galt: kein Flugreittier, weil es den Flugbann aushebelt (12, Abschnitt 8, Punkt 2). Der neue Wunsch braucht eine neue Regel.

**Vorschlag: Drachen fliegen wirklich, aber der Himmel bleibt gefährlich.**

- **Ausdauer:** 60 Sekunden kräftiger Flug bei Erwachsen, 90 bei Alt, 120 bei Uralt, 150 bei Heilig. Gleiten kostet nichts, am Boden erholt er sich.
- **Himmelsjäger jagen auch Drachenreiter.** Sie meiden jedoch Drachen ab der Stufe Alt. Wer weiterkommt, verdient sich den Himmel also.
- **Flugbann trifft den Drachen:** Er stürzt nicht, sondern gleitet zu Boden und kann in dieser Zeit nicht aufsteigen.
- **Ring 0 und bewohnte Orte** bleiben frei, wie bisher.

**Steuerung:** Blickrichtung lenkt, Springen steigt, eine Taste löst den Odem aus, eine zweite den Sturzangriff. Der Odem des eigenen Drachen verletzt weder Spieler noch zahme Tiere und entzündet nichts.

**Gabe des Reiters**, nur im Sattel:

| Element | Gabe |
|---|---|
| Feuer | kein Schaden durch Feuer und Lava |
| Wasser | Atmen und klare Sicht unter Wasser, der Drache schwimmt so schnell, wie er fliegt |
| Erde | Rückstoß wirkt nicht, der Drache trägt eine Truhe |
| Luft | doppelte Ausdauer |
| Licht | Nachtsicht, negative Effekte enden doppelt so schnell |
| Dunkelheit | Monster bemerken einen erst auf halbe Entfernung |

## 7. Die Erstgeborenen

Der absolute Endgegner des Mods, gedacht für eine ganze Gruppe auf Pinnacle.

- **Rufen:** Am **Drachenaltar** in Ring 4. Nötig sind die Herzen eines Alten, eines Uralten und eines Heiligen desselben Elements, dazu Drachenblut. Er kommt nie von selbst.
- **Kampf in fünf Phasen:** (1) Boden, (2) Luft, (3) sein Element beherrscht den Platz, (4) zwei weitere Elemente greifen ein, (5) der letzte Atem mit einem Angriff, der ohne Deckung tötet und sich 6 Sekunden vorher ankündigt.
- **Keine Abkürzung:** Ein einzelner Treffer nimmt höchstens 2 % seines Lebens, damit übermäßig starke Waffen den Kampf nicht beenden. Eigene Drachen dürfen kämpfen.
- **Scheitern:** Stirbt die Gruppe oder flieht sie, verschwindet er. Ein Drittel der Zutaten bleibt am Altar.
- **Beute:** **Urschuppe** für die beste Ausrüstung des Mods, eine Trophäe, ein Titel im Bestiarium. Der eigene Drache desselben Elements bekommt ein anderes Aussehen, aber keine höheren Werte.
- **Alle sechs besiegt:** nur Komfort und Ruhm, kein weiterer Kampfbonus (Grundsatz des Bestiariums).

## 8. Beute und Ausrüstung

- **Elementschuppen:** Jedes Element hat eigene Schuppen. Die heutige Drachenrüstung wird zur Feuerrüstung, die fünf anderen folgen derselben Bauart mit anderem Schutz.
- **Drachenherz:** trägt künftig Element und Stufe. Es dient dem Wachsen des eigenen Drachen, dem Ritual oder wie bisher als Talisman.
- Als Talisman rettet es seit 2026-12-23 nur noch alle 5 Spieltage, mit 2 Herzen und kurzer Schwäche ([12-drachen.md](12-drachen.md), Abschnitt 10).
- **Stufe bestimmt Menge und Qualität:** Jung gibt wenige Schuppen, aber nie ein Herz. Ab Erwachsen fällt immer ein Herz.
- **Hort:** Inhalt wächst mit der Stufe, die Eichance ebenso (Erwachsen 15 %, Alt 25 %, Uralt 40 %).

## 9. Was mit Vorhandenem geschieht

| Heute | Künftig |
|---|---|
| **Hortdrache** (320 Leben, 13 Schaden) | wird der **Erwachsene Feuerdrache**, fast ohne Änderung der Werte |
| **Jungdrache** (zahm, 70 Leben) | wird der eigene Feuerdrache und bekommt die neuen Stufen, größere Werte und den Flug |
| **Drachenhort, Hortfrevel, Hortwächter, Karte** | bleiben und gelten für alle sechs Elemente |
| **Drachenei, Drachenherz, Drachenschuppe** | gelten als Feuer, die anderen Elemente kommen dazu |
| **Lindwurm, Schwingdrache** | bleiben wie sie sind und werden zusätzlich zähmbar |

Der Mod lief noch auf keinem Server. Sobald er dort läuft, dürfen Namen (IDs) und gespeicherte Daten nicht mehr wegfallen. `AlteWeltenTests` prüft das.

**Technik in Kürze:** eine gemeinsame Klasse für alle echten Drachen, Element und Stufe als Eigenschaft statt 36 einzelner Wesen. Sechs Modelle auf einem Skelett, Bewegungen gemeinsam. Im Bestiarium zählen sechs Arten, die Stufen stehen auf derselben Seite.

## 10. Umsetzung in Wellen

| Welle | Inhalt | Danach spielbar |
|---|---|---|
| **8a** (gebaut 2026-12-23) | Grundgerüst für Element und Stufe, Feuer und Erde, Stufen Jung bis Uralt | zwei Elemente als Gegner |
| **8b** (gebaut 2026-12-23) | Zähmen (Ei oder Bezwingen, mit eigener Obergrenze), Wachsen, Reiten, Fliegen, neue Flugbannregel | der eigene Drache |
| **8c** (gebaut 2026-12-23) | Wasser und Luft, Horte am Ufer und auf Gipfeln | vier Elemente |
| **8d** (gebaut 2026-12-23) | Licht und Dunkelheit, Kreis der Elemente | alle sechs Elemente |
| **8e** (gebaut 2026-12-23) | Schwingdrache, Lindwurm und Wyrm zum Reiten, Elementrüstungen | Drachenverwandte als Reittiere |
| **8f** (gebaut 2026-12-23) | Heilige Drachen mit Heiligtum | fünfte Stufe, auch für den eigenen Drachen aus dem Ei |
| **8g** (gebaut 2026-12-23) | Erstgeborene mit Altar und Ritual | Endgegner |

Als Nächstes steht der Spieltest von 8a bis 8g an: Kampfwerte und Fluggefühl gelten für alle Drachen.

## 11. Zu entscheiden

Entschieden (2026-12-23): Nr. 4 und 6 sowie die Reihenfolge 8a vor 8b. Die übrigen Empfehlungen gelten, bis der User sie ändert.

| Nr. | Frage | Empfehlung |
|---|---|---|
| 1 | Name für „Primordial“ | **Erstgeboren** |
| 2 | Sammelname für Wyvern, Lindwurm und Wyrm | **Drachenverwandte**, „Drakonoide“ bleibt für die aufrecht gehenden |
| 3 | Dürfen gezähmte Drachen wirklich fliegen? | Ja, mit Ausdauer. Himmelsjäger bleiben eine Gefahr, bis der Drache alt genug ist (Abschnitt 6) |
| 4 | Wie weit wächst der eigene Drache? | **Entschieden:** aus dem Ei bis Heilig, bezwungen bis Alt (oder Erwachsen). Erstgeboren bleibt Gegner |
| 5 | Wie stark ist der eigene Drache? | Ein Drittel des Lebens, halber Schaden eines wilden derselben Stufe |
| 6 | Reicht das Aufziehen aus dem Ei, oder auch wilde junge Drachen bezwingen? | **Entschieden:** beides, mit verschiedener Obergrenze (Abschnitt 5) |
| 7 | Ein echter Drache je Spieler oder mehr? | Einer, in der Config änderbar |
| 8 | Reihenfolge der Wellen | wie in Abschnitt 10, Zähmen und Reiten gleich nach dem Grundgerüst |

## 12. Welle 8a, wie sie im Mod ist (Startwerte)

Testplan: `testplans/fremde-welle8a.md`. Im Spiel noch nicht geprüft.

### 12.1 Arten und Stufen

Der Hortdrache heißt jetzt **Feuerdrache**, neu ist der **Erddrache**. Beide bilden mit dem Jungdrachen aus dem Ei die Familie **Echte Drachen**. Die Stufe steht im Namen („Alter Erddrache“).

| Stufe | Leben | Biss | Größe | Erfahrung | Fähigkeiten |
|---|---|---|---|---|---|
| **Jung** | 220 | 9 | 0,7 | 100 | Biss, Schwanzhieb, kurzer Odem (6 Blöcke). Fliegt ab zwei Dritteln Leben (seit 0.6.0). Flieht unter einem Viertel Leben zu Fuß und zieht nach 30 Sekunden ab |
| **Erwachsen** | 300 | 12 | 1,2 | 200 | voller Odem (10 Blöcke) |
| **Alt** | 450 | 15 | 1,5 | 350 | dazu das Elementarfeld: 8 Blöcke Radius, 2 Sekunden Warnung, 10 Sekunden Wirkung |
| **Uralt** | 675 | 19 | 1,85 | 600 | dazu der Drachenruf: 4 Sekunden Luftholen (seit 0.3.0, vorher 3), dann eine Druckwelle über 24 Blöcke. Deckung schützt. Einmal je Kampf kommt ein junger Drache |

Fähigkeiten verletzen im selben Verhältnis wie der Biss. Die Welt-Stufen wirken wie bei den Fremdfürsten.

### 12.2 Elemente

| | Feuerdrache | Erddrache |
|---|---|---|
| Rüstung | 12 | 20, dafür langsam |
| Odem | Flammen, zündet an | Steinsplitter. Effekt **Brüchig**: 5 Sekunden lang 25 % weniger Rüstung |
| Luft | fliegt, zwei Stürze | springt einmal, der Aufprall lässt den Boden beben |
| Elementarfeld | Glutboden: Wer länger als eine Sekunde steht, verbrennt sich | Beben alle 2,5 Sekunden. Es knirscht vorher, ein Sprung im richtigen Moment hilft |
| Schwäche | nass speit er 5 Sekunden nicht | Treffer von oben gehen durch den Panzer |

### 12.3 Vorkommen

- **Jung:** selten in Ring 3 und 4, Feuer in Gebirge und Badlands, Erde in Gebirge und Wüste. Er wehrt sich nur, wenn man ihm nahe kommt (14 Blöcke) oder ihn schlägt.
- **Ab Erwachsen:** nur am Hort in Ring 4, wie in [12-drachen.md](12-drachen.md), Abschnitt 12. Horte entstehen jetzt auch unter Badlands.
- **Wer im Hort wohnt:** 67 % erwachsen, 25 % alt, 8 % uralt, höchstens ein Uralter je 1.024 Blöcke. Ist die Höhle zu klein, wohnt dort ein jüngerer. Unter Höhe 0 ist es zu 80 % ein Erddrache (unter −32 seit 8d anders, Abschnitt 15.3), darüber zu 30 %, unter Badlands immer ein Feuerdrache.
- **Testbefehl:** `/fremde hort [feuer|erde|wasser|luft|licht|dunkelheit] [erwachsen|alt|uralt]`.

### 12.4 Beute

| Stufe | Schuppen | Drachenblut | Drachenherz | Ei seines Elements im Hort |
|---|---|---|---|---|
| Jung | 2 bis 5 | 0 bis 1 | – | – |
| Erwachsen | 6 bis 12 | 1 bis 2 | 1 | 15 % |
| Alt | 11 bis 18 | 2 bis 3 | 1 | 25 % |
| Uralt | 17 bis 27 | 3 bis 5 | 1 | 40 % |

- Das Drachenherz merkt sich Element und Stufe. Eigene Drachen brauchen es zum Wachsen (Abschnitt 13).
- **Erddrachenschuppe:** Der Schuppenälteste tauscht 6 davon gegen 4 Drachenschuppen. Mit Leder und Ketten wird daraus das Drachenzaumzeug. Eine eigene Rüstung gibt es seit 8e (Abschnitt 17.6).
- Horte älterer Drachen enthalten mehr Gold, Edelsteine und Fundstücke.

### 12.5 Abweichungen vom Konzept

- Alte Drachen hängen nicht davon ab, wie lange eine Region erwacht war. Der Mod speichert diese Dauer nicht, deshalb entscheidet der Zufall.
- Der Kreis der Elemente kam erst mit 8d (Abschnitt 15.2).

### 12.6 Nach dem Spielen zu entscheiden

1. Passen Leben und Schaden der Stufen? Ein Uralter hat auf Pinnacle rund 30.000 Leben.
2. Reichen 2 Sekunden Warnung vor dem Feld und 3 Sekunden vor dem Drachenruf?
3. Trifft man junge Drachen oft genug, ohne dass sie beim Bauen stören?

## 13. Welle 8b, wie sie im Mod ist (Startwerte)

Testplan: `testplans/fremde-welle8b.md`. Im Spiel noch nicht geprüft.

Aus dem Jungdrachen der Welle 7c ist der **eigene Drache** geworden. Im Bestiarium heißt er „Drachengefährte“, im Spiel trägt er Stufe und Element im Namen. Die ID bleibt `fremde:jungdrache`.

### 13.1 Zwei Wege zum Drachen

| | Aus dem Ei | Bezwungen |
|---|---|---|
| Woher | Hort (15, 25 oder 40 % je nach Stufe) oder beim Schuppenältesten gegen das Herz eines **alten** Drachen desselben Elements | wilder junger Drache |
| Wie | **Feuer:** neben Lava oder brennendem Lagerfeuer. **Erde:** unter Höhe 0 ohne Himmel darüber. Im Mittel 3 Spieltage, ein Spieler in 32 Blöcken | unter einem Viertel Leben das **Drachenzaumzeug** anlegen und sich viermal festhalten |
| Beginnt als | Schlüpfling | Jung |
| Höchste Stufe | Heilig (seit Welle 8f) | Alt (Config: Erwachsen) |

- **Festhalten:** Der Drache bäumt sich alle 2 Sekunden auf und kündigt es eine Sekunde vorher an. Wer dann springt, bleibt oben. Dauerhaft gedrückt halten hilft nicht. Wer abgeworfen wird, behält das Zaumzeug und darf es wieder versuchen. Während des Ritts können andere Spieler den Drachen nicht verletzen.
- **Drachenzaumzeug:** 4 Leder, 2 Ketten, 2 Schuppen echter Drachen, gleich welchen Elements. Es wird beim Zähmen verbraucht.
- **Nicht zähmbar** sind junge Drachen, die ein Uralter gerufen hat.
- **Beliebig viele Drachen je Spieler** (seit 0.5.1, Wunsch des Users vom 29.12.2026), aus dem Ei und bezwungen. Vorher war es einer. Eine Grenze lässt sich in der Config setzen (`hoechstensJeSpieler`, 0 = keine). Ist sie erreicht, brütet kein Ei, und kein Wilder lässt sich zähmen. Freilassen: zweimal schleichend mit dem Zaumzeug.

### 13.2 Wachsen

| Schritt | Voraussetzung |
|---|---|
| Schlüpfling → Jung | 5 Spieltage, nur solange er satt ist. Ein Stück Fleisch reicht einen Spieltag, höchstens zwei auf Vorrat |
| Jung → Erwachsen | 15 Spieltage |
| Erwachsen → Alt | Drachenherz eines Alten oder Uralten seines Elements |
| Alt → Uralt | 30 Spieltage und das Herz eines Uralten seines Elements |

Die Zeit zählt nur, solange er geladen ist. Das Zaumzeug zeigt seinen Stand.

| Stufe | Leben | Biss | Sturz | Odem je Stoß |
|---|---|---|---|---|
| Schlüpfling | 20 | 3 | – | 1,9 |
| Jung | 73 | 4,5 | – | 2,8 |
| Erwachsen | 100 | 6 | 7 | 3,8 |
| Alt | 150 | 7,5 | 8,8 | 4,7 |
| Uralt | 225 | 9,5 | 11 | 5,9 |

Das sind ein Drittel des Lebens und die Hälfte des Schadens eines wilden Drachen. Mit der Welt-Stufe seines Besitzers wächst er wie ein Fremdfürst.

### 13.3 Reiten und Fliegen

- **Aufsitzen:** ab Jung (seit 0.6.0, vorher ab Erwachsen), Rechtsklick mit leerer Hand. Ein Sattel ist nicht nötig. Schleichend setzt er sich hin.
- **Lenken:** Vorwärts fliegt er in Blickrichtung, Springen hebt ihn an, ohne Taste steht er in der Luft.
- **Tempo:** 14 bis 17 Blöcke je Sekunde. Erddrachen fliegen nicht (Abschnitt 16).
- **Ausdauer:** 40 Sekunden als junger, danach 60, 90 oder 120. Ein junger fliegt auch langsamer (etwa vier Fünftel eines erwachsenen). Sinken kostet nichts, am Boden kehrt sie dreimal so schnell zurück. Ein Balken über der Schnellleiste zeigt sie an.
- **Flugbann oder erschöpft:** Er gleitet zu Boden. Fallschaden gibt es nicht.
- **Himmelsjäger** jagen Drachenreiter, ab Stufe Alt nicht mehr. Bannfelder der Wolkenrochen wirken immer.
- **Biss (linke Maustaste):** seit 0.1.2, siehe Abschnitt 20.
- **Odem (Taste R)** alle 8 Sekunden, **Sturzangriff (Taste G)** alle 10 Sekunden, nur in der Luft. Die Tasten gelten nur im Sattel und lassen sich ändern. Beides trifft nur Gegner: nie Spieler, zahme Tiere, Dorfbewohner oder friedliches Vieh. Der Boden brennt nicht.
- **Gabe:** Feuer schützt den Reiter vor Feuer und Lava. Erde nimmt ihm den Rückstoß, und der Drache trägt ab Erwachsen eine Truhe (Rechtsklick mit einer Truhe, öffnen: schleichend, wenn er sitzt).

### 13.4 Tod und Rückkehr

Fällt er, ruht er 5 Spieltage. Danach erscheint er bei seinem Besitzer, sobald dieser unter freiem Himmel steht und Platz ist. Stufe, Name und Gepäck bleiben.

### 13.5 Schalter

Config-Abschnitt `eigeneDrachen`: `hoechstensJeSpieler`, `wildHoechstens`, `fliegen`, `lebenAnteil`, `schadenAnteil`, `ruheTage`. Testbefehle: `/fremde drache <feuer|erde|wasser|luft|licht|dunkelheit> <schluepfling|jung|erwachsen|alt|uralt> [wild]` und `/fremde drache vergessen`.

### 13.6 Abweichungen vom Konzept

- Ein gefallener Drache kehrt von selbst zurück. Ein Ei als Gegenstand könnte verloren gehen oder gestohlen werden.
- Eigene Erddrachen flogen zunächst. Seit den neuen Grundformen haben sie keine Flügel mehr und springen (Abschnitt 16).
- „Heilig“ ist seit Welle 8f erreichbar (Abschnitt 18.4).

### 13.7 Nach dem Spielen zu entscheiden

1. Fliegt er sich gut? Tempo, Steigen und Ausdauer lassen sich nur im Spiel beurteilen.
2. Ist das Festhalten zu leicht oder zu schwer?
3. Soll ein bezwungener Drache bis Alt wachsen oder nur bis Erwachsen?
4. Ist das Ei jetzt schwer genug zu bekommen? Im Hort eines Erwachsenen liegt es weiter mit 15 %.

## 14. Welle 8c, wie sie im Mod ist (Startwerte)

Testplan: `testplans/fremde-welle8c.md`. Im Spiel noch nicht geprüft.

Neu sind **Wasserdrache** und **Luftdrache**. Stufen, Schlaf, Hortfrevel, Wächter, Drachenruf und Beutemengen gelten wie bei Feuer und Erde (Abschnitt 12).

### 14.1 Die zwei Elemente im Kampf

| | Wasserdrache | Luftdrache |
|---|---|---|
| Rüstung | 12 | 8, dafür der schnellste am Boden |
| Odem | Druckstrahl, 30 % weiter als andere. Stößt weit zurück, löscht Feuer und spült je Treffer einen nützlichen Trankeffekt ab, den kürzesten zuerst. Dauerhafte Effekte und die von Leuchtfeuern bleiben | Sturmstoß, wirft in die Höhe. Der Fall danach tut weh. Standfestigkeit gegen Rückstoß hilft |
| Luft | fliegt, zwei Stürze | fliegt schon ab zwei Dritteln Leben, drei Stürze, kürzere Pausen |
| Elementarfeld (ab Alt) | **Nebel:** Darin geht die Luft aus, nach etwa vier Sekunden ertrinkt man. Wasseratmung schützt. Er selbst ist darin 30 % schneller | **Fallwinde:** Wer darüber oder darin fliegt, bekommt den Flugbann und stürzt (seit 0.7.1 ohne Langsamen Fall). Alle 2,5 Sekunden kommt eine Böe, eine Sekunde vorher pfeift der Wind. Ducken hilft |
| Schwäche | 10 Sekunden nach dem letzten Wasser ist er trocken: 30 % langsamer, kein Nebel. Dann läuft er zum nächsten Wasser in 16 Blöcken. Regen hält ihn nass | Brennt er, stürzt er ab und fliegt 10 Sekunden nicht |

### 14.2 Vorkommen

- **Jung:** selten in Ring 3 und 4. Wasser an Stränden und Flüssen, Luft in Gebirge und Schnee.
- **Horte im Freien:** Der Wasserdrache schläft an einem flachen Ufer, höchstens 12 Blöcke neben Wasser, das mindestens zwei Blöcke tief ist (Strand, Fluss, Ozean). Der Luftdrache schläft auf einem flachen Gipfel ab Höhe 130. Ring, Unruhe, Abstand und Schutz bewohnter Orte gelten wie bei den Höhlen (12-drachen.md, Abschnitt 12).
- In Höhlen wohnen Feuer- und Erddrachen, seit 8d auch Schattendrachen.

### 14.3 Der eigene Wasser- und Luftdrache

| | Wasserdrache | Luftdrache |
|---|---|---|
| Ei brütet | unter Wasser | ab Höhe 160 unter freiem Himmel |
| Odem | stößt Gegner zurück | wirft Gegner in die Höhe |
| Gabe im Sattel | Atmen unter Wasser, dort auch klare Sicht. Er taucht so schnell, wie er fliegt, ohne Ausdauer | doppelte Ausdauer: 120, 180 oder 240 Sekunden |
| Rüstung | 6 | 4 |

Unter Wasser lenkt man wie in der Luft: vorwärts in Blickrichtung, Springen steigt.

### 14.4 Beute und Handel

- **Wasserdrachenschuppe** und **Luftdrachenschuppe**: Der Schuppenälteste tauscht 6 davon gegen 4 Drachenschuppen. Beide taugen für das Drachenzaumzeug. Eigene Rüstungen gibt es seit 8e (Abschnitt 17.6).
- **Wasserdrachenei** und **Luftdrachenei**: im Hort mit denselben Chancen wie bei Feuer und Erde, oder beim Schuppenältesten gegen das Herz eines **alten** Drachen desselben Elements.
- Im Hort des Wasserdrachen liegt mehr Lapislazuli, in dem des Luftdrachen mehr Amethyst.

### 14.5 Abweichungen vom Konzept

- Der Nebel nimmt die Luft, statt nur zu verhüllen. Eine reine Sichtbehinderung wäre kein eigener Angriff.
- Die Fallwinde treffen mit den Böen auch Spieler am Boden. Sonst wäre das Feld für alle wirkungslos, die nicht fliegen.
- Horte liegen am Ufer, nicht unter Wasser. So kommt man ohne Tauchausrüstung heran.

### 14.6 Nach dem Spielen zu entscheiden

1. Findet man Horte am Ufer zu leicht, weil sie offen liegen?
2. Ist der Verlust eines Trankeffekts je Treffer zu hart?
3. Reichen vier Sekunden, um aus dem Nebel zu kommen?
4. Fliegt der eigene Luftdrache zu lange?

## 15. Welle 8d, wie sie im Mod ist (Startwerte)

Testplan: `testplans/fremde-welle8d.md`. Im Spiel noch nicht geprüft.

Neu sind **Lichtdrache** und **Schattendrache** (Element Dunkelheit), dazu der **Kreis der Elemente**. Alles Übrige gilt wie in den Abschnitten 12 und 13.

### 15.1 Die zwei Elemente im Kampf

| | Lichtdrache | Schattendrache |
|---|---|---|
| Rüstung | 10 | 10 |
| Odem | schmaler Strahl, 60 % weiter als andere, blendet 2 Sekunden | Schattenwolke, nimmt 3 Sekunden die Sicht und heilt ihn um 30 % des Schadens |
| Elementarfeld (ab Alt) | **Lichtinseln:** drei Stellen, die ihm je 0,6 % seines Lebens je Sekunde zurückgeben. Wer sich hineinstellt oder einen Block daraufsetzt, löscht sie | **Schatten:** Wer im Dunkeln steht, verliert jede Sekunde Leben. Alle 3 Sekunden springt er durch die Schatten neben sein Ziel. Licht ab Stufe 8, zum Beispiel eine Fackel, schützt vor beidem |
| Schwäche | nachts und bei Gewitter 25 % weniger Schaden und keine Lichtinseln | ab Lichtstufe 12 nimmt er 30 % mehr Schaden |

### 15.2 Kreis der Elemente

Wasser schlägt Feuer, Feuer schlägt Luft, Luft schlägt Erde, Erde schlägt Wasser. Licht und Dunkelheit schlagen einander. Trifft das passende Element einen echten Drachen, macht der Angriff **25 % mehr Schaden**, und es funkelt am Drachen. Das gilt auch für eigene Drachen, wenn wilde sie treffen.

| Element | Waffen | Zauber (Iron's Spellbooks) und anderes |
|---|---|---|
| Feuer | Verbrennung, Flamme | Feuer |
| Wasser | Frostklinge, Frostbogen, Dreizack | Eis |
| Erde | Riesenhammer, Wurmzahnspeer | Natur |
| Luft | Sturmfächer | Blitz, Windkugel |
| Licht | Geweihklinge, Geweihaxt, Bann | Heilig |
| Dunkelheit | Stacheldolch | Blut, Eldritch |

Greift ein eigener Drache an, zählt sein Element. Die Zuordnung steht in den Tags `fremde:element/<element>` für Gegenstände und Schadensarten und lässt sich per Datapack ändern.

### 15.3 Vorkommen

- **Jung:** selten in Ring 3 und 4. Licht bei Tag in Kirschhainen, Bergwiesen, Blumenwäldern und Sonnenblumenebenen. Dunkelheit im Dunkelwald, nachts oder unter der Erde.
- **Hort des Lichtdrachen:** offen auf einer flachen Blumenwiese. **Hort des Schattendrachen:** in Höhlen unter Dunkelwald immer, sonst unter Höhe −32 zu 40 %. Dort sind es außerdem 50 % Erd- und 10 % Feuerdrachen. Unter Badlands bleibt es immer ein Feuerdrache.

### 15.4 Der eigene Licht- und Schattendrache

| | Lichtdrache | Schattendrache |
|---|---|---|
| Ei brütet | bei Tag unter freiem Himmel | ohne jedes Licht |
| Odem | Gegner leuchten und werden geschwächt | heilt den Drachen |
| Gabe im Sattel | Nachtsicht, schädliche Effekte enden doppelt so schnell (nicht der Flugbann) | Monster bemerken einen erst auf halbe Entfernung |

### 15.5 Beute und Handel

**Licht- und Schattendrachenschuppen** und beide Eier gelten wie bei den anderen Elementen: Tausch beim Schuppenältesten (6 Schuppen gegen 4 Drachenschuppen, Ei gegen das Herz eines alten Drachen), Drachenzaumzeug, dieselben Chancen im Hort.

### 15.6 Abweichungen vom Konzept

- Lichtquellen verblassen nicht. Stattdessen schützt Licht vor den Schatten, so hat man etwas in der Hand, und kein gebautes Licht verändert sich.
- Der Drache der Dunkelheit heißt **Schattendrache**, „Dunkelheitsdrache“ klingt sperrig.

### 15.7 Nach dem Spielen zu entscheiden

1. Sind drei Lichtinseln für einen einzelnen Spieler zu schaffen?
2. Macht eine Fackel den Schattendrachen zu leicht?
3. Spürt man die 25 % des Elementkreises, und passen die Waffen zu ihren Elementen?

---

## 16. Grundformen, wie sie im Mod sind (Startwerte)

Testplan: `testplans/fremde-drachenformen.md`. Im Spiel noch nicht geprüft.

Jedes Element hat einen eigenen Körperbau. Wer fliegt, hat große Flügel, wer nicht fliegt, hat keine.

| Drache | Grundform | Flügel (Spannweite erwachsen, etwa) |
|---|---|---|
| Feuer | der klassische Drache: tiefe Brust, geschwungener Hals, Hörner | Lederschwingen, 10 Blöcke, vorher 7 |
| Erde | breit und tief, dicke Beine, gewölbter Steinpanzer, Nasenhorn, Schwanzkeule | keine |
| Wasser | lang und stromlinienförmig, flacher Schädel, kurze Beine, Segel vom Nacken bis zum Schwanz, Fluke | Flossenschwingen wie bei einem Manta, 9 Blöcke, vorher 6 |
| Luft | leichter Jäger wie ein Falke: flacher Leib, pfeilförmiger Kopf, geknickte Beine mit großen Krallen, Steuerfedern | Lederschwingen, 11 Blöcke, vorher 9 |
| Licht | mächtig wie ein Löwe: breite Brust, Pranken, Federmähne, Strahlenkranz aus goldenen Hörnern | vier gefiederte Schwingen, 10 Blöcke, vorher 7 |
| Dunkelheit | hager und geduckt wie eine schleichende Katze, Kopf tief, Rippen, Peitschenschwanz | zerrissene Lederschwingen, 10 Blöcke, vorher 8 |

### 16.1 Der Erddrache ohne Flügel

- **Wild:** Er springt bis zu 14 Blöcke weit auf sein Ziel zu. Der Aufprall lässt wie bisher den Boden beben. Einen fliehenden Dieb holt er ein, indem er neben ihm aus dem Boden bricht. An bewohnten Orten taucht er nicht auf.
- **Eigener:** Er läuft 50 % schneller als die anderen und steigt zwei Blöcke hohe Stufen ohne Sprung. Die Leertaste ist ein weiter Sprung. Jeder Sprung kostet Ausdauer: erwachsen reicht sie für 5, alt für 7, uralt für 10 Sprünge. G stößt aus dem Sprung hinab.
- Der Flugbann betrifft ihn nicht, und Himmelsjäger jagen ihn nicht.

### 16.2 Der Wasserdrache schwimmt

Unter Wasser schlängelt er sich mit angelegten Beinen und langsamem Flügelschlag. Fliegen kann er weiterhin.

### 16.3 Nach dem Spielen zu entscheiden

1. Soll der Wasserdrache weiter fliegen, oder soll er ohne Flügel nur schwimmen und laufen?
2. Lohnt sich der Erddrache als Reittier auch ohne Flug?
3. Stören die großen Flügel beim Reiten die Sicht?

## 17. Welle 8e, wie sie im Mod ist (Startwerte)

Testplan: `testplans/fremde-welle8e.md`. Im Spiel noch nicht geprüft.

Drachenverwandte sind leichter zu bekommen als echte Drachen. Sie haben kein Element und keine Stufen, und jeder kann nur eine Sache gut.

### 17.1 Der Wyrm (neue Art)

Ein flügelloser, beinloser Drache der Wüsten, ab Ring 3. 110 Leben, 10 Schaden, Rüstung 10.

- **Spüren:** Unter der Erde spürt er Schritte bis 22 Blöcke weit. Wer schleicht oder auf festem Stein steht, den spürt er nicht. Nach 4 Sekunden ohne Schritte gibt er auf.
- **Ausbruch:** Unter seiner Beute bebt der Boden gut eine Sekunde an einer festen Stelle, dann bricht er hervor. Wer weggeht, wird nicht getroffen. Danach kämpft er 9 Sekunden oben und taucht wieder ab.
- **Boden:** Er taucht nur durch Sand, Erde, Kies, Lehm und Sandstein, ändert keinen Block und kommt nicht an bewohnte Orte.
- **Beute:** 1 bis 2 Wyrmhörner. Drei davon und zwei Stöcke ergeben die **Wyrmschaufel**: Sie gräbt 3 × 3 Blöcke wie der Riesenhammer, geduckt nur einen.

### 17.2 Zähmen

| Art | So geht es |
|---|---|
| **Schwingdrache** | Kommt er von selbst in die Welt, baut er unter sich ein Nest mit einem Jungen. Mit leerer Hand herausgenommen, folgt es einem. Alle Alten in 72 Blöcken Umkreis jagen den Dieb 5 Minuten lang, auch an bewohnten Orten (01, Abschnitt 10a). Ein verlassenes Nest zerfällt |
| **Lindwurm** | Erst mit einem angeleinten Rind satt machen (12, Abschnitt 11). Solange er satt ist, greift er niemanden an, der rohes Rindfleisch in der Hand hält. Nach 5 Stücken ist er zahm. Wer ihn schlägt, fängt von vorn an |
| **Wyrm** | Aus dem **Wyrmei**: 12 % Chance je Truhe in Wüstentempeln. Es reift bei Tag auf Sand unter freiem Himmel, wenn ein Spieler in 32 Blöcken Umkreis ist, so schnell wie ein Drachenei |

Jungtiere von Schwingdrache und Wyrm sind nach 5 Spieltagen groß. Jede Fleischmahlzeit spart einen Vierteltag und heilt.

### 17.3 Reiten

Aufsitzen mit leerer Hand, schleichend anklicken lässt sie sitzen. Die Taste für den Odem (R) löst die Fähigkeit aus.

| Art | Leben / Schaden | Stärke | Taste R | Grenze |
|---|---|---|---|---|
| **Schwingdrache** | 60 / 7 | fliegt mit Tempo 1,2 schneller als die meisten echten Drachen | Giftstich, 10,5 Schaden und 6 Sekunden Gift, alle 3 Sekunden | 45 Sekunden Kraftflug. Flugbann und Himmelsjäger gelten |
| **Lindwurm** | 90 / 8 | schwimmt sehr schnell, wird nicht müde. Der Reiter atmet unter Wasser und sieht klar | nimmt das nächste Boot in 8 Blöcken ins Schlepptau oder löst es | mit Boot halb so schnell, an Land langsam |
| **Wyrm** | 80 / 8 | taucht mit dem Reiter durch lockeren Boden. Unten sind beide unverwundbar | abtauchen und auftauchen. Der Ausbruch wirft Gegner hoch | 8 Sekunden, nur lockerer Boden, nie an bewohnten Orten |

- **Unter der Erde** folgt der Wyrm dem Blick. Ein ungefähr waagerechter Blick hält die Tiefe. Der Reiter ist dabei blind: Sonst zeigte der Ritt jede Höhle und jedes Erz.
- **Auftauchen:** nur dort, wo über ihm bis zur Oberfläche lockerer Boden liegt, nie durch einen Fußboden. Geht es nicht, kommt er an der letzten sicheren Stelle heraus. Das gilt auch, wenn man absteigt oder die Welt verlässt.

### 17.4 Regeln

- Sie zählen nicht für die Grenze der echten Drachen aus der Config, und es gibt keine eigene Grenze.
- Gefallene zahme Tiere kehren nach 5 Spieltagen zurück wie echte Drachen, nach einem, wenn alle Erstgeborenen bezwungen sind (entschieden 26.12.2026). Ein Junges kehrt als Junges zurück.
- Die Welt-Stufe macht wilde Wyrme stärker wie jedes andere Wesen.

### 17.5 Befehle

`/fremde verwandter schwingdrache|lindwurm|wyrm [jung]` bringt ein zahmes Tier, `/fremde nest` einen wilden Schwingdrachen mit Nest.

### 17.6 Elementrüstungen

Die bisherige Drachenrüstung heißt jetzt **Feuerdrachenrüstung**, ihre Werte bleiben. Fünf neue entstehen genauso aus Diamantteilen und den Schuppen des jeweiligen Drachen: Schutz 20, Härte 12. Alle sechs nehmen je Teil 10 % vom Schaden durch Geschosse.

| Rüstung | Je Teil | Voller Satz |
|---|---|---|
| **Feuer** | 20 % weniger Feuerschaden | 80 % |
| **Erde** | 15 % weniger Schaden durch Explosionen, 15 % Standfestigkeit | je 60 % |
| **Wasser** | 10 % schneller schwimmen, länger die Luft anhalten | 40 % schneller, etwa fünffache Luft |
| **Luft** | 20 % weniger Fallschaden, 2 % schneller laufen | 80 % und 8 % |
| **Licht** | 15 % weniger Schaden durch Magie | 60 % |
| **Dunkelheit** | 10 % kürzere Entfernung, aus der Monster einen bemerken, 5 % weniger Schaden durch Magie | 40 % und 20 % |

### 17.7 Abweichungen vom Konzept

- Das Wyrmei liegt nur in Wüstentempeln, nicht in anderen Wüstenruinen.
- Der Wyrm trägt seinen Reiter blind durch die Erde. Das war im Konzept nicht vorgesehen.
- Nur der Lindwurm wird ausgewachsen gezähmt.

### 17.8 Nach dem Spielen zu entscheiden

1. Ist die Blindheit unter der Erde richtig, oder nimmt sie dem Tauchen den Spaß?
2. *Entschieden 26.12.2026:* Drachenverwandte kehren zurück wie echte Drachen.
3. Sind 12 % je Truhe für das Wyrmei genug?
4. Macht der schnelle Schwingdrache die echten Drachen als Flugtier überflüssig?

## 18. Welle 8f, wie sie im Mod ist (Startwerte)

Testplan: `testplans/fremde-welle8f.md`. Im Spiel noch nicht geprüft.

### 18.1 Der Heilige

| Leben | Biss | Größe | Erfahrung |
|---|---|---|---|
| 975 | 24 | 2,2 | 1.000 |

- **Ringbonus:** Wie bei allen Wesen kommt der Bonus der Ringe dazu ([01-grundlagen.md](01-grundlagen.md), Abschnitt 4), an der Grenze zu Ring 4 also 1.511 Leben. Über 1.024 Leben gehen nur mit Apothic Attributes oder AttributeFix, beide sind im Pack.
- **Er kann alles, was ein Uralter kann,** dazu schließen sich seine Wunden, solange ein Siegelstein steht.
- **Er greift nicht von selbst an.** Er ruht wach an seinem Heiligtum und schaut, wer kommt. Lärm stört ihn nicht.
- **Er wehrt sich nur gegen jene,** die ihn schlagen, etwas aus den Opfergaben nehmen oder ein Siegel brechen. Für ein zahmes Tier haftet sein Besitzer. Wer nur zusieht, wird weder angegriffen noch von Odem, Feld oder Ruf getroffen. Die Hortwächter und der junge Drache, die er im Kampf ruft, machen diesen Unterschied nicht.
- Kommt er wieder zur Ruhe, ist alles vergessen. Nur einen Dieb merkt er sich 3 Spieltage, wie jeder Drache mit Hort.
- **Aussehen:** dieselbe Gestalt in leuchtenden Farben, die Hörner sind aus Gold und leuchten im Dunkeln.

### 18.2 Das Heiligtum

- Es entsteht wie ein Hort, am selben Ort für das jeweilige Element. **8 %** der Horte werden ein Heiligtum, höchstens eines je 2.048 Blöcke, und nur, wo Platz ist.
- In der Mitte liegen die **Opfergaben**: der reichste Hort, mit 60 % Chance auf ein Drachenei. Wächter gibt es dort keine.
- Ringsum stehen drei bis vier **Siegelsteine** mit der leuchtenden Rune des Elements.
- Durchs Fernrohr sieht man aus 256 Blöcken statt Rauch eine Säule aus Licht. Auch die Karte des Schupplings kann zu einem Heiligtum führen.

### 18.3 Die Siegel

- Im Kampf heilt jeder stehende Siegelstein den Drachen um **0,5 % seines Lebens je Sekunde**, vier also um 2 %. Ein Lichtfaden zeigt, woher die Heilung kommt.
- Ein Siegel bricht, wenn man den Stein abbaut (mit Diamantspitzhacke gut 2 Sekunden). Er bleibt als Ruine stehen. Explosionen brechen ihn nicht.
- Bricht ein Siegel, **taumelt** der Drache 3,5 Sekunden und kann nichts tun.
- Kommt er zur Ruhe, stehen alle Siegel neu. Fällt er, erlöschen sie.

### 18.4 Der eigene Drache

Ein uralter Drache aus dem Ei wird heilig, wenn er 30 Spieltage gewartet hat und das Drachenherz eines Heiligen seines Elements frisst. Er hat dann 325 Leben und 12 Schaden, fliegt mit Tempo 1,1 und 150 Sekunden Ausdauer und trägt das Aussehen der Heiligen. Ein bezwungener Drache wird nicht heilig.

### 18.5 Beute

Das Drachenherz eines Heiligen, 24 bis 36 Schuppen seines Elements, 5 bis 7 Drachenblut. Das Herz braucht auch das Ritual der Erstgeborenen (Abschnitt 19).

### 18.6 Abweichungen vom Konzept

- Es gibt bis zu vier Siegel statt eines einzigen.
- Das Taumeln beim Brechen ist neu.

### 18.7 Nach dem Spielen zu entscheiden

1. Findet man Heiligtümer oft genug? 8 % der Horte sind sehr selten.
2. Reicht die Zeit, um im Kampf ein Siegel zu brechen, auch allein?
3. Soll der eigene Heilige etwas Besonderes können, außer stärker zu sein?

## 19. Welle 8g, wie sie im Mod ist (Startwerte)

Testplan: `testplans/fremde-welle8g.md`. Im Spiel noch nicht geprüft.

### 19.1 Der Drachenaltar

Rezept: zwei Goldblöcke und ein Drachenblut in der oberen Reihe, Tiefenschieferziegel in der Mitte, drei polierter Tiefenschiefer unten.

- **Gaben:** die Drachenherzen eines Alten, eines Uralten und eines Heiligen **desselben Elements**, dazu **3 Drachenblut**. Man legt sie einzeln mit Rechtsklick auf. Die Herzen schweben sichtbar über dem Altar. Schleichen und Rechtsklick mit leerer Hand gibt alles zurück.
- **Rufen:** Liegt alles bereit, den Altar mit leerer Hand berühren. Es erscheint eine Warnung. Wer ihn binnen 5 Sekunden noch einmal berührt, ruft den Erstgeborenen. Er erscheint nach 5 Sekunden.
- **Ort:** Oberwelt, Ring 4, unter freiem Himmel, ebener Platz mit acht Blöcken freier Höhe. Nicht an bewohnten Orten und nicht auf Friedlich. Fehlt etwas, sagt der Altar, was es ist.
- **Je Element kämpft höchstens einer zugleich.**
- Während des Kampfes lässt sich der Altar weder leeren noch abbauen.

### 19.2 Der Erstgeborene

| Leben | Biss | Größe | Erfahrung |
|---|---|---|---|
| 2.230 | 35 | 3,0 | 5.000 |

**Maßstab: 90 % eines Kataklysmen-Bosses** (User 26.12.2026, vorher 1.800 Leben und Biss 32). Anlass: Auf Pinnacle fiel der Feuerdrache in 1:36, die letzten 40 % seines Lebens in rund 4 Sekunden.

| | Haven | Frontier | Ascent | Summit | Pinnacle |
|---|---|---|---|---|---|
| **Leben** (Vielfaches) | 1 | 2,43 | 6,5 | 16,1 | 36,3 (rund 81.000) |
| **Schaden** (Vielfaches) | 1 | 1,4 | 2,3 | 3,7 | 6,4 |
| **Nachsetzen** alle | nie | 11 s | 9 s | 7,8 s | 6,7 s |
| **Pausen** zwischen Odem, Schwanz, Sturzflug | 100 % | 96 % | 81 % | 70 % | 59 % |

- **Nachsetzen:** drei weiße Kreise kurz nacheinander, abwechselnd dort, wohin ein Spieler läuft, und dort, wo er steht. Knapp eine Sekunde Vorwarnung, 35 % seines Bisses.
- **Gruppe:** je weiterem Mitkämpfer 67,5 % mehr Leben und 9 % mehr Schaden.
- **Bossregeln:** 90 % der Werte aus `02-wesen.md`, Abschnitt 1.8. Auf Pinnacle hält sein Leben also mindestens 135 Sekunden, und ein voller Treffer nimmt mindestens 13,5 % des Lebens.
- **Odem:** Sein Maul sitzt hoch. Bis 0.2.0 ging der Odem über jeden hinweg, der dicht vor ihm stand. Er trifft jetzt auch dort und dichter. Schutz vor Feuer hilft beim Feuerdrachen nur zur Hälfte.
- **Gemessen** (Test `welle9a_druck`): Wer ständig ausweicht und dessen Rüstung fast alles schluckt, verliert 6 bis 10 % seines Lebens je Sekunde.

- **Ringbonus:** Er kommt nur in Ring 4, hat an dessen Grenze also 3.456 Leben, weiter draußen mehr. Die Welt-Stufe von Apotheosis kommt wie bei allen Drachen dazu.
- **Ein Treffer nimmt höchstens 2 % seines Lebens.** Es braucht also mindestens 50 Treffer, egal wie stark die Waffe ist.
- **Aussehen:** fast schwarze Schuppen, Bauch und Flügelränder glühen in der Farbe des Elements, auch im Dunkeln. Der Himmel verdunkelt sich, solange man gegen ihn kämpft.
- Eine Herkunft als Drache (NeoOrigins) schützt nicht vor ihm.

### 19.3 Die fünf Phasen

| Phase | Ab Leben | Was geschieht |
|---|---|---|
| 1 | 100 % | Er bleibt am Boden: Biss, Schwanz, Odem und Elementarfeld |
| 2 | 80 % | Er fliegt und landet nur kurz: 5 statt 15 Sekunden Pause zwischen den Flügen. Der Erddrache springt entsprechend öfter |
| 3 | 60 % | Das Elementarfeld wächst von 8 auf 14 Blöcke Radius und kommt öfter |
| 4 | 40 % | Zwei erwachsene Drachen anderer Elemente kommen ihm zu Hilfe. Sie hinterlassen nichts und verschwinden mit ihm |
| 5 | 20 % | **Der letzte Atem**, alle 45 Sekunden |

**Der letzte Atem:** Er hält 6 Sekunden inne, ein Ring aus Licht zieht sich um ihn zusammen, und eine Ansage sagt, was zu tun ist. Danach stirbt jeder Spieler im Umkreis von 48 Blöcken, den er sehen kann. Zahme Tiere und andere Wesen verlieren die Hälfte ihres Lebens. Jede feste Deckung schützt, auch eine selbst gebaute Mauer.

**Ansage vor Drachenruf und letztem Atem** (User 26.12.2026: „es sollte dazu stehen, was man tun muss“): Groß in der Mitte steht „Drachenruf!“ oder „Der letzte Atem!“ und darunter „Hinter eine Wand, oder bau dir eine! Er darf dich nicht sehen“. Über der Schnellleiste läuft die Zeit herunter. Dort steht rot „Er sieht dich!“ mit einem Warnton oder grün „Er sieht dich nicht. Bleib so!“. Die Anzeige prüft dasselbe wie der Schaden. Drei Blöcke übereinander direkt vor einem reichen im Test auf 12 Blöcke Abstand. Auch die Todesmeldung nennt den Grund. Der Schaden ist unverändert.

### 19.4 Scheitern und Sieg

- **Scheitern:** Ist 30 Sekunden lang kein Gegner mehr im Umkreis von 64 Blöcken um den Altar, verschwindet er. Auf dem Altar bleiben das Herz des Heiligen und ein Drachenblut. Spieler im Kreativmodus zählen nicht als Gegner.
- **Sieg:** Alle Gaben sind verbraucht. Der ganze Server liest, wer ihn bezwungen hat. Bei allen, die dabei waren, steht das Element auf der Titelseite des Bestiariums.

### 19.5 Beute

- **4 bis 6 Urschuppen** seines Elements, also mindestens genug für eine ganze Rüstung
- sein **Haupt als Trophäe**: ein Block, der bei Berührung brüllt
- sein Drachenherz, 36 bis 48 Schuppen seines Elements, 8 bis 12 Drachenblut

**Wozu die Urschuppe dient:**

- **Urrüstung:** Am Schmiedetisch mit Drachenblut in ein Teil der Drachenrüstung desselben Elements eingearbeitet. Je Teil +1 Härte und +2 Leben (ein Herz), es nutzt sich nicht mehr ab. Verzauberungen und Besatz bleiben. Voll getragen sind das vier Herzen mehr.
- **Kleid des eigenen Drachen:** Rechtsklick auf den eigenen Drachen desselben Elements ab Erwachsen. Er sieht dann aus wie ein Erstgeborener, seine Werte bleiben gleich. Die erste Schuppe wird verbraucht, danach schaltet jede weitere das Aussehen nur um.

**Alle sechs bezwungen:** Fällt der eigene Drache, kehrt er nach einem statt nach fünf Spieltagen zurück. Das Bestiarium hält es fest.

### 19.6 Abweichungen vom Konzept

- „Ein Drittel der Zutaten“ heißt: das Herz des Heiligen und ein Blut. Dieses Herz ist am schwersten zu bekommen.
- Statt eines Titels nennt die Titelseite des Bestiariums die bezwungenen Erstgeborenen.
- Die Urschuppe verbessert die Elementrüstung, statt eine siebte Rüstung zu ergeben. So bleibt der Schutz des Elements erhalten.

### 19.7 Zum Ausprobieren

`/fremde erstgeboren <element>` stellt einen gefüllten Altar auf und ruft sofort, ohne den Ort zu prüfen. Mit `altar` dahinter wird nur der gefüllte Altar aufgestellt.

### 19.8 Nach dem Spielen zu entscheiden

1. Ist der Kampf für eine Gruppe schwer genug und nicht zu lang? Leben, Trefferdeckel und Pausen lassen sich einzeln ändern.
2. Reichen 6 Sekunden, um in Deckung zu kommen, wenn gleichzeitig zwei Drachen angreifen?
3. Sind drei Herzen als Preis zu hoch? Alte, Uralte und Heilige desselben Elements zu finden, dauert lange.
4. Ist die Urrüstung den Aufwand wert?

## 20. Änderungen nach dem ersten Spieltest (0.1.2, Startwerte)

- **Größe:** Ab Erwachsen sind alle Drachen 20 bis 26 % größer (Tabellen oben). Reichweite des Odems und alle anderen Werte bleiben fast gleich. Drachen im Hort suchen ihren Schlafplatz bis 7 statt 5 Blöcke um den Hort.
- **Schwingen am Boden:** Der Arm steigt hinter der Schulter auf, die Finger liegen nach hinten unten an der Flanke. Vorher klappte das äußere Teil nach vorn und stand wie eine Kiste über dem Rücken. Im Schlaf liegen sie flacher. Gilt auch für den Schwingdrachen (`schwingen_falten` in `werkzeuge/modelle.py`).
- **Regungen:** Stehend und sitzend atmen sie nur noch ruhig. Dazu wählt jeder Drache alle 12 bis 45 Sekunden selbst eine Regung, nie zweimal dieselbe nacheinander: nach links oder rechts blicken, gähnen, sich schütteln, mit dem Schwanz schlagen, am Boden wittern, scharren, die Schwingen lüften (`Regung.java`). Sitzend fallen die letzten drei weg.
- **Außenansicht (F5):** Im Sattel steht die Kamera je nach Breite des Drachen 12 bis 19 Blöcke entfernt, sonst 4.
- **Biss auf Befehl (linke Maustaste, gehalten beißt er weiter):** alle 0,8 Sekunden mit dem vollen Bissschaden der Stufe. Er trifft das Wesen, auf das der Reiter zeigt, und bis zu drei Gegner davor, 4 Blöcke über den Leib hinaus. Zeigt der Reiter auf friedliches Vieh, trifft er auch das. Spieler, Dorfbewohner und zahme Tiere nie. Gilt auch für Schwingdrache, Lindwurm und Wyrm. Der Reiter selbst schlägt im Sattel nicht mehr zu, Bogen und Armbrust gehen weiter.
- **Odem:** trifft jetzt auch das Wesen, auf das der Reiter beim Auslösen zeigt, selbst wenn es kein Gegner ist.
- **Hinweis:** Gut 3 Sekunden nach dem Aufsitzen nennt die Zeile über der Schnellleiste die Tasten.

## 21. Odem, Nachkommen, junge Drachen (0.6.0, Startwerte)

Rückmeldung des Users vom 29.12.2026. Testplan: `testplans/fremde-odem-0.6.0.md`. Im Spiel noch nicht geprüft.

- **Odem, wilde Drachen:** 3 Sekunden statt 1,2 (jung 1,5 Sekunden), 7,5 statt 6 je Stoß, alle halbe Sekunde ein Stoß. Wer die ganze Zeit darin steht, bekommt etwa das Zweieinhalbfache ab. Dafür dreht sich der Drache beim Speien nur noch langsam mit (50 Grad je Sekunde): Wer seitlich läuft, kommt heraus.
- **Odem, eigene Drachen:** kurzes Luftholen, dann 3 Sekunden (Schlüpfling 1,5), sechs Stöße statt drei. Im Sattel folgt er dem Blick. Ohne Reiter hört er auf, sobald sein Gegner tot ist. Die Pause von 8 Sekunden zählt ab dem Auslösen.
- **Aussehen:** statt einer Linie aus Partikeln eine dichte Wolke, die aus dem Maul schießt, sich aufbläht, die Farbe wechselt, zerfällt und an Boden und Wänden auseinanderfließt. Feuer und Dunkelheit züngeln, Staub, Gischt und Wind wallen, Licht strahlt. Bilder: `werkzeuge/odem.py`, Verhalten: `client/OdemPartikel`. Der Server schickt nur Richtung und Weite, das Bild rechnet jeder Client.
- **Nachkommen:** Ein Drache, der folgt, kommt in derselben Dimension überallhin nach, auch über einen Waystone. Die Welt merkt sich, wo er zuletzt war, lädt die Stelle kurz und holt ihn, sobald beim Besitzer Platz für ihn ist (bis etwa 11 Blöcke entfernt, je nach Größe). In einer Höhle oder in der Luft wartet er, bis es passt. Wer sitzt, angeleint ist oder jemanden trägt, bleibt. In andere Dimensionen folgt er nicht, holt aber auf, wenn der Besitzer zurückkommt.
- **Grenze:** Einen Drachen, der vor 0.6.0 zurückblieb, kennt die Welt noch nicht. Man muss einmal zu ihm hin, danach geht es von selbst.
- **Junge Drachen fliegen:** wilde im Kampf ab zwei Dritteln Leben. Unter einem Viertel landen sie und fliehen zu Fuß, sonst könnte man ihnen nie das Zaumzeug anlegen. Eigene tragen ihren Reiter schon jung, Schlüpflinge nicht. Ohne Reiter fliegt auch weiterhin kein eigener Drache.
- **Schutzherzen:** [02-wesen.md](02-wesen.md), Abschnitt 1.8. **Schuppen:** etwa ein Viertel weniger (Abschnitt 12.4).
