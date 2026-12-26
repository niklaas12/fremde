package fantasyserver.fremde.drache;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.inhalt.Talisman;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;

/**
 * Drachenherz: Talisman ({@link Drachenblut}, "Drachenherz"), der sich Element und Stufe seines Drachen merkt. Daran waechst in Welle 8b der
 * eigene Drache (docs/fremde/13-echte-drachen.md, Abschnitt 5). Ohne Angabe gilt es als Herz irgendeines Drachen.
 */
public class Drachenherz extends Talisman
{
    private static final DeferredRegister<DataComponentType<?>> KOMPONENTEN = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, Fremde.MOD_ID);
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Herkunft>> HERKUNFT = KOMPONENTEN.register("drachenherz",
            () -> DataComponentType.<Herkunft>builder().persistent(Herkunft.CODEC)
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.fromCodec(Herkunft.CODEC)).build());

    public record Herkunft(Drachenelement element, Drachenstufe stufe)
    {
        public static final Codec<Herkunft> CODEC = RecordCodecBuilder.create(i -> i.group(
                Drachenelement.CODEC.fieldOf("element").forGetter(Herkunft::element),
                Drachenstufe.CODEC.fieldOf("stufe").forGetter(Herkunft::stufe)).apply(i, Herkunft::new));

        public Component name()
        {
            return Component.translatable("drache.fremde.stufe." + stufe.getSerializedName(), Drachenhort.typ(element).getDescription());
        }
    }

    public Drachenherz(final Properties eigenschaften)
    {
        super(eigenschaften);
    }

    public static void register(final IEventBus modBus)
    {
        KOMPONENTEN.register(modBus);
    }

    @Override
    public void appendHoverText(final ItemStack stack, final TooltipContext ctx, final List<Component> zeilen, final TooltipFlag flag)
    {
        final Herkunft von = stack.get(HERKUNFT);
        if (von != null)
        {
            zeilen.add(von.name().copy().withStyle(ChatFormatting.GOLD));
        }
        super.appendHoverText(stack, ctx, zeilen, flag);
    }
}
