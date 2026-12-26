# Testplan – Wesen der Fremde: Basilisk und Spiegelschild (Stand 23.12.2026)

**Tester:** ____________  **Datum:** ____________  **Umgebung:** ____________

**Vorbereitung:** Testwelt mit OP-Rechten, nicht der Live-Server, Schwierigkeit „Normal“. Die Mod-Datei `fremde-1.21.1-0.1.0.jar` liegt im Ordner `mods`. Alle Tests im **Überlebensmodus** (`/gamemode survival`), weit weg von Dörfern und eigenen Bauten: `/tp @s 5000 100 0`.

## Tests

### 1. Der Blick

**Wo:** dunkler Raum oder Höhle, etwa 10 Blöcke Platz — **Weg dorthin:** `/summon fremde:basilisk ~ ~ ~8`

- [ ] Das soll passieren: Wer ihn direkt ansieht, wird sehr langsam und kann kaum noch abbauen
- [ ] Wegsehen: Nach gut einer Sekunde kann man sich wieder normal bewegen
- [ ] Er richtet sich beim Blickwechsel auf und spreizt die Schwingen
- [ ] Sein Biss vergiftet kurz

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 2. Spiegelschild

**Wo:** dieselbe Stelle — **Weg dorthin:** an der Werkbank einen Schild in die Mitte und vier Glasscheiben darum legen, oder `/give @s fremde:spiegelschild`

- [ ] Der Schild liegt richtig in der Hand und wird beim Blocken vor den Körper gehoben, auch aus der Sicht von außen (Taste F5)
- [ ] Mit erhobenem Spiegelschild hinsehen: Man erstarrt nicht. Nach 2 Sekunden wird der Basilisk grau und steht still
- [ ] Nach 3 weiteren Sekunden zerfällt er zu Steinkrümeln, und ein Basiliskenauge liegt da
- [ ] Mit einem gewöhnlichen Schild geschieht das nicht

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 3. Basiliskenauge

**Wo:** freie Fläche mit Tieren oder Monstern — **Weg dorthin:** `/give @s fremde:basiliskenauge`

- [ ] Ein Monster ansehen und Rechtsklick: Es bleibt 5 Sekunden stehen
- [ ] Danach ist das Auge 30 Sekunden lang nicht benutzbar

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 4. Aussehen, Klänge und Bestiarium

- [ ] Der Schlangenschwanz windet sich hinter ihm und steckt nicht im Boden
- [ ] Er gluckst tief, nicht zu laut
- [ ] Im Bestiarium steht er bei den Ungetümen, Zeichnung und Text passen

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

## Ergebnis

**Gesamt:** ☐ Bestanden  ☐ Nicht bestanden

**Anmerkungen:** ______________________________
