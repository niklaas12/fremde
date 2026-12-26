package fantasyserver.fremde.inhalt;

import fantasyserver.fremde.entity.FremdWesen;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Fluesterstaub (Fluesterer). In die Luft geworfen, leuchten alle Wesen der Fremde und alle Monster im Umkreis von
 * {@link #RADIUS} Bloecken {@link #DAUER} Ticks lang auf, auch durch Waende. Auch Fluesterer werden so sichtbar.
 */
public class Fluesterstaub extends Item
{
    public static final double RADIUS = 24;
    public static final int DAUER = 200;
    public static final int ABKLINGEN = 400;

    public Fluesterstaub(final Properties eigenschaften)
    {
        super(eigenschaften);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(final Level level, final Player spieler, final InteractionHand hand)
    {
        final ItemStack stack = spieler.getItemInHand(hand);
        if (level instanceof ServerLevel sl)
        {
            streuen(sl, spieler);
            stack.consume(1, spieler);
        }
        spieler.getCooldowns().addCooldown(this, ABKLINGEN);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    /**
     * Laesst die Wesen um den Spieler leuchten.
     *
     * @return Anzahl der leuchtenden Wesen
     */
    public static int streuen(final ServerLevel level, final Player spieler)
    {
        final List<LivingEntity> wesen = level.getEntitiesOfClass(LivingEntity.class, spieler.getBoundingBox().inflate(RADIUS),
                e -> e != spieler && e.isAlive() && (e instanceof FremdWesen || e instanceof Enemy) && e.distanceTo(spieler) <= RADIUS);
        for (final LivingEntity e : wesen)
        {
            e.addEffect(new MobEffectInstance(MobEffects.GLOWING, DAUER, 0, false, false), spieler);
        }
        level.sendParticles(ParticleTypes.ASH, spieler.getX(), spieler.getY() + 1.5, spieler.getZ(), 60, 2, 1, 2, 0.02);
        level.playSound(null, spieler.blockPosition(), FremdeSounds.FLUESTERSTAUB.get(), SoundSource.PLAYERS, 1f, 1f);
        return wesen.size();
    }

    @Override
    public void appendHoverText(final ItemStack stack, final TooltipContext ctx, final List<Component> zeilen, final TooltipFlag flag)
    {
        zeilen.add(Component.translatable("item.fremde.fluesterstaub.hinweis").withStyle(ChatFormatting.GRAY));
    }
}
