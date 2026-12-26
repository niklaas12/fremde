package fantasyserver.fremde.kryptid;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.welt.Spielzeit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;

import java.util.List;
import java.util.UUID;

/**
 * Inhalt einer Lichtnische. Liegt Brot darin und ist kein Spieler naeher als {@link #ABSTAND} Bloecke, nehmen die Schratzeln es.
 * Beim naechsten Tageswechsel (Spieltag der Fremde) liegt eine Gegengabe aus {@code fremde:gameplay/schratzel_gabe} darin.
 * Hat die Nische im Erdstall damit Gunst, liegt fuer den Geber stattdessen einmalig eine eigene Lichtnische darin.
 */
public class LichtnischeBlockEntity extends BlockEntity
{
    public static final ResourceKey<LootTable> GABE = ResourceKey.create(Registries.LOOT_TABLE, Fremde.id("gameplay/schratzel_gabe"));
    public static final double ABSTAND = 8.0;

    private ItemStack inhalt = ItemStack.EMPTY;
    private long genommenAm = -1;
    private UUID geber;
    private boolean geschenk;

    public LichtnischeBlockEntity(final BlockPos pos, final BlockState state)
    {
        super(FremdeItems.LICHTNISCHE_BE.get(), pos, state);
    }

    public ItemStack inhalt()
    {
        return inhalt;
    }

    public boolean genommen()
    {
        return genommenAm >= 0;
    }

    /** Liegt gerade die geschenkte eigene Nische darin? */
    public boolean geschenk()
    {
        return geschenk;
    }

    public void legeHinein(final ItemStack stack, final UUID von)
    {
        inhalt = stack;
        geber = von;
        geaendert();
    }

    public ItemStack nimmHeraus()
    {
        final ItemStack raus = inhalt;
        inhalt = ItemStack.EMPTY;
        geschenk = false;
        geaendert();
        return raus;
    }

    private void geaendert()
    {
        setChanged();
        if (level != null)
        {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public static void tick(final Level level, final BlockPos pos, final BlockState state, final LichtnischeBlockEntity be)
    {
        if (level.getGameTime() % 20 == 0 && level instanceof ServerLevel sl)
        {
            be.pruefe(sl, Spielzeit.spieltag(sl.getServer()));
        }
    }

    /** Ein Schritt der Nische an diesem Spieltag (oeffentlich fuer Tests). */
    public void pruefe(final ServerLevel sl, final long heute)
    {
        if (genommenAm < 0 && inhalt.is(Items.BREAD)
                && !sl.hasNearbyAlivePlayer(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, ABSTAND))
        {
            inhalt = ItemStack.EMPTY;
            genommenAm = heute;
            KryptidDaten.get(sl.getServer()).gabe(sl, worldPosition, heute, Kryptiden.GUNST_TAGE);
            geaendert();
        }
        else if (genommenAm >= 0 && heute > genommenAm && inhalt.isEmpty())
        {
            geschenk = geber != null && !getBlockState().getValue(LichtnischeBlock.EIGEN) && Kryptiden.gunst(sl, worldPosition, genommenAm)
                    && KryptidDaten.get(sl.getServer()).beschenke(geber);
            inhalt = geschenk ? new ItemStack(FremdeItems.LICHTNISCHE_ITEM.get()) : gegengabe(sl);
            genommenAm = -1;
            geaendert();
        }
    }

    private static ItemStack gegengabe(final ServerLevel sl)
    {
        final LootTable tabelle = sl.getServer().reloadableRegistries().getLootTable(GABE);
        final List<ItemStack> gaben = tabelle.getRandomItems(new LootParams.Builder(sl).create(LootContextParamSets.EMPTY));
        return gaben.isEmpty() ? new ItemStack(Items.FLINT) : gaben.get(0);
    }

    @Override
    protected void saveAdditional(final CompoundTag tag, final HolderLookup.Provider registries)
    {
        super.saveAdditional(tag, registries);
        if (!inhalt.isEmpty())
        {
            tag.put("Inhalt", inhalt.save(registries));
        }
        tag.putLong("Genommen", genommenAm);
        if (geber != null)
        {
            tag.putUUID("Geber", geber);
        }
        tag.putBoolean("Geschenk", geschenk);
    }

    @Override
    protected void loadAdditional(final CompoundTag tag, final HolderLookup.Provider registries)
    {
        super.loadAdditional(tag, registries);
        inhalt = tag.contains("Inhalt") ? ItemStack.parseOptional(registries, tag.getCompound("Inhalt")) : ItemStack.EMPTY;
        genommenAm = tag.contains("Genommen") ? tag.getLong("Genommen") : -1;
        geber = tag.hasUUID("Geber") ? tag.getUUID("Geber") : null;
        geschenk = tag.getBoolean("Geschenk");
    }

    @Override
    public CompoundTag getUpdateTag(final HolderLookup.Provider registries)
    {
        final CompoundTag tag = new CompoundTag();
        saveAdditional(tag, registries);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket()
    {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
