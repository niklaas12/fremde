package fantasyserver.fremde.ausruestung;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;

/**
 * Hornhelm: Rammstoesse von vorn prallen ab. Wer im Lauf zustoesst, richtet nur noch {@link #BLEIBT} des Schadens an, stoesst nicht zurueck und
 * taumelt selbst. Auch der Aufprall beim Gleiten tut weniger weh.
 */
public final class Hornhelm
{
    public static final float BLEIBT = 0.4f;
    /** Ab so vielen Bloecken je Tick ist es ein Ansturm: schneller als Gehen. */
    public static final double ANSTURM = 0.24;
    private static final String MARKE = "fremde.hornhelm";

    private Hornhelm()
    {
    }

    static void register(final IEventBus bus)
    {
        bus.addListener(Hornhelm::onSchaden);
        bus.addListener(Hornhelm::onRueckstoss);
    }

    public static boolean traegt(final LivingEntity wer)
    {
        return wer.getItemBySlot(EquipmentSlot.HEAD).is(Ausruestung.HORNHELM.get());
    }

    /** Faengt der Helm diesen Treffer ab? */
    public static boolean faengt(final LivingEntity wer, final DamageSource quelle)
    {
        return traegt(wer) && quelle.getDirectEntity() instanceof LivingEntity a && a == quelle.getEntity() && stuermt(a)
                && a.position().subtract(wer.position()).multiply(1, 0, 1).normalize().dot(Vec3.directionFromRotation(0, wer.getYRot())) > 0.3;
    }

    private static boolean stuermt(final Entity a)
    {
        return Math.max(Math.hypot(a.getX() - a.xo, a.getZ() - a.zo), a.getKnownMovement().horizontalDistance()) >= ANSTURM;
    }

    private static void onSchaden(final LivingIncomingDamageEvent e)
    {
        final LivingEntity wer = e.getEntity();
        if (!(wer.level() instanceof ServerLevel sl))
        {
            return;
        }
        if (e.getSource().is(DamageTypes.FLY_INTO_WALL) && traegt(wer))
        {
            e.setAmount(e.getAmount() * BLEIBT);
        }
        else if (faengt(wer, e.getSource()))
        {
            e.setAmount(e.getAmount() * BLEIBT);
            wer.getPersistentData().putLong(MARKE, sl.getGameTime());
            final LivingEntity a = (LivingEntity) e.getSource().getEntity();
            a.knockback(0.9, wer.getX() - a.getX(), wer.getZ() - a.getZ());
            sl.playSound(null, wer.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1f, 0.6f);
        }
    }

    private static void onRueckstoss(final LivingKnockBackEvent e)
    {
        if (geradeAbgefangen(e.getEntity()))
        {
            e.setCanceled(true);
        }
    }

    /** Prallte in diesem Tick ein Rammstoss ab? */
    public static boolean geradeAbgefangen(final LivingEntity wer)
    {
        return wer.getPersistentData().contains(MARKE) && wer.getPersistentData().getLong(MARKE) == wer.level().getGameTime();
    }
}
