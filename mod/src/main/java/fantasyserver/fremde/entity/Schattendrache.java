package fantasyserver.fremde.entity;

import fantasyserver.fremde.drache.Drachenelement;
import fantasyserver.fremde.drache.Drachenhort;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Schattendrache, der Drache der Dunkelheit (docs/fremde/13-echte-drachen.md, Abschnitt 4). Sein Odem ist eine Schattenwolke, die die Sicht
 * nimmt und ihn heilt. Elementarfeld: Schatten, die jeden auszehren, der im Dunkeln steht, und durch die er dicht neben sein Ziel springt.
 * Licht ab Stufe {@link #LICHT_SCHUETZT} schuetzt vor beidem. Schwaeche: In hellem Licht nimmt er mehr Schaden.
 */
public class Schattendrache extends EchterDrache
{
    public static final int LICHT_SCHUETZT = 8;
    /** Ab dieser Helligkeit schmerzt ihn das Licht. */
    public static final int HELL = 12;
    public static final float HELL_FAKTOR = 1.3f;
    public static final float ZEHREN = 0.3f;
    public static final float SCHATTEN_SCHADEN = 3f;
    public static final int SPRUNG_TAKT = 60;

    public Schattendrache(final EntityType<? extends Schattendrache> typ, final Level level)
    {
        super(typ, level, BossEvent.BossBarColor.PURPLE);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return EchterDrache.attribute().add(Attributes.MOVEMENT_SPEED, 0.29).add(Attributes.ARMOR, 10);
    }

    @Override
    public Drachenelement element()
    {
        return Drachenelement.DUNKELHEIT;
    }

    // ---------------------------------------------------------------- Licht

    /** Steht dieses Wesen im Dunkeln? */
    public static boolean imDunkeln(final LivingEntity e)
    {
        return e.level().getMaxLocalRawBrightness(BlockPos.containing(e.getEyePosition())) < LICHT_SCHUETZT;
    }

    public boolean geblendet()
    {
        return level().getMaxLocalRawBrightness(BlockPos.containing(getEyePosition())) >= HELL;
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        return super.hurt(quelle, !level().isClientSide() && quelle.getEntity() != null && geblendet() ? menge * HELL_FAKTOR : menge);
    }

    // ---------------------------------------------------------------- Odem

    @Override
    protected void odemBild(final ServerLevel level, final Vec3 p, final int i)
    {
        level.sendParticles(ParticleTypes.SQUID_INK, p.x, p.y, p.z, 2 + i / 2, i * 0.12, i * 0.1, i * 0.12, 0.01);
    }

    @Override
    protected boolean odemTrifft(final ServerLevel level, final LivingEntity e, final float schaden)
    {
        final boolean getroffen = zehre(level, e, schaden);
        if (getroffen)
        {
            e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60), this);
        }
        return getroffen;
    }

    /** Schaden, von dem er einen Teil als Leben behaelt. */
    private boolean zehre(final ServerLevel level, final LivingEntity e, final float schaden)
    {
        final float vorher = e.getHealth();
        if (!e.hurt(level.damageSources().source(DamageTypes.INDIRECT_MAGIC, this), schaden))
        {
            return false;
        }
        heal(Math.max(0, vorher - e.getHealth()) * ZEHREN);
        return true;
    }

    // ---------------------------------------------------------------- Schatten

    @Override
    protected void feldBild(final ServerLevel level, final Vec3 m, final boolean warnung)
    {
        level.sendParticles(warnung ? ParticleTypes.SMOKE : ParticleTypes.LARGE_SMOKE, m.x, m.y + 0.2, m.z, warnung ? 40 : 60, feldRadius() * 0.5, 0.15, feldRadius() * 0.5, 0.005);
    }

    @Override
    protected void feldWirkt(final ServerLevel level, final List<LivingEntity> darin, final int t)
    {
        if (t % 20 == 0)
        {
            schatten(level, darin);
        }
        if (t % SPRUNG_TAKT == SPRUNG_TAKT / 2 && getTarget() != null && !fliegt())
        {
            schattensprung(level, getTarget());
        }
    }

    /** Zehrt an allen, die im Dunkeln stehen. @return Anzahl der Getroffenen */
    public int schatten(final ServerLevel level, final List<LivingEntity> darin)
    {
        int n = 0;
        for (final LivingEntity e : darin)
        {
            if (imDunkeln(e) && zehre(level, e, skaliert(SCHATTEN_SCHADEN)))
            {
                e.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60), this);
                n++;
            }
        }
        return n;
    }

    /** Springt durch die Schatten dicht neben sein Ziel, wenn es im Dunkeln steht. @return ob er gesprungen ist */
    public boolean schattensprung(final ServerLevel level, final LivingEntity ziel)
    {
        if (!imDunkeln(ziel) || distanceTo(ziel) < 5)
        {
            return false;
        }
        final BlockPos p = Drachenhort.platzFuer(level, ziel.blockPosition(), getType(), stufe(), 2, 5);
        if (p == null)
        {
            return false;
        }
        wolke(level);
        teleportTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
        getNavigation().stop();
        lookAt(ziel, 180, 90);
        wolke(level);
        return true;
    }

    private void wolke(final ServerLevel level)
    {
        level.sendParticles(ParticleTypes.SQUID_INK, getX(), getY() + 1.2, getZ(), 40, 1.2, 0.9, 1.2, 0.05);
        level.playSound(null, blockPosition(), SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.HOSTILE, 1.5f, 0.5f);
    }
}
