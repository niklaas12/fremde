package fantasyserver.fremde.spawn;

import fantasyserver.fremde.Config;
import fantasyserver.fremde.wesen.WesenDefinition;

/**
 * Ruhe fuer Bauende (docs/fremde/01-grundlagen.md, Abschnitt 10a): Wer lieber baut als jagt, soll das in Ruhe tun koennen.
 * <ul>
 *     <li>Bewohnt: ab einem Zivilisationsgrad von {@code ruhe.bewohntAb} (Startwert 0,3) gibt es keine Eliten, keine
 *         feindlichen Wesen bei Licht, und die Unruhe steigt nicht. Bauen zaehlt nirgends.</li>
 *     <li>Feindliche Spawns werden mit der Zivilisation seltener, bis auf einen kleinen Rest.</li>
 *     <li>Hoechstens wenige feindliche Wesen gleichzeitig um einen Spieler.</li>
 * </ul>
 */
public final class Ruhe
{
    private Ruhe()
    {
    }

    public static boolean feindlich(final WesenDefinition def)
    {
        return "feindlich".equals(def.daten().verhalten());
    }

    public static boolean bewohnt(final double zivilGrad)
    {
        return zivilGrad >= Config.RUHE_SCHWELLE.get();
    }

    /**
     * Anteil feindlicher Spawns, die an einem Ort mit dieser Zivilisation tatsaechlich stattfinden (1 = alle).
     */
    public static double feindAnteil(final double zivilGrad, final double proGrad, final double minimum)
    {
        return Math.max(minimum, Math.min(1.0, 1.0 - zivilGrad * proGrad));
    }

    public static double feindAnteil(final double zivilGrad)
    {
        return feindAnteil(zivilGrad, Config.RUHE_FEIND_PRO_GRAD.get(), Config.RUHE_FEIND_MIN.get());
    }
}
