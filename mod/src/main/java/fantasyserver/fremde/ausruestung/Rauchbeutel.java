package fantasyserver.fremde.ausruestung;

import fantasyserver.fremde.entity.Russwolke;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Rauchbeutel aus Aschenflaum: eine {@link Russwolke} an der eigenen Stelle, wer darin steht, den verlieren alle Verfolger ausser Bossen. */
public class Rauchbeutel extends Item
{
    public static final int ABKLING = 200;

    public Rauchbeutel(final Properties eigenschaften)
    {
        super(eigenschaften);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(final Level level, final Player spieler, final InteractionHand hand)
    {
        final ItemStack stack = spieler.getItemInHand(hand);
        if (level instanceof ServerLevel sl)
        {
            Russwolke.entsteht(sl, spieler.position());
            stack.consume(1, spieler);
        }
        spieler.getCooldowns().addCooldown(this, ABKLING);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
