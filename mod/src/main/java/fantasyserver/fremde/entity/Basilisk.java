package fantasyserver.fremde.entity;

import fantasyserver.fremde.ausruestung.Spiegelschild;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.kryptid.SpurBlock;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

/**
 * Basilisk (docs/fremde/12-drachen.md, Abschnitt 6): Wer ihn ansieht, erstarrt (Langsamkeit IV und Abbaulaehmung), solange der Blick
 * haelt. Der Spiegelschild wirft den Blick zurueck: Nach {@link #SPIEGEL_TICKS} Ticks wird er selbst zu Stein und zerfaellt
 * {@link #STEIN_TICKS} Ticks spaeter. An bewohnten Orten wirkt sein Blick nicht. Startwerte.
 */
public class Basilisk extends KryptidWesen implements Enemy
{
    public static final double BLICK_WEITE = 12.0;
    /** Kosinus des Winkels, in dem man ihn ansieht (etwa 18 Grad). */
    public static final double BLICK = 0.95;
    /** So oft wird geprueft, und so lange wirkt ein Blick nach. */
    public static final int BLICK_TAKT = 5;
    public static final int STARRE_TICKS = 25;
    public static final int SPIEGEL_TICKS = 40;
    public static final int STEIN_TICKS = 60;
    public static final int GIFT_TICKS = 60;

    private static final EntityDataAccessor<Boolean> STEIN = SynchedEntityData.defineId(Basilisk.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> BLICKT = SynchedEntityData.defineId(Basilisk.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation BLICK_ANIM = RawAnimation.begin().thenLoop("misc.blick");
    private static final RawAnimation STEIN_ANIM = RawAnimation.begin().thenLoop("misc.stein");

    private int spiegel;
    private int zerfall;
    private Player bezwinger;

    public Basilisk(final EntityType<? extends Basilisk> type, final Level level)
    {
        super(type, level);
        xpReward = 15;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 45)
                .add(Attributes.MOVEMENT_SPEED, 0.26)
                .add(Attributes.ATTACK_DAMAGE, 7)
                .add(Attributes.ARMOR, 4)
                .add(Attributes.FOLLOW_RANGE, 20);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(STEIN, false);
        builder.define(BLICKT, false);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, true));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, p -> !(p instanceof Player s && Ziele.bewohnt(s))));
    }

    @Override
    public int spurForm()
    {
        return SpurBlock.KLEIN;
    }

    /** Ein Ungetuem flieht nicht vor Blicken. Seiner ist der schlimmere. */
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

    public boolean stein()
    {
        return entityData.get(STEIN);
    }

    public boolean blickt()
    {
        return entityData.get(BLICKT);
    }

    /** Zu Stein geworden, handelt er nicht mehr. */
    @Override
    protected boolean isImmobile()
    {
        return stein() || super.isImmobile();
    }

    @Override
    public boolean isPushable()
    {
        return !stein() && super.isPushable();
    }

    // ---------------------------------------------------------------- Der Blick

    /** Sieht dieser Spieler ihm in die Augen? */
    public boolean siehtHin(final Player p, final double winkel)
    {
        if (!p.isAlive() || p.isCreative() || p.isSpectator() || p.distanceToSqr(this) > BLICK_WEITE * BLICK_WEITE)
        {
            return false;
        }
        final Vec3 zu = getEyePosition().subtract(p.getEyePosition()).normalize();
        return p.getViewVector(1f).dot(zu) >= winkel && p.hasLineOfSight(this);
    }

    /** Haelt er den Spiegelschild vor sich? Dafuer reicht die grobe Richtung. */
    public boolean gespiegelt(final Player p)
    {
        return p.isBlocking() && p.getUseItem().getItem() instanceof Spiegelschild && siehtHin(p, 0.5);
    }

    /** Ein Blickwechsel mit allen, die gerade hinsehen. @return wie viele erstarren */
    public int blicke(final ServerLevel level)
    {
        int n = 0;
        Player mitSpiegel = null;
        for (final ServerPlayer p : level.players())
        {
            if (gespiegelt(p))
            {
                mitSpiegel = p;
            }
            else if (siehtHin(p, BLICK) && !Ziele.bewohnt(p))
            {
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, STARRE_TICKS, 3), this);
                p.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, STARRE_TICKS, 3), this);
                n++;
            }
        }
        entityData.set(BLICKT, n > 0 || mitSpiegel != null);
        if (mitSpiegel == null)
        {
            spiegel = Math.max(0, spiegel - BLICK_TAKT);
            return n;
        }
        spiegel += BLICK_TAKT;
        level.sendParticles(ParticleTypes.END_ROD, getX(), getEyeY(), getZ(), 2, 0.2, 0.2, 0.2, 0.01);
        if (spiegel >= SPIEGEL_TICKS)
        {
            versteinere(mitSpiegel);
        }
        return n;
    }

    /** Sein eigener Blick trifft ihn. */
    public void versteinere(final Player durch)
    {
        bezwinger = durch;
        zerfall = STEIN_TICKS;
        entityData.set(STEIN, true);
        entityData.set(BLICKT, false);
        getNavigation().stop();
        Ziele.vergessen(this);
        setDeltaMovement(0, Math.min(0, getDeltaMovement().y), 0);
        level().playSound(null, blockPosition(), SoundEvents.STONE_PLACE, SoundSource.HOSTILE, 1.5f, 0.6f);
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (!(level() instanceof ServerLevel sl) || !isAlive())
        {
            return;
        }
        if (stein())
        {
            if (--zerfall <= 0)
            {
                sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()), getX(), getY() + 0.7, getZ(), 60, 0.4, 0.5, 0.4, 0.1);
                sl.playSound(null, blockPosition(), SoundEvents.STONE_BREAK, SoundSource.HOSTILE, 1.5f, 0.7f);
                // Ohne Bezwinger (nach dem Laden) zerfaellt er trotzdem
                final DamageSource quelle = bezwinger == null ? damageSources().genericKill() : damageSources().playerAttack(bezwinger);
                setHealth(0);
                die(quelle);
            }
            return;
        }
        if (!isNoAi() && tickCount % BLICK_TAKT == 0)
        {
            blicke(sl);
        }
    }

    @Override
    public boolean doHurtTarget(final Entity ziel)
    {
        final boolean getroffen = super.doHurtTarget(ziel);
        if (getroffen && ziel instanceof LivingEntity l)
        {
            l.addEffect(new MobEffectInstance(MobEffects.POISON, GIFT_TICKS), this);
        }
        return getroffen;
    }

    /** Als Stein fuehlt er nichts mehr. */
    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        return (!stein() || quelle.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) && super.hurt(quelle, menge);
    }

    /** Versteinert bleibt immer ein Auge. Sonst entscheidet die Beutetabelle. */
    @Override
    protected void dropCustomDeathLoot(final ServerLevel level, final DamageSource quelle, final boolean vonSpieler)
    {
        super.dropCustomDeathLoot(level, quelle, vonSpieler);
        if (stein())
        {
            spawnAtLocation(FremdeItems.BASILISKENAUGE.get());
        }
    }

    @Override
    public void addAdditionalSaveData(final net.minecraft.nbt.CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Stein", stein());
    }

    @Override
    public void readAdditionalSaveData(final net.minecraft.nbt.CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        entityData.set(STEIN, tag.getBoolean("Stein"));
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new Bewegung<>(this, state -> {
            if (stein())
            {
                return state.setAndContinue(STEIN_ANIM);
            }
            if (state.isMoving())
            {
                return state.setAndContinue(DefaultAnimations.WALK);
            }
            return state.setAndContinue(blickt() ? BLICK_ANIM : DefaultAnimations.IDLE);
        }));
        controllers.add(DefaultAnimations.genericAttackAnimation(this, DefaultAnimations.ATTACK_BITE));
    }
}
