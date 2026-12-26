# Testplan – Wesen der Fremde: Heimatland frei (Stand 25.12.2026)

**Tester:** ____________  **Datum:** ____________  **Umgebung:** ____________

**Vorbereitung:** Neue Testwelt mit OP-Rechten, nicht der Live-Server, Schwierigkeit „Normal“. `fremde-1.21.1-0.1.4.jar` liegt im Ordner `mods`, die alte Jar ist entfernt.

## Tests

### 1. Am Anfang ist es leer

**Wo:** am Weltspawn — **Weg dorthin:** neue Welt, `/fremde status`

- [ ] Das soll passieren: „Hier kommen gerade keine Wesen vor.“
- [ ] Auch nach `/fremde saison set winter` und `/fremde saison set herbst` bleibt es dabei (danach `/fremde saison set auto`)
- [ ] 10 Minuten Spielen am Spawn, Tag und Nacht: keine Wesen der Fremde. Ausnahmen: Gnome an Feldern einer Siedlung und Schratzeln in einem Erdstall

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 2. Das Grenzland bleibt belebt

**Wo:** Ring 1 — **Weg dorthin:** `/tp @s 4500 120 0`, Wald oder Ebene suchen

- [ ] Das soll passieren: Wesen erscheinen wie bisher

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 3. Die Wanderung kommt an

**Wo:** Wald nahe am Weltspawn, unbewohnt, am Tag — **Weg dorthin:** `/fremde tag set 10`, dann `/fremde status`

- [ ] Das soll passieren: Der Moosbock steht mit rund 30 % in der Liste (nur in Wald und Taiga), Dornlinge noch nicht
- [ ] Nach `/fremde tag set 14` steigt er auf rund 70 %

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________
