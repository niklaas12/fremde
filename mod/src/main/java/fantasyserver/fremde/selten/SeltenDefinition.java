package fantasyserver.fremde.selten;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import fantasyserver.fremde.unruhe.Stufe;
import fantasyserver.fremde.wesen.WesenDefinition;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Verborgene oder legendaere Art aus dem Datapack: data/&lt;namespace&gt;/fremde/selten/&lt;name&gt;.json
 * (docs/fremde/03-bestiarium.md, Abschnitte 2 und 3). Seltene Arten wandern nicht: Sie leben in festen Ringen.
 *
 * @param id     Dateiname als ID, z. B. fremde:strohwaechter
 * @param entity Entity-Typ (Feld "wesen", Standard = id)
 */
public record SeltenDefinition(ResourceLocation id, ResourceLocation entity, Daten daten)
{
    public static final Set<String> SELTENHEIT = Set.of("verborgen", "legendaer");
    public static final Set<String> ZEIT = Set.of("tag", "nacht", "daemmerung", "immer");
    public static final Set<String> LAGE = Set.of("oberflaeche", "wasser", "untergrund", "tiefer_untergrund");
    public static final Set<String> MONDPHASE = Set.of("voll", "neu", "egal");
    public static final Set<String> WETTER = Set.of("regen", "klar", "egal");

    public boolean legendaer()
    {
        return "legendaer".equals(daten.seltenheit());
    }

    public Stufe maxUnruhe()
    {
        for (final Stufe s : Stufe.values())
        {
            if (s.name().equalsIgnoreCase(daten.maxUnruhe()))
            {
                return s;
            }
        }
        return Stufe.WACHSAM;
    }

    public List<String> pruefe()
    {
        final List<String> fehler = new ArrayList<>();
        final Daten d = daten;
        if (!SELTENHEIT.contains(d.seltenheit())) fehler.add("seltenheit '" + d.seltenheit() + "' unbekannt, erlaubt: " + SELTENHEIT);
        if (!WesenDefinition.VERHALTEN.contains(d.verhalten())) fehler.add("verhalten '" + d.verhalten() + "' unbekannt");
        if (d.ringe().isEmpty() || d.ringe().stream().anyMatch(r -> r < 0 || r > 4)) fehler.add("ringe muss Ringe von 0 bis 4 enthalten");
        if (d.biome().isEmpty()) fehler.add("biome muss gesetzt sein");
        d.biome().stream().filter(e -> ResourceLocation.tryParse(e.startsWith("#") ? e.substring(1) : e) == null)
                .forEach(e -> fehler.add("Biom-Eintrag '" + e + "' ist kein gueltiges Biom oder Tag"));
        d.aktiv().stream().filter(s -> !WesenDefinition.SAISONS.contains(s)).forEach(s -> fehler.add("aktiv: Jahreszeit '" + s + "' unbekannt"));
        if (!ZEIT.contains(d.zeit())) fehler.add("zeit '" + d.zeit() + "' unbekannt, erlaubt: " + ZEIT);
        d.lage().stream().filter(l -> !LAGE.contains(l)).forEach(l -> fehler.add("lage '" + l + "' unbekannt, erlaubt: " + LAGE));
        if (!MONDPHASE.contains(d.mondphase())) fehler.add("mondphase '" + d.mondphase() + "' unbekannt");
        if (!WETTER.contains(d.wetter())) fehler.add("wetter '" + d.wetter() + "' unbekannt, erlaubt: " + WETTER);
        if (java.util.Arrays.stream(Stufe.values()).noneMatch(s -> s.name().equalsIgnoreCase(d.maxUnruhe())))
            fehler.add("max_unruhe '" + d.maxUnruhe() + "' unbekannt");
        // Chance 0: kommt nie von selbst, nur ueber ein eigenes System (Schuppenaeltester: drache.Lager)
        if (!legendaer() && (d.chance() < 0 || d.chance() > 1)) fehler.add("chance muss zwischen 0 und 1 liegen");
        if (legendaer() && (d.chanceProTag() < 0 || d.chanceProTag() > 1)) fehler.add("chance_pro_tag muss zwischen 0 und 1 liegen");
        if (d.abklingzeitTage() < 0) fehler.add("abklingzeit_tage darf nicht negativ sein");
        return fehler;
    }

    /**
     * @param chance          verborgen: Chance je Spawner-Versuch und Spieler, wenn alle Bedingungen passen
     * @param chanceProTag    legendaer: Chance je Spieltag, dass die Art unterwegs ist
     * @param abklingzeitTage legendaer: Spieltage nach jedem Erscheinen
     */
    public record Daten(Optional<ResourceLocation> wesen, String seltenheit, String verhalten, List<Integer> ringe, List<String> biome,
                        List<String> aktiv, String zeit, List<String> lage, String mondphase, String maxUnruhe, double chance,
                        double chanceProTag, int abklingzeitTage, ResourceLocation familie, String wetter)
    {
        public static final Codec<Daten> CODEC = RecordCodecBuilder.create(i -> i.group(
                ResourceLocation.CODEC.optionalFieldOf("wesen").forGetter(Daten::wesen),
                Codec.STRING.fieldOf("seltenheit").forGetter(Daten::seltenheit),
                Codec.STRING.fieldOf("verhalten").forGetter(Daten::verhalten),
                Codec.INT.listOf().fieldOf("ringe").forGetter(Daten::ringe),
                Codec.STRING.listOf().fieldOf("biome").forGetter(Daten::biome),
                Codec.STRING.listOf().optionalFieldOf("aktiv", WesenDefinition.SAISONS).forGetter(Daten::aktiv),
                Codec.STRING.optionalFieldOf("zeit", "immer").forGetter(Daten::zeit),
                Codec.STRING.listOf().optionalFieldOf("lage", List.of("oberflaeche")).forGetter(Daten::lage),
                Codec.STRING.optionalFieldOf("mondphase", "egal").forGetter(Daten::mondphase),
                Codec.STRING.optionalFieldOf("max_unruhe", "wachsam").forGetter(Daten::maxUnruhe),
                Codec.DOUBLE.optionalFieldOf("chance", 0.0).forGetter(Daten::chance),
                Codec.DOUBLE.optionalFieldOf("chance_pro_tag", 0.0).forGetter(Daten::chanceProTag),
                Codec.INT.optionalFieldOf("abklingzeit_tage", 20).forGetter(Daten::abklingzeitTage),
                ResourceLocation.CODEC.optionalFieldOf("familie", fantasyserver.fremde.familie.FamilienDefinition.UNBESTIMMT).forGetter(Daten::familie),
                Codec.STRING.optionalFieldOf("wetter", "egal").forGetter(Daten::wetter)
        ).apply(i, Daten::new));
    }
}
