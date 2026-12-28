package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.Brockengespenst;
import fantasyserver.fremde.entity.Elfentanz;
import fantasyserver.fremde.entity.Fee;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Gnom;
import fantasyserver.fremde.entity.Hemann;
import fantasyserver.fremde.entity.Klabautermann;
import fantasyserver.fremde.entity.Rotauge;
import fantasyserver.fremde.entity.Ruebezahl;
import fantasyserver.fremde.kryptid.Feenvolk;
import fantasyserver.fremde.kryptid.Reigen;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.setze;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.starr;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.weg;

/** Verhalten von Feenvolk, Vorboten, Waldspuk und Berggeistern: behobene Fehler vom 2026-12-22. */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class VerhaltenBerggeisterTests
{
    private static final String TEMPLATE = "leer";
    private static final String BATCH = "verhalten_berggeister";

    private static void weizen(final ServerLevel l, final BlockPos p)
    {
        l.setBlock(p.below(), Blocks.FARMLAND.defaultBlockState(), 2);
        l.setBlock(p, Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 7), 2);
    }

    /** Wachstum des Weizens an dieser Stelle, -1 ohne Weizen. */
    private static int alter(final ServerLevel l, final BlockPos p)
    {
        final BlockState s = l.getBlockState(p);
        return s.is(Blocks.WHEAT) ? s.getValue(CropBlock.AGE) : -1;
    }

    /** Wer rudert, kann den Klabautermann beim Klopfen ansehen. Steigt der Spieler aus, geht auch er. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 300)
    public static void klabautermannGesehenUndVonBord(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 10, Blocks.STONE, 4, 4, true);
        sobaldGeladen(h, p, 8, () -> {
            final ServerLevel l = h.getLevel();
            final ServerPlayer s = ueberlebender(h, p);
            final Boat boot = new Boat(l, p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
            l.addFreshEntity(boot);
            s.startRiding(boot, true);
            final Klabautermann[] k = {Feenvolk.anheuern(l, boot)};
            h.startSequence().thenIdle(5).thenExecute(() -> {
                h.assertTrue(k[0].isAlive() && k[0].isInvisible(), "faehrt unsichtbar mit");
                k[0].klopfe();
                s.lookAt(EntityAnchorArgument.Anchor.EYES, k[0].getBoundingBox().getCenter());
            }).thenWaitUntil(() -> h.assertTrue(s.hasEffect(MobEffects.UNLUCK), "Pech fuer den Ruderer, der hinsieht")).thenExecute(() -> {
                h.assertTrue(k[0].isRemoved(), "geht von Bord");
                k[0] = Feenvolk.anheuern(l, boot);
            }).thenIdle(5).thenExecute(() -> {
                h.assertTrue(k[0].isAlive(), "der naechste faehrt mit");
                s.stopRiding();
            }).thenWaitUntil(() -> h.assertTrue(k[0].isRemoved(), "ohne Spieler im Boot verschwindet er")).thenExecute(() -> {
                boot.discard();
                weg(h, s);
                abbauen(h, p, 4, 4);
            }).thenSucceed();
        });
    }

    /** Gewitter heisst Regen und Donner zugleich, und eine ablaufende Donnerzeit ist kein Anfang. */
    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void klabautermannKenntDasWetter(final GameTestHelper h)
    {
        final ServerLevelData d = (ServerLevelData) h.getLevel().getLevelData();
        final int klar = d.getClearWeatherTime();
        final int donner = d.getThunderTime();
        final int regen = d.getRainTime();
        final boolean donnert = d.isThundering();
        final boolean regnet = d.isRaining();
        try
        {
            d.setClearWeatherTime(0);
            wetter(d, false, 1000, false, 50_000);
            h.assertFalse(Klabautermann.gewitterNaht(d), "Donner ohne Regen");
            wetter(d, false, 1000, true, 5000);
            h.assertTrue(Klabautermann.gewitterNaht(d), "Donner im Regen");
            wetter(d, false, 1000, true, 500);
            h.assertFalse(Klabautermann.gewitterNaht(d), "der Regen endet vorher");
            wetter(d, true, 1000, false, 5000);
            h.assertFalse(Klabautermann.gewitterNaht(d), "der Donner endet nur");
            wetter(d, true, 5000, false, 1000);
            h.assertTrue(Klabautermann.gewitterNaht(d), "Regen im Donner");
            wetter(d, true, 1000, true, 1000);
            h.assertFalse(Klabautermann.gewitterNaht(d), "schon da");
        }
        finally
        {
            d.setClearWeatherTime(klar);
            wetter(d, donnert, donner, regnet, regen);
        }
        h.succeed();
    }

    private static void wetter(final ServerLevelData d, final boolean donnert, final int donner, final boolean regnet, final int regen)
    {
        d.setThundering(donnert);
        d.setThunderTime(donner);
        d.setRaining(regnet);
        d.setRainTime(regen);
    }

    /** Volle Haelfte einer Doppeltruhe: Die Ernte kommt in die andere. Zwei Sekunden ohne Blick zaehlen nur am Stueck. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 400)
    public static void gnomDoppeltruheUndStarre(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 26, Blocks.STONE, 5, 4, true);
        sobaldGeladen(h, p, 8, () -> {
            final ServerLevel l = h.getLevel();
            weizen(l, p);
            final BlockPos voll = p.east(2);
            final BlockState truhe = Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH);
            l.setBlock(voll, truhe.setValue(ChestBlock.TYPE, ChestType.LEFT), 2);
            l.setBlock(voll.east(), truhe.setValue(ChestBlock.TYPE, ChestType.RIGHT), 2);
            final ChestBlockEntity c = (ChestBlockEntity) l.getBlockEntity(voll);
            for (int i = 0; i < c.getContainerSize(); i++)
            {
                c.setItem(i, new ItemStack(Items.STICK, 64));
            }
            final Gnom g = starr(h, FremdeEntities.GNOM.get(), p.west(3));
            h.assertTrue(g.ernte(l, p), "erntet");
            h.assertTrue(((ChestBlockEntity) l.getBlockEntity(voll.east())).countItem(Items.WHEAT) >= 1, "Weizen in der freien Haelfte");
            h.assertTrue(l.getEntitiesOfClass(ItemEntity.class, new AABB(p).inflate(4), e -> e.getItem().is(Items.WHEAT)).isEmpty(), "nichts bleibt liegen");

            final ServerPlayer s = ueberlebender(h, p.west(3).north(3));
            final Runnable hin = () -> s.lookAt(EntityAnchorArgument.Anchor.EYES, g.getEyePosition());
            final Runnable fort = () -> s.lookAt(EntityAnchorArgument.Anchor.EYES, s.getEyePosition().add(0, 5, -1));
            hin.run();
            h.startSequence().thenWaitUntil(() -> h.assertTrue(g.erstarrt(), "erstarrt"))
                    .thenExecute(fort).thenIdle(25)
                    .thenExecute(hin).thenIdle(10)
                    .thenExecute(fort).thenIdle(25)
                    .thenExecute(() -> h.assertTrue(g.erstarrt(), "erst 25 Ticks seit dem letzten Blick"))
                    .thenWaitUntil(() -> h.assertFalse(g.erstarrt(), "bewegt sich wieder"))
                    .thenExecute(() -> {
                        weg(h, s);
                        abbauen(h, p, 5, 4);
                    }).thenSucceed();
        });
    }

    /** Ein gerufener Gnom hat ein Zuhause und gilt damit als dauerhaft. Bei Tag geht er trotzdem. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 300)
    public static void gnomGehtBeiTag(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 42, Blocks.STONE, 3, 4, true);
        sobaldGeladen(h, p, 6, () -> {
            final ServerLevel l = h.getLevel();
            final long zeit = l.getDayTime();
            l.setDayTime(6000);
            final Gnom g = Feenvolk.rufeGnom(l, p);
            h.startSequence().thenWaitUntil(() -> h.assertTrue(g.isRemoved(), "geht bei Tag")).thenExecute(() -> {
                l.setDayTime(zeit);
                abbauen(h, p, 3, 4);
            }).thenSucceed();
        });
    }

    /** Feen zwicken nicht durch Waende. Ihr Diebesgut faellt auch ohne doMobLoot. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 600)
    public static void feeZwicktNichtDurchWaende(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 58, Blocks.STONE, 5, 4, true);
        sobaldGeladen(h, p, 8, () -> {
            final ServerLevel l = h.getLevel();
            for (int dz = -4; dz <= 4; dz++)
            {
                for (int dy = 0; dy < 4; dy++)
                {
                    l.setBlock(p.offset(0, dy, dz), Blocks.STONE.defaultBlockState(), 2);
                }
            }
            final ServerPlayer s = ueberlebender(h, p.west());
            s.getInventory().clearContent();
            s.getInventory().setItem(5, new ItemStack(Items.DIRT));
            final Fee diebin = starr(h, FremdeEntities.FEE.get(), p.west(3));
            h.assertTrue(diebin.stehle(s).is(Items.DIRT), "stiehlt");
            final GameRules.BooleanValue regel = l.getGameRules().getRule(GameRules.RULE_DOMOBLOOT);
            final boolean vorher = regel.get();
            regel.set(false, l.getServer());
            diebin.hurt(l.damageSources().playerAttack(s), 100f);
            regel.set(vorher, l.getServer());
            h.assertFalse(l.getEntitiesOfClass(ItemEntity.class, new AABB(p.west(3)).inflate(2), e -> e.getItem().is(Items.DIRT)).isEmpty(), "Diebesgut faellt");

            // dicht an der Wand, damit eine Fee dahinter in Reichweite waere
            s.moveTo(p.getX() - 0.31, p.getY(), p.getZ() + 0.5);
            final Fee fee = setze(h, FremdeEntities.FEE.get(), p.east(2));
            fee.setTarget(s);
            // Frisch angemeldete Spieler sind 60 Ticks lang unverwundbar
            h.startSequence().thenIdle(65).thenExecuteFor(60, () -> {
                h.assertTrue(fee.getTarget() == s, "bleibt zornig");
                h.assertTrue(s.getLastHurtByMob() == null, "zwickt durch die Wand");
            }).thenExecute(() -> {
                for (int dy = 0; dy < 4; dy++)
                {
                    for (int dz = -1; dz <= 1; dz++)
                    {
                        l.setBlock(p.offset(0, dy, dz), Blocks.AIR.defaultBlockState(), 2);
                    }
                }
            }).thenWaitUntil(() -> h.assertTrue(s.getLastHurtByMob() == fee, "zwickt bei freier Sicht")).thenExecute(() -> {
                weg(h, s);
                abbauen(h, p, 5, 4);
            }).thenSucceed();
        });
    }

    /** Am Hang endet der Tanz nicht im Boden. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 300)
    public static void elfentanzEndetImFreien(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 76, Blocks.GRASS_BLOCK, 7, 6, true);
        sobaldGeladen(h, p, 10, () -> {
            final ServerLevel l = h.getLevel();
            for (int dx = -6; dx <= 6; dx++)
            {
                for (int dz = -6; dz <= 6; dz++)
                {
                    if (dx * dx + dz * dz >= 9)
                    {
                        l.setBlock(p.offset(dx, 0, dz), Blocks.STONE.defaultBlockState(), 2);
                        l.setBlock(p.offset(dx, 1, dz), Blocks.STONE.defaultBlockState(), 2);
                    }
                }
            }
            final Elfentanz ring = Feenvolk.rufeElfentanz(l, p);
            ring.setPersistenceRequired();
            final ServerPlayer s = ueberlebender(h, p.east());
            h.startSequence().thenWaitUntil(() -> h.assertTrue(Reigen.tanzt(s), "tanzt")).thenExecute(() -> {
                Reigen.ende(s, null);
                h.assertTrue(l.noCollision(s), "steckt im Boden: " + s.position());
                h.assertTrue(Math.hypot(s.getX() - ring.getX(), s.getZ() - ring.getZ()) > Elfentanz.RING, "steht neben dem Ring");
                weg(h, s);
                abbauen(h, p, 7, 6);
            }).thenSucceed();
        });
    }

    /** Meldet sich der letzte Taenzer ab, vergeht der Ring. /kill wirkt auf ihn. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 300)
    public static void elfentanzVergehtOhneTaenzer(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 96, Blocks.GRASS_BLOCK, 6, 4, true);
        sobaldGeladen(h, p, 10, () -> {
            final ServerLevel l = h.getLevel();
            final Elfentanz tot = Feenvolk.rufeElfentanz(l, p);
            tot.kill();
            h.assertFalse(tot.isAlive(), "/kill wirkt");
            tot.discard();
            final Elfentanz ring = Feenvolk.rufeElfentanz(l, p);
            ring.setPersistenceRequired();
            final ServerPlayer s = ueberlebender(h, p.east());
            h.startSequence().thenWaitUntil(() -> h.assertTrue(Reigen.tanzt(s), "tanzt")).thenExecute(() -> weg(h, s))
                    .thenWaitUntil(() -> h.assertTrue(ring.isRemoved(), "der letzte Taenzer ist fort"))
                    .thenExecute(() -> abbauen(h, p, 6, 4)).thenSucceed();
        });
    }

    /** Ein Sturz des Traegers schuettelt den Hemann nicht ab, der Kreativmodus schon. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 400)
    public static void hemannHaeltSich(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 130, Blocks.STONE, 9, 4, false);
        sobaldGeladen(h, p, 12, () -> {
            final ServerPlayer s = ueberlebender(h, p);
            final Hemann m = setze(h, FremdeEntities.HEMANN.get(), p.east(4));
            h.startSequence().thenWaitUntil(() -> h.assertTrue(m.getVehicle() == s, "sitzt auf dem Ruecken")).thenExecute(() -> {
                s.causeFallDamage(8f, 1f, h.getLevel().damageSources().fall());
                h.assertTrue(m.isAlive() && m.getVehicle() == s, "haelt sich beim Sturz fest");
                s.setGameMode(GameType.CREATIVE);
            }).thenWaitUntil(() -> h.assertTrue(m.isRemoved(), "laesst kreative Spieler los")).thenExecute(() -> {
                weg(h, s);
                abbauen(h, p, 9, 4);
            }).thenSucceed();
        });
    }

    /** Was nach dem Laden haengen bliebe, wird nicht gespeichert. Ruebezahl kommt nach einem Kampf heil zurueck. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void nachDemLadenHeil(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 160, Blocks.STONE, 5, 6, true);
        sobaldGeladen(h, p, 8, () -> {
            final ServerLevel l = h.getLevel();
            final Rotauge auge = starr(h, FremdeEntities.ROTAUGE.get(), p.north(3));
            h.assertTrue(auge.shouldBeSaved(), "sitzend gespeichert");
            auge.fliegeAuf(null);
            h.assertFalse(auge.shouldBeSaved(), "im Flug nicht");
            final Brockengespenst b = FremdeEntities.BROCKENGESPENST.get().create(l);
            h.assertFalse(b.shouldBeSaved(), "das Brockengespenst des Ereignisses nicht");
            b.setPersistenceRequired();
            h.assertTrue(b.shouldBeSaved(), "festgesetzt schon");

            final ServerPlayer s = ueberlebender(h, p.west(3));
            final Ruebezahl r = starr(h, FremdeEntities.RUEBEZAHL.get(), p.east(2));
            r.hurt(l.damageSources().playerAttack(s), 5f);
            r.invulnerableTime = 0;
            r.hurt(l.damageSources().playerAttack(s), 60f);
            h.assertTrue(r.riese() && r.getHealth() < r.getMaxHealth(), "angeschlagener Riese");
            final Ruebezahl neu = FremdeEntities.RUEBEZAHL.get().create(l);
            neu.load(r.saveWithoutId(new CompoundTag()));
            h.assertTrue(!neu.riese() && neu.getHealth() == neu.getMaxHealth(), "heiler Wanderer: " + neu.getHealth());
            weg(h, s);
            abbauen(h, p, 5, 6);
            h.succeed();
        });
    }

    /** Ein ummauertes Feld haelt den Gnom nicht auf. Zwischen zwei Feldern liegen drei Sekunden. */
    @GameTest(template = TEMPLATE, batch = "verhalten_berggeister_nacht", timeoutTicks = 1200)
    public static void gnomGibtUnerreichbaresAuf(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.STONE, 7, 4, true);
        final BlockPos eng = plattform(h, 40, Blocks.STONE, 2, 3, true);
        sobaldGeladen(h, p, 10, () -> {
            final ServerLevel l = h.getLevel();
            final long zeit = l.getDayTime();
            l.setDayTime(18_000);
            final BlockPos ummauert = p.west(3);
            final BlockPos frei = p.east(5);
            for (final BlockPos q : BlockPos.betweenClosed(ummauert.offset(-1, 0, -1), ummauert.offset(1, 1, 1)))
            {
                if (q.getX() != ummauert.getX() || q.getZ() != ummauert.getZ())
                {
                    l.setBlock(q, Blocks.STONE.defaultBlockState(), 2);
                }
            }
            weizen(l, ummauert);
            weizen(l, frei);
            l.setBlock(p.north(5), Blocks.CHEST.defaultBlockState(), 2);
            l.setBlock(eng.north(2), Blocks.CHEST.defaultBlockState(), 2);
            final Gnom g = setze(h, FremdeEntities.GNOM.get(), p);
            g.setzeZuhause(p);
            h.assertTrue(ummauert.equals(g.sucheFeld()), "das ummauerte Feld ist das naechste");
            final long[] erste = new long[1];
            h.startSequence().thenWaitUntil(() -> h.assertTrue(alter(l, frei) == 0, "erntet das freie Feld")).thenExecute(() -> {
                h.assertTrue(alter(l, ummauert) == 7, "das ummauerte steht noch");
                g.discard();
                weizen(l, eng.east());
                weizen(l, eng.west());
                setze(h, FremdeEntities.GNOM.get(), eng).setzeZuhause(eng);
            }).thenWaitUntil(() -> h.assertTrue(alter(l, eng.east()) == 0 || alter(l, eng.west()) == 0, "erstes Feld"))
                    .thenExecute(() -> erste[0] = l.getGameTime())
                    .thenWaitUntil(() -> h.assertTrue(alter(l, eng.east()) == 0 && alter(l, eng.west()) == 0, "zweites Feld")).thenExecute(() -> {
                        final long pause = l.getGameTime() - erste[0];
                        h.assertTrue(pause >= Gnom.ERNTE_PAUSE - 5 && pause < 1.7 * Gnom.ERNTE_PAUSE, "Pause " + pause + " Ticks");
                        l.setDayTime(zeit);
                        abbauen(h, eng, 2, 3);
                        abbauen(h, p, 7, 4);
                    }).thenSucceed();
        });
    }
}
