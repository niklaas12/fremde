# Wesen der Fremde – Anbindung an andere Mods (Stand 2026-12-21)

Die Fremde dockt an Mods aus dem Pack an, damit ihre Wesen und Materialien dort mitspielen: Getränke in der Brauerei, Waffen mit Better Combat, Köder für Tide, Licht mit LambDynamicLights. Alle Anbindungen sind **weich**: Fehlt eine Mod, startet die Fremde trotzdem, und die Anbindung entfällt. Code steht im Paket `kompat`, Daten und Bilder schreibt `werkzeuge/kompat.py` (`python werkzeuge/gen.py kompat`).

Werte, die nicht im Abschnitt „Entschieden“ einer anderen Doku stehen, sind **Startwerte**.

## 1. Getränke (Let's Do Brauerei)

Zehn Getränke aus Materialien der Wesen. Qualität (Sterne), Reifung und Trunkenheit kommen von der Brauerei. Biere stehen im Bierkrug, Brände in der Glasflasche, je Block drei wie bei den Getränken der Brauerei.

| Getränk | Kessel | Zutaten (dazu Hefe aus Farm & Charm) | Wirkung | Grunddauer |
|---|---|---|---|---|
| Fremdhonig-Met | Holz | Fremdhonig, getrockneter Hafer | `brewery:stoutheart` | 30 s |
| Glimmbräu | Holz | Glimmsporen, getrocknete Gerste | Nachtsicht | 30 s |
| Wolkenweizen | Holz | Wolkenflaum, getrockneter Weizen | Langsamer Fall | 30 s |
| Bernsteinbräu | Holz | Bernsteinsplitter, Hopfen | `brewery:mining` | 30 s |
| Glutbrand | Kupfer | Glutschleim, getrocknete Gerste | Kälteschutz | 60 s |
| Frostkorn | Kupfer | Frostessenz, getrockneter Weizen | Hitzeschutz | 60 s |
| Theriakbitter | Kupfer | Tatzelwurmschuppe, Hopfen | Giftfest | 60 s |
| Mondschein | Netherit | Mondsplitter, getrockneter Mais | Mondsegen | 60 s |
| Sternhagel | Netherit | Sternstaub, getrockneter Hafer | Himmelssegen | 60 s |
| Gelber Absinth | Netherit | Gelbes Tuch, Farn | Gelber Rausch | 60 s |

- **Dauer:** Die Grunddauer gilt wie bei der Brauerei: ein Drittel ohne Stern, 1-, 3- und 5-fach mit einem bis drei Sternen, 7-fach gereift.
- **Sternhagel** macht doppelt so schnell betrunken (eine Stufe mehr, höchstens Stufe 5). Wen die Brauerei gar nicht betrunken macht (Einstellung, Rüstung), den auch Sternhagel nicht.
- **Gelber Absinth** wirkt wie das Gelbe Zeichen ([08-aberrationen-und-jenseitige.md](08-aberrationen-und-jenseitige.md)): Aberrationen und Jenseitige lassen einen in Ruhe. Der Preis ist derselbe, Entrückung I.
- Die Rezepte gelten nur, wenn die Brauerei geladen ist.

## 2. Waffen und Werkzeug (Better Combat, LiteMiner, VeinMiner)

**Better Combat:** Jede Nahkampfwaffe der Fremde hat Schlagdaten.

| Waffe | Art bei Better Combat |
|---|---|
| Geweihklinge, Frostklinge | Schwert |
| Wurmzahnspeer | Speer |
| Stacheldolch | Dolch |
| Geweihaxt | Axt |
| Riesenhammer | Hammer (zweihändig) |
| Riesenkeule | eigene: zweihändig, Reichweite +0,25, zwei Querschwünge (je 0,8-fach) und ein schwerer Schlag (1,4-fach) |
| Gliederkette | Peitsche: einhändig, Reichweite +0,5. Der gerade Hieb trifft die ganze Linie, wie ohne Better Combat der zweite Treffer. Dazu ein Querschwung (0,7-fach) |

**LiteMiner:** Der Riesenhammer steht auf der Liste der ausgenommenen Werkzeuge (`liteminer:excluded_tools`), denn er schlägt schon selbst 3 × 3.

**VeinMiner:** Der Riesenhammer schlägt 3 × 3 nur an dem Block, auf den der Spieler blickt. Baut VeinMiner (oder eine andere Mod) mit dem Hammer eine Erzader ab, löst nicht jeder Block der Ader noch einmal 3 × 3 aus. Ohne solche Mods ändert sich nichts.

## 3. Tees (Let's Do Herbal Brews)

Drei Tees aus dem Teekessel, in einer einzelnen Tasse auf dem Unterteller. Wirkung und Dauer schreibt der Kessel in die Tasse, der Nährwert entspricht den Tees von Herbal Brews.

| Tee | Zutat (dazu Glasflasche) | Tassen | Wirkung | Dauer |
|---|---|---|---|---|
| Hainblütentee | Hainblüte | 4 | Regeneration | 30 s |
| Morcheltee | Morchelsporen | 2 | Genügsamkeit | 5 min |
| Rübezahls Kräutertee | Rübezahls Laub | 4 | Kälteschutz und Hitzeschutz | 8 min |

## 4. Iron's Spellbooks

Frostwesen widerstehen Eiszaubern und fürchten Feuerzauber, Glutwesen umgekehrt. Iron's gibt jedem Lebewesen je Zauberschule einen Widerstand; die Fremde ändert ihn beim Erscheinen des Wesens.

- Zauber der eigenen Schule: halber Schaden.
- Zauber der Gegenschule: ein Viertel mehr Schaden.
- **Frostwesen:** Firnbär, Eisweber, Leitwolf, Frostwolf, Reifgams, Schneehermelin, Schneegeist, Frostmotte, Eiskauz.
- **Glutwesen:** Glutfalter, Glutmade, Glutschakal, Glutwurm, Aschbär, Flimmergeist.

Die Listen sind die Tags `#fremde:frostwesen` und `#fremde:glutwesen`.

## 4a. Besatz (TrimsEffects)

TrimsEffects gibt Rüstung mit Besatz eine Wirkung, sobald mindestens drei Teile dasselbe Muster tragen: Stufe 1 mit drei Teilen, Stufe 2 mit vier. Normalerweise hängt die Wirkung am Muster. Für die zehn Besatzmaterialien der Fremde hängt sie am Material und ersetzt die Wirkung des Musters (Startwerte):

| Material | Wesen | Wirkung |
|---|---|---|
| Silbermoos | Silberbock | Sprungkraft |
| Nordlichtfell | Nordlichtwolf | Kälteschutz |
| Bernstein | Bernstein- und Juwelkäfer | Resistenz |
| Kristall | Kristall- und Prismenhäuter | Eile |
| Mond | Mondhirsch | Nachtsicht |
| Tiefenperle | | Wasseratmung |
| Prachtfeder | Prachtläufer | Schnelligkeit |
| Nahtgarn | Stückwerk | Regeneration |
| Gelbes Tuch | Fahler Gast | Unsichtbarkeit |
| Mantelfetzen | König in Gelb | Stärke |

- TrimsEffects liest keine Daten aus Mods, nur seine Config. Deshalb liegt die Anbindung im Pack: `Test2/config/trimseffects-config2.json`, Feld `materialEffectOverrides`. Die Datei erzeugt `python werkzeuge/gen.py kompat` vollständig (Standardwerte von TrimsEffects 2.1 plus die Tabelle oben). Ändern nur in `kompat.py` (`TRIM_WIRKUNG`), sonst überschreibt der nächste Lauf die Änderung. Ein neues Besatzmaterial ohne Wirkung lässt den Generator abbrechen.
- Die Config muss mit dem Pack auf den Server. Ohne sie gelten die Wirkungen der Muster, auch für Besatz der Fremde.
- Wie bei TrimsEffects üblich bekommen auch Wesen mit besetzter Rüstung die Wirkung (`applyToMobs`).

## 4b. Schaden nach aktuellem Leben (Apothic Attributes)

Apothic Attributes hat das Attribut **Current HP Damage**: Jeder Nahkampfschlag trifft zusätzlich mit einem Anteil der **aktuellen** Lebenspunkte des Ziels. Es kommt vor allem vom Affix **Riesentöter** (Giant Slaying) auf Waffen der Stufe Pinnacle (10 bis 25 %), dazu von Edelsteinen (bis 4 %). Wesen mit viel Leben, vor allem Fremdfürsten auf hohen Welt-Stufen (bis zum 45-fachen Leben), fielen damit in wenigen Schlägen.

**Rüstung hilft dagegen nicht.** Apothic rechnet: verbleibender Schaden = Schaden × a / (a + Rüstung), mit a = 10 bis 20 Schaden, darüber 10 + (Schaden − 20) / 2. Große Treffer gehen also fast ganz durch. Beispiel 600 Leben, 20 %: 120 Zusatzschaden, mit 20 Rüstung noch 90, mit 100 Rüstung noch 45. Bei 100 Rüstung macht ein normaler Schlag mit 10 Schaden aber nur noch 0,9.

**Umgesetzt (User 2026-12-21):** Bei Wesen der Fremde zählt für diesen Schaden höchstens **100 Leben** (Startwert). Der Treffer wird im Verhältnis 100 / aktuelles Leben gekürzt. Ein Riesentöter mit 25 % gibt dann höchstens 25 Zusatzschaden je Schlag. Wesen mit bis zu 100 Leben trifft er unverändert. Andere Mobs im Pack bleiben unberührt.

- Einstellung: `weltstufen.currentHpDeckel` in der Config der Fremde (0 schaltet den Deckel ab).
- Code: `kompat/Riesentoeter`. Erkennt den Schadenstyp `apothic_attributes:current_hp_damage` über seinen Schlüssel, ohne Code-Abhängigkeit. Ohne Apothic Attributes passiert nichts.

Weitere Regeln gegen starke Ausrüstung, auch gegen das Affix „Executing“, stehen in `02-wesen.md`, Abschnitt 1.7.

## 5. Tarnung (Jade, JourneyMap)

Getarnte Wesen bleiben getarnt, auch mit Hilfsmitteln.

- **Jade:** Der Wandler erscheint als das Tier, das er vorgibt. Alle anderen getarnten Wesen zeigt Jade gar nicht an.
- **JourneyMap:** Getarnte Wesen erscheinen nicht auf dem Radar.

## 6. Listen der Wesen

Der Generator ordnet jede Art nach ihren Daten (Verhalten, Typ, Ring, Klasse, Größe) in die Listen anderer Mods ein. Neue Wesen landen von selbst richtig, sobald `gen.py kompat` läuft. Ein Test prüft dieselben Regeln.

| Liste | Mod | Wer darauf steht |
|---|---|---|
| `carryon:entity_blacklist` | Carry On | Alle, die nicht tragbar sind. Tragbar sind nur friedliche, gewöhnliche Arten bis 1 Block breit und 1,3 Blöcke hoch. Teile, Gefolge und Geschosse nie. Dazu der Flugdrache: Schleichen und Rechtsklick mit leerer Hand setzt ihn auf die Schulter |
| `c:capturing_not_supported` | alle Fangmods | wie bei Carry On, aber ohne den Flugdrachen |
| `c:bosses` | alle | Fremdfürsten und Jenseitige |
| `c:teleporting_not_supported` | alle, etwa Rifts & Relics | Fremdfürsten, Jenseitige und Abkömmlinge ohne eigene Art (Glied, Brutling, Jagdhund, Dornenranke, Eisnetz). Sie leben nur in der Oberwelt: Die Fremde bricht für Arten auf dieser Liste jeden Dimensionswechsel ab, auch durch ein Netherportal. Ohne die Sperre würde ein Fürst, der im Nether stirbt, seine Region nicht beruhigen |
| `apothic_spawners:blacklisted_from_spawners` | Apothic Spawners | Seltene, Aberrationen, Jenseitige, Kryptiden, Einbrecher und Fremdfürsten: Sie gehören nicht in einen Spawner |
| `minecolonies:hostile` | MineColonies | Feindliche Arten, die Wachen angreifen sollen. Nicht dabei: Fremdfürsten, Aberrationen, Jenseitige, Unverwundbare, zähmbare Arten (Wachen gehen nur nach der Art und würden auch gezähmte angreifen) und der Wandler (Wachen sollen ihn nicht verraten) |
| `wildernature:bounty_huntable/…` | Wilder Nature | Kopfgeld für gewöhnliche Arten bis Ring 2, ohne Große, Unverwundbare, Geistwesen und Wolkenwesen. Feindliche unter „aggressive“, neutrale unter „defensive“, friedliche unter „neutral“. Fremdfürsten unter „boss“ |

Dazu bei Carry On die Blöcke Knochenhort, Lichtnische und Spur: Sie lassen sich nicht tragen.

## 7. Köder und Verzauberungstisch (Tide, Apothic Enchanting)

**Tide-Köder:**

| Köder | Glück | Tempo |
|---|---|---|
| Leuchtdrüse | 0 | 2 |
| Glimmhaut | 1 | 1 |
| Glutschleim | 0 | 1 |

Zum Vergleich: Tides eigene Köder liegen zwischen 0 und 2.

**Apothic Enchanting:** Vier Blöcke der Fremde zählen am Verzauberungstisch.

| Block | Quanta | Arcana |
|---|---|---|
| Prismenkristall | 1 | 2 |
| Knochenhort | 2 | 0 |
| Bernsteinblock | 0,5 | 0,5 |
| Reiflaterne | 0 | 0,5 |

Keiner hebt Eterna, die Höchststufe bleibt also bei den Regalen.

## 8. Licht (LambDynamicLights)

Leuchtende Wesen und Gegenstände werfen mit LambDynamicLights Licht, auch in Bewegung. Die Daten liegen unter `assets/fremde/dynamiclights` und wirken nur im Client.

**Wesen:** Es leuchten die Arten, die auch selbst voll leuchtend gezeichnet werden, dazu der Bergmönch mit seiner Grubenlampe.

| Wesen | Licht |
|---|---|
| Neumondqualle | 15 |
| Bergmönch | 14 |
| Irrlicht, Lichtqualle | 12 |
| Sternling | 10 |
| Glutfalter | 10, bei Regen und im Wasser 4 |
| Mondhirsch, Glimmaal | 8 |
| Echoschnecke | 6 |

**Gegenstände** leuchten in der Hand, auf dem Boden und im Rahmen.

| Gegenstand | Licht |
|---|---|
| Grubenlampe, Reiflaterne, Glutglas, Lichtgelee, Glimmsporen, Prismenkristall | so hell wie der Block |
| Leuchtdrüse, Lichtquallen-Eimer | 12 |
| Glimmhaut | 10 |
| Sternstaub | 8 |
| Glutstaub | 8, erlischt im Wasser |
| Mondsplitter, Sternenschuppe | 6 |
| Glutschleim | 6, erlischt im Wasser |
| Flimmerstaub | 5 |

Bergmönch, Leuchtdrüse, Glimmhaut und Lichtgelee standen schon in [02-wesen.md](02-wesen.md) fest. Leuchtdrüse, Glimmhaut und Lichtgelee leuchten auch unter Wasser.

## 9. An anderer Stelle beschrieben, und geprüft ohne Anpassung

| Mod | Wo |
|---|---|
| Ecliptic Seasons | Jahreszeit und Vorstoß: [01-grundlagen.md](01-grundlagen.md), Abschnitt 6 |
| Apotheosis | Stärke und Welt-Stufen: [01-grundlagen.md](01-grundlagen.md), Abschnitt 11 |
| MineColonies | Zivilisation durch Kolonien: [01-grundlagen.md](01-grundlagen.md), Abschnitt 12 |
| Curios, Iron's Jewelry | Talismane und Schmuck: [07-ausruestung.md](07-ausruestung.md), Abschnitte 5 und 8 |
| Elytra Slot, Caelus | Keine Anpassung nötig: Der Flugbann erkennt Gleitflug am Spieler selbst, nicht an der Brustplatte. Eine Elytra im eigenen Slot klappt genauso zu ([06-flugbann.md](06-flugbann.md)) |

## 10. Testen

- `bash werkzeuge/test.sh` prüft alles, was ohne die anderen Mods geht: Listen, Waffendaten, Rezepte, Bilder, Texte, Lichtdaten, Gelber Rausch, Riesenhammer abseits des Blicks, LiteMiner-Liste (`KompatTests`).
- `bash werkzeuge/test.sh kompat` startet zwei Testserver mit den echten Jars aus dem Pack (Liste in `build.gradle`, `kompatJars`):
  - **Kompat:** alle Tests mit den Let's-Do-Mods, Better Combat, Tide, Carry On, LiteMiner, TrimsEffects, Apothic-Mods, Jade und MineColonies. Der Lauf bekommt die Config von TrimsEffects aus dem Pack, `besatzWirkt` prüft Nachtsicht vom Mondbesatz, `riesentoeterGedeckelt` den Deckel (Dornling gegen Zombie, je 1000 Leben, 20 %).Der Test `liteminer` prüft den Riesenhammer gegen LiteMiners eigenen Tag, so fällt ein umbenannter Tag auf.
  - **Zauber:** nur `KompatModTests`, mit Iron's Spellbooks und Curios.
- Die Tests mit den echten Mods (`KompatModTests`) haben den Namensraum `fremde_kompat` und eine eigene Vorlage `leer` darin. NeoForge wählt Tests nach dem Namensraum der Vorlage aus, sonst findet der Zauber-Lauf keine Tests.
- Testspieler melden sich mit einer Verbindung an, die alle Kanäle kennt (`TestHilfe.anmelden`, `kreativer`). Sonst stürzt der Server ab, sobald eine Mod beim Betreten ungeprüft ein Paket schickt (Apothic Spawners).
- LambDynamicLights und VeinMiner lassen sich nur im Spiel prüfen: [testplans/fremde-kompat.md](testplans/fremde-kompat.md).

## 11. Umsetzung (Stand 2026-12-21)

- Umgesetzt: Abschnitte 1 bis 8.
- Durchsicht aller Mods am 2026-12-21: Abschnitt 11a.
- Neu am 2026-12-21: Licht für alle leuchtenden Wesen und Gegenstände (vorher fünf Gegenstände und der Bergmönch, ohne Generator), Absicherung für VeinMiner (LiteMiner bleibt ausgenommen), die beiden Testläufe mit echten Mods laufen wieder (Zauber-Lauf fand keine Tests, Kompat-Lauf stürzte an Apothic Spawners ab).

- Testläufe am 2026-12-21 (zuletzt mit LiteMiner 4.7.2 im Ordner): Der Zauber-Lauf ist grün (9 von 9), der Kompat-Lauf stürzt nicht mehr ab, `liteminer` ist grün. Rot sind noch:
  - ~~in allen Läufen: `fuerstenErscheinenNurInErwachterWildnis`, `erdstall`, `frostwolfUmkreistUndUnterkuehlt`~~ Geklärt 2026-12-22: Alle drei Fehler lagen in den Tests, nicht im Mod. Die Tests störten sich mit Nachbartests. Der Hinterhalt-Test fand den Leitwolf aus `kampfLeitwolf` (Höhe 138) und prüft jetzt die Auswahl `Irrlicht.hinterhaltFeinde`. Der Erdstall auf Höhe 150 hielt die Plattform von `scheuUndVerschwinden` (Höhe 220) für die Oberfläche und liegt jetzt auf Höhe 240. Den Frostwolf entfernte das Aufräumen anderer Tests im Standard-Batch (Höhe 75). Er hat jetzt einen eigenen Batch und wartet auf geladene Chunks statt auf feste 3 Ticks. Zweimal getestet, beide Male grün.
  - ~~nur mit den echten Mods: `dornenkoeniginRankenUndPflanzen`, `ruestungWirktGegenGeschosseFeuerUndHiebe`, `walTraegtReisendeUndBeschenktSie`, `schaefchenBegleitenDenWal`, `himmelsambraRuftDenWal`, `verfolgtBisZurLandung`~~ Geklärt 2026-12-22, keine echte Unverträglichkeit. Tide legt jedem neuen Spieler das Angeljournal in die Hand, der Wolkenwal nimmt nur Spieler mit leerer Hand auf: `TestHilfe.anmelden` entfernt jetzt Geschenke anderer Mods. Die Dornenkönigin hat 6 Rüstung, Apothic Attributes rechnet Rüstung stärker an, und der Test verglich Feuer (mit Rüstung) gegen Magie (ohne): Er vergleicht jetzt ohne Rüstung. Feuer schadet ihr weiter 1,25-mal so viel. Rüstung und Sturmschwinge waren in zwei von drei Läufen grün und gelten als wackelig, der Sturmschwingen-Test meldet beim nächsten Fehler seinen Stand. Kompat-Lauf danach grün (307 und 11), normaler Lauf grün (296).
  - wackelig: `rotesIrrlichtFuehrtInDenHinterhalt`, `flimmergeistSpiegeltSich`, `duenenfuchsLauschtUndGraebt`, `euleRuftNurStillenUndWarnt` (die Eule zählt jedes feindliche Wesen nahe dem Spieler, auch aus Nachbartests), dazu `sternenrochenSegenUndErlegen` („sinkt herab“, rot in einem von drei Läufen am 2026-12-22).

## 11a. Durchsicht aller Mods im Ordner (2026-12-21)

Alle 197 Jars in `Test2/mods` geprüft. Neu seit der Liste `mods.txt` sind unter anderem LiteMiner, Rifts & Relics, Nachhall, Shoppy, Construction Sticks, Cosmetic Armor, Skinsmith und Explorer's Compass.

**Umgesetzt:** Liste `c:teleporting_not_supported` mit Sperre für Dimensionswechsel (Abschnitt 6), Besatz mit TrimsEffects (Abschnitt 4a).

**Ohne Anpassung, weil die Fremde nur in der Oberwelt wirkt oder es von selbst passt:**

| Mod | Warum nichts zu tun ist |
|---|---|
| Rifts & Relics | Eigene Dungeons in sechs eigenen Dimensionen. Spawner, Unruhe, Fürsten, Flugbann und Zivilisation der Fremde wirken nur in der Oberwelt. Damit Fürsten nicht in einen Riss geraten, gibt es die neue Liste |
| Terralith, Nature's Spirit, Tectonic, Geophilic, Terraphilic, Oh The Trees You'll Grow, Dynamic Waters, YUNG's | Biome über die `c:`-Tags, geprüft in [02-wesen.md](02-wesen.md). Strukturen von YUNG's zählen wie alle gebauten Blöcke zur Zivilisation (Frage 6) |
| Lootr | Verstecke der blauen Irrlichter nutzen Lootr-Kisten ([02-wesen.md](02-wesen.md)) |
| Waystones | Zählen als Wahrzeichen der Zivilisation ([01-grundlagen.md](01-grundlagen.md), Abschnitt 8) |
| NeoOrigins | Flugbann ([06-flugbann.md](06-flugbann.md)), Drachen-Herkünfte am Drachenhort ([12-drachen.md](12-drachen.md), Abschnitt 12.6) |
| AppleSkin, Jade-Addons, JEI, Explorer's und Nature's Compass | wirken von selbst. Die Fremde hat keine eigenen Strukturen für den Kompass |
| Farmer's Delight und Delight-Mods, Let's-Do-Kochmods (Bakery, Candlelight, Wok and Bowl, Meadow, Vinery u. a.) | Die Fremde hat nur drei Speisen (Fremdhonig, Spiegelei, Gelee royale) und kein Fleisch. Getränke und Tees laufen über Brauerei und Herbal Brews (Abschnitte 1 und 3) |
| Seasonal Let's Do | regelt Let's-Do-Pflanzen, die Fremde hat nur die Hainblüte |
| Bau-, Möbel- und Deko-Mods, Leistung, Grafik, Bibliotheken, Kosmetik | keine Berührung |

**Entschieden (User 2026-12-21):** Strukturen von Nachhall zählen wie alle gebauten Blöcke zur Zivilisation, das passt erstmal. TrimsEffects angebunden. Serene Seasons und Placeable Calendar aus `Test2/mods` gelöscht.

## 12. Offene Fragen

1. Helligkeit der Wesen und der übrigen Gegenstände (Abschnitt 8) sind Startwerte. Sollen die Quallen so weit leuchten, dass sie unter Wasser ganze Höhlen erhellen?
2. Soll Glutglas im Wasser erlöschen wie Glutstaub und Glutschleim? Bisher leuchtet es überall so hell wie der Block.
3. VeinMiner: Hält der Spieler die VeinMiner-Taste, kann jeder der acht Nachbarblöcke des Hammers eine eigene Ader auslösen. Das ist dasselbe Verhalten wie mit einer Spitzhacke auf einer Ader. Reicht das, oder soll der Hammer mit VeinMiner gar nicht 3 × 3 schlagen?
4. Wirkungen und Dauer der Getränke und Tees sind Startwerte.
5. Die roten Tests aus Abschnitt 11 klären (die immer roten und die nur mit echten Mods roten sind geklärt, 2026-12-22; offen sind nur die wackeligen): Fehler im Mod, im Test oder echte Unverträglichkeit mit einer anderen Mod?
6. ~~Nachhall-Strukturen als Zivilisation?~~ Bleibt so (User 2026-12-21). Geschätzt: Werkstatt rund 50 %, Hain rund 27 %, Kapelle, Kathedrale und Grabkammer 16 bis 18 %.
7. ~~Wirkungen des Besatzes?~~ Passen so (User 2026-12-21).
8. ~~Serene Seasons?~~ Zusammen mit Placeable Calendar, das es zwingend braucht, aus `Test2/mods` und `mods.txt` gelöscht (User 2026-12-21). Die Fremde liest nur Ecliptic Seasons.
