package fantasyserver.fremde.bestiarium;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import fantasyserver.fremde.drache.Drachenelement;
import net.minecraft.resources.ResourceLocation;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Was ein Spieler ueber die Wesen der Fremde weiss. Haengt als Attachment am Spieler (nicht am Buch) und bleibt
 * nach dem Tod erhalten.
 */
public final class BestiariumWissen
{
    public static final int UNBEKANNT = 0;
    public static final int GESICHTET = 1;
    public static final int BEOBACHTET = 2;
    public static final int ERFORSCHT = 3;

    /** Anatomie: noch nichts, die Beute, auch der Koerperbau. */
    public static final int BEUTE = 1;
    public static final int KOERPERBAU = 2;

    /**
     * Jeder Weg bringt anderes Wissen: Ansehen und Beobachten die Stufe, Erlegen die Anatomie, Zusammenleben die Vertrautheit.
     *
     * @param funde      wie oft der Spieler verschiedene Wesen dieser Art gefunden hat
     * @param stufe      Wissensstufe 0 bis 3
     * @param erlegt     wie viele er erlegt hat, gezaehlt bis der Koerperbau bekannt ist
     * @param anatomie   0, {@link #BEUTE} oder {@link #KOERPERBAU}
     * @param beobachtet Ticks, die er die Art beobachtet hat, gezaehlt bis zur Stufe erforscht
     * @param vertraut   Ticks mit einem eigenen Wesen der Art. Mehr als 0 heisst: schon einmal gezaehmt
     */
    public record Eintrag(int funde, int stufe, int erlegt, int anatomie, int beobachtet, int vertraut)
    {
        public static final Codec<Eintrag> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.optionalFieldOf("funde", 0).forGetter(Eintrag::funde),
                Codec.INT.optionalFieldOf("stufe", 0).forGetter(Eintrag::stufe),
                Codec.INT.optionalFieldOf("erlegt", 0).forGetter(Eintrag::erlegt),
                Codec.INT.optionalFieldOf("anatomie").forGetter(e -> java.util.Optional.of(e.anatomie())),
                Codec.INT.optionalFieldOf("beobachtet", 0).forGetter(Eintrag::beobachtet),
                Codec.INT.optionalFieldOf("vertraut", 0).forGetter(Eintrag::vertraut)
        ).apply(i, (funde, stufe, erlegt, anatomie, beobachtet, vertraut) -> new Eintrag(funde, stufe, erlegt,
                anatomie.orElseGet(() -> altbestand(stufe, erlegt)), beobachtet, vertraut)));
        public static final Eintrag LEER = new Eintrag(0, UNBEKANNT, 0);

        public Eintrag(final int funde, final int stufe, final int erlegt)
        {
            this(funde, stufe, erlegt, 0, 0, 0);
        }

        /** Buecher von vor 0.8.0: Wer eine Art erforscht hatte, kannte auch ihre Beute und behaelt alles. */
        private static int altbestand(final int stufe, final int erlegt)
        {
            return stufe >= ERFORSCHT ? KOERPERBAU : erlegt > 0 ? BEUTE : 0;
        }

        public Eintrag mitStufe(final int neu)
        {
            return new Eintrag(funde, Math.max(stufe, neu), erlegt, anatomie, beobachtet, vertraut);
        }

        public Eintrag mitAnatomie(final int neu)
        {
            return new Eintrag(funde, stufe, erlegt, Math.max(anatomie, neu), beobachtet, vertraut);
        }
    }

    public static final Codec<BestiariumWissen> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.unboundedMap(ResourceLocation.CODEC, Eintrag.CODEC).optionalFieldOf("eintraege", Map.of()).forGetter(w -> w.eintraege),
            Codec.BOOL.optionalFieldOf("buchErhalten", false).forGetter(w -> w.buchErhalten),
            ResourceLocation.CODEC.listOf().optionalFieldOf("farbschlaege", List.of()).forGetter(w -> List.copyOf(w.farbschlaege)),
            Drachenelement.CODEC.listOf().optionalFieldOf("erstgeborene", List.of()).forGetter(w -> List.copyOf(w.erstgeborene))
    ).apply(i, (eintraege, buch, farben, erste) -> {
        final BestiariumWissen w = new BestiariumWissen();
        w.eintraege.putAll(eintraege);
        w.buchErhalten = buch;
        w.farbschlaege.addAll(farben);
        w.erstgeborene.addAll(erste);
        return w;
    }));

    private final Map<ResourceLocation, Eintrag> eintraege = new HashMap<>();
    /** Gesehene Farbschlaege. Zaehlen fuer keine Familie. */
    private final Set<ResourceLocation> farbschlaege = new LinkedHashSet<>();
    /** Elemente der Erstgeborenen, die der Spieler mit bezwungen hat. */
    private final Set<Drachenelement> erstgeborene = java.util.EnumSet.noneOf(Drachenelement.class);
    private boolean buchErhalten;

    public Eintrag eintrag(final ResourceLocation wesen)
    {
        return eintraege.getOrDefault(wesen, Eintrag.LEER);
    }

    public int stufe(final ResourceLocation wesen)
    {
        return eintrag(wesen).stufe();
    }

    public void setze(final ResourceLocation wesen, final Eintrag e)
    {
        eintraege.put(wesen, e);
    }

    public Map<ResourceLocation, Eintrag> alle()
    {
        return Collections.unmodifiableMap(eintraege);
    }

    public int anzahlGefunden()
    {
        return (int) eintraege.values().stream().filter(e -> e.stufe() > UNBEKANNT).count();
    }

    public boolean buchErhalten()
    {
        return buchErhalten;
    }

    public void setzeBuchErhalten(final boolean wert)
    {
        buchErhalten = wert;
    }

    public void leeren()
    {
        eintraege.clear();
        farbschlaege.clear();
        erstgeborene.clear();
    }

    /** @return true, wenn er den ersten dieses Elements bezwungen hat */
    public boolean merkeErstgeborenen(final Drachenelement element)
    {
        return erstgeborene.add(element);
    }

    public Set<Drachenelement> erstgeborene()
    {
        return Collections.unmodifiableSet(erstgeborene);
    }

    public boolean alleErstgeborenen()
    {
        return erstgeborene.size() == Drachenelement.values().length;
    }

    /** @return true, wenn der Spieler den Farbschlag zum ersten Mal sieht */
    public boolean merkeFarbschlag(final ResourceLocation farbschlag)
    {
        return farbschlaege.add(farbschlag);
    }

    public boolean kenntFarbschlag(final ResourceLocation farbschlag)
    {
        return farbschlaege.contains(farbschlag);
    }
}
