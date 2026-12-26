# Testplan – Wesen der Fremde: Welle 7a, Drachen (Stand 22.12.2026)

**Tester:** ____________  **Datum:** ____________  **Umgebung:** ____________

**Vorbereitung:** Testwelt mit OP-Rechten, nicht der Live-Server, Schwierigkeit „Normal“. Die Mod-Datei `fremde-1.21.1-0.1.0.jar` liegt im Ordner `mods`. Alle Tests im **Überlebensmodus** (`/gamemode survival`), weit weg von Dörfern und eigenen Bauten: `/tp @s 5000 100 0`.

**Abkürzung:** Wesen ruft man mit `/summon fremde:<name>`: `flugdrache`, `glutsalamander`, `schuppling`, `schuppenaeltester`. `/fremde lager` errichtet vor einem ein ganzes Lager. `/fremde tag set <zahl>` springt zu einem anderen Spieltag.

## Tests

### 1. Flugdrache: klettern und gleiten

**Wo:** Wald oder Dschungel, bei Tag — **Weg dorthin:** `/summon fremde:flugdrache ~8 ~ ~`, dann schleichend zusehen

- [ ] Das soll passieren: Eine handgroße Echse läuft einen Stamm hinauf, haftet oben und gleitet mit offenen Segeln davon
- [ ] Ohne zu schleichen auf ihn zugehen, während er am Stamm hängt: Er springt ab und gleitet von einem weg
- [ ] Er landet, ohne Schaden zu nehmen, und bleibt nirgends in der Luft hängen

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 2. Flugdrache: auf der Schulter

**Wo:** offene Wiese mit einem Turm oder Hügel — **Weg dorthin:** `/give @s spider_eye 10`, schleichend füttern, bis Herzen kommen

- [ ] Schleichen und Rechtsklick mit leerer Hand: Er sitzt auf der linken Schulter, unten steht kurz, wie man ihn absetzt
- [ ] Ansicht von außen (F5): Er sitzt auf der Schulter, nicht darüber oder im Körper. Er dreht sich mit
- [ ] Ich-Ansicht: Er verdeckt nicht das Bild
- [ ] 13 Blöcke tief springen: 2,5 Herzen Schaden statt 5
- [ ] Schleichen und auf den Boden sehen: Er steigt ab. Schleichen allein setzt ihn nicht ab
- [ ] Mit ihm auf der Schulter die Welt verlassen und wieder betreten: Er sitzt noch da
- [ ] Mit ihm durch ein Netherportal und zurück: Er kommt mit
- [ ] Zu zweit: Der andere Spieler sieht ihn ebenfalls auf der Schulter

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 3. Glutsalamander

**Wo:** Höhle mit Lavasee — **Weg dorthin:** `/summon fremde:glutsalamander ~5 ~ ~`

- [ ] Das soll passieren: Er geht in die Lava und schwimmt oben
- [ ] An Land rollt er sich nach einer Weile ein und schläft in einem Feuer, das nicht ausgeht
- [ ] Das Feuer ausschlagen: Er faucht und greift an. Der Biss setzt einen in Brand
- [ ] Schneebälle werfen: Er nimmt Schaden. Im Regen nimmt er keinen
- [ ] In einem Holzhaus (viele gesetzte Blöcke) legt er sich schlafen: Es entsteht kein Feuer

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 4. Lager und Tausch

**Wo:** Wiese oder Sumpf, bei Tag — **Weg dorthin:** `/fremde lager`, dazu `/give @s gold_ingot 32` und `/give @s cod 32`

- [ ] Das soll passieren: Ein Totem mit Echsenkopf und roten Federn, Moosmatten, vier Schupplinge und ein Ältester mit Federschmuck. Alle bleiben in der Nähe
- [ ] Rechtsklick auf einen Schuppling: Das Handelsfenster öffnet sich mit drei Angeboten, er sieht einen an und bleibt stehen
- [ ] Tauschen: Er nickt und gibt einen Laut. Nach vier Mal ist das Angebot durchgestrichen
- [ ] `/fremde tag set` auf den nächsten Tag: Das Angebot ist wieder da
- [ ] Der Älteste hat fünf Angebote, darunter das Schuppentotem

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 5. Groll

**Wo:** am Lager aus Test 4, gute Rüstung

- [ ] Einen Schuppling schlagen: Das ganze Lager greift an, der Speer sticht nach vorn
- [ ] Mit dem Bogen von vorn schießen: Der Schild fängt den Pfeil. Von hinten trifft er
- [ ] Weglaufen und wiederkommen: Sie greifen wieder an und tauschen nicht
- [ ] Zu zweit: Der andere Spieler kann weiter tauschen
- [ ] Drei Spieltage später: Sie sind wieder friedlich
- [ ] Das Totem abbauen: Es fallen nur Stöcke, und das Lager wird wütend

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 6. Eigenes Schuppentotem

**Weg dorthin:** `/give @s fremde:schuppentotem`

- [ ] Aufstellen: Der Kopf sieht zu einem. In der Hand und im Inventar ist es gut zu erkennen
- [ ] `/summon fremde:schuppling` in der Nähe: Er bleibt beim Totem
- [ ] Abbauen (am schnellsten mit der Axt): Man bekommt das Totem zurück

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 7. Materialien

**Weg dorthin:** `/give @s fremde:salamanderhaut 3`, `/give @s fremde:segelhaut`

- [ ] Salamanderstiefel herstellen (Lederstiefel in die Mitte, Häute links, rechts und darunter), anziehen und auf einem Magmablock stehen: kein Schaden
- [ ] Segelhaut in einen Seltsamen Trank brauen: Trank des Langsamen Falls

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 8. Natürliches Erscheinen (beim Spielen nebenbei)

- [ ] Flugdrachen in Wäldern und Dschungeln von Ring 1, Lager in Sümpfen, Dschungeln und an Flüssen von Ring 2, Glutsalamander an Lava unter Tage in Ring 3

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 9. Bestiarium und Klänge

- [ ] Im Bestiarium stehen die Familien Kleindrachen und Drakonoide mit vier Seiten. Zeichnungen und Texte passen
- [ ] Rufe, Schmerzlaute und das Rauschen beim Gleiten klingen passend und nicht zu laut

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

## Ergebnis

**Gesamt:** ☐ Bestanden  ☐ Nicht bestanden

**Anmerkungen:** ______________________________
