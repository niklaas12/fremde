package fantasyserver.fremde.ausruestung;

import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Sprunggallerte aus Leerengallerte: macht aus jedem Sturz einen Sprung, auch mitten in der Luft. Verbraucht sich. */
public class Sprunggallerte extends Item
{
    public static final double HOCH = 0.95;
    public static final int ABKLING = 20;

    public Sprunggallerte(final Properties eigenschaften)
    {
        super(eigenschaften);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(final Level level, final Player p, final InteractionHand hand)
    {
        final ItemStack stack = p.getItemInHand(hand);
        if (p.isPassenger() || p.isFallFlying() || p.isInWater() || p.isInLava())
        {
            return InteractionResultHolder.fail(stack);
        }
        // Bewegen muss sich der Client selbst, der Server vergisst nur den Sturz
        final Vec3 v = p.getDeltaMovement();
        p.setDeltaMovement(v.x * 1.2, HOCH, v.z * 1.2);
        p.hasImpulse = true;
        p.resetFallDistance();
        if (level instanceof ServerLevel sl)
        {
            sl.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(this)), p.getX(), p.getY(), p.getZ(), 16, 0.3, 0.1, 0.3, 0.1);
            sl.playSound(null, p.blockPosition(), SoundEvents.SLIME_BLOCK_FALL, SoundSource.PLAYERS, 1f, 1.2f);
            stack.consume(1, p);
        }
        p.getCooldowns().addCooldown(this, ABKLING);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
