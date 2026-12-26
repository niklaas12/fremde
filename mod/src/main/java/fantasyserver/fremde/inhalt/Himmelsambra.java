package fantasyserver.fremde.inhalt;

import fantasyserver.fremde.entity.Wolkenwal;
import fantasyserver.fremde.spawn.Wolkenmeer;
import fantasyserver.fremde.welt.Ringe;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Himmelsambra (Wolkenwal). Hoch oben in der Fremde zerrieben, ruft ihr Duft einen Wolkenwal herbei, auf dem man mitreisen kann.
 */
public class Himmelsambra extends Item
{
    public static final int ABKLINGEN = 600;

    public Himmelsambra(final Properties eigenschaften)
    {
        super(eigenschaften);
    }

    /** Ab Y {@link Wolkenmeer#SPIELER_HOEHE} unter freiem Himmel, in der Oberwelt ausserhalb des Heimatlands. */
    public static boolean ortPasst(final ServerLevel level, final Player spieler, final int ring)
    {
        return level.dimension() == Level.OVERWORLD && ring >= 1 && spieler.getY() >= Wolkenmeer.SPIELER_HOEHE && level.canSeeSky(spieler.blockPosition().above());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(final Level level, final Player spieler, final InteractionHand hand)
    {
        final ItemStack stack = spieler.getItemInHand(hand);
        if (level instanceof ServerLevel sl)
        {
            if (!ortPasst(sl, spieler, Ringe.ring(Ringe.ringWert(sl, spieler.blockPosition()))))
            {
                spieler.displayClientMessage(Component.translatable("item.fremde.himmelsambra.ort").withStyle(ChatFormatting.GRAY), true);
                return InteractionResultHolder.fail(stack);
            }
            final Wolkenwal wal = Wolkenmeer.rufeWal(sl, spieler, sl.getRandom());
            if (wal == null)
            {
                spieler.displayClientMessage(Component.translatable("item.fremde.himmelsambra.keiner").withStyle(ChatFormatting.GRAY), true);
                return InteractionResultHolder.fail(stack);
            }
            spieler.displayClientMessage(Component.translatable("item.fremde.himmelsambra.gerufen").withStyle(ChatFormatting.AQUA), true);
            sl.sendParticles(ParticleTypes.CLOUD, spieler.getX(), spieler.getY() + 1.5, spieler.getZ(), 20, 0.3, 0.6, 0.3, 0.05);
            sl.playSound(null, wal.blockPosition(), FremdeSounds.WOLKENWAL_RUF.get(), SoundSource.NEUTRAL, 5f, 1f);
            stack.consume(1, spieler);
            spieler.getCooldowns().addCooldown(this, ABKLINGEN);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(final ItemStack stack, final TooltipContext ctx, final List<Component> zeilen, final TooltipFlag flag)
    {
        zeilen.add(Component.translatable("item.fremde.himmelsambra.hinweis").withStyle(ChatFormatting.GRAY));
    }
}
