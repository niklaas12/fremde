package fantasyserver.fremde.ausruestung;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Rettungsanker (Schwarzglut): Wer in Lava faellt, wird einmal auf den letzten festen Boden zurueckgezogen (docs/fremde/16-welle10b-nether.md,
 * Abschnitt 3). Er muss nur im Inventar liegen. Wer Feuerschutz hat, ist absichtlich in der Lava: Dann haelt er still.
 */
public final class Rettungsanker
{
    /** So lange brennt danach nichts mehr. */
    public static final int NACHSCHUTZ = 100;
    /** So viele Stellen merkt er sich: Ist die letzte weg oder ueberflutet, gilt die davor. */
    private static final int STELLEN = 4;
    private static final Map<UUID, Spur> SPUREN = new HashMap<>();

    private record Spur(ResourceKey<Level> welt, Deque<Vec3> stellen)
    {
    }

    private Rettungsanker()
    {
    }

    /** Jeden Tick, nur auf dem Server. */
    static void tick(final ServerPlayer p)
    {
        if (p.isCreative() || p.isSpectator() || p.isPassenger() || !p.isAlive())
        {
            return;
        }
        if (p.isInLava())
        {
            if (!p.hasEffect(MobEffects.FIRE_RESISTANCE))
            {
                ziehe(p);
            }
        }
        else if (p.onGround() && p.tickCount % 5 == 0 && sicher(p, p.position()))
        {
            merke(p);
        }
    }

    private static void merke(final ServerPlayer p)
    {
        Spur spur = SPUREN.get(p.getUUID());
        if (spur == null || spur.welt != p.level().dimension())
        {
            spur = new Spur(p.level().dimension(), new ArrayDeque<>());
            SPUREN.put(p.getUUID(), spur);
        }
        final Vec3 zuletzt = spur.stellen.peekFirst();
        if (zuletzt != null && zuletzt.distanceToSqr(p.position()) < 4)
        {
            spur.stellen.removeFirst();
        }
        spur.stellen.addFirst(p.position());
        while (spur.stellen.size() > STELLEN)
        {
            spur.stellen.removeLast();
        }
    }

    /** Steht man hier auf festem Boden, mit freiem Platz und ohne Lava? */
    private static boolean sicher(final ServerPlayer p, final Vec3 stelle)
    {
        final AABB box = p.getDimensions(net.minecraft.world.entity.Pose.STANDING).makeBoundingBox(stelle).deflate(1.0e-3);
        return p.level().noCollision(p, box) && !p.level().noCollision(p, box.move(0, -0.1, 0))
                && BlockPos.betweenClosedStream(box).noneMatch(b -> p.level().getFluidState(b).is(FluidTags.LAVA));
    }

    /** @return ob er geholfen hat */
    private static boolean ziehe(final ServerPlayer p)
    {
        final Spur spur = SPUREN.get(p.getUUID());
        if (spur == null || spur.welt != p.level().dimension())
        {
            return false;
        }
        final ItemStack anker = finde(p);
        final Vec3 hin = anker.isEmpty() ? null : spur.stellen.stream().filter(s -> sicher(p, s)).findFirst().orElse(null);
        if (hin == null)
        {
            return false;
        }
        anker.shrink(1);
        p.serverLevel().sendParticles(ParticleTypes.LAVA, p.getX(), p.getY() + 0.5, p.getZ(), 16, 0.3, 0.3, 0.3, 0);
        p.teleportTo(hin.x, hin.y, hin.z);
        p.setDeltaMovement(Vec3.ZERO);
        p.hurtMarked = true;
        p.resetFallDistance();
        p.clearFire();
        p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, NACHSCHUTZ));
        p.level().playSound(null, BlockPos.containing(hin), SoundEvents.CHAIN_BREAK, SoundSource.PLAYERS, 1.4f, 0.7f);
        p.level().playSound(null, BlockPos.containing(hin), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.7f, 0.9f);
        return true;
    }

    private static ItemStack finde(final ServerPlayer p)
    {
        final Item was = Ausruestung.RETTUNGSANKER.get();
        for (int i = 0; i < p.getInventory().getContainerSize(); i++)
        {
            if (p.getInventory().getItem(i).is(was))
            {
                return p.getInventory().getItem(i);
            }
        }
        return ItemStack.EMPTY;
    }

    static void vergiss(final UUID wer)
    {
        SPUREN.remove(wer);
    }

    static void zuruecksetzen()
    {
        SPUREN.clear();
    }
}
