package fantasyserver.fremde.inhalt;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Knochenhort: das Nest des Knochensammlers. Ein flacher Haufen aus Knochen und Zweigen mit 27 Plaetzen.
 * Enthaelt, was der Knochensammler eingesammelt hat, ergaenzt durch die Loot-Tabelle fremde:hort/knochensammler.
 * Wer ihn leert, laesst ihn zerfallen. Abgebaut faellt der Inhalt heraus, der Block selbst nicht.
 */
public class KnochenhortBlock extends BaseEntityBlock
{
    public static final MapCodec<KnochenhortBlock> CODEC = simpleCodec(KnochenhortBlock::new);
    private static final VoxelShape FORM = Block.box(1, 0, 1, 15, 6, 15);

    public KnochenhortBlock(final Properties eigenschaften)
    {
        super(eigenschaften);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec()
    {
        return CODEC;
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
        return new KnochenhortBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player,
                                               final BlockHitResult treffer)
    {
        if (level.isClientSide())
        {
            return InteractionResult.SUCCESS;
        }
        if (level.getBlockEntity(pos) instanceof KnochenhortBlockEntity hort)
        {
            Einladung.liefere((net.minecraft.server.level.ServerLevel) level, pos, hort, player);
            player.openMenu(hort);
        }
        return InteractionResult.CONSUME;
    }

    /** Ein neuer Hort meldet sich gleich (geladene melden sich in {@link KnochenhortBlockEntity#onLoad}). */
    @Override
    protected void onPlace(final BlockState state, final Level level, final BlockPos pos, final BlockState alt, final boolean verschoben)
    {
        super.onPlace(state, level, pos, alt, verschoben);
        if (!state.is(alt.getBlock()) && level instanceof net.minecraft.server.level.ServerLevel s)
        {
            fantasyserver.fremde.koenig.KoenigDaten.get(s.getServer()).hortDa(s, pos);
        }
    }

    @Override
    protected void onRemove(final BlockState state, final Level level, final BlockPos pos, final BlockState neu, final boolean verschoben)
    {
        if (!state.is(neu.getBlock()) && level.getBlockEntity(pos) instanceof KnochenhortBlockEntity hort)
        {
            Containers.dropContents(level, pos, hort);
        }
        if (!state.is(neu.getBlock()) && level instanceof net.minecraft.server.level.ServerLevel s)
        {
            fantasyserver.fremde.koenig.KoenigDaten.get(s.getServer()).hortWeg(s, pos);
        }
        super.onRemove(state, level, pos, neu, verschoben);
    }
}
