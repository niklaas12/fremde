package fantasyserver.fremde.ausruestung;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Alte Kelle aus dem Alten Lot: setzt bis zu {@link #REIHE} Bloecke aus der anderen Hand in einer Reihe, von der angeklickten Flaeche weg.
 * Jeder Block geht durch {@link ItemStack#useOn}, genau wie von Hand: Schutzgebiete und andere Mods entscheiden also mit.
 */
public class AlteKelle extends Item
{
    public static final int REIHE = 5;
    public static final int ABKLING = 6;

    public AlteKelle(final Properties eigenschaften)
    {
        super(eigenschaften);
    }

    @Override
    public InteractionResult useOn(final UseOnContext ctx)
    {
        final Player p = ctx.getPlayer();
        if (p == null)
        {
            return InteractionResult.PASS;
        }
        final InteractionHand andere = ctx.getHand() == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        final ItemStack bloecke = p.getItemInHand(andere);
        if (!(bloecke.getItem() instanceof BlockItem))
        {
            return InteractionResult.PASS;
        }
        if (ctx.getLevel() instanceof ServerLevel sl)
        {
            final int n = setze(sl, p, andere, ctx.getClickedPos(), ctx.getClickedFace());
            if (n == 0)
            {
                return InteractionResult.FAIL;
            }
            ctx.getItemInHand().hurtAndBreak(n, p, LivingEntity.getSlotForHand(ctx.getHand()));
            p.getCooldowns().addCooldown(this, ABKLING);
        }
        return InteractionResult.sidedSuccess(ctx.getLevel().isClientSide());
    }

    /** @return wie viele Bloecke gesetzt wurden. Beim ersten, der nicht geht, ist Schluss */
    public static int setze(final ServerLevel sl, final Player p, final InteractionHand hand, final BlockPos an, final Direction seite)
    {
        final ItemStack stack = p.getItemInHand(hand);
        final Item was = stack.getItem();
        BlockPos von = an;
        int n = 0;
        while (n < REIHE && stack.is(was) && !stack.isEmpty())
        {
            final int vorher = stack.getCount();
            final Vec3 punkt = Vec3.atCenterOf(von).relative(seite, 0.5);
            if (!stack.useOn(new UseOnContext(sl, p, hand, stack, new BlockHitResult(punkt, seite, von, false))).consumesAction())
            {
                break;
            }
            if (p.hasInfiniteMaterials())
            {
                stack.setCount(vorher);
            }
            n++;
            // War die Stelle selbst ersetzbar (Gras, Schnee), steht der Block dort und nicht davor
            final BlockPos davor = von.relative(seite);
            von = n == 1 && was instanceof BlockItem b && sl.getBlockState(an).is(b.getBlock()) && !sl.getBlockState(davor).is(b.getBlock()) ? an : davor;
        }
        return n;
    }
}
