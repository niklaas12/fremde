package fantasyserver.fremde.client;

import fantasyserver.fremde.bestiarium.BestiariumDaten;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

/**
 * Oeffnet das Bestiarium, sobald der Server den Inhalt geschickt hat. Eigene Klasse, damit der Server keine
 * Client-Klassen laedt.
 */
public final class BestiariumOeffner
{
    private BestiariumOeffner()
    {
    }

    public static void oeffne(final BestiariumDaten daten)
    {
        final Minecraft mc = Minecraft.getInstance();
        mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1f));
        mc.setScreen(new BestiariumScreen(daten));
    }
}
