# Wesen der Fremde – Zusammenspiel mit Kataklysmen

Stand 2026-12-17. Dieses Dokument beschreibt, wie die Fremde auf die Kataklysmen des Mods Kataklysmen reagieren soll (`_tools/kataklysmen`, Schnittstelle in `SCHNITTSTELLE.md`, Version 1).

> **Anbindung ausgesetzt (2026-12-17, Wunsch des Users):** Der Mod Kataklysmen ist noch nicht einsatzbereit. Die Fremde liest ihn deshalb nicht und hängt beim Bauen nicht von ihm ab. Rechnung, Werte und der Befehl zum Erzwingen sind vorhanden, ohne Befehl gibt es aber nie einen Kataklysmus. Weitere Anbindungen (Abschnitt 7) kommen erst, wenn der Mod so weit ist. Zum Wiedereinschalten: `compileOnly` und optionale Abhängigkeit eintragen, `KataklysmenApi.ausbruch(server)` einmal pro Sekunde abfragen und in `Kataklysmus.aktuell()` zurückgeben. Die Systeme dahinter (Front, Vorstoß, Zivilisation, Zurückdrängen) stehen in [01-grundlagen.md](01-grundlagen.md).

## 1. Entscheidungen

Vom User festgelegt (2026-12-14):
- Kataklysmen verstärken die Verschiebung der Front. Beispiel: Im Ewigen Winter stoßen Frostwölfe 2 Ringe vor statt 1 Ring wie im normalen Winter.
- Der Vorstoß durch einen Kataklysmus ist nur vorübergehend. Die Grundfront bleibt unverändert.
- Kills während eines Kataklysmus zählen normal, nicht doppelt (01, Abschnitt 9).

## 2. Vorstoß im Ausbruch

> **Effektive Front = Grundfront − Vorstoß (Jahreszeit) − Vorstoß (Kataklysmus) − Vorstoß (Biom) + Bremse (Zivilisation)**

- Jedes Wesen kann im Feld `vorstoss.kataklysmus` einen eigenen Vorstoß je Kataklysmus haben, etwa `{"ewiger_winter": 1.0}`. Plus heißt Richtung Spawn. Ohne Eintrag ist der Vorstoß 0.
- Der Vorstoß kommt zum Vorstoß der Jahreszeit hinzu. Da der Mod Kataklysmen die Jahreszeit seines Events festhält, ergibt Frostwolf im Ewigen Winter: Winter +1, Kataklysmus +1, zusammen +2.
- Er gilt nur im Ausbruch (Phase `ACTIVE`). In den Vorzeichen und in der Nachwirkung gibt es keinen Vorstoß. Endet der Ausbruch, gilt sofort wieder die normale Front.
- Er gilt in voller Höhe, unabhängig von der Pulsphase (Sturm oder Ruhe).
- Grenze, Zivilisation und Ruhe für Bauende gelten unverändert. Ein Kataklysmus macht kein Wesen aktiv, das in der Jahreszeit ruht.
- Er gilt für alle Spawner der Fremde: Boden, Wasser, Untergrund, Flugbann und Wolkenmeer.
- Geplant: Der Server fragt den Mod Kataklysmen einmal pro Sekunde ab. Solange die Anbindung ausgesetzt ist, gibt es einen Kataklysmus nur per Befehl.

## 3. Werte je Kataklysmus (Startwerte)

Jeder Kataklysmus treibt die Wesen voran, die zu ihm passen. Das Hauptwesen bekommt +1, die übrigen +0,5.

| Kataklysmus | Jahreszeit | +1 Ring | +0,5 Ring |
|---|---|---|---|
| Ewiger Winter | Winter | Frostwolf, Schneegeist | Eisweber, Firnbär, Reifgams, Schneehermelin |
| Aschesommer | Sommer | Glutschakal | Glutfalter, Glutmade, Sandläufer, Staubläufer, Aschbär |
| Sturmfront | Herbst | Sturmfalke | Windreißer, Sturmschwinge, Moorgänger, Gezeitenschlinge |
| Wucherung | Frühling | Dornling | Sporenhirsch, Wabenhummel, Rindenhüter |
| Ewige Nacht | jede | Flüsterer | Schattenläufer, Wandler, Irrlicht, Nebeleule |

Nicht beteiligt: Fremdfürsten, seltene Formen (sie folgen ihrer Grundart), verborgene und legendäre Arten (feste Ringe), Aberrationen und Jenseitige (Einbruch).

## 4. Was bewusst nicht passiert (Startwerte)

- **Kein Eintrag im Event-Spawner:** Der Mod Kataklysmen spawnt eigene Event-Wesen über den Tag `kataklysmen:event_mobs/<event>`. Die Wesen der Fremde stehen dort nicht. Sie kommen weiter nur aus den eigenen Spawnern, damit Ringe, Front und Zivilisation für sie gelten.
- **Nicht mehr Spawns:** Ein Kataklysmus ändert Caps, Spawnchance und Unruhe nicht, nur die Front.
- **Bestiarium:** Die Fährte (05, Abschnitt 4) zeigt die normale Front ohne Kataklysmus.

## 5. Befehle

| Befehl | Wirkung |
|---|---|
| `/fremde kataklysmus` | Zeigt den erzwungenen Kataklysmus |
| `/fremde kataklysmus set <event>` | Erzwingt einen Kataklysmus für die Fremde (nur Vorstoß, der Mod Kataklysmen merkt nichts davon). Gilt bis zum Neustart |
| `/fremde kataklysmus set keiner` | Erzwingt „kein Kataklysmus“ |
| `/fremde kataklysmus set auto` | Hebt das Erzwingen auf |
| `/fremde status` | Zeigt zusätzlich eine Zeile „Kataklysmus: …“, solange einer ausbricht. Die effektive Front enthält den Vorstoß |

## 6. Umsetzung (Stand 2026-12-17)

- Keine Abhängigkeit zum Mod Kataklysmen (Anbindung ausgesetzt, siehe oben). Code in `welt/Kataklysmus.java`.
- Die Rechnung steckt in `Vorkommen.berechne`, die Werte in den Wesen-Dateien unter `vorstoss.kataklysmus`. Unbekannte Schlüssel meldet die Prüfung beim Laden.
- **Tests:** 3 neue GameTests (Vorstoß im Ausbruch mit Grenze, Zivilisation und Jahreszeit; Erzwingen per Befehl; Daten). Insgesamt 230 GameTests, alle grün.
- **Nicht im Spiel geprüft.** Testplan: [testplans/fremde-kataklysmen.md](testplans/fremde-kataklysmen.md).

## 7. Offene Fragen (zurückgestellt, bis der Mod Kataklysmen einsatzbereit ist)

1. Sollen Wesen der Fremde zusätzlich im Event-Spawner des Mods Kataklysmen stehen (etwa Frostwölfe im Ewigen Winter auch nahe am Spawn)? Das Kataklysmen-Konzept sieht diesen Weg vor. Jetzt: nein.
2. Sollen Kataklysmen auch Aberrationen und Jenseitige wecken, etwa eine höhere Einbruch-Chance in der Ewigen Nacht? Jetzt: nein.
3. Passen die Zuordnung und die Werte in Abschnitt 3?
4. Soll der Vorstoß mit der Pulsphase schwanken (im Sturm voll, in der Ruhe halb)? Jetzt: immer voll.
