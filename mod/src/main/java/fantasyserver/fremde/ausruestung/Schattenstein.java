package fantasyserver.fremde.ausruestung;

import fantasyserver.fremde.entity.Eisnetz;
import fantasyserver.fremde.inhalt.FremdeItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Schattenstein: Rechtsklick springt bis {@link #WEITE} Bloecke in Blickrichtung. Nie durch Waende, immer auf einen Platz, auf den
 * der Spieler passt. Wer gefesselt ist oder reitet, kann nicht springen.
 */
public class Schattenstein extends Item
{
    public static final double WEITE = 8;
    public static final int ABKLING = 100;

    public Schattenstein(final Properties eigenschaften)
    {
        super(eigenschaften);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(final Level level, final Player spieler, final InteractionHand hand)
    {
        final ItemStack stack = spieler.getItemInHand(hand);
        if (!(level instanceof ServerLevel sl))
        {
            return InteractionResultHolder.consume(stack);
        }
        final Vec3 ziel = spieler.isPassenger() || Eisnetz.gefesselt(spieler) ? null : ziel(sl, spieler);
        if (ziel == null)
        {
            return InteractionResultHolder.fail(stack);
        }
        wolke(sl, spieler);
        spieler.teleportTo(ziel.x, ziel.y, ziel.z);
        spieler.resetFallDistance();
        wolke(sl, spieler);
        sl.playSound(null, spieler.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.6f, 0.7f);
        spieler.getCooldowns().addCooldown(this, ABKLING);
        stack.hurtAndBreak(1, spieler, LivingEntity.getSlotForHand(hand));
        return InteractionResultHolder.consume(stack);
    }

    /** Weitester freier Platz auf der Blicklinie, mindestens 1,5 Bloecke entfernt. Null, wenn es keinen gibt. */
    public static Vec3 ziel(final ServerLevel level, final Player spieler)
    {
        final Vec3 auge = spieler.getEyePosition();
        final Vec3 blick = spieler.getViewVector(1f);
        final Vec3 ende = level.clip(new ClipContext(auge, auge.add(blick.scale(WEITE)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, spieler))
                .getLocation();
        for (double d = auge.distanceTo(ende); d >= 1.5; d -= 0.25)
        {
            final Vec3 punkt = auge.add(blick.scale(d));
            // Erst mit den Augen am Zielpunkt, sonst mit den Fuessen (Blick auf den Boden)
            for (final Vec3 fuss : new Vec3[] {punkt.subtract(0, spieler.getEyeHeight(), 0), punkt})
            {
                if (level.getWorldBorder().isWithinBounds(fuss.x, fuss.z)
                        && level.noCollision(spieler, spieler.getBoundingBox().move(fuss.subtract(spieler.position())).deflate(1.0E-4)))
                {
                    return fuss;
                }
            }
        }
        return null;
    }

    private static void wolke(final ServerLevel level, final Player spieler)
    {
        level.sendParticles(ParticleTypes.LARGE_SMOKE, spieler.getX(), spieler.getY() + 1, spieler.getZ(), 14, 0.3, 0.6, 0.3, 0.01);
    }

    @Override
    public boolean isValidRepairItem(final ItemStack stack, final ItemStack material)
    {
        return material.is(FremdeItems.SCHATTENESSENZ.get());
    }

    @Override
    public int getEnchantmentValue(final ItemStack stack)
    {
        return 10;
    }
}
