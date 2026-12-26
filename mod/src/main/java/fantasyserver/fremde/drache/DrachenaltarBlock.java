package fantasyserver.fremde.drache;

import com.mojang.serialization.MapCodec;
import fantasyserver.fremde.inhalt.FremdeItems;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Drachenaltar (docs/fremde/13-echte-drachen.md, Abschnitt 19): Hier ruft man einen Erstgeborenen. Solange er gerufen wird oder kaempft, ist der
 * Altar {@link #AKTIV} und laesst sich nicht abbauen.
 */
public class DrachenaltarBlock extends BaseEntityBlock
{
    public static final MapCodec<DrachenaltarBlock> CODEC = simpleCodec(DrachenaltarBlock::new);
    public static final BooleanProperty AKTIV = BooleanProperty.create("aktiv");
    private static final VoxelShape FORM = Block.box(0, 0, 0, 16, 14, 16);

    public DrachenaltarBlock(final Properties eigenschaften)
    {
        super(eigenschaften);
        registerDefaultState(stateDefinition.any().setValue(AKTIV, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec()
    {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder)
    {
        builder.add(AKTIV);
    }

    @Override
    protected RenderShape getRenderShape(final BlockState state)
    {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext ctx)
    {
        return FORM;
    }

    @Override
    public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state)
    {
        return new DrachenaltarBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(final Level level, final BlockState state, final BlockEntityType<T> typ)
    {
        return level.isClientSide() ? null : createTickerHelper(typ, Erstgeborene.DRACHENALTAR_BE.get(), (l, p, s, be) -> be.tick((ServerLevel) l));
    }

    @Override
    protected ItemInteractionResult useItemOn(final ItemStack stack, final BlockState state, final Level level, final BlockPos pos, final Player spieler,
                                              final InteractionHand hand, final BlockHitResult treffer)
    {
        if (!stack.is(FremdeItems.DRACHENHERZ.get()) && !stack.is(FremdeItems.DRACHENBLUT.get()))
        {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (spieler instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof DrachenaltarBlockEntity be)
        {
            be.gib(sp, stack);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player spieler, final BlockHitResult treffer)
    {
        if (spieler instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof DrachenaltarBlockEntity be)
        {
            be.beruehrt(sp);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected float getDestroyProgress(final BlockState state, final Player spieler, final BlockGetter level, final BlockPos pos)
    {
        return state.getValue(AKTIV) ? 0 : super.getDestroyProgress(state, spieler, level, pos);
    }

    @Override
    protected void onRemove(final BlockState state, final Level level, final BlockPos pos, final BlockState neu, final boolean bewegt)
    {
        if (!state.is(neu.getBlock()) && !state.getValue(AKTIV) && level.getBlockEntity(pos) instanceof DrachenaltarBlockEntity be)
        {
            be.nimmAlles().forEach(s -> popResource(level, pos, s));
        }
        super.onRemove(state, level, pos, neu, bewegt);
    }
}
