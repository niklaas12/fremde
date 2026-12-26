package fantasyserver.fremde.entity;

import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Mob;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Einzelne Regungen stehender und sitzender Drachen: umsehen, gaehnen, sich schuetteln, wittern, scharren, die Schwingen lueften. Eine Schleife
 * fiele auf, deshalb waehlt jeder Drache nach einer zufaelligen Pause selbst, nie zweimal dieselbe nacheinander. Laeuft nur im Client.
 * Die Animationen heissen misc.regung_* und misc.sitzt_* (werkzeuge/modelle.py, _drachenregungen). Startwerte.
 */
public final class Regung<T extends Mob & GeoAnimatable>
{
    public static final int PAUSE_MIN = 240;
    public static final int PAUSE_MAX = 900;

    public enum Lage
    {
        KEINE, STEHT, SITZT
    }

    /** Eine Regung mit ihrer Laenge in Ticks. */
    public record Art(String name, int ticks, RawAnimation anim)
    {
        static Art von(final String name, final int ticks)
        {
            return new Art(name, ticks, RawAnimation.begin().thenPlay(name));
        }
    }

    private static final Art SCHWINGEN = Art.von("misc.regung_schwingen", 92);
    private static final List<Art> STEHEND = List.of(Art.von("misc.regung_blick_links", 100), Art.von("misc.regung_blick_rechts", 100), Art.von("misc.regung_gaehnen", 80),
            Art.von("misc.regung_schuetteln", 44), Art.von("misc.regung_schwanz", 60), Art.von("misc.regung_wittern", 104), Art.von("misc.regung_scharren", 56));
    private static final List<Art> SITZEND = List.of(Art.von("misc.sitzt_blick_links", 100), Art.von("misc.sitzt_blick_rechts", 100), Art.von("misc.sitzt_gaehnen", 80),
            Art.von("misc.sitzt_schuetteln", 44), Art.von("misc.sitzt_schwanz", 60));

    private final T wesen;
    private final Supplier<Lage> lage;
    private final RandomSource zufall = RandomSource.create();
    private final boolean fluegel;
    private Lage vorher = Lage.KEINE;
    private Art laeuft;
    private Art letzte;
    private int bis;
    private int naechste;
    private int zuletztBewegt;

    private Regung(final T wesen, final Supplier<Lage> lage, final boolean fluegel)
    {
        this.wesen = wesen;
        this.lage = lage;
        this.fluegel = fluegel;
    }

    /** Der Controller. Er gehoert hinter {@link Bewegung} und vor die Angriffe. */
    public static <T extends Mob & GeoAnimatable> AnimationController<T> von(final T wesen, final Supplier<Lage> lage, final boolean fluegel)
    {
        final Regung<T> r = new Regung<>(wesen, lage, fluegel);
        return new AnimationController<>(wesen, "regung", 6, r::waehle);
    }

    /** Alle Regungen dieser Lage. */
    public static List<Art> arten(final Lage lage, final boolean fluegel)
    {
        final List<Art> aus = new ArrayList<>(lage == Lage.STEHT ? STEHEND : lage == Lage.SITZT ? SITZEND : List.of());
        if (lage == Lage.STEHT && fluegel)
        {
            aus.add(SCHWINGEN);
        }
        return aus;
    }

    private PlayState waehle(final AnimationState<T> state)
    {
        final int jetzt = wesen.tickCount;
        final double x = wesen.getX() - wesen.xo;
        final double z = wesen.getZ() - wesen.zo;
        if (x * x + z * z > 1.0E-5)
        {
            zuletztBewegt = jetzt;
        }
        final Lage neu = jetzt - zuletztBewegt < 10 && jetzt >= 10 ? Lage.KEINE : lage.get();
        if (neu != vorher)
        {
            vorher = neu;
            laeuft = null;
            naechste = jetzt + pause();
        }
        if (laeuft != null && jetzt < bis)
        {
            return state.setAndContinue(laeuft.anim());
        }
        if (laeuft != null)
        {
            laeuft = null;
            naechste = jetzt + pause();
        }
        if (neu == Lage.KEINE || jetzt < naechste)
        {
            return PlayState.STOP;
        }
        final List<Art> wahl = arten(neu, fluegel);
        wahl.remove(letzte);
        laeuft = wahl.get(zufall.nextInt(wahl.size()));
        letzte = laeuft;
        bis = jetzt + laeuft.ticks();
        state.getController().forceAnimationReset();
        return state.setAndContinue(laeuft.anim());
    }

    private int pause()
    {
        return PAUSE_MIN + zufall.nextInt(PAUSE_MAX - PAUSE_MIN);
    }
}
