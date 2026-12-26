package fantasyserver.fremde.entity;

import fantasyserver.fremde.bestiarium.Bestiarium;
import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.SmoothSwimmingLookControl;
import net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Tiefennautilus (verborgene Art, Ring 3, Tiefsee, nachts, passiv, Fangarmwesen). Ein Kopffuesser mit spiralfoermigem
 * Gehaeuse, der tief unten schwebt.
 * <ul>
 *     <li>Bei Gefahr (getroffen oder ein Spieler kommt auf {@link #SCHEU} Bloecke heran, ohne zu schleichen) zieht er sich
 *     {@link #VERSTECK_TICKS} lang in sein Gehaeuse zurueck: Er sinkt ab, bewegt sich nicht und nimmt nur ein Viertel Schaden.</li>
 *     <li>Mit Fisch gefuettert laesst er eine Nautilusschale zurueck, hoechstens einmal pro Spieler und Begegnung.</li>
 * </ul>
 */
public class Tiefennautilus extends WaterAnimal implements GeoEntity, SeltenesWesen
{
    public static final double SCHEU = 4;
    public static final int VERSTECK_TICKS = 100;
    private static final EntityDataAccessor<Boolean> VERBORGEN = SynchedEntityData.defineId(Tiefennautilus.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation VERBERGEN = RawAnimation.begin().thenLoop("misc.hide");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final Verweilen verweilen = new Verweilen();
    private final Set<UUID> gefuettert = new HashSet<>();
    private int versteck;

    public Tiefennautilus(final EntityType<? extends Tiefennautilus> type, final Level level)
    {
        super(type, level);
        moveControl = new SmoothSwimmingMoveControl(this, 85, 10, 0.02f, 0.1f, true);
        lookControl = new SmoothSwimmingLookControl(this, 10);
        xpReward = 5;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 14).add(Attributes.MOVEMENT_SPEED, 0.6);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(VERBORGEN, false);
    }

    @Override
    protected PathNavigation createNavigation(final Level level)
    {
        return new WaterBoundPathNavigation(this, level);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(4, new RandomSwimmingGoal(this, 1.0, 40));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
    }

    public boolean verborgen()
    {
        return entityData.get(VERBORGEN);
    }

    @Override
    protected boolean isImmobile()
    {
        return verborgen() || super.isImmobile();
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
        if (verweilen.tick(this))
        {
            SeltenesWesen.weiterziehen(this);
            return;
        }
        if (versteck > 0)
        {
            // im Gehaeuse: langsam absinken
            setDeltaMovement(0, isInWater() ? -0.03 : getDeltaMovement().y, 0);
            if (--versteck == 0)
            {
                entityData.set(VERBORGEN, false);
            }
        }
        else if (tickCount % 5 == 0 && level().getNearestPlayer(getX(), getY(), getZ(), SCHEU, e -> e instanceof Player p && Mondhirsch.verscheucht(p)) != null)
        {
            verbergen();
        }
    }

    /** Zieht sich ins Gehaeuse zurueck. */
    public void verbergen()
    {
        if (versteck <= 0)
        {
            level().playSound(null, blockPosition(), FremdeSounds.TIEFENNAUTILUS_VERBERGEN.get(), SoundSource.NEUTRAL, 1f, 1f);
        }
        versteck = VERSTECK_TICKS;
        entityData.set(VERBORGEN, true);
        getNavigation().stop();
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final float wirkt = verborgen() && !quelle.is(DamageTypeTags.BYPASSES_INVULNERABILITY) ? menge / 4f : menge;
        final boolean getroffen = super.hurt(quelle, wirkt);
        if (getroffen && !level().isClientSide() && isAlive())
        {
            verbergen();
        }
        return getroffen;
    }

    @Override
    public InteractionResult mobInteract(final Player spieler, final InteractionHand hand)
    {
        final ItemStack stack = spieler.getItemInHand(hand);
        if (!stack.is(ItemTags.FISHES))
        {
            return super.mobInteract(spieler, hand);
        }
        if (spieler instanceof ServerPlayer sp && fuettern(sp))
        {
            stack.consume(1, spieler);
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    /**
     * Gefuettert laesst er eine Nautilusschale zurueck, pro Spieler einmal je Begegnung. Nicht, solange er im Gehaeuse ist.
     *
     * @return true, wenn er gefressen hat
     */
    public boolean fuettern(final ServerPlayer spieler)
    {
        if (verborgen())
        {
            return false;
        }
        if (!gefuettert.add(spieler.getUUID()))
        {
            spieler.displayClientMessage(Component.translatable("entity.fremde.tiefennautilus.satt").withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        spawnAtLocation(new ItemStack(Items.NAUTILUS_SHELL));
        Bestiarium.gezaehmt(this, spieler);
        final ServerLevel level = (ServerLevel) level();
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 0.5, getZ(), 8, 0.4, 0.3, 0.4, 0.02);
        level.playSound(null, blockPosition(), FremdeSounds.TIEFENNAUTILUS_RUF.get(), SoundSource.NEUTRAL, 1f, 1.2f);
        return true;
    }

    public boolean gefuettert(final UUID spieler)
    {
        return gefuettert.contains(spieler);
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
        final ListTag liste = new ListTag();
        gefuettert.forEach(u -> liste.add(NbtUtils.createUUID(u)));
        tag.put("Gefuettert", liste);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        verweilen.laden(tag);
        gefuettert.clear();
        tag.getList("Gefuettert", Tag.TAG_INT_ARRAY).forEach(e -> gefuettert.add(NbtUtils.loadUUID(e)));
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return FremdeSounds.TIEFENNAUTILUS_RUF.get();
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.TIEFENNAUTILUS_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.TIEFENNAUTILUS_TOD.get();
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar c)
    {
        c.add(new Bewegung<>(this, state -> {
            if (verborgen())
            {
                return state.setAndContinue(VERBERGEN);
            }
            return state.setAndContinue(state.isMoving() ? DefaultAnimations.SWIM : DefaultAnimations.IDLE);
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache()
    {
        return cache;
    }
}
