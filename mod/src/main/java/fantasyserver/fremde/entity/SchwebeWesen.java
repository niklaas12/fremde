package fantasyserver.fremde.entity;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animation.AnimatableManager;

/**
 * Schwebende Geister (Lichtgeister der Tiefen Fremde): neutral, ohne Schwerkraft, kein Fallschaden.
 * <p>
 * Gereizt bleiben sie {@link #ZORN_TICKS} Ticks boese, danach vergessen sie den Angreifer, wenn er sie nicht wieder trifft.
 */
public abstract class SchwebeWesen extends NeutralesWesen implements FremdWesen
{
    public static final int ZORN_TICKS = 400;
    private int zorn;

    protected SchwebeWesen(final EntityType<? extends SchwebeWesen> type, final Level level)
    {
        super(type, level);
        moveControl = new FlyingMoveControl(this, 10, true);
        setNoGravity(true);
    }

    @Override
    protected PathNavigation createNavigation(final Level level)
    {
        final FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        return nav;
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(5, new WaterAvoidingRandomFlyingGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
    }

    /** Macht das Wesen fuer {@link #ZORN_TICKS} Ticks boese auf den Spieler. Wer nicht angreifbar ist (kreativ, friedlich), bleibt verschont. */
    public void erzuernen(final Player spieler)
    {
        if (!canAttack(spieler))
        {
            return;
        }
        zorn = ZORN_TICKS;
        setTarget(spieler);
    }

    public int zorn()
    {
        return zorn;
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean ok = super.hurt(quelle, menge);
        if (ok && quelle.getEntity() instanceof Player)
        {
            zorn = ZORN_TICKS;
        }
        return ok;
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        if (getTarget() != null)
        {
            if (zorn <= 0)
            {
                zorn = ZORN_TICKS;
            }
            else if (--zorn == 0)
            {
                Ziele.vergessen(this);
            }
        }
        else
        {
            // Kein Rest fuer das naechste Ziel: Jeder neue Anlass zaehlt voll
            zorn = 0;
        }
    }

    @Override
    public boolean causeFallDamage(final float distanz, final float faktor, final DamageSource quelle)
    {
        return false;
    }

    @Override
    protected void checkFallDamage(final double y, final boolean amBoden, final net.minecraft.world.level.block.state.BlockState zustand,
                                   final net.minecraft.core.BlockPos pos)
    {
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(Animationen.schweben(this));
    }
}
