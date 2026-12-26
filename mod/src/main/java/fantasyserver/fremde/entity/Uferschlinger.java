package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.SmoothSwimmingLookControl;
import net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.EnumSet;

/**
 * Uferschlinger (Wildnis, feindlich, Schlinger). Ein Aal in Fluessen und an Straenden.
 * <ul>
 *     <li>Jagt nur, wer im Wasser ist oder im Boot sitzt. An Land ist man vor ihm sicher.</li>
 *     <li>Rammt Boote: Das Boot zerbricht und faellt als Gegenstand ins Wasser, der Inhalt einer Kiste ebenso.</li>
 *     <li>An Land erstickt er langsam wie ein Fisch.</li>
 * </ul>
 */
public class Uferschlinger extends WaterAnimal implements Enemy, GeoEntity, FremdWesen
{
    public static final int RAMM_ABKLINGEN = 40;
    /** Wie die Rammpause: Seit er seine Beute einholt, soll sie noch an Land kommen koennen. Startwert. */
    public static final int BISS_ABKLINGEN = 40;
    /** So oft (Ticks) sucht er den Weg zur Beute neu. */
    private static final int WEG_TAKT = 5;
    private static final RawAnimation BISS = RawAnimation.begin().thenPlay("attack.bite");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int rammAbklingen;
    private int bissAbklingen;

    public Uferschlinger(final EntityType<? extends Uferschlinger> type, final Level level)
    {
        super(type, level);
        moveControl = new SmoothSwimmingMoveControl(this, 85, 10, 0.02f, 0.1f, true);
        lookControl = new SmoothSwimmingLookControl(this, 10);
        xpReward = 5;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 24).add(Attributes.MOVEMENT_SPEED, 1.0)
                .add(Attributes.ATTACK_DAMAGE, 5).add(Attributes.FOLLOW_RANGE, 20);
    }

    @Override
    protected PathNavigation createNavigation(final Level level)
    {
        return new WaterBoundPathNavigation(this, level);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(1, new JagdGoal());
        goalSelector.addGoal(4, new RandomSwimmingGoal(this, 1.0, 10));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, Uferschlinger::beute));
    }

    /** Beute ist nur, wer im Wasser ist oder in einem Boot sitzt. */
    public static boolean beute(final LivingEntity e)
    {
        if (e instanceof Player p && (p.isCreative() || p.isSpectator()))
        {
            return false;
        }
        return e.isInWater() || e.getVehicle() instanceof Boat;
    }

    @Override
    public boolean shouldDespawnInPeaceful()
    {
        return true;
    }

    @Override
    public void travel(final Vec3 eingabe)
    {
        if (isControlledByLocalInstance() && isInWater())
        {
            // SmoothSwimmingMoveControl hebt jeden Tick um 0.005 an: ausgleichen, sonst treibt er bei der Jagd zur Oberflaeche
            setDeltaMovement(getDeltaMovement().add(0, -0.005, 0));
            moveRelative(getSpeed(), eingabe);
            move(MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(0.9));
            return;
        }
        super.travel(eingabe);
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (level().isClientSide())
        {
            return;
        }
        if (rammAbklingen > 0)
        {
            rammAbklingen--;
        }
        if (bissAbklingen > 0)
        {
            bissAbklingen--;
        }
        // Wer an Land geht, ist sicher. setTarget(null) reicht nicht: Das Ziel-Goal setzte ihn gleich wieder ein
        if (getTarget() != null && !beute(getTarget()))
        {
            Ziele.vergessen(this);
        }
    }

    /**
     * Rammt ein Boot: Es zerbricht und faellt als Gegenstand ins Wasser.
     *
     * @return ob gerammt wurde (nicht waehrend der Abklingzeit)
     */
    public boolean rammen(final Boat boot)
    {
        if (rammAbklingen > 0 || boot.isRemoved())
        {
            return false;
        }
        rammAbklingen = RAMM_ABKLINGEN;
        triggerAnim("ausloeser", "biss");
        level().playSound(null, boot.blockPosition(), FremdeSounds.UFERSCHLINGER_RAMMEN.get(), SoundSource.HOSTILE, 1.2f, 1f);
        return boot.hurt(damageSources().mobAttack(this), 5f);
    }

    /**
     * Schwimmt auf das Ziel zu, beisst Schwimmer und rammt Boote. Der Weg laeuft ueber die Wegfindung: Die Schwimmsteuerung bewegt sich
     * nur, solange ein Weg laeuft, eine blosse Zielposition beachtet sie nicht.
     */
    private final class JagdGoal extends Goal
    {
        private int wegPause;

        JagdGoal()
        {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse()
        {
            return getTarget() != null && getTarget().isAlive() && isInWater();
        }

        @Override
        public void start()
        {
            wegPause = 0;
        }

        @Override
        public void stop()
        {
            getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick()
        {
            return true;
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
            final Boat boot = ziel.getVehicle() instanceof Boat b ? b : null;
            final double zielY = boot != null ? boot.getY() - 0.3 : ziel.getY() + ziel.getBbHeight() * 0.3;
            if (--wegPause <= 0)
            {
                wegPause = WEG_TAKT;
                getNavigation().moveTo(ziel.getX(), zielY, ziel.getZ(), 0, 1.4);
            }
            final double reichweite = boot != null ? 2.5 : 1.6 + ziel.getBbWidth() / 2;
            final double abstand = boot != null ? distanceToSqr(boot) : distanceToSqr(ziel);
            if (abstand > reichweite * reichweite || !getSensing().hasLineOfSight(ziel))
            {
                return;
            }
            if (boot != null)
            {
                rammen(boot);
            }
            else if (bissAbklingen <= 0)
            {
                bissAbklingen = BISS_ABKLINGEN;
                triggerAnim("ausloeser", "biss");
                doHurtTarget(ziel);
            }
        }
    }

    // ---------------------------------------------------------------- Sounds und Animation

    @Override
    protected SoundEvent getAmbientSound()
    {
        return FremdeSounds.UFERSCHLINGER_RUF.get();
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.UFERSCHLINGER_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.UFERSCHLINGER_TOD.get();
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar c)
    {
        c.add(Animationen.schwimmenLaufen(this));
        c.add(Animationen.ausloeser(this, "biss", BISS));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache()
    {
        return cache;
    }
}
