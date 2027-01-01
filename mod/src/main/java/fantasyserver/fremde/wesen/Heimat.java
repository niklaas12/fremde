package fantasyserver.fremde.wesen;

import fantasyserver.fremde.Config;
import fantasyserver.fremde.selten.SeltenDefinition;
import fantasyserver.fremde.selten.SeltenRegister;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.biome.Biome;

/**
 * Lieblingsbiome (docs/fremde/18-nether-eigene.md, Abschnitt 3): Wo eine Art zuhause ist, lebt sie am dichtesten, am Rand davon wie sonst und weit
 * davon weg nur selten. Wer sich verlaeuft, geht zurueck ({@link fantasyserver.fremde.entity.Lebensweise}).
 * <p>
 * Himmelsjaeger, Wolkenbewohner, Ereigniswesen, Fremdfuersten und Wesen ausserhalb der Stufen haben keins: Sie kommen nicht aus einem Biom.
 */
public final class Heimat
{
    /** So viel oefter als am Rand kommt eine Art in ihrem Lieblingsbiom vor. Startwert. */
    public static final double ZUHAUSE = 2.5;
    /** So viel seltener, wo keins in der Naehe ist. Startwert. */
    public static final double FERN = 0.4;
    /** So weit reicht "ringsum". */
    public static final int UM = 40;
    /** So weit sucht, wer sich verlaufen hat. */
    public static final int SUCHE = 96;
    /** So weit darf man sich vom Lieblingsbiom entfernen, ohne umzukehren. */
    public static final int RAND = 14;
    private static final int RICHTUNGEN = 12;

    private Heimat()
    {
    }

    /** Die Lieblingsbiome einer Art, leer wenn sie keins hat. */
    public static List<String> von(final WesenDefinition def)
    {
        if (def.ausserhalb() || fantasyserver.fremde.fuerst.Fuersten.istFuerst(def) || def.daten().orte().stream().anyMatch(o -> o.equals("himmel")
                || o.equals(fantasyserver.fremde.spawn.Wolkenmeer.ORT_WOLKEN) || o.equals(fantasyserver.fremde.kryptid.Vorzeichen.ORT)))
        {
            return List.of();
        }
        final WesenDefinition.Biome b = def.daten().biome();
        final List<String> liste = !b.heimat().isEmpty() || b.basis().isEmpty() ? b.heimat() : b.basis().subList(0, 1);
        return liste.contains("#fremde:ueberall") ? List.of() : liste;
    }

    /** Seltene Arten sind in allen Biomen zuhause, in denen sie vorkommen. */
    public static List<String> von(final EntityType<?> typ)
    {
        final WesenDefinition def = Zurueckdraengen.definition(typ);
        if (def != null)
        {
            return von(def);
        }
        final SeltenDefinition s = SeltenRegister.vonEntity(BuiltInRegistries.ENTITY_TYPE.getKey(typ));
        return s == null || s.daten().biome().contains("#fremde:ueberall") ? List.of() : s.daten().biome();
    }

    /** Die Biome im Kreis um einen Ort, {@link #UM} Bloecke weit. */
    public static List<Holder<Biome>> umgebung(final ServerLevel level, final BlockPos pos)
    {
        final List<Holder<Biome>> liste = new java.util.ArrayList<>(8);
        for (int i = 0; i < 8; i++)
        {
            liste.add(level.getBiome(neben(pos, i / 8.0, UM)));
        }
        return liste;
    }

    /** Faktor auf das Spawngewicht einer Art. */
    public static double faktor(final WesenDefinition def, final Holder<Biome> hier, final List<Holder<Biome>> umgebung)
    {
        final List<String> heimat = von(def);
        if (heimat.isEmpty() || !Config.SPAWNER_HEIMAT.get())
        {
            return 1;
        }
        return Vorkommen.passt(hier, heimat) ? ZUHAUSE : umgebung.stream().anyMatch(b -> Vorkommen.passt(b, heimat)) ? 1 : FERN;
    }

    private static BlockPos neben(final BlockPos pos, final double teil, final int weit)
    {
        final double w = teil * Math.PI * 2;
        return pos.offset((int) Math.round(Math.cos(w) * weit), 0, (int) Math.round(Math.sin(w) * weit));
    }

    /** Im Lieblingsbiom oder dicht daran. */
    public static boolean daheim(final ServerLevel level, final BlockPos pos, final List<String> heimat)
    {
        return Vorkommen.passt(level.getBiome(pos), heimat) || kreis(level, pos, heimat, RAND) != null;
    }

    /** Die naechste Stelle im Lieblingsbiom, hoechstens {@link #SUCHE} Bloecke weit und nur in geladenen Chunks. Sonst null. */
    public static BlockPos naechste(final ServerLevel level, final BlockPos pos, final List<String> heimat)
    {
        for (int weit = 16; weit <= SUCHE; weit += 16)
        {
            final BlockPos p = kreis(level, pos, heimat, weit);
            if (p != null)
            {
                return p;
            }
        }
        return null;
    }

    private static BlockPos kreis(final ServerLevel level, final BlockPos pos, final List<String> heimat, final int weit)
    {
        for (int i = 0; i < RICHTUNGEN; i++)
        {
            final BlockPos p = neben(pos, i / (double) RICHTUNGEN, weit);
            if (level.isLoaded(p) && Vorkommen.passt(level.getBiome(p), heimat))
            {
                return p;
            }
        }
        return null;
    }
}
