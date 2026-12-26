# Testplan – Wesen der Fremde: Welle 7b, Lindwurm und Schwingdrache (Stand 22.12.2026)

**Tester:** ____________  **Datum:** ____________  **Umgebung:** ____________

**Vorbereitung:** Testwelt mit OP-Rechten, nicht der Live-Server, Schwierigkeit „Normal“. Die Mod-Datei `fremde-1.21.1-0.1.0.jar` liegt im Ordner `mods`. Alle Tests im **Überlebensmodus** (`/gamemode survival`), weit weg von Dörfern und eigenen Bauten: `/tp @s 5000 100 0`. Gute Rüstung und ein Bett in der Nähe helfen.

**Abkürzung:** Wesen ruft man mit `/summon fremde:lindwurm` und `/summon fremde:schwingdrache`.

## Tests

### 1. Lindwurm: Griff im Wasser

**Wo:** See oder Fluss, mindestens 3 Blöcke tief — **Weg dorthin:** `/summon fremde:lindwurm` im Wasser, dann etwa 10 Blöcke entfernt hineinspringen

- [ ] Das soll passieren: Er schwimmt schnell heran, packt zu und schleppt einen ans Ufer. Man hängt vor seinem Maul und verliert langsam Herzen
- [ ] Unten steht nach kurzer Zeit „Schlag zu, damit er loslässt!“
- [ ] Schleichen befreit nicht. Einmal zuschlagen befreit sofort
- [ ] Nicht zuschlagen: Am Ufer spuckt er einen auf festem Boden aus und kämpft dort weiter. Man steckt nicht in einem Block fest
- [ ] Während des Griffs die Welt verlassen und wieder betreten: Man ist frei

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 2. Lindwurm: Boot

**Wo:** derselbe See, im Boot

- [ ] Das soll passieren: Das Boot wird spürbar zum Ufer gezogen, auch wenn man dagegen rudert
- [ ] Ein Schlag aus dem Boot auf ihn: Er lässt los
- [ ] Am Ufer steigt man unfreiwillig aus, das Boot bleibt ganz
- [ ] Zu zweit im Boot: Beide werden mitgezogen, ein Schlag von einem reicht

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 3. Lindwurm: Köder

**Wo:** Ufer desselben Sees — **Weg dorthin:** `/give @s lead`, `/give @s oak_fence`, `/summon cow`. Zaun etwa 8 Blöcke vom Wasser setzen, Kuh mit der Leine daran binden, selbst mindestens 15 Blöcke weggehen

- [ ] Das soll passieren: Er kriecht aus dem Wasser zur Kuh, schlägt sie und frisst etwa 12 Sekunden lang
- [ ] An Land ist er langsam, und Treffer machen deutlich mehr Schaden als im Wasser
- [ ] Danach kriecht er von selbst ins Wasser zurück
- [ ] Eine zweite Kuh am selben Tag lockt ihn nicht mehr

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 4. Schwingdrache am Boden

**Wo:** offene Fläche oder Berggipfel — **Weg dorthin:** `/summon fremde:schwingdrache ~10 ~14 ~`

- [ ] Das soll passieren: Er kreist, stößt herab, packt zu, trägt einen etwa 6 Blöcke hoch und lässt einen fallen
- [ ] Beim nächsten Mal zuschlagen, während er trägt: Er lässt sofort los. Schleichen hilft nicht
- [ ] Zu zweit: Ein Pfeil des anderen auf den Drachen befreit einen ebenfalls
- [ ] Der zweite Angriff ist ein Stich mit dem Schwanz, man ist vergiftet
- [ ] Unter ein Dach gehen: Er kreist noch kurz darüber und gibt auf

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 5. Schwingdrache in der Luft

**Wo:** Gebirge weit draußen, mit einer Flugmöglichkeit im Überlebensmodus (Elytren oder Trank)

- [ ] Fliegen, während einer in der Nähe ist: Er verfolgt einen, der Stoß beendet den Flug und gibt Flugbann
- [ ] Man sinkt langsam zu Boden, statt abzustürzen

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 6. Ausrüstung

**Weg dorthin:** `/give @s fremde:lederschwingen`, `/give @s fremde:wurmzahnspeer`, `/give @s fremde:stacheldolch`, dazu die vier Teile `fremde:lindwurm_helm`, `_brust`, `_beine`, `_stiefel`

- [ ] Lederschwingen anziehen und von einem Turm springen: Man gleitet, am Rücken sieht man rostrote Lederflügel
- [ ] Beim Gleiten eine Rakete zünden: Nichts passiert, die Rakete bleibt, unten steht ein Hinweis
- [ ] Die Lindwurm-Rüstung sitzt richtig am Körper, und man schwimmt schneller
- [ ] Der Speer reicht weiter als ein Schwert und trifft Fische und Ertrunkene im Wasser härter
- [ ] Der Dolch vergiftet Tiere und Monster

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 7. Tausch

**Weg dorthin:** `/fremde lager`, dazu `/give @s gold_ingot 32`

- [ ] Der Älteste tauscht 6 Goldbarren gegen eine Lindwurmschuppe und hat insgesamt sechs Angebote

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 8. Natürliches Erscheinen (beim Spielen nebenbei)

- [ ] Lindwürmer in Sümpfen, Mangroven und großen Seen von Ring 3, Schwingdrachen über Bergen und Badlands von Ring 4
- [ ] Bei eigenen Siedlungen am Wasser holt kein Lindwurm die angeleinten Kühe

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 9. Aussehen, Klänge und Bestiarium

- [ ] Der Lindwurm schlängelt sich, verschwindet nicht am Bildrand, und beim Lauern liegt er flach am Grund
- [ ] Im Bestiarium steht die Familie Lindwürmer mit zwei Seiten. Zeichnungen und Texte passen
- [ ] Rufe, Bisse und Flügelschläge klingen passend und nicht zu laut

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

## Ergebnis

**Gesamt:** ☐ Bestanden  ☐ Nicht bestanden

**Anmerkungen:** ______________________________
