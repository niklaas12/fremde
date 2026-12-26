package fantasyserver.fremde.inhalt;

import fantasyserver.fremde.welt.Spielzeit;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Holzspaene der Holzweibel (docs/fremde/10-kryptiden.md, Abschnitt 3.2): Beim naechsten Tageswechsel (Spieltag der Fremde)
 * werden sie im Inventar zu {@link #GOLD_MIN} bis {@link #GOLD_MAX} Goldklumpen je Span. Weggeworfene Spaene bleiben Spaene.
 */
public class Holzspaene extends Item
{
    public static final int GOLD_MIN = 2;
    public static final int GOLD_MAX = 4;
    private static final String TAG = "Spieltag";

    public Holzspaene(final Properties eigenschaften)
    {
        super(eigenschaften);
    }

    /** Wozu ein Stueck wird. */
    protected Item gold()
    {
        return Items.GOLD_NUGGET;
    }

    /** Wie viel Gold aus einem Stueck wird. */
    protected int menge(final net.minecraft.util.RandomSource zufall)
    {
        return GOLD_MIN + zufall.nextInt(GOLD_MAX - GOLD_MIN + 1);
    }

    /** Spaene, geschenkt an diesem Spieltag. */
    public static ItemStack neu(final long spieltag, final int anzahl)
    {
        return neu(FremdeItems.HOLZSPAENE.get(), spieltag, anzahl);
    }

    public static ItemStack neu(final Holzspaene was, final long spieltag, final int anzahl)
    {
        final ItemStack s = new ItemStack(was, anzahl);
        final CompoundTag t = new CompoundTag();
        t.putLong(TAG, spieltag);
        s.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
        return s;
    }

    /** Spieltag, an dem die Spaene geschenkt wurden, sonst -1. */
    public static long spieltag(final ItemStack s)
    {
        final CustomData d = s.get(DataComponents.CUSTOM_DATA);
        return d != null && d.contains(TAG) ? d.copyTag().getLong(TAG) : -1;
    }

    @Override
    public void inventoryTick(final ItemStack stack, final Level level, final Entity wer, final int platz, final boolean gewaehlt)
    {
        if (!(level instanceof ServerLevel sl) || !(wer instanceof Player p) || level.getGameTime() % 20 != 0)
        {
            return;
        }
        final long heute = Spielzeit.spieltag(sl.getServer());
        final long tag = spieltag(stack);
        if (tag < 0)
        {
            final CompoundTag t = new CompoundTag();
            t.putLong(TAG, heute);
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
        }
        else if (heute > tag)
        {
            verwandle(p, stack);
        }
    }

    /** Die Spaene werden zu Gold (oeffentlich fuer Tests). */
    public static void verwandle(final Player p, final ItemStack stack)
    {
        if (!(stack.getItem() instanceof Holzspaene art))
        {
            return;
        }
        int gold = 0;
        for (int i = 0; i < stack.getCount(); i++)
        {
            gold += art.menge(p.getRandom());
        }
        stack.setCount(0);
        final ItemStack klumpen = new ItemStack(art.gold(), gold);
        if (!p.getInventory().add(klumpen))
        {
            p.drop(klumpen, false);
        }
        p.displayClientMessage(Component.translatable(art.getDescriptionId() + ".gold").withStyle(ChatFormatting.GOLD), true);
    }

    @Override
    public void appendHoverText(final ItemStack stack, final TooltipContext ctx, final List<Component> zeilen, final TooltipFlag flag)
    {
        zeilen.add(Component.translatable(getDescriptionId() + ".hinweis").withStyle(ChatFormatting.GRAY));
    }
}
