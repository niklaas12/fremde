package fantasyserver.fremde.drache;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Haupt eines Erstgeborenen: Trophaee ohne Nutzen, nur bruellen kann es noch. */
public class TrophaeeBlock extends HorizontalDirectionalBlock
{
    private static final VoxelShape FORM = Block.box(1, 0, 1, 15, 15, 15);
    private final Drachenelement element;

    public TrophaeeBlock(final Drachenelement element, final Properties eigenschaften)
    {
        super(eigenschaften);
        this.element = element;
        registerDefaultState(stateDefinition.any().setValue(FACING, net.minecraft.core.Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec()
    {
        return simpleCodec(p -> new TrophaeeBlock(element, p));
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

    @Override
    protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player spieler, final BlockHitResult treffer)
    {
        if (!level.isClientSide())
        {
            level.playSound(null, pos, Drachenhort.klang(element, "ambient"), SoundSource.BLOCKS, 1.5f, 0.7f);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
