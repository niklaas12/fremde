package fantasyserver.fremde.unruhe;

import fantasyserver.fremde.welt.FremdeDaten;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Unruhe aller Regionen einer Welt (fremde_unruhe.dat im data-Ordner ihrer Dimension), docs/fremde/01-grundlagen.md, Abschnitt 7.
 * <p>
 * Zeitbasis sind die aktiven Ticks aus {@link FremdeDaten} (nur Ticks mit Spielern online). Gespeichert werden je Region
 * der Wert, der Tick dieses Werts und der Tick der letzten Tat. Der Abbau wird erst beim Lesen berechnet.
 */
public class UnruheDaten extends SavedData
{
    public static final double MAX = 100.0;
    private static final String NAME = "fremde_unruhe";
    /** Unter diesem Wert wird eine Region beim Speichern vergessen. */
    private static final double VERGESSEN_UNTER = 0.5;

    /**
     * @param wert            Unruhe zum Tick {@code stand}
     * @param stand           aktiver Tick, zu dem {@code wert} galt
     * @param letzteTat aktiver Tick der letzten Tat, -1 = nie
     */
    public record Eintrag(double wert, long stand, long letzteTat)
    {
    }

    private final Map<Long, Eintrag> regionen = new HashMap<>();

    /** Unruhe der Oberwelt. */
    public static UnruheDaten get(final MinecraftServer server)
    {
        return get(server.overworld());
    }

    /** Jede Welt hat ihre eigene Datei. */
    public static UnruheDaten get(final ServerLevel level)
    {
        return level.getDataStorage().computeIfAbsent(new Factory<>(UnruheDaten::new, UnruheDaten::laden, null), NAME);
    }

    // ---------------------------------------------------------------- Regionen

    public static long region(final int regionX, final int regionZ)
    {
        return ((long) regionX << 32) | (regionZ & 0xFFFFFFFFL);
    }

    public static int regionX(final long region)
    {
        return (int) (region >> 32);
    }

    public static int regionZ(final long region)
    {
        return (int) region;
    }

    public static long regionVonChunk(final int chunkX, final int chunkZ, final int groesse)
    {
        return region(Math.floorDiv(chunkX, groesse), Math.floorDiv(chunkZ, groesse));
    }

    // ---------------------------------------------------------------- Werte

    /**
     * Unruhe der Region zum aktiven Tick {@code jetzt}, mit Schonfrist und Halbwertszeit.
     */
    public double wert(final long region, final long jetzt, final Regeln r)
    {
        final Eintrag e = regionen.get(region);
        return e == null ? 0.0 : abgebaut(e, jetzt, r);
    }

    static double abgebaut(final Eintrag e, final long jetzt, final Regeln r)
    {
        final long schonfristEnde = e.letzteTat() < 0 ? Long.MIN_VALUE
                : e.letzteTat() + (long) (r.schonfristTage() * FremdeDaten.TICKS_PRO_TAG);
        final long abbauAb = Math.max(e.stand(), schonfristEnde);
        if (jetzt <= abbauAb)
        {
            return e.wert();
        }
        final double tage = (jetzt - abbauAb) / (double) FremdeDaten.TICKS_PRO_TAG;
        return e.wert() * Math.pow(0.5, tage / r.halbwertszeit());
    }

    /**
     * Erhoeht die Unruhe einer Region. Die Schonfrist startet neu.
     */
    public void erhoehe(final long region, final double punkte, final long jetzt, final Regeln r)
    {
        final Eintrag alt = regionen.get(region);
        final double neu = Math.min(MAX, (alt == null ? 0.0 : abgebaut(alt, jetzt, r)) + punkte);
        regionen.put(region, new Eintrag(neu, jetzt, jetzt));
        setDirty();
    }

    /**
     * Admin-Befehl: setzt den Wert. Die Schonfrist startet neu, damit der Wert nicht sofort abfaellt.
     */
    public void setze(final long region, final double wert, final long jetzt)
    {
        regionen.put(region, new Eintrag(Math.max(0, Math.min(MAX, wert)), jetzt, jetzt));
        setDirty();
    }

    public Eintrag eintrag(final long region)
    {
        return regionen.get(region);
    }

    public int anzahl()
    {
        return regionen.size();
    }

    // ---------------------------------------------------------------- Speichern

    public static UnruheDaten laden(final CompoundTag tag, final HolderLookup.Provider provider)
    {
        final UnruheDaten d = new UnruheDaten();
        final ListTag liste = tag.getList("regionen", Tag.TAG_COMPOUND);
        for (int i = 0; i < liste.size(); i++)
        {
            final CompoundTag e = liste.getCompound(i);
            d.regionen.put(region(e.getInt("x"), e.getInt("z")), new Eintrag(e.getDouble("wert"), e.getLong("stand"), e.getLong("anwesend")));
        }
        return d;
    }

    @Override
    public CompoundTag save(final CompoundTag tag, final HolderLookup.Provider provider)
    {
        final ListTag liste = new ListTag();
        for (final Map.Entry<Long, Eintrag> e : regionen.entrySet())
        {
            final CompoundTag c = new CompoundTag();
            c.putInt("x", regionX(e.getKey()));
            c.putInt("z", regionZ(e.getKey()));
            c.putDouble("wert", e.getValue().wert());
            c.putLong("stand", e.getValue().stand());
            // Name aus der Zeit, als Anwesenheit zaehlte: bleibt, damit alte Welten lesbar sind
            c.putLong("anwesend", e.getValue().letzteTat());
            liste.add(c);
        }
        tag.put("regionen", liste);
        return tag;
    }

    /**
     * Vergisst Regionen, deren Unruhe praktisch abgebaut ist. Haelt die Datei klein.
     *
     * @return Anzahl entfernter Regionen
     */
    public int aufraeumen(final long jetzt, final Regeln r)
    {
        final List<Long> weg = new ArrayList<>();
        regionen.forEach((k, e) -> {
            if (abgebaut(e, jetzt, r) < VERGESSEN_UNTER && jetzt > e.letzteTat())
            {
                weg.add(k);
            }
        });
        weg.forEach(regionen::remove);
        if (!weg.isEmpty())
        {
            setDirty();
        }
        return weg.size();
    }
}
