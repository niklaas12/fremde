package fantasyserver.fremde.inhalt;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Glimmsporen (Beute des Glimmpilzlings): ein kleines Haeufchen leuchtender Sporen, das man auf festen Boden stellen kann.
 * Kleine Lichtquelle (Licht 9), ohne Kollision.
 */
public class GlimmsporenBlock extends Block
{
    public static final MapCodec<GlimmsporenBlock> CODEC = simpleCodec(GlimmsporenBlock::new);
    private static final VoxelShape FORM = Block.box(3, 0, 3, 13, 5, 13);

    public GlimmsporenBlock(final Properties eigenschaften)
    {
        super(eigenschaften);
    }

    @Override
    protected MapCodec<? extends Block> codec()
    {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext ctx)
    {
        return FORM;
    }

    @Override
    protected boolean canSurvive(final BlockState state, final LevelReader level, final BlockPos pos)
    {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(final BlockState state, final Direction richtung, final BlockState nachbar, final LevelAccessor level,
                                     final BlockPos pos, final BlockPos nachbarPos)
    {
        return richtung == Direction.DOWN && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, richtung, nachbar, level, pos, nachbarPos);
    }

    @Override
    public void animateTick(final BlockState state, final net.minecraft.world.level.Level level, final BlockPos pos, final RandomSource zufall)
    {
        if (zufall.nextInt(3) == 0)
        {
            level.addParticle(ParticleTypes.GLOW, pos.getX() + 0.3 + zufall.nextDouble() * 0.4, pos.getY() + 0.3, pos.getZ() + 0.3 + zufall.nextDouble() * 0.4,
                    0, 0.02, 0);
        }
    }
}
