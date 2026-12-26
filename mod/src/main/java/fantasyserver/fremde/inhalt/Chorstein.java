package fantasyserver.fremde.inhalt;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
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
 * Chorstein (Tiefenchor, docs/fremde/08-aberrationen-und-jenseitige.md, Abschnitt 6.2): Rechtsklick nimmt eine Stufe Entrueckung
 * und verbraucht den Stein. Ohne Entrueckung passiert nichts.
 */
public class Chorstein extends Item
{
    public Chorstein(final Properties eigenschaften)
    {
        super(eigenschaften);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(final Level level, final Player spieler, final InteractionHand hand)
    {
        final ItemStack stein = spieler.getItemInHand(hand);
        if (Entrueckung.stufe(spieler) == 0)
        {
            return InteractionResultHolder.pass(stein);
        }
        if (spieler instanceof ServerPlayer)
        {
            Entrueckung.senke(spieler, 1);
            level.playSound(null, spieler.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1f, 0.7f);
            stein.consume(1, spieler);
            spieler.getCooldowns().addCooldown(this, 20);
        }
        return InteractionResultHolder.sidedSuccess(stein, level.isClientSide());
    }

    @Override
    public void appendHoverText(final ItemStack stein, final TooltipContext kontext, final List<Component> zeilen, final TooltipFlag art)
    {
        zeilen.add(Component.translatable("item.fremde.chorstein.hinweis").withStyle(ChatFormatting.GRAY));
    }
}
