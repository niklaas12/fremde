package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.constant.DefaultAnimations;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Schattenlaeufer (Das Unbekannte, feindlich, Schemen). Springt nachts von Schatten zu Schatten.
 * <ul>
 *     <li>Hat er ein Ziel, springt er alle {@link #SPRUNG_PAUSE} Ticks in einen dunklen Fleck, bevorzugt hinter das Ziel.
 *     Getroffen springt er oft weg.</li>
 *     <li>Er springt nur ins Dunkle: Blocklicht hoechstens {@link #DUNKEL_MAX}, Gesamtlicht hoechstens 7.</li>
 *     <li>Er meidet Licht: Steht er auf einem Block mit Blocklicht ab {@link #LICHT_GRENZE}, brennt es ihn, und er flieht
 *     in den naechsten Schatten.</li>
 *     <li>Seine Schlaege huellen das Ziel {@link #DUNKELHEIT_TICKS} Ticks in Dunkelheit.</li>
 *     <li>Bei Tageslicht unter freiem Himmel verblasst er (ohne Beute).</li>
 *     <li>Drops: Schattenessenz.</li>
 * </ul>
 */
public class Schattenlaeufer extends Monster implements GeoEntity, FremdWesen
{
    public static final int LICHT_GRENZE = 8;
    public static final int DUNKEL_MAX = 3;
    public static final int SPRUNG_PAUSE = 60;
    public static final int SPRUNG_WEITE = 12;
    public static final float LICHT_SCHADEN = 2f;
    public static final int DUNKELHEIT_TICKS = 80;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int sprungPause = 20;

    public Schattenlaeufer(final EntityType<? extends Schattenlaeufer> type, final Level level)
    {
        super(type, level);
        xpReward = 12;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 35).add(Attributes.MOVEMENT_SPEED, 0.32)
                .add(Attributes.ATTACK_DAMAGE, 9).add(Attributes.ARMOR, 2).add(Attributes.FOLLOW_RANGE, 32);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2, true));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    // ---------------------------------------------------------------- Licht und Schatten

    /** Hell genug, um ihn zu brennen (Fackeln, Laternen und andere Lichtquellen). */
    public static boolean hell(final Level level, final BlockPos pos)
    {
        return level.getBrightness(LightLayer.BLOCK, pos) >= LICHT_GRENZE;
    }

    /** Ein Schatten, in den er springen kann: dunkel, fester Boden, Platz fuer ihn. */
    public boolean schatten(final BlockPos pos)
    {
        final Level l = level();
        return l.getBrightness(LightLayer.BLOCK, pos) <= DUNKEL_MAX && l.getMaxLocalRawBrightness(pos) <= 7
                && l.getBlockState(pos.below()).isFaceSturdy(l, pos.below(), net.minecraft.core.Direction.UP)
                && l.noCollision(this, getDimensions(getPose()).makeBoundingBox(Vec3.atBottomCenterOf(pos)))
                && !l.containsAnyLiquid(getDimensions(getPose()).makeBoundingBox(Vec3.atBottomCenterOf(pos)));
    }

    /**
     * Sucht einen Schatten: hinter dem Ziel (falls es eines gibt), sonst irgendwo im Umkreis.
     *
     * @param ziel das Ziel, oder null fuer die Flucht
     * @return der Schatten, oder null
     */
    public BlockPos schattenSuchen(final LivingEntity ziel)
    {
        final var zufall = getRandom();
        if (ziel != null)
        {
            final Vec3 blick = ziel.getLookAngle().multiply(1, 0, 1).normalize();
            for (int i = 0; i < 12; i++)
            {
                final double weit = 2 + zufall.nextDouble() * 2;
                final double quer = (zufall.nextDouble() - 0.5) * 3;
                final BlockPos p = BlockPos.containing(ziel.getX() - blick.x * weit - blick.z * quer, ziel.getY(), ziel.getZ() - blick.z * weit + blick.x * quer);
                final BlockPos boden = bodenNahe(p);
                if (boden != null)
                {
                    return boden;
                }
            }
        }
        final Vec3 mitte = ziel != null ? ziel.position() : position();
        for (int i = 0; i < 24; i++)
        {
            final BlockPos p = BlockPos.containing(mitte.x + (zufall.nextDouble() - 0.5) * 2 * SPRUNG_WEITE, mitte.y,
                    mitte.z + (zufall.nextDouble() - 0.5) * 2 * SPRUNG_WEITE);
            final BlockPos boden = bodenNahe(p);
            if (boden != null && (ziel == null || boden.distSqr(ziel.blockPosition()) > 4))
            {
                return boden;
            }
        }
        return null;
    }

    private BlockPos bodenNahe(final BlockPos p)
    {
        for (int dy = 3; dy >= -3; dy--)
        {
            final BlockPos q = p.above(dy);
            if (schatten(q))
            {
                return q;
            }
        }
        return null;
    }

    /**
     * Springt in einen Schatten.
     *
     * @return ob er gesprungen ist
     */
    public boolean springen(final LivingEntity ziel)
    {
        final BlockPos p = schattenSuchen(ziel);
        if (p == null || !(level() instanceof ServerLevel sl))
        {
            return false;
        }
        sl.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1, getZ(), 24, 0.3, 0.8, 0.3, 0.01);
        sl.playSound(null, blockPosition(), FremdeSounds.SCHATTENLAEUFER_SPRUNG.get(), SoundSource.HOSTILE, 0.8f, 0.6f);
        teleportTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
        getNavigation().stop();
        if (ziel != null)
        {
            lookAt(ziel, 360f, 360f);
        }
        sl.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1, getZ(), 24, 0.3, 0.8, 0.3, 0.01);
        sl.playSound(null, blockPosition(), FremdeSounds.SCHATTENLAEUFER_SPRUNG.get(), SoundSource.HOSTILE, 0.8f, 0.6f);
        sprungPause = SPRUNG_PAUSE;
        return true;
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        if (sprungPause > 0)
        {
            sprungPause--;
        }
        if (tickCount % 10 == 0 && hell(level(), blockPosition()))
        {
            // Licht brennt: Schaden und Flucht in den naechsten Schatten
            hurt(damageSources().magic(), LICHT_SCHADEN);
            if (level() instanceof ServerLevel sl)
            {
                sl.sendParticles(ParticleTypes.SMOKE, getX(), getY() + 1, getZ(), 10, 0.3, 0.6, 0.3, 0.02);
            }
            if (isAlive())
            {
                springen(null);
            }
            return;
        }
        final LivingEntity ziel = getTarget();
        if (ziel != null && ziel.isAlive() && sprungPause <= 0 && distanceTo(ziel) > 3
                && !springen(ziel))
        {
            // Kein Schatten in der Naehe: nicht jeden Tick erneut suchen
            sprungPause = 10;
        }
        // Tageslicht unter freiem Himmel: verblasst ohne Beute
        if (tickCount % 20 == 0 && level().isDay() && !level().isRaining() && level().canSeeSky(blockPosition()) && !isPersistenceRequired()
                && level().getBrightness(LightLayer.SKY, blockPosition()) >= 12 && level() instanceof ServerLevel sl)
        {
            verblassen(sl);
        }
    }

    public void verblassen(final ServerLevel level)
    {
        level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1, getZ(), 20, 0.3, 0.8, 0.3, 0.02);
        level.playSound(null, blockPosition(), FremdeSounds.SCHATTENLAEUFER_RUF.get(), SoundSource.HOSTILE, 0.6f, 0.5f);
        discard();
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean getroffen = super.hurt(quelle, menge);
        if (getroffen && isAlive() && !level().isClientSide() && quelle.getEntity() instanceof LivingEntity && sprungPause <= SPRUNG_PAUSE / 2
                && getRandom().nextInt(2) == 0)
        {
            springen(getTarget());
        }
        return getroffen;
    }

    @Override
    public boolean doHurtTarget(final Entity ziel)
    {
        final boolean getroffen = super.doHurtTarget(ziel);
        if (getroffen && ziel instanceof LivingEntity l)
        {
            l.addEffect(new MobEffectInstance(MobEffects.DARKNESS, DUNKELHEIT_TICKS, 0), this);
        }
        return getroffen;
    }

    public int sprungPause()
    {
        return sprungPause;
    }

    public void sprungPauseSetzen(final int ticks)
    {
        sprungPause = ticks;
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return FremdeSounds.SCHATTENLAEUFER_RUF.get();
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.SCHATTENLAEUFER_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.SCHATTENLAEUFER_TOD.get();
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        Animationen.laufenUndAngriff(this, controllers, DefaultAnimations.ATTACK_SWING);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache()
    {
        return cache;
    }
}
