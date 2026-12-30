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
    NETHER("nether", "Nether", Level.NETHER, List.of("Die Schwelle", "Vorh\u00f6lle", "Aschenland", "Tiefe Glut", "Die Verdammnis"));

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
        return this == OBERWELT ? Config.ringGrenzen() : Config.netherGrenzen();
    }

    /** Nur in der Oberwelt wandern die Arten, und Jahreszeit, Biom und Zivilisation verschieben ihre Front. */
    public boolean wandert()
    {
        return this == OBERWELT;
    }

    public ServerLevel level(final MinecraftServer server)
    {
        return this == OBERWELT || Config.NETHER_AKTIV.get() ? server.getLevel(dimension) : null;
    }

    /** @return die Welt zu dieser Dimension oder {@code null}, wenn es die Fremde dort nicht gibt */
    public static Welt von(final Level level)
    {
        if (level.dimension() == Level.OVERWORLD)
        {
            return OBERWELT;
        }
        return level.dimension() == Level.NETHER && Config.NETHER_AKTIV.get() ? NETHER : null;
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
