package fantasyserver.fremde.drache;

import fantasyserver.fremde.entity.EchterDrache;
import fantasyserver.fremde.inhalt.FremdeItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Drachenheiligtum (docs/fremde/13-echte-drachen.md, Abschnitt 18): ein Hort der Stufe Heilig mit bis zu vier {@link SiegelsteinBlock}
 * ringsum. Waechter gibt es dort keine.
 */
public final class Heiligtum
{
    /** Anteil der Horte, die ein Heiligtum werden, wenn der Platz reicht. */
    public static final double CHANCE = 0.08;
    /** So weit liegen zwei Heiligtuemer mindestens auseinander. */
    public static final double ABSTAND = 2048;
    public static final int SIEGEL = 4;
    /** Mit weniger Siegelsteinen entsteht keines. */
    public static final int MINDESTENS = 3;
    /** So viel seines Lebens heilt jeder stehende Siegelstein in der Sekunde. */
    public static final float HEILUNG = 0.005f;

    private Heiligtum()
    {
    }

    /** Plaetze fuer die Siegelsteine: in den vier Schraegen, auf festem Boden, zwei Bloecke hoch frei. */
    public static List<BlockPos> plaetze(final ServerLevel level, final BlockPos mitte)
    {
        final List<BlockPos> r = new ArrayList<>();
        for (int i = 0; i < SIEGEL; i++)
        {
            final BlockPos p = platz(level, mitte, Math.PI / 4 + i * Math.PI / 2);
            if (p != null)
            {
                r.add(p);
            }
        }
        return r;
    }

    private static BlockPos platz(final ServerLevel level, final BlockPos mitte, final double richtung)
    {
        for (final double r : new double[] {8, 9, 7, 6})
        {
            for (final double ab : new double[] {0, 0.25, -0.25, 0.5, -0.5})
            {
                for (final int dy : new int[] {0, 1, -1, 2, -2, 3, -3})
                {
                    final BlockPos p = mitte.offset((int) Math.round(Math.cos(richtung + ab) * r), dy, (int) Math.round(Math.sin(richtung + ab) * r));
                    if (level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP) && frei(level, p) && frei(level, p.above()))
                    {
                        return p;
                    }
                }
            }
        }
        return null;
    }

    private static boolean frei(final ServerLevel level, final BlockPos p)
    {
        return level.getBlockState(p).canBeReplaced() && level.getFluidState(p).isEmpty();
    }

    private static BlockState stein(final Drachenelement element)
    {
        return FremdeItems.SIEGELSTEIN.get().defaultBlockState().setValue(SiegelsteinBlock.ELEMENT, element);
    }

    static void setzeSteine(final ServerLevel level, final List<BlockPos> plaetze, final Drachenelement element)
    {
        plaetze.forEach(p -> level.setBlock(p, stein(element), Block.UPDATE_ALL));
    }

    public static boolean steht(final ServerLevel level, final BlockPos p)
    {
        final BlockState s = level.getBlockState(p);
        return s.is(FremdeItems.SIEGELSTEIN.get()) && !s.getValue(SiegelsteinBlock.GEBROCHEN);
    }

    /** Die Siegelsteine dieses Horts, die noch stehen. */
    public static List<BlockPos> stehende(final ServerLevel level, final BlockPos hort)
    {
        final HortDaten.Hort h = hort == null ? null : HortDaten.get(level).hort(hort);
        return h == null ? List.of() : h.siegel().stream().filter(level::isLoaded).filter(p -> steht(level, p)).toList();
    }

    /** Einmal je Sekunde im Kampf. @return wie viele Steine ihn geheilt haben */
    public static int heile(final ServerLevel level, final EchterDrache drache)
    {
        final List<BlockPos> steine = stehende(level, drache.hort());
        if (!steine.isEmpty() && drache.getHealth() < drache.getMaxHealth())
        {
            drache.heal(drache.getMaxHealth() * HEILUNG * steine.size());
            final Vec3 zu = drache.getBoundingBox().getCenter();
            for (final BlockPos p : steine)
            {
                // Ein Lichtfaden vom Stein zum Drachen verraet, woher die Heilung kommt
                final Vec3 von = Vec3.atCenterOf(p).add(0, 0.9, 0);
                for (int i = 0; i <= 10; i++)
                {
                    final Vec3 q = von.lerp(zu, i / 10.0);
                    level.sendParticles(ParticleTypes.END_ROD, q.x, q.y, q.z, 1, 0.05, 0.05, 0.05, 0);
                }
            }
        }
        return steine.size();
    }

    /** Jemand hat ein Siegel gebrochen: Der Drache taumelt und wird zornig. */
    static void gebrochen(final ServerLevel level, final BlockPos stein, final Player wer)
    {
        level.playSound(null, stein, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.BLOCKS, 2f, 0.6f);
        level.playSound(null, stein, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 2f, 1.2f);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(stein)), stein.getX() + 0.5, stein.getY() + 1, stein.getZ() + 0.5, 40, 0.3, 0.6, 0.3, 0.1);
        final BlockPos hort = HortDaten.get(level).hortMitSiegel(stein);
        final EchterDrache drache = hort == null ? null : Drachenhort.drache(level, hort);
        if (drache != null)
        {
            drache.siegelGebrochen(wer, stehende(level, hort).size());
        }
    }

    /** Der Drache ist wieder zur Ruhe gekommen: Seine Siegel stehen neu. */
    public static void erneuere(final ServerLevel level, final BlockPos hort)
    {
        final HortDaten.Hort h = HortDaten.get(level).hort(hort);
        if (h != null)
        {
            h.siegel().stream().filter(level::isLoaded).filter(p -> level.getBlockState(p).is(FremdeItems.SIEGELSTEIN.get()) || frei(level, p))
                    .forEach(p -> level.setBlock(p, stein(h.element()), Block.UPDATE_ALL));
        }
    }

    /** Der Drache ist gefallen: Die uebrigen Siegel erloeschen. */
    static void erloesche(final ServerLevel level, final HortDaten.Hort h)
    {
        h.siegel().stream().filter(level::isLoaded).filter(p -> steht(level, p))
                .forEach(p -> level.setBlock(p, level.getBlockState(p).setValue(SiegelsteinBlock.GEBROCHEN, true), Block.UPDATE_ALL));
    }
}
