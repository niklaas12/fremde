package fantasyserver.fremde.ausruestung;

import fantasyserver.fremde.inhalt.FremdeEffekte;
import fantasyserver.fremde.inhalt.Fuerstenschatz;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.VanillaGameEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Wirkungen der Ausruestung, die ueber Attribute hinausgehen (docs/fremde/07-ausruestung.md).
 */
public final class AusruestungEreignisse
{
    /** Weniger Geschossschaden je Plattenteil. */
    public static final float PLATTEN_GESCHOSS = 0.08f;
    /** Weniger Geschossschaden durch den Uralten Harnisch. */
    public static final float URALT_GESCHOSS = 0.2f;
    /** Weniger Feuerschaden je Glutfellteil. */
    public static final float GLUTFELL_FEUER = 0.15f;
    public static final float SALAMANDER_FEUER = 0.25f;
    /** Weniger Feuer- und Geschossschaden je Drachenschuppenteil. */
    public static final float DRACHEN_FEUER = 0.2f;
    public static final float DRACHEN_GESCHOSS = 0.1f;
    /** Je Teil der Elementruestungen weniger Schaden: Erde durch Explosionen, Luft durch Stuerze, Licht und Dunkelheit durch Magie. */
    public static final float ERDE_EXPLOSION = 0.15f;
    public static final float LUFT_STURZ = 0.2f;
    public static final float LICHT_MAGIE = 0.15f;
    public static final float DUNKEL_MAGIE = 0.05f;
    /** Je Schattendrachenteil bemerken Monster den Traeger aus kuerzerer Entfernung. */
    public static final double DUNKEL_TARNUNG = 0.1;
    /** Schaden am Angreifer je Dornenteil. */
    public static final float DORNEN_SCHADEN = 0.5f;
    /** Je Wandlerteil bemerken Monster den Traeger aus kuerzerer Entfernung. */
    public static final double WANDLER_TARNUNG = 0.12;
    /** Unterkuehlung durch Frostklinge und Frostbogen. */
    public static final int FROST_DAUER = 80;
    private static final int NACHTSICHT = 300;
    private static boolean kuerzt;

    private AusruestungEreignisse()
    {
    }

    /** Kaelteschutz von 0 bis 1: So viel kuerzer dauert eine Unterkuehlung, ab 1 wirkt sie gar nicht. */
    public static float kaelteschutz(final LivingEntity wer)
    {
        if (wer.hasEffect(FremdeEffekte.KAELTESCHUTZ))
        {
            return 1f;
        }
        return Math.min(1f, Ruestung.teile(wer, Satz.MOOSFELL) * 0.1f + Ruestung.teile(wer, Satz.BAERENFELL) * 0.2f
                + Ruestung.teile(wer, Satz.FIRNPELZ) * 0.25f);
    }

    static void register(final IEventBus bus)
    {
        bus.addListener(AusruestungEreignisse::onSchaden);
        bus.addListener(AusruestungEreignisse::onGetroffen);
        bus.addListener(EventPriority.LOW, AusruestungEreignisse::onEffekt);
        bus.addListener(AusruestungEreignisse::onSichtbarkeit);
        bus.addListener(AusruestungEreignisse::onVibration);
        bus.addListener(AusruestungEreignisse::onSturz);
        bus.addListener(AusruestungEreignisse::onSpielerTick);
        bus.addListener(Tauschband::onInteract);
        Hornhelm.register(bus);
        Hoellentalismane.register(bus);
        Endschatz.register(bus);
        Suehneglocke.register(bus);
        bus.addListener(Krustenschild::onBlock);
        bus.addListener(AusruestungEreignisse::onRueckstoss);
        bus.addListener(Kettenleine::onInteract);
        bus.addListener(Kettenleine::onTick);
        bus.addListener(Kettenleine::onLeine);
        bus.addListener(Wurzelpfeife::onServerTick);
        bus.addListener(Wurzelpfeife::onZiel);
        bus.addListener((net.neoforged.neoforge.event.server.ServerStoppedEvent e) -> Wurzelpfeife.zuruecksetzen());
        bus.addListener(Lederschwingen::onRakete);
        bus.addListener((net.neoforged.neoforge.event.server.ServerStoppedEvent e) -> Rettungsanker.zuruecksetzen());
        bus.addListener((net.neoforged.neoforge.event.server.ServerStoppedEvent e) -> Spuerzahn.zuruecksetzen());
        bus.addListener((net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent e) -> Rettungsanker.vergiss(e.getEntity().getUUID()));
        bus.addListener((ItemTooltipEvent e) -> {
            final Component hinweis = Ausruestung.hinweis(e.getItemStack().getItem());
            if (hinweis != null)
            {
                e.getToolTip().add(Math.min(1, e.getToolTip().size()), hinweis.copy().withStyle(ChatFormatting.GRAY));
            }
            if (e.getItemStack().getItem() instanceof Ruestung r)
            {
                e.getToolTip().addAll(Math.min(2, e.getToolTip().size()), Schutzanzeige.zeilen(r.satz(), e.getEntity()));
            }
        });
    }

    /** Saeulenherz: Wer damit am Boden schleicht, wird nicht zurueckgestossen. */
    private static void onRueckstoss(final net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent e)
    {
        if (e.getEntity() instanceof Player p && p.isShiftKeyDown() && p.onGround() && fantasyserver.fremde.inhalt.Fuerstenschatz.traegt(p, Ausruestung.SAEULENHERZ.get()))
        {
            e.setCanceled(true);
        }
    }

    private static void onSchaden(final LivingIncomingDamageEvent e)
    {
        final LivingEntity opfer = e.getEntity();
        final DamageSource quelle = e.getSource();
        if (opfer.level().isClientSide())
        {
            return;
        }
        if (opfer.hasEffect(FremdeEffekte.HITZESCHUTZ)
                && (quelle.is(DamageTypes.HOT_FLOOR) || quelle.is(DamageTypes.CAMPFIRE) || quelle.is(DamageTypes.ON_FIRE))
                || opfer.hasEffect(FremdeEffekte.KAELTESCHUTZ) && quelle.is(DamageTypes.FREEZE))
        {
            e.setCanceled(true);
            return;
        }
        // Salamanderstiefel und Aschentreter: Magma und Lagerfeuer unter den Sohlen
        if ((quelle.is(DamageTypes.HOT_FLOOR) || quelle.is(DamageTypes.CAMPFIRE)) && Ruestung.teile(opfer, Satz.SALAMANDER) + Ruestung.teile(opfer, Satz.ASCHE) > 0)
        {
            e.setCanceled(true);
            return;
        }
        float anteil = 1f;
        if (quelle.is(DamageTypeTags.IS_PROJECTILE))
        {
            anteil -= Ruestung.teile(opfer, Satz.PLATTEN) * PLATTEN_GESCHOSS + Ruestung.teile(opfer, Satz.URALT) * URALT_GESCHOSS
                    + Satz.ECHTE_DRACHEN.stream().mapToInt(s -> Ruestung.teile(opfer, s)).sum() * DRACHEN_GESCHOSS;
        }
        if (quelle.is(DamageTypeTags.IS_FIRE))
        {
            anteil -= Ruestung.teile(opfer, Satz.GLUTFELL) * GLUTFELL_FEUER + Ruestung.teile(opfer, Satz.SALAMANDER) * SALAMANDER_FEUER
                    + Ruestung.teile(opfer, Satz.DRACHEN) * DRACHEN_FEUER;
        }
        if (quelle.is(DamageTypeTags.IS_EXPLOSION))
        {
            anteil -= Ruestung.teile(opfer, Satz.ERDDRACHEN) * ERDE_EXPLOSION;
        }
        if (quelle.is(DamageTypeTags.IS_FALL))
        {
            anteil -= Ruestung.teile(opfer, Satz.LUFTDRACHEN) * LUFT_STURZ;
        }
        if (quelle.is(DamageTypeTags.WITCH_RESISTANT_TO))
        {
            anteil -= Ruestung.teile(opfer, Satz.LICHTDRACHEN) * LICHT_MAGIE + Ruestung.teile(opfer, Satz.SCHATTENDRACHEN) * DUNKEL_MAGIE;
        }
        if (anteil < 1f)
        {
            e.setAmount(e.getAmount() * Math.max(0, anteil));
        }
    }

    private static void onGetroffen(final LivingDamageEvent.Post e)
    {
        final LivingEntity opfer = e.getEntity();
        final DamageSource quelle = e.getSource();
        if (opfer.level().isClientSide())
        {
            return;
        }
        // Frostklinge (Nahkampf) und Frostbogen (Pfeil) nennen sich beide als Waffe der Schadensquelle
        final ItemStack waffe = quelle.getWeaponItem();
        if (waffe != null && opfer.isAlive() && opfer.canFreeze() && (waffe.is(Ausruestung.FROSTKLINGE.get()) && quelle.isDirect()
                || waffe.is(Ausruestung.FROSTBOGEN.get()) && quelle.is(DamageTypeTags.IS_PROJECTILE)))
        {
            opfer.addEffect(new MobEffectInstance(FremdeEffekte.UNTERKUEHLUNG, FROST_DAUER), quelle.getEntity());
        }
        final int dornen = Ruestung.teile(opfer, Satz.DORNEN);
        if (dornen > 0 && quelle.isDirect() && quelle.getEntity() instanceof LivingEntity angreifer && angreifer != opfer && !quelle.is(DamageTypes.THORNS))
        {
            angreifer.hurt(opfer.damageSources().thorns(opfer), dornen * DORNEN_SCHADEN);
        }
    }

    private static void onEffekt(final MobEffectEvent.Applicable e)
    {
        final MobEffectInstance effekt = e.getEffectInstance();
        if (kuerzt || effekt == null || !effekt.is(FremdeEffekte.UNTERKUEHLUNG) || e.getResult() == MobEffectEvent.Applicable.Result.DO_NOT_APPLY
                || e.getEntity().level().isClientSide())
        {
            return;
        }
        final float schutz = kaelteschutz(e.getEntity());
        if (schutz <= 0)
        {
            return;
        }
        e.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
        final int dauer = effekt.isInfiniteDuration() ? effekt.getDuration() : Math.round(effekt.getDuration() * (1 - schutz));
        if (schutz < 1f && dauer != 0)
        {
            kuerzt = true;
            try
            {
                e.getEntity().addEffect(new MobEffectInstance(FremdeEffekte.UNTERKUEHLUNG, dauer, effekt.getAmplifier(), effekt.isAmbient(),
                        effekt.isVisible(), effekt.showIcon()), e.getEffectSource());
            }
            finally
            {
                kuerzt = false;
            }
        }
    }

    private static void onSichtbarkeit(final LivingEvent.LivingVisibilityEvent e)
    {
        final double tarnung = Ruestung.teile(e.getEntity(), Satz.WANDLER) * WANDLER_TARNUNG + Ruestung.teile(e.getEntity(), Satz.SCHATTENDRACHEN) * DUNKEL_TARNUNG;
        if (tarnung > 0)
        {
            e.modifyVisibility(1 - tarnung);
        }
    }

    private static void onVibration(final VanillaGameEvent e)
    {
        final Holder<GameEvent> was = e.getVanillaEvent();
        if ((was.is(GameEvent.STEP) || was.is(GameEvent.HIT_GROUND)) && e.getCause() instanceof LivingEntity wer
                && wer.getItemBySlot(EquipmentSlot.FEET).is(Ausruestung.LEISE_SOHLEN.get()))
        {
            e.setCanceled(true);
        }
    }

    private static void onSturz(final LivingFallEvent e)
    {
        if (e.getEntity() instanceof Player p && Fuerstenschatz.traegt(p, Ausruestung.STERNENAMULETT.get()))
        {
            e.setDamageMultiplier(0);
        }
    }

    private static void onSpielerTick(final PlayerTickEvent.Post e)
    {
        if (e.getEntity() instanceof net.minecraft.server.level.ServerPlayer s)
        {
            Rettungsanker.tick(s);
            Endschatz.tick(s);
        }
        if (!e.getEntity().level().isClientSide() && e.getEntity().tickCount % 10 == 0)
        {
            wirke(e.getEntity());
            Spuerzahn.spuere(e.getEntity());
            Hoellentalismane.wirke(e.getEntity());
        }
    }

    /** Wirkungen, die nachgehalten werden: Frost abstreifen, Quallenhelm und Mondgeweih-Amulett. */
    public static void wirke(final Player p)
    {
        if (p.getTicksFrozen() > 0 && p.hasEffect(FremdeEffekte.KAELTESCHUTZ))
        {
            p.setTicksFrozen(0);
        }
        if (p.isInWater() && p.getItemBySlot(EquipmentSlot.HEAD).is(Ausruestung.QUALLENHELM.get()))
        {
            p.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, NACHTSICHT, 0, true, false));
            p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, NACHTSICHT, 0, true, false));
        }
        if (p.level().isNight() && p.level().canSeeSky(p.blockPosition().above()) && Fuerstenschatz.traegt(p, Ausruestung.MONDAMULETT.get()))
        {
            p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, NACHTSICHT, 0, true, false));
        }
    }
}
