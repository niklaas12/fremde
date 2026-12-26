package fantasyserver.fremde.inhalt;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Unkenkrone (Unkenkoenig): Wer sie bei sich traegt, hat Glueck (besserer Loot aus Kisten und beim Angeln). Startwerte. */
public class Unkenkrone extends Item
{
    public static final int GLUECK_TICKS = 220;

    public Unkenkrone(final Properties eigenschaften)
    {
        super(eigenschaften.stacksTo(1));
    }

    @Override
    public void inventoryTick(final ItemStack stack, final Level level, final Entity traeger, final int platz, final boolean gewaehlt)
    {
        if (!level.isClientSide() && traeger instanceof Player p && level.getGameTime() % 100 == 0)
        {
            p.addEffect(new MobEffectInstance(MobEffects.LUCK, GLUECK_TICKS, 0, true, false, true));
        }
    }
}
