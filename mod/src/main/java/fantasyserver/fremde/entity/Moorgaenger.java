package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.AmphibiousPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.EnumSet;
import java.util.UUID;

/**
 * Moorgaenger (Wildnis, feindlich, Lurche). Ein grosser Schwanzlurch, der untergetaucht im Sumpfwasser lauert.
 * <ul>
 *     <li>Kommt ein Spieler auf {@link #LAUER_RADIUS} Bloecke heran, schnellt er hervor.</li>
 *     <li>Trifft sein Biss, packt er zu und zieht den Spieler {@link #GRIFF_DAUER} Ticks lang zu sich ins Wasser und
 *     nach unten. Wer ihn trifft, kommt frei. Danach packt er {@link #GRIFF_ABKLINGEN} Ticks lang nicht mehr zu.</li>
 * </ul>
 */
public class Moorgaenger extends Monster implements GeoEntity, FremdWesen
{
    public static final double LAUER_RADIUS = 4.0;
    public static final int RUHE_BIS_LAUERN = 100;
    public static final int GRIFF_DAUER = 60;
    public static final int GRIFF_ABKLINGEN = 160;
    private static final EntityDataAccessor<Boolean> LAUERT = SynchedEntityData.defineId(Moorgaenger.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation LAUERN = RawAnimation.begin().thenLoop("misc.lauern");
    private static final RawAnimation PACKEN = RawAnimation.begin().thenPlay("attack.packen");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private UUID gepackt;
    private int griff;
    private int griffAbklingen;
    private int ruhe;

    public Moorgaenger(final EntityType<? extends Moorgaenger> type, final Level level)
    {
        super(type, level);
        setPathfindingMalus(PathType.WATER, 0f);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 40).add(Attributes.MOVEMENT_SPEED, 0.18)
                .add(Attributes.ATTACK_DAMAGE, 6).add(Attributes.ARMOR, 4).add(Attributes.KNOCKBACK_RESISTANCE, 0.6)
                .add(Attributes.FOLLOW_RANGE, 16).add(Attributes.WATER_MOVEMENT_EFFICIENCY, 1.0);
    }

    @Override
    protected PathNavigation createNavigation(final Level level)
    {
        return new AmphibiousPathNavigation(this, level);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(LAUERT, false);
    }

    public boolean lauert()
    {
        return entityData.get(LAUERT);
    }

    @Override
    public boolean isPushedByFluid()
    {
        return false;
    }

    @Override
    protected void registerGoals()
    {
        // Kein FloatGoal: Er sinkt im Wasser zu Boden und lauert dort
        goalSelector.addGoal(1, new LauernGoal());
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.3, false));
        goalSelector.addGoal(5, new RandomStrollGoal(this, 0.6));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, p -> !lauert() && !Unkenkoenig.hof(level(), position())));
    }

    public void lauern()
    {
        if (lauert())
        {
            return;
        }
        entityData.set(LAUERT, true);
        getNavigation().stop();
        setTarget(null);
    }

    /**
     * Schnellt hervor und springt das Ziel an (falls vorhanden).
     */
    public void auftauchen(final LivingEntity ziel)
    {
        if (!lauert())
        {
            return;
        }
        entityData.set(LAUERT, false);
        ruhe = 0;
        if (level() instanceof ServerLevel sl)
        {
            sl.sendParticles(ParticleTypes.SPLASH, getX(), getY() + 0.8, getZ(), 30, 0.6, 0.3, 0.6, 0.2);
        }
        level().playSound(null, blockPosition(), FremdeSounds.MOORGAENGER_PACKEN.get(), SoundSource.HOSTILE, 1.0f, 1.2f);
        if (ziel != null)
        {
            setTarget(ziel);
            final Vec3 richtung = ziel.position().subtract(position()).normalize();
            setDeltaMovement(richtung.x * 0.7, 0.4, richtung.z * 0.7);
        }
    }

    /** Ob er gerade diesen Spieler gepackt haelt. */
    public boolean haelt(final Player spieler)
    {
        return gepackt != null && gepackt.equals(spieler.getUUID());
    }

    public void packen(final Player spieler)
    {
        gepackt = spieler.getUUID();
        griff = GRIFF_DAUER;
        triggerAnim("ausloeser", "packen");
        level().playSound(null, blockPosition(), FremdeSounds.MOORGAENGER_PACKEN.get(), SoundSource.HOSTILE, 1.2f, 0.8f);
    }

    public void loslassen()
    {
        if (gepackt != null)
        {
            griffAbklingen = GRIFF_ABKLINGEN;
        }
        gepackt = null;
        griff = 0;
    }

    /** Zieht den Gepackten zu sich und, im Wasser, nach unten. */
    private void ziehen(final Player spieler)
    {
        final Vec3 zu = position().subtract(spieler.position());
        final Vec3 zug = zu.horizontalDistance() > 0.8 ? new Vec3(zu.x, 0, zu.z).normalize().scale(0.12) : Vec3.ZERO;
        final double runter = spieler.isInWater() ? -0.06 : 0.0;
        spieler.setDeltaMovement(spieler.getDeltaMovement().multiply(0.5, 0.5, 0.5).add(zug.x, runter, zug.z));
        spieler.hurtMarked = true;
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (level().isClientSide())
        {
            return;
        }
        if (griffAbklingen > 0)
        {
            griffAbklingen--;
        }
        if (gepackt != null)
        {
            final Player p = level().getPlayerByUUID(gepackt);
            if (p == null || !p.isAlive() || p.isCreative() || p.isSpectator() || distanceToSqr(p) > 36 || --griff <= 0)
            {
                loslassen();
            }
            else
            {
                ziehen(p);
            }
        }
        if (lauert())
        {
            // true: Kreative zaehlen nicht, sonst verdecken sie einen Spieler, der weiter weg steht
            final Player nah = level().getNearestPlayer(getX(), getY(), getZ(), LAUER_RADIUS, true);
            if (nah != null && !Unkenkoenig.hof(level(), position()))
            {
                auftauchen(nah);
            }
            return;
        }
        if (getTarget() == null && isInWater())
        {
            if (++ruhe >= RUHE_BIS_LAUERN)
            {
                lauern();
            }
        }
        else
        {
            ruhe = 0;
        }
    }

    @Override
    public boolean doHurtTarget(final Entity ziel)
    {
        final boolean getroffen = super.doHurtTarget(ziel);
        if (getroffen && ziel instanceof Player p && gepackt == null && griffAbklingen <= 0)
        {
            packen(p);
        }
        return getroffen;
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean getroffen = super.hurt(quelle, menge);
        if (getroffen)
        {
            // Wer zurueckschlaegt, kommt frei
            if (gepackt != null && quelle.getEntity() != null && gepackt.equals(quelle.getEntity().getUUID()))
            {
                loslassen();
            }
            if (lauert())
            {
                auftauchen(quelle.getEntity() instanceof LivingEntity l && canAttack(l) ? l : null);
            }
        }
        return getroffen;
    }

    @Override
    public SpawnGroupData finalizeSpawn(final ServerLevelAccessor level, final DifficultyInstance schwierigkeit, final MobSpawnType grund,
                                        final SpawnGroupData daten)
    {
        final SpawnGroupData d = super.finalizeSpawn(level, schwierigkeit, grund, daten);
        // Spawnt im Wasser schon lauernd: ein Hinterhalt. isInWater() weiss das vor dem ersten Tick noch nicht
        if (grund != MobSpawnType.SPAWN_EGG && grund != MobSpawnType.COMMAND && level.getFluidState(blockPosition()).is(FluidTags.WATER))
        {
            entityData.set(LAUERT, true);
        }
        return d;
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Lauert", lauert());
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        entityData.set(LAUERT, tag.getBoolean("Lauert"));
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return lauert() ? null : FremdeSounds.MOORGAENGER_RUF.get();
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.MOORGAENGER_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.MOORGAENGER_TOD.get();
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar c)
    {
        c.add(new Bewegung<>(this, state -> {
            if (lauert())
            {
                return state.setAndContinue(LAUERN);
            }
            if (isInWater())
            {
                return state.setAndContinue(state.isMoving() ? DefaultAnimations.SWIM : DefaultAnimations.IDLE);
            }
            return state.setAndContinue(state.isMoving() ? DefaultAnimations.WALK : DefaultAnimations.IDLE);
        }));
        c.add(Animationen.angriff(this, DefaultAnimations.ATTACK_BITE));
        c.add(Animationen.ausloeser(this, "packen", PACKEN));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache()
    {
        return cache;
    }

    /**
     * Haelt ihn lauernd still: keine Bewegung, kein Umsehen.
     */
    private class LauernGoal extends Goal
    {
        LauernGoal()
        {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse()
        {
            return lauert();
        }

        @Override
        public void start()
        {
            getNavigation().stop();
        }
    }
}
