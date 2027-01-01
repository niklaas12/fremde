package fantasyserver.fremde.ausruestung;

import fantasyserver.fremde.entity.Abgrundwal;
import java.util.Comparator;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Abgrundhorn aus Abgrundtran: An einer Kante geblasen ruft es den naechsten {@link Abgrundwal}. Er traegt einen in Blickrichtung zur naechsten Insel. */
public class Abgrundhorn extends Item
{
    public static final double HOERT = 160;
    public static final int ABKLING = 600;

    public Abgrundhorn(final Properties eigenschaften)
    {
        super(eigenschaften);
    }

    /** Ist vor ihm Leere, in der ein Wal Platz hat? */
    public static boolean anDerKante(final Player p)
    {
        final Vec3 vorn = Vec3.directionFromRotation(0, p.getYRot());
        final Level level = p.level();
        for (int d = 3; d <= 7; d += 2)
        {
            final Vec3 v = p.position().add(vorn.scale(d));
            if (level.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(v.x), (int) Math.floor(v.z)) > p.getY() - 6)
            {
                return false;
            }
        }
        return true;
    }

    /** @return der Wal, der kommt, oder {@code null} */
    public static Abgrundwal rufe(final ServerLevel sl, final Player p)
    {
        return sl.getEntitiesOfClass(Abgrundwal.class, p.getBoundingBox().inflate(HOERT), Abgrundwal::isAlive).stream().sorted(Comparator.comparingDouble(p::distanceToSqr)).filter(w -> w.komm(p))
                .findFirst().orElse(null);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(final Level level, final Player p, final InteractionHand hand)
    {
        final ItemStack stack = p.getItemInHand(hand);
        if (!(level instanceof ServerLevel sl))
        {
            return InteractionResultHolder.consume(stack);
        }
        if (!anDerKante(p))
        {
            p.displayClientMessage(Component.translatable("item.fremde.abgrundhorn.kante"), true);
            return InteractionResultHolder.fail(stack);
        }
        sl.playSound(null, p.blockPosition(), SoundEvents.GOAT_HORN_SOUND_VARIANTS.get(3).value(), SoundSource.PLAYERS, 3f, 0.6f);
        final boolean kommt = rufe(sl, p) != null;
        p.displayClientMessage(Component.translatable(kommt ? "item.fremde.abgrundhorn.kommt" : "item.fremde.abgrundhorn.stille"), true);
        p.getCooldowns().addCooldown(this, kommt ? ABKLING : 100);
        if (kommt)
        {
            stack.hurtAndBreak(1, p, LivingEntity.getSlotForHand(hand));
        }
        return InteractionResultHolder.consume(stack);
    }
}
