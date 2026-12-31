# Wesen der Fremde – Welle 10b: Nether, Ring 3 und 4 (Stand 2026-12-30)

Grundlage ist [14-dimensionen.md](14-dimensionen.md), Abschnitt 3 (vom User angenommen), und die fertige Welle 10a ([15-welle10a-nether.md](15-welle10a-nether.md)). Alle Zahlen sind **Startwerte**. Die drei Fragen aus Abschnitt 8 sind vorerst nach Vorschlag gebaut.

## 1. Umfang

**Zielversion 0.12.0.** Danach ist der Nether fertig.

| Schritt | Inhalt | Stand |
|---|---|---|
| 1 | **Tiefe Glut:** Glutrochen, Säulengänger, neuer Spawnort Lavasee, zwei Materialien | **Gebaut am 2026-12-30** |
| 2 | **Verdammnis:** Versunkener, Namenloser, zwei Materialien, zwei Eliten | **Gebaut am 2026-12-30** |
| 3 | **Erlösen** mit Seelenbalsam | **Gebaut am 2026-12-30** |
| 4 | **Sündenbock:** Arena, fünf Lasten, zwei Enden, Beute | **Gebaut am 2026-12-30** |
| 5 | Doku, Testplan, voller Lauf. Die Belohnungen für vollständige Familien (05, Abschnitt 4) gelten ohne Zutun auch für die Verfluchten | **Fertig am 2026-12-30**, im Spiel noch nicht geprüft |

Die Arten aus 10a bleiben in den äußeren Ringen, dort aber seltener als die neuen.

## 2. Die Arten

| Art | Ring | Verhalten | Ort | Gruppe | Gewicht | Leben | Schaden | Tempo | Größe (B × H) |
|---|---|---|---|---|---|---|---|---|---|
| **Glutrochen** | 3 | passiv, groß | nur im Lavasee | 1–2 | 8 | 40 | – | 0,18 Blöcke je Tick | 2,6 × 0,9 |
| **Säulengänger** | 3 | neutral, groß | Basaltdeltas | 1 | 6 | 90, Rüstung 12 | 12 | 0,16 | 1,5 × 4,2 |
| **Versunkener** | 4 | feindlich, groß | alle, nur natürlicher Boden | 1 | 5 | 110, Rüstung 6 | 13 | 0,12 | 2,2 × 2,4 |
| **Namenloser** | 4 | feindlich | alle | 1 | 5 | 34 | 6 | 0,28 | 0,6 × 2,0 |

### 2.1 Glutrochen

*Herkunft: Wolkenrochen.* Breit und flach, die Oberseite wie erkaltende Lava, in den Rissen glüht es. Er gleitet halb eingetaucht über den See.

- **Alltag:** Zieht große Bögen, weicht dem Ufer aus und springt ab und zu aus der Lava.
- **Mitreisen:** Mit Feuerschutz und leerer Hand steigt man auf. Er schwimmt, wohin er will. Eine **Magmacreme** überzeugt ihn, eine Minute lang dorthin zu schwimmen, wohin man blickt.
- **Fair:** Wer auf ihm sitzt, verbrennt nicht. Läuft der Feuerschutz ab, bringt er einen ans nächste Ufer. Beim Absteigen sucht er festen Boden in der Nähe.
- **Wer ihn schlägt:** Er taucht ab. Schlägt ihn sein Reiter, wirft er ihn ab.
- **Material:** Für die Magmacreme streift er eine **Gluthaut** ab, höchstens alle 10 Minuten. Man muss ihn also nicht töten.

### 2.2 Säulengänger

*Herkunft: Steinschild.* Steht er, ist er eine Basaltsäule unter vielen. Geht er, tragen ihn drei Säulenbeine.

- **Alltag:** Steht minutenlang still, dann zieht er ein Stück weiter und stellt sich wieder zu den Säulen.
- **Erkennen:** Alle paar Sekunden rieselt etwas Staub, und in der Säule glimmt eine Fuge.
- **Basalt abbauen:** Beim dritten Block in seiner Nähe hat er genug, erhebt sich und geht. Er greift nur an, wen er für einen Angreifer hält.
- **Kampf:** Er stampft mit Ansage, 12 Schaden im Umkreis von 3,5 Blöcken. **Spitzhacken** treffen voll, alles andere nur zur Hälfte.
- **Beute:** 1–2 **Basaltkern**, 3–6 Basalt.

### Beim Bau festgelegt (Startwerte)

- **Glutrochen:** Trägt bis zu zwei Reiter, mit Reitern 0,27 Blöcke je Tick. Unter 10 Sekunden Feuerschutz sucht er das Ufer, höchstens 48 Blöcke weit und immer auf geradem Weg. Schützt vor Lava und Feuer, nicht vor Feuerbällen. Wer ihm die Creme von Land aus gibt, bekommt nur die Haut.
- **Lavasee:** mindestens 2 Blöcke tief, 3 Blöcke Luft darüber und in jeder Himmelsrichtung 6 Blöcke Lava. Gesucht wird er nur, wo der Spawner keinen Boden findet, die übrigen Arten verlieren also keinen Platz.
- **Säulengänger:** Steht 2 bis 5 Minuten, geht 20 bis 45 Sekunden. Zum Stampfen holt er 0,8 Sekunden aus, danach vergehen mindestens 3 Sekunden. Solange er steht, ist er fest wie ein Block.

### 2.3 Versunkener

*Herkunft: Riese.* Steckt bis zur Brust im Boden und zieht sich mit den Armen voran.

- **Lauern:** Ohne Ziel sinkt er ein, bis nur Schädel und Felsen herausragen.
- **Angriff:** Weiter Armhieb, 4,5 Blöcke. Schlägt er vorbei, stecken die Hände 2 Sekunden fest, und er nimmt doppelten Schaden.
- **Entkommen:** Er ist langsam und verlässt natürlichen Boden nie. Wer weiter als 4,5 Blöcke auf Gebautem steht, ist sicher.
- **Beute:** 1–2 **Schwarzglut**. **Elite.**

### 2.4 Namenloser

*Herkunft: unbekannt.* Eine Gestalt ohne Gesicht, die alles vergessen hat.

- **Stimmen:** Schaf, Dorfbewohner oder ein Mitspieler, der Schaden nimmt. Die letzte nur, wenn wirklich jemand anderes auf dem Server ist, sonst wäre sie sofort durchschaut.
- **Angriff:** Schleicht sich von hinten an. Jeder Treffer nimmt etwas Erfahrung, die er beim Tod wieder hergibt.
- **Ein Name:** Gibt man ihm ein beschriftetes **Namensschild**, erinnert er sich, verneigt sich und geht. Alles Genommene bleibt liegen.
- **Beute:** 0–1 **Geliehene Stimme**. **Elite.**

## 3. Materialien

| Material | Daraus wird | Wirkung |
|---|---|---|
| **Gluthaut** | **Glutsalbe** (Gluthaut, Magmacreme, Schüssel) | 3 Minuten Feuerschutz ohne Braustand |
| **Basaltkern** | **Säulenherz** (Basaltkern, 2 Ketten), Talisman oder Nebenhand | Wer schleicht, wird nicht zurückgestoßen |
| **Schwarzglut** | **Rettungsanker** (Schwarzglut, 2 Kettenglieder, Eisen) | Wer in Lava fällt, wird einmal auf den letzten festen Boden zurückgezogen. Danach ist er verbraucht |
| **Geliehene Stimme** | **Stimmenglas** (Stimme, Glasflasche), Block | Merkt sich den Ruf eines Tieres und gibt ihn auf Klick oder Redstone wieder. Deko für zu Hause |

## 4. Erlösen

- **Seelenbalsam:** Bußstein, Pechfeder, Honigflasche und Glowstonestaub ergeben 2 Stück.
- **Anwenden:** Das Wesen auf höchstens die Hälfte seiner Leben bringen, dann den Balsam geben. Eine Minute lang zittert es und greift niemanden an, dann ist es erlöst.

| Verfluchter | Wird zu |
|---|---|
| Rußbock, Schlackenkröte, Pechkrähe, Rauchfalter | Moosbock, Nebelkröte, Aschkrähe, Glutfalter: zahm heißt hier, sie fliehen nicht vor dem Retter, wehren sich nicht und verschwinden nie |
| Kettenhund | Frostwolf, der dem Retter gehört |
| Glutrochen, Säulengänger, Klagewurz, Versunkener, Büßer, Namenloser | Sie verneigen sich, soweit sie es können, und gehen. Zurück bleibt ihr Material |

Eliten lassen sich ebenso erlösen. Im Bestiarium zählt es wie Zähmen. Erlöste tragen eine kleine Rußspur im Fell.

### Beim Bau festgelegt (Startwerte)

- **Versunkener:** Er gräbt sich ab 9 Blöcken hervor und sinkt nach 10 Sekunden ohne Ziel wieder ein. Der Hieb kündigt sich 18 Ticks lang an, in den letzten 7 dreht er sich nicht mehr mit. Wer auf gebautem Boden steht, den gibt er nach 5 Sekunden auf, außer er wurde von ihm geschlagen. An bewohnten Orten erwacht er nicht.
- **Namenloser:** Er bleibt stehen, solange man hinsieht. Unter 5 Blöcken oder nach 10 Sekunden Anstarren hält ihn das nicht mehr auf. Je Griff nimmt er 8 bis 12 Erfahrungspunkte. Mit fremder Erfahrung verschwindet er nicht von selbst.
- **Eliten:** Versunkener Hüne und Vielstimmiger.
- **Rettungsanker:** Er muss nur im Inventar liegen. Er merkt sich die letzten vier sicheren Stellen, danach schützen 5 Sekunden vor Feuer. Mit Feuerschutz ist man absichtlich in der Lava, dann hält er still.
- **Stimmenglas:** Es nimmt jedes Wesen mit Ruf auf, auch aus anderen Mods, und behält ihn beim Abbauen.
- **Erlösen:** In der Minute nimmt das Wesen keinen Schaden. Wird der Ort entladen, geht es danach weiter. Die Tiere sind danach 5 Minuten feuerfest, damit man sie aus dem Nether bringen kann. Die Aschkrähe gehört wie der Frostwolf dem Retter. Eigene Namen bleiben, die von Eliten nicht.
- **Ohne Verneigung:** Glutrochen, Säulengänger, Klagewurz und Versunkener gehen ohne Geste. Büßer knien, Namenlose verneigen sich.

## 5. Sündenbock

- **Ort:** ein eckiger, eingestürzter Bruch in der Verdammnis mit **drei Ebenen**, Rampen und Brücken dazwischen, Pfeilern als Deckung und einer Sichtachse vom Eingang auf den angeketteten Bock. Im Konzept stand „Rund“. Das passt nicht zu deinem Wunsch, keine Kreise mehr als Arena zu bauen.
- **Wecken:** Er schläft, bis jemand einen Bußstein in die Schale vor ihm legt. Vorher ist er kein Ziel.
- **Fünf Lasten.** Jede gibt ihm eine Fähigkeit und nutzt die Ebenen. Solange er alle trägt, nimmt er nur 10 % Schaden, mit jeder abgenommenen Last mehr.

| Last | Fähigkeit des Bocks | Wer sie ihm abnimmt |
|---|---|---|
| **Zorn** | Rammstoß über eine ganze Ebene | nimmt 25 % mehr Schaden |
| **Gier** | zieht alles auf seine Ebene herunter | kann nicht essen oder trinken |
| **Trägheit** | Ketten, die Wege versperren | kann nicht rennen |
| **Neid** | wiederholt den letzten Angriff eines Spielers | macht 25 % weniger Schaden |
| **Hochmut** | springt auf die oberste Ebene und wirft Glut hinunter | kann nicht springen |

- **Abnehmen:** Jede Last hängt nach dem passenden Angriff kurz sichtbar an ihm. Wer dann mit leerer Hand hingeht, trägt sie bis zum Ende des Kampfes. Man kann sie an der Schale weitergeben.
- **Allein** reichen drei der fünf Lasten, bei mehreren verteilt sich die Last.
- **Zwei Enden:** erschlagen oder mit einem Seelenbalsam erlösen. Beides zählt als Sieg.
- **Regeln** wie bei den anderen Bossen des Mods, dazu Ansage, Schlag und Pause bei jedem Angriff.

### Beim Bau festgelegt (Startwerte)

- **Werte:** 420 Leben, 14 Schaden, 8 Rüstung, 2,3 × 3,1 Blöcke. Bossregeln zu 70 % (02, Abschnitt 1.8).
- **Schutz durch Lasten:** Mit 5, 4, 3, 2, 1 und 0 Lasten dringen 10, 30, 60, 100, 115 und 130 % des Schadens durch. Mit weniger Lasten läuft er schneller.
- **Last nehmen:** Sie hängt 7 Sekunden herab. In der Schale bleibt sie 15 Sekunden liegen, dann kehrt sie zu ihm zurück. Wer 5 Sekunden außerhalb des Bruchs ist oder stirbt, verliert seine Lasten an ihn.
- **Zorn:** Rammt er eine Wand, ist er betäubt, und die Last hängt sofort herab.
- **Knien:** Bei 15 % Leben bricht er für 15 Sekunden in die Knie, die ersten 2 davon ist er unverwundbar. In dieser Zeit entscheidet die Gruppe: erschlagen oder Seelenbalsam. Tut niemand etwas, steht er mit 35 % wieder auf.
- **Beute:** Erschlagen gibt den Hornhelm, 2–4 Schwarzglut und 1–2 Bußsteine. Erlöst gibt er die Sühneglocke, 1–2 Seelenbalsam und 1–2 Schwarzglut.
- **Verlassen:** Ist 30 Sekunden lang niemand da, legt er sich mit allen Lasten und vollem Leben wieder schlafen.
- **Unerreichbar:** Er läuft auf jede Ebene. Findet er 2,5 Sekunden keinen Weg, springt er hinterher oder wirft Glut.
- **Bruch:** 41 × 49 Blöcke, Ebenen auf 0, 6 und 12, fünf Rampen, zwei Brücken. Nur in der Verdammnis, mindestens 8 Chunks von Festungen und Bastionen entfernt, nicht im Basaltdelta. Im Bruch spawnt nichts, und die Schale ist unzerstörbar.
- **Finden:** Rechtsklick mit einem Bußstein in der Verdammnis zeigt Richtung und Entfernung des nächsten Bruchs.

## 6. Prüfen

Automatisch wie in 10a, dazu diese Zusagen: Wer auf dem Glutrochen sitzt, verbrennt nicht, und er bringt einen ans Ufer. Der Versunkene verlässt natürlichen Boden nie. Erlöste verschwinden nicht. **Gemessen** in einem echt erzeugten Nether: Je Anlauf trifft der Spawner in 7 % (Karmesinwald) bis 33 % (Basaltdeltas) der Fälle einen Lavasee. Einen Platz an Land findet er weiter in 91 bis 99 % der Fälle.

**Der Bruch, gemessen in einem echt erzeugten Nether:** In der Verdammnis steht an 10 von 31 möglichen Plätzen einer, in den Ringen 1 bis 3 keiner. Von der Mitte des Rings sind es im Schnitt 440 Blöcke bis zum nächsten. Zwölf Brüche wurden erzeugt und angesehen: keine Lava darin, zehn Eingänge zu Fuß erreichbar (zwei davon um ein kleines Hindernis herum). Bei zweien hatte eine Höhle den Weg davor durchschnitten, das lässt sich beim Erzeugen nicht vorhersehen.

## 7. Risiken

1. **Reiten in Lava:** Klient und Server müssen einig sein, wo man sitzt. Deshalb steuert nur der Server.
2. **Tarnung:** Jade zeigt den Namen des Säulengängers an, sobald man ihn ansieht. Das lässt sich in Jade je Wesen ausblenden.
3. **Arena:** Ein großer Bau in der Verdammnis darf keine Festung zerschneiden. Er bekommt einen eigenen Mindestabstand.

## 8. Fragen, gebaut nach Vorschlag

Der User hat dazu noch nichts gesagt. Alle drei lassen sich leicht ändern.

| Nr. | Frage | So gebaut |
|---|---|---|
| 1 | Woher kommt die Beute des Sündenbocks, und wie stark darf sie sein? | Zwei Stücke je Ende, keine stärkere Waffe: erschlagen gibt einen Hornhelm, der Rammstöße abfängt, erlösen eine Glocke, die Verfluchte beruhigt |
| 2 | Sollen die Lasten nach dem Kampf sofort weg sein? | Ja, auch nach einer Niederlage |
| 3 | Reicht ein Sündenbock je Bruch, oder kehrt er wieder? | Er kehrt nach 7 Spieltagen zurück, wenn man wieder einen Bußstein gibt |
