package fantasyserver.fremde.inhalt;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** Huehnergott: ein Stein mit Loch. Wer ihn irgendwo im Inventar traegt, den laesst die Mahr in Ruhe ({@link fantasyserver.fremde.kryptid.Feenvolk}). */
public class Huehnergott extends Item
{
    public Huehnergott(final Properties eigenschaften)
    {
        super(eigenschaften.stacksTo(1));
    }

    @Override
    public void appendHoverText(final ItemStack stein, final TooltipContext kontext, final List<Component> zeilen, final TooltipFlag art)
    {
        zeilen.add(Component.translatable("item.fremde.huehnergott.hinweis").withStyle(ChatFormatting.GRAY));
    }
}
