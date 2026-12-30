package fantasyserver.fremde.unruhe;

import fantasyserver.fremde.Config;
import fantasyserver.fremde.fuerst.Fuersten;
import fantasyserver.fremde.spawn.Ruhe;
import fantasyserver.fremde.welt.FremdeDaten;
import fantasyserver.fremde.welt.Ringe;
import fantasyserver.fremde.welt.Welt;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.zivil.Zivilisation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.LongPredicate;

/**
 * Unruhe entsteht durch Taten, nicht durch Anwesenheit (docs/fremde/01-grundlagen.md, Abschnitt 7).
 * <ul>
 *     <li>Toetet ein Spieler ein wildes Wesen der Fremde, steigt die Unruhe der Region sofort, je nach Typ des Wesens.</li>
 *     <li>Abbauen in der Wildnis zaehlt wenig und ist je Spieler und Minute gedeckelt. Es wird einmal pro Minute verbucht.</li>
 *     <li>Weiter aussen zaehlt jede Tat mehr. Im Heimatland und an bewohnten Orten steigt die Unruhe durch Kaempfen und Abbauen nie, auch
 *     nicht als Nachbar.</li>
 *     <li>Was ein Spieler sich selbst eingebrockt hat, folgt ihm auch nach Hause ({@link #folge}).</li>
 *     <li>Sie breitet sich aus: Die 8 Nachbarregionen bekommen je einen Anteil, die 16 dahinter einen kleineren.</li>
 *     <li>Oberwelt und Nether haben getrennte Werte ({@link Welt}).</li>
 *     <li>Nach der letzten Tat gilt eine Schonfrist, dann klingt die Unruhe ab, auch wenn noch jemand da ist.</li>
 * </ul>
 */
public final class Unruhe
{
    public static final int ERFASSUNG_TICKS = 1200;
    private static final int AUFRAEUMEN_ERFASSUNGEN = 60;

    /** Abgebaute Bloecke der laufenden Minute und wo der letzte lag. */
    private record Abbau(ServerLevel level, BlockPos zuletzt, int bloecke)
    {
    }

    private static final Map<UUID, Abbau> ABBAU = new HashMap<>();
    private static long letzteErfassung = -1;
    private static int erfassungen;

    private Unruhe()
    {
    }

    public static int regionGroesse()
    {
        return Config.UNRUHE_REGION_CHUNKS.get();
    }

    public static long region(final BlockPos pos)
    {
        return UnruheDaten.regionVonChunk(pos.getX() >> 4, pos.getZ() >> 4, regionGroesse());
    }

    /** Ein Punkt in der Mitte der Region, Hoehe 64. */
    public static BlockPos mitte(final long region)
    {
        final int kante = regionGroesse() * 16;
        return new BlockPos(UnruheDaten.regionX(region) * kante + kante / 2, 64, UnruheDaten.regionZ(region) * kante + kante / 2);
    }

    /**
     * Aktuelle Unruhe an diesem Ort der Oberwelt (0 bis 100).
     */
    public static double wert(final MinecraftServer server, final BlockPos pos)
    {
        return wert(server.overworld(), pos);
    }

    public static Stufe stufe(final MinecraftServer server, final BlockPos pos)
    {
        return stufe(server.overworld(), pos);
    }

    /** Aktuelle Unruhe am Ort (0 bis 100). In Dimensionen ohne Fremde immer 0. */
    public static double wert(final ServerLevel level, final BlockPos pos)
    {
        return Welt.von(level) == null ? 0 : UnruheDaten.get(level).wert(region(pos), FremdeDaten.get(level.getServer()).aktiveTicks(), Regeln.ausConfig());
    }

    public static Stufe stufe(final ServerLevel level, final BlockPos pos)
    {
        return Stufe.von(wert(level, pos));
    }

    // ---------------------------------------------------------------- Regeln

    /** Wie stark Taten in diesem Ring zaehlen. Heimatland und bewohnte Orte: gar nicht. */
    public static double faktor(final int ring, final double zivilGrad)
    {
        if (ring <= 0 || Ruhe.bewohnt(zivilGrad))
        {
            return 0;
        }
        final List<? extends Double> l = Config.UNRUHE_FAKTOR_RING.get();
        return l.size() == Ringe.ANZAHL - 1 ? l.get(Math.min(ring, Ringe.ANZAHL - 1) - 1) : 1.0;
    }

    public static double faktor(final ServerLevel level, final BlockPos pos)
    {
        return Welt.von(level) != null ? faktor(Ringe.ring(Ringe.ringWert(level, pos)), Zivilisation.grad(level, pos)) : 0;
    }

    /**
     * Kern, ohne Weltzugriff (testbar): Punkte fuer die Region und die Anteile fuer die beiden Kreise von Nachbarn darum.
     *
     * @param gesperrt Nachbarregionen, in denen die Unruhe nie steigt (Heimatland, bewohnt)
     */
    public static void anwenden(final UnruheDaten daten, final long region, final double punkte, final LongPredicate gesperrt, final long jetzt, final Regeln r)
    {
        daten.erhoehe(region, punkte, jetzt, r);
        for (int dx = -2; dx <= 2; dx++)
        {
            for (int dz = -2; dz <= 2; dz++)
            {
                final double anteil = punkte * (Math.max(Math.abs(dx), Math.abs(dz)) < 2 ? r.anteilNachbarn() : r.anteilFern());
                final long nachbar = UnruheDaten.region(UnruheDaten.regionX(region) + dx, UnruheDaten.regionZ(region) + dz);
                if ((dx != 0 || dz != 0) && anteil > 0 && !gesperrt.test(nachbar))
                {
                    daten.erhoehe(nachbar, anteil, jetzt, r);
                }
            }
        }
    }

    // ---------------------------------------------------------------- Taten

    /**
     * Eine Tat an diesem Ort.
     *
     * @param punkte Punkte in Ring 4, weiter innen entsprechend weniger
     * @return tatsaechlich verbuchte Punkte fuer die Region
     */
    public static double tat(final ServerLevel level, final BlockPos pos, final double punkte)
    {
        final double p = punkte * faktor(level, pos);
        if (p > 0)
        {
            anwenden(UnruheDaten.get(level), region(pos), p, n -> faktor(level, mitte(n)) <= 0,
                    FremdeDaten.get(level.getServer()).aktiveTicks(), Regeln.ausConfig());
        }
        return p;
    }

    /**
     * Folge einer bewussten Tat (etwa Hortfrevel). Sie gilt auch an bewohnten Orten: Zuhause schuetzt vor dem, was man nicht in der Hand hat,
     * nicht vor den Folgen eigener Taten. Nachbarregionen bleiben verschont.
     */
    public static void folge(final ServerLevel level, final BlockPos pos, final double punkte)
    {
        if (Welt.von(level) == null)
        {
            return;
        }
        UnruheDaten.get(level).erhoehe(region(pos), punkte, FremdeDaten.get(level.getServer()).aktiveTicks(), Regeln.ausConfig());
    }

    /** Punkte fuer den Kill dieses Wesens. Wesen ausserhalb der Stufen und Fuersten (ihr Tod macht die Region still) zaehlen nicht. */
    public static double killPunkte(final WesenDefinition def, final Regeln r)
    {
        return def.ausserhalb() || Fuersten.istFuerst(def) ? 0 : r.kill(def.daten().typ());
    }

    /** Ein Spieler hat ein Tier oder Monster der Fremde getoetet (Pruefung in {@link fantasyserver.fremde.wesen.Zurueckdraengen#getoetet}). */
    public static void getoetet(final ServerLevel level, final WesenDefinition def, final BlockPos pos)
    {
        tat(level, pos, killPunkte(def, Regeln.ausConfig()));
    }

    /** Ein Block wurde ausserhalb bewohnter Orte abgebaut. */
    public static void abgebaut(final Player player, final BlockPos pos)
    {
        if (player instanceof ServerPlayer sp && !sp.isSpectator() && Welt.von(sp.level()) != null)
        {
            ABBAU.merge(sp.getUUID(), new Abbau(sp.serverLevel(), pos.immutable(), 1), (alt, neu) -> new Abbau(neu.level(), neu.zuletzt(), alt.bloecke() + 1));
        }
    }

    // ---------------------------------------------------------------- Ablauf

    public static void onServerTick(final MinecraftServer server)
    {
        if (server.getPlayerCount() == 0)
        {
            return;
        }
        final long jetzt = FremdeDaten.get(server).aktiveTicks();
        if (letzteErfassung >= 0 && jetzt - letzteErfassung < ERFASSUNG_TICKS && jetzt >= letzteErfassung)
        {
            return;
        }
        letzteErfassung = jetzt;
        final Regeln regeln = Regeln.ausConfig();
        ABBAU.values().forEach(a -> tat(a.level(), a.zuletzt(), regeln.abbau(a.bloecke())));
        ABBAU.clear();
        if (++erfassungen % AUFRAEUMEN_ERFASSUNGEN == 0)
        {
            for (final Welt w : Welt.values())
            {
                if (w.level(server) != null)
                {
                    UnruheDaten.get(w.level(server)).aufraeumen(jetzt, regeln);
                }
            }
        }
    }

    public static void onServerStopped()
    {
        ABBAU.clear();
        letzteErfassung = -1;
        erfassungen = 0;
    }
}
