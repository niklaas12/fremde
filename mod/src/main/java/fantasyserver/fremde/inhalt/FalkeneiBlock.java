package fantasyserver.fremde.inhalt;

import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Sturmfalke;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Falkenei aus dem Nest des Sturmfalken (docs/fremde/02-wesen.md, Abschnitt 5). Platziert brueten es aus:
 * <ul>
 *     <li>Es reift nur, solange ein Spieler naeher als {@link #NAEHE} Bloecke ist (Ausbrueten heisst: dabei bleiben).
 *     Jeder zufaellige Block-Tick bringt es mit Chance 1 zu {@link #CHANCE} eine Stufe weiter (3 Stufen, im Mittel etwa
 *     10 Minuten).</li>
 *     <li>Beim Schluepfen praegt sich das Kueken auf den naechsten Spieler: Es ist ein zahmer Sturmfalke dieses Spielers.</li>
 * </ul>
 */
public class FalkeneiBlock extends Block
{
    public static final IntegerProperty SCHLUPF = IntegerProperty.create("schlupf", 0, 2);
    public static final double NAEHE = 16;
    public static final int CHANCE = 3;
    private static final VoxelShape FORM = Block.box(5, 0, 5, 11, 8, 11);
    private final boolean weiss;

    public FalkeneiBlock(final Properties eigenschaften)
    {
        this(eigenschaften, false);
    }

    /**
     * @param weiss Weissfalken-Ei: Das Kueken ist ein Weissfalke
     */
    public FalkeneiBlock(final Properties eigenschaften, final boolean weiss)
    {
        super(eigenschaften);
        this.weiss = weiss;
        registerDefaultState(stateDefinition.any().setValue(SCHLUPF, 0));
    }

    @Override
    protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder)
    {
        builder.add(SCHLUPF);
    }

    @Override
    protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext ctx)
    {
        return FORM;
    }

    @Override
    protected void randomTick(final BlockState state, final ServerLevel level, final BlockPos pos, final RandomSource zufall)
    {
        if (zufall.nextInt(CHANCE) == 0)
        {
            brueten(level, pos, state);
        }
    }

    /**
     * Ein Brutschritt: nur mit einem Spieler in der Naehe. Auf der letzten Stufe schluepft das Kueken.
     *
     * @return ob es weitergereift (oder geschluepft) ist
     */
    public static boolean brueten(final ServerLevel level, final BlockPos pos, final BlockState state)
    {
        final Player nah = naechster(level, pos);
        if (nah == null)
        {
            return false;
        }
        final int stufe = state.getValue(SCHLUPF);
        if (stufe < 2)
        {
            level.setBlock(pos, state.setValue(SCHLUPF, stufe + 1), 3);
            level.playSound(null, pos, FremdeSounds.FALKENEI_KNACKEN.get(), SoundSource.BLOCKS, 0.7f, 0.9f + level.getRandom().nextFloat() * 0.2f);
            return true;
        }
        schluepfen(level, pos, nah);
        return true;
    }

    private static Player naechster(final ServerLevel level, final BlockPos pos)
    {
        return level.getNearestPlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, NAEHE,
                e -> e instanceof Player p && p.isAlive() && !p.isSpectator());
    }

    /**
     * Das Kueken schluepft und praegt sich auf den Spieler (ohne Spieler bleibt es wild).
     *
     * @return das Kueken oder null
     */
    public static Sturmfalke schluepfen(final ServerLevel level, final BlockPos pos, final Player herr)
    {
        final boolean weissesEi = level.getBlockState(pos).getBlock() instanceof FalkeneiBlock ei && ei.weiss;
        level.removeBlock(pos, false);
        level.playSound(null, pos, FremdeSounds.FALKENEI_SCHLUEPFEN.get(), SoundSource.BLOCKS, 1f, 1f);
        level.sendParticles(ParticleTypes.POOF, pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, 8, 0.2, 0.2, 0.2, 0.02);
        final Sturmfalke kueken = FremdeEntities.STURMFALKE.get().create(level);
        if (kueken == null)
        {
            return null;
        }
        kueken.setAge(-24000);
        if (level.getBlockState(pos).isAir() && weissesEi)
        {
            kueken.setzeVariante(Sturmfalke.WEISSFALKE);
        }
        kueken.moveTo(pos.getX() + 0.5, pos.getY() + 0.2, pos.getZ() + 0.5, level.getRandom().nextFloat() * 360f, 0f);
        level.addFreshEntity(kueken);
        if (herr != null)
        {
            kueken.zaehmversuch(herr, true);
        }
        return kueken;
    }
}
