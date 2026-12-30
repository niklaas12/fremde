package fantasyserver.fremde.spawn;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.Glutrochen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;

import java.util.Optional;

/**
 * Ortssuche des Spawners im Nether (docs/fremde/15-welle10a-nether.md, Abschnitt 3). Von oben gesucht laege die Oberflaeche dort immer
 * auf der Bedrockdecke, deshalb wird um die Hoehe des Spielers herum gesucht.
 * <p>
 * Ruhe fuer Bauende: Nur natuerlicher Boden zaehlt (Blockliste {@code fremde:netherboden}). Auf gebautem Boden erscheint nie etwas.
 */
public final class Netherboden
{
    public static final TagKey<Block> NATUERLICH = TagKey.create(Registries.BLOCK, Fremde.id("netherboden"));
    /** So weit ueber und unter dem Spieler beginnt die Suche. */
    public static final int HOEHE = 24;
    /** So nah an der Lava ist Ufer. */
    public static final int UFER = 2;
    /** Bedrock liegt in den obersten und untersten fuenf Schichten. */
    private static final int BEDROCK = 5;

    private Netherboden()
    {
    }

    /** Hoechste Stelle unter der Bedrockdecke. */
    private static int decke(final ServerLevel level)
    {
        return level.getMinBuildHeight() + level.getLogicalHeight() - BEDROCK - 1;
    }

    /** @param spielerY Hoehe des Spielers. Wer ueber der Decke unterwegs ist, trifft niemanden. */
    public static Optional<Spawner.Ort> ort(final ServerLevel level, final int x, final int z, final int spielerY, final RandomSource zufall)
    {
        final int unten = level.getMinBuildHeight() + BEDROCK;
        final int oben = decke(level);
        if (spielerY > oben)
        {
            return Optional.empty();
        }
        final int von = Math.max(unten, spielerY - HOEHE);
        final int bis = Math.min(oben, spielerY + HOEHE);
        final int start = von + zufall.nextInt(bis - von + 1);
        // Von der gewuerfelten Hoehe erst abwaerts, dann aufwaerts: So kommen alle Stockwerke der Hoehlen dran
        for (int y = start; y >= von; y--)
        {
            final Spawner.Lage lage = lage(level, new BlockPos(x, y, z));
            if (lage != null)
            {
                return Optional.of(new Spawner.Ort(new BlockPos(x, y, z), lage));
            }
        }
        for (int y = start + 1; y <= bis; y++)
        {
            final Spawner.Lage lage = lage(level, new BlockPos(x, y, z));
            if (lage != null)
            {
                return Optional.of(new Spawner.Ort(new BlockPos(x, y, z), lage));
            }
        }
        // Kein Boden, aber vielleicht offene Lava: Dort lebt der Glutrochen
        for (int y = bis; y >= von; y--)
        {
            final BlockPos p = new BlockPos(x, y, z);
            if (Glutrochen.see(level, p))
            {
                return Optional.of(new Spawner.Ort(p, Spawner.Lage.LAVASEE));
            }
        }
        return Optional.empty();
    }

    /** Platz fuer ein weiteres Mitglied der Gruppe, bis zu 3 Bloecke hoeher oder tiefer, mit derselben Lage. */
    static BlockPos nebenan(final ServerLevel level, final BlockPos p, final Spawner.Lage lage)
    {
        for (int i = 0; i <= 6; i++)
        {
            final BlockPos q = p.above((i + 1) / 2 * (i % 2 == 0 ? -1 : 1));
            if (q.getY() <= decke(level) && (lage == Spawner.Lage.LAVASEE ? Glutrochen.see(level, q) : lage(level, q) == lage))
            {
                return q;
            }
        }
        return null;
    }

    /** Natuerlicher Boden mit Platz darueber: Netherboden oder Lavaufer. Sonst {@code null}. */
    public static Spawner.Lage lage(final ServerLevel level, final BlockPos p)
    {
        final BlockPos boden = p.below();
        if (!level.getBlockState(p).getCollisionShape(level, p).isEmpty() || !level.getFluidState(p).isEmpty()
                || !level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty() || !level.getFluidState(p.above()).isEmpty()
                || !level.getBlockState(boden).is(NATUERLICH) || level.getBlockState(boden).getCollisionShape(level, boden).isEmpty())
        {
            return null;
        }
        for (final BlockPos q : BlockPos.betweenClosed(p.offset(-UFER, -1, -UFER), p.offset(UFER, 0, UFER)))
        {
            if (level.isLoaded(q) && level.getFluidState(q).is(FluidTags.LAVA))
            {
                return Spawner.Lage.LAVAUFER;
            }
        }
        return Spawner.Lage.NETHERBODEN;
    }
}
