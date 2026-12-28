# Testplan – Wesen der Fremde: Feenvolk und Gnom (Stand 22.12.2026)

**Tester:** ____________  **Datum:** ____________  **Umgebung:** ____________

**Vorbereitung:** Testwelt mit OP-Rechten, nicht der Live-Server, Schwierigkeit „Normal“. Die Mod-Datei `fremde-1.21.1-0.1.0.jar` liegt im Ordner `mods`. Alle Tests im **Überlebensmodus** (`/gamemode survival`), wenn nicht anders angegeben.

**Abkürzung:** Die Fee ruft man mit `/fremde spawn fremde:fee`. Gnom, Mahr und Klabautermann kommen über ihren eigenen Anlass: `/fremde feenvolk gnom`, `/fremde feenvolk mahr`, `/fremde feenvolk klabautermann`. So gerufene Wesen verhalten sich wie echte.

## Tests

### 1. Fee: Schwarm und Wachstum

**Wo:** Wiese mit einem frisch gesäten Weizenfeld — **Weg dorthin:** Dreimal `/fremde spawn fremde:fee` direkt am Feld

- [ ] Das soll passieren: Kleine Feen mit rosa Rock, goldenem Haar und durchsichtigen Flügeln schwirren herum und leuchten schwach
- [ ] Innerhalb von etwa einer Minute wächst der Weizen in ihrer Nähe sichtbar, mit grünen Funken wie bei Knochenmehl
- [ ] Nachts mit einer Fee in der Nähe: Der Boden um sie ist etwas heller

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 2. Fee: zwicken und stehlen

**Wo:** wie Test 1 — **Weg dorthin:** Ein paar Erdblöcke ins Inventar legen, nicht in die Hand. Ein Schwert in die Hand

- [ ] Eine Fee einmal leicht schlagen, nicht töten: Die anderen Feen fliegen heran und zwicken (kleiner Schaden, Kichern)
- [ ] Die geschlagene Fee fliegt davon. Im Inventar fehlt genau ein Stück, nie das Schwert in der Hand
- [ ] Die Diebin verfolgen und erlegen: Das gestohlene Stück fällt heraus
- [ ] Erlegte Feen lassen Feenstaub fallen

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 3. Fee im Glas und Feenstaub

**Wo:** wie Test 1 — **Weg dorthin:** `/fremde spawn fremde:fee`, eine leere Flasche in die Hand

- [ ] Rechtsklick mit der Flasche auf eine ruhige Fee: Sie ist weg, im Inventar liegt „Fee im Glas“
- [ ] Nachts mit der Fee im Glas in der Hand: Die Umgebung wird hell
- [ ] Rechtsklick mit der Fee im Glas auf den Boden: Die Fee fliegt heraus, die leere Flasche bleibt
- [ ] Feenstaub auf eine junge Weizenpflanze streuen: Sie und die Pflanzen rundherum wachsen, ein Stück Feenstaub ist verbraucht

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 4. Gnom: erntet und erstarrt

**Wo:** eigene Siedlung mit Häusern, ein reifes Weizenfeld und eine Truhe in wenigen Blöcken Abstand — **Weg dorthin:** `/time set night`, ans Feld stellen, `/fremde feenvolk gnom`

- [ ] Das soll passieren: Ein kleiner Gnom mit roter Zipfelmütze und weißem Bart steht am Feld
- [ ] Solange man ihn ansieht, steht er starr und grau wie ein Gartenzwerg aus Stein
- [ ] Wegsehen und warten: Danach sind reife Pflanzen geerntet und neu gesät, der Weizen liegt in der Truhe
- [ ] Truhe etwa 25 Blöcke vom Feld entfernt: Die Ernte landet trotzdem darin (seit 0.3.1)
- [ ] Keine Truhe in 32 Blöcken, oder alle voll: Der Gnom erntet nicht, das Feld bleibt reif stehen (seit 0.3.1)
- [ ] Ohne Befehl, mehrere Nächte in der Siedlung: im Schnitt etwa ein Gnom je Nacht (seit 0.3.1)
- [ ] `/time set day` und wegsehen: Der Gnom ist bald verschwunden

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 5. Gnom: vertrieben

**Wo:** wie Test 4 — **Weg dorthin:** `/time set night`, zweimal `/fremde feenvolk gnom`

- [ ] Einen Gnom schlagen: Mit einer kleinen Rauchwolke verschwinden alle Gnome in der Nähe
- [ ] In den nächsten Nächten kommt in dieser Gegend von selbst kein Gnom mehr (der Befehl ruft trotzdem einen)

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 6. Mahr und Hühnergott

**Wo:** Wildnis weit weg von eigenen Bauten — **Weg dorthin:** `/time set night`, ein Bett aufstellen und sich hineinlegen, im Bett den Chat öffnen und `/fremde feenvolk mahr` eingeben

- [ ] Das soll passieren: Man wacht sofort auf, der Bildschirm schwankt, Meldung „Etwas sitzt auf deiner Brust …“
- [ ] Auf dem Bett hockt eine graue, magere Gestalt mit großen bleichen Augen. Nach etwa 5 Sekunden zerfällt sie zu Rauch
- [ ] Noch einmal rufen und sie schlagen: Sie zerfällt sofort, ohne Beute
- [ ] Hühnergott herstellen: Feuerstein und Faden in die Werkbank. Mit dem Hühnergott im Inventar noch einmal rufen: Meldung, dass er die Mahr fernhält, nichts passiert
- [ ] Ohne Befehl, nur zum Gefühl: Einige Nächte in der Wildnis schlafen. Ab und zu kommt sie, im eigenen Dorf nie

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 7. Klabautermann

**Wo:** Meer, weit weg von Siedlungen — **Weg dorthin:** Boot (kein Kistenboot) aufs Wasser setzen, einsteigen, `/fremde feenvolk klabautermann`

- [ ] Das soll passieren: Meldung „Klabautermann ist an Bord“, zu sehen ist niemand
- [ ] Geradeaus fahren: Das Boot ist merklich schneller als sonst
- [ ] Einen Ertrunkenen ins Wasser neben das Boot rufen: `/summon minecraft:drowned ~5 ~-1 ~`. Innerhalb weniger Sekunden klopft es laut, Meldung „Es klopft an den Planken“, ein kleiner Seemann in gelbem Ölzeug ist kurz im Boot zu sehen
- [ ] Beim nächsten Klopfen sofort zu ihm hinsehen: Meldung über Pech, das Effektsymbol „Pech“ erscheint, er ist weg
- [ ] Noch einmal rufen und aussteigen: Er verschwindet

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 8. Elfentanz

**Wo:** Wiese weit weg von Siedlungen, zu zweit — **Weg dorthin:** `/time set night`, `/fremde feenvolk elfentanz`. Beide Spieler im Überlebensmodus (`/gamemode survival`)

- [ ] Das soll passieren: Sechs Schritte vor dir erscheint ein Pilzring, darin tanzen sechs Elfen im Kreis. Er leuchtet, man hört Flötenmusik, Noten steigen auf
- [ ] Spieler A geht in den Ring: Meldung „Die Musik zieht dich in den Reigen …“. A dreht sich mit den Elfen im Kreis und in **dieselbe Richtung** wie sie, Blick zur Mitte
- [ ] A versucht abzubauen, zu bauen, zu essen und anzugreifen: Nichts davon geht. Spieler B schlägt A: A nimmt keinen Schaden
- [ ] B bleibt außerhalb des Rings und klickt A mit Rechtsklick an, wenn A vorbeikommt: A steht außerhalb des Rings, Meldung „B hat dich aus dem Reigen gezogen“. Hunger unverändert. Der Ring verschwindet
- [ ] Bei A ein Bett aufstellen und darin kurz schlafen (Wiedereinstiegspunkt). Neben dem Bett frisch gepflanzten Weizen setzen. Einen Trank trinken (z. B. Schnelligkeit)
- [ ] Neuen Ring rufen, A tanzt allein 30 Sekunden zu Ende: Meldung „Die Musik verstummt …“. Hungerleiste leer, Trankwirkung weg, im Inventar Feenstaub und ein weiteres Geschenk. Der Weizen am Bett ist reif. Die Uhrzeit der Welt hat sich nicht verändert
- [ ] Neuen Ring rufen und von außen hineinschlagen: Die Elfen verschwinden in Lichtfunken
- [ ] Im Kreativmodus durch den Ring gehen: Man tanzt nicht mit

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 9. Bestiarium und Familie

**Wo:** egal — **Weg dorthin:** Bestiarium öffnen

- [ ] Unter den Kryptiden gibt es die Familie „Feenvolk“ mit Fee, Mahr, Klabautermann und Elfentanz. Der Gnom steht bei den Wichteln
- [ ] Wesen, die man gesehen hat, haben eine Zeichnung und eine Randnotiz

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

## Ergebnis

☐ Alles OK  ☐ Mit Mängeln (siehe Bemerkungen)

Unterschrift: ____________________
