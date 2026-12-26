package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.control.SmoothSwimmingLookControl;
import net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Basis fuer Wesen, die nur im Wasser leben (Hoehlenaal, Riffschlinger, Grundrochen, Glockenweberin): weiche Schwimmsteuerung,
 * Wegfindung im Wasser, Stimme nach der ID ({@link FremdeSounds#stimme}). An Land zappeln sie und ersticken wie Fische, nur die
 * Glockenweberin nicht.
 * Animationen: {@code misc.idle}, {@code move.swim}, {@code move.walk} (an Land).
 */
public abstract class Schwimmwesen extends WaterAnimal implements GeoEntity, FremdWesen
{
    /** So oft (Ticks) wird der Weg zum Ziel neu gesucht. */
    protected static final int WEG_TAKT = 5;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    protected Schwimmwesen(final EntityType<? extends Schwimmwesen> type, final Level level)
    {
        super(type, level);
        moveControl = new SmoothSwimmingMoveControl(this, 85, 10, 0.02f, 0.1f, true);
        lookControl = new SmoothSwimmingLookControl(this, 10);
    }

    @Override
    protected PathNavigation createNavigation(final Level level)
    {
        return new WaterBoundPathNavigation(this, level);
    }

    @Override
    public void travel(final Vec3 eingabe)
    {
        if (isControlledByLocalInstance() && isInWater())
        {
            // SmoothSwimmingMoveControl hebt sie jeden Tick um 0.005 an: ausgleichen, sonst steigen sie in Ruhe zur Oberflaeche
            setDeltaMovement(getDeltaMovement().add(0, -0.005, 0));
            moveRelative(getSpeed(), eingabe);
            move(MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(0.9));
            return;
        }
        super.travel(eingabe);
    }

    /** Beendet den Schlag nach einigen Ticks, wie Monster es tut. Daran haengt {@link Animationen#angriff}. */
    @Override
    public void aiStep()
    {
        updateSwingTime();
        super.aiStep();
        if (zappelt() && !level().isClientSide() && isEffectiveAi() && isAlive() && !isInWater() && onGround() && verticalCollision)
        {
            // zappelt an Land wie ein Fisch und kommt so vielleicht zurueck ins Wasser
            setDeltaMovement(getDeltaMovement().add((getRandom().nextFloat() * 2 - 1) * 0.05, 0.4, (getRandom().nextFloat() * 2 - 1) * 0.05));
            setOnGround(false);
            hasImpulse = true;
            playSound(SoundEvents.COD_FLOP, getSoundVolume(), getVoicePitch());
        }
    }

    /** Ob es an Land zappelt wie ein Fisch (die Glockenweberin laeuft). */
    protected boolean zappelt()
    {
        return true;
    }

    /**
     * Schwimmt dem Ziel nach, bis in seinen Block (nicht nur daneben, das reicht fuer kurze Bisse nicht). Der Weg wird nur alle
     * {@link #WEG_TAKT} Ticks neu gesucht. Jeden Tick aufrufen.
     */
    protected void hinterher(final LivingEntity ziel, final double tempo)
    {
        if (tickCount % WEG_TAKT == 0)
        {
            getNavigation().moveTo(ziel.getX(), ziel.getY(), ziel.getZ(), 0, tempo);
        }
    }

    /** Ziel fuer Angriffe: Lebewesen im Wasser, keine Wesen der Fremde, keine kreativen Spieler. */
    public static boolean beute(final LivingEntity e)
    {
        if (!e.isAlive() || !e.isInWater() || e instanceof FremdWesen)
        {
            return false;
        }
        return !(e instanceof Player p) || !p.isCreative() && !p.isSpectator();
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
