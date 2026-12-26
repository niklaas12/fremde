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
 * Vogelscheuche: haelt Aschkraehen von den Feldern fern. Im Umkreis von {@code kraehen.vogelscheucheRadius} Bloecken
 * (Startwert 16) picken Kraehen nicht an reifen Feldfruechten.
 * <p>
 * Das Modell ist knapp zwei Bloecke hoch, der Block selbst nur einer; gesetzt wird sie nur, wenn darueber Platz ist.
 * Gefunden wird sie ueber einen eigenen Point of Interest, damit die Kraehen nicht Bloecke absuchen muessen.
 */
public class VogelscheucheBlock extends HorizontalDirectionalBlock
{
    public static final MapCodec<VogelscheucheBlock> CODEC = simpleCodec(VogelscheucheBlock::new);
    private static final VoxelShape FORM = Shapes.or(Block.box(7, 0, 7, 9, 16, 9), Block.box(4, 9, 6, 12, 16, 10), Block.box(0, 15, 7, 16, 16, 9));

    public VogelscheucheBlock(final Properties eigenschaften)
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
        if (!ctx.getLevel().getBlockState(ctx.getClickedPos().above()).canBeReplaced())
        {
            return null;
        }
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext ctx)
    {
        return FORM;
    }

    /**
     * Steht im Umkreis von {@code kraehen.vogelscheucheRadius} Bloecken eine Vogelscheuche (oder im groesseren Umkreis
     * ein Strohwaechterkopf)?
     */
    public static boolean schuetzt(final ServerLevel level, final BlockPos pos)
    {
        final int radius = Config.VOGELSCHEUCHE_RADIUS.get();
        return level.getPoiManager()
                .getInRange(typ -> typ.is(FremdeItems.VOGELSCHEUCHE_POI.getKey()), pos, radius, PoiManager.Occupancy.ANY)
                .findAny().isPresent() || StrohwaechterkopfBlock.imUmkreis(level, pos);
    }
}
