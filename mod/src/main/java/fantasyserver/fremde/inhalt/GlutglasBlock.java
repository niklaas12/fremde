package fantasyserver.fremde.inhalt;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Glutglas: ein in der Flasche gefangener Glutfalter. Platzierbare Lichtquelle (Licht 13). In der Hand leuchtet es mit
 * LambDynamicLights (assets/fremde/dynamiclights/item/glutglas.json).
 */
public class GlutglasBlock extends Block
{
    public static final MapCodec<GlutglasBlock> CODEC = simpleCodec(GlutglasBlock::new);
    private static final VoxelShape FORM = Block.box(5, 0, 5, 11, 10, 11);

    public GlutglasBlock(final Properties eigenschaften)
    {
        super(eigenschaften);
    }

    @Override
    protected MapCodec<? extends Block> codec()
    {
        return CODEC;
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
    protected BlockState updateShape(final BlockState zustand, final Direction richtung, final BlockState nachbar, final LevelAccessor level,
                                     final BlockPos pos, final BlockPos nachbarPos)
    {
        return richtung == Direction.DOWN && !canSurvive(zustand, level, pos) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(zustand, richtung, nachbar, level, pos, nachbarPos);
    }

    @Override
    public void animateTick(final BlockState zustand, final Level level, final BlockPos pos, final RandomSource zufall)
    {
        if (zufall.nextInt(4) == 0)
        {
            level.addParticle(ParticleTypes.SMALL_FLAME, pos.getX() + 0.4 + zufall.nextDouble() * 0.2, pos.getY() + 0.35,
                    pos.getZ() + 0.4 + zufall.nextDouble() * 0.2, 0, 0.005, 0);
        }
    }
}
