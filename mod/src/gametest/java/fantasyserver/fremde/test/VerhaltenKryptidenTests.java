package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.bestiarium.Bestiarium;
import fantasyserver.fremde.bestiarium.BestiariumWissen;
import fantasyserver.fremde.entity.Aschkraehe;
import fantasyserver.fremde.entity.Bilwis;
import fantasyserver.fremde.entity.Buschgrossmutter;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Glutfalter;
import fantasyserver.fremde.entity.Gnom;
import fantasyserver.fremde.entity.Guetel;
import fantasyserver.fremde.entity.Holzweibel;
import fantasyserver.fremde.entity.Moorlaeufer;
import fantasyserver.fremde.entity.Moosmorchel;
import fantasyserver.fremde.entity.Nebelkroete;
import fantasyserver.fremde.entity.Pilzling;
import fantasyserver.fremde.entity.Rindenhueter;
import fantasyserver.fremde.entity.Schratzel;
import fantasyserver.fremde.entity.Seehals;
import fantasyserver.fremde.entity.Strandlaeufer;
import fantasyserver.fremde.entity.Strohwaechter;
import fantasyserver.fremde.entity.Tatzelwurm;
import fantasyserver.fremde.entity.Unkenkoenig;
import fantasyserver.fremde.entity.Wabenhummel;
import fantasyserver.fremde.entity.Waldschrat;
import fantasyserver.fremde.entity.Wolpertinger;
import fantasyserver.fremde.entity.Ziegensauger;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.kryptid.KryptidDaten;
import fantasyserver.fremde.kryptid.Kryptiden;
import fantasyserver.fremde.kryptid.LichtnischeBlockEntity;
import fantasyserver.fremde.kryptid.SpurBlockEntity;
import fantasyserver.fremde.welt.Spielzeit;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.UUID;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.kreativer;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.setze;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.starr;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.weg;

/** Verhalten der Kryptiden und der kleinen Wald-, Sumpf- und Strandwesen: Fehler aus der Durchsicht, die im Spiel auffielen. */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class VerhaltenKryptidenTests
{
    private static final String TEMPLATE = "leer";
    private static final String BATCH = "verhalten_kryptiden";
    private static final String NACHT = "verhalten_kryptiden_nacht";
    private static final String SEE = "verhalten_kryptiden_see";
    /** Ohne Nachbarschaftspruefung: Blumen uebereinander und Seerosen bleiben stehen. */
    private static final int STILL = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    /** Wand zwischen p und p.east(2), bis unter die Decke einer Kammer dieser Hoehe. */
    private static void wand(final ServerLevel l, final BlockPos p, final int hoehe, final BlockState womit)
    {
        for (int dz = -1; dz <= 1; dz++)
        {
            for (int dy = 0; dy < hoehe; dy++)
            {
                l.setBlock(p.offset(1, dy, dz), womit, 2);
            }
        }
    }

    private static int stufe(final ServerPlayer s, final String wesen)
    {
        return Bestiarium.wissen(s).stufe(Fremde.id(wesen));
    }

    // ---------------------------------------------------------------- Tag

    /** Als Moosblock ist sie reglos (isImmobile). Trotzdem kommt sie wieder hervor, wenn lange niemand da war. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 800)
    public static void moosmorchelKommtHervor(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.MOSS_BLOCK, 4, 5, true);
        sobaldGeladen(h, p, 6, () -> {
            final Moosmorchel m = setze(h, FremdeEntities.MOOSMORCHEL.get(), p);
            m.verstecken();
            h.assertTrue(m.versteckt(), "versteckt");
            h.startSequence()
                    .thenIdle(20)
                    .thenExecute(() -> h.assertTrue(m.versteckt(), "nicht sofort wieder da"))
                    .thenWaitUntil(() -> h.assertTrue(!m.versteckt(), "kommt nicht wieder hervor"))
                    .thenExecute(() -> abbauen(h, p, 4, 5))
                    .thenSucceed();
        });
    }

    /** Eine Hummel mit ungerader Nummer: Ihre Goals laufen nur in ungeraden Ticks, frueher flog sie nie los. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 2400)
    public static void hummelFliegtZurBlume(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 45, Blocks.GRASS_BLOCK, 8, 7, true);
        sobaldGeladen(h, p, 10, () -> {
            final ServerLevel l = h.getLevel();
            final long zeit = l.getDayTime();
            l.setDayTime(6000);
            for (int dx = 3; dx < 8; dx++)
            {
                for (int dz = -7; dz <= 7; dz++)
                {
                    for (int dy = 0; dy <= 2; dy++)
                    {
                        l.setBlock(p.offset(dx, dy, dz), Blocks.POPPY.defaultBlockState(), STILL);
                    }
                }
            }
            Wabenhummel w = setze(h, FremdeEntities.WABENHUMMEL.get(), p.west(3).above(2));
            while (w.getId() % 2 == 0)
            {
                w.discard();
                w = setze(h, FremdeEntities.WABENHUMMEL.get(), p.west(3).above(2));
            }
            final Wabenhummel hummel = w;
            hummel.goalSelector.removeAllGoals(g -> !g.getClass().getSimpleName().equals("BlumenGoal"));
            h.assertTrue(hummel.goalSelector.getAvailableGoals().size() == 1, "nur das Blumen-Goal");
            h.startSequence()
                    .thenWaitUntil(() -> h.assertTrue(hummel.getX() > p.getX() + 2.2, "fliegt nicht zu den Blumen: " + hummel.position()))
                    .thenExecute(() -> {
                        l.setDayTime(zeit);
                        abbauen(h, p, 8, 7);
                    })
                    .thenSucceed();
        });
    }

    /** Knochenmehl besaenftigt: Auch sein laufendes Ziel ist vergessen, das Zielgoal setzt es nicht wieder. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 600)
    public static void rindenhueterVergisst(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 75, Blocks.GRASS_BLOCK, 7, 6, true);
        sobaldGeladen(h, p, 9, () -> {
            final Rindenhueter r = setze(h, FremdeEntities.RINDENHUETER.get(), p.west(3));
            final Zombie z = starr(h, EntityType.ZOMBIE, p.east(4));
            h.startSequence()
                    // Nicht im ersten Tick: Dann gleicht der Zeitstempel des Treffers dem Startwert des Vergeltungs-Goals
                    .thenIdle(5)
                    .thenExecute(() -> r.hurt(h.getLevel().damageSources().mobAttack(z), 1f))
                    .thenWaitUntil(() -> h.assertTrue(r.getTarget() == z, "wehrt sich"))
                    .thenIdle(4)
                    .thenExecute(r::besaenftigen)
                    .thenExecuteFor(12, () -> h.assertTrue(r.getTarget() == null, "besaenftigt, greift aber weiter an"))
                    .thenExecute(() -> abbauen(h, p, 7, 6))
                    .thenSucceed();
        });
    }

    /** Kommt ein zweiter Spieler dazu, flieht er und laesst auch vom ersten ab. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 600)
    public static void ziegensaugerLaesstAb(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 100, Blocks.GRASS_BLOCK, 8, 5, true);
        sobaldGeladen(h, p, 10, () -> {
            final ServerPlayer s = ueberlebender(h, p.west(6));
            final ServerPlayer t = ueberlebender(h, p.west(6).north(3));
            final Ziegensauger z = setze(h, FremdeEntities.ZIEGENSAUGER.get(), p.east(3));
            h.startSequence()
                    // Nicht im ersten Tick: Dann gleicht der Zeitstempel des Treffers dem Startwert des Vergeltungs-Goals
                    .thenIdle(5)
                    .thenExecute(() -> z.hurt(h.getLevel().damageSources().playerAttack(s), 1f))
                    .thenWaitUntil(() -> h.assertTrue(z.flieht(), "flieht vor zweien"))
                    .thenExecuteFor(12, () -> h.assertTrue(z.getTarget() == null, "flieht und greift zugleich an"))
                    .thenExecute(() -> {
                        weg(h, s);
                        weg(h, t);
                        abbauen(h, p, 8, 5);
                    })
                    .thenSucceed();
        });
    }

    /** Wer hinter einer Wand steht, ist ihm nicht zu nah gekommen. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 600)
    public static void waldschratNichtDurchWand(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 130, Blocks.GRASS_BLOCK, 5, 5, true);
        sobaldGeladen(h, p, 7, () -> {
            final ServerLevel l = h.getLevel();
            wand(l, p, 5, Blocks.STONE.defaultBlockState());
            final ServerPlayer s = ueberlebender(h, p.east(2));
            final Waldschrat w = starr(h, FremdeEntities.WALDSCHRAT.get(), p);
            h.startSequence()
                    .thenExecuteFor(25, () -> h.assertTrue(w.getTarget() == null, "greift durch die Wand an"))
                    .thenExecute(() -> wand(l, p, 5, Blocks.AIR.defaultBlockState()))
                    .thenWaitUntil(() -> h.assertTrue(w.getTarget() == s, "ohne Wand wehrt er sich"))
                    .thenExecute(() -> {
                        weg(h, s);
                        abbauen(h, p, 5, 5);
                    })
                    .thenSucceed();
        });
    }

    /** Freigelassen hat er ein Zuhause, auch nach dem Laden und auch, wenn der Spielstand noch keines kennt. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 400)
    public static void wolpertingerBleibtInDerNaehe(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 155, Blocks.GRASS_BLOCK, 4, 4, true);
        sobaldGeladen(h, p, 6, () -> {
            final Wolpertinger w = starr(h, FremdeEntities.WOLPERTINGER.get(), p);
            h.assertFalse(w.hasRestriction(), "wild ohne Zuhause");
            w.setzeZahm(true);
            h.assertTrue(p.equals(w.zuhause()) && w.hasRestriction(), "Zuhause: " + w.zuhause());
            final CompoundTag tag = w.saveWithoutId(new CompoundTag());
            final Wolpertinger neu = FremdeEntities.WOLPERTINGER.get().create(h.getLevel());
            neu.load(tag);
            h.assertTrue(neu.zahm() && p.equals(neu.zuhause()) && neu.hasRestriction(), "nach dem Laden: " + neu.zuhause());
            tag.remove("Zuhause");
            final Wolpertinger alt = FremdeEntities.WOLPERTINGER.get().create(h.getLevel());
            alt.load(tag);
            h.assertTrue(p.equals(alt.zuhause()) && alt.hasRestriction(), "alter Spielstand: " + alt.zuhause());
            abbauen(h, p, 4, 4);
            h.succeed();
        });
    }

    /** Sie bleibt unten, solange jemand am Teich steht. Dabei ertrinkt sie nicht. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 500)
    public static void nebelkroeteErtrinktNicht(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 180, Blocks.STONE, 3, 5, true);
        sobaldGeladen(h, p, 5, () -> {
            for (final BlockPos q : BlockPos.betweenClosed(p.offset(-2, 0, -2), p.offset(2, 4, 2)))
            {
                h.getLevel().setBlock(q, Blocks.WATER.defaultBlockState(), 2);
            }
            final Nebelkroete k = starr(h, FremdeEntities.NEBELKROETE.get(), p.above());
            k.setAirSupply(5);
            h.startSequence()
                    .thenWaitUntil(() -> h.assertTrue(k.isUnderWater(), "unter Wasser"))
                    .thenIdle(60)
                    .thenExecute(() -> {
                        final boolean unten = k.isUnderWater();
                        final float leben = k.getHealth();
                        final float voll = k.getMaxHealth();
                        abbauen(h, p, 3, 5);
                        h.assertTrue(unten, "ist nicht mehr unter Wasser");
                        h.assertTrue(leben == voll, "ertrinkt: " + leben + " von " + voll);
                    })
                    .thenSucceed();
        });
    }

    /** Legt er die Krone ab und der Chunk wird entladen, zieht er danach trotzdem weiter. Vom Stapel Wolle fehlt genau eine. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 800)
    public static void unkenkoenigZiehtNachDemLadenWeiter(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 205, Blocks.GRASS_BLOCK, 4, 4, true);
        sobaldGeladen(h, p, 6, () -> {
            final ServerLevel l = h.getLevel();
            final Unkenkoenig k = starr(h, FremdeEntities.UNKENKOENIG.get(), p);
            final ItemEntity tuch = new ItemEntity(l, p.getX() + 1.5, p.getY(), p.getZ() + 0.5, new ItemStack(Items.WHITE_WOOL, 2));
            l.addFreshEntity(tuch);
            h.assertTrue(k.legeKrone(l, tuch), "legt die Krone ab");
            h.assertTrue(tuch.isAlive() && tuch.getItem().getCount() == 1, "eine Wolle bleibt: " + tuch.getItem());
            final CompoundTag tag = k.saveWithoutId(new CompoundTag());
            k.discard();
            final Unkenkoenig neu = FremdeEntities.UNKENKOENIG.get().create(l);
            neu.load(tag);
            neu.setUUID(UUID.randomUUID());
            l.addFreshEntity(neu);
            h.startSequence()
                    .thenIdle(20)
                    .thenExecute(() -> h.assertTrue(neu.kroneAbgelegt() && !neu.isRemoved(), "nimmt noch Abschied"))
                    .thenWaitUntil(() -> h.assertTrue(neu.isRemoved(), "bleibt ohne Krone fuer immer"))
                    .thenExecute(() -> abbauen(h, p, 4, 4))
                    .thenSucceed();
        });
    }

    /** Sie vergisst gezaehlte Staemme erst, wenn eine Weile keiner mehr faellt, nicht mitten im Faellen. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 500)
    public static void buschgrossmutterVergisst(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 230, Blocks.GRASS_BLOCK, 5, 5, true);
        sobaldGeladen(h, p, 7, () -> {
            final ServerPlayer s = ueberlebender(h, p.west(3));
            final Buschgrossmutter b = starr(h, FremdeEntities.BUSCHGROSSMUTTER.get(), p);
            b.tickCount = Buschgrossmutter.VERGESSEN_TICKS - 3;
            for (int i = 1; i < Buschgrossmutter.FAELLEN; i++)
            {
                h.assertFalse(b.gefaellt(s), "noch nicht verwirrt nach " + i);
            }
            h.startSequence()
                    .thenIdle(10)
                    .thenExecute(() -> {
                        h.assertTrue(b.gefaellt(s), "der achte Stamm verwirrt");
                        for (int i = 1; i < Buschgrossmutter.FAELLEN; i++)
                        {
                            b.gefaellt(s);
                        }
                        b.tickCount += Buschgrossmutter.VERGESSEN_TICKS;
                    })
                    .thenIdle(3)
                    .thenExecute(() -> {
                        final boolean verwirrt = b.gefaellt(s);
                        weg(h, s);
                        abbauen(h, p, 5, 5);
                        h.assertFalse(verwirrt, "nach der Pause faengt sie von vorn an");
                    })
                    .thenSucceed();
        });
    }

    /** Ein Erz, an das er nicht herankommt, gibt er auf und nimmt das naechste. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 2000)
    public static void guetelGibtUnerreichbaresErzAuf(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 255, Blocks.STONE, 6, 8, true);
        sobaldGeladen(h, p, 8, () -> {
            final ServerLevel l = h.getLevel();
            final BlockPos oben = p.above(4);
            final BlockPos wand = p.east(5);
            l.setBlock(oben, Blocks.IRON_ORE.defaultBlockState(), 2);
            l.setBlock(wand, Blocks.IRON_ORE.defaultBlockState(), 2);
            final ServerPlayer s = ueberlebender(h, p.west(4));
            final Guetel g = setze(h, FremdeEntities.GUETEL.get(), p);
            g.goalSelector.removeAllGoals(x -> true);
            h.startSequence()
                    .thenWaitUntil(() -> h.assertTrue(oben.equals(g.ziel()), "will zuerst zum naeheren Erz: " + g.ziel()))
                    .thenWaitUntil(() -> h.assertTrue(wand.equals(g.ziel()), "haengt am unerreichbaren Erz fest: " + g.ziel()))
                    .thenWaitUntil(() -> h.assertTrue(g.ziel() == null && g.distanceToSqr(wand.getCenter()) <= 9, "klopft am zweiten"))
                    .thenExecute(() -> {
                        weg(h, s);
                        abbauen(h, p, 6, 8);
                    })
                    .thenSucceed();
        });
    }

    /** Eine Vogelscheuche dreht nur den Kopf, der Koerper bleibt stehen. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 600)
    public static void strohwaechterDrehtNurDenKopf(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 280, Blocks.GRASS_BLOCK, 6, 4, true);
        sobaldGeladen(h, p, 8, () -> {
            final ServerPlayer s = ueberlebender(h, p.east(4));
            final Strohwaechter w = setze(h, FremdeEntities.STROHWAECHTER.get(), p);
            h.startSequence()
                    .thenWaitUntil(() -> h.assertTrue(Mth.degreesDifferenceAbs(w.getYHeadRot(), 0f) > 60, "sieht den Spieler an"))
                    .thenExecuteFor(40, () -> h.assertTrue(Mth.degreesDifferenceAbs(w.yBodyRot, 0f) < 2, "der Koerper dreht mit: " + w.yBodyRot))
                    .thenExecute(() -> {
                        weg(h, s);
                        abbauen(h, p, 6, 4);
                    })
                    .thenSucceed();
        });
    }

    /** Ein zweites Brot am selben Tag laege der Gegengabe im Weg: Die Nische nimmt es nicht an. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 400)
    public static void nischeNimmtNurEinBrotAmTag(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 305, Blocks.STONE, 7, 4, true);
        sobaldGeladen(h, p, 9, () -> {
            final ServerLevel l = h.getLevel();
            final BlockPos n = p.east(5);
            l.setBlock(n, FremdeItems.LICHTNISCHE.get().defaultBlockState(), 3);
            final LichtnischeBlockEntity be = (LichtnischeBlockEntity) l.getBlockEntity(n);
            // Weiter weg als LichtnischeBlockEntity.ABSTAND
            final ServerPlayer s = ueberlebender(h, p.west(5));
            final ItemStack brot = new ItemStack(Items.BREAD, 3);
            final BlockHitResult treffer = new BlockHitResult(Vec3.atCenterOf(n), Direction.UP, n, false);
            final long heute = Spielzeit.spieltag(l.getServer());
            l.getBlockState(n).useItemOn(brot, l, s, InteractionHand.MAIN_HAND, treffer);
            h.assertTrue(be.inhalt().is(Items.BREAD) && brot.getCount() == 2, "das erste Brot liegt drin");
            be.pruefe(l, heute);
            h.assertTrue(be.genommen() && be.inhalt().isEmpty(), "genommen");
            l.getBlockState(n).useItemOn(brot, l, s, InteractionHand.MAIN_HAND, treffer);
            h.assertTrue(be.inhalt().isEmpty() && brot.getCount() == 2, "ein zweites nimmt sie heute nicht: " + be.inhalt());
            h.assertTrue(l.getBlockState(n).useItemOn(ItemStack.EMPTY, l, s, InteractionHand.MAIN_HAND, treffer)
                    == ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION, "eine leere Hand legt nichts hinein");
            be.pruefe(l, heute + 1);
            h.assertTrue(!be.genommen() && !be.inhalt().isEmpty(), "Gegengabe am naechsten Tag");
            KryptidDaten.get(l.getServer()).nischeWeg(l, n);
            weg(h, s);
            abbauen(h, p, 7, 4);
            h.succeed();
        });
    }

    /** Spuren eines Wesens aus Ei oder Befehl nennen die Art, zaehlen aber nicht fuers Bestiarium. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 400)
    public static void spurVonKuenstlichenZaehltNicht(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 330, Blocks.GRASS_BLOCK, 5, 4, true);
        sobaldGeladen(h, p, 7, () -> {
            final ServerLevel l = h.getLevel();
            final ServerPlayer s = ueberlebender(h, p.west(3));
            Bestiarium.wissen(s).leeren();
            final Waldschrat w = starr(h, FremdeEntities.WALDSCHRAT.get(), p);
            w.getPersistentData().putBoolean("fremde.kuenstlich", true);
            h.assertTrue(Bestiarium.kuenstlich(w) && Kryptiden.spur(l, w), "Spur gesetzt");
            final SpurBlockEntity be = (SpurBlockEntity) l.getBlockEntity(p);
            h.assertTrue(Fremde.id("waldschrat").equals(be.art()) && be.kuenstlich(), "Art und Herkunft gemerkt");
            final BlockHitResult treffer = new BlockHitResult(Vec3.atBottomCenterOf(p), Direction.UP, p, false);
            l.getBlockState(p).useWithoutItem(l, s, treffer);
            h.assertTrue(stufe(s, "waldschrat") == BestiariumWissen.UNBEKANNT, "kuenstliche zaehlen nicht");
            be.setzeArt(Fremde.id("waldschrat"), false);
            l.getBlockState(p).useWithoutItem(l, s, treffer);
            h.assertTrue(stufe(s, "waldschrat") == BestiariumWissen.GESICHTET, "natuerliche zaehlen");
            weg(h, s);
            abbauen(h, p, 5, 4);
            h.succeed();
        });
    }

    // ---------------------------------------------------------------- Nacht

    /** Sitzt still, auch nach einem Treffer. Mehrere Tode an einer Stelle ergeben nur eine Totenwache. */
    @GameTest(template = TEMPLATE, batch = NACHT, timeoutTicks = 600)
    public static void totenwacheSitztStill(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.GRASS_BLOCK, 6, 4, true);
        sobaldGeladen(h, p, 8, () -> {
            final ServerLevel l = h.getLevel();
            final KryptidDaten daten = KryptidDaten.get(l.getServer());
            // Auch aeltere aus anderen Tests, in denen hier jemand starb
            final Runnable raeumen = () -> daten.wachen().stream().filter(w -> BlockPos.of(w.pos()).distSqr(p) <= 45 * 45).forEach(daten::wacheWeg);
            raeumen.run();
            final int vorher = daten.wachen().size();
            daten.wache(l, p, 1_000_000L);
            daten.wache(l, p.east(3), 1_000_000L);
            final int eine = daten.wachen().size() - vorher;
            daten.wache(l, p.east(30), 1_000_000L);
            final int zwei = daten.wachen().size() - vorher;
            raeumen.run();
            h.assertTrue(eine == 1 && zwei == 2, "Totenwachen: " + eine + " / " + zwei);

            final long zeit = l.getDayTime();
            l.setDayTime(18_000);
            l.updateSkyBrightness();
            final ServerPlayer s = ueberlebender(h, p.west(3));
            final Schratzel w = setze(h, FremdeEntities.SCHRATZEL.get(), p);
            w.setzeTotenwache(true);
            h.startSequence()
                    .thenIdle(10)
                    .thenExecute(() -> w.hurt(l.damageSources().playerAttack(s), 0.5f))
                    .thenExecuteFor(60, () -> h.assertTrue(!w.isRemoved()
                            && w.position().subtract(Vec3.atBottomCenterOf(p)).horizontalDistance() < 0.1, "bleibt nicht sitzen: " + w.position()))
                    .thenExecute(() -> {
                        l.setDayTime(zeit);
                        l.updateSkyBrightness();
                        weg(h, s);
                        abbauen(h, p, 6, 4);
                    })
                    .thenSucceed();
        });
    }

    /** Wer sie geschlagen hat, dem traut sie auch schleichend nicht mehr: auch nach dem Laden. */
    @GameTest(template = TEMPLATE, batch = NACHT, timeoutTicks = 400)
    public static void holzweibelMerktSichAngreifer(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 60, Blocks.GRASS_BLOCK, 6, 4, true);
        sobaldGeladen(h, p, 8, () -> {
            final ServerLevel l = h.getLevel();
            final Holzweibel w = starr(h, FremdeEntities.HOLZWEIBEL.get(), p);
            final ServerPlayer s = ueberlebender(h, p.west(4));
            s.setPose(Pose.CROUCHING);
            s.lookAt(EntityAnchorArgument.Anchor.EYES, w.getEyePosition());
            h.assertTrue(w.angeschautVon() == null, "wer schleicht, scheucht sie nicht");
            w.hurt(l.damageSources().playerAttack(s), 0.5f);
            h.assertTrue(w.angeschautVon() == s, "ausser er hat sie geschlagen");
            final Holzweibel neu = FremdeEntities.HOLZWEIBEL.get().create(l);
            neu.load(w.saveWithoutId(new CompoundTag()));
            h.assertTrue(neu.angeschautVon() == s, "vergisst ihn beim Laden");
            weg(h, s);
            abbauen(h, p, 6, 4);
            h.succeed();
        });
    }

    /** Sporen gehen nicht durch Waende. */
    @GameTest(template = TEMPLATE, batch = NACHT, timeoutTicks = 600)
    public static void pilzlingNichtDurchWand(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 90, Blocks.MYCELIUM, 5, 4, true);
        sobaldGeladen(h, p, 7, () -> {
            final ServerLevel l = h.getLevel();
            wand(l, p, 4, Blocks.STONE.defaultBlockState());
            final ServerPlayer s = ueberlebender(h, p.east(2));
            final Pilzling w = setze(h, FremdeEntities.PILZLING.get(), p);
            w.goalSelector.removeAllGoals(g -> true);
            w.targetSelector.removeAllGoals(g -> true);
            h.startSequence()
                    .thenExecuteFor(30, () -> h.assertFalse(s.hasEffect(MobEffects.CONFUSION), "Sporen durch die Wand"))
                    .thenExecute(() -> wand(l, p, 4, Blocks.AIR.defaultBlockState()))
                    .thenWaitUntil(() -> h.assertTrue(s.hasEffect(MobEffects.CONFUSION), "ohne Wand wirken sie"))
                    .thenExecute(() -> {
                        weg(h, s);
                        abbauen(h, p, 5, 4);
                    })
                    .thenSucceed();
        });
    }

    /** Der Gifthauch trifft, wer im Kegel steht, aber keine Kreativen. */
    @GameTest(template = TEMPLATE, batch = NACHT, timeoutTicks = 400)
    public static void tatzelwurmHauchtKreativeNichtAn(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 120, Blocks.GRASS_BLOCK, 6, 4, true);
        sobaldGeladen(h, p, 8, () -> {
            final Tatzelwurm t = starr(h, FremdeEntities.TATZELWURM.get(), p);
            final ServerPlayer s = ueberlebender(h, p.east(2));
            final ServerPlayer k = kreativer(h);
            k.moveTo(p.getX() + 3.5, p.getY(), p.getZ() + 1.0, 0, 0);
            final int n = t.hauche(h.getLevel(), new Vec3(1, 0, 0));
            final boolean ueber = s.hasEffect(MobEffects.POISON);
            final boolean kreativ = k.hasEffect(MobEffects.POISON);
            weg(h, s);
            weg(h, k);
            abbauen(h, p, 6, 4);
            h.assertTrue(n == 1 && ueber && !kreativ, "getroffen: " + n + ", Ueberlebender " + ueber + ", Kreativer " + kreativ);
            h.succeed();
        });
    }

    /** Ohne mobGriefing setzt er kein Glutfeuer. */
    @GameTest(template = TEMPLATE, batch = NACHT, timeoutTicks = 400)
    public static void glutfalterAchtetAufMobGriefing(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 150, Blocks.NETHERRACK, 4, 5, true);
        sobaldGeladen(h, p, 6, () -> {
            final ServerLevel l = h.getLevel();
            final Glutfalter g = starr(h, FremdeEntities.GLUTFALTER.get(), p.above(2));
            final GameRules.BooleanValue regel = l.getGameRules().getRule(GameRules.RULE_MOBGRIEFING);
            final boolean alt = regel.get();
            regel.set(false, l.getServer());
            final BlockPos ohne = g.glutSetzen(l);
            regel.set(true, l.getServer());
            final BlockPos mit = g.glutSetzen(l);
            regel.set(alt, l.getServer());
            abbauen(h, p, 4, 5);
            h.assertTrue(ohne == null && mit != null, "ohne mobGriefing " + ohne + ", mit " + mit);
            h.succeed();
        });
    }

    /** Kraehen, Gnom und Rindenhueter veraendern Felder und Boden nur mit mobGriefing. */
    @GameTest(template = TEMPLATE, batch = NACHT, timeoutTicks = 400)
    public static void felderUndSetzlingeNurMitMobGriefing(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 210, Blocks.GRASS_BLOCK, 7, 4, false);
        sobaldGeladen(h, p, 9, () -> {
            final ServerLevel l = h.getLevel();
            l.setBlock(p.below(), Blocks.FARMLAND.defaultBlockState(), STILL);
            l.setBlock(p, Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 7), STILL);
            final Aschkraehe k = starr(h, FremdeEntities.ASCHKRAEHEN.get(), p.east(3));
            l.setBlock(p.south(3), Blocks.CHEST.defaultBlockState(), STILL);
            final Gnom g = starr(h, FremdeEntities.GNOM.get(), p.west(2));
            final Rindenhueter r = starr(h, FremdeEntities.RINDENHUETER.get(), p.north(3));
            final GameRules.BooleanValue regel = l.getGameRules().getRule(GameRules.RULE_MOBGRIEFING);
            final boolean alt = regel.get();
            regel.set(false, l.getServer());
            final boolean kraeheOhne = k.darfPluendern();
            final boolean gnomOhne = g.ernte(l, p);
            BlockPos setzlingOhne = null;
            for (int i = 0; i < 10 && setzlingOhne == null; i++)
            {
                setzlingOhne = r.pflanze(l);
            }
            regel.set(true, l.getServer());
            final boolean kraeheMit = k.darfPluendern();
            final boolean gnomMit = g.ernte(l, p);
            BlockPos setzlingMit = null;
            for (int i = 0; i < 10 && setzlingMit == null; i++)
            {
                setzlingMit = r.pflanze(l);
            }
            regel.set(alt, l.getServer());
            List.of(k, g, r).forEach(Mob::discard);
            abbauen(h, p, 7, 4);
            h.assertTrue(!kraeheOhne && !gnomOhne && setzlingOhne == null, "ohne mobGriefing: " + kraeheOhne + ", " + gnomOhne + ", " + setzlingOhne);
            h.assertTrue(kraeheMit && gnomMit && setzlingMit != null, "mit mobGriefing: " + kraeheMit + ", " + gnomMit + ", " + setzlingMit);
            h.succeed();
        });
    }

    /** Waehrend er seine Schneise schneidet, streift er nicht umher. */
    @GameTest(template = TEMPLATE, batch = NACHT, timeoutTicks = 1200)
    public static void bilwisBleibtInDerSchneise(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 180, Blocks.GRASS_BLOCK, 10, 4, true);
        sobaldGeladen(h, p, 12, () -> {
            final Bilwis b = setze(h, FremdeEntities.BILWIS.get(), p.west(7));
            final WrappedGoal streifen = b.goalSelector.getAvailableGoals().stream().filter(g -> g.getGoal() instanceof RandomStrollGoal).findFirst().orElseThrow();
            b.beginneSchnitt(Direction.EAST, 6);
            ((RandomStrollGoal) streifen.getGoal()).trigger();
            h.assertTrue(b.schneidet(), "schneidet");
            h.startSequence()
                    .thenExecuteFor(20, () -> h.assertFalse(b.schneidet() && streifen.isRunning(), "biegt mitten im Schnitt ab"))
                    .thenWaitUntil(() -> h.assertTrue(!b.schneidet() && streifen.isRunning(), "danach streift er wieder"))
                    .thenExecute(() -> abbauen(h, p, 10, 4))
                    .thenSucceed();
        });
    }

    /** Wer in einem engen Gang stirbt, dessen Totenwache steckt nicht im Fels. */
    @GameTest(template = TEMPLATE, batch = NACHT, timeoutTicks = 400)
    public static void totenwacheNichtImFels(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 210, Blocks.STONE, 5, 7, true);
        sobaldGeladen(h, p, 7, () -> {
            final ServerLevel l = h.getLevel();
            for (final BlockPos q : BlockPos.betweenClosed(p.offset(-4, 0, -4), p.offset(4, 6, 4)))
            {
                if (q.getX() != p.getX() || q.getZ() != p.getZ() || q.getY() > p.getY() + 2)
                {
                    l.setBlock(q, Blocks.STONE.defaultBlockState(), 2);
                }
            }
            final int n = Kryptiden.halteWache(l, p);
            final List<Schratzel> wache = l.getEntitiesOfClass(Schratzel.class, new AABB(p).inflate(6));
            final long fest = wache.stream().filter(s -> !l.noCollision(s)).count();
            abbauen(h, p, 5, 7);
            h.assertTrue(n >= 2 && wache.size() == n && fest == 0, n + " gesetzt, " + wache.size() + " gefunden, " + fest + " im Fels");
            h.succeed();
        });
    }

    // ---------------------------------------------------------------- Wasser und Strand

    /** Rennt einer davon, rennt der ganze Schwarm: auch vor Kreativen, aber nur Artgenossen in der Naehe. */
    @GameTest(template = TEMPLATE, batch = SEE, timeoutTicks = 800)
    public static void strandlaeuferSchwarmRennt(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.SANDSTONE, 14, 4, false);
        sobaldGeladen(h, p, 16, () -> {
            final ServerPlayer s = kreativer(h);
            s.moveTo(p.getX() - 4.5, p.getY(), p.getZ() + 0.5, 0, 0);
            final Strandlaeufer nah = starr(h, FremdeEntities.STRANDLAEUFER.get(), p.west(1));
            final Strandlaeufer fern = starr(h, FremdeEntities.STRANDLAEUFER.get(), p.east(5));
            final Moorlaeufer fremd = starr(h, FremdeEntities.MOORLAEUFER.get(), p.east(5).north(2));
            h.assertTrue(nah.scheucher() == s, "er selbst ist zu nah");
            h.assertTrue(fern.scheucher() == s, "rennt mit seinem Schwarm");
            h.assertTrue(fremd.scheucher() == null, "eine andere Art laesst das kalt");
            fern.goalSelector.removeAllGoals(g -> !g.getClass().getSimpleName().equals("Davonrennen"));
            fern.setNoAi(false);
            final Vec3 start = fern.position();
            h.startSequence()
                    .thenWaitUntil(() -> h.assertTrue(fern.position().distanceTo(start) > 2, "bleibt stehen"))
                    .thenExecute(() -> {
                        weg(h, s);
                        abbauen(h, p, 14, 4);
                    })
                    .thenSucceed();
        });
    }

    /** Unter Seerosen oder Eis findet er den Wasserspiegel nicht: Er haelt trotzdem seine Hoehe, statt zum Grund zu sinken. */
    @GameTest(template = TEMPLATE, batch = SEE, timeoutTicks = 800)
    public static void seehalsUnterSeerosen(final GameTestHelper h)
    {
        final int r = 8;
        final BlockPos p = plattform(h, 150, Blocks.STONE, r, 6, false);
        sobaldGeladen(h, p, 20, () -> {
            final ServerLevel l = h.getLevel();
            for (int dx = -r; dx <= r; dx++)
            {
                for (int dz = -r; dz <= r; dz++)
                {
                    final boolean rand = Math.abs(dx) == r || Math.abs(dz) == r;
                    for (int dy = 0; dy <= 4; dy++)
                    {
                        l.setBlock(p.offset(dx, dy, dz), (rand ? Blocks.STONE : Blocks.WATER).defaultBlockState(), 2);
                    }
                }
            }
            final Seehals t = setze(h, FremdeEntities.SEEHALS.get(), p.above(3));
            final double[] y = new double[1];
            h.startSequence()
                    .thenIdle(40)
                    .thenExecute(() -> {
                        for (final BlockPos q : BlockPos.betweenClosed(p.offset(1 - r, 5, 1 - r), p.offset(r - 1, 5, r - 1)))
                        {
                            l.setBlock(q, Blocks.LILY_PAD.defaultBlockState(), STILL);
                        }
                        y[0] = t.getY();
                        h.assertTrue(!t.taucht(), "zieht oben seine Bahn");
                    })
                    .thenIdle(60)
                    .thenExecute(() -> {
                        final double jetzt = t.getY();
                        abbauen(h, p, r, 6);
                        h.assertTrue(Math.abs(jetzt - y[0]) < 0.3, "sinkt: " + y[0] + " -> " + jetzt);
                    })
                    .thenSucceed();
        });
    }
}
