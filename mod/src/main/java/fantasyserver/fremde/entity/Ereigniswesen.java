package fantasyserver.fremde.entity;

import fantasyserver.fremde.bestiarium.Bestiarium;
import net.minecraft.world.entity.Mob;

/**
 * Wesen, die nur ein Ereignis bringt ({@link fantasyserver.fremde.kryptid.Vorzeichen}, Ort "ereignis"): Rotauge, Brockengespenst,
 * Wilder Jaeger. Sie zaehlen nicht zu den Obergrenzen des Spawners.
 */
public interface Ereigniswesen extends FremdWesen
{
    /** Aus Ei oder Befehl, benannt oder festgesetzt: verschwindet nicht von selbst bei Tag oder nach Ablauf. */
    static boolean bleibt(final Mob mob)
    {
        return Bestiarium.kuenstlich(mob) || mob.isPersistenceRequired() || mob.hasCustomName();
    }
}
