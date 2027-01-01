package fantasyserver.fremde.fuerst;

import com.mojang.serialization.MapCodec;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Boden des Bauplatzes. Der Letzte Erbauer nimmt Platten nie weg, er oeffnet sie nur: So kommt der Boden immer zurueck, auch wenn mitten im Kampf
 * der Server ausgeht ({@link #tick}).
 */
public class BauplatteBlock extends Block
{
    public enum Zustand implements StringRepresentable
    {
        FEST,
        /** Hier ist man sicher. */
        HELL,
        /** Hier nicht. */
        ROT,
        /** Ein Loch. */
        OFFEN;

        @Override
        public String getSerializedName()
        {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final MapCodec<BauplatteBlock> CODEC = simpleCodec(BauplatteBlock::new);
    public static final EnumProperty<Zustand> ZUSTAND = EnumProperty.create("zustand", Zustand.class);
    private static final int PRUEFEN = 100;

    public BauplatteBlock(final Properties eigenschaften)
    {
        super(eigenschaften);
        registerDefaultState(stateDefinition.any().setValue(ZUSTAND, Zustand.FEST));
    }

    @Override
    protected MapCodec<? extends Block> codec()
    {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder)
    {
        builder.add(ZUSTAND);
    }

    /** @return ob hier eine Platte liegt und sie jetzt in diesem Zustand ist. Ein Loch schliesst sich nicht, solange jemand darin steckt */
    public static boolean setze(final ServerLevel sl, final BlockPos pos, final Zustand neu)
    {
        final BlockState alt = sl.getBlockState(pos);
        if (!(alt.getBlock() instanceof BauplatteBlock b))
        {
            return false;
        }
        if (alt.getValue(ZUSTAND) == neu)
        {
            return true;
        }
        if (alt.getValue(ZUSTAND) == Zustand.OFFEN && !sl.getEntitiesOfClass(LivingEntity.class, new AABB(pos).deflate(0.01), e -> !e.isSpectator()).isEmpty())
        {
            return false;
        }
        sl.setBlock(pos, alt.setValue(ZUSTAND, neu), UPDATE_CLIENTS | UPDATE_KNOWN_SHAPE);
        if (neu != Zustand.FEST)
        {
            sl.scheduleTick(pos, b, PRUEFEN);
        }
        return true;
    }

    /** Baut hier niemand mehr, wird die Platte wieder fest. */
    @Override
    protected void tick(final BlockState zustand, final ServerLevel sl, final BlockPos pos, final RandomSource zufall)
    {
        if (zustand.getValue(ZUSTAND) != Zustand.FEST && (Baustelle.aktiv(sl, pos) || !setze(sl, pos, Zustand.FEST)))
        {
            sl.scheduleTick(pos, this, PRUEFEN);
        }
    }

    @Override
    protected VoxelShape getShape(final BlockState zustand, final BlockGetter level, final BlockPos pos, final CollisionContext ctx)
    {
        return zustand.getValue(ZUSTAND) == Zustand.OFFEN ? Shapes.empty() : Shapes.block();
    }

    @Override
    protected RenderShape getRenderShape(final BlockState zustand)
    {
        return zustand.getValue(ZUSTAND) == Zustand.OFFEN ? RenderShape.INVISIBLE : RenderShape.MODEL;
    }

    @Override
    protected boolean propagatesSkylightDown(final BlockState zustand, final BlockGetter level, final BlockPos pos)
    {
        return zustand.getValue(ZUSTAND) == Zustand.OFFEN;
    }
}
