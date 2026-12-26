package fantasyserver.fremde.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.constant.DefaultAnimations;

/**
 * Hoehlenaal (Schlinger, feindlich, nur in Hoehlenseen: Ort "hoehlensee", docs/fremde/02-wesen.md).
 * <ul>
 *     <li>Blind: Er sieht nichts, spuert aber Bewegung im Wasser. Ziel wird nur, wer sich im Umkreis von {@link #SPUER_WEITE}
 *     Bloecken im Wasser bewegt. Wer schleicht oder stillhaelt, bleibt unbemerkt.</li>
 *     <li>Haelt das Ziel {@link #VERLIEREN_TICKS} Ticks still, verliert er es wieder.</li>
 *     <li>Biss alle {@link #BISS_ABKLINGEN} Ticks.</li>
 * </ul>
 */
public class Hoehlenaal extends Schwimmwesen implements Enemy
{
    public static final double SPUER_WEITE = 8;
    public static final double BEWEGUNG = 0.02;
    public static final int VERLIEREN_TICKS = 40;
    public static final int BISS_ABKLINGEN = 25;
    private int bissAbklingen;
    private int sattBis;
    private int still;

    public Hoehlenaal(final EntityType<? extends Hoehlenaal> type, final Level level)
    {
        super(type, level);
        xpReward = 6;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 16).add(Attributes.MOVEMENT_SPEED, 1.2)
                .add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.FOLLOW_RANGE, 16);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(4, new RandomSwimmingGoal(this, 0.8, 20)
        {
            @Override
            public boolean canUse()
            {
                return getTarget() == null && super.canUse();
            }
        });
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
    }

    @Override
    public boolean shouldDespawnInPeaceful()
    {
        return true;
    }

    /** Bewegt sich das Wesen so, dass er es spuert? Schleichende Spieler nie. */
    public static boolean spuerbar(final LivingEntity e)
    {
        if (!beute(e) || e instanceof Player p && p.isShiftKeyDown())
        {
            return false;
        }
        // Spieler steuert ihr Client: Auf dem Server steht ihr Schwimmen nicht in getDeltaMovement, sondern nur in getKnownMovement
        return bewegt(e.getDeltaMovement()) || bewegt(e.getKnownMovement()) || e.swinging;
    }

    private static boolean bewegt(final Vec3 v)
    {
        return v.horizontalDistance() > BEWEGUNG || Math.abs(v.y) > BEWEGUNG * 4;
    }

    /** Sucht ein Ziel, das sich in der Naehe bewegt. */
    public LivingEntity spueren()
    {
        final LivingEntity ziel = level().getNearestEntity(LivingEntity.class, net.minecraft.world.entity.ai.targeting.TargetingConditions.forCombat().ignoreLineOfSight()
                .selector(e -> spuerbar(e) && (e instanceof Player || tickCount >= sattBis)), this, getX(), getY(), getZ(), getBoundingBox().inflate(SPUER_WEITE));
        if (ziel != null)
        {
            setTarget(ziel);
            still = 0;
        }
        return ziel;
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        if (bissAbklingen > 0)
        {
            bissAbklingen--;
        }
        final LivingEntity ziel = getTarget();
        if (ziel == null || !beute(ziel) || distanceToSqr(ziel) > SPUER_WEITE * SPUER_WEITE * 4)
        {
            if (ziel != null)
            {
                setTarget(null);
                getNavigation().stop();
            }
            if (tickCount % 10 == 0)
            {
                spueren();
            }
            return;
        }
        still = spuerbar(ziel) ? 0 : still + 1;
        if (still > VERLIEREN_TICKS)
        {
            setTarget(null);
            getNavigation().stop();
            return;
        }
        hinterher(ziel, 1.5);
        if (distanceToSqr(ziel) < 2.6 && bissAbklingen <= 0)
        {
            beissen(ziel);
            if (!ziel.isAlive() && !(ziel instanceof Player))
            {
                sattBis = tickCount + Riffschlinger.SATT;
            }
        }
    }

    /** Beisst zu, wenn die Abklingzeit vorbei ist. */
    public boolean beissen(final LivingEntity ziel)
    {
        if (bissAbklingen > 0)
        {
            return false;
        }
        bissAbklingen = BISS_ABKLINGEN;
        swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        return doHurtTarget(ziel);
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putInt("Biss", bissAbklingen);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        bissAbklingen = tag.getInt("Biss");
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar c)
    {
        super.registerControllers(c);
        c.add(Animationen.angriff(this, DefaultAnimations.ATTACK_BITE));
    }
}
