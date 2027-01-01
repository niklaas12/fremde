package fantasyserver.fremde.spawn;

import fantasyserver.fremde.Fremde;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.Optional;

/**
 * Ortssuche des Spawners im End (docs/fremde/19-welle10c-end.md, Abschnitt 3): oben auf den Inseln oder in der Luft zwischen ihnen.
 * <p>
 * Ruhe fuer Bauende wie im Nether: Nur natuerlicher Boden zaehlt (Blockliste {@code fremde:endboden}). Auf Strassen, Basen und
 * Endstaedten erscheint nie etwas.
 */
public final class Endboden
{
    public static final TagKey<Block> NATUERLICH = TagKey.create(Registries.BLOCK, Fremde.id("endboden"));
    /** Schwebende entstehen so weit unter und ueber dem Spieler, aber nie dicht am Ende der Welt. */
    private static final int TIEFER = 14;
    private static final int HOEHER = 6;
    /** Nur so viele Orte in der Leere zaehlen: Sie ist groesser als alle Inseln, sonst naehmen ihre Bewohner den Inseln den Platz. */
    public static final double LEERE_ANTEIL = 0.35;
    private static final int UNTEN = 30;
    private static final int OBEN = 110;

    private Endboden()
    {
    }

    public static Optional<Spawner.Ort> ort(final ServerLevel level, final int x, final int z, final int spielerY, final RandomSource zufall)
    {
        final BlockPos oben = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
        if (oben.getY() > level.getMinBuildHeight())
        {
            return boden(level, oben) ? Optional.of(new Spawner.Ort(oben, Spawner.Lage.ENDBODEN)) : Optional.empty();
        }
        if (zufall.nextDouble() >= LEERE_ANTEIL)
        {
            return Optional.empty();
        }
        return Optional.of(new Spawner.Ort(new BlockPos(x, Mth.clamp(spielerY - TIEFER + zufall.nextInt(TIEFER + HOEHER + 1), UNTEN, OBEN), z), Spawner.Lage.LEERE));
    }

    /** Platz fuer ein weiteres Mitglied der Gruppe, am Boden bis zu 3 Bloecke hoeher oder tiefer. */
    static BlockPos nebenan(final ServerLevel level, final BlockPos p, final Spawner.Lage lage)
    {
        if (lage == Spawner.Lage.LEERE)
        {
            return level.isEmptyBlock(p) ? p : null;
        }
        for (int i = 0; i <= 6; i++)
        {
            final BlockPos q = p.above((i + 1) / 2 * (i % 2 == 0 ? -1 : 1));
            if (boden(level, q))
            {
                return q;
            }
        }
        return null;
    }

    /** Kann man dort stehen? */
    public static boolean trittfest(final net.minecraft.world.level.Level level, final BlockPos p)
    {
        return level.getBlockState(p.below()).isFaceSturdy(level, p.below(), net.minecraft.core.Direction.UP) && level.getFluidState(p).isEmpty()
                && level.getBlockState(p).getCollisionShape(level, p).isEmpty() && level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty();
    }

    private static final String LETZTER = "fremde.endboden";

    /** Jede Sekunde, nur auf dem Server: Merkt sich, wo man im End zuletzt stand. */
    public static void merke(final net.minecraft.world.entity.player.Player p)
    {
        if (p.onGround() && p.level().dimension() == net.minecraft.world.level.Level.END && trittfest(p.level(), p.blockPosition()))
        {
            p.getPersistentData().putLong(LETZTER, p.blockPosition().asLong());
        }
    }

    /** Wo man zuletzt stand, oder {@code null}, wenn es die Stelle nicht mehr gibt. */
    public static net.minecraft.world.phys.Vec3 letzterBoden(final net.minecraft.world.entity.player.Player p)
    {
        if (!p.getPersistentData().contains(LETZTER))
        {
            return null;
        }
        final BlockPos wo = BlockPos.of(p.getPersistentData().getLong(LETZTER));
        return trittfest(p.level(), wo) ? net.minecraft.world.phys.Vec3.atBottomCenterOf(wo) : null;
    }

    /** Natuerlicher Boden mit Platz darueber. */
    public static boolean boden(final ServerLevel level, final BlockPos p)
    {
        return level.getBlockState(p).getCollisionShape(level, p).isEmpty() && level.getFluidState(p).isEmpty()
                && level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty() && level.getBlockState(p.below()).is(NATUERLICH);
    }
}
