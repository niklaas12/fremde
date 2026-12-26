package fantasyserver.fremde.welt.kompat;

import fantasyserver.fremde.Config;
import fantasyserver.fremde.Fremde;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.fml.ModList;

/**
 * MineColonies als weiche Abhaengigkeit: Im Koloniegebiet gilt starke Zivilisation, abhaengig vom Rathauslevel
 * (docs/fremde/01-grundlagen.md, Abschnitte 8 und 12).
 */
public final class Kolonie
{
    private static final boolean GELADEN = ModList.get() != null && ModList.get().isLoaded("minecolonies");
    private static boolean fehlerGemeldet;

    private Kolonie()
    {
    }

    /**
     * @return 0 ausserhalb jeder Kolonie und in nicht geladenen Chunks, sonst Grundwert + Wert je Rathauslevel (hoechstens 1)
     */
    public static double grad(final ServerLevel level, final BlockPos pos)
    {
        // MineColonies wuerde einen nicht geladenen Chunk sofort laden oder sogar erzeugen. Dort zaehlen nur die gemerkten Bloecke
        if (!GELADEN || !level.isLoaded(pos))
        {
            return 0;
        }
        try
        {
            final int rathaus = MineColoniesZugriff.rathausLevel(level, pos);
            return rathaus < 0 ? 0 : grad(rathaus, Config.ZIVIL_KOLONIE_BASIS.get(), Config.ZIVIL_KOLONIE_PRO_LEVEL.get());
        }
        catch (final RuntimeException | LinkageError e)
        {
            if (!fehlerGemeldet)
            {
                fehlerGemeldet = true;
                Fremde.LOGGER.error("MineColonies nicht lesbar, Kolonien zaehlen nicht als Zivilisation", e);
            }
            return 0;
        }
    }

    public static double grad(final int rathausLevel, final double basis, final double proLevel)
    {
        return Math.min(1.0, basis + proLevel * rathausLevel);
    }

    public static boolean geladen()
    {
        return GELADEN;
    }
}
