package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.welt.Chronik;
import fantasyserver.fremde.welt.ChronikEintrag;
import fantasyserver.fremde.welt.FremdeDaten;
import fantasyserver.fremde.wesen.Front;
import fantasyserver.fremde.wesen.FrontStand;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.wesen.Zurueckdraengen;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * M7: Zurueckdraengen und Chronik. Jeder Test nutzt eigene Wesen-IDs, damit sich die Tests den Weltzustand nicht teilen.
 */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class ZurueckdraengenTests
{
    private static final String TEMPLATE = "leer";

    private static WesenDefinition wesen(final String id, final String typ, final String verhalten, final Integer kills)
    {
        final WesenDefinition.Daten d = new WesenDefinition.Daten(Optional.empty(), typ, verhalten, 3, 100, 0,
                Optional.ofNullable(kills), WesenDefinition.SAISONS, new WesenDefinition.Biome(List.of("#fremde:wald"), Map.of()), List.of(),
                WesenDefinition.Vorstoss.LEER, WesenDefinition.Spawn.STANDARD);
        return new WesenDefinition(Fremde.id(id), Fremde.id(id), d);
    }

    @GameTest(template = TEMPLATE)
    public static void schwellenNachGefahr(final GameTestHelper helper)
    {
        helper.assertTrue(Zurueckdraengen.schwelle(wesen("s1", "rudel", "feindlich", null)) == 60, "Rudel feindlich 60");
        helper.assertTrue(Zurueckdraengen.schwelle(wesen("s2", "einzel", "feindlich", null)) == 30, "Einzel feindlich 30");
        helper.assertTrue(Zurueckdraengen.schwelle(wesen("s3", "gross", "feindlich", null)) == 8, "Gross feindlich 8");
        helper.assertTrue(Zurueckdraengen.schwelle(wesen("s4", "fuerst", "feindlich", null)) == 8, "Fuerst wie Gross");
        helper.assertTrue(Zurueckdraengen.schwelle(wesen("s5", "rudel", "passiv", null)) == 120, "Rudel passiv doppelt");
        helper.assertTrue(Zurueckdraengen.schwelle(wesen("s6", "einzel", "neutral", null)) == 60, "Einzel neutral doppelt");
        helper.assertTrue(Zurueckdraengen.schwelle(wesen("s7", "rudel", "passiv", 15)) == 15, "Datapack ueberschreibt");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void zaehlerZerfaellt(final GameTestHelper helper)
    {
        final long tag = FremdeDaten.TICKS_PRO_TAG;
        final FremdeDaten.KillZaehler z = new FremdeDaten.KillZaehler(40, 10 * tag);
        helper.assertTrue(Math.abs(Zurueckdraengen.wert(z, 10 * tag, 30) - 40) < 1e-9, "sofort unveraendert");
        helper.assertTrue(Math.abs(Zurueckdraengen.wert(z, 40 * tag, 30) - 20) < 1e-9, "nach 30 Tagen halbiert");
        helper.assertTrue(Math.abs(Zurueckdraengen.wert(z, 70 * tag, 30) - 10) < 1e-9, "nach 60 Tagen geviertelt");
        helper.assertTrue(Zurueckdraengen.wert(null, 70 * tag, 30) == 0, "ohne Zaehler 0");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void zaehltNurAnDerFront(final GameTestHelper helper)
    {
        final MinecraftServer server = helper.getLevel().getServer();
        final WesenDefinition def = wesen("rueck_front", "rudel", "feindlich", 5);
        Front.setze(server, def, 3); // unabhaengig vom Spieltag der Testwelt
        FremdeDaten.get(server).setzeKillZaehler(def.id(), null); // die Testwelt bleibt zwischen den Laeufen erhalten
        helper.assertTrue(Zurueckdraengen.kill(server, def, 3) == Zurueckdraengen.Ergebnis.ZAEHLT_NICHT, "Heimatring zaehlt nicht");
        helper.assertTrue(Zurueckdraengen.kill(server, def, 1) == Zurueckdraengen.Ergebnis.ZAEHLT_NICHT, "Front noch im Heimatring");
        Front.setze(server, def, 2);
        helper.assertTrue(Zurueckdraengen.kill(server, def, 3) == Zurueckdraengen.Ergebnis.ZAEHLT_NICHT, "hinter der Front zaehlt nicht");
        helper.assertTrue(Zurueckdraengen.kill(server, def, 2) == Zurueckdraengen.Ergebnis.GEZAEHLT, "Ring der Front zaehlt");
        helper.assertTrue(Zurueckdraengen.kill(server, def, 0) == Zurueckdraengen.Ergebnis.GEZAEHLT, "weiter innen zaehlt");
        helper.assertTrue(Math.abs(Zurueckdraengen.wert(server, def) - 2) < 1e-6, "Zaehler 2");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void frontWeichtZurueck(final GameTestHelper helper)
    {
        final MinecraftServer server = helper.getLevel().getServer();
        final FremdeDaten daten = FremdeDaten.get(server);
        final WesenDefinition def = wesen("rueck_schwelle", "rudel", "feindlich", 5);
        daten.setzeKillZaehler(def.id(), null); // die Testwelt bleibt zwischen den Laeufen erhalten
        Front.setze(server, def, 1);
        for (int i = 0; i < 4; i++)
        {
            helper.assertTrue(Zurueckdraengen.kill(server, def, 1) == Zurueckdraengen.Ergebnis.GEZAEHLT, "Kill " + (i + 1) + " gezaehlt");
        }
        helper.assertTrue(Front.grundfront(server, def) == 1, "vor der Schwelle bleibt die Front");
        helper.assertTrue(Zurueckdraengen.kill(server, def, 1) == Zurueckdraengen.Ergebnis.ZURUECKGEDRAENGT, "5. Kill draengt zurueck");
        helper.assertTrue(Front.grundfront(server, def) == 2, "Front jetzt Ring 2");
        helper.assertTrue(Zurueckdraengen.wert(server, def) == 0, "Zaehler zurueckgesetzt");
        helper.assertTrue(Front.einwanderung(server, def) == 1.0, "zurueckgedraengter Ring voll besiedelt");
        final FrontStand stand = daten.frontStand(def.id());
        helper.assertTrue(stand.basisTag() == daten.spieltag(), "Wanderzeit startet neu");
        final ChronikEintrag letzter = daten.chronik().get(daten.chronik().size() - 1);
        helper.assertTrue(letzter.wesen().equals(def.id()) && letzter.art() == ChronikEintrag.Art.ZURUECKGEDRAENGT
                && letzter.von() == 1 && letzter.nach() == 2, "Chronik-Eintrag Rueckzug 1 → 2");
        // bis zum Heimatring zurueck, dann zaehlt nichts mehr
        for (int i = 0; i < 5; i++)
        {
            Zurueckdraengen.kill(server, def, 2);
        }
        helper.assertTrue(Front.grundfront(server, def) == 3, "Front im Heimatring");
        helper.assertTrue(Zurueckdraengen.kill(server, def, 3) == Zurueckdraengen.Ergebnis.ZAEHLT_NICHT, "Heimatring: kein weiteres Zurueckdraengen");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void chronikErkenntVorruecken(final GameTestHelper helper)
    {
        final MinecraftServer server = helper.getLevel().getServer();
        final FremdeDaten daten = FremdeDaten.get(server);
        final WesenDefinition def = wesen("chronik_vor", "einzel", "feindlich", null);
        daten.setzeFrontStand(def.id(), new FrontStand(3, daten.spieltag())); // unabhaengig vom Spieltag der Testwelt
        final int vorher = daten.chronik().size();
        Chronik.pruefeVorruecken(server, List.of(def));
        helper.assertTrue(daten.chronik().size() == vorher, "erster Blick erzeugt keinen Eintrag");
        helper.assertTrue(daten.bekannteFront(def.id()) == 3, "Front 3 bekannt");
        // eine Wanderzeit ist vergangen: Front rueckt von 3 auf 2
        daten.setzeFrontStand(def.id(), new FrontStand(3, daten.spieltag() - def.wanderzeit()));
        Chronik.pruefeVorruecken(server, List.of(def));
        final ChronikEintrag e = daten.chronik().get(daten.chronik().size() - 1);
        helper.assertTrue(e.wesen().equals(def.id()) && e.art() == ChronikEintrag.Art.VORGERUECKT && e.von() == 3 && e.nach() == 2,
                "Eintrag Vorruecken 3 → 2");
        final int danach = daten.chronik().size();
        Chronik.pruefeVorruecken(server, List.of(def));
        helper.assertTrue(daten.chronik().size() == danach, "kein doppelter Eintrag");
        // Admin setzt die Front: kein Eintrag
        Front.setze(server, def, 1);
        Chronik.pruefeVorruecken(server, List.of(def));
        helper.assertTrue(daten.chronik().size() == danach, "Admin-Befehl erzeugt keinen Eintrag");
        helper.assertTrue(Chronik.text(e).getString().contains("rückt vor"), "Text Vorruecken");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void nurSpielerKillsZaehlen(final GameTestHelper helper)
    {
        final Entity licht = helper.spawn(FremdeEntities.IRRLICHT.get(), 2, 2, 2);
        helper.assertTrue(Zurueckdraengen.definition(licht.getType()) != null, "Irrlicht hat eine Wesen-Definition");
        helper.assertTrue(Zurueckdraengen.getoetet(licht, null) == Zurueckdraengen.Ergebnis.ZAEHLT_NICHT, "ohne Spieler kein Kill");
        final Entity anderes = helper.spawn(FremdeEntities.MOOSBOCK.get(), 3, 2, 2);
        helper.assertTrue(Zurueckdraengen.getoetet(anderes, licht) == Zurueckdraengen.Ergebnis.ZAEHLT_NICHT, "Wesen als Verursacher zaehlt nicht");
        helper.succeed();
    }
}
