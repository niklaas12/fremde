package fantasyserver.fremde.inhalt;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import top.theillusivec4.curios.api.CuriosApi;

/**
 * Curios-Anbindung. Wird nur geladen, wenn Curios installiert ist (siehe {@link Moorherz#traegt}).
 */
final class CuriosAnbindung
{
    private CuriosAnbindung()
    {
    }

    static boolean traegt(final LivingEntity wer, final Item item)
    {
        return CuriosApi.getCuriosInventory(wer).map(inv -> inv.isEquipped(item)).orElse(false);
    }
}
