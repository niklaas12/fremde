package fantasyserver.fremde.inhalt;

import com.mojang.serialization.MapCodec;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

/** Stimmenglas (Geliehene Stimme): gibt den gemerkten Ruf auf Klick oder Redstone wieder. Beim Abbau bleibt die {@link Stimme} im Glas. */
public class StimmenglasBlock extends BaseEntityBlock
{
    public static final MapCodec<StimmenglasBlock> CODEC = simpleCodec(StimmenglasBlock::new);
    private static final VoxelShape FORM = Shapes.or(Block.box(5, 0, 5, 11, 9, 11), Block.box(6, 9, 6, 10, 12, 10));

    public StimmenglasBlock(final Properties eigenschaften)
    {
        super(eigenschaften);
        registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.POWERED, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec()
    {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder)
    {
        builder.add(BlockStateProperties.POWERED);
    }

    @Override
    public BlockState getStateForPlacement(final BlockPlaceContext ctx)
    {
        return defaultBlockState().setValue(BlockStateProperties.POWERED, ctx.getLevel().hasNeighborSignal(ctx.getClickedPos()));
    }

    @Override
    protected VoxelShape getShape(final BlockState zustand, final BlockGetter level, final BlockPos pos, final CollisionContext ctx)
    {
        return FORM;
    }

    @Override
    protected RenderShape getRenderShape(final BlockState zustand)
    {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state)
    {
        return new StimmenglasBlockEntity(pos, state);
    }

    @Override
    protected void neighborChanged(final BlockState zustand, final Level level, final BlockPos pos, final Block nachbar, final BlockPos von, final boolean bewegt)
    {
        final boolean strom = level.hasNeighborSignal(pos);
        if (!level.isClientSide() && strom != zustand.getValue(BlockStateProperties.POWERED))
        {
            level.setBlock(pos, zustand.setValue(BlockStateProperties.POWERED, strom), Block.UPDATE_ALL);
            if (strom && level.getBlockEntity(pos) instanceof StimmenglasBlockEntity be)
            {
                be.spiele();
            }
        }
    }

    @Override
    protected InteractionResult useWithoutItem(final BlockState zustand, final Level level, final BlockPos pos, final Player spieler, final BlockHitResult treffer)
    {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof StimmenglasBlockEntity be)
        {
            if (be.stimme() == null)
            {
                spieler.displayClientMessage(Component.translatable("block.fremde.stimmenglas.leer"), true);
            }
            else
            {
                be.spiele();
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    private static ItemStack stapel(final BlockEntity be)
    {
        final ItemStack s = new ItemStack(FremdeItems.STIMMENGLAS_ITEM.get());
        if (be instanceof StimmenglasBlockEntity glas && glas.stimme() != null)
        {
            s.set(Stimme.STIMME.get(), glas.stimme());
        }
        return s;
    }

    @Override
    protected List<ItemStack> getDrops(final BlockState zustand, final LootParams.Builder params)
    {
        return List.of(stapel(params.getOptionalParameter(LootContextParams.BLOCK_ENTITY)));
    }

    @Override
    public ItemStack getCloneItemStack(final LevelReader level, final BlockPos pos, final BlockState zustand)
    {
        return stapel(level.getBlockEntity(pos));
    }

    @Override
    public void appendHoverText(final ItemStack stack, final Item.TooltipContext ctx, final List<Component> zeilen, final TooltipFlag flag)
    {
        final Stimme s = stack.get(Stimme.STIMME.get());
        zeilen.add(s == null ? Component.translatable("block.fremde.stimmenglas.hinweis").withStyle(ChatFormatting.GRAY)
                : Component.translatable("block.fremde.stimmenglas.stimme", s.name()).withStyle(ChatFormatting.GOLD));
    }
}
