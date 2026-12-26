package fantasyserver.fremde.drache;

import fantasyserver.fremde.entity.Flugdrache;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Der Flugdrache auf der Schulter (docs/fremde/12-drachen.md, Abschnitt 5). Er reitet als Passagier auf dem Spieler, dadurch sehen ihn alle
 * ohne eigene Pakete. Minecraft speichert Passagiere von Spielern aber nicht. Deshalb liegt eine Kopie in den Daten des Spielers:
 * Beim Abmelden und beim Wechsel der Dimension wird er dort verstaut und danach wieder aufgesetzt. Waehrend er sitzt, frischt sie alle
 * {@link #SICHERN} Ticks auf, damit er auch einen Absturz des Servers uebersteht.
 */
public final class Schulter
{
    /** Anteil des Fallschadens, der bleibt. */
    public static final float FALLSCHADEN = 0.5f;
    public static final int SICHERN = 600;
    private static final String TAG = "fremde_schulter";

    private Schulter()
    {
    }

    public static void register(final IEventBus bus)
    {
        bus.addListener(Schulter::onSturz);
        bus.addListener((PlayerEvent.PlayerLoggedInEvent e) -> hole(e.getEntity()));
        bus.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> hole(e.getEntity()));
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            final Flugdrache f = auf(e.getEntity());
            if (f != null && e.getEntity() instanceof ServerPlayer sp)
            {
                verstaue(f, sp);
            }
        });
    }

    /** Der Flugdrache auf der Schulter dieses Spielers, oder null. */
    public static Flugdrache auf(final Player p)
    {
        for (final Entity e : p.getPassengers())
        {
            if (e instanceof Flugdrache f)
            {
                return f;
            }
        }
        return null;
    }

    public static boolean steigAuf(final Flugdrache f, final ServerPlayer sp)
    {
        if (!sp.getPassengers().isEmpty() || sp.isSpectator() || sp.isUnderWater() || !setzeAuf(f, sp))
        {
            return false;
        }
        sp.displayClientMessage(Component.translatable("entity.fremde.flugdrache.schulter"), true);
        return true;
    }

    private static boolean setzeAuf(final Flugdrache f, final ServerPlayer sp)
    {
        f.bereitmachen();
        // Erzwungen: Wer gerade abgestiegen ist, duerfte sonst drei Sekunden lang nicht wieder aufsteigen
        if (!f.startRiding(sp, true))
        {
            return false;
        }
        melde(sp);
        sichere(f, sp);
        return true;
    }

    /** Minecraft meldet Passagiere eines Spielers nur den anderen, nicht ihm selbst. */
    private static void melde(final ServerPlayer sp)
    {
        if (sp.connection != null)
        {
            sp.connection.send(new ClientboundSetPassengersPacket(sp));
        }
    }

    public static void sichere(final Flugdrache f, final ServerPlayer sp)
    {
        final CompoundTag tag = new CompoundTag();
        if (f.saveAsPassenger(tag))
        {
            sp.getPersistentData().put(TAG, tag);
        }
    }

    public static boolean verstaut(final Player p)
    {
        return p.getPersistentData().contains(TAG);
    }

    private static void verstaue(final Flugdrache f, final ServerPlayer sp)
    {
        final CompoundTag tag = new CompoundTag();
        final boolean ok = f.saveAsPassenger(tag);
        // Das Entfernen loescht die Kopie, deshalb kommt sie erst danach hinein
        f.discard();
        if (ok)
        {
            sp.getPersistentData().put(TAG, tag);
        }
    }

    /** Aufgerufen, sobald er nicht mehr auf dem Spieler sitzt. */
    public static void abgestiegen(final Flugdrache f, final ServerPlayer sp)
    {
        if (f.isRemoved())
        {
            // Gestorben oder entfernt: Er darf beim naechsten Anmelden nicht wiederkommen
            sp.getPersistentData().remove(TAG);
            return;
        }
        final Entity.RemovalReason grund = sp.getRemovalReason();
        if (sp.hasDisconnected() || grund == Entity.RemovalReason.CHANGED_DIMENSION || grund == Entity.RemovalReason.UNLOADED_WITH_PLAYER)
        {
            verstaue(f, sp);
            return;
        }
        sp.getPersistentData().remove(TAG);
        melde(sp);
    }

    /** Setzt einen verstauten Flugdrachen wieder auf die Schulter. */
    public static void hole(final Player p)
    {
        if (!(p instanceof ServerPlayer sp) || !verstaut(sp) || auf(sp) != null)
        {
            return;
        }
        final CompoundTag tag = sp.getPersistentData().getCompound(TAG);
        final Entity e = EntityType.loadEntityRecursive(tag, sp.serverLevel(), x -> {
            x.moveTo(sp.getX(), sp.getY(), sp.getZ(), sp.getYRot(), 0);
            return x;
        });
        // Ist er schon in der Welt (Absturz nach dem Absteigen), lehnt sie den Doppelgaenger ab
        if (!(e instanceof Flugdrache f) || !sp.serverLevel().addFreshEntity(f))
        {
            sp.getPersistentData().remove(TAG);
            return;
        }
        if (!setzeAuf(f, sp))
        {
            sp.getPersistentData().remove(TAG);
        }
    }

    private static void onSturz(final LivingFallEvent e)
    {
        if (e.getEntity() instanceof Player p && auf(p) != null)
        {
            e.setDamageMultiplier(e.getDamageMultiplier() * FALLSCHADEN);
        }
    }
}
