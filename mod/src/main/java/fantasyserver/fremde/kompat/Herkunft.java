package fantasyserver.fremde.kompat;

import fantasyserver.fremde.Config;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;

/** NeoOrigins (optional): Wer eine Drachen-Herkunft hat, gehoert fuer Drakonoide dazu (docs/fremde/12-drachen.md, Abschnitt 12). */
public final class Herkunft
{
    private static final boolean DA = ModList.get().isLoaded("neoorigins");

    private Herkunft()
    {
    }

    public static boolean drachenblut(final Player p)
    {
        return DA && p instanceof ServerPlayer sp && Anbindung.passt(sp);
    }

    /** Eigene Klasse, damit die fremde API nur mit dem Mod geladen wird. */
    private static final class Anbindung
    {
        static boolean passt(final ServerPlayer p)
        {
            return com.cyberday1.neoorigins.api.NeoOriginsAPI.getOrigins(p).values().stream()
                    .anyMatch(id -> Config.HORT_ORIGINS.get().contains(id.toString()));
        }
    }
}
