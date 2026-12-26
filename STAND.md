# Wesen der Fremde – Stand 26.12.2026

| | |
|---|---|
| Version | 0.2.0, Mod-ID `fremde` |
| Spiel | Minecraft 1.21.1, NeoForge 21.1.268, Java 21 |
| Pflicht | GeckoLib ab 4.9 |
| Freiwillig angebunden | Kataklysmen ab 0.2, Ecliptic Seasons, MineColonies, Brewery und Herbal Brews (Let's Do) und weitere, siehe `11-kompatibilitaet.md` |
| Umfang | 161 Arten in 39 Familien |
| Letzte Änderung am Mod | 26.12.2026 |
| Automatische Tests | alle grün: zwei volle Läufe mit je 544 Tests, mit den echten Mod-Jars 555 und 11 Tests |
| Im Spiel geprüft | zwei Rückmeldungen am 23.12.2026, umgesetzt in 0.1.1 und 0.1.2, Nachtests offen (`testplans/fremde-rueckmeldung.md`, `fremde-rueckmeldung-2.md`) |

## Neu in 0.2.0 (Kataklysmen)

- **Getriebene:** Arten, die zum laufenden Kataklysmus passen, kommen weiter Richtung Spawn, sind schneller und stärker, und ihre Treffer frieren, brennen, stoßen, bremsen oder verdunkeln.
- **Alle übrigen** verkriechen sich unter Dächer und jagen nicht, bis es vorbei ist.
- Bewohnte Orte bleiben außen vor. Werte und Regeln: `04-kataklysmen.md`, Testplan: `testplans/fremde-kataklysmen.md`.

## Neu in 0.1.4 (Unruhe durch Taten, schnellere Wanderung)

- **Unruhe:** Sie steigt nur noch durch Kämpfe gegen Wesen der Fremde und wenig durch Abbauen in der Wildnis, weiter außen stärker. Im Heimatland und an bewohnten Orten steigt sie dadurch nie. Nur ein bestohlener Drache bringt sie dem Dieb nach Hause. Sie klingt mit 3 statt 12 Spieltagen Halbwertszeit ab (`01`, Abschnitt 7). Testplan: `testplans/fremde-unruhe.md`.
- **Wanderung:** Alle Wanderzeiten sind auf ein Viertel verkürzt. Der Moosbock erreicht das Heimatland an Spieltag 7, der Dornling an Tag 25, der Frostwolf an Tag 60, der Riese an Tag 200.
- Die Kill-Schwellen fürs Zurückdrängen sind unverändert. Ein zurückgedrängtes Wesen kommt deshalb viermal so schnell wieder.

- **Zuhause ist kein Freifahrtschein:** Bestohlene Drachen, verletzte Fremdfürsten, der König in Gelb und beraubte Schwingdrachen verfolgen den Verursacher auch an bewohnte Orte, und nur ihn (`01`, Abschnitt 10a). Testplan: `testplans/fremde-kein-freifahrtschein.md`.

## Neu in 0.1.3 (Heimatland frei)

- Im Heimatland (Ring 0) kommt ein Wesen erst vor, wenn es dorthin gewandert ist, frühestens der Moosbock. Vorher kamen Arten aus Ring 1 von Anfang an mit voller Spawnrate, im Winter und Herbst noch mehr (`01`, Abschnitt 5). Testplan: `testplans/fremde-heimatland.md`.
- Der Hinterhalt des roten Irrlichts ruft im Heimatland nur Arten, die schon dort sind.

## Neu in 0.1.2 (zweite Rückmeldung)

- König in Gelb: zweiter Akt nahezu unleserlich, der Chat sagt jetzt, warum er nicht kommt, stärkstes Wesen des Mods, neuer Kampf mit Regieanweisungen, er geht am Ende, statt zu sterben (`08`, Abschnitt 5.6). Testbefehle `/fremde koenig` und `/fremde koenig ruf`.
- Drachen: ab Erwachsen gut 20 % größer, neue Flügelhaltung am Boden, abwechslungsreiche Regungen, Kamera weiter weg, Biss mit der linken Maustaste (`13`, Abschnitt 20).
- Vögel und Eulen bleiben unter Dächern und in Höhlen nicht mehr in der Luft hängen und erreichen ihren Sitzplatz.

## Neu in 0.1.1 (nach dem ersten Spieltest)

- Vögel und Eulen fliegen richtig und sitzen bevorzugt erhöht, Falter bleiben in der Luft.
- Die Wesen jagen, bekämpfen und besuchen einander (`02-wesen.md`, Abschnitt 1.6). Einstellbar über Entity-Tags, abschaltbar in der Config.
- Neue Modelle: Irrlicht, Elfentanz, Rindenhüter, Kristallhäuter. Überarbeitet: Fee, Nebelkröte, Unkenkönig, Klabautermann, Weidenmutter, Bewegungen von Moosbock und Glutwurm.
- Drachenherz abgeschwächt, der Fahle Gast gibt die Einladung immer, die Glockenweberin überlebt an Land.

## Neu seit dem Paket vom 22.12.2026 (Stand Welle 7b)

| Welle | Inhalt | Testplan |
|---|---|---|
| 7c | Drachenhort, Hortwächter, Drachenei, Drachenblut und Drachenherz | `fremde-welle7c.md` |
| Basilisk | Basilisk und Spiegelschild | `fremde-basilisk.md` |
| 8a | Feuerdrache (früher Hortdrache) und Erddrache in den Stufen Jung, Erwachsen, Alt, Uralt | `fremde-welle8a.md` |
| 8b | eigener Drache: Ei ausbrüten oder Jungdrachen bezwingen, wachsen, reiten, fliegen | `fremde-welle8b.md` |
| 8c | Wasserdrache und Luftdrache | `fremde-welle8c.md` |
| 8d | Lichtdrache, Schattendrache und Kreis der Elemente | `fremde-welle8d.md` |
| Formen | jedes Element mit eigener Grundform, größere Flügel, Erddrache ohne Flügel | `fremde-drachenformen.md` |
| 8e | Schwingdrache, Lindwurm und Wyrm zum Reiten, Rüstungen für alle Elemente | `fremde-welle8e.md` |
| 8f | Heilige Drachen mit Heiligtum | `fremde-welle8f.md` |
| 8g | Erstgeborene als Endgegner, Drachenaltar, Urschuppen | `fremde-welle8g.md` |

Damit ist das Drachenkonzept (`13-echte-drachen.md`) vollständig gebaut. Der ganze Verlauf steht in `mod/NOTIZEN.md`.

## Offen

- Spieltests der Wellen 7a bis 8g. Fluggefühl, Kampfdauer und Schwierigkeit zeigen nur sie. Alle Zahlen sind Startwerte.
- 0.2.0: Die Anbindung an den Mod Kataklysmen ist umgesetzt (04, Abschnitte 2 bis 4), aber noch nicht im Spiel geprüft.

Noch zu entscheiden:

1. Soll der Wasserdrache weiter fliegen?
2. Soll ein bezwungener Drache bis Alt wachsen (so ist es jetzt) oder nur bis Erwachsen?
3. Sollen Drachenverwandte endgültig sterben (so ist es jetzt) oder zurückkehren?
4. Soll man beim Tauchen mit dem Wyrm weiter nichts sehen?
5. Soll der eigene Heilige Drache etwas Besonderes können?
6. Ist der Preis von drei Drachenherzen für einen Erstgeborenen richtig?
7. Passen die Namen „Erstgeboren“ und „Drachenverwandte“?

## Weiterarbeiten

- Zuerst `CLAUDE.md` lesen, dann `README.md` (Übersicht aller Dokumente).
- **Pfad anpassen:** In `mod/gradle.properties` zeigt `modpack_mods` fest auf den `mods`-Ordner eines bestimmten Rechners. Gegen diese Jars wird kompiliert.
- Liegt Java 21 nicht unter `~/scoop/apps/temurin21-jdk/current`, `JAVA_HOME_21` setzen.
- Bauen und testen in `mod/`: `bash werkzeuge/test.sh`, nur kompilieren: `bash werkzeuge/test.sh kompilieren`
- **Vor dem ersten Einsatz:** Der erste Start einer Welt mit dem Mod setzt dort Spieltag 0. Ab da läuft die Wanderung der Wesen.
- Vorschaubilder fehlen in diesem Paket absichtlich. Bildverweise in den Dokumenten laufen deshalb ins Leere. Die Texturen des Mods sind vollständig dabei.
