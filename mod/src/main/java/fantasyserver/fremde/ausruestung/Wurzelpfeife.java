package fantasyserver.fremde.ausruestung;

import fantasyserver.fremde.entity.Klagewurz;
import fantasyserver.fremde.entity.Russwolke;
import fantasyserver.fremde.spawn.Gefahr;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Wurzelpfeife: ruft an der Stelle, auf die man blickt. Feindliche in {@link #UMKREIS} Bloecken gehen {@link #DAUER} Ticks lang dorthin und
 * beachten solange niemanden, ausser wer sie schlaegt. Bosse hoeren nicht darauf.
 */
public class Wurzelpfeife extends Item
{
    public static final double REICHWEITE = 16;
    public static final double UMKREIS = 16;
    public static final int DAUER = 120;
    public static final int PAUSE = 600;

    /** Wer gerade wohin gelockt wird. Nicht gespeichert. */
    private static final Map<Mob, Ruf> GELOCKT = new HashMap<>();

    private record Ruf(Vec3 ort, long bis, int seit)
    {
    }

    public Wurzelpfeife(final Properties eigenschaften)
    {
        super(eigenschaften);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(final Level level, final Player p, final InteractionHand hand)
    {
        final ItemStack stack = p.getItemInHand(hand);
        p.getCooldowns().addCooldown(this, PAUSE);
        if (level instanceof ServerLevel sl)
        {
            final HitResult ziel = p.pick(REICHWEITE, 1, false);
            rufen(sl, ziel.getLocation());
            stack.hurtAndBreak(1, p, LivingEntity.getSlotForHand(hand));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public boolean isValidRepairItem(final ItemStack stack, final ItemStack mit)
    {
        return mit.is(fantasyserver.fremde.inhalt.FremdeItems.KLAGEWURZEL.get()) || super.isValidRepairItem(stack, mit);
    }

    /** @return wer darauf hoert */
    public static List<Mob> rufen(final ServerLevel level, final Vec3 ort)
    {
        level.playSound(null, ort.x, ort.y, ort.z, SoundEvents.SHEEP_AMBIENT, SoundSource.NEUTRAL, 1.4f, 0.85f);
        level.sendParticles(ParticleTypes.NOTE, ort.x, ort.y + 0.6, ort.z, 3, 0.2, 0.2, 0.2, 0);
        final List<Mob> wer = level.getEntitiesOfClass(Mob.class, AABB.ofSize(ort, UMKREIS * 2, UMKREIS * 2, UMKREIS * 2),
                m -> Gefahr.feindlich(m) && !m.isNoAi() && !(m instanceof Klagewurz) && !m.getType().is(Tags.EntityTypes.BOSSES) && m.distanceToSqr(ort) < UMKREIS * UMKREIS);
        for (final Mob m : wer)
        {
            GELOCKT.put(m, new Ruf(ort, level.getGameTime() + DAUER, m.tickCount));
            Russwolke.vergisst(m);
        }
        return wer;
    }

    public static boolean gelockt(final Mob m)
    {
        return GELOCKT.containsKey(m);
    }

    static void onServerTick(final ServerTickEvent.Post e)
    {
        if (GELOCKT.isEmpty() || e.getServer().getTickCount() % 5 != 0)
        {
            return;
        }
        for (final Map.Entry<Mob, Ruf> eintrag : new ArrayList<>(GELOCKT.entrySet()))
        {
            final Mob m = eintrag.getKey();
            final Ruf r = eintrag.getValue();
            // Wer geschlagen wird, hoert nicht mehr hin
            if (!m.isAlive() || m.level().getServer() != e.getServer() || m.level().getGameTime() >= r.bis || m.getLastHurtByMob() != null && m.getLastHurtByMobTimestamp() > r.seit)
            {
                GELOCKT.remove(m);
                continue;
            }
            if (m.getTarget() != null)
            {
                Russwolke.vergisst(m);
            }
            m.getLookControl().setLookAt(r.ort);
            if (m.position().distanceToSqr(r.ort) > 2 * 2)
            {
                m.getNavigation().moveTo(r.ort.x, r.ort.y, r.ort.z, 1.15);
            }
        }
    }

    static void onZiel(final LivingChangeTargetEvent e)
    {
        if (!GELOCKT.isEmpty() && e.getNewAboutToBeSetTarget() != null && e.getEntity() instanceof Mob m && GELOCKT.get(m) instanceof Ruf r
                && !(m.getLastHurtByMob() != null && m.getLastHurtByMobTimestamp() > r.seit))
        {
            e.setCanceled(true);
        }
    }

    static void zuruecksetzen()
    {
        GELOCKT.clear();
    }
}
