package fantasyserver.fremde.inhalt;

import fantasyserver.fremde.fuerst.UnfertigeStadt;
import fantasyserver.fremde.welt.Ringe;
import fantasyserver.fremde.welt.Welt;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Altes Lot: Im Vergessen haengt es schief, zur naechsten unfertigen Stadt hin. Verbraucht wird es erst an deren Grundstein. */
public class AltesLot extends Item
{
    public static final int PAUSE = 100;
    private static final String[] RICHTUNGEN = {"s", "sw", "w", "nw", "n", "no", "o", "so"};

    public AltesLot(final Properties eigenschaften)
    {
        super(eigenschaften);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(final Level level, final Player p, final InteractionHand hand)
    {
        final ItemStack stack = p.getItemInHand(hand);
        if (Welt.von(level) != Welt.END)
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

    @Override
    public void appendHoverText(final ItemStack stack, final TooltipContext ctx, final List<Component> zeilen, final TooltipFlag art)
    {
        super.appendHoverText(stack, ctx, zeilen, art);
        zeilen.add(Component.translatable("item.fremde.altes_lot.hinweis").withStyle(ChatFormatting.GRAY));
    }

    private static Component spuere(final ServerLevel sl, final Player p)
    {
        if (Ringe.ring(Ringe.ringWert(sl, p.blockPosition())) < 4)
        {
            return Component.translatable("item.fremde.altes_lot.tiefer");
        }
        final BlockPos ziel = UnfertigeStadt.naechste(sl, p.blockPosition());
        if (ziel == null)
        {
            return Component.translatable("item.fremde.altes_lot.still");
        }
        final Vec3 d = new Vec3(ziel.getX() + 0.5 - p.getX(), 0, ziel.getZ() + 0.5 - p.getZ());
        final Vec3 v = d.normalize();
        for (int i = 2; i < 12; i++)
        {
            sl.sendParticles(ParticleTypes.END_ROD, p.getX() + v.x * i * 0.7, p.getEyeY() - 0.3, p.getZ() + v.z * i * 0.7, 2, 0.05, 0.05, 0.05, 0);
        }
        sl.playSound(null, p.blockPosition(), SoundEvents.CHAIN_HIT, SoundSource.PLAYERS, 1f, 0.6f);
        // 0 Grad ist Sueden, es geht im Uhrzeigersinn
        final int r = Math.floorMod(Math.round((float) (Math.toDegrees(Math.atan2(-d.x, d.z)) / 45)), 8);
        return Component.translatable("item.fremde.altes_lot.zieht", Component.translatable("richtung.fremde." + RICHTUNGEN[r]), (int) (Math.round(d.length() / 50) * 50));
    }
}
