package fantasyserver.fremde.entity;

/**
 * Markiert alle Wesen der Fremde. Der Spawner zaehlt damit seine Caps.
 * <p>
 * Alle Wesen sind in der Kategorie MISC registriert: Sie zaehlen nicht zu den Vanilla-Caps, Vanilla-Spawns bleiben
 * also unberuehrt. Despawn wie Vanilla-Monster (ab 32 Bloecken zufaellig, ab 128 sofort), benannte nie.
 */
public interface FremdWesen
{
    /**
     * Wilde Wesen zaehlen fuer die Caps des Spawners und fuers Zurueckdraengen. Gezaehmte und gezuechtete nicht:
     * Eine Herde auf dem Hof soll weder Spawns blockieren noch beim Schlachten die Art zurueckdraengen.
     */
    default boolean wild()
    {
        return true;
    }

    /** Getarnt (Wandler in Tiergestalt): zaehlt nicht als gesichtet fuers Bestiarium. */
    default boolean getarnt()
    {
        return false;
    }
}
