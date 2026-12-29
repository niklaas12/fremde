package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.spawn.Ruhe;
import fantasyserver.fremde.spawn.Spawner;
import fantasyserver.fremde.spawn.Staerke;
import fantasyserver.fremde.unruhe.Stufe;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.wesen.WesenRegister;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.biome.Biomes;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/**
 * M8: Ringbonus, Eliten und Ruhe fuer Bauende.
 */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class StaerkeTests
{
    private static final String TEMPLATE = "leer";
    private static final List<Double> CHANCEN = List.of(0.0, 0.0, 0.03, 0.06, 0.10);

    private static WesenDefinition def(final String name)
    {
        final WesenDefinition d = WesenRegister.get(Fremde.id(name));
        if (d == null) throw new IllegalStateException("Wesen fehlt: " + name);
        return d;
    }

    private static void nah(final GameTestHelper h, final double ist, final double soll, final String was)
    {
        h.assertTrue(Math.abs(ist - soll) < 1e-6, was + ": erwartet " + soll + ", ist " + ist);
    }

    @GameTest(template = TEMPLATE)
    public static void ringbonusWerte(final GameTestHelper h)
    {
        final java.util.List<Double> liste = java.util.List.of(0.0, 0.1, 0.3, 0.65, 1.1, 1.6);
        nah(h, Staerke.ringBonus(0.9, liste), 0.0, "Heimatland");
        nah(h, Staerke.ringBonus(1, liste), 0.1, "Beginn von Ring 1");
        nah(h, Staerke.ringBonus(1.5, liste), 0.2, "Mitte von Ring 1");
        nah(h, Staerke.ringBonus(4, liste), 1.1, "Beginn von Ring 4");
        nah(h, Staerke.ringBonus(4.5, liste), 1.35, "tief in Ring 4");
        double vorher = 0;
        double sprung = 0;
        for (int i = 1; i <= 5; i++)
        {
            final double b = Staerke.ringBonus(Math.min(4.999, i), fantasyserver.fremde.Config.RINGE_LEBEN.get());
            h.assertTrue(b - vorher >= sprung - 0.01, "nach aussen immer schneller, Ring " + i);
            sprung = b - vorher;
            vorher = b;
        }
        final Mob fern = h.spawn(FremdeEntities.GLUTWURM.get(), 2, 2, 4);
        final double grund = fern.getMaxHealth();
        Staerke.ringBonusAnwenden(fern, 4);
        nah(h, fern.getMaxHealth() / grund, 1.55, "wer in Ring 4 zuhause ist, bekommt die Haelfte");
        fern.discard();
        final Mob drache = h.spawn(FremdeEntities.ERDDRACHE.get(), 2, 2, 4);
        nah(h, Staerke.heimatAnteil(drache), 0.5, "echte Drachen sind in Ring 4 zuhause");
        drache.discard();
        final Mob schnecke = h.spawn(FremdeEntities.ECHOSCHNECKE.get(), 2, 2, 4);
        nah(h, Staerke.heimatAnteil(schnecke), 0.5, "seltene Arten in ihrem innersten Ring");
        schnecke.discard();
        final Mob fuchs = h.spawn(FremdeEntities.DUENENFUCHS.get(), 2, 2, 4);
        nah(h, Staerke.heimatAnteil(fuchs), 0.8, "auch weiter innen");
        fuchs.discard();
        final Mob dorn = h.spawn(FremdeEntities.DORNLING.get(), 2, 2, 2);
        Staerke.ringBonusAnwenden(dorn, 3);
        nah(h, dorn.getMaxHealth(), 12 * 1.65, "Dornling Ring 3: Leben");
        nah(h, dorn.getHealth(), dorn.getMaxHealth(), "Leben aufgefuellt");
        nah(h, dorn.getAttributeValue(Attributes.ATTACK_DAMAGE), 3 * 1.5, "Dornling Ring 3: Schaden");
        Staerke.ringBonusAnwenden(dorn, 3);
        nah(h, dorn.getMaxHealth(), 12 * 1.65, "zweimal anwenden stapelt nicht");
        final Mob bock = h.spawn(FremdeEntities.MOOSBOCK.get(), 4, 2, 2);
        Staerke.ringBonusAnwenden(bock, 2);
        nah(h, bock.getMaxHealth(), 14 * 1.3, "Moosbock ohne Angriffswert: nur Leben");
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void eliteRegeln(final GameTestHelper h)
    {
        final WesenDefinition dorn = def("dornling");
        h.assertTrue(dorn.daten().elite().isPresent(), "Dornling hat eine Elite");
        h.assertTrue(def("moosbock").daten().elite().isEmpty(), "Moosbock (passiv) hat keine Elite");
        h.assertTrue(def("irrlicht").daten().elite().isEmpty(), "Irrlicht hat keine Elite");
        nah(h, Staerke.eliteChance(dorn, Stufe.WACHSAM, 1, 0, CHANCEN, 0.5, 0.3), 0, "unter Unruhig keine Eliten");
        nah(h, Staerke.eliteChance(dorn, Stufe.UNRUHIG, 1, 0, CHANCEN, 0.5, 0.3), 0.03, "Unruhig 3 %");
        nah(h, Staerke.eliteChance(dorn, Stufe.ERWACHT, 2, 0, CHANCEN, 0.5, 0.3), 0.10, "Erwacht 10 %");
        nah(h, Staerke.eliteChance(dorn, Stufe.ERWACHT, 0, 0, CHANCEN, 0.5, 0.3), 0.05, "Heimatland halbiert");
        nah(h, Staerke.eliteChance(dorn, Stufe.ERWACHT, 2, 0.3, CHANCEN, 0.5, 0.3), 0, "bewohnt: keine Eliten");
        nah(h, Staerke.eliteChance(def("moosbock"), Stufe.ERWACHT, 2, 0, CHANCEN, 0.5, 0.3), 0, "passiv: keine Eliten");
        final Mob mob = h.spawn(FremdeEntities.DORNLING.get(), 2, 2, 2);
        h.assertFalse(Staerke.eliteWuerfeln(h.getLevel(), mob, dorn, Stufe.ERWACHT, 2, 0, h.getLevel().getRandom()) && !Staerke.apotheosisDa(),
                "ohne Apotheosis keine Elite");
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void ruheFuerBauende(final GameTestHelper h)
    {
        nah(h, Ruhe.feindAnteil(0, 1.5, 0.1), 1.0, "Wildnis: alle feindlichen Spawns");
        nah(h, Ruhe.feindAnteil(0.3, 1.5, 0.1), 0.55, "kleines Lager");
        nah(h, Ruhe.feindAnteil(0.6, 1.5, 0.1), 0.1, "Dorf: nur noch der Rest");
        nah(h, Ruhe.feindAnteil(1.0, 1.5, 0.1), 0.1, "Minimum");
        h.assertFalse(Ruhe.bewohnt(0.29), "0,29 nicht bewohnt");
        h.assertTrue(Ruhe.bewohnt(0.3), "0,3 bewohnt");
        h.assertTrue(Ruhe.feindlich(def("dornling")) && !Ruhe.feindlich(def("pilzling")), "nur feindliche Wesen zaehlen");
        // Licht: ab Aufgewuehlt auch bei Licht, aber nie an bewohnten Orten
        final WesenDefinition dorn = def("dornling");
        final var biom = h.getLevel().registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.FOREST);
        final Spawner.Umstaende draussen = new Spawner.Umstaende(1, Stufe.AUFGEWUEHLT, 0.2, "sommer", biom, Spawner.Lage.OBERFLAECHE, 15, true);
        final Spawner.Umstaende lager = new Spawner.Umstaende(1, Stufe.AUFGEWUEHLT, 0.35, "sommer", biom, Spawner.Lage.OBERFLAECHE, 15, true);
        h.assertTrue(Spawner.gewicht(dorn, 1, 1.0, draussen, 0, 0.3, 0.03) > 0, "Aufgewuehlt draussen: auch bei Licht");
        h.assertTrue(Spawner.gewicht(dorn, 1, 1.0, lager, 0, 0.3, 0.03) == 0, "bewohnt: nie bei Licht");
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void feindlicheImUmkreis(final GameTestHelper h)
    {
        final int vorher = Spawner.anzahlFeindlichNahe(h.getLevel(), h.absolutePos(new net.minecraft.core.BlockPos(2, 2, 2)));
        h.spawn(FremdeEntities.DORNLING.get(), 2, 2, 2);
        h.spawn(FremdeEntities.MOOSBOCK.get(), 3, 2, 2);
        h.spawn(FremdeEntities.PILZLING.get(), 4, 2, 2);
        final int nachher = Spawner.anzahlFeindlichNahe(h.getLevel(), h.absolutePos(new net.minecraft.core.BlockPos(2, 2, 2)));
        h.assertTrue(nachher - vorher == 1, "nur der Dornling zaehlt als feindlich, Differenz " + (nachher - vorher));
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void weltStufenWerte(final GameTestHelper h)
    {
        final List<Double> liste = List.of(0.0, 0.25, 0.6, 1.2, 2.5);
        nah(h, Staerke.stufenWert(liste, 0, 9), 0.0, "Haven");
        nah(h, Staerke.stufenWert(liste, 4, 9), 2.5, "Pinnacle");
        nah(h, Staerke.stufenWert(liste, 7, 9), 2.5, "zu hohe Stufe: letzter Wert");
        nah(h, Staerke.stufenWert(List.of(), 3, 9), 9.0, "leere Liste: Standard");
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void weltStufeKaempferUndFuerst(final GameTestHelper h)
    {
        final Mob dorn = h.spawn(FremdeEntities.DORNLING.get(), 2, 2, 2);
        Staerke.stufeAnwenden(dorn, 4);
        nah(h, dorn.getMaxHealth(), 12 * 3.5, "Dornling Pinnacle: Leben +250 %");
        nah(h, dorn.getAttributeValue(Attributes.ATTACK_DAMAGE), 3 * 2.2, "Dornling Pinnacle: Schaden +120 %");
        Staerke.stufeAnwenden(dorn, 4);
        nah(h, dorn.getMaxHealth(), 12 * 3.5, "zweimal anwenden stapelt nicht");
        final var wurm = h.spawn(FremdeEntities.GLUTWURM.get(), 4, 2, 2);
        Staerke.fuerstProfil(wurm, 4);
        // Vanilla begrenzt das Leben auf 1024; Apothic Attributes (im Modpack) hebt die Grenze an
        final double grenze = ((net.minecraft.world.entity.ai.attributes.RangedAttribute) Attributes.MAX_HEALTH.value()).getMaxValue();
        nah(h, wurm.getMaxHealth(), Math.min(grenze, 320 * 45), "Glutwurm Pinnacle: Leben (bis zur Grenze " + grenze + ")");
        nah(h, wurm.getAttributeValue(Attributes.ATTACK_DAMAGE), 14 * 7, "Glutwurm Pinnacle: Schaden");
        nah(h, wurm.skaliert(12f), 84.0, "Ausbruch waechst mit dem Schaden");
        final var koenigin = h.spawn(FremdeEntities.DORNENKOENIGIN.get(), 6, 2, 2);
        nah(h, koenigin.skaliert(2f), 2.0, "ohne Stufe bleibt der Grundwert");
        h.succeed();
    }
}
