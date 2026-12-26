package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.welt.Kataklysmus;
import fantasyserver.fremde.wesen.Vorkommen;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.wesen.WesenRegister;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.Map;

/**
 * Vorstoss im Ausbruch eines Kataklysmus (docs/fremde/04-kataklysmen.md). Die Anbindung an den Mod Kataklysmen ist
 * ausgesetzt: Der Kataklysmus wird erzwungen oder direkt an die Rechnung gegeben.
 */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class KataklysmusTests
{
    private static final String TEMPLATE = "leer";
    private static final double ABFALL = 0.30;
    private static final double RAND = 0.03;

    private static Holder<Biome> ebene(final GameTestHelper helper)
    {
        return helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.PLAINS);
    }

    private static WesenDefinition wesen(final GameTestHelper helper, final String name)
    {
        final WesenDefinition def = WesenRegister.get(Fremde.id(name));
        helper.assertTrue(def != null, name + " nicht geladen");
        return def;
    }

    private static void nah(final GameTestHelper helper, final double ist, final double soll, final String was)
    {
        helper.assertTrue(Math.abs(ist - soll) < 1e-6, was + ": erwartet " + soll + ", ist " + ist);
    }

    /** Frostwolf im Winter: +1 Ring durch die Jahreszeit, im Ewigen Winter +1 dazu. Grenze und Zivilisation gelten weiter. */
    @GameTest(template = TEMPLATE, batch = "kataklysmus")
    public static void vorstossImAusbruch(final GameTestHelper helper)
    {
        final Holder<Biome> ebene = ebene(helper);
        final WesenDefinition wolf = wesen(helper, "frostwolf");
        nah(helper, Vorkommen.berechne(wolf, 2, 1, "winter", null, ebene, 0, 0, ABFALL, RAND).effektiveFront(), 1.0, "Winter ohne Kataklysmus");
        final Vorkommen.Ergebnis ewig = Vorkommen.berechne(wolf, 2, 1, "winter", "ewiger_winter", ebene, 0, 0, ABFALL, RAND);
        nah(helper, ewig.effektiveFront(), 0.0, "Ewiger Winter");
        helper.assertTrue(ewig.anteil() > Vorkommen.berechne(wolf, 2, 1, "winter", null, ebene, 0, 0, ABFALL, RAND).anteil(),
                "Ewiger Winter soll Ring 0 haeufiger machen");
        nah(helper, Vorkommen.berechne(wolf, 2, 1, "winter", "aschesommer", ebene, 0, 0, ABFALL, RAND).effektiveFront(), 1.0,
                "fremder Kataklysmus wirkt nicht");
        nah(helper, Vorkommen.berechne(wolf, 2, 1, "winter", "ewiger_winter", ebene, 0, 1.5, ABFALL, RAND).effektiveFront(), 1.5,
                "Zivilisation bremst auch im Kataklysmus");

        final WesenDefinition weber = wesen(helper, "eisweber");
        nah(helper, Vorkommen.berechne(weber, 1, 1, "winter", "ewiger_winter", ebene, 1, 0, ABFALL, RAND).effektiveFront(), 1.0,
                "Grenze 1 gilt auch im Ewigen Winter");

        final WesenDefinition falter = wesen(helper, "glutfalter");
        helper.assertTrue(Vorkommen.berechne(falter, 2, 1, "winter", "aschesommer", ebene, 2, 0, ABFALL, RAND).grund() == Vorkommen.Grund.NICHT_AKTIV,
                "Kataklysmus macht kein Wesen aktiv, das in der Jahreszeit ruht");
        helper.succeed();
    }

    /** Erzwingen per Befehl wirkt auf die Rechnung ohne ausdruecklichen Kataklysmus; sonst gibt es keinen. */
    @GameTest(template = TEMPLATE, batch = "kataklysmus")
    public static void erzwingen(final GameTestHelper helper)
    {
        final Holder<Biome> ebene = ebene(helper);
        final WesenDefinition wolf = wesen(helper, "frostwolf");
        helper.assertTrue(Kataklysmus.aktuell() == null, "ohne Befehl laeuft keiner");
        try
        {
            Kataklysmus.erzwinge("ewiger_winter");
            helper.assertTrue("ewiger_winter".equals(Kataklysmus.aktuell()), "erzwungen");
            nah(helper, Vorkommen.berechne(wolf, 2, 1, "winter", ebene, 0, 0, ABFALL, RAND).effektiveFront(), 0.0, "Rechnung nimmt den erzwungenen");
            Kataklysmus.erzwinge(null);
            helper.assertTrue(Kataklysmus.aktuell() == null && Kataklysmus.wirdErzwungen(), "erzwungen: keiner");
            boolean abgelehnt = false;
            try
            {
                Kataklysmus.erzwinge("eiszeit");
            }
            catch (final IllegalArgumentException e)
            {
                abgelehnt = true;
            }
            helper.assertTrue(abgelehnt, "unbekannter Kataklysmus wird abgelehnt");
        }
        finally
        {
            Kataklysmus.automatisch();
        }
        helper.assertTrue(Kataklysmus.aktuell() == null && !Kataklysmus.wirdErzwungen(), "auto");
        nah(helper, Vorkommen.berechne(wolf, 2, 1, "winter", ebene, 0, 0, ABFALL, RAND).effektiveFront(), 1.0, "nach auto");
        helper.succeed();
    }

    /** Jeder Kataklysmus hat Wesen, die vorstossen; nur bekannte Schluessel, keine Wesen ausserhalb der Stufen. */
    @GameTest(template = TEMPLATE, batch = "kataklysmus")
    public static void daten(final GameTestHelper helper)
    {
        for (final String k : WesenDefinition.KATAKLYSMEN)
        {
            helper.assertTrue(WesenRegister.alle().stream().anyMatch(d -> d.daten().vorstoss().kataklysmus().getOrDefault(k, 0.0) > 0),
                    k + " hat keine Wesen");
        }
        for (final WesenDefinition def : WesenRegister.alle())
        {
            final Map<String, Double> kat = def.daten().vorstoss().kataklysmus();
            helper.assertTrue(WesenDefinition.KATAKLYSMEN.containsAll(kat.keySet()), def.id() + ": unbekannter Kataklysmus " + kat.keySet());
            helper.assertTrue(kat.isEmpty() || !def.ausserhalb(), def.id() + ": ausserhalb der Stufen ohne Kataklysmus-Vorstoss");
        }
        nah(helper, Vorkommen.kataklysmusVorstoss(wesen(helper, "frostwolf"), "ewiger_winter"), 1.0, "Frostwolf");
        nah(helper, Vorkommen.kataklysmusVorstoss(wesen(helper, "frostwolf"), null), 0.0, "ohne Kataklysmus");

        final WesenDefinition wolf = wesen(helper, "frostwolf");
        final WesenDefinition.Daten d = wolf.daten();
        final WesenDefinition falsch = new WesenDefinition(wolf.id(), wolf.entity(), new WesenDefinition.Daten(d.wesen(), d.typ(), d.verhalten(),
                d.heimatring(), d.wanderzeit(), d.grenze(), d.rueckdraengenKills(), d.aktiv(), d.biome(), d.orte(),
                new WesenDefinition.Vorstoss(d.vorstoss().saison(), d.vorstoss().biom(), Map.of("eiszeit", 1.0)), d.spawn(), d.elite(),
                d.varianten(), d.familie(), d.orteSaison(), d.einbruch()));
        helper.assertTrue(falsch.pruefe().stream().anyMatch(f -> f.contains("vorstoss.kataklysmus")), "Pruefung meldet unbekannten Kataklysmus");
        helper.succeed();
    }
}
