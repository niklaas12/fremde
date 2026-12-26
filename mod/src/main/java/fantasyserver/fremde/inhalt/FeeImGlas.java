package fantasyserver.fremde.inhalt;

import fantasyserver.fremde.entity.Fee;
import fantasyserver.fremde.entity.FremdeEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;

import java.util.List;

/** Fee im Glas: leuchtet in der Hand (LambDynamicLights). Rechtsklick auf einen Block laesst die Fee frei, die Flasche bleibt. */
public class FeeImGlas extends Item
{
    public FeeImGlas(final Properties eigenschaften)
    {
        super(eigenschaften.stacksTo(16));
    }

    /** @return die freigelassene Fee */
    public static Fee freilassen(final ServerLevel level, final BlockPos pos)
    {
        final Fee fee = FremdeEntities.FEE.get().create(level);
        if (fee != null)
        {
            fee.moveTo(pos.getX() + 0.5, pos.getY() + 0.2, pos.getZ() + 0.5, level.getRandom().nextFloat() * 360f, 0);
            level.addFreshEntity(fee);
            level.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.NEUTRAL, 1f, 1.4f);
        }
        return fee;
    }

    @Override
    public InteractionResult useOn(final UseOnContext kontext)
    {
        if (kontext.getLevel() instanceof ServerLevel level && freilassen(level, kontext.getClickedPos().relative(kontext.getClickedFace())) != null)
        {
            final Player p = kontext.getPlayer();
            kontext.getItemInHand().consume(1, p);
            if (p != null && !p.getAbilities().instabuild && !p.getInventory().add(new ItemStack(Items.GLASS_BOTTLE)))
            {
                p.drop(new ItemStack(Items.GLASS_BOTTLE), false);
            }
        }
        return InteractionResult.sidedSuccess(kontext.getLevel().isClientSide());
    }

    @Override
    public void appendHoverText(final ItemStack glas, final TooltipContext kontext, final List<Component> zeilen, final TooltipFlag art)
    {
        zeilen.add(Component.translatable("item.fremde.fee_im_glas.hinweis").withStyle(ChatFormatting.GRAY));
    }
}
