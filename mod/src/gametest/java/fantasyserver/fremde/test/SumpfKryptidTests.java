package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.Bilwis;
import fantasyserver.fremde.entity.Buschgrossmutter;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Guetel;
import fantasyserver.fremde.entity.Moorbaer;
import fantasyserver.fremde.entity.Moorgaenger;
import fantasyserver.fremde.entity.Moorschlinger;
import fantasyserver.fremde.entity.Nebelspinne;
import fantasyserver.fremde.entity.Rasselbock;
import fantasyserver.fremde.entity.Unkenkoenig;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.spawn.Spawner;
import fantasyserver.fremde.unruhe.Stufe;
import fantasyserver.fremde.welt.Jahreszeit;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.wesen.WesenRegister;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.setze;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.starr;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.weg;

/** Sumpf- und Kryptidenpaket: Moorbaer, Nebelspinne, Moorschlinger, Unkenkoenig, Moorlaeufer, Bilwis, Rasselbock, Buschgrossmutter, Guetel. */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class SumpfKryptidTests
{
    private static final String TEMPLATE = "leer";

    private static double gewicht(final GameTestHelper h, final String wesen, final ResourceKey<Biome> biom, final Spawner.Lage lage, final boolean tag)
    {
        final WesenDefinition d = WesenRegister.get(Fremde.id(wesen));
        final var holder = h.getLevel().registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(biom);
        return Spawner.gewicht(d, d.heimatring(), 1.0, new Spawner.Umstaende(d.heimatring(), Stufe.STILL, 0, "sommer", holder, lage, 0, tag), 0, 0.3, 0.03);
    }

    /** Becken aus Wasser mit Steinrand, darueber offener Himmel. */
    private static BlockPos becken(final GameTestHelper h, final int hoehe, final int r, final int tiefe)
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
                    final Block b = dy < tiefe ? (rand ? Blocks.STONE : Blocks.WATER) : Blocks.AIR;
                    h.getLevel().setBlock(p.offset(dx, dy, dz), b.defaultBlockState(), 3);
                }
            }
        }
        return p;
    }

    private static long zaehle(final GameTestHelper h, final BlockPos p, final net.minecraft.world.item.Item item)
    {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(p).inflate(4), i -> i.getItem().is(item)).size();
    }

    @GameTest(template = TEMPLATE, batch = "sumpfkryptid")
    public static void ortRegeln(final GameTestHelper h)
    {
        h.assertTrue(gewicht(h, "moorbaer", Biomes.SWAMP, Spawner.Lage.OBERFLAECHE, true) > 0, "Moorbaer im Sumpf");
        h.assertTrue(gewicht(h, "moorbaer", Biomes.FOREST, Spawner.Lage.OBERFLAECHE, true) == 0, "Moorbaer nicht im Wald");
        h.assertTrue(gewicht(h, "nebelspinne", Biomes.MANGROVE_SWAMP, Spawner.Lage.OBERFLAECHE, false) > 0, "Nebelspinne im Sumpf");
        h.assertTrue(gewicht(h, "moorschlinger", Biomes.SWAMP, Spawner.Lage.WASSER, true) > 0, "Moorschlinger im Sumpfwasser");
        h.assertTrue(gewicht(h, "moorschlinger", Biomes.SWAMP, Spawner.Lage.OBERFLAECHE, true) == 0, "Moorschlinger nicht an Land");
        h.assertTrue(gewicht(h, "moorlaeufer", Biomes.SWAMP, Spawner.Lage.OBERFLAECHE, true) > 0, "Moorlaeufer am Tag");
        h.assertTrue(gewicht(h, "moorlaeufer", Biomes.SWAMP, Spawner.Lage.OBERFLAECHE, false) == 0, "Moorlaeufer nicht nachts");
        h.assertTrue(gewicht(h, "bilwis", Biomes.PLAINS, Spawner.Lage.OBERFLAECHE, false) > 0, "Bilwis nachts in der Ebene");
        h.assertTrue(gewicht(h, "bilwis", Biomes.PLAINS, Spawner.Lage.OBERFLAECHE, true) == 0, "Bilwis nicht am Tag");
        h.assertTrue(gewicht(h, "rasselbock", Biomes.TAIGA, Spawner.Lage.OBERFLAECHE, false) > 0, "Rasselbock nachts in der Taiga");
        h.assertTrue(gewicht(h, "buschgrossmutter", Biomes.DARK_FOREST, Spawner.Lage.OBERFLAECHE, false) > 0, "Buschgrossmutter im Dunkelwald");
        h.assertTrue(gewicht(h, "buschgrossmutter", Biomes.PLAINS, Spawner.Lage.OBERFLAECHE, false) == 0, "Buschgrossmutter nicht in der Ebene");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "sumpfkryptid", timeoutTicks = 200)
    public static void moorbaerFischt(final GameTestHelper h)
    {
        final BlockPos p = becken(h, 20, 2, 1);
        final Moorbaer b = starr(h, FremdeEntities.MOORBAER.get(), p);
        h.startSequence().thenIdle(3).thenWaitUntil(() -> h.assertTrue(b.isInWater(), "noch nicht im Wasser")).thenExecute(() -> {
            h.assertTrue(b.imFlachwasser(), "Kopf ueber Wasser");
            final ItemStack fang = b.fischen(h.getLevel());
            h.assertTrue(fang.is(Items.COD) || fang.is(Items.SALMON), "faengt einen Fisch: " + fang);
            b.teleportTo(p.getX() + 0.5, p.getY() + 5, p.getZ() + 0.5);
        }).thenWaitUntil(() -> h.assertTrue(!b.isInWater(), "noch im Wasser")).thenExecute(() -> {
            h.assertTrue(b.fischen(h.getLevel()).isEmpty(), "an Land kein Fang");
            h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(p).inflate(6)).forEach(ItemEntity::discard);
            b.discard();
            abbauen(h, p, 3, 6);
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = "sumpfkryptid", timeoutTicks = 300)
    public static void nebelspinneSpanntUeberWasser(final GameTestHelper h)
    {
        final BlockPos p = becken(h, 40, 3, 1);
        final Nebelspinne n = starr(h, FremdeEntities.NEBELSPINNE.get(), p.above());
        final long zeit = h.getLevel().getDayTime();
        h.getLevel().setDayTime(18000);
        h.startSequence().thenWaitUntil(() -> h.assertTrue(Nebelspinne.nebelzeit(h.getLevel()), "noch nicht Nacht")).thenExecute(() -> {
            h.assertTrue(n.sichtbar() && n.darfSpannen(h.getLevel()), "nachts sichtbar und spannt");
            BlockPos netz = null;
            for (int i = 0; i < 40 && netz == null; i++)
            {
                netz = n.netzSpannen(h.getLevel());
            }
            h.assertTrue(netz != null && h.getLevel().getBlockState(netz).is(Blocks.COBWEB) && h.getLevel().getFluidState(netz.below()).isSource(),
                    "Netz dicht ueber dem Wasser: " + netz);
            h.getLevel().setDayTime(zeit);
            n.discard();
            abbauen(h, p, 4, 6);
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = "sumpfkryptid", timeoutTicks = 200)
    public static void bilwisMaeht(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 60, Blocks.GRASS_BLOCK, 4, 3, false);
        sobaldGeladen(h, p, 6, () -> {
            final Bilwis b = starr(h, FremdeEntities.BILWIS.get(), p);
            h.getLevel().setBlock(p, Blocks.SHORT_GRASS.defaultBlockState(), 3);
            h.getLevel().setBlock(p.north(), Blocks.FERN.defaultBlockState(), 3);
            h.getLevel().setBlock(p.south().below(), Blocks.FARMLAND.defaultBlockState(), 3);
            h.getLevel().setBlock(p.south(), Blocks.WHEAT.defaultBlockState(), 3);
            b.beginneSchnitt(Direction.NORTH, 5);
            h.assertTrue(b.schneidet() && b.maehen(h.getLevel()) == 2, "maeht Gras und Farn");
            h.assertTrue(h.getLevel().getBlockState(p).isAir() && h.getLevel().getBlockState(p.north()).isAir(), "Schneise frei");
            h.assertTrue(!Bilwis.halm(Blocks.WHEAT.defaultBlockState()) && h.getLevel().getBlockState(p.south()).is(Blocks.WHEAT), "kein Getreide");
            b.discard();
            abbauen(h, p, 4, 3);
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = "sumpfkryptid", timeoutTicks = 200)
    public static void unkenkoenigHoftUndLegtKrone(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 80, Blocks.MUD, 4, 3, false);
        sobaldGeladen(h, p, 6, () -> {
            final ServerPlayer s = ueberlebender(h, p.west(2));
            final Unkenkoenig k = starr(h, FremdeEntities.UNKENKOENIG.get(), p);
            h.assertTrue(Unkenkoenig.hof(h.getLevel(), Vec3.atCenterOf(p.east(10))), "Hof in 16 Bloecken");
            h.assertTrue(!Unkenkoenig.hof(h.getLevel(), Vec3.atCenterOf(p.east(30))), "kein Hof in 30 Bloecken");
            final ItemEntity tuch = new ItemEntity(h.getLevel(), p.getX() + 1.5, p.getY(), p.getZ() + 0.5, new ItemStack(Items.WHITE_CARPET));
            h.getLevel().addFreshEntity(tuch);
            h.assertTrue(k.legeKrone(h.getLevel(), tuch) && zaehle(h, p, FremdeItems.UNKENKRONE.get()) == 1, "legt die Krone aufs Tuch");
            h.assertTrue(!k.legeKrone(h.getLevel(), tuch), "nur einmal");
            k.die(h.getLevel().damageSources().playerAttack(s));
            h.assertTrue(s.hasEffect(MobEffects.UNLUCK), "wer ihn toetet, hat Pech");
            h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(p).inflate(4)).forEach(ItemEntity::discard);
            k.discard();
            weg(h, s);
            abbauen(h, p, 4, 3);
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = "sumpfkryptid", timeoutTicks = 200)
    public static void moorschlingerJagtUndZieht(final GameTestHelper h)
    {
        final BlockPos p = becken(h, 100, 4, 3);
        final Moorschlinger m = setze(h, FremdeEntities.MOORSCHLINGER.get(), p.west(2));
        final Moorgaenger g = setze(h, FremdeEntities.MOORGAENGER.get(), p);
        final Pig schwein = setze(h, EntityType.PIG, p.east(3).above());
        m.setNoAi(true);
        g.setNoAi(true);
        schwein.setNoAi(true);
        h.startSequence().thenIdle(3).thenWaitUntil(() -> h.assertTrue(g.isInWater() && schwein.isInWater(), "noch nicht im Wasser")).thenExecute(() -> {
            m.setzeHeim(m.blockPosition());
            h.assertTrue(m.lauern() == g, "jagt den Moorgaenger");
            schwein.setDeltaMovement(Vec3.ZERO);
            m.doHurtTarget(schwein);
            h.assertTrue(schwein.getDeltaMovement().y <= -Moorschlinger.ZUG + 0.01, "zieht unter Wasser");
            m.discard();
            g.discard();
            schwein.discard();
            abbauen(h, p, 5, 6);
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = "sumpfkryptid", timeoutTicks = 200)
    public static void rasselbockWirftAb(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 120, Blocks.GRASS_BLOCK, 4, 3, false);
        sobaldGeladen(h, p, 6, () -> {
            final Rasselbock r = starr(h, FremdeEntities.RASSELBOCK.get(), p);
            h.assertTrue(!r.abwurfZeit(h.getLevel(), 10), "nicht gleich am ersten Tag");
            if (Jahreszeit.aktuell(h.getLevel()) == null)
            {
                h.assertTrue(!r.abwurfZeit(h.getLevel(), 10 + Rasselbock.ABWURF_OHNE_SAISON - 1), "noch zu frueh");
                h.assertTrue(r.abwurfZeit(h.getLevel(), 10 + Rasselbock.ABWURF_OHNE_SAISON), "ohne Jahreszeiten nach 8 Tagen");
            }
            r.werfeAb(h.getLevel(), 20);
            h.assertTrue(zaehle(h, p, FremdeItems.RASSELBOCKGEWEIH.get()) == 1, "Geweih liegt da");
            h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(p).inflate(4)).forEach(ItemEntity::discard);
            r.discard();
            abbauen(h, p, 4, 3);
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = "sumpfkryptid", timeoutTicks = 200)
    public static void buschgrossmutterVerwirrt(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 140, Blocks.GRASS_BLOCK, 4, 3, false);
        sobaldGeladen(h, p, 6, () -> {
            final ServerPlayer s = ueberlebender(h, p.west(2));
            final Buschgrossmutter b = starr(h, FremdeEntities.BUSCHGROSSMUTTER.get(), p.east(2));
            for (int i = 1; i < Buschgrossmutter.FAELLEN; i++)
            {
                h.assertTrue(!b.gefaellt(s), "noch nicht verwirrt nach " + i);
            }
            h.assertTrue(b.gefaellt(s) && s.hasEffect(MobEffects.CONFUSION), "nach " + Buschgrossmutter.FAELLEN + " Staemmen verwirrt");
            h.assertTrue(!b.gefaellt(s), "zaehlt danach neu");
            b.discard();
            weg(h, s);
            abbauen(h, p, 4, 3);
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = "sumpfkryptid", timeoutTicks = 200)
    public static void guetelKlopftAnErz(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 160, Blocks.STONE, 4, 3, true);
        sobaldGeladen(h, p, 6, () -> {
            final ServerPlayer s = ueberlebender(h, p.west(2));
            final Guetel g = starr(h, FremdeEntities.GUETEL.get(), p);
            h.assertTrue(g.erzSuchen(h.getLevel()) == null, "ohne Erz nichts");
            final BlockPos erz = p.east(2);
            h.getLevel().setBlock(erz, Blocks.IRON_ORE.defaultBlockState(), 3);
            h.assertTrue(erz.equals(g.erzSuchen(h.getLevel())), "findet das Erz an der Luft");
            g.klopfe(h.getLevel(), erz);
            g.hurt(h.getLevel().damageSources().playerAttack(s), 4f);
            h.assertTrue(g.isRemoved(), "wer ihn schlaegt, dem verschwindet er");
            weg(h, s);
            abbauen(h, p, 4, 3);
            h.succeed();
        });
    }
}
