package fantasyserver.fremde.wesen;

import fantasyserver.fremde.welt.FremdeDaten;
import net.minecraft.server.MinecraftServer;

/**
 * Wanderung der Wesen (docs/fremde/01-grundlagen.md, Abschnitt 5).
 * <ul>
 *     <li>Grundfront: startet im Heimatring und rueckt je volle Wanderzeit einen Ring Richtung Spawn, nie ueber die Grenze.</li>
 *     <li>Einwanderung: Im zuletzt erreichten Ring steigt die Haeufigkeit ueber eine Wanderzeit linear von 0 auf 1.</li>
 * </ul>
 * Ausserhalb der Oberwelt wandert nichts: Dort ist die Front immer der Heimatring.
 * <p>
 * Alles wird aus dem Spieltag berechnet, es gibt keinen Tick pro Wesen.
 */
public final class Front
{
    private Front()
    {
    }

    public static FrontStand stand(final WesenDefinition def, final FrontStand gespeichert)
    {
        if (gespeichert == null || !def.welt().wandert())
        {
            return new FrontStand(def.heimatring(), 0);
        }
        final int front = Math.max(def.grenze(), Math.min(def.heimatring(), gespeichert.basisFront()));
        return new FrontStand(front, gespeichert.basisTag());
    }

    public static int grundfront(final WesenDefinition def, final FrontStand gespeichert, final long spieltag)
    {
        final FrontStand s = stand(def, gespeichert);
        if (def.wanderzeit() <= 0)
        {
            return s.basisFront();
        }
        final long schritte = Math.max(0, spieltag - s.basisTag()) / def.wanderzeit();
        return (int) Math.max(def.grenze(), s.basisFront() - schritte);
    }

    /**
     * @return 0 bis 1: wie weit das Wesen im vordersten Ring schon eingewandert ist. Im Heimatring und in Ringen,
     * die es nicht neu erreicht hat (z. B. nach dem Zurueckdraengen), immer 1.
     */
    public static double einwanderung(final WesenDefinition def, final FrontStand gespeichert, final long spieltag)
    {
        final FrontStand s = stand(def, gespeichert);
        final int front = grundfront(def, gespeichert, spieltag);
        if (front >= s.basisFront() || def.wanderzeit() <= 0)
        {
            return 1.0;
        }
        final long ankunft = s.basisTag() + (long) (s.basisFront() - front) * def.wanderzeit();
        return Math.max(0.0, Math.min(1.0, (spieltag - ankunft) / (double) def.wanderzeit()));
    }

    // ---- Zugriff auf den Weltzustand

    public static int grundfront(final MinecraftServer server, final WesenDefinition def)
    {
        final FremdeDaten daten = FremdeDaten.get(server);
        return grundfront(def, daten.frontStand(def.id()), daten.spieltag());
    }

    public static double einwanderung(final MinecraftServer server, final WesenDefinition def)
    {
        final FremdeDaten daten = FremdeDaten.get(server);
        return einwanderung(def, daten.frontStand(def.id()), daten.spieltag());
    }

    /**
     * Setzt die Front ab dem aktuellen Spieltag neu (Admin-Befehl, spaeter Zurueckdraengen). Die Wanderzeit startet neu.
     */
    public static void setze(final MinecraftServer server, final WesenDefinition def, final int ring)
    {
        if (!def.welt().wandert())
        {
            return;
        }
        final FremdeDaten daten = FremdeDaten.get(server);
        final int front = Math.max(def.grenze(), Math.min(def.heimatring(), ring));
        daten.setzeFrontStand(def.id(), new FrontStand(front, daten.spieltag()));
        daten.setzeBekannteFront(def.id(), front);
    }
}
