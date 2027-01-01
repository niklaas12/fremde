package fantasyserver.fremde.bestiarium;

import fantasyserver.fremde.Fremde;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/**
 * Inhalt des Bestiariums fuer einen Spieler, vom Server beim Oeffnen des Buchs geschickt. Der Client braucht dadurch
 * weder das Datapack noch eigene Speicherung.
 *
 * @param spieler  Name auf der Titelseite
 * @param spieltag aktueller Spieltag (Chronik)
 * @param familien Familien mit mindestens einem Eintrag, in Buchreihenfolge
 * @param seiten   alle Eintraege in Buchreihenfolge, auch unbekannte (Stufe 0)
 * @param chronik  Chronik-Eintraege, neueste zuerst
 * @param erstgeborene Elemente der bezwungenen Erstgeborenen (Titelseite)
 */
public record BestiariumDaten(String spieler, long spieltag, List<Familie> familien, List<Seite> seiten, List<Component> chronik,
                              List<fantasyserver.fremde.drache.Drachenelement> erstgeborene)
        implements CustomPacketPayload
{
    public static final Type<BestiariumDaten> TYP = new Type<>(Fremde.id("bestiarium"));

    /**
     * @param id       ID der Familie (Texte unter familie.&lt;ns&gt;.&lt;pfad&gt;)
     * @param klasse   Klasse (Text unter klasse.fremde.&lt;klasse&gt;)
     * @param fachname wissenschaftlicher Name
     */
    public record Familie(ResourceLocation id, String klasse, String fachname)
    {
        public static final StreamCodec<ByteBuf, Familie> CODEC = StreamCodec.composite(
                ResourceLocation.STREAM_CODEC, Familie::id,
                ByteBufCodecs.STRING_UTF8, Familie::klasse,
                ByteBufCodecs.STRING_UTF8, Familie::fachname,
                Familie::new);
    }

    /**
     * @param wesen      ID des Eintrags, z. B. fremde:moosbock (Zeichnung und Texte)
     * @param name       Uebersetzungsschluessel des Namens
     * @param familie    Familie
     * @param ring       Heimatring, 5 = Fremdfuerst
     * @param seltenheit siehe {@link Art}
     * @param stufe      Wissensstufe 0 bis 3
     * @param funde      wie oft gefunden
     * @param erlegt     wie viele erlegt
     * @param noetig     so viele braucht es, bis der Koerperbau bekannt ist
     * @param anatomie   0, {@link BestiariumWissen#BEUTE} oder {@link BestiariumWissen#KOERPERBAU}
     * @param beobachtet Prozent bis zur naechsten Stufe
     * @param vertraut   Prozent der Vertrautheit, 100: alles bekannt
     * @param beute      Uebersetzungsschluessel der Beute, nur wenn bekannt
     * @param koerper    siehe {@link Anatomie#koerper}, nur wenn bekannt
     * @param faehrte    Ringe und Jahreszeiten, nur bei vollstaendiger Familie oder vertrauter Art (sonst {@link Faehrte#KEINE})
     * @param farbschlaege Uebersetzungsschluessel der gesehenen Farbschlaege
     * @param ringName   Uebersetzungsschluessel des Rings, leer in der Oberwelt (dort steht die Zahl)
     * @param herkunft   Uebersetzungsschluessel der Art, von der sie abstammt, oder leer. Erst wenn beide beobachtet sind
     * @param heimat     Uebersetzungsschluessel der Lieblingsbiome, leer solange sie nicht beobachtet ist oder keins hat
     */
    public record Seite(ResourceLocation wesen, String name, ResourceLocation familie, int ring, int seltenheit, int stufe, int funde,
                        int erlegt, int noetig, int anatomie, int beobachtet, int vertraut, List<String> beute, List<Integer> koerper,
                        Faehrte faehrte, List<String> farbschlaege, String ringName, String herkunft, List<String> heimat)
    {
        public static final StreamCodec<ByteBuf, Seite> CODEC = StreamCodec.of((buf, s) -> {
            ResourceLocation.STREAM_CODEC.encode(buf, s.wesen());
            ByteBufCodecs.STRING_UTF8.encode(buf, s.name());
            ResourceLocation.STREAM_CODEC.encode(buf, s.familie());
            ByteBufCodecs.VAR_INT.encode(buf, s.ring());
            ByteBufCodecs.VAR_INT.encode(buf, s.seltenheit());
            ByteBufCodecs.VAR_INT.encode(buf, s.stufe());
            ByteBufCodecs.VAR_INT.encode(buf, s.funde());
            ByteBufCodecs.VAR_INT.encode(buf, s.erlegt());
            ByteBufCodecs.VAR_INT.encode(buf, s.noetig());
            ByteBufCodecs.VAR_INT.encode(buf, s.anatomie());
            ByteBufCodecs.VAR_INT.encode(buf, s.beobachtet());
            ByteBufCodecs.VAR_INT.encode(buf, s.vertraut());
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()).encode(buf, s.beute());
            ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()).encode(buf, s.koerper());
            Faehrte.CODEC.encode(buf, s.faehrte());
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()).encode(buf, s.farbschlaege());
            ByteBufCodecs.STRING_UTF8.encode(buf, s.ringName());
            ByteBufCodecs.STRING_UTF8.encode(buf, s.herkunft());
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()).encode(buf, s.heimat());
        }, buf -> new Seite(ResourceLocation.STREAM_CODEC.decode(buf), ByteBufCodecs.STRING_UTF8.decode(buf),
                ResourceLocation.STREAM_CODEC.decode(buf), ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.VAR_INT.decode(buf),
                ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.VAR_INT.decode(buf),
                ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.VAR_INT.decode(buf),
                ByteBufCodecs.VAR_INT.decode(buf), ByteBufCodecs.VAR_INT.decode(buf),
                ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()).decode(buf),
                ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()).decode(buf), Faehrte.CODEC.decode(buf),
                ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()).decode(buf), ByteBufCodecs.STRING_UTF8.decode(buf), ByteBufCodecs.STRING_UTF8.decode(buf),
                ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()).decode(buf)));

    }

    public static final StreamCodec<RegistryFriendlyByteBuf, BestiariumDaten> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, BestiariumDaten::spieler,
            ByteBufCodecs.VAR_LONG, BestiariumDaten::spieltag,
            Familie.CODEC.apply(ByteBufCodecs.list()), BestiariumDaten::familien,
            Seite.CODEC.apply(ByteBufCodecs.list()), BestiariumDaten::seiten,
            ComponentSerialization.STREAM_CODEC.apply(ByteBufCodecs.list()), BestiariumDaten::chronik,
            ByteBufCodecs.fromCodec(fantasyserver.fremde.drache.Drachenelement.CODEC.listOf()), BestiariumDaten::erstgeborene,
            BestiariumDaten::new);

    /** Eintraege einer Familie in Buchreihenfolge. */
    public List<Seite> seiten(final ResourceLocation familie)
    {
        return seiten.stream().filter(s -> s.familie().equals(familie)).toList();
    }

    /** Familien, von denen mindestens ein Vertreter gefunden ist. Nur sie stehen im Buch. */
    public List<Familie> gefundeneFamilien()
    {
        return familien.stream().filter(f -> seiten(f.id()).stream().anyMatch(s -> s.stufe() > BestiariumWissen.UNBEKANNT)).toList();
    }

    /** Alle Arten der Familie (ohne Formen) mindestens gesichtet. */
    public boolean vollstaendig(final ResourceLocation familie)
    {
        final List<Seite> arten = seiten(familie);
        return !arten.isEmpty() && arten.stream().allMatch(s -> s.stufe() > BestiariumWissen.UNBEKANNT);
    }

    /** Klassen in Buchreihenfolge (Lesezeichen). */
    public List<String> klassen()
    {
        return familien.stream().map(Familie::klasse).distinct().toList();
    }

    /** Erste Familie der Klasse im Buch oder {@code null}. */
    public Familie ersteFamilie(final String klasse)
    {
        return familien.stream().filter(f -> f.klasse().equals(klasse)).findFirst().orElse(null);
    }

    /** Alle Familien der Klasse vollstaendig: Lesezeichen (docs/fremde/05-systematik.md, Abschnitt 4). */
    public boolean klasseVollstaendig(final String klasse)
    {
        final List<Familie> liste = familien.stream().filter(f -> f.klasse().equals(klasse)).toList();
        return !liste.isEmpty() && liste.stream().allMatch(f -> vollstaendig(f.id()));
    }

    /** Alle Familien vollstaendig: Goldschnitt (docs/fremde/05-systematik.md, Abschnitt 4). */
    public boolean alleVollstaendig()
    {
        return !familien.isEmpty() && familien.stream().allMatch(f -> vollstaendig(f.id()));
    }

    @Override
    public Type<? extends CustomPacketPayload> type()
    {
        return TYP;
    }
}
