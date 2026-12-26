package fantasyserver.fremde.inhalt;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Sporenbeutel (Pilzling): Duenger fuer Ackerland. Duengt alle Pflanzen auf Ackerland im Umkreis von 2 Bloecken einmal.
 */
public class Sporenbeutel extends Item
{
    public static final int RADIUS = 2;

    public Sporenbeutel(final Properties eigenschaften)
    {
        super(eigenschaften);
    }

    @Override
    public InteractionResult useOn(final UseOnContext ctx)
    {
        final int n = duenge(ctx.getLevel(), ctx.getClickedPos());
        if (n == 0)
        {
            return InteractionResult.PASS;
        }
        if (ctx.getPlayer() == null || !ctx.getPlayer().getAbilities().instabuild)
        {
            ctx.getItemInHand().shrink(1);
        }
        return InteractionResult.sidedSuccess(ctx.getLevel().isClientSide());
    }

    /**
     * @return Anzahl geduengter Pflanzen (auf dem Client: Anzahl duengbarer Pflanzen)
     */
    public static int duenge(final Level level, final BlockPos mitte)
    {
        int n = 0;
        for (final BlockPos p : BlockPos.betweenClosed(mitte.offset(-RADIUS, -1, -RADIUS), mitte.offset(RADIUS, 1, RADIUS)))
        {
            final BlockState s = level.getBlockState(p);
            if (s.getBlock() instanceof BonemealableBlock b && level.getBlockState(p.below()).getBlock() instanceof FarmBlock
                    && b.isValidBonemealTarget(level, p, s))
            {
                n++;
                if (level instanceof ServerLevel server)
                {
                    b.performBonemeal(server, server.getRandom(), p.immutable(), s);
                    server.levelEvent(LevelEvent.PARTICLES_AND_SOUND_PLANT_GROWTH, p, 0);
                }
            }
        }
        return n;
    }
}
