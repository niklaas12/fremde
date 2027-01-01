package fantasyserver.fremde.ausruestung;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;

/** Reiherfaecher aus Glutfedern: loescht das Feuer an dir, an Freunden und Tieren in {@link #UMKREIS} Bloecken und die Flammen ringsum. */
public class Reiherfaecher extends Item
{
    public static final double UMKREIS = 5;
    public static final int FLAMMEN = 3;
    public static final int ABKLING = 100;

    public Reiherfaecher(final Properties eigenschaften)
    {
        super(eigenschaften);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(final Level level, final Player spieler, final InteractionHand hand)
    {
        final ItemStack stack = spieler.getItemInHand(hand);
        if (level instanceof ServerLevel sl)
        {
            loesche(sl, spieler);
            stack.hurtAndBreak(1, spieler, LivingEntity.getSlotForHand(hand));
        }
        spieler.getCooldowns().addCooldown(this, ABKLING);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    public static void loesche(final ServerLevel sl, final Player spieler)
    {
        for (final LivingEntity l : sl.getEntitiesOfClass(LivingEntity.class, spieler.getBoundingBox().inflate(UMKREIS), l -> !(l instanceof Enemy) && l.distanceTo(spieler) <= UMKREIS))
        {
            l.clearFire();
        }
        for (final BlockPos p : BlockPos.betweenClosed(spieler.blockPosition().offset(-FLAMMEN, -1, -FLAMMEN), spieler.blockPosition().offset(FLAMMEN, 2, FLAMMEN)))
        {
            if (sl.getBlockState(p).getBlock() instanceof BaseFireBlock && sl.mayInteract(spieler, p))
            {
                sl.removeBlock(p.immutable(), false);
                sl.sendParticles(ParticleTypes.SMOKE, p.getX() + 0.5, p.getY() + 0.4, p.getZ() + 0.5, 6, 0.2, 0.2, 0.2, 0.01);
            }
        }
        sl.sendParticles(ParticleTypes.CLOUD, spieler.getX(), spieler.getY() + 0.8, spieler.getZ(), 30, 1.6, 0.4, 1.6, 0.08);
        sl.playSound(null, spieler.blockPosition(), SoundEvents.PHANTOM_FLAP, SoundSource.PLAYERS, 0.8f, 1.4f);
        sl.playSound(null, spieler.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.4f, 1.2f);
    }
}
