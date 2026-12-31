package fantasyserver.fremde.inhalt;

import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Wer die Last eines {@link fantasyserver.fremde.entity.Buesser} oder die Traegheit des Suendenbocks traegt, kann nicht sprinten. Der Client laesst es zusaetzlich gar nicht erst beginnen. */
public final class Busslast
{
    private Busslast()
    {
    }

    public static boolean traegt(final LivingEntity wer)
    {
        return wer.hasEffect(FremdeEffekte.BUSSLAST) || wer.hasEffect(FremdeEffekte.LAST_TRAEGHEIT);
    }

    public static void onPlayerTick(final PlayerTickEvent.Post event)
    {
        if (event.getEntity().isSprinting() && traegt(event.getEntity()))
        {
            event.getEntity().setSprinting(false);
        }
    }
}
