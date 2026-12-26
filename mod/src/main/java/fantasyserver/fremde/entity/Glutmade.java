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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.EnumSet;

/**
 * Glutmade (Tiefe Fremde, feindlich, Rudel, Wuehlwuermer). Die Larve des Glutwurms.
 * <ul>
 *     <li>Liegt in Gruppen eingegraben im heissen Sand (nur optisch, keine Blockaenderung). Kommt ein Spieler auf
 *     {@link #LAUER_RADIUS} Bloecke heran, taucht sie auf und mit ihr alle eingegrabenen Maden im Umkreis von
 *     {@link #GRUPPE_RADIUS} Bloecken.</li>
 *     <li>Bisse setzen kurz in Brand. Sie ist feuerfest, Wasser verbrennt sie.</li>
 *     <li>Drops: Glutschleim, ein Brennstoff, der doppelt so lange brennt wie Kohle.</li>
 * </ul>
 */
public class Glutmade extends Monster implements GeoEntity, FremdWesen
{
    public static final double LAUER_RADIUS = 6.0;
    public static final double GRUPPE_RADIUS = 8.0;
    public static final int RUHE_BIS_EINGRABEN = 120;
    private static final EntityDataAccessor<Boolean> EINGEGRABEN = SynchedEntityData.defineId(Glutmade.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation AUFTAUCHEN = RawAnimation.begin().thenPlay("misc.auftauchen");
    private static final RawAnimation EINGRABEN = RawAnimation.begin().thenLoop("misc.eingegraben");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int ruhe;

    public Glutmade(final EntityType<? extends Glutmade> type, final Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 8).add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.ATTACK_DAMAGE, 3).add(Attributes.ARMOR, 2).add(Attributes.FOLLOW_RANGE, 16);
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
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, p -> !eingegraben()));
    }

    @Override
    public boolean fireImmune()
    {
        return true;
    }

    @Override
    public boolean isSensitiveToWater()
    {
        return true;
    }

    /** Heisser Boden: Sand, roter Sand oder Terrakotta. */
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
     * Taucht auf, greift das Ziel an und weckt die eingegrabenen Maden in der Naehe.
     */
    public void auftauchen(final LivingEntity ziel)
    {
        if (!eingegraben())
        {
            return;
        }
        auftauchenAllein(ziel);
        level().playSound(null, blockPosition(), FremdeSounds.MADE_AUFTAUCHEN.get(), SoundSource.HOSTILE, 1.2f, 1f);
        level().getEntitiesOfClass(Glutmade.class, new AABB(blockPosition()).inflate(GRUPPE_RADIUS), Glutmade::eingegraben)
                .forEach(m -> m.auftauchenAllein(ziel));
    }

    private void auftauchenAllein(final LivingEntity ziel)
    {
        if (!eingegraben())
        {
            return;
        }
        entityData.set(EINGEGRABEN, false);
        ruhe = 0;
        staub();
        triggerAnim("ausloeser", "auftauchen");
        if (ziel != null)
        {
            setTarget(ziel);
            final Vec3 richtung = ziel.position().subtract(position()).normalize();
            setDeltaMovement(richtung.x * 0.4, 0.35, richtung.z * 0.4);
        }
    }

    private void staub()
    {
        if (level() instanceof ServerLevel sl)
        {
            sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level().getBlockState(blockPosition().below())),
                    getX(), getY() + 0.2, getZ(), 16, 0.4, 0.2, 0.4, 0.1);
            sl.sendParticles(ParticleTypes.SMALL_FLAME, getX(), getY() + 0.3, getZ(), 4, 0.3, 0.1, 0.3, 0.01);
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
                // Der Boden unter ihr wurde abgebaut oder ersetzt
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
        if (getroffen)
        {
            ziel.igniteForSeconds(2);
        }
        return getroffen;
    }

    @Override
    public SpawnGroupData finalizeSpawn(final ServerLevelAccessor level, final DifficultyInstance schwierigkeit, final MobSpawnType grund,
                                        final SpawnGroupData daten)
    {
        final SpawnGroupData d = super.finalizeSpawn(level, schwierigkeit, grund, daten);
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
        return eingegraben() ? null : FremdeSounds.MADE_RUF.get();
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.MADE_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.MADE_TOD.get();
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
        controllers.add(Animationen.angriff(this, DefaultAnimations.ATTACK_BITE));
        controllers.add(Animationen.ausloeser(this, "auftauchen", AUFTAUCHEN));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache()
    {
        return cache;
    }

    /**
     * Haelt sie eingegraben still.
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
