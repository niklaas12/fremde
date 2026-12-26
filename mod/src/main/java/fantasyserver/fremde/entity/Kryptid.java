package fantasyserver.fremde.entity;

/**
 * Kryptiden (docs/fremde/10-kryptiden.md, Abschnitt 2): scheue Wesen aus Sagen. Sie fliehen vor Blicken, hinterlassen Spuren
 * und lassen sich mit dem Fernrohr beobachten.
 */
public interface Kryptid
{
    /** Form der Spur: {@link fantasyserver.fremde.kryptid.SpurBlock#GROSS}, KLEIN, PFOTE, oder -1 fuer keine. */
    int spurForm();

    /** So viele Ticks am Stueck durchs Fernrohr angesehen gilt es als erforscht. 0: so nicht (Seehals: anders geht es kaum). */
    default int forscherTicks()
    {
        return 0;
    }

    /** Grosse Einzelgegner (Ruebezahl) nehmen das Fuersten-Profil der Welt-Stufen. */
    default boolean fuerstenProfil()
    {
        return false;
    }
}
