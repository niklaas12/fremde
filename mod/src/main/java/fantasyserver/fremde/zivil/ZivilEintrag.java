package fantasyserver.fremde.zivil;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import fantasyserver.fremde.welt.Welt;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Eine Gruppe von Zivilisationsbloecken aus data/&lt;namespace&gt;/fremde/zivilisation/&lt;name&gt;.json
 * (docs/fremde/01-grundlagen.md, Abschnitt 8).
 *
 * @param bloecke        Bloecke ("ns:block") und Block-Tags ("#ns:tag")
 * @param gewicht        Punkte je Block vor dem abnehmenden Nutzen
 * @param kategorie      licht, werkstatt oder wohnen (fuer die Mischung)
 * @param deckelProChunk hoechstens so viele Bloecke dieser Gruppe zaehlen je Chunk
 * @param welten         gilt nur in diesen Welten ({@link Welt#schluessel}), Standard: in allen
 * @param inBauwerken    zaehlt im Nether auch innerhalb von Festungen und Bastionen, weil die Welt solche Bloecke dort nie setzt
 */
public record ZivilEintrag(List<String> bloecke, double gewicht, String kategorie, int deckelProChunk, List<String> welten, boolean inBauwerken)
{
    public ZivilEintrag(final List<String> bloecke, final double gewicht, final String kategorie, final int deckelProChunk)
    {
        this(bloecke, gewicht, kategorie, deckelProChunk, ALLE_WELTEN, false);
    }

    private static final List<String> ALLE_WELTEN = Arrays.stream(Welt.values()).map(Welt::schluessel).toList();
    public static final Set<String> KATEGORIEN = Set.of("licht", "werkstatt", "wohnen");

    public static final Codec<ZivilEintrag> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.listOf().fieldOf("bloecke").forGetter(ZivilEintrag::bloecke),
            Codec.DOUBLE.fieldOf("gewicht").forGetter(ZivilEintrag::gewicht),
            Codec.STRING.fieldOf("kategorie").forGetter(ZivilEintrag::kategorie),
            Codec.INT.optionalFieldOf("deckel_pro_chunk", 16).forGetter(ZivilEintrag::deckelProChunk),
            Codec.STRING.listOf().optionalFieldOf("welten", ALLE_WELTEN).forGetter(ZivilEintrag::welten),
            Codec.BOOL.optionalFieldOf("in_bauwerken", false).forGetter(ZivilEintrag::inBauwerken)
    ).apply(i, ZivilEintrag::new));

    public List<String> pruefe()
    {
        final List<String> fehler = new ArrayList<>();
        if (bloecke.isEmpty()) fehler.add("bloecke ist leer");
        if (gewicht <= 0) fehler.add("gewicht muss groesser 0 sein");
        if (!KATEGORIEN.contains(kategorie)) fehler.add("kategorie '" + kategorie + "' unbekannt, erlaubt: " + KATEGORIEN);
        if (deckelProChunk < 1) fehler.add("deckel_pro_chunk muss mindestens 1 sein");
        welten.stream().filter(w -> Welt.mitSchluessel(w) == null).forEach(w -> fehler.add("welten: '" + w + "' unbekannt"));
        bloecke.stream().filter(b -> ResourceLocation.tryParse(b.startsWith("#") ? b.substring(1) : b) == null)
                .forEach(b -> fehler.add("Block-Eintrag '" + b + "' ungueltig"));
        return fehler;
    }

    /**
     * Praedikat ueber alle Eintraege. Unbekannte Bloecke und Tags passen einfach nie (z. B. Waystones ohne den Mod).
     */
    public Predicate<BlockState> praedikat()
    {
        Predicate<BlockState> p = s -> false;
        for (final String b : bloecke)
        {
            final boolean tag = b.startsWith("#");
            final ResourceLocation id = ResourceLocation.tryParse(tag ? b.substring(1) : b);
            if (id == null)
            {
                continue;
            }
            if (tag)
            {
                final TagKey<Block> key = TagKey.create(Registries.BLOCK, id);
                p = p.or(s -> s.is(key));
            }
            else
            {
                final ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, id);
                p = p.or(s -> s.is(key));
            }
        }
        return p;
    }
}
