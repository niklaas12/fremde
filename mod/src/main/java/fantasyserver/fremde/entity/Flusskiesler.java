package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeItems;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.navigation.AmphibiousPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathType;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Flusskiesler (verborgene Art, Ring 1, Fluss und Strand, tagsueber, passiv). Klein, otteraehnlich, sehr scheu und im
 * Wasser schnell. Fuettert man ihn mit rohem Kabeljau oder Lachs, legt er einen Flusskiesel ab (hoechstens alle
 * {@link #KIESEL_ABKLINGEN} Ticks). Zaehmbar (1 zu 4 je Fuetterung): Zahme fliehen nicht mehr und ziehen nicht weiter. Er taucht am
 * Grund und ertrinkt nicht.
 */
public class Flusskiesler extends Animal implements GeoEntity, SeltenesWesen
{
    public static final int KIESEL_ABKLINGEN = 6000;
    private static final EntityDataAccessor<Boolean> ZAHM = SynchedEntityData.defineId(Flusskiesler.class, EntityDataSerializers.BOOLEAN);
    private static final byte EREIGNIS_ZAHM = 7;
    private static final byte EREIGNIS_SCHEU = 6;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final Verweilen verweilen = new Verweilen();
    private int kieselAbklingen;

    public Flusskiesler(final EntityType<? extends Flusskiesler> type, final Level level)
    {
        super(type, level);
        setPathfindingMalus(PathType.WATER, 0f);
        moveControl = new Menschenfischlein.Tauchsteuerung(this);
    }

    /** Er sucht am Grund nach Steinen, ohne von selbst zum Luftholen aufzutauchen. */
    @Override
    public boolean canDrownInFluidType(final net.neoforged.neoforge.fluids.FluidType typ)
    {
        return false;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Animal.createMobAttributes().add(Attributes.MAX_HEALTH, 10).add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.WATER_MOVEMENT_EFFICIENCY, 1.0);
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
        builder.define(ZAHM, false);
    }

    public boolean zahm()
    {
        return entityData.get(ZAHM);
    }

    public void setzeZahm(final boolean wert)
    {
        entityData.set(ZAHM, wert);
        if (wert)
        {
            setPersistenceRequired();
        }
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(1, new PanicGoal(this, 2.0));
        goalSelector.addGoal(2, new TemptGoal(this, 1.1, this::isFood, false));
        goalSelector.addGoal(3, new AvoidEntityGoal<>(this, Player.class, 10f, 1.4, 1.8, this::scheutVor));
        goalSelector.addGoal(5, new RandomStrollGoal(this, 1.0));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    private boolean scheutVor(final LivingEntity wer)
    {
        return !zahm() && wer instanceof Player p && !p.isSpectator() && !p.isCreative() && !p.isShiftKeyDown()
                && !isFood(p.getMainHandItem()) && !isFood(p.getOffhandItem());
    }

    @Override
    public boolean isFood(final ItemStack stack)
    {
        return stack.is(Items.COD) || stack.is(Items.SALMON);
    }

    @Override
    public boolean canMate(final Animal anderes)
    {
        return false;
    }

    @Override
    public AgeableMob getBreedOffspring(final ServerLevel level, final AgeableMob partner)
    {
        return null;
    }

    @Override
    public InteractionResult mobInteract(final Player spieler, final InteractionHand hand)
    {
        final ItemStack stack = spieler.getItemInHand(hand);
        if (!isFood(stack))
        {
            return super.mobInteract(spieler, hand);
        }
        if (!level().isClientSide())
        {
            usePlayerItem(spieler, hand, stack);
            fuettern(spieler, getRandom().nextInt(4) == 0);
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    /**
     * @param zaehmen ob ein wilder Flusskiesler dabei zahm wird (Zufall beim Fuettern, fest im Test)
     * @return der abgelegte Flusskiesel oder null, wenn er noch keinen neuen hat
     */
    public ItemEntity fuettern(final Player spieler, final boolean zaehmen)
    {
        heal(2f);
        if (!zahm() && zaehmen)
        {
            setzeZahm(true);
            getNavigation().stop();
            fantasyserver.fremde.bestiarium.Bestiarium.gezaehmt(this, spieler);
        }
        level().broadcastEntityEvent(this, zahm() ? EREIGNIS_ZAHM : EREIGNIS_SCHEU);
        if (kieselAbklingen > 0)
        {
            return null;
        }
        kieselAbklingen = KIESEL_ABKLINGEN;
        return spawnAtLocation(new ItemStack(FremdeItems.FLUSSKIESEL.get()));
    }

    @Override
    public void handleEntityEvent(final byte ereignis)
    {
        if (ereignis == EREIGNIS_ZAHM || ereignis == EREIGNIS_SCHEU)
        {
            final ParticleOptions art = ereignis == EREIGNIS_ZAHM ? ParticleTypes.HEART : ParticleTypes.SPLASH;
            for (int i = 0; i < 6; i++)
            {
                level().addParticle(art, getRandomX(0.8), getRandomY() + 0.3, getRandomZ(0.8), 0, 0.02, 0);
            }
            return;
        }
        super.handleEntityEvent(ereignis);
    }

    @Override
    public boolean isPushedByFluid()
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
        if (kieselAbklingen > 0)
        {
            kieselAbklingen--;
        }
        if (!zahm() && verweilen.tick(this))
        {
            SeltenesWesen.weiterziehen(this);
        }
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
        tag.putBoolean("Zahm", zahm());
        tag.putInt("Kiesel", kieselAbklingen);
        verweilen.speichern(tag);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        entityData.set(ZAHM, tag.getBoolean("Zahm"));
        kieselAbklingen = tag.getInt("Kiesel");
        verweilen.laden(tag);
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return SoundEvents.FOX_AMBIENT;
    }

    @Override
    public float getVoicePitch()
    {
        return super.getVoicePitch() * 1.4f;
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return SoundEvents.FOX_HURT;
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return SoundEvents.FOX_DEATH;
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
