package fantasyserver.fremde.kryptid;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Baumstumpf mit drei eingehauenen Kreuzen (docs/fremde/10-kryptiden.md, Abschnitt 3.2). Im Umkreis von
 * {@link Kryptiden#STUMPF_WEITE} Bloecken fliehen Holzweibel nicht. Die Lage steht in {@link KryptidDaten}.
 */
public class KreuzstumpfBlock extends Block
{
    public KreuzstumpfBlock(final Properties eigenschaften)
    {
        super(eigenschaften);
    }

    @Override
    protected void onPlace(final BlockState zustand, final Level level, final BlockPos pos, final BlockState alt, final boolean bewegt)
    {
        super.onPlace(zustand, level, pos, alt, bewegt);
        if (level instanceof ServerLevel sl && !alt.is(this))
        {
            KryptidDaten.get(sl.getServer()).stumpf(sl, pos, true);
        }
    }

    @Override
    protected void onRemove(final BlockState zustand, final Level level, final BlockPos pos, final BlockState neu, final boolean bewegt)
    {
        if (level instanceof ServerLevel sl && !neu.is(this))
        {
            KryptidDaten.get(sl.getServer()).stumpf(sl, pos, false);
        }
        super.onRemove(zustand, level, pos, neu, bewegt);
    }
}
