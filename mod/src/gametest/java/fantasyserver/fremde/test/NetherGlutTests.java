package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.ausruestung.Ausruestung;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Glutrochen;
import fantasyserver.fremde.entity.Saeulengaenger;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.spawn.Spawner;
import fantasyserver.fremde.wesen.Vorkommen;
import fantasyserver.fremde.wesen.WesenRegister;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.ohneKrit;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.setze;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.starr;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.weg;

/** Welle 10b, Schritt 1: Glutrochen und Saeulengaenger (docs/fremde/16-welle10b-nether.md, Abschnitt 2). */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NetherGlutTests
{
    private static final String TEMPLATE = "leer";
    private static final int R = 14;
    private static final int HOCH = 8;

    private NetherGlutTests()
    {
    }

    /** Kammer mit einem drei Bloecke tiefen Lavasee. Im Osten ist Ufer auf Hoehe p + 3. */
    private static BlockPos see(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.BLACKSTONE, R, HOCH, true);
        for (final BlockPos q : BlockPos.betweenClosed(p.offset(1 - R, 0, 1 - R), p.offset(R - 1, 2, R - 1)))
        {
            h.getLevel().setBlock(q, (q.getX() - p.getX() > 9 ? Blocks.BLACKSTONE : Blocks.LAVA).defaultBlockState(), 2);
        }
        return p;
    }

    /** Erst die Lava weg, sonst laeuft sie beim Abbau aus. */
    private static void leeren(final GameTestHelper h, final BlockPos p)
    {
        for (final BlockPos q : BlockPos.betweenClosed(p.offset(1 - R, 0, 1 - R), p.offset(R - 1, 3, R - 1)))
        {
            h.getLevel().setBlock(q, Blocks.AIR.defaultBlockState(), 2);
        }
        abbauen(h, p, R, HOCH);
    }

    /** Die Zusage an die Spieler: Wer auf ihm sitzt, verbrennt nicht, auch wenn der Feuerschutz endet, und er bringt einen an Land. */
    @GameTest(template = TEMPLATE, batch = "nether_glut_a", timeoutTicks = 2400)
    public static void glutrochenTraegtSicherAnsUfer(final GameTestHelper h)
    {
        final BlockPos p = see(h);
        sobaldGeladen(h, p, R, () -> {
            final Glutrochen r = setze(h, FremdeEntities.GLUTROCHEN.get(), p.offset(-4, 2, 0));
            final ServerPlayer s = ueberlebender(h, p.offset(11, 3, 0));
            final boolean[] faehrt = {false};
            h.onEachTick(() -> {
                if (faehrt[0])
                {
                    // Nur so laeuft baseTick, in dem die Lava verletzt
                    s.doTick();
                    h.assertTrue(s.getHealth() == s.getMaxHealth() && !s.isOnFire(), "verbrennt auf dem Ruecken");
                    h.assertTrue(r.isInLava(), "bleibt im See");
                }
            });
            h.startSequence().thenExecuteAfter(65, () -> {
                r.interact(s, InteractionHand.MAIN_HAND);
                h.assertFalse(s.isPassenger(), "ohne Feuerschutz laesst er niemanden auf");
                s.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 100000));
                r.interact(s, InteractionHand.MAIN_HAND);
                h.assertTrue(s.getVehicle() == r, "mit Feuerschutz steigt man auf");
                faehrt[0] = true;
            }).thenExecuteFor(200, () -> h.assertTrue(r.tickCount < 100 || s.getY() >= p.getY() + 2.88, "Fuesse ueber der Lava: " + (s.getY() - p.getY())))
                    .thenExecute(() -> {
                        s.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.MAGMA_CREAM, 2));
                        r.interact(s, InteractionHand.MAIN_HAND);
                        h.assertTrue(r.gelenkt() && s.getInventory().countItem(FremdeItems.GLUTHAUT.get()) == 1 && s.getMainHandItem().getCount() == 1, "Creme gegen Haut");
                        r.interact(s, InteractionHand.MAIN_HAND);
                        h.assertTrue(s.getInventory().countItem(FremdeItems.GLUTHAUT.get()) == 1, "die Haut waechst erst nach");
                        s.setYRot(90);
                    })
                    // Blick nach Westen: weg vom Ufer
                    .thenWaitUntil(() -> h.assertTrue(r.getX() < p.getX() - 7, "folgt dem Blick: " + (r.getX() - p.getX())))
                    .thenExecute(() -> s.removeEffect(MobEffects.FIRE_RESISTANCE))
                    .thenWaitUntil(() -> h.assertTrue(r.ufer() != null && r.ufer().subtract(r.position()).horizontalDistance() < 3, "bringt ihn ans Ufer"))
                    .thenExecute(() -> {
                        faehrt[0] = false;
                        s.stopRiding();
                        h.assertTrue(s.getX() > p.getX() + 9.5 && Math.abs(s.getY() - p.getY() - 3) < 0.01, "steht an Land: " + s.position().subtract(Vec3.atBottomCenterOf(p)));
                        weg(h, s);
                        leeren(h, p);
                        h.succeed();
                    });
        });
    }

    /** Allein: zieht umher, bleibt im See, springt heraus und wieder hinein, taucht nach einem Schlag ab. */
    @GameTest(template = TEMPLATE, batch = "nether_glut_b", timeoutTicks = 1600)
    public static void glutrochenLebtImSee(final GameTestHelper h)
    {
        final BlockPos p = see(h);
        sobaldGeladen(h, p, R, () -> {
            final BlockPos mitte = p.offset(-3, 2, 0);
            h.assertTrue(Glutrochen.see(h.getLevel(), mitte) && !Glutrochen.see(h.getLevel(), p.offset(7, 2, 0)) && !Glutrochen.see(h.getLevel(), mitte.below()), "nur mitten auf dem See");
            final var def = WesenRegister.get(Fremde.id("glutrochen"));
            for (final Spawner.Lage l : new Spawner.Lage[] {Spawner.Lage.NETHERBODEN, Spawner.Lage.LAVAUFER, Spawner.Lage.LAVASEE})
            {
                h.assertTrue(Spawner.ortPasst(def, Vorkommen.Grund.JA, l, null) == (l == Spawner.Lage.LAVASEE), "Ort " + l);
                h.assertFalse(l == Spawner.Lage.LAVASEE && Spawner.ortPasst(WesenRegister.get(Fremde.id("schlackenkroete")), Vorkommen.Grund.JA, l, null), "Kroeten nicht im See");
            }
            final Glutrochen r = (Glutrochen) Spawner.spawne(h.getLevel(), FremdeEntities.GLUTROCHEN.get(), mitte, MobSpawnType.EVENT);
            h.assertTrue(r != null, "erscheint in der Lava");
            r.setPersistenceRequired();
            final double[] weg = {0};
            final Vec3[] vor = {r.position()};
            h.startSequence().thenExecuteFor(300, () -> {
                weg[0] += r.position().subtract(vor[0]).horizontalDistance();
                vor[0] = r.position();
                h.assertTrue(r.isInLava(), "verlaesst den See");
            }).thenExecute(() -> {
                h.assertTrue(weg[0] > 20, "zieht umher: " + weg[0]);
                r.setPos(Vec3.atBottomCenterOf(mitte));
                r.springe();
            }).thenWaitUntil(() -> h.assertTrue(!r.isInLava() && r.getY() > p.getY() + 3.2, "springt heraus"))
                    .thenWaitUntil(() -> h.assertTrue(r.isInLava(), "faellt zurueck"))
                    .thenExecute(() -> {
                        r.hurt(h.getLevel().damageSources().generic(), 2);
                        h.assertTrue(r.taucht() && r.getHealth() < r.getMaxHealth(), "taucht ab");
                    })
                    .thenWaitUntil(() -> h.assertTrue(r.getY() < p.getY() + 1.6, "ist unten"))
                    .thenWaitUntil(() -> h.assertTrue(!r.taucht() && r.getY() > p.getY() + 2.3, "kommt wieder hoch"))
                    .thenExecute(() -> {
                        leeren(h, p);
                        h.succeed();
                    });
        });
    }

    /** Steht fest wie eine Saeule, erhebt sich beim dritten abgebauten Block und tut dabei niemandem etwas. */
    @GameTest(template = TEMPLATE, batch = "nether_glut_c", timeoutTicks = 1200)
    public static void saeulengaengerErhebtSich(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.BASALT, 12, HOCH, true);
        sobaldGeladen(h, p, 12, () -> {
            final ServerPlayer s = ueberlebender(h, p.east(3));
            final Saeulengaenger g = setze(h, FremdeEntities.SAEULENGAENGER.get(), p);
            g.stelleDich();
            final Vec3 ort = g.position();
            h.startSequence().thenExecuteFor(100, () -> h.assertTrue(g.steht() && g.position().equals(ort) && g.canBeCollidedWith() && !g.isPushable(), "ruehrt sich nicht"))
                    .thenExecute(() -> {
                        for (int i = 0; i < Saeulengaenger.GEDULD; i++)
                        {
                            h.assertTrue(g.steht(), "steht noch nach " + i);
                            s.gameMode.destroyBlock(p.offset(2, -1, i));
                        }
                        h.assertFalse(g.steht() || g.canBeCollidedWith(), "beim dritten Block reicht es ihm");
                    })
                    .thenWaitUntil(() -> h.assertTrue(g.position().distanceTo(ort) > 3, "geht fort"))
                    .thenExecute(() -> {
                        h.assertTrue(g.getTarget() == null && s.getHealth() == s.getMaxHealth(), "nimmt es nicht krumm");
                        weg(h, s);
                        abbauen(h, p, 12, HOCH);
                        h.succeed();
                    });
        });
    }

    /** Spitzhacke voll, Schwert halb. Geschlagen wehrt er sich, mit Ansage: Wer rechtzeitig geht, wird nicht getroffen. */
    @GameTest(template = TEMPLATE, batch = "nether_glut_d", timeoutTicks = 1200)
    public static void saeulengaengerStampft(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.BASALT, 12, HOCH, true);
        sobaldGeladen(h, p, 12, () -> {
            final ServerPlayer s = ueberlebender(h, p.east(3));
            ohneKrit(s);
            final Saeulengaenger still = starr(h, FremdeEntities.SAEULENGAENGER.get(), p.offset(-8, 0, -8));
            still.getAttribute(Attributes.ARMOR).setBaseValue(0);
            s.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
            still.hurt(h.getLevel().damageSources().playerAttack(s), 10);
            final float halb = still.getMaxHealth() - still.getHealth();
            still.invulnerableTime = 0;
            still.setHealth(still.getMaxHealth());
            s.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
            still.hurt(h.getLevel().damageSources().playerAttack(s), 10);
            final float voll = still.getMaxHealth() - still.getHealth();
            h.assertTrue(voll > 0 && Math.abs(voll - 2 * halb) < 0.01, "Spitzhacke " + voll + ", Schwert " + halb);
            still.discard();
            final Saeulengaenger g = setze(h, FremdeEntities.SAEULENGAENGER.get(), p);
            ohneKrit(g);
            g.stelleDich();
            h.startSequence().thenExecuteAfter(65, () -> g.hurt(h.getLevel().damageSources().playerAttack(s), 4))
                    .thenWaitUntil(() -> h.assertTrue(g.holtAus() && !g.steht() && g.getTarget() == s, "erhebt sich und holt aus"))
                    .thenExecute(() -> {
                        h.assertTrue(s.getHealth() == s.getMaxHealth(), "die Ansage tut noch nichts: " + s.getHealth() + "/" + s.getMaxHealth() + " durch " + s.getLastDamageSource() + ", in der Naehe "
                                + h.getLevel().getEntities(s, s.getBoundingBox().inflate(12)));
                        s.setPos(p.getX() + 9.5, p.getY(), p.getZ() + 0.5);
                    })
                    .thenWaitUntil(() -> h.assertFalse(g.holtAus(), "stampft"))
                    .thenExecute(() -> h.assertTrue(s.getHealth() == s.getMaxHealth(), "wer geht, wird nicht getroffen"))
                    .thenWaitUntil(() -> h.assertTrue(s.getHealth() < s.getMaxHealth(), "wer bleibt, schon")).thenExecute(() -> {
                        weg(h, s);
                        abbauen(h, p, 12, HOCH);
                        h.succeed();
                    });
        });
    }

    /** Glutsalbe gibt Feuerschutz und die Schuessel zurueck. Das Saeulenherz haelt nur, wer schleicht. */
    @GameTest(template = TEMPLATE, batch = "nether_glut_e")
    public static void salbeUndSaeulenherz(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.STONE, 5, 4, true);
        sobaldGeladen(h, p, 5, () -> {
            final ServerPlayer s = ueberlebender(h, p);
            final ItemStack rest = Ausruestung.GLUTSALBE.get().finishUsingItem(new ItemStack(Ausruestung.GLUTSALBE.get()), h.getLevel(), s);
            h.assertTrue(rest.is(Items.BOWL) && Glutrochen.feuerfest(s, Glutrochen.FEUERSCHUTZ_REST), "Feuerschutz und Schuessel: " + rest);
            s.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Ausruestung.SAEULENHERZ.get()));
            s.setOnGround(true);
            s.setDeltaMovement(Vec3.ZERO);
            s.setShiftKeyDown(true);
            s.knockback(1, 1, 0);
            h.assertTrue(s.getDeltaMovement().equals(Vec3.ZERO), "schleichend steht er fest");
            s.setShiftKeyDown(false);
            s.knockback(1, 1, 0);
            h.assertFalse(s.getDeltaMovement().equals(Vec3.ZERO), "sonst nicht");
            weg(h, s);
            abbauen(h, p, 5, 4);
            h.succeed();
        });
    }
}
