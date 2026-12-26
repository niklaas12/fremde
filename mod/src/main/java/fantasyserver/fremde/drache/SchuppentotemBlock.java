package fantasyserver.fremde.drache;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Schuppentotem: Mitte eines Lagers der Schupplinge. Ein wildes ({@link #WILD}) haben sie selbst errichtet, es laesst nur Stoecke fallen.
 * Das eigene (Tausch beim Schuppenaeltesten) laesst sich versetzen, und Schupplinge, die in der Naehe auftauchen, bleiben auch bei ihm.
 */
public class SchuppentotemBlock extends HorizontalDirectionalBlock
{
    public static final MapCodec<SchuppentotemBlock> CODEC = simpleCodec(SchuppentotemBlock::new);
    public static final BooleanProperty WILD = BooleanProperty.create("wild");
    private static final VoxelShape FORM = Block.box(4, 0, 4, 12, 16, 12);

    public SchuppentotemBlock(final Properties eigenschaften)
    {
        super(eigenschaften);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(WILD, false));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec()
    {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder)
    {
        builder.add(FACING, WILD);
    }

    @Override
    public BlockState getStateForPlacement(final BlockPlaceContext kontext)
    {
        return defaultBlockState().setValue(FACING, kontext.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(final BlockState zustand, final BlockGetter level, final BlockPos pos, final CollisionContext kontext)
    {
        return FORM;
    }

    @Override
    protected void onPlace(final BlockState zustand, final Level level, final BlockPos pos, final BlockState alt, final boolean bewegt)
    {
        super.onPlace(zustand, level, pos, alt, bewegt);
        if (level instanceof ServerLevel sl && !alt.is(this))
        {
            LagerDaten.get(sl).totem(pos, true);
        }
    }

    @Override
    protected void onRemove(final BlockState zustand, final Level level, final BlockPos pos, final BlockState neu, final boolean bewegt)
    {
        if (level instanceof ServerLevel sl && !neu.is(this))
        {
            LagerDaten.get(sl).totem(pos, false);
        }
        super.onRemove(zustand, level, pos, neu, bewegt);
    }
}
