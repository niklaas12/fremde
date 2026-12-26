package fantasyserver.fremde.ausruestung;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;

/**
 * Dolch aus dem Stachel des Schwingdrachen (docs/fremde/12-drachen.md, Abschnitt 11): schnell, kurz, und jeder Treffer vergiftet.
 */
public class Stacheldolch extends SwordItem
{
    public static final int GIFT = 80;

    public Stacheldolch(final Tier stufe, final Properties eigenschaften)
    {
        super(stufe, eigenschaften.attributes(SwordItem.createAttributes(stufe, 2, -1.8f)));
    }

    @Override
    public boolean hurtEnemy(final ItemStack stack, final LivingEntity ziel, final LivingEntity angreifer)
    {
        if (!ziel.level().isClientSide() && ziel.isAlive())
        {
            // Laeuft das Gift schon, erneuert jeder Treffer nur die Dauer
            ziel.addEffect(new MobEffectInstance(MobEffects.POISON, GIFT), angreifer);
        }
        return super.hurtEnemy(stack, ziel, angreifer);
    }
}
