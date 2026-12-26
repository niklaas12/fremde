package fantasyserver.fremde.entity;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

/**
 * Brutling des Brutsacks: schwach, aber zahlreich. Vergeht, wenn der Sack faellt
 * (docs/fremde/08-aberrationen-und-jenseitige.md, Abschnitt 4).
 */
public class Brutling extends Abkoemmling
{
    public Brutling(final EntityType<? extends Brutling> type, final Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return net.minecraft.world.entity.PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 2).add(Attributes.MOVEMENT_SPEED, 0.32)
                .add(Attributes.ATTACK_DAMAGE, 3).add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return SoundEvents.SLIME_SQUISH_SMALL;
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return SoundEvents.SLIME_HURT_SMALL;
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return SoundEvents.SLIME_DEATH_SMALL;
    }
}
