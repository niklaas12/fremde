package fantasyserver.fremde.inhalt;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.FremdWesen;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.Potions;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.brewing.RegisterBrewingRecipesEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Effekte und Traenke der seltenen Arten (docs/fremde/03-bestiarium.md, Abschnitt 5).
 * <ul>
 *     <li>Mondsegen (Mondhirsch): Glueck, dazu Nachtsicht beim Segnen. Wesen der Fremde greifen nur an, wenn man sie zuerst angreift.</li>
 *     <li>Tiefensegen (Neumondqualle): Wasseratmung, unter Wasser Nachtsicht. Wesen der Fremde im Wasser greifen nur an, wenn man sie zuerst angreift.</li>
 *     <li>Himmelssegen (Sternenrochen): Himmelsjaeger beachten einen nicht, Bannfelder wirken nicht, Stuerze tun nichts.</li>
 *     <li>Unbemerkt (Trank aus der Nebeldruese): Wesen der Fremde werden nicht auf einen aufmerksam, solange man sie nicht angreift.</li>
 *     <li>Kaelteschutz (Frostessenz) und Hitzeschutz (Flimmerstaub): Traenke, siehe fantasyserver.fremde.ausruestung.</li>
 * </ul>
 */
public final class FremdeEffekte
{
    public static final DeferredRegister<MobEffect> EFFEKTE = DeferredRegister.create(Registries.MOB_EFFECT, Fremde.MOD_ID);
    public static final DeferredRegister<Potion> TRAENKE = DeferredRegister.create(Registries.POTION, Fremde.MOD_ID);

    public static final DeferredHolder<MobEffect, MobEffect> MONDSEGEN = EFFEKTE.register("mondsegen",
            () -> new Effekt(MobEffectCategory.BENEFICIAL, 0xd8e4ff)
                    .addAttributeModifier(Attributes.LUCK, Fremde.id("effect.mondsegen"), 1.0, AttributeModifier.Operation.ADD_VALUE));
    public static final DeferredHolder<MobEffect, MobEffect> TIEFENSEGEN = EFFEKTE.register("tiefensegen", () -> new Tiefensegen());
    public static final DeferredHolder<MobEffect, MobEffect> HIMMELSSEGEN = EFFEKTE.register("himmelssegen",
            () -> new Effekt(MobEffectCategory.BENEFICIAL, 0x2a3a8a));
    public static final DeferredHolder<MobEffect, MobEffect> UNBEMERKT = EFFEKTE.register("unbemerkt",
            () -> new Effekt(MobEffectCategory.BENEFICIAL, 0x9aa89a));

    /**
     * Unterkuehlung (Biss des Frostwolfs, docs/fremde/02-wesen.md): langsamer laufen und abbauen. Gezaehmte Frostwoelfe sind immun.
     */
    public static final DeferredHolder<MobEffect, MobEffect> UNTERKUEHLUNG = EFFEKTE.register("unterkuehlung",
            () -> new Effekt(MobEffectCategory.HARMFUL, 0xa8d8f0)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, Fremde.id("effect.unterkuehlung"), -0.15, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
                    .addAttributeModifier(Attributes.BLOCK_BREAK_SPEED, Fremde.id("effect.unterkuehlung"), -0.3, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));

    /**
     * Benebelt (Bovistpulver, docs/fremde/05-systematik.md): Ein Wesen verliert sein Ziel und nimmt waehrend des Effekts kein neues.
     * Fluchtmittel fuer Bauende, die nicht kaempfen wollen. Wirkt nur auf Mobs, nicht auf Spieler.
     */
    public static final DeferredHolder<MobEffect, MobEffect> BENEBELT = EFFEKTE.register("benebelt", () -> new Benebelt());

    /**
     * Flugbann (Himmelsjaeger, docs/fremde/06-flugbann.md): schaltet das Attribut {@code neoforge:creative_flight} ab
     * (Apotheosis) und beendet jeden Tick den Flug (NeoOrigins setzt die Flugfaehigkeit direkt), mit {@code flugbann.gleitflug}
     * auch Elytra und Engelsfluegel.
     */
    public static final DeferredHolder<MobEffect, MobEffect> FLUGBANN = EFFEKTE.register("flugbann", () -> new FlugbannEffekt()
            // Abschalten nach der Konvention von BooleanAttribute: -1 mit ADD_MULTIPLIED_TOTAL
            .addAttributeModifier(net.neoforged.neoforge.common.NeoForgeMod.CREATIVE_FLIGHT, Fremde.id("effect.flugbann"), -1.0,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));

    /** Busslast (docs/fremde/15-welle10a-nether.md, Abschnitt 5.5): langsamer und kein Sprinten ({@link Busslast}). */
    public static final DeferredHolder<MobEffect, MobEffect> BUSSLAST = EFFEKTE.register("busslast",
            () -> new Effekt(MobEffectCategory.HARMFUL, 0x4a4454)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, Fremde.id("effect.busslast"), -0.15, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));

    /** Die fuenf Lasten des Suendenbocks, solange ein Spieler sie traegt ({@link fantasyserver.fremde.fuerst.Lasten}). */
    public static final DeferredHolder<MobEffect, MobEffect> LAST_ZORN = last("zorn", 0xe0451f);
    public static final DeferredHolder<MobEffect, MobEffect> LAST_GIER = last("gier", 0xf0b83c);
    public static final DeferredHolder<MobEffect, MobEffect> LAST_TRAEGHEIT = last("traegheit", 0x6ab4e8);
    public static final DeferredHolder<MobEffect, MobEffect> LAST_NEID = last("neid", 0x58d070);
    /** Kein Springen: -1 mit ADD_MULTIPLIED_TOTAL laesst von der Sprungkraft nichts uebrig. */
    public static final DeferredHolder<MobEffect, MobEffect> LAST_HOCHMUT = EFFEKTE.register("last_hochmut",
            () -> new Effekt(MobEffectCategory.HARMFUL, 0xd8d0dc)
                    .addAttributeModifier(Attributes.JUMP_STRENGTH, Fremde.id("effect.last_hochmut"), -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));

    private static DeferredHolder<MobEffect, MobEffect> last(final String name, final int farbe)
    {
        return EFFEKTE.register("last_" + name, () -> new Effekt(MobEffectCategory.HARMFUL, farbe));
    }

    /** Kaelteschutz: keine Unterkuehlung, kein Erfrieren (Trank aus Frostessenz). */
    public static final DeferredHolder<MobEffect, MobEffect> KAELTESCHUTZ = EFFEKTE.register("kaelteschutz",
            () -> new Effekt(MobEffectCategory.BENEFICIAL, 0x9ad4f4));
    /**
     * Hitzeschutz: kein Hitzschlag (Ecliptic Seasons, per Tag), heisser Boden, Lagerfeuer und Nachbrennen schaden nicht. Feuer und
     * Lava selbst schon (Trank aus Flimmerstaub).
     */
    public static final DeferredHolder<MobEffect, MobEffect> HITZESCHUTZ = EFFEKTE.register("hitzeschutz",
            () -> new Effekt(MobEffectCategory.BENEFICIAL, 0xf4c87a));
    public static final DeferredHolder<Potion, Potion> KAELTESCHUTZ_TRANK = TRAENKE.register("kaelteschutz",
            () -> new Potion("fremde_kaelteschutz", new MobEffectInstance(KAELTESCHUTZ, 3600)));
    public static final DeferredHolder<Potion, Potion> KAELTESCHUTZ_LANG = TRAENKE.register("langer_kaelteschutz",
            () -> new Potion("fremde_kaelteschutz", new MobEffectInstance(KAELTESCHUTZ, 9600)));
    public static final DeferredHolder<Potion, Potion> HITZESCHUTZ_TRANK = TRAENKE.register("hitzeschutz",
            () -> new Potion("fremde_hitzeschutz", new MobEffectInstance(HITZESCHUTZ, 3600)));
    public static final DeferredHolder<Potion, Potion> HITZESCHUTZ_LANG = TRAENKE.register("langer_hitzeschutz",
            () -> new Potion("fremde_hitzeschutz", new MobEffectInstance(HITZESCHUTZ, 9600)));

    /** Genuegsamkeit: Hunger waechst halb so schnell (Trank aus Zehrfaser). */
    /** Entrueckung, der Effekt der Jenseitigen (08, Abschnitt 3). Milch hilft nicht. */
    public static final DeferredHolder<MobEffect, MobEffect> ENTRUECKUNG = EFFEKTE.register("entrueckung", () -> new Entrueckung());
    /**
     * Gelber Rausch (Gelber Absinth, docs/fremde/11-kompatibilitaet.md): wirkt wie das getragene Gelbe Zeichen, samt seinem Preis.
     * Siehe {@link fantasyserver.fremde.koenig.Koenig#zeichen}.
     */
    public static final DeferredHolder<MobEffect, MobEffect> GELBER_RAUSCH = EFFEKTE.register("gelber_rausch",
            () -> new Effekt(MobEffectCategory.NEUTRAL, 0xe0c83c));
    public static final DeferredHolder<MobEffect, MobEffect> GENUEGSAMKEIT = EFFEKTE.register("genuegsamkeit", () -> new Genuegsamkeit());
    /** Verlegt, der Zorn der Schratzeln (10-kryptiden.md, Abschnitt 3.2). */
    public static final DeferredHolder<MobEffect, MobEffect> VERLEGT = EFFEKTE.register("verlegt", () -> new Verlegt());
    /** Giftfest (Theriak aus der Tatzelwurmschuppe, 10-kryptiden.md, Abschnitt 6.4): heilt Gift und haelt neues ab. */
    public static final DeferredHolder<MobEffect, MobEffect> GIFTFEST = EFFEKTE.register("giftfest", () -> new Giftfest());
    /** Drachenblut (12-drachen.md, Abschnitt 12): Voegel zeigen auf Verstecke, Treffer von hinten wiegen schwerer ({@link fantasyserver.fremde.drache.Drachenblut}). */
    public static final DeferredHolder<MobEffect, MobEffect> DRACHENBLUT = EFFEKTE.register("drachenblut",
            () -> new Effekt(MobEffectCategory.BENEFICIAL, 0xa81c1c));
    /** Bruechig (Odem des Erddrachen, 13-echte-drachen.md, Abschnitt 4): ein Viertel weniger Ruestung. */
    public static final DeferredHolder<MobEffect, MobEffect> BRUECHIG = EFFEKTE.register("bruechig",
            () -> new Effekt(MobEffectCategory.HARMFUL, 0x8a7a5e)
                    .addAttributeModifier(Attributes.ARMOR, Fremde.id("effect.bruechig"), -0.25, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    public static final DeferredHolder<Potion, Potion> THERIAK = TRAENKE.register("theriak",
            () -> new Potion("fremde_theriak", new MobEffectInstance(GIFTFEST, 3600)));
    public static final DeferredHolder<Potion, Potion> THERIAK_LANG = TRAENKE.register("langer_theriak",
            () -> new Potion("fremde_theriak", new MobEffectInstance(GIFTFEST, 9600)));
    /** Trank der Fuelle (Brutdruese): Absorption II, 3 Minuten. */
    public static final DeferredHolder<Potion, Potion> FUELLE_TRANK = TRAENKE.register("fuelle",
            () -> new Potion("fremde_fuelle", new MobEffectInstance(net.minecraft.world.effect.MobEffects.ABSORPTION, 3600, 1)));
    /** Trank der Genuegsamkeit (Zehrfaser): 10 Minuten. */
    public static final DeferredHolder<Potion, Potion> GENUEGSAMKEIT_TRANK = TRAENKE.register("genuegsamkeit",
            () -> new Potion("fremde_genuegsamkeit", new MobEffectInstance(GENUEGSAMKEIT, 12000)));

    public static final DeferredHolder<Potion, Potion> UNBEMERKT_TRANK = TRAENKE.register("unbemerkt",
            () -> new Potion("unbemerkt", new MobEffectInstance(UNBEMERKT, 3600)));
    public static final DeferredHolder<Potion, Potion> UNBEMERKT_LANG = TRAENKE.register("lange_unbemerkt",
            () -> new Potion("unbemerkt", new MobEffectInstance(UNBEMERKT, 9600)));

    /** Ein Spieltag Mondsegen. */
    public static final int MONDSEGEN_DAUER = 24_000;
    /** Ein Spieltag Himmelssegen (Sternenrochen). */
    public static final int HIMMELSSEGEN_DAUER = 24_000;

    private FremdeEffekte()
    {
    }

    private static final class Benebelt extends MobEffect
    {
        Benebelt()
        {
            super(MobEffectCategory.HARMFUL, 0xc8b88a);
        }

        @Override
        public boolean shouldApplyEffectTickThisTick(final int dauer, final int staerke)
        {
            return true;
        }

        @Override
        public boolean applyEffectTick(final LivingEntity wesen, final int staerke)
        {
            if (wesen instanceof net.minecraft.world.entity.Mob mob && mob.getTarget() != null)
            {
                mob.setTarget(null);
                mob.getNavigation().stop();
            }
            return true;
        }
    }

    private static final class Giftfest extends MobEffect
    {
        Giftfest()
        {
            super(MobEffectCategory.BENEFICIAL, 0x7aa83a);
        }

        @Override
        public void onEffectStarted(final LivingEntity wesen, final int staerke)
        {
            wesen.removeEffect(net.minecraft.world.effect.MobEffects.POISON);
        }
    }

    /** Giftfest: Neues Gift wirkt nicht. */
    public static void onWirkung(final net.neoforged.neoforge.event.entity.living.MobEffectEvent.Applicable event)
    {
        if (event.getEffectInstance() != null && event.getEffectInstance().is(net.minecraft.world.effect.MobEffects.POISON) && event.getEntity().hasEffect(GIFTFEST))
        {
            event.setResult(net.neoforged.neoforge.event.entity.living.MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
        }
    }

    /** Haelt unter Wasser Wasseratmung und Nachtsicht aufrecht (ohne das Flackern kurzer Nachtsicht). */
    private static final class Tiefensegen extends MobEffect
    {
        Tiefensegen()
        {
            super(MobEffectCategory.BENEFICIAL, 0x3a4a9a);
        }

        @Override
        public boolean shouldApplyEffectTickThisTick(final int dauer, final int staerke)
        {
            return dauer % 40 == 0;
        }

        @Override
        public boolean applyEffectTick(final LivingEntity wesen, final int staerke)
        {
            if (!wesen.level().isClientSide() && wesen.isInWater())
            {
                wesen.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.WATER_BREATHING, 300, 0, true, false));
                wesen.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 300, 0, true, false));
            }
            return true;
        }
    }

    private static final class FlugbannEffekt extends MobEffect
    {
        FlugbannEffekt()
        {
            super(MobEffectCategory.HARMFUL, 0x8aa0b8);
        }

        @Override
        public boolean shouldApplyEffectTickThisTick(final int dauer, final int staerke)
        {
            return true;
        }

        @Override
        public boolean applyEffectTick(final LivingEntity wesen, final int staerke)
        {
            if (wesen instanceof Player spieler && !wesen.level().isClientSide())
            {
                fantasyserver.fremde.flug.Flugbann.durchsetzen(spieler);
            }
            return true;
        }
    }

    private static final class Effekt extends MobEffect
    {
        Effekt(final MobEffectCategory art, final int farbe)
        {
            super(art, farbe);
        }
    }

    public static void register(final IEventBus modBus)
    {
        EFFEKTE.register(modBus);
        TRAENKE.register(modBus);
        NeoForge.EVENT_BUS.addListener((RegisterBrewingRecipesEvent event) -> {
            event.getBuilder().addMix(Potions.AWKWARD, FremdeItems.NEBELDRUESE.get(), UNBEMERKT_TRANK);
            // Aberrationen: Brutdruese (Brutsack) und Zehrfaser (Zehrling)
            event.getBuilder().addMix(Potions.AWKWARD, FremdeItems.BRUTDRUESE.get(), FUELLE_TRANK);
            event.getBuilder().addMix(Potions.AWKWARD, FremdeItems.ZEHRFASER.get(), GENUEGSAMKEIT_TRANK);
            event.getBuilder().addMix(UNBEMERKT_TRANK, Items.REDSTONE, UNBEMERKT_LANG);
            // Tatzelwurmschuppe: Theriak gegen Gift
            event.getBuilder().addMix(Potions.AWKWARD, FremdeItems.TATZELWURMSCHUPPE.get(), THERIAK);
            event.getBuilder().addMix(THERIAK, Items.REDSTONE, THERIAK_LANG);
            // Glutstaub (Glutfalter): Zutat fuer Feuerresistenz
            event.getBuilder().addMix(Potions.AWKWARD, FremdeItems.GLUTSTAUB.get(), Potions.FIRE_RESISTANCE);
            // Wolkenhaut (Wolkenrochen): Zutat fuer den Trank des Langsamen Falls
            event.getBuilder().addMix(Potions.AWKWARD, FremdeItems.WOLKENHAUT.get(), Potions.SLOW_FALLING);
            // Segelhaut (Flugdrache): derselbe Trank, schon aus dem Grenzland
            event.getBuilder().addMix(Potions.AWKWARD, FremdeItems.SEGELHAUT.get(), Potions.SLOW_FALLING);
            // Frostessenz (Schneegeist) und Flimmerstaub (Flimmergeist): Schutz vor Kaelte und Hitze
            event.getBuilder().addMix(Potions.AWKWARD, FremdeItems.FROSTESSENZ.get(), KAELTESCHUTZ_TRANK);
            event.getBuilder().addMix(KAELTESCHUTZ_TRANK, Items.REDSTONE, KAELTESCHUTZ_LANG);
            event.getBuilder().addMix(Potions.AWKWARD, FremdeItems.FLIMMERSTAUB.get(), HITZESCHUTZ_TRANK);
            event.getBuilder().addMix(HITZESCHUTZ_TRANK, Items.REDSTONE, HITZESCHUTZ_LANG);
        });
        NeoForge.EVENT_BUS.addListener(FremdeEffekte::onZielwechsel);
        NeoForge.EVENT_BUS.addListener(FremdeEffekte::onWirkung);
        NeoForge.EVENT_BUS.addListener(FremdeEffekte::onSturz);
    }

    /** Himmelssegen: Stuerze tun nichts. */
    public static void onSturz(final net.neoforged.neoforge.event.entity.living.LivingFallEvent event)
    {
        if (event.getEntity().hasEffect(HIMMELSSEGEN))
        {
            event.setDamageMultiplier(0);
        }
    }

    /**
     * Gesegnet oder unbemerkt: Ein Wesen der Fremde nimmt den Spieler nur ins Ziel, wenn er es selbst angegriffen hat.
     */
    public static void onZielwechsel(final LivingChangeTargetEvent event)
    {
        if (event.getEntity().hasEffect(BENEBELT) && event.getNewAboutToBeSetTarget() != null)
        {
            event.setCanceled(true);
            return;
        }
        if (event.getEntity() instanceof FremdWesen && event.getNewAboutToBeSetTarget() instanceof Player spieler
                && (geschuetzt(spieler) || spieler.hasEffect(TIEFENSEGEN) && event.getEntity().isInWater())
                && event.getEntity().getLastHurtByMob() != spieler)
        {
            event.setCanceled(true);
        }
    }

    public static boolean geschuetzt(final LivingEntity spieler)
    {
        return spieler.hasEffect(MONDSEGEN) || spieler.hasEffect(UNBEMERKT);
    }
}
