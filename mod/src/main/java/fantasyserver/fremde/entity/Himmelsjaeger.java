package fantasyserver.fremde.entity;

/**
 * Himmelsjaeger (docs/fremde/06-flugbann.md): jagen nur Fliegende und kommen ueber den eigenen Spawner im Flugbann
 * ({@link fantasyserver.fremde.flug.Flugbann}). Sie zaehlen nicht zu den Caps des normalen Spawners, damit sie dort keinen
 * Platz wegnehmen, aber wie alle Wesen fuer Wanderung, Zurueckdraengen und Bestiarium.
 */
public interface Himmelsjaeger extends FremdWesen
{
}
