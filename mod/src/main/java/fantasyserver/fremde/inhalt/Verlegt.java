package fantasyserver.fremde.inhalt;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Verlegt, der Zorn der Schratzeln (docs/fremde/10-kryptiden.md, Abschnitt 3.2): Alle {@link #INTERVALL} Ticks tauschen zwei
 * Plaetze im Inventar (ohne Ruestung und Nebenhand) ihren Inhalt. Mindestens einer ist belegt. Startwert: 3 Minuten.
 */
public class Verlegt extends MobEffect
{
    public static final int INTERVALL = 3600;

    public Verlegt()
    {
        super(MobEffectCategory.HARMFUL, 0x8a7a66);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(final int dauer, final int stufe)
    {
        return dauer % INTERVALL == 0;
    }

    @Override
    public boolean applyEffectTick(final LivingEntity wer, final int stufe)
    {
        if (wer instanceof Player p && !p.level().isClientSide())
        {
            vertausche(p);
        }
        return true;
    }

    /** Vertauscht zwei Plaetze, liefert false, wenn das Inventar leer ist. */
    public static boolean vertausche(final Player p)
    {
        final Inventory inv = p.getInventory();
        final List<Integer> belegt = new ArrayList<>();
        for (int i = 0; i < inv.items.size(); i++)
        {
            if (!inv.items.get(i).isEmpty())
            {
                belegt.add(i);
            }
        }
        if (belegt.isEmpty())
        {
            return false;
        }
        final int a = belegt.get(p.getRandom().nextInt(belegt.size()));
        int b = p.getRandom().nextInt(inv.items.size() - 1);
        if (b >= a)
        {
            b++;
        }
        final ItemStack sa = inv.items.get(a);
        inv.items.set(a, inv.items.get(b));
        inv.items.set(b, sa);
        inv.setChanged();
        return true;
    }
}
