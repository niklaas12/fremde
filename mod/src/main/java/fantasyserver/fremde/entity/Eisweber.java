package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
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
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Eisweber (Das Unbekannte, feindlich, Spinnentiere). Eine Frostspinne, die Eisnetze verschiesst.
 * <ul>
 *     <li>Steht das Ziel {@link #NETZ_MIN} bis {@link #NETZ_MAX} Bloecke entfernt in Sichtlinie, schiesst er alle
 *     {@link #NETZ_PAUSE} Ticks ein Netz ({@link EisnetzGeschoss}). Ein Treffer fesselt das Ziel in einem {@link Eisnetz}.
 *     Vorher schwingt er {@link #NETZ_AUSHOLEN} Ticks lang den Hinterleib nach vorn und steht solange.</li>
 *     <li>Gefesselte schiesst er nicht noch einmal an, er beisst sie: {@link #BISS_LANGSAM_TICKS} Ticks Langsamkeit.</li>
 *     <li>Er klettert an Waenden wie eine Spinne, friert nicht und laeuft ueber Pulverschnee.</li>
 *     <li>Drops: Frostseide, Faeden.</li>
 * </ul>
 */
public class Eisweber extends Monster implements GeoEntity, FremdWesen
{
    public static final double NETZ_MIN = 3;
    public static final double NETZ_MAX = 16;
    public static final int NETZ_PAUSE = 100;
    /** Bis der Hinterleib nach vorn schnellt (attack.netz bei 0,4 s, dazu 2 Ticks Uebergang). Startwert. */
    public static final int NETZ_AUSHOLEN = 10;
    public static final int BISS_LANGSAM_TICKS = 60;
    private static final RawAnimation SPINNEN = RawAnimation.begin().thenPlay("attack.netz");
    private static final EntityDataAccessor<Boolean> KLETTERT = SynchedEntityData.defineId(Eisweber.class, EntityDataSerializers.BOOLEAN);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int netzPause = 40;
    private int holtAus;

    public Eisweber(final EntityType<? extends Eisweber> type, final Level level)
    {
        super(type, level);
        xpReward = 10;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 30).add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 6).add(Attributes.ARMOR, 4).add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(KLETTERT, false);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1, true));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    // ---------------------------------------------------------------- Klettern (wie die Spinne)

    @Override
    protected PathNavigation createNavigation(final Level level)
    {
        return new WallClimberNavigation(this, level);
    }

    @Override
    public void tick()
    {
        super.tick();
        if (!level().isClientSide())
        {
            entityData.set(KLETTERT, horizontalCollision);
        }
    }

    @Override
    public boolean onClimbable()
    {
        return entityData.get(KLETTERT);
    }

    @Override
    public void makeStuckInBlock(final BlockState block, final net.minecraft.world.phys.Vec3 faktor)
    {
        // Spinnweben halten ihn nicht auf
        if (!block.is(net.minecraft.world.level.block.Blocks.COBWEB))
        {
            super.makeStuckInBlock(block, faktor);
        }
    }

    @Override
    public boolean canFreeze()
    {
        return false;
    }

    // ---------------------------------------------------------------- Netze

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        if (netzPause > 0)
        {
            netzPause--;
        }
        final LivingEntity ziel = getTarget();
        if (holtAus > 0)
        {
            getNavigation().stop();
            if (ziel != null && ziel.isAlive())
            {
                getLookControl().setLookAt(ziel, 30f, 30f);
            }
            if (--holtAus == 0 && ziel != null && ziel.isAlive())
            {
                schiessen(ziel);
            }
            return;
        }
        if (ziel != null && ziel.isAlive() && netzPause <= 0 && !Eisnetz.gefesselt(ziel))
        {
            final double abstand = distanceTo(ziel);
            if (abstand >= NETZ_MIN && abstand <= NETZ_MAX && hasLineOfSight(ziel))
            {
                netzPause = NETZ_PAUSE;
                holtAus = NETZ_AUSHOLEN;
                triggerAnim("ausloeser", "netz");
            }
        }
    }

    public boolean holtAus()
    {
        return holtAus > 0;
    }

    @Override
    public boolean isWithinMeleeAttackRange(final LivingEntity ziel)
    {
        return holtAus <= 0 && super.isWithinMeleeAttackRange(ziel);
    }

    /**
     * Schiesst ein Eisnetz auf das Ziel.
     *
     * @return das Geschoss
     */
    public EisnetzGeschoss schiessen(final LivingEntity ziel)
    {
        final EisnetzGeschoss netz = new EisnetzGeschoss(level(), this);
        netz.setPos(getX(), getY() + getBbHeight() * 0.6, getZ());
        final double dx = ziel.getX() - getX();
        final double dz = ziel.getZ() - getZ();
        final double dy = ziel.getY(0.4) - netz.getY();
        final double weit = Math.sqrt(dx * dx + dz * dz);
        netz.shoot(dx, dy + weit * 0.1, dz, 1.3f, 2f);
        level().addFreshEntity(netz);
        level().playSound(null, blockPosition(), FremdeSounds.EISWEBER_NETZ.get(), SoundSource.HOSTILE, 1f, 0.8f);
        return netz;
    }

    public int netzPause()
    {
        return netzPause;
    }

    @Override
    public boolean doHurtTarget(final Entity ziel)
    {
        final boolean getroffen = super.doHurtTarget(ziel);
        if (getroffen && ziel instanceof LivingEntity l)
        {
            l.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, BISS_LANGSAM_TICKS, 1), this);
        }
        return getroffen;
    }

    @Override
    protected void playStepSound(final BlockPos pos, final BlockState block)
    {
        playSound(FremdeSounds.EISWEBER_SCHRITT.get(), 0.4f, 1f);
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return FremdeSounds.EISWEBER_RUF.get();
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.EISWEBER_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.EISWEBER_TOD.get();
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        Animationen.laufenUndAngriff(this, controllers, DefaultAnimations.ATTACK_BITE);
        controllers.add(Animationen.ausloeser(this, "netz", SPINNEN));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache()
    {
        return cache;
    }
}
