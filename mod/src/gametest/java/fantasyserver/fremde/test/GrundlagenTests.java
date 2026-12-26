package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.welt.FremdeDaten;
import fantasyserver.fremde.welt.Ringe;
import fantasyserver.fremde.welt.Spielzeit;
import fantasyserver.fremde.wesen.Front;
import fantasyserver.fremde.wesen.FrontStand;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.wesen.WesenRegister;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * M1 und M2. Laeuft mit: gradlew runGameTestServer
 */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class GrundlagenTests
{
    private static final String TEMPLATE = "leer";
    private static final int[] GRENZEN = {3000, 6000, 9000, 12000};

    private static WesenDefinition wesen(final int heimat, final int wanderzeit, final int grenze)
    {
        final WesenDefinition.Daten d = new WesenDefinition.Daten(Optional.empty(), "rudel", "feindlich", heimat, wanderzeit, grenze,
                Optional.empty(), WesenDefinition.SAISONS, new WesenDefinition.Biome(List.of("#fremde:wald"), Map.of()), List.of(),
                WesenDefinition.Vorstoss.LEER, WesenDefinition.Spawn.STANDARD);
        return new WesenDefinition(Fremde.id("test"), Fremde.id("test"), d);
    }

    private static void nah(final GameTestHelper helper, final double ist, final double soll, final String was)
    {
        helper.assertTrue(Math.abs(ist - soll) < 1e-6, was + ": erwartet " + soll + ", ist " + ist);
    }

    // ---------------------------------------------------------------- M1

    @GameTest(template = TEMPLATE)
    public static void ringwerte(final GameTestHelper helper)
    {
        nah(helper, Ringe.ringWert(0, GRENZEN), 0.0, "Spawn");
        nah(helper, Ringe.ringWert(1500, GRENZEN), 0.5, "Mitte Ring 0");
        nah(helper, Ringe.ringWert(3000, GRENZEN), 1.0, "Beginn Ring 1");
        nah(helper, Ringe.ringWert(7050, GRENZEN), 2.35, "7050 Bloecke");
        nah(helper, Ringe.ringWert(12000, GRENZEN), 4.0, "Beginn Ring 4");
        nah(helper, Ringe.ringWert(13500, GRENZEN), 4.5, "Ring 4 halb");
        nah(helper, Ringe.ringWert(100000, GRENZEN), 4.999, "Ring 4 gedeckelt");
        helper.assertTrue(Ringe.ring(2.35) == 2 && Ringe.ring(4.999) == 4 && Ringe.ring(0.2) == 0, "Ringnummer falsch");
        // ungleiche Grenzen
        nah(helper, Ringe.ringWert(2000, new int[] {1000, 3000, 6000, 10000}), 1.5, "ungleiche Grenzen");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void spieltagUnabhaengigVonTageszeit(final GameTestHelper helper)
    {
        final FremdeDaten daten = FremdeDaten.get(helper.getLevel().getServer());
        daten.setzeSpieltag(5);
        helper.assertTrue(daten.spieltag() == 5, "Spieltag sollte 5 sein");
        helper.getLevel().setDayTime(helper.getLevel().getDayTime() + 10 * FremdeDaten.TICKS_PRO_TAG);  // wie /time add
        helper.assertTrue(Spielzeit.spieltag(helper.getLevel().getServer()) == 5, "/time darf den Spieltag nicht aendern");
        daten.setzeSpieltag(0);
        helper.succeed();
    }

    // ---------------------------------------------------------------- M2

    @GameTest(template = TEMPLATE)
    public static void grenzlandWesenGeladen(final GameTestHelper helper)
    {
        final List<String> erwartet = List.of("moosbock", "irrlicht", "dornling", "distelhase", "aschkraehen", "pilzling", "knochensammler");
        for (final String name : erwartet)
        {
            final WesenDefinition def = WesenRegister.get(Fremde.id(name));
            helper.assertTrue(def != null, "Wesen " + name + " nicht geladen");
            helper.assertTrue(def.heimatring() == 1 && def.grenze() == 0, name + ": Heimat 1 / Grenze 0 erwartet");
        }
        final WesenDefinition pilz = WesenRegister.get(Fremde.id("pilzling"));
        helper.assertTrue(pilz.daten().orte().contains("untergrund") && pilz.daten().aktiv().equals(List.of("herbst")), "Pilzling-Daten falsch");
        helper.assertTrue(WesenRegister.get(Fremde.id("moosbock")).daten().aktiv().size() == 4, "fehlendes 'aktiv' = ganzjaehrig");
        helper.assertTrue(WesenRegister.get(Fremde.id("moosbock")).entity().equals(ResourceLocation.parse("fremde:moosbock")), "Entity-Standard = Datei-ID");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void pruefungFindetFehler(final GameTestHelper helper)
    {
        helper.assertTrue(wesen(4, 200, 0).pruefe().isEmpty(), "gueltiges Wesen abgelehnt");
        helper.assertTrue(!wesen(2, 100, 3).pruefe().isEmpty(), "Grenze ueber Heimatring nicht erkannt");
        helper.assertTrue(!wesen(5, 100, 0).pruefe().isEmpty(), "Heimatring 5 nicht erkannt");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void wanderungRiese(final GameTestHelper helper)
    {
        // Beispiel des Users: Riese Heimat 4, alle 200 Tage einen Ring weiter, bis Ring 0
        final WesenDefinition riese = wesen(4, 200, 0);
        final int[][] erwartet = {{0, 4}, {199, 4}, {200, 3}, {400, 2}, {600, 1}, {800, 0}, {5000, 0}};
        for (final int[] e : erwartet)
        {
            helper.assertTrue(Front.grundfront(riese, null, e[0]) == e[1], "Tag " + e[0] + ": Front " + e[1] + " erwartet, ist " + Front.grundfront(riese, null, e[0]));
        }
        // Einwanderung: im Heimatring voll, neuer Ring steigt linear ueber eine Wanderzeit
        nah(helper, Front.einwanderung(riese, null, 100), 1.0, "Heimatring");
        nah(helper, Front.einwanderung(riese, null, 200), 0.0, "gerade angekommen");
        nah(helper, Front.einwanderung(riese, null, 300), 0.5, "halb eingewandert");
        nah(helper, Front.einwanderung(riese, null, 400), 0.0, "naechster Ring gerade erreicht");
        nah(helper, Front.einwanderung(riese, null, 900), 0.5, "an der Grenze laeuft die Einwanderung zu Ende");
        nah(helper, Front.einwanderung(riese, null, 1500), 1.0, "an der Grenze voll eingewandert");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void wanderungMitGrenzeUndNeustart(final GameTestHelper helper)
    {
        final WesenDefinition w = wesen(3, 100, 1);
        helper.assertTrue(Front.grundfront(w, null, 10_000) == 1, "Grenze 1 darf nicht unterschritten werden");
        // Zurueckgedraengt an Tag 500 auf Ring 2: Wanderzeit startet neu
        final FrontStand stand = new FrontStand(2, 500);
        helper.assertTrue(Front.grundfront(w, stand, 599) == 2, "vor Ablauf der Wanderzeit bleibt Ring 2");
        helper.assertTrue(Front.grundfront(w, stand, 600) == 1, "nach der Wanderzeit wieder Ring 1");
        nah(helper, Front.einwanderung(w, stand, 550), 1.0, "zurueckgedraengter Ring war schon besiedelt");
        // gespeicherter Stand ausserhalb der Grenzen wird begrenzt
        helper.assertTrue(Front.grundfront(w, new FrontStand(0, 0), 0) == 1, "Front unter Grenze wird begrenzt");
        helper.assertTrue(Front.grundfront(w, new FrontStand(4, 0), 0) == 3, "Front ueber Heimatring wird begrenzt");
        // wandert nicht
        helper.assertTrue(Front.grundfront(wesen(4, 0, 4), null, 99_999) == 4, "Wanderzeit 0 = wandert nicht");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void frontSetzenUndSpeichern(final GameTestHelper helper)
    {
        final var server = helper.getLevel().getServer();
        final FremdeDaten daten = FremdeDaten.get(server);
        daten.setzeSpieltag(50);
        final WesenDefinition moos = WesenRegister.get(Fremde.id("moosbock"));
        helper.assertTrue(moos.wanderzeit() >= 6 && moos.wanderzeit() <= 9, "Moosbock erreicht das Heimatland nach 2 bis 3 Stunden: " + moos.wanderzeit());
        helper.assertTrue(Front.grundfront(server, moos) == 0, "Moosbock (Wanderzeit 7) sollte an Tag 50 am Spawn sein");
        Front.setze(server, moos, 1);
        helper.assertTrue(Front.grundfront(server, moos) == 1, "Front nach setze() in Ring 1");
        daten.setzeSpieltag(50 + moos.wanderzeit());
        helper.assertTrue(Front.grundfront(server, moos) == 0, "eine Wanderzeit nach setze() wieder Ring 0");
        final var nbt = daten.save(new net.minecraft.nbt.CompoundTag(), server.registryAccess());
        helper.assertTrue(nbt.getCompound("fronten").getCompound("fremde:moosbock").getInt("front") == 1, "Front nicht gespeichert");
        // aufraeumen
        daten.setzeFrontStand(moos.id(), new FrontStand(1, 0));
        daten.setzeSpieltag(0);
        helper.succeed();
    }
}
