package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.wesen.Vorkommen;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.wesen.WesenRegister;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * M3: Vorstoss durch Jahreszeit und Biom. Die Frostwolf-Tabelle aus docs/fremde/01-grundlagen.md, Abschnitt 6.
 * Laeuft mit: gradlew runGameTestServer
 */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class VorstossTests
{
    private static final String TEMPLATE = "leer";
    private static final double ABFALL = 0.30;
    private static final double RAND = 0.03;

    /**
     * Frostwolf laut Konzept: Heimat 3, im Winter ueberall, Winter +1, Herbst +0,3, Sommer −1, Schneebiome +1.
     */
    private static WesenDefinition frostwolf(final int grenze)
    {
        final WesenDefinition.Daten d = new WesenDefinition.Daten(Optional.empty(), "rudel", "feindlich", 3, 120, grenze,
                Optional.empty(), WesenDefinition.SAISONS,
                new WesenDefinition.Biome(List.of("#fremde:kalt"), Map.of("winter", List.of("#fremde:ueberall"))), List.of(),
                new WesenDefinition.Vorstoss(Map.of("winter", 1.0, "herbst", 0.3, "sommer", -1.0), Map.of("#fremde:schnee", 1.0), Map.of()),
                WesenDefinition.Spawn.STANDARD);
        return new WesenDefinition(Fremde.id("frostwolf"), Fremde.id("frostwolf"), d);
    }

    private static Holder<Biome> biom(final GameTestHelper helper, final ResourceKey<Biome> key)
    {
        return helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(key);
    }

    private static Vorkommen.Ergebnis rechne(final WesenDefinition def, final int grundfront, final double ein, final String saison,
                                            final Holder<Biome> biom, final int ring)
    {
        return Vorkommen.berechne(def, grundfront, ein, saison, biom, ring, 0, ABFALL, RAND);
    }

    private static void nah(final GameTestHelper helper, final double ist, final double soll, final String was)
    {
        helper.assertTrue(Math.abs(ist - soll) < 1e-6, was + ": erwartet " + soll + ", ist " + ist);
    }

    @GameTest(template = TEMPLATE)
    public static void biomTagsGeladen(final GameTestHelper helper)
    {
        final Map<ResourceKey<Biome>, String> faelle = Map.of(
                Biomes.SNOWY_PLAINS, "schnee", Biomes.TAIGA, "kalt", Biomes.FOREST, "wald", Biomes.DARK_FOREST, "dunkelwald",
                Biomes.PLAINS, "ebene", Biomes.SWAMP, "sumpf", Biomes.SAVANNA, "savanne", Biomes.DEEP_OCEAN, "tiefsee",
                Biomes.DESERT, "ueberall");
        faelle.forEach((key, tag) -> helper.assertTrue(biom(helper, key).is(TagKey.create(Registries.BIOME, Fremde.id(tag))),
                key.location() + " fehlt in #fremde:" + tag));
        helper.assertFalse(biom(helper, Biomes.TAIGA).is(TagKey.create(Registries.BIOME, Fremde.id("schnee"))), "Taiga ist kein Schneebiom");
        helper.assertFalse(biom(helper, Biomes.DESERT).is(TagKey.create(Registries.BIOME, Fremde.id("kalt"))), "Wueste ist nicht kalt");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void frostwolfTabelle(final GameTestHelper helper)
    {
        final WesenDefinition wolf = frostwolf(0);
        final Holder<Biome> taiga = biom(helper, Biomes.TAIGA);
        final Holder<Biome> schnee = biom(helper, Biomes.SNOWY_PLAINS);
        final Holder<Biome> wueste = biom(helper, Biomes.DESERT);

        // Fruehling, kaltes Biom: Front 2 → Ring 4 bis 2, in Ring 1 nur Rand
        Vorkommen.Ergebnis e = rechne(wolf, 2, 1, "fruehling", taiga, 2);
        nah(helper, e.effektiveFront(), 2.0, "Fruehling Front");
        nah(helper, e.anteil(), 0.7, "Fruehling Ring 2 (ein Ring von der Heimat)");
        nah(helper, rechne(wolf, 2, 1, "fruehling", taiga, 3).anteil(), 1.0, "Fruehling Ring 3 (Heimat)");
        nah(helper, rechne(wolf, 2, 1, "fruehling", taiga, 1).anteil(), RAND * 0.49, "Fruehling Ring 1 (Rand)");
        nah(helper, rechne(wolf, 2, 1, "fruehling", taiga, 0).anteil(), 0.0, "Fruehling Ring 0");

        // Sommer, kaltes Biom: Front 3 → Ring 4 und 3
        e = rechne(wolf, 2, 1, "sommer", taiga, 2);
        nah(helper, e.effektiveFront(), 3.0, "Sommer Front");
        nah(helper, e.anteil(), RAND * 0.7, "Sommer Ring 2 nur Rand");

        // Winter, beliebiges Biom: Front 1 → Ring 4 bis 1, das Heimatland bleibt frei
        e = rechne(wolf, 2, 1, "winter", wueste, 1);
        nah(helper, e.effektiveFront(), 1.0, "Winter Wueste Front");
        helper.assertTrue(e.grund() == Vorkommen.Grund.JA, "Winter: Wueste muss erlaubt sein");
        nah(helper, rechne(wolf, 2, 1, "winter", wueste, 0).anteil(), 0.0, "Winter Ring 0 frei");

        // Winter, Schneebiom: Front 0, ins Heimatland aber erst, wenn die Grundfront dort ist
        e = rechne(wolf, 2, 1, "winter", schnee, 0);
        nah(helper, e.effektiveFront(), 0.0, "Winter Schnee Front");
        nah(helper, e.anteil(), 0.0, "Winter Schnee Ring 0 frei");
        helper.assertTrue(e.grund() == Vorkommen.Grund.AUSSERHALB_FRONT, "Winter Schnee Ring 0: Grund");
        nah(helper, rechne(wolf, 0, 1, "winter", schnee, 0).anteil(), Math.pow(0.7, 3), "bis zum Spawn gewandert");

        // Ausserhalb des Winters keine Wueste
        helper.assertTrue(rechne(wolf, 2, 1, "fruehling", wueste, 3).grund() == Vorkommen.Grund.FALSCHES_BIOM, "Fruehling Wueste");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void bruchteileUndRand(final GameTestHelper helper)
    {
        nah(helper, Vorkommen.frontAnteil(1.4, 1, RAND), 1 - 0.4 * 0.97, "Front 1,4 Ring 1");
        nah(helper, Vorkommen.frontAnteil(1.4, 0, RAND), RAND * 0.6, "Front 1,4 Ring 0");
        nah(helper, Vorkommen.frontAnteil(1.0, 0, RAND), RAND, "Front 1,0 Ring 0");
        nah(helper, Vorkommen.frontAnteil(1.0, 1, RAND), 1.0, "Front 1,0 Ring 1");
        nah(helper, Vorkommen.frontAnteil(2.0, 0, RAND), 0.0, "Front 2,0 Ring 0");
        nah(helper, Vorkommen.frontAnteil(4.3, 4, RAND), 1 - 0.3 * 0.97, "Front 4,3 Ring 4");
        nah(helper, Vorkommen.frontAnteil(5.0, 4, RAND), 0.0, "Front 5 kommt nicht vor");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void grenzeBegrenztVorstoss(final GameTestHelper helper)
    {
        final WesenDefinition wolf = frostwolf(2);
        final Vorkommen.Ergebnis e = rechne(wolf, 2, 1, "winter", biom(helper, Biomes.SNOWY_PLAINS), 0);
        nah(helper, e.effektiveFront(), 2.0, "Grenze 2 trotz Winter und Schnee");
        nah(helper, e.anteil(), 0.0, "Ring 0 jenseits der Grenze");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void einwanderungUndOhneJahreszeit(final GameTestHelper helper)
    {
        final WesenDefinition wolf = frostwolf(0);
        final Holder<Biome> taiga = biom(helper, Biomes.TAIGA);
        nah(helper, rechne(wolf, 2, 0.5, "fruehling", taiga, 2).anteil(), 0.35, "Einwanderung halbiert neuen Ring");
        nah(helper, rechne(wolf, 2, 0.5, "fruehling", taiga, 3).anteil(), 1.0, "Heimat unberuehrt");
        // Ohne Ecliptic Seasons: aktiv, kein Jahreszeiten-Vorstoss, Basisliste
        final Vorkommen.Ergebnis e = rechne(wolf, 2, 1, null, taiga, 2);
        nah(helper, e.effektiveFront(), 2.0, "Ohne Jahreszeit");
        helper.assertTrue(e.grund() == Vorkommen.Grund.JA, "Ohne Jahreszeit aktiv");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void grenzlandAktivUndSonderorte(final GameTestHelper helper)
    {
        final WesenDefinition pilzling = WesenRegister.get(Fremde.id("pilzling"));
        final WesenDefinition irrlicht = WesenRegister.get(Fremde.id("irrlicht"));
        helper.assertTrue(pilzling != null && irrlicht != null, "Grenzland-Wesen fehlen");
        final Holder<Biome> ebene = biom(helper, Biomes.PLAINS);
        helper.assertTrue(rechne(pilzling, 1, 1, "sommer", ebene, 1).grund() == Vorkommen.Grund.NICHT_AKTIV, "Pilzling nur im Herbst");
        helper.assertTrue(rechne(pilzling, 1, 1, "herbst", ebene, 1).grund() == Vorkommen.Grund.NUR_SONDERORTE, "Pilzling in Ebene nur unter Tage");
        helper.assertTrue(rechne(pilzling, 1, 1, "herbst", biom(helper, Biomes.DARK_FOREST), 1).grund() == Vorkommen.Grund.JA, "Pilzling im Dunkelwald");
        // Irrlicht: Herbst +0,5 → Front 0,5, das Heimatland bleibt trotzdem frei, bis es gewandert ist
        final Vorkommen.Ergebnis e = rechne(irrlicht, 1, 1, "herbst", biom(helper, Biomes.SWAMP), 0);
        nah(helper, e.effektiveFront(), 0.5, "Irrlicht Herbst Front");
        nah(helper, e.anteil(), 0.0, "Irrlicht Herbst Ring 0");
        nah(helper, rechne(irrlicht, 0, 0.5, "herbst", biom(helper, Biomes.SWAMP), 0).anteil(), 0.35, "halb eingewandert");
        helper.succeed();
    }
}
