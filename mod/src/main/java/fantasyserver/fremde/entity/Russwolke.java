package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Der Russ, den ein erschreckter {@link Russbock} abschuettelt (docs/fremde/15-welle10a-nether.md, Abschnitt 5.1). Wer darin steht oder
 * dahinter, den verlieren alle Verfolger aus den Augen, auch die eines Spielers. Bosse nicht. Kein Effekt, kein Block, nicht gespeichert.
 * Alle Werte sind Startwerte.
 */
public final class Russwolke
{
    public static final int DAUER = 80;
    public static final double RADIUS = 5;
    private static final int TAKT = 5;
    private static final double WEIT = 40;
    private static final DustParticleOptions RUSS = new DustParticleOptions(new Vector3f(0.09f, 0.08f, 0.075f), 3f);
    private static final List<Wolke> WOLKEN = new ArrayList<>();

    private record Wolke(ServerLevel level, Vec3 mitte, long bis)
    {
    }

    private Russwolke()
    {
    }

    public static void entsteht(final ServerLevel level, final Vec3 mitte)
    {
        WOLKEN.add(new Wolke(level, mitte, level.getGameTime() + DAUER));
        staub(level, mitte, 70);
        level.playSound(null, mitte.x, mitte.y, mitte.z, FremdeSounds.RUSSBOCK_RUSS.get(), SoundSource.NEUTRAL, 1f, 0.9f + level.random.nextFloat() * 0.2f);
        verbergen(level);
    }

    /** Steht das Opfer in einer Wolke, oder liegt eine zwischen beiden? */
    public static boolean verbirgt(final Entity jaeger, final Entity opfer)
    {
        if (WOLKEN.isEmpty())
        {
            return false;
        }
        final Vec3 a = jaeger.position().add(0, jaeger.getBbHeight() / 2, 0);
        final Vec3 b = opfer.position().add(0, opfer.getBbHeight() / 2, 0);
        for (final Wolke w : WOLKEN)
        {
            if (w.level == opfer.level() && w.bis > w.level.getGameTime() && abstandZurStrecke(w.mitte, a, b) < RADIUS * RADIUS
                    // Steht nur der Jaeger darin, sieht er hinaus, sobald er am Rand ist
                    && (b.distanceToSqr(w.mitte) < RADIUS * RADIUS || a.distanceToSqr(w.mitte) < b.distanceToSqr(a)))
            {
                return true;
            }
        }
        return false;
    }

    private static double abstandZurStrecke(final Vec3 p, final Vec3 a, final Vec3 b)
    {
        final Vec3 ab = b.subtract(a);
        final double t = ab.lengthSqr() < 1.0E-6 ? 0 : Math.clamp(p.subtract(a).dot(ab) / ab.lengthSqr(), 0, 1);
        return p.distanceToSqr(a.add(ab.scale(t)));
    }

    private static boolean unbeirrt(final Mob m)
    {
        return m instanceof Fremdfuerst || m.getType().is(Tags.EntityTypes.BOSSES);
    }

    public static void onServerTick(final MinecraftServer server)
    {
        if (WOLKEN.isEmpty())
        {
            return;
        }
        WOLKEN.removeIf(w -> w.level.getServer() != server || w.level.getGameTime() >= w.bis);
        if (server.getTickCount() % TAKT != 0)
        {
            return;
        }
        for (final Wolke w : WOLKEN)
        {
            if (w.bis - w.level.getGameTime() > 25)
            {
                staub(w.level, w.mitte, 16);
            }
        }
        WOLKEN.stream().map(Wolke::level).distinct().forEach(Russwolke::verbergen);
    }

    private static void staub(final ServerLevel level, final Vec3 m, final int menge)
    {
        level.sendParticles(RUSS, m.x, m.y + 1.4, m.z, menge, 2.2, 1.0, 2.2, 0);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, m.x, m.y + 1.0, m.z, menge / 2, 2.0, 0.8, 2.0, 0.01);
    }

    private static void verbergen(final ServerLevel level)
    {
        for (final Wolke w : WOLKEN)
        {
            if (w.level != level)
            {
                continue;
            }
            for (final Mob m : level.getEntitiesOfClass(Mob.class, AABB.ofSize(w.mitte, 2 * WEIT, 24, 2 * WEIT), m -> m.getTarget() != null))
            {
                // Laesst ein Hund ab, laesst sein ganzes Rudel ab: Dann hat der naechste in der Liste schon kein Ziel mehr
                final LivingEntity ziel = m.getTarget();
                if (ziel != null && !unbeirrt(m) && verbirgt(m, ziel))
                {
                    verliert(m);
                }
            }
        }
    }

    private static void verliert(final Mob m)
    {
        if (m instanceof Kettenhund k)
        {
            k.verliertInteresse();
            return;
        }
        vergisst(m);
    }

    /** Verliert sein Ziel, auch das im Gedaechtnis, und bleibt stehen. */
    public static void vergisst(final Mob m)
    {
        Ziele.vergessen(m);
        // Piglins und andere mit Gedaechtnis
        for (final MemoryModuleType<?> was : List.of(MemoryModuleType.ATTACK_TARGET, MemoryModuleType.ANGRY_AT, MemoryModuleType.HURT_BY_ENTITY))
        {
            if (m.getBrain().hasMemoryValue(was))
            {
                m.getBrain().eraseMemory(was);
            }
        }
        if (m instanceof NeutralMob n)
        {
            n.stopBeingAngry();
        }
        m.getNavigation().stop();
    }

    /** Durch den Russ findet niemand ein neues Ziel. */
    public static void onZiel(final LivingChangeTargetEvent event)
    {
        final LivingEntity ziel = event.getNewAboutToBeSetTarget();
        if (ziel != null && !WOLKEN.isEmpty() && event.getEntity() instanceof Mob m && !unbeirrt(m) && verbirgt(m, ziel))
        {
            event.setCanceled(true);
        }
    }

    public static void zuruecksetzen()
    {
        WOLKEN.clear();
    }
}
