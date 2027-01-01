package fantasyserver.fremde.ausruestung;

import fantasyserver.fremde.entity.Endsprung;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Blinkpfote aus Blinkfell: Der erste Klick laesst ein Nachbild zurueck, der zweite holt einen innerhalb von {@link #DAUER} Ticks dorthin zurueck. */
public class Blinkpfote extends Item
{
    public static final int DAUER = 200;
    public static final double WEIT = 48;
    public static final int ABKLING = 160;
    private static final String MARKE = "fremde.blinkpfote";

    public Blinkpfote(final Properties eigenschaften)
    {
        super(eigenschaften);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(final Level level, final Player p, final InteractionHand hand)
    {
        final ItemStack stack = p.getItemInHand(hand);
        if (!(level instanceof ServerLevel sl))
        {
            return InteractionResultHolder.consume(stack);
        }
        final Vec3 marke = marke(p);
        if (marke == null)
        {
            if (!p.onGround())
            {
                return InteractionResultHolder.fail(stack);
            }
            setzeMarke(p);
            sl.playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1f, 1.4f);
            return InteractionResultHolder.consume(stack);
        }
        if (fantasyserver.fremde.entity.Eisnetz.gefesselt(p))
        {
            return InteractionResultHolder.fail(stack);
        }
        p.getPersistentData().remove(MARKE);
        Endsprung.versetze(sl, p, marke, SoundEvents.ENDERMAN_TELEPORT, 1.4f);
        p.getCooldowns().addCooldown(this, ABKLING);
        stack.hurtAndBreak(1, p, LivingEntity.getSlotForHand(hand));
        return InteractionResultHolder.consume(stack);
    }

    private static void setzeMarke(final Player p)
    {
        p.getPersistentData().put(MARKE, Ankerfrucht.ort(p, DAUER));
    }

    /** Wo sein Nachbild steht, oder {@code null}, wenn keins (mehr) da ist. */
    public static Vec3 marke(final Player p)
    {
        final CompoundTag t = p.getPersistentData().getCompound(MARKE);
        final Vec3 wo = Ankerfrucht.gilt(p, t);
        return wo != null && wo.distanceToSqr(p.position()) < WEIT * WEIT ? wo : null;
    }

    /** Alle 10 Ticks: Das Nachbild glimmt, solange es steht. */
    static void tick(final Player p)
    {
        if (p.getPersistentData().contains(MARKE) && p.level() instanceof ServerLevel sl)
        {
            final Vec3 wo = marke(p);
            if (wo != null)
            {
                sl.sendParticles(ParticleTypes.REVERSE_PORTAL, wo.x, wo.y + 0.9, wo.z, 14, 0.2, 0.5, 0.2, 0.01);
            }
            else if (sl.getGameTime() >= p.getPersistentData().getCompound(MARKE).getLong("Bis"))
            {
                p.getPersistentData().remove(MARKE);
            }
        }
    }
}
