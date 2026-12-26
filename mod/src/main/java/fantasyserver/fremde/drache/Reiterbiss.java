package fantasyserver.fremde.drache;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Der Biss auf Befehl des Reiters (linke Maustaste, docs/fremde/13-echte-drachen.md, Abschnitt 20). Er trifft, worauf der Reiter zeigt,
 * und dazu die Gegner im Weg, hoechstens {@link #HOECHSTENS}. Verschont bleiben Spieler, Dorfbewohner und zahme Tiere. Startwerte.
 */
public final class Reiterbiss
{
    /** Ticks zwischen zwei Bissen. */
    public static final int PAUSE = 16;
    /** So weit reicht das Maul ueber den Leib hinaus. */
    public static final double WEITE = 4;
    public static final int HOECHSTENS = 4;
    /** So weit sucht der Reiter ein Ziel fuer den Odem. */
    public static final double ZIEL_WEITE = 24;

    private Reiterbiss()
    {
    }

    /** Darf der Reiter dieses Wesen angreifen lassen, wenn er darauf zeigt? */
    public static boolean erlaubt(final Mob drache, final LivingEntity e)
    {
        return e != drache && e.isAlive() && !(e instanceof Player) && !(e instanceof AbstractVillager) && !e.hasPassenger(p -> p instanceof Player)
                && !fantasyserver.fremde.entity.Begleiter.zahmesTier(e) && !drache.isAlliedTo(e) && drache.getVehicle() != e;
    }

    /** Das Wesen, auf das der Reiter zeigt: das naechste an seiner Blicklinie. Je groesser es ist, desto weiter darf er danebenliegen. */
    public static Optional<LivingEntity> anvisiert(final ServerLevel level, final Mob drache, final Player reiter, final double weite)
    {
        final Vec3 auge = reiter.getEyePosition();
        final Vec3 blick = reiter.getLookAngle();
        return level.getEntitiesOfClass(LivingEntity.class, drache.getBoundingBox().inflate(weite), e -> erlaubt(drache, e)).stream()
                .filter(e -> e.getBoundingBox().inflate(1.2).clip(auge, auge.add(blick.scale(weite + drache.getBbWidth() + 4))).isPresent() && drache.hasLineOfSight(e))
                .min(Comparator.comparingDouble(drache::distanceToSqr));
    }

    /** Beisst zu. {@code feind} sind Wesen, die auch ungezielt getroffen werden. @return Anzahl der Getroffenen */
    public static int beissen(final ServerLevel level, final Mob drache, final Player reiter, final Predicate<LivingEntity> feind)
    {
        drache.swing(InteractionHand.MAIN_HAND, true);
        final LivingEntity ziel = anvisiert(level, drache, reiter, WEITE).orElse(null);
        final Vec3 vorn = Vec3.directionFromRotation(0, reiter.getYRot());
        final List<LivingEntity> getroffen = level.getEntitiesOfClass(LivingEntity.class, drache.getBoundingBox().inflate(WEITE), e -> e == ziel || erlaubt(drache, e) && feind.test(e)
                && e.position().subtract(drache.position()).multiply(1, 0, 1).normalize().dot(vorn) > 0.35 && drache.hasLineOfSight(e)).stream()
                .sorted(Comparator.comparing((LivingEntity e) -> e != ziel).thenComparingDouble(drache::distanceToSqr)).limit(HOECHSTENS).toList();
        int n = 0;
        for (final LivingEntity e : getroffen)
        {
            if (e.hurt(level.damageSources().mobAttack(drache), (float) drache.getAttributeValue(Attributes.ATTACK_DAMAGE)))
            {
                e.knockback(0.6, drache.getX() - e.getX(), drache.getZ() - e.getZ());
                n++;
            }
        }
        return n;
    }
}
