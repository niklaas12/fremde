package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.SmoothSwimmingLookControl;
import net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Glimmaal (Tiefe Fremde, passiv, Schlinger, docs/fremde/05-systematik.md). Ein leuchtender Aal der Tiefsee, nur nachts.
 * <ul>
 *     <li>Scheu: weicht Spielern aus.</li>
 *     <li>Erschreckt (getroffen oder beruehrt) gibt er einen leichten Stromschlag ab: {@link #SCHLAG_SCHADEN} Schaden und
 *     kurz Langsamkeit fuer alle im Wasser in {@link #SCHLAG_RADIUS} Bloecken. Wesen der Fremde trifft er nicht.
 *     Danach braucht er {@link #SCHLAG_ABKLINGEN} Ticks, bis er wieder schlagen kann.</li>
 *     <li>Drops: Glimmhaut, ein Licht in der Hand, das auch unter Wasser leuchtet (mit LambDynamicLights).</li>
 * </ul>
 */
public class Glimmaal extends WaterAnimal implements GeoEntity, FremdWesen
{
    public static final double SCHLAG_RADIUS = 3.0;
    public static final float SCHLAG_SCHADEN = 3f;
    public static final int SCHLAG_ABKLINGEN = 100;
    public static final int LAEHMUNG = 60;
    private static final RawAnimation SCHLAG = RawAnimation.begin().thenPlay("attack.schlag");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int abklingen;

    public Glimmaal(final EntityType<? extends Glimmaal> type, final Level level)
    {
        super(type, level);
        moveControl = new SmoothSwimmingMoveControl(this, 85, 10, 0.02f, 0.1f, true);
        lookControl = new SmoothSwimmingLookControl(this, 10);
        xpReward = 3;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 10).add(Attributes.MOVEMENT_SPEED, 1.2);
    }

    @Override
    protected PathNavigation createNavigation(final Level level)
    {
        return new WaterBoundPathNavigation(this, level);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(2, new AvoidEntityGoal<>(this, Player.class, 6f, 1.4, 1.8,
                p -> p instanceof Player s && !s.isCreative() && !s.isSpectator()));
        goalSelector.addGoal(4, new RandomSwimmingGoal(this, 1.0, 10));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
    }

    @Override
    public void travel(final Vec3 eingabe)
    {
        if (isControlledByLocalInstance() && isInWater())
        {
            // SmoothSwimmingMoveControl hebt jeden Tick um 0.005 an: ausgleichen, sonst treibt das Wesen in Ruhe zur Oberflaeche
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
        if (abklingen > 0)
        {
            abklingen--;
        }
        else if (!level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.3), this::trifft).isEmpty())
        {
            // Beruehrt: erschrickt
            schlagen();
        }
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean getroffen = super.hurt(quelle, menge);
        if (getroffen && !level().isClientSide() && isAlive())
        {
            schlagen();
        }
        return getroffen;
    }

    /**
     * Stromschlag: trifft alle im Wasser in {@link #SCHLAG_RADIUS} Bloecken (keine Wesen der Fremde, keine Spieler im
     * Kreativmodus). Nicht waehrend der Abklingzeit.
     *
     * @return Anzahl getroffener
     */
    public int schlagen()
    {
        if (abklingen > 0)
        {
            return 0;
        }
        abklingen = SCHLAG_ABKLINGEN;
        triggerAnim("ausloeser", "schlag");
        level().playSound(null, blockPosition(), FremdeSounds.GLIMMAAL_SCHLAG.get(), SoundSource.NEUTRAL, 1.0f, 1f);
        if (level() instanceof ServerLevel sl)
        {
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY() + 0.2, getZ(), 30, SCHLAG_RADIUS / 2, 0.6, SCHLAG_RADIUS / 2, 0.1);
        }
        int n = 0;
        for (final LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(SCHLAG_RADIUS), this::trifft))
        {
            if (e.distanceToSqr(this) <= SCHLAG_RADIUS * SCHLAG_RADIUS && e.hurt(damageSources().mobAttack(this), SCHLAG_SCHADEN))
            {
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, LAEHMUNG, 1), this);
                n++;
            }
        }
        return n;
    }

    private boolean trifft(final LivingEntity e)
    {
        if (e == this || e instanceof FremdWesen || !e.isAlive() || !e.isInWater())
        {
            return false;
        }
        return !(e instanceof Player p) || !p.isCreative() && !p.isSpectator();
    }

    /** Fuer den Test: verbleibende Abklingzeit des Schlags. */
    public int abklingen()
    {
        return abklingen;
    }

    // ---------------------------------------------------------------- Sounds und Animation

    @Override
    protected SoundEvent getAmbientSound()
    {
        return FremdeSounds.GLIMMAAL_RUF.get();
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.GLIMMAAL_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.GLIMMAAL_TOD.get();
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar c)
    {
        c.add(Animationen.schwimmenLaufen(this));
        c.add(Animationen.ausloeser(this, "schlag", SCHLAG));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache()
    {
        return cache;
    }
}
