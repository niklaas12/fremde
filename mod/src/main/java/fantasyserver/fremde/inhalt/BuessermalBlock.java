package fantasyserver.fremde.inhalt;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Buessermal: der Steinhaufen, den ein Zug {@link fantasyserver.fremde.entity.Buesser} hinterlaesst. Wer ihn oeffnet oder abbaut, bekommt den Fund
 * (Loot-Tabelle {@code fremde:blocks/buessermal}). Unberuehrt zerfaellt er nach {@link #DAUER} Ticks.
 */
public class BuessermalBlock extends Block
{
    public static final MapCodec<BuessermalBlock> CODEC = simpleCodec(BuessermalBlock::new);
    public static final int DAUER = 6000;
    private static final VoxelShape FORM = Block.box(2, 0, 2, 14, 8, 14);

    public BuessermalBlock(final Properties eigenschaften)
    {
        super(eigenschaften);
    }

    @Override
    protected MapCodec<? extends Block> codec()
    {
        return CODEC;
    }

    public static void setze(final ServerLevel level, final BlockPos pos)
    {
        level.setBlockAndUpdate(pos, FremdeItems.BUESSERMAL.get().defaultBlockState());
        level.scheduleTick(pos, FremdeItems.BUESSERMAL.get(), DAUER);
    }

    @Override
    protected void tick(final BlockState zustand, final ServerLevel level, final BlockPos pos, final RandomSource zufall)
    {
        level.destroyBlock(pos, false);
    }

    @Override
    protected InteractionResult useWithoutItem(final BlockState zustand, final Level level, final BlockPos pos, final Player spieler, final BlockHitResult treffer)
    {
        if (!level.isClientSide())
        {
            level.destroyBlock(pos, true, spieler);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected VoxelShape getShape(final BlockState zustand, final BlockGetter level, final BlockPos pos, final CollisionContext ctx)
    {
        return FORM;
    }

    @Override
    protected boolean canSurvive(final BlockState zustand, final LevelReader level, final BlockPos pos)
    {
        return Block.canSupportCenter(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(final BlockState zustand, final Direction richtung, final BlockState nachbar, final LevelAccessor level, final BlockPos pos,
                                     final BlockPos nachbarPos)
    {
        return richtung == Direction.DOWN && !canSurvive(zustand, level, pos) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(zustand, richtung, nachbar, level, pos, nachbarPos);
    }
}
