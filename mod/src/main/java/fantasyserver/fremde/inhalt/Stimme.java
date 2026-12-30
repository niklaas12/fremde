package fantasyserver.fremde.inhalt;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import fantasyserver.fremde.Fremde;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.util.ObfuscationReflectionHelper;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.lang.reflect.Method;

/**
 * Der Ruf eines Wesens im Stimmenglas (docs/fremde/16-welle10b-nether.md, Abschnitt 3): welches Wesen, welcher Klang, welche Tonhoehe.
 */
public record Stimme(ResourceLocation wesen, ResourceLocation klang, float hoehe)
{
    public static final Codec<Stimme> CODEC = RecordCodecBuilder.create(i -> i.group(
            ResourceLocation.CODEC.fieldOf("wesen").forGetter(Stimme::wesen),
            ResourceLocation.CODEC.fieldOf("klang").forGetter(Stimme::klang),
            Codec.FLOAT.optionalFieldOf("hoehe", 1f).forGetter(Stimme::hoehe)).apply(i, Stimme::new));
    private static final DeferredRegister<DataComponentType<?>> KOMPONENTEN = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, Fremde.MOD_ID);
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Stimme>> STIMME = KOMPONENTEN.register("stimme",
            () -> DataComponentType.<Stimme>builder().persistent(CODEC).networkSynchronized(ByteBufCodecs.fromCodec(CODEC)).build());
    /** In {@link Mob} geschuetzt. Ueber das Oeffnen per Access Transformer muessten es auch alle eigenen Klassen oeffnen. */
    private static final Method RUF = ObfuscationReflectionHelper.findMethod(Mob.class, "getAmbientSound");

    static void register(final IEventBus modBus)
    {
        KOMPONENTEN.register(modBus);
    }

    public Component name()
    {
        return BuiltInRegistries.ENTITY_TYPE.getOptional(wesen).map(t -> t.getDescription()).orElse(Component.literal(wesen.toString()));
    }

    /** Der Ruf dieses Wesens, oder {@code null}, wenn es keinen hat oder gerade schweigt. */
    public static Stimme von(final Mob mob)
    {
        try
        {
            final SoundEvent s = (SoundEvent) RUF.invoke(mob);
            return s == null ? null : new Stimme(BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()), s.getLocation(), mob.isBaby() ? 1.5f : 1f);
        }
        catch (final ReflectiveOperationException e)
        {
            Fremde.LOGGER.warn("Stimme von {} nicht lesbar", mob.getType(), e);
            return null;
        }
    }

    /** Rechtsklick mit dem Glas: Es merkt sich den Ruf. Als Ereignis, damit Dorfbewohner nicht stattdessen handeln. */
    static void onInteract(final PlayerInteractEvent.EntityInteract e)
    {
        final ItemStack stack = e.getItemStack();
        if (!stack.is(FremdeItems.STIMMENGLAS_ITEM.get()) || !(e.getTarget() instanceof Mob mob) || !mob.isAlive())
        {
            return;
        }
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.sidedSuccess(e.getLevel().isClientSide()));
        if (e.getLevel().isClientSide())
        {
            return;
        }
        final Stimme s = von(mob);
        if (s == null)
        {
            e.getEntity().displayClientMessage(Component.translatable("block.fremde.stimmenglas.schweigt", mob.getType().getDescription()), true);
            return;
        }
        final ItemStack voll = stack.copyWithCount(1);
        voll.set(STIMME.get(), s);
        // Kreative behalten sonst das alte Glas in der Hand und merken nichts
        e.getEntity().setItemInHand(e.getHand(), stack.getCount() == 1 ? voll : ItemUtils.createFilledResult(stack, e.getEntity(), voll, false));
        e.getLevel().playSound(null, mob.blockPosition(), SoundEvents.BOTTLE_FILL, SoundSource.PLAYERS, 0.8f, 1.3f);
        e.getEntity().displayClientMessage(Component.translatable("block.fremde.stimmenglas.gemerkt", s.name()), true);
    }
}
