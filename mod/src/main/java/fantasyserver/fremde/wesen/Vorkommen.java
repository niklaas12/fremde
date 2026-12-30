package fantasyserver.fremde.wesen;

import fantasyserver.fremde.Config;
import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.welt.Kataklysmus;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

/**
 * Wo und wie haeufig ein Wesen gerade vorkommt (docs/fremde/01-grundlagen.md, Abschnitte 5 und 6; Kataklysmen: 04).
 * <pre>
 * Effektive Front = Grundfront − Vorstoss (Jahreszeit) − Vorstoss (Kataklysmus) − Vorstoss (Biom) + Bremse (Zivilisation)
 * </pre>
 * Die effektive Front wird nach innen durch die Grenze begrenzt. Plus beim Vorstoss heisst Richtung Spawn.
 * Ausserhalb der Oberwelt steht die Front fest im Heimatring: Jahreszeit, Kataklysmus, Zivilisation und Rand verschieben nichts.
 * Ins Heimatland (Ring 0) kommt nur, was es durch Wanderung erreicht hat, siehe {@link #heimatlandFrei}.
 */
public final class Vorkommen
{
    /**
     * Warum ein Wesen an einem Ort nicht (oder nur so) vorkommt.
     */
    public enum Grund
    {
        JA, NICHT_AKTIV, FALSCHES_BIOM, AUSSERHALB_FRONT, NUR_SONDERORTE
    }

    /**
     * @param effektiveFront effektive Front an diesem Ort
     * @param anteil         0 bis 1: Haeufigkeit im Verhaeltnis zum Heimatring (vor Unruhe und Spawngewicht)
     */
    public record Ergebnis(double effektiveFront, double anteil, Grund grund)
    {
    }

    private static final Map<String, Predicate<Holder<Biome>>> BIOM_CACHE = new ConcurrentHashMap<>();

    private Vorkommen()
    {
    }

    // ---------------------------------------------------------------- Jahreszeit

    public static boolean aktiv(final WesenDefinition def, final String saison)
    {
        return saison == null || def.daten().aktiv().contains(saison);
    }

    public static double saisonVorstoss(final WesenDefinition def, final String saison)
    {
        return saison == null ? 0.0 : def.daten().vorstoss().saison().getOrDefault(saison, 0.0);
    }

    /**
     * Zusaetzlicher Vorstoss, solange der Kataklysmus {@code kataklysmus} ausbricht (null = keiner).
     */
    public static double kataklysmusVorstoss(final WesenDefinition def, final String kataklysmus)
    {
        return kataklysmus == null ? 0.0 : def.daten().vorstoss().kataklysmus().getOrDefault(kataklysmus, 0.0);
    }

    // ---------------------------------------------------------------- Biom

    /**
     * Biomliste, die in der Jahreszeit gilt: die Saisonliste, falls vorhanden, sonst die Basisliste.
     */
    public static List<String> biomListe(final WesenDefinition def, final String saison)
    {
        final WesenDefinition.Biome b = def.daten().biome();
        if (saison != null && b.saison().containsKey(saison))
        {
            return b.saison().get(saison);
        }
        return b.basis();
    }

    public static boolean passt(final Holder<Biome> biom, final List<String> eintraege)
    {
        for (final String e : eintraege)
        {
            if (praedikat(e).test(biom))
            {
                return true;
            }
        }
        return false;
    }

    /**
     * Vorstoss durch das Biom. Passen mehrere Eintraege (z. B. kalt und schnee), zaehlt der mit dem groessten Betrag,
     * damit sich ueberlappende Tags nicht aufaddieren.
     */
    public static double biomVorstoss(final WesenDefinition def, final Holder<Biome> biom)
    {
        double wert = 0.0;
        for (final Map.Entry<String, Double> e : def.daten().vorstoss().biom().entrySet())
        {
            if (Math.abs(e.getValue()) > Math.abs(wert) && praedikat(e.getKey()).test(biom))
            {
                wert = e.getValue();
            }
        }
        return wert;
    }

    /**
     * "#ns:tag" ist ein Biom-Tag, "ns:biom" ein einzelnes Biom. Ungueltige Eintraege passen nie.
     */
    private static Predicate<Holder<Biome>> praedikat(final String eintrag)
    {
        return BIOM_CACHE.computeIfAbsent(eintrag, e ->
        {
            final boolean tag = e.startsWith("#");
            final ResourceLocation id = ResourceLocation.tryParse(tag ? e.substring(1) : e);
            if (id == null)
            {
                Fremde.LOGGER.warn("Ungueltiger Biom-Eintrag '{}' wird ignoriert", e);
                return h -> false;
            }
            if (tag)
            {
                final TagKey<Biome> key = TagKey.create(Registries.BIOME, id);
                return h -> h.is(key);
            }
            final ResourceKey<Biome> key = ResourceKey.create(Registries.BIOME, id);
            return h -> h.is(key);
        });
    }

    // ---------------------------------------------------------------- Front und Haeufigkeit

    public static double effektiveFront(final WesenDefinition def, final int grundfront, final double vorstossSaison, final double vorstossBiom,
                                        final double zivilBremse)
    {
        return Math.max(def.grenze(), grundfront - vorstossSaison - vorstossBiom + zivilBremse);
    }

    /**
     * Haeufigkeit in Ring {@code ring} bei effektiver Front {@code front}, ohne Heimat-Abfall und Einwanderung.
     * <ul>
     *     <li>Ringe ab der Front nach aussen: 1.</li>
     *     <li>Teilweise erreichter Ring (Bruchteil): linear von 1 auf den Rand-Wert. Front 1,4 → Ring 1 zu rund 60 %.</li>
     *     <li>Ein Ring weiter innen (Rand): hoechstens der Rand-Wert, nimmt bis 0 ab.</li>
     *     <li>Front ab 5 (jenseits von Ring 4): kommt nirgends vor.</li>
     * </ul>
     */
    public static double frontAnteil(final double front, final int ring, final double rand)
    {
        if (front >= 5.0)
        {
            return 0.0;
        }
        final double d = front - ring;
        if (d <= 0)
        {
            return 1.0;
        }
        if (d < 1)
        {
            return 1.0 - d * (1.0 - rand);
        }
        if (d < 2)
        {
            return rand * (2.0 - d);
        }
        return 0.0;
    }

    /**
     * Das Heimatland bleibt frei, bis die Grundfront einer Art Ring 0 erreicht: Rand und Vorstoss durch Jahreszeit oder Biom
     * reichen nicht hinein. Einzige Ausnahme ist ein Kataklysmus, der die Art vorstossen laesst.
     */
    public static boolean heimatlandFrei(final int ring, final int grundfront, final double kataklysmusVorstoss)
    {
        return ring == 0 && grundfront > 0 && kataklysmusVorstoss <= 0;
    }

    /**
     * Abfall mit dem Abstand zum Heimatring, multiplikativ: 0,7 je Ring bei 30 % Abfall.
     */
    public static double heimatFaktor(final WesenDefinition def, final int ring, final double abfall)
    {
        return Math.pow(1.0 - abfall, Math.abs(ring - def.heimatring()));
    }

    /**
     * Gesamtrechnung fuer einen Ort.
     *
     * @param grundfront   aus der Wanderung
     * @param einwanderung 0 bis 1, gilt fuer die Grundfront und alle Ringe weiter innen
     * @param saison       aktuelle Jahreszeit oder null
     * @param kataklysmus  Kataklysmus im Ausbruch oder null
     * @param biom         Biom am Ort
     * @param ring         Ring am Ort (0 bis 4)
     * @param zivilBremse  Bremse der Zivilisation in Ringen (0 bis maxFrontBremse)
     */
    public static Ergebnis berechne(final WesenDefinition def, final int grundfront, final double einwanderung, final String saison,
                                    final String kataklysmus, final Holder<Biome> biom, final int ring, final double zivilBremse,
                                    final double abfall, final double rand)
    {
        if (!def.welt().wandert())
        {
            final boolean passt = passt(biom, def.daten().biome().basis());
            final double anteil = ring < def.heimatring() ? 0 : heimatFaktor(def, ring, abfall);
            return new Ergebnis(def.heimatring(), passt ? anteil : 0, !passt ? Grund.FALSCHES_BIOM : anteil <= 0 ? Grund.AUSSERHALB_FRONT : Grund.JA);
        }
        final double front = effektiveFront(def, grundfront, saisonVorstoss(def, saison) + kataklysmusVorstoss(def, kataklysmus),
                biomVorstoss(def, biom), zivilBremse);
        if (!aktiv(def, saison))
        {
            return new Ergebnis(front, 0.0, Grund.NICHT_AKTIV);
        }
        final List<String> liste = biomListe(def, saison);
        final boolean biomPasst = !liste.isEmpty() && passt(biom, liste);
        final boolean nurOrte = !biomPasst && !def.orteIn(saison).isEmpty();
        if (!biomPasst && !nurOrte)
        {
            return new Ergebnis(front, 0.0, Grund.FALSCHES_BIOM);
        }
        if (heimatlandFrei(ring, grundfront, kataklysmusVorstoss(def, kataklysmus)))
        {
            return new Ergebnis(front, 0.0, Grund.AUSSERHALB_FRONT);
        }
        double anteil = frontAnteil(front, ring, rand) * heimatFaktor(def, ring, abfall);
        if (ring <= grundfront)
        {
            anteil *= einwanderung;
        }
        if (anteil <= 0)
        {
            return new Ergebnis(front, 0.0, Grund.AUSSERHALB_FRONT);
        }
        return new Ergebnis(front, anteil, nurOrte ? Grund.NUR_SONDERORTE : Grund.JA);
    }

    /** Wie oben, mit dem laufenden Kataklysmus ({@link Kataklysmus#aktuell}). */
    public static Ergebnis berechne(final WesenDefinition def, final int grundfront, final double einwanderung, final String saison,
                                    final Holder<Biome> biom, final int ring, final double zivilBremse, final double abfall, final double rand)
    {
        return berechne(def, grundfront, einwanderung, saison, Kataklysmus.aktuell(), biom, ring, zivilBremse, abfall, rand);
    }

    public static Ergebnis berechne(final WesenDefinition def, final int grundfront, final double einwanderung, final String saison,
                                    final Holder<Biome> biom, final int ring, final double zivilBremse)
    {
        return berechne(def, grundfront, einwanderung, saison, biom, ring, zivilBremse, Config.HAEUFIGKEIT_ABFALL.get(), Config.RAND_HAEUFIGKEIT.get());
    }
}
