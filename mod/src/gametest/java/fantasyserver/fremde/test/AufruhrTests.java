package fantasyserver.fremde.test;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.setze;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.starr;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.unbewohnt;
import static fantasyserver.fremde.test.TestHilfe.weg;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.Aufruhr;
import fantasyserver.fremde.entity.Beziehungen;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.welt.Kataklysmus;
import fantasyserver.fremde.welt.Ringe;
import fantasyserver.fremde.wesen.Front;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.wesen.WesenRegister;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Verhalten im Ausbruch eines Kataklysmus. Jeder Test hat seine eigene Reihe: Der erzwungene Kataklysmus gilt fuer alle. */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class AufruhrTests
{
    private static final String TEMPLATE = "leer";
    private static final int R = 10;
    private static final int HOCH = 5;

    @AfterBatch(batch = "aufruhr1")
    public static void nach1(final ServerLevel level) { Kataklysmus.automatisch(); }

    @AfterBatch(batch = "aufruhr2")
    public static void nach2(final ServerLevel level) { Kataklysmus.automatisch(); }

    @AfterBatch(batch = "aufruhr3")
    public static void nach3(final ServerLevel level) { Kataklysmus.automatisch(); }

    @AfterBatch(batch = "aufruhr4")
    public static void nach4(final ServerLevel level) { Kataklysmus.automatisch(); }

    /** Eigenschaften und Treffer: an im passenden Kataklysmus, weg danach; Zahme und unpassende Arten bleiben, wie sie sind. */
    @GameTest(template = TEMPLATE, batch = "aufruhr1", timeoutTicks = 400)
    public static void getriebeneSindStaerker(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.GRASS_BLOCK, R, HOCH, true);
        sobaldGeladen(h, p, R + 3, () -> {
            final Mob wolf = starr(h, FremdeEntities.FROSTWOLF.get(), p.west(4));
            final var zahm = starr(h, FremdeEntities.FROSTWOLF.get(), p.west(2));
            zahm.setTame(true, false);
            final Mob dornling = starr(h, FremdeEntities.DORNLING.get(), p.east(2));
            final Mob opfer = starr(h, FremdeEntities.MOOSBOCK.get(), p.east(5));
            final double tempo = wolf.getAttributeValue(Attributes.MOVEMENT_SPEED);
            final double schlag = wolf.getAttributeValue(Attributes.ATTACK_DAMAGE);
            final double sicht = dornling.getAttributeValue(Attributes.FOLLOW_RANGE);
            Kataklysmus.erzwinge("ewiger_winter");
            h.startSequence().thenIdle(45).thenExecute(() -> {
                h.assertTrue(Aufruhr.getrieben(wolf) && !Aufruhr.getrieben(zahm) && !Aufruhr.getrieben(dornling), "falsche getrieben");
                nah(h, wolf.getAttributeValue(Attributes.MOVEMENT_SPEED), tempo * (1 + Aufruhr.TEMPO), "Tempo");
                nah(h, wolf.getAttributeValue(Attributes.ATTACK_DAMAGE), schlag * (1 + Aufruhr.SCHLAG), "Schlag");
                nah(h, zahm.getAttributeValue(Attributes.MOVEMENT_SPEED), tempo, "zahm");
                nah(h, dornling.getAttributeValue(Attributes.FOLLOW_RANGE), sicht * (1 + Aufruhr.SICHT_VERKROCHEN), "Sicht der uebrigen");
                opfer.setTicksFrozen(0);
                wolf.doHurtTarget(opfer);
                h.assertTrue(opfer.getTicksFrozen() >= 60, "Biss bringt Frost: " + opfer.getTicksFrozen());
                Kataklysmus.automatisch();
            }).thenIdle(45).thenExecute(() -> {
                nah(h, wolf.getAttributeValue(Attributes.MOVEMENT_SPEED), tempo, "Tempo danach");
                nah(h, dornling.getAttributeValue(Attributes.FOLLOW_RANGE), sicht, "Sicht danach");
                abbauen(h, p, R, HOCH);
            }).thenSucceed();
        });
    }

    /** Der Wolf zieht in Richtung Spawn, aber nur so weit seine Front reicht. */
    @GameTest(template = TEMPLATE, batch = "aufruhr2", timeoutTicks = 1500)
    public static void ziehenZumSpawn(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.GRASS_BLOCK, R, HOCH, true);
        final ServerLevel l = h.getLevel();
        final BlockPos spawn = l.getSharedSpawnPos();
        final WesenDefinition def = WesenRegister.get(Fremde.id("frostwolf"));
        final int front = Front.grundfront(l.getServer(), def);
        // Start auf der Seite, die vom Spawn wegzeigt
        final double dx = p.getX() - spawn.getX();
        final double dz = p.getZ() - spawn.getZ();
        final double d = Math.max(1, Math.hypot(dx, dz));
        final BlockPos start = p.offset((int) Math.round(dx / d * 7), 0, (int) Math.round(dz / d * 7));
        sobaldGeladen(h, p, R + 3, () -> {
            unbewohnt(h, p);
            Front.setze(l.getServer(), def, 0);
            Kataklysmus.erzwinge("ewiger_winter");
            final Mob wolf = setze(h, FremdeEntities.FROSTWOLF.get(), start);
            h.assertTrue(Aufruhr.darfHin(l, wolf, p), "die Front reicht bis hierher");
            final double anfang = Ringe.distanz(l, start);
            final double[] nah = {anfang};
            h.onEachTick(() -> nah[0] = Math.min(nah[0], Ringe.distanz(l, wolf.blockPosition())));
            h.startSequence()
                    .thenWaitUntil(() -> h.assertTrue(nah[0] < anfang - 8, "kam nur von " + anfang + " auf " + nah[0]))
                    .thenExecute(() -> {
                        Front.setze(l.getServer(), def, front);
                        // Der Eisweber hat die Grenze 1: Ins Heimatland zieht er auch im Kataklysmus nicht
                        final boolean zuWeit = Aufruhr.darfHin(l, setze(h, FremdeEntities.EISWEBER.get(), p), spawn);
                        wolf.discard();
                        abbauen(h, p, R, HOCH);
                        h.assertFalse(zuWeit, "zieht ueber seine Front hinaus");
                    })
                    .thenSucceed();
        });
    }

    /** Wer nicht zum Kataklysmus passt, sucht sich ein Dach und jagt nicht. */
    @GameTest(template = TEMPLATE, batch = "aufruhr3", timeoutTicks = 1500)
    public static void uebrigeVerkriechenSich(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.GRASS_BLOCK, R, HOCH, true);
        for (int x = -R + 1; x < 3; x++)
        {
            for (int z = -R + 1; z < R; z++)
            {
                h.getLevel().setBlock(p.offset(x, HOCH, z), Blocks.AIR.defaultBlockState(), 2);
            }
        }
        // Das Licht unter dem entfernten Dach rechnet Minecraft zeitversetzt nach
        sobaldGeladen(h, p, R + 3, () -> h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(h.getLevel().canSeeSky(p.west(6)) && h.getLevel().canSeeSky(p.west(3).north(5)), "noch kein Himmelslicht"))
                .thenExecute(() -> {
                    Kataklysmus.erzwinge("aschesommer");
                    final Mob bock = setze(h, FremdeEntities.MOOSBOCK.get(), p.west(6));
                    final Mob wolf = setze(h, FremdeEntities.FROSTWOLF.get(), p.west(3).north(5));
                    h.assertTrue(h.getLevel().canSeeSky(bock.blockPosition()), "steht im Freien");
                    h.onEachTick(() -> Beziehungen.wecke(wolf));
                    h.startSequence()
                            .thenWaitUntil(() -> h.assertTrue(!h.getLevel().canSeeSky(bock.blockPosition()) && bock.getNavigation().isDone(), "noch im Freien"))
                            .thenExecuteFor(200, () -> h.assertTrue(!h.getLevel().canSeeSky(bock.blockPosition()), "laeuft wieder hinaus: " + bock.position().subtract(p.getCenter())))
                            .thenExecute(() -> {
                                h.assertTrue(bock.getHealth() == bock.getMaxHealth(), "der Wolf jagt im Aschesommer nicht");
                                abbauen(h, p, R, HOCH);
                            })
                            .thenSucceed();
                }));
    }

    /** Ein sonst neutraler Schneegeist geht im Ewigen Winter von sich aus auf Spieler los, danach laesst er ab. */
    @GameTest(template = TEMPLATE, batch = "aufruhr4", timeoutTicks = 900)
    public static void neutraleWerdenGereizt(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.GRASS_BLOCK, R, HOCH, true);
        sobaldGeladen(h, p, R + 3, () -> {
            unbewohnt(h, p);
            final ServerPlayer s = ueberlebender(h, p.west(4));
            final Mob geist = setze(h, FremdeEntities.SCHNEEGEIST.get(), p.east(2));
            h.startSequence()
                    .thenExecuteFor(80, () -> h.assertTrue(geist.getTarget() == null, "ohne Kataklysmus friedlich"))
                    .thenExecute(() -> Kataklysmus.erzwinge("ewiger_winter"))
                    .thenWaitUntil(() -> h.assertTrue(geist.getTarget() == s, "nicht gereizt"))
                    .thenExecute(Kataklysmus::automatisch)
                    .thenWaitUntil(() -> h.assertTrue(geist.getTarget() == null, "laesst danach nicht ab"))
                    .thenExecute(() -> {
                        weg(h, s);
                        abbauen(h, p, R, HOCH);
                    })
                    .thenSucceed();
        });
    }

    private static void nah(final GameTestHelper h, final double ist, final double soll, final String was)
    {
        h.assertTrue(Math.abs(ist - soll) < 1e-4, was + ": erwartet " + soll + ", ist " + ist);
    }
}
