package fantasyserver.fremde.entity;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Moorschlinger (Schlinger, Sumpf, docs/fremde/02-wesen.md). Lauert wie der Riffschlinger am Grund. Startwerte.
 * <ul>
 *     <li>Wer gebissen wird, wird ein Stueck unter Wasser gezogen ({@link #ZUG}) und ist kurz langsam.</li>
 *     <li>Er jagt auch Moorgaenger im Wasser: der Gegenspieler der Moorgaenger.</li>
 * </ul>
 */
public class Moorschlinger extends Riffschlinger
{
    public static final double ZUG = 0.5;
    public static final int LANGSAM_TICKS = 40;

    public Moorschlinger(final EntityType<? extends Moorschlinger> type, final Level level)
    {
        super(type, level);
        xpReward = 8;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 26).add(Attributes.MOVEMENT_SPEED, 1.2)
                .add(Attributes.ATTACK_DAMAGE, 5).add(Attributes.ARMOR, 1).add(Attributes.FOLLOW_RANGE, 12);
    }

    @Override
    protected boolean istBeute(final LivingEntity e)
    {
        return beute(e) || e instanceof Moorgaenger m && m.isAlive() && m.isInWater();
    }

    @Override
    public boolean doHurtTarget(final Entity ziel)
    {
        final boolean getroffen = super.doHurtTarget(ziel);
        if (getroffen && ziel instanceof LivingEntity l && l.isInWater())
        {
            final Vec3 v = l.getDeltaMovement();
            l.setDeltaMovement(v.x * 0.3, -ZUG, v.z * 0.3);
            l.hurtMarked = true;
            l.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, LANGSAM_TICKS, 1), this);
        }
        return getroffen;
    }
}
