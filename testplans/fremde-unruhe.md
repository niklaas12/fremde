# Testplan – Wesen der Fremde: Unruhe durch Taten (Stand 25.12.2026)

**Tester:** ____________  **Datum:** ____________  **Umgebung:** ____________

**Vorbereitung:** Testwelt mit OP-Rechten, nicht der Live-Server, Schwierigkeit „Normal“. `fremde-1.21.1-0.1.4.jar` liegt im Ordner `mods`, die alte Jar ist entfernt. `/fremde unruhe` zeigt den Wert der Region.

## Tests

### 1. Dasein zählt nicht

**Wo:** Ring 4, unbewohnt — **Weg dorthin:** `/tp @s 13500 120 0`, `/fremde unruhe set 0`

- [ ] 3 Minuten warten: Der Wert bleibt bei 0

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 2. Kämpfe wecken das Land

**Wo:** wie Test 1 — **Weg dorthin:** `/fremde spawn fremde:knochensammler`, selbst töten, `/fremde unruhe`

- [ ] Das soll passieren: Der Wert steigt sofort um 6, bei einem Riesen um 12, bei jedem Dornling um 2
- [ ] Nach 14 Knochensammlern steht die Region auf „Erwacht“. `/fremde fuersten` nennt die Unruhe nicht mehr als Grund

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 3. Zu Hause bleibt es still

**Wo:** Heimatland, danach eine Siedlung in Ring 1 oder weiter außen — **Weg dorthin:** dort `/fremde spawn fremde:knochensammler` und töten

- [ ] Das soll passieren: Der Wert bleibt an beiden Orten bei 0. `/fremde status` zeigt „Unruhe-Anstieg 0 %“

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 4. Es beruhigt sich

**Wo:** wie Test 1 — **Weg dorthin:** `/fremde unruhe set 80`, dann 4 Spieltage (80 Minuten) spielen, ohne dort zu kämpfen

- [ ] Das soll passieren: Der Wert liegt bei rund 40

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________
