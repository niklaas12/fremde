package fantasyserver.fremde.ausruestung;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * Zeigt im Tooltip der Drachenruestungen, was sie ausserhalb der Attribute bewirken: je Teil und fuer alles, was der Spieler gerade traegt.
 * Schwimmtempo, Atem, Lauftempo und Standfestigkeit sind Attribute, die zeigt Minecraft selbst.
 */
public final class Schutzanzeige
{
    /** Eine Wirkung: Textschluessel und Anteil je Teil. */
    public record Wirkung(String art, double anteil)
    {
    }

    private Schutzanzeige()
    {
    }

    /** Die Wirkungen eines Drachensatzes, sonst leer. Die Werte sind dieselben wie in {@link AusruestungEreignisse}. */
    public static List<Wirkung> wirkungen(final Satz satz)
    {
        if (!Satz.ECHTE_DRACHEN.contains(satz))
        {
            return List.of();
        }
        final List<Wirkung> liste = new ArrayList<>();
        switch (satz)
        {
            case DRACHEN -> liste.add(new Wirkung("feuer", AusruestungEreignisse.DRACHEN_FEUER));
            case ERDDRACHEN -> liste.add(new Wirkung("explosion", AusruestungEreignisse.ERDE_EXPLOSION));
            case LUFTDRACHEN -> liste.add(new Wirkung("sturz", AusruestungEreignisse.LUFT_STURZ));
            case LICHTDRACHEN -> liste.add(new Wirkung("magie", AusruestungEreignisse.LICHT_MAGIE));
            case SCHATTENDRACHEN ->
            {
                liste.add(new Wirkung("tarnung", AusruestungEreignisse.DUNKEL_TARNUNG));
                liste.add(new Wirkung("magie", AusruestungEreignisse.DUNKEL_MAGIE));
            }
            default ->
            {
            }
        }
        liste.add(new Wirkung("geschoss", AusruestungEreignisse.DRACHEN_GESCHOSS));
        return liste;
    }

    /** @param traeger wer den Tooltip liest, darf fehlen */
    public static List<Component> zeilen(final Satz satz, final Player traeger)
    {
        final List<Component> zeilen = new ArrayList<>();
        final List<Wirkung> wirkungen = wirkungen(satz);
        if (wirkungen.isEmpty())
        {
            return zeilen;
        }
        zeilen.add(Component.translatable("schutz.fremde.je_teil").withStyle(ChatFormatting.GRAY));
        wirkungen.forEach(w -> zeilen.add(zeile(w.art(), w.anteil()).withStyle(ChatFormatting.BLUE)));
        final int teile = traeger == null ? 0 : Ruestung.teile(traeger, satz);
        if (teile > 0)
        {
            zeilen.add(Component.translatable("schutz.fremde.getragen", teile).withStyle(ChatFormatting.GRAY));
            wirkungen.forEach(w -> zeilen.add(zeile(w.art(), w.anteil() * teile).withStyle(ChatFormatting.GOLD)));
        }
        return zeilen;
    }

    private static MutableComponent zeile(final String art, final double anteil)
    {
        return Component.translatable("schutz.fremde." + art, Math.round(Math.min(1, anteil) * 100));
    }
}
