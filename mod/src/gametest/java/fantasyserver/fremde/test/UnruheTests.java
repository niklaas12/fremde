package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.unruhe.Regeln;
import fantasyserver.fremde.unruhe.Stufe;
import fantasyserver.fremde.unruhe.Unruhe;
import fantasyserver.fremde.unruhe.UnruheDaten;
import fantasyserver.fremde.welt.FremdeDaten;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.wesen.WesenRegister;
import fantasyserver.fremde.wesen.Zurueckdraengen;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Unruhe durch Taten, mit Schonfrist, Abklingen und Stufen (docs/fremde/01-grundlagen.md, Abschnitt 7).
 * Laeuft mit: gradlew runGameTestServer
 */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class UnruheTests
{
    private static final String TEMPLATE = "leer";
    private static final Regeln R = Regeln.STANDARD;
    private static final long TAG = FremdeDaten.TICKS_PRO_TAG;
    private static final long A = UnruheDaten.region(0, 0);

    private static void nah(final GameTestHelper helper, final double ist, final double soll, final double tol, final String was)
    {
        helper.assertTrue(Math.abs(ist - soll) <= tol, was + ": erwartet " + soll + ", ist " + ist);
    }

    @GameTest(template = TEMPLATE)
    public static void stufen(final GameTestHelper helper)
    {
        helper.assertTrue(Stufe.von(0, Stufe.STANDARD) == Stufe.STILL, "0");
        helper.assertTrue(Stufe.von(9.9, Stufe.STANDARD) == Stufe.STILL, "9,9");
        helper.assertTrue(Stufe.von(10, Stufe.STANDARD) == Stufe.WACHSAM, "10");
        helper.assertTrue(Stufe.von(30, Stufe.STANDARD) == Stufe.UNRUHIG, "30");
        helper.assertTrue(Stufe.von(54.9, Stufe.STANDARD) == Stufe.UNRUHIG, "54,9");
        helper.assertTrue(Stufe.von(55, Stufe.STANDARD) == Stufe.AUFGEWUEHLT, "55");
        helper.assertTrue(Stufe.von(80, Stufe.STANDARD) == Stufe.ERWACHT, "80");
        helper.assertTrue(Stufe.von(100, Stufe.STANDARD) == Stufe.ERWACHT, "100");
        helper.succeed();
    }

    private static WesenDefinition def(final String name)
    {
        return WesenRegister.get(Fremde.id(name));
    }

    /** In Ring 4 wecken 14 Einzelwesen, 7 grosse oder 10 Rudel zu viert die Region. Wer nur da ist, weckt nichts. */
    @GameTest(template = TEMPLATE)
    public static void killsWeckenDieRegion(final GameTestHelper helper)
    {
        final UnruheDaten d = new UnruheDaten();
        nah(helper, Unruhe.killPunkte(def("dornling"), R), 2, 0, "Rudelwesen");
        nah(helper, Unruhe.killPunkte(def("knochensammler"), R), 6, 0, "Einzelwesen");
        nah(helper, Unruhe.killPunkte(def("riese"), R), 12, 0, "Grosswesen");
        nah(helper, Unruhe.killPunkte(def("dornenkoenigin"), R), 0, 0, "Fuersten zaehlen nicht");
        nah(helper, Unruhe.killPunkte(def("stueckwerk"), R), 0, 0, "Wesen ausserhalb der Stufen zaehlen nicht");
        for (int i = 0; i < 13; i++)
        {
            Unruhe.anwenden(d, A, 6, n -> false, 0, R);
        }
        helper.assertTrue(Stufe.von(d.wert(A, 0, R), Stufe.STANDARD) == Stufe.AUFGEWUEHLT, "13 Einzelwesen: noch nicht erwacht");
        Unruhe.anwenden(d, A, 6, n -> false, 0, R);
        helper.assertTrue(Stufe.von(d.wert(A, 0, R), Stufe.STANDARD) == Stufe.ERWACHT, "14 Einzelwesen: erwacht");
        // Nachbar bekommt 50 %, die Region dahinter 20 %
        nah(helper, d.wert(UnruheDaten.region(1, 1), 0, R), 42, 1e-9, "Nachbarregion");
        nah(helper, d.wert(UnruheDaten.region(2, 0), 0, R), 16.8, 1e-9, "zwei Regionen weiter");
        nah(helper, d.wert(UnruheDaten.region(3, 0), 0, R), 0, 0, "drei Regionen weiter nichts");
        for (int i = 0; i < 10; i++)
        {
            Unruhe.anwenden(d, A, 6, n -> false, 0, R);
        }
        nah(helper, d.wert(A, 0, R), 100, 0, "Deckel");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void gesperrteNachbarnBleibenStill(final GameTestHelper helper)
    {
        final UnruheDaten d = new UnruheDaten();
        final long heimat = UnruheDaten.region(-1, 0);
        Unruhe.anwenden(d, A, 40, n -> n == heimat, 0, R);
        nah(helper, d.wert(heimat, 0, R), 0, 0, "Heimatland oder bewohnt: kein Anteil");
        nah(helper, d.wert(UnruheDaten.region(1, 0), 0, R), 20, 1e-9, "andere Nachbarn schon");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void abbauIstGedeckelt(final GameTestHelper helper)
    {
        nah(helper, R.abbau(0), 0, 0, "nichts abgebaut");
        nah(helper, R.abbau(10), 0.1, 1e-9, "10 Bloecke");
        nah(helper, R.abbau(5000), 0.25, 1e-9, "Deckel je Minute");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void faktorNachRingUndZivilisation(final GameTestHelper helper)
    {
        nah(helper, Unruhe.faktor(0, 0), 0, 0, "Heimatland: nie");
        nah(helper, Unruhe.faktor(4, 0.3), 0, 0, "bewohnt: nie");
        nah(helper, Unruhe.faktor(4, 0.2), 1, 0, "Lagerfeuer in Ring 4");
        for (int ring = 1; ring <= 4; ring++)
        {
            helper.assertTrue(Unruhe.faktor(ring, 0) > Unruhe.faktor(ring - 1, 0), "weiter aussen zaehlt mehr: Ring " + ring);
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void schonfristUndHalbwertszeit(final GameTestHelper helper)
    {
        final UnruheDaten d = new UnruheDaten();
        d.setze(A, 80, 0);
        nah(helper, d.wert(A, TAG / 2, R), 80, 1e-9, "in der Schonfrist");
        nah(helper, d.wert(A, TAG, R), 80, 1e-9, "Ende der Schonfrist");
        nah(helper, d.wert(A, 4 * TAG, R), 40, 1e-9, "3 Tage nach der Schonfrist");
        nah(helper, d.wert(A, 10 * TAG, R), 10, 1e-9, "9 Tage nach der Schonfrist");
        // Eine neue Tat startet die Schonfrist neu
        d.erhoehe(A, 10, 10 * TAG, R);
        nah(helper, d.wert(A, 11 * TAG, R), 20, 1e-9, "neue Schonfrist");
        helper.succeed();
    }

    /** Ueber den echten Weg: Ein Spieler toetet in Ring 4, im Heimatland und ohne Spieler. Eigene Regionen weit weg von anderen Tests. */
    @GameTest(template = TEMPLATE, batch = "unruhe_tat")
    public static void killDurchSpieler(final GameTestHelper helper)
    {
        final var level = helper.getLevel();
        final var server = level.getServer();
        final BlockPos fern = level.getSharedSpawnPos().offset(200_000, 0, 0).atY(100);
        final BlockPos nah = level.getSharedSpawnPos().offset(1_500, 0, 1_500).atY(100);
        final var spieler = TestHilfe.kreativer(helper);
        final var riese = FremdeEntities.RIESE.get().create(level);
        riese.moveTo(fern.getCenter());
        Zurueckdraengen.getoetet(riese, null);
        final double ohne = Unruhe.wert(server, fern);
        Zurueckdraengen.getoetet(riese, spieler);
        final double mit = Unruhe.wert(server, fern);
        final boolean nachgeladen = level.isLoaded(Unruhe.mitte(Unruhe.region(fern))) || level.isLoaded(Unruhe.mitte(Unruhe.region(fern.east(128))));
        riese.moveTo(nah.getCenter());
        Zurueckdraengen.getoetet(riese, spieler);
        final double heimat = Unruhe.wert(server, nah);
        riese.discard();
        TestHilfe.weg(helper, spieler);
        UnruheDaten.get(server).setze(Unruhe.region(fern), 0, FremdeDaten.get(server).aktiveTicks());
        nah(helper, ohne, 0, 0, "ohne Spieler keine Unruhe");
        nah(helper, mit, 12, 1e-6, "Riese in Ring 4");
        nah(helper, heimat, 0, 0, "Heimatland bleibt still");
        helper.assertFalse(nachgeladen, "Ein Kill darf keine Chunks laden (MineColonies)");
        helper.assertTrue(Unruhe.region(Unruhe.mitte(Unruhe.region(fern))) == Unruhe.region(fern), "Mitte liegt in der Region");
        helper.assertTrue(Unruhe.region(Unruhe.mitte(UnruheDaten.region(-3, -1))) == UnruheDaten.region(-3, -1), "auch bei negativen Regionen");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void regionenUndSpeichern(final GameTestHelper helper)
    {
        helper.assertTrue(UnruheDaten.regionVonChunk(7, 0, 8) == UnruheDaten.region(0, 0), "Chunk 7 in Region 0");
        helper.assertTrue(UnruheDaten.regionVonChunk(8, -1, 8) == UnruheDaten.region(1, -1), "Chunk 8/-1");
        helper.assertTrue(UnruheDaten.regionVonChunk(-8, -9, 8) == UnruheDaten.region(-1, -2), "negative Chunks");
        final long r = UnruheDaten.region(-123456, 98765);
        helper.assertTrue(UnruheDaten.regionX(r) == -123456 && UnruheDaten.regionZ(r) == 98765, "Schluessel umkehrbar");

        final UnruheDaten d = new UnruheDaten();
        d.setze(r, 42.5, 5 * TAG);
        d.erhoehe(A, 0.2, 0, R);
        final CompoundTag tag = d.save(new CompoundTag(), helper.getLevel().registryAccess());
        final UnruheDaten geladen = UnruheDaten.laden(tag, helper.getLevel().registryAccess());
        helper.assertTrue(geladen.anzahl() == 2, "zwei Regionen geladen");
        final UnruheDaten.Eintrag e = geladen.eintrag(r);
        helper.assertTrue(e != null && e.wert() == 42.5 && e.stand() == 5 * TAG && e.letzteTat() == 5 * TAG, "Eintrag nach Laden");
        // Aufraeumen vergisst die fast leere Region, behaelt die volle
        helper.assertTrue(d.aufraeumen(6 * TAG, R) == 1 && d.anzahl() == 1, "Aufraeumen");
        helper.succeed();
    }
}
