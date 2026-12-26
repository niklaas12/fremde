package fantasyserver.fremde.entity;

import fantasyserver.fremde.bestiarium.BestiariumWissen;
import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.kryptid.Kryptiden;
import fantasyserver.fremde.spawn.Ruhe;
import fantasyserver.fremde.zivil.Zivilisation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.constant.DefaultAnimations;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Wilder Jaeger (docs/fremde/10-kryptiden.md, Abschnitt 3.6): braust mit {@link #HUNDE_MIN} bis {@link #HUNDE_MAX} Geisterhunden in
 * gerader Linie durch den Wald. Wer im Weg steht, wird getroffen und umgeworfen, einmal je Ritt. Holzweibel reisst er mit. Nicht an
 * bewohnten Orten und nicht im Umkreis eines Kreuzstumpfs. Nicht zu toeten. Startwerte.
 * <p>
 * Den Ritt startet {@link fantasyserver.fremde.kryptid.Vorzeichen}. Aus Ei oder Befehl reitet er nach zwei Sekunden auf den naechsten
 * Spieler zu.
 */
public class WilderJaeger extends NeutralesWesen implements Kryptid, Ereigniswesen
{
    public static final double TEMPO = 0.8;
    public static final double STRECKE = 200.0;
    public static final float SCHADEN = 8f;
    public static final int HUNDE_MIN = 4;
    public static final int HUNDE_MAX = 6;
    public static final double MITREISSEN = 3.0;
    public static final double SICHTUNG = 24.0;
    public static final int HOECHSTENS = 600;

    private final List<Jagdhund> meute = new ArrayList<>();
    private final Set<UUID> getroffen = new HashSet<>();
    private Vec3 richtung;
    private double weite;
    private double geritten;
    private int ritt;

    public WilderJaeger(final EntityType<? extends WilderJaeger> type, final Level level)
    {
        super(type, level);
        xpReward = 0;
        noPhysics = true;
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return net.minecraft.world.entity.PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 100)
                .add(Attributes.MOVEMENT_SPEED, 0.4)
                .add(Attributes.ATTACK_DAMAGE, 8)
                .add(Attributes.FOLLOW_RANGE, 64);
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
    public boolean isInvulnerableTo(final DamageSource quelle)
    {
        return !quelle.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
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

    @Override
    public void travel(final Vec3 eingabe)
    {
    }

    @Override
    public boolean shouldBeSaved()
    {
        return false;
    }

    public boolean reitet()
    {
        return richtung != null;
    }

    public List<Jagdhund> meute()
    {
        return List.copyOf(meute);
    }

    /** Beginnt den Ritt von der jetzigen Stelle aus. */
    public void reite(final Vec3 hin, final double strecke)
    {
        if (!(level() instanceof ServerLevel sl))
        {
            return;
        }
        final Vec3 flach = hin.multiply(1, 0, 1);
        richtung = flach.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : flach.normalize();
        weite = strecke;
        geritten = 0;
        ritt = 0;
        getroffen.clear();
        final int anzahl = HUNDE_MIN + random.nextInt(HUNDE_MAX - HUNDE_MIN + 1);
        for (int i = 0; i < anzahl; i++)
        {
            final Jagdhund h = FremdeEntities.JAGDHUND.get().create(sl);
            if (h == null)
            {
                continue;
            }
            h.voraus = 3.5 - (i / 2) * 2.2 + random.nextDouble();
            h.seite = (i % 2 == 0 ? 1 : -1) * (1.6 + random.nextDouble() * 1.2);
            h.binden(this, -1);
            h.setPos(position());
            stelle(sl, h, platz(h), true);
            if (sl.addFreshEntity(h))
            {
                meute.add(h);
            }
        }
    }

    private Vec3 platz(final Jagdhund h)
    {
        return position().add(richtung.scale(h.voraus)).add(new Vec3(-richtung.z, 0, richtung.x).scale(h.seite));
    }

    /** Boden unter freiem Himmel, ohne Baumkronen und Staemme. */
    public static int boden(final ServerLevel sl, final double x, final double z)
    {
        final BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, 0, z);
        p.setY(sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.getX(), p.getZ()));
        for (int i = 0; i < 40 && p.getY() > sl.getMinBuildHeight(); i++)
        {
            final BlockState unten = sl.getBlockState(p.below());
            if (!unten.is(BlockTags.LOGS) && !unten.is(BlockTags.LEAVES) && !unten.isAir())
            {
                break;
            }
            p.move(0, -1, 0);
        }
        return p.getY();
    }

    private void stelle(final ServerLevel sl, final Mob m, final Vec3 ziel, final boolean sofort)
    {
        final double y = boden(sl, ziel.x, ziel.z);
        final double dy = sofort ? y - m.getY() : Math.max(-0.9, Math.min(0.9, y - m.getY()));
        m.setPos(ziel.x, m.getY() + dy, ziel.z);
        final float gier = (float) Math.toDegrees(Math.atan2(-richtung.x, richtung.z));
        m.setYRot(gier);
        m.yBodyRot = gier;
        m.yHeadRot = gier;
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (!(level() instanceof ServerLevel sl) || isNoAi())
        {
            return;
        }
        if (reitet())
        {
            schritt(sl);
        }
        else if (tickCount >= 40)
        {
            final Player p = sl.getNearestPlayer(this, 64);
            reite(p == null ? getLookAngle() : p.position().subtract(position()), STRECKE);
        }
    }

    private void schritt(final ServerLevel sl)
    {
        geritten += TEMPO;
        ritt++;
        final Vec3 ziel = position().add(richtung.scale(TEMPO));
        final BlockPos zielBlock = BlockPos.containing(ziel);
        if (geritten >= weite || ritt > HOECHSTENS || !sl.isPositionEntityTicking(zielBlock) || Ruhe.bewohnt(Zivilisation.grad(sl, zielBlock)))
        {
            ende();
            return;
        }
        stelle(sl, this, ziel, false);
        treffe(sl, getBoundingBox().inflate(0.8));
        for (final Jagdhund h : meute)
        {
            if (h.isAlive())
            {
                final Vec3 platz = platz(h);
                if (sl.isPositionEntityTicking(BlockPos.containing(platz)))
                {
                    stelle(sl, h, platz, false);
                    treffe(sl, h.getBoundingBox().inflate(0.2));
                }
            }
        }
        if (ritt % 8 == 0)
        {
            sl.playSound(null, blockPosition(), FremdeSounds.WILDER_JAEGER_GALOPP.get(), SoundSource.HOSTILE, 2f, 0.9f + random.nextFloat() * 0.2f);
        }
        if (ritt % 80 == 0)
        {
            sl.playSound(null, blockPosition(), FremdeSounds.WILDER_JAEGER_RUF.get(), SoundSource.HOSTILE, 4f, 1f);
        }
        // 4 Ticks sind 3,2 Bloecke: So entgeht ihm kein Holzweibel am Weg
        if (ritt % 4 == 0)
        {
            reisseMit(sl);
            for (final ServerPlayer p : sl.players())
            {
                if (!p.isSpectator() && p.distanceToSqr(this) <= SICHTUNG * SICHTUNG && p.hasLineOfSight(this))
                {
                    Kryptiden.erfahren(p, this, BestiariumWissen.GESICHTET);
                }
            }
        }
    }

    private void reisseMit(final ServerLevel sl)
    {
        for (final Holzweibel w : sl.getEntitiesOfClass(Holzweibel.class, getBoundingBox().inflate(MITREISSEN), w -> w.isAlive() && w.wild()))
        {
            if (!Kryptiden.stumpfNahe(sl, w.blockPosition()))
            {
                sl.sendParticles(ParticleTypes.POOF, w.getX(), w.getY() + 0.5, w.getZ(), 12, 0.3, 0.4, 0.3, 0.05);
                sl.playSound(null, w.blockPosition(), FremdeSounds.HOLZWEIBEL_TOD.get(), SoundSource.NEUTRAL, 1f, 1f);
                w.discard();
            }
        }
    }

    private void treffe(final ServerLevel sl, final AABB raum)
    {
        for (final Player p : sl.getEntitiesOfClass(Player.class, raum, p -> p.isAlive() && !p.isCreative() && !p.isSpectator()))
        {
            if (getroffen.contains(p.getUUID()) || Kryptiden.stumpfNahe(sl, p.blockPosition()) || Ruhe.bewohnt(Zivilisation.grad(sl, p.blockPosition())))
            {
                continue;
            }
            getroffen.add(p.getUUID());
            p.hurt(damageSources().mobAttack(this), SCHADEN);
            final Vec3 ab = p.position().subtract(position()).multiply(1, 0, 1);
            final Vec3 seite = ab.lengthSqr() < 1.0E-4 ? richtung : ab.normalize();
            p.setDeltaMovement(richtung.scale(0.9).add(seite.scale(0.5)).add(0, 0.5, 0));
            p.hurtMarked = true;
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 3), this);
            if (p instanceof ServerPlayer sp)
            {
                Kryptiden.erfahren(sp, this, BestiariumWissen.ERFORSCHT);
            }
        }
    }

    /** Die Jagd ist vorueber: Reiter und Meute vergehen. */
    public void ende()
    {
        if (level() instanceof ServerLevel sl)
        {
            sl.sendParticles(ParticleTypes.SOUL, getX(), getY() + 1.4, getZ(), 24, 0.8, 1.0, 0.8, 0.03);
        }
        meute.forEach(Entity::discard);
        meute.clear();
        discard();
    }

    @Override
    public void registerControllers(final software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new Bewegung<>(this, s -> s.setAndContinue(s.isMoving() ? DefaultAnimations.WALK : DefaultAnimations.IDLE)));
    }
}
