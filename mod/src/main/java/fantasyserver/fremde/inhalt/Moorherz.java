package fantasyserver.fremde.inhalt;

import fantasyserver.fremde.Fremde;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.biome.Biome;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.List;

/**
 * Moorherz (Moorgaenger, selten). Wer es im Curios-Slot "Talisman" oder in der Nebenhand traegt, kann im Wasser von
 * Sumpfbiomen ({@code #fremde:sumpf}) atmen. Ohne Curios wirkt es nur in der Nebenhand.
 */
public class Moorherz extends Item
{
    public static final TagKey<Biome> SUMPF = TagKey.create(Registries.BIOME, Fremde.id("sumpf"));
    /** Dauer der Wasseratmung, alle {@link #TAKT} Ticks aufgefrischt. */
    public static final int DAUER = 300;
    public static final int TAKT = 20;
    private static final boolean CURIOS = ModList.get() != null && ModList.get().isLoaded("curios");

    public Moorherz(final Properties eigenschaften)
    {
        super(eigenschaften);
    }

    @Override
    public void appendHoverText(final ItemStack stack, final TooltipContext ctx, final List<Component> zeilen, final TooltipFlag flag)
    {
        zeilen.add(Component.translatable("item.fremde.moorherz.hinweis").withStyle(ChatFormatting.GRAY));
    }

    /** Ob der Spieler ein Moorherz traegt (Nebenhand oder Curios-Talisman). */
    public static boolean traegt(final Player spieler)
    {
        if (spieler.getOffhandItem().is(FremdeItems.MOORHERZ.get()))
        {
            return true;
        }
        return CURIOS && CuriosAnbindung.traegt(spieler, FremdeItems.MOORHERZ.get());
    }

    /** Ob das Moorherz hier wirkt: getragen, im Wasser, im Sumpf. */
    public static boolean wirkt(final Player spieler)
    {
        return spieler.isInWater() && spieler.level().getBiome(spieler.blockPosition()).is(SUMPF) && traegt(spieler);
    }

    public static void onPlayerTick(final PlayerTickEvent.Post event)
    {
        final Player spieler = event.getEntity();
        if (spieler.level().isClientSide() || spieler.tickCount % TAKT != 0 || !wirkt(spieler))
        {
            return;
        }
        spieler.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, DAUER, 0, true, true));
    }
}
