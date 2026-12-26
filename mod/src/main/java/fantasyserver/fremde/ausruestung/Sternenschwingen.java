package fantasyserver.fremde.ausruestung;

import fantasyserver.fremde.inhalt.FremdeItems;
import net.minecraft.world.item.ElytraItem;
import net.minecraft.world.item.ItemStack;

/**
 * Elytren aus der Sternenhaut: halten doppelt so lange und werden mit Sternstaub geflickt. Der Flugbann gilt fuer sie wie fuer
 * alle Elytren (docs/fremde/06-flugbann.md).
 */
public class Sternenschwingen extends ElytraItem
{
    public Sternenschwingen(final Properties eigenschaften)
    {
        super(eigenschaften);
    }

    @Override
    public boolean isValidRepairItem(final ItemStack stack, final ItemStack material)
    {
        return material.is(FremdeItems.STERNSTAUB.get());
    }
}
