package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.kryptid.SpurBlock;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

/**
 * Tatzelwurm (docs/fremde/10-kryptiden.md, Abschnitt 3.4): liegt reglos, bis ein Spieler auf {@link #LAUER_WEITE} Bloecke heran ist,
 * springt dann bis {@link #SPRUNG_WEITE} Bloecke weit und haucht Gift. Vor dem Hauch holt er {@link #HOLEN_TICKS} Ticks lang Luft und
 * haelt die Richtung: Wer zur Seite geht, dem geschieht nichts. Startwerte.
 */
public class Tatzelwurm extends KryptidWesen implements Enemy
{
    public static final double LAUER_WEITE = 12.0;
    public static final double SPRUNG_AB = 3.0;
    public static final double SPRUNG_WEITE = 8.0;
    public static final int SPRUNG_PAUSE = 100;
    public static final double HAUCH_WEITE = 4.0;
    /** Kosinus des halben Kegelwinkels (etwa 37 Grad). */
    public static final double HAUCH_KEGEL = 0.8;
    public static final int HAUCH_PAUSE = 160;
    public static final int HOLEN_TICKS = 11;
    public static final int GIFT_TICKS = 80;

    private static final RawAnimation SPRUNG = RawAnimation.begin().thenPlay("attack.sprung");
    private static final RawAnimation HAUCH = RawAnimation.begin().thenPlay("attack.hauch");

    private int sprungUhr = 10;
    private int hauchUhr = 40;
    private int springt;
    private int holt;
    private Vec3 hauchRichtung = Vec3.ZERO;

    public Tatzelwurm(final EntityType<? extends Tatzelwurm> type, final Level level)
    {
        super(type, level);
        xpReward = 10;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return net.minecraft.world.entity.PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.ATTACK_DAMAGE, 7)
                .add(Attributes.SAFE_FALL_DISTANCE, 8)
                .add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2, true)
        {
            @Override
            public boolean canUse()
            {
                return !haucht() && super.canUse();
            }

            @Override
            public boolean canContinueToUse()
            {
                return !haucht() && super.canContinueToUse();
            }
        });
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 16f));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 5, true, false, p -> p.distanceToSqr(this) <= LAUER_WEITE * LAUER_WEITE));
    }

    @Override
    public int spurForm()
    {
        return SpurBlock.PFOTE;
    }

    /** Ein Ungetuem flieht nicht vor Blicken. */
    @Override
    public boolean scheuJetzt()
    {
        return false;
    }

    @Override
    protected boolean shouldDespawnInPeaceful()
    {
        return true;
    }

    public boolean haucht()
    {
        return holt > 0;
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        sprungUhr--;
        hauchUhr--;
        final ServerLevel sl = (ServerLevel) level();
        if (holt > 0)
        {
            getNavigation().stop();
            final float gier = (float) (Mth.atan2(-hauchRichtung.x, hauchRichtung.z) * Mth.RAD_TO_DEG);
            setYRot(gier);
            yBodyRot = gier;
            yHeadRot = gier;
            if (--holt == 0)
            {
                hauche(sl, hauchRichtung);
            }
            return;
        }
        final LivingEntity ziel = getTarget();
        if (springt > 0)
        {
            springt--;
            if (ziel != null && getBoundingBox().inflate(0.6).intersects(ziel.getBoundingBox()))
            {
                springt = 0;
                doHurtTarget(ziel);
            }
            return;
        }
        if (ziel == null || !ziel.isAlive() || !onGround() || !hasLineOfSight(ziel))
        {
            return;
        }
        final double abstand = distanceTo(ziel);
        if (hauchUhr <= 0 && abstand <= HAUCH_WEITE)
        {
            holeLuft(ziel);
        }
        else if (sprungUhr <= 0 && abstand > SPRUNG_AB && abstand <= SPRUNG_WEITE)
        {
            springe(ziel);
        }
    }

    /** Schnellt auf das Ziel zu. */
    public void springe(final LivingEntity ziel)
    {
        sprungUhr = SPRUNG_PAUSE;
        springt = 20;
        final Vec3 r = ziel.position().subtract(position());
        // 0,2 je Block: 12 Ticks in der Luft, den ersten bremst noch der Boden (Reibung 0,546). Zusammen knapp das Fuenffache
        setDeltaMovement(r.x * 0.2, 0.42 + Mth.clamp(r.y * 0.08, 0, 0.25), r.z * 0.2);
        hasImpulse = true;
        triggerAnim("ausloeser", "sprung");
        level().playSound(null, blockPosition(), FremdeSounds.TATZELWURM_SPRUNG.get(), SoundSource.HOSTILE, 1f, 1f);
    }

    /** Holt Luft. Die Richtung steht ab jetzt fest. */
    public void holeLuft(final LivingEntity ziel)
    {
        hauchUhr = HAUCH_PAUSE;
        holt = HOLEN_TICKS;
        final Vec3 r = ziel.position().subtract(position()).multiply(1, 0, 1);
        hauchRichtung = r.lengthSqr() < 1.0E-4 ? getLookAngle() : r.normalize();
        triggerAnim("ausloeser", "hauch");
    }

    /** Gifthauch: Gift II im Kegel voraus. Liefert die Anzahl der Getroffenen. */
    public int hauche(final ServerLevel sl, final Vec3 richtung)
    {
        sl.playSound(null, blockPosition(), FremdeSounds.TATZELWURM_HAUCH.get(), SoundSource.HOSTILE, 1f, 1f);
        final Vec3 maul = position().add(0, 0.45, 0).add(richtung.scale(0.9));
        for (int i = 0; i < 40; i++)
        {
            final Vec3 v = richtung.add(random.nextGaussian() * 0.28, random.nextGaussian() * 0.12 + 0.05, random.nextGaussian() * 0.28);
            sl.sendParticles(ParticleTypes.SNEEZE, maul.x, maul.y, maul.z, 0, v.x, v.y, v.z, 0.25 + random.nextDouble() * 0.25);
        }
        int n = 0;
        for (final LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(HAUCH_WEITE + 1),
                e -> e != this && e.isAlive() && (e instanceof Player p ? !p.isCreative() && !p.isSpectator() : e == getTarget())))
        {
            final Vec3 zu = e.position().subtract(position()).multiply(1, 0, 1);
            if (zu.length() <= HAUCH_WEITE + 0.5 && Math.abs(e.getY() - getY()) < 2.5 && (zu.length() < 0.7 || zu.normalize().dot(richtung) >= HAUCH_KEGEL)
                    && hasLineOfSight(e) && e.addEffect(new MobEffectInstance(MobEffects.POISON, GIFT_TICKS, 1), this))
            {
                n++;
            }
        }
        return n;
    }

    @Override
    public void registerControllers(final software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar controllers)
    {
        Animationen.laufenUndAngriff(this, controllers, DefaultAnimations.ATTACK_BITE);
        controllers.add(Animationen.ausloeser(this, "sprung", SPRUNG).triggerableAnim("hauch", HAUCH));
    }
}
