package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Glockenweberin;
import fantasyserver.fremde.entity.Grubenweberin;
import fantasyserver.fremde.entity.Grundhuene;
import fantasyserver.fremde.entity.Grundrochen;
import fantasyserver.fremde.entity.Hoehlenaal;
import fantasyserver.fremde.entity.Hoehlenbaer;
import fantasyserver.fremde.entity.Menschenfischlein;
import fantasyserver.fremde.entity.Riffschlinger;
import fantasyserver.fremde.entity.Tanggraeber;
import fantasyserver.fremde.entity.Wolkenrochen;
import fantasyserver.fremde.spawn.Spawner;
import fantasyserver.fremde.unruhe.Stufe;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.wesen.WesenRegister;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import java.util.List;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.setze;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.starr;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.weg;

/** Hoehlen- und Kuestenwesen: Hoehlenbaer, Grubenweberin, Hoehlenaal, Menschenfischlein, Grundhuene, Riffschlinger, Grundrochen,
 * Strandlaeufer, Tanggraeber, Glockenweberin, dazu die Orte "see" und "hoehlensee" im Spawner. */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class HoehleKuesteTests
{
    private static final String TEMPLATE = "leer";

    private static double gewicht(final GameTestHelper h, final String wesen, final ResourceKey<Biome> biom, final Spawner.Lage lage, final boolean tag)
    {
        final WesenDefinition d = WesenRegister.get(Fremde.id(wesen));
        final var holder = h.getLevel().registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(biom);
        return Spawner.gewicht(d, d.heimatring(), 1.0, new Spawner.Umstaende(d.heimatring(), Stufe.STILL, 0, "sommer", holder, lage, 0, tag), 0, 0.3, 0.03);
    }

    private static boolean see(final GameTestHelper h, final ResourceKey<Biome> biom)
    {
        return Spawner.seeBiom(h.getLevel().registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(biom));
    }

    /** Becken aus Wasser mit Steinrand, darueber Luft; mit Decke als Hoehle. */
    private static BlockPos becken(final GameTestHelper h, final int hoehe, final int r, final int tiefe, final boolean decke)
    {
        final BlockPos p = h.absolutePos(new BlockPos(1, 0, 1)).above(hoehe);
        TestChunks.laden(h, p, r + 4);
        for (int dx = -r - 1; dx <= r + 1; dx++)
        {
            for (int dz = -r - 1; dz <= r + 1; dz++)
            {
                final boolean rand = Math.abs(dx) > r || Math.abs(dz) > r;
                h.getLevel().setBlock(p.offset(dx, -1, dz), Blocks.STONE.defaultBlockState(), 3);
                for (int dy = 0; dy < tiefe + 3; dy++)
                {
                    final Block b = dy < tiefe ? (rand ? Blocks.STONE : Blocks.WATER) : dy == tiefe + 2 && decke || rand && decke ? Blocks.STONE : Blocks.AIR;
                    h.getLevel().setBlock(p.offset(dx, dy, dz), b.defaultBlockState(), 3);
                }
            }
        }
        return p;
    }

    private static void beckenWeg(final GameTestHelper h, final BlockPos p, final int r, final int hoehe)
    {
        abbauen(h, p, r + 1, hoehe);
    }

    @GameTest(template = TEMPLATE, batch = "hoehlekueste")
    public static void ortRegeln(final GameTestHelper h)
    {
        h.assertTrue(see(h, Biomes.PLAINS) && see(h, Biomes.SWAMP) && see(h, Biomes.FOREST), "Wasser an Land ist ein See");
        h.assertTrue(!see(h, Biomes.OCEAN) && !see(h, Biomes.RIVER) && !see(h, Biomes.BEACH) && !see(h, Biomes.DEEP_OCEAN), "Meer, Fluss, Strand sind kein See");
        h.assertTrue(gewicht(h, "glockenweberin", Biomes.PLAINS, Spawner.Lage.SEE, true) > 0, "Glockenweberin im See");
        h.assertTrue(gewicht(h, "glockenweberin", Biomes.PLAINS, Spawner.Lage.WASSER, true) == 0, "Glockenweberin nicht in anderem Wasser");
        h.assertTrue(gewicht(h, "glockenweberin", Biomes.PLAINS, Spawner.Lage.OBERFLAECHE, true) == 0, "Glockenweberin nicht an Land");
        h.assertTrue(gewicht(h, "hoehlenaal", Biomes.PLAINS, Spawner.Lage.HOEHLENSEE, true) > 0, "Hoehlenaal im Hoehlensee");
        h.assertTrue(gewicht(h, "hoehlenaal", Biomes.PLAINS, Spawner.Lage.SEE, true) == 0, "Hoehlenaal nicht im See");
        h.assertTrue(gewicht(h, "hoehlenaal", Biomes.PLAINS, Spawner.Lage.UNTERGRUND, true) == 0, "Hoehlenaal nicht an Land");
        final WesenDefinition moor = WesenRegister.get(Fremde.id("moorgaenger"));
        h.assertTrue(Spawner.ortPasst(moor, fantasyserver.fremde.wesen.Vorkommen.Grund.JA, Spawner.Lage.SEE, "herbst"), "Wasserwesen auch im See");
        h.assertTrue(!Spawner.ortPasst(moor, fantasyserver.fremde.wesen.Vorkommen.Grund.JA, Spawner.Lage.HOEHLENSEE, "herbst"), "Wasserwesen nicht im Hoehlensee");
        h.assertTrue(gewicht(h, "uferschlinger", Biomes.RIVER, Spawner.Lage.HOEHLENSEE, true) == 0, "Wasserwesen nicht im Hoehlensee");
        h.assertTrue(gewicht(h, "riffschlinger", Biomes.WARM_OCEAN, Spawner.Lage.WASSER, true) > 0, "Riffschlinger im warmen Meer");
        h.assertTrue(gewicht(h, "riffschlinger", Biomes.COLD_OCEAN, Spawner.Lage.WASSER, true) == 0, "Riffschlinger nicht im kalten Meer");
        h.assertTrue(gewicht(h, "grundrochen", Biomes.OCEAN, Spawner.Lage.WASSER, true) > 0, "Grundrochen im Meer");
        h.assertTrue(gewicht(h, "strandlaeufer", Biomes.BEACH, Spawner.Lage.OBERFLAECHE, true) > 0, "Strandlaeufer am Strand");
        h.assertTrue(gewicht(h, "strandlaeufer", Biomes.BEACH, Spawner.Lage.OBERFLAECHE, false) == 0, "Strandlaeufer nur am Tag");
        h.assertTrue(gewicht(h, "tanggraeber", Biomes.BEACH, Spawner.Lage.OBERFLAECHE, true) > 0, "Tanggraeber am Strand");
        h.assertTrue(gewicht(h, "hoehlenbaer", Biomes.FOREST, Spawner.Lage.UNTERGRUND, true) > 0, "Hoehlenbaer unter dem Wald");
        h.assertTrue(gewicht(h, "hoehlenbaer", Biomes.FOREST, Spawner.Lage.OBERFLAECHE, true) == 0, "Hoehlenbaer nicht an der Oberflaeche");
        h.assertTrue(gewicht(h, "grubenweberin", Biomes.DESERT, Spawner.Lage.UNTERGRUND, true) > 0, "Grubenweberin unter Tage");
        h.assertTrue(gewicht(h, "grubenweberin", Biomes.DESERT, Spawner.Lage.TIEFER_UNTERGRUND, true) > 0, "Grubenweberin auch tief unten");
        h.assertTrue(gewicht(h, "grubenweberin", Biomes.DESERT, Spawner.Lage.OBERFLAECHE, false) == 0, "Grubenweberin nie an der Oberflaeche");
        h.assertTrue(gewicht(h, "grundhuene", Biomes.PLAINS, Spawner.Lage.OBERFLAECHE, true) == 0, "Grundhuene nie an der Oberflaeche");
        h.assertTrue(Spawner.ortPasst(WesenRegister.get(Fremde.id("pilzling")), fantasyserver.fremde.wesen.Vorkommen.Grund.JA, Spawner.Lage.OBERFLAECHE, "herbst"), "untergrund allein: weiter auch an der Oberflaeche");
        h.assertTrue(gewicht(h, "grundhuene", Biomes.PLAINS, Spawner.Lage.TIEFER_UNTERGRUND, true) > 0, "Grundhuene tief unten");
        h.assertTrue(gewicht(h, "grundhuene", Biomes.PLAINS, Spawner.Lage.UNTERGRUND, true) == 0, "Grundhuene nicht im oberen Untergrund");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "hoehlekueste", timeoutTicks = 200)
    public static void hoehlenseeNurUnterDach(final GameTestHelper h)
    {
        final BlockPos hoehle = becken(h, 20, 2, 2, true);
        final BlockPos offen = becken(h, 40, 2, 2, false);
        // Hoehle heisst: kein Himmelslicht ueber dem Wasser. Das Licht zieht in der frisch gebauten Kammer erst nach.
        h.startSequence().thenWaitUntil(() -> h.assertTrue(Spawner.hoehlensee(h.getLevel(), hoehle), "Wasser unter einer Decke ist ein Hoehlensee")).thenExecute(() -> {
            h.assertTrue(!Spawner.hoehlensee(h.getLevel(), offen), "Wasser unter offenem Himmel nicht");
            beckenWeg(h, hoehle, 3, 6);
            beckenWeg(h, offen, 3, 6);
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = "hoehlekueste", timeoutTicks = 200)
    public static void grundhueneWachtVomLaerm(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 60, Blocks.STONE, 5, 5, true);
        sobaldGeladen(h, p, 8, () -> {
            final ServerPlayer s = ueberlebender(h, p.west(3));
            final Grundhuene g = starr(h, FremdeEntities.GRUNDHUENE.get(), p.east(2));
            g.einschlafen();
            for (int i = 1; i < Grundhuene.LAERM_SCHWELLE; i++)
            {
                g.laerm(s);
            }
            h.assertTrue(g.schlaeft() && !g.feindlich() && g.getTarget() == null, "schlaeft noch, nicht feindlich");
            g.laerm(s);
            h.assertTrue(!g.schlaeft() && g.getTarget() == s && g.feindlich(), "wacht auf und greift den Graeber an");
            g.setzeWach(0);
            weg(h, s);
            abbauen(h, p, 5, 5);
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = "hoehlekueste", timeoutTicks = 200)
    public static void hoehlenbaerLauscht(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 80, Blocks.STONE, 5, 4, true);
        sobaldGeladen(h, p, 8, () -> {
            final ServerPlayer s = ueberlebender(h, p.west(2));
            final Hoehlenbaer b = starr(h, FremdeEntities.HOEHLENBAER.get(), p.east(1));
            b.einschlafen();
            h.assertTrue(!b.winterendePruefen() && b.schlaeft(), "wacht nicht mit der Jahreszeit auf");
            h.assertTrue(!b.lauschen(h.getLevel(), 0.9f), "Wurf daneben: schlaeft weiter");
            s.setShiftKeyDown(true);
            h.assertTrue(!b.lauschen(h.getLevel(), 0f) && b.schlaeft(), "Schleichen weckt ihn nicht");
            s.setShiftKeyDown(false);
            h.assertTrue(b.lauschen(h.getLevel(), 0f) && !b.schlaeft() && b.getTarget() == s, "laut: wacht wuetend auf");
            weg(h, s);
            abbauen(h, p, 5, 4);
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = "hoehlekueste", timeoutTicks = 300)
    public static void grubenweberinSpanntNetze(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 100, Blocks.STONE, 4, 3, true);
        final Grubenweberin w = starr(h, FremdeEntities.GRUBENWEBERIN.get(), p);
        // Erst wenn das Licht in der geschlossenen Kammer nachgezogen ist, ist es dunkel
        h.startSequence().thenWaitUntil(() -> TestHilfe.lichtDa(h, w.darfSpannen(h.getLevel()), "Kammer noch nicht dunkel")).thenExecute(() -> {
            int netze = 0;
            for (int i = 0; i < 40; i++)
            {
                final BlockPos n = w.netzSpannen(h.getLevel());
                if (n != null)
                {
                    h.assertTrue(h.getLevel().getBlockState(n).is(Blocks.COBWEB), "Netz gesetzt");
                    netze++;
                }
            }
            h.assertTrue(netze > 0 && netze <= Grubenweberin.MAX_NETZE, "hoechstens " + Grubenweberin.MAX_NETZE + " Netze, gesetzt: " + netze);
            abbauen(h, p, 4, 3);
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = "hoehlekueste", timeoutTicks = 200)
    public static void tanggraeberGraebtImSand(final GameTestHelper h)
    {
        // Fester Boden, der Sand kommt erst danach: Schwebender Sand faellt, bevor die Chunks geladen sind
        final BlockPos p = plattform(h, 120, Blocks.STONE, 4, 3, true);
        sobaldGeladen(h, p, 6, () -> {
            h.getLevel().setBlock(p.below(), Blocks.SAND.defaultBlockState(), 2);
            final Tanggraeber t = starr(h, FremdeEntities.TANGGRAEBER.get(), p);
            h.assertTrue(t.grabgrund() && t.grabenBeginnen() && t.graebt(), "graebt im Sand");
            h.assertTrue(!t.grabenBeginnen(), "nicht zweimal zugleich");
            for (int i = 0; i < 50; i++)
            {
                h.assertTrue(!Tanggraeber.fund(h.getLevel().getRandom()).isEmpty(), "Fund ist nie leer");
            }
            abbauen(h, p, 4, 3);
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = "hoehlekueste", timeoutTicks = 200)
    public static void glockenweberinGibtLuft(final GameTestHelper h)
    {
        final BlockPos p = becken(h, 140, 2, 3, false);
        final Glockenweberin w = starr(h, FremdeEntities.GLOCKENWEBERIN.get(), p);
        final ServerPlayer s = ueberlebender(h, p.east(1));
        h.startSequence().thenIdle(3).thenExecute(s::baseTick).thenWaitUntil(() -> h.assertTrue(s.isInWater(), "noch nicht im Wasser")).thenExecute(() -> {
            s.setAirSupply(50);
            h.assertTrue(w.luftGeben() == 1 && s.getAirSupply() == 50 + Glockenweberin.LUFT_PRO_SEKUNDE, "Luft aus der Glocke");
            w.setTarget(s);
            s.setAirSupply(50);
            h.assertTrue(w.luftGeben() == 0, "wer sie angreift, bekommt keine Luft");
            weg(h, s);
            beckenWeg(h, p, 3, 6);
            h.succeed();
        });
    }

    /** Alle Schwimmwesen halten es unter Wasser aus, auch mit leerer Luft. Gemeldet: Die Glockenweberin ertrank. */
    @GameTest(template = TEMPLATE, batch = "hoehlekueste_luft", timeoutTicks = 300)
    public static void schwimmwesenErtrinkenNicht(final GameTestHelper h)
    {
        final BlockPos p = becken(h, 140, 4, 3, false);
        final List<Mob> wesen = List.of(starr(h, FremdeEntities.GLOCKENWEBERIN.get(), p), starr(h, FremdeEntities.HOEHLENAAL.get(), p.west(3)),
                starr(h, FremdeEntities.RIFFSCHLINGER.get(), p.east(3)), starr(h, FremdeEntities.GRUNDROCHEN.get(), p.north(3)));
        h.startSequence().thenIdle(3)
                .thenWaitUntil(() -> wesen.forEach(w -> h.assertTrue(w.isUnderWater(), w.getType() + " noch nicht unter Wasser")))
                .thenExecute(() -> wesen.forEach(w -> w.setAirSupply(1)))
                .thenExecuteFor(80, () -> wesen.forEach(w -> h.assertTrue(w.isUnderWater() && w.getHealth() == w.getMaxHealth(), w.getType() + " ertrinkt")))
                .thenExecute(() -> beckenWeg(h, p, 5, 6))
                .thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = "hoehlekueste", timeoutTicks = 200)
    public static void wasserjaeger(final GameTestHelper h)
    {
        final BlockPos p = becken(h, 160, 4, 3, true);
        final Hoehlenaal aal = setze(h, FremdeEntities.HOEHLENAAL.get(), p.west(3));
        final Riffschlinger riff = setze(h, FremdeEntities.RIFFSCHLINGER.get(), p.east(3));
        final Pig schwein = setze(h, EntityType.PIG, p.east(1).above());
        aal.setNoAi(true);
        riff.setNoAi(true);
        schwein.setNoAi(true);
        h.startSequence().thenIdle(3).thenWaitUntil(() -> h.assertTrue(schwein.isInWater(), "noch nicht im Wasser")).thenExecute(() -> {
            schwein.setDeltaMovement(Vec3.ZERO);
            h.assertTrue(!Hoehlenaal.spuerbar(schwein), "still: spuert er nicht");
            schwein.setDeltaMovement(new Vec3(0.2, 0, 0));
            h.assertTrue(Hoehlenaal.spuerbar(schwein) && aal.spueren() == schwein, "Bewegung im Wasser spuert er");
            riff.setzeHeim(riff.blockPosition());
            h.assertTrue(riff.lauern() == schwein, "Beute naeher als 4 Bloecke");
            schwein.teleportTo(p.west(1).getX() + 0.5, schwein.getY(), p.getZ() + 0.5);
            riff.setTarget(null);
            h.assertTrue(riff.lauern() == null, "weiter weg: lauert weiter");
            beckenWeg(h, p, 5, 6);
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = "hoehlekueste", timeoutTicks = 200)
    public static void grundrochenSteigtAuf(final GameTestHelper h)
    {
        final BlockPos p = becken(h, 180, 2, 3, false);
        final Grundrochen r = starr(h, FremdeEntities.GRUNDROCHEN.get(), p);
        h.startSequence().thenIdle(2).thenExecute(() -> {
            final Mob neu = r.aufsteigen();
            h.assertTrue(neu instanceof Wolkenrochen && neu.getY() > p.getY() + 2, "wird zum Wolkenrochen ueber dem Wasser");
            h.assertTrue(r.isRemoved(), "der Grundrochen ist fort");
            neu.discard();
            beckenWeg(h, p, 3, 6);
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = "hoehlekueste", timeoutTicks = 200)
    public static void menschenfischleinScheutLicht(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 200, Blocks.STONE, 4, 3, true);
        sobaldGeladen(h, p, 6, () -> {
            final ServerPlayer s = ueberlebender(h, p);
            final Menschenfischlein f = starr(h, FremdeEntities.MENSCHENFISCHLEIN.get(), p.east(2));
            h.assertTrue(!Menschenfischlein.leuchtet(s), "im Dunkeln nicht");
            s.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TORCH));
            h.assertTrue(Menschenfischlein.leuchtet(s), "Fackel in der Hand");
            s.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.STONE));
            h.assertTrue(!Menschenfischlein.leuchtet(s), "Stein leuchtet nicht");
            h.assertTrue(!f.wild(), "seltene Art zaehlt nicht fuer die Obergrenzen");
            weg(h, s);
            abbauen(h, p, 4, 3);
            h.succeed();
        });
    }
}
