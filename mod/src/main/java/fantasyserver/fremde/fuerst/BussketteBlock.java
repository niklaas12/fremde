package fantasyserver.fremde.fuerst;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;

import java.util.List;

/** Kette der Traegheit: spannt sich quer ueber einen Weg und zerfaellt nach {@link #DAUER} Ticks. Man kann sie zerschlagen. Der Bock laeuft hindurch. */
public class BussketteBlock extends ChainBlock
{
    public static final int DAUER = 240;

    public BussketteBlock(final Properties eigenschaften)
    {
        super(eigenschaften);
    }

    /** Nur in freie Felder, in denen niemand steht. */
    public static int spanne(final ServerLevel level, final List<BlockPos> felder, final Direction.Axis achse, final BlockState kette)
    {
        int n = 0;
        for (final BlockPos p : felder)
        {
            if (level.getBlockState(p).isAir() && level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, new net.minecraft.world.phys.AABB(p)).isEmpty())
            {
                level.setBlock(p, kette.setValue(AXIS, achse), 3);
                level.scheduleTick(p, kette.getBlock(), DAUER);
                n++;
            }
        }
        return n;
    }

    @Override
    protected void tick(final BlockState zustand, final ServerLevel level, final BlockPos pos, final RandomSource zufall)
    {
        level.destroyBlock(pos, false);
    }

    /** Die Wegsuche des Bocks soll sie nicht umgehen: Er reisst sie nieder. */
    @Override
    protected boolean isPathfindable(final BlockState zustand, final PathComputationType art)
    {
        return true;
    }
}
