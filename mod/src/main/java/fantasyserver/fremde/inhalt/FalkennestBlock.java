package fantasyserver.fremde.inhalt;

import fantasyserver.fremde.entity.Sturmfalke;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Falkennest: ein flacher Ring aus Zweigen, den ein Sturmfalke beim Spawn baut (docs/fremde/02-wesen.md, Sturmfalke).
 * <ul>
 *     <li>Ein neues Nest enthaelt ein Falkenei ({@link #EI}). Mit der Hand nimmt man es heraus.</li>
 *     <li>Wer das Ei nimmt oder das Nest abbaut, hat die Falken dieses Nests gegen sich ({@link Sturmfalke#nestGestoert}).</li>
 *     <li>Baut ein Weissfalke das Nest oder zieht er ein, ist es ein Weissfalken-Nest ({@link #WEISS}) mit Weissfalken-Ei.</li>
 *     <li>Abgebaut gibt es Stoecke und, falls noch darin, das Ei (Loot-Tabelle fremde:blocks/falkennest).</li>
 * </ul>
 */
public class FalkennestBlock extends Block
{
    public static final BooleanProperty EI = BooleanProperty.create("ei");
    /** Nest eines Weissfalken (seltene Art): Das Ei darin ist ein Weissfalken-Ei. */
    public static final BooleanProperty WEISS = BooleanProperty.create("weiss");
    private static final VoxelShape FORM = Block.box(0, 0, 0, 16, 4, 16);

    public FalkennestBlock(final Properties eigenschaften)
    {
        super(eigenschaften);
        registerDefaultState(stateDefinition.any().setValue(EI, true).setValue(WEISS, false));
    }

    @Override
    protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder)
    {
        builder.add(EI, WEISS);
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
        if (!state.getValue(EI))
        {
            return InteractionResult.PASS;
        }
        if (level.isClientSide())
        {
            return InteractionResult.SUCCESS;
        }
        eiNehmen(level, pos, state, spieler);
        return InteractionResult.CONSUME;
    }

    /** Nimmt das Ei aus dem Nest: in die Hand oder, wenn sie voll ist, vor die Fuesse. Die Falken werden wuetend. */
    public static void eiNehmen(final Level level, final BlockPos pos, final BlockState state, final Player spieler)
    {
        level.setBlock(pos, state.setValue(EI, false), 3);
        final ItemStack ei = new ItemStack(state.getValue(WEISS) ? FremdeItems.WEISSFALKENEI_ITEM.get() : FremdeItems.FALKENEI_ITEM.get());
        if (!spieler.addItem(ei))
        {
            spieler.drop(ei, false);
        }
        Sturmfalke.nestGestoert(level, pos, spieler);
    }

    @Override
    public BlockState playerWillDestroy(final Level level, final BlockPos pos, final BlockState state, final Player spieler)
    {
        if (!level.isClientSide())
        {
            Sturmfalke.nestGestoert(level, pos, spieler);
        }
        return super.playerWillDestroy(level, pos, state, spieler);
    }
}
