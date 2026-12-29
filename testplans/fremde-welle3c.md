# Testplan – Wesen der Fremde: Welle 3c, Wasser und Himmel der Tiefen Fremde (Stand 15.12.2026)

**Tester:** ____________  **Datum:** ____________  **Umgebung:** ____________

**Vorbereitung:** Testwelt mit OP-Rechten, nicht der Live-Server. Die Mod-Datei `fremde-1.21.1-0.1.0.jar` liegt im Ordner `mods` (der Spieltag der Fremde startet mit dem ersten Start). Alle Tests im **Überlebensmodus** (`/gamemode survival`), außer wo etwas anderes steht. Ein Ort in der Tiefen Fremde: `/tp @s 10000 100 0` (Ring 3), danach ein passendes Biom suchen.

**Abkürzung:** Statt auf den Zufall zu warten, ruft man die Wesen mit `/fremde spawn fremde:<name>` direkt an die eigene Position: `gezeitenschlinge`, `glimmaal`, `sturmfalke`, `wolkenrochen`. Die Tageszeit setzt man mit `/time set night` bzw. `/time set day`.

## Tests

### 1. Gezeitenschlinge: zieht in die Tiefe

**Wo:** Tiefsee (Deep Ocean) — **Weg dorthin:** ins Wasser springen, `/fremde spawn fremde:gezeitenschlinge`

- [ ] Das soll passieren: Ein großes, krakenartiges Wesen schwimmt auf einen zu und packt zu (Geräusch, Fangarme schnellen vor)
- [ ] Gepackt wird man nach unten gezogen und nimmt etwa jede Sekunde Schaden
- [ ] Die Gezeitenschlinge schlagen: Man kommt sofort frei. Danach packt sie etwa 10 Sekunden lang nicht zu, beißt aber
- [ ] Ohne Treffer lässt sie nach etwa 5 Sekunden von selbst los
- [ ] Neu rufen, dabei im Boot sitzen: Sie reißt einen aus dem Boot
- [ ] Ans Ufer steigen: An Land verfolgt sie einen nicht
- [ ] Beim Tod fallen eine Gezeitenperle und Tintenbeutel

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 2. Glimmaal: Stromschlag

**Wo:** Tiefsee, nachts — **Weg dorthin:** `/time set night`, ins Wasser springen, `/fremde spawn fremde:glimmaal`

- [ ] Das soll passieren: Ein leuchtender Aal, auch im dunklen Wasser gut zu sehen. Er schwimmt vor einem weg
- [ ] Ihn berühren oder schlagen: Funken sprühen, man nimmt etwas Schaden und wird kurz langsamer
- [ ] Gleich noch einmal schlagen: Erst nach einigen Sekunden gibt es den nächsten Stromschlag
- [ ] Vom Ufer aus mit Pfeil oder Dreizack treffen: Wer nicht im Wasser ist, bekommt keinen Schlag
- [ ] Beim Tod fällt Glimmhaut. In der Hand leuchtet sie, auch unter Wasser

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 3. Sturmfalke: Nest und Revier

**Wo:** Gebirge, tagsüber, weit weg von der eigenen Basis — **Weg dorthin:** `/time set day`, `/fremde spawn fremde:sturmfalke` (ruft gleich ein Paar)

- [ ] Das soll passieren: Unter dem ersten Falken entsteht ein Nest aus Zweigen mit einem gesprenkelten Ei. Der zweite Falke baut kein eigenes Nest, sondern kreist über demselben
- [ ] Etwa 20 Blöcke weggehen und warten: Die Falken kreisen über dem Nest und lassen einen in Ruhe
- [ ] Zu Fuß bis etwa 10 Blöcke an das Nest herangehen: Ein Falke stößt herab und greift an
- [ ] Mit Kreativflug oder Elytra in etwa 20 Blöcken Entfernung am Nest vorbeifliegen: Ein Falke greift an, ein Treffer beendet den Flug (Flugbann-Symbol, seit 0.7.1 ohne Langsamen Fall)
- [ ] Mehr als 24 Blöcke weglaufen: Der Falke lässt ab und kehrt zum Nest zurück
- [ ] An der eigenen Basis oder in einem Dorf rufen: Dort entsteht kein Nest
- [ ] Beim Tod fallen Federn

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 4. Falkenei ausbrüten und zahmer Falke

**Wo:** am Nest aus Test 3 — **Weg dorthin:** wie Test 3

- [ ] Rechtsklick auf das Nest: Das Ei landet im Inventar, das Nest ist leer. Die Falken verfolgen einen jetzt etwa 30 Sekunden lang
- [ ] Das Ei an einem sicheren Ort setzen und in der Nähe bleiben (höchstens 16 Blöcke): Nach einigen Minuten bekommt es Risse, nach etwa 10 Minuten schlüpft ein Küken
- [ ] Ein zweites Ei setzen und weit weggehen (mehr als 16 Blöcke): Es reift in dieser Zeit nicht
- [ ] Das Küken folgt einem. Rechtsklick lässt es sitzen, noch ein Rechtsklick lässt es wieder folgen
- [ ] Ausgewachsen kreist der Falke über einem. Nachts in der Nähe von Monstern: Sie leuchten (auch durch Wände)
- [ ] Der zahme Falke greift selbst nicht an
- [ ] Verletzt mit rohem Fleisch füttern: Er heilt
- [ ] Weit wegteleportieren (`/tp`): Der Falke kommt nach

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 5. Wolkenrochen: Bannfeld am Himmel

**Wo:** über beliebigem Land, weit weg von der eigenen Basis — **Weg dorthin:** Kreativflug oder Elytra, auf über Y 140 steigen und etwa eine halbe Minute geradeaus fliegen (alternativ in der Luft `/fremde spawn fremde:wolkenrochen`)

- [ ] Das soll passieren: Irgendwann taucht vor einem ein großer, heller Rochen auf und gleitet langsam umher
- [ ] Auf etwa 20 Blöcke an ihn heranfliegen: Der Flug erlischt, man stürzt, seit 0.7.1 ohne Langsamen Fall. Der Rochen greift nicht an
- [ ] Unten aus dem Feld herauslaufen: Nach wenigen Sekunden kann man wieder fliegen
- [ ] Auf Y 80 fliegen: Dort taucht kein Wolkenrochen auf
- [ ] Mit Pfeil oder Schlag treffen: Er steigt auf und verschwindet
- [ ] Erlegt fällt Wolkenhaut
- [ ] Braustand: Seltsamer Trank + Wolkenhaut ergibt einen Trank des Langsamen Falls

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 6. Bestiarium und Aussehen

**Wo:** überall — **Weg dorthin:** Bestiarium in die Hand, in die Nähe jedes Wesens gehen

- [ ] Jedes der vier Wesen erscheint nach kurzer Sichtung im Bestiarium, mit Zeichnung und Text
- [ ] Neue Familie im Inhaltsverzeichnis: Himmelsrochen (Wolkenrochen). Die Gezeitenschlinge steht bei den Fangarmwesen, der Glimmaal bei den Schlingern, der Sturmfalke bei den Greifvögeln
- [ ] Modelle, Animationen (Schwimmen, Fliegen, Gleiten, Packen, Sturzflug) und Geräusche wirken stimmig, keine lila-schwarzen Texturen
- [ ] Die Texturen passen zum Stil der anderen Wesen (flächig, kein Flimmern aus der Entfernung)
- [ ] Nest und Ei sehen von allen Seiten richtig aus, das Ei zeigt mit jeder Stufe mehr Risse

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

## Ergebnis

☐ Alles OK  ☐ Mit Mängeln (siehe Bemerkungen)

Unterschrift: ____________________
