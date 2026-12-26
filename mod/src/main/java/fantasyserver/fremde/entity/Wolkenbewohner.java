package fantasyserver.fremde.entity;

/**
 * Wesen, die auf und ueber der Wolkendecke leben (docs/fremde/02-wesen.md, Abschnitt "Ueber den Wolken"). Sie kommen ueber den
 * eigenen Spawner {@link fantasyserver.fremde.spawn.Wolkenmeer} und zaehlen wie {@link Himmelsjaeger} nicht zu den Caps des
 * normalen Spawners, aber fuer Wanderung, Zurueckdraengen und Bestiarium.
 */
public interface Wolkenbewohner extends FremdWesen
{
    /** Oberkante der Wolkendecke (Vanilla zeichnet sie von Y 192 bis 196). */
    double WOLKENDECKE = 196.3;

    /** Verschwinden nur, wenn kein Spieler mehr in Sichtweite ist (quadrierter Abstand), nicht zufaellig ab 32 Bloecken. */
    double SICHTWEITE_QUADRAT = 128 * 128;
}
