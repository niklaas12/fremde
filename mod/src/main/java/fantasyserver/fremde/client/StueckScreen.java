package fantasyserver.fremde.client;

import fantasyserver.fremde.koenig.StueckLeser;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Das Stueck wie ein gewoehnliches Buch, nur dass es dem Server einmal meldet, wenn der Leser die erste Seite des zweiten
 * Akts aufschlaegt (vorwaerts geblaettert oder ueber einen Seitenlink).
 */
public class StueckScreen extends BookViewScreen
{
    private final int akt2;
    private final int seiten;
    private int seite;
    private boolean gemeldet;

    public StueckScreen(final BookAccess buch, final int akt2)
    {
        super(buch);
        this.akt2 = akt2;
        this.seiten = buch.getPageCount();
    }

    @Override
    public boolean setPage(final int nr)
    {
        final boolean neu = super.setPage(nr);
        seite = Math.max(0, Math.min(nr, seiten - 1));
        pruefe();
        return neu;
    }

    @Override
    protected void pageForward()
    {
        super.pageForward();
        seite = Math.min(seite + 1, seiten - 1);
        pruefe();
    }

    @Override
    protected void pageBack()
    {
        super.pageBack();
        seite = Math.max(seite - 1, 0);
    }

    private void pruefe()
    {
        if (!gemeldet && seite >= akt2 && akt2 < seiten)
        {
            gemeldet = true;
            PacketDistributor.sendToServer(StueckLeser.ZweiterAkt.EINS);
        }
    }
}
