package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.bestiarium.Art;
import fantasyserver.fremde.bestiarium.Bestiarium;
import fantasyserver.fremde.bestiarium.BestiariumDaten;
import fantasyserver.fremde.bestiarium.BestiariumWissen;
import fantasyserver.fremde.familie.FamilienDefinition;
import fantasyserver.fremde.familie.FamilienRegister;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

import static fantasyserver.fremde.test.TestHilfe.kreativer;

/**
 * Systematik: Familien und Arten (docs/fremde/05-systematik.md).
 */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class FamilienTests
{
    private static final String TEMPLATE = "leer";

    @GameTest(template = TEMPLATE)
    public static void jedeArtHatEineFamilie(final GameTestHelper h)
    {
        h.assertTrue(FamilienRegister.alle().size() == TestHilfe.dateien(h, "familien"), "Jede Familie geladen, sind " + FamilienRegister.alle().size());
        for (final Art a : Art.alle())
        {
            h.assertTrue(FamilienRegister.bekannt(a.familie()) && !a.familie().equals(FamilienDefinition.UNBESTIMMT),
                    a.id() + " hat keine bekannte Familie: " + a.familie());
        }
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void buchreihenfolgeNachFamilien(final GameTestHelper h)
    {
        final List<Art> alle = Art.alle();
        final List<ResourceLocation> folge = new ArrayList<>();
        int letzteOrdnung = Integer.MIN_VALUE;
        for (final Art a : alle)
        {
            final int ordnung = FamilienRegister.get(a.familie()).ordnung();
            h.assertTrue(ordnung >= letzteOrdnung, "Familien nicht in Reihenfolge bei " + a.id());
            letzteOrdnung = ordnung;
            if (folge.isEmpty() || !folge.get(folge.size() - 1).equals(a.familie()))
            {
                h.assertFalse(folge.contains(a.familie()), "Familie " + a.familie() + " nicht zusammenhaengend");
                folge.add(a.familie());
            }
        }
        // Nur diese sieben vergleichen: Neue Arten duerfen dazwischen stehen
        final List<ResourceLocation> bekannt = List.of(Fremde.id("moosbock"), Fremde.id("silberbock"), Fremde.id("mondhirsch"), Fremde.id("reifgams"),
                Fremde.id("sporenhirsch"), Fremde.id("horntraeger"), Fremde.id("goldhorn"));
        final List<ResourceLocation> hufwild = Art.derFamilie(Fremde.id("hufwild")).stream().map(Art::id).filter(bekannt::contains).toList();
        h.assertTrue(hufwild.equals(bekannt),
                "Hufwild: Ring 1 (gewoehnlich, selten, legendaer), dann Ring 2, dann Ring 3: " + hufwild);
        h.assertTrue(folge.size() == TestHilfe.dateien(h, "familien") - 1, "Alle Familien ausser 'unbestimmt' haben Eintraege, sind " + folge.size());
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void familieVollstaendigMitSeltenenArten(final GameTestHelper h)
    {
        final ServerPlayer s = kreativer(h);
        Bestiarium.wissen(s).leeren();
        Bestiarium.wissen(s).setzeBuchErhalten(true);
        final ResourceLocation kleinpelze = Fremde.id("kleinpelze");
        final ResourceLocation hufwild = Fremde.id("hufwild");
        h.assertTrue(Art.derFamilie(hufwild).stream().anyMatch(a -> a.seltenheit() == Art.LEGENDAER), "Hufwild enthaelt eine legendaere Art");
        for (final ResourceLocation familie : List.of(kleinpelze, hufwild))
        {
            for (final Art a : Art.derFamilie(familie))
            {
                h.assertFalse(Bestiarium.familieVollstaendig(s, familie), a.id() + " fehlt noch");
                Bestiarium.gefunden(s, a);
            }
            h.assertTrue(Bestiarium.familieVollstaendig(s, familie), "alle Arten gesichtet: " + familie);
        }

        final BestiariumDaten d = Bestiarium.daten(s);
        h.assertTrue(d.familien().size() == TestHilfe.dateien(h, "familien") - 1, "Alle Familien im Buch");
        h.assertTrue(d.vollstaendig(kleinpelze) && d.vollstaendig(hufwild) && !d.vollstaendig(Fremde.id("pilzvolk")), "Siegel im Buch");
        h.assertTrue(d.seiten(hufwild).stream().filter(x -> x.stufe() > BestiariumWissen.UNBEKANNT).count() == Art.derFamilie(hufwild).size(), "alle Hufwild-Arten gefunden");
        Bestiarium.abgemeldet(s.getUUID());
        h.getLevel().getServer().getPlayerList().remove(s);
        h.succeed();
    }
}
