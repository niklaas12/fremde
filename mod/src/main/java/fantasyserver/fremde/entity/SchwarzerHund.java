package fantasyserver.fremde.entity;

import fantasyserver.fremde.bestiarium.BestiariumWissen;
import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.kryptid.Kryptiden;
import fantasyserver.fremde.kryptid.SpurBlock;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.wesen.Zurueckdraengen;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Schwarzer Hund (docs/fremde/10-kryptiden.md, Abschnitt 3.5): begleitet einsame Spieler durch die Nacht. Feindliche Wesen der Fremde
 * fuerchten ihn und lassen den Begleiteten in Ruhe (nicht Fuersten und Wesen ausserhalb der Stufen). Wer ihn angreift, hat Pech.
 * Seltene Variante Huettenmops: heult, bevor im Umkreis von {@link #BLITZ_WEITE} Bloecken ein Blitz einschlaegt. Startwerte.
 */
public class SchwarzerHund extends KryptidWesen
{
    public static final String HUETTENMOPS = "huettenmops";
    /** So weit sucht der Hund einsame Spieler ({@link Kryptiden#allein}). */
    public static final double EINSAM = 32.0;
    public static final double NAH = 8.0;
    public static final double FERN = 16.0;
    public static final double SCHUTZ_WEITE = 12.0;
    public static final int SCHUTZ_TICKS = 30;
    public static final int PECH_TICKS = 24_000;
    public static final double BLITZ_WEITE = 32.0;
    public static final int BLITZ_TICKS = 60;

    private static final String GEMELDET = "fremde.blitz_gemeldet";
    private static final RawAnimation HEULEN = RawAnimation.begin().thenPlay("misc.heulen");

    private record Blitz(ServerLevel level, LightningBolt blitz, long tick)
    {
    }

    /** Begleitete Spieler und bis wann (Spielzeit der Welt) der Schutz noch gilt. */
    private static final Map<UUID, Long> SCHUTZ = new HashMap<>();
    private static final List<Blitz> BLITZE = new ArrayList<>();

    private Player begleiteter;

    public SchwarzerHund(final EntityType<? extends SchwarzerHund> type, final Level level)
    {
        super(type, level);
        xpReward = 5;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return net.minecraft.world.entity.PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40)
                .add(Attributes.MOVEMENT_SPEED, 0.32)
                .add(Attributes.ATTACK_DAMAGE, 1)
                .add(Attributes.FOLLOW_RANGE, 32);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.3));
        goalSelector.addGoal(2, new Begleiten());
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 24f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    public int spurForm()
    {
        return SpurBlock.PFOTE;
    }

    /** Er flieht nicht vor Blicken: Er ist ja da, um gesehen zu werden. */
    @Override
    public boolean scheuJetzt()
    {
        return false;
    }

    /** Naechster Spieler ohne Gesellschaft im Umkreis von {@link #EINSAM} Bloecken, oder null. */
    public Player sucheEinsamen()
    {
        Player best = null;
        for (final Player p : level().players())
        {
            if (p.isSpectator() || !p.isAlive() || p.distanceToSqr(this) > EINSAM * EINSAM || best != null && p.distanceToSqr(this) >= best.distanceToSqr(this))
            {
                continue;
            }
            if (Kryptiden.allein(p))
            {
                best = p;
            }
        }
        return best;
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (!(level() instanceof ServerLevel sl) || tickCount % 10 != 0 || !isAlive() || isNoAi())
        {
            return;
        }
        begleiteter = sucheEinsamen();
        if (sl.isDay() && !Ereigniswesen.bleibt(this))
        {
            if (begleiteter instanceof ServerPlayer sp)
            {
                Kryptiden.erfahren(sp, this, BestiariumWissen.ERFORSCHT);
            }
            sl.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 0.6, getZ(), 16, 0.4, 0.4, 0.4, 0.01);
            discard();
            return;
        }
        if (begleiteter != null)
        {
            beschuetze(sl, begleiteter);
        }
    }

    /** Vertreibt feindliche Wesen der Fremde um den Spieler und haelt neue von ihm ab. */
    public static void beschuetze(final ServerLevel sl, final Player p)
    {
        SCHUTZ.put(p.getUUID(), sl.getGameTime() + SCHUTZ_TICKS);
        for (final PathfinderMob m : sl.getEntitiesOfClass(PathfinderMob.class, p.getBoundingBox().inflate(SCHUTZ_WEITE), SchwarzerHund::fuerchtetIhn))
        {
            if (m.getTarget() == p)
            {
                m.setTarget(null);
            }
            if (m.getTarget() == null)
            {
                final Vec3 weg = DefaultRandomPos.getPosAway(m, 16, 7, p.position());
                if (weg != null)
                {
                    m.getNavigation().moveTo(weg.x, weg.y, weg.z, 1.3);
                }
            }
        }
    }

    /** Feindlich, aus der Fremde, und weder Fuerst noch ausserhalb der Stufen noch Teil der Wilden Jagd. */
    public static boolean fuerchtetIhn(final Entity e)
    {
        if (!(e instanceof FremdWesen) || !(e instanceof Enemy) || !e.isAlive() || e instanceof Fremdfuerst || e instanceof Jenseitiges || e instanceof Jagdhund)
        {
            return false;
        }
        final WesenDefinition def = Zurueckdraengen.definition(e.getType());
        return def == null || !def.ausserhalb();
    }

    /** Solange der Hund da ist, nimmt kein Wesen, das ihn fuerchtet, den Spieler aus der Naehe aufs Korn. */
    public static void onZiel(final LivingChangeTargetEvent event)
    {
        if (SCHUTZ.isEmpty() || !(event.getNewAboutToBeSetTarget() instanceof Player p))
        {
            return;
        }
        final Long bis = SCHUTZ.get(p.getUUID());
        if (bis != null && bis >= p.level().getGameTime() && event.getEntity().distanceToSqr(p) <= 2 * SCHUTZ_WEITE * SCHUTZ_WEITE && fuerchtetIhn(event.getEntity()))
        {
            event.setCanceled(true);
        }
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean getroffen = super.hurt(quelle, menge);
        if (getroffen && quelle.getEntity() instanceof Player p)
        {
            p.addEffect(new MobEffectInstance(MobEffects.UNLUCK, PECH_TICKS, 0), this);
        }
        return getroffen;
    }

    // ---------------------------------------------------------------- Huettenmops

    public void heule()
    {
        triggerAnim("ausloeser", "heulen");
        level().playSound(null, blockPosition(), FremdeSounds.SCHWARZER_HUND_HEULEN.get(), SoundSource.NEUTRAL, 3f, 1f);
    }

    /** Ein Naturblitz nahe einem Huettenmops schlaegt {@link #BLITZ_TICKS} Ticks spaeter ein, und der Mops heult vorher. */
    public static void onBlitz(final EntityJoinLevelEvent event)
    {
        if (event.loadedFromDisk() || !(event.getLevel() instanceof ServerLevel sl) || !(event.getEntity() instanceof LightningBolt b)
                || b.getCause() != null || b.getPersistentData().getBoolean(GEMELDET))
        {
            return;
        }
        final List<SchwarzerHund> moepse = sl.getEntitiesOfClass(SchwarzerHund.class, b.getBoundingBox().inflate(BLITZ_WEITE),
                h -> h.isAlive() && HUETTENMOPS.equals(h.variante()) && h.distanceToSqr(b) <= BLITZ_WEITE * BLITZ_WEITE);
        if (moepse.isEmpty())
        {
            return;
        }
        b.getPersistentData().putBoolean(GEMELDET, true);
        event.setCanceled(true);
        BLITZE.add(new Blitz(sl, b, sl.getServer().getTickCount() + BLITZ_TICKS));
        moepse.forEach(SchwarzerHund::heule);
    }

    public static void onServerTick(final MinecraftServer server)
    {
        if (BLITZE.isEmpty())
        {
            return;
        }
        final List<Blitz> faellig = BLITZE.stream().filter(b -> server.getTickCount() >= b.tick()).toList();
        BLITZE.removeAll(faellig);
        faellig.forEach(b -> b.level().addFreshEntity(b.blitz()));
    }

    public static void zuruecksetzen()
    {
        SCHUTZ.clear();
        BLITZE.clear();
    }

    @Override
    public void registerControllers(final software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(Animationen.laufen(this));
        controllers.add(Animationen.ausloeser(this, "heulen", HEULEN));
    }

    /** Haelt {@link #NAH} bis {@link #FERN} Bloecke Abstand. */
    private final class Begleiten extends Goal
    {
        private int warten;

        Begleiten()
        {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse()
        {
            return begleiteter != null && begleiteter.isAlive();
        }

        @Override
        public void stop()
        {
            getNavigation().stop();
        }

        @Override
        public void tick()
        {
            if (begleiteter == null)
            {
                return;
            }
            getLookControl().setLookAt(begleiteter, 20f, 20f);
            if (--warten > 0)
            {
                return;
            }
            warten = 5;
            final double d = distanceTo(begleiteter);
            if (d > FERN - 2)
            {
                getNavigation().moveTo(begleiteter, d > FERN + 6 ? 1.3 : 1.0);
            }
            else if (d < NAH)
            {
                final Vec3 weg = DefaultRandomPos.getPosAway(SchwarzerHund.this, 8, 4, begleiteter.position());
                if (weg != null)
                {
                    getNavigation().moveTo(weg.x, weg.y, weg.z, 1.0);
                }
            }
            else if (d < FERN - 4)
            {
                getNavigation().stop();
            }
        }
    }
}
