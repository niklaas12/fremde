# Wesen der Fremde – Flugbann und Himmelsjäger (Stand 2026-12-15, Teil 2e und Welle 4c umgesetzt)

Wunsch des Users: Es soll fliegende Wesen geben, die Kreativflug unterbinden. Wer über die Fremde hinwegfliegt, überspringt sonst die ganze Eskalation: Ringe, Wanderung und Unruhe spielen keine Rolle mehr, wenn man oben drüber hinwegzieht.

## 1. Was als Fliegen zählt

| Art | Quelle im Pack | Vom Flugbann betroffen |
|---|---|---|
| **Kreativflug** im Überlebensmodus | Apotheosis: Trank des Fliegens und Charms mit diesem Effekt (setzen das Attribut `neoforge:creative_flight`). NeoOrigins: Ursprung **Sword Immortal**, Fähigkeit „Riding the Sword“ (setzt die Flugfähigkeit des Spielers direkt, solange ein Schwert in der Hand ist) | ja |
| **Gleitflug** | Elytra (mit Elytra Slot) und der Zauber Engelsflügel aus Iron's Spellbooks | ja (Startwert, über `flugbann.gleitflug` abschaltbar) |
| Kreativ- und Zuschauermodus | Spielmodus | nie |

Die beiden Quellen arbeiten unterschiedlich. Der Flugbann setzt deshalb an beiden Stellen an: am Attribut und an der Flugfähigkeit des Spielers. So greift er bei jeder Quelle, auch bei Mods, die später dazukommen.

## 2. Grundregeln

- **Heimatland frei:** In Ring 0 gibt es keinen Flugbann und keine Himmelsjäger. Alle Himmelsjäger haben mindestens Grenze 1.
- **Ruhe für Bauende:** An bewohnten Orten (Zivilisation ab 30 %, siehe [01-grundlagen.md](01-grundlagen.md), Abschnitt 10a) spawnen keine Himmelsjäger, und Bannfelder wirken dort nicht. Wer an der eigenen Basis mit Flug baut, wird nicht gestört.
- **Ausnahme Wolkenwal:** Wer auf ihm mitreist, fliegt nicht und wird nicht gejagt (bestätigt, siehe [02-wesen.md](02-wesen.md), „Über den Wolken“).
- **Nur wer fliegt:** Himmelsjäger beachten Spieler am Boden nicht. Für Bauende und Wanderer bleiben sie Kulisse am Himmel. Auf „Friedlich“ jagt niemand.
- **Kein Tod durch Absturz** (gilt seit 0.7.1 nicht mehr, siehe Abschnitt 11)**:** Wen der Flugbann trifft, bekommt **Langsamer Fall** für 8 Sekunden. Der Bann holt Spieler herunter, aber er tötet sie nicht. Wer danach noch hoch in der Luft ist, sinkt weiter sanft, bis er landet, solange der Bann wirkt.
- **Flugzeit:** Wer außerhalb bewohnter Orte in Ring 1 oder weiter draußen fliegt, sammelt Flugzeit. Nach 60 Sekunden können Himmelsjäger auftauchen. Die Chance steigt mit dem Ring und der Flugzeit, die Unruhe spielt dafür keine Rolle. Nach 30 Sekunden am Boden beginnt die Flugzeit wieder bei 0. Nach einer Jagd ist 5 Minuten Ruhe.
- **Eigene Obergrenze:** höchstens 2 Himmelsjäger pro Spieler. Sie zählen nicht zu den normalen Obergrenzen der Fremde, damit sie dort keinen Platz wegnehmen.

## 3. Der Effekt Flugbann

- Dauer: 15 Sekunden, ein weiterer Treffer verlängert ihn.
- **Kreativflug** erlischt: Das Attribut `neoforge:creative_flight` wird auf 0 gesetzt (Trank und Charms aus Apotheosis). Zusätzlich wird der Flug in jedem Tick beendet, solange der Bann wirkt. Das braucht es für NeoOrigins, weil Sword Immortal die Flugfähigkeit direkt setzt und nicht über das Attribut geht. Der Hungerverbrauch von „Riding the Sword“ läuft während des Banns nicht weiter, weil nicht geflogen wird.
- **Gleitflug** (falls eingeschaltet): Elytra und Engelsflügel klappen zu und lassen sich während des Banns nicht öffnen.
- Anzeige: ein eigenes Effektsymbol (Feder mit Riss). Das ist die einzige sichtbare Anzeige, die Unruhe bleibt weiterhin verborgen.

## 4. Die Himmelsjäger

| Art | Familie | Ring | Grenze | Verhalten | Wirkung |
|---|---|---|---|---|---|
| **Windreißer** | Greifvögel | 2 | 1 | jagt nur Fliegende, Schwarm 2–3 | Stößt herab, jeder Treffer gibt Flugbann |
| **Sturmfalke** (aus dem Katalog) | Greifvögel | 3 | 1 | wie im Katalog, dazu: | Fliegende in Nestnähe trifft er mit Flugbann |
| **Wolkenrochen** | *Himmelsrochen* (neu) | 3 | 1 | passiv, gleitet hoch über dem Land | Bannfeld von 24 Blöcken um ihn herum, ohne Angriff |
| **Sturmschwinge** | Greifvögel | 4 | 2 | feindlich gegen Fliegende, groß | Verfolgt Fliegende über weite Strecken, Treffer geben 30 Sekunden Flugbann und schleudern zurück |
| **Schwingdrache** (Welle 7b) | Lindwürmer | 4 | 2 | feindlich, groß, nur über Bergen und Badlands | Verfolgt Fliegende, Treffer geben 20 Sekunden Flugbann und Gift. Als einziger Himmelsjäger greift er auch am Boden an ([12-drachen.md](12-drachen.md), Abschnitt 11.3) |

**Der eigene Drache** (Welle 8b) zählt mit Kraft als Flug, im Gleiten wie Elytren. Unter Flugbann gleitet er zu Boden und steigt nicht. Ab der Stufe Alt meiden ihn die Himmelsjäger, Bannfelder wirken weiter ([13-echte-drachen.md](13-echte-drachen.md), Abschnitt 13.3).

**Windreißer**
- Ein schlanker, grauweißer Falke mit sichelförmigen Schwingen. Er kreist nur dort, wo jemand fliegt, und taucht aus großer Höhe auf.
- Am Boden zieht er ab, ohne anzugreifen. Er hat wenig Leben, ist aber schnell und schwer zu treffen.
- Möglichkeit: **Windfeder** für Windfederpfeile, die fast geradeaus fliegen ([07-ausruestung.md](07-ausruestung.md)).

**Wolkenrochen**
- Ein großer, flacher Rochen, der wie eine Wolke über dem Land segelt, nur in großer Höhe (ab etwa Y 140).
- Er greift nie an. In seinem Bannfeld erlischt der Flug, Spieler sinken mit Langsamem Fall zu Boden. Wer unter ihm hindurch will, muss laufen oder ihn vertreiben.
- Möglichkeit: **Wolkenhaut** als Zutat für einen Trank des Langsamen Falls.
- Neue Familie **Himmelsrochen** (*Aerobatidae*) in der Klasse Lurche und Fische. Rochen sind Fische, die sich die Luft erobert haben.

**Sturmschwinge**
- Ein riesiger Greif der äußersten Fremde. Er verfolgt Fliegende auch über Ringgrenzen hinweg, bis sie landen.
- Möglichkeit: **Sturmschwingenfeder**, ein seltener Fund. Aus ihr wird der **Sturmfächer**, der Angreifer zurückwirft ([07-ausruestung.md](07-ausruestung.md)).

Damit wächst die Systematik auf **8 Klassen, 22 Familien und 70 Arten** (Stand von [05-systematik.md](05-systematik.md): 67 Arten, dazu Windreißer, Wolkenrochen und Sturmschwinge).

## 5. Zusammenspiel mit dem Rest

- **Wanderung:** Himmelsjäger wandern wie alle Wesen nach innen, aber nie bis Ring 0.
- **Zurückdrängen:** Kills zählen wie üblich. Wer viel fliegt und die Jäger erlegt, drängt sie zurück.
- **Bestiarium:** normale Einträge mit Zeichnung und Lore. Gesichtet werden sie fast nur, wenn man fliegt.
- **Jahreszeiten:** Sturmschwinge und Windreißer sind im Herbst häufiger (Sturmzeit, Vorstoß +0,3).

## 6. Config (Startwerte)

| Schlüssel | Startwert |
|---|---|
| `flugbann.aktiv` | true |
| `flugbann.gleitflug` | true (Elytra und Engelsflügel einbeziehen) |
| `flugbann.dauerSekunden` | 15 |
| `flugbann.flugzeitSekunden` | 60 (bis 0.3.1 `flugzeitBisJagd`, 20) |
| `flugbann.jagdpauseSekunden` | 300 |
| `flugbann.bodenzeitReset` | 30 Sekunden |
| `flugbann.hoechstensJaeger` | 2 (bis 0.3.1 `capSpieler`, 3) |
| `flugbann.bannfeldRadius` | 24 (seit Welle 3c) |

## 7. Umsetzung (Stand 2026-12-15)

Teil 2e der Welle 2 ist umgesetzt: das System und der **Windreißer**. Die offenen Fragen aus Abschnitt 8 sind mit den Startwerten umgesetzt und lassen sich per Config ändern.

- **Flugzeit:** Einmal pro Sekunde wird geprüft, ob ein Spieler fliegt. In Ring 1 und weiter draußen wächst die Flugzeit, außer an bewohnten Orten. Ab 60 Sekunden Flugzeit wird alle 5 Sekunden gewürfelt, ob Himmelsjäger auftauchen. Die Chance beginnt in Ring 1 bei 5 % und in Ring 4 bei 11 %, steigt um 1 Prozentpunkt je 5 weitere Sekunden Flug und liegt höchstens bei 40 %. Sie gilt voll nur dort, wo der Himmelsjäger nach Wanderung und Front schon zu Hause ist. Am Rand seiner Front ist er entsprechend seltener.
- **Eigener Spawner:** Himmelsjäger sind Wesen mit `"orte": ["himmel"]`. Der normale Spawner und der Hinterhalt des roten Irrlichts nehmen sie nie. Sie erscheinen 20 bis 32 Blöcke vom Spieler entfernt und 6 bis 14 Blöcke höher, und haben den Spieler sofort im Ziel. Zu den normalen Obergrenzen zählen sie nicht. Für Wanderung, Zurückdrängen und Bestiarium zählen sie wie alle Wesen.
- **Effekt Flugbann:** Er schaltet das Attribut `neoforge:creative_flight` ab (Apotheosis). Außerdem beendet er jeden Tick den Kreativflug (NeoOrigins) und klappt Elytra und Engelsflügel zu. Ein Treffer gibt 15 Sekunden Bann und 8 Sekunden Langsamen Fall. Weitere Treffer verlängern den Bann, höchstens auf 60 Sekunden. Eigenes Symbol: eine Feder mit rotem Riss.
- **Windreißer:** Er hat 10 Leben, 3 Schaden und fliegt mit eigener Steuerung, im Sturzflug schneller als ein sprintender Kreativflieger. Er kreist über dem Ziel und stößt herab, nach jedem Stoß steigt er für 2 bis 4 Sekunden wieder auf. Spieler am Boden und über freien Orten greift er nicht an. Ohne Beute kreist er noch 20 Sekunden (so lange wie ein Bann) und zieht dann nach oben ab. Geschossen weicht er mit 40 % Chance aus. Er droppt 0 bis 2 Windfedern, die Verwendung kommt mit den Rezepten. Heimatring 2, Grenze 1, im Herbst Vorstoß +0,3.
- **Befehl:** `/fremde flug` zeigt am eigenen Spieler Flugzeit, Bodenzeit, Ring, ob der Ort frei ist, die Jagdchance und die Himmelsjäger in der Nähe.
- **Tests:** 5 neue GameTests: Daten und Regeln; Flugzeit und Bodenzeit; der Bann gegen Attribut, Flugfähigkeit und Gleitflug; Stoß des Windreißers; eigene Obergrenze. Insgesamt 110 GameTests, alle grün.
- **Vorschau:** `bilder/modelle/windreisser.png`
- **Welle 3c:** Der **Wolkenrochen** ist im Mod. Der Flugbann-Spawner ruft ihn nur für Spieler, die hoch genug fliegen (Y 140 minus Bannfeld-Radius), höchstens einen zugleich, 28 bis 40 Blöcke voraus und mindestens auf Y 140. Sein Bannfeld gibt jeder halben Sekunde einen kurzen Bann von 3 Sekunden und 8 Sekunden Langsamen Fall. Es wird nur aufgefrischt, nie verlängert: Wer das Feld verlässt, kann bald wieder fliegen. Freie Orte schützen auch vor dem Feld. Ein Treffer vertreibt ihn. Der **Sturmfalke** (kein Himmelsjäger, normaler Spawner) trifft Fliegende in Nestnähe mit Flugbann. Festlegungen in [02-wesen.md](02-wesen.md). Testplan: [testplans/fremde-welle3c.md](testplans/fremde-welle3c.md).
- **Welle 4c:** Die **Sturmschwinge** ist im Mod. Sie jagt nur Spieler, die fliegen (wie der Windreißer), und lässt nicht los: Hat sie ein Ziel, verfolgt sie es bis 160 Blöcke weit und auch über Ringgrenzen hinweg, im Sturzflug schneller als ein sprintender Kreativflieger. Ihr Stoß macht 10 Schaden, gibt 30 Sekunden Flugbann (statt 15) und 8 Sekunden Langsamen Fall und schleudert das Ziel gut 2 Blöcke pro Tick von ihr weg und etwas nach oben. Danach steigt sie 3 bis 5 Sekunden auf und kreist, bevor sie wieder herabstößt. Landet die Beute oder fliegt sie über einen freien Ort (Ring 0, bewohnte Orte), greift sie nicht an, sondern kreist 10 Sekunden darüber. Hebt die Beute in der Zeit wieder ab, geht die Jagd weiter, sonst zieht sie ab. Spieler am Boden greift sie nie an, auch nicht, wenn sie getroffen wird. 80 Leben, Rüstung 6, wenig Rückstoß. Drops: Sturmschwingenfeder (25 %, nur wenn ein Spieler sie tötet, Plünderung erhöht die Chance), 1 bis 3 Windfedern, 2 bis 5 Federn. Heimatring 4, Grenze 2, im Herbst Vorstoß +0,3, einzeln, Spawngewicht 5 (Windreißer 10, bis 0.7.0 war es 8). Elite: Donnerschwinge. Sie kommt wie die anderen Himmelsjäger über den Flugbann-Spawner und zählt zu dessen Obergrenze. Testplan: [testplans/fremde-welle4c.md](testplans/fremde-welle4c.md).
- **Welle 4d:** Der **Himmelssegen** des Sternenrochens ist die einzige Ausnahme vom Flugbann: Einen Spieltag lang beachten Himmelsjäger den Gesegneten nicht, Bannfelder wirken nicht auf ihn, und Stürze tun ihm nichts. Das bleibt so (User, 2026-12-19, [03-bestiarium.md](03-bestiarium.md), Abschnitt 5d.5). Testplan: [testplans/fremde-welle4d.md](testplans/fremde-welle4d.md).
- **Nicht im Testserver prüfbar:** wie sich der Bann mit Apotheosis und NeoOrigins verträgt. Im Pack zu testen sind der Trank des Fliegens, ein Charm mit Fliegen und Sword Immortal mit Schwert in der Hand. Testplan: [testplans/fremde-flugbann.md](testplans/fremde-flugbann.md).

## 9. Rückmeldung vom 27.12.2026 (Version 0.3.2)

Alle Zahlen sind Startwerte.

- **Seltener:** Flugzeit 60 statt 20 Sekunden, etwa ein Drittel der Chance je Versuch, höchstens 2 statt 3 Jäger, nach jeder Jagd 5 Minuten Pause. Die beiden geänderten Einstellungen haben neue Namen, weil vorhandene Config-Dateien sonst die alten Werte behalten.
- **Höhlen sind sicher:** Wer unter der Erde fliegt, sammelt keine Flugzeit, ist keine Beute und wird von keinem Bannfeld getroffen. Als unter der Erde gilt ein Ort mit weniger als 8 Himmelslicht, unabhängig von der Tageszeit. Jäger, deren Beute in eine Höhle flieht, kreisen über der Oberfläche und ziehen dann ab.
- **Sichere Landung:** Trifft ein Himmelsjäger oder ein echter Drache einen Fliegenden (auch auf dem eigenen Drachen), gilt bis zur Landung eine Aufsicht. Gerät er im Fallen unter die Erde oder in ein enges Loch ab 6 Blöcken Tiefe, steht er stattdessen daneben an der Oberfläche. Wer schon in der Höhle getroffen wurde oder selbst weiterfliegt, bleibt, wo er ist.
- **Schwingdrache (0.10.0, Entscheidung des Users vom 2026-12-29):** Er packt und trägt weiterhin, solange niemand dabei in Höhlen rutscht. Dafür gilt:
  - In Schluchten, Schächten und Höhleneingängen packt er nicht zu, dort sticht er nur.
  - Die Aufsicht beginnt schon beim Zupacken und merkt sich den Ort des Griffs. Ist oben kein freier Platz, geht es dorthin zurück. Unter der Erde endet sie nicht mehr, nur weil jemand dort schon liegt, sondern versucht es bis zu einer Minute lang weiter.
  - Wer sich im Griff oder im Fallen abmeldet, steht danach am Ort des Griffs.
- **Lücke geschlossen (0.7.0, Rückmeldung vom 29.12.2026):** Packte der Schwingdrache jemanden am Boden und ließ ihn fallen, hielt der Server ihn noch für stehend, und die Aufsicht endete, bevor er fiel. Auch wer am Boden getroffen und in ein Loch gestoßen wurde, war nicht beaufsichtigt. Beides zählt jetzt. Außerdem gelten weite Schächte als Loch (ab 10 Blöcken Tiefe, ringsum Wände in 16 Blöcken), in die Himmelslicht bis zum Grund fällt. Wer nach dem Treffer eine Dreiviertelsekunde lang sicher steht, bestimmt seinen Weg wieder selbst.
- **Absteigen vom eigenen Drachen:** Der Reiter wird nicht mehr in Gestein abgesetzt.

## 10. Greifenhorste (27.12.2026, Version 0.4.0)

Auftrag des Users: Die Vögel sollen Nester haben und sie verteidigen, dafür dürfen sie wieder öfter vorkommen. Dieser Abschnitt geht den Abschnitten 2, 4 und 7 vor. Alle Zahlen sind Startwerte.

- **Nest statt Zufall:** Windreißer, Sturmschwinge und Schwingdrache erscheinen nicht mehr aus der Flugzeit. Aus ihr kommt nur noch der Wolkenrochen. Der Schwingdrache behält sein eigenes Nest.
- **Entstehen:** Alle 10 Sekunden je Spieler ein Versuch mit 15 % Chance (bis 0.7.1 waren es 35 %), am Rand der Front seltener. Der Horst entsteht 56 bis 112 Blöcke entfernt auf dem höchsten von 14 zufälligen Plätzen, auch auf Baumkronen. Nie im Heimatland, an bewohnten Orten oder näher als 48 Blöcke an einem Spieler. Höchstens 3 Horste in 128 Blöcken, untereinander mindestens 72 Blöcke Abstand.

| | Windreißer | Sturmschwinge |
|---|---|---|
| Vögel je Horst | 2 bis 3 | 1 |
| Revier gegen Fliegende | 40 Blöcke, auch nach oben | 60 Blöcke |
| Revier gegen Fußgänger | 9 Blöcke | 14 Blöcke |

- **Pause** (seit 0.8.0, User: weniger schnell nachspawnen): Stirbt ein Vogel oder wird ein Horst zerstört, entsteht 20 Minuten lang im Umkreis von 128 Blöcken kein neuer. Der Horst selbst bekommt nie neue Vögel. Ein Neustart des Servers hebt die Pause auf.
- **Loslassen:** Sie setzen bis zum Eineinhalbfachen des Reviers nach und kehren dann zum Horst zurück.
- **Zorn:** Wer das Nest abbaut, wird 30 Sekunden lang verfolgt, höchstens 128 Blöcke vom Horst. Wer einen Vogel angreift, ebenso. Seit 0.7.1 zählen die 30 Sekunden ab dem letzten Treffer. Unter der Erde ist man sicher, an bewohnten Orten seit 0.7.1 nur noch, wer nicht angegriffen hat.
- **Beute des Nests:** 3 bis 6 Stöcke, 1 bis 3 Windfedern, bei der Sturmschwinge mit 25 % Chance eine Sturmschwingenfeder.
- **Verlassene Nester** zerfallen, wenn niemand in der Nähe ist.
- **Befehl:** `/fremde greifenhorst windreisser` oder `sturmschwinge`
- **Config:** `flugbann.horstChanceJeVersuch` (0,15), `flugbann.horstPauseMinuten` (20), `flugbann.horsteProSpieler` (3)

## 11. Abdrehen und Vergessen (29.12.2026, Version 0.7.1)

Auftrag des Users: Die Jäger sollen nach einem Treffer abdrehen und den Spieler vergessen, wenn er nicht mehr fliegt. Dafür fällt der Langsame Fall weg. Es geht vor allem um die Sturmschwinge, der Windreißer verhält sich gleich. Dieser Abschnitt geht den Abschnitten 1, 4, 7 und 10 vor. Alle Zahlen sind Startwerte.

- **Nach einem Treffer** ist die Jagd vorbei. Der Vogel kehrt zum Horst zurück und lässt den Getroffenen 30 Sekunden lang in Ruhe. Ohne Horst zieht er ganz ab.
- **Wer landet,** ist sofort vergessen. Das Kreisen über dem Gelandeten (10 Sekunden) gibt es nicht mehr.
- **Wer den Vogel angreift oder das Nest zerstört, hat einen Kampf** (User): Dann dreht er nicht ab, auch nicht nach einem Treffer oder wenn der Spieler landet. Der Kampf endet, wenn 30 Sekunden lang keiner den anderen trifft, der Spieler mehr als 128 Blöcke vom Horst entfernt ist oder unter der Erde steht. Bewohnte Orte und das Heimatland schützen den Angreifer nicht, alle anderen dort bleiben verschont. Ein Pfeil, dem der Windreißer ausweicht, zählt auch als Angriff.
- **Seltener:** Spawngewicht der Sturmschwinge 5 statt 8 (Windreißer 10). Ihr Anteil an neuen Horsten sinkt von 44 % auf 33 %, wo beide vorkommen.
- **Kein Langsamer Fall mehr** durch den Flugbann, bei keinem Wesen: Windreißer, Sturmschwinge, Schwingdrache, Sturmfalke, Bannfeld des Wolkenrochens, Fallwinde des Luftdrachen. Man stürzt und nimmt Fallschaden. Die Landungsaufsicht (Abschnitt 9) gilt weiter, niemand landet in einer Höhle.
- **Unverändert:** Zu Fuß dicht am Horst (9 und 14 Blöcke) verteidigen sie ihn. Schwingdrache und Sturmfalke jagen wie bisher.
- Testplan: [testplans/fremde-0.7.1.md](testplans/fremde-0.7.1.md).

## 8. Offene Fragen

1. Soll auch **Gleitflug** (Elytra, Engelsflügel) gebannt werden oder nur Kreativflug? Umgesetzt ist der Startwert: ja. Mit `flugbann.gleitflug = false` gilt nur Kreativflug. Bestätigt (User, 2026-12-19).
2. Passt es, dass Ring 0 und bewohnte Orte frei bleiben? Umgesetzt ist der Startwert: ja. Bestätigt (User, 2026-12-19).
3. ~~Welche Quellen für Kreativflug gibt es?~~ Geklärt (User 2026-12-15): Apotheosis (Charms und Tränke) und NeoOrigins (Sword Immortal). Beide sind in Abschnitt 1 eingetragen.
