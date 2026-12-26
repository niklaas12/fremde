package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.Bovistpulver;
import fantasyserver.fremde.inhalt.FremdeEffekte;
import fantasyserver.fremde.inhalt.FremdeItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Geworfenes Bovistpulver. Platzt beim Aufprall zu einer Sporenwolke.
 */
public class BovistpulverGeschoss extends ThrowableItemProjectile
{
    public BovistpulverGeschoss(final EntityType<? extends BovistpulverGeschoss> typ, final Level level)
    {
        super(typ, level);
    }

    public BovistpulverGeschoss(final Level level, final LivingEntity werfer)
    {
        super(FremdeEntities.BOVISTPULVER.get(), werfer, level);
    }

    @Override
    protected Item getDefaultItem()
    {
        return FremdeItems.BOVISTPULVER.get();
    }

    @Override
    protected void onHit(final HitResult treffer)
    {
        super.onHit(treffer);
        if (level() instanceof ServerLevel sl)
        {
            wolke(sl, position());
            discard();
        }
    }

    /**
     * Sporenwolke: Wesen der Fremde im Umkreis verlieren ihr Ziel und sind benebelt.
     *
     * @return Anzahl benebelter Wesen
     */
    public static int wolke(final ServerLevel level, final Vec3 mitte)
    {
        level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, mitte.x, mitte.y + 0.5, mitte.z, 30, 1.6, 0.8, 1.6, 0.01);
        level.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, mitte.x, mitte.y + 0.5, mitte.z, 40, 2.0, 1.0, 2.0, 0.02);
        level.playSound(null, mitte.x, mitte.y, mitte.z, SoundEvents.PUFFER_FISH_BLOW_OUT, SoundSource.PLAYERS, 1f, 0.6f);
        int n = 0;
        for (final Mob mob : level.getEntitiesOfClass(Mob.class, new AABB(mitte, mitte).inflate(Bovistpulver.RADIUS),
                m -> m instanceof FremdWesen && m.isAlive()))
        {
            mob.addEffect(new MobEffectInstance(FremdeEffekte.BENEBELT, Bovistpulver.DAUER));
            Ziele.vergessen(mob);
            mob.getNavigation().stop();
            n++;
        }
        return n;
    }
}
