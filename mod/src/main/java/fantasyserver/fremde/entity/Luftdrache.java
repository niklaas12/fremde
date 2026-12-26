package fantasyserver.fremde.entity;

import fantasyserver.fremde.drache.Drachenelement;
import fantasyserver.fremde.flug.Flugbann;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Luftdrache (docs/fremde/13-echte-drachen.md, Abschnitt 4). Schnell, leicht gepanzert und oefter in der Luft als jeder andere. Sein Odem
 * ist ein Sturmstoss, der in die Hoehe wirft. Elementarfeld: Fallwinde. Fliegende trifft der Flugbann, am Boden kommen Boeen, gegen die
 * man sich duckt. Schwaeche: Brennt er, tragen ihn seine Schwingen {@link #VERSENGT} Ticks nicht.
 */
public class Luftdrache extends EchterDrache
{
    public static final int VERSENGT = 200;
    public static final double WURF = 0.9;
    public static final int BOE_TAKT = 50;
    /** So viele Ticks vor jeder Boe pfeift der Wind. */
    public static final int BOE_WARNUNG = 20;
    public static final float BOE_SCHADEN = 4f;

    private int versengt;

    public Luftdrache(final EntityType<? extends Luftdrache> typ, final Level level)
    {
        super(typ, level, BossEvent.BossBarColor.WHITE);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return EchterDrache.attribute().add(Attributes.MOVEMENT_SPEED, 0.31).add(Attributes.ARMOR, 8).add(Attributes.ARMOR_TOUGHNESS, 2);
    }

    @Override
    public Drachenelement element()
    {
        return Drachenelement.LUFT;
    }

    // ---------------------------------------------------------------- Flug

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (level() instanceof ServerLevel level)
        {
            if (isOnFire())
            {
                versengt = VERSENGT;
                if (fliegt())
                {
                    level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1.5, getZ(), 20, 1.5, 0.6, 1.5, 0.02);
                    landen();
                }
            }
            else if (versengt > 0)
            {
                versengt--;
            }
        }
    }

    @Override
    public boolean flugBereit()
    {
        return versengt <= 0;
    }

    @Override
    protected int flugAbPhase()
    {
        return 2;
    }

    @Override
    protected int flugPause()
    {
        return 200;
    }

    @Override
    protected int stuerzeJeFlug()
    {
        return 3;
    }

    @Override
    protected int kreisen()
    {
        return 40;
    }

    // ---------------------------------------------------------------- Odem

    @Override
    protected void odemBild(final ServerLevel level, final Vec3 p, final int i)
    {
        level.sendParticles(ParticleTypes.CLOUD, p.x, p.y, p.z, 2, i * 0.1, i * 0.08, i * 0.1, 0.05);
        if (i % 4 == 0)
        {
            level.sendParticles(ParticleTypes.SMALL_GUST, p.x, p.y, p.z, 1, i * 0.08, i * 0.06, i * 0.08, 0);
        }
    }

    @Override
    protected boolean odemTrifft(final ServerLevel level, final LivingEntity e, final float schaden)
    {
        final boolean getroffen = e.hurt(level.damageSources().source(DamageTypes.WIND_CHARGE, this), schaden);
        if (getroffen)
        {
            wirfHoch(e, WURF);
        }
        return getroffen;
    }

    /** Wirft in die Hoehe. Standfestigkeit gegen Rueckstoss hilft. */
    public static void wirfHoch(final LivingEntity e, final double kraft)
    {
        final double k = kraft * (1 - e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
        if (k > 0)
        {
            e.setDeltaMovement(e.getDeltaMovement().x, Math.max(e.getDeltaMovement().y, k), e.getDeltaMovement().z);
            e.hurtMarked = true;
        }
    }

    // ---------------------------------------------------------------- Fallwinde

    @Override
    protected double feldHoehe()
    {
        return 32;
    }

    @Override
    protected void feldBild(final ServerLevel level, final Vec3 m, final boolean warnung)
    {
        level.sendParticles(ParticleTypes.CLOUD, m.x, m.y + 0.2, m.z, warnung ? 15 : 25, feldRadius() * 0.5, 0.1, feldRadius() * 0.5, 0.05);
        if (!warnung)
        {
            for (int i = 0; i < 12; i++)
            {
                // Luft faellt von oben herab
                level.sendParticles(ParticleTypes.CLOUD, m.x + (getRandom().nextDouble() - 0.5) * feldRadius() * 1.6, m.y + 5 + getRandom().nextDouble() * 5,
                        m.z + (getRandom().nextDouble() - 0.5) * feldRadius() * 1.6, 0, 0, -1, 0, 0.5);
            }
        }
    }

    @Override
    protected void feldWirkt(final ServerLevel level, final List<LivingEntity> darin, final int t)
    {
        darin.forEach(Luftdrache::niederdruecken);
        final int rest = BOE_TAKT - t % BOE_TAKT;
        if (rest == BOE_WARNUNG)
        {
            level.playSound(null, net.minecraft.core.BlockPos.containing(feldMitte()), SoundEvents.BREEZE_INHALE, SoundSource.HOSTILE, 2f, 0.7f);
        }
        else if (rest == BOE_TAKT)
        {
            boe(level, darin);
        }
    }

    /** Wer im Fallwind fliegt, bekommt den Flugbann. @return ob er geflogen ist */
    public static boolean niederdruecken(final LivingEntity e)
    {
        if (!(e instanceof Player p) || !Flugbann.fliegt(p, true))
        {
            return false;
        }
        Flugbann.bannfeld(p);
        return true;
    }

    /** Eine Boe fegt ueber den Boden: Wer aufrecht steht, wird fortgeschleudert. Ducken hilft. @return Anzahl der Getroffenen */
    public int boe(final ServerLevel level, final List<LivingEntity> darin)
    {
        int n = 0;
        final Vec3 m = feldMitte();
        level.sendParticles(ParticleTypes.GUST, m.x, m.y + 1, m.z, 6, feldRadius() * 0.4, 0.3, feldRadius() * 0.4, 0);
        level.playSound(null, net.minecraft.core.BlockPos.containing(m), SoundEvents.BREEZE_LAND, SoundSource.HOSTILE, 2f, 0.6f);
        for (final LivingEntity e : darin)
        {
            if (!(e.isCrouching() && e.onGround()) && e.hurt(level.damageSources().source(DamageTypes.WIND_CHARGE, this), skaliert(BOE_SCHADEN)))
            {
                e.knockback(1.4, m.x - e.getX(), m.z - e.getZ());
                n++;
            }
        }
        return n;
    }
}
