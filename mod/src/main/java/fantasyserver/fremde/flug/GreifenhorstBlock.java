package fantasyserver.fremde.flug;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Greifenhorst: das Nest der Windreisser oder ({@link #GROSS}) der Sturmschwinge, nur in der Welt. Wer es abbaut, bekommt Federn und den
 * Zorn der Voegel ({@link Horste#gestoert}). Verlassene Nester zerfallen, wenn niemand in der Naehe ist.
 */
public class GreifenhorstBlock extends Block
{
    public static final BooleanProperty GROSS = BooleanProperty.create("gross");
    private static final double RUHE = 48;
    private static final VoxelShape FORM = Block.box(0, 0, 0, 16, 7, 16);

    public GreifenhorstBlock(final Properties eigenschaften)
    {
        super(eigenschaften);
        registerDefaultState(stateDefinition.any().setValue(GROSS, false));
    }

    @Override
    protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder)
    {
        builder.add(GROSS);
    }

    @Override
    protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext ctx)
    {
        return FORM;
    }

    @Override
    public BlockState playerWillDestroy(final Level level, final BlockPos pos, final BlockState state, final Player spieler)
    {
        if (level instanceof ServerLevel sl)
        {
            Horste.gestoert(sl, pos, spieler);
        }
        return super.playerWillDestroy(level, pos, state, spieler);
    }

    @Override
    protected void randomTick(final BlockState state, final ServerLevel level, final BlockPos pos, final RandomSource zufall)
    {
        if (level.getNearestPlayer(pos.getX(), pos.getY(), pos.getZ(), RUHE, false) == null && Horste.bewohner(level, pos).isEmpty())
        {
            level.removeBlock(pos, false);
        }
    }
}
