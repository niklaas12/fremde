package fantasyserver.fremde.bestiarium;

import fantasyserver.fremde.Config;
import fantasyserver.fremde.fuerst.Fuersten;
import fantasyserver.fremde.selten.SeltenDefinition;
import fantasyserver.fremde.selten.SeltenRegister;
import fantasyserver.fremde.welt.Jahreszeit;
import fantasyserver.fremde.wesen.Front;
import fantasyserver.fremde.wesen.Vorkommen;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.wesen.WesenRegister;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.MinecraftServer;

import java.util.List;

/**
 * Faehrtenkunde (docs/fremde/05-systematik.md, Abschnitt 4): Belohnung fuer eine vollstaendige Familie. Die Familienseite
 * zeigt pro Art, in welchen Ringen und Jahreszeiten sie gerade vorkommt.
 * <ul>
 *     <li>Wesen innerhalb der Stufen: Ringe aus der aktuellen Front, mit dem Vorstoss jeder Jahreszeit, in der sie aktiv
 *     sind (vereinigt). Der Vorstoss durch das Biom und die Bremse der Zivilisation zaehlen nicht, sie gelten nur an einem Ort.
 *     Die Unruhe bleibt unsichtbar.</li>
 *     <li>Seltene Formen: wie ihre Grundart, nur in ihren eigenen Jahreszeiten.</li>
 *     <li>Verborgene und legendaere Arten: ihre festen Ringe.</li>
 *     <li>Fremdfuersten: ab Ring {@link Fuersten#RING}.</li>
 *     <li>Wesen ausserhalb der Stufen: die Ringe, in denen sie einbrechen. Ohne Einbruch (Koenig in Gelb): {@link #SONDER}.</li>
 * </ul>
 *
 * @param ringe   Bit r fuer Ring r (0 bis 4), dazu {@link #SONDER}; -1, wenn die Faehrte nicht freigeschaltet ist
 * @param saisons Bit je Jahreszeit in der Reihenfolge von {@link WesenDefinition#SAISONS}
 */
public record Faehrte(int ringe, int saisons)
{
    /** Nicht freigeschaltet: Die Familie ist noch nicht vollstaendig. */
    public static final Faehrte KEINE = new Faehrte(-1, 0);
    /** Kommt nur auf besondere Weise (nicht durch Spawn oder Einbruch). */
    public static final int SONDER = 1 << 5;
    public static final int ALLE_SAISONS = (1 << WesenDefinition.SAISONS.size()) - 1;

    public static final StreamCodec<ByteBuf, Faehrte> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Faehrte::ringe,
            ByteBufCodecs.VAR_INT, Faehrte::saisons,
            Faehrte::new);

    public boolean bekannt()
    {
        return ringe >= 0;
    }

    /** Kommt die Art gerade irgendwo von selbst vor? */
    public boolean irgendwo()
    {
        return bekannt() && (ringe & 0x1F) != 0 && saisons != 0;
    }

    public boolean imRing(final int ring)
    {
        return bekannt() && (ringe & (1 << ring)) != 0;
    }

    /** Faehrte einer Art nach dem aktuellen Weltzustand. */
    public static Faehrte von(final MinecraftServer server, final Art art)
    {
        final boolean mitJahreszeiten = Jahreszeit.aktuell(server.overworld()) != null;
        final WesenDefinition def = WesenRegister.get(art.id());
        if (def != null)
        {
            return wesen(server, def, def.daten().aktiv(), mitJahreszeiten);
        }
        for (final WesenDefinition grund : WesenRegister.alle())
        {
            for (final WesenDefinition.Variante v : grund.daten().varianten())
            {
                if (art.id().getNamespace().equals(grund.id().getNamespace()) && v.id().equals(art.id().getPath()))
                {
                    final List<String> aktiv = grund.daten().aktiv().stream().filter(v.aktiv()::contains).toList();
                    return wesen(server, grund, aktiv, mitJahreszeiten);
                }
            }
        }
        final SeltenDefinition selten = SeltenRegister.get(art.id());
        if (selten != null)
        {
            int ringe = 0;
            for (final int r : selten.daten().ringe())
            {
                ringe |= 1 << r;
            }
            return new Faehrte(ringe, saisons(selten.daten().aktiv(), mitJahreszeiten));
        }
        return new Faehrte(SONDER, ALLE_SAISONS);
    }

    private static Faehrte wesen(final MinecraftServer server, final WesenDefinition def, final List<String> aktiv, final boolean mitJahreszeiten)
    {
        final int saisons = saisons(aktiv, mitJahreszeiten);
        if (Fuersten.istFuerst(def))
        {
            int ringe = 0;
            for (int r = Fuersten.RING; r <= 4; r++)
            {
                ringe |= 1 << r;
            }
            return new Faehrte(ringe, saisons);
        }
        if (def.ausserhalb())
        {
            final WesenDefinition.Einbruch e = def.daten().einbruch().orElseThrow();
            int ringe = 0;
            for (int r = 0; r <= 4; r++)
            {
                if (e.chance(r) > 0)
                {
                    ringe |= 1 << r;
                }
            }
            return new Faehrte(ringe == 0 ? SONDER : ringe, saisons);
        }
        final int grundfront = Front.grundfront(server, def);
        final double einwanderung = Front.einwanderung(server, def);
        final double abfall = Config.HAEUFIGKEIT_ABFALL.get();
        // Ausserhalb der Oberwelt gibt es keinen Rand nach innen
        final double rand = def.welt().wandert() ? Config.RAND_HAEUFIGKEIT.get() : 0;
        int ringe = 0;
        for (int i = 0; i < WesenDefinition.SAISONS.size(); i++)
        {
            if ((saisons & (1 << i)) == 0)
            {
                continue;
            }
            final String saison = mitJahreszeiten ? WesenDefinition.SAISONS.get(i) : null;
            ringe |= ringe(def, grundfront, einwanderung, saison, abfall, rand);
        }
        return new Faehrte(ringe, saisons);
    }

    /** Ringe, in denen das Wesen in dieser Jahreszeit vorkommt, ohne Biom und Zivilisation (Rechnung wie {@link Vorkommen#berechne}). */
    public static int ringe(final WesenDefinition def, final int grundfront, final double einwanderung, final String saison, final double abfall,
                     final double rand)
    {
        final double front = Vorkommen.effektiveFront(def, grundfront, Vorkommen.saisonVorstoss(def, saison), 0.0, 0.0);
        int ringe = 0;
        for (int r = 0; r <= 4; r++)
        {
            if (Vorkommen.heimatlandFrei(r, grundfront, 0.0))
            {
                continue;
            }
            double anteil = Vorkommen.frontAnteil(front, r, rand) * Vorkommen.heimatFaktor(def, r, abfall);
            if (r <= grundfront)
            {
                anteil *= einwanderung;
            }
            if (anteil > 0)
            {
                ringe |= 1 << r;
            }
        }
        return ringe;
    }

    /** Ohne Jahreszeiten (Ecliptic Seasons fehlt) ist jedes Wesen das ganze Jahr unterwegs. */
    private static int saisons(final List<String> aktiv, final boolean mitJahreszeiten)
    {
        if (!mitJahreszeiten)
        {
            return ALLE_SAISONS;
        }
        int maske = 0;
        for (int i = 0; i < WesenDefinition.SAISONS.size(); i++)
        {
            if (aktiv.contains(WesenDefinition.SAISONS.get(i)))
            {
                maske |= 1 << i;
            }
        }
        return maske;
    }

    /** Als Text: "Ring 2-4, Herbst, Winter" (Faehrtenkunde im Buch, Wunsch beim Sternling). */
    public Component text()
    {
        if ((ringe & SONDER) != 0)
        {
            return Component.translatable("bestiarium.fremde.faehrte.sonder");
        }
        if (!irgendwo())
        {
            return Component.translatable("bestiarium.fremde.faehrte.nirgends");
        }
        final MutableComponent text = Component.translatable("bestiarium.fremde.ring", bereiche(ringe));
        text.append(" \u00b7 ");
        if (saisons == ALLE_SAISONS)
        {
            return text.append(Component.translatable("bestiarium.fremde.faehrte.ganzjaehrig"));
        }
        if (Integer.bitCount(saisons) == WesenDefinition.SAISONS.size() - 1)
        {
            final int fehlt = Integer.numberOfTrailingZeros(~saisons & ALLE_SAISONS);
            return text.append(Component.translatable("bestiarium.fremde.faehrte.ausser",
                    Component.translatable("bestiarium.fremde.saison." + WesenDefinition.SAISONS.get(fehlt))));
        }
        boolean erste = true;
        for (int i = 0; i < WesenDefinition.SAISONS.size(); i++)
        {
            if ((saisons & (1 << i)) != 0)
            {
                if (!erste)
                {
                    text.append(", ");
                }
                text.append(Component.translatable("bestiarium.fremde.saison." + WesenDefinition.SAISONS.get(i)));
                erste = false;
            }
        }
        return text;
    }

    /** Ringe als Bereiche: Bits 1, 2, 3 und 4 ergeben "1\u20134", Bits 0 und 2 "0, 2". */
    public static String bereiche(final int maske)
    {
        final StringBuilder sb = new StringBuilder();
        int r = 0;
        while (r <= 4)
        {
            if ((maske & (1 << r)) == 0)
            {
                r++;
                continue;
            }
            int bis = r;
            while (bis < 4 && (maske & (1 << (bis + 1))) != 0)
            {
                bis++;
            }
            if (!sb.isEmpty())
            {
                sb.append(", ");
            }
            sb.append(r);
            if (bis > r)
            {
                sb.append('\u2013').append(bis);
            }
            r = bis + 1;
        }
        return sb.toString();
    }
}
