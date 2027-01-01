package fantasyserver.fremde.ausruestung;

import fantasyserver.fremde.inhalt.Fuerstenschatz;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;

/** Ausruestung aus dem End: Anker, Nachbild und die Versatzkette (Nebenhand oder Curios), an der jedes fuenfte Geschoss vorbeigeht. */
public final class Endschatz
{
    public static final int JEDES = 5;

    private Endschatz()
    {
    }

    static void register(final IEventBus bus)
    {
        bus.addListener(Endschatz::onGeschoss);
    }

    /** Jeden Tick, nur auf dem Server. */
    public static void tick(final Player p)
    {
        Ankerfrucht.tick(p);
        if (p.tickCount % 10 == 0)
        {
            Blinkpfote.tick(p);
        }
    }

    /** Ob dieses Geschoss vorbeigeht, steht fuer jedes fest: Sonst wuerde in jedem Tick neu gewuerfelt, den es im Spieler steckt. */
    public static boolean vorbei(final Projectile geschoss)
    {
        return Math.floorMod(geschoss.getUUID().hashCode(), JEDES) == 0;
    }

    private static void onGeschoss(final ProjectileImpactEvent e)
    {
        if (e.getRayTraceResult() instanceof EntityHitResult t && t.getEntity() instanceof Player p && vorbei(e.getProjectile()) && e.getProjectile().getOwner() != p
                && Fuerstenschatz.traegt(p, Ausruestung.VERSATZKETTE.get()))
        {
            e.setCanceled(true);
            if (p.level() instanceof ServerLevel sl)
            {
                sl.sendParticles(ParticleTypes.REVERSE_PORTAL, p.getX(), p.getY() + 1, p.getZ(), 4, 0.3, 0.5, 0.3, 0.02);
            }
        }
    }
}
