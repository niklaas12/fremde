# Testplan – Wesen der Fremde 0.3.2: Drachenrüstung und Flugbann

**Tester:** ____________  **Datum:** ____________  **Umgebung:** ____________

**Vorbereitung:** Testwelt mit OP-Rechten, Überlebensmodus (`/gamemode survival`). Ort in der Wildnis: `/tp @s 7000 160 0`. Zum Fliegen einen Trank des Fliegens oder Elytren benutzen.

## Tests

### 1. Drachenrüstung zeigt ihre Wirkung

**Wo:** Inventar. **Weg dorthin:** Kreativinventar → Reiter der Fremde → Feuerdrachenhelm

- [ ] Mit der Maus auf den Helm zeigen: Unter „Je Teil“ stehen −20 % Feuer und −10 % Geschosse
- [ ] Helm und Stiefel anziehen und wieder daraufzeigen: Unter „Getragen (2 von 4)“ stehen −40 % und −20 %
- [ ] Die Rüstungen der anderen fünf Elemente ansehen: Jede zeigt ihre eigenen Wirkungen

### 2. Flugjäger kommen seltener (überholt, siehe fremde-horste-0.4.0.md)

**Wo:** Wildnis bei x 7000. **Weg dorthin:** abheben und geradeaus fliegen

- [ ] In der ersten Minute erscheint niemand
- [ ] Danach erscheinen irgendwann höchstens 2 Jäger. Es kann ein paar Minuten dauern
- [ ] Nach dieser Jagd 5 Minuten weiterfliegen: Es kommen keine neuen

### 3. Höhlen sind sicher

**Wo:** Eingang einer großen Höhle. **Weg dorthin:** fliegen und `/fremde spawn fremde:windreisser` eingeben

- [ ] Fliegend tief in die Höhle flüchten: Der Falke folgt nicht bis hinein und greift dort nicht an
- [ ] Wieder ins Freie fliegen, solange er noch da ist: Er greift wieder an

### 4. Landung nach einem Treffer

**Wo:** über einer Schlucht oder einem Höhleneingang. **Weg dorthin:** dort fliegen und `/fremde spawn fremde:sturmschwinge` eingeben

- [ ] Treffen lassen und nicht steuern: Du landest an der Oberfläche, nicht in der Höhle
- [ ] Dasselbe auf dem eigenen Drachen: Nach dem Absteigen steckst du nicht im Stein
- [ ] In einer Höhle getroffen werden: Du bleibst in der Höhle

## Ergebnis

- [ ] Alles in Ordnung
- [ ] Fehler gefunden (bitte Test-Nummer und Beschreibung notieren):

