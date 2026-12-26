package fantasyserver.fremde.welt;

import fantasyserver.fremde.wesen.Front;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.wesen.WesenRegister;
import fantasyserver.fremde.wesen.Zurueckdraengen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;

import java.util.Collection;

/**
 * Chronik der Fremde: haelt fest, wann ein Wesen Richtung Spawn vorgerueckt ist und wann Spieler es zurueckgedraengt
 * haben. Fuer Spieler lesbar mit /fremde chronik.
 * <p>
 * Das Vorruecken wird nicht laufend berechnet, sondern bei jedem neuen Spieltag durch Vergleich mit der zuletzt
 * bekannten Grundfront erkannt. Neue Wesen und der erste Start erzeugen keinen Eintrag.
 */
public final class Chronik
{
    private Chronik()
    {
    }

    public static void eintragen(final MinecraftServer server, final ChronikEintrag.Art art, final WesenDefinition def, final int von, final int nach)
    {
        final FremdeDaten daten = FremdeDaten.get(server);
        daten.chronikEintragen(new ChronikEintrag(daten.spieltag(), art, def.id(), von, nach));
        daten.setzeBekannteFront(def.id(), nach);
    }

    public static void pruefeVorruecken(final MinecraftServer server)
    {
        pruefeVorruecken(server, WesenRegister.alle());
    }

    public static void pruefeVorruecken(final MinecraftServer server, final Collection<WesenDefinition> wesen)
    {
        final FremdeDaten daten = FremdeDaten.get(server);
        for (final WesenDefinition def : wesen)
        {
            final int front = Front.grundfront(server, def);
            final Integer alt = daten.bekannteFront(def.id());
            if (alt != null && front < alt)
            {
                eintragen(server, ChronikEintrag.Art.VORGERUECKT, def, alt, front);
            }
            else if (alt == null || front != alt)
            {
                daten.setzeBekannteFront(def.id(), front);
            }
        }
    }

    public static Component text(final ChronikEintrag e)
    {
        final WesenDefinition def = WesenRegister.get(e.wesen());
        final Component name = def != null ? Zurueckdraengen.name(def) : Component.literal(pfad(e.wesen()));
        final String was = e.art() == ChronikEintrag.Art.VORGERUECKT ? " rückt vor: " : " wurde zurückgedrängt: ";
        return Component.literal("Tag " + e.tag() + ": ").append(name)
                .append(was + Ringe.name(e.von()) + " → " + Ringe.name(e.nach()) + " (Ring " + e.nach() + ")");
    }

    private static String pfad(final ResourceLocation id)
    {
        return id.getPath();
    }
}
