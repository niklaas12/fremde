package fantasyserver.fremde.zivil;

import fantasyserver.fremde.Config;
import fantasyserver.fremde.unruhe.Unruhe;
import fantasyserver.fremde.unruhe.UnruheDaten;
import fantasyserver.fremde.welt.kompat.Kolonie;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Predicate;

/**
 * Zivilisation pro Region (docs/fremde/01-grundlagen.md, Abschnitt 8). Ergebnis ist ein Grad von 0 bis 1:
 * <ul>
 *     <li>Front-Bremse = Grad × zivilisation.maxFrontBremse (Startwert 1,5 Ringe)</li>
 *     <li>Unruhe: an bewohnten Orten (Startwert ab 30 %) steigt sie nie</li>
 * </ul>
 * Rechnung je Region (gleiche Regionen wie die Unruhe):
 * <ol>
 *     <li>Je Chunk und Gruppe zaehlen hoechstens {@code deckel_pro_chunk} Bloecke.</li>
 *     <li>Abnehmender Nutzen: Punkte der Gruppe = Gewicht × Wurzel(Anzahl in der Region).</li>
 *     <li>Mischung: 1 Kategorie 60 %, 2 Kategorien 80 %, alle drei (Licht, Werkstatt, Wohnen) 100 %.</li>
 *     <li>Grad = Punkte × Mischung / zivilisation.punkteFuerVoll, hoechstens 1.</li>
 * </ol>
 * Im Gebiet einer MineColonies-Kolonie gilt mindestens der Kolonie-Grad (abhaengig vom Rathauslevel).
 * <p>
 * Gezaehlt wird erst bei Bedarf und nur in Chunk-Sektionen, deren Palette einen Zivilisationsblock enthalten kann.
 * Setzen, Abbauen und Explosionen markieren den Chunk, er wird bei der naechsten Abfrage neu gezaehlt.
 * Zaehler mit Bloecken bleiben nach dem Entladen erhalten, leere werden verworfen. Ist der Chunk wieder geladen, wird neu gezaehlt:
 * Das korrigiert Aenderungen ohne Ereignis (Feuer, Kolben, andere Mods).
 */
public final class Zivilisation
{
    /**
     * @param punkte     Summe nach abnehmendem Nutzen
     * @param kategorien vorhandene Kategorien
     * @param mischung   0,6 / 0,8 / 1,0
     * @param grad       0 bis 1 aus den Bloecken
     * @param kolonie    0 bis 1 aus MineColonies (0 = keine Kolonie)
     */
    public record Bewertung(double punkte, TreeSet<String> kategorien, double mischung, double grad, double kolonie)
    {
        public double gesamt()
        {
            return Math.max(grad, kolonie);
        }
    }

    private static final Map<Long, int[]> ZAEHLER = new HashMap<>();
    /** Chunks, die seit der letzten Zaehlung entladen waren. */
    private static final Set<Long> VERALTET = new HashSet<>();

    private Zivilisation()
    {
    }

    // ---------------------------------------------------------------- Abfragen

    public static double grad(final ServerLevel level, final BlockPos pos)
    {
        return bewerte(level, pos).gesamt();
    }

    public static double frontBremse(final double grad)
    {
        return grad * Config.ZIVIL_MAX_FRONT.get();
    }

    public static Bewertung bewerte(final ServerLevel level, final BlockPos pos)
    {
        if (level.dimension() != Level.OVERWORLD)
        {
            return new Bewertung(0, new TreeSet<>(), 0, 0, 0);
        }
        final long region = Unruhe.region(pos);
        final Bewertung b = bewerte(regionSummen(level, region), ZivilRegister.gruppen(), Config.ZIVIL_PUNKTE_VOLL.get());
        final double kolonie = Kolonie.grad(level, pos);
        return new Bewertung(b.punkte(), b.kategorien(), b.mischung(), b.grad(), kolonie);
    }

    /**
     * Reine Rechnung (testbar).
     *
     * @param summen Anzahl je Gruppe in der Region, bereits je Chunk gedeckelt
     */
    public static Bewertung bewerte(final long[] summen, final List<ZivilRegister.Gruppe> gruppen, final double punkteFuerVoll)
    {
        double punkte = 0;
        final TreeSet<String> kategorien = new TreeSet<>();
        for (int i = 0; i < gruppen.size() && i < summen.length; i++)
        {
            if (summen[i] > 0)
            {
                final ZivilEintrag e = gruppen.get(i).eintrag();
                punkte += e.gewicht() * Math.sqrt(summen[i]);
                kategorien.add(e.kategorie());
            }
        }
        final double mischung = kategorien.isEmpty() ? 0 : 0.4 + 0.2 * kategorien.size();
        final double grad = Math.min(1.0, punkte * mischung / punkteFuerVoll);
        return new Bewertung(punkte, kategorien, mischung, grad, 0);
    }

    // ---------------------------------------------------------------- Zaehlen

    private static long[] regionSummen(final ServerLevel level, final long region)
    {
        final List<ZivilRegister.Gruppe> gruppen = ZivilRegister.gruppen();
        final long[] summen = new long[gruppen.size()];
        final int g = Unruhe.regionGroesse();
        final int x0 = UnruheDaten.regionX(region) * g;
        final int z0 = UnruheDaten.regionZ(region) * g;
        for (int cx = x0; cx < x0 + g; cx++)
        {
            for (int cz = z0; cz < z0 + g; cz++)
            {
                final int[] z = zaehler(level, cx, cz, gruppen);
                if (z == null)
                {
                    continue;
                }
                for (int i = 0; i < summen.length && i < z.length; i++)
                {
                    summen[i] += Math.min(z[i], gruppen.get(i).eintrag().deckelProChunk());
                }
            }
        }
        return summen;
    }

    private static int[] zaehler(final ServerLevel level, final int cx, final int cz, final List<ZivilRegister.Gruppe> gruppen)
    {
        final long key = ChunkPos.asLong(cx, cz);
        final int[] vorhanden = ZAEHLER.get(key);
        if (vorhanden != null && !VERALTET.contains(key))
        {
            return vorhanden;
        }
        final LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
        if (chunk == null)
        {
            return vorhanden;
        }
        final int[] neu = zaehle(chunk, gruppen);
        ZAEHLER.put(key, neu);
        VERALTET.remove(key);
        return neu;
    }

    public static int[] zaehle(final LevelChunk chunk, final List<ZivilRegister.Gruppe> gruppen)
    {
        final int[] z = new int[gruppen.size()];
        if (gruppen.isEmpty())
        {
            return z;
        }
        final Predicate<BlockState> irgendeine = ZivilRegister.irgendeine();
        for (final LevelChunkSection section : chunk.getSections())
        {
            if (section.hasOnlyAir() || !section.maybeHas(irgendeine))
            {
                continue;
            }
            for (int y = 0; y < 16; y++)
            {
                for (int x = 0; x < 16; x++)
                {
                    for (int zz = 0; zz < 16; zz++)
                    {
                        final BlockState s = section.getBlockState(x, y, zz);
                        if (!irgendeine.test(s))
                        {
                            continue;
                        }
                        for (int i = 0; i < z.length; i++)
                        {
                            if (gruppen.get(i).passt().test(s))
                            {
                                z[i]++;
                                break;
                            }
                        }
                    }
                }
            }
        }
        return z;
    }

    // ---------------------------------------------------------------- Aenderungen

    /**
     * Ein Block im Chunk hat sich geaendert: bei der naechsten Abfrage neu zaehlen.
     */
    public static void geaendert(final Level level, final BlockPos pos)
    {
        if (!level.isClientSide() && level.dimension() == Level.OVERWORLD)
        {
            ZAEHLER.remove(ChunkPos.asLong(pos.getX() >> 4, pos.getZ() >> 4));
        }
    }

    public static void entladen(final Level level, final ChunkPos pos)
    {
        if (!level.isClientSide() && level.dimension() == Level.OVERWORLD)
        {
            final int[] z = ZAEHLER.get(pos.toLong());
            if (z != null && java.util.Arrays.stream(z).allMatch(v -> v == 0))
            {
                ZAEHLER.remove(pos.toLong());
            }
            else if (z != null)
            {
                VERALTET.add(pos.toLong());
            }
        }
    }

    public static void allesNeuZaehlen()
    {
        ZAEHLER.clear();
        VERALTET.clear();
    }
}
