package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

/**
 * Mahr (Feenvolk, 2026-12-22). Erscheint nur bei Schlafenden fern von Siedlungen ({@link fantasyserver.fremde.kryptid.Feenvolk#drueckt}),
 * hockt auf dem Bett, bis der Schlaefer keuchend erwacht, und vergeht nach wenigen Sekunden oder beim ersten Schlag.
 */
public class Mahr extends NeutralesWesen implements Kryptid, Ereigniswesen
{
    public static final int DAUER = 100;
    private static final RawAnimation DRUECKEN = RawAnimation.begin().thenLoop("misc.druecken");

    public Mahr(final EntityType<? extends Mahr> type, final Level level)
    {
        super(type, level);
        xpReward = 0;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return net.minecraft.world.entity.PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 12)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.FOLLOW_RANGE, 16);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8f));
    }

    @Override
    public int spurForm()
    {
        return -1;
    }

    /** Zerfaellt zu Rauch. */
    public void vergehe()
    {
        if (level() instanceof ServerLevel sl)
        {
            sl.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 0.4, getZ(), 16, 0.3, 0.3, 0.3, 0.01);
            playSound(FremdeSounds.MAHR_TOD.get(), 0.8f, 0.7f);
        }
        discard();
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        if (!level().isClientSide() && quelle.getEntity() instanceof Player)
        {
            vergehe();
            return false;
        }
        return super.hurt(quelle, menge);
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (!level().isClientSide() && tickCount > DAUER && !Ereigniswesen.bleibt(this))
        {
            vergehe();
        }
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new Bewegung<>(this, state -> state.setAndContinue(state.isMoving() ? DefaultAnimations.WALK : DRUECKEN)));
    }
}
