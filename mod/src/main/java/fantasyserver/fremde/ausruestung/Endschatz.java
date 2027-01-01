package fantasyserver.fremde.ausruestung;

import fantasyserver.fremde.inhalt.Fuerstenschatz;
import fantasyserver.fremde.spawn.Endboden;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.EnderManAngerEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Ausruestung aus dem End, Talismane in der Nebenhand oder bei Curios:
 * <ul>
 *     <li>Anker und Nachbild</li>
 *     <li>Versatzkette: jedes fuenfte Geschoss geht vorbei</li>
 *     <li>Kantenband: Wer ueber eine Kante rennt, laeuft ein Stueck auf gleicher Hoehe weiter</li>
 *     <li>Einsiedlerschale: schuetzt, wer still geduckt bleibt</li>
 *     <li>Abgewandte Maske: Man darf Endermen ansehen</li>
 * </ul>
 */
public final class Endschatz
{
    public static final int JEDES = 5;
    /** So viele Ticks laeuft man mit dem Kantenband ueber der Leere. */
    public static final int KANTE = 40;
    /** So lange muss man still geduckt sein. */
    public static final int STILL = 20;
    public static final float SCHALE = 0.4f;
    private static final String STEG = "fremde.kantenband";
    private static final String GEDUCKT = "fremde.einsiedler";
    private static final String STELLE = "fremde.einsiedler.ort";

    private Endschatz()
    {
    }

    static void register(final IEventBus bus)
    {
        bus.addListener(Endschatz::onGeschoss);
        bus.addListener(Endschatz::onEnderman);
        bus.addListener(Endschatz::onSchaden);
        bus.addListener(Endschatz::onTick);
    }

    /** Jeden Tick, nur auf dem Server. */
    public static void tick(final Player p)
    {
        Ankerfrucht.tick(p);
        if (p.tickCount % 10 == 0)
        {
            Blinkpfote.tick(p);
        }
        if (p.tickCount % 20 == 0)
        {
            Endboden.merke(p);
        }
        duckt(p);
    }

    // ---------------------------------------------------------------- Kantenband

    /** Auf beiden Seiten: Den Spieler bewegt sein Client, der Server vergisst nur den Sturz. */
    private static void onTick(final PlayerTickEvent.Post e)
    {
        final Player p = e.getEntity();
        if (p.level().isClientSide() ? p.isLocalPlayer() : true)
        {
            kante(p);
        }
    }

    /** Ein Tick mit oder ohne Band. @return ob es gerade traegt */
    public static boolean kante(final Player p)
    {
        final int rest = p.getPersistentData().getInt(STEG);
        if (p.onGround())
        {
            final int voll = p.isSprinting() && Fuerstenschatz.traegt(p, Ausruestung.KANTENBAND.get()) ? KANTE : 0;
            if (rest != voll)
            {
                p.getPersistentData().putInt(STEG, voll);
            }
            return false;
        }
        if (rest <= 0)
        {
            return false;
        }
        final Vec3 v = p.getDeltaMovement();
        // Wer springt, fliegt oder schwimmt, braucht es nicht, und wer stehen bleibt, faellt
        if (!p.isSprinting() || v.y > 0.05 || p.getAbilities().flying || p.isFallFlying() || p.isPassenger() || p.isInWater() || p.isInLava() || p.onClimbable())
        {
            p.getPersistentData().putInt(STEG, 0);
            return false;
        }
        p.getPersistentData().putInt(STEG, rest - 1);
        p.setDeltaMovement(v.x, 0, v.z);
        p.resetFallDistance();
        if (p.level() instanceof ServerLevel sl && rest % 2 == 0)
        {
            sl.sendParticles(ParticleTypes.REVERSE_PORTAL, p.getX(), p.getY(), p.getZ(), 3, 0.25, 0.02, 0.25, 0.01);
        }
        return true;
    }

    // ---------------------------------------------------------------- Einsiedlerschale

    private static void duckt(final Player p)
    {
        final CompoundTag t = p.getPersistentData();
        if (!p.isCrouching() || !p.onGround() || !Fuerstenschatz.traegt(p, Ausruestung.EINSIEDLERSCHALE.get()))
        {
            if (t.contains(GEDUCKT))
            {
                t.remove(GEDUCKT);
                t.remove(STELLE);
            }
            return;
        }
        final long hier = p.blockPosition().asLong() * 31 + Math.round(p.getX() * 8) * 7 + Math.round(p.getZ() * 8);
        final int seit = t.getLong(STELLE) == hier ? t.getInt(GEDUCKT) + 1 : 0;
        t.putLong(STELLE, hier);
        t.putInt(GEDUCKT, Math.min(seit, STILL));
        if (seit == STILL && p.level() instanceof ServerLevel sl)
        {
            sl.playSound(null, p.blockPosition(), SoundEvents.SHULKER_CLOSE, SoundSource.PLAYERS, 0.6f, 1.3f);
        }
    }

    /** Steckt er gerade in der Schale? */
    public static boolean verkrochen(final Player p)
    {
        return p.getPersistentData().getInt(GEDUCKT) >= STILL;
    }

    private static void onSchaden(final LivingIncomingDamageEvent e)
    {
        if (e.getEntity() instanceof Player p && !p.level().isClientSide() && !e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) && !e.getSource().is(DamageTypeTags.BYPASSES_ARMOR) && verkrochen(p))
        {
            e.setAmount(e.getAmount() * SCHALE);
            p.level().playSound(null, p.blockPosition(), SoundEvents.SHULKER_HURT_CLOSED, SoundSource.PLAYERS, 0.7f, 1.3f);
        }
    }

    // ---------------------------------------------------------------- Abgewandte Maske

    /** Duerfen Endermen und Halbgesichter ihn ansehen, ohne boese zu werden? */
    public static boolean abgewandt(final Player p)
    {
        return p.getInventory().armor.get(3).is(Items.CARVED_PUMPKIN) || Fuerstenschatz.traegt(p, Ausruestung.ABGEWANDTE_MASKE.get());
    }

    private static void onEnderman(final EnderManAngerEvent e)
    {
        if (Fuerstenschatz.traegt(e.getPlayer(), Ausruestung.ABGEWANDTE_MASKE.get()))
        {
            e.setCanceled(true);
        }
    }

    // ---------------------------------------------------------------- Versatzkette

    /** Ob dieses Geschoss vorbeigeht, steht fuer jedes fest: Sonst wuerde in jedem Tick neu gewuerfelt, den es im Spieler steckt. */
    public static boolean vorbei(final Projectile geschoss)
    {
        return Math.floorMod(geschoss.getUUID().hashCode(), JEDES) == 0;
    }

    private static void onGeschoss(final ProjectileImpactEvent e)
    {
        if (e.getRayTraceResult() instanceof EntityHitResult t && t.getEntity() instanceof Player p && vorbei(e.getProjectile()) && e.getProjectile().getOwner() != p
                && Fuerstenschatz.traegt(p, Ausruestung.VERSATZKETTE.get()))
        {
            e.setCanceled(true);
            if (p.level() instanceof ServerLevel sl)
            {
                sl.sendParticles(ParticleTypes.REVERSE_PORTAL, p.getX(), p.getY() + 1, p.getZ(), 4, 0.3, 0.5, 0.3, 0.02);
            }
        }
    }
}
