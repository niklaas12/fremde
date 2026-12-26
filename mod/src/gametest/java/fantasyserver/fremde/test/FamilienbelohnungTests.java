package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.bestiarium.Art;
import fantasyserver.fremde.bestiarium.Bestiarium;
import fantasyserver.fremde.bestiarium.BestiariumDaten;
import fantasyserver.fremde.bestiarium.Faehrte;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Moosbock;
import fantasyserver.fremde.familie.FamilienRegister;
import fantasyserver.fremde.selten.SeltenDefinition;
import fantasyserver.fremde.selten.SeltenRegister;
import fantasyserver.fremde.welt.Jahreszeit;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.wesen.WesenRegister;
import io.netty.buffer.Unpooled;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.kreativer;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.starr;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.weg;

/**
 * Belohnungen fuer vollstaendige Familien (docs/fremde/05-systematik.md, Abschnitt 4): Kennerblick, Faehrtenkunde,
 * Lesezeichen und Goldschnitt. Das Zeichnen im Buch ist nur im Spiel pruefbar, getestet werden Daten und Bedingungen.
 */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class FamilienbelohnungTests
{
    private static final String TEMPLATE = "leer";
    private static final ResourceLocation HUFWILD = Fremde.id("hufwild");

    private static void allesFinden(final ServerPlayer s, final ResourceLocation familie)
    {
        for (final Art a : Art.derFamilie(familie))
        {
            Bestiarium.gefunden(s, a);
        }
    }

    @GameTest(template = TEMPLATE, batch = "familienbelohnung", timeoutTicks = 200)
    public static void kennerblick(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.STONE, 8, 4, true);
        sobaldGeladen(h, p, 12, () -> {
            final ServerPlayer s = ueberlebender(h, p.west(3));
            Bestiarium.wissen(s).leeren();
            Bestiarium.wissen(s).setzeBuchErhalten(true);
            final Moosbock bock = starr(h, FremdeEntities.MOOSBOCK.get(), p.east(3));
            s.lookAt(EntityAnchorArgument.Anchor.EYES, bock.getBoundingBox().getCenter());
            h.assertTrue(Bestiarium.angeschaut(s, Bestiarium.KENNERBLICK_WEITE) == bock, "Blick trifft den Moosbock");
            h.assertTrue(Bestiarium.angeschaut(s, 4.0) == null, "6 Bloecke sind weiter als 4");
            h.assertTrue(Bestiarium.erkannt(s, bock) == null, "Familie unvollstaendig: kein Kennerblick");

            final Art art = Art.von(bock);
            allesFinden(s, art.familie());
            h.assertTrue(art.equals(Bestiarium.erkannt(s, bock)), "Familie vollstaendig: Moosbock erkannt");
            Bestiarium.kennerblick(s, 1000);

            h.getLevel().setBlockAndUpdate(p, Blocks.STONE.defaultBlockState());
            h.getLevel().setBlockAndUpdate(p.above(), Blocks.STONE.defaultBlockState());
            h.assertTrue(Bestiarium.angeschaut(s, Bestiarium.KENNERBLICK_WEITE) == null, "nicht durch die Wand");
            weg(h, s);
            abbauen(h, p, 8, 4);
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = "familienbelohnung")
    public static void faehrtenkunde(final GameTestHelper h)
    {
        final MinecraftServer server = h.getLevel().getServer();
        final ServerPlayer s = kreativer(h);
        Bestiarium.wissen(s).leeren();
        Bestiarium.wissen(s).setzeBuchErhalten(true);
        h.assertTrue(Bestiarium.daten(s).seiten().stream().noneMatch(x -> x.faehrte().bekannt()), "ohne vollstaendige Familie keine Faehrten");

        allesFinden(s, HUFWILD);
        final BestiariumDaten d = Bestiarium.daten(s);
        h.assertTrue(d.seiten(HUFWILD).stream().allMatch(x -> x.faehrte().bekannt()), "Hufwild: alle Faehrten");
        h.assertTrue(d.seiten().stream().filter(x -> x.faehrte().bekannt()).allMatch(x -> x.familie().equals(HUFWILD)), "nur Hufwild");
        final RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), h.getLevel().registryAccess());
        BestiariumDaten.CODEC.encode(buf, d);
        h.assertTrue(BestiariumDaten.CODEC.decode(buf).seiten().equals(d.seiten()), "Faehrten ueberstehen das Paket");

        // Rechnung aus der Front: Front 2 erreicht Ring 2 bis 4 ganz und Ring 1 am Rand, noch nicht eingewandert nur 3 und 4
        final WesenDefinition bock = WesenRegister.get(Fremde.id("moosbock"));
        h.assertTrue(Faehrte.ringe(bock, 2, 1.0, null, 0.3, 0.2) == 0b11110, "Front 2 mit Rand");
        h.assertTrue(Faehrte.ringe(bock, 2, 0.0, null, 0.3, 0.2) == 0b11000, "Front 2, noch nicht eingewandert");
        h.assertTrue(Faehrte.ringe(bock, 2, 1.0, null, 0.3, 0.0) == 0b11100, "ohne Rand");

        final boolean jahreszeiten = Jahreszeit.aktuell(server.overworld()) != null;
        final Faehrte fuerst = Faehrte.von(server, Art.get(Fremde.id("dornenkoenigin")));
        h.assertTrue(fuerst.ringe() == 1 << 4, "Fremdfuerst nur in Ring 4: " + fuerst);
        h.assertTrue(fuerst.saisons() == (jahreszeiten ? 1 : Faehrte.ALLE_SAISONS), "Dornenkoenigin im Fruehling: " + fuerst);
        h.assertTrue(Faehrte.von(server, Art.get(Fremde.id("fahler_gast"))).ringe() == 1 << 4, "Fahler Gast bricht in Ring 4 ein");
        h.assertTrue((Faehrte.von(server, Art.get(Fremde.id("koenig_in_gelb"))).ringe() & Faehrte.SONDER) != 0, "Koenig in Gelb kommt nur ueber das Stueck");
        final SeltenDefinition selten = SeltenRegister.alle().iterator().next();
        final int ringe = selten.daten().ringe().stream().mapToInt(r -> 1 << r).reduce(0, (a, b) -> a | b);
        h.assertTrue(Faehrte.von(server, Art.von(selten)).ringe() == ringe, "verborgene Art: feste Ringe " + selten.id());

        h.assertTrue(Faehrte.bereiche(0b11110).equals("1–4"), "Bereich 1-4");
        h.assertTrue(Faehrte.bereiche(0b10101).equals("0, 2, 4"), "einzelne Ringe");
        h.assertTrue(Faehrte.bereiche(0b11011).equals("0–1, 3–4"), "zwei Bereiche");
        weg(h, s);
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "familienbelohnung")
    public static void lesezeichenUndGoldschnitt(final GameTestHelper h)
    {
        final ServerPlayer s = kreativer(h);
        Bestiarium.wissen(s).leeren();
        Bestiarium.wissen(s).setzeBuchErhalten(true);
        final String klasse = FamilienRegister.get(HUFWILD).klasse();
        final List<Art> derKlasse = Art.alle().stream().filter(a -> FamilienRegister.get(a.familie()).klasse().equals(klasse)).toList();
        h.assertTrue(derKlasse.stream().map(Art::familie).distinct().count() > 1, "Klasse " + klasse + " hat mehrere Familien");

        allesFinden(s, HUFWILD);
        BestiariumDaten d = Bestiarium.daten(s);
        h.assertFalse(Bestiarium.klasseVollstaendig(s, klasse) || d.klasseVollstaendig(klasse), "eine Familie reicht nicht fuer das Lesezeichen");
        h.assertTrue(d.klassen().contains(klasse) && d.ersteFamilie(klasse) != null, "Klasse im Buch");

        derKlasse.forEach(a -> Bestiarium.gefunden(s, a));
        d = Bestiarium.daten(s);
        h.assertTrue(Bestiarium.klasseVollstaendig(s, klasse) && d.klasseVollstaendig(klasse), "Lesezeichen fuer " + klasse);
        h.assertFalse(Bestiarium.alleVollstaendig(s) || d.alleVollstaendig(), "noch kein Goldschnitt");
        h.assertTrue(d.klassen().stream().filter(d::klasseVollstaendig).count() == 1, "nur ein Lesezeichen");

        Art.alle().forEach(a -> Bestiarium.gefunden(s, a));
        d = Bestiarium.daten(s);
        h.assertTrue(Bestiarium.alleVollstaendig(s) && d.alleVollstaendig(), "alles erfasst: Goldschnitt");
        h.assertTrue(d.klassen().stream().allMatch(d::klasseVollstaendig), "alle Lesezeichen");
        h.assertTrue(d.seiten().stream().allMatch(x -> x.faehrte().bekannt()), "alle Faehrten");
        weg(h, s);
        h.succeed();
    }
}
