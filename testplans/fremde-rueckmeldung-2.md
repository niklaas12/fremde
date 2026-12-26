# Testplan – Wesen der Fremde: König in Gelb und Drachen nach der zweiten Rückmeldung (Stand 23.12.2026)

**Tester:** ____________  **Datum:** ____________  **Umgebung:** ____________

**Vorbereitung:** Testwelt mit OP-Rechten, nicht der Live-Server, Schwierigkeit „Normal“. Die neue Mod-Datei `fremde-1.21.1-0.1.2.jar` liegt im Ordner `mods`, die alte ist entfernt. Ein Ort im Unbekannten: `/tp @s 13500 100 0` (Ring 4).

## Tests

### 1. Der zweite Akt

**Wo:** überall — **Weg dorthin:** Buch „Der König in Gelb“ aus dem Kreativmenü, bis zum zweiten Akt blättern

- [ ] Das soll passieren: Fast alles flimmert. Nur einzelne Wörter wie „Gelb“ und „Karkosa“ sind zu lesen
- [ ] Bei Tag gelesen: Der Chat sagt, dass das Stück nur bei Nacht gegeben wird

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 2. Der König erscheint

**Wo:** Ring 4, freier Himmel, fern jeder Siedlung — **Weg dorthin:** `/apoth set_world_tier @s pinnacle`, `/time set 14000`, `/fremde koenig` (muss melden, dass er käme), dann das Buch bis zum zweiten Akt lesen

- [ ] Das soll passieren: Der Chat meldet gelben Dunst. Nach 45 Sekunden steht der König in Sichtweite
- [ ] Im Kreativmodus: Er bleibt stehen und verschwindet nicht nach einigen Sekunden

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 3. Der Kampf

**Wo:** wie Test 2, Überlebensmodus mit voller Ausrüstung — **Weg dorthin:** `/fremde koenig ruf` holt ihn sofort

- [ ] Das soll passieren: Eine Anweisung steht groß im Bild, zum Beispiel „(Alle knien.)“. Wer gehorcht, bleibt heil, und der König „verliert die Zeile“. Wer nicht gehorcht, nimmt Schaden
- [ ] Ab Szene II steht er plötzlich hinter einem. Umdrehen und ansehen verhindert den Schlag
- [ ] Sieht man ihn lange an, springt der eigene Blick herum
- [ ] In Karkosa stehen mehrere blasse Könige da, der Nebel ist schwarz, es ist still
- [ ] Kurz vor Schluss fällt der Vorhang, dann kommt er noch einmal

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 4. Das Ende

**Wo:** wie Test 3 — **Weg dorthin:** ihn bis zum Ende bekämpfen

- [ ] Das soll passieren: Er fällt nicht um. Er verneigt sich, klappt das Buch zu, dreht sich um, geht und verschwindet
- [ ] Blasse Maske, Gelbes Zeichen und Mantelfetzen liegen da

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 5. Drachen am Boden

**Wo:** freies Feld — **Weg dorthin:** `/fremde drache feuer erwachsen`, danach andere Elemente und Stufen, einige Minuten zusehen

- [ ] Das soll passieren: Die Schwingen liegen gefaltet an den Seiten, nichts steht wie eine Kiste über dem Rücken
- [ ] Der Kopf schwenkt nicht mehr im Takt. Ab und zu gähnt er, schüttelt sich, wittert am Boden oder lüftet die Schwingen
- [ ] Er ist etwas größer als vorher

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 6. Reiten und Angriff

**Wo:** freies Feld mit Zombies — **Weg dorthin:** eigenen erwachsenen Drachen mit leerer Hand anklicken

- [ ] Das soll passieren: F5 zeigt den ganzen Drachen
- [ ] Nach etwa 3 Sekunden stehen die Tasten über der Schnellleiste
- [ ] Linke Maustaste: Er beißt, worauf man zeigt. R: Odem. G in der Luft: Sturzangriff

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 7. Vögel unter einem Dach

**Wo:** große Höhle oder Halle mit einigen Säulen oder Zäunen — **Weg dorthin:** `/fremde spawn fremde:nebeleule`, danach `fremde:aschkraehen`

- [ ] Das soll passieren: Sie fliegen zügig auf eine Säule und setzen sich. Keiner hängt auf und ab wippend in der Luft

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

## Fehler melden

- Schritte, die zum Fehler führen, dazu Screenshot und die Datei `logs/latest.log`
