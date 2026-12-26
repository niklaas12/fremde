package fantasyserver.fremde.entity;

import fantasyserver.fremde.bestiarium.BestiariumWissen;
import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.kryptid.Kryptiden;
import fantasyserver.fremde.selten.Selten;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

/**
 * Seehals (docs/fremde/10-kryptiden.md, Abschnitt 3.4): zieht in der Daemmerung ueber grosse Seen und breite Fluesse, der Leib unter
 * Wasser, der Hals darueber. Kommt ein Spieler auf {@link #SCHEU} Bloecke heran, taucht er ab und ist fort. Aus Ei oder Befehl kommt er
 * nach {@link #UNTEN_TICKS} Ticks wieder hoch, sobald niemand mehr nahe ist. Startwerte.
 */
public class Seehals extends NeutralesWesen implements Kryptid
{
    public static final double SCHEU = 32.0;
    public static final double SICHT = 96.0;
    public static final int FORSCHER_TICKS = 200;
    /** Wasserflaeche: so viele Bloecke nach jeder Seite muss Wasser sein. */
    public static final int FLAECHE = 10;
    public static final int TIEFE = 3;
    /** So tief liegt der Leib unter der Wasserlinie. */
    public static final double TIEFGANG = 1.5;
    public static final int TAUCH_TICKS = 60;
    public static final int UNTEN_TICKS = 400;
    private static final double TEMPO = 0.04;

    private static final int OBEN = 0;
    private static final int TAUCHT = 1;
    private static final int UNTEN = 2;
    private static final EntityDataAccessor<Integer> ZUSTAND = SynchedEntityData.defineId(Seehals.class, EntityDataSerializers.INT);
    private static final RawAnimation TAUCHEN = RawAnimation.begin().thenPlayAndHold("misc.tauchen");

    private int uhr;
    private float kurs;
    private boolean gestartet;
    /** Zuletzt gefundener Wasserspiegel: Unter Seerosen und Eis ist keiner zu finden, und ohne ihn saenke er bis zum Grund. */
    private double letzterSpiegel = Double.NaN;

    public Seehals(final EntityType<? extends Seehals> type, final Level level)
    {
        super(type, level);
        xpReward = 5;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return net.minecraft.world.entity.PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 120)
                .add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.ATTACK_DAMAGE, 1)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(ZUSTAND, OBEN);
    }

    @Override
    protected void registerGoals()
    {
    }

    @Override
    public int spurForm()
    {
        return -1;
    }

    @Override
    public int forscherTicks()
    {
        return FORSCHER_TICKS;
    }

    public boolean taucht()
    {
        return entityData.get(ZUSTAND) != OBEN;
    }

    @Override
    public boolean isInvisible()
    {
        return entityData.get(ZUSTAND) == UNTEN || super.isInvisible();
    }

    @Override
    public boolean getarnt()
    {
        return entityData.get(ZUSTAND) == UNTEN;
    }

    @Override
    public boolean isPushable()
    {
        return false;
    }

    @Override
    protected void doPush(final Entity e)
    {
    }

    // ---------------------------------------------------------------- Wasser

    /** Hoehe des Wasserspiegels in dieser Spalte nahe {@code nahe}, oder NaN. */
    public static double spiegel(final Level level, final int x, final double nahe, final int z)
    {
        final BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, Mth.floor(nahe) + 4, z);
        for (int i = 0; i < 10; i++)
        {
            if (level.getFluidState(p).is(FluidTags.WATER) && level.getBlockState(p.above()).isAir())
            {
                return p.getY() + level.getFluidState(p).getOwnHeight();
            }
            p.move(0, -1, 0);
        }
        return Double.NaN;
    }

    /** Genug offenes Wasser um diese Stelle (20 x 20, in der Mitte mindestens {@link #TIEFE} tief)? */
    public static boolean platz(final ServerLevel level, final BlockPos pos)
    {
        final double mitte = spiegel(level, pos.getX(), pos.getY(), pos.getZ());
        if (Double.isNaN(mitte))
        {
            return false;
        }
        for (int i = 1; i <= TIEFE; i++)
        {
            if (!level.getFluidState(BlockPos.containing(pos.getX(), mitte - i, pos.getZ())).is(FluidTags.WATER))
            {
                return false;
            }
        }
        for (int dx = -FLAECHE; dx <= FLAECHE; dx += 5)
        {
            for (int dz = -FLAECHE; dz <= FLAECHE; dz += 5)
            {
                if (!level.isLoaded(pos.offset(dx, 0, dz)) || !(Math.abs(spiegel(level, pos.getX() + dx, mitte, pos.getZ() + dz) - mitte) < 0.2))
                {
                    return false;
                }
            }
        }
        return true;
    }

    /** Fuer den Spawner: Platz, und kein Spieler so nah, dass er gleich wieder abtaucht. */
    public static boolean spawnOrt(final ServerLevel level, final BlockPos pos)
    {
        return platz(level, pos) && level.getNearestPlayer(pos.getX(), pos.getY(), pos.getZ(), SCHEU + 4, false) == null;
    }

    /** An Land bewegt er sich wie jedes Wesen (er faellt also), im Wasser zieht er selbst seine Bahn. */
    @Override
    public void travel(final Vec3 eingabe)
    {
        if (!isNoGravity())
        {
            super.travel(eingabe);
        }
    }

    // ---------------------------------------------------------------- Ablauf

    /** Taucht ab. */
    public void tauche()
    {
        if (taucht() || level().isClientSide)
        {
            return;
        }
        entityData.set(ZUSTAND, TAUCHT);
        uhr = 0;
        level().playSound(null, blockPosition(), FremdeSounds.SEEHALS_TAUCHEN.get(), SoundSource.NEUTRAL, 3f, 1f);
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (!(level() instanceof ServerLevel sl) || !isAlive() || isNoAi())
        {
            return;
        }
        if (!gestartet)
        {
            gestartet = true;
            kurs = getYRot();
        }
        double spiegel = spiegel(sl, getBlockX(), getY() + TIEFGANG, getBlockZ());
        if (!Double.isNaN(spiegel))
        {
            letzterSpiegel = spiegel;
        }
        else if (isInWater())
        {
            spiegel = letzterSpiegel;
        }
        if (taucht())
        {
            tauchgang(sl, spiegel);
            return;
        }
        setNoGravity(!Double.isNaN(spiegel));
        if (!Double.isNaN(spiegel))
        {
            ziehe(sl, spiegel);
        }
        if (tickCount % 10 == 0)
        {
            if (sl.hasNearbyAlivePlayer(getX(), getY(), getZ(), SCHEU) || !Ereigniswesen.bleibt(this) && !Selten.zeitPasst("daemmerung", sl.getDayTime()))
            {
                tauche();
                return;
            }
            sichtung(sl);
        }
    }

    private void ziehe(final ServerLevel sl, final double spiegel)
    {
        final Vec3 r = Vec3.directionFromRotation(0, kurs);
        final double vorn = spiegel(sl, Mth.floor(getX() + r.x * 6), spiegel, Mth.floor(getZ() + r.z * 6));
        double x = getX();
        double z = getZ();
        if (Math.abs(vorn - spiegel) < 0.2 && sl.isPositionEntityTicking(BlockPos.containing(x + r.x * 6, spiegel, z + r.z * 6)))
        {
            kurs += (random.nextFloat() - 0.5f) * 1.5f;
            x += r.x * TEMPO;
            z += r.z * TEMPO;
        }
        else
        {
            // Ufer voraus: auf der Stelle wenden
            kurs += 1.5f;
        }
        final double y = spiegel - TIEFGANG;
        setPos(x, getY() + Mth.clamp(y - getY(), -0.1, 0.1), z);
        setYRot(kurs);
        yBodyRot = kurs;
        yHeadRot = kurs;
        setDeltaMovement(Vec3.ZERO);
    }

    private void tauchgang(final ServerLevel sl, final double spiegel)
    {
        uhr++;
        if (entityData.get(ZUSTAND) == UNTEN)
        {
            if (uhr >= UNTEN_TICKS && uhr % 20 == 0 && !sl.hasNearbyAlivePlayer(getX(), getY(), getZ(), SCHEU))
            {
                entityData.set(ZUSTAND, OBEN);
            }
            return;
        }
        setDeltaMovement(Vec3.ZERO);
        if (uhr > 10 && isNoGravity())
        {
            setPos(getX(), getY() - 0.06, getZ());
        }
        if (uhr % 4 == 0 && !Double.isNaN(spiegel))
        {
            sl.sendParticles(ParticleTypes.SPLASH, getX(), spiegel + 0.1, getZ(), 30, 1.2, 0.1, 1.2, 0.1);
            sl.sendParticles(ParticleTypes.BUBBLE_COLUMN_UP, getX(), spiegel - 0.5, getZ(), 10, 1.2, 0.3, 1.2, 0.05);
        }
        if (uhr < TAUCH_TICKS)
        {
            return;
        }
        if (!Ereigniswesen.bleibt(this))
        {
            discard();
            return;
        }
        entityData.set(ZUSTAND, UNTEN);
        uhr = 0;
        // Der Wasserspiegel wird nur nahe der Wasserlinie gefunden
        if (!Double.isNaN(spiegel))
        {
            setPos(getX(), spiegel - TIEFGANG - 2, getZ());
        }
    }

    /** Aus der Ferne gesehen gilt er als gesichtet: Naeher kommt ja niemand heran. */
    private void sichtung(final ServerLevel sl)
    {
        for (final ServerPlayer p : sl.players())
        {
            final Vec3 zu = getEyePosition().subtract(p.getEyePosition());
            if (!p.isSpectator() && zu.lengthSqr() <= SICHT * SICHT && p.getViewVector(1f).dot(zu.normalize()) >= 0.97 && p.hasLineOfSight(this))
            {
                Kryptiden.erfahren(p, this, BestiariumWissen.GESICHTET);
            }
        }
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean getroffen = super.hurt(quelle, menge);
        if (getroffen && isAlive())
        {
            tauche();
        }
        return getroffen;
    }

    @Override
    public void registerControllers(final software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new Bewegung<>(this, 8, s -> s.setAndContinue(taucht() ? TAUCHEN
                : s.isMoving() ? DefaultAnimations.SWIM : DefaultAnimations.IDLE)));
    }
}
