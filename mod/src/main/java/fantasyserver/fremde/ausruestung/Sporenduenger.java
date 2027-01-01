package fantasyserver.fremde.ausruestung;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Sporenduenger aus Glutsporen: Netherwarze waechst eine Stufe. Knochenmehl kann das nicht. */
public class Sporenduenger extends Item
{
    public Sporenduenger(final Properties eigenschaften)
    {
        super(eigenschaften);
    }

    @Override
    public InteractionResult useOn(final UseOnContext ctx)
    {
        final Level level = ctx.getLevel();
        final BlockPos p = ctx.getClickedPos();
        final BlockState b = level.getBlockState(p);
        if (!(b.getBlock() instanceof NetherWartBlock) || b.getValue(NetherWartBlock.AGE) >= NetherWartBlock.MAX_AGE)
        {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel sl)
        {
            sl.setBlock(p, b.setValue(NetherWartBlock.AGE, b.getValue(NetherWartBlock.AGE) + 1), 2);
            sl.sendParticles(ParticleTypes.CRIMSON_SPORE, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 15, 0.3, 0.3, 0.3, 0.02);
            sl.playSound(null, p, SoundEvents.BONE_MEAL_USE, SoundSource.BLOCKS, 1f, 0.8f);
            ctx.getItemInHand().consume(1, ctx.getPlayer());
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
