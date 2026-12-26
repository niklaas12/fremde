package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Basis der Wesen ueber den Wolken: frei fliegend ohne Wegfindung ({@link Flugsteuerung}), merkt sich seine Flughoehe, nimmt keinen
 * Fallschaden und verschwindet erst ausser Sichtweite. Das Verhalten kommt in {@code customServerAiStep}.
 */
public abstract class Wolkenwesen extends PathfinderMob implements GeoEntity, Wolkenbewohner
{
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    /** Flughoehe, {@code NaN} bis zum ersten Tick. Wird gespeichert. */
    protected double hoehe = Double.NaN;

    protected Wolkenwesen(final EntityType<? extends Wolkenwesen> type, final Level level)
    {
        super(type, level);
        moveControl = new Flugsteuerung(this);
        setNoGravity(true);
    }

    @Override
    protected void registerGoals()
    {
    }

    /** Blickrichtung weg von jemandem, fuer die Flucht. Ohne Verursacher zufaellig. */
    protected float kursWegVon(final Entity von)
    {
        return von == null ? getRandom().nextFloat() * 360f
                : (float) (Mth.atan2(getZ() - von.getZ(), getX() - von.getX()) * Mth.RAD_TO_DEG) - 90f;
    }

    @Override
    public boolean removeWhenFarAway(final double abstandQuadrat)
    {
        return abstandQuadrat > SICHTWEITE_QUADRAT;
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        if (!Double.isNaN(hoehe))
        {
            tag.putDouble("Hoehe", hoehe);
        }
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Hoehe"))
        {
            hoehe = tag.getDouble("Hoehe");
        }
    }

    @Override
    public boolean causeFallDamage(final float distanz, final float faktor, final DamageSource quelle)
    {
        return false;
    }

    @Override
    protected void checkFallDamage(final double y, final boolean amBoden, final BlockState zustand, final BlockPos pos)
    {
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
        controllers.add(Animationen.fliegenLaufen(this));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache()
    {
        return cache;
    }
}
