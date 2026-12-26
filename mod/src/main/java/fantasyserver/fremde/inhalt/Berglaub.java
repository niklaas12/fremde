package fantasyserver.fremde.inhalt;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** Ruebezahls Laub (docs/fremde/10-kryptiden.md, Abschnitt 3.7): wie Holzspaene, aber je Blatt ein Goldbarren. */
public class Berglaub extends Holzspaene
{
    public Berglaub(final Properties eigenschaften)
    {
        super(eigenschaften);
    }

    @Override
    protected Item gold()
    {
        return Items.GOLD_INGOT;
    }

    @Override
    protected int menge(final net.minecraft.util.RandomSource zufall)
    {
        return 1;
    }
}
