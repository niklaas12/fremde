# Testplan – Wesen der Fremde: Welle 8a, Feuerdrache und Erddrache (Stand 23.12.2026)

**Tester:** ____________  **Datum:** ____________  **Umgebung:** ____________

**Vorbereitung:** Testwelt mit OP-Rechten, nicht der Live-Server, Schwierigkeit „Normal“. Die Mod-Datei `fremde-1.21.1-0.1.0.jar` liegt im Ordner `mods`. Alle Tests im **Überlebensmodus** (`/gamemode survival`), weit weg von Dörfern und eigenen Bauten: `/tp @s 5000 100 0`. Eine ebene, freie Fläche von etwa 40 Blöcken, sehr gute Rüstung und ein Bett in der Nähe helfen.

**Hinweis:** Alles rund um Hort, Ei und Jungdrache steht im Testplan `fremde-welle7c.md`.

## Tests

### 1. Junger Drache

**Wo:** freie Fläche — **Weg dorthin:** `/summon fremde:feuerdrache ~ ~ ~25 {Stufe:"jung"}`, danach dasselbe mit `fremde:erddrache`

- [ ] Das soll passieren: Er heißt „Junger Feuerdrache“ oder „Junger Erddrache“ und ist deutlich kleiner als ein erwachsener
- [ ] Aus 25 Blöcken Entfernung beachtet er einen nicht. Erst in der Nähe greift er an
- [ ] Mit wenig Leben läuft er weg, statt weiterzukämpfen
- [ ] Er hinterlässt Schuppen, aber kein Drachenherz

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 2. Vier Stufen am Hort

**Wo:** freie Fläche — **Weg dorthin:** nacheinander `/fremde hort feuer erwachsen`, `/fremde hort feuer alt`, `/fremde hort erde uralt`, jeweils an einer neuen Stelle

- [ ] Das soll passieren: Der Drache schläft neben dem Gold. Ältere sind sichtbar größer
- [ ] Er steckt nicht im Boden oder in einer Wand
- [ ] Geweckt steht die Stufe in der Leiste oben, zum Beispiel „Uralter Erddrache“
- [ ] Im Hort eines Uralten liegt mehr als in dem eines Erwachsenen

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 3. Feuerdrache im Kampf

**Wo:** Hort mit altem Feuerdrachen — **Weg dorthin:** `/fremde hort feuer alt`, dann den Drachen schlagen

- [ ] Er speit Feuer, fliegt auf und stößt zweimal herab
- [ ] Glutboden: Erst steigt Rauch auf, dann glüht der Boden. Wer weitergeht, bleibt unverletzt, wer stehen bleibt, verbrennt sich
- [ ] Bei Regen (`/weather rain`) speit er kein Feuer. Danach zurückstellen: `/weather clear`

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 4. Erddrache im Kampf

**Wo:** Hort mit altem Erddrachen — **Weg dorthin:** `/fremde hort erde alt`, dann den Drachen schlagen

- [ ] Er ist langsam und springt, statt zu fliegen. Beim Aufprall bebt der Boden
- [ ] Seine Steinsplitter geben den Effekt „Brüchig“, und die Rüstungsanzeige sinkt kurz
- [ ] Beben: Kurz vorher knirscht es. Wer dann springt, bleibt unverletzt
- [ ] Von einem hohen Block herab nimmt er mehr Schaden als von vorn

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 5. Drachenruf

**Wo:** Hort mit uraltem Drachen, daneben eine Mauer, 3 Blöcke hoch — **Weg dorthin:** `/fremde hort feuer uralt`, dann kämpfen, bis er weniger als zwei Drittel Leben hat

- [ ] Das soll passieren: Unten steht „Der Drache holt Luft. Geh in Deckung!“, Luft strömt zu ihm hin
- [ ] Nach 3 Sekunden kommt die Druckwelle. Hinter der Mauer passiert einem nichts
- [ ] Ein junger Drache kommt ihm zu Hilfe, aber nur einmal im Kampf

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 6. Drachenherz und Tausch

- [ ] Der Hinweis am Drachenherz nennt den Drachen, zum Beispiel „Alter Erddrache“
- [ ] Der Schuppenälteste (`/fremde lager`) tauscht 6 Erddrachenschuppen gegen 4 Drachenschuppen

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 7. Ruhe an bewohnten Orten

**Wo:** Dorf oder eigene Siedlung

- [ ] Ein geweckter Drache greift dort nicht an und zerstört nichts
- [ ] Beim Bauen erscheinen dort keine jungen Drachen

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 8. Aussehen, Klänge und Bestiarium

- [ ] Der Erddrache wirkt schwer und gepanzert, seine Bewegungen sehen flüssig aus
- [ ] Beide Drachen klingen verschieden und nicht zu laut
- [ ] Im Bestiarium stehen beide unter „Echte Drachen“, Zeichnungen und Texte passen

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

## Ergebnis

**Gesamt:** ☐ Bestanden  ☐ Nicht bestanden

**Anmerkungen:** ______________________________
