package fantasyserver.fremde.wesen;

import fantasyserver.fremde.Config;
import fantasyserver.fremde.welt.Chronik;
import fantasyserver.fremde.welt.ChronikEintrag;
import fantasyserver.fremde.welt.FremdeDaten;
import fantasyserver.fremde.welt.Ringe;
import fantasyserver.fremde.welt.Welt;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/**
 * Zurueckdraengen (docs/fremde/01-grundlagen.md, Abschnitt 9).
 * <ul>
 *     <li>Kills eines Wesens durch Spieler zaehlen, wenn sie im Ring der Grundfront oder weiter innen fallen und die
 *         Grundfront nicht mehr im Heimatring liegt.</li>
 *     <li>Der Zaehler ist global pro Wesen und zerfaellt mit einer Halbwertszeit (Spieltage).</li>
 *     <li>Erreicht er die Schwelle, rueckt die Grundfront einen Ring nach aussen, die Wanderzeit startet neu, der
 *         Zaehler beginnt bei 0, und die Chronik bekommt einen Eintrag.</li>
 * </ul>
 */
public final class Zurueckdraengen
{
    public enum Ergebnis
    {
        ZAEHLT_NICHT, GEZAEHLT, ZURUECKGEDRAENGT
    }

    private Zurueckdraengen()
    {
    }

    /**
     * Schwelle nach Typ (rudel, einzel, gross/fuerst), fuer neutrale und passive Wesen mit Faktor. Das Datapack-Feld
     * {@code rueckdraengen_kills} ueberschreibt den Wert vollstaendig.
     */
    public static int schwelle(final WesenDefinition def)
    {
        if (def.daten().rueckdraengenKills().isPresent())
        {
            return Math.max(1, def.daten().rueckdraengenKills().get());
        }
        final int basis = switch (def.daten().typ())
        {
            case "rudel" -> Config.RUECK_RUDEL.get();
            case "einzel" -> Config.RUECK_EINZEL.get();
            default -> Config.RUECK_GROSS.get();
        };
        return "feindlich".equals(def.daten().verhalten()) ? basis : (int) Math.ceil(basis * Config.RUECK_FAKTOR_FRIEDLICH.get());
    }

    public static boolean zaehlt(final WesenDefinition def, final int grundfront, final int killRing)
    {
        return grundfront < def.heimatring() && killRing <= grundfront;
    }

    /**
     * @return Wert des Zaehlers zum Zeitpunkt {@code jetzt} (aktive Ticks) nach Zerfall
     */
    public static double wert(final FremdeDaten.KillZaehler z, final long jetzt, final double halbwertszeitTage)
    {
        if (z == null)
        {
            return 0;
        }
        final double tage = Math.max(0, jetzt - z.tick()) / (double) FremdeDaten.TICKS_PRO_TAG;
        return z.wert() * Math.pow(0.5, tage / halbwertszeitTage);
    }

    public static double wert(final MinecraftServer server, final WesenDefinition def)
    {
        final FremdeDaten daten = FremdeDaten.get(server);
        return wert(daten.killZaehler(def.id()), daten.aktiveTicks(), Config.RUECK_HALBWERTSZEIT.get());
    }

    /**
     * Zaehlt einen Kill eines Wesens im Ring {@code killRing}.
     */
    public static Ergebnis kill(final MinecraftServer server, final WesenDefinition def, final int killRing)
    {
        final FremdeDaten daten = FremdeDaten.get(server);
        final int front = Front.grundfront(server, def);
        if (!zaehlt(def, front, killRing))
        {
            return Ergebnis.ZAEHLT_NICHT;
        }
        final double neu = wert(server, def) + 1;
        if (neu + 1e-9 < schwelle(def))
        {
            daten.setzeKillZaehler(def.id(), new FremdeDaten.KillZaehler(neu, daten.aktiveTicks()));
            return Ergebnis.GEZAEHLT;
        }
        daten.setzeKillZaehler(def.id(), null);
        Front.setze(server, def, front + 1);
        final int nach = Front.grundfront(server, def);
        Chronik.eintragen(server, ChronikEintrag.Art.ZURUECKGEDRAENGT, def, front, nach);
        melde(server, def, front);
        return Ergebnis.ZURUECKGEDRAENGT;
    }

    /**
     * Spieler im frei gewordenen Ring hoeren einen Glockenton und sehen eine kurze Meldung.
     */
    private static void melde(final MinecraftServer server, final WesenDefinition def, final int freierRing)
    {
        final ServerLevel level = server.overworld();
        final Component text = Component.empty().append(name(def)).append(" weicht zurück.").withStyle(ChatFormatting.GOLD);
        for (final ServerPlayer p : level.players())
        {
            if (Ringe.ring(Ringe.ringWert(level, p.blockPosition())) == freierRing)
            {
                p.playNotifySound(SoundEvents.BELL_RESONATE, SoundSource.AMBIENT, 1.0f, 0.7f);
                p.displayClientMessage(text, true);
            }
        }
    }

    public static Component name(final WesenDefinition def)
    {
        return BuiltInRegistries.ENTITY_TYPE.getOptional(def.entity())
                .map(EntityType::getDescription)
                .orElse(Component.literal(def.id().getPath()));
    }

    public static WesenDefinition definition(final EntityType<?> typ)
    {
        final ResourceLocation key = BuiltInRegistries.ENTITY_TYPE.getKey(typ);
        for (final WesenDefinition def : WesenRegister.alle())
        {
            if (def.entity().equals(key))
            {
                return def;
            }
        }
        return null;
    }

    /**
     * Ein Wesen wurde von einem Spieler getoetet oder (Irrlicht) ausgeloescht. Das macht die Region unruhig, in jeder Welt der Fremde.
     * Zurueckgedraengt wird nur, was in der Oberwelt lebt und dort faellt.
     */
    public static Ergebnis getoetet(final Entity wesen, final Entity verursacher)
    {
        if (!(verursacher instanceof Player) || !(wesen.level() instanceof ServerLevel level) || Welt.von(level) == null
                || wesen instanceof fantasyserver.fremde.entity.FremdWesen w && !w.wild())
        {
            return Ergebnis.ZAEHLT_NICHT;
        }
        final WesenDefinition def = definition(wesen.getType());
        // Wesen ausserhalb der Stufen zaehlen nicht (08, Abschnitt 7)
        if (def == null || def.ausserhalb())
        {
            return Ergebnis.ZAEHLT_NICHT;
        }
        fantasyserver.fremde.unruhe.Unruhe.getoetet(level, def, wesen.blockPosition());
        if (Welt.von(level) != Welt.OBERWELT || def.welt() != Welt.OBERWELT)
        {
            return Ergebnis.ZAEHLT_NICHT;
        }
        return kill(level.getServer(), def, Ringe.ring(Ringe.ringWert(level, wesen.blockPosition())));
    }

    public static void onDeath(final LivingDeathEvent event)
    {
        if (!event.isCanceled())
        {
            getoetet(event.getEntity(), event.getSource().getEntity());
        }
    }
}
