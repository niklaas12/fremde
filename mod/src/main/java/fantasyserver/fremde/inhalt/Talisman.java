package fantasyserver.fremde.inhalt;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Ein Talisman, der in der Nebenhand oder im Curios-Talisman-Slot wirkt ({@link Fuerstenschatz#traegt}). Die Wirkung steht beim
 * jeweiligen System, hier nur der Hinweis {@code <item>.hinweis}. Blasse Maske und Gelbes Zeichen (08, Abschnitt 6.2).
 */
public class Talisman extends Item
{
    public Talisman(final Properties eigenschaften)
    {
        super(eigenschaften.stacksTo(1));
    }

    @Override
    public void appendHoverText(final ItemStack stack, final TooltipContext ctx, final List<Component> zeilen, final TooltipFlag flag)
    {
        zeilen.add(Component.translatable(getDescriptionId() + ".hinweis").withStyle(ChatFormatting.GRAY));
    }
}
