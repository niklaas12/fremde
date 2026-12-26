package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.spawn.Ruhe;
import fantasyserver.fremde.zivil.Zivilisation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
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
import net.minecraft.world.level.block.Blocks;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.constant.DefaultAnimations;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Grubenweberin (Spinnentiere, feindlich, Untergrund, docs/fremde/02-wesen.md). Eine dunkle Hoehlenspinne.
 * <ul>
 *     <li>Klettert an Waenden wie eine Spinne.</li>
 *     <li>Netze: Ohne Ziel spannt sie alle {@link #NETZ_PAUSE} Ticks ein Spinnennetz in einen Gang in hoechstens {@link #NETZ_WEITE}
 *     Bloecken, an eine Stelle mit Wand daneben. Hoechstens {@link #MAX_NETZE} Netze um sie herum. Nur im Dunkeln, nie an
 *     bewohnten Orten (Ruhe fuer Bauende) und nur mit der Spielregel mobGriefing.</li>
 *     <li>Biss: {@link #BISS_LANGSAM_TICKS} Ticks Langsamkeit.</li>
 * </ul>
 */
public class Grubenweberin extends Monster implements GeoEntity, FremdWesen
{
    public static final int NETZ_PAUSE = 400;
    public static final int NETZ_WEITE = 3;
    public static final int MAX_NETZE = 4;
    public static final int BISS_LANGSAM_TICKS = 60;
    private static final EntityDataAccessor<Boolean> KLETTERT = SynchedEntityData.defineId(Grubenweberin.class, EntityDataSerializers.BOOLEAN);
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int netzPause = NETZ_PAUSE / 2;

    public Grubenweberin(final EntityType<? extends Grubenweberin> type, final Level level)
    {
        super(type, level);
        xpReward = 8;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 22).add(Attributes.MOVEMENT_SPEED, 0.32)
                .add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.ARMOR, 2).add(Attributes.FOLLOW_RANGE, 20);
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
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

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
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        if (getTarget() == null && --netzPause <= 0 && level() instanceof ServerLevel sl)
        {
            netzPause = NETZ_PAUSE;
            netzSpannen(sl);
        }
    }

    /** Ob sie hier Netze spannen darf: dunkel, nicht bewohnt, mobGriefing an. */
    public boolean darfSpannen(final ServerLevel level)
    {
        return level.getMaxLocalRawBrightness(blockPosition()) < 8 && !Ruhe.bewohnt(Zivilisation.grad(level, blockPosition()))
                && net.neoforged.neoforge.event.EventHooks.canEntityGrief(level, this);
    }

    /**
     * Spannt ein Netz an eine freie Stelle mit Wand daneben.
     *
     * @return die Stelle, oder null, wenn keine passte oder schon genug Netze haengen
     */
    public BlockPos netzSpannen(final ServerLevel level)
    {
        if (!darfSpannen(level))
        {
            return null;
        }
        final BlockPos mitte = blockPosition();
        int netze = 0;
        for (final BlockPos p : BlockPos.betweenClosed(mitte.offset(-NETZ_WEITE * 2, -NETZ_WEITE, -NETZ_WEITE * 2), mitte.offset(NETZ_WEITE * 2, NETZ_WEITE, NETZ_WEITE * 2)))
        {
            if (level.getBlockState(p).is(Blocks.COBWEB))
            {
                netze++;
            }
        }
        if (netze >= MAX_NETZE)
        {
            return null;
        }
        for (int versuch = 0; versuch < 12; versuch++)
        {
            final BlockPos p = mitte.offset(getRandom().nextInt(NETZ_WEITE * 2 + 1) - NETZ_WEITE, getRandom().nextInt(3) + netzHoehe(),
                    getRandom().nextInt(NETZ_WEITE * 2 + 1) - NETZ_WEITE);
            if (!p.equals(mitte) && !p.equals(mitte.above()) && netzOrt(level, p))
            {
                level.setBlockAndUpdate(p, Blocks.COBWEB.defaultBlockState());
                return p;
            }
        }
        return null;
    }

    /** Ob an diese Stelle ein Netz passt: Luft mit einer Wand daneben. */
    protected boolean netzOrt(final ServerLevel level, final BlockPos p)
    {
        return level.getBlockState(p).isAir() && wandDaneben(level, p);
    }

    /** Niedrigste Hoehe der Netze, von den Fuessen aus gezaehlt. */
    protected int netzHoehe()
    {
        return 0;
    }

    private static boolean wandDaneben(final ServerLevel level, final BlockPos p)
    {
        for (final Direction d : Direction.values())
        {
            if (level.getBlockState(p.relative(d)).isFaceSturdy(level, p.relative(d), d.getOpposite()))
            {
                return true;
            }
        }
        return false;
    }

    @Override
    public void makeStuckInBlock(final net.minecraft.world.level.block.state.BlockState block, final net.minecraft.world.phys.Vec3 faktor)
    {
        // Im eigenen Netz bleibt sie nicht haengen
        if (!block.is(Blocks.COBWEB))
        {
            super.makeStuckInBlock(block, faktor);
        }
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
        Animationen.laufenUndAngriff(this, controllers, DefaultAnimations.ATTACK_BITE);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache()
    {
        return cache;
    }

    @Override
    public void addAdditionalSaveData(final net.minecraft.nbt.CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putInt("NetzPause", netzPause);
    }

    @Override
    public void readAdditionalSaveData(final net.minecraft.nbt.CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        netzPause = tag.contains("NetzPause") ? tag.getInt("NetzPause") : NETZ_PAUSE / 2;
    }
}
