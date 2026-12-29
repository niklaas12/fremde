package fantasyserver.fremde.unruhe;

import fantasyserver.fremde.Config;

/**
 * Zahlen der Unruhe. In Tests werden sie direkt gesetzt, im Spiel kommen sie aus der Config.
 *
 * @param punkteRudel      Punkte je getoetetem Rudelwesen (in Ring 4)
 * @param punkteEinzel     Punkte je getoetetem Einzelwesen
 * @param punkteGross      Punkte je getoetetem Grosswesen
 * @param punkteProBlock   Punkte je abgebautem Block
 * @param abbauProMinute   hoechstens so viele Punkte je Spieler und Minute durch Abbauen
 * @param schonfristTage   Spieltage nach der letzten Tat ohne Abklingen
 * @param halbwertszeit    Halbwertszeit des Abklingens in Spieltagen
 * @param anteilNachbarn   Anteil fuer jede der 8 Nachbarregionen
 * @param anteilFern       Anteil fuer jede der 16 Regionen dahinter
 */
public record Regeln(double punkteRudel, double punkteEinzel, double punkteGross, double punkteProBlock, double abbauProMinute,
                     double schonfristTage, double halbwertszeit, double anteilNachbarn, double anteilFern)
{
    public static final Regeln STANDARD = new Regeln(2, 6, 12, 0.01, 0.25, 1, 3, 0.5, 0.2);

    public static Regeln ausConfig()
    {
        return new Regeln(Config.UNRUHE_PUNKTE_RUDEL.get(), Config.UNRUHE_PUNKTE_EINZEL.get(), Config.UNRUHE_PUNKTE_GROSS.get(),
                Config.UNRUHE_PUNKTE_PRO_BLOCK.get(), Config.UNRUHE_ABBAU_PRO_MINUTE.get(), Config.UNRUHE_SCHONFRIST.get(),
                Config.UNRUHE_HALBWERTSZEIT.get(), Config.UNRUHE_ANTEIL_NACHBARN.get(), Config.UNRUHE_ANTEIL_FERN.get());
    }

    /** Punkte fuer einen Kill nach dem Typ des Wesens (rudel, einzel, gross). */
    public double kill(final String typ)
    {
        return switch (typ)
        {
            case "rudel" -> punkteRudel;
            case "einzel" -> punkteEinzel;
            default -> punkteGross;
        };
    }

    /** Punkte fuer so viele Bloecke innerhalb einer Minute. */
    public double abbau(final int bloecke)
    {
        return Math.min(abbauProMinute, bloecke * punkteProBlock);
    }
}
