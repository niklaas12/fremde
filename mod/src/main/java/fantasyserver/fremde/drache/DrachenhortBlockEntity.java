package fantasyserver.fremde.drache;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.inhalt.FremdeItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Inhalt des Drachenhorts. Solange er bewacht ist, merkt er sich beim Oeffnen, was darin liegt: Wird von etwas weniger, ist das
 * Hortfrevel von allen, die ihn gerade offen haben.
 */
public class DrachenhortBlockEntity extends RandomizableContainerBlockEntity
{
    public static final int PLAETZE = 27;

    private NonNullList<ItemStack> inhalt = NonNullList.withSize(PLAETZE, ItemStack.EMPTY);
    private Map<Item, Integer> bestand = Map.of();

    public DrachenhortBlockEntity(final BlockPos pos, final BlockState state)
    {
        super(FremdeItems.DRACHENHORT_BE.get(), pos, state);
    }

    /** Beute nach Element und Stufe (werkzeuge/drachen.py): hort/feuer_alt. */
    public static ResourceKey<LootTable> beute(final Drachenelement element, final Drachenstufe stufe)
    {
        return ResourceKey.create(Registries.LOOT_TABLE, Fremde.id("hort/" + element.getSerializedName() + "_" + stufe.getSerializedName()));
    }

    public boolean bewacht()
    {
        return getBlockState().hasProperty(DrachenhortBlock.BEWACHT) && getBlockState().getValue(DrachenhortBlock.BEWACHT);
    }

    @Override
    protected Component getDefaultName()
    {
        final HortDaten.Hort hort = level instanceof ServerLevel sl ? HortDaten.get(sl).hort(worldPosition) : null;
        return Component.translatable(hort != null && hort.stufe() == Drachenstufe.HEILIG ? "container.fremde.heiligtum" : "container.fremde.drachenhort");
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

    /** Trichter bestehlen keinen Drachen. */
    @Override
    public boolean canTakeItem(final Container ziel, final int platz, final ItemStack stapel)
    {
        return !bewacht() && super.canTakeItem(ziel, platz, stapel);
    }

    private Map<Item, Integer> zaehle()
    {
        final Map<Item, Integer> m = new HashMap<>();
        inhalt.stream().filter(s -> !s.isEmpty()).forEach(s -> m.merge(s.getItem(), s.getCount(), Integer::sum));
        return m;
    }

    @Override
    public void startOpen(final Player spieler)
    {
        super.startOpen(spieler);
        bestand = zaehle();
    }

    @Override
    public void setChanged()
    {
        super.setChanged();
        if (level instanceof ServerLevel sl && bewacht())
        {
            final Map<Item, Integer> jetzt = zaehle();
            final boolean weniger = bestand.entrySet().stream().anyMatch(e -> jetzt.getOrDefault(e.getKey(), 0) < e.getValue());
            bestand = jetzt;
            if (weniger)
            {
                betrachter(sl).forEach(p -> Drachenhort.frevel(sl, worldPosition, p));
            }
        }
    }

    private List<ServerPlayer> betrachter(final ServerLevel sl)
    {
        return sl.players().stream().filter(p -> p.containerMenu instanceof ChestMenu m && m.getContainer() == this).toList();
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
