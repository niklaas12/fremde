# Testplan – Wesen der Fremde: Randnotizen im Bestiarium (Stand 17.12.2026)

**Tester:** ____________  **Datum:** ____________  **Umgebung:** ____________

**Vorbereitung:** Testwelt mit OP-Rechten, nicht der Live-Server. Die Mod-Datei `fremde-1.21.1-0.1.0.jar` liegt im Ordner `mods` (der Spieltag der Fremde startet mit dem ersten Start). Ein Bestiarium ins Inventar: `/give @s fremde:bestiarium`. Vor dem Test das Bestiarium leeren: `/fremde bestiarium zuruecksetzen @s`.

**Hintergrund:** Neben jeder Zeichnung steht eine kleine Notiz, etwa „Moos wächst nach“, mit einem gepunkteten Strich zum Körperteil. Sie erscheint erst ab der Stufe „beobachtet“. Alle Notizen mit ihrer Lage zeigt `bilder/bestiarium/randnotizen.png`. Im Spiel steht die Notiz in der Minecraft-Schrift und kann etwas breiter ausfallen.

## Tests

### 1. Notiz erscheint erst ab „beobachtet“

**Wo:** Ring 1, Wald — **Weg dorthin:** `/fremde status` zeigt den Ring

- [ ] Einen Moosbock in freier Wildbahn suchen und kurz ansehen („Neuer Eintrag im Bestiarium: Moosbock“)
- [ ] Bestiarium öffnen, Seite Moosbock: Zeichnung ohne Notiz
- [ ] Den Moosbock mit der rechten Maustaste anklicken („Bestiarium ergänzt: Moosbock (Lebensraum)“), Buch neu öffnen: Oben links steht „Moos wächst nach“, ein gepunkteter Strich führt zu einem Punkt auf dem Körper

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 2. Lage und Lesbarkeit

**Wo:** überall — **Weg dorthin:** `/fremde bestiarium freischalten @s alle`

- [ ] Durch das ganze Buch blättern: Jede Art hat eine Notiz
- [ ] Die Notizen sind bei der üblichen GUI-Größe lesbar
- [ ] Keine Notiz ragt über den Seitenrand oder in den Text unter der Zeichnung („Art · Stufe“)
- [ ] Der Strich endet auf dem genannten Körperteil (Stichproben: Moosbock Rücken, Mondhirsch Kopf, Hainträger Hain, König in Gelb Maske, Glutwurm Kopf)
- [ ] Wo die Notiz die Zeichnung überdeckt, bitte die Art notieren: ______________________________
- [ ] Mit der Sprache Englisch: Die englischen Notizen passen ebenso

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

## Zusammenfassung

| Test | OK | Nicht OK | Bemerkung |
|---|---|---|---|
| 1. Erst ab „beobachtet“ | ☐ | ☐ | |
| 2. Lage und Lesbarkeit | ☐ | ☐ | |
