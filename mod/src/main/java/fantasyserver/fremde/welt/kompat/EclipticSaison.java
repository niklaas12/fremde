package fantasyserver.fremde.welt.kompat;

import com.teamtea.eclipticseasons.api.EclipticSeasonsApi;
import com.teamtea.eclipticseasons.api.constant.solar.Season;
import net.minecraft.world.level.Level;

/**
 * Zugriff auf Ecliptic Seasons. Wird nur geladen, wenn der Mod vorhanden ist (siehe Jahreszeit).
 */
public final class EclipticSaison
{
    private EclipticSaison()
    {
    }

    /**
     * @return fruehling, sommer, herbst, winter oder null (Jahreszeiten in dieser Dimension aus)
     */
    public static String saison(final Level level)
    {
        final EclipticSeasonsApi api = EclipticSeasonsApi.getInstance();
        if (api == null || !api.isSeasonEnabled(level))
        {
            return null;
        }
        final Season s = api.getSeason(level);
        return switch (s)
        {
            case SPRING -> "fruehling";
            case SUMMER -> "sommer";
            case AUTUMN -> "herbst";
            case WINTER -> "winter";
            default -> null;
        };
    }
}
