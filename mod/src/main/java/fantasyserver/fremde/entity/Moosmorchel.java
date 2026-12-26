package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Moosmorchel (verborgene Art, Ring 3, Ueppige Hoehlen, passiv, Pilzvolk). Ein kleines Pilzwesen, das Leuchtbeeren und
 * Moos pflegt.
 * <ul>
 *     <li>Versteckt sich, sobald ein Spieler auf {@link #SCHEU} Bloecke herankommt, ohne zu schleichen: Es sieht dann aus
 *     wie ein Moosblock (der Renderer zeichnet den Vanilla-Block) und bewegt sich nicht.</li>
 *     <li>Hervor kommt es, wenn {@link #RUHE_TICKS} lang kein solcher Spieler in {@link #RUHE_WEITE} Bloecken war, oder
 *     wenn man es trifft (dann flieht es).</li>
 *     <li>Drops: Morchelsporen. Auf Moos gestreut lassen sie Leuchtbeeren, Azaleen und Moosteppich wachsen.</li>
 * </ul>
 */
public class Moosmorchel extends PathfinderMob implements GeoEntity, SeltenesWesen
{
    public static final double SCHEU = 8;
    public static final double RUHE_WEITE = 10;
    public static final int RUHE_TICKS = 100;
    private static final EntityDataAccessor<Boolean> VERSTECKT = SynchedEntityData.defineId(Moosmorchel.class, EntityDataSerializers.BOOLEAN);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final Verweilen verweilen = new Verweilen();
    private int ruhe;

    public Moosmorchel(final EntityType<? extends Moosmorchel> type, final Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 8).add(Attributes.MOVEMENT_SPEED, 0.22);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(VERSTECKT, false);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.6));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    public boolean versteckt()
    {
        return entityData.get(VERSTECKT);
    }

    @Override
    protected boolean isImmobile()
    {
        return versteckt() || super.isImmobile();
    }

    @Override
    public boolean isPushable()
    {
        return !versteckt() && super.isPushable();
    }

    /** Nicht in customServerAiStep: Das laeuft nicht, solange sie versteckt ist ({@link #isImmobile()}). Sie kaeme nie wieder hervor. */
    @Override
    public void aiStep()
    {
        super.aiStep();
        if (level().isClientSide() || isNoAi() || !isAlive())
        {
            return;
        }
        if (verweilen.tick(this))
        {
            SeltenesWesen.weiterziehen(this);
            return;
        }
        if (tickCount % 10 != 0)
        {
            return;
        }
        if (!versteckt())
        {
            if (getLastHurtByMob() == null && level().getNearestPlayer(getX(), getY(), getZ(), SCHEU,
                    e -> e instanceof Player p && Mondhirsch.verscheucht(p)) != null)
            {
                verstecken();
            }
            return;
        }
        if (level().getNearestPlayer(getX(), getY(), getZ(), RUHE_WEITE, e -> e instanceof Player p && Mondhirsch.verscheucht(p)) != null)
        {
            ruhe = 0;
        }
        else if ((ruhe += 10) >= RUHE_TICKS)
        {
            hervorkommen();
        }
    }

    /** Wird zum Moosblock: mitten auf seinen Block, still. */
    public void verstecken()
    {
        if (versteckt())
        {
            return;
        }
        getNavigation().stop();
        setDeltaMovement(Vec3.ZERO);
        moveTo(getBlockX() + 0.5, getY(), getBlockZ() + 0.5, 0f, 0f);
        entityData.set(VERSTECKT, true);
        ruhe = 0;
        moosStaub();
    }

    public void hervorkommen()
    {
        if (!versteckt())
        {
            return;
        }
        entityData.set(VERSTECKT, false);
        ruhe = 0;
        moosStaub();
    }

    private void moosStaub()
    {
        level().playSound(null, blockPosition(), FremdeSounds.MOOSMORCHEL_VERSTECKEN.get(), SoundSource.NEUTRAL, 1f, 1f);
        if (level() instanceof ServerLevel level)
        {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MOSS_BLOCK.defaultBlockState()),
                    getX(), getY() + 0.4, getZ(), 16, 0.3, 0.3, 0.3, 0.05);
        }
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean getroffen = super.hurt(quelle, menge);
        if (getroffen && !level().isClientSide())
        {
            hervorkommen();
        }
        return getroffen;
    }

    @Override
    public boolean wild()
    {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(final double abstand)
    {
        return false;
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        verweilen.speichern(tag);
        tag.putBoolean("Versteckt", versteckt());
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        verweilen.laden(tag);
        entityData.set(VERSTECKT, tag.getBoolean("Versteckt"));
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return versteckt() ? null : FremdeSounds.MOOSMORCHEL_RUF.get();
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.MOOSMORCHEL_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.MOOSMORCHEL_TOD.get();
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        Animationen.laufenUndAngriff(this, controllers, null);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache()
    {
        return cache;
    }
}
