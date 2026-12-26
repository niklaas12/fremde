# Testplan – Wesen der Fremde: überarbeitete Modelle (Stand 19.12.2026)

**Tester:** ____________  **Datum:** ____________  **Umgebung:** ____________

**Vorbereitung:** Testwelt mit OP-Rechten, nicht der Live-Server. Die neu gebaute Mod-Datei `fremde-1.21.1-0.1.0.jar` liegt im Ordner `mods`. Am besten im **Kreativmodus** auf einer ebenen Wiese bei Tag.

**Abkürzung:** Wesen ruft man mit `/fremde spawn fremde:<name>` an die eigene Position. Zum Vergleich liegt zu jedem Wesen ein Bild in `bilder/modelle/<name>.png`. Vorher und nachher nebeneinander: `bilder/proben/modellpruefung_vorher_nachher.png`.

## Tests

### 1. Bild und Spiel stimmen überein

**Wo:** ebene Wiese — **Weg dorthin:** nacheinander `gezeitenschlinge`, `glutwurm`, `rotauge`, `brockengespenst`, `sturmschwinge` rufen

- [ ] Das soll passieren: Arme, Flügel und Zangen stehen wie im Bild. Arme spreizen sich nach außen und stecken nicht im Leib
- [ ] Flügel schlagen beide gleichzeitig nach oben und nach unten

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 2. Kein Flackern

**Wo:** ebene Wiese — **Weg dorthin:** `riese`, `wandler`, `wabenhummel`, `dornenkoenigin`, `koenig_in_gelb`, `wilder_jaeger` rufen, langsam um sie herumgehen und auch aus 20 Blöcken hinsehen

- [ ] Das soll passieren: Keine Fläche flimmert oder wechselt beim Gehen die Farbe
- [ ] Unter zerrissenen Säumen und Umhängen hängt keine dunkle Platte

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 3. Neue Gestalten

**Wo:** ebene Wiese, für den Tiefenchor auch tiefes Wasser — **Weg dorthin:** `mondhirsch`, `tiefenchor`, `glutfalter`, `frostmotte`, `brutling`, `grabwuehler`, `seehals`

- [ ] Das soll passieren: Das Geweih des Mondhirschs bildet eine Mondsichel, auf den Flanken stehen die Mondphasen
- [ ] Der Tiefenchor wirkt falsch und unheimlich, nicht wie eine normale Meerjungfrau
- [ ] Die Flügel der Falter haben einen freien Umriss ohne Kasten und sind von oben und von unten zu sehen

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 4. Farben der seltenen Varianten

**Wo:** ebene Wiese — **Weg dorthin:** `elwetritsch`, `prachtlaeufer`, `nordlichtwolf` rufen

- [ ] Das soll passieren: Elwetritsch mit grünem Kopf und gelben Beinen, Prachtläufer mit rostroten Flügeln, Nordlichtwolf mit grünem Nordlicht auf dem Rücken

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 5. Zweiter Teil: 64 weitere Modelle

**Wo:** ebene Wiese bei Tag, Platz von etwa 20 Blöcken — **Weg dorthin:** zum Vergleich `bilder/proben/modelle_teil2_vorher_nachher.png` öffnen (links alt, rechts neu), dann nacheinander `tatzelwurm`, `ziegensauger`, `hemann`, `klagling`, `stueckwerk`, `tauschling`, `wanderer`, `weidenmutter` rufen

- [ ] Das soll passieren: Alle sehen so fein gearbeitet aus wie Mondhirsch und Leitwolf, keines wirkt wie ein einfacher Kasten
- [ ] Beim Stehen bewegen sich auch Ohren, Kiefer, Haare und Schwanzspitzen
- [ ] Beim Gehen stecken keine Füße tief im Boden, und kein Teil löst sich vom Körper

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 6. Große Wesen und Angriffe

**Wo:** ebene Wiese, zum Angreifen im Überlebensmodus — **Weg dorthin:** `dornenkoenigin`, `glutwurm`, `gliederwurm`, `riese`, `traumschlaefer` rufen

- [ ] Das soll passieren: Maul, Arme und Ranken holen sichtbar aus, der Treffer kommt, wenn die Bewegung ankommt
- [ ] Der Glutwurm taucht durch einen Sandwall ab, und der Sand bleibt dabei an der Oberfläche
- [ ] Der geweckte Traumschläfer öffnet alle sechs Augen
- [ ] Das Spiel ruckelt nicht, auch wenn zwei Dornenköniginnen nebeneinander stehen (das Modell hat die meisten Teile)

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 7. Durchsichtige Stellen

**Wo:** beliebig, Wolkenwal über den Wolken — **Weg dorthin:** `wolkenwal`, `jagdhund`, `wilder_jaeger`, `schneegeist`, `irrlicht` rufen

- [ ] Das soll passieren: Nebel, Schleier und Flammen sehen durchscheinend oder wenigstens stimmig aus, nicht wie feste Platten

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

## Ergebnis

**Gesamt:** ☐ Bestanden  ☐ Nicht bestanden

**Anmerkungen:** ______________________________
