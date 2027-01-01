package fantasyserver.fremde.inhalt;

import fantasyserver.fremde.Fremde;
import com.google.common.collect.ImmutableSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;

/**
 * Gegenstaende und Bloecke aus Welle 1 (docs/fremde/02-wesen.md, Abschnitt 4). Rezepte und Ausruestung: docs/fremde/07-ausruestung.md.
 */
public final class FremdeItems
{
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Fremde.MOD_ID);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Fremde.MOD_ID);
    public static final DeferredRegister<PoiType> POI = DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE, Fremde.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Fremde.MOD_ID);

    public static final DeferredItem<Item> MOOSFELL = ITEMS.registerSimpleItem("moosfell");
    public static final DeferredItem<Item> DORNENFASER = ITEMS.registerSimpleItem("dornenfaser");
    public static final DeferredItem<Item> DISTELFELL = ITEMS.registerSimpleItem("distelfell");
    public static final DeferredItem<Item> KRAEHENFEDER = ITEMS.registerSimpleItem("kraehenfeder");
    public static final DeferredItem<fantasyserver.fremde.bestiarium.BestiariumItem> BESTIARIUM = ITEMS.register("bestiarium",
            () -> new fantasyserver.fremde.bestiarium.BestiariumItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Sporenbeutel> SPORENBEUTEL = ITEMS.register("sporenbeutel", () -> new Sporenbeutel(new Item.Properties()));

    // ---------------------------------------------------------------- Seltene Arten (docs/fremde/03-bestiarium.md, Abschnitt 5)

    /** Silberbock: Farbstoff und Zutat. */
    public static final DeferredItem<Item> SILBERMOOS = ITEMS.registerSimpleItem("silbermoos");
    /** Bluetendornling: lockt Bienen an (Tag minecraft:bee_food). */
    public static final DeferredItem<Item> DORNENBLUETE = ITEMS.registerSimpleItem("dornenbluete");
    /** Nebelkroete: Braut-Zutat fuer den Trank "Unbemerkt". */
    public static final DeferredItem<Item> NEBELDRUESE = ITEMS.registerSimpleItem("nebeldruese");
    public static final DeferredItem<Flusskiesel> FLUSSKIESEL = ITEMS.register("flusskiesel", () -> new Flusskiesel(new Item.Properties()));
    /** Mondhirsch, beruehrt: seltenes Schmuck- und Verzauberungsmaterial. */
    public static final DeferredItem<Item> MONDSPLITTER = ITEMS.registerSimpleItem("mondsplitter", new Item.Properties().rarity(Rarity.UNCOMMON));
    /** Mondhirsch, erlegt: maechtiges Material. */
    public static final DeferredItem<Item> MONDGEWEIH = ITEMS.registerSimpleItem("mondgeweih", new Item.Properties().rarity(Rarity.RARE).stacksTo(16));

    // ---------------------------------------------------------------- Welle 2a (docs/fremde/02-wesen.md und 05-systematik.md)

    /** Sporenhirsch: wirft es jedes Fruehjahr ab. Werkzeugmaterial. */
    public static final DeferredItem<Item> GEWEIH = ITEMS.registerSimpleItem("geweih");
    /** Besaenftigter Rindenhueter: Zutat fuer Kleber und langbrennende Fackeln. */
    public static final DeferredItem<Item> HARZ = ITEMS.registerSimpleItem("harz");
    /** Reifgams: Material fuer Steigeisen. */
    public static final DeferredItem<Item> HORNSPAENE = ITEMS.registerSimpleItem("hornspaene");
    /** Nebeleule: Material fuer Leise Sohlen. */
    public static final DeferredItem<Item> EULENFEDER = ITEMS.registerSimpleItem("eulenfeder");
    /** Wabenhummel, mit Dornenbluete gefuettert: Essen mit kurzer Regeneration. */
    public static final DeferredItem<Item> FREMDHONIG = ITEMS.registerSimpleItem("fremdhonig", new Item.Properties().food(
            new net.minecraft.world.food.FoodProperties.Builder().nutrition(4).saturationModifier(0.5f)
                    .effect(() -> new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.REGENERATION, 100, 0), 1f)
                    .build()));

    // ---------------------------------------------------------------- Welle 2b (Trockenland und Untergrund)

    /** Glutfalter: Zutat fuer Feuerresistenz (Braustand). */
    public static final DeferredItem<Item> GLUTSTAUB = ITEMS.registerSimpleItem("glutstaub");
    /** Sandlaeufer: Material fuer Ruestung mit Projektilschutz. */
    public static final DeferredItem<Item> PANZERPLATTE = ITEMS.registerSimpleItem("panzerplatte");
    /** Steinschild, erlegt: Material. */
    public static final DeferredItem<Item> STEINSCHUPPE = ITEMS.registerSimpleItem("steinschuppe", new Item.Properties().rarity(Rarity.UNCOMMON));
    /** Staublaeufer, zahm: legt grosse Eier. Gebraten ein Spiegelei. */
    public static final DeferredItem<Item> STAUBLAEUFER_EI = ITEMS.registerSimpleItem("staublaeufer_ei", new Item.Properties().stacksTo(16));
    public static final DeferredItem<Item> SPIEGELEI = ITEMS.registerSimpleItem("spiegelei", new Item.Properties().food(
            new net.minecraft.world.food.FoodProperties.Builder().nutrition(8).saturationModifier(0.8f).build()));
    /** Bovistling: Wurfbeutel, benebelt Wesen der Fremde. */
    public static final DeferredItem<Bovistpulver> BOVISTPULVER = ITEMS.register("bovistpulver", () -> new Bovistpulver(new Item.Properties().stacksTo(16)));
    // Welle 2c: Wasser
    /** Uferschlinger: Material fuer Schwimm-Ausruestung. */
    public static final DeferredItem<Item> SCHLINGERSCHUPPE = ITEMS.registerSimpleItem("schlingerschuppe");
    /** Windreisser: Zutat fuer Pfeile und den Sturmfaecher. */
    public static final DeferredItem<Item> WINDFEDER = ITEMS.registerSimpleItem("windfeder");
    /** Moorgaenger, selten: Wasseratmung im Sumpf (Curios-Talisman oder Nebenhand). */
    public static final DeferredItem<Moorherz> MOORHERZ = ITEMS.register("moorherz",
            () -> new Moorherz(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    /** Lichtqualle im Eimer: setzt sie wieder aus. */
    public static final DeferredItem<LichtquallenEimer> LICHTQUALLEN_EIMER = ITEMS.register("lichtqualle_eimer",
            () -> new LichtquallenEimer(new Item.Properties().stacksTo(1)));

    /** Glutfalter, gereizt: kurzlebiges Feuer ohne Ausbreitung. Ohne Item. */
    public static final DeferredBlock<GlutfeuerBlock> GLUTFEUER = BLOCKS.register("glutfeuer",
            () -> new GlutfeuerBlock(BlockBehaviour.Properties.of().mapColor(MapColor.FIRE).replaceable().noCollission().instabreak()
                    .lightLevel(s -> 12).sound(SoundType.WOOL).pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY).noLootTable()));
    /** Glutfalter, mit leerer Flasche gefangen. */
    public static final DeferredBlock<GlutglasBlock> GLUTGLAS = BLOCKS.register("glutglas",
            () -> new GlutglasBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(0.3f).lightLevel(s -> 13)
                    .sound(SoundType.GLASS).noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)));
    public static final DeferredItem<BlockItem> GLUTGLAS_ITEM = ITEMS.registerSimpleBlockItem(GLUTGLAS);
    /** Lichtqualle: Lichtquelle, die auch unter Wasser leuchtet (wasserfuellbar). */
    public static final DeferredBlock<LichtgeleeBlock> LICHTGELEE = BLOCKS.register("lichtgelee",
            () -> new LichtgeleeBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).strength(0.2f).lightLevel(s -> 14)
                    .sound(SoundType.SLIME_BLOCK).noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)));
    public static final DeferredItem<BlockItem> LICHTGELEE_ITEM = ITEMS.registerSimpleBlockItem(LICHTGELEE);
    /** Grabwuehler, selten: Dekoration, im Bestiarium als Fund vermerkt. */
    public static final DeferredBlock<BodenfundBlock> FOSSILSPLITTER = BLOCKS.register("fossilsplitter",
            () -> new BodenfundBlock(BlockBehaviour.Properties.of().mapColor(MapColor.SAND).noCollission().strength(0.2f).sound(SoundType.BONE_BLOCK)
                    .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)));
    public static final DeferredItem<BlockItem> FOSSILSPLITTER_ITEM = ITEMS.registerSimpleBlockItem(FOSSILSPLITTER,
            new Item.Properties().rarity(Rarity.UNCOMMON));

    public static final DeferredBlock<GlimmsporenBlock> GLIMMSPOREN = BLOCKS.register("glimmsporen",
            () -> new GlimmsporenBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).noCollission().instabreak()
                    .lightLevel(s -> 9).sound(SoundType.FUNGUS).pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)));
    public static final DeferredItem<BlockItem> GLIMMSPOREN_ITEM = ITEMS.registerSimpleBlockItem(GLIMMSPOREN);

    public static final DeferredBlock<StrohwaechterkopfBlock> STROHWAECHTERKOPF = BLOCKS.register("strohwaechterkopf",
            () -> new StrohwaechterkopfBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).strength(0.8f).sound(SoundType.GRASS)
                    .noOcclusion().ignitedByLava()));
    public static final DeferredItem<BlockItem> STROHWAECHTERKOPF_ITEM = ITEMS.registerSimpleBlockItem(STROHWAECHTERKOPF,
            new Item.Properties().rarity(Rarity.UNCOMMON));

    /**
     * Nest des Knochensammlers. Ohne Item: Es entsteht nur in der Welt und verschwindet, wenn es leer ist.
     */
    /** Kryptiden (docs/fremde/10-kryptiden.md): Spur, Lichtnische, Kreuzstumpf, Fangsack. */
    public static final DeferredBlock<fantasyserver.fremde.kryptid.SpurBlock> SPUR = BLOCKS.register("spur",
            () -> new fantasyserver.fremde.kryptid.SpurBlock(BlockBehaviour.Properties.of().mapColor(MapColor.DIRT).noCollission().instabreak()
                    .noLootTable().replaceable().noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY).sound(SoundType.MUD)));
    /** Buessermal: setzen nur die Buesser, deshalb ohne Gegenstand. */
    public static final DeferredBlock<BuessermalBlock> BUESSERMAL = BLOCKS.register("buessermal",
            () -> new BuessermalBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(0.8f).noOcclusion()
                    .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY).sound(SoundType.STONE)));
    /** Blutleerer Kadaver (Ziegensauger). Teilt sich die Daten mit der Spur. */
    public static final DeferredBlock<fantasyserver.fremde.kryptid.KadaverBlock> KADAVER = BLOCKS.register("kadaver",
            () -> new fantasyserver.fremde.kryptid.KadaverBlock(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_WHITE).noCollission().strength(0.4f)
                    .noLootTable().noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY).sound(SoundType.WOOL)));
    public static final DeferredItem<BlockItem> KADAVER_ITEM = ITEMS.registerSimpleBlockItem(KADAVER);
    /** Ewige Grubenlampe (Geschenk des Bergmoenchs): volles Licht, brennt auch unter Wasser. */
    public static final DeferredBlock<net.minecraft.world.level.block.LanternBlock> GRUBENLAMPE = BLOCKS.register("grubenlampe",
            () -> new net.minecraft.world.level.block.LanternBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).forceSolidOn().strength(1.5f)
                    .sound(SoundType.LANTERN).lightLevel(s -> 15).noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)));
    public static final DeferredItem<BlockItem> GRUBENLAMPE_ITEM = ITEMS.registerSimpleBlockItem(GRUBENLAMPE, new Item.Properties().rarity(Rarity.RARE));
    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fantasyserver.fremde.kryptid.SpurBlockEntity>> SPUR_BE =
            BLOCK_ENTITIES.register("spur", () -> BlockEntityType.Builder.of(fantasyserver.fremde.kryptid.SpurBlockEntity::new, SPUR.get(), KADAVER.get()).build(null));
    public static final DeferredBlock<fantasyserver.fremde.kryptid.LichtnischeBlock> LICHTNISCHE = BLOCKS.register("lichtnische",
            () -> new fantasyserver.fremde.kryptid.LichtnischeBlock(BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.PACKED_MUD)
                    .noLootTable().noOcclusion()));
    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fantasyserver.fremde.kryptid.LichtnischeBlockEntity>> LICHTNISCHE_BE =
            BLOCK_ENTITIES.register("lichtnische", () -> BlockEntityType.Builder.of(fantasyserver.fremde.kryptid.LichtnischeBlockEntity::new,
                    LICHTNISCHE.get()).build(null));
    public static final DeferredItem<BlockItem> LICHTNISCHE_ITEM = ITEMS.registerSimpleBlockItem(LICHTNISCHE);
    public static final DeferredBlock<fantasyserver.fremde.kryptid.KreuzstumpfBlock> KREUZSTUMPF = BLOCKS.register("kreuzstumpf",
            () -> new fantasyserver.fremde.kryptid.KreuzstumpfBlock(BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.OAK_LOG)
                    .mapColor(MapColor.WOOD)));   // Stamm-Farbe haengt sonst an AXIS, die der Stumpf nicht hat
    public static final DeferredItem<BlockItem> KREUZSTUMPF_ITEM = ITEMS.registerSimpleBlockItem(KREUZSTUMPF);
    /** Schuppentotem: Mitte eines Lagers der Schupplinge (12-drachen.md, Abschnitt 5). */
    public static final DeferredBlock<fantasyserver.fremde.drache.SchuppentotemBlock> SCHUPPENTOTEM = BLOCKS.register("schuppentotem",
            () -> new fantasyserver.fremde.drache.SchuppentotemBlock(BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.OAK_PLANKS)
                    .noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));
    public static final DeferredItem<BlockItem> SCHUPPENTOTEM_ITEM = ITEMS.registerSimpleBlockItem(SCHUPPENTOTEM);
    /** Drachenhort: Goldhaufen unter einem echten Drachen (12-drachen.md, Abschnitt 12). Nur in der Welt, kein Gegenstand. */
    public static final DeferredBlock<fantasyserver.fremde.drache.DrachenhortBlock> DRACHENHORT = BLOCKS.register("drachenhort",
            () -> new fantasyserver.fremde.drache.DrachenhortBlock(BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(1.5f)
                    .sound(SoundType.METAL).noOcclusion().noLootTable().lightLevel(s -> 4)
                    .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));
    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fantasyserver.fremde.drache.DrachenhortBlockEntity>> DRACHENHORT_BE =
            BLOCK_ENTITIES.register("drachenhort", () -> BlockEntityType.Builder.of(fantasyserver.fremde.drache.DrachenhortBlockEntity::new, DRACHENHORT.get()).build(null));
    /** Siegelstein der Drachenheiligtuemer (13-echte-drachen.md, Abschnitt 18), nur in der Welt. */
    public static final DeferredBlock<fantasyserver.fremde.drache.SiegelsteinBlock> SIEGELSTEIN = BLOCKS.register("siegelstein",
            () -> new fantasyserver.fremde.drache.SiegelsteinBlock(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(12f, 9f)
                    .sound(SoundType.DEEPSLATE_BRICKS).noOcclusion().noLootTable()
                    .lightLevel(s -> s.getValue(fantasyserver.fremde.drache.SiegelsteinBlock.GEBROCHEN) ? 0 : 9)
                    .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));
    public static final DeferredBlock<fantasyserver.fremde.drache.DracheneiBlock> DRACHENEI = BLOCKS.register("drachenei",
            () -> new fantasyserver.fremde.drache.DracheneiBlock(fantasyserver.fremde.drache.Drachenelement.FEUER, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(1f, 9f)
                    .sound(SoundType.STONE).noOcclusion().randomTicks().lightLevel(s -> 3)
                    .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));
    public static final DeferredItem<BlockItem> DRACHENEI_ITEM = ITEMS.registerSimpleBlockItem(DRACHENEI, new Item.Properties().rarity(Rarity.EPIC).stacksTo(1).fireResistant());
    public static final DeferredBlock<fantasyserver.fremde.drache.DracheneiBlock> ERDDRACHENEI = BLOCKS.register("erddrachenei",
            () -> new fantasyserver.fremde.drache.DracheneiBlock(fantasyserver.fremde.drache.Drachenelement.ERDE, BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
                    .strength(1f, 9f).sound(SoundType.STONE).noOcclusion().randomTicks().pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));
    public static final DeferredItem<BlockItem> ERDDRACHENEI_ITEM = ITEMS.registerSimpleBlockItem(ERDDRACHENEI, new Item.Properties().rarity(Rarity.EPIC).stacksTo(1).fireResistant());
    public static final DeferredBlock<fantasyserver.fremde.drache.DracheneiBlock> WASSERDRACHENEI = BLOCKS.register("wasserdrachenei",
            () -> new fantasyserver.fremde.drache.DracheneiBlock(fantasyserver.fremde.drache.Drachenelement.WASSER, BlockBehaviour.Properties.of().mapColor(MapColor.WATER)
                    .strength(1f, 9f).sound(SoundType.STONE).noOcclusion().randomTicks().pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));
    public static final DeferredItem<BlockItem> WASSERDRACHENEI_ITEM = ITEMS.registerSimpleBlockItem(WASSERDRACHENEI, new Item.Properties().rarity(Rarity.EPIC).stacksTo(1).fireResistant());
    public static final DeferredBlock<fantasyserver.fremde.drache.DracheneiBlock> LUFTDRACHENEI = BLOCKS.register("luftdrachenei",
            () -> new fantasyserver.fremde.drache.DracheneiBlock(fantasyserver.fremde.drache.Drachenelement.LUFT, BlockBehaviour.Properties.of().mapColor(MapColor.SNOW)
                    .strength(1f, 9f).sound(SoundType.STONE).noOcclusion().randomTicks().pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));
    public static final DeferredItem<BlockItem> LUFTDRACHENEI_ITEM = ITEMS.registerSimpleBlockItem(LUFTDRACHENEI, new Item.Properties().rarity(Rarity.EPIC).stacksTo(1).fireResistant());
    public static final DeferredBlock<fantasyserver.fremde.drache.DracheneiBlock> LICHTDRACHENEI = BLOCKS.register("lichtdrachenei",
            () -> new fantasyserver.fremde.drache.DracheneiBlock(fantasyserver.fremde.drache.Drachenelement.LICHT, BlockBehaviour.Properties.of().mapColor(MapColor.GOLD)
                    .strength(1f, 9f).sound(SoundType.STONE).noOcclusion().randomTicks().pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));
    public static final DeferredItem<BlockItem> LICHTDRACHENEI_ITEM = ITEMS.registerSimpleBlockItem(LICHTDRACHENEI, new Item.Properties().rarity(Rarity.EPIC).stacksTo(1).fireResistant());
    public static final DeferredBlock<fantasyserver.fremde.drache.DracheneiBlock> SCHATTENDRACHENEI = BLOCKS.register("schattendrachenei",
            () -> new fantasyserver.fremde.drache.DracheneiBlock(fantasyserver.fremde.drache.Drachenelement.DUNKELHEIT, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK)
                    .strength(1f, 9f).sound(SoundType.STONE).noOcclusion().randomTicks().pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));
    public static final DeferredItem<BlockItem> SCHATTENDRACHENEI_ITEM = ITEMS.registerSimpleBlockItem(SCHATTENDRACHENEI, new Item.Properties().rarity(Rarity.EPIC).stacksTo(1).fireResistant());
    /** Wyrmei aus den Wuestentempeln und das Nest des Schwingdrachen (13-echte-drachen.md, Abschnitt 17). */
    public static final DeferredBlock<fantasyserver.fremde.drache.WyrmeiBlock> WYRMEI = BLOCKS.register("wyrmei",
            () -> new fantasyserver.fremde.drache.WyrmeiBlock(BlockBehaviour.Properties.of().mapColor(MapColor.SAND)
                    .strength(1f, 9f).sound(SoundType.STONE).noOcclusion().randomTicks().pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));
    public static final DeferredItem<BlockItem> WYRMEI_ITEM = ITEMS.registerSimpleBlockItem(WYRMEI, new Item.Properties().rarity(Rarity.RARE).stacksTo(1));
    public static final DeferredBlock<fantasyserver.fremde.drache.SchwingennestBlock> SCHWINGENNEST = BLOCKS.register("schwingennest",
            () -> new fantasyserver.fremde.drache.SchwingennestBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(0.8f)
                    .sound(SoundType.WOOD).noOcclusion().noLootTable().randomTicks().pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));
    /** Nest der Windreisser und Sturmschwingen (06-flugbann.md, Abschnitt 10). */
    public static final DeferredBlock<fantasyserver.fremde.flug.GreifenhorstBlock> GREIFENHORST = BLOCKS.register("greifenhorst",
            () -> new fantasyserver.fremde.flug.GreifenhorstBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.2f)
                    .sound(SoundType.WOOD).noOcclusion().randomTicks().pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));
    public static final DeferredItem<Fangsack> FANGSACK = ITEMS.registerItem("fangsack", p -> new Fangsack(p, false), new Item.Properties());
    public static final DeferredItem<Fangsack> FANGSACK_VOLL = ITEMS.registerItem("fangsack_voll", p -> new Fangsack(p, true), new Item.Properties());

    public static final DeferredBlock<KnochenhortBlock> KNOCHENHORT = BLOCKS.register("knochenhort",
            () -> new KnochenhortBlock(BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(0.6f).sound(SoundType.BONE_BLOCK)
                    .noOcclusion()));
    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<KnochenhortBlockEntity>> KNOCHENHORT_BE =
            BLOCK_ENTITIES.register("knochenhort", () -> BlockEntityType.Builder.of(KnochenhortBlockEntity::new, KNOCHENHORT.get()).build(null));

    /**
     * Vogelscheuche: haelt Aschkraehen von reifen Feldern fern (docs/fremde/02-wesen.md, Aschkraehen).
     */
    public static final DeferredBlock<VogelscheucheBlock> VOGELSCHEUCHE = BLOCKS.register("vogelscheuche",
            () -> new VogelscheucheBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_YELLOW).strength(0.8f).sound(SoundType.GRASS)
                    .noOcclusion().ignitedByLava()));
    public static final DeferredItem<BlockItem> VOGELSCHEUCHE_ITEM = ITEMS.registerSimpleBlockItem(VOGELSCHEUCHE);
    public static final DeferredHolder<PoiType, PoiType> VOGELSCHEUCHE_POI = POI.register("vogelscheuche",
            () -> new PoiType(ImmutableSet.copyOf(VOGELSCHEUCHE.get().getStateDefinition().getPossibleStates()), 0, 1));

    public static final DeferredHolder<PoiType, PoiType> STROHWAECHTERKOPF_POI = POI.register("strohwaechterkopf",
            () -> new PoiType(ImmutableSet.copyOf(STROHWAECHTERKOPF.get().getStateDefinition().getPossibleStates()), 0, 1));

    // ---------------------------------------------------------------- Welle 4e (Fremdfuersten)

    /** Dornenkoenigin: Dornen und Ranken koennen dem Traeger nichts anhaben. */
    public static final DeferredItem<Fuerstenschatz> DORNENKRONE = fuerstenschatz("dornenkrone");
    /** Glutwurm: Feuer schadet dem Traeger nicht (Lava schon). */
    public static final DeferredItem<Fuerstenschatz> GLUTKERN = fuerstenschatz("glutkern");
    /** Kraehenfuerst: keine Blindheit, keine Dunkelheit. */
    public static final DeferredItem<Fuerstenschatz> KRAEHENAUGE = fuerstenschatz("kraehenauge");
    /** Weisser Leitwolf: keine Unterkuehlung, kein Erfrieren. */
    public static final DeferredItem<Fuerstenschatz> LEITWOLFZAHN = fuerstenschatz("leitwolfzahn");
    public static final List<DeferredItem<Fuerstenschatz>> FUERSTENSCHAETZE = List.of(DORNENKRONE, GLUTKERN, KRAEHENAUGE, LEITWOLFZAHN);
    /** Blasse Maske (Koenig in Gelb): immun gegen Entrueckung (08, Abschnitt 6.2). Wirkung in Entrueckung.grenze. */
    public static final DeferredItem<Talisman> BLASSE_MASKE = ITEMS.registerItem("blasse_maske", Talisman::new, new Item.Properties().rarity(Rarity.EPIC));
    /** Gelbes Zeichen (Koenig in Gelb): Aberrationen und Jenseitige verschonen den Traeger, Preis Entrueckung I. Wirkung in Koenig. */
    public static final DeferredItem<Talisman> GELBES_ZEICHEN = ITEMS.registerItem("gelbes_zeichen", Talisman::new, new Item.Properties().rarity(Rarity.EPIC));

    private static DeferredItem<Fuerstenschatz> fuerstenschatz(final String name)
    {
        return ITEMS.register(name, () -> new Fuerstenschatz(name, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()));
    }

    private FremdeItems()
    {
    }

    // ---------------------------------------------------------------- Welle 2d (seltene Arten der Wildnis)

    /** Nordlichtwolf: Farbstoff (gruen und violett), Material fuer spaetere Winterkleidung. */
    public static final DeferredItem<Item> NORDLICHTFELL = ITEMS.registerSimpleItem("nordlichtfell", new Item.Properties().rarity(Rarity.UNCOMMON));
    /** Koeniginhummel, mit Dornenbluete gefuettert: saettigt stark, kurz Regeneration II. */
    public static final DeferredItem<Item> GELEE_ROYALE = ITEMS.registerSimpleItem("gelee_royale", new Item.Properties().rarity(Rarity.UNCOMMON).food(
            new net.minecraft.world.food.FoodProperties.Builder().nutrition(8).saturationModifier(1.0f)
                    .effect(() -> new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.REGENERATION, 160, 1), 1f)
                    .build()));
    /** Sternfalter: ergibt Glowstonestaub. */
    public static final DeferredItem<Item> STERNSTAUB = ITEMS.registerSimpleItem("sternstaub");
    /** Frostmotte: Zutat der Reiflaterne. */
    public static final DeferredItem<Item> REIFSTAUB = ITEMS.registerSimpleItem("reifstaub");
    /** Haintraeger, erlegt: Material fuer spaetere Ruestung. */
    public static final DeferredItem<Item> URALTPANZER = ITEMS.registerSimpleItem("uraltpanzer", new Item.Properties().rarity(Rarity.EPIC).stacksTo(16));

    /** Kaltes Licht (Stufe 11): Schnee und Eis schmelzen nicht. */
    public static final DeferredBlock<net.minecraft.world.level.block.LanternBlock> REIFLATERNE = BLOCKS.register("reiflaterne",
            () -> new net.minecraft.world.level.block.LanternBlock(BlockBehaviour.Properties.of().mapColor(MapColor.ICE).forceSolidOn().strength(3.5f)
                    .sound(SoundType.LANTERN).lightLevel(s -> 11).noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)));
    public static final DeferredItem<BlockItem> REIFLATERNE_ITEM = ITEMS.registerSimpleBlockItem(REIFLATERNE);
    /** Rauchstaub: warnt vor Feindlichen in der Naehe. */
    public static final DeferredBlock<FalterlaterneBlock> FALTERLATERNE = BLOCKS.register("falterlaterne",
            () -> new FalterlaterneBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).forceSolidOn().strength(3.5f).sound(SoundType.LANTERN)
                    .lightLevel(FalterlaterneBlock::licht).noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)));
    public static final DeferredItem<BlockItem> FALTERLATERNE_ITEM = ITEMS.registerSimpleBlockItem(FALTERLATERNE);

    /** Geliehene Stimme: merkt sich einen Ruf und gibt ihn wieder. */
    public static final DeferredBlock<StimmenglasBlock> STIMMENGLAS = BLOCKS.register("stimmenglas",
            () -> new StimmenglasBlock(BlockBehaviour.Properties.of().strength(0.3f).sound(SoundType.GLASS).noLootTable().noOcclusion()
                    .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)));
    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StimmenglasBlockEntity>> STIMMENGLAS_BE =
            BLOCK_ENTITIES.register("stimmenglas", () -> BlockEntityType.Builder.of(StimmenglasBlockEntity::new, STIMMENGLAS.get()).build(null));
    /** Schale im Suendenbruch. Unzerstoerbar wie ein Altar, sonst laege der Bock fuer immer da. */
    public static final DeferredBlock<fantasyserver.fremde.fuerst.BussschaleBlock> BUSSSCHALE = BLOCKS.register("bussschale",
            () -> new fantasyserver.fremde.fuerst.BussschaleBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(-1, 3_600_000).noLootTable().noOcclusion()
                    .sound(SoundType.POLISHED_DEEPSLATE).pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)
                    .lightLevel(z -> switch (z.getValue(fantasyserver.fremde.fuerst.BussschaleBlock.ZUSTAND)) { case SCHLAF -> 7; case WACH -> 13; case LEER -> 0; })));
    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fantasyserver.fremde.fuerst.BussschaleBlockEntity>> BUSSSCHALE_BE =
            BLOCK_ENTITIES.register("bussschale", () -> BlockEntityType.Builder.of(fantasyserver.fremde.fuerst.BussschaleBlockEntity::new, BUSSSCHALE.get()).build(null));
    public static final DeferredItem<BlockItem> BUSSSCHALE_ITEM = ITEMS.registerSimpleBlockItem(BUSSSCHALE, new Item.Properties().rarity(Rarity.EPIC));
    /** Kette der Traegheit. Gibt es nur im Kampf, deshalb ohne Gegenstand. */
    public static final DeferredBlock<fantasyserver.fremde.fuerst.BussketteBlock> BUSSKETTE = BLOCKS.register("busskette",
            () -> new fantasyserver.fremde.fuerst.BussketteBlock(BlockBehaviour.Properties.of().forceSolidOn().strength(1.5f, 6).noLootTable().noOcclusion().sound(SoundType.CHAIN)
                    .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)));
    /** Grundstein der unfertigen Stadt, unzerstoerbar wie die Schale des Suendenbocks. */
    public static final DeferredBlock<fantasyserver.fremde.fuerst.GrundsteinBlock> GRUNDSTEIN = BLOCKS.register("grundstein",
            () -> new fantasyserver.fremde.fuerst.GrundsteinBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_MAGENTA).strength(-1, 3_600_000).noLootTable().noOcclusion()
                    .sound(SoundType.STONE).pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)
                    .lightLevel(z -> switch (z.getValue(fantasyserver.fremde.fuerst.GrundsteinBlock.ZUSTAND)) { case WARTET -> 7; case WACH -> 13; case LEER -> 0; })));
    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<fantasyserver.fremde.fuerst.GrundsteinBlockEntity>> GRUNDSTEIN_BE =
            BLOCK_ENTITIES.register("grundstein", () -> BlockEntityType.Builder.of(fantasyserver.fremde.fuerst.GrundsteinBlockEntity::new, GRUNDSTEIN.get()).build(null));
    public static final DeferredItem<BlockItem> GRUNDSTEIN_ITEM = ITEMS.registerSimpleBlockItem(GRUNDSTEIN, new Item.Properties().rarity(Rarity.EPIC));
    /** Boden des Bauplatzes und die Steine, aus denen dort gebaut wird. Nur in der unfertigen Stadt, deshalb ohne Gegenstand. */
    public static final DeferredBlock<fantasyserver.fremde.fuerst.BauplatteBlock> BAUPLATTE = BLOCKS.register("bauplatte",
            () -> new fantasyserver.fremde.fuerst.BauplatteBlock(BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(-1, 3_600_000).noLootTable().sound(SoundType.STONE)
                    .isValidSpawn((z, l, p, t) -> false).pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)
                    .lightLevel(z -> switch (z.getValue(fantasyserver.fremde.fuerst.BauplatteBlock.ZUSTAND)) { case HELL -> 9; case ROT -> 3; default -> 0; })));
    public static final DeferredBlock<fantasyserver.fremde.fuerst.BauwerkBlock> BAUWERK = BLOCKS.register("bauwerk",
            () -> new fantasyserver.fremde.fuerst.BauwerkBlock(BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(-1, 3_600_000).noLootTable().sound(SoundType.STONE)
                    .isValidSpawn((z, l, p, t) -> false).isSuffocating((z, l, p) -> false).pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)
                    .lightLevel(z -> z.getValue(fantasyserver.fremde.fuerst.BauwerkBlock.ART) == fantasyserver.fremde.fuerst.BauwerkBlock.Art.LICHT ? 13 : 0)));
    public static final DeferredItem<BlockItem> STIMMENGLAS_ITEM = ITEMS.registerSimpleBlockItem(STIMMENGLAS, new Item.Properties().stacksTo(16).rarity(Rarity.RARE));

    /** Hainbluete (Haintraeger, gepflueckt): laesst Feldfruechte und Setzlinge in der Naehe schneller wachsen. */
    public static final DeferredBlock<HainbluetenBlock> HAINBLUETE = BLOCKS.register("hainbluete",
            () -> new HainbluetenBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PINK).noCollission().instabreak().randomTicks()
                    .sound(SoundType.AZALEA).offsetType(BlockBehaviour.OffsetType.XZ)
                    .pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)));
    public static final DeferredItem<BlockItem> HAINBLUETE_ITEM = ITEMS.registerSimpleBlockItem(HAINBLUETE, new Item.Properties().rarity(Rarity.RARE));

    // ---------------------------------------------------------------- Welle 3a (Tiefe Fremde, Landwesen)

    /** Aschbaer: Material fuer warme Ruestung. */
    public static final DeferredItem<Item> BAERENFELL = ITEMS.registerSimpleItem("baerenfell");
    /** Bernsteinkaefer: Material fuer Schmuck, Besatz und Zierbloecke. */
    public static final DeferredItem<Item> BERNSTEINSPLITTER = ITEMS.registerSimpleItem("bernsteinsplitter");
    /** Glutschakal: Material fuer Kleidung gegen Hitze. */
    public static final DeferredItem<Item> GLUTFELL = ITEMS.registerSimpleItem("glutfell");
    /** Glutmade: Brennstoff, brennt doppelt so lange wie Kohle (data/neoforge/data_maps/item/furnace_fuels.json). */
    public static final DeferredItem<Item> GLUTSCHLEIM = ITEMS.registerSimpleItem("glutschleim");

    /**
     * Honigvorrat des Aschbaeren im Winterschlaf. Ohne Item: entsteht nur neben einem schlafenden Baeren.
     */
    public static final DeferredBlock<HonigvorratBlock> HONIGVORRAT = BLOCKS.register("honigvorrat",
            () -> new HonigvorratBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(0.5f).sound(SoundType.HONEY_BLOCK)
                    .noOcclusion()));

    // ---------------------------------------------------------------- Welle 3b (Geister und Untergrund)

    /** Fluesterer: laesst Wesen in der Naehe kurz durch Waende leuchten. */
    public static final DeferredItem<Fluesterstaub> FLUESTERSTAUB = ITEMS.register("fluesterstaub", () -> new Fluesterstaub(new Item.Properties().stacksTo(16)));
    /** Schneegeist: Zutat fuer Frostwaffen und Kaelteschutz. */
    public static final DeferredItem<Item> FROSTESSENZ = ITEMS.registerSimpleItem("frostessenz");
    /** Flimmergeist: Zutat fuer einen Trank gegen Hitze. */
    public static final DeferredItem<Item> FLIMMERSTAUB = ITEMS.registerSimpleItem("flimmerstaub");
    /** Weidenmutter: Regeneration in Naturbiomen (Curios-Talisman oder Nebenhand). */
    public static final DeferredItem<Weidenherz> WEIDENHERZ = ITEMS.register("weidenherz",
            () -> new Weidenherz(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    /** Tiefenschleicher: tragbares Licht (mit LambDynamicLights), das Tiefenschleicher nicht anlockt. */
    public static final DeferredItem<Item> LEUCHTDRUESE = ITEMS.registerSimpleItem("leuchtdruese");

    // ---------------------------------------------------------------- Welle 3c (Wasser und Himmel)

    /** Gezeitenschlinge: Zutat fuer Ausruestung mit Unterwasser-Atmung und Druckschutz. */
    public static final DeferredItem<Item> GEZEITENPERLE = ITEMS.registerSimpleItem("gezeitenperle", new Item.Properties().rarity(Rarity.UNCOMMON));
    /** Glimmaal: Licht in der Hand, das auch unter Wasser leuchtet (mit LambDynamicLights). */
    public static final DeferredItem<Item> GLIMMHAUT = ITEMS.registerSimpleItem("glimmhaut");
    /** Wolkenrochen: Zutat fuer den Trank des Langsamen Falls (Braustand). */
    public static final DeferredItem<Item> WOLKENHAUT = ITEMS.registerSimpleItem("wolkenhaut");

    /**
     * Nest des Sturmfalken. Ohne Item: entsteht nur, wenn ein Sturmfalke spawnt.
     */
    public static final DeferredBlock<FalkennestBlock> FALKENNEST = BLOCKS.register("falkennest",
            () -> new FalkennestBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(0.5f).sound(SoundType.GRASS)
                    .noOcclusion().ignitedByLava()));
    public static final DeferredHolder<PoiType, PoiType> FALKENNEST_POI = POI.register("falkennest",
            () -> new PoiType(ImmutableSet.copyOf(FALKENNEST.get().getStateDefinition().getPossibleStates()), 0, 1));
    /** Falkenei: schluepft in der Naehe eines Spielers und praegt sich auf ihn (zahmer Sturmfalke). */
    public static final DeferredBlock<FalkeneiBlock> FALKENEI = BLOCKS.register("falkenei",
            () -> new FalkeneiBlock(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_WHITE).strength(0.5f).sound(SoundType.METAL)
                    .randomTicks().noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY)));
    public static final DeferredItem<BlockItem> FALKENEI_ITEM = ITEMS.registerSimpleBlockItem(FALKENEI,
            new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON));

    // Welle 3d: seltene Arten der Tiefen Fremde (docs/fremde/03-bestiarium.md, Abschnitt 5c)
    /** Goldhorn: ergibt Goldnuggets (Rezept). */
    public static final DeferredItem<Item> GOLDHORNSPAENE = ITEMS.registerSimpleItem("goldhornspaene", new Item.Properties().rarity(Rarity.UNCOMMON));
    /** Perlmuttschlinge: Deko-Block. */
    public static final DeferredBlock<Block> PERLMUTT = BLOCKS.registerSimpleBlock("perlmutt",
            BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_WHITE).strength(1.5f, 6f).sound(SoundType.CALCITE)
                    .requiresCorrectToolForDrops());
    public static final DeferredItem<BlockItem> PERLMUTT_ITEM = ITEMS.registerSimpleBlockItem(PERLMUTT);
    /** Moosmorchel: auf Moos gestreut waechst Gruenes, unter Moosdecken haengen Leuchtbeeren. */
    public static final DeferredItem<MorchelsporenItem> MORCHELSPOREN = ITEMS.registerItem("morchelsporen", MorchelsporenItem::new,
            new Item.Properties().rarity(Rarity.UNCOMMON));
    /** Neumondqualle, beruehrt: seltenes Schmuck- und Verzauberungsmaterial. */
    public static final DeferredItem<Item> TIEFENPERLE = ITEMS.registerSimpleItem("tiefenperle", new Item.Properties().rarity(Rarity.UNCOMMON));
    /** Neumondqualle, erlegt: maechtiges Material. */
    public static final DeferredItem<Item> QUALLENKRONE = ITEMS.registerSimpleItem("quallenkrone", new Item.Properties().rarity(Rarity.RARE).stacksTo(16));
    /** Weissfalken-Ei: schluepft als Weissfalke. */
    public static final DeferredBlock<FalkeneiBlock> WEISSFALKENEI = BLOCKS.register("weissfalkenei",
            () -> new FalkeneiBlock(BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(0.5f).sound(SoundType.METAL)
                    .randomTicks().noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.DESTROY), true));
    public static final DeferredItem<BlockItem> WEISSFALKENEI_ITEM = ITEMS.registerSimpleBlockItem(WEISSFALKENEI,
            new Item.Properties().stacksTo(16).rarity(Rarity.RARE));

    // Welle 4a: Das Unbekannte, Landwesen (docs/fremde/02-wesen.md, Ring 4)
    /** Riese: Baumaterial (Riesenknochenblock) und spaeter schwere Werkzeuge. */
    public static final DeferredItem<Item> RIESENKNOCHEN = ITEMS.registerSimpleItem("riesenknochen", new Item.Properties().rarity(Rarity.UNCOMMON));
    /** Deko-Block aus Riesenknochen, wie ein Knochenblock in drei Richtungen setzbar. */
    public static final DeferredBlock<net.minecraft.world.level.block.RotatedPillarBlock> RIESENKNOCHENBLOCK = BLOCKS.register("riesenknochenblock",
            () -> new net.minecraft.world.level.block.RotatedPillarBlock(BlockBehaviour.Properties.of().mapColor(MapColor.SAND)
                    .strength(2.5f, 6f).sound(SoundType.BONE_BLOCK).requiresCorrectToolForDrops()));
    public static final DeferredItem<BlockItem> RIESENKNOCHENBLOCK_ITEM = ITEMS.registerSimpleBlockItem(RIESENKNOCHENBLOCK);
    /** Firnbaer: der staerkste Kaelteschutz. */
    public static final DeferredItem<Item> FIRNPELZ = ITEMS.registerSimpleItem("firnpelz", new Item.Properties().rarity(Rarity.UNCOMMON));

    // Welle 4b: Zutaten
    /** Wandler: Tarnungsruestung, Monster bemerken den Spieler spaeter. */
    public static final DeferredItem<Item> WANDLERHAUT = ITEMS.registerSimpleItem("wandlerhaut", new Item.Properties().rarity(Rarity.UNCOMMON));
    /** Eisweber: leichte Ruestung und Boegen. */
    public static final DeferredItem<Item> FROSTSEIDE = ITEMS.registerSimpleItem("frostseide", new Item.Properties().rarity(Rarity.UNCOMMON));
    /** Schattenlaeufer: Ausruestung mit kurzem Teleport. */
    public static final DeferredItem<Item> SCHATTENESSENZ = ITEMS.registerSimpleItem("schattenessenz", new Item.Properties().rarity(Rarity.RARE));
    /** Kristallhaeuter: Verzauberung und Schmuck. */
    public static final DeferredItem<Item> KRISTALLSPLITTER = ITEMS.registerSimpleItem("kristallsplitter", new Item.Properties().rarity(Rarity.UNCOMMON));
    /** Sturmschwinge: ein seltener Fund, Material fuer den Sturmfaecher (docs/fremde/07-ausruestung.md). */
    public static final DeferredItem<Item> STURMSCHWINGENFEDER = ITEMS.registerSimpleItem("sturmschwingenfeder", new Item.Properties().rarity(Rarity.RARE));
    /** Prachtlaeufer: leuchtend tuerkise Feder, Schmuck und Schreibfeder. */
    public static final DeferredItem<Item> PRACHTFEDER = ITEMS.registerSimpleItem("prachtfeder", new Item.Properties().rarity(Rarity.UNCOMMON));
    /** Prismenhaeuter: klarer, leuchtender Kristall, als Block gebrochen. */
    public static final DeferredBlock<Block> PRISMENKRISTALL = BLOCKS.registerSimpleBlock("prismenkristall",
            BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).strength(1.5f, 6f).sound(SoundType.AMETHYST)
                    .lightLevel(zustand -> 12).requiresCorrectToolForDrops());
    public static final DeferredItem<BlockItem> PRISMENKRISTALL_ITEM = ITEMS.registerSimpleBlockItem(PRISMENKRISTALL);
    /** Sternenrochen, beruehrt: Andenken an die Begegnung. */
    public static final DeferredItem<Item> STERNENSCHUPPE = ITEMS.registerSimpleItem("sternenschuppe", new Item.Properties().rarity(Rarity.RARE));
    /** Sternenrochen, erlegt: maechtiges Material. */
    public static final DeferredItem<Item> STERNENHAUT = ITEMS.registerSimpleItem("sternenhaut", new Item.Properties().rarity(Rarity.EPIC).stacksTo(16));

    // Ueber den Wolken
    /** Schaefchenwolke, geschoren: kurzer Langsamer Fall. */
    public static final DeferredItem<Wolkenflaum> WOLKENFLAUM = ITEMS.registerItem("wolkenflaum", Wolkenflaum::new);
    /** Wolkenwal, Geschenk fuer Mitreisende oder erlegt: ruft hoch oben einen Wolkenwal. */
    public static final DeferredItem<Himmelsambra> HIMMELSAMBRA = ITEMS.registerItem("himmelsambra", Himmelsambra::new,
            new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON));

    public static final DeferredItem<Item> NAHTGARN = ITEMS.registerSimpleItem("nahtgarn", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> GLIEDERKNOCHEN = ITEMS.registerSimpleItem("gliederknochen", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> TAUSCHHAUT = ITEMS.registerSimpleItem("tauschhaut", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> BRUTDRUESE = ITEMS.registerSimpleItem("brutdruese", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> SCHWEREKERN = ITEMS.registerSimpleItem("schwerekern", new Item.Properties().rarity(Rarity.RARE));
    public static final DeferredItem<Item> ZEHRFASER = ITEMS.registerSimpleItem("zehrfaser", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> GELBES_TUCH = ITEMS.registerSimpleItem("gelbes_tuch", new Item.Properties().rarity(Rarity.RARE));
    public static final DeferredItem<Chorstein> CHORSTEIN = ITEMS.registerItem("chorstein", Chorstein::new, new Item.Properties().rarity(Rarity.RARE));
    public static final DeferredItem<Item> TRAUMKERN = ITEMS.registerSimpleItem("traumkern", new Item.Properties().rarity(Rarity.EPIC));
    public static final DeferredItem<Stueck> STUECK = ITEMS.registerItem("stueck", Stueck::new, new Item.Properties().rarity(Rarity.EPIC));
    public static final DeferredItem<Einladung> EINLADUNG = ITEMS.registerItem("einladung", Einladung::new, new Item.Properties().rarity(Rarity.RARE));
    public static final DeferredItem<Item> MANTELFETZEN = ITEMS.registerSimpleItem("mantelfetzen", new Item.Properties().rarity(Rarity.EPIC));
    public static final DeferredItem<Item> SCHRATHAAR = ITEMS.registerSimpleItem("schrathaar", new Item.Properties());
    public static final DeferredItem<Holzspaene> HOLZSPAENE = ITEMS.registerItem("holzspaene", Holzspaene::new, new Item.Properties());
    public static final DeferredItem<Klagtraenen> KLAGTRAENEN = ITEMS.registerItem("klagtraenen", Klagtraenen::new, new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> TATZELWURMSCHUPPE = ITEMS.registerSimpleItem("tatzelwurmschuppe", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Berglaub> RUEBEZAHLS_LAUB = ITEMS.registerItem("ruebezahls_laub", Berglaub::new, new Item.Properties().rarity(Rarity.RARE));
    public static final DeferredItem<Item> GRUBENSEIDE = ITEMS.registerSimpleItem("grubenseide", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> GLOCKENSEIDE = ITEMS.registerSimpleItem("glockenseide", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> OLMHAUT = ITEMS.registerSimpleItem("olmhaut", new Item.Properties().rarity(Rarity.RARE));
    public static final DeferredItem<Unkenkrone> UNKENKRONE = ITEMS.registerItem("unkenkrone", Unkenkrone::new, new Item.Properties().rarity(Rarity.EPIC));
    public static final DeferredItem<Item> RASSELBOCKGEWEIH = ITEMS.registerSimpleItem("rasselbockgeweih", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Feenstaub> FEENSTAUB = ITEMS.registerItem("feenstaub", Feenstaub::new, new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<FeeImGlas> FEE_IM_GLAS = ITEMS.registerItem("fee_im_glas", FeeImGlas::new, new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Huehnergott> HUEHNERGOTT = ITEMS.registerItem("huehnergott", Huehnergott::new, new Item.Properties());
    public static final DeferredItem<Item> SEGELHAUT = ITEMS.registerSimpleItem("segelhaut", new Item.Properties());
    public static final DeferredItem<Item> SALAMANDERHAUT = ITEMS.registerSimpleItem("salamanderhaut", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> LINDWURMSCHUPPE = ITEMS.registerSimpleItem("lindwurmschuppe", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> WURMZAHN = ITEMS.registerSimpleItem("wurmzahn", new Item.Properties().rarity(Rarity.RARE));
    public static final DeferredItem<Item> SCHWINGENLEDER = ITEMS.registerSimpleItem("schwingenleder", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> DRACHENSTACHEL = ITEMS.registerSimpleItem("drachenstachel", new Item.Properties().rarity(Rarity.RARE));
    public static final DeferredItem<fantasyserver.fremde.drache.Drachenherz> DRACHENHERZ = ITEMS.registerItem("drachenherz", fantasyserver.fremde.drache.Drachenherz::new, new Item.Properties().rarity(Rarity.EPIC));
    public static final DeferredItem<Item> DRACHENSCHUPPE = ITEMS.registerSimpleItem("drachenschuppe", new Item.Properties().rarity(Rarity.RARE));
    public static final DeferredItem<fantasyserver.fremde.drache.Drachenblut> DRACHENBLUT = ITEMS.registerItem("drachenblut", fantasyserver.fremde.drache.Drachenblut::new, new Item.Properties().rarity(Rarity.RARE));
    public static final DeferredItem<Basiliskenauge> BASILISKENAUGE = ITEMS.registerItem("basiliskenauge", Basiliskenauge::new, new Item.Properties().rarity(Rarity.RARE));
    public static final DeferredItem<Item> ERDSCHUPPE = ITEMS.registerSimpleItem("erdschuppe", new Item.Properties().rarity(Rarity.RARE));
    public static final DeferredItem<fantasyserver.fremde.drache.Drachenzaumzeug> DRACHENZAUMZEUG = ITEMS.registerItem("drachenzaumzeug",
            fantasyserver.fremde.drache.Drachenzaumzeug::new, new Item.Properties().rarity(Rarity.RARE).stacksTo(1));
    public static final DeferredItem<Item> WASSERSCHUPPE = ITEMS.registerSimpleItem("wasserschuppe", new Item.Properties().rarity(Rarity.RARE));
    public static final DeferredItem<Item> LUFTSCHUPPE = ITEMS.registerSimpleItem("luftschuppe", new Item.Properties().rarity(Rarity.RARE));
    public static final DeferredItem<Item> LICHTSCHUPPE = ITEMS.registerSimpleItem("lichtschuppe", new Item.Properties().rarity(Rarity.RARE));
    public static final DeferredItem<Item> SCHATTENSCHUPPE = ITEMS.registerSimpleItem("schattenschuppe", new Item.Properties().rarity(Rarity.RARE));
    public static final DeferredItem<Item> WYRMKRALLE = ITEMS.registerSimpleItem("wyrmkralle", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> RUSSFELL = ITEMS.registerSimpleItem("russfell", new Item.Properties().rarity(Rarity.COMMON));
    public static final DeferredItem<Item> RAUCHFLEISCH = ITEMS.registerSimpleItem("rauchfleisch", new Item.Properties().food(
            new net.minecraft.world.food.FoodProperties.Builder().nutrition(6).saturationModifier(0.6f).build()));
    public static final DeferredItem<Item> KETTENGLIED = ITEMS.registerSimpleItem("kettenglied", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> SCHLACKENKRUSTE = ITEMS.registerSimpleItem("schlackenkruste", new Item.Properties().rarity(Rarity.COMMON));
    public static final DeferredItem<Item> PECHFEDER = ITEMS.registerSimpleItem("pechfeder", new Item.Properties().rarity(Rarity.COMMON));
    public static final DeferredItem<Item> RAUCHSTAUB = ITEMS.registerSimpleItem("rauchstaub", new Item.Properties().rarity(Rarity.COMMON));
    public static final DeferredItem<Item> KLAGEWURZEL = ITEMS.registerSimpleItem("klagewurzel", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> BUSSSTEIN = ITEMS.register("bussstein", () -> new Bussstein(new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<Item> GLUTHAUT = ITEMS.registerSimpleItem("gluthaut", new Item.Properties().fireResistant().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> BASALTKERN = ITEMS.registerSimpleItem("basaltkern", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> SCHWARZGLUT = ITEMS.registerSimpleItem("schwarzglut", new Item.Properties().rarity(Rarity.RARE));
    public static final DeferredItem<Item> GELIEHENE_STIMME = ITEMS.registerSimpleItem("geliehene_stimme", new Item.Properties().rarity(Rarity.RARE));
    public static final DeferredItem<Item> ASCHENFLAUM = ITEMS.registerSimpleItem("aschenflaum", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> GLUTSPORE = ITEMS.registerSimpleItem("glutspore", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> RUECKENPILZ = ITEMS.registerSimpleItem("rueckenpilz", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> WIRRGEWEIH = ITEMS.registerSimpleItem("wirrgeweih", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> SCHLINGERZAHN = ITEMS.registerSimpleItem("schlingerzahn", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> GLUTFEDER = ITEMS.registerSimpleItem("glutfeder", new Item.Properties().fireResistant().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> BALGLEDER = ITEMS.registerSimpleItem("balgleder", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> RADSPEICHE = ITEMS.registerSimpleItem("radspeiche", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> MASKENSPLITTER = ITEMS.registerSimpleItem("maskensplitter", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> SEELENDOCHT = ITEMS.registerSimpleItem("seelendocht", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> KERNSPLITTER = ITEMS.registerSimpleItem("kernsplitter", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> STEINNAGEL = ITEMS.registerSimpleItem("steinnagel", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> BLINKFELL = ITEMS.registerSimpleItem("blinkfell", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> CHORUSKNOSPE = ITEMS.registerSimpleItem("chorusknospe", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> LEERENGALLERTE = ITEMS.registerSimpleItem("leerengallerte", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> ALTES_LOT = ITEMS.register("altes_lot", () -> new AltesLot(new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<Item> VERSATZZAHN = ITEMS.registerSimpleItem("versatzzahn", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> LEERENHAUT = ITEMS.registerSimpleItem("leerenhaut", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> SCHALENSTUECK = ITEMS.registerSimpleItem("schalenstueck", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> GESICHTSSCHERBE = ITEMS.registerSimpleItem("gesichtsscherbe", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> HOHLKNOCHEN = ITEMS.registerSimpleItem("hohlknochen", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final DeferredItem<Item> ABGRUNDTRAN = ITEMS.registerSimpleItem("abgrundtran", new Item.Properties().rarity(Rarity.UNCOMMON));
    // neu.py: Gegenstaende

    public static void register(final IEventBus modBus)
    {
        ITEMS.register(modBus);
        fantasyserver.fremde.drache.Drachenherz.register(modBus);
        BLOCKS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        Stimme.register(modBus);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(Stimme::onInteract);
        POI.register(modBus);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(Moorherz::onPlayerTick);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(Weidenherz::onPlayerTick);
        Fuerstenschatz.register(net.neoforged.neoforge.common.NeoForge.EVENT_BUS);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.ItemTooltipEvent event) -> {
            if (event.getItemStack().is(REIFLATERNE_ITEM.get()) || event.getItemStack().is(FALTERLATERNE_ITEM.get()) || event.getItemStack().is(HAINBLUETE_ITEM.get())
                    || event.getItemStack().is(LEUCHTDRUESE.get()) || event.getItemStack().is(GLIMMHAUT.get())
                    || event.getItemStack().is(FALKENEI_ITEM.get()) || event.getItemStack().is(WEISSFALKENEI_ITEM.get())
                    || event.getItemStack().is(MORCHELSPOREN.get()) || event.getItemStack().is(LICHTNISCHE_ITEM.get())
                    || event.getItemStack().is(KREUZSTUMPF_ITEM.get()) || event.getItemStack().is(KADAVER_ITEM.get())
                    || event.getItemStack().is(GRUBENLAMPE_ITEM.get()) || event.getItemStack().is(SCHUPPENTOTEM_ITEM.get())
                    || event.getItemStack().is(DRACHENEI_ITEM.get()) || event.getItemStack().is(ERDDRACHENEI_ITEM.get())
                    || event.getItemStack().is(WASSERDRACHENEI_ITEM.get()) || event.getItemStack().is(LUFTDRACHENEI_ITEM.get())
                    || event.getItemStack().is(LICHTDRACHENEI_ITEM.get()) || event.getItemStack().is(SCHATTENDRACHENEI_ITEM.get())
                    || event.getItemStack().is(WYRMEI_ITEM.get()))
            {
                event.getToolTip().add(net.minecraft.network.chat.Component.translatable(event.getItemStack().getDescriptionId() + ".hinweis")
                        .withStyle(net.minecraft.ChatFormatting.GRAY));
            }
        });
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.INGREDIENTS)
            {
                List.of(MOOSFELL, DORNENFASER, DISTELFELL, KRAEHENFEDER, SPORENBEUTEL, SILBERMOOS, DORNENBLUETE, NEBELDRUESE, FLUSSKIESEL,
                        MONDSPLITTER, MONDGEWEIH, GEWEIH, HARZ, HORNSPAENE, EULENFEDER, GLUTSTAUB, PANZERPLATTE, STEINSCHUPPE, STAUBLAEUFER_EI,
                        SCHLINGERSCHUPPE, NORDLICHTFELL, STERNSTAUB, REIFSTAUB, URALTPANZER, WINDFEDER, BAERENFELL, BERNSTEINSPLITTER,
                        GLUTFELL, GLUTSCHLEIM, FROSTESSENZ, FLIMMERSTAUB, GEZEITENPERLE, WOLKENHAUT, GOLDHORNSPAENE, TIEFENPERLE, QUALLENKRONE,
                        RIESENKNOCHEN, FIRNPELZ, WANDLERHAUT, FROSTSEIDE, SCHATTENESSENZ, KRISTALLSPLITTER, STURMSCHWINGENFEDER,
                        PRACHTFEDER, STERNENSCHUPPE, STERNENHAUT)
                        .forEach(event::accept);
                event.accept(NAHTGARN);
                event.accept(GLIEDERKNOCHEN);
                event.accept(TAUSCHHAUT);
                event.accept(BRUTDRUESE);
                event.accept(SCHWEREKERN);
                event.accept(ZEHRFASER);
                event.accept(GELBES_TUCH);
                event.accept(CHORSTEIN);
                event.accept(TRAUMKERN);
                event.accept(MANTELFETZEN);
                event.accept(SCHRATHAAR);
                event.accept(HOLZSPAENE);
                event.accept(KLAGTRAENEN);
                event.accept(TATZELWURMSCHUPPE);
                event.accept(RUEBEZAHLS_LAUB);
                event.accept(GRUBENSEIDE);
                event.accept(GLOCKENSEIDE);
                event.accept(OLMHAUT);
                event.accept(UNKENKRONE);
                event.accept(RASSELBOCKGEWEIH);
                event.accept(FEENSTAUB);
                event.accept(SEGELHAUT);
                event.accept(SALAMANDERHAUT);
                event.accept(LINDWURMSCHUPPE);
                event.accept(WURMZAHN);
                event.accept(SCHWINGENLEDER);
                event.accept(DRACHENSTACHEL);
                event.accept(DRACHENHERZ);
                event.accept(DRACHENSCHUPPE);
                event.accept(ERDSCHUPPE);
                event.accept(WASSERSCHUPPE);
                event.accept(LUFTSCHUPPE);
                event.accept(LICHTSCHUPPE);
                event.accept(SCHATTENSCHUPPE);
                event.accept(WYRMKRALLE);
                event.accept(RUSSFELL);
                event.accept(KETTENGLIED);
                event.accept(SCHLACKENKRUSTE);
                event.accept(PECHFEDER);
                event.accept(RAUCHSTAUB);
                event.accept(KLAGEWURZEL);
                event.accept(BUSSSTEIN);
                event.accept(GLUTHAUT);
                event.accept(BASALTKERN);
                event.accept(SCHWARZGLUT);
                event.accept(GELIEHENE_STIMME);
                event.accept(ASCHENFLAUM);
                event.accept(GLUTSPORE);
                event.accept(RUECKENPILZ);
                event.accept(WIRRGEWEIH);
                event.accept(SCHLINGERZAHN);
                event.accept(GLUTFEDER);
                event.accept(BALGLEDER);
                event.accept(RADSPEICHE);
                event.accept(MASKENSPLITTER);
                event.accept(SEELENDOCHT);
                event.accept(KERNSPLITTER);
                event.accept(STEINNAGEL);
                event.accept(BLINKFELL);
                event.accept(CHORUSKNOSPE);
                event.accept(LEERENGALLERTE);
                event.accept(ALTES_LOT);
                event.accept(VERSATZZAHN);
                event.accept(LEERENHAUT);
                event.accept(SCHALENSTUECK);
                event.accept(GESICHTSSCHERBE);
                event.accept(HOHLKNOCHEN);
                event.accept(ABGRUNDTRAN);
                // neu.py: INGREDIENTS
            }
            else if (event.getTabKey() == CreativeModeTabs.FOOD_AND_DRINKS)
            {
                event.accept(FREMDHONIG);
                event.accept(SPIEGELEI);
                event.accept(GELEE_ROYALE);
                event.accept(DRACHENBLUT);
                event.accept(RAUCHFLEISCH);
                // neu.py: FOOD_AND_DRINKS
            }
            else if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES)
            {
                event.accept(BESTIARIUM);
                event.accept(DRACHENEI_ITEM);
                event.accept(ERDDRACHENEI_ITEM);
                event.accept(WASSERDRACHENEI_ITEM);
                event.accept(LUFTDRACHENEI_ITEM);
                event.accept(LICHTDRACHENEI_ITEM);
                event.accept(SCHATTENDRACHENEI_ITEM);
                event.accept(WYRMEI_ITEM);
                event.accept(DRACHENZAUMZEUG);
                event.accept(BOVISTPULVER);
                event.accept(MOORHERZ);
                event.accept(LICHTQUALLEN_EIMER);
                event.accept(FLUESTERSTAUB);
                event.accept(WOLKENFLAUM);
                event.accept(HIMMELSAMBRA);
                event.accept(WEIDENHERZ);
                event.accept(LEUCHTDRUESE);
                event.accept(GLIMMHAUT);
                event.accept(FALKENEI_ITEM);
                event.accept(WEISSFALKENEI_ITEM);
                event.accept(MORCHELSPOREN);
                FUERSTENSCHAETZE.forEach(event::accept);
                event.accept(STUECK);
                event.accept(EINLADUNG);
                event.accept(BLASSE_MASKE);
                event.accept(GELBES_ZEICHEN);
                event.accept(FANGSACK);
                event.accept(FEE_IM_GLAS);
                event.accept(HUEHNERGOTT);
                event.accept(BASILISKENAUGE);
                // neu.py: TOOLS_AND_UTILITIES
            }
            else if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS)
            {
                event.accept(PERLMUTT_ITEM);
                event.accept(RIESENKNOCHENBLOCK_ITEM);
                event.accept(PRISMENKRISTALL_ITEM);
            }
            else if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS)
            {
                event.accept(VOGELSCHEUCHE_ITEM);
                event.accept(STROHWAECHTERKOPF_ITEM);
                event.accept(GLIMMSPOREN_ITEM);
                event.accept(GLUTGLAS_ITEM);
                event.accept(FOSSILSPLITTER_ITEM);
                event.accept(LICHTGELEE_ITEM);
                event.accept(REIFLATERNE_ITEM);
                event.accept(FALTERLATERNE_ITEM);
                event.accept(STIMMENGLAS_ITEM);
                event.accept(HAINBLUETE_ITEM);
                event.accept(LICHTNISCHE_ITEM);
                event.accept(KREUZSTUMPF_ITEM);
                event.accept(SCHUPPENTOTEM_ITEM);
                event.accept(KADAVER_ITEM);
                event.accept(GRUBENLAMPE_ITEM);
            }
        });
    }
}
