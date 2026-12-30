package fantasyserver.fremde.ausruestung;

import fantasyserver.fremde.inhalt.FremdeItems;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;

/** Krustenschild: blockt wie ein Schild. Wer im Nahkampf hineinschlaegt, brennt {@link #BRENNEN} Sekunden. */
public class Krustenschild extends ShieldItem
{
    public static final float BRENNEN = 2;

    public Krustenschild(final Properties eigenschaften)
    {
        super(eigenschaften);
    }

    @Override
    public String getDescriptionId(final ItemStack stack)
    {
        return getDescriptionId();
    }

    @Override
    public boolean isValidRepairItem(final ItemStack stack, final ItemStack mit)
    {
        return mit.is(FremdeItems.SCHLACKENKRUSTE.get()) || super.isValidRepairItem(stack, mit);
    }

    static void onBlock(final LivingShieldBlockEvent e)
    {
        if (e.getBlocked() && !e.getEntity().level().isClientSide() && e.getEntity().getUseItem().getItem() instanceof Krustenschild
                && e.getDamageSource().isDirect() && e.getDamageSource().getEntity() instanceof LivingEntity angreifer)
        {
            angreifer.igniteForSeconds(BRENNEN);
        }
    }
}
