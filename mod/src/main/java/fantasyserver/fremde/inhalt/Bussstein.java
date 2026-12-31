package fantasyserver.fremde.inhalt;

import fantasyserver.fremde.fuerst.Last;
import fantasyserver.fremde.fuerst.Suendenbruch;
import fantasyserver.fremde.welt.Ringe;
import fantasyserver.fremde.welt.Welt;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Bussstein: In der Verdammnis zieht er dorthin, wo der Suendenbock liegt. Verbraucht wird er erst in dessen Schale. */
public class Bussstein extends Talisman
{
    public static final int PAUSE = 100;
    private static final String[] RICHTUNGEN = {"s", "sw", "w", "nw", "n", "no", "o", "so"};

    public Bussstein(final Properties eigenschaften)
    {
        super(eigenschaften);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(final Level level, final Player p, final InteractionHand hand)
    {
        final ItemStack stack = p.getItemInHand(hand);
        if (Welt.von(level) != Welt.NETHER)
        {
            return super.use(level, p, hand);
        }
        p.getCooldowns().addCooldown(this, PAUSE);
        if (level instanceof ServerLevel sl)
        {
            p.displayClientMessage(spuere(sl, p), true);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    private static Component spuere(final ServerLevel sl, final Player p)
    {
        if (Ringe.ring(Ringe.ringWert(sl, p.blockPosition())) < 4)
        {
            return Component.translatable("item.fremde.bussstein.tiefer");
        }
        final BlockPos ziel = Suendenbruch.naechster(sl, p.blockPosition());
        if (ziel == null)
        {
            return Component.translatable("item.fremde.bussstein.still");
        }
        final Vec3 d = new Vec3(ziel.getX() + 0.5 - p.getX(), 0, ziel.getZ() + 0.5 - p.getZ());
        final Vec3 v = d.normalize();
        for (int i = 2; i < 12; i++)
        {
            sl.sendParticles(Last.ZORN.staub(), p.getX() + v.x * i * 0.7, p.getEyeY() - 0.3, p.getZ() + v.z * i * 0.7, 2, 0.05, 0.05, 0.05, 0);
        }
        sl.playSound(null, p.blockPosition(), SoundEvents.CHAIN_STEP, SoundSource.PLAYERS, 1f, 0.6f);
        // 0 Grad ist Sueden, es geht im Uhrzeigersinn
        final int r = Math.floorMod(Math.round((float) (Math.toDegrees(Math.atan2(-d.x, d.z)) / 45)), 8);
        return Component.translatable("item.fremde.bussstein.zieht", Component.translatable("richtung.fremde." + RICHTUNGEN[r]), (int) (Math.round(d.length() / 50) * 50));
    }
}
