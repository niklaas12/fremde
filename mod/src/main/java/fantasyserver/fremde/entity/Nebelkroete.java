package fantasyserver.fremde.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.navigation.AmphibiousPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathType;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.List;

/**
 * Nebelkroete (verborgene Art, Ring 1 und 2, Sumpf, Fruehling und Sommer, nachts, passiv). Eine grosse Kroete, die beim
 * Quaken Nebel ausstoesst: Wer im Umkreis von {@link #NEBEL_RADIUS} Bloecken steht und nicht schleicht, sieht kurz kaum etwas.
 * Naehert man sich ohne zu schleichen, flieht sie und taucht ab. Beute: Nebeldruese.
 */
public class Nebelkroete extends PathfinderMob implements GeoEntity, SeltenesWesen
{
    public static final double NEBEL_RADIUS = 6;
    public static final double SCHEU = 10;
    private static final RawAnimation QUAKEN = RawAnimation.begin().thenPlay("attack.cast");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final Verweilen verweilen = new Verweilen();
    private int quaken = 200;

    public Nebelkroete(final EntityType<? extends Nebelkroete> type, final Level level)
    {
        super(type, level);
        setPathfindingMalus(PathType.WATER, 0f);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 14).add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.WATER_MOVEMENT_EFFICIENCY, 0.6);
    }

    @Override
    protected PathNavigation createNavigation(final Level level)
    {
        return new AmphibiousPathNavigation(this, level);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Player.class, (float) SCHEU, 1.2, 1.6, p -> !zahm() && scheutVor(p)));
        goalSelector.addGoal(4, new RandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    /** Erloest ({@link fantasyserver.fremde.fluch.Erloesung}): flieht nicht, nebelt niemanden ein und zieht nicht weiter. */
    @Override
    public boolean zahm()
    {
        return fantasyserver.fremde.fluch.Erloesung.erloest(this);
    }

    /**
     * Wer nicht schleicht, wird bemerkt.
     */
    public static boolean scheutVor(final LivingEntity wer)
    {
        return wer instanceof Player p && !p.isSpectator() && !p.isCreative() && !p.isShiftKeyDown();
    }

    @Override
    public boolean isPushedByFluid()
    {
        return false;
    }

    /** Sie taucht ab und bleibt unten, solange jemand in der Naehe ist: Dabei darf sie nicht ertrinken. */
    @Override
    public boolean canDrownInFluidType(final net.neoforged.neoforge.fluids.FluidType typ)
    {
        return false;
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (level().isClientSide())
        {
            return;
        }
        if (--quaken <= 0)
        {
            quaken = 200 + getRandom().nextInt(200);
            quake((ServerLevel) level());
        }
        if (!zahm() && isInWater() && level().getNearestPlayer(getX(), getY(), getZ(), SCHEU, e -> e instanceof Player p && scheutVor(p)) != null)
        {
            setDeltaMovement(getDeltaMovement().add(0, -0.04, 0));
        }
        if (!zahm() && verweilen.tick(this))
        {
            SeltenesWesen.weiterziehen(this);
        }
    }

    /**
     * Quakt und stoesst Nebel aus. Waende halten ihn auf.
     *
     * @return betroffene Spieler
     */
    public List<Player> quake(final ServerLevel level)
    {
        final List<Player> betroffen = level.getEntitiesOfClass(Player.class, getBoundingBox().inflate(NEBEL_RADIUS),
                p -> !zahm() && scheutVor(p) && hasLineOfSight(p));
        for (final Player p : betroffen)
        {
            p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0), this);
        }
        level.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.6, getZ(), 60, 2.5, 0.8, 2.5, 0.01);
        level.playSound(null, blockPosition(), SoundEvents.FROG_AMBIENT, SoundSource.NEUTRAL, 1.6f, 0.45f);
        triggerAnim("ausloeser", "quaken");
        return betroffen;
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
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        verweilen.laden(tag);
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return SoundEvents.FROG_AMBIENT;
    }

    @Override
    public float getVoicePitch()
    {
        return super.getVoicePitch() * 0.55f;
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return SoundEvents.FROG_HURT;
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return SoundEvents.FROG_DEATH;
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        Animationen.laufenUndAngriff(this, controllers, null);
        controllers.add(Animationen.ausloeser(this, "quaken", QUAKEN));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache()
    {
        return cache;
    }
}
