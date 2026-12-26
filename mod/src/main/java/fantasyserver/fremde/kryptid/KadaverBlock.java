package fantasyserver.fremde.kryptid;

import fantasyserver.fremde.bestiarium.Art;
import fantasyserver.fremde.bestiarium.Bestiarium;
import fantasyserver.fremde.inhalt.FremdeItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Blutleerer Kadaver (docs/fremde/10-kryptiden.md, Abschnitt 3.4): Spur des Ziegensaugers. Wie ein Abdruck verraet er per Rechtsklick
 * die Art und vergeht nach einem Tag ({@link SpurBlock#DAUER}). Selbst gesetzte (Kreativmenue) haben keine Art und bleiben liegen.
 */
public class KadaverBlock extends SpurBlock
{
    private static final VoxelShape FORM_LIEGT = Block.box(1, 0, 1, 15, 6, 15);

    public KadaverBlock(final Properties eigenschaften)
    {
        super(eigenschaften);
    }

    /** Legt einen Kadaver, falls dort Platz ist. */
    public static boolean lege(final ServerLevel level, final BlockPos pos, final Direction blick, final Entity taeter)
    {
        final BlockState neu = FremdeItems.KADAVER.get().defaultBlockState().setValue(FACING, blick.getAxis().isHorizontal() ? blick : Direction.NORTH);
        if (!level.getBlockState(pos).canBeReplaced() || !level.getFluidState(pos).isEmpty() || !neu.canSurvive(level, pos))
        {
            return false;
        }
        level.setBlock(pos, neu, 3);
        final Art art = Art.von(taeter);
        if (level.getBlockEntity(pos) instanceof SpurBlockEntity be && art != null)
        {
            be.setzeArt(art.id(), Bestiarium.kuenstlich(taeter));
        }
        return true;
    }

    @Override
    public BlockState getStateForPlacement(final BlockPlaceContext ctx)
    {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(final BlockState zustand, final BlockGetter level, final BlockPos pos, final CollisionContext ctx)
    {
        return FORM_LIEGT;
    }

    @Override
    protected void tick(final BlockState zustand, final ServerLevel level, final BlockPos pos, final RandomSource zufall)
    {
        if (level.getBlockEntity(pos) instanceof SpurBlockEntity be && be.art() != null)
        {
            super.tick(zustand, level, pos, zufall);
        }
    }
}
