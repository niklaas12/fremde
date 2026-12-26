#!/bin/bash
# Baut den Mod und fuehrt die GameTests aus. Gibt nur das Ergebnis und echte Fehler aus.
#   test.sh            einmal bauen und testen (etwa 1,5 Minuten)
#   test.sh 3          dreimal, um wacklige Tests zu finden
#   test.sh kompilieren   nur kompilieren (schnell)
#   test.sh kompat     mit den echten Jars der Mods, an die fremde andockt (zwei Testserver, der zweite mit Iron's Spellbooks)
#   test.sh zugleich   einmal bauen, zwei volle Laeufe zugleich (build/test-a.log, test-b.log), danach kompat (test-kompat.log, test-zauber.log)
# Volles Protokoll: mod/build/test.log
cd "$(dirname "$0")/.." || exit 1
export JAVA_HOME=${JAVA_HOME_21:-~/scoop/apps/temurin21-jdk/current}
mkdir -p build
LOG=${FREMDE_LOG:-build/test.log}
if [ "$1" = "kompilieren" ]; then
    ZIEL="compileJava compileGametestJava"; N=1
elif [ "$1" = "kompat" ]; then
    # Beide Server zugleich. FREMDE_GEBAUT: zugleich hat schon gebaut
    [ -n "$FREMDE_GEBAUT" ] || "$0" bauen || exit 1
    FREMDE_LOG=build/test-kompat.log "$0" lauf runGameTestServerKompat & A=$!
    FREMDE_LOG=build/test-zauber.log "$0" lauf runGameTestServerZauber & B=$!
    wait $A; EA=$?; wait $B; exit $((EA + $?))
elif [ "$1" = "zugleich" ]; then
    # Erst bauen, dann zwei volle Laeufe zugleich in eigenen Ordnern. Sobald einer fertig ist, starten die Kompat-Server:
    # So laufen nie mehr als drei zugleich. Alte Protokolle vorher weg, sonst liest man das Ergebnis vom letzten Mal
    rm -f build/test-a.log build/test-b.log build/test-kompat.log build/test-zauber.log build/ende-*
    "$0" bauen || exit 1
    { FREMDE_LOG=build/test-a.log "$0" lauf runGameTestServer; echo $? > build/ende-a; } &
    { FREMDE_LOG=build/test-b.log "$0" lauf runGameTestServerB; echo $? > build/ende-b; } &
    wait -n
    { FREMDE_GEBAUT=1 "$0" kompat; echo $? > build/ende-k; } &
    wait
    exit $(($(cat build/ende-a) + $(cat build/ende-b) + $(cat build/ende-k)))
elif [ "$1" = "bauen" ]; then
    ZIEL="build compileGametestJava"; N=1
elif [ "$1" = "lauf" ]; then
    ZIEL="$2"; N=1
else
    ZIEL="build runGameTestServer"; N=${1:-1}
fi
SCHLECHT=0
for ((i = 1; i <= N; i++)); do
    if ./gradlew $ZIEL --console=plain > $LOG 2>&1; then
        echo "Lauf $i: OK $(grep -oE 'All [0-9]+ required tests passed' $LOG)"
    else
        SCHLECHT=1
        echo "Lauf $i: FEHLER"
        # Compilerfehler samt Codezeile, fehlgeschlagene Tests, ungueltige Daten
        grep -E -A1 '\.java:[0-9]+: (error|Fehler)' $LOG | sed 's|.*fantasyserver[\\/]fremde[\\/]||' | cut -c1-260 | head -40
        grep -E 'failed at' $LOG | sed -E 's/.*Reporter\]: //; s/ failed at [-0-9, ]+!/:/' | cut -c1-300 | head -20
        grep -E "Couldn't parse|Parsing error|Failed to (load|parse)" $LOG | grep -i fremde | cut -c1-300 | head -10
        grep -qE 'failed at|: (error|Fehler)' $LOG || grep -vE '^\s+at |Warnung' $LOG | tail -15 | cut -c1-250
    fi
done
exit $SCHLECHT
