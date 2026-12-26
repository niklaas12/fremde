package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Steinschild;
import fantasyserver.fremde.entity.Ziele;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.setze;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.starr;

/** Gemeinsames Verhalten aller Wesen: vom Ziel ablassen ({@link Ziele}). */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class VerhaltenBasisTests
{
    private static final String TEMPLATE = "leer";

    /** Ein laufendes Ziel-Goal setzt das Opfer nach setTarget(null) wieder ein, nach vergessen nicht. */
    @GameTest(template = TEMPLATE, batch = "verhalten_basis", timeoutTicks = 200)
    public static void vergessenHaelt(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.STONE, 5, 4, true);
        sobaldGeladen(h, p, 8, () -> {
            final Steinschild w = setze(h, FremdeEntities.STEINSCHILD.get(), p.west(3));
            final Pig schwein = starr(h, EntityType.PIG, p.east(3));
            h.startSequence()
                    // Nicht im ersten Tick: Dann gleicht der Zeitstempel des Treffers dem Startwert des Goals
                    .thenIdle(5)
                    .thenExecute(() -> w.hurt(h.getLevel().damageSources().mobAttack(schwein), 1f))
                    .thenWaitUntil(() -> h.assertTrue(w.getTarget() == schwein, "wehrt sich"))
                    .thenExecute(() -> Ziele.vergessen(w))
                    .thenExecuteFor(20, () -> h.assertTrue(w.getTarget() == null, "Ziel kehrt nach dem Vergessen zurueck"))
                    .thenExecute(() -> abbauen(h, p, 5, 4))
                    .thenSucceed();
        });
    }

    /** Alarmierte Artgenossen haben kein Ziel-Goal, das ihr Ziel ueberwacht: Tot oder weit weg ist es trotzdem vergessen. */
    @GameTest(template = TEMPLATE, batch = "verhalten_basis", timeoutTicks = 200)
    public static void untauglicheZieleVergessen(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 40, Blocks.STONE, 5, 4, true);
        sobaldGeladen(h, p, 8, () -> {
            final Steinschild a = starr(h, FremdeEntities.STEINSCHILD.get(), p.west(3));
            final Steinschild b = starr(h, FremdeEntities.STEINSCHILD.get(), p.east(3));
            final Steinschild c = starr(h, FremdeEntities.STEINSCHILD.get(), p.north(3));
            final Pig tot = starr(h, EntityType.PIG, p);
            final Pig fern = starr(h, EntityType.PIG, p.above(70));
            final Pig nah = starr(h, EntityType.PIG, p.south(3));
            fern.setNoGravity(true);
            a.setTarget(tot);
            b.setTarget(fern);
            c.setTarget(nah);
            tot.discard();
            h.startSequence()
                    .thenIdle(2 * Ziele.TAKT)
                    .thenExecute(() -> {
                        h.assertTrue(a.getTarget() == null, "totes Ziel vergessen");
                        h.assertTrue(b.getTarget() == null, "entkommenes Ziel vergessen");
                        h.assertTrue(c.getTarget() == nah, "nahes Ziel bleibt");
                        fern.discard();
                        abbauen(h, p, 5, 4);
                    })
                    .thenSucceed();
        });
    }
}
