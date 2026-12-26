package fantasyserver.fremde.client;

import com.mojang.blaze3d.platform.InputConstants;
import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.drache.Drachenbefehl;
import fantasyserver.fremde.drache.Reitdrache;
import fantasyserver.fremde.entity.Verwandter;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderBlockScreenEffectEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.client.settings.IKeyConflictContext;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/**
 * Tasten und Anzeige beim Drachenritt: Biss (linke Maustaste), Odem, Sturzangriff, ein Balken fuer die Ausdauer, ein Hinweis auf die Tasten
 * nach dem Aufsitzen und die weiter entfernte Kamera der Aussenansicht.
 */
public final class Drachenritt
{
    /** Die Tasten gelten nur im Sattel und stoeren sonst keine andere Belegung. */
    private static final IKeyConflictContext IM_SATTEL = new IKeyConflictContext()
    {
        @Override
        public boolean isActive()
        {
            return drache() != null && Minecraft.getInstance().screen == null;
        }

        @Override
        public boolean conflicts(final IKeyConflictContext anderer)
        {
            return this == anderer;
        }
    };
    private static final String GRUPPE = "key.categories.fremde";
    private static final KeyMapping ODEM = new KeyMapping("key.fremde.drachenodem", IM_SATTEL, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, GRUPPE);
    private static final KeyMapping STURZ = new KeyMapping("key.fremde.drachensturz", IM_SATTEL, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, GRUPPE);

    /** Der Hinweis kommt erst, wenn der von Minecraft (Absteigen) verschwunden ist. */
    private static final int HINWEIS_NACH = 70;
    /** Abstand der Aussenkamera: so viel je Block Breite des Drachen. Startwert. */
    private static final float KAMERA_JE_BREITE = 2.6f;
    private static int imSattel;
    private static int bissPause;

    private Drachenritt()
    {
    }

    private static Reitdrache drache()
    {
        final Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.player.getVehicle() instanceof Reitdrache d && d.reiter() == mc.player ? d : null;
    }

    private static void balken(final GuiGraphics g, final DeltaTracker zeit)
    {
        final Reitdrache d = drache();
        if (d == null || Minecraft.getInstance().options.hideGui)
        {
            return;
        }
        final int x = g.guiWidth() / 2 - 40;
        final int y = g.guiHeight() - 72;
        final float a = d.ausdauerAnteil();
        if (a < 0)
        {
            // Der Lindwurm wird nicht muede
            return;
        }
        g.fill(x - 1, y - 1, x + 81, y + 4, 0xA0000000);
        g.fill(x, y, x + Math.round(80 * a), y + 3, a > 0.25f ? 0xFF7EC8E8 : 0xFFE8683C);
        // Punkt daneben: Odem bereit
        g.fill(x + 84, y - 1, x + 89, y + 4, d.bereit() ? 0xFFF0A030 : 0xFF404040);
    }

    @EventBusSubscriber(modid = Fremde.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Anmelden
    {
        private Anmelden()
        {
        }

        @SubscribeEvent
        public static void tasten(final RegisterKeyMappingsEvent event)
        {
            event.register(ODEM);
            event.register(STURZ);
        }

        @SubscribeEvent
        public static void anzeige(final RegisterGuiLayersEvent event)
        {
            event.registerAbove(VanillaGuiLayers.HOTBAR, Fremde.id("drachenritt"), Drachenritt::balken);
        }
    }

    @EventBusSubscriber(modid = Fremde.MOD_ID, value = Dist.CLIENT)
    public static final class Tasten
    {
        private Tasten()
        {
        }

        /** Unter der Erde deckte die Blocktextur sonst das ganze Bild zu. Was man sieht, begrenzt die Blindheit. */
        @SubscribeEvent
        public static void unterDerErde(final RenderBlockScreenEffectEvent event)
        {
            if (event.getOverlayType() == RenderBlockScreenEffectEvent.OverlayType.BLOCK && Verwandter.geborgen(event.getPlayer()))
            {
                event.setCanceled(true);
            }
        }

        /** Aussenansicht: Mit dem ueblichen Abstand saehe man nur den Ruecken des Drachen. */
        @SubscribeEvent
        public static void kamera(final CalculateDetachedCameraDistanceEvent event)
        {
            if (event.getCamera().getEntity() != null && event.getCamera().getEntity().getVehicle() instanceof Reitdrache d && d instanceof Entity e)
            {
                event.setDistance(Math.max(event.getDistance(), 4 + KAMERA_JE_BREITE * e.getBbWidth()));
            }
        }

        /** Im Sattel gehoert die Angriffstaste dem Drachen. Gehalten beisst er weiter. */
        @SubscribeEvent
        public static void angriff(final InputEvent.InteractionKeyMappingTriggered event)
        {
            if (!event.isAttack() || drache() == null)
            {
                return;
            }
            event.setSwingHand(false);
            event.setCanceled(true);
            if (bissPause == 0)
            {
                bissPause = 4;
                PacketDistributor.sendToServer(new Drachenbefehl(Drachenbefehl.Art.BISS));
            }
        }

        @SubscribeEvent
        public static void tick(final ClientTickEvent.Post event)
        {
            bissPause = Math.max(0, bissPause - 1);
            final Reitdrache d = drache();
            imSattel = d == null ? 0 : imSattel + 1;
            if (imSattel == HINWEIS_NACH)
            {
                Minecraft.getInstance().gui.setOverlayMessage(Component.translatable(d.tastenhinweis(), Component.keybind("key.attack"), ODEM.getTranslatedKeyMessage(),
                        STURZ.getTranslatedKeyMessage()), false);
            }
            while (ODEM.consumeClick())
            {
                PacketDistributor.sendToServer(new Drachenbefehl(false));
            }
            while (STURZ.consumeClick())
            {
                PacketDistributor.sendToServer(new Drachenbefehl(true));
            }
        }
    }
}
