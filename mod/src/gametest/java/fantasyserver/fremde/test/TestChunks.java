package fantasyserver.fremde.test;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;

/**
 * Der Testserver laedt nur den Chunk unter der Teststruktur (Vorlage "leer", ein Block) so, dass Wesen darin ticken. Ein
 * Wesen wenige Bloecke daneben steht je nach Lage des Tests schon im Nachbarchunk und tickt dort nie. Tests, die auf das
 * Verhalten ueber mehrere Ticks warten, laden deshalb die Chunks um ihre Wesen.
 */
final class TestChunks
{
    private TestChunks()
    {
    }

    /** Laedt die Chunks im Umkreis von {@code radius} Bloecken um eine absolute Position, so dass Wesen darin ticken. */
    static void laden(final GameTestHelper h, final BlockPos absolut, final int radius)
    {
        setze(h, absolut, radius, true);
    }

    /** Gibt sie wieder frei. Noetig nach Tests mit grossem Umkreis: Hunderte tickende Chunks bremsten sonst alle Tests danach. */
    static void freigeben(final GameTestHelper h, final BlockPos absolut, final int radius)
    {
        setze(h, absolut, radius, false);
    }

    private static void setze(final GameTestHelper h, final BlockPos absolut, final int radius, final boolean geladen)
    {
        for (int cx = (absolut.getX() - radius) >> 4; cx <= (absolut.getX() + radius) >> 4; cx++)
        {
            for (int cz = (absolut.getZ() - radius) >> 4; cz <= (absolut.getZ() + radius) >> 4; cz++)
            {
                h.getLevel().setChunkForced(cx, cz, geladen);
            }
        }
    }
}
