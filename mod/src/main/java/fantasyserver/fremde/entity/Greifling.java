package fantasyserver.fremde.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

/**
 * Greifling (Tiefe Glut, feindlich, Hoellenwerk): eine Hand, die auf den Fingern laeuft.
 * <ul>
 *     <li>Baeumt sich {@link #AUSHOLEN} Ticks auf und greift zu. Wer dann weiter als {@link #GRIFF} Bloecke weg ist, den verfehlt sie.</li>
 *     <li>Hat sie jemanden, drueckt sie eine Sekunde und wirft ihn dann fort. Ein Treffer ab {@link #LOSLASSEN} Schaden, und sie laesst vorher los.</li>
 * </ul>
 */
public class Greifling extends Hoellenwerk
{
    public static final double GRIFF = 2.8;
    /** Zugriff der Animation attack.packen bei 0,55 s, Wurf bei 1,56 s. */
    public static final int AUSHOLEN = 11;
    public static final int WURF = 31;
    private static final int ENDE = 40;
    public static final int PAUSE = 50;
    public static final float LOSLASSEN = 5;
    private static final float DRUCK = 2;
    private static final RawAnimation PACKEN = RawAnimation.begin().thenPlay("attack.packen");

    private int greift;
    private int pause;
    private LivingEntity opfer;

    public Greifling(final EntityType<? extends Greifling> type, final Level level)
    {
        super(type, level);
        xpReward = 15;
        setPathfindingMalus(PathType.LAVA, -1);
        setPathfindingMalus(PathType.DANGER_FIRE, 0);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 52).add(Attributes.ARMOR, 8).add(Attributes.ATTACK_DAMAGE, 8)
                .add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.KNOCKBACK_RESISTANCE, 0.5).add(Attributes.FOLLOW_RANGE, 22).add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override
    protected void registerGoals()
    {
        super.registerGoals();
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1, true)
        {
            @Override
            protected void checkAndPerformAttack(final LivingEntity ziel)
            {
                if (greift == 0 && pause == 0 && distanceTo(ziel) < GRIFF && getSensing().hasLineOfSight(ziel))
                {
                    holeAus();
                }
            }
        });
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    public boolean greift()
    {
        return greift > 0;
    }

    public LivingEntity opfer()
    {
        return opfer;
    }

    @Override
    public boolean isImmobile()
    {
        return super.isImmobile() || greift > 0;
    }

    public void holeAus()
    {
        greift = 1;
        opfer = null;
        getNavigation().stop();
        triggerAnim("ausloeser", "packen");
        laut("ausholen", 1.2f, 0.7f);
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (!(level() instanceof ServerLevel sl) || isNoAi() || !isAlive())
        {
            return;
        }
        pause = Math.max(0, pause - 1);
        if (greift == 0)
        {
            return;
        }
        greift++;
        if (greift <= AUSHOLEN)
        {
            if (getTarget() != null)
            {
                schaue(getTarget().position(), 14);
            }
            if (greift == AUSHOLEN)
            {
                packe(sl);
            }
        }
        else if (opfer != null && greift < WURF)
        {
            halte(sl);
        }
        else if (opfer != null)
        {
            wirf(sl);
        }
        if (greift >= ENDE)
        {
            greift = 0;
            pause = PAUSE;
        }
    }

    private Vec3 vorn()
    {
        return Vec3.directionFromRotation(0, getYRot());
    }

    private void packe(final ServerLevel sl)
    {
        final Vec3 vor = vorn();
        LivingEntity wer = null;
        for (final LivingEntity l : sl.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(GRIFF), this::trifft))
        {
            final Vec3 v = l.position().subtract(position()).multiply(1, 0, 1);
            if (distanceTo(l) <= GRIFF && (v.length() < 1 || v.normalize().dot(vor) > 0.3) && (wer == null || l.distanceToSqr(this) < wer.distanceToSqr(this)))
            {
                wer = l;
            }
        }
        if (wer != null && doHurtTarget(wer) && !(wer.getBbWidth() > 1.6f))
        {
            opfer = wer;
            laut("packen", 1.3f, 0.7f);
        }
        else
        {
            sl.sendParticles(ParticleTypes.POOF, getX() + vor.x * 1.6, getY() + 0.3, getZ() + vor.z * 1.6, 8, 0.4, 0.1, 0.4, 0.03);
        }
    }

    private void halte(final ServerLevel sl)
    {
        final Vec3 hand = position().add(vorn().scale(1.2)).add(0, 0.6, 0);
        final Vec3 hin = hand.subtract(opfer.position());
        if (!opfer.isAlive() || hin.length() > GRIFF + 2)
        {
            opfer = null;
            return;
        }
        opfer.setDeltaMovement(hin.length() > 0.6 ? hin.normalize().scale(0.5) : hin.scale(0.6));
        opfer.fallDistance = 0;
        opfer.hurtMarked = true;
        if (greift % 10 == 0)
        {
            // Sonst schuetzt ihn noch der Zugriff selbst
            opfer.invulnerableTime = 0;
            opfer.hurt(damageSources().mobAttack(this), DRUCK);
            sl.sendParticles(ParticleTypes.CRIT, opfer.getX(), opfer.getY() + 1, opfer.getZ(), 6, 0.3, 0.4, 0.3, 0.1);
        }
    }

    private void wirf(final ServerLevel sl)
    {
        final Vec3 v = vorn();
        opfer.setDeltaMovement(v.x * 0.95, 0.7, v.z * 0.95);
        opfer.hurtMarked = true;
        laut("werfen", 1.3f, 0.7f);
        sl.sendParticles(ParticleTypes.POOF, opfer.getX(), opfer.getY() + 0.5, opfer.getZ(), 10, 0.3, 0.3, 0.3, 0.05);
        opfer = null;
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean getroffen = super.hurt(quelle, menge);
        if (getroffen && opfer != null && menge >= LOSLASSEN)
        {
            opfer = null;
            greift = ENDE - 4;
            stopTriggeredAnim("ausloeser", "packen");
        }
        return getroffen;
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new Bewegung<>(this, state -> state.setAndContinue(state.isMoving() ? DefaultAnimations.WALK : DefaultAnimations.IDLE)));
        controllers.add(Animationen.ausloeser(this, "packen", PACKEN));
    }
}
