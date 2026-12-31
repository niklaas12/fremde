package fantasyserver.fremde.fuerst;

import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Suendenbock;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.welt.FremdeDaten;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/**
 * Merkt sich, wer vor der Schale liegt. Fehlt der schlafende Bock (frisch erzeugter Bruch, entfernt durch einen Befehl), legt sie ihn wieder hin.
 * Ist er besiegt oder erloest, bleibt der Platz {@link #WIEDERKEHR} Spieltage leer. Danach holt ihn der naechste Bussstein zurueck.
 */
public class BussschaleBlockEntity extends BlockEntity
{
    public static final int WIEDERKEHR = 7;
    private static final int TAKT = 20;
    /** So viele Pruefungen in Folge muss er fehlen: Wesen laden spaeter als Bloecke. */
    private static final int FEHLT_BIS = 4;

    private UUID bock;
    private long seit = -1;
    private int fehlt;

    public BussschaleBlockEntity(final BlockPos pos, final BlockState zustand)
    {
        super(FremdeItems.BUSSSCHALE_BE.get(), pos, zustand);
    }

    public BussschaleBlock.Zustand zustand()
    {
        return getBlockState().getValue(BussschaleBlock.ZUSTAND);
    }

    public Bruch bruch()
    {
        return Bruch.von(worldPosition, getBlockState().getValue(BussschaleBlock.FACING));
    }

    public Suendenbock bock()
    {
        return bock != null && level instanceof ServerLevel sl && sl.getEntity(bock) instanceof Suendenbock b && b.isAlive() ? b : null;
    }

    private void setze(final BussschaleBlock.Zustand z)
    {
        level.setBlock(worldPosition, getBlockState().setValue(BussschaleBlock.ZUSTAND, z), 3);
        setChanged();
    }

    public void tick(final ServerLevel sl)
    {
        if (sl.getGameTime() % TAKT != 0 || zustand() == BussschaleBlock.Zustand.LEER || sl.getDifficulty() == Difficulty.PEACEFUL)
        {
            return;
        }
        final Vec3 platz = bruch().punkt(Bruch.PLATZ);
        if (bock() != null || !sl.isPositionEntityTicking(BlockPos.containing(platz)) || !sl.hasNearbyAlivePlayer(worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), 96))
        {
            fehlt = 0;
            return;
        }
        if (++fehlt >= FEHLT_BIS)
        {
            fehlt = 0;
            legeHin(sl);
        }
    }

    private Suendenbock legeHin(final ServerLevel sl)
    {
        final Suendenbock b = FremdeEntities.SUENDENBOCK.get().create(sl);
        if (b == null)
        {
            return null;
        }
        b.anSchale(bruch());
        b.finalizeSpawn(sl, sl.getCurrentDifficultyAt(b.blockPosition()), MobSpawnType.STRUCTURE, null);
        if (!sl.addFreshEntity(b))
        {
            return null;
        }
        bock = b.getUUID();
        setze(BussschaleBlock.Zustand.SCHLAF);
        return b;
    }

    /** Spieltage, bis er wiederkommt, 0 = der naechste Stein holt ihn. */
    public long nochTage(final ServerLevel sl)
    {
        return seit < 0 ? 0 : Math.max(0, seit + WIEDERKEHR - FremdeDaten.get(sl.getServer()).spieltag());
    }

    /** Ein Bussstein liegt in der Schale. @return ob sie ihn nimmt */
    public boolean gib(final Player p)
    {
        if (!(level instanceof ServerLevel sl) || zustand() == BussschaleBlock.Zustand.WACH)
        {
            return false;
        }
        if (sl.getDifficulty() == Difficulty.PEACEFUL)
        {
            p.displayClientMessage(Component.translatable("block.fremde.bussschale.friedlich"), true);
            return false;
        }
        if (zustand() == BussschaleBlock.Zustand.LEER && nochTage(sl) > 0)
        {
            p.displayClientMessage(Component.translatable("block.fremde.bussschale.leer", nochTage(sl)), true);
            return false;
        }
        final Suendenbock da = bock();
        final Suendenbock b = da != null ? da : legeHin(sl);
        if (b == null)
        {
            return false;
        }
        b.wecke(p);
        setze(BussschaleBlock.Zustand.WACH);
        return true;
    }

    /** Ohne Bussstein: Lasten ablegen und aufnehmen, sonst ein Hinweis. */
    public void reiche(final Player p)
    {
        if (!(level instanceof ServerLevel sl))
        {
            return;
        }
        final Suendenbock b = bock();
        if (zustand() == BussschaleBlock.Zustand.WACH && b != null)
        {
            if (!b.ablegen(p) && !b.aufheben(p))
            {
                p.displayClientMessage(Component.translatable("block.fremde.bussschale.wach"), true);
            }
            return;
        }
        p.displayClientMessage(zustand() == BussschaleBlock.Zustand.LEER && nochTage(sl) > 0 ? Component.translatable("block.fremde.bussschale.leer", nochTage(sl))
                : Component.translatable("block.fremde.bussschale.schlaf"), true);
    }

    /** Er hat sich wieder hingelegt. */
    public void schlaeft()
    {
        setze(BussschaleBlock.Zustand.SCHLAF);
    }

    /** Er ist erschlagen oder erloest. */
    public void fort(final ServerLevel sl)
    {
        bock = null;
        seit = FremdeDaten.get(sl.getServer()).spieltag();
        setze(BussschaleBlock.Zustand.LEER);
    }

    /** Fuer Tests: Der Bock ist seit so vielen Spieltagen fort. */
    public void setzeFort(final ServerLevel sl, final long tage)
    {
        seit = FremdeDaten.get(sl.getServer()).spieltag() - tage;
    }

    @Override
    protected void saveAdditional(final CompoundTag tag, final HolderLookup.Provider register)
    {
        super.saveAdditional(tag, register);
        tag.putLong("Seit", seit);
        if (bock != null)
        {
            tag.putUUID("Bock", bock);
        }
    }

    @Override
    protected void loadAdditional(final CompoundTag tag, final HolderLookup.Provider register)
    {
        super.loadAdditional(tag, register);
        seit = tag.contains("Seit") ? tag.getLong("Seit") : -1;
        bock = tag.hasUUID("Bock") ? tag.getUUID("Bock") : null;
    }
}
