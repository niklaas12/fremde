package fantasyserver.fremde.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Eisnetz im Flug, vom Eisweber geschossen. Trifft es ein Lebewesen, macht es {@link #SCHADEN} Schaden und fesselt es
 * in einem {@link Eisnetz}. Wesen der Fremde fliegt es durch, Bloecke veraendert es nicht.
 */
public class EisnetzGeschoss extends ThrowableItemProjectile
{
    public static final float SCHADEN = 2f;

    public EisnetzGeschoss(final EntityType<? extends EisnetzGeschoss> typ, final Level level)
    {
        super(typ, level);
    }

    public EisnetzGeschoss(final Level level, final LivingEntity schuetze)
    {
        super(FremdeEntities.EISNETZ_GESCHOSS.get(), schuetze, level);
    }

    @Override
    protected Item getDefaultItem()
    {
        return Items.COBWEB;
    }

    @Override
    protected double getDefaultGravity()
    {
        return 0.03;
    }

    @Override
    protected boolean canHitEntity(final Entity ziel)
    {
        return super.canHitEntity(ziel) && !(ziel instanceof FremdWesen) && !(ziel instanceof Eisnetz);
    }

    @Override
    protected void onHitEntity(final EntityHitResult treffer)
    {
        super.onHitEntity(treffer);
        if (!(treffer.getEntity() instanceof LivingEntity ziel) || ziel instanceof Player p && (p.isCreative() || p.isSpectator()))
        {
            return;
        }
        ziel.hurt(damageSources().mobProjectile(this, getOwner() instanceof LivingEntity l ? l : null), SCHADEN);
        if (ziel.isAlive() && level() instanceof ServerLevel sl)
        {
            Eisnetz.fesseln(sl, ziel);
        }
    }

    @Override
    protected void onHit(final HitResult treffer)
    {
        super.onHit(treffer);
        if (level() instanceof ServerLevel sl)
        {
            sl.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY(), getZ(), 16, 0.3, 0.3, 0.3, 0.05);
            discard();
        }
    }
}
