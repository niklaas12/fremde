package fantasyserver.fremde.wesen;

/**
 * Ausgangspunkt der Wanderung eines Wesens: ab Spieltag {@code basisTag} steht die Front in Ring {@code basisFront}
 * und rueckt danach je Wanderzeit einen Ring nach innen. Zurueckdraengen und Admin-Befehle setzen einen neuen Stand.
 */
public record FrontStand(int basisFront, long basisTag)
{
}
