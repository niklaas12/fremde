# Testplan – Wesen der Fremde: Über den Wolken (Stand 16.12.2026)

**Tester:** ____________  **Datum:** ____________  **Umgebung:** ____________

**Vorbereitung:** Testwelt mit OP-Rechten, nicht der Live-Server. Die Mod-Datei `fremde-1.21.1-0.1.0.jar` liegt im Ordner `mods` (der Spieltag der Fremde startet mit dem ersten Start). Wolken in den Grafikeinstellungen einschalten. Im Inventar: Elytra, Feuerwerksraketen und eine Schere.

**Ort:** `/tp @s 10000 210 0` (Tiefe Fremde), im Kreativmodus, sofort losfliegen, tagsüber (`/time set day`).

**Hinweis:** Wer im Überlebensmodus länger als 20 Sekunden fliegt oder gleitet, lockt Himmelsjäger an. Das ist gewollt und kein Fehler. Auf dem Wal sitzend passiert es nicht.

## Tests

### 1. Wesen erscheinen von selbst

**Wo:** Über den Wolken — **Weg dorthin:** wie unter „Ort“, dann 5 Minuten langsam umherfliegen

- [ ] Das soll passieren: Nach einiger Zeit zieht ein Wolkenwal vorbei, oder eine Herde Schäfchenwolken grast auf der Wolkendecke
- [ ] Nie sind zwei Wale gleichzeitig in der Nähe
- [ ] Aussehen prüfen: Der Wal bewegt Schwanz und Flossen ruhig auf und ab, die Schäfchen hüpfen und senken beim Grasen den Kopf

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 2. Auf dem Wolkenwal mitreisen

**Wo:** Über den Wolken — **Weg dorthin:** `/fremde spawn fremde:wolkenwal`, dann `/gamemode survival`, sobald man auf ihm sitzt

- [ ] Mit leerer Hand rechts auf den Wal klicken
- [ ] Das soll passieren: Man sitzt auf seinem Rücken zwischen den Wolkenbauschen, nicht darin und nicht darüber
- [ ] Der Wal zieht weiter und lässt sich nicht lenken
- [ ] Eine Minute sitzen bleiben: Der Wal singt, und eine Himmelsambra liegt im Inventar
- [ ] Mit der Schleichen-Taste absteigen: Man sinkt langsam zu Boden und nimmt keinen Schaden

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 3. Vom Blas hochgetragen werden

**Wo:** Über dem Wal — **Weg dorthin:** wie in Test 2, aber mit angelegter Elytra im Überlebensmodus knapp über seinem Rücken kreisen

- [ ] Warten, bis eine weiße Wolkensäule aus seinem Rücken steigt (alle 10 bis 15 Sekunden), und hindurchgleiten
- [ ] Das soll passieren: Man wird deutlich nach oben getragen und kann weitergleiten

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 4. Schäfchenwolke scheren

**Wo:** Auf der Wolkendecke — **Weg dorthin:** `/fremde spawn fremde:schaefchenwolke`, mehrmals

- [ ] Mit der Schere rechts auf ein Schäfchen klicken
- [ ] Das soll passieren: 1 bis 3 Wolkenflaum liegen im Inventar, und das Schäfchen hat kein Wolkenvlies mehr
- [ ] Etwa 3 Minuten warten: Das Vlies ist wieder da
- [ ] Ein Schäfchen schlagen: Die ganze Herde flieht nach oben
- [ ] Im Überlebensmodus fallen lassen und Wolkenflaum benutzen: Man sinkt 10 Sekunden lang langsam

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 5. Schäfchen begleiten den Wal

**Wo:** Über den Wolken — **Weg dorthin:** Wal und drei Schäfchenwolken rufen wie in Test 2 und 4

- [ ] Auf den Wal setzen und kurz warten
- [ ] Das soll passieren: Die Schäfchen kommen heran und fliegen neben einem her
- [ ] Vom Sitz aus scheren: Das klappt ohne abzusteigen

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 6. Den Wal mit Himmelsambra rufen

**Wo:** Auf einem Berg ab Höhe 120 — **Weg dorthin:** Himmelsambra aus Test 2 in die Hand nehmen, den Wal aus Test 2 vorher vertreiben oder weit weggehen

- [ ] Himmelsambra benutzen
- [ ] Das soll passieren: Die Meldung „Über den Wolken antwortet ein tiefer Gesang.“ erscheint. Ein Wal kommt herab und wartet so nah, dass man aufsteigen kann
- [ ] Aufsteigen: Er steigt mit einem wieder über die Wolken
- [ ] Im Tal noch einmal benutzen: Es kommt kein Wal, eine Meldung erklärt warum, und die Himmelsambra bleibt erhalten

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 7. Einträge im Bestiarium

**Wo:** Bestiarium — **Weg dorthin:** Das Buch im Inventar haben und einen Wal und ein Schäfchen aus Test 1 ansehen

- [ ] Das soll passieren: Es gibt eine neue Familie „Wolkenzieher“ mit den Seiten „Wolkenwal“ und „Schäfchenwolke“, jeweils mit Zeichnung

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 8. Vom Wolkenotter aufgefangen werden

**Wo:** Über den Wolken, über Höhe 200 — **Weg dorthin:** Wie in Test 1 nach oben fliegen und mit dem „Wolkenotter-Spawn-Ei“ einen Otter rufen

- [ ] Vorher rohen Fisch einpacken. Den Otter ansehen: Er schwimmt in Wellen durch die Luft und dreht sich ab und zu um sich selbst
- [ ] Mit rohem Fisch in der Hand rechtsklicken: Herzen erscheinen, ein Fisch ist verbraucht
- [ ] In den Überlebensmodus wechseln und abstürzen
- [ ] Das soll passieren: Der Otter taucht hinterher und fängt einen auf. Man sinkt langsam weiter und landet ohne Schaden
- [ ] Einen anderen Otter rufen, ihn nicht füttern und wieder abstürzen: Er hilft nicht

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________
