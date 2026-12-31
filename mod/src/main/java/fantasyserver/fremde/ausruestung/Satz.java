package fantasyserver.fremde.ausruestung;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.inhalt.FremdeItems;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Ruestungen der Fremde (docs/fremde/07-ausruestung.md, Abschnitt 2). Jede Wirkung gilt je Teil, gemischte Ruestungen zaehlen
 * zusammen. Die ersten zehn gibt es als vollen Satz, die uebrigen nur als einzelnes Teil.
 */
public enum Satz
{
    // Schutzwerte: Stiefel, Beine, Brust, Helm
    MOOSFELL("moosfell", 7, 15, 0, 0, SoundEvents.ARMOR_EQUIP_LEATHER, () -> FremdeItems.MOOSFELL, 1, 2, 3, 1),
    DORNEN("dornen", 12, 12, 0, 0, SoundEvents.ARMOR_EQUIP_LEATHER, () -> FremdeItems.DORNENFASER, 1, 4, 5, 2),
    PLATTEN("platten", 15, 9, 0, 0, SoundEvents.ARMOR_EQUIP_TURTLE, () -> FremdeItems.PANZERPLATTE, 2, 5, 6, 2),
    STEINSCHUPPEN("steinschuppen", 28, 8, 1, 0.05f, SoundEvents.ARMOR_EQUIP_IRON, () -> FremdeItems.STEINSCHUPPE, 3, 6, 7, 2),
    SCHLINGER("schlinger", 15, 12, 0, 0, SoundEvents.ARMOR_EQUIP_TURTLE, () -> FremdeItems.SCHLINGERSCHUPPE, 1, 4, 5, 2),
    BAERENFELL("baerenfell", 13, 14, 0, 0, SoundEvents.ARMOR_EQUIP_LEATHER, () -> FremdeItems.BAERENFELL, 2, 4, 5, 2),
    GLUTFELL("glutfell", 13, 14, 0, 0, SoundEvents.ARMOR_EQUIP_LEATHER, () -> FremdeItems.GLUTFELL, 2, 4, 5, 2),
    FIRNPELZ("firnpelz", 25, 14, 1, 0, SoundEvents.ARMOR_EQUIP_LEATHER, () -> FremdeItems.FIRNPELZ, 2, 5, 7, 3),
    WANDLER("wandler", 16, 18, 0, 0, SoundEvents.ARMOR_EQUIP_LEATHER, () -> FremdeItems.WANDLERHAUT, 1, 4, 5, 2),
    FROSTSEIDE("frostseide", 20, 22, 0, 0, SoundEvents.ARMOR_EQUIP_LEATHER, () -> FremdeItems.FROSTSEIDE, 1, 4, 5, 2),
    LINDWURM("lindwurm", 30, 12, 1, 0.1f, SoundEvents.ARMOR_EQUIP_TURTLE, () -> FremdeItems.LINDWURMSCHUPPE, 3, 6, 7, 3),
    DRACHEN("drachen", 37, 15, 3, 0.1f, SoundEvents.ARMOR_EQUIP_NETHERITE, () -> FremdeItems.DRACHENSCHUPPE, 3, 6, 8, 3),
    // Wie die Feuerdrachenruestung (DRACHEN), jede schuetzt vor etwas anderem
    ERDDRACHEN("erddrachen", 37, 15, 3, 0.1f, SoundEvents.ARMOR_EQUIP_NETHERITE, () -> FremdeItems.ERDSCHUPPE, 3, 6, 8, 3),
    WASSERDRACHEN("wasserdrachen", 37, 15, 3, 0.1f, SoundEvents.ARMOR_EQUIP_NETHERITE, () -> FremdeItems.WASSERSCHUPPE, 3, 6, 8, 3),
    LUFTDRACHEN("luftdrachen", 37, 15, 3, 0.1f, SoundEvents.ARMOR_EQUIP_NETHERITE, () -> FremdeItems.LUFTSCHUPPE, 3, 6, 8, 3),
    LICHTDRACHEN("lichtdrachen", 37, 15, 3, 0.1f, SoundEvents.ARMOR_EQUIP_NETHERITE, () -> FremdeItems.LICHTSCHUPPE, 3, 6, 8, 3),
    SCHATTENDRACHEN("schattendrachen", 37, 15, 3, 0.1f, SoundEvents.ARMOR_EQUIP_NETHERITE, () -> FremdeItems.SCHATTENSCHUPPE, 3, 6, 8, 3),
    // Einzelteile
    DISTEL("distel", 10, 15, 0, 0, SoundEvents.ARMOR_EQUIP_LEATHER, () -> FremdeItems.DISTELFELL, 1, 0, 0, 0),
    STEIGEISEN("steigeisen", 15, 9, 0, 0, SoundEvents.ARMOR_EQUIP_CHAIN, () -> FremdeItems.HORNSPAENE, 2, 0, 0, 0),
    LEISE("leise", 10, 15, 0, 0, SoundEvents.ARMOR_EQUIP_LEATHER, () -> FremdeItems.EULENFEDER, 1, 0, 0, 0),
    GEZEITEN("gezeiten", 20, 15, 0, 0, SoundEvents.ARMOR_EQUIP_TURTLE, () -> FremdeItems.SCHLINGERSCHUPPE, 0, 0, 0, 2),
    QUALLE("qualle", 33, 18, 2, 0, SoundEvents.ARMOR_EQUIP_TURTLE, () -> FremdeItems.TIEFENPERLE, 0, 0, 0, 3),
    URALT("uralt", 40, 12, 3, 0.2f, SoundEvents.ARMOR_EQUIP_NETHERITE, () -> FremdeItems.STEINSCHUPPE, 0, 0, 9, 0),
    LOT("lot", 15, 15, 0, 0, SoundEvents.ARMOR_EQUIP_IRON, () -> FremdeItems.SCHWEREKERN, 2, 0, 0, 0),
    SALAMANDER("salamander", 13, 14, 0, 0, SoundEvents.ARMOR_EQUIP_LEATHER, () -> FremdeItems.SALAMANDERHAUT, 2, 0, 0, 0),
    HORN("horn", 35, 15, 2, 0.1f, SoundEvents.ARMOR_EQUIP_NETHERITE, () -> FremdeItems.SCHWARZGLUT, 0, 0, 0, 3),
    ASCHE("asche", 12, 15, 0, 0, SoundEvents.ARMOR_EQUIP_LEATHER, () -> FremdeItems.RUSSFELL, 1, 0, 0, 0),
    SCHLEIER("schleier", 12, 20, 0, 0, SoundEvents.ARMOR_EQUIP_LEATHER, () -> FremdeItems.GELBES_TUCH, 0, 0, 0, 1);

    /** Die vollen Saetze. */
    public static final List<Satz> SAETZE = List.of(MOOSFELL, DORNEN, PLATTEN, STEINSCHUPPEN, SCHLINGER, BAERENFELL, GLUTFELL, FIRNPELZ, WANDLER,
            FROSTSEIDE, LINDWURM, DRACHEN, ERDDRACHEN, WASSERDRACHEN, LUFTDRACHEN, LICHTDRACHEN, SCHATTENDRACHEN);
    /** Die Ruestungen aus den Schuppen echter Drachen, eine je Element. */
    public static final List<Satz> ECHTE_DRACHEN = List.of(DRACHEN, ERDDRACHEN, WASSERDRACHEN, LUFTDRACHEN, LICHTDRACHEN, SCHATTENDRACHEN);

    private static final DeferredRegister<ArmorMaterial> MATERIALIEN = DeferredRegister.create(Registries.ARMOR_MATERIAL, Fremde.MOD_ID);

    private final String pfad;
    private final int haltbarkeit;
    private DeferredHolder<ArmorMaterial, ArmorMaterial> material;
    private final Supplier<ArmorMaterial> bau;

    Satz(final String pfad, final int haltbarkeit, final int verzauberbar, final float haerte, final float standfest, final Holder<SoundEvent> klang,
         final Supplier<? extends ItemLike> reparatur, final int stiefel, final int beine, final int brust, final int helm)
    {
        this.pfad = pfad;
        this.haltbarkeit = haltbarkeit;
        bau = () -> {
            final Map<ArmorItem.Type, Integer> schutz = new EnumMap<>(ArmorItem.Type.class);
            schutz.put(ArmorItem.Type.BOOTS, stiefel);
            schutz.put(ArmorItem.Type.LEGGINGS, beine);
            schutz.put(ArmorItem.Type.CHESTPLATE, brust);
            schutz.put(ArmorItem.Type.HELMET, helm);
            schutz.put(ArmorItem.Type.BODY, brust);
            return new ArmorMaterial(schutz, verzauberbar, klang, () -> Ingredient.of(reparatur.get()),
                    List.of(new ArmorMaterial.Layer(Fremde.id(pfad))), haerte, standfest);
        };
    }

    public String pfad()
    {
        return pfad;
    }

    public int haltbarkeit()
    {
        return haltbarkeit;
    }

    public Holder<ArmorMaterial> material()
    {
        return material;
    }

    static void register(final IEventBus modBus)
    {
        for (final Satz s : values())
        {
            s.material = MATERIALIEN.register(s.pfad, s.bau);
        }
        MATERIALIEN.register(modBus);
    }
}
