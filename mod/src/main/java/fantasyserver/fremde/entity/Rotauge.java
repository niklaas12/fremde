package fantasyserver.fremde.entity;

import fantasyserver.fremde.bestiarium.BestiariumWissen;
import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.kryptid.Kryptiden;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.constant.DefaultAnimations;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Rotauge (docs/fremde/10-kryptiden.md, Abschnitt 3.5): Vorbote. Sitzt reglos auf dem hoechsten Punkt und fliegt davon, sobald ein
 * Spieler naeher als {@link #SCHEU} Bloecke kommt, es getroffen wird oder der Tag anbricht. Wer es {@link #BLICK_TICKS} Ticks lang
 * ansieht, dem wird uebel. Startwerte.
 */
public class Rotauge extends NeutralesWesen implements Kryptid, Ereigniswesen
{
    public static final double SCHEU = 16.0;
    public static final double BLICK_WEITE = 64.0;
    public static final double BLICK = 0.97;
    public static final int BLICK_TICKS = 100;
    public static final int UEBEL_TICKS = 120;
    public static final int FLUG_TICKS = 120;

    private static final EntityDataAccessor<Boolean> FLIEGT = SynchedEntityData.defineId(Rotauge.class, EntityDataSerializers.BOOLEAN);

    /** Bisherige Blickdauer je Spieler, -1 = ihm war schon uebel. */
    private final Map<UUID, Integer> blicke = new HashMap<>();
    private Vec3 richtung = Vec3.ZERO;
    private int flug;

    public Rotauge(final EntityType<? extends Rotauge> type, final Level level)
    {
        super(type, level);
        xpReward = 5;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return net.minecraft.world.entity.PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 24)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.ATTACK_DAMAGE, 1)
                .add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(FLIEGT, false);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 48f, 1f));
    }

    @Override
    public int spurForm()
    {
        return -1;
    }

    public boolean fliegt()
    {
        return entityData.get(FLIEGT);
    }

    /** Fliegt auf und verschwindet. {@code vor} darf null sein (Tagesanbruch). */
    public void fliegeAuf(final Entity vor)
    {
        if (fliegt())
        {
            return;
        }
        final Vec3 weg = vor == null ? Vec3.directionFromRotation(0, random.nextFloat() * 360f) : position().subtract(vor.position()).multiply(1, 0, 1);
        richtung = weg.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : weg.normalize();
        noPhysics = true;
        setNoGravity(true);
        entityData.set(FLIEGT, true);
        level().playSound(null, blockPosition(), FremdeSounds.ROTAUGE_FLUG.get(), SoundSource.NEUTRAL, 2f, 1f);
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean getroffen = super.hurt(quelle, menge);
        if (getroffen && isAlive())
        {
            fliegeAuf(quelle.getEntity());
        }
        return getroffen;
    }

    /** Im Flug wird es nicht gespeichert: Ohne Schwerkraft hinge es nach dem Laden reglos in der Luft. */
    @Override
    public boolean shouldBeSaved()
    {
        return !fliegt() && super.shouldBeSaved();
    }

    @Override
    public void travel(final Vec3 eingabe)
    {
        if (!fliegt())
        {
            super.travel(eingabe);
            return;
        }
        if (!level().isClientSide)
        {
            setPos(position().add(richtung.scale(0.55)).add(0, 0.25, 0));
            setOnGround(false);
            final float gier = (float) Math.toDegrees(Math.atan2(-richtung.x, richtung.z));
            setYRot(gier);
            yBodyRot = gier;
            yHeadRot = gier;
        }
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (level().isClientSide || isNoAi())
        {
            return;
        }
        if (fliegt())
        {
            // auch fort, bevor es in einen Chunk fliegt, der nicht tickt: Dort bliebe es in der Luft stehen
            if (++flug >= FLUG_TICKS || !((ServerLevel) level()).isPositionEntityTicking(BlockPos.containing(position().add(richtung.scale(2)))))
            {
                discard();
            }
            return;
        }
        if (tickCount % 10 != 0)
        {
            return;
        }
        if (level().isDay() && !Ereigniswesen.bleibt(this))
        {
            fliegeAuf(null);
            return;
        }
        for (final Player p : level().players())
        {
            if (p instanceof ServerPlayer sp && !p.isSpectator())
            {
                blick(sp);
                if (p.distanceToSqr(this) < SCHEU * SCHEU)
                {
                    fliegeAuf(p);
                    return;
                }
            }
        }
    }

    /** Zaehlt, wie lange der Spieler hinsieht (Aufruf alle 10 Ticks), und macht ihm einmal je Begegnung uebel. */
    private void blick(final ServerPlayer p)
    {
        final int bisher = blicke.getOrDefault(p.getUUID(), 0);
        if (bisher < 0)
        {
            return;
        }
        final Vec3 zu = getEyePosition().subtract(p.getEyePosition());
        if (zu.lengthSqr() > BLICK_WEITE * BLICK_WEITE || p.getViewVector(1f).dot(zu.normalize()) < BLICK || !p.hasLineOfSight(this))
        {
            blicke.remove(p.getUUID());
        }
        else if (bisher + 10 < BLICK_TICKS)
        {
            blicke.put(p.getUUID(), bisher + 10);
        }
        else
        {
            blicke.put(p.getUUID(), -1);
            p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, UEBEL_TICKS, 0), this);
            Kryptiden.erfahren(p, this, BestiariumWissen.ERFORSCHT);
        }
    }

    @Override
    public void registerControllers(final software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new Bewegung<>(this, s -> s.setAndContinue(
                fliegt() ? DefaultAnimations.FLY : s.isMoving() ? DefaultAnimations.WALK : DefaultAnimations.IDLE)));
    }
}
