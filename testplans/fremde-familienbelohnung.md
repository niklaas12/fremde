# Testplan – Wesen der Fremde: Belohnungen für vollständige Familien (Stand 17.12.2026)

**Tester:** ____________  **Datum:** ____________  **Umgebung:** ____________

**Vorbereitung:** Testwelt mit OP-Rechten, nicht der Live-Server. Die Mod-Datei `fremde-1.21.1-0.1.0.jar` liegt im Ordner `mods` (der Spieltag der Fremde startet mit dem ersten Start). Überlebensmodus (`/gamemode survival`). Vor jedem Abschnitt das Bestiarium leeren: `/fremde bestiarium zuruecksetzen @s`. Ein Bestiarium ins Inventar: `/give @s fremde:bestiarium`.

**Hintergrund:** Eine Familie ist vollständig, wenn alle ihre Arten mindestens gesichtet sind. Dafür gibt es vier Belohnungen, alle nur Komfort: Kennerblick, Fährtenkunde, Lesezeichen (ganze Klasse) und Goldschnitt (alles).

## Tests

### 1. Familie vollständig: Siegel, Fährten und Meldungen

**Wo:** überall — **Weg dorthin:** nacheinander `/fremde bestiarium freischalten @s fremde:bovistling`, `fremde:pilzling`, `fremde:glimmpilzling`, `fremde:moosmorchel`

- [ ] Das soll passieren: Nach dem vierten Befehl steht im Chat in Gold „Familie vollständig erfasst: Pilzvolk …“ mit Hinweis auf Siegel, Fährten und Kennerblick
- [ ] Direkt danach eine zweite goldene Zeile: „Alle Familien der Klasse Pilze erfasst. Ein Lesezeichen markiert sie im Bestiarium.“ (Pilze haben nur eine Familie)
- [ ] Bestiarium öffnen, Familie Pilzvolk aufschlagen: links das rote Siegel, rechts unter jeder Art eine kleine graue Zeile wie „Ring 1–4 · ganzjährig“
- [ ] Die Zeilen passen auf die Seite, nichts ragt über den Rand, nichts überlappt
- [ ] Eine andere Familie aufschlagen (zum Beispiel Hufwild): keine Fährtenzeilen

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 2. Fährten prüfen

**Wo:** überall — **Weg dorthin:** wie Test 1, dazu `/fremde wesen` für die Grundfront der Wesen

- [ ] Die Ringe der Fährte passen zur Front: Ein Wesen mit Grundfront 2 zeigt etwa „Ring 1–4“ (Ring 1 ist der dünne Rand vor der Front)
- [ ] `/fremde front fremde:pilzling set 4`, Bestiarium schließen und neu öffnen: Die Fährte des Pilzlings ändert sich
- [ ] Mit Ecliptic Seasons: Wesen, die nur in manchen Jahreszeiten aktiv sind, zeigen sie, zum Beispiel „Herbst, Winter“ oder „außer Sommer“. Ohne Ecliptic Seasons steht überall „ganzjährig“
- [ ] `/fremde bestiarium freischalten @s fremde:fahler_gast` und `fremde:koenig_in_gelb`, Familie Hof von Karkosa aufschlagen: Fahler Gast „Ring 4“, König in Gelb „nur auf besondere Weise“

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 3. Kennerblick

**Wo:** Ebene, tagsüber — **Weg dorthin:** wie Test 1, dann `/fremde spawn fremde:pilzling` und `/fremde spawn fremde:moosbock`, einige Blöcke zurückgehen

- [ ] Das soll passieren: Den Pilzling ansehen: Über der Schnellleiste steht „Pilzling · Pilzvolk“
- [ ] Solange man hinsieht, bleibt die Anzeige stehen. Wegsehen: Sie blendet nach kurzer Zeit aus
- [ ] Den Moosbock ansehen: keine Anzeige (Hufwild ist nicht vollständig)
- [ ] Mehr als 24 Blöcke Abstand: keine Anzeige. Hinter einer Wand: keine Anzeige
- [ ] `/fremde bestiarium freischalten @s alle`, dann mehrmals `/fremde spawn fremde:aschkraehen`, bis eine Weiße Krähe dabei ist (seltene Form, kann dauern): Die Weiße Krähe wird als „Weiße Krähe“ erkannt, die anderen als „Aschkrähen“
- [ ] Ein Irrlicht ansehen: Es heißt nur „Irrlicht“, die Farbe (rot oder blau) wird nicht verraten

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 4. Lesezeichen

**Wo:** überall — **Weg dorthin:** nach Test 1 das Bestiarium öffnen

- [ ] Das soll passieren: Am rechten Buchrand ragt ein farbiges Lesezeichen heraus
- [ ] Mit der Maus darüber: Es ragt weiter heraus, ein Hinweis zeigt „Pilze“
- [ ] Klick darauf: Das Buch springt zur Familie Pilzvolk
- [ ] Auf einer Seite der Klasse Pilze ragt das Zeichen weiter heraus als sonst
- [ ] Die Lesezeichen verdecken weder die Blätter-Pfeile noch Text

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 5. Goldschnitt

**Wo:** überall — **Weg dorthin:** `/fremde bestiarium freischalten @s alle`, dann das Bestiarium öffnen

- [ ] Das soll passieren: Im Chat am Ende „Alle Familien der Fremde erfasst. Dein Bestiarium bekommt einen Goldschnitt.“ mit Klang
- [ ] Der untere Seitenschnitt und die äußeren Seitenränder sind golden, das rote Lesebändchen liegt darüber
- [ ] Titelseite: „Das Große Buch der Fremde“ in Goldbraun, darunter der Spielername und „Alle Familien erfasst“
- [ ] Am Rand stehen jetzt für jede Klasse ein Lesezeichen in eigener Farbe. Alle passen untereinander auf den Buchrand
- [ ] Jede Familienseite zeigt Siegel und Fährten. Bei der größten Familie (Hufwild, Kerfe, 7 Arten) passt die Liste noch auf die Seite

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

## Ergebnis

☐ Alles OK  ☐ Mit Mängeln (siehe Bemerkungen)

Unterschrift: ____________________
