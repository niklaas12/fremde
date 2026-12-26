package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.EnumSet;

/**
 * Fluesterer (Tiefe Fremde, feindlich, Schemen). Ein Schatten, den man nur sieht, wenn man ihn direkt ansieht.
 * <ul>
 *     <li>Unsichtbar, solange der Spieler nicht genau zu ihm hinsieht (nur Darstellung, siehe {@link #angesehen}).
 *     Leuchtende Fluesterer (Fluesterstaub) sind immer zu sehen.</li>
 *     <li>Er scheut den Blick: Sieht sein Ziel ihn an, weicht er zurueck. Sonst schleicht er sich von hinten heran.</li>
 *     <li>Steht er hinter dem Ziel, fluestert er: leichter Schaden und {@link #UEBELKEIT_TICKS} Ticks Uebelkeit.</li>
 *     <li>Bei Tageslicht unter freiem Himmel verblasst er (ohne Beute).</li>
 *     <li>Drops: Fluesterstaub.</li>
 * </ul>
 */
public class Fluesterer extends Monster implements GeoEntity, FremdWesen
{
    public static final double FLUESTER_ABSTAND = 2.5;
    public static final int UEBELKEIT_TICKS = 140;
    public static final int FLUESTER_PAUSE = 60;
    public static final double SICHT_WEITE = 48;
    private static final RawAnimation FLUESTERN = RawAnimation.begin().thenPlay("attack.fluestern");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int fluesterPause;

    public Fluesterer(final EntityType<? extends Fluesterer> type, final Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.ATTACK_DAMAGE, 3).add(Attributes.FOLLOW_RANGE, 32);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new BlickScheuenGoal());
        goalSelector.addGoal(2, new AnschleichenGoal());
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, false, false, null));
    }

    /**
     * Ob der Spieler genau zum Wesen hinsieht: Blickrichtung zur Koerpermitte, freie Sicht. Je naeher, desto groesser der
     * Winkel, der noch zaehlt (wie beim Enderman, nur grosszuegiger).
     */
    public static boolean angesehen(final Player spieler, final Entity wesen, final float teil)
    {
        final Vec3 auge = spieler.getEyePosition(teil);
        final Vec3 mitte = wesen.getPosition(teil).add(0, wesen.getBbHeight() * 0.6, 0);
        final Vec3 zu = mitte.subtract(auge);
        final double abstand = zu.length();
        if (abstand > SICHT_WEITE || abstand < 1.0E-3)
        {
            return abstand < 1.0E-3;
        }
        final double genau = Math.max(0.9, 1.0 - 0.12 / abstand);
        return spieler.getViewVector(teil).dot(zu.normalize()) > genau && spieler.hasLineOfSight(wesen);
    }

    /** Fuer die Darstellung: Leuchten (Fluesterstaub) macht ihn immer sichtbar, Zuschauer sehen ihn auch. */
    public static boolean sichtbarFuer(final Player spieler, final Fluesterer wesen, final float teil)
    {
        return spieler == null || spieler.isSpectator() || wesen.isCurrentlyGlowing() || angesehen(spieler, wesen, teil);
    }

    private boolean vomZielAngesehen()
    {
        return getTarget() instanceof Player p && angesehen(p, this, 1f);
    }

    /** Ob er im Ruecken des Ziels steht (hinter der Linie quer zu dessen Blick). */
    private boolean imRuecken(final LivingEntity ziel)
    {
        return ziel.getViewVector(1f).multiply(1, 0, 1).dot(position().subtract(ziel.position())) <= 0;
    }

    /** Wohin er schleicht: hinter das Ziel. Steht er vor ihm, erst an seiner Seite vorbei statt geradewegs hindurch. */
    private Vec3 schleichPunkt(final LivingEntity ziel)
    {
        final Vec3 flach = ziel.getViewVector(1f).multiply(1, 0, 1);
        if (flach.lengthSqr() < 1.0E-4)
        {
            return ziel.position();
        }
        final Vec3 blick = flach.normalize();
        if (imRuecken(ziel))
        {
            return ziel.position().subtract(blick.scale(1.5));
        }
        final Vec3 quer = new Vec3(-blick.z, 0, blick.x);
        final double seite = quer.dot(position().subtract(ziel.position())) < 0 ? -2 : 2;
        return ziel.position().add(quer.scale(seite)).subtract(blick);
    }

    /**
     * Fluestern: Schaden und Uebelkeit, nur von hinten.
     */
    public boolean fluestern(final LivingEntity ziel)
    {
        fluesterPause = FLUESTER_PAUSE;
        triggerAnim("ausloeser", "fluestern");
        level().playSound(null, ziel.blockPosition(), FremdeSounds.FLUESTERER_FLUESTERN.get(), SoundSource.HOSTILE, 1f,
                0.8f + getRandom().nextFloat() * 0.4f);
        final boolean getroffen = doHurtTarget(ziel);
        if (getroffen)
        {
            ziel.addEffect(new MobEffectInstance(MobEffects.CONFUSION, UEBELKEIT_TICKS, 0), this);
        }
        return getroffen;
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (level().isClientSide())
        {
            return;
        }
        if (fluesterPause > 0)
        {
            fluesterPause--;
        }
        // Tageslicht unter freiem Himmel: verblasst ohne Beute
        if (tickCount % 20 == 0 && level().isDay() && !level().isRaining() && level().canSeeSky(blockPosition()) && !isPersistenceRequired()
                && level().getBrightness(net.minecraft.world.level.LightLayer.SKY, blockPosition()) >= 12)
        {
            verblassen((ServerLevel) level());
        }
    }

    public void verblassen(final ServerLevel level)
    {
        level.sendParticles(ParticleTypes.SMOKE, getX(), getY() + 1, getZ(), 20, 0.3, 0.6, 0.3, 0.02);
        level.playSound(null, blockPosition(), FremdeSounds.FLUESTERER_RUF.get(), SoundSource.HOSTILE, 0.6f, 0.6f);
        discard();
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return FremdeSounds.FLUESTERER_RUF.get();
    }

    @Override
    protected float getSoundVolume()
    {
        return 0.6f;
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.FLUESTERER_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.FLUESTERER_TOD.get();
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new Bewegung<>(this,
                state -> state.setAndContinue(state.isMoving() ? DefaultAnimations.WALK : DefaultAnimations.IDLE)));
        controllers.add(Animationen.ausloeser(this, "fluestern", FLUESTERN));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache()
    {
        return cache;
    }

    /**
     * Sieht das Ziel ihn an, weicht er zurueck und bleibt dabei stehen, wenn er keinen Weg findet.
     */
    private class BlickScheuenGoal extends Goal
    {
        private int neu;

        BlickScheuenGoal()
        {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse()
        {
            return vomZielAngesehen();
        }

        @Override
        public void start()
        {
            neu = 10;
            zurueckweichen();
        }

        @Override
        public void tick()
        {
            // Immer noch angesehen: weiter weg
            if (--neu <= 0 && getNavigation().isDone())
            {
                neu = 10;
                zurueckweichen();
            }
        }

        private void zurueckweichen()
        {
            final LivingEntity ziel = getTarget();
            final Vec3 weg = ziel == null ? null : DefaultRandomPos.getPosAway(Fluesterer.this, 8, 4, ziel.position());
            if (weg != null)
            {
                getNavigation().moveTo(weg.x, weg.y, weg.z, 1.3);
            }
            else
            {
                getNavigation().stop();
            }
        }

        @Override
        public boolean canContinueToUse()
        {
            return vomZielAngesehen();
        }

        @Override
        public void stop()
        {
            getNavigation().stop();
        }
    }

    /**
     * Ungesehen hinter das Ziel schleichen und fluestern.
     */
    private class AnschleichenGoal extends Goal
    {
        private int neu;

        AnschleichenGoal()
        {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse()
        {
            return getTarget() != null && getTarget().isAlive() && !vomZielAngesehen();
        }

        @Override
        public void tick()
        {
            final LivingEntity ziel = getTarget();
            if (ziel == null)
            {
                return;
            }
            getLookControl().setLookAt(ziel, 30f, 30f);
            final double abstand = distanceTo(ziel);
            if (abstand <= FLUESTER_ABSTAND && imRuecken(ziel) && getSensing().hasLineOfSight(ziel))
            {
                getNavigation().stop();
                if (fluesterPause <= 0)
                {
                    fluestern(ziel);
                }
                return;
            }
            if (--neu <= 0)
            {
                neu = 10;
                final Vec3 punkt = schleichPunkt(ziel);
                // Genau bis zum Punkt: Sonst gilt der Weg schon einen Block davor als fertig, und er bleibt neben dem Ziel stehen
                getNavigation().moveTo(punkt.x, punkt.y, punkt.z, 0, abstand > 8 ? 1.2 : 0.9);
            }
        }
    }
}
