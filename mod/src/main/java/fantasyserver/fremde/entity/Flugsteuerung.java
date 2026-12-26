package fantasyserver.fremde.entity;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.phys.Vec3;

/**
 * Flug mit direkter Geschwindigkeitssteuerung (wie das Phantom) fuer Windreisser, Sturmfalke und Wolkenrochen: schnell
 * genug fuer Sturzfluege auf Fliegende. Etwa 70 % von Fluggeschwindigkeit mal Tempo kommen nach der Luftreibung an.
 * Das Wesen dreht sich in Flugrichtung und neigt sich beim Steigen und Sinken. Stoesst es unterwegs an einen Hang oder Baum, steigt es
 * darueber hinweg.
 */
public final class Flugsteuerung extends MoveControl
{
    /** Erst ab so viel waagerechtem Weg (quadriert) weicht es nach oben aus: Kurz davor kann das Ziel selbst an der Wand sein. */
    private static final double AUSWEICHEN_AB = 4;
    /** Unter diesem waagerechten Tempo (quadriert) behaelt es seine Richtung, sonst kreiselt es beim senkrechten Steigen und Sinken. */
    private static final double DREHEN_AB = 4.0E-4;

    public Flugsteuerung(final Mob mob)
    {
        super(mob);
    }

    @Override
    public void tick()
    {
        mob.setZza(0);
        mob.setXxa(0);
        mob.setYya(0);
        if (operation != Operation.MOVE_TO)
        {
            mob.setDeltaMovement(mob.getDeltaMovement().scale(0.9));
            return;
        }
        final Vec3 weg = new Vec3(wantedX - mob.getX(), wantedY - mob.getY(), wantedZ - mob.getZ());
        final double laenge = weg.length();
        if (laenge < 0.3)
        {
            operation = Operation.WAIT;
            return;
        }
        final double tempo = speedModifier * mob.getAttributeValue(Attributes.FLYING_SPEED);
        Vec3 soll = weg.scale(Math.min(tempo, laenge) / laenge);
        if (mob.horizontalCollision && weg.horizontalDistanceSqr() > AUSWEICHEN_AB)
        {
            soll = new Vec3(soll.x, Math.max(soll.y, tempo * 0.6), soll.z);
        }
        final Vec3 neu = mob.getDeltaMovement().add(soll.subtract(mob.getDeltaMovement()).scale(0.25));
        mob.setDeltaMovement(neu);
        if (neu.horizontalDistanceSqr() > DREHEN_AB)
        {
            final float gier = (float) (Mth.atan2(neu.z, neu.x) * Mth.RAD_TO_DEG) - 90f;
            mob.setYRot(rotlerp(mob.getYRot(), gier, 20f));
        }
        mob.yBodyRot = mob.getYRot();
        mob.yHeadRot = mob.getYRot();
        final double waagerecht = Math.sqrt(neu.x * neu.x + neu.z * neu.z);
        mob.setXRot(rotlerp(mob.getXRot(), (float) (-Mth.atan2(neu.y, waagerecht) * Mth.RAD_TO_DEG), 10f));
    }
}
