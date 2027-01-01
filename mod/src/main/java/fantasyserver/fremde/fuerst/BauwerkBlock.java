package fantasyserver.fremde.fuerst;

import com.mojang.serialization.MapCodec;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/**
 * Woraus der Letzte Erbauer baut. Sieht aus wie Endsteinziegel oder Purpur, laesst sich nicht abbauen und verschwindet von selbst: Jeder Block hat
 * seine eigene Uhr ({@link #tick}), es bleibt also nie etwas davon stehen.
 */
public class BauwerkBlock extends Block
{
    public enum Art implements StringRepresentable
    {
        ZIEGEL,
        PURPUR,
        PFEILER,
        LICHT,
        DACH;

        @Override
        public String getSerializedName()
        {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final MapCodec<BauwerkBlock> CODEC = simpleCodec(BauwerkBlock::new);
    public static final EnumProperty<Art> ART = EnumProperty.create("art", Art.class);
    private static final int PRUEFEN = 60;

    public BauwerkBlock(final Properties eigenschaften)
    {
        super(eigenschaften);
        registerDefaultState(stateDefinition.any().setValue(ART, Art.ZIEGEL));
    }

    @Override
    protected MapCodec<? extends Block> codec()
    {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder)
    {
        builder.add(ART);
    }

    /** Setzt den Block nur in die Luft, nie an die Stelle von etwas anderem. Er steht mindestens so viele Ticks. */
    public static boolean setze(final ServerLevel sl, final BlockPos pos, final BlockState zustand, final int ticks)
    {
        if (!sl.getBlockState(pos).isAir())
        {
            return false;
        }
        sl.setBlock(pos, zustand, UPDATE_CLIENTS | UPDATE_KNOWN_SHAPE);
        sl.scheduleTick(pos, zustand.getBlock(), ticks);
        return true;
    }

    public static void weg(final ServerLevel sl, final BlockPos pos)
    {
        final BlockState da = sl.getBlockState(pos);
        if (da.getBlock() instanceof BauwerkBlock)
        {
            sl.setBlock(pos, Blocks.AIR.defaultBlockState(), UPDATE_CLIENTS | UPDATE_KNOWN_SHAPE);
            if (sl.getRandom().nextInt(6) == 0)
            {
                sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, da), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 6, 0.3, 0.3, 0.3, 0.05);
            }
        }
    }

    @Override
    protected void tick(final BlockState zustand, final ServerLevel sl, final BlockPos pos, final RandomSource zufall)
    {
        if (Baustelle.aktiv(sl, pos))
        {
            sl.scheduleTick(pos, this, PRUEFEN);
        }
        else
        {
            weg(sl, pos);
        }
    }
}
