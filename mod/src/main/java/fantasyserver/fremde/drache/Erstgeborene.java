package fantasyserver.fremde.drache;

import com.mojang.serialization.Codec;
import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.inhalt.FremdeItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Bloecke und Gegenstaende rund um die Erstgeborenen (docs/fremde/13-echte-drachen.md, Abschnitt 19). */
public final class Erstgeborene
{
    private static final DeferredRegister<DataComponentType<?>> KOMPONENTEN = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, Fremde.MOD_ID);
    /** Element einer Urschuppe. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Drachenelement>> ELEMENT = KOMPONENTEN.register("urschuppe",
            () -> DataComponentType.<Drachenelement>builder().persistent(Drachenelement.CODEC)
                    .networkSynchronized(ByteBufCodecs.fromCodec(Drachenelement.CODEC)).build());
    /** Drachenruestung, in die eine Urschuppe eingearbeitet ist ({@link fantasyserver.fremde.ausruestung.Ruestung}). */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> URKRAFT = KOMPONENTEN.register("urkraft",
            () -> DataComponentType.<Boolean>builder().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build());

    public static final DeferredItem<Urschuppe> URSCHUPPE = FremdeItems.ITEMS.registerItem("urschuppe", Urschuppe::new, new Item.Properties().rarity(Rarity.EPIC).fireResistant());

    public static final DeferredBlock<DrachenaltarBlock> DRACHENALTAR = FremdeItems.BLOCKS.register("drachenaltar",
            () -> new DrachenaltarBlock(BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).strength(5f, 1200f).requiresCorrectToolForDrops()
                    .sound(SoundType.DEEPSLATE_BRICKS).noOcclusion().lightLevel(s -> s.getValue(DrachenaltarBlock.AKTIV) ? 13 : 5).pushReaction(PushReaction.BLOCK)));
    public static final DeferredItem<BlockItem> DRACHENALTAR_ITEM = FremdeItems.ITEMS.registerItem("drachenaltar",
            p -> new MitHinweis(DRACHENALTAR.get(), p), new Item.Properties().rarity(Rarity.RARE));
    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DrachenaltarBlockEntity>> DRACHENALTAR_BE = FremdeItems.BLOCK_ENTITIES.register("drachenaltar",
            () -> BlockEntityType.Builder.of(DrachenaltarBlockEntity::new, DRACHENALTAR.get()).build(null));

    public static final Map<Drachenelement, DeferredBlock<TrophaeeBlock>> TROPHAEEN = new EnumMap<>(Drachenelement.class);

    static
    {
        for (final Drachenelement e : Drachenelement.values())
        {
            final DeferredBlock<TrophaeeBlock> b = FremdeItems.BLOCKS.register("trophaee_" + e.getSerializedName(),
                    () -> new TrophaeeBlock(e, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(1.5f, 1200f).sound(SoundType.BONE_BLOCK)
                            .noOcclusion().lightLevel(s -> 6)));
            TROPHAEEN.put(e, b);
            FremdeItems.ITEMS.registerSimpleBlockItem(b, new Item.Properties().rarity(Rarity.EPIC).fireResistant());
        }
    }

    private Erstgeborene()
    {
    }

    /** Vor {@link FremdeItems#register} aufrufen: Dabei werden Bloecke und Gegenstaende angemeldet. */
    public static void register(final IEventBus modBus)
    {
        KOMPONENTEN.register(modBus);
    }

    public static ItemStack urschuppe(final Drachenelement element)
    {
        final ItemStack s = new ItemStack(URSCHUPPE.get());
        s.set(ELEMENT, element);
        return s;
    }

    public static Component name(final Drachenelement element)
    {
        return Component.translatable("drache.fremde.element." + element.getSerializedName());
    }

    /** Schuppe eines Erstgeborenen. Ohne Angabe gilt sie als Feuer. */
    public static class Urschuppe extends Item
    {
        public Urschuppe(final Properties eigenschaften)
        {
            super(eigenschaften);
        }

        public static Drachenelement element(final ItemStack stack)
        {
            return stack.getOrDefault(ELEMENT, Drachenelement.FEUER);
        }

        @Override
        public void appendHoverText(final ItemStack stack, final TooltipContext ctx, final List<Component> zeilen, final TooltipFlag flag)
        {
            zeilen.add(name(element(stack)).copy().withStyle(ChatFormatting.GOLD));
            zeilen.add(Component.translatable("item.fremde.urschuppe.hinweis").withStyle(ChatFormatting.GRAY));
        }
    }

    private static final class MitHinweis extends BlockItem
    {
        private MitHinweis(final net.minecraft.world.level.block.Block block, final Properties eigenschaften)
        {
            super(block, eigenschaften);
        }

        @Override
        public void appendHoverText(final ItemStack stack, final TooltipContext ctx, final List<Component> zeilen, final TooltipFlag flag)
        {
            zeilen.add(Component.translatable(getDescriptionId() + ".hinweis").withStyle(ChatFormatting.GRAY));
        }
    }
}
