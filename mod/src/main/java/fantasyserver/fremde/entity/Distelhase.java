package fantasyserver.fremde.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Distelhase (Grenzland, passiv). Sehr schnell, haelt Abstand zu Spielern und schlaegt bei Gefahr Haken.
 */
public class Distelhase extends PathfinderMob implements GeoEntity, FremdWesen
{
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public Distelhase(final EntityType<? extends Distelhase> type, final Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 6).add(Attributes.MOVEMENT_SPEED, 0.36);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 2.2));
        goalSelector.addGoal(2, new AvoidEntityGoal<>(this, Player.class, p -> !p.isSpectator() && !((Player) p).isCreative(), 10f, 1.6, 2.2,
                p -> true));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    public void tick()
    {
        super.tick();
        // Haken schlagen: auf der Flucht ab und zu ein Seitensprung
        if (!level().isClientSide() && onGround() && getNavigation().isInProgress() && getRandom().nextInt(25) == 0 && aufDerFlucht())
        {
            final double seite = getRandom().nextBoolean() ? 1 : -1;
            final double yaw = Math.toRadians(getYRot());
            setDeltaMovement(getDeltaMovement().add(Math.cos(yaw) * 0.5 * seite, 0.25, Math.sin(yaw) * 0.5 * seite));
        }
    }

    /** Flieht er gerade, vor einem Spieler oder nach einem Treffer? */
    public boolean aufDerFlucht()
    {
        return goalSelector.getAvailableGoals().stream()
                .anyMatch(g -> g.isRunning() && (g.getGoal() instanceof PanicGoal || g.getGoal() instanceof AvoidEntityGoal<?>));
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound()
    {
        return fantasyserver.fremde.inhalt.FremdeSounds.DISTELHASE_RUF.get();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(final net.minecraft.world.damagesource.DamageSource quelle)
    {
        return fantasyserver.fremde.inhalt.FremdeSounds.DISTELHASE_SCHMERZ.get();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound()
    {
        return fantasyserver.fremde.inhalt.FremdeSounds.DISTELHASE_TOD.get();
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
