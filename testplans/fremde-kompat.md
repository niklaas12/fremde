# Testplan – Wesen der Fremde: Anbindung an andere Mods (Stand 21.12.2026)

**Tester:** ____________  **Datum:** ____________  **Umgebung:** ____________

**Vorbereitung:** Testwelt mit dem vollständigen Modpack und OP-Rechten, nicht der Live-Server, Schwierigkeit „Normal“. Die Mod-Datei `fremde-1.21.1-0.1.0.jar` liegt im Ordner `mods` (der Spieltag der Fremde startet mit dem ersten Start). Alle Tests im **Überlebensmodus** (`/gamemode survival`) mit guter Rüstung, Schwert und Essen, außer ein Test sagt etwas anderes. Ein Ort im Unbekannten: `/tp @s 13500 100 0` (Ring 4).

**Abkürzung:** Wesen ruft man mit `/fremde spawn fremde:<name>` direkt an die eigene Position. Gegenstände gibt `/give @s fremde:<name>`.

## Tests

### 1. Licht von Wesen (LambDynamicLights)

**Wo:** eine dunkle Höhle oder nachts im Freien — **Weg dorthin:** In den Einstellungen von LambDynamicLights muss dynamisches Licht für Wesen eingeschaltet sein

- [ ] `/fremde spawn fremde:sternling`: Der Boden um ihn wird hell, das Licht wandert mit, wenn er sich bewegt
- [ ] Dasselbe mit `irrlicht` und `mondhirsch`: Beide erhellen die Umgebung, der Mondhirsch schwächer als das Irrlicht
- [ ] `/fremde spawn fremde:glutfalter` im Trockenen: Er leuchtet hell. Bei Regen (`/weather rain`) leuchtet er deutlich schwächer
- [ ] `/fremde spawn fremde:bergmoench`: Seine Lampe erhellt die Umgebung
- [ ] Unter Wasser: `/fremde spawn fremde:lichtqualle`. Das Wasser um sie wird hell
- [ ] Ein gewöhnliches Wesen ohne Leuchten, zum Beispiel `/fremde spawn fremde:distelhase`: Es wirft kein Licht

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 2. Licht von Gegenständen (LambDynamicLights)

**Wo:** dunkle Höhle — **Weg dorthin:** `/give @s fremde:leuchtdruese`, `/give @s fremde:glutstaub`, `/give @s fremde:grubenlampe`, `/give @s fremde:sternstaub`, einen Wassereimer ins Inventar

- [ ] Das soll passieren: Die Leuchtdrüse in der Hand erhellt die Umgebung
- [ ] Die Grubenlampe in der Hand leuchtet so hell wie eine aufgestellte Laterne
- [ ] Sternstaub in der Hand leuchtet schwächer als die Leuchtdrüse
- [ ] Glutstaub auf den Boden werfen (Q): Er leuchtet dort weiter
- [ ] Wasser ausgießen und mit Glutstaub in der Hand hineinsteigen: Das Licht erlischt. Mit der Leuchtdrüse in der Hand im Wasser: Sie leuchtet weiter

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 3. Riesenhammer mit LiteMiner und VeinMiner

**Wo:** eine Wand aus Stein mit einer Erzader darin (zum Beispiel Eisenerz) — **Weg dorthin:** `/give @s fremde:riesenhammer`

- [ ] Ohne VeinMiner-Taste auf Stein schlagen: Es fallen 3 × 3 Blöcke, wie gewohnt
- [ ] Geduckt schlagen: Nur ein Block fällt
- [ ] Mit gehaltener VeinMiner-Taste auf das Erz schlagen: Die Ader wird abgebaut. Um die einzelnen Erzblöcke der Ader herum entstehen **keine** weiteren 3 × 3-Löcher, nur um den angeschlagenen Block
- [ ] Die Haltbarkeit sinkt etwa um die Zahl der abgebauten Blöcke, nicht um ein Vielfaches
- [ ] Mit der Taste von LiteMiner auf Stein schlagen: LiteMiner baut nichts zusätzlich ab, es bleibt beim 3 × 3 des Hammers

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 4. Getränke (Brauerei)

**Wo:** eigene Brauerei — **Weg dorthin:** Brauereiblöcke der Brauerei-Mod aufbauen. `/give @s fremde:glimmsporen 4`, `/give @s fremde:gelbes_tuch 4`, getrocknete Gerste und Farn aus der Brauerei bzw. Vanilla, Hefe

- [ ] Glimmbräu brauen (Holzkessel: Glimmsporen, getrocknete Gerste, Hefe): Es entsteht ein Bierkrug „Glimmbräu“ mit eigenem Bild
- [ ] Den Krug aufstellen: Bis zu drei Krüge stehen auf einem Block. Trinken gibt Nachtsicht
- [ ] Gelber Absinth (Netheritkessel: Gelbes Tuch, Farn, Hefe): Glasflasche mit gelber Flüssigkeit. Der Hinweis im Tooltip sagt, dass er wie das Gelbe Zeichen wirkt
- [ ] Gelben Absinth trinken, dann `/fremde spawn fremde:stueckwerk`: Die Aberration greift nicht an. Kurz darauf zeigt sich Entrückung I
- [ ] Sternhagel (`/give @s fremde:whiskey_sternhagel`) trinken: Man wird stärker betrunken als von einem gewöhnlichen Brand der Brauerei

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 5. Tees (Herbal Brews)

**Wo:** Teekessel von Herbal Brews auf einer Wärmequelle — **Weg dorthin:** `/give @s fremde:ruebezahls_laub`, Glasflaschen, Wasser

- [ ] Rübezahls Laub und eine Glasflasche in den Kessel: Es entstehen 4 Tassen „Rübezahls Kräutertee“ mit eigenem Bild
- [ ] Eine Tasse aufstellen: Einzelne Tasse auf Unterteller, kleiner als das Gedeck von Herbal Brews
- [ ] Trinken: Kälteschutz und Hitzeschutz, beide für etwa 8 Minuten

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 6. Waffen (Better Combat)

**Wo:** offenes Gelände — **Weg dorthin:** `/give @s fremde:riesenkeule`, `/give @s fremde:gliederkette`. Drei Zombies per Spawn-Ei nebeneinander

- [ ] Riesenkeule: Sie wird zweihändig gehalten. Zwei Querschwünge, dann ein schwerer Schlag von oben
- [ ] Gliederkette: einhändig, mit etwas mehr Reichweite. Ein gerader Hieb trifft mehrere Zombies in einer Linie

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 7. Zauber (Iron's Spellbooks)

**Wo:** offenes Gelände — **Weg dorthin:** Kreativmodus für die Zauberrollen: eine Rolle eines Feuerzaubers und eine eines Eiszaubers gleicher Stufe. `/fremde spawn fremde:frostwolf` zweimal

- [ ] Den ersten Frostwolf mit dem Eiszauber treffen: Er verliert wenig Leben
- [ ] Den zweiten mit dem Feuerzauber treffen: Er verliert deutlich mehr
- [ ] Mit `/fremde spawn fremde:glutschakal` umgekehrt: Feuer schadet ihm wenig, Eis viel

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 8. Tarnung (Jade, JourneyMap)

**Wo:** Wiese — **Weg dorthin:** `/fremde spawn fremde:wandler`, JourneyMap mit eingeschaltetem Radar für Tiere und Monster

- [ ] Den Wandler ansehen, solange er getarnt ist: Jade zeigt den Namen des Tieres, das er vorgibt, nicht „Wandler“
- [ ] Auf der Minikarte von JourneyMap erscheint an seiner Stelle kein Punkt
- [ ] Sobald er sich zeigt: Jade nennt ihn „Wandler“, die Karte zeigt ihn

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 9. Tragen, Köder, Verzauberungstisch

**Wo:** beliebig — **Weg dorthin:** `/fremde spawn fremde:distelhase`, `/fremde spawn fremde:aschbaer`, `/give @s fremde:leuchtdruese`, `/give @s fremde:prismenkristall 4`, eine Angel von Tide

- [ ] Mit Carry On (geduckt, leere Hände) den Distelhasen aufheben: Das geht. Beim Aschbären geht es nicht
- [ ] Die Leuchtdrüse als Köder an die Angel von Tide: Sie wird angenommen, Fische beißen schneller
- [ ] Vier Prismenkristalle um einen Verzauberungstisch stellen: Die Werte des Tisches ändern sich (Quanta und Arcana steigen, Eterna nicht)

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 10. Flugbann mit Elytra im eigenen Slot

**Wo:** Ring 4, Berg — **Weg dorthin:** Elytra in den eigenen Slot (Elytra Slot), Feuerwerk. `/fremde spawn fremde:windreisser`

- [ ] Gleiten und vom Windreißer treffen lassen: Die Elytra klappt zu, man stürzt ab, seit 0.7.1 ohne Langsamen Fall
- [ ] Während der Bann wirkt, lässt sich die Elytra nicht wieder öffnen

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 11. Fürsten bleiben in der Oberwelt

**Wo:** neben einem Netherportal — **Weg dorthin:** Portal bauen und entzünden. `/fremde spawn fremde:leitwolf` direkt vor dem Portal

- [ ] Den Leitwolf ins Portal locken: Er geht nicht in den Nether, er bleibt in der Oberwelt stehen
- [ ] Ein gewöhnliches Wesen (`/fremde spawn fremde:frostwolf`) ins Portal locken: Es wechselt wie ein Zombie in den Nether

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 12. Besatz mit TrimsEffects

**Wo:** beliebig — **Weg dorthin:** Schmiedetisch, drei Eisenrüstungsteile, Schmiedevorlage Wache (Sentry) dreimal, drei Mondsplitter

- [ ] Alle drei Teile mit Mondsplitter besetzen und anziehen: Nachtsicht erscheint, keine Resistenz
- [ ] Ein Teil ausziehen: Die Nachtsicht endet
- [ ] Viertes Teil (Stiefel) besetzt dazu: Nachtsicht bleibt, jetzt Stufe 2
- [ ] Gegenprobe mit Amethyst statt Mondsplitter: Resistenz wie bei TrimsEffects üblich

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 13. Riesentöter gegen große Wesen (Apotheosis)

**Wo:** beliebig, Überlebensmodus — **Weg dorthin:** `/attribute @s apothic_attributes:current_hp_damage base set 0.25`, `/fremde spawn fremde:leitwolf`, `/summon zombie` als Gegenprobe

- [ ] Fürst mit einem Schwert schlagen: Er verliert je Schlag höchstens etwa 25 Leben mehr als ohne das Attribut, nicht ein Viertel seines Lebens
- [ ] Zombie schlagen: Er verliert wie gewohnt ein Viertel seines Lebens zusätzlich
- [ ] Kleines Wesen der Fremde (z. B. Distelhase) schlagen: Der Zusatzschaden wirkt voll
- [ ] Danach `/attribute @s apothic_attributes:current_hp_damage base set 0`

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

## Ergebnis

☐ Alles OK  ☐ Mit Mängeln (siehe Bemerkungen)

Unterschrift: ____________________
