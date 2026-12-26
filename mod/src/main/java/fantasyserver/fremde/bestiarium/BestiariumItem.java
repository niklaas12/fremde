package fantasyserver.fremde.bestiarium;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Das Bestiarium: ein Notizbuch. Rechtsklick oeffnet es; den Inhalt schickt der Server, weil das Wissen am Spieler haengt.
 */
public class BestiariumItem extends Item
{
    public BestiariumItem(final Properties eigenschaften)
    {
        super(eigenschaften);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(final Level level, final Player spieler, final InteractionHand hand)
    {
        if (spieler instanceof ServerPlayer sp)
        {
            Bestiarium.oeffnen(sp);
        }
        return InteractionResultHolder.sidedSuccess(spieler.getItemInHand(hand), level.isClientSide());
    }
}
