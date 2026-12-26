package fantasyserver.fremde.ausruestung;

import fantasyserver.fremde.inhalt.FremdeItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ElytraItem;
import net.minecraft.world.item.FireworkRocketItem;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Gleiter aus der Haut des Schwingdrachen (docs/fremde/12-drachen.md, Abschnitt 11): traegt wie Elytren, aber nur im Gleitflug. Raketen
 * geben ihm keinen Schub. Der Flugbann gilt fuer ihn wie fuer alle Elytren (docs/fremde/06-flugbann.md).
 */
public class Lederschwingen extends ElytraItem
{
    public Lederschwingen(final Properties eigenschaften)
    {
        super(eigenschaften);
    }

    @Override
    public boolean isValidRepairItem(final ItemStack stack, final ItemStack material)
    {
        return material.is(FremdeItems.SCHWINGENLEDER.get());
    }

    /** Eine Rakete in der Hand zuendet nicht, solange er mit den Lederschwingen gleitet. Sie wird auch nicht verbraucht. */
    static void onRakete(final PlayerInteractEvent.RightClickItem e)
    {
        final Player p = e.getEntity();
        if (e.getItemStack().getItem() instanceof FireworkRocketItem && p.isFallFlying() && p.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof Lederschwingen)
        {
            if (!p.level().isClientSide())
            {
                p.displayClientMessage(Component.translatable("item.fremde.lederschwingen.rakete"), true);
            }
            e.setCanceled(true);
            e.setCancellationResult(InteractionResult.FAIL);
        }
    }
}
