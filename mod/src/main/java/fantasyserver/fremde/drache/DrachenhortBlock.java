package fantasyserver.fremde.drache;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Drachenhort: der Goldhaufen, auf dem ein echter Drache schlaeft (docs/fremde/12-drachen.md, Abschnitt 12). Solange der Drache lebt, laesst er
 * sich weder abbauen noch sprengen, und Trichter ziehen nichts heraus. Wer etwas herausnimmt, begeht Hortfrevel.
 */
public class DrachenhortBlock extends BaseEntityBlock
{
    public static final MapCodec<DrachenhortBlock> CODEC = simpleCodec(DrachenhortBlock::new);
    public static final BooleanProperty BEWACHT = BooleanProperty.create("bewacht");
    private static final VoxelShape FORM = Block.box(0, 0, 0, 16, 10, 16);

    public DrachenhortBlock(final Properties eigenschaften)
    {
        super(eigenschaften);
        registerDefaultState(stateDefinition.any().setValue(BEWACHT, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec()
    {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder)
    {
        builder.add(BEWACHT);
    }

    @Override
    protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext ctx)
    {
        return FORM;
    }

    @Override
    protected RenderShape getRenderShape(final BlockState state)
    {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state)
    {
        return new DrachenhortBlockEntity(pos, state);
    }

    @Override
    protected float getDestroyProgress(final BlockState state, final Player spieler, final BlockGetter level, final BlockPos pos)
    {
        return state.getValue(BEWACHT) ? 0f : super.getDestroyProgress(state, spieler, level, pos);
    }

    @Override
    public float getExplosionResistance(final BlockState state, final BlockGetter level, final BlockPos pos, final Explosion explosion)
    {
        return state.getValue(BEWACHT) ? 3_600_000f : super.getExplosionResistance(state, level, pos, explosion);
    }

    @Override
    protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player spieler, final BlockHitResult treffer)
    {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof DrachenhortBlockEntity hort)
        {
            spieler.openMenu(hort);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected void onRemove(final BlockState state, final Level level, final BlockPos pos, final BlockState neu, final boolean verschoben)
    {
        if (!state.is(neu.getBlock()))
        {
            if (level.getBlockEntity(pos) instanceof DrachenhortBlockEntity hort)
            {
                Containers.dropContents(level, pos, hort);
            }
            if (level instanceof ServerLevel sl)
            {
                HortDaten.get(sl).entferne(pos);
            }
        }
        super.onRemove(state, level, pos, neu, verschoben);
    }
}
