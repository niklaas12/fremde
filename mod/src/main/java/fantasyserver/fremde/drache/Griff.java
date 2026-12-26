package fantasyserver.fremde.drache;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityMountEvent;

/**
 * Der Griff der grossen Drachen (docs/fremde/12-drachen.md, Abschnitt 11): Lindwurm und Schwingdrache halten einen Spieler als Passagier.
 * So folgt er ruckelfrei, auch bei schlechter Verbindung. Anders als aus einem Sattel kommt er mit Schleichen nicht frei, sondern nur
 * durch einen Treffer. Halten darf ein Drache nur kurz, jeder hat dafuer eine Frist.
 */
public final class Griff
{
    public static final int HINWEIS_NACH = 6;

    /** Ein Wesen, das Spieler im Griff haelt. */
    public interface Greifer
    {
        /** Haelt es gerade diesen Spieler? Nur auf dem Server bekannt. */
        boolean haelt(Player spieler);
    }

    private Griff()
    {
    }

    public static void register(final IEventBus bus)
    {
        bus.addListener(Griff::onAbsteigen);
    }

    /**
     * Sagt dem Gehaltenen, wie er freikommt. Minecraft zeigt beim Aufsitzen von selbst "Schleichen zum Absteigen" an, was hier nicht stimmt.
     * Deshalb kommt der Hinweis erst {@link #HINWEIS_NACH} Ticks nach dem Zupacken und ersetzt ihn.
     */
    public static void hinweis(final Player spieler, final int ticksGehalten)
    {
        if (ticksGehalten == HINWEIS_NACH)
        {
            spieler.displayClientMessage(Component.translatable("drache.fremde.griff"), true);
        }
    }

    private static void onAbsteigen(final EntityMountEvent e)
    {
        if (!e.isDismounting() || !(e.getEntityMounting() instanceof ServerPlayer p) || !(e.getEntityBeingMounted() instanceof Greifer g))
        {
            return;
        }
        final Entity drache = e.getEntityBeingMounted();
        // Nur das Absteigen durch Schleichen verhindern, nie Abmelden, Tod oder das Ende des Drachen
        if (p.isShiftKeyDown() && p.isAlive() && !p.hasDisconnected() && drache.isAlive() && g.haelt(p))
        {
            e.setCanceled(true);
        }
    }
}
