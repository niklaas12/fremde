# Testplan – Wesen der Fremde: Zuhause ist kein Freifahrtschein (Stand 25.12.2026)

**Tester:** ____________  **Datum:** ____________  **Umgebung:** ____________

**Vorbereitung:** Testwelt mit OP-Rechten, nicht der Live-Server, Schwierigkeit „Normal“, Überlebensmodus beim Testen. `fremde-1.21.1-0.1.4.jar` liegt im Ordner `mods`. Eine kleine Siedlung bauen (Fackeln, Werkbank, Ofen, Truhe, Bett, Tür), bis `/fremde status` „bewohnt“ zeigt, und ein paar Kühe dazustellen.

## Tests

### 1. Nur begegnet: sicher

**Wo:** in der Siedlung — **Weg dorthin:** draußen `/fremde spawn fremde:leitwolf`, nicht zuschlagen, nach Hause laufen

- [ ] Er lässt von dir ab. Steht er in der Siedlung, zieht er nach etwa einer Minute weiter

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 2. Angegriffen: er folgt

**Wo:** in der Siedlung — **Weg dorthin:** wie Test 1, aber den Leitwolf vorher einmal treffen

- [ ] Er greift dich auch zu Hause an, ohne Rudel. Kühe und Mitspieler lässt er in Ruhe
- [ ] Stirbst du, greift er dich nach dem Aufwachen dort nicht mehr an

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 3. Drache bestohlen

**Wo:** Siedlung höchstens 200 Blöcke neben einem Drachenhort — **Weg dorthin:** etwas aus dem Hort nehmen, nach Hause laufen

- [ ] Der Drache erscheint über dir und greift nur dich an. Häuser, Kühe und Mitspieler bleiben heil
- [ ] Nach höchstens 5 Minuten zieht er ab. `/fremde unruhe` zeigt etwa 2 Punkte je Minute

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 4. Der König in Gelb

**Wo:** Siedlung in Ring 4 — **Weg dorthin:** außerhalb nachts den zweiten Akt lesen, im gelben Dunst nach Hause laufen

- [ ] Der König kommt trotzdem. Mitspieler, die nicht mitkämpfen, trifft nichts
- [ ] Die Entrückung verschwindet zu Hause nicht sofort

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 5. Junges genommen

**Wo:** Siedlung höchstens 100 Blöcke neben einem Schwingdrachen-Nest — **Weg dorthin:** mit leerer Hand das Junge nehmen, nach Hause laufen

- [ ] Die Alten stoßen dort auf dich herab. Unter einem Dach geben sie nach 10 Sekunden auf

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________
