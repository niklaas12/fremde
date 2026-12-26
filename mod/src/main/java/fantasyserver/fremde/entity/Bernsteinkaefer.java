package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.Tags;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

import java.util.EnumSet;

/**
 * Bernsteinkaefer (Tiefe Fremde, passiv, Rudel, Kerfe). Ein grosser, friedlicher Kaefer mit bernsteinfarbenem Panzer.
 * <ul>
 *     <li>Getroffen igelt er sich ein: {@link #EINIGELN_TICKS} lang steht er still und nimmt nur ein Drittel Schaden,
 *     danach flieht er.</li>
 *     <li>Mit Bruchstein zaehmbar (1 zu 3). Zahm frisst er Bruchstein (hoechstens alle {@link #FUTTER_PAUSE} Ticks) und
 *     scheidet dabei mit {@link #FUND_CHANCE} ein Erz-Nugget aus: Eisen, Gold oder Kupfer (Kupfer nur, wenn ein Mod
 *     Kupfer-Nuggets hat, sonst Eisen).</li>
 *     <li>Drops: Bernsteinsplitter.</li>
 * </ul>
 */
public class Bernsteinkaefer extends Begleiter
{
    public static final int FUTTER_PAUSE = 600;
    public static final float FUND_CHANCE = 0.05f;
    public static final int EINIGELN_TICKS = 60;
    /** So lange flieht er nach dem Einigeln. Der Schaden selbst ist dann schon zu alt fuer die Panik (sie merkt ihn sich 40 Ticks). */
    private static final int FLUCHT_TICKS = 40;
    private static final TagKey<Item> KUPFER_NUGGETS = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "nuggets/copper"));
    private static final EntityDataAccessor<Boolean> EINGEIGELT = SynchedEntityData.defineId(Bernsteinkaefer.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation EINIGELN = RawAnimation.begin().thenLoop("misc.einigeln");
    private int futterPause;
    private int einigeln;
    private int flucht;

    public Bernsteinkaefer(final EntityType<? extends Bernsteinkaefer> type, final Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Animal.createMobAttributes().add(Attributes.MAX_HEALTH, 14).add(Attributes.MOVEMENT_SPEED, 0.2).add(Attributes.ARMOR, 8);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(EINGEIGELT, false);
    }

    public boolean eingeigelt()
    {
        return entityData.get(EINGEIGELT);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new EinigelnGoal());
        goalSelector.addGoal(2, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(3, new PanicGoal(this, 1.5)
        {
            @Override
            protected boolean shouldPanic()
            {
                return flucht > 0 || super.shouldPanic();
            }
        });
        goalSelector.addGoal(4, new FollowOwnerGoal(this, 1.1, 8f, 3f));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 6f));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override
    protected boolean zaehmfutter(final ItemStack stack)
    {
        return stack.is(Tags.Items.COBBLESTONES);
    }

    @Override
    public boolean isFood(final ItemStack stack)
    {
        return false;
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
        if (isTame() && isOwnedBy(spieler) && zaehmfutter(stack))
        {
            // Auch satt: nicht als Block setzen
            if (!level().isClientSide() && fuettern(stack, !spieler.getAbilities().instabuild))
            {
                return InteractionResult.CONSUME;
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(spieler, hand);
    }

    /**
     * Zahm mit Bruchstein fuettern.
     *
     * @param verbrauchen ob ein Stein verbraucht wird
     * @return ob er gefressen hat (nicht satt)
     */
    public boolean fuettern(final ItemStack stack, final boolean verbrauchen)
    {
        if (futterPause > 0)
        {
            return false;
        }
        if (verbrauchen)
        {
            stack.shrink(1);
        }
        futterPause = FUTTER_PAUSE;
        playSound(net.minecraft.sounds.SoundEvents.GENERIC_EAT, 0.6f, 0.7f);
        if (getRandom().nextFloat() < FUND_CHANCE)
        {
            fund();
        }
        return true;
    }

    /** Juwelkaefer (seltene Art): scheidet Lapislazuli, Quarz und selten einen Smaragd aus statt Erz-Nuggets. */
    public static final String JUWELKAEFER = "juwelkaefer";

    /** Scheidet ein Erz-Nugget aus (der Juwelkaefer einen Edelstein). */
    public ItemStack fund()
    {
        final float wurf = getRandom().nextFloat();
        Item nugget = Items.IRON_NUGGET;
        if (JUWELKAEFER.equals(variante()))
        {
            nugget = wurf < 0.1f ? Items.EMERALD : wurf < 0.55f ? Items.LAPIS_LAZULI : Items.QUARTZ;
        }
        else if (wurf < 0.35f)
        {
            nugget = Items.GOLD_NUGGET;
        }
        else if (wurf < 0.55f)
        {
            nugget = BuiltInRegistries.ITEM.getTag(KUPFER_NUGGETS).flatMap(t -> t.stream().findFirst()).map(h -> h.value()).orElse(Items.IRON_NUGGET);
        }
        final ItemStack stack = new ItemStack(nugget);
        spawnAtLocation(stack.copy());
        level().playSound(null, blockPosition(), FremdeSounds.KAEFER_FUND.get(), SoundSource.NEUTRAL, 1f, 1f);
        return stack;
    }

    public int futterPause()
    {
        return futterPause;
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        // Eingeigelt haelt der Panzer zwei Drittel ab (nicht gegen Leere und Befehle)
        final float wirkt = eingeigelt() && !quelle.is(DamageTypes.FELL_OUT_OF_WORLD) && !quelle.is(DamageTypes.GENERIC_KILL) ? menge / 3f : menge;
        final boolean getroffen = super.hurt(quelle, wirkt);
        if (getroffen && !level().isClientSide() && !isTame())
        {
            einigeln = EINIGELN_TICKS;
            entityData.set(EINGEIGELT, true);
        }
        return getroffen;
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        if (futterPause > 0)
        {
            futterPause--;
        }
        if (flucht > 0)
        {
            flucht--;
        }
        if (einigeln > 0 && --einigeln == 0)
        {
            entityData.set(EINGEIGELT, false);
            flucht = FLUCHT_TICKS;
        }
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putInt("FutterPause", futterPause);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        futterPause = tag.getInt("FutterPause");
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return FremdeSounds.KAEFER_RUF.get();
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.KAEFER_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.KAEFER_TOD.get();
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new Bewegung<>(this, state -> {
            if (eingeigelt())
            {
                return state.setAndContinue(EINIGELN);
            }
            if (isInSittingPose())
            {
                return state.setAndContinue(DefaultAnimations.SIT);
            }
            return state.setAndContinue(state.isMoving() ? DefaultAnimations.WALK : DefaultAnimations.IDLE);
        }));
    }

    /**
     * Eingeigelt: still stehen, bis die Zeit um ist. Danach greift die Panik (Flucht).
     */
    private class EinigelnGoal extends Goal
    {
        EinigelnGoal()
        {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse()
        {
            return eingeigelt();
        }

        @Override
        public void start()
        {
            getNavigation().stop();
        }
    }
}
