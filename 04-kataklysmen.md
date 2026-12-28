# Wesen der Fremde – Zusammenspiel mit Kataklysmen

Stand 2026-12-28 (Fremde 0.4.1 mit Kataklysmen 0.6.0). Dieses Dokument beschreibt, wie die Fremde auf die Kataklysmen des Mods Kataklysmen reagiert (`_tools/kataklysmen`, Schnittstelle in `SCHNITTSTELLE.md`, Version 1).

> **Anbindung aktiv (2026-12-26, Wunsch des Users):** Die Fremde liest den laufenden Kataklysmus aus dem Mod Kataklysmen. Er bleibt freiwillig: Ohne ihn gibt es einen Kataklysmus nur per Befehl. Die Systeme dahinter (Front, Vorstoß, Zivilisation, Zurückdrängen) stehen in [01-grundlagen.md](01-grundlagen.md).

## 1. Entscheidungen

Vom User festgelegt (2026-12-14):
- Kataklysmen verstärken die Verschiebung der Front. Beispiel: Im Ewigen Winter stoßen Frostwölfe 2 Ringe vor statt 1 Ring wie im normalen Winter.
- Der Vorstoß durch einen Kataklysmus ist nur vorübergehend. Die Grundfront bleibt unverändert.
- Kills während eines Kataklysmus zählen normal, nicht doppelt (01, Abschnitt 9).

Vom User festgelegt (2026-12-26):
- Während eines Kataklysmus verhalten sich die Wesen anders und kommen weiter Richtung Spawn (Abschnitt 4).

## 2. Vorstoß im Ausbruch

> **Effektive Front = Grundfront − Vorstoß (Jahreszeit) − Vorstoß (Kataklysmus) − Vorstoß (Biom) + Bremse (Zivilisation)**

- Jedes Wesen kann im Feld `vorstoss.kataklysmus` einen eigenen Vorstoß je Kataklysmus haben, etwa `{"ewiger_winter": 1.0}`. Plus heißt Richtung Spawn. Ohne Eintrag ist der Vorstoß 0.
- Der Vorstoß kommt zum Vorstoß der Jahreszeit hinzu. Da der Mod Kataklysmen die Jahreszeit seines Events festhält, ergibt Frostwolf im Ewigen Winter: Winter +1, Kataklysmus +1, zusammen +2.
- Er gilt nur im Ausbruch (Phase `ACTIVE`). In den Vorzeichen und in der Nachwirkung gibt es keinen Vorstoß. Endet der Ausbruch, gilt sofort wieder die normale Front.
- Er gilt in voller Höhe, unabhängig von der Pulsphase (Sturm oder Ruhe).
- Grenze, Zivilisation und Ruhe für Bauende gelten unverändert. Ein Kataklysmus macht kein Wesen aktiv, das in der Jahreszeit ruht.
- Er gilt für alle Spawner der Fremde: Boden, Wasser, Untergrund, Flugbann und Wolkenmeer.
- Der Server fragt den Mod Kataklysmen einmal pro Sekunde ab.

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

## 4. Verhalten im Ausbruch (Startwerte)

Es wirkt nur in der Oberwelt und auch auf Wesen, die schon da sind. Abschaltbar mit `aufruhrImKataklysmus` in der Config. Code: `entity/Aufruhr.java`.

**Getriebene** sind die Arten aus Abschnitt 3, die zum laufenden Kataklysmus passen:
- Sie laufen 20 % schneller, sehen 50 % weiter und schlagen 25 % härter. Teilchen zeigen, wer dazugehört.
- Sie ziehen von selbst in Richtung Weltspawn, so weit ihre Front reicht. In bewohnte Orte führt kein Zug.
- Sonst neutrale Arten greifen Spieler an, die näher als 12 Blöcke kommen. An bewohnten Orten nicht.
- Sie werden doppelt so oft gewählt wie sonst (im Verhältnis zu den übrigen Arten), und ihre Rudel sind um eins größer.
- Ihre Treffer tragen den Kataklysmus weiter: Ewiger Winter lässt frieren, Aschesommer entzündet (3 s), Sturmfront stößt weg, Wucherung verlangsamt (2,5 s), Ewige Nacht verdunkelt die Sicht (4 s).

**Alle übrigen** verkriechen sich:
- Sie jagen und streiten nicht untereinander und bemerken Spieler erst auf halbe Entfernung. Wer angegriffen wird, wehrt sich weiter.
- Sie weichen den Getriebenen aus und suchen ein Dach (Baum, Höhle, Überhang), bis es vorbei ist.

**Was bewusst nicht passiert:**
- Kein Eintrag im Event-Spawner: Der Mod Kataklysmen spawnt eigene Event-Wesen über den Tag `kataklysmen:event_mobs/<event>`. Die Wesen der Fremde stehen dort nicht, damit Ringe, Front und Zivilisation für sie gelten.
- Obergrenzen, Spawnchance und Unruhe bleiben gleich.
- Zahme Wesen, Fremdfürsten und ihr Gefolge betrifft nichts davon.
- Die Fährte im Bestiarium (05, Abschnitt 4) zeigt die normale Front ohne Kataklysmus.

**Was der Mod Kataklysmen von seiner Seite dazugibt (ab 0.6.0, über Tags, die Fremde muss dafür nichts tun):**
- Passende Wesen lassen im Ausbruch mit 20 % das Event-Material fallen, wenn ein Spieler sie tötet. Nur in der Oberwelt, nicht bei zahmen und Jungtieren. Friedliche Arten (Reifgams, Schneehermelin, Staubläufer, Sporenhirsch, Irrlicht, Nebeleule) gehören nicht dazu.
- Frostwolf, Glutschakal und Dornling helfen dem passenden Boss. In der Arena (Dimension `kataklysmen:riss`) gilt der Aufruhr nicht, dort haben sie ihre normalen Werte. Ihr Tod dort verschiebt die Front nicht.
- Die vier Fremdfürsten können ein Omen fallen lassen. Pelze, Tees, Tränke, Lampen und fünf Zutaten der Fremde zählen bei Kälte, Hitze, Licht und den Talismanen mit.

## 5. Befehle

| Befehl | Wirkung |
|---|---|
| `/fremde kataklysmus` | Zeigt den laufenden Kataklysmus und woher er kommt (Mod Kataklysmen oder erzwungen) |
| `/fremde kataklysmus set <event>` | Erzwingt einen Kataklysmus für die Fremde (Vorstoß und Verhalten, der Mod Kataklysmen merkt nichts davon). Gilt bis zum Neustart |
| `/fremde kataklysmus set keiner` | Erzwingt „kein Kataklysmus“ |
| `/fremde kataklysmus set auto` | Hebt das Erzwingen auf, es gilt wieder der Mod Kataklysmen |
| `/fremde status` | Zeigt zusätzlich eine Zeile „Kataklysmus: …“, solange einer ausbricht. Die effektive Front enthält den Vorstoß |

## 6. Umsetzung (Stand 2026-12-26)

- `welt/Kataklysmus.java` liest `KataklysmenApi.aktivesEvent` und `phase` über Reflexion. Beim Bauen hängt die Fremde nicht vom anderen Mod ab, in der `mods.toml` steht er als optional ab 0.2.
- Die Rechnung steckt in `Vorkommen.berechne`, die Werte in den Wesen-Dateien unter `vorstoss.kataklysmus`. Unbekannte Schlüssel meldet die Prüfung beim Laden.
- **Tests:** `KataklysmusTests` (Vorstoß, Erzwingen, Daten) und `AufruhrTests` (Verhalten). Insgesamt 544 GameTests, alle grün. Dass die Fremde den echten Mod Kataklysmen in allen Phasen richtig liest, prüft `VerbundTests` im Mod Botanik, dort laufen alle unsere Mods zusammen.
- **Mit den echten Mods geprüft (2026-12-28):** Server mit Fremde 0.4.1 und Kataklysmen 0.6.0, alle fünf Kataklysmen per `/kataklysmen start` und `phase active`. Der Ausbruch kommt an, Vorzeichen und Nachwirkung zählen nicht. Tempo und Sicht der Getriebenen steigen und gehen danach zurück, die Sicht der übrigen halbiert sich, alle fünf Treffer-Effekte wirken. In der Arena bleibt das Tempo normal. Nicht geprüft: Zug zum Spawn, Unterschlupf, Spawns und Material-Drops.
- **Vom User noch nicht gespielt.** Testplan: [testplans/fremde-kataklysmen.md](testplans/fremde-kataklysmen.md).

## 7. Offene Fragen

1. Sollen Kataklysmen auch Aberrationen und Jenseitige wecken, etwa eine höhere Einbruch-Chance in der Ewigen Nacht? Jetzt: nein.
2. Passen die Zuordnung und die Werte in den Abschnitten 3 und 4?
3. Soll der Vorstoß mit der Pulsphase schwanken (im Sturm voll, in der Ruhe halb)? Jetzt: immer voll.
