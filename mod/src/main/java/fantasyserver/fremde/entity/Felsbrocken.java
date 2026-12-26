package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Felsbrocken, vom Riesen geworfen. Trifft er ein Lebewesen, macht er {@link #SCHADEN} Schaden und stoesst es zurueck.
 * Er zerbricht beim Aufprall und veraendert keine Bloecke (docs/fremde/02-wesen.md, Abschnitt 1.2). Wesen der Fremde
 * fliegt er durch.
 */
public class Felsbrocken extends ThrowableItemProjectile
{
    public static final float SCHADEN = 10f;

    public Felsbrocken(final EntityType<? extends Felsbrocken> typ, final Level level)
    {
        super(typ, level);
    }

    public Felsbrocken(final Level level, final LivingEntity werfer)
    {
        super(FremdeEntities.FELSBROCKEN.get(), werfer, level);
    }

    @Override
    protected Item getDefaultItem()
    {
        return Items.COBBLESTONE;
    }

    @Override
    protected double getDefaultGravity()
    {
        return 0.05;
    }

    @Override
    protected boolean canHitEntity(final Entity ziel)
    {
        return super.canHitEntity(ziel) && !(ziel instanceof FremdWesen);
    }

    @Override
    protected void onHitEntity(final EntityHitResult treffer)
    {
        super.onHitEntity(treffer);
        final Entity ziel = treffer.getEntity();
        if (ziel instanceof Player p && (p.isCreative() || p.isSpectator()))
        {
            return;
        }
        if (ziel.hurt(damageSources().mobProjectile(this, getOwner() instanceof LivingEntity l ? l : null), SCHADEN)
                && ziel instanceof LivingEntity lebend)
        {
            final Vec3 richtung = getDeltaMovement().multiply(1, 0, 1).normalize();
            lebend.knockback(1.0, -richtung.x, -richtung.z);
        }
    }

    @Override
    protected void onHit(final HitResult treffer)
    {
        super.onHit(treffer);
        if (level() instanceof ServerLevel sl)
        {
            sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COBBLESTONE.defaultBlockState()),
                    getX(), getY(), getZ(), 30, 0.4, 0.4, 0.4, 0.15);
            sl.playSound(null, getX(), getY(), getZ(), FremdeSounds.FELSBROCKEN_AUFPRALL.get(), SoundSource.HOSTILE, 1.4f, 0.6f);
            discard();
        }
    }
}
