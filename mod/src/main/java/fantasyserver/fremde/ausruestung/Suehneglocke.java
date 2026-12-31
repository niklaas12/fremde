package fantasyserver.fremde.ausruestung;

import fantasyserver.fremde.entity.Ziele;
import fantasyserver.fremde.fluch.Erloesung;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Suehneglocke: Ihr Klang beruhigt Verfluchte in {@link #WEITE} Bloecken. {@link #DAUER} Ticks lang greifen sie keinen Spieler an, ausser jemand schlaegt sie.
 * Bosse hoeren nicht darauf.
 */
public class Suehneglocke extends Item
{
    public static final double WEITE = 16;
    public static final int DAUER = 400;
    public static final int PAUSE = 900;

    /** Wer bis wann ruhig bleibt. Nicht gespeichert. */
    private static final Map<Mob, Long> RUHIG = new WeakHashMap<>();

    public Suehneglocke(final Properties eigenschaften)
    {
        super(eigenschaften);
    }

    static void register(final IEventBus bus)
    {
        bus.addListener(Suehneglocke::onZiel);
        bus.addListener((LivingIncomingDamageEvent e) -> {
            if (!RUHIG.isEmpty() && e.getSource().getEntity() instanceof Player)
            {
                RUHIG.remove(e.getEntity());
            }
        });
        bus.addListener((net.neoforged.neoforge.event.server.ServerStoppedEvent e) -> RUHIG.clear());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(final Level level, final Player p, final InteractionHand hand)
    {
        final ItemStack stack = p.getItemInHand(hand);
        p.getCooldowns().addCooldown(this, PAUSE);
        if (level instanceof ServerLevel sl)
        {
            laeute(sl, p);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    /** @return wer sich beruhigt hat */
    public static List<Mob> laeute(final ServerLevel sl, final Player p)
    {
        sl.playSound(null, p.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 2f, 0.6f);
        sl.playSound(null, p.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 1.2f, 0.9f);
        final List<Mob> alle = sl.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(WEITE), m -> m.isAlive() && m.distanceTo(p) <= WEITE && Erloesung.verflucht(m));
        for (final Mob m : alle)
        {
            RUHIG.put(m, sl.getGameTime() + DAUER);
            Ziele.vergessen(m);
            sl.sendParticles(ParticleTypes.SOUL, m.getX(), m.getY() + m.getBbHeight() + 0.2, m.getZ(), 4, 0.2, 0.1, 0.2, 0.01);
        }
        return alle;
    }

    public static boolean ruhig(final LivingEntity m)
    {
        final Long bis = m instanceof Mob ? RUHIG.get(m) : null;
        return bis != null && bis > m.level().getGameTime();
    }

    private static void onZiel(final LivingChangeTargetEvent e)
    {
        if (!RUHIG.isEmpty() && e.getNewAboutToBeSetTarget() instanceof Player && ruhig(e.getEntity()))
        {
            e.setCanceled(true);
        }
    }
}
