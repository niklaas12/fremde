package fantasyserver.fremde.drache;

import fantasyserver.fremde.entity.Schwingdrache;
import fantasyserver.fremde.entity.Verwandter;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Nest eines wilden Schwingdrachen (docs/fremde/13-echte-drachen.md, Abschnitt 17), nur in der Welt. Wer das Junge mit leerer Hand
 * herausnimmt, dem folgt es fortan, und die Alten im Umkreis von {@link #WEITE} Bloecken jagen ihn. Ein verlassenes Nest zerfaellt.
 */
public class SchwingennestBlock extends Block
{
    public static final BooleanProperty JUNGES = BooleanProperty.create("junges");
    public static final double WEITE = 72;
    private static final double RUHE = 48;
    private static final VoxelShape FORM = Block.box(0, 0, 0, 16, 7, 16);

    public SchwingennestBlock(final Properties eigenschaften)
    {
        super(eigenschaften);
        registerDefaultState(stateDefinition.any().setValue(JUNGES, true));
    }

    @Override
    protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder)
    {
        builder.add(JUNGES);
    }

    @Override
    protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext ctx)
    {
        return FORM;
    }

    @Override
    protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player p, final BlockHitResult treffer)
    {
        if (!state.getValue(JUNGES))
        {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel sl)
        {
            nimm(sl, pos, p);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    public static Verwandter nimm(final ServerLevel level, final BlockPos pos, final Player p)
    {
        level.setBlock(pos, level.getBlockState(pos).setValue(JUNGES, false), Block.UPDATE_ALL);
        level.playSound(null, pos, SoundEvents.AZALEA_LEAVES_BREAK, SoundSource.BLOCKS, 1f, 0.8f);
        final Verwandter v = Verwandter.bringe(level, Verwandter.Art.SCHWINGDRACHE, true, Vec3.atBottomCenterOf(pos).add(0, 0.5, 0), p.getYRot() + 180, p);
        final java.util.List<Schwingdrache> alte = level.getEntitiesOfClass(Schwingdrache.class, new AABB(pos).inflate(WEITE));
        alte.forEach(a -> a.beraubt(p));
        p.displayClientMessage(Component.translatable(alte.isEmpty() ? "verwandter.fremde.nest.waise" : "verwandter.fremde.nest.raub").withStyle(ChatFormatting.GOLD), true);
        return v;
    }

    @Override
    protected void randomTick(final BlockState state, final ServerLevel level, final BlockPos pos, final RandomSource zufall)
    {
        if (verlassen(level, pos))
        {
            level.removeBlock(pos, false);
        }
    }

    public static boolean verlassen(final ServerLevel level, final BlockPos pos)
    {
        return level.getNearestPlayer(pos.getX(), pos.getY(), pos.getZ(), RUHE, false) == null
                && level.getEntitiesOfClass(Schwingdrache.class, new AABB(pos).inflate(WEITE)).isEmpty();
    }
}
