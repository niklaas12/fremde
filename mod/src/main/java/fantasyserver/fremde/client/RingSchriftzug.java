package fantasyserver.fremde.client;

import com.mojang.blaze3d.systems.RenderSystem;
import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.welt.Welt;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

import java.util.Map;

/**
 * Grosser Schriftzug mitten auf dem Bildschirm, wenn man einen Ring betritt: der Name in der Farbe des Rings mit Verlauf und dunkler
 * Kontur, darunter eine Zierlinie, die sich von der Mitte aus oeffnet, und eine kurze Zeile. Vorschau: werkzeuge/schriftzug.py.
 */
public final class RingSchriftzug
{
    private static final int EIN = 24;
    private static final int STEHT = 64;
    private static final int AUS = 28;
    private static final int GESAMT = EIN + STEHT + AUS;
    /** Je Ring: hell (oben) und satt (unten). Im Nether von Russgrau bis Glutrot, im End von Endstein bis Violett. */
    private static final Map<Welt, int[][]> FARBEN = Map.of(Welt.OBERWELT, new int[][] {{0xF4FFD8, 0x6FB04A}, {0xFFF3C4, 0xD9912E}, {0xDCFFF6, 0x2FA39A}, {0xF1E2FF, 0x8A55D0}, {0xFFE0D2, 0xC02A3A}},
            Welt.NETHER, new int[][] {{0xE8E2DE, 0x8A807C}, {0xF2DCC4, 0xA8765A}, {0xFFE0B0, 0xC8743A}, {0xFFD08A, 0xE0561E}, {0xFFB090, 0xC41E1E}},
            Welt.END, new int[][] {{0xFBF8DC, 0xB8AE74}, {0xF4E8FF, 0xA47CD2}, {0xDDEBF2, 0x6E93AC}, {0xDCCBFF, 0x6A48B8}, {0xF6DCFF, 0x8A3C96}});
    private static final int KONTUR = 0x100C14;
    private static final int BAENDER = 7;

    private static Welt welt = Welt.OBERWELT;
    private static int ring = -1;
    private static int alter;

    private RingSchriftzug()
    {
    }

    public static void zeige(final Welt wo, final int neu)
    {
        welt = wo;
        ring = Mth.clamp(neu, 0, FARBEN.get(welt).length - 1);
        alter = 0;
    }

    @EventBusSubscriber(modid = Fremde.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Anmelden
    {
        private Anmelden()
        {
        }

        @SubscribeEvent
        public static void anzeige(final RegisterGuiLayersEvent event)
        {
            event.registerAbove(VanillaGuiLayers.TITLE, Fremde.id("ring_schriftzug"), RingSchriftzug::zeichne);
        }
    }

    @EventBusSubscriber(modid = Fremde.MOD_ID, value = Dist.CLIENT)
    public static final class Uhr
    {
        private Uhr()
        {
        }

        @SubscribeEvent
        public static void tick(final ClientTickEvent.Post event)
        {
            if (Minecraft.getInstance().level == null)
            {
                ring = -1;
            }
            else if (ring >= 0 && !Minecraft.getInstance().isPaused() && ++alter >= GESAMT)
            {
                ring = -1;
            }
        }
    }

    private static void zeichne(final GuiGraphics g, final DeltaTracker zeit)
    {
        if (ring < 0 || Minecraft.getInstance().options.hideGui)
        {
            return;
        }
        final float t = alter + zeit.getGameTimeDeltaPartialTick(false);
        final float auf = weich(t / EIN);
        final float sicht = Math.min(weich(t / (EIN * 0.8f)), 1 - weich((t - EIN - STEHT) / AUS));
        final int alpha = Math.round(255 * Mth.clamp(sicht, 0, 1));
        // Fast durchsichtigen Text zeichnet Minecraft deckend
        if (alpha < 8)
        {
            return;
        }
        final Font schrift = Minecraft.getInstance().font;
        final int breit = g.guiWidth();
        final int mitte = breit / 2;
        final int y = g.guiHeight() / 2;
        final String name = I18n.get(welt.ringText(ring));
        final int hell = FARBEN.get(welt)[ring][0];
        final int satt = FARBEN.get(welt)[ring][1];

        RenderSystem.enableBlend();
        // Weicher dunkler Streifen, damit der Name auf Schnee und Himmel lesbar bleibt
        final int dunkel = alpha * 110 / 255 << 24;
        g.fillGradient(0, y - 52, breit, y - 14, 0, dunkel);
        g.fill(0, y - 14, breit, y + 12, dunkel);
        g.fillGradient(0, y + 12, breit, y + 52, dunkel, 0);

        // Name: so gross wie moeglich, hoechstens vierfach. Die Buchstaben ruecken beim Einblenden zusammen
        final float weite = 1.2f + 2.2f * (1 - auf);
        final float natur = laenge(schrift, name, 1.2f);
        final float gross = Math.min(4f, breit * 0.84f / natur);
        final float hoch = 8 * gross;
        final float oben = y - hoch + 2;
        final float links = mitte - laenge(schrift, name, weite) * gross / 2;
        for (int dx = -1; dx <= 1; dx++)
        {
            for (int dy = -1; dy <= 1; dy++)
            {
                if (dx != 0 || dy != 0)
                {
                    name(g, schrift, name, links + dx * 1.5f, oben + dy * 1.5f, gross, weite, alpha * 3 / 5 << 24 | KONTUR);
                }
            }
        }
        // Verlauf von oben nach unten: derselbe Name in schmalen Streifen
        for (int i = 0; i < BAENDER; i++)
        {
            final int von = Math.round(oben + gross * i);
            final int bis = i == BAENDER - 1 ? Math.round(oben + gross * 10) : Math.round(oben + gross * (i + 1));
            g.enableScissor(0, von, breit, bis);
            name(g, schrift, name, links, oben, gross, weite, alpha << 24 | mische(hell, satt, i / (float) (BAENDER - 1)));
            g.disableScissor();
        }

        // Zierlinie: oeffnet sich von der Raute in der Mitte aus und laeuft an den Enden aus
        final int halb = Math.round(Math.min(breit * 0.4f, natur * gross * 0.5f + 16) * auf);
        final int linie = y + 9;
        for (int x = 7; x < halb; x++)
        {
            final int a = Math.round(alpha * (1 - x / (float) halb));
            g.fill(mitte + x, linie, mitte + x + 1, linie + 1, a << 24 | hell);
            g.fill(mitte - x, linie, mitte - x + 1, linie + 1, a << 24 | hell);
        }
        for (int i = 0; i <= 3; i++)
        {
            g.fill(mitte - 3 + i, linie - i, mitte + 4 - i, linie + 1 + i, alpha << 24 | (i == 3 ? hell : satt));
        }
        final int punkt = alpha << 24 | satt;
        g.fill(mitte + 6, linie, mitte + 7, linie + 1, punkt);
        g.fill(mitte - 6, linie, mitte - 5, linie + 1, punkt);

        // Kurze Zeile darunter, etwas spaeter
        final int spaet = Math.round(alpha * weich((t - EIN * 0.6f) / EIN));
        if (spaet >= 8)
        {
            final String zeile = I18n.get(welt.ringText(ring) + ".zeile");
            g.drawString(schrift, zeile, mitte - schrift.width(zeile) / 2, y + 20, spaet << 24 | hell, true);
        }
        RenderSystem.disableBlend();
    }

    private static void name(final GuiGraphics g, final Font schrift, final String text, final float x, final float y, final float gross, final float weite, final int farbe)
    {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(gross, gross, 1);
        float stelle = 0;
        for (final int zeichen : text.codePoints().toArray())
        {
            final String z = Character.toString(zeichen);
            g.drawString(schrift, z, stelle, 0f, farbe, false);
            stelle += schrift.width(z) + weite;
        }
        g.pose().popPose();
    }

    private static float laenge(final Font schrift, final String text, final float weite)
    {
        return text.codePoints().mapToObj(Character::toString).mapToInt(schrift::width).sum() + weite * (text.length() - 1);
    }

    private static float weich(final float x)
    {
        final float k = Mth.clamp(x, 0, 1);
        return k * k * (3 - 2 * k);
    }

    private static int mische(final int a, final int b, final float k)
    {
        return Mth.lerpInt(k, a >> 16 & 255, b >> 16 & 255) << 16 | Mth.lerpInt(k, a >> 8 & 255, b >> 8 & 255) << 8 | Mth.lerpInt(k, a & 255, b & 255);
    }
}
