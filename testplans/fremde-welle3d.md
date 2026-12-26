# Testplan – Wesen der Fremde: Welle 3d, seltene Arten der Tiefen Fremde (Stand 15.12.2026)

**Tester:** ____________  **Datum:** ____________  **Umgebung:** ____________

**Vorbereitung:** Testwelt mit OP-Rechten, nicht der Live-Server. Die Mod-Datei `fremde-1.21.1-0.1.0.jar` liegt im Ordner `mods` (der Spieltag der Fremde startet mit dem ersten Start). Alle Tests im **Überlebensmodus** (`/gamemode survival`), außer wo etwas anderes steht. Ein Ort in der Tiefen Fremde: `/tp @s 10000 100 0` (Ring 3), danach ein passendes Biom suchen.

**Abkürzung:** Seltene und verborgene Arten ruft man mit `/fremde selten fremde:<name>` direkt an die eigene Position: `goldhorn`, `honigbaer`, `juwelkaefer`, `weissfalke`, `perlmuttschlinge`, `felsenmurmel`, `tiefennautilus`, `moosmorchel`. Die Legende ruft man mit `/fremde legende fremde:neumondqualle`. So gerufene Wesen zählen nicht fürs Bestiarium. Die Jahreszeit setzt man mit `/fremde saison set <jahreszeit>` (zurück mit `/fremde saison set auto`).

## Tests

### 1. Goldhorn: schnelleres Reittier

**Wo:** Ebene oder Savanne — **Weg dorthin:** `/fremde selten fremde:goldhorn`, dazu `/fremde spawn fremde:horntraeger` zum Vergleich. Heuballen, Sattel und Truhe ins Inventar

- [ ] Das soll passieren: Das Goldhorn hat sandfarbenes Fell und goldglänzende Hörner
- [ ] Mit Heuballen zähmen (wie den Hornträger), satteln und reiten: Es ist spürbar schneller als ein zahmer Hornträger und springt höher (über 2 Blöcke)
- [ ] Mit Truhe: 15 Plätze, wie beim Hornträger
- [ ] Ein zweites Goldhorn rufen und erlegen: Neben Leder und Rindfleisch fallen Goldhornspäne
- [ ] Werkbank: 1 Goldhornspan ergibt 2 Goldnuggets

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 2. Honigbär: großer Vorrat, kein Frühlingshunger

**Wo:** in einer Höhle (fester Block über dem Kopf), weit weg von Häusern — **Weg dorthin:** `/fremde saison set winter`, dann in der Höhle `/fremde selten fremde:honigbaer`

- [ ] Das soll passieren: Ein goldbrauner Bär mit hellem Bauch schläft, daneben liegt ein Honigvorrat
- [ ] Den Vorrat schleichend plündern: Waben, Fremdhonig und immer eine Honigflasche. Mehrmals wiederholen (neuen Honigbär rufen): Manchmal ist Gelée royale dabei
- [ ] `/fremde saison set fruehling`, draußen einen neuen Honigbär rufen und nahe herangehen: Er greift nicht von sich aus an (anders als der Aschbär im Frühling)
- [ ] Ihn schlagen: Er wehrt sich

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 3. Juwelkäfer: Edelsteine statt Nuggets

**Wo:** Wüste oder Badlands — **Weg dorthin:** `/fremde selten fremde:juwelkaefer`, einen Stapel Bruchstein in die Hand

- [ ] Das soll passieren: Der Panzer glänzt grün wie ein geschliffener Smaragd
- [ ] Mit Bruchstein zähmen (wie den Bernsteinkäfer)
- [ ] Mehrere Minuten lang alle 30 Sekunden füttern: Ab und zu fällt Lapislazuli oder Quarz, selten ein Smaragd. Nie ein Eisen- oder Goldnugget

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 4. Weißfalke: weißes Nest und weißes Küken

**Wo:** Gebirge, tagsüber, weit weg von der eigenen Basis — **Weg dorthin:** `/time set day`, `/fremde selten fremde:weissfalke`

- [ ] Das soll passieren: Ein schneeweißer Falke mit dunklen Flügelspitzen erscheint. Unter ihm entsteht ein Nest, das Ei darin ist weiß
- [ ] Er verteidigt sein Nest wie ein Sturmfalke (zu Fuß auf etwa 10 Blöcke herangehen)
- [ ] Rechtsklick auf das Nest: Im Inventar landet ein Weißfalken-Ei
- [ ] Das Ei setzen und in der Nähe bleiben (höchstens 16 Blöcke). Nach etwa 10 Minuten schlüpft ein weißes Küken
- [ ] Ausgewachsen nachts: Monster in bis zu 32 Blöcken leuchten (beim Sturmfalken sind es 24)
- [ ] `/fremde selten fremde:felsenmurmel` in etwa 25 Blöcken Entfernung: Mit dem zahmen Weißfalken leuchtet auch die Felsenmurmel. Mit einem zahmen Sturmfalken leuchtet sie nicht

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 5. Perlmuttschlinge: mehr Beute

**Wo:** Tiefsee — **Weg dorthin:** ins Wasser springen, `/fremde selten fremde:perlmuttschlinge`

- [ ] Das soll passieren: Ein perlmuttschimmernder Leib mit hellen Saugnäpfen. Sie packt und zieht in die Tiefe wie eine Gezeitenschlinge
- [ ] Erlegt: 2 bis 3 Gezeitenperlen, Tintenbeutel und ein Perlmutt-Block
- [ ] Den Perlmutt-Block setzen: Er schimmert. Mit der Spitzhacke abbauen: Er fällt als Block

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 6. Felsenmurmel: Wächter auf dem Fels

**Wo:** Berge oder Bergwiese, tagsüber — **Weg dorthin:** `/fremde selten fremde:felsenmurmel`, etwa 15 Blöcke weggehen. Süßbeeren ins Inventar

- [ ] Normal gehend herankommen. Bei etwa 10 Blöcken pfeift sie und verschwindet. Sie taucht 8 bis 16 Blöcke weiter wieder auf
- [ ] Schleichend oder mit Süßbeeren in der Hand herankommen: Sie bleibt sitzen
- [ ] Mit Süßbeeren füttern, bis Herzen erscheinen: Sie ist zahm und folgt
- [ ] `/fremde spawn fremde:glutschakal` in etwa 15 Blöcken Entfernung: Die zahme Felsenmurmel pfeift laut, dazu kommt ein Hinweis über der Schnellleiste
- [ ] Einen Zombie in die Nähe rufen (`/summon zombie`): Sie pfeift nicht

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 7. Tiefennautilus: zieht sich zurück

**Wo:** Tiefsee, nachts — **Weg dorthin:** `/time set night`, ins Wasser springen, `/fremde selten fremde:tiefennautilus`. Kabeljau oder Lachs ins Inventar, Glimmhaut in die Nebenhand

- [ ] Das soll passieren: Ein Kopffüßer mit spiralförmigem Gehäuse schwebt langsam
- [ ] Normal heranschwimmen (ohne zu schleichen). Bei etwa 4 Blöcken zieht er sich ins Gehäuse zurück und sinkt ab. Nach etwa 5 Sekunden kommt er wieder hervor
- [ ] Ihn im Gehäuse schlagen: Er nimmt kaum Schaden
- [ ] Schleichend heranschwimmen und mit Fisch anklicken: Eine Nautilusschale fällt
- [ ] Gleich noch einmal füttern: Es gibt keine zweite Schale

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 8. Moosmorchel und Morchelsporen

**Wo:** Üppige Höhle (Lush Caves) — **Weg dorthin:** `/fremde selten fremde:moosmorchel`, etwa 12 Blöcke weggehen

- [ ] Normal gehend herankommen. Bei etwa 8 Blöcken wird die Moosmorchel zu einem Moosblock und bewegt sich nicht mehr
- [ ] Etwas Abstand halten und 5 bis 10 Sekunden warten: Sie wird wieder lebendig
- [ ] Den „Moosblock“ schlagen: Sie kommt hervor und flieht
- [ ] Erlegt: Morchelsporen
- [ ] Morchelsporen auf einen Moosblock streuen (Rechtsklick), mehrmals: In der Nähe wachsen Moosteppich und Azaleen, unter Moos an der Decke hängen Leuchtbeeren herab. Das Moos breitet sich nicht aus

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 9. Neumondqualle: Segen oder Krone

**Wo:** Tiefsee, nachts bei Neumond — **Weg dorthin:** `/time set 114000` (Mitternacht bei Neumond), ins Wasser springen, `/fremde legende fremde:neumondqualle`

- [ ] Das soll passieren: Eine riesige, durchscheinende Qualle (etwa 5 Blöcke breit) mit leuchtenden Fangfäden. Über ihr steigen leuchtende Bläschen auf
- [ ] Ohne zu schleichen an die Fangfäden schwimmen: Man nimmt Schaden und wird vergiftet
- [ ] Schleichend heranschwimmen und mit leerer Hand auf den Schirm klicken: Tiefensegen (Symbol bei den Effekten) und eine Tiefenperle
- [ ] Gleich noch einmal klicken: Kein zweiter Segen, keine zweite Perle
- [ ] Mit dem Segen: Unter Wasser kein Luftverlust und klare Sicht. `/fremde spawn fremde:gezeitenschlinge` im Wasser: Sie greift nicht an, bis man sie schlägt
- [ ] `/time set day`: Die Qualle zieht weiter (verschwindet)
- [ ] Eine neue Neumondqualle rufen und erlegen. Sie sinkt bei Treffern ab. Erlegt: Quallenkrone und Leuchttintenbeutel. Die Region steht danach auf „Erwacht“ (`/fremde unruhe`)
- [ ] `/fremde legende`: Die Neumondqualle ist für diesen Spieler verwirkt
- [ ] Natürliches Erscheinen: `/fremde legende fremde:neumondqualle unterwegs`, dann in der Tiefsee in Ring 3 bei Neumond warten (`/time set 114000`). Nach einer Weile erscheint sie. In einer anderen Nacht (`/time set 18000`, Vollmond) erscheint sie nicht

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 10. Bestiarium und Aussehen

**Wo:** überall — **Weg dorthin:** `/fremde bestiarium freischalten @s alle`, dann das Bestiarium öffnen

- [ ] Alle neun Arten stehen mit Zeichnung und Text in ihrer Familie: Goldhorn beim Hufwild, Honigbär bei den Bären, Juwelkäfer bei den Kerfen, Weißfalke bei den Greifvögeln, Felsenmurmel bei den Kleinpelzen, Moosmorchel beim Pilzvolk, Perlmuttschlinge, Tiefennautilus und Neumondqualle bei den Fangarmwesen
- [ ] Das Inhaltsverzeichnis zählt insgesamt 66 Arten
- [ ] Modelle, Animationen (Pfeifen, Zurückziehen, Schweben, Segnen) und Geräusche wirken stimmig, keine lila-schwarzen Texturen
- [ ] Gegenstände (Goldhornspäne, Perlmutt, Weißfalken-Ei, Morchelsporen, Tiefenperle, Quallenkrone) haben eigene Bilder und Namen auf Deutsch und Englisch

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

## Ergebnis

☐ Alles OK  ☐ Mit Mängeln (siehe Bemerkungen)

Unterschrift: ____________________
