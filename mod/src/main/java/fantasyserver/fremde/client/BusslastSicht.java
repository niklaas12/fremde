package fantasyserver.fremde.client;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.inhalt.Busslast;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;

/** Mit der Last der Buesser beginnt kein Sprint: Minecraft verlangt dafuer fast vollen Schub nach vorn. So flackert auch das Sichtfeld nicht. */
@EventBusSubscriber(modid = Fremde.MOD_ID, value = Dist.CLIENT)
public final class BusslastSicht
{
    private static final float ZU_WENIG = 0.79f;

    private BusslastSicht()
    {
    }

    @SubscribeEvent
    public static void onInput(final MovementInputUpdateEvent event)
    {
        if (event.getEntity() instanceof LocalPlayer p && Busslast.traegt(p))
        {
            p.setSprinting(false);
            event.getInput().forwardImpulse = Math.min(ZU_WENIG, event.getInput().forwardImpulse);
        }
    }
}
