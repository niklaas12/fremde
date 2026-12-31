package fantasyserver.fremde.fuerst;

import fantasyserver.fremde.inhalt.FremdeEffekte;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.UseAnim;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * Was eine Last ihrem Traeger nimmt. Traegheit verhindert das Rennen ({@link fantasyserver.fremde.inhalt.Busslast}), Hochmut das Springen (ueber das
 * Attribut am Effekt). Der Rest steht hier.
 */
public final class Lasten
{
    /** Zorn: so viel mehr Schaden nimmt der Traeger. */
    public static final float ZORN_MEHR = 1.25f;
    /** Neid: so viel seines Schadens bleibt. */
    public static final float NEID_BLEIBT = 0.75f;

    private Lasten()
    {
    }

    public static void register(final IEventBus bus)
    {
        bus.addListener(Lasten::onSchaden);
        bus.addListener(Lasten::onEssen);
    }

    private static void onSchaden(final LivingIncomingDamageEvent e)
    {
        if (e.getEntity().hasEffect(FremdeEffekte.LAST_ZORN))
        {
            e.setAmount(e.getAmount() * ZORN_MEHR);
        }
        if (e.getSource().getEntity() instanceof LivingEntity wer && wer.hasEffect(FremdeEffekte.LAST_NEID))
        {
            e.setAmount(e.getAmount() * NEID_BLEIBT);
        }
    }

    /** Laeuft auf beiden Seiten, damit der Klient gar nicht erst zu kauen beginnt. */
    private static void onEssen(final LivingEntityUseItemEvent.Start e)
    {
        final UseAnim art = e.getItem().getUseAnimation();
        if ((art == UseAnim.EAT || art == UseAnim.DRINK) && e.getEntity() instanceof Player p && p.hasEffect(FremdeEffekte.LAST_GIER))
        {
            e.setCanceled(true);
            p.displayClientMessage(net.minecraft.network.chat.Component.translatable("last.fremde.gier.satt"), true);
        }
    }
}
