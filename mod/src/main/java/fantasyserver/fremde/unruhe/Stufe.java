package fantasyserver.fremde.unruhe;

import fantasyserver.fremde.Config;
import fantasyserver.fremde.Fremde;

import java.util.List;

/**
 * Stufen der Unruhe (docs/fremde/01-grundlagen.md, Abschnitt 7). Die Wirkungen kommen mit dem Spawner (M6).
 */
public enum Stufe
{
    STILL("Still"), WACHSAM("Wachsam"), UNRUHIG("Unruhig"), AUFGEWUEHLT("Aufgewühlt"), ERWACHT("Erwacht");

    public static final int[] STANDARD = {10, 30, 55, 80};

    private final String anzeige;

    Stufe(final String anzeige)
    {
        this.anzeige = anzeige;
    }

    public String anzeige()
    {
        return anzeige;
    }

    /**
     * @param grenzen Beginn von Wachsam, Unruhig, Aufgewuehlt, Erwacht
     */
    public static Stufe von(final double wert, final int[] grenzen)
    {
        Stufe s = STILL;
        for (int i = 0; i < grenzen.length && i < 4; i++)
        {
            if (wert >= grenzen[i])
            {
                s = values()[i + 1];
            }
        }
        return s;
    }

    public static Stufe von(final double wert)
    {
        return von(wert, grenzen());
    }

    public static int[] grenzen()
    {
        final List<? extends Integer> l = Config.UNRUHE_STUFEN.get();
        if (l.size() == 4)
        {
            final int[] g = l.stream().mapToInt(Integer::intValue).toArray();
            if (g[0] < g[1] && g[1] < g[2] && g[2] < g[3])
            {
                return g;
            }
        }
        Fremde.LOGGER.warn("unruhe.stufen braucht vier aufsteigende Werte, es gelten die Startwerte");
        return STANDARD;
    }
}
