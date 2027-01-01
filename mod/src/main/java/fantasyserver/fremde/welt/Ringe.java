package fantasyserver.fremde.welt;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * Ringe um den Weltspawn. Betten und Respawnpunkte zaehlen nicht. Im Nether liegt die Mitte unter dem Weltspawn (Koordinaten geteilt
 * durch 8), im End auf der Dracheninsel, jeweils mit eigenen Grenzen und Namen ({@link Welt}).
 * <p>
 * Der Ringwert ist eine Kommazahl: ganzzahliger Teil = Ring, Nachkommateil = Anteil des Weges durch den Ring.
 * Ring 4 ist nach aussen offen und wird bei 4,999 gedeckelt (gerechnet mit der Breite von Ring 3).
 */
public final class Ringe
{
    public static final int ANZAHL = 5;

    private Ringe()
    {
    }

    /** Name eines Rings der Oberwelt. */
    public static String name(final int ring)
    {
        return Welt.OBERWELT.ringName(ring);
    }

    public static double distanz(final ServerLevel level, final BlockPos pos)
    {
        final Welt welt = Welt.von(level);
        if (welt != null && !welt.umDenSpawn())
        {
            return Math.sqrt((double) pos.getX() * pos.getX() + (double) pos.getZ() * pos.getZ());
        }
        final BlockPos spawn = level.getSharedSpawnPos();
        final double massstab = level.dimensionType().coordinateScale();
        final double dx = pos.getX() - spawn.getX() / massstab;
        final double dz = pos.getZ() - spawn.getZ() / massstab;
        return Math.sqrt(dx * dx + dz * dz);
    }

    public static double ringWert(final ServerLevel level, final BlockPos pos)
    {
        final Welt welt = Welt.von(level);
        return ringWert(distanz(level, pos), (welt == null ? Welt.OBERWELT : welt).ringGrenzen());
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
