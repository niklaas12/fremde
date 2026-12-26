package fantasyserver.fremde.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

/**
 * Moorlaeufer (Laufvoegel, Sumpf, docs/fremde/02-wesen.md). Eine Schnepfe, scheu wie der Strandlaeufer: Wer nicht schleicht,
 * scheucht die ganze Gruppe auf. Startwerte.
 */
public class Moorlaeufer extends Strandlaeufer
{
    public Moorlaeufer(final EntityType<? extends Moorlaeufer> type, final Level level)
    {
        super(type, level);
        xpReward = 1;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 6).add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.ATTACK_DAMAGE, 0).add(Attributes.FOLLOW_RANGE, 16);
    }
}
