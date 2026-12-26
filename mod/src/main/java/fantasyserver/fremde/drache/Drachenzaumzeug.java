package fantasyserver.fremde.drache;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** Zaehmt geschwaechte junge Drachen ({@link Zureiten}). Beim eigenen Drachen zeigt es seinen Stand, schleichend laesst es ihn frei. */
public class Drachenzaumzeug extends Item
{
    public Drachenzaumzeug(final Properties eigenschaften)
    {
        super(eigenschaften);
    }

    @Override
    public void appendHoverText(final ItemStack stack, final TooltipContext ctx, final List<Component> zeilen, final TooltipFlag art)
    {
        zeilen.add(Component.translatable("item.fremde.drachenzaumzeug.hinweis").withStyle(ChatFormatting.GRAY));
        zeilen.add(Component.translatable("item.fremde.drachenzaumzeug.hinweis2").withStyle(ChatFormatting.GRAY));
    }
}
