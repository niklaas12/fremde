package fantasyserver.fremde.drache;

import fantasyserver.fremde.entity.Jungdrache;
import fantasyserver.fremde.inhalt.FremdeEffekte;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;

import java.util.List;

/** Was der Drache seinem Reiter gibt, nur im Sattel (docs/fremde/13-echte-drachen.md, Abschnitt 6). Feuer: kein Feuerschaden. Erde: kein Rueckstoss.
 * Wasser: Atmen und klare Sicht unter Wasser. Luft: doppelte Ausdauer (steckt in {@link Jungdrache#ausdauerMax}).
 * Licht: Nachtsicht, schaedliche Effekte enden doppelt so schnell. Dunkelheit: Monster bemerken den Reiter erst auf halbe Entfernung. */
public final class Drachengabe
{
    private Drachengabe()
    {
    }

    public static void register(final IEventBus bus)
    {
        bus.addListener(Drachengabe::onSicht);
        bus.addListener((net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent e) -> {
            // Mit dem Wyrm unter der Erde: Dort erstickt der Reiter nicht, und niemand erreicht ihn
            if (fantasyserver.fremde.entity.Verwandter.geborgen(e.getEntity()) && !e.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY))
            {
                e.setCanceled(true);
            }
        });
        bus.addListener((LivingKnockBackEvent e) -> {
            if (e.getEntity() instanceof Player p && reitet(p, Drachenelement.ERDE))
            {
                e.setCanceled(true);
            }
        });
    }

    /** Monster sehen den Reiter eines Schattendrachen erst aus halber Entfernung. */
    private static void onSicht(final LivingEvent.LivingVisibilityEvent e)
    {
        if (e.getEntity() instanceof Player p && reitet(p, Drachenelement.DUNKELHEIT)
                || e.getEntity() instanceof Jungdrache d && d.element() == Drachenelement.DUNKELHEIT && d.getControllingPassenger() instanceof Player)
        {
            e.modifyVisibility(0.5);
        }
    }

    /** Nimmt schaedlichen Effekten so viele Ticks. Dauerhafte und der Flugbann bleiben. @return Anzahl der verkuerzten */
    public static int verkuerze(final LivingEntity e, final int ticks)
    {
        final List<MobEffectInstance> betroffen = e.getActiveEffects().stream().filter(w -> w.getEffect().value().getCategory() == MobEffectCategory.HARMFUL
                && !w.isInfiniteDuration() && !w.is(FremdeEffekte.FLUGBANN)).toList();
        for (final MobEffectInstance w : betroffen)
        {
            e.removeEffect(w.getEffect());
            if (w.getDuration() > ticks)
            {
                e.addEffect(new MobEffectInstance(w.getEffect(), w.getDuration() - ticks, w.getAmplifier(), w.isAmbient(), w.isVisible(), w.showIcon()));
            }
        }
        return betroffen.size();
    }

    public static boolean reitet(final Player p, final Drachenelement element)
    {
        return p.getVehicle() instanceof Jungdrache d && d.element() == element && d.getControllingPassenger() == p;
    }

    /** Alle 20 Ticks aus dem Drachen. */
    public static void auffrischen(final Player p)
    {
        if (reitet(p, Drachenelement.FEUER))
        {
            p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 60, 0, true, false, true));
            p.clearFire();
        }
        else if (reitet(p, Drachenelement.WASSER))
        {
            p.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 60, 0, true, false, true));
            if (p.isUnderWater())
            {
                // Unter 10 Sekunden Rest flackert die Nachtsicht
                p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, true, false, true));
            }
        }
        else if (reitet(p, Drachenelement.LICHT))
        {
            p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, true, false, true));
            verkuerze(p, 20);
        }
    }
}
