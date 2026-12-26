package fantasyserver.fremde.ausruestung;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** Spiegelschild: blockt wie ein Schild und wirft den Blick des Basilisken zurueck ({@link fantasyserver.fremde.entity.Basilisk}). */
public class Spiegelschild extends ShieldItem
{
    public Spiegelschild(final Properties eigenschaften)
    {
        super(eigenschaften);
    }

    @Override
    public String getDescriptionId(final ItemStack stack)
    {
        return getDescriptionId();
    }

    @Override
    public boolean isValidRepairItem(final ItemStack stack, final ItemStack mit)
    {
        return mit.is(Items.GLASS) || super.isValidRepairItem(stack, mit);
    }

    @Override
    public void appendHoverText(final ItemStack stack, final TooltipContext ctx, final List<Component> zeilen, final TooltipFlag art)
    {
        zeilen.add(Component.translatable("item.fremde.spiegelschild.hinweis").withStyle(ChatFormatting.GRAY));
    }
}
