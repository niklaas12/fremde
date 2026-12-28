package fantasyserver.fremde.drache;

import fantasyserver.fremde.Config;
import fantasyserver.fremde.entity.EchterDrache;
import fantasyserver.fremde.fuerst.Bossregeln;
import fantasyserver.fremde.spawn.Staerke;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Erstgeborene setzen nach, wie die Bosse aus Kataklysmen: Zusaetzlich zu ihrem Angriff schlagen drei weisse Kreise kurz nacheinander ein,
 * abwechselnd dort, wohin ein Spieler laeuft, und dort, wo er gerade ist. Nur geradeaus zu laufen hilft also nicht.
 */
public final class Nachsetzen
{
    public static final int WARNUNG = 18;
    public static final double RADIUS = 2.4;
    /** Anteil an seinem Biss. */
    public static final float SCHADEN = 0.35f;
    private static final int TAKT = 10;
    private static final DustParticleOptions WEISS = new DustParticleOptions(new Vector3f(1f, 1f, 1f), 1.4f);

    private static final class Lauf
    {
        private Vec3 ort;
        private Vec3 tempo = Vec3.ZERO;
    }

    private record Kreis(Vec3 ort, long schlag)
    {
    }

    private final EchterDrache drache;
    private final Map<UUID, Lauf> laeufe = new HashMap<>();
    private final List<Kreis> kreise = new ArrayList<>();
    private long naechstes = -1;
    private int offen;
    private long offenAb;

    public Nachsetzen(final EchterDrache drache)
    {
        this.drache = drache;
    }

    /** @param ruht er tut gerade etwas, das volle Aufmerksamkeit verlangt. Angekuendigte Kreise schlagen trotzdem ein */
    public void tick(final ServerLevel level, final List<ServerPlayer> gegner, final boolean ruht)
    {
        final long jetzt = level.getGameTime();
        merke(gegner);
        schlage(level, gegner, jetzt);
        final int abstand = (int) Math.round(Staerke.stufenWert(Config.ERST_NACHSETZEN.get(), Staerke.stufe(drache), 0) * 20);
        if (abstand <= 0 || gegner.isEmpty() || ruht)
        {
            offen = 0;
            naechstes = Math.max(naechstes, jetzt + 40);
            return;
        }
        if (naechstes < 0)
        {
            naechstes = jetzt + abstand;
        }
        if (jetzt >= naechstes)
        {
            naechstes = jetzt + abstand;
            offen = 3;
            offenAb = jetzt;
            level.playSound(null, drache.blockPosition(), SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.HOSTILE, 1.5f, 1.4f);
        }
        if (offen > 0 && jetzt >= offenAb)
        {
            final boolean voraus = offen != 2;
            offen--;
            offenAb = jetzt + TAKT;
            gegner.forEach(p -> lege(level, p, voraus));
        }
    }

    private void merke(final List<ServerPlayer> gegner)
    {
        laeufe.keySet().removeIf(id -> gegner.stream().noneMatch(p -> p.getUUID().equals(id)));
        for (final ServerPlayer p : gegner)
        {
            final Lauf l = laeufe.computeIfAbsent(p.getUUID(), id -> new Lauf());
            final Vec3 d = l.ort == null ? Vec3.ZERO : p.position().subtract(l.ort).multiply(1, 0, 1);
            // Teleport oder Perle: kein Lauf
            l.tempo = d.length() > 2 ? Vec3.ZERO : l.tempo.scale(0.7).add(d.scale(0.3));
            l.ort = p.position();
        }
    }

    private void lege(final ServerLevel level, final ServerPlayer p, final boolean voraus)
    {
        Vec3 ziel = p.position();
        final Lauf l = laeufe.get(p.getUUID());
        if (voraus && l != null)
        {
            final Vec3 v = l.tempo.scale(WARNUNG);
            ziel = ziel.add(v.length() > 8 ? v.normalize().scale(8) : v);
        }
        final Vec3 boden = boden(level, ziel);
        kreise.add(new Kreis(boden != null ? boden : p.position(), level.getGameTime() + WARNUNG));
    }

    /** Die Oberflaeche nahe dieser Hoehe, null in einer Wand oder ueber einem Abgrund. */
    private static Vec3 boden(final ServerLevel level, final Vec3 bei)
    {
        for (int dy = 2; dy >= -4; dy--)
        {
            final BlockPos p = BlockPos.containing(bei.x, bei.y + dy, bei.z);
            if (level.getBlockState(p).getCollisionShape(level, p).isEmpty() && !level.getBlockState(p.below()).getCollisionShape(level, p.below()).isEmpty())
            {
                return new Vec3(bei.x, p.getY(), bei.z);
            }
        }
        return null;
    }

    private void schlage(final ServerLevel level, final List<ServerPlayer> gegner, final long jetzt)
    {
        for (final Iterator<Kreis> i = kreise.iterator(); i.hasNext(); )
        {
            final Kreis k = i.next();
            if (jetzt < k.schlag)
            {
                if ((k.schlag - jetzt) % 3 == 0)
                {
                    Bossregeln.ring(level, null, WEISS, k.ort, RADIUS);
                }
                continue;
            }
            i.remove();
            level.sendParticles(drache.element().teilchen(), k.ort.x, k.ort.y + 0.4, k.ort.z, 30, 1.1, 0.4, 1.1, 0.08);
            level.sendParticles(ParticleTypes.POOF, k.ort.x, k.ort.y + 0.3, k.ort.z, 8, 0.9, 0.2, 0.9, 0.03);
            level.playSound(null, BlockPos.containing(k.ort), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 0.7f, 1.6f);
            for (final ServerPlayer p : gegner)
            {
                if (p.isAlive() && Math.abs(p.getY() - k.ort.y) < 2.4 && p.position().subtract(k.ort).horizontalDistance() <= RADIUS)
                {
                    // Auch kurz nach einem anderen Treffer
                    p.invulnerableTime = 0;
                    p.hurt(level.damageSources().mobAttack(drache), (float) drache.getAttributeValue(Attributes.ATTACK_DAMAGE) * SCHADEN);
                }
            }
        }
    }

    /** So viele Kreise sind gerade angekuendigt. */
    public int angekuendigt()
    {
        return kreise.size();
    }
}
