package fantasyserver.fremde.kompat;

import fantasyserver.fremde.Fremde;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.satisfy.brewery.core.block.BeverageBlock;
import net.satisfy.brewery.core.item.DrinkBlockItem;

import java.util.ArrayList;
import java.util.List;

/**
 * Anbindung an Let's Do Brauerei: registriert die Getraenke aus {@link Getraenk}. Wird nur geladen, wenn die Brauerei installiert
 * ist (siehe {@link Fremde}). Qualitaet, Reifung und Trunkenheit kommen von ihr.
 */
public final class Brauerei
{
    public static final String MOD = "brewery";
    private static final ResourceLocation LAGER = ResourceLocation.fromNamespaceAndPath(MOD, "storage");
    private static final ResourceLocation BETRUNKEN = ResourceLocation.fromNamespaceAndPath(MOD, "drunk");
    /** So viele stehen auf einem Block, wie bei den Getraenken der Brauerei. */
    private static final int JE_BLOCK = 3;
    /** Hoechste Verstaerkung, die die Brauerei vergibt. */
    private static final int HOECHSTENS = 5;

    private Brauerei()
    {
    }

    public static void register(final IEventBus modBus)
    {
        final DeferredRegister.Blocks bloecke = DeferredRegister.createBlocks(Fremde.MOD_ID);
        final DeferredRegister.Items items = DeferredRegister.createItems(Fremde.MOD_ID);
        final List<DeferredBlock<BeverageBlock>> alle = new ArrayList<>();
        for (final Getraenk g : Getraenk.values())
        {
            final DeferredBlock<BeverageBlock> block = bloecke.register(g.pfad(), () -> new BeverageBlock(
                    BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS).noOcclusion().instabreak(), JE_BLOCK));
            alle.add(block);
            items.register(g.pfad(), () -> new Trunk(g, block.get()));
        }
        bloecke.register(modBus);
        items.register(modBus);
        // Der Speicher der Brauerei muss unsere Bloecke kennen, sonst lassen sie sich nicht abstellen
        modBus.addListener((BlockEntityTypeAddBlocksEvent event) ->
                event.modify((key, typ) -> key.location().equals(LAGER), alle.stream().map(DeferredBlock::get).toArray(Block[]::new)));
    }

    /** Ein Getraenk: abstellbar, trinkbar, mit Qualitaet. */
    private static final class Trunk extends DrinkBlockItem
    {
        private final Getraenk art;

        Trunk(final Getraenk art, final Block block)
        {
            super(art.effekt(), art.dauer(), block, new Item.Properties());
            this.art = art;
        }

        @Override
        protected void applyEffects(final ItemStack stack, final Level level, final LivingEntity wer)
        {
            final Holder<MobEffect> rausch = art.stark() ? BuiltInRegistries.MOB_EFFECT.getHolder(BETRUNKEN).orElse(null) : null;
            final int vorher = rausch == null ? -1 : stufe(wer, rausch);
            super.applyEffects(stack, level, wer);
            // Nur wer davon ueberhaupt betrunken wird (Einstellung und Ruestung der Brauerei), wird es doppelt
            if (rausch != null && stufe(wer, rausch) > vorher)
            {
                final MobEffectInstance jetzt = wer.getEffect(rausch);
                wer.addEffect(new MobEffectInstance(rausch, jetzt.getDuration(), Math.min(HOECHSTENS, jetzt.getAmplifier() + 1), false, false));
            }
        }

        private static int stufe(final LivingEntity wer, final Holder<MobEffect> effekt)
        {
            final MobEffectInstance e = wer.getEffect(effekt);
            return e == null ? -1 : e.getAmplifier();
        }

        @Override
        public void appendHoverText(final ItemStack stack, final Item.TooltipContext ctx, final List<Component> zeilen, final TooltipFlag flag)
        {
            super.appendHoverText(stack, ctx, zeilen, flag);
            if (art.hinweis())
            {
                zeilen.add(Component.translatable("block.fremde." + art.pfad() + ".hinweis").withStyle(ChatFormatting.GRAY));
            }
        }
    }
}
