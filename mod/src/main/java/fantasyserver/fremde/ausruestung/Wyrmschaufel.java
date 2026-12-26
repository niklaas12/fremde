package fantasyserver.fremde.ausruestung;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Schaufel aus dem Horn eines Wyrms: graebt 3 mal 3 wie der {@link Riesenhammer}, geduckt nur einen Block. */
public class Wyrmschaufel extends ShovelItem
{
    public Wyrmschaufel(final Tier stufe, final Properties eigenschaften)
    {
        super(stufe, eigenschaften);
    }

    @Override
    public float getDestroySpeed(final ItemStack stack, final BlockState zustand)
    {
        final float t = super.getDestroySpeed(stack, zustand);
        return t > 1f ? t * Riesenhammer.TEMPO : t;
    }

    @Override
    public boolean mineBlock(final ItemStack stack, final Level level, final BlockState zustand, final BlockPos pos, final LivingEntity wer)
    {
        final boolean ergebnis = super.mineBlock(stack, level, zustand, pos, wer);
        Riesenhammer.flaeche(stack, level, zustand, pos, wer, BlockTags.MINEABLE_WITH_SHOVEL);
        return ergebnis;
    }
}
