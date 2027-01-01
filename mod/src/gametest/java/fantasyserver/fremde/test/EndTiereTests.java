package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.Blinkhase;
import fantasyserver.fremde.entity.Chorusbock;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Leerenqualle;
import fantasyserver.fremde.entity.Steinsetzer;
import fantasyserver.fremde.entity.Versatzwolf;
import fantasyserver.fremde.inhalt.FremdeItems;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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

/** Welle 10c: die fuenf Arten aus Ring 1 und 2 des Ends (docs/fremde/19-welle10c-end.md). */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public final class EndTiereTests
{
    private static final String TEMPLATE = "leer";
    private static final int R = 14;
    private static final int HOCH = 7;

    private EndTiereTests()
    {
    }

    private static BlockPos insel(final GameTestHelper h)
    {
        return plattform(h, 20, Blocks.END_STONE, R, HOCH, false);
    }

    private static <T extends PathfinderMob> T ruhig(final T m)
    {
        m.goalSelector.removeAllGoals(g -> g instanceof RandomStrollGoal);
        return m;
    }

    private static Pig schwein(final GameTestHelper h, final Vec3 wo)
    {
        final Pig s = setze(h, EntityType.PIG, BlockPos.containing(wo));
        s.goalSelector.removeAllGoals(g -> true);
        s.moveTo(wo.x, wo.y, wo.z);
        return s;
    }

    // ---------------------------------------------------------------- Blinkhase

    @GameTest(template = TEMPLATE, batch = "end_hase", timeoutTicks = 600)
    public static void haseBlinktFort(final GameTestHelper h)
    {
        final BlockPos p = insel(h);
        sobaldGeladen(h, p, R, () -> {
            final Blinkhase hase = ruhig(setze(h, FremdeEntities.BLINKHASE.get(), p));
            final ServerPlayer s = ueberlebender(h, p.east(R - 1));
            s.moveTo(p.getX() + 12.5, p.getY(), p.getZ() + 0.5);
            final Vec3[] da = new Vec3[2];
            h.startSequence().thenExecuteAfter(5, () -> {
                da[0] = hase.position();
                s.setShiftKeyDown(true);
                s.moveTo(hase.getX() + 2, p.getY(), hase.getZ());
            }).thenExecuteAfter(20, () -> {
                h.assertTrue(hase.position().distanceTo(da[0]) < 1, "wer schleicht, darf heran");
                s.setShiftKeyDown(false);
            }).thenExecuteAfter(16, () -> {
                final double weit = hase.position().distanceTo(da[0]);
                h.assertTrue(weit > 3.5 && weit < 17, "fort: " + weit);
                h.assertTrue(hase.nachbildOrt().distanceTo(da[0]) < 1, "das Nachbild steht an der alten Stelle");
                h.assertTrue(!h.getLevel().getBlockState(hase.blockPosition().below()).isAir(), "auf festem Boden");
                weg(h, s);
                da[1] = hase.position();
            }).thenExecuteAfter(60, () -> hase.teleportTo(p.getX() + R + 4.5, p.getY() + 1, p.getZ() + 0.5))
                    .thenWaitUntil(() -> h.assertTrue(hase.isAlive() && hase.onGround() && Math.abs(hase.getY() - p.getY()) < 0.5 && hase.getX() < p.getX() + R + 1, "faellt er von der Insel, blinkt er zurueck"))
                    .thenExecute(() -> {
                        hase.discard();
                        abbauen(h, p, R, HOCH);
                    }).thenSucceed();
        });
    }

    // ---------------------------------------------------------------- Chorusbock

    @GameTest(template = TEMPLATE, batch = "end_bock", timeoutTicks = 800)
    public static void bockSchicktFort(final GameTestHelper h)
    {
        final BlockPos p = insel(h);
        sobaldGeladen(h, p, R, () -> {
            final Chorusbock a = ruhig(setze(h, FremdeEntities.CHORUSBOCK.get(), p));
            final Chorusbock b = ruhig(setze(h, FremdeEntities.CHORUSBOCK.get(), p.south(3)));
            final ServerPlayer s = ueberlebender(h, p.east(R - 1));
            s.setShiftKeyDown(true);
            s.moveTo(p.getX() + 2.5, p.getY(), p.getZ() + 0.5);
            final Vec3[] da = new Vec3[3];
            h.startSequence().thenExecuteAfter(20, () -> {
                h.assertTrue(s.position().distanceTo(Vec3.atBottomCenterOf(p.east(2))) < 1, "wer schleicht, wird geduldet");
                h.assertTrue(a.isShearable(s, ItemStack.EMPTY, h.getLevel(), p) && a.onSheared(s, ItemStack.EMPTY, h.getLevel(), p).getFirst().is(FremdeItems.CHORUSKNOSPE.get()) && a.geschoren()
                        && !a.isShearable(s, ItemStack.EMPTY, h.getLevel(), p), "einmal ernten");
                da[0] = s.position();
                s.setShiftKeyDown(false);
            }).thenExecuteAfter(20, () -> {
                h.assertTrue(s.position().distanceTo(da[0]) > 5, "fortgeschickt: " + s.position().distanceTo(da[0]));
                h.assertTrue(!h.getLevel().getBlockState(s.blockPosition().below()).isAir() && s.getHealth() == s.getMaxHealth(), "auf festen Boden, unverletzt");
                h.assertTrue(!a.geht() && !b.geht(), "beim ersten Mal bleibt die Herde");
                da[1] = a.position();
                da[2] = b.position();
                s.setShiftKeyDown(true);
            }).thenExecuteAfter(30, () -> {
                s.moveTo(a.getX() + 2, p.getY(), a.getZ());
                s.setShiftKeyDown(false);
            }).thenExecuteAfter(30, () -> {
                h.assertTrue(a.position().distanceTo(da[1]) > 6 && b.position().distanceTo(da[2]) > 6, "beim zweiten Mal geht die ganze Herde: " + a.position().distanceTo(da[1]) + ", "
                        + b.position().distanceTo(da[2]));
                weg(h, s);
                a.discard();
                b.discard();
                abbauen(h, p, R, HOCH);
            }).thenSucceed();
        });
    }

    // ---------------------------------------------------------------- Leerenqualle

    @GameTest(template = TEMPLATE, batch = "end_qualle", timeoutTicks = 600)
    public static void qualleFedertUndTraegt(final GameTestHelper h)
    {
        final BlockPos p = h.absolutePos(new BlockPos(1, 30, 1));
        sobaldGeladen(h, p, R, () -> {
            final Leerenqualle q = setze(h, FremdeEntities.LEERENQUALLE.get(), p);
            final Pig[] s = new Pig[1];
            final double[] merke = {0, 0};
            h.startSequence().thenExecuteAfter(5, () -> {
                q.setzeKurs(0);
                s[0] = schwein(h, q.position().add(0, 11, 0));
            }).thenWaitUntil(() -> h.assertTrue(s[0].getDeltaMovement().y > 0.5, "sie wirft es wieder hoch")).thenExecute(() -> {
                h.assertTrue(s[0].getHealth() == s[0].getMaxHealth(), "ohne Fallschaden");
                merke[0] = s[0].getY();
            }).thenExecuteAfter(12, () -> h.assertTrue(s[0].getY() > merke[0] + 3, "mehrere Bloecke hoch: " + (s[0].getY() - merke[0]))).thenExecute(() -> {
                // Ohne Sturz bleibt es liegen und faehrt mit
                s[0].resetFallDistance();
                s[0].setDeltaMovement(Vec3.ZERO);
                s[0].moveTo(q.getX(), q.getBoundingBox().maxY + 0.05, q.getZ());
                merke[1] = q.getZ();
            }).thenExecuteAfter(100, () -> {
                h.assertTrue(Math.abs(q.getZ() - merke[1]) > 1.5, "sie treibt: " + (q.getZ() - merke[1]));
                h.assertTrue(q.traegt(s[0]) && q.lasten().contains(s[0]), "und nimmt es mit: " + s[0].position().subtract(q.position()));
                s[0].discard();
                q.discard();
            }).thenSucceed();
        });
    }

    /** Mit einem Spieler darauf steigt sie vor einer Insel bis an die Kante (die Testinsel hat einen Rand von einem Block) und haelt dort. */
    @GameTest(template = TEMPLATE, batch = "end_qualle_b", timeoutTicks = 700)
    public static void qualleBringtZurInsel(final GameTestHelper h)
    {
        final BlockPos p = insel(h);
        sobaldGeladen(h, p, R + 10, () -> {
            final Leerenqualle q = setze(h, FremdeEntities.LEERENQUALLE.get(), p.offset(R + 9, -5, 0));
            final ServerPlayer s = ueberlebender(h, p.east(R - 1));
            final Runnable steh = () -> {
                s.moveTo(q.getX(), q.getBoundingBox().maxY, q.getZ(), 90, 0);
                s.setOnGround(true);
            };
            q.setzeKurs(90);
            steh.run();
            h.onEachTick(() -> {
                if (q.isAlive() && !s.isRemoved())
                {
                    steh.run();
                }
            });
            h.startSequence().thenWaitUntil(() -> h.assertTrue(Math.abs(q.oben() - p.getY()) < 1.2 && q.getX() - q.getBbWidth() / 2 < p.getX() + R + 1.9,
                    "an der Kante: " + q.position().subtract(Vec3.atLowerCornerOf(p)))).thenExecuteAfter(40, () -> {
                h.assertTrue(q.getX() > p.getX() + R && Math.abs(q.oben() - p.getY()) < 1.2, "haelt dort: " + q.position().subtract(Vec3.atLowerCornerOf(p)));
                weg(h, s);
                q.discard();
                abbauen(h, p, R, HOCH);
            }).thenSucceed();
        });
    }

    // ---------------------------------------------------------------- Steinsetzer

    @GameTest(template = TEMPLATE, batch = "end_setzer", timeoutTicks = 1400)
    public static void setzerBautUndEsFaelltUm(final GameTestHelper h)
    {
        final BlockPos p = insel(h);
        sobaldGeladen(h, p, R, () -> {
            final Steinsetzer s = ruhig(setze(h, FremdeEntities.STEINSETZER.get(), p));
            final BlockPos[] turm = new BlockPos[1];
            h.startSequence().thenWaitUntil(() -> h.assertTrue(s.hoehe() == Steinsetzer.TURM, "sechs Steine hoch: " + s.hoehe())).thenExecute(() -> {
                h.assertTrue(s.tickCount < 800, "er geht zuegig zum Bauplatz: " + s.tickCount);
                turm[0] = s.stapel().orElseThrow();
                h.assertTrue(h.getLevel().getBlockState(turm[0]).isAir(), "ohne einen Block zu setzen");
            }).thenWaitUntil(() -> h.assertTrue(s.hoehe() == 0 && s.stapel().isEmpty(), "dann faellt alles um")).thenExecute(() -> {
                s.beginne(p.east(3));
                s.lege();
                s.lege();
                h.assertTrue(s.hoehe() == 2, "zwei Steine");
                starr(h, EntityType.PIG, p.east(3));
            }).thenExecuteAfter(10, () -> {
                h.assertTrue(s.hoehe() == 0, "wer durch den Turm laeuft, wirft ihn um");
                h.getLevel().getEntitiesOfClass(Pig.class, new AABB(p).inflate(R)).forEach(Pig::discard);
                s.discard();
                abbauen(h, p, R, HOCH);
            }).thenSucceed();
        });
    }

    @GameTest(template = TEMPLATE, batch = "end_setzer_b", timeoutTicks = 900)
    public static void setzerDanktFuerZiegel(final GameTestHelper h)
    {
        final BlockPos p = insel(h);
        sobaldGeladen(h, p, R, () -> {
            final Steinsetzer s = ruhig(setze(h, FremdeEntities.STEINSETZER.get(), p));
            final ServerPlayer wer = ueberlebender(h, p.east(R - 1));
            wer.moveTo(p.getX() + 2.5, p.getY(), p.getZ() + 0.5);
            wer.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.END_STONE_BRICKS, 2));
            final AABB um = new AABB(p).inflate(R, 4, R);
            final ItemEntity[] liegt = new ItemEntity[1];
            h.startSequence().thenExecuteAfter(5, () -> {
                h.assertTrue(wer.interactOn(s, InteractionHand.MAIN_HAND).consumesAction() && s.ziegel() == 1 && wer.getMainHandItem().getCount() == 1, "nimmt einen Ziegel: " + s.ziegel());
                liegt[0] = new ItemEntity(h.getLevel(), p.getX() - 3.5, p.getY() + 0.2, p.getZ() + 0.5, new ItemStack(Items.END_STONE_BRICKS, 5), 0, 0, 0);
                h.getLevel().addFreshEntity(liegt[0]);
            }).thenWaitUntil(() -> h.assertTrue(s.ziegel() == Steinsetzer.ZIEGEL_NOETIG, "hebt die hingelegten auf: " + s.ziegel())).thenExecute(() -> {
                h.assertTrue(liegt[0].getItem().getCount() == 2, "nur so viele, wie er braucht: " + liegt[0].getItem());
                h.assertTrue(s.fertig() && s.hoehe() == Steinsetzer.TURM && s.zufrieden(), "der Turm steht");
                liegt[0].discard();
            }).thenWaitUntil(() -> h.assertTrue(!h.getLevel().getEntitiesOfClass(ItemEntity.class, um).isEmpty(), "ein Geschenk")).thenExecute(() -> {
                h.assertTrue(s.nimm(4) == 0, "danach will er einen Tag lang nichts");
                final java.util.Set<String> gesehen = new java.util.TreeSet<>();
                for (int i = 0; i < 200; i++)
                {
                    final List<ItemStack> g = s.geschenk(h.getLevel());
                    h.assertTrue(g.size() == 1, "immer genau ein Geschenk");
                    gesehen.add(g.getFirst().getItem().toString());
                }
                h.assertTrue(gesehen.contains("fremde:altes_lot") && gesehen.size() > 6, "Auswahl: " + gesehen);
                h.getLevel().getEntitiesOfClass(ItemEntity.class, um).forEach(ItemEntity::discard);
                weg(h, wer);
                s.discard();
                abbauen(h, p, R, HOCH);
            }).thenSucceed();
        });
    }

    @GameTest(template = TEMPLATE, batch = "end_setzer_c", timeoutTicks = 500)
    public static void setzerWehrtSich(final GameTestHelper h)
    {
        final BlockPos p = insel(h);
        sobaldGeladen(h, p, R, () -> {
            final Steinsetzer s = ruhig(setze(h, FremdeEntities.STEINSETZER.get(), p));
            final Husk feind = starr(h, EntityType.HUSK, p.east(3));
            h.startSequence().thenExecuteAfter(40, () -> {
                h.assertTrue(feind.getHealth() == feind.getMaxHealth() && s.getTarget() == null, "von sich aus tut er nichts");
                s.hurt(h.getLevel().damageSources().mobAttack(feind), 1);
            }).thenWaitUntil(() -> h.assertTrue(feind.getHealth() < feind.getMaxHealth(), "geschlagen schlaegt er zurueck")).thenExecute(() -> {
                feind.discard();
                s.discard();
                abbauen(h, p, R, HOCH);
            }).thenSucceed();
        });
    }

    // ---------------------------------------------------------------- Versatzwolf

    @GameTest(template = TEMPLATE, batch = "end_wolf", timeoutTicks = 900)
    public static void wolfSpringtEinzelnUndRuecktZurecht(final GameTestHelper h)
    {
        final BlockPos p = insel(h);
        sobaldGeladen(h, p, R, () -> {
            final Husk beute = starr(h, EntityType.HUSK, p);
            final List<Versatzwolf> rudel = List.of(setze(h, FremdeEntities.VERSATZWOLF.get(), p.east(8)), setze(h, FremdeEntities.VERSATZWOLF.get(), p.west(8)),
                    setze(h, FremdeEntities.VERSATZWOLF.get(), p.south(8)));
            final int[] zahl = {0, 0};
            h.onEachTick(() -> {
                final int n = (int) rudel.stream().filter(w -> w.isAlive() && w.springt()).count();
                zahl[0] = Math.max(zahl[0], n);
                zahl[1] += n;
            });
            h.startSequence().thenExecuteAfter(5, () -> rudel.forEach(w -> w.setTarget(beute)))
                    .thenWaitUntil(() -> h.assertTrue(beute.getHealth() < beute.getMaxHealth() - 8, "beissen zu: " + beute.getHealth()))
                    .thenExecute(() -> {
                        h.assertTrue(zahl[0] == 1 && zahl[1] > 0, "immer nur einer springt: " + zahl[0]);
                        final Versatzwolf w = rudel.getFirst();
                        h.assertFalse(w.stimmt(), "er steht daneben");
                        w.hurt(h.getLevel().damageSources().generic(), 1);
                        h.assertTrue(w.stimmt(), "getroffen rueckt er zurecht");
                    }).thenExecuteAfter(Versatzwolf.WAHR - 5, () -> h.assertTrue(rudel.getFirst().stimmt(), "zwei Sekunden lang"))
                    .thenExecuteAfter(10, () -> {
                        h.assertFalse(rudel.getFirst().stimmt(), "dann steht er wieder daneben");
                        rudel.forEach(Versatzwolf::discard);
                        beute.discard();
                        abbauen(h, p, R, HOCH);
                    }).thenSucceed();
        });
    }

    /** Wer hinter der Kante schwebt, den springt er nicht an. */
    @GameTest(template = TEMPLATE, batch = "end_wolf_b", timeoutTicks = 400)
    public static void wolfSpringtNichtInDieLeere(final GameTestHelper h)
    {
        final BlockPos p = insel(h);
        sobaldGeladen(h, p, R, () -> {
            final Versatzwolf w = setze(h, FremdeEntities.VERSATZWOLF.get(), p.east(R - 1));
            final Husk beute = starr(h, EntityType.HUSK, p.east(R + 3));
            final boolean[] sprang = {false};
            h.onEachTick(() -> sprang[0] |= w.springt());
            h.startSequence().thenExecuteAfter(5, () -> w.setTarget(beute)).thenExecuteAfter(140, () -> {
                h.assertTrue(!sprang[0] && w.getY() > p.getY() - 1, "bleibt auf der Insel: " + sprang[0] + " " + w.position().subtract(Vec3.atLowerCornerOf(p)));
                w.discard();
                beute.discard();
                abbauen(h, p, R, HOCH);
            }).thenSucceed();
        });
    }
}
