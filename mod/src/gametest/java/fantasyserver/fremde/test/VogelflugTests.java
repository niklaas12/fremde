package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Vogelflug;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.setze;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.weg;

import java.util.List;

/** Voegel fliegen auf Erhoehungen und gleiten statt zu fallen, Falter bleiben in der Luft ({@link Vogelflug}). */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class VogelflugTests
{
    private static final String TEMPLATE = "leer";
    private static final String BATCH = "vogelflug";
    private static final int R = 11;
    private static final int HOCH = 10;

    /** Kammer mit vier Saeulen: Stamm, Laub, Zaun und Mauer. */
    private static BlockPos halle(final GameTestHelper h, final int oben)
    {
        final BlockPos p = plattform(h, oben, Blocks.GRASS_BLOCK, R, HOCH, true);
        final Block[] spitze = {Blocks.OAK_LOG, Blocks.OAK_LEAVES, Blocks.OAK_FENCE, Blocks.COBBLESTONE_WALL};
        final BlockPos[] fuss = {p.offset(6, 0, 6), p.offset(-6, 0, 6), p.offset(6, 0, -6), p.offset(-6, 0, -6)};
        for (int i = 0; i < 4; i++)
        {
            for (int y = 0; y < 4; y++)
            {
                h.getLevel().setBlock(fuss[i].above(y), (y == 3 ? spitze[i] : Blocks.OAK_LOG).defaultBlockState(), 2);
            }
        }
        return p;
    }

    /** Fliegt von selbst auf eine Saeule. Dabei faellt er nie schneller, als er gleiten oder landen darf. */
    private static void setztSichHoch(final GameTestHelper h, final int oben, final EntityType<? extends Mob> typ)
    {
        final BlockPos p = halle(h, oben);
        sobaldGeladen(h, p, R + 3, () -> {
            // Drei Voegel: Kraehen suchen bei Tag auch am Boden, ein einzelner kaeme manchmal rein zufaellig nie auf eine Saeule
            final List<Mob> voegel = List.of(setze(h, typ, p), setze(h, typ, p.east(3)), setze(h, typ, p.west(3)));
            h.assertTrue(Vogelflug.suche(voegel.get(0), 14, null, 0, false).stream().noneMatch(o -> o.erhoeht() && o.ort().y < p.getY() + 3.5 && o.ort().y > p.getY() - 0.5),
                    "Boden neben einer Wand gilt nicht als erhoeht");
            final double[] sturz = {0};
            final double[] hoehe = new double[3];
            java.util.Arrays.fill(hoehe, p.getY());
            h.onEachTick(() -> {
                for (int i = 0; i < 3; i++)
                {
                    final Mob v = voegel.get(i);
                    if (v.isAlive() && !v.onGround())
                    {
                        sturz[0] = Math.min(sturz[0], v.getY() - hoehe[i]);
                    }
                    hoehe[i] = v.getY();
                }
            });
            h.startSequence()
                    .thenWaitUntil(() -> h.assertTrue(voegel.stream().anyMatch(v -> v.onGround() && v.getY() > p.getY() + 3.5),
                            "keiner sitzt erhoeht: " + voegel.stream().map(v -> String.format("%.1f", v.getY() - p.getY())).toList()))
                    .thenExecute(() -> {
                        voegel.forEach(Mob::discard);
                        abbauen(h, p, R, HOCH);
                        h.assertTrue(sturz[0] > -0.45, "stuerzt mit " + sturz[0]);
                    })
                    .thenSucceed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 2400)
    public static void kraeheSetztSichHoch(final GameTestHelper h)
    {
        setztSichHoch(h, 20, FremdeEntities.ASCHKRAEHEN.get());
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 2400)
    public static void elsterSetztSichHoch(final GameTestHelper h)
    {
        setztSichHoch(h, 50, FremdeEntities.GLANZELSTER.get());
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 2400)
    public static void nebeleuleSetztSichHoch(final GameTestHelper h)
    {
        setztSichHoch(h, 80, FremdeEntities.NEBELEULE.get());
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 2400)
    public static void eiskauzSetztSichHoch(final GameTestHelper h)
    {
        setztSichHoch(h, 110, FremdeEntities.EISKAUZ.get());
    }

    /** Unter freiem Himmel findet er den einzigen Pfahl weit und breit auf Anhieb. */
    @GameTest(template = TEMPLATE, batch = "vogelflug_frei", timeoutTicks = 400)
    public static void findetDenEinzigenPfahl(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.GRASS_BLOCK, R, HOCH, false);
        sobaldGeladen(h, p, R + 3, () -> {
            for (int y = 0; y < 3; y++)
            {
                h.getLevel().setBlock(p.offset(5, y, -4), Blocks.OAK_FENCE.defaultBlockState(), 3);
            }
            final Mob v = setze(h, FremdeEntities.ASCHKRAEHEN.get(), p);
            v.setNoAi(true);
            final var plaetze = fantasyserver.fremde.entity.Vogelflug.suche(v, 14, null, 4, false);
            v.discard();
            abbauen(h, p, R, HOCH);
            h.assertTrue(plaetze.stream().limit(5).anyMatch(s -> s.erhoeht() && BlockPos.containing(s.ort()).equals(p.offset(5, 3, -4))), "Pfahl uebersehen: " + plaetze.stream().limit(5).toList());
            h.succeed();
        });
    }

    /** In der Luft losgelassen, sinkt ein Vogel langsam. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void vogelGleitetHinab(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 140, Blocks.STONE, 4, 12, true);
        sobaldGeladen(h, p, 6, () -> {
            final Mob v = setze(h, FremdeEntities.ASCHKRAEHEN.get(), p.above(9));
            v.goalSelector.removeAllGoals(g -> true);
            h.runAfterDelay(20, () -> {
                h.assertTrue(v.getY() > p.getY() + 6 && v.getY() < p.getY() + 9, "nach einer Sekunde bei " + (v.getY() - p.getY()));
                v.discard();
                abbauen(h, p, 4, 12);
                h.succeed();
            });
        });
    }

    /** Der Kauz fliegt vor einem Spieler davon, statt zu verschwinden und anderswo zu erscheinen. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 500)
    public static void eiskauzFliegtDavon(final GameTestHelper h)
    {
        final BlockPos p = halle(h, 170);
        sobaldGeladen(h, p, R + 3, () -> {
            final Mob kauz = setze(h, FremdeEntities.EISKAUZ.get(), p.offset(5, 0, 5));
            final ServerPlayer s = ueberlebender(h, p.offset(9, 0, 9));
            final double[] zuletzt = {kauz.getX(), kauz.getZ(), 0};
            h.onEachTick(() -> {
                zuletzt[2] = Math.max(zuletzt[2], Math.hypot(kauz.getX() - zuletzt[0], kauz.getZ() - zuletzt[1]));
                zuletzt[0] = kauz.getX();
                zuletzt[1] = kauz.getZ();
            });
            h.startSequence()
                    .thenWaitUntil(() -> h.assertTrue(kauz.onGround() && kauz.distanceTo(s) > 11, "noch " + kauz.distanceTo(s) + " entfernt"))
                    .thenExecute(() -> {
                        h.assertTrue(zuletzt[2] < 1.2, "springt " + zuletzt[2] + " Bloecke weit");
                        kauz.discard();
                        weg(h, s);
                        abbauen(h, p, R, HOCH);
                    })
                    .thenSucceed();
        });
    }

    /** Falter, Motte und Hummel bleiben in der Luft, auch wenn sie ohne Weg erscheinen, und bewegen sich. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 500)
    public static void falterBleibenInDerLuft(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 200, Blocks.GRASS_BLOCK, 8, 9, true);
        sobaldGeladen(h, p, 11, () -> {
            final Mob[] falter = {setze(h, FremdeEntities.GLUTFALTER.get(), p.offset(-3, 2, 0)), setze(h, FremdeEntities.FROSTMOTTE.get(), p.offset(0, 2, 0)),
                    setze(h, FremdeEntities.WABENHUMMEL.get(), p.offset(3, 2, 0))};
            final int[] amBoden = new int[3];
            final double[] weg = new double[3];
            final double[] xz = new double[6];
            final int[] ticks = {0};
            for (int i = 0; i < 3; i++)
            {
                xz[2 * i] = falter[i].getX();
                xz[2 * i + 1] = falter[i].getZ();
            }
            h.onEachTick(() -> {
                ticks[0]++;
                for (int i = 0; i < 3; i++)
                {
                    amBoden[i] += falter[i].onGround() ? 1 : 0;
                    weg[i] += Math.hypot(falter[i].getX() - xz[2 * i], falter[i].getZ() - xz[2 * i + 1]);
                    xz[2 * i] = falter[i].getX();
                    xz[2 * i + 1] = falter[i].getZ();
                }
            });
            h.runAfterDelay(400, () -> {
                for (int i = 0; i < 3; i++)
                {
                    final String wer = falter[i].getType().toShortString();
                    h.assertTrue(amBoden[i] < ticks[0] / 20, wer + " war " + amBoden[i] + " von " + ticks[0] + " Ticks am Boden");
                    h.assertTrue(falter[i].getY() > p.getY() + 0.2 && falter[i].getY() < p.getY() + 7, wer + " in Hoehe " + (falter[i].getY() - p.getY()));
                    h.assertTrue(weg[i] > 8, wer + " flog nur " + weg[i]);
                    falter[i].discard();
                }
                abbauen(h, p, 8, 9);
                h.succeed();
            });
        });
    }
}
