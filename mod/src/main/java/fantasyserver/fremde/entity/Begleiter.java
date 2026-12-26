package fantasyserver.fremde.entity;

import fantasyserver.fremde.bestiarium.Bestiarium;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.constant.DefaultAnimations;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Zaehmbare Begleiter (Welle 2: Frostwolf, Schneehermelin, Nebeleule). Gemeinsam:
 * <ul>
 *     <li>Zaehmen mit dem Zaehmfutter, Chance 1 zu {@link #zaehmChance()} pro Fuetterung. Herzen bei Erfolg, Rauch sonst.</li>
 *     <li>Der Besitzer laesst ihn mit leerer Hand sitzen oder aufstehen.</li>
 *     <li>Gezaehmte zaehlen nicht fuer Caps und Zurueckdraengen und despawnen nie.</li>
 * </ul>
 */
public abstract class Begleiter extends TamableAnimal implements GeoEntity, Variantentraeger
{
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    private static final net.minecraft.network.syncher.EntityDataAccessor<String> VARIANTE =
            net.minecraft.network.syncher.SynchedEntityData.defineId(Begleiter.class, net.minecraft.network.syncher.EntityDataSerializers.STRING);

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
    }

    protected Begleiter(final EntityType<? extends Begleiter> type, final Level level)
    {
        super(type, level);
    }

    /** Futter, mit dem er sich zaehmen laesst. */
    protected abstract boolean zaehmfutter(ItemStack stack);

    protected int zaehmChance()
    {
        return 3;
    }

    /** Ob er sich gerade zaehmen laesst (Frostwolf: nur als Welpe). */
    protected boolean zaehmbar()
    {
        return true;
    }

    @Override
    public boolean wild()
    {
        return !isTame();
    }

    @Override
    public boolean removeWhenFarAway(final double abstand)
    {
        return !isTame();
    }

    @Override
    public InteractionResult mobInteract(final Player spieler, final InteractionHand hand)
    {
        final ItemStack stack = spieler.getItemInHand(hand);
        if (!isTame() && zaehmbar() && zaehmfutter(stack))
        {
            if (!level().isClientSide())
            {
                usePlayerItem(spieler, hand, stack);
                zaehmversuch(spieler, getRandom().nextInt(zaehmChance()) == 0);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (!isTame())
        {
            return InteractionResult.PASS;
        }
        if (isOwnedBy(spieler) && stack.isEmpty() && hand == InteractionHand.MAIN_HAND)
        {
            if (!level().isClientSide())
            {
                setOrderedToSit(!isOrderedToSit());
                jumping = false;
                getNavigation().stop();
                Ziele.vergessen(this);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(spieler, hand);
    }

    /**
     * Kaempft er fuer den Besitzer gegen dieses Ziel? Wie beim Wolf nie gegen zahme Tiere (ausser sie greifen den Besitzer an),
     * Ruestungsstaender und Spieler, die der Besitzer nicht verletzen darf.
     */
    @Override
    public boolean wantsToAttack(final LivingEntity ziel, final LivingEntity herr)
    {
        if (ziel instanceof ArmorStand || zahmesTier(ziel) && !(ziel instanceof Mob m && m.getTarget() == herr))
        {
            return false;
        }
        return !(ziel instanceof Player p && herr instanceof Player h && !h.canHarmPlayer(p));
    }

    /** Wen seine Kuenste treffen (Odem, Sturz, Stich): nur Gegner. Nie Spieler, zahme Tiere, Dorfbewohner oder friedliches Vieh. */
    protected boolean kampfziel(final LivingEntity e)
    {
        if (e == this || !e.isAlive() || e instanceof Player || zahmesTier(e) || isAlliedTo(e))
        {
            return false;
        }
        return e instanceof net.minecraft.world.entity.monster.Enemy || e == getTarget() || e instanceof Mob m && m.getTarget() != null && m.getTarget() == getOwner()
                || getOwner() != null && getOwner().getLastHurtMob() == e;
    }

    /** Ein gezaehmtes Tier, gleich welcher Art. */
    public static boolean zahmesTier(final LivingEntity wer)
    {
        return wer instanceof TamableAnimal t && t.isTame() || wer instanceof AbstractHorse r && r.isTamed()
                || wer instanceof Aschkraehe k && k.zahm() || wer instanceof Moosbock b && b.zahm() || wer instanceof SeltenesWesen s && s.zahm()
                || wer instanceof KryptidWesen y && y.zahm();
    }

    /**
     * @param erfolg ob der Versuch gelingt (Zufall beim Fuettern, fest im Test)
     */
    public void zaehmversuch(final Player spieler, final boolean erfolg)
    {
        if (erfolg)
        {
            tame(spieler);
            getNavigation().stop();
            Ziele.vergessen(this);
            setOrderedToSit(false);
            setPersistenceRequired();
            Bestiarium.gezaehmt(this, spieler);
        }
        level().broadcastEntityEvent(this, erfolg ? (byte) 7 : (byte) 6);
    }

    /**
     * Sitzt, fliegt (in der Luft, falls das Modell eine Flug-Animation hat), laeuft oder steht.
     */
    protected AnimationController<Begleiter> bewegung(final boolean fliegt)
    {
        return new Bewegung<>(this, state -> {
            if (isInSittingPose())
            {
                return state.setAndContinue(DefaultAnimations.SIT);
            }
            if (fliegt && !onGround())
            {
                return state.setAndContinue(DefaultAnimations.FLY);
            }
            return state.setAndContinue(state.isMoving() ? DefaultAnimations.WALK : DefaultAnimations.IDLE);
        });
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

    /** Beendet den Schlag nach einigen Ticks, wie Monster es tut. Daran haengt {@link Animationen#angriff}. */
    @Override
    public void aiStep()
    {
        updateSwingTime();
        super.aiStep();
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache()
    {
        return cache;
    }
}
