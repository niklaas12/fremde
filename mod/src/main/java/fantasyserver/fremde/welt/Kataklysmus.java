package fantasyserver.fremde.welt;

import fantasyserver.fremde.wesen.WesenDefinition;

/**
 * Laufender Kataklysmus (docs/fremde/04-kataklysmen.md).
 * <ul>
 *     <li>Die Anbindung an den Mod Kataklysmen ist ausgesetzt (2026-12-17, der Mod ist noch nicht einsatzbereit):
 *     Ohne Befehl gibt es nie einen Kataklysmus (null), der Vorstoss durch Kataklysmen ist dann 0.</li>
 *     <li>Admins koennen einen Kataklysmus zum Testen erzwingen ({@code /fremde kataklysmus set}). Das wird nicht
 *     gespeichert.</li>
 * </ul>
 */
public final class Kataklysmus
{
    private static volatile boolean erzwingt;
    private static volatile String erzwungen;

    private Kataklysmus()
    {
    }

    /**
     * @return Id des Kataklysmus im Ausbruch (z. B. {@code ewiger_winter}) oder null
     */
    public static String aktuell()
    {
        return erzwingt ? erzwungen : null;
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

    /** Hebt das Erzwingen auf: kein Kataklysmus. */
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
