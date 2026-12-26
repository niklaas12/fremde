# Testplan – Wesen der Fremde: Welle 4c, Sturmschwinge (Stand 15.12.2026)

**Tester:** ____________  **Datum:** ____________  **Umgebung:** ____________

**Vorbereitung:** Testwelt mit OP-Rechten, nicht der Live-Server. Die Mod-Datei `fremde-1.21.1-0.1.0.jar` liegt im Ordner `mods`. Alle Tests im **Überlebensmodus** (`/gamemode survival`), außer wo etwas anderes steht. Ein Ort im Unbekannten: `/tp @s 13500 160 0` (Ring 4). Mit `/fremde flug` sieht man jederzeit Flugzeit, Ring, ob der Ort frei ist und welche Himmelsjäger in der Nähe sind. Zum Fliegen: Trank des Fliegens (Apotheosis) oder Elytra mit Feuerwerksraketen. Gute Rüstung mitnehmen.

**Abkürzung:** Statt auf den Zufall zu warten, ruft man sie mit `/fremde spawn fremde:sturmschwinge` direkt an die eigene Position, mit `elite` dahinter die Elite. So gerufene Wesen zählen nicht fürs Bestiarium. Sie greift nur an, wenn man fliegt.

## Tests

### 1. Sie taucht auf, wenn man im Unbekannten fliegt

**Wo:** Ring 4, weit weg von Häusern — **Weg dorthin:** `/tp @s 13500 160 0`, abheben und etwa 1 Minute geradeaus fliegen

- [ ] Nach 20 Sekunden oder etwas später erscheinen Himmelsjäger. Unter ihnen ist hin und wieder eine Sturmschwinge (sonst Windreißer oder ein Wolkenrochen). Mehrmals versuchen, `/fremde flug` zeigt die Himmelsjäger in der Nähe
- [ ] Das soll passieren: ein riesiger Greif, mit ausgebreiteten Schwingen etwa 5 Blöcke breit. Sturmgrau mit hellen Bändern auf den Schwingen und fast schwarzen, gespreizten Handschwingen, ein heller Kopf mit dunkler Kappe, ein heller Federkamm am Hinterkopf, gelber Hakenschnabel, blassblaue Augen, gelbe Fänge
- [ ] Man hört schwere Flügelschläge, ihr Schrei ist tief

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 2. Der Stoß: 30 Sekunden Flugbann und Rückstoß

**Wo:** Ring 4, in der Luft — **Weg dorthin:** abheben, in der Luft `/fremde spawn fremde:sturmschwinge`, dann etwa 30 Blöcke wegfliegen

- [ ] Sie kreist kurz und stößt dann herab
- [ ] Nach einem Treffer endet der Flug, man wird ein gutes Stück weggeschleudert und sinkt dann langsam zu Boden (Langsamer Fall), ohne Fallschaden
- [ ] Der Effekt „Flugbann“ läuft etwa 30 Sekunden (doppelt so lange wie nach einem Windreißer)
- [ ] Der Treffer tut weh (etwa 5 Herzen ohne Rüstung)

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 3. Sie lässt nicht los

**Wo:** Ring 4 und weiter innen — **Weg dorthin:** abheben, `/fremde spawn fremde:sturmschwinge`, dann so schnell wie möglich geradeaus wegfliegen (Elytra mit Raketen oder Trank im Sprint)

- [ ] Sie folgt über weite Strecken und holt auf. Wer mit Raketen fliegt, kann etwas Abstand gewinnen, sie bleibt aber dran
- [ ] Richtung Spawn fliegen (`/fremde flug` zeigt den Ring): Sie folgt auch über die Ringgrenze nach Ring 3 und Ring 2

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 4. Wer landet, ist sicher

**Wo:** Ring 4 — **Weg dorthin:** abheben, `/fremde spawn fremde:sturmschwinge`, warten, bis sie angreift, dann landen

- [ ] Am Boden greift sie nicht an. Sie kreist hoch über einem
- [ ] Innerhalb von 10 Sekunden wieder abheben: Sie greift sofort wieder an
- [ ] Am Boden bleiben: Nach etwa 10 Sekunden steigt sie hoch und verschwindet
- [ ] Vom Boden aus mit Pfeilen auf sie schießen: Sie nimmt Schaden, greift aber niemanden am Boden an

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 5. Freie Orte bleiben frei

**Wo:** Ring 4 bei einem Dorf oder der eigenen Siedlung (bewohnter Ort, `/fremde zivilisation`) — **Weg dorthin:** außerhalb abheben, `/fremde spawn fremde:sturmschwinge`, dann über den bewohnten Ort fliegen

- [ ] Über dem bewohnten Ort greift sie nicht an, sie kreist darüber
- [ ] Bleibt man über dem Ort, zieht sie nach etwa 10 Sekunden ab
- [ ] In Ring 0 und über bewohnten Orten erscheint sie nie von selbst

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 6. Drops, Elite und Bestiarium

**Wo:** überall — **Weg dorthin:** mehrere Sturmschwingen erlegen (am einfachsten mit `/gamemode creative` rufen, dann im Überlebensmodus mit Bogen oder Schwert), `/fremde bestiarium freischalten @s alle`

- [ ] Drops: 1 bis 3 Windfedern, 2 bis 5 Federn. Etwa jede vierte lässt eine Sturmschwingenfeder fallen (hellblauer Name, eigenes Bild), nur wenn ein Spieler sie tötet
- [ ] `/fremde spawn fremde:sturmschwinge elite`: Der Name lautet „Donnerschwinge“, sie hat deutlich mehr Leben
- [ ] Im Bestiarium steht die Sturmschwinge mit Zeichnung und Text bei den Greifvögeln. Das Inhaltsverzeichnis zählt 75 Arten in 22 Familien
- [ ] Modell, Animationen (Gleiten, Flügelschlag, Stoß mit vorgestreckten Fängen) und Geräusche wirken stimmig, keine lila-schwarzen Texturen
- [ ] Die Sturmschwingenfeder hat Namen auf Deutsch und Englisch

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

## Ergebnis

☐ Alles OK  ☐ Mit Mängeln (siehe Bemerkungen)

Unterschrift: ____________________
