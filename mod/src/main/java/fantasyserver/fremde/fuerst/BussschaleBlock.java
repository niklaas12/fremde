package fantasyserver.fremde.fuerst;

import com.mojang.serialization.MapCodec;
import fantasyserver.fremde.inhalt.FremdeItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Schale vor dem Suendenbock: Ein Bussstein darin weckt ihn, waehrend des Kampfes legt man hier Lasten ab. Alles Weitere in {@link BussschaleBlockEntity}. */
public class BussschaleBlock extends BaseEntityBlock
{
    public enum Zustand implements StringRepresentable
    {
        /** Der Bock liegt da und wartet. */
        SCHLAF,
        /** Er ist wach. */
        WACH,
        /** Er ist fort. */
        LEER;

        @Override
        public String getSerializedName()
        {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static final MapCodec<BussschaleBlock> CODEC = simpleCodec(BussschaleBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<Zustand> ZUSTAND = EnumProperty.create("zustand", Zustand.class);
    private static final VoxelShape FORM = Shapes.or(Block.box(3, 0, 3, 13, 3, 13), Block.box(5, 3, 5, 11, 8, 11), Block.box(1, 8, 1, 15, 14, 15));

    public BussschaleBlock(final Properties eigenschaften)
    {
        super(eigenschaften);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(ZUSTAND, Zustand.LEER));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec()
    {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder)
    {
        builder.add(FACING, ZUSTAND);
    }

    @Override
    public BlockState getStateForPlacement(final BlockPlaceContext ctx)
    {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(final BlockState zustand, final Rotation drehung)
    {
        return zustand.setValue(FACING, drehung.rotate(zustand.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(final BlockState zustand, final Mirror spiegel)
    {
        return zustand.rotate(spiegel.getRotation(zustand.getValue(FACING)));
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
    public BlockEntity newBlockEntity(final BlockPos pos, final BlockState zustand)
    {
        return new BussschaleBlockEntity(pos, zustand);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(final Level level, final BlockState zustand, final BlockEntityType<T> typ)
    {
        return level.isClientSide() ? null : createTickerHelper(typ, FremdeItems.BUSSSCHALE_BE.get(), (l, p, s, be) -> be.tick((net.minecraft.server.level.ServerLevel) l));
    }

    @Override
    protected ItemInteractionResult useItemOn(final ItemStack stack, final BlockState zustand, final Level level, final BlockPos pos, final Player p,
                                              final InteractionHand hand, final BlockHitResult treffer)
    {
        if (!stack.is(FremdeItems.BUSSSTEIN.get()))
        {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level.getBlockEntity(pos) instanceof BussschaleBlockEntity be && !level.isClientSide() && be.gib(p))
        {
            stack.consume(1, p);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(final BlockState zustand, final Level level, final BlockPos pos, final Player p, final BlockHitResult treffer)
    {
        if (level.getBlockEntity(pos) instanceof BussschaleBlockEntity be && !level.isClientSide())
        {
            be.reiche(p);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public void animateTick(final BlockState zustand, final Level level, final BlockPos pos, final RandomSource zufall)
    {
        if (zustand.getValue(ZUSTAND) != Zustand.LEER && zufall.nextInt(3) == 0)
        {
            level.addParticle(zustand.getValue(ZUSTAND) == Zustand.WACH ? ParticleTypes.FLAME : ParticleTypes.SMOKE, pos.getX() + 0.3 + zufall.nextDouble() * 0.4, pos.getY() + 0.9,
                    pos.getZ() + 0.3 + zufall.nextDouble() * 0.4, 0, 0.02, 0);
        }
    }
}
