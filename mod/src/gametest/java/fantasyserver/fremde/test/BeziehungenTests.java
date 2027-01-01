package fantasyserver.fremde.test;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.setze;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.weg;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.Beziehungen;
import fantasyserver.fremde.entity.FremdeEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Jagd, Streit und Geselligkeit unter den Wesen, dazu die Laufrichtung des Moosbocks. */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class BeziehungenTests
{
    private static final String TEMPLATE = "leer";
    private static final String BATCH = "beziehungen";
    private static final int R = 10;
    private static final int HOCH = 5;

    /** Der hungrige Wolf reisst den Bock, der laeuft davon, und von der Beute bleibt nichts liegen. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 1200)
    public static void wolfReisstBock(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.GRASS_BLOCK, R, HOCH, true);
        sobaldGeladen(h, p, R + 3, () -> {
            final Mob wolf = setze(h, FremdeEntities.FROSTWOLF.get(), p.west(7));
            final Mob bock = setze(h, FremdeEntities.MOOSBOCK.get(), p.east(1));
            final double[] weg = {0, bock.getX(), bock.getZ()};
            h.onEachTick(() -> {
                if (bock.isAlive())
                {
                    weg[0] += Math.hypot(bock.getX() - weg[1], bock.getZ() - weg[2]);
                    weg[1] = bock.getX();
                    weg[2] = bock.getZ();
                    Beziehungen.wecke(wolf);
                }
            });
            h.startSequence()
                    .thenWaitUntil(() -> h.assertTrue(bock.isDeadOrDying(), "der Bock lebt noch, Wolf in " + wolf.distanceTo(bock)))
                    .thenIdle(25)
                    .thenExecute(() -> {
                        h.assertTrue(weg[0] > 4, "er lief nur " + weg[0]);
                        h.assertTrue(h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(p).inflate(R, HOCH, R)).isEmpty(), "gefressen, nichts bleibt liegen");
                        h.assertTrue(wolf.isAlive() && wolf.getTarget() == null, "der Wolf hat kein Kampfziel");
                        wolf.discard();
                        abbauen(h, p, R, HOCH);
                    })
                    .thenSucceed();
        });
    }

    /** Wer einen Namen traegt oder zahm ist, ist keine Beute. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 400)
    public static void zahmeSindKeineBeute(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 40, Blocks.GRASS_BLOCK, R, HOCH, true);
        sobaldGeladen(h, p, R + 3, () -> {
            final Mob wolf = setze(h, FremdeEntities.FROSTWOLF.get(), p.west(3));
            final Mob benannt = setze(h, FremdeEntities.MOOSBOCK.get(), p.east(1));
            benannt.setCustomName(Component.literal("Egon"));
            final var zahm = setze(h, FremdeEntities.MOOSBOCK.get(), p.east(3));
            zahm.setzeZahm(true);
            h.assertFalse(Beziehungen.vogelfrei(benannt) || Beziehungen.vogelfrei(zahm), "keine Beute");
            h.onEachTick(() -> Beziehungen.wecke(wolf));
            h.runAfterDelay(200, () -> {
                h.assertTrue(benannt.getHealth() == benannt.getMaxHealth() && zahm.getHealth() == zahm.getMaxHealth(), "unversehrt");
                wolf.discard();
                benannt.discard();
                zahm.discard();
                abbauen(h, p, R, HOCH);
                h.succeed();
            });
        });
    }

    /** Waldschrat gegen Fehlform: Sie streiten, einer gibt auf, beide leben und lassen voneinander ab. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 2400)
    public static void rivalenLassenVoneinanderAb(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 60, Blocks.GRASS_BLOCK, R, HOCH, true);
        sobaldGeladen(h, p, R + 3, () -> {
            final Mob schrat = setze(h, FremdeEntities.RINDENHUETER.get(), p.west(3));
            final Mob gegner = setze(h, FremdeEntities.STUECKWERK.get(), p.east(3));
            Beziehungen.wecke(schrat);
            final boolean[] streit = {false};
            h.onEachTick(() -> streit[0] |= gegner.getHealth() < gegner.getMaxHealth() || schrat.getHealth() < schrat.getMaxHealth());
            h.startSequence()
                    .thenWaitUntil(() -> h.assertTrue(streit[0], "kein Streit"))
                    .thenWaitUntil(() -> h.assertTrue((schrat.getHealth() <= Beziehungen.AUFGEBEN * schrat.getMaxHealth() || gegner.getHealth() <= Beziehungen.AUFGEBEN * gegner.getMaxHealth())
                            && schrat.getTarget() == null && gegner.getTarget() == null, "streiten noch: " + schrat.getHealth() + " gegen " + gegner.getHealth()))
                    .thenIdle(60)
                    .thenExecute(() -> {
                        h.assertTrue(schrat.isAlive() && gegner.isAlive(), "beide leben");
                        schrat.discard();
                        gegner.discard();
                        abbauen(h, p, R, HOCH);
                    })
                    .thenSucceed();
        });
    }

    /** Zwei Hermeline finden zueinander. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 800)
    public static void freundeBesuchenSich(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 80, Blocks.GRASS_BLOCK, R, HOCH, true);
        sobaldGeladen(h, p, R + 3, () -> {
            // Die Uhr der Testwelt laeuft von Lauf zu Lauf weiter, und nachts schlafen sie
            h.getLevel().setDayTime(1000);
            final Mob a = setze(h, FremdeEntities.SCHNEEHERMELIN.get(), p.west(6));
            final Mob b = setze(h, FremdeEntities.SCHNEEHERMELIN.get(), p.east(6));
            Beziehungen.wecke(a);
            final int[] beisammen = {0};
            h.onEachTick(() -> beisammen[0] += a.distanceTo(b) < 3.5 ? 1 : 0);
            h.startSequence()
                    .thenWaitUntil(() -> h.assertTrue(beisammen[0] > 60, "nur " + beisammen[0] + " Ticks beisammen"))
                    .thenExecute(() -> {
                        a.discard();
                        b.discard();
                        abbauen(h, p, R, HOCH);
                    })
                    .thenSucceed();
        });
    }

    /** Laeuft vorwaerts, auch auf der Flucht: Der Leib zeigt dorthin, wohin er laeuft, und der Kopf nicht zurueck zum Spieler. */
    private static void laeuftVorwaerts(final GameTestHelper h, final int oben, final EntityType<? extends Mob> typ)
    {
        final BlockPos p = plattform(h, oben, Blocks.GRASS_BLOCK, 14, HOCH, true);
        sobaldGeladen(h, p, 17, () -> {
            // Die Uhr der Testwelt laeuft von Lauf zu Lauf weiter, und nachts schlaeft er
            h.getLevel().setDayTime(1000);
            final Mob bock = setze(h, typ, p);
            final ServerPlayer s = ueberlebender(h, p.offset(3, 0, 0));
            final double[] ort = {bock.getX(), bock.getZ()};
            final int[] zahl = new int[3];
            final int[] folge = {0};
            final StringBuilder schief = new StringBuilder();
            h.onEachTick(() -> {
                final double dx = bock.getX() - ort[0];
                final double dz = bock.getZ() - ort[1];
                ort[0] = bock.getX();
                ort[1] = bock.getZ();
                if (dx * dx + dz * dz > 0.0036 && bock.isAlive())
                {
                    zahl[0]++;
                    final float richtung = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90;
                    final float leib = Math.abs(Mth.wrapDegrees(bock.yBodyRot - richtung));
                    final float kopf = Math.abs(Mth.wrapDegrees(bock.getYHeadRot() - bock.yBodyRot));
                    zahl[1] += leib > 50 ? 1 : 0;
                    // Nach einem Haken braucht der Kopf ein paar Ticks. Gezaehlt wird nur, wer laenger zurueckschaut
                    folge[0] = kopf > 50 ? folge[0] + 1 : 0;
                    zahl[2] += folge[0] > 8 ? 1 : 0;
                    if (leib > 50 && schief.length() < 120)
                    {
                        schief.append(Math.round(leib)).append(bock.horizontalCollision ? "w " : " ");
                    }
                }
                if (bock.distanceTo(s) > 9)
                {
                    s.moveTo(bock.getX() + (bock.getX() > p.getX() ? -4 : 4), p.getY(), bock.getZ() + (bock.getZ() > p.getZ() ? -3 : 3));
                }
            });
            // Er grast und ruht zwischendurch: warten, bis er weit genug gelaufen ist
            h.startSequence().thenIdle(500).thenWaitUntil(() -> h.assertTrue(zahl[0] > 40, typ.toShortString() + ": erst " + zahl[0] + " Ticks unterwegs")).thenExecute(() -> {
                final String bild = typ.toShortString() + ": " + zahl[0] + " Ticks unterwegs, Leib quer " + zahl[1] + " (" + schief + "), Kopf zurueck " + zahl[2];
                Fremde.LOGGER.info("Laufrichtung {}", bild);
                bock.discard();
                weg(h, s);
                // Erst abbauen: Eine stehengebliebene Plattform nimmt den Tests darunter den Himmel (wyrmeiReiftAufSandAmTag)
                abbauen(h, p, 14, HOCH);
                h.assertTrue(zahl[1] <= zahl[0] / 10 && zahl[2] <= zahl[0] / 10, bild);
                h.succeed();
            });
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 2000)
    public static void moosbockLaeuftVorwaerts(final GameTestHelper h)
    {
        laeuftVorwaerts(h, 100, FremdeEntities.MOOSBOCK.get());
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 2000)
    public static void sporenhirschLaeuftVorwaerts(final GameTestHelper h)
    {
        laeuftVorwaerts(h, 125, FremdeEntities.SPORENHIRSCH.get());
    }
}
