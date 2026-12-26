package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.EnumSet;

/**
 * Sandlaeufer (Wildnis, feindlich, Spinnentiere). Skorpionartig mit Panzer, Scheren und Stachel.
 * <ul>
 *     <li>Ohne Ziel graebt er sich auf Sand und Terrakotta ein (nur optisch, keine Blockaenderung) und wartet.</li>
 *     <li>Kommt ein Spieler auf 5 Bloecke heran oder trifft ihn etwas, bricht er hervor und springt an.</li>
 *     <li>Jeder dritte Treffer ist ein Stich: kurz Gift.</li>
 * </ul>
 */
public class Sandlaeufer extends Monster implements GeoEntity, FremdWesen
{
    public static final double LAUER_RADIUS = 5.0;
    public static final int RUHE_BIS_EINGRABEN = 100;
    private static final EntityDataAccessor<Boolean> EINGEGRABEN = SynchedEntityData.defineId(Sandlaeufer.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation AUFTAUCHEN = RawAnimation.begin().thenPlay("misc.auftauchen");
    private static final RawAnimation EINGRABEN = RawAnimation.begin().thenLoop("misc.eingegraben");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int ruhe;
    private int treffer;

    public Sandlaeufer(final EntityType<? extends Sandlaeufer> type, final Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 22).add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 5).add(Attributes.ARMOR, 8).add(Attributes.FOLLOW_RANGE, 20);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(EINGEGRABEN, false);
    }

    public boolean eingegraben()
    {
        return entityData.get(EINGEGRABEN);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new LauernGoal());
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2, false));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        // Eingegraben nimmt er niemanden ins Ziel: Er bricht erst hervor, wenn jemand nahe kommt (lauern)
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, p -> !eingegraben()));
    }

    /** Ob er sich hier eingraben kann: auf Sand, rotem Sand oder Terrakotta. */
    public boolean grabbarerBoden()
    {
        final BlockState boden = level().getBlockState(blockPosition().below());
        return boden.is(BlockTags.SAND) || boden.is(BlockTags.TERRACOTTA);
    }

    public void eingraben()
    {
        if (eingegraben())
        {
            return;
        }
        entityData.set(EINGEGRABEN, true);
        getNavigation().stop();
        setTarget(null);
        staub();
    }

    /**
     * Bricht hervor und springt das Ziel an (falls vorhanden).
     */
    public void auftauchen(final LivingEntity ziel)
    {
        if (!eingegraben())
        {
            return;
        }
        entityData.set(EINGEGRABEN, false);
        ruhe = 0;
        staub();
        level().playSound(null, blockPosition(), FremdeSounds.SANDLAEUFER_AUFTAUCHEN.get(), SoundSource.HOSTILE, 1.2f, 1f);
        triggerAnim("ausloeser", "auftauchen");
        if (ziel != null)
        {
            setTarget(ziel);
            final Vec3 richtung = ziel.position().subtract(position()).normalize();
            setDeltaMovement(richtung.x * 0.6, 0.45, richtung.z * 0.6);
        }
    }

    private void staub()
    {
        if (level() instanceof ServerLevel sl)
        {
            sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level().getBlockState(blockPosition().below())),
                    getX(), getY() + 0.2, getZ(), 24, 0.5, 0.2, 0.5, 0.1);
        }
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (level().isClientSide())
        {
            return;
        }
        if (eingegraben())
        {
            // true: Kreative zaehlen nicht, sonst verdecken sie einen Spieler, der weiter weg steht
            final Player nah = level().getNearestPlayer(getX(), getY(), getZ(), LAUER_RADIUS, true);
            if (nah != null)
            {
                auftauchen(nah);
            }
            else if (tickCount % 20 == 0 && onGround() && !grabbarerBoden())
            {
                // Der Boden unter ihm wurde abgebaut oder ersetzt
                auftauchen(null);
            }
            return;
        }
        if (getTarget() == null && onGround() && grabbarerBoden())
        {
            if (++ruhe >= RUHE_BIS_EINGRABEN)
            {
                eingraben();
            }
        }
        else
        {
            ruhe = 0;
        }
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean getroffen = super.hurt(quelle, menge);
        if (getroffen && eingegraben())
        {
            auftauchen(quelle.getEntity() instanceof LivingEntity l && canAttack(l) ? l : null);
        }
        return getroffen;
    }

    @Override
    public boolean doHurtTarget(final Entity ziel)
    {
        final boolean getroffen = super.doHurtTarget(ziel);
        if (getroffen && ++treffer % 3 == 0 && ziel instanceof LivingEntity lebend)
        {
            lebend.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 0), this);
        }
        return getroffen;
    }

    @Override
    public SpawnGroupData finalizeSpawn(final ServerLevelAccessor level, final DifficultyInstance schwierigkeit, final MobSpawnType grund,
                                        final SpawnGroupData daten)
    {
        final SpawnGroupData d = super.finalizeSpawn(level, schwierigkeit, grund, daten);
        // Spawnt schon eingegraben, wenn der Boden passt: ein Hinterhalt
        if (grund != MobSpawnType.SPAWN_EGG && grund != MobSpawnType.COMMAND && grabbarerBoden())
        {
            entityData.set(EINGEGRABEN, true);
        }
        return d;
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Eingegraben", eingegraben());
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        entityData.set(EINGEGRABEN, tag.getBoolean("Eingegraben"));
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return eingegraben() ? null : FremdeSounds.SANDLAEUFER_RUF.get();
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.SANDLAEUFER_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.SANDLAEUFER_TOD.get();
    }

    @Override
    protected void playStepSound(final BlockPos pos, final BlockState zustand)
    {
        if (!eingegraben())
        {
            super.playStepSound(pos, zustand);
        }
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new Bewegung<>(this, state -> {
            if (eingegraben())
            {
                return state.setAndContinue(EINGRABEN);
            }
            return state.setAndContinue(state.isMoving() ? DefaultAnimations.WALK : DefaultAnimations.IDLE);
        }));
        controllers.add(Animationen.angriff(this, DefaultAnimations.ATTACK_SWING));
        controllers.add(Animationen.ausloeser(this, "auftauchen", AUFTAUCHEN));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache()
    {
        return cache;
    }

    /**
     * Haelt ihn eingegraben still: keine Bewegung, kein Umsehen.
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
            return eingegraben();
        }

        @Override
        public void start()
        {
            getNavigation().stop();
        }
    }
}
