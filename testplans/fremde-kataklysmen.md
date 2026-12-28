# Testplan – Wesen der Fremde im Kataklysmus (Stand 28.12.2026)

**Tester:** ____________  **Datum:** ____________  **Umgebung:** ____________

**Vorbereitung:** Testwelt mit OP-Rechten, nicht der Live-Server. Die Mod-Dateien `fremde-1.21.1-0.4.1.jar` und `kataklysmen-0.6.0.jar` liegen im Ordner `mods` (der Spieltag der Fremde startet mit dem ersten Start). Ecliptic Seasons ist im Pack.

**Hintergrund:** Während ein Kataklysmus ausbricht, stoßen passende Wesen weiter Richtung Spawn vor. Beispiel: Frostwölfe im Winter +1 Ring, im Ewigen Winter +2 Ringe. Die Zahlen stehen in `04-kataklysmen.md`, Abschnitt 3. `/fremde status` zeigt pro Wesen die effektive Front am eigenen Ort: Je kleiner die Zahl, desto näher am Spawn.

## Tests

### 1. Ewiger Winter aus dem Mod Kataklysmen

**Wo:** Oberwelt — **Weg dorthin:** `/kataklysmen start ewiger_winter`, dann `/kataklysmen phase active`

- [ ] Mit den Befehlen des Mods Kataklysmen den Ewigen Winter bis in den Ausbruch bringen
- [ ] `/fremde kataklysmus` nennt „Ewiger Winter“ und „vom Mod Kataklysmen“
- [ ] In den Vorzeichen und nach dem Ausbruch (`/kataklysmen stop`) nennt es keinen Kataklysmus
- [ ] Im Ausbruch mehrere Frostwölfe in der Oberwelt töten: Etwa jeder fünfte lässt Event-Material fallen

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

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

### 5. Verhalten im Ausbruch

**Wo:** Wildnis ohne Fackeln und Werkbänke, Überlebensmodus — **Weg dorthin:** `/fremde kataklysmus set ewiger_winter`, Wesen per Spawn-Ei

- [ ] Frostwolf: Schneeflocken um ihn, er läuft schneller und zieht in Richtung Weltspawn, wenn er dich nicht sieht. Seine Treffer lassen dich frieren
- [ ] Firnbär (sonst neutral): geht auf dich los, wenn du näher als 12 Blöcke kommst
- [ ] Ein Wesen, das nicht zum Winter gehört (z. B. Glutschakal): jagt nicht und stellt sich unter Bäume oder in Höhlen
- [ ] An einem bewohnten Ort: Der Firnbär greift dich nicht von sich aus an
- [ ] Ein zahmes Wesen verhält sich wie immer
- [ ] `/fremde kataklysmus set keiner`: Nach wenigen Sekunden ist alles wieder normal

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

## Zusammenfassung

| Test | OK | Nicht OK | Bemerkung |
|---|---|---|---|
| 1. Ewiger Winter aus dem Mod | ☐ | ☐ | |
| 2. Erzwingen | ☐ | ☐ | |
| 3. Wesen weiter innen | ☐ | ☐ | |
| 4. Kills und Bestiarium | ☐ | ☐ | |
| 5. Verhalten im Ausbruch | ☐ | ☐ | |
