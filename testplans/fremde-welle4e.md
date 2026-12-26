# Testplan – Wesen der Fremde: Welle 4e, Fremdfürsten (Stand 16.12.2026)

**Tester:** ____________  **Datum:** ____________  **Umgebung:** ____________

**Vorbereitung:** Testwelt mit OP-Rechten, nicht der Live-Server, Schwierigkeit „Normal“. Die Mod-Datei `fremde-1.21.1-0.1.0.jar` liegt im Ordner `mods` (der Spieltag der Fremde startet mit dem ersten Start). Alle Tests im **Überlebensmodus** (`/gamemode survival`) mit guter Rüstung, Schwert, Bogen und Essen. Ein Ort im Unbekannten: `/tp @s 13500 100 0` (Ring 4), danach ein passendes Biom suchen, weit weg von Dörfern und eigenen Bauten.

**Abkürzung:** Fürsten ruft man mit `/fremde spawn fremde:<name>` direkt an die eigene Position: `dornenkoenigin`, `glutwurm`, `kraehenfuerst`, `leitwolf`. So gerufene Wesen zählen nicht fürs Bestiarium.

## Tests

### 1. Dornenkönigin

**Wo:** Wald — **Weg dorthin:** `/fremde spawn fremde:dornenkoenigin`. Ein Feuerzeug ins Inventar

- [ ] Das soll passieren: Oben am Bildschirm erscheint eine grüne Leiste mit „Dornenkönigin“
- [ ] Alle 8 Sekunden raschelt der Boden unter einem. Wer sofort zur Seite geht, entkommt. Wer stehen bleibt, wird von einer Ranke etwa 3 Sekunden festgehalten und gestochen
- [ ] Die Ranke dreimal schlagen: Man ist frei
- [ ] Zwischen Gras und Blumen heilt sie langsam. Mit dem Feuerzeug Feuer unter ihr legen: Sie brennt, die Heilung setzt aus
- [ ] Bei etwa zwei Dritteln und einem Drittel der Leiste ruft sie Dornlinge
- [ ] Erlegt: Dornenkrone, Dornenfaser und Rosensträucher. Die Dornlinge verschwinden

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 2. Glutwurm

**Wo:** Wüste — **Weg dorthin:** `/fremde spawn fremde:glutwurm`. Einen Wassereimer ins Inventar

- [ ] Das soll passieren: Gelbe Leiste mit „Glutwurm“. Er gräbt sich ein und hinterlässt eine Feuerspur, die bald wieder ausgeht
- [ ] Kurz bevor er hervorbricht, bebt der Boden. Wer wegläuft, entkommt. Wer stehen bleibt, wird hochgeschleudert
- [ ] Danach ist er etwa 8 Sekunden oben und lässt sich treffen
- [ ] Wasser so ausgießen, dass es ihn berührt: Er nimmt Schaden
- [ ] Nach dem Kampf: Der Boden ist unverändert, es fehlen keine Blöcke
- [ ] Erlegt: Glutkern, Glutschleim und Glutstaub

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 3. Krähenfürst

**Wo:** Ebene oder Sumpf — **Weg dorthin:** `/fremde spawn fremde:kraehenfuerst`

- [ ] Das soll passieren: Lila Leiste mit „Krähenfürst“. Er legt Nebelwolken auf den Boden
- [ ] Länger als eine Sekunde im Nebel stehen: Man sieht kaum noch etwas. Nach dem Verlassen geht das nach etwa 3 Sekunden weg
- [ ] Ihn mehrmals schlagen: Manchmal zerfällt er zu einem Schwarm und steht ein paar Blöcke weiter
- [ ] Er ruft Aschkrähen, nie mehr als 8 gleichzeitig
- [ ] Erlegt: Krähenauge und viele Krähenfedern

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 4. Weißer Leitwolf

**Wo:** Schnee-Biom — **Weg dorthin:** ein Lagerfeuer aufstellen, einige Blöcke daneben `/fremde spawn fremde:leitwolf`. Keine Lederkleidung tragen

- [ ] Das soll passieren: Weiße Leiste mit „Weißer Leitwolf“, um ihn herum wirbelt Schnee
- [ ] Im Schneesturm bleiben: Man wird langsamer (Unterkühlung), nach etwa 7 Sekunden kommt Frostschaden dazu
- [ ] Direkt ans brennende Lagerfeuer stellen: Unterkühlung und Frost hören auf
- [ ] Einige Blöcke Abstand halten: Er springt einen an
- [ ] Er heult und ruft Frostwölfe, nie mehr als 6 gleichzeitig
- [ ] Erlegt: Leitwolfzahn, Frostessenz und Knochen

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 5. Die vier Schätze

**Wo:** überall — **Weg dorthin:** die Schätze aus den Tests 1 bis 4 nehmen, jeweils einen in die Nebenhand legen

- [ ] Dornenkrone: In einen Kaktus und durch einen Beerenstrauch laufen. Man nimmt keinen Schaden
- [ ] Glutkern: Durch Feuer laufen. Man nimmt keinen Schaden. Vorsicht: Lava schadet weiterhin
- [ ] Krähenauge: `/effect give @s minecraft:blindness 30`. Der Befehl meldet einen Fehlschlag, die Sicht bleibt normal
- [ ] Leitwolfzahn: In Pulverschnee stehen. Man erfriert nicht
- [ ] Den Schatz aus der Nebenhand nehmen: Die Wirkung ist weg
- [ ] Den Schatz in den Talisman-Slot legen: Die Wirkung ist wieder da

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 6. Verwandte achten den Träger

**Wo:** Schnee-Biom — **Weg dorthin:** den Leitwolfzahn in die Nebenhand, dann `/fremde spawn fremde:frostwolf`

- [ ] Das soll passieren: Die Frostwölfe greifen nicht an
- [ ] Einen Frostwolf schlagen: Er wehrt sich
- [ ] `/fremde spawn fremde:leitwolf`: Er und sein Rudel greifen trotz Leitwolfzahn an

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 7. Ruhe an bewohnten Orten

**Wo:** ein Dorf oder die eigene Siedlung — **Weg dorthin:** `/fremde zivilisation` zeigt, wie bewohnt der Ort ist (nötig sind mindestens 30 %). Dort `/fremde spawn fremde:kraehenfuerst`

- [ ] Das soll passieren: Er greift nicht an, solange man im bewohnten Gebiet bleibt
- [ ] Ihn von dort aus mit dem Bogen verletzen und etwa 15 Sekunden warten: Seine Leiste füllt sich wieder
- [ ] Weit weggehen, alle Spieler mehr als 64 Blöcke entfernt, und über 10 Minuten in der weiteren Umgebung (etwa 80 Blöcke) bleiben: Er ist danach verschwunden, ebenso sein Gefolge

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 8. Ein Fürst erscheint von selbst

**Wo:** Ring 4, Schnee-Biom, an der Oberfläche — **Weg dorthin:** `/fremde saison set winter`, `/fremde unruhe set 100`

- [ ] `/fremde fuersten`: Meldung „Hier kann ein Fürst erscheinen.“, darunter steht leitwolf
- [ ] In der Gegend bleiben: Nach einigen Minuten erscheint der Weiße Leitwolf von selbst
- [ ] `/fremde fuersten`: Es wird ein Grund genannt, warum kein zweiter kommt („Die Region ruht bis Spieltag …“)
- [ ] `/fremde saison set sommer`, dann `/fremde fuersten`: Meldung „Zu Biom und Jahreszeit passt hier keiner.“
- [ ] Danach `/fremde saison set auto`

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 9. Das Land wird still

**Wo:** wie in Test 8 — **Weg dorthin:** den Fürsten aus Test 8 besiegen

- [ ] Das soll passieren: Goldene Meldung im Chat „Weißer Leitwolf ist gefallen. Das Land wird still.“
- [ ] `/fremde unruhe` dort, wo man stand, als er erschien: Die Unruhe steht auf 0 oder knapp darüber
- [ ] `/fremde unruhe set 100`, dann `/fremde fuersten`: Meldung „Die Region ruht bis Spieltag …“, der genannte Tag liegt 10 Spieltage voraus
- [ ] `/fremde fuersten bereit`, dann `/fremde fuersten`: Meldung „Hier kann ein Fürst erscheinen.“
- [ ] Danach `/fremde unruhe set 0`

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 10. Bestiarium und Aussehen

**Wo:** überall — **Weg dorthin:** `/fremde bestiarium freischalten @s alle`, dann das Bestiarium öffnen

- [ ] Alle vier Fürsten stehen mit Zeichnung und Text in ihrer Familie: Dornenkönigin bei den Wandelgewächsen, Glutwurm bei den Wühlwürmern, Krähenfürst bei den Krähenvögeln, Weißer Leitwolf bei den Wolfsartigen
- [ ] Modelle, Animationen und Geräusche wirken stimmig, keine lila-schwarzen Texturen
- [ ] Die vier Schätze haben eigene Bilder und einen Hinweistext, der ihre Wirkung nennt
- [ ] Im Kreativmenü haben alle Spawn-Eier der Fremde ein richtiges Bild, keine lila-schwarzen Kacheln

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

## Ergebnis

☐ Alles OK  ☐ Mit Mängeln (siehe Bemerkungen)

Unterschrift: ____________________
