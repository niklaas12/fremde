package fantasyserver.fremde.spawn;

import dev.shadowsoffire.apotheosis.tiers.WorldTier;
import net.minecraft.world.entity.player.Player;

/**
 * Einzige Klasse mit Code-Bezug zu Apotheosis (nur zum Kompilieren eingebunden). Wird nur geladen, wenn Apotheosis da ist
 * ({@link Staerke#apotheosisDa()}).
 */
final class ApotheosisStufe
{
    private ApotheosisStufe()
    {
    }

    /** Welt-Stufe des Spielers: 0 Haven, 1 Frontier, 2 Ascent, 3 Summit, 4 Pinnacle. */
    static int stufe(final Player spieler)
    {
        return WorldTier.getTier(spieler).ordinal();
    }
}
