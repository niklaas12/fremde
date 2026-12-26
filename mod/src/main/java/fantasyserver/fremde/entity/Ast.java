package fantasyserver.fremde.entity;

import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/** Ast, den der Waldschrat nach Verfolgern wirft (docs/fremde/10-kryptiden.md, Abschnitt 3.1). Kein Wesen. */
public class Ast extends ThrowableItemProjectile
{
    /** Startwert. */
    public static final float SCHADEN = 3f;

    public Ast(final EntityType<? extends Ast> typ, final Level level)
    {
        super(typ, level);
    }

    public Ast(final Level level, final LivingEntity werfer)
    {
        super(FremdeEntities.AST.get(), werfer, level);
    }

    @Override
    protected Item getDefaultItem()
    {
        return Items.STICK;
    }

    @Override
    protected double getDefaultGravity()
    {
        return 0.03;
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
        ziel.hurt(damageSources().mobProjectile(this, getOwner() instanceof LivingEntity l ? l : null), SCHADEN);
    }

    @Override
    protected void onHit(final HitResult treffer)
    {
        super.onHit(treffer);
        if (level() instanceof ServerLevel sl)
        {
            sl.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.STICK)), getX(), getY(), getZ(), 8, 0.2, 0.2, 0.2, 0.08);
            discard();
        }
    }
}
