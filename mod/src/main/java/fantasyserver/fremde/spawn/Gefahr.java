package fantasyserver.fremde.spawn;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;

/**
 * Was als feindlich gilt, wenn jemand davor warnt (Rauchfalter, Falterlaterne). Wer von sich aus nichts tut, etwa ein ruhiger
 * Zombifizierter Piglin oder ein Enderman, zaehlt erst, wenn er ein Ziel hat.
 */
public final class Gefahr
{
    private Gefahr()
    {
    }

    public static boolean feindlich(final Mob m)
    {
        return m.isAlive() && m instanceof Enemy && !(m instanceof NeutralMob && m.getTarget() == null);
    }

    /** Der naechste Feindliche in diesem Umkreis, auch hinter Waenden. Oder null. */
    public static Mob naechste(final Level level, final Vec3 ort, final double weit)
    {
        return level.getEntitiesOfClass(Mob.class, AABB.ofSize(ort, weit * 2, weit * 2, weit * 2), m -> feindlich(m) && m.distanceToSqr(ort) < weit * weit)
                .stream().min(Comparator.comparingDouble((LivingEntity m) -> m.distanceToSqr(ort))).orElse(null);
    }
}
