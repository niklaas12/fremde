package fantasyserver.fremde.entity;

import net.minecraft.world.entity.LivingEntity;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

/**
 * Gemeinsame Animations-Controller. Namen der Animationen wie in werkzeuge/modelle.py.
 */
public final class Animationen
{
    public static final RawAnimation SPORE = RawAnimation.begin().thenPlay("attack.cast");

    private Animationen()
    {
    }

    public static <T extends LivingEntity & GeoAnimatable> void laufenUndAngriff(final T wesen, final AnimatableManager.ControllerRegistrar c,
                                                                                 final RawAnimation angriff)
    {
        c.add(laufen(wesen));
        if (angriff != null)
        {
            c.add(angriff(wesen, angriff));
        }
    }

    /** Steht oder laeuft. */
    public static <T extends LivingEntity & GeoAnimatable> AnimationController<T> laufen(final T wesen)
    {
        return new Bewegung<>(wesen, state -> state.setAndContinue(state.isMoving() ? DefaultAnimations.WALK : DefaultAnimations.IDLE));
    }

    /** Schwebt immer: zieht voran oder bleibt auf der Stelle. */
    public static <T extends LivingEntity & GeoAnimatable> AnimationController<T> schweben(final T wesen)
    {
        return new Bewegung<>(wesen, 8, state -> state.setAndContinue(state.isMoving() ? DefaultAnimations.FLY : DefaultAnimations.IDLE));
    }

    /**
     * Spielt den Angriff bei jedem Schlag einmal ganz ab. Der Controller von Geckolib bricht mit dem Ende von
     * {@code swinging} ab, also nach 6 Ticks. Das Wesen muss {@code updateSwingTime()} aufrufen (Monster tut es, sonst die
     * Basisklasse), sonst endet der erste Schlag nie und es folgt kein zweiter.
     */
    public static <T extends LivingEntity & GeoAnimatable> AnimationController<T> angriff(final T wesen, final RawAnimation angriff)
    {
        return new AnimationController<>(wesen, "Attack", 2, state -> {
            final AnimationController<T> c = state.getController();
            if (wesen.swinging || c.getCurrentRawAnimation() != null && c.getAnimationState() != AnimationController.State.STOPPED)
            {
                return state.setAndContinue(angriff);
            }
            c.forceAnimationReset();
            return PlayState.STOP;
        });
    }

    /**
     * Fliegt in der Luft, laeuft am Boden, sonst Leerlauf.
     */
    public static <T extends LivingEntity & GeoAnimatable> AnimationController<T> fliegenLaufen(final T wesen)
    {
        return new Bewegung<>(wesen, state -> {
            if (!wesen.onGround())
            {
                return state.setAndContinue(DefaultAnimations.FLY);
            }
            return state.setAndContinue(state.isMoving() ? DefaultAnimations.WALK : DefaultAnimations.IDLE);
        });
    }

    /**
     * Schwimmt im Wasser, laeuft an Land, sonst Leerlauf.
     */
    public static <T extends LivingEntity & GeoAnimatable> AnimationController<T> schwimmenLaufen(final T wesen)
    {
        return new Bewegung<>(wesen, state -> {
            if (wesen.isInWater())
            {
                return state.setAndContinue(state.isMoving() ? DefaultAnimations.SWIM : DefaultAnimations.IDLE);
            }
            return state.setAndContinue(state.isMoving() ? DefaultAnimations.WALK : DefaultAnimations.IDLE);
        });
    }

    public static <T extends LivingEntity & GeoAnimatable> AnimationController<T> ausloeser(final T wesen, final String name, final RawAnimation anim)
    {
        return new AnimationController<>(wesen, "ausloeser", 2, state -> PlayState.STOP).triggerableAnim(name, anim);
    }
}
