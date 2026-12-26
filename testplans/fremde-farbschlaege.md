# Testplan – Wesen der Fremde: Farbschläge (Stand 19.12.2026)

**Tester:** ____________  **Datum:** ____________  **Umgebung:** ____________

**Vorbereitung:** Testwelt mit OP-Rechten, nicht der Live-Server. Die Mod-Datei `fremde-1.21.1-0.1.0.jar` liegt im Ordner `mods` (der Spieltag der Fremde startet mit dem ersten Start).

## Tests

### 1. Aussehen

**Wo:** freie Fläche, bei Tag und bei Nacht — **Weg dorthin:** nacheinander `/fremde selten fremde:albino_grabwuehler`, `albino_staublaeufer`, `kohlgams`, `russeule`, `zimtelster` (jeweils mit `fremde:` davor)

- [ ] Albino-Grabwühler: cremeweiß, rosa Augen, die Streifen im Gesicht sind blass, aber zu erkennen
- [ ] Albino-Staubläufer: weißes Gefieder, Beine und Schnabel rosa
- [ ] Kohlgams: fast schwarz, helles Gesicht
- [ ] Rußeule: rußschwarz, gelbe Augen
- [ ] Zimtelster: zimtbraun, Flügel und Schwanz blass graublau
- [ ] Alle bewegen sich und klingen wie das gewöhnliche Tier

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 2. Zähmen und Drops

**Wo:** wie Test 1

- [ ] Eine Rußeule oder einen Albino-Staubläufer zähmen: Die Farbe bleibt, auch nach dem Neuladen der Welt
- [ ] Eine Kohlgams erlegen: Es fallen dieselben Dinge wie bei einer Reifgams

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 3. Vermerk im Bestiarium

**Wo:** Wildnis (Ring 2) — **Weg dorthin:** warten, bis ein Farbschlag von selbst erscheint (etwa 1 von 100). Gerufene Tiere zählen nicht. Schneller geht es, wenn in der Testwelt per Datapack die `chance` auf 1 steht

- [ ] Beim ersten Sehen steht im Chat in Gold „Seltener Farbschlag gesehen“ mit Namen und Grundform
- [ ] Beim zweiten Tier derselben Farbe kommt keine Meldung mehr
- [ ] Im Buch steht auf der Seite der Grundform links unten „Farbschlag gesehen: …“, der Text läuft nicht über den Rand
- [ ] Der Farbschlag hat keine eigene Seite, auch keine mit Fragezeichen

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________
