package fantasyserver.fremde.entity;

/**
 * Jenseitige (docs/fremde/08-aberrationen-und-jenseitige.md, Abschnitte 3 und 5): Sie wirken auf den Verstand. Wer ihnen nahe
 * kommt, bekommt Entrueckung. Den Takt dafuer gibt es einmal fuer alle ({@link fantasyserver.fremde.inhalt.Entrueckung#aura}).
 */
public interface Jenseitiges
{
    /** Stufe der Entrueckung, die das Wesen gerade bei Spielern in Reichweite bewirkt: 0 = keine, sonst 1 bis 3. */
    int entrueckung();

    /** Reichweite der Entrueckung in Bloecken. */
    double entrueckungReichweite();

    /** Grosse Einzelgegner nehmen das Fuersten-Profil der Welt-Stufen statt des Kaempfer-Profils. */
    default boolean fuerstenProfil()
    {
        return false;
    }
}
