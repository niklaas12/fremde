# Testplan – Wesen der Fremde: Welt-Stufen und Pinnacle-Fürsten (Stand 16.12.2026)

**Tester:** ____________  **Datum:** ____________  **Umgebung:** ____________

**Vorbereitung:** Testwelt mit OP-Rechten, nicht der Live-Server, Modpack mit Apotheosis und Apothic Attributes. Die Welt-Stufe stellt man mit dem Apotheosis-Befehl `set_world_tier <Spieler> <Stufe>` ein (Tab-Vervollständigung zeigt den vollständigen Befehl) oder im Auswahlbildschirm von Apotheosis (Haven, Frontier, Ascent, Summit, Pinnacle). Wesen ruft man mit `/fremde spawn fremde:<name>`.

**Wichtig:** Die Stufe des nächsten Spielers beim Erscheinen zählt. Zum Vergleich jedes Wesen frisch rufen, nicht umstellen und weiterkämpfen.

## Tests

### 1. Gewöhnliche Wesen

**Wo:** beliebig — **Weg dorthin:** Stufe Haven einstellen, `/fremde spawn fremde:dornling`. Dann Pinnacle einstellen und wieder rufen

- [ ] Auf Haven hat der Dornling die normalen Werte (12 Leben), auf Pinnacle deutlich mehr: etwa das Vierfache an Leben und mehr als das Doppelte an Schaden
- [ ] Ein passives Wesen (`fremde:moosbock`) hat auf jeder Stufe dieselben Werte
- [ ] Ein neutrales Wesen (`fremde:hornträger` bzw. `horntraeger`) hat auf Pinnacle mehr Leben und schlägt härter

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 2. Fürsten auf Haven (Gegenprobe)

**Wo:** Wald — **Weg dorthin:** Stufe Haven, `/fremde spawn fremde:dornenkoenigin`

- [ ] Die Bossleiste zeigt die Werte wie bisher (300 Leben), der Kampf ist so schwer wie vorher

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 3. Fürsten auf Pinnacle

**Wo:** Wüste, Wald, Ebene und Schnee — **Weg dorthin:** Stufe Pinnacle, voll ausgerüstet (beste Rüstung und Waffen, wie im späten Spiel), `/fremde spawn fremde:glutwurm`, `dornenkoenigin`, `kraehenfuerst`, `leitwolf`

- [ ] Jeder Fürst hat Leben im fünfstelligen Bereich (etwa 11 000 bis 15 000), sichtbar mit `/data get entity @e[type=fremde:glutwurm,limit=1] Health`
- [ ] Der Nahkampf tut spürbar weh, auch mit bester Rüstung. Notieren, wie viel Leben ein Treffer kostet
- [ ] Dornenranke, Schnabelhagel des Krähenfürsten und Eisbiss des Leitwolfs gehen **durch die Rüstung**: Der Schaden ist mit und ohne Rüstung fast gleich
- [ ] Der Ausbruch des Glutwurms ist hart, aber **nicht** durchschlagend: Mit guter Rüstung kostet er weniger
- [ ] Wer ausweicht (Ranken, Ausbruch, Lagerfeuer gegen den Sturm), nimmt deutlich weniger Schaden
- [ ] Der Kampf ist mit voller Ausrüstung schaffbar, aber fordernd: Notieren, wie lange er dauert und ob er zu hart oder zu weich ist
- [ ] Ohne Ziel heilt der Fürst auf bewohntem Boden weiter nichts aus (Ruhe für Bauende bleibt)

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 4. Ohne Apotheosis

**Wo:** Testwelt ohne Apotheosis — **Weg dorthin:** `/fremde spawn fremde:dornling`

- [ ] Der Dornling hat die Grundwerte, es gibt keine Fehlermeldung im Protokoll

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________
