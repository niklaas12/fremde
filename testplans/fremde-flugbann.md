# Testplan – Wesen der Fremde: Flugbann und Windreißer (Stand 15.12.2026)

**Tester:** ____________  **Datum:** ____________  **Umgebung:** ____________

**Vorbereitung:** Testwelt mit OP-Rechten, nicht der Live-Server. Die Mod-Datei `fremde-1.21.1-0.1.0.jar` liegt im Ordner `mods` (der Spieltag der Fremde startet mit dem ersten Start). Alle Tests im **Überlebensmodus** (`/gamemode survival`), außer wo etwas anderes steht. Ein Ort in der Wildnis: `/tp @s 7000 160 0` (Ring 2). Mit `/fremde flug` sieht man jederzeit Flugzeit, Ring und ob der Ort frei ist.

**Abkürzung:** Damit man nicht auf den Zufall warten muss, kann man Windreißer mit `/fremde spawn fremde:windreisser` rufen. Sie greifen nur an, wenn man fliegt.

## Tests

### 1. Windreißer tauchen auf, wenn man fliegt

**Wo:** Wildnis bei x 7000 — **Weg dorthin:** Trank des Fliegens (Apotheosis) trinken und abheben

- [ ] Einige Minuten geradeaus fliegen. `/fremde flug` zeigt, dass die Flugzeit steigt und der Ort ein „Jagdgebiet“ ist
- [ ] Das soll passieren: Nach 60 Sekunden oder später (es kann ein paar Minuten dauern) erscheinen 1 bis 2 graue Falken über einem und kreisen
- [ ] Die Falken stoßen herab. Nach einem Treffer endet der Flug, man sinkt langsam zu Boden (Langsamer Fall), und es gibt keinen Fallschaden
- [ ] Oben links erscheint der Effekt „Flugbann“ mit dem Symbol einer Feder mit rotem Riss
- [ ] Das darf nicht passieren: Absturz mit Fallschaden oder Tod

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 2. Der Bann wirkt bei jeder Flugart

**Wo:** Wildnis bei x 7000 — **Weg dorthin:** wie Test 1, mit der jeweiligen Flugart; ein Windreißer muss treffen

- [ ] **Trank des Fliegens (Apotheosis):** Während des Banns lässt sich nicht abheben (zweimal Springen geht nicht)
- [ ] **Charm mit Fliegen (Apotheosis):** wie beim Trank
- [ ] **Sword Immortal (NeoOrigins), Schwert in der Hand:** Während des Banns lässt sich nicht abheben. Man darf kurz anheben, fällt aber sofort wieder
- [ ] **Elytra:** Sie klappt nach dem Treffer zu und lässt sich während des Banns nicht öffnen
- [ ] **Engelsflügel (Iron's Spellbooks):** wie bei der Elytra
- [ ] Nach etwa 15 Sekunden ist der Effekt weg, und jede Flugart funktioniert wieder
- [ ] Ein zweiter Treffer während des Banns verlängert ihn (sichtbar an der Restzeit des Effekts)

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 3. Am Boden ist man sicher

**Wo:** Wildnis bei x 7000 — **Weg dorthin:** Nach einem Treffer landen und stehen bleiben

- [ ] Die Windreißer kreisen noch etwa 20 Sekunden über einem
- [ ] Das darf nicht passieren: Ein Windreißer greift einen Spieler am Boden an
- [ ] Danach steigen sie auf und verschwinden
- [ ] Mit Pfeil und Bogen auf einen Windreißer schießen: Er weicht oft aus, ist aber zu treffen

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 4. Heimatland und eigene Basis bleiben frei

**Wo:** am Weltspawn (Ring 0) und an einer bebauten Basis in der Wildnis — **Weg dorthin:** `/tp @s 0 160 0`, danach zu einer Basis mit Häusern, Fackeln und Werkbänken bei x 7000

- [ ] Am Spawn 1 Minute fliegen: Es kommen keine Windreißer. `/fremde flug` zeigt „frei (Heimatland oder bewohnt)“, die Flugzeit steigt nicht
- [ ] Über der bebauten Basis 1 Minute fliegen: ebenfalls keine Windreißer, `/fremde flug` zeigt „frei“ (falls nicht: `/fremde zivilisation` muss mindestens 30 % zeigen)
- [ ] Im Kreativmodus (`/gamemode creative`) in der Wildnis fliegen: Es kommen nie Windreißer

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 5. Gleitflug abschalten

**Wo:** Config-Datei — **Weg dorthin:** Welt schließen, in `config/fremde-common.toml` im Abschnitt `[flugbann]` `gleitflug = false` setzen, Welt wieder betreten (danach zurücksetzen)

- [ ] Mit der Elytra in der Wildnis 1 Minute gleiten: Es kommen keine Windreißer, `/fremde flug` zeigt „nur Kreativflug“
- [ ] Mit dem Trank des Fliegens: Windreißer kommen wie in Test 1

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 6. Drops und Bestiarium

**Wo:** Wildnis bei x 7000 — **Weg dorthin:** Windreißer erlegen, Bestiarium öffnen

- [ ] Ein erlegter Windreißer lässt manchmal Windfedern fallen
- [ ] Im Bestiarium steht der Windreißer bei den Greifvögeln, mit Zeichnung und Text
- [ ] Der Name im Spiel lautet „Windreißer“, die Untertitel (Schrei, Stoß) sind deutsch

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

## Ergebnis

☐ Alles OK  ☐ Nacharbeit nötig — Bemerkung: ______________________________
