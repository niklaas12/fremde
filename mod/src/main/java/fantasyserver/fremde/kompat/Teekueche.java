package fantasyserver.fremde.kompat;

import fantasyserver.fremde.Fremde;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.satisfy.herbalbrews.core.blocks.TeaCupBlock;
import net.satisfy.herbalbrews.core.items.DrinkBlockItem;

import java.util.ArrayList;
import java.util.List;

/**
 * Anbindung an Let's Do Herbal Brews: drei Tees aus dem Teekessel (docs/fremde/11-kompatibilitaet.md, Abschnitt 3). Wird nur geladen,
 * wenn Herbal Brews installiert ist (siehe {@link Fremde}). Wirkung und Dauer stehen im Rezept, der Kessel schreibt sie in die Tasse.
 */
public final class Teekueche
{
    public static final String MOD = "herbalbrews";
    public static final List<String> TEES = List.of("hainbluetentee", "morcheltee", "ruebezahls_kraeutertee");
    private static final ResourceLocation TASSEN = ResourceLocation.fromNamespaceAndPath(MOD, "drink_block_entity");

    private Teekueche()
    {
    }

    public static void register(final IEventBus modBus)
    {
        final DeferredRegister.Blocks bloecke = DeferredRegister.createBlocks(Fremde.MOD_ID);
        final DeferredRegister.Items items = DeferredRegister.createItems(Fremde.MOD_ID);
        final List<DeferredBlock<Tasse>> alle = new ArrayList<>();
        for (final String name : TEES)
        {
            final DeferredBlock<Tasse> block = bloecke.register(name, () -> new Tasse(
                    BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS).noOcclusion().instabreak()));
            alle.add(block);
            // Naehrwert wie bei den Tees von Herbal Brews
            items.register(name, () -> new DrinkBlockItem(block.get(), new Item.Properties().food(
                    new FoodProperties.Builder().nutrition(2).saturationModifier(0.1f).alwaysEdible().build())));
        }
        bloecke.register(modBus);
        items.register(modBus);
        modBus.addListener((BlockEntityTypeAddBlocksEvent event) ->
                event.modify((key, typ) -> key.location().equals(TASSEN), alle.stream().map(DeferredBlock::get).toArray(Block[]::new)));
    }

    /** Eine einzelne Tasse auf dem Unterteller, kleiner als das Gedeck von Herbal Brews. */
    private static final class Tasse extends TeaCupBlock
    {
        private static final VoxelShape FORM = Block.box(4, 0, 4, 12, 6, 12);

        Tasse(final BlockBehaviour.Properties eigenschaften)
        {
            super(eigenschaften);
        }

        @Override
        public VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext ctx)
        {
            return FORM;
        }
    }
}
