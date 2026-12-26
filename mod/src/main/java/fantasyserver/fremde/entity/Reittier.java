package fantasyserver.fremde.entity;

import fantasyserver.fremde.bestiarium.Bestiarium;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Reittiere der Fremde (Welle 2: Sporenhirsch, Reifgams; Welle 4a: Riesenlaeufer). Gemeinsam:
 * <ul>
 *     <li>Wild scheu: fliehen vor Spielern, die nicht schleichen. Zureiten wie beim Pferd gibt es nicht.</li>
 *     <li>Zaehmen mit dem Zaehmfutter, Chance 1 zu {@link #zaehmChance()}. Danach mit Sattel reitbar (wie ein Pferd).</li>
 *     <li>Gezaehmte zaehlen nicht fuer Caps und Zurueckdraengen und despawnen nie. Keine Zucht.</li>
 *     <li>Feste Werte (keine zufaelligen Pferdewerte) und seltene Varianten wie alle Wesen.</li>
 * </ul>
 */
public abstract class Reittier extends AbstractHorse implements GeoEntity, Variantentraeger
{
    private static final net.minecraft.network.syncher.EntityDataAccessor<String> VARIANTE =
            net.minecraft.network.syncher.SynchedEntityData.defineId(Reittier.class, net.minecraft.network.syncher.EntityDataSerializers.STRING);
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    @Override
    protected void defineSynchedData(final net.minecraft.network.syncher.SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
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

    @Override
    public void addAdditionalSaveData(final net.minecraft.nbt.CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putString("Variante", variante());
    }

    @Override
    public void readAdditionalSaveData(final net.minecraft.nbt.CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        setzeVariante(tag.getString("Variante"));
        // Beim Grasen gespeichert: Ohne canEatGrass endete es nie
        setEating(false);
    }

    /** Feste Werte aus {@code attribute()} statt der zufaelligen Pferdewerte beim Spawnen. */
    @Override
    protected void randomizeAttributes(final net.minecraft.util.RandomSource zufall)
    {
    }

    protected Reittier(final EntityType<? extends Reittier> type, final Level level)
    {
        super(type, level);
    }

    protected abstract boolean zaehmfutter(ItemStack stack);

    protected int zaehmChance()
    {
        return 3;
    }

    /** Wild: vor diesem Spieler fliehen? */
    protected boolean scheutVor(final net.minecraft.world.entity.LivingEntity wer)
    {
        return !isTamed() && wer instanceof Player p && !p.isSpectator() && !p.isCreative() && !p.isShiftKeyDown()
                && !zaehmfutter(p.getMainHandItem()) && !zaehmfutter(p.getOffhandItem());
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.6));
        goalSelector.addGoal(3, new TemptGoal(this, 1.1, this::zaehmfutter, false));
        goalSelector.addGoal(5, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 6f));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        fluchtZiele();
    }

    /** Flucht vor Spielern (Standard: ausweichen). */
    protected void fluchtZiele()
    {
        goalSelector.addGoal(2, new net.minecraft.world.entity.ai.goal.AvoidEntityGoal<>(this, Player.class, 10f, 1.4, 1.8, this::scheutVor));
    }

    @Override
    protected void addBehaviourGoals()
    {
    }

    /** Kein Grasen wie beim Pferd: Dabei steht es 2,5 Sekunden reglos, auch mitten in der Flucht, und das Modell zeigt nichts davon. */
    @Override
    public boolean canEatGrass()
    {
        return false;
    }

    /** Kein Aufbaeumen wie beim Pferd: Getroffen stuende es eine Sekunde wie eingefroren, statt zu fliehen. */
    @Override
    protected boolean canPerformRearing()
    {
        return false;
    }

    @Override
    public boolean isFood(final ItemStack stack)
    {
        return zaehmfutter(stack);
    }

    @Override
    public InteractionResult mobInteract(final Player spieler, final InteractionHand hand)
    {
        final ItemStack stack = spieler.getItemInHand(hand);
        if (!isTamed() && !isBaby() && zaehmfutter(stack))
        {
            if (!level().isClientSide())
            {
                if (!spieler.getAbilities().instabuild)
                {
                    stack.shrink(1);
                }
                zaehmversuch(spieler, getRandom().nextInt(zaehmChance()) == 0);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (!isTamed())
        {
            return InteractionResult.PASS;
        }
        return super.mobInteract(spieler, hand);
    }

    public void zaehmversuch(final Player spieler, final boolean erfolg)
    {
        if (erfolg)
        {
            tameWithName(spieler);
            getNavigation().stop();
            setPersistenceRequired();
            Bestiarium.gezaehmt(this, spieler);
        }
        else
        {
            level().broadcastEntityEvent(this, (byte) 6);
        }
    }

    @Override
    public boolean wild()
    {
        return !isTamed();
    }

    @Override
    public boolean removeWhenFarAway(final double abstand)
    {
        return !isTamed();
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
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        Animationen.laufenUndAngriff(this, controllers, null);
    }

    /** Stimme nach der ID, siehe {@link fantasyserver.fremde.inhalt.FremdeSounds#stimme}. */
    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound()
    {
        return fantasyserver.fremde.inhalt.FremdeSounds.stimme(this, "ambient");
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(final net.minecraft.world.damagesource.DamageSource quelle)
    {
        return fantasyserver.fremde.inhalt.FremdeSounds.stimme(this, "hurt");
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound()
    {
        return fantasyserver.fremde.inhalt.FremdeSounds.stimme(this, "death");
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache()
    {
        return cache;
    }
}
