package fantasyserver.fremde.inhalt;

import fantasyserver.fremde.entity.Aschbaer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Honigvorrat: ein Haufen Waben neben einem Aschbaeren im Winterschlaf (docs/fremde/02-wesen.md, Aschbaer).
 * <ul>
 *     <li>Mit leerer Hand pluendern oder abbauen: Der Haufen zerfaellt und laesst seine Beute fallen
 *     (Loot-Tabelle fremde:blocks/honigvorrat).</li>
 *     <li>Dabei kann der Baer aufwachen ({@link Aschbaer#vorratGepluendert}): Wer schleicht, hat bessere Chancen.</li>
 * </ul>
 */
public class HonigvorratBlock extends Block
{
    /** Vorrat eines Honigbaeren (seltene Art): immer mit Honigflasche, manchmal mit Gelee royale. */
    public static final net.minecraft.world.level.block.state.properties.BooleanProperty GROSS =
            net.minecraft.world.level.block.state.properties.BooleanProperty.create("gross");
    private static final VoxelShape FORM = Block.box(1, 0, 1, 15, 7, 15);

    public HonigvorratBlock(final Properties eigenschaften)
    {
        super(eigenschaften);
        registerDefaultState(stateDefinition.any().setValue(GROSS, false));
    }

    @Override
    protected void createBlockStateDefinition(final net.minecraft.world.level.block.state.StateDefinition.Builder<Block, BlockState> builder)
    {
        builder.add(GROSS);
    }

    @Override
    protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext ctx)
    {
        return FORM;
    }

    @Override
    protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player spieler,
                                               final BlockHitResult treffer)
    {
        if (level.isClientSide())
        {
            return InteractionResult.SUCCESS;
        }
        pluendern(level, pos, spieler);
        return InteractionResult.CONSUME;
    }

    /** Laesst den Vorrat zerfallen (mit Beute) und weckt vielleicht den Baeren. */
    public static void pluendern(final Level level, final BlockPos pos, final Player spieler)
    {
        level.destroyBlock(pos, true, spieler);
        Aschbaer.vorratGepluendert(level, pos, spieler);
    }

    @Override
    public BlockState playerWillDestroy(final Level level, final BlockPos pos, final BlockState state, final Player spieler)
    {
        if (!level.isClientSide())
        {
            Aschbaer.vorratGepluendert(level, pos, spieler);
        }
        return super.playerWillDestroy(level, pos, state, spieler);
    }
}
