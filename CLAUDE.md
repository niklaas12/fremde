# Wesen der Fremde – Arbeitskarte

NeoForge 1.21.1, Java 21, GeckoLib. Mod-ID `fremde`, Paket `fantasyserver.fremde`. Übersicht aller Dokumente und Stand: `README.md`.

## Werkzeuge (immer zuerst, statt ganze Dateien zu lesen)

Aufruf aus `_tools/fremde/mod`:

| Befehl | Zweck |
|---|---|
| `python werkzeuge/zeig.py klasse Leitwolf [Filter]` | Gliederung einer Klasse, auch aus Minecraft |
| `python werkzeuge/zeig.py methode Leitwolf.kampf` | nur diese Methode, auch aus Minecraft |
| `python werkzeuge/zeig.py python modelle leitwolf` | ein Modell oder Eintrag aus einem Generator |
| `python werkzeuge/zeig.py wesen leitwolf` | alle Stellen eines Wesens oder Gegenstands |
| `python werkzeuge/zeig.py doku 02 Fremdfürsten` | ein Abschnitt der Doku; ohne Überschrift die Gliederung |
| `python werkzeuge/zeig.py text leitwolf` / `tests fuerst` | deutsche Texte / Tests |
| `python werkzeuge/neu.py` | neues Wesen anlegen, Testgerüst, Lücken suchen (`pruefe`), Zahlen im README |
| `python werkzeuge/zeig.py doku FORMATE Modell` | Formatreferenz: Datenfelder, Modellbau, Klänge, Gegenstände |
| `python werkzeuge/texte.py <<'ENDE'` | Zeilen `schluessel \| deutsch \| englisch` in beide Sprachdateien eintragen |
| `python werkzeuge/gen.py modelle leitwolf` | Generator ausführen, meldet nur echte Änderungen. Nie direkt aufrufen |
| `python werkzeuge/film.py leitwolf` | Filmstreifen je Animation nach `bilder/animationen/` (`--seite`, `--gif`, `--pruefe`) |
| `bash werkzeuge/test.sh [Anzahl \| kompilieren \| zugleich]` | bauen und testen, gibt nur Ergebnis und Fehler aus. `zugleich`: zwei volle Läufe auf einmal, danach kompat (`build/test-a`, `-b`, `-kompat`, `-zauber.log`) |

Generatoren: `modelle` (Modell, Animation, Textur, Vorschau; nimmt Namen an), `bestiarium` (Zeichnungen; nimmt Namen an), `gegenstaende`, `ausruestung`, `sounds`, `tagewerk` (Alltag: Tags aus der Tabelle in `werkzeuge/tagewerk.py`), `bruch` (Arena des Sündenbocks als Vorlage und Bild; Stellen stehen auch in `fuerst/Bruch.java`), `bauplatz` (unfertige und fertige Stadt des Letzten Erbauers; Stellen auch in `fuerst/Bauplatz.java`).

## Aufbau

- `entity/` Wesen · `wesen/` Datapack-Definition, Front, Zurückdrängen · `selten/` seltene Arten · `spawn/` Spawner, Ruhe, Stärke · `unruhe/` · `zivil/` · `welt/` Spielzeit, Ringe, Jahreszeit, gespeicherte Daten · `flug/` Flugbann · `fuerst/` Fremdfürsten, Bruch und Lasten des Sündenbocks (`Suendenbruch` Bauwerk, `Bruch` Stellen), unfertige Stadt des Letzten Erbauers (`UnfertigeStadt` Bauwerk, `Bauplatz` Stellen, `Baustelle` Umbau, `Bauplan` Karten) · `koenig/` König in Gelb: Stück, Vorhang, Einladungen · `kryptid/` Kryptiden: Spuren, Fernrohr, Erdstall, Lichtnische, Kreuzstumpf, Kadaver, Pfennigbrot (`Bergbrot`), Vorzeichen (Ereignisse: Rotauge, Brockengespenst, Wilde Jagd) · `drache/` Drachen: Schulterbegleiter, Lager und Schuppentotem, Griff, Drachenhort (`Drachenhort`, `HortDaten`), Drachenei, Drachenblut und Drachenherz, zahme Verwandte (`Reitdrache`, `Graben`, Wyrmei, Nest), `Heiligtum` mit Siegelsteinen, Erstgeborene (`DrachenaltarBlockEntity` Ritual, `Urkampf` Kampf, `Erstgeborene` Gegenstände) · `fluch/` Verfluchte des Nethers erlösen (`Erloesung`: Tabelle, wer wozu wird) · `bestiarium/`, `familie/` · `ausruestung/` · `inhalt/` Gegenstände, Blöcke, Effekte, Sounds · `befehl/` · `client/`
- `src/zauberdeko/` Zauber für Iron's Spellbooks und Deko, eigener Einstieg `ZauberDeko`. Ressourcen dort nie von Hand ändern: `python werkzeuge/zauberdeko/inhalt.py`.
- Daten: `data/fremde/fremde/{wesen,selten,familien,zivilisation}/*.json`, `loot_table/entities`, `recipe`.

## Neues Wesen

Ziel: etwa 10 Aufrufe. Keine Klassen, Generatoren oder Registrierungsdateien lesen, um ein Muster zu finden. Die Muster stehen in `neu.py vorlage` und `FORMATE.md`.

1. **Lesen (ein Aufruf):** `python werkzeuge/neu.py vorlage`, dazu `zeig.py doku FORMATE <Abschnitt>` (Wesen, Modell, Klänge, Verhalten). Höchstens eine ähnliche Methode gezielt mit `zeig.py methode`.
2. **Anlegen:** Modellfunktion als eigene Datei und Beschreibung als JSON ins Scratchpad, dann `python werkzeuge/neu.py wesen datei.json`. Das legt Klassengerüst, Registrierung, Renderer, Klänge, Spawn-Ei, Daten, Drops, Gegenstände, Fundstück und Texte an, führt die Generatoren aus und prüft auf Lücken. Mehrere Wesen in einem Aufruf anlegen, danach die Bilder in einem Aufruf ansehen.
3. **Alltag:** Für ein Tier eine Zeile in `werkzeuge/tagewerk.py` (grast, trinkt, schläft, jagt), dann `gen.py tagewerk` und `gen.py modelle <name>`. Die Haltungen rechnet der Generator.
4. **Von Hand:** Verhalten in der Klasse. Basisklassen: `NeutralesWesen` (friedlich oder wehrt sich), `SchwebeWesen` (schwebt mit Wegfindung), `Wolkenwesen` (über den Wolken, Spawner `Wolkenmeer`, Ort `wolken`), `Begleiter` (zähmbar), `Reittier`, `Fremdfuerst` (Boss, ohne Gerüst), `Abkoemmling` (an ein Mutterwesen gebunden, ohne Art: Glied, Brutling). `Schwimmwesen` (nur im Wasser, ohne Gerüst in neu.py: Klasse vorher schreiben). Schnittstellen `SeltenesWesen`, `Himmelsjaeger`, `Variantentraeger`, `Jenseitiges` (Entrückung in Reichweite, `fuerstenProfil()` für große Einzelgegner). Klänge, Geckolib-Cache und Speichern der Variante stecken schon in der Basis.
5. **Tests:** `python werkzeuge/neu.py test <Thema> <name>` legt die Testklasse an. Arten- und Familienzahlen zählen die Tests selbst.
6. **Abschluss:** Rezept oder andere Verwendung für jedes Material, Katalogeintrag (02, 03 oder 05), Testplan, `python werkzeuge/neu.py zahlen` (README).

Die Einfügestellen im Code sind mit `// neu.py: ...` markiert. Nicht entfernen.

## Regeln

- Java-Quellen nur ASCII (ae, oe). Java und Doku mit CRLF: beim Ändern per Python `newline=''`.
- Werte, die Claude festlegt, sind **Startwerte**: in der Doku so nennen, offene Fragen sammeln.
- Ruhe für Bauende: An bewohnten Orten (ab 30 % Zivilisation) gibt es keine Eliten, und Feindliche spawnen selten und nur im Dunkeln. Fremdfürsten und Himmelsjäger lassen Spieler dort in Ruhe (01, Abschnitt 10a).
- Curios, Iron's Jewelry, Ecliptic Seasons, MineColonies und Apotheosis sind optional: `compileOnly` plus `ModList`-Prüfung oder reine Daten.
- Jar nicht nach `Test2/mods` kopieren: Der erste Start setzt Spieltag 0.
- Vorschau als PNG in `bilder/`. Nur die Sammelbilder oder das geänderte Bild ansehen, nicht jedes einzeln.
- Testpläne nach `testplans/`, Vorlage `fremde-welle4e.md`.

## Tests

- Helfer aus `TestHilfe` per `import static` nutzen: `plattform`, `abbauen`, `setze`, `starr`, `ueberlebender`, `kreativer`, `weg`, `sobaldGeladen`. Nicht kopieren.
- Neue Klasse mit eigenem `batch`. Innerhalb eines Batches liegen Tests nur wenige Blöcke auseinander: über die Höhe trennen, Abstand mindestens zweimal (Höhe + 2).
- Nie feste Wartezeiten für Licht, Wasser oder Laden. Stattdessen `startSequence().thenWaitUntil(...)`.
- Mock-Spieler sind immer kreativ, für Überleben `ueberlebender` nehmen. Statt `h.makeMockServerPlayerInLevel()` immer `kreativer(h)`: Dessen Verbindung kennt alle Kanäle, sonst stürzt `test.sh kompat` ab.
- Ein roter Test kann ein echter Fehler sein: Ursache klären, nicht nur neu starten. Wackelt einer, mit einem vorübergehenden `@GameTestGenerator` 24-mal wiederholen (`attempts` am `@GameTest` wirkt nicht).

Weitere Stolperfallen und der Verlauf der Wellen: `mod/NOTIZEN.md` (nur bei Bedarf, mit Suche).
