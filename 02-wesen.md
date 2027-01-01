# Wesen der Fremde – Wesen-Katalog (Stand 2026-12-15)

Katalog aller Wesen und Fremdfürsten zum Start. Der Katalog ist entschieden: 32 Wesen und 4 Fremdfürsten. Seit 2026-12-15 gehört jedes Wesen zu einer Familie. Die Zuordnung, 14 neue Arten und Schärfungen am Aussehen (Sandläufer, Moorgänger, Wanderer der Weite) stehen in [05-systematik.md](05-systematik.md). Die Systeme dahinter (Front, Vorstoß, Unruhe, Zivilisation, Zurückdrängen) stehen in [01-grundlagen.md](01-grundlagen.md). Die Kataklysmen-Verstärkung steht in [04-kataklysmen.md](04-kataklysmen.md).

**Hinweise für die Umsetzung**
- Alle Zahlen (Wanderzeit, Vorstoß, Rudelgröße, Gewicht, Kampfwerte) sind **Startwerte** und gehören ins Datapack.
- Modelle, Texturen, Animationen und Sounds erstellt Claude (Vorgehen siehe [01-grundlagen.md](01-grundlagen.md), Abschnitt 17). Umgesetzt wird in Wellen von innen nach außen, beginnend mit Ring 1 (Abschnitt 18 dort).
- Kampfwerte (Leben, Schaden, Rüstung) sind hier nicht festgelegt. Sie werden pro Wesen beim Testen abgestimmt. Bis dahin gilt die Orientierung aus Abschnitt 1.4.
- Rezepte und Wirkungen der Gegenstände stehen in [07-ausruestung.md](07-ausruestung.md). Hier steht nur, wofür ein Gegenstand gedacht ist.

## 1. Gemeinsame Regeln

### 1.1 Verhalten und Typ

**Verhalten** bestimmt, wie ein Wesen auf Spieler reagiert:

| Verhalten | Bedeutung |
|---|---|
| feindlich | Greift Spieler an |
| neutral | Greift nur an, wenn es gereizt wird (Angriff, Nähe zum Nest oder Revier, Regelverstoß wie Bäumefällen) |
| passiv | Greift nie an, flieht |

**Typ** bestimmt die Kill-Schwelle fürs Zurückdrängen ([01-grundlagen.md](01-grundlagen.md), Abschnitt 9):

| Typ | Schwelle feindlich | Schwelle neutral und passiv |
|---|---|---|
| Rudel/Schwarm | 60 | 120 |
| Einzel | 30 | 60 |
| Groß | 8 | 16 |
| Fürst | – (Fürsten wandern nicht) | – |

### 1.2 Keine Blockveränderungen

Wesen verändern grundsätzlich keine Blöcke: Sie zerstören nichts, graben nicht und setzen nichts. Es gibt diese Ausnahmen. Bis auf Aschkrähen und Gnom kommen sie nie an Orten mit Zivilisation vor:
- **Glutfalter:** kurzlebiges Glutfeuer auf Gras, das sich nicht ausbreitet und nach wenigen Sekunden erlischt (eigener Block, kein Vanilla-Feuer).
- **Rindenhüter (besänftigt):** pflanzt Setzlinge auf Gras (mit `mobGriefing`).
- **Knochensammler:** legt sein Nest an (Knochenhort, verschwindet geleert). Das gilt auch ohne `mobGriefing`: Der Hort ersetzt nur Luft und Gras in der Wildnis, und die Einladung des Königs führt dorthin.
- **Irrlicht (blau):** am Ziel steht eine Kiste (Versteck).
- **Aschkrähen:** fressen an reifen Feldfrüchten. Die Pflanze fällt drei Wachstumsstufen zurück, wird aber nicht zerstört. Das gilt auch für Felder in Zivilisation und in Kolonien. Schutz bietet nur eine **Vogelscheuche**: In ihrem Umkreis von 16 Blöcken picken Krähen nicht. Ohne die Spielregel `mobGriefing` picken sie nirgends.
- **Gnom** (Kryptid, [10-kryptiden.md](10-kryptiden.md)): erntet nachts reife Felder und sät sie neu (mit `mobGriefing`).
- **Grubenweberin:** spannt Spinnennetze in Gänge (höchstens 4 um sie herum, nur im Dunkeln und mit der Spielregel `mobGriefing`).
- **Nebelspinne:** spannt nachts und bei Regen Netze dicht über das Wasser (höchstens 4 um sie herum, mit `mobGriefing`).
- **Bilwis** (Kryptid, [10-kryptiden.md](10-kryptiden.md)): mäht Gras und Farn in einer geraden Schneise, nie Getreide (mit `mobGriefing`).

Eingraben (Sandläufer, Glutwurm) und das Graben des Tanggräbers sind reine Optik und Animation, ohne Blockänderung.

### 1.3 Biomgruppen

Wesen verweisen auf eigene Biom-Tags (`data/fremde/tags/worldgen/biome/`). Die Tags sind mit Convention-Tags vorbelegt und per Datapack anpassbar. Wo es einen gleichnamigen Vanilla-Tag gibt (z. B. `#minecraft:is_forest`), ist er zusätzlich eingetragen.

**Geprüft (M3):** Terralith und Nature's Spirit tragen ihre Biome in die `c:`-Tags ein. Nature's Spirit nutzt für Taiga, Wald und Savanne teils nur die `minecraft:`-Tags, deshalb sind beide eingetragen. Für `#fremde:dunkelwald` gibt es im Pack außer `minecraft:dark_forest` kein passendes Biom.

| Tag | Vorbelegung |
|---|---|
| `#fremde:wald` | `#c:is_forest` |
| `#fremde:dschungel` | `#c:is_jungle`, `#minecraft:is_jungle` |
| `#fremde:taiga` | `#c:is_taiga` |
| `#fremde:altwald` | `#c:is_old_growth` |
| `#fremde:dunkelwald` | `minecraft:dark_forest` und passende Biome aus dem Pack |
| `#fremde:kalt` | `#c:is_cold` |
| `#fremde:schnee` | `#c:is_snowy` |
| `#fremde:ebene` | `#c:is_plains` |
| `#fremde:savanne` | `#c:is_savanna` |
| `#fremde:wueste` | `#c:is_desert` |
| `#fremde:badlands` | `#c:is_badlands` |
| `#fremde:sumpf` | `#c:is_swamp` |
| `#fremde:berge` | `#c:is_mountain` |
| `#fremde:fluss` | `#c:is_river` |
| `#fremde:strand` | `#c:is_beach` |
| `#fremde:ozean` | `#c:is_ocean` |
| `#fremde:tiefsee` | `#c:is_deep_ocean` |
| `#fremde:ueberall` | `#minecraft:is_overworld` |

**Sonderorte** (Spawnflag statt Biom):
- `untergrund`: unterhalb der Oberfläche (Heightmap), ohne Himmelslicht
- `tiefer_untergrund`: unterhalb von Y 0
- `wasser`: nur im Wasser, und nur in den Biomen aus `biome.basis` (der Moorgänger also im Sumpfwasser, nicht in jedem Fluss). Gespawnt wird bis zu 2 Blöcke unter der Oberfläche. Der rote Irrlicht-Hinterhalt ruft keine Wasserwesen.

### 1.4 Stärke-Orientierung

Diese Werte gelten im Heimatring, ohne Ringbonus und ohne Apotheosis:

| Heimatring | Orientierung für Feinde |
|---|---|
| 1 | etwa wie Zombie und Spinne |
| 2 | etwa wie Rudel von Wölfen, Hexe |
| 3 | etwa wie Ravager in Einzelfällen |
| 4 | deutlich über Vanilla, für ausgerüstete Spieler |
| Fürst | Miniboss mit Bossleiste, für Gruppen gedacht |

### 1.5 Jahreszeiten

- **Aktiv:** In diesen Jahreszeiten spawnt das Wesen. In den übrigen spawnt es nicht.
- **Vorstoß:** Wird in der aktiven Jahreszeit auf die Front angerechnet. Plus heißt Richtung Spawn. Nicht genannte Jahreszeiten haben den Vorstoß 0.
- **Wesen mit Sonderregel:** Frostwolf (Biomliste wechselt im Winter), Aschbär (Winterschlaf).

### 1.6 Beziehungen untereinander (2026-12-23)

Die Wesen lassen einander nicht mehr links liegen. Wer mit wem zu tun hat, steht in Entity-Tags und lässt sich per Datapack ändern. Alle Zahlen sind **Startwerte**. Abschalten lässt sich alles zusammen mit `beziehungen = false` in `fremde-common.toml`.

| Tag | Wirkung |
|---|---|
| `fremde:beute/<wesen>` | Das jagt es. Beispiele: Frostwolf reißt Moosbock, Reifgams und Hermelin, Glutschakal den Staubläufer, Hermelin das Kaninchen, Moorbär den Moorläufer. Die Beute flieht. |
| `fremde:rivalen/<wesen>` | Damit gibt es Streit. Beispiele: Rindenhüter, Waldschrat, Weidenmutter, Riese und Kristallhäuter gegen die Fehlformen und Flickwesen (`#fremde:aberrationen`), Frostwölfe gegen Bären, Hornträger gegen Schakale. |
| `fremde:freunde/<wesen>` | Dem gesellt es sich zu, beide sehen sich an und rufen. Beispiele: Krähen bei der Moosbockherde, Feen bei den Hummeln, Holzweibel bei der Buschgroßmutter. |
| `fremde:verspielt` | Treffen sich zwei davon, spielen sie danach Fangen. |

- **Jagd:** Ein Jäger wittert Beute in 16 Blöcken und hetzt sie höchstens 11 Sekunden. Rudel jagen gemeinsam. Nach einer Mahlzeit ist er 7 bis 10 Minuten satt, nach einer erfolglosen Jagd wartet er 1 bis 4 Minuten. Was er reißt, frisst er: Es bleibt nichts liegen.
- **Flucht:** Beute weicht einem Jäger ab 6 Blöcken aus, einem jagenden ab 11.
- **Streit:** Wer unter 40 % seines Lebens fällt, gibt auf und weicht 10 Sekunden aus. Dann lassen beide voneinander ab. Gestorben wird dabei selten.
- **Nie Beute:** zahme, benannte und angeleinte Tiere, seltene Arten und alles an bewohnten Orten. Tiere aus Vanilla (Kaninchen, Fische) nur unter 10 % Zivilisation.
- Fremdfürsten, ihr Gefolge und Abkömmlinge halten sich heraus. Ein Spieler als Ziel geht immer vor.
- Moorbär, Moorschlinger, Riffschlinger, Höhlenaal und Ziegensauger behalten daneben ihre eigene Jagd.

### 1.7 Alltag (0.9.0, 2026-12-29)

Auftrag des Users: „Ich möchte gern, dass die fast natürliches Verhalten zeigen.“ Tiere leben jetzt auch, wenn kein Spieler sie stört. Wer was tut, steht in Tags, erzeugt aus der Tabelle in `mod/werkzeuge/tagewerk.py`. Alle Zahlen sind **Startwerte**. Abschalten: `lebensweise = false` in `fremde-common.toml`.

| Verhalten | Regel | Arten |
|---|---|---|
| **Grasen** | 4 bis 11 Sekunden Kopf am Boden, ein paar Schritte, weiter. Danach eine Pause. Heilt 1, Jungtiere wachsen etwas schneller | siehe unten |
| **Trinken** | etwa alle 4 bis 8 Minuten, Wasser oder voller Kessel in 14 Blöcken. Die Herde kommt mit | Moosbock, Sporenhirsch, Reifgams, Hornträger, Mondhirsch, Schneehermelin, Staubläufer, Riesenläufer, Moorläufer, Aschkrähe, Glanzelster, Sturmfalke, Aschbär, Moorbär, Firnbär, Höhlenbär, Frostwolf, Glutschakal, Grabwühler, Flugdrache |
| **Schlafen, nachts** | legt sich hin, gern unter einen Baum | Moosbock, Sporenhirsch, Reifgams, Hornträger, Distelhase, Felsenmurmel, Schneehermelin, Staubläufer, Riesenläufer, Moorläufer, Strandläufer, Aschkrähe, Glanzelster, Sturmfalke, Aschbär, Moorbär, Firnbär, Knochensammler, Flugdrache, Schuppling, Riese |
| **Schlafen, tags** | Nachttiere | Rasselbock, Wolpertinger, Nebeleule, Eiskauz, Ziegensauger, Grabwühler |
| **Mittagsruhe** | Jäger dösen rund um den Mittag | Frostwolf, Glutschakal, Dünenfuchs |
| **Herde** | wer sich mehr als 8 Blöcke entfernt, schließt wieder auf. Ab drei Tieren hält eines Wache | Moosbock, Sporenhirsch, Reifgams, Hornträger, Staubläufer, Riesenläufer, Moorläufer, Frostwolf, Glutschakal |
| **Sonnen** | liegt am Morgen 20 bis 45 Sekunden in der Sonne | Felsenmurmel, Dünenfuchs, Tatzelwurm, Basilisk, Flugdrache |
| **Regenscheu** | sucht bei Regen ein Dach | Rasselbock, Wolpertinger, Distelhase, Felsenmurmel, Schneehermelin, Dünenfuchs, Flugdrache |
| **Lauern** | schnappt nur, was auf 7 Blöcke herankommt, hetzt höchstens 3 Sekunden, ist nach 2 Minuten wieder hungrig | Basilisk, Sandläufer, Grubenweberin, Nebelspinne, Eisweber, Glutsalamander, Nebelkröte |
| **Anpirschen** | schleicht sich auf 6 Blöcke heran, dann der Sprung. Die Beute bemerkt es spät | Schneehermelin, Dünenfuchs, Ziegensauger, Tatzelwurm, Tiefenschleicher |
| **Auf und ab im Meer** | nachts nahe der Oberfläche, tags in der Tiefe | Lichtqualle, Glimmaal, Tiefennautilus |

**Was sie abweiden:** Moosbock, Hornträger, Distelhase, Aschkrähe (Gras, Moos, Blumen); Sporenhirsch, Mondhirsch, Rasselbock, Wolpertinger, Glanzelster (dazu Podsol, Pilze, Süßbeeren); Reifgams, Felsenmurmel, Firnbär (Gras, Schnee, Kies); Staubläufer, Riesenläufer (Sand, trockene Büsche); Moorläufer (Schlamm, Pilze, Gras); Strandläufer (Sand, Kies); Aschbär, Moorbär, Höhlenbär (Süßbeeren, Moos, Waldboden); Erzschnecke, Echoschnecke, Steinschild (Moos und Stein). Die Blöcke bleiben, wie sie sind (Abschnitt 1.2).

- **Wecken:** Ein Spieler weckt auf 6 Blöcke, schleichend auf 2. Auch schlafende Jäger bemerken ihn erst dann. Wer eines angreift, weckt die ganze Gruppe.
- **Vorrang:** Kampf, Flucht, Kataklysmen und Futter in der Hand gehen immer vor.
- **Zahme:** Herden auf dem Hof und Reittiere grasen, trinken und schlafen auch. Begleiter, die ihrem Besitzer folgen, tun es nicht.
- **Nicht dabei:** Geister, Aberrationen, Jenseitige, Fremdfürsten und Drachen. Sie sind keine Tiere.
- **Neue Jäger:** Glutsalamander, Basilisk, Wyrm, Moorgänger, Nebelkröte, Glockenweberin, Tiefennautilus, Schuppling, Grabwühler jagen jetzt auch kleinere Tiere.
- **Glutsalamander:** eigenes Verhalten, siehe [12-drachen.md](12-drachen.md), Abschnitt 10.1.
- **Haltungen:** `misc.fressen` und `misc.ruhen` berechnet der Modellgenerator aus dem Körperbau.

**Nachträge 0.10.0 (2026-12-29, Auftrag „Prüfe auch die anderen Mobs“, Startwerte):**

| Gruppe | Verhalten | Arten |
|---|---|---|
| Übersehene Tiere | schlafen nachts, dazu grasen, trinken oder jagen, wie es passt | Flusskiesler (sonnt sich, fängt Fische), Bernsteinkäfer (frisst Sand und Gras, sonnt sich), Kristallhäuter (nagt an Stein und Amethyst), Tanggräber, Hainträger (grast, trinkt, schläft nicht), Unkenkönig (schnappt Silberfischchen und Endermiten, schläft nicht) |
| **Fluginsekten rasten** | landen nachts und bei Regen, dann möglichst unter einem Blatt oder Dach. Wer auf 6 Blöcke herankommt, scheucht sie auf | Wabenhummel, Glutfalter |
| **Pflanzen wurzeln** | stehen 15 bis 40 Sekunden still: am Morgen in der Sonne, im Regen und nachts. Sonne und Regen heilen. Das ist kein Schlaf: Sie bemerken alles wie sonst | Dornling, Rindenhüter, Weidenmutter |
| **Pilze** | suchen am Tag den Schatten, bleiben im Regen stehen | Pilzling, Bovistling |
| **Kleine Leute** | suchen bei Regen ein Dach | Holzweibel, Klagling, Buschgroßmutter |
| **Greife am Horst** | jagen am Tag alle paar Minuten im Sturzflug Tiere bis 40 Blöcke um das Nest, danach 5 bis 10 Minuten satt. Nachts sitzen sie am Nest, bemerken Eindringlinge aber wie am Tag | Sturmschwinge (Schaf, Ziege, Kaninchen, Reifgams, Moosbock, Felsenmurmel), Windreißer (Kaninchen, Huhn, Distelhase, Felsenmurmel, Schneehermelin) |

- **Schutz:** Tiere von Spielern sind auch vor den Greifen sicher (dauerhafte, benannte und alle bei Zivilisation ab der Grenze aus Abschnitt 1.6).
- **Herde:** Auch Dornlinge und Pilzlinge halten jetzt zusammen.
- **Geprüft und so gelassen:** Wolkenwesen (grasen, ziehen und spielen schon), Raubfische (jagen schon Fische), Hortdrachen (schlafen am Hort), Schuppenältester (Würdenträger, sein Stab steckte im Liegen im Boden). Geister, Vorboten, Aberrationen und Jenseitige sollen nicht natürlich wirken.

**Offene Fragen:** Schlafen die Jäger zu lange oder zu kurz? Ist die Gegend nachts zu still? Fressen die Jäger zu viel weg?

### 1.8 Bossregeln (2026-12-26, Startwerte)

Gegen sehr starke Ausrüstung hilft mehr Leben allein nicht. Die Regeln stammen aus unserem Mod Kataklysmen und gelten für alle großen Gegner. Alle Werte stehen in der Config unter `bossregeln`.

| Regel | Haven | Frontier | Ascent | Summit | Pinnacle |
|---|---|---|---|---|---|
| **Mindestdauer:** So lange hält sein Leben, egal wie viel Schaden ankommt | 90 s | 105 s | 120 s | 135 s | 150 s |
| **Mindesttreffer:** Ein voller Treffer nimmt wenigstens diesen Anteil am Leben | 0 | 3 % | 6 % | 10 % | 15 % |
| **Wunde:** Vier Sekunden nach einem Treffer heilt man je Sekunde höchstens so viel, Schutzherzen eingeschlossen | ohne Grenze | 40 % | 15 % | 6 % | 3 % |
| **Stehenbleiben:** Wer 3 Sekunden auf einem Fleck bleibt, bekommt dort nach einem roten Kreis einen Einschlag ab, jeder weitere ist um die Hälfte stärker | 10 % | 12 % | 15 % | 18 % | 20 % |

- **Schutzherzen gesperrt** (seit 0.6.0, nur echte Drachen und Erstgeborene, wie bei den Bossen der Kataklysmen): Nach einem Treffer verfallen neue Schutzherzen eine Weile, danach wachsen sie nur langsam nach. Auch ein Treffer, den Schutzherzen ganz schlucken, reißt eine Wunde. Volle Werte je Welt-Stufe: 0, 6, 10, 15, 20 Sekunden Sperre, danach je Sekunde höchstens 100, 4, 2, 1 oder 0,5 % des Lebens. Vom Anteil unten hängt beides ab: Auf Pinnacle sperrt ein junger Drache 5 Sekunden, ein uralter 14, ein Erstgeborener 18. Fällt der Drache, endet es sofort.
- **Hinrichten wirkt nicht:** Das Affix „Executing“ setzt das Leben auf 0, ohne zu treffen. Ein großer Gegner stirbt nur an einem Treffer.
- **Ausgewichenes und Geblocktes** nimmt nichts.

Jeder Gegner bekommt einen Anteil dieser Werte:

| Gegner | Anteil |
|---|---|
| König in Gelb | 100 % |
| Erstgeborener | 90 % |
| Heiliger Drache | 80 % |
| Uralter Drache, Sündenbock | 70 % |
| Letzter Erbauer | 75 % |
| Alter Drache, Dunkelgestirn, Traumschläfer | 60 % |
| Fremdfürsten, erwachsener Drache, Rübezahl | 50 % |
| Junger Drache | 25 % |

Der Einschlag beim Stehenbleiben entfällt beim König in Gelb (seine Regieanweisungen verlangen es manchmal), bei Rübezahl, bei jungen Drachen, bei den Helfern eines Erstgeborenen, während Elementarfeld, Drachenruf und letztem Atem und solange man gefesselt ist.

Nicht übernommen, weil es dort zum Kampfaufbau gehört: Diener, Flugverbot und Aufgaben. Nachsetzen und kürzere Pausen haben nur die Erstgeborenen (`13-echte-drachen.md`, Abschnitt 19.2).

## 2. Übersicht

Die Spalte **Wanderzeit** gibt die Spieltage pro Ring an. Ein „–“ bei der Grenze heißt, das Wesen wandert nicht.

### Ring 1 – Grenzland

| Wesen | Verhalten | Typ | Grenze | Wanderzeit | Aktiv (Vorstoß) | Biome | Spawn |
|---|---|---|---|---|---|---|---|
| Moosbock | passiv | Rudel | 0 | 7 | ganzjährig | wald, taiga | Tag, Herde 2–4 |
| Irrlicht | passiv | Einzel | 0 | 15 | Herbst +0,5, Winter | sumpf, wald | Nacht, einzeln |
| Dornling | feindlich | Rudel | 0 | 25 | Frühling +0,5, Sommer | wald, ebene | dunkel, Gruppe 3–5 |
| Distelhase | passiv | Einzel | 0 | 10 | Frühling, Sommer | ebene, savanne | Tag, 1–2 |
| Aschkrähen | neutral | Rudel | 0 | 17 | Herbst +0,5, Winter | ebene | Tag, Schwarm 4–8 |
| Pilzling | neutral | Rudel | 0 | 22 | Herbst +0,5 | dunkelwald, untergrund | dunkel, Gruppe 2–4 |
| Knochensammler | neutral | Einzel | 0 | 20 | ganzjährig | ebene, savanne | immer, einzeln |
| Strandläufer | passiv | Rudel | 0 | 15 | ganzjährig | strand | Tag, Schwarm 4–7 |
| Moorläufer | passiv | Rudel | 0 | 17 | ganzjährig | sumpf | Tag, 2–4 |

### Ring 2 – Wildnis

| Wesen | Verhalten | Typ | Grenze | Wanderzeit | Aktiv (Vorstoß) | Biome | Spawn |
|---|---|---|---|---|---|---|---|
| Frostwolf | feindlich | Rudel | 0 | 30 | ganzjährig: Winter +1,0, Herbst +0,3, Sommer −1,0 | kalt (Winter: überall), Bonus schnee +1,0 | immer, Rudel 3–6 |
| Sporenhirsch | passiv | Einzel | 0 | 20 | Frühling +0,5 | wald, altwald | Tag, 1–3 |
| Moorgänger | feindlich | Einzel | 1 | 37 | Herbst +0,5, Frühling | sumpf (wasser) | dunkel, einzeln |
| Glutfalter | neutral | Rudel | 0 | 25 | Sommer +0,5 | savanne, wueste, badlands | Tag, Schwarm 6–12 |
| Sandläufer | feindlich | Einzel | 1 | 32 | Sommer +0,5, Frühling | wueste, badlands | immer, 1–2 |
| Steinschild | neutral | Groß | 1 | 40 | ganzjährig | berge, untergrund | immer, einzeln an Erzadern |
| Rindenhüter | neutral | Groß | 1 | 40 | Frühling, Sommer, Herbst | altwald, wald | immer, einzeln |
| Uferschlinger | feindlich | Einzel | 0 | 27 | Sommer +0,5, Frühling | fluss, strand (wasser) | immer, einzeln |
| Lichtqualle | passiv | Rudel | 0 | 15 | ganzjährig | ozean (wasser) | Nacht, Gruppe 3–6 |
| Riffschlinger | feindlich | Einzel | 1 | 30 | ganzjährig | warmes und lauwarmes Meer (wasser) | immer, einzeln am Lauerplatz |
| Grundrochen | passiv | Einzel | 0 | 30 | ganzjährig | ozean (wasser) | immer, 1–2 |
| Tanggräber | neutral | Einzel | 0 | 25 | ganzjährig | strand | immer, einzeln |
| Glockenweberin | neutral | Einzel | 0 | 30 | ganzjährig | natur (see) | immer, 1–2 |
| Moorbär | neutral | Groß | 1 | 37 | ganzjährig | sumpf | immer, einzeln |
| Nebelspinne | feindlich | Einzel | 0 | 30 | ganzjährig | sumpf | immer, 1–2, am Tag unsichtbar |
| Moorschlinger | feindlich | Einzel | 0 | 27 | ganzjährig | sumpf (wasser) | immer, einzeln am Lauerplatz |

### Ring 3 – Tiefe Fremde

| Wesen | Verhalten | Typ | Grenze | Wanderzeit | Aktiv (Vorstoß) | Biome | Spawn |
|---|---|---|---|---|---|---|---|
| Hornträger | neutral | Groß | 1 | 37 | ganzjährig | ebene, savanne | Tag, Herde 2–3 |
| Flüsterer | feindlich | Einzel | 1 | 50 | ganzjährig, Herbst +0,3 | ueberall | Nacht, einzeln |
| Schneegeist | neutral | Einzel | 1 | 45 | Winter +1,0 | schnee | immer, einzeln |
| Weidenmutter | neutral | Groß | 2 | 50 | Herbst +0,5, Sommer | sumpf | dunkel, einzeln mit Gefolge |
| Tiefenschleicher | feindlich | Einzel | 1 | 42 | ganzjährig | untergrund | dunkel, 1–2 |
| Bernsteinkäfer | passiv | Rudel | 0 | 30 | Sommer +0,5, Frühling, Herbst | wueste, badlands | Tag, 2–4 |
| Sturmfalke | neutral | Einzel | 1 | 40 | Herbst +0,5, Sommer | berge | Tag, Paar am Nest |
| Aschbär | neutral | Groß | 1 | 45 | Frühling +0,3, Sommer, Herbst; Winter: Winterschlaf | wald, taiga | immer, einzeln |
| Gezeitenschlinge | feindlich | Groß | 2 | 55 | ganzjährig | tiefsee (wasser) | immer, einzeln |
| Höhlenbär | neutral | Groß | 1 | 45 | ganzjährig, schläft | wald, taiga, berge, schnee (hoehle) | dunkel, einzeln |
| Grubenweberin | feindlich | Einzel | 1 | 37 | ganzjährig | ueberall (hoehle) | dunkel, einzeln |
| Höhlenaal | feindlich | Einzel | 1 | 40 | ganzjährig | ueberall (hoehlensee) | immer, 1–2 |

### Ring 4 – Das Unbekannte

| Wesen | Verhalten | Typ | Grenze | Wanderzeit | Aktiv (Vorstoß) | Biome | Spawn |
|---|---|---|---|---|---|---|---|
| Riese | neutral, ab „Unruhig“ feindlich | Groß | 0 | 50 | ganzjährig | berge, ebene | immer, einzeln |
| Wandler | feindlich | Einzel | 1 | 62 | ganzjährig | ueberall | immer, einzeln |
| Riesenläufer | passiv | Rudel | 1 | 55 | Sommer +0,5, Frühling | savanne, wueste | Tag, Herde 3–5 |
| Eisweber | feindlich | Einzel | 1 | 55 | Winter +1,0 | schnee | dunkel, einzeln |
| Wanderer der Weite | passiv | Groß | 2 | 75 | ganzjährig | ebene, savanne | Tag, einzeln, sehr selten |
| Schattenläufer | feindlich | Einzel | 2 | 62 | ganzjährig | ueberall | Nacht, 1–2 |
| Kristallhäuter | neutral | Groß | 2 | 62 | ganzjährig | tiefer_untergrund | immer, einzeln |
| Grundhüne | neutral, geweckt feindlich | Groß | 2 | 55 | ganzjährig, schläft | ueberall (tiefer_untergrund, hoehle) | immer, einzeln |

### Über den Wolken

| Wesen | Ring | Verhalten | Typ | Grenze | Wanderzeit | Aktiv (Vorstoß) | Biome | Spawn |
|---|---|---|---|---|---|---|---|---|
| Schäfchenwolke | 2 | passiv | Rudel | 0 | 22 | ganzjährig, Frühling +0,5 | ueberall (wolken) | Tag, Herde 3–5 |
| Wolkenwal | 3 | passiv | Groß | 1 | 40 | ganzjährig | ueberall (wolken) | immer, einzeln |
| Wolkenotter | 4 | passiv | Rudel | 1 | 40 | ganzjährig | ueberall (wolken) | immer, Gruppe 2–3 |

### Fremdfürsten

| Fürst | Verhalten | Grenze | Aktiv | Biome | Spawn |
|---|---|---|---|---|---|
| Dornenkönigin | feindlich | 4 (wandert nicht) | Frühling | wald, altwald | Region in Ring 4 auf Stufe „Erwacht“ |
| Glutwurm | feindlich | 4 | Sommer | wueste, badlands, savanne | wie oben |
| Krähenfürst | feindlich | 4 | Herbst | ebene, sumpf | wie oben |
| Weißer Leitwolf | feindlich | 4 | Winter | schnee, kalt | wie oben |

**Regeln für die Fürsten:** Pro Region kann höchstens ein Fürst gleichzeitig leben, und nach seinem Tod gilt dort eine Abklingzeit (Startwert: 10 Spieltage). Die Kill-Zählung fürs Zurückdrängen gilt für Fürsten nicht.

## 3. Die Wesen im Detail

Jeder Eintrag beschreibt das Verhalten, die **Herausforderung**, die **Möglichkeit** (Nutzen, Drops, Zähmung) und Besonderheiten.

### Ring 1 – Grenzland

> **Stand Welle 1:** Alle sieben Wesen sind mit Modell, Textur, Animationen, Sounds, Drops und dem hier beschriebenen Verhalten im Mod (Vorschau in `bilder/modelle/`, Gegenstände in `bilder/gegenstaende.png`). Die Ausrüstung aus den Materialien (Moosfell-Kleidung, Dornen-Rüstung, Stachelfalle, Distelstiefel, Krähenfederpfeile) steht in [07-ausruestung.md](07-ausruestung.md). Die Bestiarium-Einträge (Zeichnung und Lore) sind seit M9 fertig, die seltenen Arten des Grenzlands sind seit M10 im Mod ([03-bestiarium.md](03-bestiarium.md), Abschnitt 6.2).

**Moosbock**
- Ein zotteliger, moosbewachsener Bock, der friedlich grast und bei Gefahr flieht. Wilde Böcke weichen Spielern aus, außer man schleicht oder hält Moos in der Hand.
- Auf der Flucht galoppiert er und schaut nach vorn.
- Möglichkeit: zähmbar mit Moosblock oder Moosteppich (1 zu 3 pro Fütterung). Zahme Böcke fliehen nicht mehr, despawnen nie und lassen sich mit Moos züchten, die Jungen sind gleich zahm. Kann wie ein Schaf geschoren werden und liefert dabei 1 bis 2 **Moosfell**, aus dem Kälteschutz-Kleidung entsteht. Das Moos wächst in 10 bis 20 Minuten nach.
- Drops: 1 bis 2 Hammelfleisch, bis zu 1 Moosfell.

**Irrlicht**
- Ein schwebendes Licht, das vor dem Spieler herzieht.
- Ein Licht, kein Tier (2026-12-23): eine aufrechte, starre Flamme. Sie gleitet, ohne sich zu drehen oder zu neigen, und flackert nur leicht.
- Es gibt zwei Farben derselben Art:
  - **Rot:** führt zu einer Gruppe feindlicher Wesen.
  - **Blau:** führt zu einem kleinen Versteck mit Loot (Lootr-Truhe, eigene Loot-Tabelle je Ring).
- Führen: Kommt ein Spieler in die Nähe, wählt das Irrlicht ein Ziel 35 bis 60 Blöcke entfernt, nie in Zivilisation, und schwebt dem Spieler voraus. Hat der Spieler das Ziel auf 5 Blöcke erreicht, verlischt das Irrlicht. Das blaue lässt dort eine Kiste zurück (mit Lootr eine Lootr-Kiste, also eigene Beute für jeden Spieler). Beim roten springen 2 oder mehr feindliche Wesen aus dem Hinterhalt, die diesen Ring schon erreicht haben, und haben den Spieler sofort im Visier. Findet es kein Ziel, sucht es alle 10 Sekunden erneut.
- Die Farbe ist auf Distanz nur schwer zu erkennen, das ist die Herausforderung.
- Möglichkeit: Erkundung und Loot. Man kann es nicht töten, es verlischt bei Berührung.
- Zurückdrängen: Das Verlöschen zählt als Kill.

**Dornling**
- Kleine Dornenwesen in Gruppen. Treffer verlangsamen den Spieler, und Dornlinge umzingeln ihr Ziel: Ab 12 Blöcken nimmt jeder im Anlauf eine eigene Seite, der erste greift gleich an. Wer einen trifft, bricht dessen Umweg ab. Ein einzelner Dornling läuft geradeaus (Startwerte).
- Möglichkeit: **Dornenfaser** (0 bis 2 pro Dornling) für Stachelfallen-Blöcke und als Zutat für Rüstung mit Dornen-Effekt.

**Distelhase**
- Sehr schnell, schlägt Haken.
- Herausforderung: schwer zu fangen oder zu treffen.
- Möglichkeit: **Distelfell** für Stiefel mit erhöhter Sprunghöhe. Es fällt nur, wenn ein Spieler den Hasen erlegt.

**Aschkrähen**
- **Flug (2026-12-23, alle Vögel):** Aschkrähe, Glanzelster, Nebeleule und Eiskauz fliegen von Sitzplatz zu Sitzplatz und bevorzugen Erhöhungen: Baumkronen, Stämme, Zäune, Mauern, Dächer. Krähen landen für ein Drittel ihrer Flüge am Boden. Ohne Ziel gleiten sie hinab, statt zu fallen. Eulen ruhen lange, die Nebeleule am Tag, der Eiskauz immer.
- Glutfalter, Frostmotte und Wabenhummel bleiben in der Luft, höchstens etwa 4 Blöcke über dem Boden.
- Ein Schwarm, der tagsüber reife Felder plündert und liegende Items aufsammelt. Eine geplünderte Pflanze fällt drei Wachstumsstufen zurück, es fällt nichts heraus. Krähen plündern auch in Zivilisation und in Kolonien.
- Abwehr: Die **Vogelscheuche** schützt alle Felder im Umkreis von 16 Blöcken (einstellbar über `kraehen.vogelscheucheRadius`). Rezept: geschnitzter Kürbis oben, Heuballen in der Mitte, drei Stöcke (links, rechts, unten). Das Modell ist knapp zwei Blöcke hoch. Sie wird zur Spielerseite gedreht aufgestellt und braucht einen freien Block darüber. Abbauen geht mit der Axt. Vorschau: `bilder/modelle/vogelscheuche.png`.
- Werden sie angegriffen, greift der ganze Schwarm an. Der wilde Schwarm ruft nur wilde Krähen, eine zahme nur die desselben Besitzers.
- Kommt eine Krähe an ein Feld oder einen Gegenstand nicht heran (Gewächshaus, Glas), gibt sie nach 10 Sekunden auf (Startwert).
- Eine Krähe trägt einen aufgesammelten Gegenstand im Schnabel und lässt ihn beim Tod fallen.
- Möglichkeit: **Krähenfedern** (0 bis 2) für Pfeile mit erhöhter Reichweite.
- Zähmbar mit Samen (1 zu 4 pro Fütterung). Gezähmt folgt sie ihrem Besitzer und greift ihn nie an, auch nicht, wenn ihr Schwarm ihn angreift. Alle 5 bis 10 Minuten bringt sie Kleinkram mit (Nuggets, Samen, Knochen, selten einen Smaragd) und legt ihn vor ihm ab. Liegt etwas herum, sammelt sie es ein und bringt es ebenfalls. Mit leerer Hand nimmt man ihr ab, was sie gerade im Schnabel hat.

**Pilzling**
- Ein wandelnder Pilz. Bei Annäherung stößt er eine Sporenwolke aus, die Übelkeit und Verlangsamung verursacht.
- Möglichkeit: **Sporenbeutel** (0 bis 2), ein Dünger: Auf Ackerland benutzt, düngt er jede Pflanze im Umkreis von 2 Blöcken einmal.

**Knochensammler**
- Ein hageres Aaswesen, das nach Kämpfen die Drops einsammelt (aus der Welt, nicht aus Spielerinventaren) und in sein Nest trägt.
- Herausforderung: Er stiehlt Beute.
- Möglichkeit: Sein **Nest** ist ein Behälter-Block (eigener Lootr-kompatibler Hort) mit allem, was er gesammelt hat, ergänzt durch eine Loot-Tabelle.
- Der Hort ist eine Ausnahme zu Abschnitt 1.2: Kurz nach dem Spawn legt der Knochensammler ihn 6 bis 16 Blöcke entfernt an, nie in Zivilisation und nie näher als 32 Blöcke an einem anderen Hort. Ab 3 gesammelten Gegenständen trägt er seine Beute dorthin. Wer den Hort leert, lässt ihn zerfallen. Wird er abgebaut, fällt der Inhalt heraus.
- Erreicht er einen Gegenstand nicht, gibt er nach 10 Sekunden auf, beim Weg zum Hort nach einer Minute. Danach wartet er ebenso lange bis zum nächsten Versuch (Startwerte).
- Den Hort gibt es nicht als Gegenstand. Lootr-Unterstützung (eigene Beute je Spieler) hat er bewusst nicht, weil er echte, eingesammelte Gegenstände enthält.
- Drops: 1 bis 3 Knochen, dazu alles, was er gerade trägt.

### Ring 2 – Wildnis

> **Stand Welle 2:** Welle 2 wird in vier Teilen umgesetzt: **2a** Landwesen (Frostwolf, Sporenhirsch, Rindenhüter sowie Reifgams, Schneehermelin, Glanzelster, Nebeleule und Wabenhummel aus [05-systematik.md](05-systematik.md)), **2b** Trockenland und Untergrund (Glutfalter, Sandläufer, Steinschild, Grabwühler, Staubläufer, Erzschnecke, Bovistling), **2c** Wasser (Moorgänger, Uferschlinger, Lichtqualle), **2d** seltene Arten der Wildnis (fertig, siehe [03-bestiarium.md](03-bestiarium.md), Abschnitte 5b und 6.3).
>
> **2a ist im Mod** mit Modell, Textur, Animationen, Sounds, Drops, Bestiarium-Eintrag und dem beschriebenen Verhalten. Abweichungen und Festlegungen:
> - Frostwolf-**Welpen** gibt es nicht in Höhlen, sondern mit 12 % Chance in Rudeln in kalten Biomen. Zähmbar mit Fleisch, erwachsene wilde Frostwölfe nicht. Zahme Frostwölfe lassen sich züchten.
> - Zähmfutter: Sporenhirsch Süßbeeren, Reifgams Leuchtbeeren, Schneehermelin Eier, Nebeleule rohes Kaninchen, Glanzelster Samen. Reittiere brauchen einen Sattel.
> - Ein besänftigter Rindenhüter nimmt das Fällen hin. Ohne Ecliptic Seasons wirft der Sporenhirsch kein Geweih ab.
> - Die Nebeleule warnt nur mit einem Ruf, ohne Partikel oder Anzeige.
> - Neue Gegenstände: Geweih, Harz, Hornspäne, Eulenfeder, Fremdhonig (essbar, kurze Regeneration). Neuer Effekt: Unterkühlung.
>
> **Ausrüstung aus 2a:** Steigeisen, Leise Sohlen, Geweih-Werkzeuge und Harz-Rezepte, siehe [07-ausruestung.md](07-ausruestung.md).
>
> **2b ist im Mod** (Glutfalter, Sandläufer, Steinschild, Grabwühler, Staubläufer, Erzschnecke, Bovistling), ebenfalls mit Modell, Textur, Animationen, Sounds, Drops und Bestiarium-Eintrag. Abweichungen und Festlegungen:
> - **Glutfalter:** gereizt setzt der Schwarm Glutfeuer, das 3 bis 5 Sekunden brennt, sich nicht ausbreitet und nie bei Zivilisation über 5 % entsteht. Glutglas ist auch ein Block und leuchtet mit LambDynamicLights in der Hand. Glutstaub braut aus einem seltsamen Trank Feuerresistenz.
> - **Sandläufer:** spawnt auf Sand und Terrakotta schon eingegraben und taucht ab 5 Blöcken Nähe oder bei einem Treffer auf. Jeder dritte Treffer vergiftet.
> - **Steinschild:** spawnt nur mit Erz in 6 Blöcken Umkreis. Erz in 4 Blöcken lässt sich nicht abbauen, solange er ruht (Kreativmodus ausgenommen). Erz-Nuggets (Tag `c:nuggets`) lassen ihn weiterziehen. Geschosse machen 20 % Schaden.
> - **Grabwühler:** Fossilsplitter ist ein flacher Bodenblock (5 % Chance, nur wenn ein Spieler ihn erlegt).
> - **Staubläufer:** mit Samen zähmbar (1 zu 3), legt zahm alle 5 bis 10 Minuten ein Ei. Gebraten ergibt es ein Großes Spiegelei (8 Hunger). Das ist vorerst das einzige Rezept.
> - **Erzschnecke:** zeigt alle 3 Sekunden die Richtung zur nächsten Erzader in 16 Blöcken. Beute: Eisen- und Goldnuggets, Rohkupfer.
> - **Bovistling:** platzt bei Berührung oder Treffer (3 Sekunden Blindheit im Umkreis von 3 Blöcken, nicht für Wesen der Fremde) und wächst nach einer Minute nach. Bovistpulver benebelt Wesen der Fremde in 5 Blöcken für 6 Sekunden. Sie verlieren ihr Ziel und nehmen kein neues.
>
> **Ausrüstung aus 2b:** Rüstung aus Panzerplatten und Steinschuppen, siehe [07-ausruestung.md](07-ausruestung.md).
>
> **2c ist im Mod** (Moorgänger, Uferschlinger, Lichtqualle), mit Modell, Textur, Animationen, Sounds, Drops und Bestiarium-Eintrag. Abweichungen und Festlegungen:
> - **Moorgänger:** liegt untergetaucht auf dem Grund und schnellt hervor, wenn ein Spieler auf 4 Blöcke herankommt oder ihn etwas trifft. Trifft sein Biss, packt er zu und zieht den Spieler 3 Sekunden lang zu sich und im Wasser nach unten. Wer ihn trifft, kommt frei. Danach packt er 8 Sekunden lang nicht mehr zu. Kreativspieler hält er nicht fest. Drops: Schleimbälle, Moorherz mit 20 % Chance (mehr mit Plünderung, nur wenn ein Spieler ihn erlegt).
> - **Moorherz:** Wasseratmung im Wasser von Sumpfbiomen. Wirkt im Curios-Slot „Talisman“ oder in der Nebenhand (ohne Curios nur in der Nebenhand).
> - **Uferschlinger:** jagt nur, wer im Wasser ist oder im Boot sitzt. Er schwimmt seinem Ziel nach und sucht alle Viertelsekunde den Weg neu. Wer an Land geht, ist sicher. Ein Rammstoß zerbricht das Boot sofort. Boot und Kisteninhalt fallen als Gegenstände ins Wasser, gehen also nicht verloren. Danach 2 Sekunden Pause. Auch zwischen zwei Bissen (5 Schaden) liegen 2 Sekunden (Startwert), damit man noch an Land kommt. An Land erstickt er langsam wie ein Fisch.
> - **Lichtqualle:** nesselt bei Berührung (1 Schaden, 3 Sekunden Gift, höchstens einmal pro Sekunde). Mit dem Wassereimer fangbar (Lichtqualle im Eimer). Ausgesetzte Quallen bleiben, zählen nicht für die Spawn-Grenzen und geben alle 10 bis 20 Minuten ein Lichtgelee ab.
> - **Lichtgelee:** ein Block mit Licht 14, der auch unter Wasser steht und in der Hand leuchtet (LambDynamicLights, auch im Wasser).
>
> **Ausrüstung aus 2c:** Rüstung für schnelles Schwimmen aus Schlingerschuppen, siehe [07-ausruestung.md](07-ausruestung.md).

**Frostwolf**
- Rudeljäger. Das Rudel umkreist sein Ziel, bevor es angreift. Bisse verursachen **Unterkühlung** (Verlangsamung, Abbaumüdigkeit).
- Möglichkeit: In kalten Biomen gibt es selten Höhlen mit **Welpen**, die zähmbar sind. Ein gezähmter Frostwolf ist ein starker Begleiter im Schnee und gegen Unterkühlung immun.
- Sonderregel: Außerhalb des Winters lebt er nur in kalten Biomen, im Winter überall.

**Sporenhirsch**
- Ein scheuer Hirsch mit bewachsenem Geweih. Er flieht, und wer ihn verfolgt, gerät in seine Sporen und wird benommen.
- Möglichkeit: zähmbar als **Reittier** (schnell im Wald), wirft sein **Geweih** jedes Frühjahr ab. Das Geweih ist Werkzeugmaterial.

**Moorgänger**
- Er lauert im Sumpfwasser, packt Spieler am Ufer und zieht sie unter Wasser.
- Möglichkeit: **Moorherz**, ein Curios-Item für Wasseratmung in Sumpfbiomen.

**Glutfalter**
- Ein Schwarm glühender Falter. Gereizt setzt er Gras in Brand (siehe Abschnitt 1.2).
- Möglichkeit: Mit einer leeren Flasche fangbar, das ergibt **Glutglas**, eine tragbare und platzierbare Lichtquelle. Außerdem eine Zutat für Feuerresistenz.

**Sandläufer**
- Ein gepanzertes Wüstenwesen, das sich (optisch) eingräbt und aus dem Hinterhalt angreift.
- Möglichkeit: **Panzerplatten** für Rüstung mit Projektilschutz.

**Steinschild**
- Ein schildkrötenartiger Koloss, der an Erzadern ruht. Er ist kaum verwundbar und blockiert das Abbauen.
- Möglichkeit: Mit Erz-Nuggets gefüttert, zieht er weiter und gibt die Ader frei. Wird er doch getötet, droppt er **Steinschuppen**.

**Rindenhüter**
- Ein Baumwesen in alten Wäldern. Fällt ein Spieler in seiner Nähe Bäume (auch über TreeChop), wird er feindlich.
- Möglichkeit: Mit Knochenmehl lässt er sich besänftigen. Dann pflanzt er Setzlinge nach (siehe Abschnitt 1.2) und lässt **Harz** fallen, eine Zutat für Kleber und Fackeln mit langer Brenndauer.

**Uferschlinger**
- Eine aalartige Kreatur in Flüssen und an Stränden. Sie greift Schwimmer an und rammt Boote, die dabei zerbrechen.
- Möglichkeit: **Schlingerschuppe** für Rüstung, die schnelleres Schwimmen gibt.

**Lichtqualle**
- Eine treibende, leuchtende Qualle. Sie nesselt bei Berührung, ist aber passiv.
- Möglichkeit: Mit einem Eimer fangbar. Daraus entsteht **Lichtgelee**, eine Lichtquelle, die unter Wasser funktioniert.

### Ring 3 – Tiefe Fremde

> **Stand Welle 3:** Welle 3 wird wie Welle 2 in Teilen umgesetzt. **3a** Landwesen ist fertig: Hornträger, Aschbär und Bernsteinkäfer sowie Glutschakal und Glutmade aus [05-systematik.md](05-systematik.md), mit Modell, Textur, Animationen, Sounds, Drops, Bestiarium-Eintrag und dem beschriebenen Verhalten. **3b** Geister und Untergrund ist fertig: Flüsterer, Schneegeist, Tiefenschleicher und Weidenmutter sowie der Flimmergeist aus [05-systematik.md](05-systematik.md). **3c** Wasser und Himmel ist fertig: Gezeitenschlinge und Sturmfalke sowie Glimmaal aus [05-systematik.md](05-systematik.md) und Wolkenrochen aus [06-flugbann.md](06-flugbann.md). **3d** seltene Arten der Tiefen Fremde ist fertig (siehe [03-bestiarium.md](03-bestiarium.md), Abschnitte 5c und 6.4).
>
> Festlegungen in 3a:
> - **Hornträger:** Er scharrt eine Sekunde, dann stürmt er geradeaus los. Ein Schild, der den Ansturm abfängt, ist 5 Sekunden gesperrt (wie bei einer Axt). Die Herde hilft mit. Zähmfutter: Heuballen (1 zu 3). Die Truhe hat 15 Plätze wie beim Esel, größer ist nur das Tier selbst (45 Leben). Mit Sattel reitbar, keine Zucht. Drops: Leder, Rindfleisch.
> - **Aschbär:** Der Frühlingshunger gilt nie an bewohnten Orten (Ruhe für Bauende). Im Winter spawnt er nur im Untergrund, dort in jedem Biom, und schläft neben einem **Honigvorrat** (Waben, Fremdhonig, manchmal eine Honigflasche). Den Vorrat legt er nie an bewohnten Orten an. Plündern weckt ihn mit 60 %, schleichend mit 20 %, ein Treffer immer. Geweckt ist er 30 Sekunden wütend (Stärke und Tempo). Endet der Winter, wacht er friedlich auf. Ohne Ecliptic Seasons gibt es keinen Winterschlaf.
> - **Bernsteinkäfer:** Zähmfutter ist Bruchstein (1 zu 3). Zahm frisst er höchstens alle 30 Sekunden einen Bruchstein, 5 % davon geben ein Nugget: Eisen, Gold oder Kupfer. Kupfer-Nuggets gibt es nur, wenn ein Mod sie mitbringt (Tag `c:nuggets/copper`), sonst wird es Eisen. Getroffen igelt er sich 3 Sekunden ein und nimmt nur ein Drittel Schaden. Danach flieht er 2 Sekunden (Startwert). Keine Zucht. Drops: Bernsteinsplitter.
> - **Glutschakal:** Nach jedem Biss weicht er kurz zurück, das Rudel greift abwechselnd an. Bisse setzen 3 Sekunden in Brand, er selbst ist feuerfest. Drops: Glutfell, Knochen.
> - **Glutmade:** Eingegraben auf Sand und Terrakotta. Kommt ein Spieler auf 6 Blöcke heran, taucht die ganze Gruppe im Umkreis von 8 Blöcken auf. Bisse setzen 2 Sekunden in Brand. Feuerfest, Wasser und Regen verbrennen sie. Drops: Glutschleim (Brennstoff, 3.200 Ticks, doppelt so lange wie Kohle).
> - Neue Gegenstände: Bärenfell, Bernsteinsplitter, Glutfell, Glutschleim. Neuer Block: Honigvorrat (ohne Item, entsteht nur neben einem schlafenden Aschbären).
>
> **Ausrüstung aus 3a:** Rüstung aus Bärenfell und Glutfell, Bernsteinblock, siehe [07-ausruestung.md](07-ausruestung.md).
>
> Festlegungen in 3b:
> - **Flüsterer:** Unsichtbar ist er nur in der Darstellung: Der Client zeichnet ihn nur, wenn der Spieler genau zu ihm hinsieht (je näher, desto großzügiger der Winkel, bei 10 Blöcken etwa 9 Grad) oder wenn er leuchtet. Er hat keinen Schatten. Sieht sein Ziel ihn an, weicht er zurück, sonst schleicht er sich hinter das Ziel. Von hinten flüstert er alle 3 Sekunden: 3 Schaden und 7 Sekunden Übelkeit. Bei Tageslicht unter freiem Himmel verblasst er ohne Beute. 20 Leben. Drops: Flüsterstaub.
> - **Flüsterstaub:** Benutzen lässt alle Wesen der Fremde und alle Monster im Umkreis von 24 Blöcken 10 Sekunden lang leuchten (Vanilla-Effekt Leuchten, auch durch Wände). Abklingzeit 20 Sekunden.
> - **Schneegeist:** Stören heißt treffen oder anrempeln. Dann bleibt er 20 Sekunden böse, umkreist den Störenfried in 3 Blöcken Abstand und lässt ihn in 5 Blöcken Umkreis einfrieren wie im Pulverschnee (nach etwa 3,5 Sekunden durchgefroren, dann alle 2 Sekunden 2 Frostschaden). Wer ein Lederteil trägt, friert nicht (Vanilla-Regel). Er selbst ist frostfest, Feuer schadet doppelt. Bei Schneefall ist er doppelt so häufig: neues Spawn-Feld `niederschlag` im Datapack. 16 Leben. Drops: Frostessenz, Schneebälle.
> - **Flimmergeist:** Hin und wieder (alle 45 bis 90 Sekunden, wenn ein Spieler auf 16 Blöcke nah ist) lässt er ein Trugbild erscheinen: ein Kaninchen oder Gürteltier, das beim ersten Treffer zerfällt und nach 30 Sekunden von selbst vergeht. Getroffen spaltet er zwei Trugbilder von sich selbst ab und springt bis zu 5 Blöcke weg (Abklingzeit 10 Sekunden). Seine Trugbilder greifen mit an, machen aber keinen Schaden, zerplatzen beim ersten Treffer und geben weder Beute noch Erfahrung. Gereizt versengt er aus der Nähe (3 Schaden, 2 Sekunden Brand). Feuerfest, 18 Leben. Drops: Flimmerstaub. Der Trank gegen Hitze kommt mit den Rezepten.
> - **Tiefenschleicher:** Licht in der Hand ist jedes Blockitem, das leuchtet (Fackel, Laterne, Glutglas, Glimmsporen usw.), dazu der Tag `#fremde:lockendes_licht` (Lavaeimer, Glowstonestaub, Leuchtbeeren, Lohenrute und andere Gegenstände, die mit LambDynamicLights leuchten). Er spürt es auf 24 Blöcke, auch um Ecken. Ohne Licht hört er nur, wer ihm auf 4 Blöcke nah kommt und nicht schleicht. Nimmt er 3 Sekunden lang nichts wahr, gibt er auf. 30 Leben, 7 Schaden. Drops: Leuchtdrüse.
> - **Leuchtdrüse:** leuchtet in der Hand mit Stufe 12, auch unter Wasser. Das geht nur mit LambDynamicLights (im Modpack). Tiefenschleicher lockt sie nicht an.
> - **Weidenmutter:** Ihr Gefolge sind 2 Moorgänger, die beim Spawn mitkommen, bevorzugt ins Wasser in der Nähe. An bewohnten Orten kommt kein Gefolge mit. Alle 2 Sekunden heilt sie die wilden Wesen der Fremde im Umkreis von 10 Blöcken um 2 Leben und gibt ihnen Resistenz I. Greift ein Spieler sie oder einen ihrer Schützlinge an, wird sie böse, und ihr Gefolge geht auf dasselbe Ziel. Ihre Ranken verlangsamen 2 Sekunden stark. Feuer schadet anderthalbfach. 60 Leben. Drops: Weidenherz (50 %), Stöcke, Ranken.
> - **Weidenherz:** Im Curios-Talisman-Slot oder in der Nebenhand gibt es Regeneration I in Naturbiomen (Tag `#fremde:natur`: Wälder, Taiga, Sumpf, Ebene, Savanne).
> - Eliten: Schattenflüsterer, Firnseele, Lichtfresser, Moorkönigin. Der Flimmergeist wird nie Elite, weil seine Trugbilder sonst nicht vom echten zu unterscheiden wären.
>
> **Ausrüstung aus 3b:** Frostklinge, Frostbogen und die Tränke gegen Kälte und Hitze, siehe [07-ausruestung.md](07-ausruestung.md).
>
> Festlegungen in 3c (Startwerte, im Spiel nachjustierbar):
> - **Gezeitenschlinge:** Sie jagt wie der Uferschlinger nur, wer schwimmt oder im Boot sitzt, und taucht ohne Ziel in die Tiefe ab. Auf 4 Blöcke packt sie einen Spieler im Überlebensmodus, reißt ihn aus dem Boot und hält ihn 5 Sekunden: Sie zieht ihn nach unten und würgt jede Sekunde für 2 Schaden. Wer sie trifft, kommt sofort frei. Danach packt sie 10 Sekunden lang nicht zu, beißt aber weiter (6 Schaden, alle 2 Sekunden). Sie hält immer nur einen Spieler. 60 Leben, Rüstung 4. Drops: Gezeitenperle, 1 bis 3 Tintenbeutel. Elite: Schlund der Tiefe.
> - **Glimmaal:** Er leuchtet (wird auch im Dunkeln voll hell gezeichnet, wie die Lichtqualle) und flieht vor Spielern (6 Blöcke). Berührt man ihn oder trifft man ihn, gibt er einen Stromschlag ab: 3 Schaden und 3 Sekunden Langsamkeit II für alles, was im Umkreis von 3 Blöcken im Wasser ist, außer Wesen der Fremde und Spielern im Kreativmodus. Danach lädt er 5 Sekunden nach. 10 Leben. Drops: Glimmhaut.
> - **Glimmhaut:** leuchtet in der Hand mit Stufe 10, auch unter Wasser. Das geht nur mit LambDynamicLights (im Modpack), wie bei der Leuchtdrüse.
> - **Sturmfalke:** Er spawnt als Paar. Der erste baut ein **Falkennest** mit Ei auf festem Boden (höchstens 3 Blöcke unter ihm), der zweite bezieht ein Nest im Umkreis von 12 Blöcken. An bewohnten Orten baut er kein Nest (Ruhe für Bauende). Er kreist über dem Nest und greift an, wer zu Fuß auf 12 oder fliegend auf 24 Blöcke herankommt. Weiter als 24 Blöcke verfolgt er niemanden. Er greift nur an, wen er sieht: Wer sich unter ein Dach oder in eine Höhle rettet, ist nach 2 Sekunden sicher (Startwert). Fliegende treffen seine Stöße mit Flugbann. Wer das Ei nimmt, das Nest abbaut oder einen Falken trifft, wird 30 Sekunden verfolgt. 16 Leben, 4 Schaden. Drops: 1 bis 3 Federn. Elite: Sturmfürst. Wilde Falken sind nicht zähmbar.
> - **Falkenei:** Rechtsklick aufs Nest gibt das Ei. Gesetzt reift es nur, solange ein Spieler höchstens 16 Blöcke entfernt ist. Es knackt in zwei Stufen und schlüpft im Mittel nach etwa 10 Minuten. Das Küken gehört dem nächsten Spieler. Ein zahmer Falke kreist über seinem Besitzer (Rechtsklick lässt ihn sitzen), kämpft nicht und lässt ausgewachsen alle 2 Sekunden feindliche Wesen und Monster in 24 Blöcken 5 Sekunden lang leuchten. Mit Fleisch heilt man ihn um 4 Leben. Ist er weiter als 40 Blöcke weg, teleportiert er zum Besitzer. Keine Zucht.
> - **Wolkenrochen:** Himmelsjäger, nur für Fliegende ab etwa Y 116 (Y 140 minus Radius). Er erscheint 28 bis 40 Blöcke vor dem Flieger in Blickrichtung, mindestens auf Y 140, und gleitet dort langsam umher. Alle halbe Sekunde prüft er sein Bannfeld (24 Blöcke, Config `flugbann.bannfeldRadius`): Fliegende verlieren den Flug, bekommen einen kurzen Bann (3 Sekunden, wird aufgefrischt, nicht verlängert). Seit 0.7.1 ohne Langsamen Fall. Freie Orte schützen auch hier. Ein Treffer vertreibt ihn: Er steigt auf und verschwindet. Ohne Flieger in 96 Blöcken zieht er nach einer Minute ab. 30 Leben, greift nie an. Drops: 1 bis 2 Wolkenhaut.
> - **Wolkenhaut:** Seltsamer Trank + Wolkenhaut ergibt einen Trank des Langsamen Falls.
> - **Gezeitenperle:** Zutat für den Gezeitenhelm und den Quallenhelm ([07-ausruestung.md](07-ausruestung.md)).
> - Neue Familie Himmelsrochen (*Aerobatidae*, Lurche und Fische). Neue Blöcke: Falkennest (ohne Item, entsteht nur durch Sturmfalken) und Falkenei.
>
> **Ausrüstung aus 3c:** Gezeitenhelm (langer Atem, normales Abbautempo unter Wasser), siehe [07-ausruestung.md](07-ausruestung.md). Einen Druckschutz gibt es nicht, weil kein Wesen und keine Tiefe Druckschaden macht.

**Hornträger**
- Ein massiges Herdentier. Gereizt greift es mit einem Ansturm an, der Schilde bricht (Schild-Abklingzeit).
- Möglichkeit: zähmbar als **Lasttier** mit Inventar, wie ein Esel mit Truhe, nur größer.

**Flüsterer**
- Er ist unsichtbar, solange der Spieler ihn nicht direkt ansieht. Nähert sich von hinten, flüstert (Sound) und verursacht Verwirrung (Übelkeit).
- Möglichkeit: **Flüsterstaub**, der für kurze Zeit Wesen durch Wände sichtbar macht (Leuchten).

**Schneegeist**
- Eine schwebende Gestalt aus Schnee. Wer sie stört, wird eingefroren (Einfrieren wie im Pulverschnee).
- Möglichkeit: **Frostessenz**, eine Zutat für Frostwaffen und Kälteresistenz. Bei Neuschnee häufiger.

**Weidenmutter**
- Eine Gestalt aus Weidenästen mit einem Gefolge aus Moorgängern. Sie heilt und schützt nahe Wesen.
- Herausforderung: Sie muss zuerst ausgeschaltet werden.
- Möglichkeit: **Weidenherz**, ein Curios-Item für Regeneration in Naturbiomen.

**Tiefenschleicher**
- Ein blinder Höhlenjäger, den Licht in der Hand eines Spielers anlockt (Fackel, Laterne, Glutglas).
- Herausforderung: Höhlen ohne Licht oder mit platzierten Lichtern erkunden.
- Möglichkeit: **Leuchtdrüse**, ein tragbares Licht, das Tiefenschleicher nicht anlockt.

**Bernsteinkäfer**
- Ein großer, friedlicher Käfer mit bernsteinfarbenem Panzer.
- Möglichkeit: zähmbar. Mit Bruchstein gefüttert, scheidet er selten Erz-Nuggets aus (Eisen, Kupfer, Gold). Startwert: 5 % pro Fütterung, mit Abklingzeit.

**Sturmfalke**
- Ein großer Greifvogel, der an Berghängen nistet und Spieler in Nestnähe im Sturzflug angreift.
- Möglichkeit: Das **Falkenei** aus dem Nest lässt sich ausbrüten. Ein gezähmter Falke kreist über dem Spieler und markiert feindliche Wesen mit Leuchten.

**Aschbär**
- Ein großer Bär mit aschgrauem Fell. Im Frühling ist er hungrig und angriffslustig (in dieser Zeit feindlich).
- Möglichkeit: **Bärenfell** für warme Rüstung.
- Sonderregel Winterschlaf: Im Winter spawnt der Aschbär nur schlafend in Höhlen (`untergrund`), neben einem **Honigvorrat**, den man plündern kann. Wer ihn dabei weckt, kämpft gegen einen wütenden Bären. Im Datapack über `orte_saison` umgesetzt ([01-grundlagen.md](01-grundlagen.md), Abschnitt 13).

**Gezeitenschlinge**
- Ein krakenartiges Wesen der Tiefsee, das Spieler in die Tiefe zieht.
- Möglichkeit: **Gezeitenperle**, eine Zutat für Ausrüstung mit Unterwasser-Atmung und Druckschutz.

### Ring 4 – Das Unbekannte

> **Stand Welle 4:** Welle 4 wird wie die Wellen 2 und 3 in Teilen umgesetzt. **4a** Landwesen ist fertig: Riese, Riesenläufer und Wanderer der Weite sowie der Firnbär aus [05-systematik.md](05-systematik.md), mit Modell, Textur, Animationen, Sounds, Drops, Bestiarium-Eintrag und dem beschriebenen Verhalten. **4b** Schemen und Tiefe ist ebenso fertig: Wandler, Schattenläufer, Eisweber und Kristallhäuter. **4c** die Sturmschwinge ([06-flugbann.md](06-flugbann.md)) ist fertig. **4d** seltene Arten des Unbekannten ist fertig (siehe [03-bestiarium.md](03-bestiarium.md), Abschnitte 5d und 6.5). **4e** die Fremdfürsten ist fertig. Damit ist Welle 4 bis auf die Rezepte vollständig.
>
> Festlegungen in 4a (Startwerte, im Spiel nachjustierbar):
> - **Riese:** Ab „Unruhig“ greift er Spieler an, an bewohnten Orten nie (Ruhe für Bauende). Er prüft Unruhe und Zivilisation alle 5 Sekunden. Steht das Ziel 7 bis 28 Blöcke entfernt und in Sichtlinie, wirft er alle 5 Sekunden einen **Felsbrocken** im Bogen: 10 Schaden und Rückstoß, kein Blockschaden, trifft keine Wesen der Fremde. Näher als 4,5 Blöcke stampft er alle 4 Sekunden: 10 Schaden und starker Rückstoß für alles im Umkreis, außer Wesen der Fremde und Spielern im Kreativmodus. Beides kündigt er an: Er stemmt den Fels 9 Ticks hoch und hebt zum Stampfen 12 Ticks lang das Knie (Startwerte). Sein Schlag macht 14 Schaden. 150 Leben, Rüstung 8, voller Rückstoßschutz, steigt 1,5 Blöcke hohe Stufen. Drops: 2 bis 4 Riesenknochen, 2 bis 5 Knochen. Elite: Bergbrecher.
> - **Riesenknochen:** 4 ergeben einen **Riesenknochenblock** (Dekoblock wie der Knochenblock, mit Spitzhacke abbauen, lässt sich wieder in 4 Riesenknochen zerlegen). Ein Riesenknochen ergibt 6 Knochenmehl. Die schweren Werkzeuge (Riesenhammer, Riesenkeule) stehen in [07-ausruestung.md](07-ausruestung.md).
> - **Riesenläufer:** Er flieht vor Spielern schon auf 16 Blöcke und rennt dabei schneller als die anderen Reittiere. Wer schleicht oder Melone in der Hand hält, verscheucht ihn nicht. Zähmfutter: Melonenscheiben (1 zu 4). Zahm mit Sattel reitbar, Tempo 0,36 (schneller als das schnellste Pferd), springt gut und nimmt erst ab 6 Blöcken Fallschaden. Keine Zucht, keine Truhe. 30 Leben. Drops: Federn, rohes Hühnchen.
> - **Wanderer der Weite:** Er ist fest wie ein Block: Man kann auf ihm stehen, er schiebt niemanden und lässt sich nicht schieben. Rechtsklick mit leerer Hand an seiner Flanke (höchstens 2,5 Blöcke entfernt) klettert auf seinen Rücken. Solange ein Spieler oben steht, bleibt er stehen. Rechtsklick oben erntet 1 bis 2 Gegenstände aus der Loot-Tabelle `fremde:gameplay/wanderer_ernte`: seltene Saaten aus dem Tag `#fremde:seltene_saaten` (Fackellilien-Samen, Kannenpflanzen-Kapsel und Feldfrüchte aus MineColonies, Herbal Brews, Veggies Delight und Farm & Charm, soweit geladen) oder gewöhnliche Saaten, Beeren und Moosteppich. Jeder Spieler kann alle 5 Minuten ernten, das zählt im Bestiarium wie Zähmen. 1.000 Leben, Rüstung 20, heilt 2 Leben pro Sekunde, kein Rückstoß. Drops: Moosblöcke, Stöcke, keine Erfahrung.
> - **Firnbär:** Er ist nie hungrig und greift nur an, wer ihn trifft. Im Sommer spawnt er nur im Untergrund und schläft dort (ohne Honigvorrat). Endet der Sommer, wacht er friedlich auf. Wer ihn im Schlaf stört, weckt ihn wütend: ein Treffer immer, ein Spieler im Überlebensmodus, der auf 6 Blöcke heran kommt und nicht schleicht, mit 15 % pro Sekunde. Seine Prankenhiebe machen 12 Schaden und geben 8 Sekunden Unterkühlung. Er friert nicht und läuft über Pulverschnee. 90 Leben, Rüstung 6. Drops: 1 bis 2 Firnpelz, bis zu 2 roher Kabeljau. Elite: Weißpranke.
> - **Firnpelz:** der stärkste Kälteschutz (Rüstung in [07-ausruestung.md](07-ausruestung.md)).
> - Neue Familie Hünen (*Gigantes*, Urwesen). Neue Gegenstände: Riesenknochen, Firnpelz. Neuer Block: Riesenknochenblock.
>
> **Ausrüstung aus 4a:** Riesenhammer, Riesenkeule und Rüstung aus Firnpelz, siehe [07-ausruestung.md](07-ausruestung.md).
>
> Festlegungen in 4b (Startwerte, im Spiel nachjustierbar):
> - **Wandler:** Er spawnt getarnt als Kuh, Schaf oder Pferd und sieht genau so aus, mit der Größe des Tiers und ohne Bestiarium-Eintrag beim Ansehen. Was ihn verrät: Er gibt den falschen Laut von sich (die Kuh blökt wie ein Schaf, das Schaf muht, das Pferd grunzt), seine Stimme klingt zu tief, er wirft keinen Schatten, und er starrt jeden Spieler auf 16 Blöcke unverwandt an. Kommt ein Spieler im Überlebensmodus auf 4 Blöcke heran, trifft ihn jemand oder klickt ihn an, zeigt er sich und greift an. Ist 30 Sekunden lang kein Spieler auf 16 Blöcke in der Nähe, tarnt er sich neu. 40 Leben, Rüstung 4, 8 Schaden. Drops: 1 bis 2 Wandlerhaut. Keine Elite (die Tarnung ist sein Trick).
> - **Schattenläufer:** Er spawnt nur nachts im Dunkeln. Steht er im Licht (Blocklicht ab 8, also Fackeln, Laternen und ähnliche Lichtquellen), nimmt er jede halbe Sekunde 2 Schaden und springt in den nächsten Schatten (Blocklicht höchstens 3, fester Boden, genug Platz). Ein Sprung reicht bis 12 Blöcke weit. Hat er ein Ziel, springt er alle 3 Sekunden in einen Schatten nahe dem Ziel, am liebsten in dessen Rücken. Wird er getroffen, springt er mit 50 % weg. Bei Tag unter freiem Himmel löst er sich auf. Seine Treffer machen 9 Schaden und geben 4 Sekunden Dunkelheit. 35 Leben, Rüstung 2. Drops: Schattenessenz (50 %, nur wenn ein Spieler ihn tötet, Plünderung erhöht die Chance). Elite: Mitternachtsläufer.
> - **Eisweber:** Er spawnt nur im Winter, auf Schnee und im Dunkeln, und rückt im Winter einen Ring Richtung Spawn vor (Vorstoß 1, nie bis in Ring 0). Er klettert an Wänden wie eine Spinne, hängt nicht in Spinnweben fest, friert nicht und läuft über Pulverschnee. Steht sein Ziel 3 bis 16 Blöcke entfernt, verschießt er alle 5 Sekunden ein **Eisnetz**, nachdem er 10 Ticks ausgeholt hat (Startwert) (2 Schaden, trifft keine Wesen der Fremde und keine Spieler im Kreativmodus). Sein Biss macht 6 Schaden und verlangsamt 3 Sekunden lang stark (Langsamkeit II). 30 Leben, Rüstung 4. Drops: 1 bis 2 Frostseide, bis zu 2 Fäden. Elite: Reifweberin.
> - **Eisnetz:** Ein Netz ist eine Entity, kein Block. Es fesselt sein Opfer 4 Sekunden lang: kein Laufen, kein Springen, kein Fliegen. Wer drin hängt, kann sich mit 3 Treffern auf das Netz befreien. Feuer (brennendes Opfer, Lava, Feuerschaden) lässt es sofort schmelzen. Jedes Lebewesen hängt höchstens in einem Netz zugleich.
> - **Kristallhäuter:** Er lebt im tiefen Untergrund (unter Y 0) und ist neutral. Geschosse prallen von seinen Kristallen ab und fliegen zum Schützen zurück (bis 64 Blöcke, ohne Schützen einfach umgedreht). Wer auf ihn schießt, reizt ihn. Im Nahkampf ist er langsam, aber schwer: 13 Schaden mit Rückstoß, 120 Leben, Rüstung 14, Rüstungshärte 6, fast kein Rückstoß, steigt ganze Blöcke hoch. Drops: 2 bis 4 Kristallsplitter, 1 bis 3 Amethystscherben. Elite: Spiegelkoloss.
> - Neue Gegenstände: Wandlerhaut, Frostseide, Schattenessenz (selten), Kristallsplitter. Neue Familien gibt es nicht: Wandler und Schattenläufer gehören zu den Schemen, der Eisweber zu den Spinnentieren, der Kristallhäuter zu den Tiefenwesen.
>
> **Ausrüstung aus 4b:** Wandler-Rüstung (Tarnung), Frostseiden-Rüstung und Frostbogen, Schattenstein (kurzer Teleport) und Kristallsplitter als Schmuck- und Besatzmaterial, siehe [07-ausruestung.md](07-ausruestung.md).
>
> Festlegungen in 4c (Startwerte, im Spiel nachjustierbar):
> - **Sturmschwinge** (Jagd seit 0.7.1 geändert, siehe [06-flugbann.md](06-flugbann.md), Abschnitt 11)**:** Sie jagt nur Spieler, die fliegen (wie der Windreißer), und lässt nicht los: Hat sie ein Ziel, verfolgt sie es bis 160 Blöcke weit und auch über Ringgrenzen hinweg, im Sturzflug schneller als ein sprintender Kreativflieger. Ihr Stoß macht 10 Schaden, gibt 30 Sekunden Flugbann (statt 15) und 8 Sekunden Langsamen Fall und schleudert das Ziel gut 2 Blöcke pro Tick von ihr weg und etwas nach oben. Danach steigt sie 3 bis 5 Sekunden auf und kreist, bevor sie wieder herabstößt. Landet die Beute oder fliegt sie über einen freien Ort (Ring 0, bewohnte Orte), greift sie nicht an, sondern kreist 10 Sekunden darüber. Hebt die Beute in der Zeit wieder ab, geht die Jagd weiter, sonst zieht sie ab. Spieler am Boden greift sie nie an, auch nicht, wenn sie getroffen wird. 80 Leben, Rüstung 6, wenig Rückstoß. Drops: Sturmschwingenfeder (25 %, nur wenn ein Spieler sie tötet, Plünderung erhöht die Chance), 1 bis 3 Windfedern, 2 bis 5 Federn. Heimatring 4, Grenze 2, im Herbst Vorstoß +0,3, einzeln, Spawngewicht 5 (Windreißer 10). Elite: Donnerschwinge.
> - Neuer Gegenstand: Sturmschwingenfeder (selten). Die Verwendung ist offen.
>
> Die Festlegungen zu 4e stehen im Abschnitt „Fremdfürsten“.

**Riese**
- Eine riesige, menschenähnliche Gestalt. Neutral, ab der Unruhe-Stufe „Unruhig“ feindlich.
- Er wirft Felsen (Projektile ohne Blockschaden) und hat einen Stampfangriff mit Rückstoß.
- Möglichkeit: **Riesenknochen** als Baumaterial (Dekoblöcke) und für schwere Werkzeuge.

**Wandler**
- Er tarnt sich als normales Tier (Schaf, Kuh, Pferd) und verwandelt sich, wenn ein Spieler nahe kommt.
- Herausforderung: Kleine Auffälligkeiten verraten ihn, zum Beispiel falsche Geräusche oder ein Tier, das nicht blinzelt.
- Möglichkeit: **Wandlerhaut** für Tarnungsrüstung (Monster bemerken den Spieler später).

**Riesenläufer**
- Ein großer, laufstarker Vogel in Herden.
- Möglichkeit: zähmbar als **schnellstes Reittier** des Mods.

**Eisweber**
- Eine spinnenartige Kreatur, die Eisnetze verschießt. Die Netze fesseln (Bewegung gestoppt) und sind Entities, keine Blöcke.
- Möglichkeit: **Frostseide** für leichte Rüstung und Bögen.

**Wanderer der Weite**
- Ein riesiges, friedliches Wesen, auf dessen Rücken Pflanzen wachsen. Es zieht langsam über die Ebenen.
- Möglichkeit: Man kann auf ihn klettern und die Pflanzen ernten. Das gibt **seltene Saaten**, nämlich Feldfrüchte aus dem Pack, die nicht überall wachsen (Loot-Tabelle).
- Er ist praktisch nicht zu töten (sehr viel Leben). Wird er doch getötet, gibt er nichts Besonderes.

**Schattenläufer**
- Ein dunkles Wesen, das sich nachts von Schatten zu Schatten teleportiert. Es meidet Lichtquellen.
- Möglichkeit: **Schattenessenz** für Ausrüstung mit kurzer Teleport-Fähigkeit.

**Kristallhäuter**
- Ein Wesen mit kristallbesetztem Körper in tiefen Höhlen. Es reflektiert Projektile.
- Möglichkeit: **Kristallsplitter** für Verzauberungs- und Schmuck-Rezepte (Iron's Jewelry prüfen).

### Fremdfürsten

Jeder Fürst hat eine Bossleiste, eine eigene Saisonform und Gefolge aus Wesen seiner Jahreszeit. Wer ihn tötet, senkt die Unruhe seiner Region stark (Startwert: auf „Still“) und erhält ein Fürsten-Item.

| Fürst | Kampfthema | Fürsten-Item |
|---|---|---|
| **Dornenkönigin** | Ruft Dornlinge, Ranken als Entities fesseln, Heilung durch Pflanzen in der Nähe | **Dornenkrone** |
| **Glutwurm** | Gräbt sich (optisch) durch Sand, kurzlebige Feuerschneisen nach Regel 1.2, Glutfalter-Schwärme | **Glutkern** |
| **Krähenfürst** | Krähenschwärme, Nebel, teleportiert sich als Schwarm | **Krähenauge** |
| **Weißer Leitwolf** | Rudelruf (Frostwölfe), Schneesturm-Aura mit Unterkühlung | **Leitwolfzahn** |

> **Stand Welle 4e:** Alle vier Fürsten sind im Mod, mit Modell, Textur, Animationen, Sounds, Drops, Bestiarium-Eintrag und dem Kampfverhalten aus der Tabelle. Im Spiel ist noch nichts davon geprüft.
>
> Festlegungen in 4e (Startwerte, im Spiel nachjustierbar):
> - **Erscheinen:** nur in Ring 4, nur in einer Region auf „Erwacht“ (Unruhe ab 80), nur an der Oberfläche, im passenden Biom und in der passenden Jahreszeit. Nie an bewohnten Orten und nie auf „Friedlich“. Passt alles, liegt die Chance bei 5 % je Spieler alle 10 Sekunden. Ohne Ecliptic Seasons entscheidet nur das Biom.
> - **Höchstens einer:** Lebt im Umkreis von 128 Blöcken (eine Regionsbreite) schon ein Fürst, kommt kein zweiter. Nach dem Erscheinen ruht die Region mindestens 1 Spieltag, nach einem Sieg 10 Spieltage.
> - **Sieg:** Besiegt ihn ein Spieler, fällt die Unruhe seiner Region auf 0, und alle im Umkreis von 96 Blöcken lesen „… ist gefallen. Das Land wird still.“ Das Fürsten-Item fällt nur dann, dann aber immer. Dazu gibt es 150 Erfahrungspunkte.
> - **Kampf:** Die Bossleiste sehen alle, die ihn sehen. Bei zwei Dritteln und einem Drittel des Lebens beginnt die nächste Phase, und er ruft Gefolge, außerdem alle 30 Sekunden bis zur Obergrenze. Stirbt er oder zieht er weiter, verschwindet das Gefolge.
> - **Ruhe für Bauende:** An bewohnten Orten greift er nur an, wer ihn in den letzten 5 Minuten verletzt hat. Dorthin kommt er allein, sein Gefolge bleibt fern. Wer ihm nur begegnet ist und sich dorthin rettet, wird innerhalb einer Sekunde vergessen. Ohne Ziel heilt er nach 10 Sekunden 2 % seines Lebens pro Sekunde. Ist 10 Minuten lang kein Spieler im Umkreis von 64 Blöcken, zieht er weiter.
> - Boote und Loren fangen ihn nicht, Fallschaden nimmt er nicht.

| Fürst | Jahreszeit und Biom | Leben | Schaden | Gefolge | Weitere Drops |
|---|---|---|---|---|---|
| Dornenkönigin | Frühling, Wald und Altwald | 300 | 10 | 3 Dornlinge, höchstens 6 | 6–12 Dornenfaser, 2–4 Rosensträucher |
| Glutwurm | Sommer, Wüste, Badlands und Savanne | 320 | 14 | 3 Glutfalter, höchstens 6 | 4–8 Glutschleim, 4–8 Glutstaub |
| Krähenfürst | Herbst, Ebene und Sumpf | 260 | 10 | 4 Aschkrähen, höchstens 8 | 8–16 Krähenfedern |
| Weißer Leitwolf | Winter, Schnee und kalte Biome | 280 | 12 | 3 Frostwölfe, höchstens 6 | 2–4 Frostessenz, 6–12 Knochen |

> - **Dornenkönigin:** Alle 8 Sekunden (Phase 3: alle 5) raschelt der Boden unter dem Gegner, nach 1 Sekunde bricht dort eine **Dornenranke** hervor. Sie hält 3 Sekunden fest und sticht jede Sekunde. 3 Schläge oder Feuer lösen sie. In Phase 3 trifft es alle Gegner zugleich. Die Königin heilt alle 2 Sekunden 0,5 Leben je Pflanze im Umkreis von 6 Blöcken, höchstens 4 (Laub zählt nicht). Nach Feuerschaden heilt sie 5 Sekunden nicht. Feuer schadet ihr 25 % mehr.
> - **Glutwurm:** Er gräbt sich ein, ist dabei höchstens 5 Sekunden unverwundbar und zieht eine kurzlebige Feuerspur, aber nur auf freiem, unbebautem Boden. Vor dem Ausbruch bebt die Erde 0,75 Sekunden. Der Ausbruch macht 12 Schaden und schleudert alles im Umkreis von 3,5 Blöcken hoch. Danach bleibt er 8 Sekunden oben (Phase 3: 5,5). Sein Biss entzündet. Feuer schadet ihm nicht, Wasser schon.
> - **Krähenfürst:** Alle 10 Sekunden legt er eine Nebelwolke (Radius 4, 8 Sekunden). Wer drin steht, wird nach 1 Sekunde blind. Alle 8 Sekunden und bei 35 % der Treffer zerfällt er zum Schwarm und steht 3 bis 8 Blöcke neben seinem Ziel.
> - **Weißer Leitwolf:** Um ihn tobt ein Schneesturm (Radius 8, Phase 3: 12), der unterkühlt und nach etwa 7 Sekunden Frostschaden macht. Ein brennendes Lagerfeuer in 4 Blöcken schützt davor, Lederkleidung nur vor dem Frostschaden. Steht das Ziel 4 bis 12 Blöcke entfernt, springt er es alle 5 Sekunden an. Das Rudel läuft schneller.

**Pinnacle-Profil der Fürsten (Startwerte, im Spiel nachzujustieren)**

Die Fürsten sind auf Pinnacle für **komplett hochgerüstete Spieler** gedacht, nicht mehr für Gruppen mit Vanilla-Ausrüstung. Leben und Schaden wachsen mit der Welt-Stufe des nächsten Spielers (siehe [01-grundlagen.md](01-grundlagen.md), Abschnitt 11). Die Grundwerte oben entsprechen Haven.

| Stufe | Leben-Faktor | Schaden-Faktor | Zusätzlicher Rüstungsdurchschlag | Zusätzlicher Schutzdurchschlag |
|---|---|---|---|---|
| Haven | ×1 | ×1 | 0 | 0 |
| Frontier | ×3 | ×1,5 | 0 | 0 |
| Ascent | ×8 | ×2,5 | 5 | 0 |
| Summit | ×20 | ×4 | 10 | 5 |
| Pinnacle | ×45 | ×7 | 15 | 10 |

Apotheosis gibt auf Pinnacle allen Monstern zusätzlich 16 Rüstung, 20 Zähigkeit, 15 % Schadensminderung, 25 Rüstungsdurchschlag und 20 Schutzdurchschlag. Beides zusammen ergibt:

| Fürst | Leben Haven | Leben Pinnacle | Nahkampf Pinnacle | Durchschlag Pinnacle (gesamt) |
|---|---|---|---|---|
| Dornenkönigin | 300 | 13 500 | 70 | 40 Rüstung, 30 Schutz |
| Glutwurm | 320 | 14 400 | 98 | 40 Rüstung, 30 Schutz |
| Krähenfürst | 260 | 11 700 | 70 | 40 Rüstung, 30 Schutz |
| Weißer Leitwolf | 280 | 12 600 | 84 | 40 Rüstung, 30 Schutz |

**Fähigkeiten wachsen mit dem Schaden-Faktor mit.** Ein Teil ist **rüstungsdurchschlagend** (wirkt wie Magie: Rüstung zählt nicht, Resistenz und Verzauberungsschutz schon), der Rest nicht. So bleibt Rüstung nützlich, ist aber nicht die ganze Antwort.

| Fürst | Fähigkeit | Grundwert (Haven) | Pinnacle | Art |
|---|---|---|---|---|
| Dornenkönigin | Dornenranke, Stich je Sekunde (3 Sekunden Haltedauer) | 2 | 14 (42 je Ranke, in Phase 3 mehrere gleichzeitig) | durchschlagend |
| Glutwurm | Ausbruch (Umkreis, schleudert hoch) | 12 | 84 | normal, Rüstung zählt |
| Glutwurm | Biss | 14 | 98 | normal |
| Krähenfürst | Schnabelhagel beim Zusammensetzen neben dem Ziel | 2 | 14 | durchschlagend |
| Weißer Leitwolf | Eisbiss je Sekunde bei durchgefrorenem Ziel, Lagerfeuer schützt | 2 | 14 | durchschlagend (Frost) |

- Der Nahkampf ist bewusst nicht durchschlagend: Wer gut gerüstet ist, nimmt dort deutlich weniger. Die Fähigkeiten zwingen zum Ausweichen, zu Lagerfeuern, zu Sichtschutz und zum Nutzen der Gefolge-Phasen.
- Auch die Selbstheilung ohne Ziel (2 % je Sekunde) wächst mit dem Leben mit. Wer sich auf bewohntem Boden verschanzt und auf ihn schießt, wird dort angegriffen (01, Abschnitt 10a).
- **Offen:** Ob die Fürsten auf Pinnacle zusätzlich einen Wutzähler (Enrage) brauchen, wenn der Kampf zu lange dauert, und ob die Werte im Spiel zu hart oder zu weich sind. Das zeigt erst ein Test mit voll ausgerüsteten Spielern.

**Wirkung der Fürsten-Items** (bestätigt, User, 2026-12-19): Sie wirken im Talisman-Slot (Curios) oder in der Nebenhand. Es sind Schutzwirkungen ohne Kampfbonus. Dazu achten verwandte Arten den Träger und greifen ihn nicht an, bis er sie angreift. Für den Fürsten selbst und sein Gefolge gilt das nicht.

| Fürsten-Item | Wirkung | Diese Arten achten den Träger |
|---|---|---|
| **Dornenkrone** | Kaktus und Beerensträucher stechen nicht, Dornenranken halten nicht fest | Dornling, Strohwächter, Rindenhüter, Weidenmutter |
| **Glutkern** | Kein Schaden durch Feuer und Glut, Lava schadet weiter | Glutmade |
| **Krähenauge** | Keine Blindheit, keine Dunkelheit | Aschkrähen, Glanzelster |
| **Leitwolfzahn** | Keine Unterkühlung, kein Erfrieren | Frostwolf, Glutschakal, Dünenfuchs |

### Über den Wolken

Wunsch des Users: Wesen, die über den Wolken fliegen. Alle drei Arten sind friedlich und bilden die Familie **Wolkenzieher** (*Nubivagidae*, Säuger). Die Werte sind bestätigt (User, 2026-12-19).

**Wolkenwal** (Ring 3, 100 Leben)
- Ein riesiger, blaugrauer Wal, etwa 14 Blöcke lang, mit Wolkenbauschen auf dem Rücken. Er zieht singend ab Höhe 206 dahin und weicht hohen Bergen nach oben aus.
- **Blas:** Alle 10 bis 15 Sekunden steigt eine Wolkensäule aus seinem Rücken. Sie trägt jeden Spieler, der darin gleitet, fliegt oder fällt, bis zu 26 Blöcke hoch.
- **Mitreisen:** Rechtsklick mit leerer Hand, zwei Plätze. Er lässt sich nicht lenken und ist etwa so schnell wie ein Spieler zu Fuß. Wer hoch oben absteigt, bekommt eine Minute Langsamen Fall.
- **Himmelsambra:** Wer eine Minute mitreist, bekommt ein Stück, pro Spieler und Wal einmal. Benutzt ruft sie einen Wal, der eine Minute lang neben dem Rufenden wartet. Das geht ab Höhe 120, unter freiem Himmel und außerhalb des Heimatlands, also auch ohne Flug von einem Gipfel aus.
- Getroffen wirft er Reisende ab und steigt davon. Erlegt: 1–2 Himmelsambra.

**Schäfchenwolke** (Ring 2, 8 Leben)
- Ein kleines Schaf, dessen Vlies eine Wolke ist. Die Herde hüpft auf der Wolkendecke (Höhe 196) von Wolke zu Wolke und grast. Bei Regen tropft es aus ihr.
- **Scheren:** 1–3 Wolkenflaum, direkt ins Inventar. Das Vlies wächst in 3 Minuten nach.
- **Wolkenflaum:** benutzt 10 Sekunden Langsamer Fall, auch mitten im Sturz. Danach 5 Sekunden Abklingzeit.
- **Begleiter:** Im Umkreis von 48 Blöcken schließen sie sich einem Wolkenwal an. Reist jemand auf ihm mit, kommen sie bis auf Armlänge heran und lassen sich von dort scheren.
- Getroffen flieht die ganze Herde nach oben.

**Wolkenotter** (Ring 4, 14 Leben)
- Ein langer Otter in den Farben des Abendhimmels, mit Wolkenkragen und Wolkenbausch am Schwanz. Er schwimmt in Wellen durch die Wolkendecke, dreht sich dabei um sich selbst und umkreist zeitweise, wer dort oben unterwegs ist.
- **Freundschaft:** Mit Fisch gefüttert bleibt er 10 Minuten lang ein Freund und in der Nähe, solange man höher als 120 ist.
- **Auffangen:** Fällt sein Freund mehr als 6 Blöcke tief, taucht er aus bis zu 64 Blöcken Entfernung hinterher und fängt ihn auf: 20 Sekunden Langsamer Fall. Danach braucht er 30 Sekunden Pause. Gleiten und Kreativflug zählen nicht als Sturz.
- Getroffen flieht er nach oben. Schlägt ihn sein Freund, endet die Freundschaft. Erlegt: 1 Wolkenflaum, mit Plünderung bis zu 1 mehr je Stufe.

**Spawn:** Alle drei kommen über einen eigenen Spawner (`"orte": ["wolken"]`), nur für Spieler ab Höhe 120: Von weiter unten verdecken die Wolken die Sicht. Alle 5 Sekunden gibt es eine Chance von 20 %. Im Umkreis von 128 Blöcken leben höchstens 1 Wal, 6 Schäfchenwolken und 6 Wolkenotter. Sie nehmen anderen Wesen keinen Spawnplatz weg. Front, Biom und Jahreszeit gelten wie überall.

**Verhältnis zum Flugbann:** Keine der drei Arten bannt. Mitreisen auf dem Wal zählt nicht als Fliegen, Himmelsjäger beachten Reisende also nicht. Der Wal ist damit bewusst ein Weg am Flugbann vorbei (vom User bestätigt, 2026-12-16).

### Höhle und Küste (2026-12-21)

> Zehn Wesen für Höhlen, Seen und Küsten, vor allem in Familien mit bisher wenigen Vertretern (Bären, Spinnentiere, Schlinger, Lurche, Hünen, Himmelsrochen, Laufvögel, Aasgänger). Alle Zahlen sind **Startwerte**. Testplan: [testplans/fremde-hoehle-kueste.md](testplans/fremde-hoehle-kueste.md).
>
> **Neue Orte im Spawner** (Datenfeld `orte`):
> - `see`: stehendes Wasser an Land, also Wasser in allen Biomen außer Ozean, Tiefsee, Fluss und Strand (auch Sumpf). Wasserwesen mit `wasser` kommen dort weiter vor.
> - `hoehlensee`: Wasser unter Tage, über dem Höhlenluft ohne Himmel steht. Wasser unter dem Meer zählt nicht.
> - `hoehle`: nie an der Oberfläche. Allein heißt das Untergrund und tiefer Untergrund, zusammen mit `tiefer_untergrund` nur unter Höhe 0. Das bisherige `untergrund` allein lässt ein Wesen weiter auch an der Oberfläche spawnen.

**Höhlenbär** (Ring 3, Bären, neutral, groß, 80 Leben, Ort `hoehle`)
- Fast schwarzbraun, mit hohem Stirnbuckel, Kalkstaub auf dem Buckel und bleichen Krallen.
- Spawnt schlafend unter Tage, das ganze Jahr. Wer nicht schleicht und näher als 5 Blöcke kommt, weckt ihn je Sekunde mit 10 %, ein Treffer immer. Geweckt brüllt er und greift wütend an wie der Aschbär. Nach 60 Sekunden ohne Ziel legt er sich unter Dach wieder hin.
- Drops: Bärenfell (1–3), Knochen.

**Grubenweberin** (Ring 3, Spinnentiere, feindlich, 22 Leben, Ort `hoehle`, nur im Dunkeln)
- Schiefergraue Höhlenspinne mit rostroten Binden und blinden, milchigen Augen. Klettert an Wänden.
- Ohne Ziel spannt sie alle 20 Sekunden ein Spinnennetz in einen Gang (höchstens 3 Blöcke weit, an eine Wand, höchstens 4 Netze um sie). Nur im Dunkeln, nie an bewohnten Orten, nur mit der Spielregel `mobGriefing`. Im eigenen Netz bleibt sie nicht hängen. Biss: 3 Sekunden Langsamkeit II.
- Drops: Faden, **Grubenseide** (Rezept: 3 Grubenseide und 1 Faden ergeben 2 Leinen).

**Höhlenaal** (Ring 3, Schlinger, feindlich, 16 Leben, Ort `hoehlensee`)
- Blassrosa, blind, mit langen Barteln und Sinnesporen an den Flanken.
- Greift an, wer sich in 8 Blöcken im Wasser bewegt. Wer schleicht oder stillhält, bleibt unbemerkt. Hält das Ziel 2 Sekunden still, verliert er es.
- Drops: Schlingerschuppe (0–1).

**Grundhüne** (Ring 4, Hünen, neutral, groß, 160 Leben, Orte `tiefer_untergrund` und `hoehle`)
- Gebückter Riese aus grauem, rissigem Stein mit Erzadern. Er trägt die Merkmale der Hünen wie der Riese: bemooste Felsbrocken auf den Schultern, Gürtel und Fellschurz, helle Augen (hier mit glimmender Iris), Nase und einen Staubbart mit zwei Zöpfen, in die Erzringe geflochten sind. Etwa 3 Blöcke hoch, damit er in Höhlen passt.
- Spawnt schlafend im Sitzen. Jeder Block, den ein Spieler (nicht kreativ) in 12 Blöcken abbaut, stört ihn, nach 12 wacht er auf und greift den letzten Gräber an. Alle 10 Sekunden vergisst er einen Schlag. Ein Treffer weckt ihn sofort. Wach kämpft er 60 Sekunden wie der Riese (Felswurf, Stampfen), nie an bewohnten Orten, dann setzt er sich wieder, sobald er kein Ziel mehr hat.
- Drops: Riesenknochen (2–4), Roheisen (0–2).

**Riffschlinger** (Ring 2, Schlinger, feindlich, 24 Leben, warme und lauwarme Meere)
- Olivgrüne Muräne mit gelben Tupfen und vorstehenden gelben Augen.
- Lauert an seinem Spawnplatz und schwimmt nicht umher. Beute im Wasser näher als 4 Blöcke: Er schnellt vor und beißt (6 Schaden). Entfernt sie sich mehr als 8 Blöcke von seinem Platz, kehrt er zurück.
- Nach einem Fisch ist er 3 Minuten satt und lässt andere ziehen, Spieler nicht. Das gilt auch für Moorschlinger und Höhlenaal (2026-12-23, Startwert).
- Drops: Schlingerschuppe (1–2), Tropenfisch.

**Grundrochen** (Ring 2, Himmelsrochen, passiv, 14 Leben, Meere)
- Der junge Wolkenrochen: gleiche Gestalt und gleiches Gesicht (breites Lächeln, Augen an den Vorderkanten), aber sandfarben mit wolkenweißen Flecken. Liegt am Grund und weicht Schwimmern aus.
- Bei Gewitter unter offenem Himmel steigt er mit 2 % je Sekunde auf und wird über dem Wasser zum Wolkenrochen.
- Drops: Wolkenhaut (30 %, nur wenn ein Spieler ihn erlegt).

**Strandläufer** (Ring 1, Laufvögel, passiv, 4 Leben, Strand, am Tag, Schwarm 4–7)
- Die kleinsten Laufvögel, gebaut wie Staub- und Riesenläufer (langer Hals, hohe Beine, Federschopf, Schwanzfächer), aber perlgrau mit weißem Bauch, schwarzem Schnabel und schwarzen Beinen. Der ganze Schwarm rennt vor Spielern weg, die näher als 6 Blöcke kommen und nicht schleichen. Fliegen nicht. Sonst läuft er gemeinsam an der Wasserlinie entlang, einer führt, die anderen folgen (2026-12-23).
- Drops: Federn, rohes Hähnchen.

**Tanggräber** (Ring 2, Aasgänger, neutral, 16 Leben, Strand)
- Struppiger Aasfresser, wie der Grabwühler mit heller Kopfmaske, zwei dunklen Streifen und langen hellen Grabkrallen vorn. Braunes Fell mit Tangsträhnen und einer Muschel.
- Gräbt alle 30 bis 60 Sekunden auf Sand oder Kies und lässt einen Fund liegen. Gewichte: Seetang 30, Knochen 20, Faden 14, Seegras 10, Eisenklumpen 10, Goldklumpen 6, Prismarinscherbe 5, Prismarinkristalle 3, Nautilusschale 2. Der Boden bleibt unverändert.
- Vor dem Graben sucht er eine sandige Stelle am Wasser, wenn in 8 Blöcken eine ist (2026-12-23).
- Drops: Seetang (1–3), Knochen.

**Glockenweberin** (Ring 2, Spinnentiere, neutral, 14 Leben, Ort `see`)
- Olivbraune Wasserspinne, gebaut wie Eis- und Grubenweberin (gestufter Hinterleib mit Querbinden, Gelenke an den Beinen). Silbrige Haare halten einen dünnen Luftfilm auf dem Hinterleib, unter dem Vorderleib hängt eine kleine, durchscheinende Luftglocke aus Seide.
- Spieler im Wasser näher als 2,5 Blöcke bekommen jede Sekunde 90 Luft (etwa 3 Blasen) zurück. Wer sie angreift, wird gebissen (3 Sekunden Gift) und bekommt keine Luft mehr.
- An Land atmet sie weiter und läuft zum Wasser zurück (2026-12-23). Vorher erstickte sie dort wie ein Fisch. Unter Wasser ertrinkt sie nicht (behoben in 0.4.1).
- Drops: **Glockenseide** (2 Glockenseide und eine Glasflasche ergeben einen langen Trank der Wasseratmung), Faden.

Das **Menschenfischlein** (verborgene Art der Lurche) steht in [03-bestiarium.md](03-bestiarium.md), Abschnitt 5e.

### Sumpf (2026-12-21)

> Vier Wesen für den Sumpf, der bisher kaum eigene Wesen hatte, alle in Familien mit wenigen Vertretern. Jedes ist aus dem Modell eines Geschwisters abgeleitet und sieht seiner Familie ähnlich. Dazu kommt der Unkenkönig als seltene Art ([03-bestiarium.md](03-bestiarium.md), Abschnitt 5f). Das Kryptidenpaket mit Bilwis, Rasselbock, Buschgroßmutter und Gütel steht in [10-kryptiden.md](10-kryptiden.md). Alle Zahlen sind **Startwerte**. Testplan: [testplans/fremde-sumpf-kryptiden.md](testplans/fremde-sumpf-kryptiden.md).

**Moorbär** (Ring 2, Bären, neutral, groß, 60 Leben, Sumpf)
- Gebaut wie der Aschbär, aber mit nassem, dunkel olivbraunem Fell, Algensträhnen und Entengrütze auf dem Rücken.
- Nie hungrig auf Spieler. Steht er im flachen Wasser, schlägt er alle 45 bis 90 Sekunden nach einem Fisch (70 % Kabeljau, sonst Lachs). Jeden zweiten lässt er liegen. Ist ein Fisch fällig, watet er dafür in flaches Wasser in 10 Blöcken Umkreis (Startwert). Er jagt Moorgänger, die ihm zu nahe kommen.
- Drops: Bärenfell (1–2), Kabeljau (0–2).

**Nebelspinne** (Ring 2, Spinnentiere, feindlich, 18 Leben, Sumpf)
- Gebaut wie die Grubenweberin, aber nebelgrau, mit Tauperlen auf dem Hinterleib und roten Augen.
- Am hellen Tag ohne Regen ist sie unsichtbar, solange sie niemanden jagt. Nachts und bei Regen spannt sie Netze dicht über das Wasser, nicht an bewohnten Orten. Ihr Biss macht 3 Sekunden langsam.
- Drops: Faden (1–2), Spinnenauge (50 %).

**Moorschlinger** (Ring 2, Schlinger, feindlich, 26 Leben, Sumpfwasser)
- Gebaut wie der Uferschlinger, aber schwarzbraun mit Schlammflecken, trüben roten Augen und zwei Barteln.
- Lauert wie der Riffschlinger an seinem Platz (Beute näher als 4 Blöcke). Wen er beißt, den zieht er ein Stück unter Wasser (2 Sekunden langsam). Er jagt auch Moorgänger im Wasser.
- Drops: Schlingerschuppe (1–2).

**Moorläufer** (Ring 1, Laufvögel, passiv, 6 Leben, Sumpf, am Tag, 2–4)
- Eine Schnepfe, gebaut wie der Staubläufer: braun mit hellen Längsstreifen, sehr langer, gerader Schnabel.
- Scheu wie der Strandläufer: Die Gruppe rennt vor Spielern weg, die näher als 6 Blöcke kommen und nicht schleichen.
- Drops: Federn, rohes Hähnchen.

### Drachen (2026-12-22)

Flugdrache (Ring 1), Schuppling und Schuppenältester (Ring 2) und Glutsalamander (Ring 3) stehen mit allen Werten in [12-drachen.md](12-drachen.md), Abschnitt 10, Lindwurm (Ring 3) und Schwingdrache (Ring 4) in Abschnitt 11, Hortdrache, Hortwächter und Jungdrache (Ring 4) in Abschnitt 12. Der Wyrm (Ring 3) und die zahmen Drachenverwandten stehen in [13-echte-drachen.md](13-echte-drachen.md), Abschnitt 17.

### Nether (0.11.0, 2026-12-30)

Rußbock, Schlackenkröte und Pechkrähe (Vorhölle), Kettenhund, Büßer, Klagewurz und Rauchfalter (Aschenland) stehen mit allen Werten in [15-welle10a-nether.md](15-welle10a-nether.md), Abschnitt 5. Glutrochen und Säulengänger (Tiefe Glut, 0.12.0), Versunkener und Namenloser (Verdammnis, 0.12.0) stehen in [16-welle10b-nether.md](16-welle10b-nether.md), Abschnitt 2, der Boss **Sündenbock** dort in Abschnitt 5. Aschenhase, Warzling, Schwammbär, Wirrhirsch, Seelenschlinger und Glutreiher (0.13.0) stehen in [17-nether-nachschub.md](17-nether-nachschub.md). Das Höllenwerk mit Glutbalg, Flammenrad, Dreigesicht, Greifling, Kettenlaterne und Scherbenkern (0.14.0) steht in [18-nether-eigene.md](18-nether-eigene.md).

Blinkhase, Chorusbock, Leerenqualle (Splitterland), Steinsetzer und Versatzwolf (Die Stille), Leerenrochen, Schalenwanderer und Halbgesicht (Tiefe Leere), Vergessener und Abgrundwal (Das Vergessen) aus dem End stehen in [19-welle10c-end.md](19-welle10c-end.md), Abschnitt 4.

## 4. Neue Gegenstände (Überblick)

Alle Rezepte und die Verwendung der übrigen Materialien stehen in [07-ausruestung.md](07-ausruestung.md).

| Gegenstand | Quelle | Verwendung |
|---|---|---|
| Moosfell | Moosbock | Kälteschutz-Kleidung |
| Dornenfaser | Dornling | Stachelfallen, Dornen-Rüstung |
| Distelfell | Distelhase | Stiefel für höheren Sprung |
| Krähenfeder | Aschkrähen | Pfeile mit höherer Reichweite |
| Sporenbeutel | Pilzling | Dünger für Ackerland |
| Vogelscheuche (Block, kein Drop) | Rezept aus Kürbis, Heuballen und Stöcken | Schützt Felder vor Aschkrähen |
| Geweih | Sporenhirsch | Werkzeugmaterial |
| Moorherz | Moorgänger | Curios: Wasseratmung im Sumpf |
| Grubenseide | Grubenweberin | Leinen |
| Glockenseide | Glockenweberin | Trank der Wasseratmung |
| Unkenkrone | Unkenkönig (legt sie auf ein weißes Tuch) | Wer sie bei sich trägt, hat Glück |
| Rasselbockgeweih | Rasselbock (Abwurf im Frühling) | 6 Knochenmehl |
| Olmhaut | Menschenfischlein | Trank der Nachtsicht |
| Glutglas | Glutfalter | Lichtquelle, Feuerresistenz |
| Panzerplatte | Sandläufer | Projektilschutz-Rüstung |
| Steinschuppe | Steinschild | Rüstungsmaterial |
| Harz | Rindenhüter | Kleber, langbrennende Fackeln |
| Schlingerschuppe | Uferschlinger | Rüstung für schnelles Schwimmen |
| Lichtgelee | Lichtqualle | Lichtquelle unter Wasser |
| Flüsterstaub | Flüsterer | Wesen durch Wände sehen |
| Frostessenz | Schneegeist | Frostwaffen, Kälteresistenz |
| Weidenherz | Weidenmutter | Curios: Regeneration in der Natur |
| Leuchtdrüse | Tiefenschleicher | Licht, das nicht anlockt |
| Falkenei | Sturmfalke | Ausbrüten, Späher-Begleiter |
| Bärenfell | Aschbär | Warme Rüstung |
| Gezeitenperle | Gezeitenschlinge | Unterwasser-Ausrüstung |
| Riesenknochen | Riese | Dekoblöcke, schwere Werkzeuge |
| Wandlerhaut | Wandler | Tarnungsrüstung |
| Frostseide | Eisweber | Leichte Rüstung, Bögen |
| Schattenessenz | Schattenläufer | Teleport-Ausrüstung |
| Kristallsplitter | Kristallhäuter | Verzauberung, Schmuck |
| Wolkenflaum | Schäfchenwolke (Scheren) | Benutzen: 10 Sekunden Langsamer Fall |
| Himmelsambra | Wolkenwal (Mitreisen) | Benutzen: ruft einen Wolkenwal |
| Rußfell | Rußbock | Aschentreter, schwarzer Farbstoff |
| Rauchfleisch | Rußbock | Essen (6 Hunger) |
| Schlackenkruste | Schlackenkröte | Krustenschild, Brennstoff für 12 Gegenstände |
| Pechfeder | Pechkrähe | Pechpfeile |
| Kettenglied | Kettenhund | Kettenleine, Kette |
| Klagewurzel | Klagewurz | Wurzelpfeife |
| Rauchstaub | Rauchfalter | Falterlaterne |
| Bußstein | Büßermal | Talisman: Kettenhunde jagen den Träger nicht |
| Gluthaut | Glutrochen (Füttern) | Glutsalbe |
| Basaltkern | Säulengänger | Säulenherz |
| Schwarzglut | Versunkener, Sündenbock | Rettungsanker |
| Geliehene Stimme | Namenloser | Stimmenglas |
| Hornhelm | Sündenbock, erschlagen | Helm, fängt Rammstöße ab |
| Sühneglocke | Sündenbock, erlöst | Beruhigt Verfluchte |
| Dornenkrone, Glutkern, Krähenauge, Leitwolfzahn | Fremdfürsten | Talisman (Curios) oder Nebenhand: Schutz und Achtung der Verwandten (Startwerte, siehe „Fremdfürsten“) |

## 5. Zähmbare Wesen (Überblick)

| Wesen | Wie | Nutzen |
|---|---|---|
| Moosbock | Moos füttern | Scheren (Moosfell), Zucht |
| Verfluchte des Nethers | Seelenbalsam, wenn sie geschwächt sind | Werden wieder zu dem Tier, das sie waren ([16-welle10b-nether.md](16-welle10b-nether.md), Abschnitt 4) |
| Aschkrähe | Samen | Bringt Kleinkram |
| Frostwolf | Welpe aus der Höhle | Begleiter, immun gegen Unterkühlung |
| Sporenhirsch | Beeren | Reittier im Wald |
| Hornträger | Weizen | Lasttier mit Inventar |
| Bernsteinkäfer | Bruchstein | Erz-Nuggets |
| Sturmfalke | Falkenei ausbrüten | Späher, markiert Feinde |
| Riesenläufer | Melonen | Schnellstes Reittier |

## 6. Offene Punkte

1. ~~Wirkung der Fürsten-Items bestätigen.~~ Bestätigt (User, 2026-12-19).
2. Kampfwerte pro Wesen (werden beim Testen abgestimmt).
3. ~~Rezepte und Wirkungen der Ausrüstung bestätigen.~~ Bestätigt (User, 2026-12-19, [07-ausruestung.md](07-ausruestung.md), Abschnitt 9).
4. ~~Prüfen, ob Iron's Jewelry Rezepte von außen zulässt (Kristallsplitter).~~ Geklärt: Der Mod nimmt eigene Schmuckmaterialien an ([07-ausruestung.md](07-ausruestung.md), Abschnitt 8).
5. ~~Wolkenwal, Schäfchenwolke und Wolkenotter: Werte bestätigen.~~ Bestätigt (User, 2026-12-19).
6. Höhle und Küste (2026-12-21): Alle Werte sind Startwerte. Zu prüfen: Weckchance des Höhlenbären, Lärmschwelle des Grundhünen (12 Blöcke), Netzabstand der Grubenweberin, Aufstiegschance des Grundrochens, Fundgewichte des Tanggräbers und die Luftmenge der Glockenweberin.
7. Sumpf und Kryptiden (2026-12-21): Alle Werte sind Startwerte. Zu prüfen: Fischpause des Moorbären, ob die Nebelspinne am Tag zu unfair ist, die Zugkraft des Moorschlingers, der Hof des Unkenkönigs (16 Blöcke), die Grenze der Buschgroßmutter (8 Stämme in 32 Blöcken), der Abstand der Bilwisschnitte und die Klopfweite des Gütels (6 Blöcke).
8. ~~Verhalten geprüft (2026-12-22), fünf Punkte offen.~~ Entschieden (2026-12-22, vom User an Claude übertragen). Alle Zahlen sind Startwerte:
   - **Kryptiden** verschwinden erst, wenn niemand in 24 Blöcken ist **und** niemand hinsieht ([10-kryptiden.md](10-kryptiden.md), Abschnitt 2). Sonst löste sich ein Kryptid auf, während man es durchs Fernrohr beobachtet.
   - **Uferschlinger und Gezeitenschlinge** holen ihre Beute jetzt ein und beißen dafür nur noch alle 2 Sekunden statt jede Sekunde. Schaden und Reichweite bleiben. Der Höhlenaal bleibt unverändert: Wer stillhält oder schleicht, den verliert er. Zu prüfen: ob sich der Abstand im Spiel richtig anfühlt.
   - **Dornlinge** umzingeln ihr Ziel jetzt wirklich.
   - **Aberrationen und das Gefolge der Fremdfürsten** lassen Spieler an bewohnten Orten auch nach dem Spawnen in Ruhe ([08-aberrationen-und-jenseitige.md](08-aberrationen-und-jenseitige.md), Abschnitt 1).
   - **`mobGriefing`** gilt jetzt auch für Aschkrähen an Feldern, den Gnom und die Setzlinge des Rindenhüters. Der Knochenhort bleibt ausgenommen (Abschnitt 1.2).
9. Beziehungen (2026-12-23, Abschnitt 1.6): Alle Werte sind Startwerte. Zu prüfen: Jagen die Räuber zu oft oder zu selten? Bleibt genug Beute übrig? Passen die Paare in den Tags?
