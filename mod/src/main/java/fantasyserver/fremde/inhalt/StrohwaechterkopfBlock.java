package fantasyserver.fremde.inhalt;

import com.mojang.serialization.MapCodec;
import fantasyserver.fremde.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Strohwaechterkopf (Beute des Strohwaechters): eine bessere Vogelscheuche. Im Umkreis von
 * {@code kraehen.strohwaechterkopfRadius} Bloecken (Startwert 48) picken Aschkraehen nicht an Feldern, und es spawnen
 * dort keine Aschkraehen.
 */
public class StrohwaechterkopfBlock extends HorizontalDirectionalBlock
{
    public static final MapCodec<StrohwaechterkopfBlock> CODEC = simpleCodec(StrohwaechterkopfBlock::new);
    private static final VoxelShape FORM = Shapes.or(Block.box(3, 0, 3, 13, 10, 13), Block.box(1, 10, 1, 15, 11, 15), Block.box(4, 11, 4, 12, 15, 12));

    public StrohwaechterkopfBlock(final Properties eigenschaften)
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
    protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext ctx)
    {
        return FORM;
    }

    /**
     * Steht im Umkreis von {@code kraehen.strohwaechterkopfRadius} Bloecken ein Strohwaechterkopf?
     */
    public static boolean imUmkreis(final ServerLevel level, final BlockPos pos)
    {
        final int radius = Config.STROHWAECHTERKOPF_RADIUS.get();
        return level.getPoiManager()
                .getInRange(typ -> typ.is(FremdeItems.STROHWAECHTERKOPF_POI.getKey()), pos, radius, PoiManager.Occupancy.ANY)
                .findAny().isPresent();
    }
}
