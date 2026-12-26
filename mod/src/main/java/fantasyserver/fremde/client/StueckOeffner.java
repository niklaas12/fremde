package fantasyserver.fremde.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.world.InteractionHand;

/** Oeffnet das Stueck als eigene Buchansicht. Eigene Klasse, damit der Server keine Client-Klassen laedt. */
public final class StueckOeffner
{
    private StueckOeffner()
    {
    }

    public static void oeffne(final boolean nebenhand, final int akt2)
    {
        final Minecraft mc = Minecraft.getInstance();
        if (mc.player == null)
        {
            return;
        }
        final BookViewScreen.BookAccess buch = BookViewScreen.BookAccess.fromItem(
                mc.player.getItemInHand(nebenhand ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND));
        if (buch != null)
        {
            mc.setScreen(new StueckScreen(buch, akt2));
        }
    }
}
