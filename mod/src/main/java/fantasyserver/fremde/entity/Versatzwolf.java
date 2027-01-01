package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeSounds;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Versatzwolf (Die Stille, feindlich, Rudel, Versetzte Tiere): Man sieht ihn einen Schritt neben der Stelle, an der er steht. Schatten, Funken und
 * Treffer stimmen ({@link #versatz} zeichnet nur der Client). Nach einem Treffer rueckt sein Bild fuer {@link #WAHR} Ticks zurecht.
 * <p>
 * Das Rudel kreist um den Gejagten, und immer nur einer springt.
 */
public class Versatzwolf extends Monster implements GeoEntity, FremdWesen
{
    /** So weit daneben steht sein Bild (Bloecke). */
    public static final double DANEBEN = 1.2;
    public static final int WAHR = 40;
    public static final int AUSHOLEN = 7;
    public static final double SPRUNG_WEIT = 6;
    public static final double REICHT = 1.9;
    private static final int SATZ = 19;
    private static final double RUDEL = 16;
    private static final double KREIS = 5;
    private static final RawAnimation SPRINGT = RawAnimation.begin().thenPlay("attack.satz");
    private static final EntityDataAccessor<Boolean> STIMMT = SynchedEntityData.defineId(Versatzwolf.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> LINKS = SynchedEntityData.defineId(Versatzwolf.class, EntityDataSerializers.BOOLEAN);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int wahr;
    private int pause = 20;
    private boolean springt;
    /** Nur auf dem Client: 0 = am rechten Ort, 1 oder -1 = ganz daneben. */
    private float versatz;
    private float versatzVorher;

    public Versatzwolf(final EntityType<? extends Versatzwolf> type, final Level level)
    {
        super(type, level);
        entityData.set(LINKS, random.nextBoolean());
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 24).add(Attributes.MOVEMENT_SPEED, 0.32).add(Attributes.ATTACK_DAMAGE, 6)
                .add(Attributes.FOLLOW_RANGE, 28).add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.SAFE_FALL_DISTANCE, 6);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(STIMMT, false);
        builder.define(LINKS, false);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new Satz());
        goalSelector.addGoal(2, new Kreisen());
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 12));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    // ---------------------------------------------------------------- Daneben

    /** Steht sein Bild gerade dort, wo er ist? */
    public boolean stimmt()
    {
        return entityData.get(STIMMT);
    }

    /** -1 bis 1, mal {@link #DANEBEN} Bloecke quer zum Blick des Betrachters. */
    public float versatz(final float teil)
    {
        return Mth.lerp(teil, versatzVorher, versatz);
    }

    @Override
    public void tick()
    {
        super.tick();
        if (level().isClientSide())
        {
            versatzVorher = versatz;
            final float ziel = stimmt() || !isAlive() ? 0 : entityData.get(LINKS) ? -1 : 1;
            versatz += (ziel - versatz) * (ziel == 0 ? 0.6f : 0.15f);
            if (tickCount % 3 == 0 && isAlive())
            {
                // Wo er wirklich steht, rieseln Funken: auch ohne Schatten zu sehen
                level().addParticle(ParticleTypes.REVERSE_PORTAL, getRandomX(0.6), getY() + 0.1, getRandomZ(0.6), 0, 0.01, 0);
            }
        }
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        pause = Math.max(0, pause - 1);
        if (wahr > 0 && --wahr == 0)
        {
            entityData.set(LINKS, random.nextBoolean());
            entityData.set(STIMMT, false);
        }
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean getroffen = super.hurt(quelle, menge);
        if (getroffen && !level().isClientSide())
        {
            if (wahr == 0)
            {
                playSound(FremdeSounds.stimme(this, "wahr"), 1f, 1f);
            }
            wahr = WAHR;
            entityData.set(STIMMT, true);
        }
        return getroffen;
    }

    // ---------------------------------------------------------------- Jagd

    private List<Versatzwolf> rudel()
    {
        return level().getEntitiesOfClass(Versatzwolf.class, getBoundingBox().inflate(RUDEL, 8, RUDEL), Versatzwolf::isAlive);
    }

    public boolean springt()
    {
        return springt;
    }

    /** Traegt der Boden dort? Er springt niemandem in die Leere nach. */
    private boolean fest(final Vec3 wo)
    {
        for (int y = 0; y >= -3; y--)
        {
            final BlockPos p = BlockPos.containing(wo.x, wo.y + y - 0.1, wo.z);
            if (!level().getBlockState(p).getCollisionShape(level(), p).isEmpty())
            {
                return true;
            }
        }
        return false;
    }

    /** Duckt sich, springt und beisst. Waehrenddessen kreisen die anderen. */
    private final class Satz extends Goal
    {
        private int tick;
        private boolean getroffen;

        Satz()
        {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse()
        {
            final LivingEntity ziel = getTarget();
            return ziel != null && pause == 0 && onGround() && distanceToSqr(ziel) < SPRUNG_WEIT * SPRUNG_WEIT && Math.abs(ziel.getY() - getY()) < 2.5 && hasLineOfSight(ziel)
                    && rudel().stream().noneMatch(Versatzwolf::springt) && fest(ziel.position().lerp(position(), 0.5)) && fest(ziel.position());
        }

        @Override
        public boolean canContinueToUse()
        {
            return tick < SATZ && getTarget() != null;
        }

        @Override
        public boolean requiresUpdateEveryTick()
        {
            return true;
        }

        @Override
        public void start()
        {
            tick = 0;
            getroffen = false;
            springt = true;
            getNavigation().stop();
            triggerAnim("ausloeser", "satz");
        }

        @Override
        public void stop()
        {
            springt = false;
            pause = 30 + random.nextInt(25);
        }

        @Override
        public void tick()
        {
            final LivingEntity ziel = getTarget();
            tick++;
            if (ziel == null)
            {
                return;
            }
            if (tick <= AUSHOLEN)
            {
                getLookControl().setLookAt(ziel, 60, 60);
                final float w = (float) (Mth.atan2(ziel.getZ() - getZ(), ziel.getX() - getX()) * Mth.RAD_TO_DEG) - 90f;
                setYRot(Mth.approachDegrees(getYRot(), w, 30));
                yBodyRot = getYRot();
                if (tick == AUSHOLEN)
                {
                    final Vec3 hin = ziel.position().subtract(position()).multiply(1, 0, 1);
                    final Vec3 v = hin.normalize().scale(Mth.clamp((hin.length() - 0.9) / 5.3, 0, 1));
                    setDeltaMovement(v.x, 0.3, v.z);
                    playSound(FremdeSounds.stimme(Versatzwolf.this, "satz"), 1f, 1f);
                }
            }
            else if (!getroffen && tick <= AUSHOLEN + 7 && distanceTo(ziel) < REICHT)
            {
                getroffen = true;
                doHurtTarget(ziel);
            }
        }
    }

    /** Laeuft heran und dann im Kreis um den Gejagten, bis er an der Reihe ist. */
    private final class Kreisen extends Goal
    {
        private int richtung = 1;
        private int neuerWeg;

        Kreisen()
        {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse()
        {
            return getTarget() != null;
        }

        @Override
        public boolean requiresUpdateEveryTick()
        {
            return true;
        }

        @Override
        public void start()
        {
            richtung = random.nextBoolean() ? 1 : -1;
            neuerWeg = 0;
        }

        @Override
        public void tick()
        {
            final LivingEntity ziel = getTarget();
            if (ziel == null)
            {
                return;
            }
            getLookControl().setLookAt(ziel, 30, 30);
            if (--neuerWeg > 0)
            {
                return;
            }
            neuerWeg = 6;
            if (distanceToSqr(ziel) > (KREIS + 3) * (KREIS + 3))
            {
                getNavigation().moveTo(ziel, 1.25);
                return;
            }
            final double winkel = Math.atan2(getZ() - ziel.getZ(), getX() - ziel.getX()) + 0.6 * richtung;
            final Vec3 wo = ziel.position().add(Math.cos(winkel) * KREIS, 0, Math.sin(winkel) * KREIS);
            if (!fest(wo) || !getNavigation().moveTo(wo.x, wo.y, wo.z, 1.0))
            {
                richtung = -richtung;
            }
        }

        @Override
        public void stop()
        {
            getNavigation().stop();
        }
    }

    // ---------------------------------------------------------------- Klang und Bild

    @Override
    protected void playStepSound(final BlockPos pos, final BlockState block)
    {
        playSound(SoundEvents.WOLF_STEP, 0.15f, 0.8f);
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return FremdeSounds.stimme(this, "ambient");
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.stimme(this, "hurt");
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.stimme(this, "death");
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new Bewegung<>(this, state -> state.setAndContinue(!state.isMoving() ? DefaultAnimations.IDLE
                : walkAnimation.speed() > 0.8f ? DefaultAnimations.RUN : DefaultAnimations.WALK)));
        controllers.add(Animationen.ausloeser(this, "satz", SPRINGT));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache()
    {
        return cache;
    }
}
