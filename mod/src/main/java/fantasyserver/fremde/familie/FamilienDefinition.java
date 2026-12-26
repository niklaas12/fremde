package fantasyserver.fremde.familie;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;

/**
 * Eine Familie der Systematik (docs/fremde/05-systematik.md). Name und Beschreibung stehen in den Sprachdateien unter
 * familie.&lt;ns&gt;.&lt;familie&gt; und familie.&lt;ns&gt;.&lt;familie&gt;.lore, die Klasse unter klasse.&lt;ns&gt;.&lt;klasse&gt;.
 *
 * @param ordnung  Reihenfolge im Bestiarium (aufsteigend)
 * @param klasse   Klasse, zu der die Familie gehoert, z. B. "saeuger"
 * @param fachname wissenschaftlicher Name, wird nicht uebersetzt
 */
public record FamilienDefinition(ResourceLocation id, int ordnung, String klasse, String fachname)
{
    public static final ResourceLocation UNBESTIMMT = ResourceLocation.fromNamespaceAndPath("fremde", "unbestimmt");

    public record Daten(int ordnung, String klasse, String fachname)
    {
        public static final Codec<Daten> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.fieldOf("ordnung").forGetter(Daten::ordnung),
                Codec.STRING.fieldOf("klasse").forGetter(Daten::klasse),
                Codec.STRING.optionalFieldOf("fachname", "").forGetter(Daten::fachname)
        ).apply(i, Daten::new));
    }

    public String nameSchluessel()
    {
        return "familie." + id.getNamespace() + "." + id.getPath();
    }
}
