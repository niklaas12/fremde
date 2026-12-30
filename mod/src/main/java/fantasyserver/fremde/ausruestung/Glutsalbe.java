package fantasyserver.fremde.ausruestung;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/** Glutsalbe: {@link #DAUER} Ticks Feuerschutz ohne Braustand (docs/fremde/16-welle10b-nether.md, Abschnitt 3). Die Schuessel bleibt. */
public class Glutsalbe extends Item
{
    public static final int DAUER = 3600;

    public Glutsalbe(final Properties eigenschaften)
    {
        super(eigenschaften);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(final Level level, final Player p, final InteractionHand hand)
    {
        return ItemUtils.startUsingInstantly(level, p, hand);
    }

    @Override
    public int getUseDuration(final ItemStack stack, final LivingEntity wer)
    {
        return 32;
    }

    @Override
    public UseAnim getUseAnimation(final ItemStack stack)
    {
        return UseAnim.EAT;
    }

    @Override
    public SoundEvent getEatingSound()
    {
        return SoundEvents.HONEY_BLOCK_SLIDE;
    }

    @Override
    public ItemStack finishUsingItem(final ItemStack stack, final Level level, final LivingEntity wer)
    {
        if (!level.isClientSide())
        {
            wer.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, DAUER));
            wer.clearFire();
        }
        if (!(wer instanceof Player p))
        {
            stack.shrink(1);
            return stack;
        }
        return ItemUtils.createFilledResult(stack, p, new ItemStack(Items.BOWL));
    }
}
