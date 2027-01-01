package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.ausruestung.Ausruestung;
import fantasyserver.fremde.ausruestung.Handblasebalg;
import fantasyserver.fremde.ausruestung.Hoellentalismane;
import fantasyserver.fremde.ausruestung.Kettenhaken;
import fantasyserver.fremde.entity.Dreigesicht;
import fantasyserver.fremde.entity.Flammenrad;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Glutbalg;
import fantasyserver.fremde.entity.Greifling;
import fantasyserver.fremde.entity.Kettenlaterne;
import fantasyserver.fremde.entity.Scherbenkern;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.wesen.WesenRegister;
import java.util.List;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.ohneKrit;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.setze;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.weg;

/** Hoellenwerk 0.14.0: sechs Arten, die nie ein Tier waren, und ihre Gegenstaende (docs/fremde/18-nether-eigene.md). */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HoellenwerkTests
{
    private static final String TEMPLATE = "leer";
    private static final int R = 11;
    private static final int HOCH = 7;

    private HoellenwerkTests()
    {
    }

    private static BlockPos halle(final GameTestHelper h)
    {
        return plattform(h, 20, Blocks.NETHERRACK, R, HOCH, true);
    }

    private static void fertig(final GameTestHelper h, final BlockPos p, final ServerPlayer s)
    {
        if (s != null)
        {
            weg(h, s);
        }
        abbauen(h, p, R, HOCH);
    }

    // ---------------------------------------------------------------- Glutbalg

    @GameTest(template = TEMPLATE, batch = "hoellenwerk_a", timeoutTicks = 900)
    public static void balgPustetUndHeizt(final GameTestHelper h)
    {
        final BlockPos p = halle(h);
        sobaldGeladen(h, p, R, () -> {
            final Glutbalg balg = setze(h, FremdeEntities.GLUTBALG.get(), p.west(4));
            final Pig schwein = TestHilfe.starr(h, EntityType.PIG, p.west(2));
            schwein.setNoAi(false);
            schwein.goalSelector.removeAllGoals(g -> true);
            final double vorher = schwein.getX();
            final BlockPos ofen = p.offset(-5, 0, 5);
            h.startSequence().thenExecuteAfter(5, () -> balg.holeLuft(schwein.position()))
                    .thenExecuteAfter(Glutbalg.AUSHOLEN - 6, () -> h.assertTrue(balg.holtLuft() && schwein.getX() < vorher + 0.5, "erst holt er Luft"))
                    .thenExecuteAfter(26, () -> {
                        h.assertTrue(schwein.getX() > vorher + 2 && schwein.getHealth() == schwein.getMaxHealth(), "weggepustet, aber unverletzt: " + (schwein.getX() - vorher));
                        schwein.discard();
                        h.getLevel().setBlock(ofen, Blocks.FURNACE.defaultBlockState(), 3);
                        final FurnaceBlockEntity o = (FurnaceBlockEntity) h.getLevel().getBlockEntity(ofen);
                        o.setItem(0, new ItemStack(Items.RAW_IRON, 8));
                        o.setItem(1, new ItemStack(Items.COAL, 4));
                        h.assertTrue(!Glutbalg.facheAn(h.getLevel(), ofen, 100), "ein kalter Ofen laesst sich nicht anfachen");
                    })
                    .thenExecuteAfter(5, () -> {
                        h.assertTrue(h.getLevel().getBlockState(ofen).getValue(AbstractFurnaceBlock.LIT), "Ofen brennt");
                        h.assertTrue(Glutbalg.facheAn(h.getLevel(), ofen, 200) && ((FurnaceBlockEntity) h.getLevel().getBlockEntity(ofen)).getItem(2).getCount() == 1, "200 Ticks Vorlauf: ein Barren fertig");
                    })
                    .thenWaitUntil(() -> h.assertTrue(balg.holtLuft() && balg.distanceToSqr(Vec3.atCenterOf(ofen)) < 9, "geht von selbst zum Ofen und facht ihn an"))
                    .thenExecute(() -> fertig(h, p, null)).thenSucceed();
        });
    }

    // ---------------------------------------------------------------- Flammenrad

    @GameTest(template = TEMPLATE, batch = "hoellenwerk_b", timeoutTicks = 900)
    public static void radRolltUndKracht(final GameTestHelper h)
    {
        // Kleiner als die anderen: Es rollt hoechstens 19 Bloecke, die Wand muss auch schraeg erreichbar sein
        final int r = 8;
        final BlockPos p = plattform(h, 20, Blocks.NETHERRACK, r, HOCH, true);
        sobaldGeladen(h, p, r, () -> {
            final ServerPlayer s = ueberlebender(h, p.east(3));
            final Flammenrad rad = setze(h, FremdeEntities.FLAMMENRAD.get(), p.west(6));
            ohneKrit(rad);
            final float[] leben = new float[1];
            final boolean[] erwischt = new boolean[1];
            h.startSequence().thenExecuteAfter(65, () -> s.setHealth(20))
                    .thenWaitUntil(() -> h.assertTrue(rad.zustand() == Flammenrad.STURM, "rollt los"))
                    .thenWaitUntil(() -> {
                        // Trifft es ihn, ehe es die Wand erreicht, braucht es vielleicht mehrere Anlaeufe
                        erwischt[0] |= s.getHealth() < 20 && s.isOnFire();
                        s.setHealth(20);
                        h.assertTrue(erwischt[0] && rad.zustand() == Flammenrad.LIEGT, "kracht gegen die Wand: erwischt " + erwischt[0] + ", Zustand " + rad.zustand() + ", Rad "
                                + rad.position().subtract(Vec3.atBottomCenterOf(p)) + ", Spieler " + s.position().subtract(Vec3.atBottomCenterOf(p)) + ", Ziel " + rad.getTarget());
                    })
                    .thenExecute(() -> {
                        s.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                        rad.invulnerableTime = 0;
                        leben[0] = rad.getHealth();
                        rad.hurt(h.getLevel().damageSources().magic(), 4);
                        h.assertTrue(Math.abs(leben[0] - rad.getHealth() - 8) < 0.01, "umgefallen nimmt es doppelten Schaden: " + (leben[0] - rad.getHealth()));
                    })
                    .thenExecuteAfter(Flammenrad.LIEGEZEIT + 2, () -> {
                        h.assertTrue(rad.zustand() == Flammenrad.ROLLT, "steht wieder auf");
                        leben[0] = rad.getHealth();
                        rad.invulnerableTime = 0;
                        rad.hurt(h.getLevel().damageSources().magic(), 4);
                        h.assertTrue(Math.abs(leben[0] - rad.getHealth() - 4) < 0.01, "stehend nur einfachen");
                        weg(h, s);
                        abbauen(h, p, r, HOCH);
                    }).thenSucceed();
        });
    }

    /** Vor einem Abgrund haelt es an, statt hineinzurollen. */
    @GameTest(template = TEMPLATE, batch = "hoellenwerk_c", timeoutTicks = 400)
    public static void radHaeltVorDemAbgrund(final GameTestHelper h)
    {
        final BlockPos p = halle(h);
        for (int x = 2; x < R; x++)
        {
            for (int z = -R + 1; z < R; z++)
            {
                h.getLevel().setBlock(p.offset(x, -1, z), Blocks.AIR.defaultBlockState(), 2);
            }
        }
        sobaldGeladen(h, p, R, () -> {
            final Flammenrad rad = setze(h, FremdeEntities.FLAMMENRAD.get(), p.west(7));
            rad.goalSelector.removeAllGoals(g -> true);
            h.startSequence().thenExecuteAfter(5, () -> rad.nimmAnlauf(rad.position().add(8, 0, 0)))
                    .thenWaitUntil(() -> h.assertTrue(rad.zustand() == Flammenrad.STURM, "rollt"))
                    .thenWaitUntil(() -> h.assertTrue(rad.zustand() == Flammenrad.ROLLT, "haelt an"))
                    .thenExecuteAfter(20, () -> {
                        h.assertTrue(rad.getY() > p.getY() - 0.5, "nicht hinuntergefallen");
                        fertig(h, p, null);
                    }).thenSucceed();
        });
    }

    // ---------------------------------------------------------------- Dreigesicht

    @GameTest(template = TEMPLATE, batch = "hoellenwerk_d", timeoutTicks = 900)
    public static void dreiLaunen(final GameTestHelper h)
    {
        final BlockPos p = halle(h);
        sobaldGeladen(h, p, R, () -> {
            final Dreigesicht d = setze(h, FremdeEntities.DREIGESICHT.get(), p);
            ohneKrit(d);
            // Schlendern soll es nicht, sonst steht der Spieler ausser Reichweite
            d.goalSelector.removeAllGoals(g -> g instanceof net.minecraft.world.entity.ai.goal.RandomStrollGoal);
            final ServerPlayer s = ueberlebender(h, p.east(2));
            s.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GOLD_INGOT, 3));
            d.setzeLaune(Dreigesicht.Laune.WEINT, 4000);
            h.startSequence().thenExecuteAfter(65, () -> {
                        s.interactOn(d, InteractionHand.MAIN_HAND);
                        h.assertTrue(s.getMainHandItem().getCount() == 3, "weinend tauscht es nicht");
                        s.igniteForSeconds(20);
                    })
                    .thenExecuteAfter(25, () -> h.assertTrue(!s.isOnFire() && s.hasEffect(MobEffects.REGENERATION), "es loescht und heilt"))
                    .thenExecute(() -> d.setzeLaune(Dreigesicht.Laune.LACHT, 4000))
                    .thenExecuteAfter(Dreigesicht.WECHSEL + 3, () -> {
                        s.interactOn(d, InteractionHand.MAIN_HAND);
                        h.assertTrue(s.getMainHandItem().getCount() == 2, "nimmt einen Barren");
                    })
                    .thenExecuteAfter(25, () -> {
                        h.assertTrue(!h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(p).inflate(R)).isEmpty() || s.getInventory().items.stream().filter(i -> !i.isEmpty()).count() > 1, "gibt etwas zurueck");
                        for (int i = 0; i < 60; i++)
                        {
                            h.assertTrue(d.beute(h.getLevel()).size() == 1 && !d.beute(h.getLevel()).get(0).isEmpty(), "jeder Eintrag der Tauschliste gibt es");
                        }
                        h.assertTrue(d.getTarget() == null, "lachend tut es niemandem etwas");
                        s.setHealth(20);
                        d.hurt(h.getLevel().damageSources().playerAttack(s), 1);
                        h.assertTrue(d.laune() == Dreigesicht.Laune.ZUERNT, "ein Schlag macht es wuetend");
                    })
                    .thenWaitUntil(() -> h.assertTrue(s.getHealth() < 20 && s.getLastHurtByMob() == d, "stoesst zu"))
                    .thenExecute(() -> {
                        d.setzeLaune(Dreigesicht.Laune.LACHT, 4000);
                        h.assertTrue(d.getTarget() == null, "beruhigt sich mit der Laune");
                        fertig(h, p, s);
                    }).thenSucceed();
        });
    }

    // ---------------------------------------------------------------- Greifling

    @GameTest(template = TEMPLATE, batch = "hoellenwerk_e", timeoutTicks = 900)
    public static void handPacktUndWirft(final GameTestHelper h)
    {
        final BlockPos p = halle(h);
        sobaldGeladen(h, p, R, () -> {
            final Greifling hand = setze(h, FremdeEntities.GREIFLING.get(), p.west(4));
            ohneKrit(hand);
            final Husk opfer = setze(h, EntityType.HUSK, p.west(2));
            opfer.goalSelector.removeAllGoals(g -> true);
            opfer.targetSelector.removeAllGoals(g -> true);
            opfer.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200);
            opfer.setHealth(200);
            hand.targetSelector.removeAllGoals(g -> true);
            final double[] wo = new double[1];
            h.startSequence().thenExecuteAfter(5, () -> hand.setTarget(opfer))
                    .thenWaitUntil(() -> h.assertTrue(hand.opfer() == opfer, "packt zu"))
                    .thenExecuteAfter(12, () -> h.assertTrue(hand.opfer() == opfer && opfer.distanceTo(hand) < 2.6 && opfer.getHealth() < 192, "haelt fest und drueckt: " + hand.opfer() + ", " + opfer.distanceTo(hand) + ", " + opfer.getHealth()))
                    .thenWaitUntil(() -> {
                        wo[0] = opfer.distanceTo(hand);
                        h.assertTrue(hand.opfer() == null, "laesst nach einer Sekunde los");
                    })
                    .thenExecuteAfter(12, () -> h.assertTrue(opfer.distanceTo(hand) > wo[0] + 2, "und wirft: " + (opfer.distanceTo(hand) - wo[0])))
                    .thenWaitUntil(() -> h.assertTrue(hand.opfer() == opfer, "holt es sich noch einmal"))
                    .thenExecute(() -> {
                        hand.invulnerableTime = 0;
                        hand.hurt(h.getLevel().damageSources().magic(), 3);
                        h.assertTrue(hand.opfer() == opfer, "ein schwacher Treffer hilft nicht");
                        hand.invulnerableTime = 0;
                        hand.hurt(h.getLevel().damageSources().magic(), Greifling.LOSLASSEN);
                        h.assertTrue(hand.opfer() == null, "ein kraeftiger schon");
                        fertig(h, p, null);
                    }).thenSucceed();
        });
    }

    // ---------------------------------------------------------------- Kettenlaterne

    @GameTest(template = TEMPLATE, batch = "hoellenwerk_f", timeoutTicks = 900)
    public static void laterneZiehtHeran(final GameTestHelper h)
    {
        final BlockPos p = halle(h);
        sobaldGeladen(h, p, R, () -> {
            final Kettenlaterne l = setze(h, FremdeEntities.KETTENLATERNE.get(), p.offset(-5, 1, 0));
            final Husk opfer = setze(h, EntityType.HUSK, p.east(5));
            opfer.goalSelector.removeAllGoals(g -> true);
            opfer.targetSelector.removeAllGoals(g -> true);
            l.targetSelector.removeAllGoals(g -> true);
            l.goalSelector.removeAllGoals(g -> true);
            final ServerPlayer s = ueberlebender(h, p.offset(-5, 0, 6));
            final double[] weit = new double[1];
            h.startSequence().thenExecuteAfter(5, () -> l.setTarget(opfer))
                    .thenWaitUntil(() -> h.assertTrue(l.gefangen() == opfer, "faengt es"))
                    .thenExecute(() -> weit[0] = opfer.distanceTo(l))
                    .thenExecuteAfter(40, () -> {
                        h.assertTrue(opfer.distanceTo(l) < weit[0] - 2, "zieht es heran: " + weit[0] + " -> " + opfer.distanceTo(l));
                        l.hurt(h.getLevel().damageSources().magic(), 1);
                        h.assertTrue(l.gefangen() == null && l.taumelt(), "ein Treffer sprengt die Kette");
                        // Eine Wand dazwischen: keine Kette
                        opfer.setPos(p.getX() + 6.5, p.getY(), p.getZ() + 0.5);
                        for (int z = -R + 1; z < R; z++)
                        {
                            for (int y = 0; y < HOCH; y++)
                            {
                                h.getLevel().setBlock(p.offset(3, y, z), Blocks.STONE.defaultBlockState(), 2);
                            }
                        }
                    })
                    .thenExecuteFor(Kettenlaterne.PAUSE + 40, () -> h.assertTrue(l.gefangen() == null, "um die Ecke findet sie kein Ziel"))
                    .thenExecute(() -> {
                        s.setHealth(5);
                        l.invulnerableTime = 0;
                        l.hurt(h.getLevel().damageSources().playerAttack(s), 500);
                        h.assertTrue(l.isDeadOrDying() && s.getHealth() >= 5 + Kettenlaterne.DANK - 0.01, "die Seele dankt: " + s.getHealth());
                        fertig(h, p, s);
                    }).thenSucceed();
        });
    }

    // ---------------------------------------------------------------- Scherbenkern

    @GameTest(template = TEMPLATE, batch = "hoellenwerk_g", timeoutTicks = 900)
    public static void kernTraegtSechsSchilde(final GameTestHelper h)
    {
        final BlockPos p = halle(h);
        sobaldGeladen(h, p, R, () -> {
            final Scherbenkern k = setze(h, FremdeEntities.SCHERBENKERN.get(), p.offset(-4, 1, 0));
            ohneKrit(k);
            k.targetSelector.removeAllGoals(g -> true);
            final Husk opfer = setze(h, EntityType.HUSK, p.east(1));
            opfer.goalSelector.removeAllGoals(g -> true);
            opfer.targetSelector.removeAllGoals(g -> true);
            opfer.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200);
            opfer.setHealth(200);
            h.startSequence().thenExecuteAfter(5, () -> k.setTarget(opfer))
                    .thenWaitUntil(() -> h.assertTrue(opfer.getHealth() < 195, "birst neben seinem Ziel"))
                    .thenExecute(() -> {
                        opfer.discard();
                        for (int i = Scherbenkern.ALLE; i > 0; i--)
                        {
                            h.assertTrue(k.platten() == i, "noch " + i + " Platten: " + k.platten());
                            k.invulnerableTime = 0;
                            k.hurt(h.getLevel().damageSources().magic(), 50);
                        }
                        h.assertTrue(k.platten() == 0 && k.getHealth() >= k.getMaxHealth() - Scherbenkern.ALLE, "sechs harte Treffer kosten nur Platten: " + k.getHealth());
                        final float vorher = k.getHealth();
                        k.invulnerableTime = 0;
                        k.hurt(h.getLevel().damageSources().magic(), 20);
                        h.assertTrue(Math.abs(vorher - k.getHealth() - 20) < 0.01, "der freie Kern nimmt vollen Schaden");
                    })
                    .thenExecuteAfter(Scherbenkern.OFFEN + 2, () -> {
                        h.assertTrue(k.platten() == Scherbenkern.ALLE, "sammelt alle wieder ein");
                        fertig(h, p, null);
                    }).thenSucceed();
        });
    }

    // ---------------------------------------------------------------- Gegenstaende

    @GameTest(template = TEMPLATE, batch = "hoellenwerk_h", timeoutTicks = 600)
    public static void hoellenwerkGegenstaende(final GameTestHelper h)
    {
        final BlockPos p = halle(h);
        sobaldGeladen(h, p, R, () -> {
            final ServerPlayer s = ueberlebender(h, p);
            final Pig nah = setze(h, EntityType.PIG, p.east(2));
            nah.goalSelector.removeAllGoals(g -> true);
            final Pig fern = setze(h, EntityType.PIG, p.west(8));
            fern.goalSelector.removeAllGoals(g -> true);
            final double[] x = {nah.getX(), fern.getX()};
            final BlockPos ofen = p.offset(0, 0, 4);
            h.startSequence().thenExecuteAfter(65, () -> {
                        s.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Ausruestung.HANDBLASEBALG.get()));
                        s.lookAt(EntityAnchorArgument.Anchor.EYES, nah.position().add(0, 0.5, 0));
                        s.getMainHandItem().use(h.getLevel(), s, InteractionHand.MAIN_HAND);
                        h.assertTrue(s.getMainHandItem().getDamageValue() == 1 && s.getCooldowns().isOnCooldown(Ausruestung.HANDBLASEBALG.get()), "Blasebalg benutzt");
                        s.lookAt(EntityAnchorArgument.Anchor.EYES, fern.position().add(0, 0.5, 0));
                        h.assertTrue(Kettenhaken.wirf(h.getLevel(), s) == fern, "Haken fasst das Schwein");
                        h.getLevel().setBlock(ofen, Blocks.FURNACE.defaultBlockState(), 3);
                        final FurnaceBlockEntity o = (FurnaceBlockEntity) h.getLevel().getBlockEntity(ofen);
                        o.setItem(0, new ItemStack(Items.RAW_IRON, 8));
                        o.setItem(1, new ItemStack(Items.COAL, 4));
                    })
                    .thenExecuteAfter(20, () -> {
                        h.assertTrue(nah.getX() > x[0] + 1.5, "weggepustet: " + (nah.getX() - x[0]));
                        h.assertTrue(fern.getX() > x[1] + 2.5, "herangezogen: " + (fern.getX() - x[1]));
                        // Fuenf Stoesse zu 60 Ticks: ein Barren braucht 200
                        for (int i = 0; i < 4; i++)
                        {
                            s.getMainHandItem().useOn(new UseOnContext(s, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(ofen), net.minecraft.core.Direction.NORTH, ofen, false)));
                        }
                        h.assertTrue(((FurnaceBlockEntity) h.getLevel().getBlockEntity(ofen)).getItem(2).getCount() >= 1 && s.getMainHandItem().getDamageValue() == 5, "facht den Ofen an");
                        // Talismane in der Nebenhand
                        final double arm = s.getAttributeValue(Attributes.BLOCK_INTERACTION_RANGE);
                        s.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Ausruestung.STEINGRIFF.get()));
                        Hoellentalismane.wirke(s);
                        h.assertTrue(Math.abs(s.getAttributeValue(Attributes.BLOCK_INTERACTION_RANGE) - arm - Hoellentalismane.STEINGRIFF_WEIT) < 0.01, "laengerer Arm");
                        s.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Ausruestung.RADSPORN.get()));
                        final double tempo = s.getAttributeValue(Attributes.MOVEMENT_SPEED);
                        s.setSprinting(true);
                        final double rennt = s.getAttributeValue(Attributes.MOVEMENT_SPEED);
                        for (int i = 0; i < Hoellentalismane.ANLAUF; i++)
                        {
                            Hoellentalismane.wirke(s);
                        }
                        h.assertTrue(Math.abs(s.getAttributeValue(Attributes.BLOCK_INTERACTION_RANGE) - arm) < 0.01, "ohne Steingriff wieder normal");
                        h.assertTrue(Math.abs(s.getAttributeValue(Attributes.MOVEMENT_SPEED) - rennt * (1 + Hoellentalismane.RADSPORN_TEMPO)) < 0.002, "Radsporn voll");
                        s.setSprinting(false);
                        Hoellentalismane.wirke(s);
                        h.assertTrue(Math.abs(s.getAttributeValue(Attributes.MOVEMENT_SPEED) - tempo) < 0.001, "steht man, ist es vorbei");
                        // Scherbenkranz: der erste Schlag halb, der zweite ganz
                        s.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Ausruestung.SCHERBENKRANZ.get()));
                        final Husk feind = setze(h, EntityType.HUSK, p.offset(0, 0, -8));
                        feind.setNoAi(true);
                        ohneKrit(feind);
                        s.setHealth(20);
                        s.invulnerableTime = 0;
                        s.hurt(h.getLevel().damageSources().indirectMagic(feind, feind), 8);
                        final float halb = 20 - s.getHealth();
                        s.setHealth(20);
                        s.invulnerableTime = 0;
                        s.hurt(h.getLevel().damageSources().indirectMagic(feind, feind), 8);
                        h.assertTrue(halb > 0 && Math.abs((20 - s.getHealth()) - halb * 2) < 0.1, "halbiert einen Schlag: " + halb + ", danach " + (20 - s.getHealth()));
                        // Launenmaske
                        s.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Ausruestung.LAUNENMASKE.get()));
                        s.removeAllEffects();
                        s.setHealth(10);
                        Hoellentalismane.wirke(s);
                        h.assertTrue(!s.hasEffect(MobEffects.REGENERATION), "bei halbem Leben schweigt sie");
                        s.setHealth(4);
                        Hoellentalismane.wirke(s);
                        h.assertTrue(s.hasEffect(MobEffects.REGENERATION) && s.getCooldowns().isOnCooldown(Ausruestung.LAUNENMASKE.get()), "weint, wenn es knapp wird");
                        fertig(h, p, s);
                    }).thenSucceed();
        });
    }

    // ---------------------------------------------------------------- Heimat

    @GameTest(template = TEMPLATE, batch = "nether_welt")
    public static void heimatDesHoellenwerks(final GameTestHelper h)
    {
        h.assertTrue(NetherTiereTests.arten(h, 1, Biomes.NETHER_WASTES).contains("glutbalg"), "Glutbalg ab Ring 1");
        h.assertTrue(NetherTiereTests.arten(h, 2, Biomes.NETHER_WASTES).contains("flammenrad") && !NetherTiereTests.arten(h, 1, Biomes.NETHER_WASTES).contains("flammenrad"), "Flammenrad ab Ring 2");
        h.assertTrue(NetherTiereTests.arten(h, 2, Biomes.WARPED_FOREST).contains("dreigesicht") && !NetherTiereTests.arten(h, 2, Biomes.BASALT_DELTAS).contains("dreigesicht"), "Dreigesicht im Wirrwald");
        h.assertTrue(NetherTiereTests.arten(h, 3, Biomes.CRIMSON_FOREST).contains("greifling"), "Greifling im Karmesinwald");
        h.assertTrue(NetherTiereTests.arten(h, 3, Biomes.SOUL_SAND_VALLEY).contains("kettenlaterne"), "Kettenlaterne im Seelensandtal");
        h.assertTrue(NetherTiereTests.arten(h, 4, Biomes.BASALT_DELTAS).contains("scherbenkern") && !NetherTiereTests.arten(h, 3, Biomes.BASALT_DELTAS).contains("scherbenkern"), "Scherbenkern ab Ring 4");
        for (final String n : List.of("glutbalg", "flammenrad", "dreigesicht", "greifling", "kettenlaterne", "scherbenkern"))
        {
            final WesenDefinition def = WesenRegister.get(Fremde.id(n));
            h.assertTrue(def.daten().herkunft().isEmpty() && def.daten().familie().equals(Fremde.id("hoellenwerk")), n + " stammt von keinem Tier ab");
        }
        h.succeed();
    }
}
