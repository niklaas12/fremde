package fantasyserver.fremde.inhalt;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Klagtraenen (docs/fremde/10-kryptiden.md, Abschnitt 3.2): Trinken entfernt Blindheit, Dunkelheit und Uebelkeit.
 */
public class Klagtraenen extends Item
{
    public Klagtraenen(final Properties eigenschaften)
    {
        super(eigenschaften.stacksTo(16));
    }

    @Override
    public ItemStack finishUsingItem(final ItemStack stack, final Level level, final LivingEntity wer)
    {
        if (!level.isClientSide())
        {
            klar(wer);
        }
        if (wer instanceof Player p && p.hasInfiniteMaterials())
        {
            return stack;
        }
        stack.shrink(1);
        if (stack.isEmpty())
        {
            return new ItemStack(Items.GLASS_BOTTLE);
        }
        if (wer instanceof Player p && !p.getInventory().add(new ItemStack(Items.GLASS_BOTTLE)))
        {
            p.drop(new ItemStack(Items.GLASS_BOTTLE), false);
        }
        return stack;
    }

    /** Wirkung der Traenen. */
    public static void klar(final LivingEntity wer)
    {
        wer.removeEffect(MobEffects.BLINDNESS);
        wer.removeEffect(MobEffects.DARKNESS);
        wer.removeEffect(MobEffects.CONFUSION);
    }

    @Override
    public int getUseDuration(final ItemStack stack, final LivingEntity wer)
    {
        return 32;
    }

    @Override
    public UseAnim getUseAnimation(final ItemStack stack)
    {
        return UseAnim.DRINK;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(final Level level, final Player spieler, final InteractionHand hand)
    {
        return ItemUtils.startUsingInstantly(level, spieler, hand);
    }

    @Override
    public void appendHoverText(final ItemStack stack, final TooltipContext ctx, final List<Component> zeilen, final TooltipFlag flag)
    {
        zeilen.add(Component.translatable("item.fremde.klagtraenen.hinweis").withStyle(ChatFormatting.GRAY));
    }
}
