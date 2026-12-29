package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Bucketable;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Lichtqualle (Wildnis, passiv, Fangarmwesen). Treibt nachts in Gruppen durchs Meer und leuchtet.
 * <ul>
 *     <li>Nesselt bei Beruehrung: 1 Schaden und kurz Gift, hoechstens einmal je {@link #NESSEL_ABKLINGEN} Ticks.
 *     Wesen der Fremde nesselt sie nicht.</li>
 *     <li>Mit einem Wassereimer fangbar (Lichtquallen-Eimer). Eine aus dem Eimer ausgesetzte Qualle bleibt, zaehlt
 *     nicht fuer die Caps und gibt alle 10 bis 20 Minuten ein Lichtgelee ab.</li>
 * </ul>
 */
public class Lichtqualle extends WaterAnimal implements GeoEntity, FremdWesen, Bucketable
{
    public static final int NESSEL_ABKLINGEN = 20;
    public static final int GELEE_MIN = 12000;
    public static final int GELEE_MAX = 24000;
    private static final EntityDataAccessor<Boolean> AUS_EIMER = SynchedEntityData.defineId(Lichtqualle.class, EntityDataSerializers.BOOLEAN);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private Vec3 drift = Vec3.ZERO;
    private int driftZeit;
    private int nesselAbklingen;
    private int geleeZeit;

    public Lichtqualle(final EntityType<? extends Lichtqualle> type, final Level level)
    {
        super(type, level);
        geleeZeit = neueGeleeZeit();
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 8).add(Attributes.MOVEMENT_SPEED, 0.2);
    }

    /** Nachts treibt sie nach oben, tags in die Tiefe. */
    private double hub()
    {
        final int weg = Lebensweise.hat(this, "steigt_nachts") && !fromBucket() ? Lebensweise.tiefe(this) - getBlockY() : 0;
        return Math.abs(weg) < 4 ? 0 : 0.03 * Math.signum(weg);
    }

    private int neueGeleeZeit()
    {
        return GELEE_MIN + getRandom().nextInt(GELEE_MAX - GELEE_MIN + 1);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(AUS_EIMER, false);
    }

    @Override
    public boolean wild()
    {
        return !fromBucket();
    }

    // ---------------------------------------------------------------- Eimer

    @Override
    public boolean fromBucket()
    {
        return entityData.get(AUS_EIMER);
    }

    @Override
    public void setFromBucket(final boolean wert)
    {
        entityData.set(AUS_EIMER, wert);
        if (wert)
        {
            setPersistenceRequired();
        }
    }

    @Override
    public void saveToBucketTag(final ItemStack stack)
    {
        Bucketable.saveDefaultDataToBucketTag(this, stack);
    }

    @Override
    public void loadFromBucketTag(final CompoundTag tag)
    {
        Bucketable.loadDefaultDataFromBucketTag(this, tag);
    }

    @Override
    public ItemStack getBucketItemStack()
    {
        return new ItemStack(FremdeItems.LICHTQUALLEN_EIMER.get());
    }

    @Override
    public SoundEvent getPickupSound()
    {
        return SoundEvents.BUCKET_FILL_FISH;
    }

    @Override
    public boolean requiresCustomPersistence()
    {
        return super.requiresCustomPersistence() || fromBucket();
    }

    @Override
    public boolean removeWhenFarAway(final double abstand)
    {
        return !fromBucket() && !hasCustomName();
    }

    @Override
    protected InteractionResult mobInteract(final Player spieler, final InteractionHand hand)
    {
        final boolean wasser = spieler.getItemInHand(hand).is(net.minecraft.world.item.Items.WATER_BUCKET);
        final InteractionResult r = Bucketable.bucketMobPickup(spieler, hand, this).orElse(null);
        if (r != null)
        {
            if (wasser && !level().isClientSide())
            {
                fantasyserver.fremde.bestiarium.Bestiarium.gezaehmt(this, spieler);
            }
            return r;
        }
        return super.mobInteract(spieler, hand);
    }

    // ---------------------------------------------------------------- Treiben

    @Override
    public void travel(final Vec3 eingabe)
    {
        // Nur auf dem Server: Der Client bekommt die Position, sonst bewegte er sie doppelt
        if (isControlledByLocalInstance() && isInWater())
        {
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
        if (isInWater())
        {
            if (--driftZeit <= 0)
            {
                driftZeit = 60 + getRandom().nextInt(60);
                drift = new Vec3((getRandom().nextFloat() - 0.5) * 0.06, (getRandom().nextFloat() - 0.45) * 0.04 + hub(),
                        (getRandom().nextFloat() - 0.5) * 0.06);
            }
            // Nicht aus dem Wasser treiben
            if (!isEyeInFluid(FluidTags.WATER) && drift.y > 0)
            {
                drift = new Vec3(drift.x, -Math.abs(drift.y), drift.z);
            }
            setDeltaMovement(getDeltaMovement().add(drift.scale(0.1)));
            if (drift.horizontalDistanceSqr() > 1.0E-5)
            {
                setYRot((float) (Mth.atan2(drift.z, drift.x) * Mth.RAD_TO_DEG) - 90f);
                yBodyRot = getYRot();
            }
        }
        if (nesselAbklingen > 0)
        {
            nesselAbklingen--;
        }
        else
        {
            nesseln();
        }
        if (fromBucket() && --geleeZeit <= 0)
        {
            geleeAbgeben();
        }
    }

    /**
     * Nesselt alle, die sie gerade beruehren (keine Wesen der Fremde, keine Spieler im Kreativmodus).
     *
     * @return Anzahl genesselter
     */
    public int nesseln()
    {
        int n = 0;
        for (final LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.2), this::nesseltVor))
        {
            if (e.hurt(damageSources().mobAttack(this), 1.0f))
            {
                e.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 0), this);
                n++;
            }
        }
        if (n > 0)
        {
            nesselAbklingen = NESSEL_ABKLINGEN;
            playSound(FremdeSounds.LICHTQUALLE_NESSELN.get(), 0.8f, 1f);
        }
        return n;
    }

    private boolean nesseltVor(final LivingEntity e)
    {
        if (e == this || e instanceof FremdWesen || !e.isAlive())
        {
            return false;
        }
        return !(e instanceof Player p) || !p.isCreative() && !p.isSpectator();
    }

    /**
     * Gibt ein Lichtgelee ab (ausgesetzte Quallen, alle {@link #GELEE_MIN} bis {@link #GELEE_MAX} Ticks).
     */
    public ItemEntity geleeAbgeben()
    {
        geleeZeit = neueGeleeZeit();
        level().playSound(null, blockPosition(), FremdeSounds.LICHTQUALLE_GELEE.get(), SoundSource.NEUTRAL, 0.6f, 1f);
        return spawnAtLocation(FremdeItems.LICHTGELEE_ITEM.get());
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("FromBucket", fromBucket());
        tag.putInt("GeleeZeit", geleeZeit);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        setFromBucket(tag.getBoolean("FromBucket"));
        if (tag.contains("GeleeZeit"))
        {
            geleeZeit = tag.getInt("GeleeZeit");
        }
    }

    // ---------------------------------------------------------------- Sounds und Animation

    @Override
    protected SoundEvent getAmbientSound()
    {
        return FremdeSounds.LICHTQUALLE_RUF.get();
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.LICHTQUALLE_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.LICHTQUALLE_TOD.get();
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar c)
    {
        c.add(Animationen.schwimmenLaufen(this));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache()
    {
        return cache;
    }
}
