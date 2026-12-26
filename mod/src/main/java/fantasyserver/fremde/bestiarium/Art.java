package fantasyserver.fremde.bestiarium;

import fantasyserver.fremde.entity.Variantentraeger;
import fantasyserver.fremde.familie.FamilienDefinition;
import fantasyserver.fremde.familie.FamilienRegister;
import fantasyserver.fremde.selten.SeltenDefinition;
import fantasyserver.fremde.selten.SeltenRegister;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.wesen.WesenRegister;
import fantasyserver.fremde.wesen.Zurueckdraengen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Ein Eintrag im Bestiarium: eine Art (Wesen, seltene, verborgene oder legendaere Art, Fremdfuerst), siehe
 * docs/fremde/03-bestiarium.md und docs/fremde/05-systematik.md. Seltene Arten wie der Silberbock sind eigene Arten ihrer
 * Familie; technisch erscheinen sie mit kleiner Chance anstelle einer verwandten Art (Feld "varianten" der Wesen-Datei).
 *
 * @param id         Schluessel im Wissen des Spielers und fuer Zeichnung und Texte (bestiarium.&lt;ns&gt;.&lt;pfad&gt;.*)
 * @param name       Uebersetzungsschluessel des Namens
 * @param familie    Familie der Systematik
 * @param ring       Heimatring (Fuersten: 5), bestimmt die Reihenfolge in der Familie
 * @param sortierung Reihenfolge bei gleichem Ring und gleicher Seltenheit
 * @param seltenheit {@link #NORMAL}, {@link #SELTEN}, {@link #VERBORGEN}, {@link #LEGENDAER} oder {@link #FUERST}
 */
public record Art(ResourceLocation id, String name, ResourceLocation familie, int ring, String sortierung, int seltenheit)
{
    public static final int NORMAL = 0;
    /** Seltene Art: erscheint mit kleiner Chance anstelle einer verwandten Art. Zaehlt wie jede Art fuer die Familie. */
    public static final int SELTEN = 1;
    public static final int VERBORGEN = 2;
    public static final int LEGENDAER = 3;
    public static final int FUERST = 4;
    public static final int RING_FUERST = 5;
    /** Wesen ausserhalb der Stufen (Aberrationen, Jenseitige): kein Heimatring. */
    public static final int RING_AUSSERHALB = 6;

    public Component anzeigename()
    {
        return Component.translatable(name);
    }

    public static Art von(final WesenDefinition def)
    {
        final boolean fuerst = "fuerst".equals(def.daten().typ());
        return new Art(def.id(), "entity." + def.entity().getNamespace() + "." + def.entity().getPath(), def.daten().familie(),
                fuerst ? RING_FUERST : def.ausserhalb() ? RING_AUSSERHALB : def.heimatring(), def.id().getPath(), fuerst ? FUERST : NORMAL);
    }

    public static Art von(final WesenDefinition def, final WesenDefinition.Variante v)
    {
        final Art grund = von(def);
        final ResourceLocation id = ResourceLocation.fromNamespaceAndPath(def.id().getNamespace(), v.id());
        return new Art(id, "variante." + id.getNamespace() + "." + id.getPath(), grund.familie(), grund.ring(),
                v.id(), SELTEN);
    }

    public static Art von(final SeltenDefinition def)
    {
        final String name = "entity." + def.entity().getNamespace() + "." + def.entity().getPath();
        final int ring = def.daten().ringe().stream().mapToInt(Integer::intValue).min().orElse(1);
        return new Art(def.id(), name, def.daten().familie(), ring, def.id().getPath(), def.legendaer() ? LEGENDAER : VERBORGEN);
    }

    /**
     * Alle Eintraege in Buchreihenfolge: nach Familie ({@link FamilienDefinition#ordnung()}), dann Ring, dann gewoehnliche
     * vor seltenen, verborgenen und legendaeren Arten, dann Name.
     */
    public static List<Art> alle()
    {
        final List<Art> liste = new ArrayList<>();
        for (final WesenDefinition def : WesenRegister.alle())
        {
            liste.add(von(def));
            // Farbschlaege sind keine eigene Art
            def.daten().varianten().stream().filter(v -> !v.farbschlag()).forEach(v -> liste.add(von(def, v)));
        }
        SeltenRegister.alle().forEach(s -> liste.add(von(s)));
        liste.sort(Comparator.comparingInt((Art a) -> FamilienRegister.get(a.familie()).ordnung())
                .thenComparing(a -> FamilienRegister.get(a.familie()).id().toString())
                .thenComparingInt(Art::ring)
                .thenComparingInt(Art::seltenheit)
                .thenComparing(Art::sortierung));
        return liste;
    }

    /**
     * @return alle Eintraege dieser Familie in Buchreihenfolge (Familien, die es nicht gibt, gelten als "unbestimmt")
     */
    public static List<Art> derFamilie(final ResourceLocation familie)
    {
        final ResourceLocation ziel = FamilienRegister.get(familie).id();
        return alle().stream().filter(a -> FamilienRegister.get(a.familie()).id().equals(ziel)).toList();
    }

    /**
     * @return Eintrag mit dieser ID oder {@code null}
     */
    public static Art get(final ResourceLocation id)
    {
        for (final Art a : alle())
        {
            if (a.id().equals(id))
            {
                return a;
            }
        }
        return null;
    }

    /**
     * Eintrag zu einem Wesen in der Welt: die seltene Art, falls es eine ist, sonst die Art seines Entity-Typs.
     *
     * @return Eintrag oder {@code null}, wenn es kein Wesen der Fremde ist
     */
    public static Art von(final Entity wesen)
    {
        if (wesen instanceof Variantentraeger t && t.selten())
        {
            final WesenDefinition def = Zurueckdraengen.definition(wesen.getType());
            if (def != null)
            {
                for (final WesenDefinition.Variante v : def.daten().varianten())
                {
                    if (!v.farbschlag() && v.id().equals(t.variante()))
                    {
                        return von(def, v);
                    }
                }
            }
        }
        final WesenDefinition def = Zurueckdraengen.definition(wesen.getType());
        if (def != null)
        {
            return von(def);
        }
        final SeltenDefinition selten = SeltenRegister.vonEntity(BuiltInRegistries.ENTITY_TYPE.getKey(wesen.getType()));
        return selten != null ? von(selten) : null;
    }
}
