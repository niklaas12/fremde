package fantasyserver.fremde.drache;

import fantasyserver.fremde.entity.Verwandter;
import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Wyrmei aus den Wuestentempeln (docs/fremde/13-echte-drachen.md, Abschnitt 17). Es reift bei Tag auf Sand unter freiem Himmel, solange ein
 * Spieler in der Naehe ist, so schnell wie ein Drachenei.
 */
public class WyrmeiBlock extends Block
{
    private static final VoxelShape FORM = Block.box(3, 0, 3, 13, 14, 13);

    public WyrmeiBlock(final Properties eigenschaften)
    {
        super(eigenschaften);
        registerDefaultState(stateDefinition.any().setValue(DracheneiBlock.SCHLUPF, 0));
    }

    @Override
    protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder)
    {
        builder.add(DracheneiBlock.SCHLUPF);
    }

    @Override
    protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext ctx)
    {
        return FORM;
    }

    public static boolean ortPasst(final ServerLevel level, final BlockPos pos)
    {
        return level.isDay() && level.canSeeSky(pos.above()) && level.getBlockState(pos.below()).is(BlockTags.SAND);
    }

    @Override
    protected void randomTick(final BlockState state, final ServerLevel level, final BlockPos pos, final RandomSource zufall)
    {
        if (zufall.nextInt(DracheneiBlock.CHANCE) == 0)
        {
            brueten(level, pos, state);
        }
    }

    /** Ein Brutschritt. @return ob es weitergereift oder geschluepft ist */
    public static boolean brueten(final ServerLevel level, final BlockPos pos, final BlockState state)
    {
        final Player nah = level.getNearestPlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, DracheneiBlock.NAEHE,
                e -> e instanceof Player p && p.isAlive() && !p.isSpectator());
        if (nah == null || !ortPasst(level, pos))
        {
            return false;
        }
        final int stufe = state.getValue(DracheneiBlock.SCHLUPF);
        if (stufe < 2)
        {
            level.setBlock(pos, state.setValue(DracheneiBlock.SCHLUPF, stufe + 1), Block.UPDATE_ALL);
            level.playSound(null, pos, FremdeSounds.FALKENEI_KNACKEN.get(), SoundSource.BLOCKS, 1f, 0.6f);
            return true;
        }
        level.removeBlock(pos, false);
        level.playSound(null, pos, FremdeSounds.FALKENEI_SCHLUEPFEN.get(), SoundSource.BLOCKS, 1.2f, 0.7f);
        level.sendParticles(ParticleTypes.POOF, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 12, 0.3, 0.3, 0.3, 0.02);
        return Verwandter.bringe(level, Verwandter.Art.WYRM, true, Vec3.atBottomCenterOf(pos), level.getRandom().nextFloat() * 360f, nah) != null;
    }
}
