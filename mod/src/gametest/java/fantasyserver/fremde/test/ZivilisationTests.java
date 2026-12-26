package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.welt.kompat.Kolonie;
import fantasyserver.fremde.wesen.Vorkommen;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.zivil.ZivilRegister;
import fantasyserver.fremde.zivil.Zivilisation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * M5: Zivilisation (docs/fremde/01-grundlagen.md, Abschnitt 8). Laeuft mit: gradlew runGameTestServer
 */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class ZivilisationTests
{
    private static final String TEMPLATE = "leer";

    private static void nah(final GameTestHelper helper, final double ist, final double soll, final double tol, final String was)
    {
        helper.assertTrue(Math.abs(ist - soll) <= tol, was + ": erwartet " + soll + ", ist " + ist);
    }

    private static int index(final String gruppe)
    {
        final List<ZivilRegister.Gruppe> g = ZivilRegister.gruppen();
        for (int i = 0; i < g.size(); i++)
        {
            if (g.get(i).id().equals(Fremde.id(gruppe)))
            {
                return i;
            }
        }
        throw new IllegalStateException("Gruppe fehlt: " + gruppe);
    }

    private static String gruppeVon(final BlockState s)
    {
        for (final ZivilRegister.Gruppe g : ZivilRegister.gruppen())
        {
            if (g.passt().test(s))
            {
                return g.id().getPath();
            }
        }
        return null;
    }

    @GameTest(template = TEMPLATE)
    public static void gruppenGeladen(final GameTestHelper helper)
    {
        helper.assertTrue(ZivilRegister.gruppen().size() == 7, "7 Gruppen erwartet, sind " + ZivilRegister.gruppen().size());
        final Map<Block, String> faelle = Map.of(Blocks.TORCH, "licht", Blocks.CAMPFIRE, "feuer", Blocks.OAK_FENCE, "wege",
                Blocks.CRAFTING_TABLE, "werkstatt", Blocks.ANVIL, "meisterwerkstatt", Blocks.RED_BED, "wohnen", Blocks.BELL, "wahrzeichen",
                Blocks.FARMLAND, "wohnen", Blocks.SOUL_LANTERN, "licht");
        faelle.forEach((b, g) -> helper.assertTrue(g.equals(gruppeVon(b.defaultBlockState())), b + " sollte in " + g + " sein"));
        helper.assertTrue(gruppeVon(Blocks.STONE.defaultBlockState()) == null, "Stein ist keine Zivilisation");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void bewertungUndMischung(final GameTestHelper helper)
    {
        final List<ZivilRegister.Gruppe> g = ZivilRegister.gruppen();
        // Kleines Lager: 10 Fackeln, 1 Lagerfeuer, Werkbank + Ofen, Truhe + Bett + Tuer
        final long[] lager = new long[g.size()];
        lager[index("licht")] = 10;
        lager[index("feuer")] = 1;
        lager[index("werkstatt")] = 2;
        lager[index("wohnen")] = 3;
        final Zivilisation.Bewertung b = Zivilisation.bewerte(lager, g, 60);
        final double punkte = Math.sqrt(10) + 6 + 3 * Math.sqrt(2) + 3 * Math.sqrt(3);
        nah(helper, b.punkte(), punkte, 1e-9, "Punkte Lager");
        nah(helper, b.mischung(), 1.0, 1e-9, "alle drei Kategorien");
        nah(helper, b.grad(), punkte / 60, 1e-9, "Grad Lager");

        // Fackel-Spam: 400 Fackeln geben nur Wurzel(400) = 20 Punkte und nur 60 % Mischung
        final long[] spam = new long[g.size()];
        spam[index("licht")] = 400;
        final Zivilisation.Bewertung s = Zivilisation.bewerte(spam, g, 60);
        nah(helper, s.grad(), 20 * 0.6 / 60, 1e-9, "Fackel-Spam");
        helper.assertTrue(s.grad() < b.grad(), "Spam darf nicht mehr bringen als ein Lager");

        // Volle Zivilisation ist gedeckelt
        final long[] dorf = new long[g.size()];
        for (int i = 0; i < dorf.length; i++) dorf[i] = 100;
        nah(helper, Zivilisation.bewerte(dorf, g, 60).grad(), 1.0, 0, "Deckel 100 %");
        nah(helper, Zivilisation.bewerte(new long[g.size()], g, 60).grad(), 0.0, 0, "leer");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void zaehlenMitDeckelProChunk(final GameTestHelper helper)
    {
        final BlockPos basis = helper.absolutePos(BlockPos.ZERO).above(60);
        final int x0 = basis.getX() & ~15;
        final int z0 = basis.getZ() & ~15;
        final BlockPos mitte = new BlockPos(x0 + 8, basis.getY(), z0 + 8);
        final int i = index("werkstatt");
        final long vorher = Math.round(Zivilisation.bewerte(helper.getLevel(), mitte).punkte() * 1e6);
        final int[] leer = Zivilisation.zaehle(helper.getLevel().getChunkAt(mitte), ZivilRegister.gruppen());
        for (int k = 0; k < 10; k++)
        {
            final BlockPos p = new BlockPos(x0 + k, basis.getY(), z0 + 3);
            helper.getLevel().setBlock(p, Blocks.CRAFTING_TABLE.defaultBlockState(), 3);
            Zivilisation.geaendert(helper.getLevel(), p);
        }
        final int[] voll = Zivilisation.zaehle(helper.getLevel().getChunkAt(mitte), ZivilRegister.gruppen());
        helper.assertTrue(voll[i] - leer[i] == 10, "10 Werkbaenke gezaehlt, sind " + (voll[i] - leer[i]));
        final Zivilisation.Bewertung b = Zivilisation.bewerte(helper.getLevel(), mitte);
        helper.assertTrue(b.kategorien().contains("werkstatt"), "Kategorie Werkstatt fehlt");
        helper.assertTrue(vorher == 0, "Region war vorher nicht leer: " + vorher / 1e6);
        nah(helper, b.punkte(), 3 * Math.sqrt(8), 1e-9, "Deckel 8 je Chunk");
        // Abbauen: nach Markierung neu gezaehlt
        for (int k = 0; k < 10; k++)
        {
            final BlockPos p = new BlockPos(x0 + k, basis.getY(), z0 + 3);
            helper.getLevel().setBlock(p, Blocks.AIR.defaultBlockState(), 3);
            Zivilisation.geaendert(helper.getLevel(), p);
        }
        nah(helper, Zivilisation.bewerte(helper.getLevel(), mitte).punkte(), 0, 1e-9, "nach Abbau");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void frontBremse(final GameTestHelper helper)
    {
        final WesenDefinition.Daten d = new WesenDefinition.Daten(Optional.empty(), "rudel", "feindlich", 3, 120, 0,
                Optional.empty(), WesenDefinition.SAISONS, new WesenDefinition.Biome(List.of("#fremde:ueberall"), Map.of()), List.of(),
                new WesenDefinition.Vorstoss(Map.of("winter", 1.0), Map.of("#fremde:schnee", 1.0), Map.of()), WesenDefinition.Spawn.STANDARD);
        final WesenDefinition wolf = new WesenDefinition(Fremde.id("frostwolf"), Fremde.id("frostwolf"), d);
        final var schnee = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.SNOWY_PLAINS);
        // Winter im Schneebiom: Front 0. Volle Zivilisation (1,5 Ringe) schiebt sie auf 1,5
        final Vorkommen.Ergebnis ohne = Vorkommen.berechne(wolf, 2, 1, "winter", schnee, 0, 0, 0.3, 0.03);
        final Vorkommen.Ergebnis mit = Vorkommen.berechne(wolf, 2, 1, "winter", schnee, 0, 1.5, 0.3, 0.03);
        nah(helper, ohne.effektiveFront(), 0, 1e-9, "ohne Zivilisation");
        nah(helper, mit.effektiveFront(), 1.5, 1e-9, "mit voller Zivilisation");
        nah(helper, mit.anteil(), 0, 1e-9, "Heimatland frei, solange er nicht gewandert ist");
        // Bis Ring 0 gewandert, ohne Vorstoss: Die Bremse laesst dort nur den Rand uebrig
        final var ebene = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.PLAINS);
        nah(helper, Vorkommen.berechne(wolf, 0, 1, "fruehling", ebene, 0, 1.5, 0.3, 0.03).anteil(), 0.03 * 0.5 * Math.pow(0.7, 3), 1e-9, "Ring 0 nur noch Rand");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void kolonieGrad(final GameTestHelper helper)
    {
        nah(helper, Kolonie.grad(0, 0.5, 0.1), 0.5, 1e-9, "Kolonie ohne Rathaus");
        nah(helper, Kolonie.grad(3, 0.5, 0.1), 0.8, 1e-9, "Rathaus 3");
        nah(helper, Kolonie.grad(5, 0.5, 0.1), 1.0, 1e-9, "Rathaus 5");
        // Im Lauf test.sh kompat ist MineColonies geladen, die Testwelt hat aber keine Kolonie
        nah(helper, Kolonie.grad(helper.getLevel(), helper.absolutePos(BlockPos.ZERO)), 0, 0,
                Kolonie.geladen() ? "ausserhalb jeder Kolonie keine Zivilisation" : "ohne MineColonies keine Kolonie");
        helper.succeed();
    }
}
