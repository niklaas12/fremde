package fantasyserver.fremde.ausruestung;

import fantasyserver.fremde.Fremde;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;

/**
 * Speer aus dem Zahn des Lindwurms (docs/fremde/12-drachen.md, Abschnitt 11): {@link #REICHWEITE} Block mehr Reichweite, und wie eine
 * Harpune {@link #IM_WASSER} Schaden mehr gegen alles, was im Wasser ist.
 */
public class Wurmzahnspeer extends SwordItem
{
    public static final double REICHWEITE = 1.0;
    public static final float IM_WASSER = 4f;

    public Wurmzahnspeer(final Tier stufe, final Properties eigenschaften)
    {
        super(stufe, eigenschaften.attributes(SwordItem.createAttributes(stufe, 4, -2.8f).withModifierAdded(Attributes.ENTITY_INTERACTION_RANGE,
                new AttributeModifier(Fremde.id("wurmzahnspeer_reichweite"), REICHWEITE, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)));
    }

    @Override
    public float getAttackDamageBonus(final Entity ziel, final float schaden, final DamageSource quelle)
    {
        return super.getAttackDamageBonus(ziel, schaden, quelle) + (ziel.isInWater() ? IM_WASSER : 0f);
    }
}
