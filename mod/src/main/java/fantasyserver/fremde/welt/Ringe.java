package fantasyserver.fremde.welt;

import fantasyserver.fremde.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * Ringe um den Weltspawn. Betten und Respawnpunkte zaehlen nicht.
 * <p>
 * Der Ringwert ist eine Kommazahl: ganzzahliger Teil = Ring, Nachkommateil = Anteil des Weges durch den Ring.
 * Ring 4 ist nach aussen offen und wird bei 4,999 gedeckelt (gerechnet mit der Breite von Ring 3).
 */
public final class Ringe
{
    public static final int ANZAHL = 5;
    private static final String[] NAMEN = {"Heimatland", "Grenzland", "Wildnis", "Tiefe Fremde", "Das Unbekannte"};

    private Ringe()
    {
    }

    public static String name(final int ring)
    {
        return NAMEN[Math.max(0, Math.min(ANZAHL - 1, ring))];
    }

    public static double distanz(final ServerLevel level, final BlockPos pos)
    {
        final BlockPos spawn = level.getSharedSpawnPos();
        final double dx = pos.getX() - spawn.getX();
        final double dz = pos.getZ() - spawn.getZ();
        return Math.sqrt(dx * dx + dz * dz);
    }

    public static double ringWert(final ServerLevel level, final BlockPos pos)
    {
        return ringWert(distanz(level, pos), Config.ringGrenzen());
    }

    /**
     * @param distanz horizontale Distanz zum Weltspawn
     * @param grenzen Beginn von Ring 1 bis 4, aufsteigend
     */
    public static double ringWert(final double distanz, final int[] grenzen)
    {
        double start = 0;
        for (int ring = 0; ring < 4; ring++)
        {
            if (distanz < grenzen[ring])
            {
                return ring + (distanz - start) / (grenzen[ring] - start);
            }
            start = grenzen[ring];
        }
        final double breite = grenzen[3] - grenzen[2];
        return Math.min(4.999, 4 + (distanz - grenzen[3]) / breite);
    }

    public static int ring(final double ringWert)
    {
        return Math.max(0, Math.min(ANZAHL - 1, (int) Math.floor(ringWert)));
    }
}
