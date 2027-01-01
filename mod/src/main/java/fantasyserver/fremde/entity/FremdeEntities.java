package fantasyserver.fremde.entity;

import fantasyserver.fremde.Fremde;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Registrierung der Wesen (Welle 1: Grenzland mit seltenen Arten, Welle 2a: Wildnis-Landwesen, Welle 2b: Trockenland und Untergrund, 2c: Wasser, 2e: Himmelsjaeger, Welle 3a/3b/3c: Tiefe Fremde, Welle 4a/4b/4c: Das Unbekannte). Alle in Kategorie MISC (siehe {@link FremdWesen}).
 * Farbe -1: kein Spawn-Ei.
 */
public final class FremdeEntities
{
    public static final DeferredRegister<EntityType<?>> TYPEN = DeferredRegister.create(Registries.ENTITY_TYPE, Fremde.MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Fremde.MOD_ID);

    private record Attribute(Supplier<? extends EntityType<? extends net.minecraft.world.entity.LivingEntity>> typ,
                             Supplier<AttributeSupplier.Builder> werte)
    {
    }

    private static final List<Attribute> ATTRIBUTE = new ArrayList<>();
    private static final List<DeferredItem<Item>> EIER = new ArrayList<>();

    public static final DeferredHolder<EntityType<?>, EntityType<Moosbock>> MOOSBOCK =
            wesen("moosbock", Moosbock::new, 0.9f, 1.6f, Moosbock::attribute, 0x6b5a45, 0x4f7a2a);
    public static final DeferredHolder<EntityType<?>, EntityType<Irrlicht>> IRRLICHT =
            wesen("irrlicht", Irrlicht::new, 0.5f, 1.0f, Irrlicht::attribute, 0x3a8fd8, 0xff7a4a);
    public static final DeferredHolder<EntityType<?>, EntityType<Dornling>> DORNLING =
            wesen("dornling", Dornling::new, 0.7f, 0.75f, Dornling::attribute, 0x3d4a22, 0xa89a6a);
    public static final DeferredHolder<EntityType<?>, EntityType<Distelhase>> DISTELHASE =
            wesen("distelhase", Distelhase::new, 0.5f, 0.7f, Distelhase::attribute, 0xb89c70, 0x9a5cc8);
    public static final DeferredHolder<EntityType<?>, EntityType<Aschkraehe>> ASCHKRAEHEN =
            wesen("aschkraehen", Aschkraehe::new, 0.5f, 0.6f, Aschkraehe::attribute, 0x2a2a2e, 0xff8a2a);
    public static final DeferredHolder<EntityType<?>, EntityType<Pilzling>> PILZLING =
            wesen("pilzling", Pilzling::new, 0.9f, 1.3f, Pilzling::attribute, 0xd8c8a8, 0x7a5233);
    public static final DeferredHolder<EntityType<?>, EntityType<Knochensammler>> KNOCHENSAMMLER =
            wesen("knochensammler", Knochensammler::new, 0.7f, 1.8f, Knochensammler::attribute, 0x6e6a5e, 0xe0d8c0);

    // Welle 2a: Wildnis, Landwesen (docs/fremde/02-wesen.md und 05-systematik.md)
    public static final DeferredHolder<EntityType<?>, EntityType<Frostwolf>> FROSTWOLF =
            wesen("frostwolf", Frostwolf::new, 0.7f, 0.9f, Frostwolf::attribute, 0xd8e4ec, 0x6a9ac8);
    public static final DeferredHolder<EntityType<?>, EntityType<Sporenhirsch>> SPORENHIRSCH =
            wesen("sporenhirsch", Sporenhirsch::new, 1.2f, 1.9f, Sporenhirsch::attribute, 0x8a6a48, 0xc8b8e0);
    public static final DeferredHolder<EntityType<?>, EntityType<Reifgams>> REIFGAMS =
            wesen("reifgams", Reifgams::new, 0.9f, 1.3f, Reifgams::attribute, 0x6a5a4a, 0xe0f0f8);
    public static final DeferredHolder<EntityType<?>, EntityType<Rindenhueter>> RINDENHUETER =
            wesen("rindenhueter", Rindenhueter::new, 1.4f, 3.2f, Rindenhueter::attribute, 0x5a4630, 0x4a7a2a);
    public static final DeferredHolder<EntityType<?>, EntityType<Schneehermelin>> SCHNEEHERMELIN =
            wesen("schneehermelin", Schneehermelin::new, 0.5f, 0.5f, Schneehermelin::attribute, 0xf0f0ec, 0x8a6a48);
    public static final DeferredHolder<EntityType<?>, EntityType<Glanzelster>> GLANZELSTER =
            wesen("glanzelster", Glanzelster::new, 0.5f, 0.6f, Glanzelster::attribute, 0x1a1a24, 0x3a5ac8);
    public static final DeferredHolder<EntityType<?>, EntityType<Nebeleule>> NEBELEULE =
            wesen("nebeleule", Nebeleule::new, 0.6f, 0.8f, Nebeleule::attribute, 0xb8b0a0, 0x6a6058);
    public static final DeferredHolder<EntityType<?>, EntityType<Wabenhummel>> WABENHUMMEL =
            wesen("wabenhummel", Wabenhummel::new, 0.7f, 0.6f, Wabenhummel::attribute, 0x2a2420, 0xe8b830);

    // Welle 2b: Wildnis, Trockenland und Untergrund
    public static final DeferredHolder<EntityType<?>, EntityType<Glutfalter>> GLUTFALTER =
            wesen("glutfalter", Glutfalter::new, 0.5f, 0.5f, Glutfalter::attribute, 0xff8a2a, 0x3a1a0a);
    public static final DeferredHolder<EntityType<?>, EntityType<Sandlaeufer>> SANDLAEUFER =
            wesen("sandlaeufer", Sandlaeufer::new, 1.2f, 0.6f, Sandlaeufer::attribute, 0xd8b878, 0x7a5a2a);
    public static final DeferredHolder<EntityType<?>, EntityType<Steinschild>> STEINSCHILD =
            wesen("steinschild", Steinschild::new, 1.8f, 1.4f, Steinschild::attribute, 0x6a6a64, 0x8a6a3a);
    public static final DeferredHolder<EntityType<?>, EntityType<Grabwuehler>> GRABWUEHLER =
            wesen("grabwuehler", Grabwuehler::new, 0.8f, 0.6f, Grabwuehler::attribute, 0x5a4a3a, 0xe8e0d0);
    public static final DeferredHolder<EntityType<?>, EntityType<Staublaeufer>> STAUBLAEUFER =
            wesen("staublaeufer", Staublaeufer::new, 0.6f, 1.2f, Staublaeufer::attribute, 0xc8a878, 0x7a5a3a);
    public static final DeferredHolder<EntityType<?>, EntityType<Erzschnecke>> ERZSCHNECKE =
            wesen("erzschnecke", Erzschnecke::new, 0.8f, 0.7f, Erzschnecke::attribute, 0x8a8a84, 0xd8a050);
    public static final DeferredHolder<EntityType<?>, EntityType<Bovistling>> BOVISTLING =
            wesen("bovistling", Bovistling::new, 0.7f, 0.7f, Bovistling::attribute, 0xece4d0, 0x8a7a5a);
    // Welle 2c: Wasser
    public static final DeferredHolder<EntityType<?>, EntityType<Moorgaenger>> MOORGAENGER =
            wesen("moorgaenger", Moorgaenger::new, 1.4f, 0.9f, Moorgaenger::attribute, 0x3e4a2e, 0xc8a83a);
    public static final DeferredHolder<EntityType<?>, EntityType<Uferschlinger>> UFERSCHLINGER =
            wesen("uferschlinger", Uferschlinger::new, 0.8f, 0.5f, Uferschlinger::attribute, 0x4a5a48, 0xa8b890);
    public static final DeferredHolder<EntityType<?>, EntityType<Lichtqualle>> LICHTQUALLE =
            wesen("lichtqualle", Lichtqualle::new, 0.7f, 0.8f, Lichtqualle::attribute, 0x8ad8e8, 0xe8f8ff);

    // Welle 2e: Himmelsjaeger (docs/fremde/06-flugbann.md)
    public static final DeferredHolder<EntityType<?>, EntityType<Windreisser>> WINDREISSER =
            wesen("windreisser", Windreisser::new, 0.9f, 0.6f, Windreisser::attribute, 0xd8dce0, 0x5a6470);

    // Welle 3a: Tiefe Fremde, Landwesen
    public static final DeferredHolder<EntityType<?>, EntityType<Horntraeger>> HORNTRAEGER =
            wesen("horntraeger", Horntraeger::new, 1.7f, 2.0f, Horntraeger::attribute, 0x6a5440, 0xd8c8a0);
    public static final DeferredHolder<EntityType<?>, EntityType<Aschbaer>> ASCHBAER =
            wesen("aschbaer", Aschbaer::new, 1.5f, 1.6f, Aschbaer::attribute, 0x5a5856, 0x8a8682);
    public static final DeferredHolder<EntityType<?>, EntityType<Bernsteinkaefer>> BERNSTEINKAEFER =
            wesen("bernsteinkaefer", Bernsteinkaefer::new, 1.0f, 0.7f, Bernsteinkaefer::attribute, 0xd88a20, 0x3a2410);
    public static final DeferredHolder<EntityType<?>, EntityType<Glutschakal>> GLUTSCHAKAL =
            wesen("glutschakal", Glutschakal::new, 0.7f, 0.85f, Glutschakal::attribute, 0xc87a3a, 0xff5a1a);
    public static final DeferredHolder<EntityType<?>, EntityType<Glutmade>> GLUTMADE =
            wesen("glutmade", Glutmade::new, 0.6f, 0.4f, Glutmade::attribute, 0xe8c8a0, 0xff6a1a);
    // Welle 3b: Tiefe Fremde, Geister und Untergrund
    public static final DeferredHolder<EntityType<?>, EntityType<Fluesterer>> FLUESTERER =
            wesen("fluesterer", Fluesterer::new, 0.6f, 1.9f, Fluesterer::attribute, 0x1e1c26, 0x6a6480);
    public static final DeferredHolder<EntityType<?>, EntityType<Schneegeist>> SCHNEEGEIST =
            wesen("schneegeist", Schneegeist::new, 0.8f, 1.6f, Schneegeist::attribute, 0xf0f6fa, 0x9ec4dc);
    public static final DeferredHolder<EntityType<?>, EntityType<Flimmergeist>> FLIMMERGEIST =
            wesen("flimmergeist", Flimmergeist::new, 0.7f, 1.4f, Flimmergeist::attribute, 0xf4e0b0, 0xe89a50);
    public static final DeferredHolder<EntityType<?>, EntityType<Tiefenschleicher>> TIEFENSCHLEICHER =
            wesen("tiefenschleicher", Tiefenschleicher::new, 0.9f, 0.9f, Tiefenschleicher::attribute, 0xc8beb4, 0x6ad0c0);
    public static final DeferredHolder<EntityType<?>, EntityType<Weidenmutter>> WEIDENMUTTER =
            wesen("weidenmutter", Weidenmutter::new, 1.2f, 3.0f, Weidenmutter::attribute, 0x5a6a3a, 0xa8b870);
    // Welle 3c: Tiefe Fremde, Wasser und Himmel
    public static final DeferredHolder<EntityType<?>, EntityType<Gezeitenschlinge>> GEZEITENSCHLINGE =
            wesen("gezeitenschlinge", Gezeitenschlinge::new, 1.8f, 1.4f, Gezeitenschlinge::attribute, 0x5a3a5a, 0xd88a7a);
    public static final DeferredHolder<EntityType<?>, EntityType<Glimmaal>> GLIMMAAL =
            wesen("glimmaal", Glimmaal::new, 0.6f, 0.4f, Glimmaal::attribute, 0x2a3a5a, 0x7ae8ff);
    public static final DeferredHolder<EntityType<?>, EntityType<Sturmfalke>> STURMFALKE =
            wesen("sturmfalke", Sturmfalke::new, 0.8f, 0.7f, Sturmfalke::attribute, 0x5a4a3c, 0xe8e0d0);
    public static final DeferredHolder<EntityType<?>, EntityType<Wolkenrochen>> WOLKENROCHEN =
            wesen("wolkenrochen", Wolkenrochen::new, 3.0f, 0.7f, Wolkenrochen::attribute, 0xe8eef4, 0x8a9aae);

    // Welle 4a: Das Unbekannte, Landwesen
    public static final DeferredHolder<EntityType<?>, EntityType<Riese>> RIESE =
            wesen("riese", Riese::new, 1.8f, 5.0f, Riese::attribute, 0x8a8478, 0x5a4a3a);
    public static final DeferredHolder<EntityType<?>, EntityType<Riesenlaeufer>> RIESENLAEUFER =
            wesen("riesenlaeufer", Riesenlaeufer::new, 1.3f, 2.1f, Riesenlaeufer::attribute, 0xb8946a, 0x3a5a7a);
    public static final DeferredHolder<EntityType<?>, EntityType<Wanderer>> WANDERER =
            wesen("wanderer", Wanderer::new, 7.2f, 6.5f, Wanderer::attribute, 0x6a6458, 0x5a8a3a);
    public static final DeferredHolder<EntityType<?>, EntityType<Firnbaer>> FIRNBAER =
            wesen("firnbaer", Firnbaer::new, 1.8f, 2.0f, Firnbaer::attribute, 0xeef2f4, 0x9ab4c8);

    // Welle 4b: Das Unbekannte, Schemen und Tiefe
    public static final DeferredHolder<EntityType<?>, EntityType<Wandler>> WANDLER =
            wesen("wandler", Wandler::new, 0.8f, 2.4f, Wandler::attribute, 0x3a3440, 0x8a7a9a);
    public static final DeferredHolder<EntityType<?>, EntityType<Schattenlaeufer>> SCHATTENLAEUFER =
            wesen("schattenlaeufer", Schattenlaeufer::new, 0.7f, 2.2f, Schattenlaeufer::attribute, 0x121018, 0x5a3a8a);
    public static final DeferredHolder<EntityType<?>, EntityType<Eisweber>> EISWEBER =
            wesen("eisweber", Eisweber::new, 1.6f, 0.9f, Eisweber::attribute, 0xd8e8f4, 0x5a8ab8);
    public static final DeferredHolder<EntityType<?>, EntityType<Kristallhaeuter>> KRISTALLHAEUTER =
            wesen("kristallhaeuter", Kristallhaeuter::new, 1.9f, 2.2f, Kristallhaeuter::attribute, 0x4a4652, 0xb08ae0);

    // Welle 4c: Das Unbekannte, Himmelsjaeger (docs/fremde/06-flugbann.md)
    public static final DeferredHolder<EntityType<?>, EntityType<Sturmschwinge>> STURMSCHWINGE =
            wesen("sturmschwinge", Sturmschwinge::new, 2.0f, 1.3f, Sturmschwinge::attribute, 0x3a4250, 0xd8b84a);

    /** Eisnetz im Flug und das Netz selbst (keine Wesen). */
    public static final DeferredHolder<EntityType<?>, EntityType<EisnetzGeschoss>> EISNETZ_GESCHOSS = TYPEN.register("eisnetz_geschoss",
            () -> EntityType.Builder.<EisnetzGeschoss>of(EisnetzGeschoss::new, MobCategory.MISC).sized(0.4f, 0.4f)
                    .clientTrackingRange(6).updateInterval(5).build(Fremde.MOD_ID + ":eisnetz_geschoss"));
    public static final DeferredHolder<EntityType<?>, EntityType<Eisnetz>> EISNETZ = TYPEN.register("eisnetz",
            () -> EntityType.Builder.<Eisnetz>of(Eisnetz::new, MobCategory.MISC).sized(1.2f, 2.0f)
                    .clientTrackingRange(8).updateInterval(2).build(Fremde.MOD_ID + ":eisnetz"));

    /** Felsbrocken des Riesen (kein Wesen). */
    public static final DeferredHolder<EntityType<?>, EntityType<Felsbrocken>> FELSBROCKEN = TYPEN.register("felsbrocken",
            () -> EntityType.Builder.<Felsbrocken>of(Felsbrocken::new, MobCategory.MISC).sized(0.6f, 0.6f)
                    .clientTrackingRange(6).updateInterval(5).build(Fremde.MOD_ID + ":felsbrocken"));

    /** Ast des Waldschrats (kein Wesen). */
    public static final DeferredHolder<EntityType<?>, EntityType<Ast>> AST = TYPEN.register("ast",
            () -> EntityType.Builder.<Ast>of(Ast::new, MobCategory.MISC).sized(0.4f, 0.4f)
                    .clientTrackingRange(4).updateInterval(10).build(Fremde.MOD_ID + ":ast"));

    /** Geworfenes Bovistpulver (kein Wesen). */
    public static final DeferredHolder<EntityType<?>, EntityType<BovistpulverGeschoss>> BOVISTPULVER = TYPEN.register("bovistpulver",
            () -> EntityType.Builder.<BovistpulverGeschoss>of(BovistpulverGeschoss::new, MobCategory.MISC).sized(0.25f, 0.25f)
                    .clientTrackingRange(4).updateInterval(10).build(Fremde.MOD_ID + ":bovistpulver"));

    // Seltene Arten (docs/fremde/03-bestiarium.md, Abschnitt 5). Legendaere ohne Spawn-Ei, nur per Admin-Befehl.
    public static final DeferredHolder<EntityType<?>, EntityType<Strohwaechter>> STROHWAECHTER =
            wesen("strohwaechter", Strohwaechter::new, 0.8f, 1.9f, Strohwaechter::attribute, 0xc8a24a, 0xe07a20);
    public static final DeferredHolder<EntityType<?>, EntityType<Nebelkroete>> NEBELKROETE =
            wesen("nebelkroete", Nebelkroete::new, 1.1f, 0.8f, Nebelkroete::attribute, 0x5a6a4a, 0xc8ccc0);
    public static final DeferredHolder<EntityType<?>, EntityType<Flusskiesler>> FLUSSKIESLER =
            wesen("flusskiesler", Flusskiesler::new, 0.6f, 0.5f, Flusskiesler::attribute, 0x6a4a30, 0x8a9aa8);
    public static final DeferredHolder<EntityType<?>, EntityType<Mondhirsch>> MONDHIRSCH =
            wesen("mondhirsch", Mondhirsch::new, 1.2f, 2.3f, Mondhirsch::attribute, -1, -1);
    public static final DeferredHolder<EntityType<?>, EntityType<Duenenfuchs>> DUENENFUCHS =
            wesen("duenenfuchs", Duenenfuchs::new, 0.6f, 0.6f, Duenenfuchs::attribute, 0xe0b878, 0x6a4a2a);
    public static final DeferredHolder<EntityType<?>, EntityType<Frostmotte>> FROSTMOTTE =
            wesen("frostmotte", Frostmotte::new, 0.7f, 0.5f, Frostmotte::attribute, 0xeef4f8, 0x9ab8d0);
    public static final DeferredHolder<EntityType<?>, EntityType<Haintraeger>> HAINTRAEGER =
            wesen("haintraeger", Haintraeger::new, 6.6f, 5.7f, Haintraeger::attribute, -1, -1);

    // Welle 3d: seltene Arten der Tiefen Fremde (docs/fremde/03-bestiarium.md, Abschnitt 5c)
    public static final DeferredHolder<EntityType<?>, EntityType<Felsenmurmel>> FELSENMURMEL =
            wesen("felsenmurmel", Felsenmurmel::new, 0.6f, 0.6f, Felsenmurmel::attribute, 0x8a7458, 0xd8c8a8);
    public static final DeferredHolder<EntityType<?>, EntityType<Tiefennautilus>> TIEFENNAUTILUS =
            wesen("tiefennautilus", Tiefennautilus::new, 0.8f, 0.8f, Tiefennautilus::attribute, 0xe8dcc0, 0x8a4a2a);
    public static final DeferredHolder<EntityType<?>, EntityType<Moosmorchel>> MOOSMORCHEL =
            wesen("moosmorchel", Moosmorchel::new, 0.5f, 0.6f, Moosmorchel::attribute, 0xd8c8a0, 0x5a8a2a);
    public static final DeferredHolder<EntityType<?>, EntityType<Neumondqualle>> NEUMONDQUALLE =
            wesen("neumondqualle", Neumondqualle::new, 4.0f, 2.5f, Neumondqualle::attribute, -1, -1);

    // Welle 4d: verborgene und legendaere Arten des Unbekannten (docs/fremde/03-bestiarium.md, Abschnitt 5d)
    public static final DeferredHolder<EntityType<?>, EntityType<Eiskauz>> EISKAUZ =
            wesen("eiskauz", Eiskauz::new, 0.5f, 0.8f, Eiskauz::attribute, 0xeef2f4, 0xf0c030);
    public static final DeferredHolder<EntityType<?>, EntityType<Echoschnecke>> ECHOSCHNECKE =
            wesen("echoschnecke", Echoschnecke::new, 0.7f, 0.7f, Echoschnecke::attribute, 0x0e2a36, 0x2ac8c8);
    public static final DeferredHolder<EntityType<?>, EntityType<Sternling>> STERNLING =
            wesen("sternling", Sternling::new, 0.4f, 0.5f, Sternling::attribute, 0xfff2b8, 0x2a3a8a);
    public static final DeferredHolder<EntityType<?>, EntityType<Sternenrochen>> STERNENROCHEN =
            wesen("sternenrochen", Sternenrochen::new, 5.0f, 1.0f, Sternenrochen::attribute, -1, -1);

    // Ueber den Wolken (docs/fremde/02-wesen.md, Abschnitt "Ueber den Wolken"). Sie erscheinen ueber fantasyserver.fremde.spawn.Wolkenmeer
    public static final DeferredHolder<EntityType<?>, EntityType<Wolkenwal>> WOLKENWAL =
            wesen("wolkenwal", Wolkenwal::new, 5.0f, 3.8f, Wolkenwal::attribute, 0x54698a, 0xe9eff5);
    public static final DeferredHolder<EntityType<?>, EntityType<Schaefchenwolke>> SCHAEFCHENWOLKE =
            wesen("schaefchenwolke", Schaefchenwolke::new, 0.9f, 0.9f, Schaefchenwolke::attribute, 0xf7fafd, 0x667892);

    // Welle 4e: Fremdfuersten (docs/fremde/02-wesen.md, Abschnitt "Fremdfuersten"). Sie erscheinen ueber fantasyserver.fremde.fuerst.Fuersten
    public static final DeferredHolder<EntityType<?>, EntityType<Dornenkoenigin>> DORNENKOENIGIN =
            wesen("dornenkoenigin", Dornenkoenigin::new, 1.2f, 3.4f, Dornenkoenigin::attribute, 0x3e5e2a, 0xa8283c);
    public static final DeferredHolder<EntityType<?>, EntityType<Glutwurm>> GLUTWURM =
            wesen("glutwurm", Glutwurm::new, 1.9f, 3.4f, Glutwurm::attribute, 0xe0b888, 0xff7a1a);
    public static final DeferredHolder<EntityType<?>, EntityType<Kraehenfuerst>> KRAEHENFUERST =
            wesen("kraehenfuerst", Kraehenfuerst::new, 0.9f, 3.1f, Kraehenfuerst::attribute, 0x2a2a2e, 0x8a8a94);
    public static final DeferredHolder<EntityType<?>, EntityType<Leitwolf>> LEITWOLF =
            wesen("leitwolf", Leitwolf::new, 1.5f, 1.9f, Leitwolf::attribute, 0xf4f8fa, 0x3aa8f8);

    public static final DeferredHolder<EntityType<?>, EntityType<Wolkenotter>> WOLKENOTTER =
            wesen("wolkenotter", Wolkenotter::new, 0.9f, 0.7f, Wolkenotter::attribute, 0x94707e, 0xfbf3f2);
    public static final DeferredHolder<EntityType<?>, EntityType<Stueckwerk>> STUECKWERK =
            wesen("stueckwerk", Stueckwerk::new, 0.9f, 1.2f, Stueckwerk::attribute, 0x9a8478, 0x3a2228);
    public static final DeferredHolder<EntityType<?>, EntityType<Gliederwurm>> GLIEDERWURM =
            wesen("gliederwurm", Gliederwurm::new, 1.0f, 0.7f, Gliederwurm::attribute, 0xe2d8c4, 0x7a2e2e);
    public static final DeferredHolder<EntityType<?>, EntityType<Tauschling>> TAUSCHLING =
            wesen("tauschling", Tauschling::new, 0.8f, 1.8f, Tauschling::attribute, 0xd8b8a8, 0x4a2a34);
    public static final DeferredHolder<EntityType<?>, EntityType<Brutsack>> BRUTSACK =
            wesen("brutsack", Brutsack::new, 1.2f, 1.3f, Brutsack::attribute, 0xc89a9a, 0x6a2a3a);
    public static final DeferredHolder<EntityType<?>, EntityType<Lotverderber>> LOTVERDERBER =
            wesen("lotverderber", Lotverderber::new, 1.0f, 1.2f, Lotverderber::attribute, 0x7a8aa4, 0xb8a8ff);
    public static final DeferredHolder<EntityType<?>, EntityType<Zehrling>> ZEHRLING =
            wesen("zehrling", Zehrling::new, 0.8f, 1.1f, Zehrling::attribute, 0x8a8680, 0xd8d4c8);
    public static final DeferredHolder<EntityType<?>, EntityType<FahlerGast>> FAHLER_GAST =
            wesen("fahler_gast", FahlerGast::new, 0.6f, 2.0f, FahlerGast::attribute, -1, -1);
    public static final DeferredHolder<EntityType<?>, EntityType<Horizontgaenger>> HORIZONTGAENGER =
            wesen("horizontgaenger", Horizontgaenger::new, 0.8f, 5.9f, Horizontgaenger::attribute, -1, -1);
    public static final DeferredHolder<EntityType<?>, EntityType<Tiefenchor>> TIEFENCHOR =
            wesen("tiefenchor", Tiefenchor::new, 0.8f, 1.6f, Tiefenchor::attribute, -1, -1);
    public static final DeferredHolder<EntityType<?>, EntityType<Dunkelgestirn>> DUNKELGESTIRN =
            wesen("dunkelgestirn", Dunkelgestirn::new, 2.0f, 2.0f, Dunkelgestirn::attribute, -1, -1);
    public static final DeferredHolder<EntityType<?>, EntityType<Traumschlaefer>> TRAUMSCHLAEFER =
            wesen("traumschlaefer", Traumschlaefer::new, 4.5f, 2.2f, Traumschlaefer::attribute, -1, -1);
    public static final DeferredHolder<EntityType<?>, EntityType<KoenigInGelb>> KOENIG_IN_GELB =
            wesen("koenig_in_gelb", KoenigInGelb::new, 0.9f, 3.1f, KoenigInGelb::attribute, -1, -1);
    public static final DeferredHolder<EntityType<?>, EntityType<Waldschrat>> WALDSCHRAT =
            wesen("waldschrat", Waldschrat::new, 1.0f, 2.6f, Waldschrat::attribute, 0x5e4632, 0x3a2c22);
    public static final DeferredHolder<EntityType<?>, EntityType<Schratzel>> SCHRATZEL =
            wesen("schratzel", Schratzel::new, 0.5f, 0.8f, Schratzel::attribute, 0x7a7874, 0x1e1c1a);
    public static final DeferredHolder<EntityType<?>, EntityType<Holzweibel>> HOLZWEIBEL =
            wesen("holzweibel", Holzweibel::new, 0.5f, 0.9f, Holzweibel::attribute, 0x6a5038, 0x5a7a34);
    public static final DeferredHolder<EntityType<?>, EntityType<Klagling>> KLAGLING =
            wesen("klagling", Klagling::new, 0.7f, 0.8f, Klagling::attribute, 0xa88c8a, 0xa8d8f0);
    public static final DeferredHolder<EntityType<?>, EntityType<Wolpertinger>> WOLPERTINGER =
            wesen("wolpertinger", Wolpertinger::new, 0.6f, 0.7f, Wolpertinger::attribute, 0x8a6a48, 0xd8c8a0);
    public static final DeferredHolder<EntityType<?>, EntityType<Rotauge>> ROTAUGE =
            wesen("rotauge", Rotauge::new, 0.9f, 2.2f, Rotauge::attribute, 0x62626c, 0xff2a1a);
    public static final DeferredHolder<EntityType<?>, EntityType<SchwarzerHund>> SCHWARZER_HUND =
            wesen("schwarzer_hund", SchwarzerHund::new, 0.9f, 1.3f, SchwarzerHund::attribute, 0x24222a, 0xff6a1a);
    public static final DeferredHolder<EntityType<?>, EntityType<Brockengespenst>> BROCKENGESPENST =
            wesen("brockengespenst", Brockengespenst::new, 2.2f, 7.6f, Brockengespenst::attribute, 0x5c6470, 0xf0e08a);
    public static final DeferredHolder<EntityType<?>, EntityType<Hemann>> HEMANN =
            wesen("hemann", Hemann::new, 0.6f, 1.6f, Hemann::attribute, 0x74746e, 0xe8e0a0);
    public static final DeferredHolder<EntityType<?>, EntityType<WilderJaeger>> WILDER_JAEGER =
            wesen("wilder_jaeger", WilderJaeger::new, 1.4f, 2.9f, WilderJaeger::attribute, 0x2c3a34, 0xb8ffd8);
    public static final DeferredHolder<EntityType<?>, EntityType<Tatzelwurm>> TATZELWURM =
            wesen("tatzelwurm", Tatzelwurm::new, 0.8f, 0.8f, Tatzelwurm::attribute, 0x5f6348, 0xf0c830);
    public static final DeferredHolder<EntityType<?>, EntityType<Ziegensauger>> ZIEGENSAUGER =
            wesen("ziegensauger", Ziegensauger::new, 0.8f, 1.2f, Ziegensauger::attribute, 0x6e6a64, 0xe03020);
    public static final DeferredHolder<EntityType<?>, EntityType<Seehals>> SEEHALS =
            wesen("seehals", Seehals::new, 2.5f, 5.4f, Seehals::attribute, 0x3c4e50, 0x9aa89c);
    public static final DeferredHolder<EntityType<?>, EntityType<Bergmoench>> BERGMOENCH =
            wesen("bergmoench", Bergmoench::new, 1.4f, 3.5f, Bergmoench::attribute, 0x26242a, 0xffdf8a);
    public static final DeferredHolder<EntityType<?>, EntityType<Ruebezahl>> RUEBEZAHL =
            wesen("ruebezahl", Ruebezahl::new, 0.7f, 2.1f, Ruebezahl::attribute, 0x6b7068, 0xb9bab3);
    public static final DeferredHolder<EntityType<?>, EntityType<Hoehlenbaer>> HOEHLENBAER =
            wesen("hoehlenbaer", Hoehlenbaer::new, 1.7f, 1.6f, Hoehlenbaer::attribute, 0x3a2e28, 0xb8b0a4);
    public static final DeferredHolder<EntityType<?>, EntityType<Grubenweberin>> GRUBENWEBERIN =
            wesen("grubenweberin", Grubenweberin::new, 1.3f, 0.8f, Grubenweberin::attribute, 0x3c3a3e, 0x8a4a2e);
    public static final DeferredHolder<EntityType<?>, EntityType<Hoehlenaal>> HOEHLENAAL =
            wesen("hoehlenaal", Hoehlenaal::new, 0.6f, 0.4f, Hoehlenaal::attribute, 0xe4ccc4, 0x6a4a4a);
    public static final DeferredHolder<EntityType<?>, EntityType<Grundhuene>> GRUNDHUENE =
            wesen("grundhuene", Grundhuene::new, 1.8f, 2.9f, Grundhuene::attribute, 0x6e6a66, 0xe8b048);
    public static final DeferredHolder<EntityType<?>, EntityType<Riffschlinger>> RIFFSCHLINGER =
            wesen("riffschlinger", Riffschlinger::new, 0.7f, 0.5f, Riffschlinger::attribute, 0x4a5a2e, 0xd8c040);
    public static final DeferredHolder<EntityType<?>, EntityType<Grundrochen>> GRUNDROCHEN =
            wesen("grundrochen", Grundrochen::new, 1.2f, 0.4f, Grundrochen::attribute, 0xb8a684, 0xe8eef4);
    public static final DeferredHolder<EntityType<?>, EntityType<Strandlaeufer>> STRANDLAEUFER =
            wesen("strandlaeufer", Strandlaeufer::new, 0.4f, 0.5f, Strandlaeufer::attribute, 0xa8aeb2, 0x1e2022);
    public static final DeferredHolder<EntityType<?>, EntityType<Tanggraeber>> TANGGRAEBER =
            wesen("tanggraeber", Tanggraeber::new, 0.7f, 0.6f, Tanggraeber::attribute, 0x5a4a38, 0x3e5a2a);
    public static final DeferredHolder<EntityType<?>, EntityType<Glockenweberin>> GLOCKENWEBERIN =
            wesen("glockenweberin", Glockenweberin::new, 0.8f, 0.5f, Glockenweberin::attribute, 0x5a4e34, 0xd8e4ec);
    public static final DeferredHolder<EntityType<?>, EntityType<Menschenfischlein>> MENSCHENFISCHLEIN =
            wesen("menschenfischlein", Menschenfischlein::new, 0.5f, 0.3f, Menschenfischlein::attribute, 0xf0d4c8, 0xd84a52);
    public static final DeferredHolder<EntityType<?>, EntityType<Moorbaer>> MOORBAER =
            wesen("moorbaer", Moorbaer::new, 1.5f, 1.5f, Moorbaer::attribute, 0x4a4632, 0x7a6e52);
    public static final DeferredHolder<EntityType<?>, EntityType<Nebelspinne>> NEBELSPINNE =
            wesen("nebelspinne", Nebelspinne::new, 1.3f, 0.8f, Nebelspinne::attribute, 0x9aa2a8, 0xc83a3a);
    public static final DeferredHolder<EntityType<?>, EntityType<Moorschlinger>> MOORSCHLINGER =
            wesen("moorschlinger", Moorschlinger::new, 0.8f, 0.5f, Moorschlinger::attribute, 0x2e2a22, 0xb84a2a);
    public static final DeferredHolder<EntityType<?>, EntityType<Unkenkoenig>> UNKENKOENIG =
            wesen("unkenkoenig", Unkenkoenig::new, 0.7f, 0.5f, Unkenkoenig::attribute, 0x3e4434, 0xe8b830);
    public static final DeferredHolder<EntityType<?>, EntityType<Moorlaeufer>> MOORLAEUFER =
            wesen("moorlaeufer", Moorlaeufer::new, 0.5f, 0.9f, Moorlaeufer::attribute, 0x7a5a3a, 0xc8a878);
    public static final DeferredHolder<EntityType<?>, EntityType<Bilwis>> BILWIS =
            wesen("bilwis", Bilwis::new, 0.6f, 1.6f, Bilwis::attribute, 0xa8884a, 0xb8bcc0);
    public static final DeferredHolder<EntityType<?>, EntityType<Rasselbock>> RASSELBOCK =
            wesen("rasselbock", Rasselbock::new, 0.6f, 0.8f, Rasselbock::attribute, 0x7a6a58, 0xe0d4b8);
    public static final DeferredHolder<EntityType<?>, EntityType<Buschgrossmutter>> BUSCHGROSSMUTTER =
            wesen("buschgrossmutter", Buschgrossmutter::new, 0.6f, 1.7f, Buschgrossmutter::attribute, 0x5e665a, 0x4e6a3c);
    public static final DeferredHolder<EntityType<?>, EntityType<Guetel>> GUETEL =
            wesen("guetel", Guetel::new, 0.5f, 1.1f, Guetel::attribute, 0x5a4632, 0x8a2a22);
    public static final DeferredHolder<EntityType<?>, EntityType<Fee>> FEE =
            wesen("fee", Fee::new, 0.35f, 0.55f, Fee::attribute, 0xe6a2d6, 0xf0cc5a);
    public static final DeferredHolder<EntityType<?>, EntityType<Gnom>> GNOM =
            wesen("gnom", Gnom::new, 0.45f, 0.8f, Gnom::attribute, 0x3a5ea8, 0xc8322a);
    public static final DeferredHolder<EntityType<?>, EntityType<Mahr>> MAHR =
            wesen("mahr", Mahr::new, 0.5f, 0.7f, Mahr::attribute, 0x8a8098, 0x1a161e);
    public static final DeferredHolder<EntityType<?>, EntityType<Klabautermann>> KLABAUTERMANN =
            wesen("klabautermann", Klabautermann::new, 0.45f, 0.75f, Klabautermann::attribute, 0xe0b028, 0xb0461e);
    public static final DeferredHolder<EntityType<?>, EntityType<Elfentanz>> ELFENTANZ =
            wesen("elfentanz", Elfentanz::new, 4.0f, 1.2f, Elfentanz::attribute, 0x7ea88a, 0xe8ecf0);
    public static final DeferredHolder<EntityType<?>, EntityType<Flugdrache>> FLUGDRACHE =
            wesen("flugdrache", Flugdrache::new, 0.4f, 0.3f, Flugdrache::attribute, 0x7d8a54, 0xe8701c);
    public static final DeferredHolder<EntityType<?>, EntityType<Glutsalamander>> GLUTSALAMANDER =
            wesen("glutsalamander", Glutsalamander::new, 0.9f, 0.55f, Glutsalamander::attribute, 0x2a2024, 0xe8481c);
    public static final DeferredHolder<EntityType<?>, EntityType<Schuppling>> SCHUPPLING =
            wesen("schuppling", Schuppling::new, 0.65f, 1.5f, Schuppling::attribute, 0x5c8a50, 0xc8502c);
    public static final DeferredHolder<EntityType<?>, EntityType<Schuppenaeltester>> SCHUPPENAELTESTER =
            wesen("schuppenaeltester", Schuppenaeltester::new, 0.7f, 1.6f, Schuppenaeltester::attribute, 0x7c8a7a, 0x3c6a9c);
    public static final DeferredHolder<EntityType<?>, EntityType<Lindwurm>> LINDWURM =
            wesen("lindwurm", Lindwurm::new, 1.8f, 1.3f, Lindwurm::attribute, 0x3a4a30, 0xa8442a);
    public static final DeferredHolder<EntityType<?>, EntityType<Schwingdrache>> SCHWINGDRACHE =
            wesen("schwingdrache", Schwingdrache::new, 2.2f, 1.7f, Schwingdrache::attribute, 0x4a322c, 0xa8583c);
    public static final DeferredHolder<EntityType<?>, EntityType<Feuerdrache>> FEUERDRACHE =
            wesen("feuerdrache", Feuerdrache::new, 2.6f, 2.5f, Feuerdrache::attribute, 0x8c2e26, 0xe0b040);
    public static final DeferredHolder<EntityType<?>, EntityType<Hortwaechter>> HORTWAECHTER =
            wesen("hortwaechter", Hortwaechter::new, 0.8f, 1.9f, Hortwaechter::attribute, 0x4e4a50, 0xd8a838);
    public static final DeferredHolder<EntityType<?>, EntityType<Jungdrache>> JUNGDRACHE =
            wesen("jungdrache", Jungdrache::new, 1.4f, 1.6f, Jungdrache::attribute, 0xc05a34, 0xf0d49a);
    public static final DeferredHolder<EntityType<?>, EntityType<Basilisk>> BASILISK =
            wesen("basilisk", Basilisk::new, 0.9f, 1.4f, Basilisk::attribute, 0x2f4238, 0xa82c24);
    public static final DeferredHolder<EntityType<?>, EntityType<Erddrache>> ERDDRACHE =
            wesen("erddrache", Erddrache::new, 2.6f, 2.5f, Erddrache::attribute, 0x7a6a4e, 0x8ae04a);
    public static final DeferredHolder<EntityType<?>, EntityType<Wasserdrache>> WASSERDRACHE =
            wesen("wasserdrache", Wasserdrache::new, 2.6f, 2.5f, Wasserdrache::attribute, 0x2f6f80, 0x8ad6c8);
    public static final DeferredHolder<EntityType<?>, EntityType<Luftdrache>> LUFTDRACHE =
            wesen("luftdrache", Luftdrache::new, 2.6f, 2.5f, Luftdrache::attribute, 0xb4c6d2, 0x58c8f0);
    public static final DeferredHolder<EntityType<?>, EntityType<Lichtdrache>> LICHTDRACHE =
            wesen("lichtdrache", Lichtdrache::new, 2.6f, 2.5f, Lichtdrache::attribute, 0xecdcae, 0xf08cb0);
    public static final DeferredHolder<EntityType<?>, EntityType<Schattendrache>> SCHATTENDRACHE =
            wesen("schattendrache", Schattendrache::new, 2.6f, 2.5f, Schattendrache::attribute, 0x38304a, 0xc060ff);
    public static final DeferredHolder<EntityType<?>, EntityType<Wyrm>> WYRM =
            wesen("wyrm", Wyrm::new, 1.9f, 1.2f, Wyrm::attribute, 0xc89a5c, 0x6e4826);
    public static final DeferredHolder<EntityType<?>, EntityType<Russbock>> RUSSBOCK =
            wesen("russbock", Russbock::new, 0.9f, 1.6f, Russbock::attribute, 0x38312e, 0xff7a2a);
    public static final DeferredHolder<EntityType<?>, EntityType<Kettenhund>> KETTENHUND =
            wesen("kettenhund", Kettenhund::new, 0.8f, 1.0f, Kettenhund::attribute, 0x4a3c36, 0xff7a2a);
    public static final DeferredHolder<EntityType<?>, EntityType<Schlackenkroete>> SCHLACKENKROETE =
            wesen("schlackenkroete", Schlackenkroete::new, 1.1f, 0.8f, Schlackenkroete::attribute, 0x3a302c, 0xff8a2a);
    public static final DeferredHolder<EntityType<?>, EntityType<Pechkraehe>> PECHKRAEHE =
            wesen("pechkraehe", Pechkraehe::new, 0.5f, 0.6f, Pechkraehe::attribute, 0x1c1a20, 0xffc93a);
    public static final DeferredHolder<EntityType<?>, EntityType<Rauchfalter>> RAUCHFALTER =
            wesen("rauchfalter", Rauchfalter::new, 0.5f, 0.5f, Rauchfalter::attribute, 0x6a6468, 0xc8c0c4);
    public static final DeferredHolder<EntityType<?>, EntityType<Klagewurz>> KLAGEWURZ =
            wesen("klagewurz", Klagewurz::new, 0.9f, 1.2f, Klagewurz::attribute, 0x8a8078, 0xa03a48);
    public static final DeferredHolder<EntityType<?>, EntityType<Buesser>> BUESSER =
            wesen("buesser", Buesser::new, 0.6f, 1.9f, Buesser::attribute, 0x5e5146, 0xc8962a);
    public static final DeferredHolder<EntityType<?>, EntityType<Glutrochen>> GLUTROCHEN =
            wesen("glutrochen", Glutrochen::new, 2.6f, 0.9f, Glutrochen::attribute, 0x33292a, 0xff7a2a);
    public static final DeferredHolder<EntityType<?>, EntityType<Saeulengaenger>> SAEULENGAENGER =
            wesen("saeulengaenger", Saeulengaenger::new, 1.5f, 4.2f, Saeulengaenger::attribute, 0x525158, 0xc8501a);
    public static final DeferredHolder<EntityType<?>, EntityType<Versunkener>> VERSUNKENER =
            wesen("versunkener", Versunkener::new, 2.2f, 2.4f, Versunkener::attribute, 0x4a3f3b, 0xff7a2a);
    public static final DeferredHolder<EntityType<?>, EntityType<Namenloser>> NAMENLOSER =
            wesen("namenloser", Namenloser::new, 0.6f, 2.0f, Namenloser::attribute, 0xa59c95, 0x3d3a40);
    public static final DeferredHolder<EntityType<?>, EntityType<Suendenbock>> SUENDENBOCK =
            wesen("suendenbock", Suendenbock::new, 2.3f, 3.1f, Suendenbock::attribute, 0x38322f, 0xe0451f);
    public static final DeferredHolder<EntityType<?>, EntityType<Aschenhase>> ASCHENHASE =
            wesen("aschenhase", Aschenhase::new, 0.6f, 0.6f, Aschenhase::attribute, 0x6f6764, 0xd8cfc6);
    public static final DeferredHolder<EntityType<?>, EntityType<Warzling>> WARZLING =
            wesen("warzling", Warzling::new, 0.6f, 0.95f, Warzling::attribute, 0x8a1f24, 0xffb35a);
    public static final DeferredHolder<EntityType<?>, EntityType<Schwammbaer>> SCHWAMMBAER =
            wesen("schwammbaer", Schwammbaer::new, 1.6f, 1.7f, Schwammbaer::attribute, 0x6b3f3c, 0xd8562c);
    public static final DeferredHolder<EntityType<?>, EntityType<Wirrhirsch>> WIRRHIRSCH =
            wesen("wirrhirsch", Wirrhirsch::new, 0.9f, 2.0f, Wirrhirsch::attribute, 0x1f4a4c, 0x3fd8c4);
    public static final DeferredHolder<EntityType<?>, EntityType<Seelenschlinger>> SEELENSCHLINGER =
            wesen("seelenschlinger", Seelenschlinger::new, 1.2f, 1.0f, Seelenschlinger::attribute, 0x4a3a2c, 0x5fd8e8);
    public static final DeferredHolder<EntityType<?>, EntityType<Glutreiher>> GLUTREIHER =
            wesen("glutreiher", Glutreiher::new, 0.9f, 2.7f, Glutreiher::attribute, 0x3a2f33, 0xff8a3a);
    public static final DeferredHolder<EntityType<?>, EntityType<Glutbalg>> GLUTBALG =
            wesen("glutbalg", Glutbalg::new, 1.1f, 1.7f, Glutbalg::attribute, 0x8a4630, 0xff8a2a);
    public static final DeferredHolder<EntityType<?>, EntityType<Flammenrad>> FLAMMENRAD =
            wesen("flammenrad", Flammenrad::new, 1.3f, 2.1f, Flammenrad::attribute, 0xd8c8a8, 0xff7a2a);
    public static final DeferredHolder<EntityType<?>, EntityType<Dreigesicht>> DREIGESICHT =
            wesen("dreigesicht", Dreigesicht::new, 0.95f, 2.5f, Dreigesicht::attribute, 0x2f7a74, 0xd8a83a);
    public static final DeferredHolder<EntityType<?>, EntityType<Kettenlaterne>> KETTENLATERNE =
            wesen("kettenlaterne", Kettenlaterne::new, 0.95f, 2.5f, Kettenlaterne::attribute, 0x3a4048, 0x58d8e8);
    public static final DeferredHolder<EntityType<?>, EntityType<Scherbenkern>> SCHERBENKERN =
            wesen("scherbenkern", Scherbenkern::new, 1.5f, 1.9f, Scherbenkern::attribute, 0x525158, 0xff6a1e);
    public static final DeferredHolder<EntityType<?>, EntityType<Greifling>> GREIFLING =
            wesen("greifling", Greifling::new, 1.4f, 1.5f, Greifling::attribute, 0x6a3a3e, 0xff6a2a);
    public static final DeferredHolder<EntityType<?>, EntityType<Blinkhase>> BLINKHASE =
            wesen("blinkhase", Blinkhase::new, 0.7f, 0.8f, Blinkhase::attribute, 0xdedeaa, 0xa465c4);
    public static final DeferredHolder<EntityType<?>, EntityType<Chorusbock>> CHORUSBOCK =
            wesen("chorusbock", Chorusbock::new, 1.0f, 1.9f, Chorusbock::attribute, 0xcfcc98, 0x8b6590);
    public static final DeferredHolder<EntityType<?>, EntityType<Leerenqualle>> LEERENQUALLE =
            wesen("leerenqualle", Leerenqualle::new, 2.4f, 1.0f, Leerenqualle::attribute, 0x2a1a50, 0x8c62d6);
    public static final DeferredHolder<EntityType<?>, EntityType<Steinsetzer>> STEINSETZER =
            wesen("steinsetzer", Steinsetzer::new, 0.8f, 2.7f, Steinsetzer::attribute, 0xa8976a, 0x1d1922);
    public static final DeferredHolder<EntityType<?>, EntityType<Versatzwolf>> VERSATZWOLF =
            wesen("versatzwolf", Versatzwolf::new, 1.0f, 1.3f, Versatzwolf::attribute, 0x33283f, 0xc35cf0);
    public static final DeferredHolder<EntityType<?>, EntityType<Leerenrochen>> LEERENROCHEN =
            wesen("leerenrochen", Leerenrochen::new, 3.2f, 0.7f, Leerenrochen::attribute, 0xdcdca4, 0x1e1434);
    public static final DeferredHolder<EntityType<?>, EntityType<Schalenwanderer>> SCHALENWANDERER =
            wesen("schalenwanderer", Schalenwanderer::new, 1.1f, 1.0f, Schalenwanderer::attribute, 0xefe6f2, 0x7d5a8c);
    public static final DeferredHolder<EntityType<?>, EntityType<Halbgesicht>> HALBGESICHT =
            wesen("halbgesicht", Halbgesicht::new, 0.7f, 2.7f, Halbgesicht::attribute, 0x1d1922, 0xa8976a);
    public static final DeferredHolder<EntityType<?>, EntityType<Vergessener>> VERGESSENER =
            wesen("vergessener", Vergessener::new, 0.9f, 3.9f, Vergessener::attribute, 0x1b1720, 0x5a5240);
    public static final DeferredHolder<EntityType<?>, EntityType<Abgrundwal>> ABGRUNDWAL =
            wesen("abgrundwal", Abgrundwal::new, 3.6f, 4.2f, Abgrundwal::attribute, 0x2c2350, 0xc868f0);
    public static final DeferredHolder<EntityType<?>, EntityType<LetzterErbauer>> LETZTER_ERBAUER =
            wesen("letzter_erbauer", LetzterErbauer::new, 1.3f, 3.5f, LetzterErbauer::attribute, 0x5b4a72, 0xdcdca4);
    // neu.py: Wesen

    /** Abgeloestes Glied des Gliederwurms, Brutling des Brutsacks und Hund der Wilden Jagd (keine Arten, kein Spawn-Ei). */
    public static final DeferredHolder<EntityType<?>, EntityType<GliederwurmGlied>> GLIEDERWURM_GLIED =
            wesen("gliederwurm_glied", GliederwurmGlied::new, 0.5f, 0.4f, GliederwurmGlied::attribute, -1, -1);
    /** Zahme Schwingdrachen, Lindwuermer und Wyrme. Keine eigene Art. */
    public static final DeferredHolder<EntityType<?>, EntityType<Verwandter>> VERWANDTER =
            wesen("verwandter", Verwandter::new, 1.8f, 1.3f, Verwandter::attribute, -1, -1);
    public static final DeferredHolder<EntityType<?>, EntityType<Brutling>> BRUTLING =
            wesen("brutling", Brutling::new, 0.35f, 0.3f, Brutling::attribute, -1, -1);
    public static final DeferredHolder<EntityType<?>, EntityType<Jagdhund>> JAGDHUND =
            wesen("jagdhund", Jagdhund::new, 0.8f, 1.1f, Jagdhund::attribute, -1, -1);

    /** Ranke der Dornenkoenigin (kein Wesen). */
    public static final DeferredHolder<EntityType<?>, EntityType<Dornenranke>> DORNENRANKE = TYPEN.register("dornenranke",
            () -> EntityType.Builder.<Dornenranke>of(Dornenranke::new, MobCategory.MISC).sized(1.2f, 2.0f)
                    .clientTrackingRange(8).updateInterval(2).build(Fremde.MOD_ID + ":dornenranke"));

    /** Wurzeln der Klagewurz, halten fest (keine Art). */
    public static final DeferredHolder<EntityType<?>, EntityType<Wurzelgriff>> WURZELGRIFF = TYPEN.register("wurzelgriff",
            () -> EntityType.Builder.<Wurzelgriff>of(Wurzelgriff::new, MobCategory.MISC).sized(1.2f, 1.4f)
                    .clientTrackingRange(8).updateInterval(2).fireImmune().build(Fremde.MOD_ID + ":wurzelgriff"));

    private FremdeEntities()
    {
    }

    private static <T extends Mob> DeferredHolder<EntityType<?>, EntityType<T>> wesen(final String name, final EntityType.EntityFactory<T> fabrik,
                                                                                        final float breite, final float hoehe,
                                                                                        final Supplier<AttributeSupplier.Builder> attribute,
                                                                                        final int farbe1, final int farbe2)
    {
        final DeferredHolder<EntityType<?>, EntityType<T>> typ = TYPEN.register(name, () -> EntityType.Builder.of(fabrik, MobCategory.MISC)
                .sized(breite, hoehe).clientTrackingRange(8).build(Fremde.MOD_ID + ":" + name));
        ATTRIBUTE.add(new Attribute(typ, attribute));
        if (farbe1 < 0)
        {
            return typ;
        }
        EIER.add(ITEMS.register(name + "_spawn_egg", () -> new DeferredSpawnEggItem(typ, farbe1, farbe2, new Item.Properties())));
        return typ;
    }

    public static void register(final IEventBus modBus)
    {
        TYPEN.register(modBus);
        ITEMS.register(modBus);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(Rindenhueter::onBlockAbbau);
        Rindenhueter.treeChopAnbinden();
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(Steinschild::onBlockAbbau);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(Grundhuene::onBlockAbbau);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(Buschgrossmutter::onBlockAbbau);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(Buschgrossmutter::onPflanzen);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(Flimmergeist::onDamage);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(Flimmergeist::onJoin);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(Eisnetz::onPlayerTick);
        modBus.addListener((EntityAttributeCreationEvent event) ->
                ATTRIBUTE.forEach(a -> event.put(a.typ().get(), a.werte().get().build())));
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS)
            {
                EIER.forEach(event::accept);
            }
        });
    }
}
