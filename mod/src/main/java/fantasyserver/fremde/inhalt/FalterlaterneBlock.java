package fantasyserver.fremde.inhalt;

import com.mojang.serialization.MapCodec;
import fantasyserver.fremde.spawn.Gefahr;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * Falterlaterne: brennt wie jede Laterne. Ist etwas Feindliches in {@link #UMKREIS} Bloecken, wird sie dunkler und flackert, bis es fort ist
 * (docs/fremde/15-welle10a-nether.md, Abschnitt 6). Sie bleibt dabei hell genug, dass ein Zimmer kein Spawnplatz wird.
 */
public class FalterlaterneBlock extends LanternBlock
{
    public static final MapCodec<LanternBlock> CODEC = simpleCodec(FalterlaterneBlock::new);
    /** 0: ruhig. 1 und 2: flackert. */
    public static final IntegerProperty UNRUHE = IntegerProperty.create("unruhe", 0, 2);
    public static final double UMKREIS = 16;
    private static final int RUHIG = 20;
    private static final int FLACKERN = 7;

    public FalterlaterneBlock(final Properties eigenschaften)
    {
        super(eigenschaften);
        registerDefaultState(defaultBlockState().setValue(UNRUHE, 0));
    }

    public static int licht(final BlockState zustand)
    {
        return switch (zustand.getValue(UNRUHE))
        {
            case 0 -> 15;
            case 1 -> 12;
            default -> 10;
        };
    }

    @Override
    public MapCodec<LanternBlock> codec()
    {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder)
    {
        super.createBlockStateDefinition(builder);
        builder.add(UNRUHE);
    }

    @Override
    protected void onPlace(final BlockState zustand, final Level level, final BlockPos pos, final BlockState vorher, final boolean bewegt)
    {
        super.onPlace(zustand, level, pos, vorher, bewegt);
        if (!level.isClientSide() && !vorher.is(this))
        {
            level.scheduleTick(pos, this, RUHIG);
        }
    }

    /** Sicherung: Ging der geplante Tick verloren, faengt sie hier wieder an. */
    @Override
    protected boolean isRandomlyTicking(final BlockState zustand)
    {
        return true;
    }

    @Override
    protected void randomTick(final BlockState zustand, final ServerLevel level, final BlockPos pos, final RandomSource zufall)
    {
        if (!level.getBlockTicks().hasScheduledTick(pos, this))
        {
            level.scheduleTick(pos, this, RUHIG);
        }
    }

    @Override
    protected void tick(final BlockState zustand, final ServerLevel level, final BlockPos pos, final RandomSource zufall)
    {
        final boolean gefahr = Gefahr.naechste(level, pos.getCenter(), UMKREIS) != null;
        final int neu = gefahr ? 1 + zufall.nextInt(2) : 0;
        if (neu != zustand.getValue(UNRUHE))
        {
            level.setBlock(pos, zustand.setValue(UNRUHE, neu), Block.UPDATE_CLIENTS);
        }
        level.scheduleTick(pos, this, gefahr ? FLACKERN + zufall.nextInt(FLACKERN) : RUHIG);
    }

    @Override
    public void animateTick(final BlockState zustand, final Level level, final BlockPos pos, final RandomSource zufall)
    {
        super.animateTick(zustand, level, pos, zufall);
        if (zustand.getValue(UNRUHE) > 0)
        {
            level.addParticle(ParticleTypes.SMOKE, pos.getX() + 0.35 + zufall.nextDouble() * 0.3, pos.getY() + (zustand.getValue(HANGING) ? 0.55 : 0.5),
                    pos.getZ() + 0.35 + zufall.nextDouble() * 0.3, 0, 0.01, 0);
        }
    }
}
