package fantasyserver.fremde.ausruestung;

import fantasyserver.fremde.entity.Endsprung;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Ankerfrucht aus Chorusknospen: Wer sie isst und innerhalb einer Minute in die Leere faellt, steht wieder dort, wo er gegessen hat. */
public class Ankerfrucht extends Item
{
    public static final int DAUER = 1200;
    /** So weit unter der Welt greift der Anker. Schaden gibt es erst ab 64. */
    public static final int TIEFE = 6;
    private static final String MARKE = "fremde.anker";

    public Ankerfrucht(final Properties eigenschaften)
    {
        super(eigenschaften);
    }

    @Override
    public ItemStack finishUsingItem(final ItemStack stack, final Level level, final LivingEntity wer)
    {
        if (level instanceof ServerLevel sl && wer instanceof Player p)
        {
            p.getPersistentData().put(MARKE, ort(p, DAUER));
            p.displayClientMessage(Component.translatable("item.fremde.ankerfrucht.gesetzt"), true);
            sl.playSound(null, p.blockPosition(), SoundEvents.RESPAWN_ANCHOR_SET_SPAWN, SoundSource.PLAYERS, 0.6f, 1.3f);
        }
        return super.finishUsingItem(stack, level, wer);
    }

    /** Hier und jetzt, gueltig fuer so viele Ticks. */
    static CompoundTag ort(final Player p, final int dauer)
    {
        final CompoundTag t = new CompoundTag();
        t.putDouble("X", p.getX());
        t.putDouble("Y", p.getY());
        t.putDouble("Z", p.getZ());
        t.putString("Welt", p.level().dimension().location().toString());
        t.putLong("Bis", p.level().getGameTime() + dauer);
        return t;
    }

    /** Der gemerkte Ort, oder {@code null}, wenn er abgelaufen ist oder in einer anderen Welt liegt. */
    static Vec3 gilt(final Player p, final CompoundTag t)
    {
        return t.contains("Bis") && p.level().getGameTime() < t.getLong("Bis") && t.getString("Welt").equals(p.level().dimension().location().toString())
                ? new Vec3(t.getDouble("X"), t.getDouble("Y"), t.getDouble("Z")) : null;
    }

    public static boolean verankert(final Player p)
    {
        return gilt(p, p.getPersistentData().getCompound(MARKE)) != null;
    }

    /** Jeden Tick: Wer unter die Welt faellt, wird zurueckgeholt. */
    static void tick(final Player p)
    {
        if (p.getY() > p.level().getMinBuildHeight() - TIEFE || !p.isAlive() || p.isSpectator() || !(p.level() instanceof ServerLevel sl))
        {
            return;
        }
        final Vec3 wo = gilt(p, p.getPersistentData().getCompound(MARKE));
        if (wo == null)
        {
            return;
        }
        p.getPersistentData().remove(MARKE);
        Endsprung.versetze(sl, p, wo, SoundEvents.CHORUS_FRUIT_TELEPORT, 0.9f);
        sl.sendParticles(ParticleTypes.END_ROD, wo.x, wo.y + 1, wo.z, 20, 0.3, 0.6, 0.3, 0.05);
    }
}
