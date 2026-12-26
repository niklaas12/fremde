package fantasyserver.fremde.client;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.KoenigInGelb;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;

import java.util.Comparator;

/**
 * Wie die Welt aussieht, solange der Koenig in Gelb auf der Buehne steht (docs/fremde/08-aberrationen-und-jenseitige.md, Abschnitt 5.6): gelber
 * Nebel, der von Szene zu Szene enger wird und in Karkosa schwarz ist, eine Buehne, die sich neigt, und Stille. Geht er, wird es wieder hell.
 * Die Neigung folgt der Einstellung "Verzerrungseffekte". Startwerte.
 */
@EventBusSubscriber(modid = Fremde.MOD_ID, value = Dist.CLIENT)
public final class KoenigSicht
{
    /** Sichtweite, Neigung in Grad und Nebelfarbe je Szene. */
    private static final float[] WEITE = {56, 40, 26};
    private static final float[] NEIGUNG = {0, 3, 8};
    private static final float[][] FARBE = {{0.72f, 0.62f, 0.24f}, {0.60f, 0.48f, 0.12f}, {0.05f, 0.04f, 0.02f}};
    private static final float ANGLEICHEN = 0.04f;
    private static float dichte;
    private static float weite = WEITE[0];
    private static float neigung;
    private static final float[] farbe = FARBE[0].clone();
    private static int szene;
    private static int takt;

    private KoenigSicht()
    {
    }

    @SubscribeEvent
    public static void tick(final ClientTickEvent.Post event)
    {
        final Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null)
        {
            dichte = 0;
            szene = 0;
            return;
        }
        if (mc.isPaused())
        {
            return;
        }
        takt++;
        if (takt % 5 == 0)
        {
            szene = mc.level.getEntitiesOfClass(KoenigInGelb.class, mc.player.getBoundingBox().inflate(KoenigInGelb.BUEHNE), k -> !k.geht()).stream()
                    .min(Comparator.comparingDouble(mc.player::distanceToSqr)).map(KoenigInGelb::szene).orElse(0);
        }
        dichte += ((szene > 0 ? 1 : 0) - dichte) * ANGLEICHEN;
        if (szene > 0)
        {
            final int i = szene - 1;
            weite += (WEITE[i] - weite) * ANGLEICHEN;
            for (int k = 0; k < 3; k++)
            {
                farbe[k] += (FARBE[i][k] - farbe[k]) * ANGLEICHEN;
            }
        }
        neigung += ((szene > 0 ? NEIGUNG[szene - 1] : 0) - neigung) * ANGLEICHEN;
    }

    @SubscribeEvent(priority = EventPriority.LOW, receiveCanceled = true)
    public static void nebel(final ViewportEvent.RenderFog event)
    {
        if (dichte < 0.02f || event.getMode() != FogRenderer.FogMode.FOG_TERRAIN)
        {
            return;
        }
        final float fern = Mth.lerp(dichte, event.getFarPlaneDistance(), Math.min(event.getFarPlaneDistance(), weite));
        event.setFarPlaneDistance(fern);
        event.setNearPlaneDistance(Math.min(event.getNearPlaneDistance(), fern * 0.25f));
        event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void farbe(final ViewportEvent.ComputeFogColor event)
    {
        if (dichte < 0.02f)
        {
            return;
        }
        event.setRed(Mth.lerp(dichte, event.getRed(), farbe[0]));
        event.setGreen(Mth.lerp(dichte, event.getGreen(), farbe[1]));
        event.setBlue(Mth.lerp(dichte, event.getBlue(), farbe[2]));
    }

    /** Die Buehne neigt sich, langsam und ohne Takt, den man mitzaehlen koennte. */
    @SubscribeEvent
    public static void kamera(final ViewportEvent.ComputeCameraAngles event)
    {
        final float staerke = neigung * Minecraft.getInstance().options.screenEffectScale().get().floatValue();
        if (staerke > 0.05f)
        {
            final double t = (takt + event.getPartialTick()) * 0.05;
            event.setRoll(event.getRoll() + staerke * (float) (Math.sin(t * 0.37) * 0.7 + Math.sin(t * 0.83 + 1.3) * 0.3));
        }
    }

    /** Von der Welt ist nichts mehr zu hoeren: keine Musik, kein Wetter, in Karkosa auch keine Schritte und kein Vieh. */
    @SubscribeEvent
    public static void stille(final PlaySoundEvent event)
    {
        if (szene == 0 || event.getSound() == null)
        {
            return;
        }
        final SoundSource art = event.getSound().getSource();
        if (art == SoundSource.MUSIC || art == SoundSource.WEATHER || szene == 3 && (art == SoundSource.BLOCKS || art == SoundSource.NEUTRAL || art == SoundSource.PLAYERS))
        {
            event.setSound(null);
        }
    }
}
