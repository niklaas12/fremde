package fantasyserver.fremde.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;

/**
 * Verborgene und legendaere Arten (docs/fremde/03-bestiarium.md, Abschnitt 2.1).
 * <ul>
 *     <li>Zaehlen nicht fuer die Obergrenzen des Spawners und nicht fuers Zurueckdraengen ({@link #wild()} ist false).</li>
 *     <li>Verschwinden nicht, solange ein Spieler in der Naehe ist. Nach {@link #ABZUG_TICKS} ohne Spieler im Umkreis von
 *     {@link #NAEHE} Bloecken ziehen sie weiter.</li>
 * </ul>
 */
public interface SeltenesWesen extends FremdWesen
{
    int ABZUG_TICKS = 12_000;
    double NAEHE = 64;

    @Override
    default boolean wild()
    {
        return false;
    }

    /**
     * Zahme seltene Arten (Flusskiesler, Duenenfuchs) zaehlen nicht als "seltene Art in der Naehe": Sie sperren keine
     * Region und lassen das Schneehermelin nicht fiepen.
     */
    default boolean zahm()
    {
        return false;
    }

    /**
     * Merkt sich, wann zuletzt ein Spieler in der Naehe war. Ein Wesen, dessen Chunk lange entladen war, zieht beim
     * naechsten Tick weiter, wenn bis dahin kein Spieler nahe genug ist.
     */
    final class Verweilen
    {
        private long letzteNaehe = -1;

        /**
         * @return true, wenn das Wesen weiterziehen soll
         */
        public boolean tick(final Mob wesen)
        {
            if (wesen.level().isClientSide() || wesen.tickCount % 20 != 0 || wesen.hasCustomName())
            {
                return false;
            }
            final long jetzt = wesen.level().getGameTime();
            if (letzteNaehe < 0 || wesen.level().getNearestPlayer(wesen, NAEHE) != null)
            {
                letzteNaehe = jetzt;
                return false;
            }
            return jetzt - letzteNaehe > ABZUG_TICKS;
        }

        public void speichern(final CompoundTag tag)
        {
            tag.putLong("LetzteNaehe", letzteNaehe);
        }

        public void laden(final CompoundTag tag)
        {
            letzteNaehe = tag.contains("LetzteNaehe") ? tag.getLong("LetzteNaehe") : -1;
        }
    }

    /**
     * Verschwindet mit einem Schimmer.
     */
    static void weiterziehen(final Mob wesen)
    {
        if (wesen.level() instanceof ServerLevel level)
        {
            level.sendParticles(ParticleTypes.POOF, wesen.getX(), wesen.getY() + wesen.getBbHeight() / 2, wesen.getZ(), 20,
                    wesen.getBbWidth() / 2, wesen.getBbHeight() / 2, wesen.getBbWidth() / 2, 0.02);
        }
        wesen.discard();
    }
}
