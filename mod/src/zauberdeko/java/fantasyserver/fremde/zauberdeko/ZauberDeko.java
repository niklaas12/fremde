package fantasyserver.fremde.zauberdeko;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Zauber fuer Iron's Spells 'n Spellbooks und Deko. Eigener Einstieg neben der Hauptklasse (NeoForge erlaubt mehrere je Mod),
 * damit beides fuer sich steht. Die Zauber gibt es nur, wenn Iron's geladen ist: Ohne den Mod wird {@link Zauberliste} nie
 * angefasst. In den Kreativ-Reiter nimmt FremdeTab alles mit der Mod-ID von selbst auf. Texturen, Modelle, Rezepte und Texte macht werkzeuge/zauberdeko/inhalt.py nach src/zauberdeko/resources.
 */
@Mod(ZauberDeko.MODID)
public final class ZauberDeko {
    public static final String MODID = "fremde";
    private static final DeferredRegister<EntityType<?>> WESEN = DeferredRegister.create(Registries.ENTITY_TYPE, MODID);

    /** Sichtbarer oder unsichtbarer Traeger eines Zaubers, siehe {@link ZauberFeld}. Nie gespeichert. */
    public static final DeferredHolder<EntityType<?>, EntityType<ZauberFeld>> FELD = WESEN.register("zauberfeld",
            () -> EntityType.Builder.<ZauberFeld>of(ZauberFeld::new, MobCategory.MISC).sized(0.5f, 0.5f).clientTrackingRange(8).updateInterval(1)
                    .noSave().noSummon().fireImmune().build(MODID + ":zauberfeld"));

    public ZauberDeko(IEventBus bus) {
        Dekoliste.laden();
        Deko.BLOECKE.register(bus);
        Deko.GEGENSTAENDE.register(bus);
        Deko.BLOCKWESEN.register(bus);
        WESEN.register(bus);
        if (ModList.get().isLoaded("irons_spellbooks")) Zauberliste.register(bus);
    }

    public static ResourceLocation id(String pfad) {
        return ResourceLocation.fromNamespaceAndPath(MODID, pfad);
    }
}
