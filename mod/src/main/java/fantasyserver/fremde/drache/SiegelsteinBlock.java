package fantasyserver.fremde.drache;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Siegelstein eines Drachenheiligtums (docs/fremde/13-echte-drachen.md, Abschnitt 18). Solange einer steht, schliessen sich die Wunden des
 * Heiligen. Wer ihn abbaut, bricht nur das Siegel: Der Stein bleibt als Ruine stehen, bis der Drache wieder zur Ruhe kommt.
 */
public class SiegelsteinBlock extends Block
{
    public static final EnumProperty<Drachenelement> ELEMENT = EnumProperty.create("element", Drachenelement.class);
    public static final BooleanProperty GEBROCHEN = BooleanProperty.create("gebrochen");
    private static final VoxelShape GANZ = Block.box(2, 0, 2, 14, 28, 14);
    private static final VoxelShape RUINE = Block.box(2, 0, 2, 14, 10, 14);

    public SiegelsteinBlock(final Properties eigenschaften)
    {
        super(eigenschaften);
        registerDefaultState(stateDefinition.any().setValue(ELEMENT, Drachenelement.FEUER).setValue(GEBROCHEN, false));
    }

    @Override
    protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder)
    {
        builder.add(ELEMENT, GEBROCHEN);
    }

    @Override
    protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext ctx)
    {
        return state.getValue(GEBROCHEN) ? RUINE : GANZ;
    }

    /** Die Ruine ist schnell weggeraeumt. */
    @Override
    protected float getDestroyProgress(final BlockState state, final Player spieler, final BlockGetter level, final BlockPos pos)
    {
        return super.getDestroyProgress(state, spieler, level, pos) * (state.getValue(GEBROCHEN) ? 6 : 1);
    }

    @Override
    public float getExplosionResistance(final BlockState state, final BlockGetter level, final BlockPos pos, final Explosion explosion)
    {
        return state.getValue(GEBROCHEN) ? super.getExplosionResistance(state, level, pos, explosion) : 3_600_000f;
    }

    @Override
    public boolean onDestroyedByPlayer(final BlockState state, final Level level, final BlockPos pos, final Player spieler, final boolean ernte, final FluidState fluessig)
    {
        if (state.getValue(GEBROCHEN))
        {
            return super.onDestroyedByPlayer(state, level, pos, spieler, ernte, fluessig);
        }
        level.setBlock(pos, state.setValue(GEBROCHEN, true), Block.UPDATE_ALL);
        if (level instanceof ServerLevel sl)
        {
            Heiligtum.gebrochen(sl, pos, spieler);
        }
        return false;
    }
}
