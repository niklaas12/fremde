package fantasyserver.fremde.ausruestung;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import org.joml.Vector3f;

/** Kettenhaken aus Seelendocht: holt das anvisierte Wesen oder einen Gegenstand heran. Bosse und Spieler nicht. */
public class Kettenhaken extends Item
{
    public static final double WEIT = 18;
    public static final int ABKLING = 60;
    private static final DustParticleOptions EISEN = new DustParticleOptions(new Vector3f(0.36f, 0.39f, 0.44f), 0.8f);

    public Kettenhaken(final Properties eigenschaften)
    {
        super(eigenschaften);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(final Level level, final Player p, final InteractionHand hand)
    {
        final ItemStack stack = p.getItemInHand(hand);
        if (level instanceof ServerLevel sl)
        {
            final boolean gefasst = wirf(sl, p) != null;
            if (gefasst)
            {
                stack.hurtAndBreak(1, p, LivingEntity.getSlotForHand(hand));
            }
            p.getCooldowns().addCooldown(this, gefasst ? ABKLING : ABKLING / 3);
            sl.playSound(null, p.blockPosition(), gefasst ? SoundEvents.CHAIN_PLACE : SoundEvents.CHAIN_FALL, SoundSource.PLAYERS, 1f, 0.8f);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    /** @return wen oder was der Haken gefasst hat, sonst null */
    public static Entity wirf(final ServerLevel sl, final Player p)
    {
        final Vec3 von = p.getEyePosition();
        final Vec3 ende = sl.clip(new ClipContext(von, von.add(p.getLookAngle().scale(WEIT)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getLocation();
        final EntityHitResult treffer = ProjectileUtil.getEntityHitResult(sl, p, von, ende, p.getBoundingBox().expandTowards(ende.subtract(von)).inflate(1),
                e -> e.isAlive() && (e instanceof ItemEntity || e instanceof LivingEntity && e.isPickable()) && !(e instanceof Player) && !e.isPassengerOfSameVehicle(p)
                        && !e.getType().is(Tags.EntityTypes.BOSSES), 0.4f);
        final Vec3 bis = treffer == null ? ende : treffer.getLocation();
        final int glieder = Math.max(2, (int) (bis.distanceTo(von) * 2));
        for (int i = 1; i <= glieder; i++)
        {
            final Vec3 q = von.add(0, -0.3, 0).lerp(bis, i / (double) glieder);
            sl.sendParticles(i % 6 == 0 ? ParticleTypes.SOUL_FIRE_FLAME : EISEN, q.x, q.y, q.z, 1, 0, 0, 0, 0);
        }
        if (treffer == null)
        {
            return null;
        }
        final Entity e = treffer.getEntity();
        final double fest = e instanceof LivingEntity l ? 1 - l.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) : 1;
        if (fest <= 0)
        {
            return null;
        }
        final Vec3 her = p.position().subtract(e.position());
        final double tempo = Math.min(1.7, 0.35 + her.length() * 0.13) * fest;
        e.setDeltaMovement(her.normalize().scale(tempo).add(0, 0.22 * fest, 0));
        e.fallDistance = 0;
        e.hurtMarked = true;
        return e;
    }
}
