package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.EisnetzGeschoss;
import fantasyserver.fremde.entity.Eisweber;
import fantasyserver.fremde.entity.Felsbrocken;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Riese;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.setze;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.starr;

/**
 * Wirkung und Bewegung fallen zusammen: Wurf, Stampfen und Netz kommen erst, wenn die Animation dort ankommt. Waldschrat und
 * Bergmoench stehen in {@link Welle6aTests} und {@link Welle6dTests}.
 */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class AusholenTests
{
    private static final String TEMPLATE = "leer";
    private static final String BATCH = "ausholen";

    private static boolean da(final GameTestHelper h, final Class<? extends Entity> art, final BlockPos p)
    {
        return !h.getLevel().getEntitiesOfClass(art, new AABB(p).inflate(14, 7, 14)).isEmpty();
    }

    /** Stemmt den Fels hoch, erst dann fliegt er. Die Pause zaehlt ab dem Ausholen. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 300)
    public static void rieseHoltZumWurfAus(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 10, Blocks.STONE, 12, 8, true);
        sobaldGeladen(h, p, 16, () -> {
            final Riese riese = setze(h, FremdeEntities.RIESE.get(), p.south(-6));
            final Pig schwein = starr(h, EntityType.PIG, p.south(6));
            final long[] los = new long[1];
            riese.pausenZuruecksetzen();
            riese.setTarget(schwein);
            h.startSequence().thenWaitUntil(() -> h.assertTrue(riese.holtAus(), "holt aus")).thenExecute(() -> {
                los[0] = h.getTick();
                h.assertFalse(da(h, Felsbrocken.class, p), "noch kein Fels");
                h.assertTrue(riese.wurfPause() > Riese.WURF_PAUSE - 3, "Pause laeuft: " + riese.wurfPause());
            }).thenWaitUntil(() -> h.assertTrue(da(h, Felsbrocken.class, p), "Fels fliegt")).thenExecute(() -> {
                h.assertTrue(h.getTick() - los[0] >= Riese.WURF_AUSHOLEN - 1, "zu frueh: " + (h.getTick() - los[0]));
                abbauen(h, p, 12, 8);
                h.succeed();
            });
        });
    }

    /** Hebt das Knie: Erst der Aufschlag trifft, und solange schlaegt er nicht zu. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 300)
    public static void rieseHoltZumStampfenAus(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 40, Blocks.STONE, 8, 8, true);
        sobaldGeladen(h, p, 12, () -> {
            final Riese riese = setze(h, FremdeEntities.RIESE.get(), p);
            final Pig schwein = starr(h, EntityType.PIG, p.south(3));
            schwein.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400);
            schwein.setHealth(400);
            final long[] los = new long[1];
            final float[] leben = new float[1];
            riese.pausenZuruecksetzen();
            riese.setTarget(schwein);
            h.startSequence().thenWaitUntil(() -> h.assertTrue(riese.holtAus(), "holt aus")).thenExecute(() -> {
                los[0] = h.getTick();
                leben[0] = schwein.getHealth();
            }).thenWaitUntil(() -> h.assertTrue(schwein.getHealth() < leben[0], "getroffen")).thenExecute(() -> {
                h.assertTrue(h.getTick() - los[0] >= Riese.STAMPF_AUSHOLEN - 1, "zu frueh: " + (h.getTick() - los[0]));
                abbauen(h, p, 8, 8);
                h.succeed();
            });
        });
    }

    /** Schwingt den Hinterleib nach vorn, erst dann fliegt das Netz. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 300)
    public static void eisweberHoltAus(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 70, Blocks.SNOW_BLOCK, 9, 5, true);
        sobaldGeladen(h, p, 13, () -> {
            final Eisweber weber = setze(h, FremdeEntities.EISWEBER.get(), p.south(-6));
            final Pig schwein = starr(h, EntityType.PIG, p.south(7));
            final long[] los = new long[1];
            // Die erste Pause laeuft schon: Er bekommt sein Ziel erst, wenn sie um ist, sonst steht er bis dahin am Schwein
            h.startSequence().thenWaitUntil(() -> h.assertTrue(weber.netzPause() == 0, "Pause")).thenExecute(() -> {
                weber.moveTo(p.getX() + 0.5, p.getY(), p.getZ() - 5.5, 0, 0);
                weber.setTarget(schwein);
            }).thenWaitUntil(() -> h.assertTrue(weber.holtAus(), "holt aus")).thenExecute(() -> {
                los[0] = h.getTick();
                h.assertFalse(da(h, EisnetzGeschoss.class, p), "noch kein Netz");
                h.assertTrue(weber.netzPause() > Eisweber.NETZ_PAUSE - 3, "Pause laeuft: " + weber.netzPause());
            }).thenWaitUntil(() -> h.assertTrue(da(h, EisnetzGeschoss.class, p), "Netz fliegt")).thenExecute(() -> {
                h.assertTrue(h.getTick() - los[0] >= Eisweber.NETZ_AUSHOLEN - 1, "zu frueh: " + (h.getTick() - los[0]));
                abbauen(h, p, 9, 5);
                h.succeed();
            });
        });
    }
}
