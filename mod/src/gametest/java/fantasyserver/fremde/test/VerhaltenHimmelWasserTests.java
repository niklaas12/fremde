package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.Flugsteuerung;
import fantasyserver.fremde.entity.Flusskiesler;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Gezeitenschlinge;
import fantasyserver.fremde.entity.Grundrochen;
import fantasyserver.fremde.entity.Hoehlenaal;
import fantasyserver.fremde.entity.Menschenfischlein;
import fantasyserver.fremde.entity.Riffschlinger;
import fantasyserver.fremde.entity.Sternenrochen;
import fantasyserver.fremde.entity.Sturmfalke;
import fantasyserver.fremde.entity.Uferschlinger;
import fantasyserver.fremde.entity.Windreisser;
import fantasyserver.fremde.flug.Flugbann;
import fantasyserver.fremde.inhalt.FremdeEffekte;
import fantasyserver.fremde.inhalt.FremdeItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.setze;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.starr;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.weg;

/**
 * Verhalten der Wesen in Himmel und Wasser: Jagd und Auftrieb der Schwimmer, Tauchen am Grund, Sturmfalke ohne Nest und unter Dach,
 * Flugsteuerung am Hang, sanftes Sinken im Flugbann. Die Tests liegen uebereinander, jeder braucht seine Hoehe allein.
 */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class VerhaltenHimmelWasserTests
{
    private static final String TEMPLATE = "leer";
    private static final String BATCH = "verhalten_himmelwasser";

    /** Becken aus Wasser mit Steinrand, zwei Bloecke Luft darueber, auf Wunsch rundum geschlossen. Gesamthoehe {@code tiefe + 3}. */
    private static BlockPos becken(final GameTestHelper h, final int hoehe, final int r, final int tiefe, final boolean zu)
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
                    final Block b = dy < tiefe ? (rand ? Blocks.STONE : Blocks.WATER) : zu && (rand || dy == tiefe + 2) ? Blocks.STONE : Blocks.AIR;
                    h.getLevel().setBlock(p.offset(dx, dy, dz), b.defaultBlockState(), 3);
                }
            }
        }
        return p;
    }

    /** Der Testspieler tickt nicht von selbst: Ohne das gilt er nie als im Wasser. */
    private static void ticken(final GameTestHelper h, final ServerPlayer s)
    {
        h.onEachTick(() -> {
            if (!s.isRemoved())
            {
                s.baseTick();
            }
        });
    }

    // ---------------------------------------------------------------- Wasser

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 500)
    public static void uferschlingerSchwimmtZurBeute(final GameTestHelper h)
    {
        final BlockPos p = becken(h, 20, 5, 3, true);
        sobaldGeladen(h, p, 8, () -> {
            final ServerPlayer s = ueberlebender(h, p.east(4).above());
            ticken(h, s);
            final Uferschlinger[] aal = new Uferschlinger[1];
            h.startSequence().thenWaitUntil(() -> h.assertTrue(s.isInWater(), "noch nicht im Wasser")).thenExecute(() -> {
                aal[0] = setze(h, FremdeEntities.UFERSCHLINGER.get(), p.west(4).above());
                aal[0].setTarget(s);
            }).thenWaitUntil(() -> h.assertTrue(s.getLastHurtByMob() == aal[0], "noch nicht gebissen, Abstand " + aal[0].distanceTo(s))).thenExecute(() -> {
                weg(h, s);
                abbauen(h, p, 6, 6);
            }).thenSucceed();
        });
    }

    /** Zwischen zwei Bissen liegen zwei Sekunden: Zeit, an Land zu kommen. */
    @GameTest(template = TEMPLATE, batch = "verhalten_himmelwasser_biss", timeoutTicks = 900)
    public static void uferschlingerBeisstAlleZweiSekunden(final GameTestHelper h)
    {
        final BlockPos p = becken(h, 20, 5, 3, true);
        sobaldGeladen(h, p, 8, () -> {
            final ServerPlayer s = ueberlebender(h, p.east(4).above());
            s.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 1200, 4));
            ticken(h, s);
            final Uferschlinger aal = setze(h, FremdeEntities.UFERSCHLINGER.get(), p.west(4).above());
            final List<Long> bisse = new ArrayList<>();
            final int[] zuletzt = {-1};
            h.onEachTick(() -> {
                if (s.isInWater() && aal.isAlive() && aal.getTarget() == null)
                {
                    aal.setTarget(s);
                }
                if (s.getLastHurtByMob() == aal && s.getLastHurtByMobTimestamp() != zuletzt[0])
                {
                    zuletzt[0] = s.getLastHurtByMobTimestamp();
                    bisse.add(h.getLevel().getGameTime());
                }
            });
            h.startSequence().thenWaitUntil(() -> h.assertTrue(bisse.size() >= 4, "erst " + bisse.size() + " Bisse")).thenExecute(() -> {
                aal.discard();
                weg(h, s);
                abbauen(h, p, 6, 6);
                for (int i = 1; i < bisse.size(); i++)
                {
                    h.assertTrue(bisse.get(i) - bisse.get(i - 1) >= 40, "Biss " + i + " schon nach " + (bisse.get(i) - bisse.get(i - 1)) + " Ticks");
                }
            }).thenSucceed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 500)
    public static void gezeitenschlingeSchwimmtZurBeute(final GameTestHelper h)
    {
        final BlockPos p = becken(h, 44, 5, 6, true);
        sobaldGeladen(h, p, 8, () -> {
            final ServerPlayer s = ueberlebender(h, p.east(4).above(3));
            ticken(h, s);
            final Gezeitenschlinge[] schlinge = new Gezeitenschlinge[1];
            h.startSequence().thenWaitUntil(() -> h.assertTrue(s.isInWater(), "noch nicht im Wasser")).thenExecute(() -> {
                schlinge[0] = setze(h, FremdeEntities.GEZEITENSCHLINGE.get(), p.west(3).above(2));
                schlinge[0].setTarget(s);
            }).thenWaitUntil(() -> h.assertTrue(schlinge[0].haelt(s), "noch nicht gepackt, Abstand " + schlinge[0].distanceTo(s))).thenExecute(() -> {
                weg(h, s);
                abbauen(h, p, 6, 9);
            }).thenSucceed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 500)
    public static void werAnLandGehtIstSicher(final GameTestHelper h)
    {
        final BlockPos p = becken(h, 64, 4, 3, false);
        sobaldGeladen(h, p, 8, () -> {
            final ServerPlayer s = ueberlebender(h, p.east(3).above());
            ticken(h, s);
            final Uferschlinger aal = setze(h, FremdeEntities.UFERSCHLINGER.get(), p.west(3).above());
            h.startSequence().thenWaitUntil(() -> h.assertTrue(aal.getTarget() == s, "jagt noch nicht"))
                    // Getroffen merkt er sich den Angreifer: Die Vergeltung setzte ihn nach setTarget(null) gleich wieder als Ziel
                    .thenExecute(() -> aal.hurt(h.getLevel().damageSources().playerAttack(s), 1f)).thenIdle(5)
                    .thenExecute(() -> s.moveTo(p.getX() + 5.5, p.getY() + 3, p.getZ() + 0.5)).thenIdle(6)
                    .thenExecuteFor(20, () -> h.assertTrue(aal.getTarget() == null
                            && aal.targetSelector.getAvailableGoals().stream().noneMatch(WrappedGoal::isRunning), "vergisst, wer an Land ist"))
                    .thenExecute(() -> {
                        weg(h, s);
                        abbauen(h, p, 5, 7);
                    }).thenSucceed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 300)
    public static void hoehlenaalSpuertSchwimmendeSpieler(final GameTestHelper h)
    {
        final BlockPos p = becken(h, 84, 2, 3, true);
        final ServerPlayer s = ueberlebender(h, p);
        ticken(h, s);
        h.startSequence().thenWaitUntil(() -> h.assertTrue(s.isInWater(), "noch nicht im Wasser")).thenExecute(() -> {
            s.setDeltaMovement(Vec3.ZERO);
            s.setKnownMovement(Vec3.ZERO);
            h.assertFalse(Hoehlenaal.spuerbar(s), "wer stillhaelt, bleibt unbemerkt");
            // So meldet der Server das Schwimmen eines Spielers: getDeltaMovement bleibt dabei 0
            s.setKnownMovement(new Vec3(0.12, 0, 0));
            h.assertTrue(Hoehlenaal.spuerbar(s), "wer schwimmt, wird gespuert");
            s.setShiftKeyDown(true);
            h.assertFalse(Hoehlenaal.spuerbar(s), "wer schleicht, bleibt unbemerkt");
            weg(h, s);
            abbauen(h, p, 3, 6);
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 400)
    public static void riffschlingerBleibtAnSeinemPlatz(final GameTestHelper h)
    {
        final BlockPos p = becken(h, 104, 2, 5, true);
        sobaldGeladen(h, p, 6, () -> {
            final Riffschlinger riff = setze(h, FremdeEntities.RIFFSCHLINGER.get(), p);
            h.startSequence().thenIdle(5).thenExecuteFor(100, () -> h.assertTrue(riff.getY() < p.getY() + 0.6,
                    "treibt nach oben: " + (riff.getY() - p.getY()))).thenExecute(() -> abbauen(h, p, 3, 8)).thenSucceed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 900)
    public static void grundrochenBleibtAmGrund(final GameTestHelper h)
    {
        final BlockPos p = becken(h, 130, 4, 8, true);
        sobaldGeladen(h, p, 8, () -> {
            final Grundrochen r = setze(h, FremdeEntities.GRUNDROCHEN.get(), p.above(6));
            final int[] amGrund = {0};
            h.onEachTick(() -> amGrund[0] = r.getY() < p.getY() + 0.6 ? amGrund[0] + 1 : 0);
            h.startSequence().thenWaitUntil(() -> h.assertTrue(amGrund[0] >= 60, "nicht am Grund: " + (r.getY() - p.getY())))
                    .thenExecute(() -> abbauen(h, p, 5, 11)).thenSucceed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 600)
    public static void menschenfischleinSinktAufDenGrund(final GameTestHelper h)
    {
        final BlockPos p = becken(h, 154, 2, 5, true);
        sobaldGeladen(h, p, 6, () -> {
            final Menschenfischlein f = setze(h, FremdeEntities.MENSCHENFISCHLEIN.get(), p.above(3));
            h.startSequence().thenWaitUntil(() -> h.assertTrue(f.isInWater() && f.getY() < p.getY() + 0.5, "schwebt noch: " + (f.getY() - p.getY())))
                    .thenExecute(() -> abbauen(h, p, 3, 8)).thenSucceed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 600)
    public static void flusskieslerTauchtAufUndErtrinktNicht(final GameTestHelper h)
    {
        final BlockPos p = becken(h, 174, 3, 4, true);
        sobaldGeladen(h, p, 6, () -> {
            final Flusskiesler f = setze(h, FremdeEntities.FLUSSKIESLER.get(), p.west(2));
            f.goalSelector.removeAllGoals(g -> true);
            h.assertFalse(f.canDrownInFluidType(NeoForgeMod.WATER_TYPE.value()), "er taucht, ohne zu ertrinken");
            h.onEachTick(() -> {
                if (f.isAlive() && f.tickCount % 20 == 1)
                {
                    f.getNavigation().moveTo(p.getX() + 2.5, p.getY() + 3, p.getZ() + 0.5, 0, 1.0);
                }
            });
            h.startSequence().thenWaitUntil(() -> h.assertTrue(f.getY() > p.getY() + 2, "haengt am Grund: " + (f.getY() - p.getY())))
                    .thenExecute(() -> abbauen(h, p, 4, 7)).thenSucceed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 300)
    public static void schwimmwesenZappelnAnLand(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 190, Blocks.STONE, 3, 4, true);
        sobaldGeladen(h, p, 6, () -> {
            final Grundrochen r = setze(h, FremdeEntities.GRUNDROCHEN.get(), p);
            h.startSequence().thenWaitUntil(() -> h.assertTrue(r.getY() > p.getY() + 0.3, "liegt reglos an Land"))
                    .thenExecute(() -> abbauen(h, p, 3, 4)).thenSucceed();
        });
    }

    // ---------------------------------------------------------------- Himmel

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 300)
    public static void zahmerSturmfalkeKommtNieInDieDecke(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 208, Blocks.STONE, 3, 3, true);
        for (int dy = 4; dy <= 9; dy++)
        {
            for (final BlockPos b : BlockPos.betweenClosed(p.offset(-3, dy, -3), p.offset(3, dy, 3)))
            {
                h.getLevel().setBlock(b, Blocks.STONE.defaultBlockState(), 2);
            }
        }
        sobaldGeladen(h, p, 8, () -> {
            final ServerPlayer s = ueberlebender(h, p);
            final Sturmfalke falke = setze(h, FremdeEntities.STURMFALKE.get(), p.above(48));
            falke.zaehmversuch(s, true);
            h.startSequence().thenWaitUntil(() -> h.assertTrue(falke.distanceToSqr(s) < 30, "noch nicht beim Besitzer: " + falke.distanceTo(s)))
                    .thenExecuteFor(20, () -> h.assertTrue(!falke.isInWall() && falke.getY() < p.getY() + 3, "steckt in der Decke"))
                    .thenExecute(() -> {
                        falke.discard();
                        weg(h, s);
                        abbauen(h, p, 3, 10);
                    }).thenSucceed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 400)
    public static void sternenrochenBeachtetNiemandenUnterDach(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 232, Blocks.STONE, 3, 4, true);
        sobaldGeladen(h, p, 16, () -> {
            final ServerPlayer s = ueberlebender(h, p);
            s.setShiftKeyDown(true);
            final Sternenrochen r = setze(h, FremdeEntities.STERNENROCHEN.get(), p.above(12));
            r.setCustomName(Component.literal("Testrochen"));
            h.startSequence().thenExecuteFor(70, () -> h.assertTrue(r.neugierig() == null, "sinkt auf das Dach herab")).thenExecute(() -> {
                r.discard();
                weg(h, s);
                abbauen(h, p, 3, 4);
            }).thenSucceed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 500)
    public static void sturmfalkeGreiftNurAnWenErSieht(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 270, Blocks.STONE, 4, 3, true);
        final BlockPos nest = p.above(4);
        h.getLevel().setBlock(nest, FremdeItems.FALKENNEST.get().defaultBlockState(), 3);
        sobaldGeladen(h, p, 20, () -> {
            final ServerPlayer s = ueberlebender(h, p);
            final Sturmfalke falke = setze(h, FremdeEntities.STURMFALKE.get(), nest.above(5));
            falke.setzeNest(nest);
            h.assertTrue(falke.imRevier(s), "der Spieler ist im Revier");
            h.startSequence().thenExecuteFor(60, () -> h.assertTrue(falke.getTarget() == null, "greift durch die Decke an"))
                    // Gegenprobe: neben dem Nest, unter freiem Himmel
                    .thenExecute(() -> s.moveTo(nest.getX() + 2.5, nest.getY(), nest.getZ() + 0.5))
                    .thenWaitUntil(() -> h.assertTrue(falke.getTarget() == s, "sieht den Eindringling noch nicht")).thenExecute(() -> {
                        falke.discard();
                        weg(h, s);
                        abbauen(h, p, 4, 5);
                    }).thenSucceed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 300)
    public static void sturmfalkeOhneNestLaesstAb(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 300, Blocks.STONE, 3, 2, false);
        sobaldGeladen(h, p, 16, () -> {
            final ServerPlayer s = ueberlebender(h, p);
            final BlockPos platz = p.above(4);
            final Sturmfalke falke = setze(h, FremdeEntities.STURMFALKE.get(), platz);
            // Stand nach zerstoertem Nest und abgelaufenem Zorn: noch ein Ziel, aber kein Grund mehr
            falke.setTarget(s);
            h.startSequence().thenWaitUntil(() -> h.assertTrue(falke.getTarget() == null, "verfolgt fuer immer")).thenExecute(() -> {
                final CompoundTag tag = new CompoundTag();
                falke.addAdditionalSaveData(tag);
                h.assertTrue(BlockPos.of(tag.getLong("Anker")).equals(platz), "Mittelpunkt seiner Kreise wird gespeichert");
                falke.discard();
                weg(h, s);
                abbauen(h, p, 3, 2);
            }).thenSucceed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void flugsteuerungSteigtAmHangUndKreiseltNicht(final GameTestHelper h)
    {
        final BlockPos p = h.absolutePos(new BlockPos(1, 326, 1));
        TestChunks.laden(h, p, 4);
        final Windreisser vogel = starr(h, FremdeEntities.WINDREISSER.get(), p);
        final Flugsteuerung steuerung = new Flugsteuerung(vogel);
        vogel.setDeltaMovement(Vec3.ZERO);
        vogel.horizontalCollision = false;
        steuerung.setWantedPosition(vogel.getX() + 10, vogel.getY(), vogel.getZ(), 1);
        steuerung.tick();
        h.assertTrue(Math.abs(vogel.getDeltaMovement().y) < 1.0E-6, "freie Bahn: geradeaus");
        vogel.horizontalCollision = true;
        steuerung.tick();
        h.assertTrue(vogel.getDeltaMovement().y > 0.05, "am Hang steigt er: " + vogel.getDeltaMovement());
        vogel.horizontalCollision = false;
        vogel.setDeltaMovement(Vec3.ZERO);
        vogel.setYRot(90f);
        steuerung.setWantedPosition(vogel.getX(), vogel.getY() - 10, vogel.getZ(), 1);
        steuerung.tick();
        h.assertTrue(vogel.getDeltaMovement().y < 0 && vogel.getYRot() == 90f, "senkrecht hinab, ohne sich zu drehen: " + vogel.getYRot());
        vogel.discard();
        h.succeed();
    }

    /** Der hoechste Test: Ueber ihm darf nichts stehen, sonst misst die Hoehenkarte falsch. */
    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void bannLaesstNiemandenAbstuerzen(final GameTestHelper h)
    {
        final BlockPos p = h.absolutePos(new BlockPos(1, 350, 1));
        TestChunks.laden(h, p, 4);
        final ServerPlayer s = ueberlebender(h, p);
        s.setOnGround(false);
        h.assertTrue(fallNachBann(s, false) <= 10, "ohne Bann bleibt der Langsame Fall, wie er ist");
        h.assertTrue(fallNachBann(s, true) > 20, "noch hoch in der Luft: sinkt sanft weiter");
        s.setOnGround(true);
        h.assertTrue(fallNachBann(s, true) <= 10, "am Boden laeuft er aus");
        weg(h, s);
        h.succeed();
    }

    /** Restdauer des Langsamen Falls nach einem Schritt, wenn er vorher noch 10 Ticks hatte. */
    private static int fallNachBann(final ServerPlayer s, final boolean bann)
    {
        s.removeAllEffects();
        if (bann)
        {
            s.addEffect(new MobEffectInstance(FremdeEffekte.FLUGBANN, 200));
        }
        s.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 10));
        Flugbann.durchsetzen(s);
        return s.getEffect(MobEffects.SLOW_FALLING).getDuration();
    }
}
