package fantasyserver.fremde.zivil;

import fantasyserver.fremde.Config;
import fantasyserver.fremde.unruhe.Unruhe;
import fantasyserver.fremde.unruhe.UnruheDaten;
import fantasyserver.fremde.welt.Welt;
import fantasyserver.fremde.welt.kompat.Kolonie;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;

import java.util.EnumMap;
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
 * Der Nether zaehlt getrennt, mit eigenen Gruppen (Portal, Schienen) und halb so vielen Punkten fuer voll. Was dort in den Teilen eines
 * von der Welt erzeugten Bauwerks steht, zaehlt nicht: Festungen sind voller Laternen und Truhen und gaelten sonst als bewohnt.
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

    /**
     * @param zaehler  je Chunk die Anzahl jeder Gruppe
     * @param veraltet Chunks, die seit der letzten Zaehlung entladen waren
     */
    private record Zaehlung(Map<Long, int[]> zaehler, Set<Long> veraltet)
    {
    }

    private static final Map<Welt, Zaehlung> ZAEHLUNGEN = new EnumMap<>(Welt.class);

    static
    {
        for (final Welt w : Welt.values())
        {
            ZAEHLUNGEN.put(w, new Zaehlung(new HashMap<>(), new HashSet<>()));
        }
    }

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
        final Welt welt = Welt.von(level);
        if (welt == null)
        {
            return new Bewertung(0, new TreeSet<>(), 0, 0, 0);
        }
        final long region = Unruhe.region(pos);
        final Bewertung b = bewerte(regionSummen(level, welt, region), ZivilRegister.gruppen(welt),
                (welt == Welt.NETHER ? Config.NETHER_ZIVIL_PUNKTE_VOLL : Config.ZIVIL_PUNKTE_VOLL).get());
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

    private static long[] regionSummen(final ServerLevel level, final Welt welt, final long region)
    {
        final List<ZivilRegister.Gruppe> gruppen = ZivilRegister.gruppen(welt);
        final long[] summen = new long[gruppen.size()];
        final int g = Unruhe.regionGroesse();
        final int x0 = UnruheDaten.regionX(region) * g;
        final int z0 = UnruheDaten.regionZ(region) * g;
        for (int cx = x0; cx < x0 + g; cx++)
        {
            for (int cz = z0; cz < z0 + g; cz++)
            {
                final int[] z = zaehler(level, ZAEHLUNGEN.get(welt), cx, cz, gruppen);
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

    private static int[] zaehler(final ServerLevel level, final Zaehlung alle, final int cx, final int cz, final List<ZivilRegister.Gruppe> gruppen)
    {
        final long key = ChunkPos.asLong(cx, cz);
        final int[] vorhanden = alle.zaehler().get(key);
        if (vorhanden != null && !alle.veraltet().contains(key))
        {
            return vorhanden;
        }
        final LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
        if (chunk == null)
        {
            return vorhanden;
        }
        final int[] neu = zaehle(chunk, gruppen);
        alle.zaehler().put(key, neu);
        alle.veraltet().remove(key);
        return neu;
    }

    public static int[] zaehle(final LevelChunk chunk, final List<ZivilRegister.Gruppe> gruppen)
    {
        final int[] z = new int[gruppen.size()];
        if (gruppen.isEmpty() || Welt.von(chunk.getLevel()) == null)
        {
            return z;
        }
        // Erst suchen, wenn der Chunk ueberhaupt passende Bloecke hat
        List<BoundingBox> bauwerke = null;
        final Predicate<BlockState> irgendeine = ZivilRegister.irgendeine(Welt.von(chunk.getLevel()));
        for (int nr = 0; nr < chunk.getSections().length; nr++)
        {
            final LevelChunkSection section = chunk.getSection(nr);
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
                        bauwerke = bauwerke == null ? bauwerke(chunk) : bauwerke;
                        for (int i = 0; i < z.length; i++)
                        {
                            if (gruppen.get(i).passt().test(s) && (bauwerke.isEmpty() || gruppen.get(i).eintrag().inBauwerken()
                                    || !imBauwerk(bauwerke, chunk.getPos().getBlockX(x), SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(nr), y),
                                    chunk.getPos().getBlockZ(zz))))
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

    /** Die Teile aller von der Welt erzeugten Bauwerke, die in diesen Chunk des Nethers ragen. In der Oberwelt leer: Doerfer zaehlen dort mit. */
    private static List<BoundingBox> bauwerke(final LevelChunk chunk)
    {
        if (!(chunk.getLevel() instanceof ServerLevel level) || Welt.von(level) != Welt.NETHER || !chunk.hasAnyStructureReferences())
        {
            return List.of();
        }
        final ChunkPos c = chunk.getPos();
        return level.structureManager().startsForStructure(c, s -> true).stream().flatMap(s -> s.getPieces().stream()).map(StructurePiece::getBoundingBox)
                .filter(b -> b.intersects(c.getMinBlockX(), c.getMinBlockZ(), c.getMaxBlockX(), c.getMaxBlockZ())).toList();
    }

    private static boolean imBauwerk(final List<BoundingBox> bauwerke, final int x, final int y, final int z)
    {
        for (final BoundingBox b : bauwerke)
        {
            if (x >= b.minX() && x <= b.maxX() && y >= b.minY() && y <= b.maxY() && z >= b.minZ() && z <= b.maxZ())
            {
                return true;
            }
        }
        return false;
    }

    // ---------------------------------------------------------------- Aenderungen

    /**
     * Ein Block im Chunk hat sich geaendert: bei der naechsten Abfrage neu zaehlen.
     */
    public static void geaendert(final Level level, final BlockPos pos)
    {
        final Welt welt = level.isClientSide() ? null : Welt.von(level);
        if (welt != null)
        {
            ZAEHLUNGEN.get(welt).zaehler().remove(ChunkPos.asLong(pos.getX() >> 4, pos.getZ() >> 4));
        }
    }

    /** Wie {@link #geaendert}, auch fuer die Nachbarchunks: fuer Portale, die ueber eine Chunkgrenze reichen koennen. */
    public static void umgebungGeaendert(final Level level, final BlockPos pos)
    {
        for (int dx = -16; dx <= 16; dx += 16)
        {
            for (int dz = -16; dz <= 16; dz += 16)
            {
                geaendert(level, pos.offset(dx, 0, dz));
            }
        }
    }

    public static void entladen(final Level level, final ChunkPos pos)
    {
        final Welt welt = level.isClientSide() ? null : Welt.von(level);
        if (welt != null)
        {
            final Zaehlung alle = ZAEHLUNGEN.get(welt);
            final int[] z = alle.zaehler().get(pos.toLong());
            if (z != null && java.util.Arrays.stream(z).allMatch(v -> v == 0))
            {
                alle.zaehler().remove(pos.toLong());
            }
            else if (z != null)
            {
                alle.veraltet().add(pos.toLong());
            }
        }
    }

    public static void allesNeuZaehlen()
    {
        ZAEHLUNGEN.values().forEach(z -> {
            z.zaehler().clear();
            z.veraltet().clear();
        });
    }
}
