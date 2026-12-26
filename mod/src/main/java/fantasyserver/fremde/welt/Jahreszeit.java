package fantasyserver.fremde.welt;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.welt.kompat.EclipticSaison;
import fantasyserver.fremde.wesen.WesenDefinition;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;

/**
 * Aktuelle Jahreszeit der Fremde (docs/fremde/01-grundlagen.md, Abschnitt 6).
 * <ul>
 *     <li>Quelle ist Ecliptic Seasons ({@code getSeason}).</li>
 *     <li>Ohne Ecliptic Seasons oder mit abgeschalteten Jahreszeiten gibt es keine Jahreszeit (null):
 *     alle Wesen gelten als aktiv, der Jahreszeiten-Vorstoss ist 0.</li>
 *     <li>Admins koennen die Jahreszeit zum Testen erzwingen ({@code /fremde saison set}). Das wird nicht gespeichert.</li>
 * </ul>
 */
public final class Jahreszeit
{
    private static final boolean ECLIPTIC = ModList.get() != null && ModList.get().isLoaded("eclipticseasons");
    private static String erzwungen;
    private static boolean fehlerGemeldet;

    private Jahreszeit()
    {
    }

    public static String aktuell(final Level level)
    {
        if (erzwungen != null)
        {
            return erzwungen;
        }
        if (!ECLIPTIC)
        {
            return null;
        }
        try
        {
            return EclipticSaison.saison(level);
        }
        catch (final RuntimeException | LinkageError e)
        {
            if (!fehlerGemeldet)
            {
                fehlerGemeldet = true;
                Fremde.LOGGER.error("Jahreszeit von Ecliptic Seasons nicht lesbar, Wesen der Fremde laeuft ohne Jahreszeiten", e);
            }
            return null;
        }
    }

    /**
     * @param saison eine der vier Jahreszeiten oder null, um wieder Ecliptic Seasons zu folgen
     */
    public static void erzwinge(final String saison)
    {
        if (saison != null && !WesenDefinition.SAISONS.contains(saison))
        {
            throw new IllegalArgumentException("Unbekannte Jahreszeit: " + saison);
        }
        erzwungen = saison;
    }

    public static String erzwungen()
    {
        return erzwungen;
    }

    public static boolean eclipticGeladen()
    {
        return ECLIPTIC;
    }
}
