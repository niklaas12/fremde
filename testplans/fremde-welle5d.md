# Testplan – Wesen der Fremde: Welle 5d, der König in Gelb (Stand 16.12.2026)

**Tester:** ____________  **Datum:** ____________  **Umgebung:** ____________

**Vorbereitung:** Testwelt mit OP-Rechten, nicht der Live-Server, Schwierigkeit „Normal“. Die Mod-Datei `fremde-1.21.1-0.1.0.jar` liegt im Ordner `mods` (der Spieltag der Fremde startet mit dem ersten Start). **Apotheosis muss installiert sein**: Der König kommt erst ab Welt-Stufe Summit. Alle Tests im **Überlebensmodus** (`/gamemode survival`) mit sehr guter Rüstung, Schwert, Bogen, Essen und Heiltränken. Ort im Unbekannten: `/tp @s 13500 100 0` (Ring 4), dort ein offenes, flaches Gelände weit weg von Dörfern und eigenen Bauten suchen.

**Hinweis:** Der Text des Stücks ist seit 17.12.2026 geschrieben, seit 18.12.2026 ein durchgehendes Buch mit mehr Regieanweisungen (Akt 1: 59 Seiten, Akt 2: 30 Seiten, gehobene Sprache). Getestet wird, ob das Buch sich öffnet, die Akte richtig aussehen und keine Seite abgeschnitten ist.

**Abkürzungen:** Stück: `/give @s fremde:stueck`. Nacht: `/time set midnight`. Welt-Stufe: über das Menü von Apotheosis (Summit oder Pinnacle). Den König direkt: `/fremde spawn fremde:koenig_in_gelb` (zählt nicht fürs Bestiarium).

## Tests

### 1. Das Stück lesen

**Wo:** überall, tagsüber — **Weg dorthin:** Stück per `/give` holen

- [ ] Das soll passieren: Der Hinweistext sagt „Ein Stück in zwei Akten. Der zweite folgt auf den ersten.“
- [ ] Rechtsklick: Ein Buch öffnet sich mit Titelseite, Personen mit Ort und Zeit, und dem Lied der Cassilda. Rollen stehen fett, Regieanweisungen grau und kursiv. Fast jede Rede hat eine kurze Anweisung (etwa „(gähnt hinter der Hand)“), dazu Auftritte, Abgänge, Pausen, Licht und Musik
- [ ] Alle Seiten des ersten Akts durchblättern: Keine Seite ist unten abgeschnitten, keine Zeile bricht mitten im Wort um. Das Lied steht Strophe für Strophe auf vier Seiten, der erste Akt endet mit „Keine Maske? Keine Maske!“, Camillas Schrei und „(Rasch Vorhang.)“, die nächste Seite heißt „Ende des ersten Akts“
- [ ] Schon beim Aufschlagen Entrückung I für etwa eine Minute
- [ ] Weiterblättern: Ohne neues Öffnen folgt direkt „ZWEITER AKT“. Beim Aufschlagen dieser Seite kommt Entrückung III, auch wenn man nur mit einem Seitenlink oder der Bild-ab-Taste dorthin springt
- [ ] Der zweite Akt wird schnell unlesbar (flimmernde Zeichen): Auf seiner ersten Seite ist noch etwa die Hälfte lesbar, nach gut zehn Seiten (Ende der ersten Szene) ist alles verschleiert. Ganz am Ende lesbar sind nur einzelne dunkelrote Wörter (Gelb, zweiundvierzigste, Karkosa, Cassildas Ruf, der Anfang der letzten Strophe) und die Überschriften der Szenen. Regieanweisungen sind verschleiert, aber kursiv und grau erkennbar, auch über mehrere Zeilen
- [ ] Entrückung III kommt nur einmal je Aufschlagen: Zurück- und wieder Vorblättern löst nichts mehr aus. Kein Dunst, kein König (es ist Tag)

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 2. Der Vorhang

**Wo:** Ring 4, offenes Gelände, fern jeder Siedlung — **Weg dorthin:** Welt-Stufe Summit, `/time set midnight`, unter freiem Himmel das Stück aufschlagen und bis zum zweiten Akt blättern

- [ ] Das soll passieren: Gelber Dunst steigt um einen auf und wird dichter, ab und zu ein Höhlenklang
- [ ] Nach 90 Sekunden erscheint der König etwa 24 Blöcke entfernt, schräg zur Blickrichtung. Meldung „Ein Vorhang hebt sich. Das Stück beginnt.“
- [ ] Gegenprobe: Dasselbe auf Welt-Stufe Haven, unter einem Dach oder tagsüber: kein Dunst, kein König

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 3. Szene I: Der Hof

**Wo:** wie Test 2 — **Weg dorthin:** der König ist erschienen

- [ ] Das soll passieren: Gelbe Leiste „König in Gelb“. Er steht still und liest im Buch, er schlägt nicht zu
- [ ] Bald kommen 3 Fahle Gäste, später je 5 (höchstens 8 zugleich). Sie greifen an und lassen nichts fallen
- [ ] Ein Spieler bekommt das Gelbe Zeichen: Er leuchtet, über dem Kopf schwebt gelber Staub, Meldung oben
- [ ] Wer das Zeichen trägt und den König sehen kann, nimmt alle 2 Sekunden Schaden trotz Rüstung. Hinter einem Block passiert nichts

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 4. Szene II: Die Maske

**Wo:** wie Test 2 — **Weg dorthin:** den König auf zwei Drittel seines Lebens bringen

- [ ] Das soll passieren: Meldung „Szene II: Die Maske“. Er geht jetzt auf Spieler zu und schlägt zu
- [ ] Etwa alle 15 Sekunden: Meldung „Die Zwillingssonnen gehen auf“, kurze Funken am Rand, dann wandern zwei orange Streifen gegeneinander über den Boden. Wer getroffen wird, nimmt Schaden trotz Rüstung
- [ ] Etwa alle 20 Sekunden verschwindet er in einem der Gäste. Der richtige hat gelben Dunst und Rauch am Fuß
- [ ] Ein Schlag auf den falschen Gast trifft nur den Gast. Ein Schlag auf den richtigen trifft den König, und er zeigt sich wieder

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 5. Szene III: Karkosa

**Wo:** wie Test 2 — **Weg dorthin:** den König auf ein Drittel seines Lebens bringen

- [ ] Das soll passieren: Meldung „Szene III: Karkosa“, die Maske fällt, darunter nur Dunkelheit
- [ ] Alle in der Nähe haben Entrückung III
- [ ] Hinter jedem Spieler bleiben dunkle Schatten am Boden, die wachsen. Wer darin steht, nimmt jede Sekunde Schaden. Wer in Bewegung bleibt, entgeht ihnen

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 6. Sieg und Ruhe

**Wo:** wie Test 2 — **Weg dorthin:** einen zweiten König rufen, dann weiter als 64 Blöcke weglaufen

- [ ] Das soll passieren: Weglaufen: Nach ein paar Sekunden klappt er das Buch zu und ist fort, die Gäste auch
- [ ] Erneut lesen (Test 2): Er kommt mit dem Leben zurück, mit dem er ging, nicht geheilt
- [ ] Ihn erlegen: Beute sind Blasse Maske, Gelbes Zeichen und Mantelfetzen
- [ ] Das Stück im eigenen Inventar zerfällt mit einer Meldung
- [ ] Danach finden die Sieger 30 Spieltage lang kein Stück in Truhen und Horten (schwer zu prüfen, Stichprobe genügt)
- [ ] Ein Spieler, der nicht dabei war, findet das Stück weiter und kann vom Fahlen Gast eingeladen werden
- [ ] Mit dem Gelben Zeichen (ohne das Wesen anzugreifen): Leerenpuls des Dunkelgestirns, Lied und Sog des Tiefenchors und Traumschlag und Stampfer des Traumschläfers lassen den Träger aus

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 7. Die Einladung

**Wo:** Ring 4, nachts, in der Nähe eines Knochenhorts (Nest eines Knochensammlers) — **Weg dorthin:** `/fremde spawn fremde:fahler_gast` zählt nicht, es braucht einen echten Gast: `/fremde unruhe set 60` und nachts in Ring 4 warten, bis einer kommt. Dann vor ihm schleichen und ihn ansehen, während er sich verbeugt

- [ ] Das soll passieren: Er nickt, Meldung „lässt eine Einladung zurück“, eine gelbe Karte liegt im Inventar
- [ ] Die Karte zeigt eine Himmelsrichtung („Gen Abend“ und so weiter) und eine grobe Entfernung, beides ändert sich beim Gehen
- [ ] In 32 Blöcken um den Hort schimmert sie
- [ ] Den Hort öffnen: Das Stück liegt darin. Die Karte zerfällt
- [ ] Ein zweiter Spieler, der denselben Hort öffnet, findet kein zweites Stück
- [ ] Ohne passenden Hort: Der Gast nickt nur und geht, ohne Karte
- [ ] Danach `/fremde unruhe set 0`

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 8. Blasse Maske, Gelbes Zeichen, Mantelfetzen

**Wo:** Ring 4 — **Weg dorthin:** `/give @s fremde:blasse_maske`, `/give @s fremde:gelbes_zeichen`, `/give @s fremde:mantelfetzen`

- [ ] Das soll passieren: Blasse Maske in der Nebenhand oder im Talisman-Slot: Lesen des zweiten Akts gibt keine Entrückung, eine bestehende fällt sofort ab
- [ ] Gelbes Zeichen in der Nebenhand: sofort Entrückung I, solange man es trägt
- [ ] Mit dem Zeichen eine Aberration rufen (`/fremde spawn fremde:stueckwerk`): Sie greift nicht an. Nach einem eigenen Schlag wehrt sie sich
- [ ] Mantelfetzen am Schmiedetisch als Besatz auf einer Rüstung: ocker gefärbt

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 9. Bestiarium und Aussehen

**Wo:** überall — **Weg dorthin:** `/fremde bestiarium freischalten @s alle`, dann das Bestiarium öffnen

- [ ] Beim Hof von Karkosa steht jetzt auch der König in Gelb, „Außerhalb der Ringe“
- [ ] Modell und Animationen wirken stimmig (hohe Gestalt in gelber Robe mit Kapuze, Lesen, Gehen, Ruf mit erhobenen Armen, Schlag), keine lila-schwarzen Texturen. Stück, Einladung, Blasse Maske, Gelbes Zeichen und Mantelfetzen haben eigene Bilder

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

## Ergebnis

☐ Alles OK  ☐ Mit Mängeln (siehe Bemerkungen)

Unterschrift: ____________________
