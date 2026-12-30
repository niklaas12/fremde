package fantasyserver.fremde.ausruestung;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Kettenleine: eine Leine, die nicht reisst. Das Tier haengt an einer gewoehnlichen Leine und traegt dazu einen {@link #VERMERK}. Bevor sie ab
 * 10 Bloecken risse, wird es herangezogen, im Notfall zu seinem Fuehrer geholt. Abnehmen, Umhaengen an einen Zaun und Fallenlassen macht
 * Minecraft wie immer. Statt der gewoehnlichen Leine, die dabei faellt, liegt die Kettenleine da ({@link #onLeine}).
 */
public final class Kettenleine
{
    public static final String VERMERK = "fremde.kettenleine";
    /** Ab hier zieht sie. */
    public static final double STRAFF = 7;
    private static final double GRENZE = 9.5;
    private static final double RUCK = 1.6;

    private Kettenleine()
    {
    }

    private static boolean vermerkt(final Entity e)
    {
        return e instanceof Mob m && m.getPersistentData().getBoolean(VERMERK);
    }

    static void onInteract(final PlayerInteractEvent.EntityInteract e)
    {
        if (!(e.getTarget() instanceof Mob tier) || !tier.isAlive() || tier.getLeashData() != null)
        {
            return;
        }
        final Player p = e.getEntity();
        final ItemStack hand = e.getItemStack();
        if (!p.level().isClientSide())
        {
            // Rest von einer Leine, die ohne Gegenstand abging (Kreativmodus)
            tier.getPersistentData().remove(VERMERK);
        }
        if (!hand.is(Ausruestung.KETTENLEINE.get()) || !tier.canHaveALeashAttachedToIt())
        {
            return;
        }
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.sidedSuccess(p.level().isClientSide()));
        if (!p.level().isClientSide())
        {
            tier.setLeashedTo(p, true);
            tier.getPersistentData().putBoolean(VERMERK, true);
            hand.consume(1, p);
        }
    }

    /** Eine Leine faellt zu Boden. Ging sie gerade von einem Tier mit Kettenleine ab, ist es die. */
    static void onLeine(final EntityJoinLevelEvent e)
    {
        if (e.loadedFromDisk() || e.getLevel().isClientSide() || !(e.getEntity() instanceof ItemEntity i) || !i.getItem().is(Items.LEAD))
        {
            return;
        }
        for (final Mob m : e.getLevel().getEntitiesOfClass(Mob.class, i.getBoundingBox().inflate(0.5), m -> vermerkt(m) && m.getLeashHolder() == null))
        {
            m.getPersistentData().remove(VERMERK);
            i.setItem(new ItemStack(Ausruestung.KETTENLEINE.get(), i.getItem().getCount()));
            return;
        }
    }

    /** Vor dem Tick des Tiers: Danach prueft Minecraft, ob die Leine reisst. */
    static void onTick(final EntityTickEvent.Pre e)
    {
        if (!(e.getEntity() instanceof Mob tier) || tier.getLeashData() == null || !(tier.level() instanceof ServerLevel level) || !tier.isAlive() || !vermerkt(tier))
        {
            return;
        }
        final Entity halter = tier.getLeashHolder();
        if (halter == null || !halter.isAlive() || halter.level() != level || tier.isPassenger())
        {
            return;
        }
        final double weit = tier.distanceTo(halter);
        if (weit <= STRAFF)
        {
            return;
        }
        final Vec3 hin = halter.position().subtract(tier.position()).scale(1 / weit);
        tier.move(MoverType.SELF, hin.scale(Math.min(RUCK, weit - STRAFF)));
        tier.resetFallDistance();
        if (tier.distanceTo(halter) > GRENZE && halter instanceof LivingEntity)
        {
            tier.teleportTo(halter.getX(), halter.getY(), halter.getZ());
        }
    }
}
