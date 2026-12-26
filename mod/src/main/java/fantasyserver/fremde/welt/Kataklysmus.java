package fantasyserver.fremde.welt;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.wesen.WesenDefinition;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;

import java.lang.reflect.Method;

/**
 * Laufender Kataklysmus (docs/fremde/04-kataklysmen.md).
 * <ul>
 *     <li>Quelle ist der Mod Kataklysmen, freiwillig: Der Server fragt einmal je Sekunde {@code KataklysmenApi.aktivesEvent} und
 *     {@code phase} ab. Es zaehlt nur der Ausbruch, nicht die Vorzeichen und nicht die Nachwirkung.</li>
 *     <li>Der Zugriff laeuft ueber Reflexion auf diese beiden Textabfragen: Beim Bauen haengt die Fremde nicht vom anderen Mod ab.</li>
 *     <li>Admins koennen einen Kataklysmus zum Testen erzwingen ({@code /fremde kataklysmus set}). Das wird nicht
 *     gespeichert.</li>
 * </ul>
 */
public final class Kataklysmus
{
    private static volatile boolean erzwingt;
    private static volatile String erzwungen;
    private static final int TAKT = 20;
    private static volatile String gemessen;
    private static Method event;
    private static Method phase;
    private static boolean gesucht;

    private Kataklysmus()
    {
    }

    /**
     * @return Id des Kataklysmus im Ausbruch (z. B. {@code ewiger_winter}) oder null
     */
    public static String aktuell()
    {
        return erzwingt ? erzwungen : gemessen;
    }

    /** Wie {@link #aktuell}, aber nur in der Oberwelt: Anderswo merken die Wesen nichts davon. */
    public static String in(final Level level)
    {
        return level.dimension() == Level.OVERWORLD ? aktuell() : null;
    }

    public static void onServerTick(final MinecraftServer server)
    {
        if (server.getTickCount() % TAKT == 0)
        {
            gemessen = frage(server);
        }
    }

    /** Ist der Mod Kataklysmen da und seine Schnittstelle lesbar? */
    public static boolean verbunden()
    {
        if (!gesucht)
        {
            gesucht = true;
            if (ModList.get() != null && ModList.get().isLoaded("kataklysmen"))
            {
                try
                {
                    final Class<?> api = Class.forName("de.fantasyserver.kataklysmen.api.KataklysmenApi");
                    final Method e = api.getMethod("aktivesEvent", MinecraftServer.class);
                    phase = api.getMethod("phase", MinecraftServer.class);
                    event = e;
                }
                catch (final ReflectiveOperationException | LinkageError e)
                {
                    Fremde.LOGGER.error("Schnittstelle von Kataklysmen nicht gefunden, Wesen der Fremde laeuft ohne Kataklysmen", e);
                }
            }
        }
        return event != null;
    }

    private static String frage(final MinecraftServer server)
    {
        if (!verbunden())
        {
            return null;
        }
        try
        {
            return event.invoke(null, server) instanceof String id && "active".equals(phase.invoke(null, server))
                    && WesenDefinition.KATAKLYSMEN.contains(id) ? id : null;
        }
        catch (final ReflectiveOperationException | RuntimeException e)
        {
            Fremde.LOGGER.error("Kataklysmen antwortet nicht, Wesen der Fremde achtet nicht mehr darauf", e);
            event = null;
            return null;
        }
    }

    /**
     * @param id einer der Kataklysmen aus {@link WesenDefinition#KATAKLYSMEN} oder null fuer "keiner"
     */
    public static void erzwinge(final String id)
    {
        if (id != null && !WesenDefinition.KATAKLYSMEN.contains(id))
        {
            throw new IllegalArgumentException("Unbekannter Kataklysmus: " + id);
        }
        erzwungen = id;
        erzwingt = true;
    }

    /** Hebt das Erzwingen auf: Es gilt wieder der Mod Kataklysmen. */
    public static void automatisch()
    {
        erzwingt = false;
        erzwungen = null;
    }

    public static boolean wirdErzwungen()
    {
        return erzwingt;
    }

    public static void zuruecksetzen()
    {
        gemessen = null;
        automatisch();
    }

    public static String name(final String id)
    {
        if (id == null)
        {
            return "keiner";
        }
        return switch (id)
        {
            case "ewiger_winter" -> "Ewiger Winter";
            case "aschesommer" -> "Aschesommer";
            case "sturmfront" -> "Sturmfront";
            case "wucherung" -> "Wucherung";
            case "ewige_nacht" -> "Ewige Nacht";
            default -> id;
        };
    }
}
