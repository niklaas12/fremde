package fantasyserver.fremde.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Kurze Spruenge der Versetzten Tiere des Ends (docs/fremde/19-welle10c-end.md). Den Platz sucht {@link Wirrhirsch#platz}. */
public final class Endsprung
{
    private Endsprung()
    {
    }

    /** Setzt es dorthin, mit Funken an beiden Enden. Der Sturz zaehlt danach nicht mehr. */
    public static void versetze(final ServerLevel sl, final LivingEntity wer, final Vec3 ziel, final SoundEvent klang, final float tonhoehe)
    {
        final Vec3 her = wer.position();
        wer.stopRiding();
        wer.teleportTo(ziel.x, ziel.y, ziel.z);
        wer.setDeltaMovement(Vec3.ZERO);
        wer.hurtMarked = true;
        wer.resetFallDistance();
        for (final Vec3 v : new Vec3[] {her, ziel})
        {
            funken(sl, v, wer.getBbHeight());
            if (klang != null)
            {
                sl.playSound(null, v.x, v.y, v.z, klang, wer.getSoundSource(), 0.8f, tonhoehe + wer.getRandom().nextFloat() * 0.15f);
            }
        }
    }

    public static void funken(final ServerLevel sl, final Vec3 wo, final double hoch)
    {
        sl.sendParticles(ParticleTypes.REVERSE_PORTAL, wo.x, wo.y + hoch / 2, wo.z, 18, 0.25, hoch / 3, 0.25, 0.04);
        sl.sendParticles(ParticleTypes.PORTAL, wo.x, wo.y + hoch / 2, wo.z, 12, 0.2, hoch / 3, 0.2, 0.4);
    }
}
