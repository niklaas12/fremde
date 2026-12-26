package fantasyserver.fremde.welt;

import net.minecraft.server.MinecraftServer;

/**
 * Zaehlt die Spielzeit der Fremde: nur Ticks, in denen mindestens ein Spieler online ist.
 * Unabhaengig von der Tageszeit, deshalb veraendern /time add und /time set den Spieltag nicht.
 */
public final class Spielzeit
{
    private Spielzeit()
    {
    }

    public static void onServerTick(final MinecraftServer server)
    {
        if (server.getPlayerCount() > 0)
        {
            final FremdeDaten daten = FremdeDaten.get(server);
            daten.tick();
            if (daten.aktiveTicks() % FremdeDaten.TICKS_PRO_TAG == 0)
            {
                Chronik.pruefeVorruecken(server);
                fantasyserver.fremde.selten.Selten.neuerTag(server);
            }
        }
    }

    public static long spieltag(final MinecraftServer server)
    {
        return FremdeDaten.get(server).spieltag();
    }
}
