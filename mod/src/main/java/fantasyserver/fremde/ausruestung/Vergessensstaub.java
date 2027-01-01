package fantasyserver.fremde.ausruestung;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Vergessensstaub aus Hohlknochen: Das Stueck in der anderen Hand vergisst, wie oft es schon auf dem Amboss lag. Verzauberungen bleiben. */
public class Vergessensstaub extends Item
{
    public Vergessensstaub(final Properties eigenschaften)
    {
        super(eigenschaften);
    }

    /** @return ob es etwas zu vergessen gab */
    public static boolean vergiss(final ItemStack stueck)
    {
        if (stueck.isEmpty() || stueck.getOrDefault(DataComponents.REPAIR_COST, 0) <= 0)
        {
            return false;
        }
        stueck.set(DataComponents.REPAIR_COST, 0);
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(final Level level, final Player p, final InteractionHand hand)
    {
        final ItemStack staub = p.getItemInHand(hand);
        if (!(level instanceof ServerLevel sl))
        {
            return InteractionResultHolder.consume(staub);
        }
        final ItemStack stueck = p.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        if (!vergiss(stueck))
        {
            p.displayClientMessage(Component.translatable("item.fremde.vergessensstaub.nichts"), true);
            return InteractionResultHolder.fail(staub);
        }
        staub.consume(1, p);
        p.displayClientMessage(Component.translatable("item.fremde.vergessensstaub.vergessen", stueck.getHoverName()), true);
        sl.sendParticles(ParticleTypes.REVERSE_PORTAL, p.getX(), p.getY() + 1.1, p.getZ(), 24, 0.3, 0.2, 0.3, 0.03);
        sl.playSound(null, p.blockPosition(), SoundEvents.GRINDSTONE_USE, SoundSource.PLAYERS, 0.7f, 1.4f);
        return InteractionResultHolder.consume(staub);
    }
}
