package fantasyserver.fremde.drache;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.spawn.Ruhe;
import fantasyserver.fremde.zivil.Zivilisation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Durch den Boden tauchen, ohne einen Block zu aendern (Wyrm, docs/fremde/13-echte-drachen.md, Abschnitt 17). Es geht nur durch lockeren
 * Boden ({@link #BODEN}) und nie an bewohnten Orten.
 */
public final class Graben
{
    /** Sand, Erde, Kies, Lehm und natuerlicher Sandstein. */
    public static final TagKey<Block> BODEN = TagKey.create(Registries.BLOCK, Fremde.id("wyrm_boden"));
    /** So tief liegt sein Bauch unter der Oberflaeche. */
    public static final double TIEFE = 3;
    private static final int HINAUF = 48;

    private Graben()
    {
    }

    public static boolean locker(final BlockState zustand)
    {
        return zustand.is(BODEN);
    }

    /** Passt dieser Kasten in den Boden? Luft darin stoert nicht, alles Feste muss locker sein. */
    public static boolean platz(final ServerLevel level, final AABB kasten)
    {
        for (final BlockPos p : BlockPos.betweenClosed(BlockPos.containing(kasten.minX + 0.01, kasten.minY + 0.01, kasten.minZ + 0.01),
                BlockPos.containing(kasten.maxX - 0.01, kasten.maxY - 0.01, kasten.maxZ - 0.01)))
        {
            if (!level.isLoaded(p) || level.isOutsideBuildHeight(p))
            {
                return false;
            }
            final BlockState z = level.getBlockState(p);
            if (!z.getFluidState().isEmpty() || !z.getCollisionShape(level, p).isEmpty() && !locker(z))
            {
                return false;
            }
        }
        return true;
    }

    public static boolean bewohnt(final ServerLevel level, final Vec3 ort)
    {
        return Ruhe.bewohnt(Zivilisation.grad(level, BlockPos.containing(ort)));
    }

    /** Darf er hier abtauchen? Er steht auf lockerem Boden, darunter ist Platz, und niemand wohnt hier. */
    public static boolean tauchbar(final ServerLevel level, final Entity wer)
    {
        return locker(level.getBlockState(BlockPos.containing(wer.getX(), wer.getY() - 0.2, wer.getZ())))
                && platz(level, wer.getBoundingBox().move(0, -TIEFE, 0)) && !bewohnt(level, wer.position());
    }

    /**
     * Der Platz senkrecht ueber ihm, an dem er herauskaeme: Bis dorthin darf nur lockerer Boden liegen, sonst stiege er durch den
     * Fussboden eines Hauses. @return null, wenn es dort keinen gibt
     */
    public static Vec3 ausstieg(final ServerLevel level, final Entity wer)
    {
        final double unten = wer.getY();
        for (int i = 0; i <= HINAUF; i++)
        {
            final double y = i == 0 ? unten : Mth.floor(unten) + i;
            final AABB kasten = wer.getBoundingBox().move(0, y - unten, 0);
            if (level.noCollision(wer, kasten) && !level.containsAnyLiquid(kasten))
            {
                return new Vec3(wer.getX(), y, wer.getZ());
            }
            if (!platz(level, kasten))
            {
                return null;
            }
        }
        return null;
    }

    /** Oberkante des Bodens an dieser Stelle, von etwas ueber y abwaerts gesucht. NaN, wenn dort keine ist. */
    public static double oberflaeche(final ServerLevel level, final double x, final double y, final double z)
    {
        for (int i = Mth.floor(y) + 5; i >= Mth.floor(y) - 6; i--)
        {
            final BlockPos p = BlockPos.containing(x, i, z);
            if (level.getBlockState(p).getCollisionShape(level, p).isEmpty() && !level.getBlockState(p.below()).getCollisionShape(level, p.below()).isEmpty())
            {
                return i;
            }
        }
        return Double.NaN;
    }

    /** Staub und Broeckchen an der Oberflaeche ueber ihm. */
    public static void staub(final ServerLevel level, final double x, final double y, final double z, final int menge, final double weit)
    {
        final double oben = oberflaeche(level, x, y, z);
        if (!Double.isNaN(oben))
        {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(BlockPos.containing(x, oben - 0.5, z))),
                    x, oben + 0.1, z, menge, weit, 0.15, weit, 0.12);
        }
    }
}
