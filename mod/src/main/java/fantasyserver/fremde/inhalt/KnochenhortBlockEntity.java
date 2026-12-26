package fantasyserver.fremde.inhalt;

import fantasyserver.fremde.Fremde;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * Inhalt des Knochenhorts (27 Plaetze).
 */
public class KnochenhortBlockEntity extends RandomizableContainerBlockEntity
{
    public static final int PLAETZE = 27;
    public static final ResourceKey<LootTable> LOOT = ResourceKey.create(Registries.LOOT_TABLE, Fremde.id("hort/knochensammler"));

    private NonNullList<ItemStack> inhalt = NonNullList.withSize(PLAETZE, ItemStack.EMPTY);

    public KnochenhortBlockEntity(final BlockPos pos, final BlockState state)
    {
        super(FremdeItems.KNOCHENHORT_BE.get(), pos, state);
    }

    /** Jeder Hort meldet sich, damit der Fahle Gast ihn als Ziel einer Einladung kennt. */
    @Override
    public void onLoad()
    {
        super.onLoad();
        if (level instanceof ServerLevel s)
        {
            fantasyserver.fremde.koenig.KoenigDaten.get(s.getServer()).hortDa(s, worldPosition);
        }
    }

    @Override
    protected Component getDefaultName()
    {
        return Component.translatable("container.fremde.knochenhort");
    }

    @Override
    protected NonNullList<ItemStack> getItems()
    {
        return inhalt;
    }

    @Override
    protected void setItems(final NonNullList<ItemStack> items)
    {
        inhalt = items;
    }

    @Override
    protected AbstractContainerMenu createMenu(final int id, final Inventory inventar)
    {
        return ChestMenu.threeRows(id, inventar, this);
    }

    @Override
    public int getContainerSize()
    {
        return PLAETZE;
    }

    /**
     * Legt einen Gegenstand ab (stapelt, wo moeglich).
     *
     * @return was nicht mehr hineinpasste
     */
    public ItemStack einlagern(final ItemStack stack)
    {
        // Loot-Tabelle zuerst auspacken: Solange sie gesetzt ist, speichert der Hort seinen Inhalt nicht
        unpackLootTable(null);
        ItemStack rest = stack.copy();
        for (int i = 0; i < PLAETZE && !rest.isEmpty(); i++)
        {
            final ItemStack platz = inhalt.get(i);
            if (platz.isEmpty())
            {
                inhalt.set(i, rest);
                rest = ItemStack.EMPTY;
            }
            else if (ItemStack.isSameItemSameComponents(platz, rest) && platz.getCount() < platz.getMaxStackSize())
            {
                final int n = Math.min(rest.getCount(), platz.getMaxStackSize() - platz.getCount());
                platz.grow(n);
                rest.shrink(n);
            }
        }
        setChanged();
        return rest;
    }

    /**
     * Wer den Hort leert und schliesst, laesst ihn zerfallen.
     */
    @Override
    public void stopOpen(final Player spieler)
    {
        super.stopOpen(spieler);
        if (level instanceof ServerLevel server && getLootTable() == null && isEmpty())
        {
            zerfallen(server);
        }
    }

    public void zerfallen(final ServerLevel server)
    {
        server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, getBlockState()), worldPosition.getX() + 0.5,
                worldPosition.getY() + 0.3, worldPosition.getZ() + 0.5, 30, 0.4, 0.2, 0.4, 0.05);
        server.playSound(null, worldPosition, SoundEvents.SKELETON_DEATH, SoundSource.BLOCKS, 0.5f, 1.4f);
        server.removeBlock(worldPosition, false);
    }

    @Override
    protected void saveAdditional(final CompoundTag tag, final HolderLookup.Provider registries)
    {
        super.saveAdditional(tag, registries);
        if (!trySaveLootTable(tag))
        {
            ContainerHelper.saveAllItems(tag, inhalt, registries);
        }
    }

    @Override
    protected void loadAdditional(final CompoundTag tag, final HolderLookup.Provider registries)
    {
        super.loadAdditional(tag, registries);
        inhalt = NonNullList.withSize(PLAETZE, ItemStack.EMPTY);
        if (!tryLoadLootTable(tag))
        {
            ContainerHelper.loadAllItems(tag, inhalt, registries);
        }
    }
}
