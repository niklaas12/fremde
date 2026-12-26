package fantasyserver.fremde.inhalt;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Wolkenflaum (Schaefchenwolke). Auseinandergezupft traegt er {@link #DAUER} Ticks lang: Langsamer Fall, auch mitten im Sturz.
 */
public class Wolkenflaum extends Item
{
    public static final int DAUER = 200;
    public static final int ABKLINGEN = 100;

    public Wolkenflaum(final Properties eigenschaften)
    {
        super(eigenschaften);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(final Level level, final Player spieler, final InteractionHand hand)
    {
        final ItemStack stack = spieler.getItemInHand(hand);
        if (level instanceof ServerLevel sl)
        {
            spieler.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, DAUER, 0, false, false, true));
            spieler.resetFallDistance();
            sl.sendParticles(ParticleTypes.CLOUD, spieler.getX(), spieler.getY(), spieler.getZ(), 20, 0.5, 0.1, 0.5, 0.03);
            sl.playSound(null, spieler.blockPosition(), FremdeSounds.WOLKENFLAUM.get(), SoundSource.PLAYERS, 1f, 1f);
            stack.consume(1, spieler);
        }
        spieler.getCooldowns().addCooldown(this, ABKLINGEN);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(final ItemStack stack, final TooltipContext ctx, final List<Component> zeilen, final TooltipFlag flag)
    {
        zeilen.add(Component.translatable("item.fremde.wolkenflaum.hinweis").withStyle(ChatFormatting.GRAY));
    }
}
