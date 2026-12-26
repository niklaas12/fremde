# Testplan – Wesen der Fremde: Vorstoß im Kataklysmus (Stand 17.12.2026)

**Tester:** ____________  **Datum:** ____________  **Umgebung:** ____________

**Vorbereitung:** Testwelt mit OP-Rechten, nicht der Live-Server. Die Mod-Datei `fremde-1.21.1-0.1.0.jar` liegt im Ordner `mods` (der Spieltag der Fremde startet mit dem ersten Start). Ecliptic Seasons ist im Pack.

**Hintergrund:** Während ein Kataklysmus ausbricht, stoßen passende Wesen weiter Richtung Spawn vor. Beispiel: Frostwölfe im Winter +1 Ring, im Ewigen Winter +2 Ringe. Die Zahlen stehen in `04-kataklysmen.md`, Abschnitt 3. `/fremde status` zeigt pro Wesen die effektive Front am eigenen Ort: Je kleiner die Zahl, desto näher am Spawn.

## Tests

### 1. Ewiger Winter aus dem Mod Kataklysmen

Zurückgestellt: Die Anbindung an den Mod Kataklysmen ist ausgesetzt, bis er einsatzbereit ist (`04-kataklysmen.md`).

### 2. Erzwingen per Befehl

**Wo:** beliebig — **Weg dorthin:** —

- [ ] `/fremde kataklysmus set aschesommer`: Meldung „Kataklysmus für die Fremde auf Aschesommer erzwungen …“
- [ ] `/fremde saison set sommer`, dann `/fremde status`: Glutschakal 1 kleiner, Glutfalter, Glutmade, Sandläufer, Staubläufer und Aschbär 0,5 kleiner
- [ ] `/fremde kataklysmus set keiner`: Kataklysmus-Zeile verschwindet
- [ ] `/fremde kataklysmus set auto` und `/fremde saison set auto`: kein Kataklysmus, Jahreszeit wieder von Ecliptic Seasons

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 3. Wesen tauchen weiter innen auf

**Wo:** Ring 1, kein Schneebiom, nachts, außerhalb von Kolonien — **Weg dorthin:** `/fremde status` zeigt den Ring

- [ ] `/fremde saison set winter` und `/fremde kataklysmus set ewiger_winter`, ein paar Minuten im Freien warten
- [ ] Frostwölfe tauchen in Ring 1 deutlich häufiger auf als ohne Kataklysmus
- [ ] In einem bewohnten Ort (Kolonie oder viele Fackeln und Werkbänke) bleibt es ruhig: keine Eliten, kaum Feinde

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 4. Kills und Bestiarium

**Wo:** wie Test 3 — **Weg dorthin:** wie Test 3

- [ ] In `/fremde wesen` die Kills beim Frostwolf merken, einen Frostwolf töten: Der Wert steigt um 1, nicht um 2 (nur wenn der Kill im Ring der Grundfront oder weiter innen fällt)
- [ ] Bestiarium mit vollständiger Familie Wolfsartige: Die Fährte des Frostwolfs ist mit und ohne Kataklysmus gleich

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

## Zusammenfassung

| Test | OK | Nicht OK | Bemerkung |
|---|---|---|---|
| 1. Ewiger Winter aus dem Mod | – | – | zurückgestellt |
| 2. Erzwingen | ☐ | ☐ | |
| 3. Wesen weiter innen | ☐ | ☐ | |
| 4. Kills und Bestiarium | ☐ | ☐ | |
