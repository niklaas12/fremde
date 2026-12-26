package fantasyserver.fremde.inhalt;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Glutfeuer (Glutfalter, docs/fremde/02-wesen.md, Abschnitt 1.2): kurzlebiges Feuer, das sich nicht ausbreitet, nichts
 * anzuendet und nach wenigen Sekunden von selbst erlischt. Wer hineinlaeuft, faengt Feuer wie bei normalem Feuer.
 */
public class GlutfeuerBlock extends BaseFireBlock
{
    public static final MapCodec<GlutfeuerBlock> CODEC = simpleCodec(GlutfeuerBlock::new);
    /** Brenndauer in Ticks: 3 bis 5 Sekunden. */
    public static final int DAUER_MIN = 60;
    public static final int DAUER_MAX = 100;

    public GlutfeuerBlock(final Properties eigenschaften)
    {
        super(eigenschaften, 1.0f);
    }

    @Override
    protected MapCodec<? extends BaseFireBlock> codec()
    {
        return CODEC;
    }

    @Override
    protected boolean canBurn(final BlockState zustand)
    {
        return true;
    }

    @Override
    protected void onPlace(final BlockState zustand, final net.minecraft.world.level.Level level, final BlockPos pos, final BlockState alt,
                           final boolean bewegt)
    {
        // Nicht super: BaseFireBlock wuerde Netherportale pruefen
        level.scheduleTick(pos, this, DAUER_MIN + level.getRandom().nextInt(DAUER_MAX - DAUER_MIN + 1));
    }

    @Override
    protected void tick(final BlockState zustand, final ServerLevel level, final BlockPos pos, final RandomSource zufall)
    {
        // Unter einem schlafenden Glutsalamander brennt es weiter
        if (fantasyserver.fremde.entity.Glutsalamander.naehrt(level, pos))
        {
            level.scheduleTick(pos, this, DAUER_MIN);
            return;
        }
        level.removeBlock(pos, false);
    }

    @Override
    protected boolean canSurvive(final BlockState zustand, final LevelReader level, final BlockPos pos)
    {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(final BlockState zustand, final Direction richtung, final BlockState nachbar, final LevelAccessor level,
                                     final BlockPos pos, final BlockPos nachbarPos)
    {
        return canSurvive(zustand, level, pos) ? zustand : Blocks.AIR.defaultBlockState();
    }

    /**
     * Setzt Glutfeuer auf einen freien Platz ueber festem Boden.
     *
     * @return ob gesetzt
     */
    public static boolean setze(final LevelAccessor level, final BlockPos pos)
    {
        final Block glut = FremdeItems.GLUTFEUER.get();
        if (!level.getBlockState(pos).canBeReplaced() || !level.getFluidState(pos).isEmpty()
                || !glut.defaultBlockState().canSurvive(level, pos))
        {
            return false;
        }
        return level.setBlock(pos, glut.defaultBlockState(), Block.UPDATE_ALL);
    }

    public static boolean istGlut(final BlockGetter level, final BlockPos pos)
    {
        return level.getBlockState(pos).is(FremdeItems.GLUTFEUER.get());
    }
}
