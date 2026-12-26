package fantasyserver.fremde.drache;

import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Schuppling;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.spawn.Ruhe;
import fantasyserver.fremde.spawn.Spawner;
import fantasyserver.fremde.welt.FremdeDaten;
import fantasyserver.fremde.zivil.Zivilisation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.level.BlockEvent;

import java.util.List;

/**
 * Lager der Schupplinge (docs/fremde/12-drachen.md, Abschnitt 5). Es entsteht nicht mit der Welt, sondern wenn eine Gruppe auftaucht:
 * Der erste errichtet ein Schuppentotem, die anderen schliessen sich an. So gibt es Lager auch auf vorgenerierten Welten. Alle Werte
 * sind Startwerte.
 */
public final class Lager
{
    /** So nah muss ein Totem sein, damit sich eine Gruppe anschliesst, und so weit weg, damit sie ein eigenes errichtet. */
    public static final double ANSCHLUSS = 32.0;
    public static final double ABSTAND = 128.0;
    public static final int MITGLIEDER = 6;
    /** So weit entfernt sich ein Mitglied, und so weit hoert man den Alarm. */
    public static final int REVIER = 14;
    public static final double ALARM = 24.0;
    public static final int GROLL_TAGE = 3;
    public static final double AELTESTER_CHANCE = 0.2;

    private Lager()
    {
    }

    public static void register(final IEventBus bus)
    {
        bus.addListener(EventPriority.LOWEST, (BlockEvent.BreakEvent e) -> {
            if (!e.isCanceled() && e.getLevel() instanceof ServerLevel sl && e.getState().is(FremdeItems.SCHUPPENTOTEM.get()) && e.getState().getValue(SchuppentotemBlock.WILD))
            {
                erzuerne(sl, e.getPos(), e.getPlayer());
            }
        });
    }

    public static List<Schuppling> mitglieder(final ServerLevel level, final BlockPos totem)
    {
        return level.getEntitiesOfClass(Schuppling.class, new AABB(totem).inflate(ANSCHLUSS), s -> s.isAlive() && totem.equals(s.lager()));
    }

    /** Sucht einem Schuppling ein Lager: ein nahes mit freiem Platz, sonst errichtet er eines, wenn er darf. */
    public static void einrichten(final ServerLevel level, final Schuppling s)
    {
        final LagerDaten daten = LagerDaten.get(level);
        final BlockPos nah = daten.naechstes(level, s.blockPosition(), ANSCHLUSS);
        if (nah != null)
        {
            if (level.isLoaded(nah) && mitglieder(level, nah).size() < MITGLIEDER)
            {
                s.setzeLager(nah);
            }
            return;
        }
        if (!s.gruender() || daten.naechstes(level, s.blockPosition(), ABSTAND) != null || Ruhe.bewohnt(Zivilisation.grad(level, s.blockPosition())))
        {
            return;
        }
        final BlockPos platz = platz(level, s.blockPosition(), 3);
        if (platz != null)
        {
            errichte(level, platz, level.getRandom().nextDouble() < AELTESTER_CHANCE);
            s.setzeLager(platz);
        }
    }

    /** Freier, natuerlicher Boden in der Naehe, zwei Bloecke hoch frei. Ersetzt nur Gras und aehnliches. */
    static BlockPos platz(final ServerLevel level, final BlockPos um, final int r)
    {
        for (int i = 0; i < 24; i++)
        {
            final BlockPos p = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    um.offset(level.getRandom().nextInt(2 * r + 1) - r, 0, level.getRandom().nextInt(2 * r + 1) - r));
            if (Math.abs(p.getY() - um.getY()) <= 2 && frei(level, p) && frei(level, p.above()) && natur(level.getBlockState(p.below()))
                    && level.getEntitiesOfClass(Player.class, new AABB(p)).isEmpty())
            {
                return p;
            }
        }
        return null;
    }

    private static boolean frei(final ServerLevel level, final BlockPos p)
    {
        return level.getBlockState(p).canBeReplaced() && level.getFluidState(p).isEmpty();
    }

    private static boolean natur(final BlockState boden)
    {
        return boden.is(BlockTags.DIRT) || boden.is(BlockTags.SAND) || boden.is(Blocks.GRAVEL) || boden.is(Blocks.CLAY);
    }

    /** Stellt das Totem auf, legt drei Moosmatten darum und ruft vielleicht einen Aeltesten. */
    public static void errichte(final ServerLevel level, final BlockPos totem, final boolean aeltester)
    {
        level.setBlock(totem, FremdeItems.SCHUPPENTOTEM.get().defaultBlockState().setValue(SchuppentotemBlock.WILD, true)
                .setValue(SchuppentotemBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(level.getRandom())), Block.UPDATE_ALL);
        for (int i = 0; i < 3; i++)
        {
            final BlockPos matte = platz(level, totem, 3);
            if (matte != null && !matte.equals(totem) && !matte.closerThan(totem, 1.1))
            {
                level.setBlock(matte, Blocks.MOSS_CARPET.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        if (aeltester)
        {
            setzeDazu(level, totem, true);
        }
    }

    /** Ein Bewohner neben dem Totem. */
    public static Schuppling setzeDazu(final ServerLevel level, final BlockPos totem, final boolean aeltester)
    {
        final BlockPos p = platz(level, totem, 4);
        final var typ = aeltester ? FremdeEntities.SCHUPPENAELTESTER.get() : FremdeEntities.SCHUPPLING.get();
        if (p == null || !(Spawner.spawne(level, typ, p, MobSpawnType.EVENT) instanceof Schuppling s))
        {
            return null;
        }
        s.setzeLager(totem);
        return s;
    }

    /** Testhilfe (/fremde lager): ein ganzes Lager mit vier Schupplingen und einem Aeltesten, ohne Orts- und Abstandsregeln. */
    public static BlockPos rufe(final ServerLevel level, final BlockPos um)
    {
        final BlockPos totem = platz(level, um, 6);
        if (totem == null)
        {
            return null;
        }
        errichte(level, totem, true);
        for (int i = 0; i < 4; i++)
        {
            setzeDazu(level, totem, false);
        }
        return totem;
    }

    // ---------------------------------------------------------------- Groll

    /** Ein Spieler hat dem Lager geschadet: Alle in Hoerweite gehen auf ihn los, und das Lager grollt ihm {@link #GROLL_TAGE} Spieltage. */
    public static void erzuerne(final ServerLevel level, final BlockPos ort, final Player wer)
    {
        final List<Schuppling> alle = level.getEntitiesOfClass(Schuppling.class, new AABB(ort).inflate(ALARM), Schuppling::isAlive);
        final LagerDaten daten = LagerDaten.get(level);
        final long bis = FremdeDaten.get(level.getServer()).spieltag() + GROLL_TAGE;
        final BlockPos totem = daten.naechstes(level, ort, ANSCHLUSS);
        if (totem != null && !wer.isCreative())
        {
            daten.grolle(totem, wer.getUUID(), bis);
        }
        for (final Schuppling s : alle)
        {
            s.brichTauschAb();
            if (!wer.isCreative() && !wer.isSpectator())
            {
                s.grolle(wer.getUUID(), bis);
                s.setTarget(wer);
            }
        }
        if (!alle.isEmpty())
        {
            level.playSound(null, ort, FremdeSounds.SCHUPPLING_WARNT.get(), SoundSource.NEUTRAL, 1.2f, 1f);
        }
    }
}
