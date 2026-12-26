package fantasyserver.fremde.ausruestung;

import fantasyserver.fremde.inhalt.FremdeItems;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;

/**
 * Bogen mit einer Sehne aus Frostseide. Seine Pfeile unterkuehlen (siehe {@link AusruestungEreignisse}).
 */
public class Frostbogen extends BowItem
{
    public Frostbogen(final Properties eigenschaften)
    {
        super(eigenschaften);
    }

    @Override
    public boolean isValidRepairItem(final ItemStack stack, final ItemStack material)
    {
        return material.is(FremdeItems.FROSTSEIDE.get());
    }
}
