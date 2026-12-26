package fantasyserver.fremde.ausruestung;

import fantasyserver.fremde.inhalt.Fuerstenschatz;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Tauschband aus Tauschhaut (docs/fremde/08-aberrationen-und-jenseitige.md, Abschnitt 6.2): Schleichen und Rechtsklick auf ein
 * eigenes zahmes Tier tauscht den Platz mit ihm. So holt man Reittiere und Haustiere aus der Gefahr. Wirkt in der Hand, in der
 * Nebenhand oder im Talisman-Slot (Curios), alle {@link #ABKLING} Ticks.
 */
public class Tauschband extends Item
{
    public static final int ABKLING = 100;

    public Tauschband(final Properties eigenschaften)
    {
        super(eigenschaften);
    }

    public static boolean traegt(final Player p)
    {
        final Item band = Ausruestung.TAUSCHBAND.get();
        return p.getMainHandItem().is(band) || Fuerstenschatz.traegt(p, band);
    }

    /** Eigenes zahmes Tier (Haustiere und Reittiere mit Besitzer). */
    public static boolean eigenesTier(final Player p, final Entity e)
    {
        return e instanceof LivingEntity && e instanceof OwnableEntity o && p.getUUID().equals(o.getOwnerUUID());
    }

    static void onInteract(final PlayerInteractEvent.EntityInteract e)
    {
        final Player p = e.getEntity();
        if (!p.isShiftKeyDown() || !eigenesTier(p, e.getTarget()) || !traegt(p) || p.getVehicle() == e.getTarget()
                || p.getCooldowns().isOnCooldown(Ausruestung.TAUSCHBAND.get()))
        {
            return;
        }
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
        if (!p.level().isClientSide())
        {
            tauschen(p, (LivingEntity) e.getTarget());
            p.getCooldowns().addCooldown(Ausruestung.TAUSCHBAND.get(), ABKLING);
        }
    }

    public static void tauschen(final Player p, final LivingEntity tier)
    {
        final Vec3 hier = p.position();
        final Vec3 dort = tier.position();
        tier.stopRiding();
        p.teleportTo(dort.x, dort.y, dort.z);
        tier.teleportTo(hier.x, hier.y, hier.z);
        p.resetFallDistance();
        tier.resetFallDistance();
        p.level().playSound(null, hier.x, hier.y, hier.z, SoundEvents.CHORUS_FRUIT_TELEPORT, SoundSource.PLAYERS, 0.8f, 1.2f);
        p.level().playSound(null, dort.x, dort.y, dort.z, SoundEvents.CHORUS_FRUIT_TELEPORT, SoundSource.PLAYERS, 0.8f, 1.2f);
    }
}
