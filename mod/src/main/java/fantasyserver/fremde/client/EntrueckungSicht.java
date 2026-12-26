package fantasyserver.fremde.client;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.inhalt.FremdeEffekte;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ViewportEvent;

/**
 * Entrueckung ab Stufe II: Fernes verschwimmt in gelblichem Nebel (docs/fremde/08-aberrationen-und-jenseitige.md, Abschnitt 3).
 */
@EventBusSubscriber(modid = Fremde.MOD_ID, value = Dist.CLIENT)
public final class EntrueckungSicht
{
    /** Sichtweite des Nebels bei Stufe II und III, in Bloecken. */
    public static final float WEITE_II = 56f;
    public static final float WEITE_III = 32f;

    private EntrueckungSicht()
    {
    }

    private static int stufe()
    {
        final var p = Minecraft.getInstance().player;
        final MobEffectInstance e = p == null ? null : p.getEffect(FremdeEffekte.ENTRUECKUNG);
        return e == null ? 0 : e.getAmplifier() + 1;
    }

    @SubscribeEvent
    public static void nebel(final ViewportEvent.RenderFog event)
    {
        final int stufe = stufe();
        if (stufe < 2 || event.getMode() != FogRenderer.FogMode.FOG_TERRAIN)
        {
            return;
        }
        final float weite = Math.min(event.getFarPlaneDistance(), stufe >= 3 ? WEITE_III : WEITE_II);
        event.setFarPlaneDistance(weite);
        event.setNearPlaneDistance(Math.min(event.getNearPlaneDistance(), weite * 0.3f));
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void farbe(final ViewportEvent.ComputeFogColor event)
    {
        final int stufe = stufe();
        if (stufe < 2)
        {
            return;
        }
        final float anteil = stufe >= 3 ? 0.45f : 0.3f;
        event.setRed(event.getRed() * (1 - anteil) + 0.78f * anteil);
        event.setGreen(event.getGreen() * (1 - anteil) + 0.70f * anteil);
        event.setBlue(event.getBlue() * (1 - anteil) + 0.36f * anteil);
    }
}
