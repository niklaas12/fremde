# Testplan – Wesen der Fremde 0.4.0: Greifenhorste, Spawnrate, Schriftzug

**Tester:** ____________  **Datum:** ____________  **Umgebung:** ____________

**Vorbereitung:** Testwelt mit OP-Rechten, Überlebensmodus. Ort in der Wildnis: `/tp @s 7000 160 0`. Zum Fliegen einen Trank des Fliegens oder Elytren benutzen.

## Tests

### 1. Schriftzug beim Betreten eines Rings

**Wo:** Chat. **Weg dorthin:** `/fremde schriftzug 0` bis `/fremde schriftzug 4` eingeben

- [ ] Der Name erscheint groß in der Mitte, blendet weich ein und nach etwa 6 Sekunden wieder aus
- [ ] Alle fünf Namen sind gut lesbar, auch vor Schnee und bei Nacht
- [ ] Zu Fuß oder fliegend eine Ringgrenze überqueren (3.000 Blöcke vom Spawn): Nach etwa 2 Sekunden erscheint „Grenzland“
- [ ] An der Grenze hin und her laufen: Der Name erscheint nicht ständig neu

### 2. Horst der Windreißer

**Wo:** freie Fläche in der Wildnis. **Weg dorthin:** `/fremde greifenhorst windreisser`

- [ ] 24 Blöcke vor dir liegt ein Nest mit Eiern, darüber kreisen 2 bis 3 Vögel
- [ ] In 20 Blöcken Abstand vorbeigehen: Sie greifen nicht an
- [ ] Direkt zum Nest gehen: Sie greifen an
- [ ] In der Nähe des Nests fliegen: Sie greifen an und holen dich herunter
- [ ] Weit wegfliegen (über 60 Blöcke): Sie lassen ab und kehren zum Nest zurück
- [ ] Das Nest abbauen: Du bekommst Stöcke und Windfedern, die Vögel verfolgen dich etwa 30 Sekunden

### 3. Horst der Sturmschwinge

**Wo:** wie oben. **Weg dorthin:** `/fremde greifenhorst sturmschwinge`

- [ ] Eine große Sturmschwinge bewacht das Nest und greift Fliegende schon aus größerer Entfernung an

### 4. Nester in der Welt

**Wo:** Wildnis. **Weg dorthin:** 10 Minuten umherfliegen

- [ ] Auf Gipfeln oder Baumkronen findest du mehrere Nester
- [ ] Weit weg von Nestern wirst du von keinem Vogel angegriffen

### 5. Mehr Wesen

**Wo:** Wildnis und eigene Basis. **Weg dorthin:** jeweils 10 Minuten bleiben

- [ ] In der Wildnis begegnest du spürbar mehr Wesen als vorher
- [ ] An der Basis ist es so ruhig wie vorher

## Ergebnis

- [ ] Alles in Ordnung
- [ ] Fehler gefunden (bitte Test-Nummer und Beschreibung notieren):

