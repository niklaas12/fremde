package fantasyserver.fremde.inhalt;

import fantasyserver.fremde.entity.BovistpulverGeschoss;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Bovistpulver (Bovistling): ein Wurfbeutel. Wo er aufplatzt, verlieren Wesen der Fremde in 5 Bloecken ihr Ziel und sind
 * 6 Sekunden benebelt. Ein Fluchtmittel fuer Bauende, die nicht kaempfen wollen.
 */
public class Bovistpulver extends Item
{
    public static final double RADIUS = 5.0;
    public static final int DAUER = 120;

    public Bovistpulver(final Properties eigenschaften)
    {
        super(eigenschaften);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(final Level level, final Player spieler, final InteractionHand hand)
    {
        final ItemStack stack = spieler.getItemInHand(hand);
        level.playSound(null, spieler.getX(), spieler.getY(), spieler.getZ(), SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.5f,
                0.4f / (level.getRandom().nextFloat() * 0.4f + 0.8f));
        if (!level.isClientSide())
        {
            final BovistpulverGeschoss geschoss = new BovistpulverGeschoss(level, spieler);
            geschoss.setItem(stack);
            geschoss.shootFromRotation(spieler, spieler.getXRot(), spieler.getYRot(), 0f, 1.2f, 1f);
            level.addFreshEntity(geschoss);
        }
        spieler.getCooldowns().addCooldown(this, 20);
        stack.consume(1, spieler);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
