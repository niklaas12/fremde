package fantasyserver.fremde.flug;

import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.minecraft.world.level.Level;
import net.minecraft.resources.ResourceKey;
import java.util.ArrayList;
import fantasyserver.fremde.Config;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.spawn.Spawner;
import fantasyserver.fremde.unruhe.Stufe;
import fantasyserver.fremde.welt.Ringe;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.zivil.Zivilisation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Legt Greifenhorste an (docs/fremde/06-flugbann.md, Abschnitt 10): auf dem hoechsten von mehreren zufaelligen Plaetzen rund um einen
 * Spieler, also auf Gipfeln, Felsen und Baumkronen. Nie im Heimatland, nie an bewohnten Orten, nie dicht an einem Spieler.
 */
public final class Horste
{
    /** Abstand zwischen zwei Versuchen je Spieler. */
    public static final int VERSUCH_TICKS = 200;
    public static final int ABSTAND_MIN = 56;
    private static final int ABSTAND_MAX = 112;
    /** So weit liegen zwei Horste mindestens auseinander. */
    private static final int HORST_ABSTAND = 72;
    private static final int PROBEN = 14;
    private static final double SPIELER_RUHE = 48;
    /** So weit um einen gestoerten Horst entsteht eine Weile kein neuer ({@code flugbann.horstPauseMinuten}). */
    public static final int PAUSE_WEITE = 128;

    private record Pause(ResourceKey<Level> welt, BlockPos ort, long bis)
    {
    }

    private static final List<Pause> PAUSEN = new ArrayList<>();

    private Horste()
    {
    }

    /** Brueten diese Himmelsjaeger? Dann kommen sie nur noch mit ihrem Nest in die Welt und nicht mehr aus dem Nichts. */
    public static boolean nistet(final WesenDefinition def)
    {
        final EntityType<?> typ = BuiltInRegistries.ENTITY_TYPE.get(def.entity());
        return typ == FremdeEntities.WINDREISSER.get() || typ == FremdeEntities.STURMSCHWINGE.get() || typ == FremdeEntities.SCHWINGDRACHE.get();
    }

    /** Den Greifenhorst baut nur ein Greifvogel. Der Schwingdrache hat sein eigenes Nest. */
    public static boolean greifvogel(final WesenDefinition def)
    {
        return nistet(def) && BuiltInRegistries.ENTITY_TYPE.get(def.entity()) != FremdeEntities.SCHWINGDRACHE.get();
    }

    /** Ein Versuch fuer einen Spieler. @return das neue Nest oder null */
    public static BlockPos versuch(final ServerLevel level, final ServerPlayer spieler, final RandomSource zufall)
    {
        if (spieler.isSpectator() || level.getDifficulty() == Difficulty.PEACEFUL || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING))
        {
            return null;
        }
        final int ring = Ringe.ring(Ringe.ringWert(level, spieler.blockPosition()));
        if (ring <= 0 || nester(level, spieler.blockPosition()).size() >= Config.HORST_CAP.get())
        {
            return null;
        }
        final Flugbann.Auswahl wahl = Flugbann.auswahl(level, spieler, ring, Horste::greifvogel);
        if (wahl == null || zufall.nextDouble() >= Config.HORST_CHANCE.get() * Math.min(1, wahl.anteil()))
        {
            return null;
        }
        final BlockPos platz = platz(level, spieler, zufall);
        return platz != null && baue(level, wahl.def(), platz, zufall) > 0 ? platz : null;
    }

    /** Die Nester aller Greifvoegel im Umkreis. */
    public static Set<BlockPos> nester(final ServerLevel level, final BlockPos um)
    {
        final Set<BlockPos> nester = new HashSet<>();
        for (final Mob m : level.getEntitiesOfClass(Mob.class, new AABB(um).inflate(Spawner.CAP_RADIUS), e -> e instanceof Horst.Vogel && e.isAlive()))
        {
            final BlockPos nest = ((Horst.Vogel) m).horst().nest();
            if (nest != null)
            {
                nester.add(nest);
            }
        }
        return nester;
    }

    private static BlockPos platz(final ServerLevel level, final ServerPlayer spieler, final RandomSource zufall)
    {
        final Set<BlockPos> andere = nester(level, spieler.blockPosition());
        BlockPos bester = null;
        for (int i = 0; i < PROBEN; i++)
        {
            final double w = zufall.nextDouble() * Math.PI * 2;
            final double r = ABSTAND_MIN + zufall.nextDouble() * (ABSTAND_MAX - ABSTAND_MIN);
            final int x = (int) Math.floor(spieler.getX() + Math.cos(w) * r);
            final int z = (int) Math.floor(spieler.getZ() + Math.sin(w) * r);
            if (!level.isPositionEntityTicking(new BlockPos(x, spieler.getBlockY(), z)))
            {
                continue;
            }
            final BlockPos p = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, new BlockPos(x, 0, z));
            if ((bester == null || p.getY() > bester.getY()) && geeignet(level, p) && andere.stream().noneMatch(n -> n.closerThan(p, HORST_ABSTAND)) && !pausiert(level, p))
            {
                bester = p;
            }
        }
        return bester;
    }

    /** Ein Vogel wurde getoetet oder sein Horst zerstoert: Hier zieht so bald keiner mehr ein. */
    public static void pausiere(final ServerLevel level, final BlockPos ort)
    {
        final long jetzt = level.getGameTime();
        PAUSEN.removeIf(p -> p.bis() <= jetzt && p.welt() == level.dimension() || p.welt() == level.dimension() && p.ort().equals(ort));
        PAUSEN.add(new Pause(level.dimension(), ort.immutable(), jetzt + Config.HORST_PAUSE.get() * 1200L));
    }

    public static boolean pausiert(final ServerLevel level, final BlockPos p)
    {
        final long jetzt = level.getGameTime();
        return PAUSEN.stream().anyMatch(q -> q.welt() == level.dimension() && q.bis() > jetzt
                && q.ort().atY(0).closerThan(p.atY(0), PAUSE_WEITE));
    }

    public static void onDeath(final LivingDeathEvent event)
    {
        if (!event.isCanceled() && event.getEntity() instanceof Horst.Vogel v && v.horst().nest() != null && event.getEntity().level() instanceof ServerLevel level)
        {
            pausiere(level, v.horst().nest());
        }
    }

    public static void zuruecksetzen()
    {
        PAUSEN.clear();
    }

    /** Freier Himmel, fester Grund oder eine Baumkrone, kein Wasser, nicht im Heimatland, nicht bewohnt, kein Spieler in der Naehe. */
    public static boolean geeignet(final ServerLevel level, final BlockPos p)
    {
        final BlockState unten = level.getBlockState(p.below());
        final BlockState hier = level.getBlockState(p);
        return p.getY() > level.getMinBuildHeight() + 1 && p.getY() < level.getMaxBuildHeight() - 16
                && hier.canBeReplaced() && hier.getFluidState().isEmpty() && unten.getFluidState().isEmpty()
                && (unten.getBlock() instanceof LeavesBlock || unten.isFaceSturdy(level, p.below(), net.minecraft.core.Direction.UP))
                && !Flugbann.frei(Ringe.ring(Ringe.ringWert(level, p)), Zivilisation.grad(level, p))
                && level.getNearestPlayer(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, SPIELER_RUHE, false) == null;
    }

    /** Baut das Nest und setzt die Voegel darueber. @return Anzahl der Voegel */
    public static int baue(final ServerLevel level, final WesenDefinition def, final BlockPos platz, final RandomSource zufall)
    {
        final EntityType<?> typ = BuiltInRegistries.ENTITY_TYPE.get(def.entity());
        final int anzahl = Math.max(1, Spawner.gruppe(def, Stufe.STILL, zufall));
        int n = 0;
        for (int i = 0; i < anzahl; i++)
        {
            final Mob mob = Spawner.spawne(level, typ, platz.above(4 + 2 * i), MobSpawnType.EVENT, m -> {
                if (m instanceof Horst.Vogel v)
                {
                    v.horst().setze(platz.immutable());
                }
            });
            n += mob == null ? 0 : 1;
        }
        if (n > 0)
        {
            level.setBlock(platz, FremdeItems.GREIFENHORST.get().defaultBlockState().setValue(GreifenhorstBlock.GROSS, typ == FremdeEntities.STURMSCHWINGE.get()), 3);
        }
        return n;
    }

    /** Die Voegel eines Nests. */
    public static List<Mob> bewohner(final ServerLevel level, final BlockPos nest)
    {
        return level.getEntitiesOfClass(Mob.class, new AABB(nest).inflate(Spawner.CAP_RADIUS),
                e -> e instanceof Horst.Vogel v && e.isAlive() && nest.equals(v.horst().nest()));
    }

    /** Jemand zerstoert das Nest: Alle Voegel daraus gehen auf ihn los. @return Anzahl der Voegel */
    public static int gestoert(final ServerLevel level, final BlockPos nest, final Player wer)
    {
        final List<Mob> voegel = bewohner(level, nest);
        voegel.forEach(v -> ((Horst.Vogel) v).horst().zuernen(wer));
        pausiere(level, nest);
        return voegel.size();
    }
}
