package fantasyserver.fremde.ausruestung;

import fantasyserver.fremde.inhalt.Fuerstenschatz;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Spuerzahn aus einem Schlingerzahn: Wer schleicht und still steht, spuert Schritte wie der Seelenschlinger. Was sich in {@link #UMKREIS} Bloecken
 * auf dem Boden bewegt, leuchtet kurz auf. Spieler nicht.
 */
public final class Spuerzahn
{
    public static final double UMKREIS = 16;
    private static final int LEUCHTET = 30;
    private static final Map<Player, Vec3> STAND = new WeakHashMap<>();

    private Spuerzahn()
    {
    }

    /** Alle 10 Ticks, nur auf dem Server. @return wie viele er spuert */
    public static int spuere(final Player p)
    {
        if (!p.isShiftKeyDown() || !Fuerstenschatz.traegt(p, Ausruestung.SPUERZAHN.get()))
        {
            STAND.remove(p);
            return 0;
        }
        final Vec3 vorher = STAND.put(p, p.position());
        if (vorher == null || vorher.distanceToSqr(p.position()) > 0.01)
        {
            return 0;
        }
        int n = 0;
        for (final Mob m : p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(UMKREIS), m -> m.onGround() && m.distanceTo(p) <= UMKREIS
                && m.getDeltaMovement().horizontalDistanceSqr() > 4.0E-4))
        {
            m.addEffect(new MobEffectInstance(MobEffects.GLOWING, LEUCHTET, 0, false, false), p);
            n++;
        }
        return n;
    }

    static void zuruecksetzen()
    {
        STAND.clear();
    }
}
