package fantasyserver.fremde.welt;

import fantasyserver.fremde.Config;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Welten, in denen es die Fremde gibt (docs/fremde/14-dimensionen.md). Jede hat eigene Ringe, Unruhe und Zivilisation. In allen anderen
 * Dimensionen gibt es nichts davon ({@link #von} liefert dort {@code null}).
 */
public enum Welt
{
    OBERWELT("oberwelt", "Oberwelt", Level.OVERWORLD, List.of("Heimatland", "Grenzland", "Wildnis", "Tiefe Fremde", "Das Unbekannte")),
    NETHER("nether", "Nether", Level.NETHER, List.of("Die Schwelle", "Vorh\u00f6lle", "Aschenland", "Tiefe Glut", "Die Verdammnis")),
    END("end", "End", Level.END, List.of("Die Dracheninsel", "Splitterland", "Die Stille", "Tiefe Leere", "Das Vergessen"));

    private static final Welt[] WELTEN = values();

    /** Name in den Datendateien ("welt": "nether"). */
    private final String schluessel;
    private final String anzeige;
    private final ResourceKey<Level> dimension;
    private final List<String> ringe;

    Welt(final String schluessel, final String anzeige, final ResourceKey<Level> dimension, final List<String> ringe)
    {
        this.schluessel = schluessel;
        this.anzeige = anzeige;
        this.dimension = dimension;
        this.ringe = ringe;
    }

    public String schluessel()
    {
        return schluessel;
    }

    public String anzeige()
    {
        return anzeige;
    }

    public String ringName(final int ring)
    {
        return ringe.get(Math.max(0, Math.min(Ringe.ANZAHL - 1, ring)));
    }

    /** Uebersetzungsschluessel fuer den Namen eines Rings, mit ".zeile" dahinter fuer die kurze Zeile darunter. */
    public String ringText(final int ring)
    {
        return "ring.fremde." + (this == OBERWELT ? "" : schluessel + ".") + ring;
    }

    /** Beginn von Ring 1 bis 4. */
    public int[] ringGrenzen()
    {
        return switch (this)
        {
            case OBERWELT -> Config.ringGrenzen();
            case NETHER -> Config.netherGrenzen();
            case END -> Config.endGrenzen();
        };
    }

    /** Die Ringe des Endes liegen um die Dracheninsel, alle anderen um den Weltspawn. */
    public boolean umDenSpawn()
    {
        return this != END;
    }

    public boolean aktiv()
    {
        return switch (this)
        {
            case OBERWELT -> true;
            case NETHER -> Config.NETHER_AKTIV.get();
            case END -> Config.END_AKTIV.get();
        };
    }

    /** Hoechstens so viele Wesen um einen Spieler, ohne Ringfaktor. */
    public int obergrenze()
    {
        return switch (this)
        {
            case OBERWELT -> Config.SPAWNER_CAP_SPIELER.get();
            case NETHER -> Config.NETHER_CAP_SPIELER.get();
            case END -> Config.END_CAP_SPIELER.get();
        };
    }

    public int obergrenzeFeindlich()
    {
        return switch (this)
        {
            case OBERWELT -> Config.RUHE_CAP_FEINDLICH.get();
            case NETHER -> Config.NETHER_CAP_FEINDLICH.get();
            case END -> Config.END_CAP_FEINDLICH.get();
        };
    }

    public int obergrenzeGesamt()
    {
        return switch (this)
        {
            case OBERWELT -> Config.SPAWNER_CAP_GLOBAL.get();
            case NETHER -> Config.NETHER_CAP_GLOBAL.get();
            case END -> Config.END_CAP_GLOBAL.get();
        };
    }

    /** Punkte, ab denen eine Region voll zivilisiert ist. */
    public double zivilPunkteVoll()
    {
        return switch (this)
        {
            case OBERWELT -> Config.ZIVIL_PUNKTE_VOLL.get();
            case NETHER -> Config.NETHER_ZIVIL_PUNKTE_VOLL.get();
            case END -> Config.END_ZIVIL_PUNKTE_VOLL.get();
        };
    }

    /** Nur in der Oberwelt wandern die Arten, und Jahreszeit, Biom und Zivilisation verschieben ihre Front. */
    public boolean wandert()
    {
        return this == OBERWELT;
    }

    public ServerLevel level(final MinecraftServer server)
    {
        return aktiv() ? server.getLevel(dimension) : null;
    }

    /** @return die Welt zu dieser Dimension oder {@code null}, wenn es die Fremde dort nicht gibt */
    public static Welt von(final Level level)
    {
        for (final Welt w : WELTEN)
        {
            if (w.dimension == level.dimension())
            {
                return w.aktiv() ? w : null;
            }
        }
        return null;
    }

    /** @return die Welt mit diesem Schluessel oder {@code null} */
    public static Welt mitSchluessel(final String schluessel)
    {
        for (final Welt w : values())
        {
            if (w.schluessel.equals(schluessel))
            {
                return w;
            }
        }
        return null;
    }
}
