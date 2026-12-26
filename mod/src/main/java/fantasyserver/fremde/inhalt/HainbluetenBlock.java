package fantasyserver.fremde.inhalt;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Hainbluete (vom Haintraeger gepflueckt). Waechst auf Erde und Gras. Bei jedem ihrer Zufallsticks bekommen alle
 * Feldfruechte und Setzlinge im Umkreis von {@link #RADIUS} Bloecken einen zusaetzlichen Zufallstick: Sie wachsen etwa
 * doppelt so schnell. Licht und andere Wachstumsbedingungen gelten weiter.
 */
public class HainbluetenBlock extends BushBlock
{
    public static final MapCodec<HainbluetenBlock> CODEC = simpleCodec(HainbluetenBlock::new);
    public static final int RADIUS = 4;
    private static final VoxelShape FORM = BushBlock.box(4, 0, 4, 12, 12, 12);

    public HainbluetenBlock(final Properties eigenschaften)
    {
        super(eigenschaften);
    }

    @Override
    protected MapCodec<? extends BushBlock> codec()
    {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext ctx)
    {
        final Vec3 versatz = state.getOffset(level, pos);
        return FORM.move(versatz.x, versatz.y, versatz.z);
    }

    @Override
    protected void randomTick(final BlockState state, final ServerLevel level, final BlockPos pos, final RandomSource zufall)
    {
        foerdern(level, pos, zufall);
    }

    /**
     * Gibt allen Feldfruechten und Setzlingen in Reichweite einen Zufallstick.
     *
     * @return wie viele Pflanzen gefoerdert wurden
     */
    public static int foerdern(final ServerLevel level, final BlockPos pos, final RandomSource zufall)
    {
        int anzahl = 0;
        for (final BlockPos p : BlockPos.betweenClosed(pos.offset(-RADIUS, -1, -RADIUS), pos.offset(RADIUS, 1, RADIUS)))
        {
            final BlockState s = level.getBlockState(p);
            if ((s.is(BlockTags.CROPS) || s.is(BlockTags.SAPLINGS)) && s.isRandomlyTicking())
            {
                s.randomTick(level, p.immutable(), zufall);
                anzahl++;
            }
        }
        if (anzahl > 0)
        {
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 3, 0.3, 0.2, 0.3, 0);
        }
        return anzahl;
    }

    @Override
    public void animateTick(final BlockState state, final Level level, final BlockPos pos, final RandomSource zufall)
    {
        if (zufall.nextInt(4) == 0)
        {
            level.addParticle(ParticleTypes.SPORE_BLOSSOM_AIR, pos.getX() + zufall.nextDouble(), pos.getY() + 0.8, pos.getZ() + zufall.nextDouble(), 0, 0, 0);
        }
    }
}
