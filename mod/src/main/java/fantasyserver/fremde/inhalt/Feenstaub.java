package fantasyserver.fremde.inhalt;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * Feenstaub: auf eine Pflanze gestreut, waechst alles im Umkreis von 3 x 3 (auch eine Ebene hoeher und tiefer) wie mit Knochenmehl:
 * Feldfruechte, Ranken, Beerenstraeucher und Setzlinge. Ein Stueck je Wurf (Startwert).
 */
public class Feenstaub extends Item
{
    public static final int WEITE = 1;

    public Feenstaub(final Properties eigenschaften)
    {
        super(eigenschaften);
    }

    public static boolean pflanze(final BlockState s)
    {
        return s.getBlock() instanceof CropBlock || s.getBlock() instanceof StemBlock || s.getBlock() instanceof SaplingBlock
                || s.getBlock() instanceof SweetBerryBushBlock;
    }

    /** @return wie viele Pflanzen gewachsen sind */
    public static int streue(final ServerLevel level, final BlockPos mitte)
    {
        int n = 0;
        for (final BlockPos p : BlockPos.betweenClosed(mitte.offset(-WEITE, -1, -WEITE), mitte.offset(WEITE, 1, WEITE)))
        {
            final BlockState s = level.getBlockState(p);
            if (pflanze(s) && s.getBlock() instanceof BonemealableBlock b && b.isValidBonemealTarget(level, p, s))
            {
                b.performBonemeal(level, level.getRandom(), p.immutable(), s);
                level.levelEvent(1505, p, 0);
                n++;
            }
        }
        return n;
    }

    @Override
    public InteractionResult useOn(final UseOnContext kontext)
    {
        if (!(kontext.getLevel() instanceof ServerLevel level))
        {
            return pflanze(kontext.getLevel().getBlockState(kontext.getClickedPos())) ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }
        if (streue(level, kontext.getClickedPos()) == 0)
        {
            return InteractionResult.PASS;
        }
        kontext.getItemInHand().consume(1, kontext.getPlayer());
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(final ItemStack staub, final TooltipContext kontext, final List<Component> zeilen, final TooltipFlag art)
    {
        zeilen.add(Component.translatable("item.fremde.feenstaub.hinweis").withStyle(ChatFormatting.GRAY));
    }
}
