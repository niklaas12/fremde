package fantasyserver.fremde.entity;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animation.Animation;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.keyframe.BoneAnimation;
import software.bernie.geckolib.animation.keyframe.Keyframe;
import software.bernie.geckolib.animation.state.BoneSnapshot;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;

import java.util.Map;

/**
 * Controller fuer Stehen, Laufen, Schwimmen und Fliegen. Anders als der von Geckolib
 * <ul>
 *     <li>gilt schon langsames Gehen als Bewegung (Geckolib zeigt unter etwa 1,3 Bloecken je Sekunde die Ruhe, schwere Wesen glitten dann
 *     stehend dahin),</li>
 *     <li>laeuft der Gang so schnell, wie das Wesen vorankommt, damit die Fuesse weniger rutschen,</li>
 *     <li>schlagen Fluegel im Steigen schneller und im Sinken langsamer,</li>
 *     <li>bewegen sich Gleichartige nicht im Gleichtakt (eigener Beginn und leicht eigenes Tempo),</li>
 *     <li>laufen Schleifen ohne Stocken durch,</li>
 *     <li>drehen kreisende Teile beim Wechsel auf dem kuerzesten Weg zurueck.</li>
 * </ul>
 * Die Werte sind Startwerte.
 */
public final class Bewegung<T extends LivingEntity & GeoAnimatable> extends AnimationController<T>
{
    /** Ticks, in denen eine Bewegung in die naechste uebergeht. */
    public static final int UEBERGANG = 5;

    /** Ab so vielen Bloecken je Tick kommt ein Wesen voran. */
    private static final double SCHWELLE = 0.004;
    private static final double LANGSAMSTER_GANG = 0.7;
    private static final double SCHNELLSTER_GANG = 2.2;
    /** Kuerzer als so viele Ticks wird ein Doppelschritt nie, sonst flimmern kurze Beine. */
    private static final double KUERZESTER_SCHRITT = 6;
    /** Unter 1: Kurze Beine duerfen etwas rutschen, statt zu rasen. */
    private static final double ANPASSUNG = 0.6;

    private final double eigenart;
    private final int uebergang;
    private double zuletzt;
    private double stelle;
    private double tempo = 1;
    private boolean begonnen;
    private Animation gang;
    private double fusstempo;
    private int zuletztUnterwegs = -10;
    private Map<String, BoneSnapshot> haltung = Map.of();

    public Bewegung(final T wesen, final AnimationStateHandler<T> zustand)
    {
        this(wesen, UEBERGANG, zustand);
    }

    public Bewegung(final T wesen, final int uebergang, final AnimationStateHandler<T> zustand)
    {
        // Erst ohne Uebergang: Sonst biegt sich ein neu erscheinendes Wesen sichtbar aus der Grundstellung in seine Haltung
        super(wesen, "bewegung", 0, state -> {
            // Frisst oder schlaeft es, geht das im Stehen vor
            final Lebensweise.Tun tun = Lebensweise.tun(wesen);
            return tun != Lebensweise.Tun.NICHTS && !state.isMoving() && state.getController() instanceof Bewegung<?> b && b.kennt(tun)
                    ? state.setAndContinue(tun.anim) : zustand.handle(state);
        });
        this.uebergang = uebergang;
        eigenart = Mth.frac(wesen.getId() * 0.618);
    }

    @Override
    public void process(final GeoModel<T> modell, final AnimationState<T> state, final Map<String, GeoBone> knochen, final Map<String, BoneSnapshot> haltung,
                        final double zeit, final boolean streng)
    {
        this.haltung = haltung;
        super.process(modell, state, knochen, haltung, zeit, streng);
    }

    /** Hat das Modell diese Haltung? Ueber Tags kann ein Datenpaket sie auch Arten geben, die keine haben. */
    private boolean kennt(final Lebensweise.Tun tun)
    {
        return lastModel != null && lastModel.getAnimation(animatable, tun.name) != null;
    }

    @Override
    protected PlayState handleAnimationState(final AnimationState<T> state)
    {
        final AnimationState<T> eigen = new AnimationState<>(animatable, state.getLimbSwing(), state.getLimbSwingAmount(), state.getPartialTick(),
                unterwegs());
        eigen.animationTick = state.animationTick;
        final PlayState weiter = super.handleAnimationState(eigen.withController(this));
        if (getAnimationState() == State.TRANSITIONING && shouldResetTick)
        {
            haltung.values().forEach(Bewegung::kuerzesterWeg);
        }
        return weiter;
    }

    /** Kreisende Teile stehen mitten in einer Umdrehung. Ohne das wirbeln sie beim Wechsel der Bewegung den ganzen Weg zurueck. */
    private static void kuerzesterWeg(final BoneSnapshot k)
    {
        final BoneSnapshot ruhe = k.getBone().getInitialSnapshot();
        k.updateRotation(naechste(k.getRotX(), ruhe.getRotX()), naechste(k.getRotY(), ruhe.getRotY()), naechste(k.getRotZ(), ruhe.getRotZ()));
    }

    private static float naechste(final float winkel, final float ruhe)
    {
        return winkel - Mth.TWO_PI * Math.round((winkel - ruhe) / Mth.TWO_PI);
    }

    /** Ist das Wesen in den letzten Ticks vorangekommen? Im Wasser und in der Luft zaehlt auch Steigen und Sinken. */
    private boolean unterwegs()
    {
        final double x = animatable.getX() - animatable.xo;
        final double y = animatable.isInWater() || animatable.isNoGravity() ? animatable.getY() - animatable.yo : 0;
        final double z = animatable.getZ() - animatable.zo;
        if (x * x + y * y + z * z > SCHWELLE * SCHWELLE)
        {
            zuletztUnterwegs = animatable.tickCount;
        }
        return animatable.tickCount - zuletztUnterwegs <= 2;
    }

    /** Stelle in der Animation in Ticks. Geckolib rechnet Zeit mal Tempo, dabei springt die Haltung, sobald sich das Tempo aendert. */
    @Override
    protected double adjustTick(final double tick)
    {
        final double dauer = currentAnimation == null ? 0 : currentAnimation.animation().length();
        final boolean laeuft = getAnimationState() == State.RUNNING && dauer > 0;
        if (shouldResetTick)
        {
            super.adjustTick(tick);
            zuletzt = tick;
            if (laeuft && !begonnen)
            {
                begonnen = true;
                transitionLength(uebergang);
                stelle = currentAnimation.loopType() == Animation.LoopType.LOOP ? eigenart * dauer : 0;
            }
            else if (laeuft && stelle >= dauer)
            {
                stelle %= dauer;
            }
            else
            {
                stelle = 0;
            }
            return stelle;
        }
        final double vergangen = Mth.clamp(tick - zuletzt, 0, 10);
        zuletzt = tick;
        stelle += laeuft ? vergangen * tempo(vergangen) : vergangen;
        return stelle;
    }

    private double tempo(final double vergangen)
    {
        final Animation a = currentAnimation.animation();
        double ziel = 1;
        if (a.name().equals("move.walk") || a.name().equals("move.run"))
        {
            final double weg = Math.hypot(animatable.getX() - animatable.xo, animatable.getZ() - animatable.zo);
            final double oben = Mth.clamp(a.length() / KUERZESTER_SCHRITT, 1, SCHNELLSTER_GANG);
            ziel = Mth.clamp(Math.pow(weg / fusstempo(a), ANPASSUNG), LANGSAMSTER_GANG, oben);
        }
        else if (a.name().equals("move.fly"))
        {
            ziel = Mth.clamp(1 + 2.5 * (animatable.getY() - animatable.yo), 0.7, 1.6);
        }
        tempo += (ziel - tempo) * (1 - Math.pow(0.8, vergangen));
        return tempo * (0.94 + 0.12 * eigenart);
    }

    /**
     * Weg der Fuesse in Bloecken je Tick bei Tempo 1, aus Beinlaenge und Ausschlag im Modell. Ohne schwingende Beine zaehlt das
     * gemaechliche Gehtempo des Wesens.
     */
    private double fusstempo(final Animation a)
    {
        if (a == gang)
        {
            return fusstempo;
        }
        gang = a;
        double weit = 0;
        for (final BoneAnimation k : a.boneAnimations())
        {
            final var knochen = k.boneName().startsWith("leg") ? lastModel.getAnimationProcessor().getBone(k.boneName()) : null;
            if (knochen != null)
            {
                double min = 0;
                double max = 0;
                for (final Keyframe<?> f : k.rotationKeyFrames().xKeyframes())
                {
                    min = Math.min(min, f.endValue().get());
                    max = Math.max(max, f.endValue().get());
                }
                // Ein Fuss steht die halbe Schleife und schiebt dabei um die doppelte Schrittweite
                weit = Math.max(weit, 4 * knochen.getPivotY() / 16 * Math.sin(Math.min(1.2, (max - min) / 2)));
            }
        }
        final double gemaechlich = 1.3 * Mth.square(animatable.getAttributeValue(Attributes.MOVEMENT_SPEED));
        fusstempo = Math.max(0.005, weit > 0.1 ? weit / a.length() : gemaechlich);
        return fusstempo;
    }
}
