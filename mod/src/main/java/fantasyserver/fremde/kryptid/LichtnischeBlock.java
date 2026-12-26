package fantasyserver.fremde.kryptid;

import com.mojang.serialization.MapCodec;
import fantasyserver.fremde.inhalt.FremdeItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;

import java.util.List;

/**
 * Lichtnische im Erdstall (docs/fremde/10-kryptiden.md, Abschnitt 3.2): Wer Brot hineinlegt, findet beim naechsten
 * Tageswechsel eine Gegengabe. Wer eine Nische im Erdstall abbaut, ist einen Spieltag lang verlegt, und sie laesst nichts fallen.
 * Eine selbst gesetzte Nische ({@link #EIGEN}, Geschenk der Schratzeln) laesst sich ohne Zorn abbauen und wieder mitnehmen.
 */
public class LichtnischeBlock extends BaseEntityBlock
{
    public static final MapCodec<LichtnischeBlock> CODEC = simpleCodec(LichtnischeBlock::new);
    /** Von einem Spieler gesetzt, nicht im Erdstall entstanden. */
    public static final BooleanProperty EIGEN = BooleanProperty.create("eigen");

    public LichtnischeBlock(final Properties eigenschaften)
    {
        super(eigenschaften);
        registerDefaultState(stateDefinition.any().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH).setValue(EIGEN, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec()
    {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder)
    {
        builder.add(HorizontalDirectionalBlock.FACING, EIGEN);
    }

    @Override
    public BlockState getStateForPlacement(final BlockPlaceContext ctx)
    {
        return defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, ctx.getHorizontalDirection().getOpposite()).setValue(EIGEN, true);
    }

    @Override
    protected List<ItemStack> getDrops(final BlockState zustand, final LootParams.Builder params)
    {
        return zustand.getValue(EIGEN) ? List.of(new ItemStack(FremdeItems.LICHTNISCHE_ITEM.get())) : List.of();
    }

    @Override
    protected RenderShape getRenderShape(final BlockState zustand)
    {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state)
    {
        return new LichtnischeBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(final Level level, final BlockState state, final BlockEntityType<T> typ)
    {
        return level.isClientSide() ? null : createTickerHelper(typ, FremdeItems.LICHTNISCHE_BE.get(), LichtnischeBlockEntity::tick);
    }

    @Override
    protected ItemInteractionResult useItemOn(final ItemStack stack, final BlockState zustand, final Level level, final BlockPos pos,
                                              final Player spieler, final InteractionHand hand, final BlockHitResult treffer)
    {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof LichtnischeBlockEntity be) || !be.inhalt().isEmpty())
        {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (be.genommen())
        {
            // Eine Gabe je Tag: Ein zweites Brot laege der Gegengabe im Weg, und beide Seiten warteten fuer immer
            return ItemInteractionResult.CONSUME;
        }
        if (!level.isClientSide())
        {
            be.legeHinein(stack.copyWithCount(1), spieler.getUUID());
            stack.consume(1, spieler);
            level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.6f, 0.8f);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(final BlockState zustand, final Level level, final BlockPos pos, final Player spieler,
                                               final BlockHitResult treffer)
    {
        if (!(level.getBlockEntity(pos) instanceof LichtnischeBlockEntity be) || be.inhalt().isEmpty())
        {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide())
        {
            if (be.geschenk())
            {
                spieler.sendSystemMessage(Component.translatable("block.fremde.lichtnische.geschenk").withStyle(ChatFormatting.GOLD));
            }
            final ItemStack raus = be.nimmHeraus();
            if (!spieler.getInventory().add(raus))
            {
                spieler.drop(raus, false);
            }
            level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 0.6f, 0.8f);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public BlockState playerWillDestroy(final Level level, final BlockPos pos, final BlockState zustand, final Player spieler)
    {
        if (level instanceof ServerLevel && !spieler.isCreative() && !zustand.getValue(EIGEN))
        {
            Kryptiden.zorn(spieler);
        }
        return super.playerWillDestroy(level, pos, zustand, spieler);
    }

    @Override
    protected void onRemove(final BlockState zustand, final Level level, final BlockPos pos, final BlockState neu, final boolean bewegt)
    {
        if (!zustand.is(neu.getBlock()) && level instanceof ServerLevel sl)
        {
            if (level.getBlockEntity(pos) instanceof LichtnischeBlockEntity be && !be.inhalt().isEmpty())
            {
                Block.popResource(level, pos, be.inhalt());
            }
            KryptidDaten.get(sl.getServer()).nischeWeg(sl, pos);
        }
        super.onRemove(zustand, level, pos, neu, bewegt);
    }

    @Override
    protected boolean propagatesSkylightDown(final BlockState zustand, final BlockGetter level, final BlockPos pos)
    {
        return false;
    }
}
