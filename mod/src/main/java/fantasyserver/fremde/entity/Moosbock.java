package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.IShearable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.constant.DefaultAnimations;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.List;

/**
 * Moosbock (Grenzland, passiv, Herde). Grast friedlich und weicht Spielern aus, ausser sie schleichen oder halten Moos.
 * <ul>
 *     <li>Zaehmen: mit Moos fuettern (1 zu 3). Zahme Boecke fliehen nicht mehr, despawnen nie und lassen sich mit Moos zuechten.</li>
 *     <li>Scheren: liefert 1 bis 2 Moosfell. Das Moos waechst in 10 bis 20 Minuten nach.</li>
 * </ul>
 */
public class Moosbock extends Animal implements GeoEntity, Variantentraeger, IShearable
{
    public static final int NACHWACHSEN_MIN = 12000;
    public static final int NACHWACHSEN_ZUFALL = 12000;
    private static final EntityDataAccessor<Boolean> GESCHOREN = SynchedEntityData.defineId(Moosbock.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> ZAHM = SynchedEntityData.defineId(Moosbock.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<String> VARIANTE = SynchedEntityData.defineId(Moosbock.class, EntityDataSerializers.STRING);
    public static final String SILBERBOCK = "silberbock";
    private static final byte EREIGNIS_ZAHM = 7;
    private static final byte EREIGNIS_SCHEU = 6;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int nachwachsen;
    /** Nur beim Spieler: ob er gerade galoppiert. */
    private boolean galopp;

    public Moosbock(final EntityType<? extends Moosbock> type, final Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Animal.createMobAttributes().add(Attributes.MAX_HEALTH, 14).add(Attributes.MOVEMENT_SPEED, 0.22);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(GESCHOREN, false);
        builder.define(ZAHM, false);
        builder.define(VARIANTE, "");
    }

    @Override
    public String variante()
    {
        return entityData.get(VARIANTE);
    }

    @Override
    public void setzeVariante(final String variante)
    {
        entityData.set(VARIANTE, variante == null ? "" : variante);
    }

    @Override
    protected net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.LootTable> getDefaultLootTable()
    {
        return Varianten.loot(this, super.getDefaultLootTable());
    }


    public boolean geschoren()
    {
        return entityData.get(GESCHOREN);
    }

    public void setzeGeschoren(final boolean wert)
    {
        entityData.set(GESCHOREN, wert);
        nachwachsen = wert ? NACHWACHSEN_MIN + getRandom().nextInt(NACHWACHSEN_ZUFALL) : 0;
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
    public boolean wild()
    {
        return !zahm();
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.8));
        goalSelector.addGoal(2, new BreedGoal(this, 1.0));
        goalSelector.addGoal(3, new TemptGoal(this, 1.1, this::isFood, false));
        goalSelector.addGoal(4, new AvoidEntityGoal<>(this, Player.class, 8f, 1.3, 1.7, this::scheutVor));
        goalSelector.addGoal(5, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 6f));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    /**
     * Wilde Boecke weichen aus, ausser der Spieler schleicht oder haelt Moos in der Hand.
     */
    private boolean scheutVor(final net.minecraft.world.entity.LivingEntity wer)
    {
        return !zahm() && wer instanceof Player p && !p.isSpectator() && !p.isCreative() && !p.isShiftKeyDown()
                && !isFood(p.getMainHandItem()) && !isFood(p.getOffhandItem());
    }

    @Override
    public boolean isFood(final ItemStack stack)
    {
        return stack.is(Items.MOSS_BLOCK) || stack.is(Items.MOSS_CARPET);
    }

    @Override
    public InteractionResult mobInteract(final Player spieler, final InteractionHand hand)
    {
        final ItemStack stack = spieler.getItemInHand(hand);
        if (isFood(stack) && !zahm() && !isBaby())
        {
            if (!level().isClientSide())
            {
                usePlayerItem(spieler, hand, stack);
                final boolean erfolg = getRandom().nextInt(3) == 0;
                zaehmversuch(erfolg);
                if (erfolg)
                {
                    fantasyserver.fremde.bestiarium.Bestiarium.gezaehmt(this, spieler);
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(spieler, hand);
    }

    /**
     * @param erfolg ob der Versuch gelingt (Zufall beim Fuettern, fest im Test)
     */
    public void zaehmversuch(final boolean erfolg)
    {
        if (erfolg)
        {
            setzeZahm(true);
            getNavigation().stop();
        }
        level().broadcastEntityEvent(this, erfolg ? EREIGNIS_ZAHM : EREIGNIS_SCHEU);
    }

    @Override
    public void handleEntityEvent(final byte ereignis)
    {
        if (ereignis == EREIGNIS_ZAHM || ereignis == EREIGNIS_SCHEU)
        {
            final ParticleOptions art = ereignis == EREIGNIS_ZAHM ? ParticleTypes.HEART : ParticleTypes.SMOKE;
            for (int i = 0; i < 7; i++)
            {
                level().addParticle(art, getRandomX(1.0), getRandomY() + 0.5, getRandomZ(1.0), 0, 0.02, 0);
            }
            return;
        }
        super.handleEntityEvent(ereignis);
    }

    @Override
    public boolean canMate(final Animal anderes)
    {
        return anderes instanceof Moosbock b && zahm() && b.zahm() && super.canMate(anderes);
    }

    @Override
    public AgeableMob getBreedOffspring(final ServerLevel level, final AgeableMob partner)
    {
        final Moosbock kitz = FremdeEntities.MOOSBOCK.get().create(level);
        if (kitz != null)
        {
            kitz.setzeZahm(true);
        }
        return kitz;
    }

    // ---------------------------------------------------------------- Scheren

    @Override
    public boolean isShearable(final Player spieler, final ItemStack item, final Level level, final BlockPos pos)
    {
        return isAlive() && !isBaby() && !geschoren();
    }

    @Override
    public List<ItemStack> onSheared(final Player spieler, final ItemStack item, final Level level, final BlockPos pos)
    {
        if (level.isClientSide())
        {
            return List.of();
        }
        level.playSound(null, this, FremdeSounds.MOOSBOCK_SCHUR.get(), spieler == null ? SoundSource.BLOCKS : SoundSource.PLAYERS, 1f, 1f);
        setzeGeschoren(true);
        if (SILBERBOCK.equals(variante()))
        {
            return List.of(new ItemStack(FremdeItems.MOOSFELL.get(), 1 + getRandom().nextInt(2)), new ItemStack(FremdeItems.SILBERMOOS.get()));
        }
        return List.of(new ItemStack(FremdeItems.MOOSFELL.get(), 1 + getRandom().nextInt(2)));
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (!level().isClientSide() && geschoren() && --nachwachsen <= 0)
        {
            setzeGeschoren(false);
        }
    }

    // ---------------------------------------------------------------- Despawn, Speichern, Sound

    @Override
    public boolean removeWhenFarAway(final double abstand)
    {
        return !zahm();
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Geschoren", geschoren());
        tag.putInt("Nachwachsen", nachwachsen);
        tag.putBoolean("Zahm", zahm());
        tag.putString("Variante", variante());
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        entityData.set(GESCHOREN, tag.getBoolean("Geschoren"));
        nachwachsen = tag.getInt("Nachwachsen");
        entityData.set(ZAHM, tag.getBoolean("Zahm"));
        setzeVariante(tag.getString("Variante"));
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return FremdeSounds.MOOSBOCK_RUF.get();
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.MOOSBOCK_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.MOOSBOCK_TOD.get();
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new Bewegung<>(this, state -> {
            if (!state.isMoving())
            {
                galopp = false;
                return state.setAndContinue(DefaultAnimations.IDLE);
            }
            // walkAnimation: vierfacher Weg je Tick. Zwei Schwellen, damit er nicht zwischen Schritt und Galopp zappelt
            final float schnell = walkAnimation.speed();
            galopp = schnell > (galopp ? 0.55f : 0.75f);
            return state.setAndContinue(galopp ? DefaultAnimations.RUN : DefaultAnimations.WALK);
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache()
    {
        return cache;
    }
}
