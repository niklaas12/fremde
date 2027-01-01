package fantasyserver.fremde.ausruestung;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.inhalt.FremdeItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.common.SimpleTier;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE;
import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL;
import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE;

/**
 * Ausruestung aus den Materialien der Wesen (docs/fremde/07-ausruestung.md). Rezepte, Tags, Texturen und Modelle erzeugt
 * werkzeuge/ausruestung.py. Alle Werte sind Startwerte.
 */
public final class Ausruestung
{
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, Fremde.MOD_ID);
    /** Alle Gegenstaende dieses Pakets, in der Reihenfolge des Kreativmenues. */
    private static final List<DeferredItem<? extends Item>> KAMPF = new ArrayList<>();
    private static final List<DeferredItem<? extends Item>> WERKZEUG = new ArrayList<>();

    // ---------------------------------------------------------------- Werkzeugstufen

    /** Geweih: so hart wie Eisen, haelt laenger und laesst sich gut verzaubern. */
    public static final Tier GEWEIH = new SimpleTier(BlockTags.INCORRECT_FOR_IRON_TOOL, 400, 6f, 2f, 20, () -> Ingredient.of(FremdeItems.GEWEIH));
    /** Riesenknochen: schwer, haltbar, baut alles ab, was Diamant abbaut. */
    public static final Tier RIESENKNOCHEN = new SimpleTier(BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 1400, 7f, 3f, 8,
            () -> Ingredient.of(FremdeItems.RIESENKNOCHEN));
    /** Gliederknochen: so hart wie Eisen (Gliederkette). */
    public static final Tier GLIEDER = new SimpleTier(BlockTags.INCORRECT_FOR_IRON_TOOL, 500, 6f, 2f, 14, () -> Ingredient.of(FremdeItems.GLIEDERKNOCHEN));
    /** Frostessenz: Waffen, deren Treffer unterkuehlen. */
    public static final Tier FROST = new SimpleTier(BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 900, 8f, 3f, 15, () -> Ingredient.of(FremdeItems.FROSTESSENZ));

    /** Horn des Wyrms: so hart wie Diamant. */
    public static final Tier WYRMHORN = new SimpleTier(BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 1200, 8f, 3f, 12, () -> Ingredient.of(FremdeItems.WYRMKRALLE));
    /** Zahn des Lindwurms: so hart wie Diamant. */
    public static final Tier WURMZAHN = new SimpleTier(BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 1100, 8f, 3f, 12, () -> Ingredient.of(FremdeItems.WURMZAHN));
    /** Stachel des Schwingdrachen: so hart wie Eisen, giftig. */
    public static final Tier STACHEL = new SimpleTier(BlockTags.INCORRECT_FOR_IRON_TOOL, 700, 6f, 2f, 14, () -> Ingredient.of(FremdeItems.DRACHENSTACHEL));

    // ---------------------------------------------------------------- Ruestung

    public static final Map<Satz, Map<ArmorItem.Type, DeferredItem<Ruestung>>> RUESTUNGEN = new EnumMap<>(Satz.class);

    static
    {
        for (final Satz s : Satz.SAETZE)
        {
            final Map<ArmorItem.Type, DeferredItem<Ruestung>> teile = new LinkedHashMap<>();
            for (final ArmorItem.Type t : List.of(ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS))
            {
                teile.put(t, ruestung(s.pfad() + "_" + endung(t), s, t, Rarity.COMMON, zusatz(s)));
            }
            RUESTUNGEN.put(s, teile);
        }
    }

    /** Distelfell: hoeher springen (knapp 2 Bloecke) und tiefer fallen, ohne Schaden zu nehmen. */
    public static final DeferredItem<Ruestung> DISTELSTIEFEL = ruestung("distelstiefel", Satz.DISTEL, ArmorItem.Type.BOOTS, Rarity.COMMON,
            new Ruestung.Zusatz(Attributes.JUMP_STRENGTH, 0.11, ADD_VALUE), new Ruestung.Zusatz(Attributes.SAFE_FALL_DISTANCE, 2, ADD_VALUE));
    /** Hornspaene: einen ganzen Block hoch steigen, ohne zu springen. */
    public static final DeferredItem<Ruestung> STEIGEISEN = ruestung("steigeisen", Satz.STEIGEISEN, ArmorItem.Type.BOOTS, Rarity.COMMON,
            new Ruestung.Zusatz(Attributes.STEP_HEIGHT, 0.5, ADD_VALUE));
    /** Schwerekern: kein Fallschaden bis 10 Bloecke, Sprung leicht erhoeht (08, Abschnitt 6.2). */
    public static final DeferredItem<Ruestung> LOTSTIEFEL = ruestung("lotstiefel", Satz.LOT, ArmorItem.Type.BOOTS, Rarity.RARE,
            new Ruestung.Zusatz(Attributes.JUMP_STRENGTH, 0.08, ADD_VALUE), new Ruestung.Zusatz(Attributes.SAFE_FALL_DISTANCE, 7, ADD_VALUE));
    /** Salamanderhaut: Magmabloecke und Lagerfeuer verbrennen nicht, jedes Feuer ein Viertel weniger (12-drachen.md, Abschnitt 5). */
    public static final DeferredItem<Ruestung> SALAMANDERSTIEFEL = ruestung("salamanderstiefel", Satz.SALAMANDER, ArmorItem.Type.BOOTS, Rarity.UNCOMMON);
    /** Russfell: Magmabloecke und Lagerfeuer verbrennen nicht (15-welle10a-nether.md, Abschnitt 6). */
    public static final DeferredItem<Ruestung> ASCHENTRETER = ruestung("aschentreter", Satz.ASCHE, ArmorItem.Type.BOOTS, Rarity.COMMON);
    /** Eulenfeder: Schritte und Landungen machen keine Vibrationen (Sculk, Warden), auch ohne Schleichen. */
    public static final DeferredItem<Ruestung> LEISE_SOHLEN = ruestung("leise_sohlen", Satz.LEISE, ArmorItem.Type.BOOTS, Rarity.COMMON);
    /** Gezeitenperle: viermal so langer Atem, unter Wasser normal schnell abbauen. */
    public static final DeferredItem<Ruestung> GEZEITENHELM = ruestung("gezeitenhelm", Satz.GEZEITEN, ArmorItem.Type.HELMET, Rarity.UNCOMMON,
            new Ruestung.Zusatz(Attributes.OXYGEN_BONUS, 3, ADD_VALUE), new Ruestung.Zusatz(Attributes.SUBMERGED_MINING_SPEED, 4, ADD_MULTIPLIED_TOTAL));
    /** Gelbes Tuch: Entrueckung hoechstens Stufe II (08, Abschnitt 6.2), Wirkung in Entrueckung#grenze. */
    public static final DeferredItem<Ruestung> FAHLER_SCHLEIER = ruestung("fahler_schleier", Satz.SCHLEIER, ArmorItem.Type.HELMET, Rarity.RARE);
    /** Quallenkrone: Wasseratmung und Nachtsicht unter Wasser, dazu alles vom Gezeitenhelm. */
    /** Vom erschlagenen Suendenbock ({@link Hornhelm}). */
    public static final DeferredItem<Ruestung> HORNHELM = ruestung("hornhelm", Satz.HORN, ArmorItem.Type.HELMET, Rarity.EPIC);
    public static final DeferredItem<Ruestung> QUALLENHELM = ruestung("quallenhelm", Satz.QUALLE, ArmorItem.Type.HELMET, Rarity.EPIC,
            new Ruestung.Zusatz(Attributes.OXYGEN_BONUS, 3, ADD_VALUE), new Ruestung.Zusatz(Attributes.SUBMERGED_MINING_SPEED, 4, ADD_MULTIPLIED_TOTAL));
    /** Uraltpanzer: der schwerste Brustpanzer. */
    public static final DeferredItem<Ruestung> URALTER_HARNISCH = ruestung("uralter_harnisch", Satz.URALT, ArmorItem.Type.CHESTPLATE, Rarity.EPIC);
    /** Sternenhaut: Elytren, die doppelt so lange halten. */
    public static final DeferredItem<Sternenschwingen> STERNENSCHWINGEN = merke(KAMPF, FremdeItems.ITEMS.register("sternenschwingen",
            () -> new Sternenschwingen(new Item.Properties().durability(864).rarity(Rarity.EPIC).fireResistant())));

    /** Schwingenleder: Gleiter wie Elytren, aber ohne Schub durch Raketen (12-drachen.md, Abschnitt 11). */
    public static final DeferredItem<Lederschwingen> LEDERSCHWINGEN = merke(KAMPF, FremdeItems.ITEMS.register("lederschwingen",
            () -> new Lederschwingen(new Item.Properties().durability(300).rarity(Rarity.UNCOMMON))));

    // ---------------------------------------------------------------- Werkzeuge und Waffen

    public static final DeferredItem<SwordItem> GEWEIHKLINGE = merke(KAMPF, FremdeItems.ITEMS.register("geweihklinge",
            () -> new SwordItem(GEWEIH, new Item.Properties().attributes(SwordItem.createAttributes(GEWEIH, 3, -2.4f)))));
    public static final DeferredItem<PickaxeItem> GEWEIHSPITZHACKE = merke(WERKZEUG, FremdeItems.ITEMS.register("geweihspitzhacke",
            () -> new PickaxeItem(GEWEIH, new Item.Properties().attributes(PickaxeItem.createAttributes(GEWEIH, 1, -2.8f)))));
    public static final DeferredItem<AxeItem> GEWEIHAXT = merke(WERKZEUG, FremdeItems.ITEMS.register("geweihaxt",
            () -> new AxeItem(GEWEIH, new Item.Properties().attributes(AxeItem.createAttributes(GEWEIH, 6, -3.1f)))));
    public static final DeferredItem<ShovelItem> GEWEIHSCHAUFEL = merke(WERKZEUG, FremdeItems.ITEMS.register("geweihschaufel",
            () -> new ShovelItem(GEWEIH, new Item.Properties().attributes(ShovelItem.createAttributes(GEWEIH, 1.5f, -3f)))));
    public static final DeferredItem<HoeItem> GEWEIHHACKE = merke(WERKZEUG, FremdeItems.ITEMS.register("geweihhacke",
            () -> new HoeItem(GEWEIH, new Item.Properties().attributes(HoeItem.createAttributes(GEWEIH, -2, -1f)))));
    /** Baut 3 mal 3 Bloecke ab, geduckt nur einen. */
    public static final DeferredItem<Riesenhammer> RIESENHAMMER = merke(WERKZEUG, FremdeItems.ITEMS.register("riesenhammer",
            () -> new Riesenhammer(RIESENKNOCHEN, new Item.Properties().rarity(Rarity.UNCOMMON)
                    .attributes(PickaxeItem.createAttributes(RIESENKNOCHEN, 4, -3.3f)))));
    /** Langsam, schwer, mit starkem Rueckstoss. */
    public static final DeferredItem<SwordItem> RIESENKEULE = merke(KAMPF, FremdeItems.ITEMS.register("riesenkeule",
            () -> new SwordItem(RIESENKNOCHEN, new Item.Properties().rarity(Rarity.UNCOMMON)
                    .attributes(SwordItem.createAttributes(RIESENKNOCHEN, 8, -3.3f).withModifierAdded(Attributes.ATTACK_KNOCKBACK,
                            new AttributeModifier(Fremde.id("riesenkeule"), 1.5, ADD_VALUE), EquipmentSlotGroup.MAINHAND)))));
    public static final DeferredItem<SwordItem> FROSTKLINGE = merke(KAMPF, FremdeItems.ITEMS.register("frostklinge",
            () -> new SwordItem(FROST, new Item.Properties().rarity(Rarity.UNCOMMON).attributes(SwordItem.createAttributes(FROST, 3, -2.4f)))));
    public static final DeferredItem<Frostbogen> FROSTBOGEN = merke(KAMPF, FremdeItems.ITEMS.register("frostbogen",
            () -> new Frostbogen(new Item.Properties().durability(600).rarity(Rarity.UNCOMMON))));

    /** Wurmzahn: Speer mit mehr Reichweite, im Wasser eine Harpune (12-drachen.md, Abschnitt 11). */
    public static final DeferredItem<Wurmzahnspeer> WURMZAHNSPEER = merke(KAMPF, FremdeItems.ITEMS.register("wurmzahnspeer",
            () -> new Wurmzahnspeer(WURMZAHN, new Item.Properties().rarity(Rarity.RARE))));
    /** Wyrmhorn: Schaufel, die 3 mal 3 graebt (13-echte-drachen.md, Abschnitt 17). */
    public static final DeferredItem<Wyrmschaufel> WYRMSCHAUFEL = merke(WERKZEUG, FremdeItems.ITEMS.register("wyrmschaufel",
            () -> new Wyrmschaufel(WYRMHORN, new Item.Properties().rarity(Rarity.UNCOMMON).attributes(net.minecraft.world.item.ShovelItem.createAttributes(WYRMHORN, 1.5f, -3f)))));
    /** Drachenstachel: schneller Dolch, der vergiftet (12-drachen.md, Abschnitt 11). */
    public static final DeferredItem<Stacheldolch> STACHELDOLCH = merke(KAMPF, FremdeItems.ITEMS.register("stacheldolch",
            () -> new Stacheldolch(STACHEL, new Item.Properties().rarity(Rarity.RARE))));

    /** Schild mit Glas: wirft den Blick des Basilisken zurueck (12-drachen.md, Abschnitt 6). */
    public static final DeferredItem<Spiegelschild> SPIEGELSCHILD = merke(KAMPF, FremdeItems.ITEMS.register("spiegelschild",
            () -> new Spiegelschild(new Item.Properties().durability(336).rarity(Rarity.UNCOMMON))));

    /** Schild mit Schlackenkruste: Wer in den erhobenen Schild schlaegt, brennt (15-welle10a-nether.md, Abschnitt 6). */
    public static final DeferredItem<Krustenschild> KRUSTENSCHILD = merke(KAMPF, FremdeItems.ITEMS.register("krustenschild",
            () -> new Krustenschild(new Item.Properties().durability(380).rarity(Rarity.UNCOMMON))));

    // ---------------------------------------------------------------- Pfeile

    public static final DeferredHolder<EntityType<?>, EntityType<Federpfeil>> PECHPFEIL_ENTITY = pfeil("pechpfeil");
    public static final DeferredHolder<EntityType<?>, EntityType<Federpfeil>> KRAEHENPFEIL_ENTITY = pfeil("kraehenpfeil");
    public static final DeferredHolder<EntityType<?>, EntityType<Federpfeil>> WINDPFEIL_ENTITY = pfeil("windpfeil");
    /** Kraehenfeder: faellt langsamer, fliegt also weiter. */
    public static final DeferredItem<FederpfeilItem> KRAEHENPFEIL = merke(KAMPF, FremdeItems.ITEMS.register("kraehenpfeil",
            () -> new FederpfeilItem(KRAEHENPFEIL_ENTITY, new Item.Properties())));
    /** Windfeder: fast gerade Flugbahn. */
    public static final DeferredItem<FederpfeilItem> WINDPFEIL = merke(KAMPF, FremdeItems.ITEMS.register("windpfeil",
            () -> new FederpfeilItem(WINDPFEIL_ENTITY, new Item.Properties())));

    /** Pechfeder: Der Getroffene klebt fest. */
    public static final DeferredItem<FederpfeilItem> PECHPFEIL = merke(KAMPF, FremdeItems.ITEMS.register("pechpfeil",
            () -> new FederpfeilItem(PECHPFEIL_ENTITY, new Item.Properties())));

    public static final DeferredHolder<EntityType<?>, EntityType<Federpfeil>> WIRRPFEIL_ENTITY = pfeil("wirrpfeil");
    /** Wirrgeweih: Der Getroffene steht im naechsten Augenblick anderswo. */
    public static final DeferredItem<FederpfeilItem> WIRRPFEIL = merke(KAMPF, FremdeItems.ITEMS.register("wirrpfeil",
            () -> new FederpfeilItem(WIRRPFEIL_ENTITY, new Item.Properties())));

    // ---------------------------------------------------------------- Hilfsmittel und Talismane

    /** Kettenglied: Leine, die nicht reisst. */
    public static final DeferredItem<Item> KETTENLEINE = merke(WERKZEUG, FremdeItems.ITEMS.register("kettenleine",
            () -> new Item(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON))));
    /** Klagewurzel: lockt Feindliche an die Stelle, auf die man blickt. */
    public static final DeferredItem<Wurzelpfeife> WURZELPFEIFE = merke(WERKZEUG, FremdeItems.ITEMS.register("wurzelpfeife",
            () -> new Wurzelpfeife(new Item.Properties().durability(96).rarity(Rarity.UNCOMMON))));
    /** Gluthaut: Feuerschutz ohne Braustand. */
    public static final DeferredItem<Glutsalbe> GLUTSALBE = merke(WERKZEUG, FremdeItems.ITEMS.register("glutsalbe",
            () -> new Glutsalbe(new Item.Properties().stacksTo(16).fireResistant().rarity(Rarity.UNCOMMON))));
    /** Aschenflaum: verschwinden wie der Aschenhase. */
    public static final DeferredItem<Rauchbeutel> RAUCHBEUTEL = merke(WERKZEUG, FremdeItems.ITEMS.register("rauchbeutel",
            () -> new Rauchbeutel(new Item.Properties().stacksTo(16))));
    /** Glutspore: laesst Netherwarze wachsen. */
    public static final DeferredItem<Sporenduenger> SPORENDUENGER = merke(WERKZEUG, FremdeItems.ITEMS.register("sporenduenger",
            () -> new Sporenduenger(new Item.Properties())));
    /** Rueckenpilze: Eintopf, die Schuessel bleibt. */
    public static final DeferredItem<Item> SCHWAMMSUPPE = merke(WERKZEUG, FremdeItems.ITEMS.register("schwammsuppe",
            () -> new Item(new Item.Properties().stacksTo(16).food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(9).saturationModifier(0.8f)
                    .effect(() -> new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.REGENERATION, 160), 1f)
                    .usingConvertsTo(net.minecraft.world.item.Items.BOWL).build()))));
    /** Schlingerzahn: Schritte spueren ({@link Spuerzahn}), Talisman oder Nebenhand. */
    public static final DeferredItem<Item> SPUERZAHN = merke(WERKZEUG, FremdeItems.ITEMS.register("spuerzahn",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE))));
    /** Balgleder: pustet weg und facht Oefen an. */
    public static final DeferredItem<Handblasebalg> HANDBLASEBALG = merke(WERKZEUG, FremdeItems.ITEMS.register("handblasebalg",
            () -> new Handblasebalg(new Item.Properties().durability(160).rarity(Rarity.UNCOMMON))));
    /** Seelendocht: zieht heran. */
    public static final DeferredItem<Kettenhaken> KETTENHAKEN = merke(WERKZEUG, FremdeItems.ITEMS.register("kettenhaken",
            () -> new Kettenhaken(new Item.Properties().durability(160).rarity(Rarity.RARE))));
    /** Vier Talismane aus dem Hoellenwerk ({@link Hoellentalismane}). */
    public static final DeferredItem<Item> RADSPORN = merke(WERKZEUG, FremdeItems.ITEMS.register("radsporn",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON))));
    public static final DeferredItem<Item> STEINGRIFF = merke(WERKZEUG, FremdeItems.ITEMS.register("steingriff",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE))));
    public static final DeferredItem<Item> LAUNENMASKE = merke(WERKZEUG, FremdeItems.ITEMS.register("launenmaske",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE))));
    public static final DeferredItem<Item> SCHERBENKRANZ = merke(WERKZEUG, FremdeItems.ITEMS.register("scherbenkranz",
            () -> new Item(new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC))));
    /** Blinkfell: laesst ein Nachbild zurueck und holt einen dorthin zurueck. */
    public static final DeferredItem<Blinkpfote> BLINKPFOTE = merke(WERKZEUG, FremdeItems.ITEMS.register("blinkpfote",
            () -> new Blinkpfote(new Item.Properties().durability(64).rarity(Rarity.UNCOMMON))));
    /** Chorusknospe: holt aus der Leere zurueck. */
    public static final DeferredItem<Ankerfrucht> ANKERFRUCHT = merke(WERKZEUG, FremdeItems.ITEMS.register("ankerfrucht",
            () -> new Ankerfrucht(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)
                    .food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(4).saturationModifier(0.4f).alwaysEdible().build()))));
    /** Leerengallerte: macht aus einem Sturz einen Sprung. */
    public static final DeferredItem<Sprunggallerte> SPRUNGGALLERTE = merke(WERKZEUG, FremdeItems.ITEMS.register("sprunggallerte",
            () -> new Sprunggallerte(new Item.Properties().stacksTo(16))));
    /** Altes Lot: setzt fuenf Bloecke in einer Reihe. */
    public static final DeferredItem<AlteKelle> ALTE_KELLE = merke(WERKZEUG, FremdeItems.ITEMS.register("alte_kelle",
            () -> new AlteKelle(new Item.Properties().durability(1280).rarity(Rarity.RARE))));
    /** Versatzzahn: Talisman, jedes fuenfte Geschoss geht vorbei ({@link Endschatz}). */
    public static final DeferredItem<Item> VERSATZKETTE = merke(WERKZEUG, FremdeItems.ITEMS.register("versatzkette",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE))));
    /** Leerenhaut: Talisman, traegt ein Stueck ueber die Kante hinaus ({@link Endschatz}). */
    public static final DeferredItem<Item> KANTENBAND = merke(WERKZEUG, FremdeItems.ITEMS.register("kantenband",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE))));
    /** Schalenstuecke: Talisman, schuetzt, wer still geduckt bleibt. */
    public static final DeferredItem<Item> EINSIEDLERSCHALE = merke(WERKZEUG, FremdeItems.ITEMS.register("einsiedlerschale",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE))));
    /** Gesichtsscherben: Talisman, man darf Endermen ansehen. */
    public static final DeferredItem<Item> ABGEWANDTE_MASKE = merke(WERKZEUG, FremdeItems.ITEMS.register("abgewandte_maske",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE))));
    /** Hohlknochen: nimmt einem Werkzeug die Kosten frueherer Reparaturen. */
    public static final DeferredItem<Vergessensstaub> VERGESSENSSTAUB = merke(WERKZEUG, FremdeItems.ITEMS.register("vergessensstaub",
            () -> new Vergessensstaub(new Item.Properties().stacksTo(16).rarity(Rarity.RARE))));
    /** Abgrundtran: ruft den Abgrundwal. */
    public static final DeferredItem<Abgrundhorn> ABGRUNDHORN = merke(WERKZEUG, FremdeItems.ITEMS.register("abgrundhorn",
            () -> new Abgrundhorn(new Item.Properties().durability(48).rarity(Rarity.RARE))));
    /** Vom Letzten Erbauer: merkt sich ein kleines Bauwerk und baut es noch einmal. */
    public static final DeferredItem<LetzterBauplan> LETZTER_BAUPLAN = merke(WERKZEUG, FremdeItems.ITEMS.register("letzter_bauplan",
            () -> new LetzterBauplan(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC))));
    /** Glutfedern: loescht Feuer. */
    public static final DeferredItem<Reiherfaecher> REIHERFAECHER = merke(WERKZEUG, FremdeItems.ITEMS.register("reiherfaecher",
            () -> new Reiherfaecher(new Item.Properties().durability(96).fireResistant().rarity(Rarity.UNCOMMON))));
    /** Basaltkern: Wer schleicht, steht fest (Talisman oder Nebenhand, {@link AusruestungEreignisse}). */
    public static final DeferredItem<Item> SAEULENHERZ = merke(WERKZEUG, FremdeItems.ITEMS.register("saeulenherz",
            () -> new Item(new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.RARE))));
    /** Bussstein und Pechfeder: erloest einen geschwaechten Verfluchten ({@link fantasyserver.fremde.fluch.Erloesung}). */
    public static final DeferredItem<Item> SEELENBALSAM = merke(WERKZEUG, FremdeItems.ITEMS.register("seelenbalsam",
            () -> new Item(new Item.Properties().stacksTo(16).fireResistant().rarity(Rarity.RARE))));
    /** Vom erloesten Suendenbock. */
    public static final DeferredItem<Suehneglocke> SUEHNEGLOCKE = merke(WERKZEUG, FremdeItems.ITEMS.register("suehneglocke",
            () -> new Suehneglocke(new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC))));
    /** Schwarzglut: zieht einmal aus der Lava ({@link Rettungsanker}). */
    public static final DeferredItem<Item> RETTUNGSANKER = merke(WERKZEUG, FremdeItems.ITEMS.register("rettungsanker",
            () -> new Item(new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.RARE))));
    /** Schattenessenz: kurzer Sprung in Blickrichtung. */
    public static final DeferredItem<Schattenstein> SCHATTENSTEIN = merke(WERKZEUG, FremdeItems.ITEMS.register("schattenstein",
            () -> new Schattenstein(new Item.Properties().durability(128).rarity(Rarity.RARE))));
    /** Sturmschwingenfeder: wirft Angreifer zurueck, ohne sie zu verletzen. */
    public static final DeferredItem<Sturmfaecher> STURMFAECHER = merke(WERKZEUG, FremdeItems.ITEMS.register("sturmfaecher",
            () -> new Sturmfaecher(new Item.Properties().durability(160).rarity(Rarity.RARE))));
    /** Mondgeweih: Nachtsicht nachts unter freiem Himmel. */
    public static final DeferredItem<Item> MONDAMULETT = merke(WERKZEUG, FremdeItems.ITEMS.registerSimpleItem("mondamulett",
            new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    /** Gliederknochen: Reichweite +1, trifft auch den zweiten Gegner in der Linie (08, Abschnitt 6.2). */
    public static final DeferredItem<Gliederkette> GLIEDERKETTE = merke(KAMPF, FremdeItems.ITEMS.register("gliederkette",
            () -> new Gliederkette(GLIEDER, new Item.Properties().rarity(Rarity.UNCOMMON))));
    /** Tauschhaut: Platz mit einem eigenen zahmen Tier tauschen (08, Abschnitt 6.2). */
    /** Traumkern: Entrueckung haelt halb so lange (08, Abschnitt 6.2). Wirkung in Entrueckung. */
    public static final DeferredItem<Item> TRAUMFAENGER = merke(WERKZEUG, FremdeItems.ITEMS.register("traumfaenger",
            () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC))));
    public static final DeferredItem<Tauschband> TAUSCHBAND = merke(WERKZEUG, FremdeItems.ITEMS.register("tauschband",
            () -> new Tauschband(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON))));
    /** Sternenschuppe: kein Fallschaden. */
    public static final DeferredItem<Item> STERNENAMULETT = merke(WERKZEUG, FremdeItems.ITEMS.registerSimpleItem("sternenamulett",
            new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    // ---------------------------------------------------------------- Bloecke

    /** Dornenfaser: sticht und bremst Monster, nie Spieler, Haustiere oder Dorfbewohner. */
    public static final DeferredBlock<StachelfallenBlock> STACHELFALLE = FremdeItems.BLOCKS.register("stachelfalle",
            () -> new StachelfallenBlock(BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).strength(0.5f).sound(SoundType.SWEET_BERRY_BUSH)
                    .noCollission().noOcclusion().pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<BlockItem> STACHELFALLE_ITEM = FremdeItems.ITEMS.registerSimpleBlockItem(STACHELFALLE);
    /** Deko-Block aus vier Bernsteinsplittern. */
    public static final DeferredBlock<Block> BERNSTEINBLOCK = FremdeItems.BLOCKS.registerSimpleBlock("bernsteinblock",
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(1f, 4f).sound(SoundType.GLASS).lightLevel(z -> 3));
    public static final DeferredItem<BlockItem> BERNSTEINBLOCK_ITEM = FremdeItems.ITEMS.registerSimpleBlockItem(BERNSTEINBLOCK);

    private Ausruestung()
    {
    }

    // ---------------------------------------------------------------- Helfer

    public static String endung(final ArmorItem.Type t)
    {
        return switch (t)
        {
            case HELMET -> "helm";
            case CHESTPLATE -> "brust";
            case LEGGINGS -> "beine";
            default -> "stiefel";
        };
    }

    private static Ruestung.Zusatz[] zusatz(final Satz s)
    {
        return switch (s)
        {
            case SCHLINGER -> new Ruestung.Zusatz[] {new Ruestung.Zusatz(NeoForgeMod.SWIM_SPEED, 0.15, ADD_MULTIPLIED_BASE)};
            case LINDWURM -> new Ruestung.Zusatz[] {new Ruestung.Zusatz(NeoForgeMod.SWIM_SPEED, 0.1, ADD_MULTIPLIED_BASE)};
            case ERDDRACHEN -> new Ruestung.Zusatz[] {new Ruestung.Zusatz(Attributes.KNOCKBACK_RESISTANCE, 0.05, ADD_VALUE)};
            case WASSERDRACHEN -> new Ruestung.Zusatz[] {new Ruestung.Zusatz(NeoForgeMod.SWIM_SPEED, 0.1, ADD_MULTIPLIED_BASE),
                    new Ruestung.Zusatz(Attributes.OXYGEN_BONUS, 1, ADD_VALUE)};
            case LUFTDRACHEN -> new Ruestung.Zusatz[] {new Ruestung.Zusatz(Attributes.MOVEMENT_SPEED, 0.02, ADD_MULTIPLIED_BASE)};
            case FROSTSEIDE -> new Ruestung.Zusatz[] {new Ruestung.Zusatz(Attributes.MOVEMENT_SPEED, 0.03, ADD_MULTIPLIED_BASE)};
            case STEINSCHUPPEN -> new Ruestung.Zusatz[] {new Ruestung.Zusatz(Attributes.MOVEMENT_SPEED, -0.02, ADD_MULTIPLIED_BASE)};
            default -> new Ruestung.Zusatz[0];
        };
    }

    private static DeferredItem<Ruestung> ruestung(final String name, final Satz satz, final ArmorItem.Type teil, final Rarity seltenheit,
                                                   final Ruestung.Zusatz... zusaetze)
    {
        return merke(KAMPF, FremdeItems.ITEMS.register(name, () -> new Ruestung(satz, teil, new Item.Properties().rarity(seltenheit), zusaetze)));
    }

    private static <T extends Item> DeferredItem<T> merke(final List<DeferredItem<? extends Item>> liste, final DeferredItem<T> item)
    {
        liste.add(item);
        return item;
    }

    private static DeferredHolder<EntityType<?>, EntityType<Federpfeil>> pfeil(final String name)
    {
        return ENTITIES.register(name, () -> EntityType.Builder.<Federpfeil>of(Federpfeil::new, MobCategory.MISC).sized(0.5f, 0.5f).eyeHeight(0.13f)
                .clientTrackingRange(4).updateInterval(20).build(Fremde.MOD_ID + ":" + name));
    }

    /** Alle Gegenstaende dieses Pakets. */
    public static List<Item> alle()
    {
        final List<Item> liste = new ArrayList<>();
        KAMPF.forEach(i -> liste.add(i.get()));
        WERKZEUG.forEach(i -> liste.add(i.get()));
        liste.add(STACHELFALLE_ITEM.get());
        liste.add(BERNSTEINBLOCK_ITEM.get());
        return liste;
    }

    /** Erklaerung im Tooltip: je Satz oder je Gegenstand. Null bei Gegenstaenden ohne Besonderheit. */
    public static Component hinweis(final Item item)
    {
        if (item instanceof Ruestung r && Satz.SAETZE.contains(r.satz()))
        {
            return Component.translatable("ausruestung.fremde." + r.satz().pfad());
        }
        if (!alle().contains(item))
        {
            return null;
        }
        return item == GEWEIHKLINGE.get() || item == GEWEIHSPITZHACKE.get() || item == GEWEIHAXT.get() || item == GEWEIHSCHAUFEL.get()
                || item == GEWEIHHACKE.get() || item == BERNSTEINBLOCK_ITEM.get() ? null : Component.translatable(item.getDescriptionId() + ".hinweis");
    }

    public static void register(final IEventBus modBus)
    {
        Satz.register(modBus);
        ENTITIES.register(modBus);
        AusruestungEreignisse.register(NeoForge.EVENT_BUS);
        modBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() -> {
            DispenserBlock.registerProjectileBehavior(KRAEHENPFEIL.get());
            DispenserBlock.registerProjectileBehavior(WINDPFEIL.get());
            DispenserBlock.registerProjectileBehavior(PECHPFEIL.get());
            DispenserBlock.registerProjectileBehavior(WIRRPFEIL.get());
        }));
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.COMBAT)
            {
                KAMPF.forEach(event::accept);
            }
            else if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES)
            {
                WERKZEUG.forEach(event::accept);
            }
            else if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS)
            {
                event.accept(STACHELFALLE_ITEM);
            }
            else if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS)
            {
                event.accept(BERNSTEINBLOCK_ITEM);
            }
        });
    }
}
