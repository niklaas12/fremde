package fantasyserver.fremde.kryptid;

import com.mojang.serialization.MapCodec;
import fantasyserver.fremde.bestiarium.Art;
import fantasyserver.fremde.bestiarium.Bestiarium;
import fantasyserver.fremde.bestiarium.BestiariumWissen;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Abdruck eines Kryptids (docs/fremde/10-kryptiden.md, Abschnitt 2). Ohne Kollision, vergeht nach {@link #DAUER} Ticks.
 * Rechtsklick: Die Art gilt als gesichtet.
 */
public class SpurBlock extends HorizontalDirectionalBlock implements EntityBlock
{
    public static final MapCodec<SpurBlock> CODEC = simpleCodec(SpurBlock::new);
    public static final int GROSS = 0;
    public static final int KLEIN = 1;
    public static final int PFOTE = 2;
    public static final IntegerProperty FORM = IntegerProperty.create("form", 0, 2);
    /** Startwert: ein Spieltag. */
    public static final int DAUER = 24_000;
    private static final VoxelShape FORM_FLACH = Block.box(1, 0, 1, 15, 1, 15);

    public SpurBlock(final Properties eigenschaften)
    {
        super(eigenschaften);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(FORM, GROSS));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec()
    {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder)
    {
        builder.add(FACING, FORM);
    }

    @Override
    public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state)
    {
        return new SpurBlockEntity(pos, state);
    }

    @Override
    protected VoxelShape getShape(final BlockState zustand, final BlockGetter level, final BlockPos pos, final CollisionContext ctx)
    {
        return FORM_FLACH;
    }

    @Override
    protected VoxelShape getCollisionShape(final BlockState zustand, final BlockGetter level, final BlockPos pos, final CollisionContext ctx)
    {
        return net.minecraft.world.phys.shapes.Shapes.empty();
    }

    @Override
    protected void onPlace(final BlockState zustand, final Level level, final BlockPos pos, final BlockState alt, final boolean bewegt)
    {
        super.onPlace(zustand, level, pos, alt, bewegt);
        if (!alt.is(this))
        {
            level.scheduleTick(pos, this, DAUER);
        }
    }

    @Override
    protected void tick(final BlockState zustand, final ServerLevel level, final BlockPos pos, final RandomSource zufall)
    {
        level.removeBlock(pos, false);
    }

    @Override
    protected InteractionResult useWithoutItem(final BlockState zustand, final Level level, final BlockPos pos, final Player spieler,
                                               final BlockHitResult treffer)
    {
        if (spieler instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof SpurBlockEntity be)
        {
            erkenne(sp, be.art(), !be.kuenstlich());
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** Der Spieler erkennt die Spur: Art gilt als gesichtet, dazu eine Meldung. */
    public static void erkenne(final ServerPlayer sp, final net.minecraft.resources.ResourceLocation id)
    {
        erkenne(sp, id, true);
    }

    /** Wie eben. Spuren von Wesen aus Ei oder Befehl zaehlen nicht (docs/fremde/10-kryptiden.md, Abschnitt 6.1), es bleibt bei der Meldung. */
    private static void erkenne(final ServerPlayer sp, final net.minecraft.resources.ResourceLocation id, final boolean zaehlt)
    {
        final Art art = id == null ? null : Art.get(id);
        if (art == null)
        {
            sp.displayClientMessage(Component.translatable("kryptid.fremde.spur_unbekannt").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        if (zaehlt)
        {
            Bestiarium.hebe(sp, art, BestiariumWissen.GESICHTET);
        }
        sp.displayClientMessage(Component.translatable("kryptid.fremde.spur", art.anzeigename()).withStyle(ChatFormatting.GRAY), true);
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
        return richtung == Direction.DOWN && !canSurvive(zustand, level, pos) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(zustand, richtung, nachbar, level, pos, nachbarPos);
    }
}
