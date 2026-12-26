package fantasyserver.fremde.entity;

import fantasyserver.fremde.drache.Drachenelement;
import fantasyserver.fremde.drache.Drachenhort;
import fantasyserver.fremde.inhalt.FremdeEffekte;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Erddrache (docs/fremde/13-echte-drachen.md, Abschnitt 4). Schwer gepanzert und langsam. Sein Odem sind Steinsplitter, die die Ruestung
 * bruechig machen. Er hat keine Fluegel. Statt zu fliegen springt er sein Ziel an, der Aufprall erschuettert den Boden. Elementarfeld: Beben, wer
 * dabei am Boden steht, stolpert, ein Sprung im richtigen Moment hilft. Schwaeche: Treffer von oben gehen durch den Panzer.
 */
public class Erddrache extends EchterDrache
{
    public static final int BRUECHIG = 100;
    public static final int BEBEN_TAKT = 50;
    /** So viele Ticks vor jedem Beben knirscht der Boden. */
    public static final int BEBEN_WARNUNG = 15;
    public static final float BEBEN_SCHADEN = 5f;
    public static final double AUFPRALL_WEITE = 4.5;
    public static final double SPRUNG_WEITE = 14;
    private static final double SPRUNG_HOCH = 0.95;
    private static final int SPRUNG_FRIST = 100;
    private static final BlockParticleOption STEIN = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState());

    private int sprung;
    private boolean gestossen;

    public Erddrache(final EntityType<? extends Erddrache> typ, final Level level)
    {
        super(typ, level, BossEvent.BossBarColor.YELLOW);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return EchterDrache.attribute().add(Attributes.MOVEMENT_SPEED, 0.23).add(Attributes.ARMOR, 20).add(Attributes.ARMOR_TOUGHNESS, 8);
    }

    @Override
    public Drachenelement element()
    {
        return Drachenelement.ERDE;
    }

    @Override
    protected void odemBild(final ServerLevel level, final Vec3 p, final int i)
    {
        level.sendParticles(STEIN, p.x, p.y, p.z, 3 + i, i * 0.12, i * 0.1, i * 0.12, 0.1);
    }

    @Override
    protected boolean odemTrifft(final ServerLevel level, final LivingEntity e, final float schaden)
    {
        final boolean getroffen = e.hurt(level.damageSources().source(DamageTypes.MOB_PROJECTILE, this), schaden);
        if (getroffen)
        {
            e.addEffect(new MobEffectInstance(FremdeEffekte.BRUECHIG, BRUECHIG), this);
        }
        return getroffen;
    }

    @Override
    protected void feldBild(final ServerLevel level, final Vec3 m, final boolean warnung)
    {
        level.sendParticles(STEIN, m.x, m.y + 0.1, m.z, warnung ? 25 : 50, feldRadius() * 0.5, 0.05, feldRadius() * 0.5, 0.05);
    }

    @Override
    protected void feldWirkt(final ServerLevel level, final List<LivingEntity> darin, final int t)
    {
        final int rest = BEBEN_TAKT - t % BEBEN_TAKT;
        if (rest == BEBEN_WARNUNG)
        {
            darin.forEach(e -> level.playSound(null, e.blockPosition(), SoundEvents.GRAVEL_BREAK, SoundSource.HOSTILE, 1.5f, 0.5f));
        }
        else if (rest == BEBEN_TAKT)
        {
            beben(level, darin);
        }
    }

    /** Wer am Boden steht, stolpert: Schaden, Stoss nach oben und kurz langsam. Wer gerade springt, nicht. @return Anzahl der Getroffenen */
    public int beben(final ServerLevel level, final List<LivingEntity> darin)
    {
        int n = 0;
        for (final LivingEntity e : darin)
        {
            level.sendParticles(STEIN, e.getX(), e.getY() + 0.1, e.getZ(), 20, 0.6, 0.1, 0.6, 0.2);
            if (e.onGround() && e.hurt(level.damageSources().mobAttack(this), skaliert(BEBEN_SCHADEN)))
            {
                e.setDeltaMovement(e.getDeltaMovement().add(0, 0.35, 0));
                e.hurtMarked = true;
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 1), this);
                n++;
            }
        }
        if (!darin.isEmpty())
        {
            level.playSound(null, darin.getFirst().blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 0.7f, 0.5f);
        }
        return n;
    }

    // ---------------------------------------------------------------- Sprung

    @Override
    protected boolean hatFluegel()
    {
        return false;
    }

    /** Ein Satz statt eines Flugs: Er stoesst sich ab, faellt auf sein Ziel zu und laesst beim Aufkommen den Boden beben. */
    @Override
    protected void fliegen(final LivingEntity ziel)
    {
        if (sprung++ == 0)
        {
            final Vec3 weg = ziel.position().subtract(position());
            final Vec3 flach = new Vec3(weg.x, 0, weg.z);
            // Die Luft bremst: Er kommt rund neunmal so weit, wie er im ersten Tick zuruecklegt
            final Vec3 schwung = flach.lengthSqr() < 0.01 ? Vec3.ZERO : flach.normalize().scale(Math.min(SPRUNG_WEITE, flach.length()) / 9);
            setDeltaMovement(schwung.x, SPRUNG_HOCH + Mth.clamp(weg.y * 0.06, 0, 0.4), schwung.z);
            hasImpulse = true;
            setYRot((float) (Mth.atan2(weg.z, weg.x) * Mth.RAD_TO_DEG) - 90f);
            yBodyRot = getYRot();
            yHeadRot = getYRot();
            playSound(stimme("ambient"), 2f, 0.8f);
            return;
        }
        if (!gestossen && getDeltaMovement().y < 0 && getBoundingBox().inflate(0.8).intersects(ziel.getBoundingBox()))
        {
            gestossen = true;
            stossen(ziel);
        }
        if (sprung > 5 && onGround() || sprung > SPRUNG_FRIST || isInWater())
        {
            aufprall((ServerLevel) level());
            landen();
        }
    }

    @Override
    protected void landen()
    {
        super.landen();
        sprung = 0;
        gestossen = false;
    }

    /** Er kommt nicht aus der Luft, er bricht neben dem Dieb aus dem Boden. Ohne Platz bleibt er, wo er ist. */
    @Override
    public void einholen(final ServerLevel level, final Player p)
    {
        final BlockPos platz = erreichbar(p) ? Drachenhort.platzFuer(level, p.blockPosition(), getType(), stufe(), 5, 10) : null;
        if (platz == null)
        {
            return;
        }
        landen();
        getNavigation().stop();
        teleportTo(platz.getX() + 0.5, platz.getY(), platz.getZ() + 0.5);
        level.sendParticles(STEIN, getX(), getY() + 0.3, getZ(), 120, 2, 0.6, 2, 0.3);
        level.playSound(null, platz, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.5f, 0.5f);
        level.playSound(null, platz, stimme("ambient"), SoundSource.HOSTILE, 5f, 0.9f);
    }

    @Override
    protected void aufprall(final ServerLevel level)
    {
        level.sendParticles(STEIN, getX(), getY() + 0.2, getZ(), 60, 2, 0.2, 2, 0.2);
        beben(level, level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(AUFPRALL_WEITE, 2, AUFPRALL_WEITE), this::schadet));
    }

    // ---------------------------------------------------------------- Schwaeche

    /** Kommt der Treffer von oben? Der Panzer deckt den Ruecken nicht gegen Angriffe aus der Luft. */
    public boolean vonOben(final DamageSource quelle)
    {
        return quelle.getEntity() != null && quelle.getEntity() != this && quelle.getEntity().getY() >= getY() + getBbHeight() * 0.9;
    }

    @Override
    protected float getDamageAfterArmorAbsorb(final DamageSource quelle, final float menge)
    {
        return vonOben(quelle) ? menge : super.getDamageAfterArmorAbsorb(quelle, menge);
    }
}
