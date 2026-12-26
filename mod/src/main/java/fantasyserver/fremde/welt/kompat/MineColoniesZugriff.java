package fantasyserver.fremde.welt.kompat;

import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.IColonyManager;
import com.minecolonies.api.colony.buildings.workerbuildings.ITownHall;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * Direkter Zugriff auf MineColonies. Wird nur geladen, wenn der Mod vorhanden ist (siehe Kolonie).
 */
final class MineColoniesZugriff
{
    private MineColoniesZugriff()
    {
    }

    /**
     * @return -1 ausserhalb jeder Kolonie, sonst Rathauslevel (0 = Rathaus noch nicht gebaut)
     */
    static int rathausLevel(final ServerLevel level, final BlockPos pos)
    {
        final IColony colony = IColonyManager.getInstance().getColonyByPosFromWorld(level, pos);
        if (colony == null)
        {
            return -1;
        }
        if (!colony.getServerBuildingManager().hasTownHall())
        {
            return 0;
        }
        final ITownHall rathaus = colony.getServerBuildingManager().getTownHall();
        return rathaus == null ? 0 : rathaus.getBuildingLevel();
    }
}
