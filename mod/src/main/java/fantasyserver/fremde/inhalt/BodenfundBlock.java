package fantasyserver.fremde.inhalt;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Flache Dekoration fuer den Boden (Fossilsplitter vom Grabwuehler). Ohne Kollision, dreht sich in Blickrichtung.
 */
public class BodenfundBlock extends HorizontalDirectionalBlock
{
    public static final MapCodec<BodenfundBlock> CODEC = simpleCodec(BodenfundBlock::new);
    private static final VoxelShape FORM = Block.box(2, 0, 2, 14, 2, 14);

    public BodenfundBlock(final Properties eigenschaften)
    {
        super(eigenschaften);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec()
    {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder)
    {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(final BlockPlaceContext ctx)
    {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(final BlockState zustand, final BlockGetter level, final BlockPos pos, final CollisionContext ctx)
    {
        return FORM;
    }

    @Override
    protected boolean canSurvive(final BlockState zustand, final LevelReader level, final BlockPos pos)
    {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(final BlockState zustand, final Direction richtung, final BlockState nachbar, final LevelAccessor level,
                                     final BlockPos pos, final BlockPos nachbarPos)
    {
        return richtung == Direction.DOWN && !canSurvive(zustand, level, pos) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(zustand, richtung, nachbar, level, pos, nachbarPos);
    }
}
