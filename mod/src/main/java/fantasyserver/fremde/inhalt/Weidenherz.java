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
 * Weidenherz (Weidenmutter). Wer es im Curios-Slot "Talisman" oder in der Nebenhand traegt, regeneriert in Naturbiomen
 * ({@code #fremde:natur}: Waelder, Taiga, Sumpf, Ebene, Savanne) langsam Leben (Regeneration I).
 */
public class Weidenherz extends Item
{
    public static final TagKey<Biome> NATUR = TagKey.create(Registries.BIOME, Fremde.id("natur"));
    public static final int TAKT = 40;
    public static final int DAUER = 60;
    private static final boolean CURIOS = ModList.get() != null && ModList.get().isLoaded("curios");

    public Weidenherz(final Properties eigenschaften)
    {
        super(eigenschaften);
    }

    @Override
    public void appendHoverText(final ItemStack stack, final TooltipContext ctx, final List<Component> zeilen, final TooltipFlag flag)
    {
        zeilen.add(Component.translatable("item.fremde.weidenherz.hinweis").withStyle(ChatFormatting.GRAY));
    }

    public static boolean traegt(final Player spieler)
    {
        if (spieler.getOffhandItem().is(FremdeItems.WEIDENHERZ.get()))
        {
            return true;
        }
        return CURIOS && CuriosAnbindung.traegt(spieler, FremdeItems.WEIDENHERZ.get());
    }

    /** Ob das Weidenherz hier wirkt: getragen, in einem Naturbiom. */
    public static boolean wirkt(final Player spieler)
    {
        return spieler.level().getBiome(spieler.blockPosition()).is(NATUR) && traegt(spieler);
    }

    public static void onPlayerTick(final PlayerTickEvent.Post event)
    {
        final Player spieler = event.getEntity();
        if (spieler.level().isClientSide() || spieler.tickCount % TAKT != 0 || !wirkt(spieler))
        {
            return;
        }
        spieler.addEffect(new MobEffectInstance(MobEffects.REGENERATION, DAUER, 0, true, true));
    }
}
