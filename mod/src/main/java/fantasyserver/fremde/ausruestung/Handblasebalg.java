package fantasyserver.fremde.ausruestung;

import fantasyserver.fremde.entity.Glutbalg;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/** Handblasebalg aus Balgleder: pustet weg, was vor einem steht, lenkt Geschosse um und facht einen brennenden Ofen an. */
public class Handblasebalg extends Item
{
    public static final double WEIT = 6;
    public static final double KRAFT = 1.2;
    public static final int ABKLING = 40;
    /** So viele Ticks laeuft der Ofen je Stoss vor. */
    public static final int VORLAUF = 60;

    public Handblasebalg(final Properties eigenschaften)
    {
        super(eigenschaften);
    }

    @Override
    public InteractionResult useOn(final UseOnContext ctx)
    {
        final Player p = ctx.getPlayer();
        if (p == null || !(ctx.getLevel().getBlockState(ctx.getClickedPos()).getBlock() instanceof net.minecraft.world.level.block.AbstractFurnaceBlock))
        {
            return InteractionResult.PASS;
        }
        if (ctx.getLevel() instanceof ServerLevel sl && Glutbalg.facheAn(sl, ctx.getClickedPos(), VORLAUF))
        {
            fertig(sl, p, ctx.getItemInHand(), ctx.getHand());
        }
        return InteractionResult.sidedSuccess(ctx.getLevel().isClientSide());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(final Level level, final Player p, final InteractionHand hand)
    {
        final ItemStack stack = p.getItemInHand(hand);
        if (level instanceof ServerLevel sl)
        {
            Glutbalg.stoss(sl, p, p.getEyePosition().add(0, -0.3, 0), p.getLookAngle(), WEIT, KRAFT);
            fertig(sl, p, stack, hand);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    private void fertig(final ServerLevel sl, final Player p, final ItemStack stack, final InteractionHand hand)
    {
        stack.hurtAndBreak(1, p, LivingEntity.getSlotForHand(hand));
        p.getCooldowns().addCooldown(this, ABKLING);
        sl.playSound(null, p.blockPosition(), SoundEvents.BREEZE_SHOOT, SoundSource.PLAYERS, 0.8f, 0.8f);
    }
}
