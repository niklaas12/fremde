package fantasyserver.fremde.entity;

import fantasyserver.fremde.Config;
import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.Comparator;
import java.util.EnumSet;

/**
 * Schlackenkroete (Vorhoelle, neutral, Gefallene Tiere). Eine Nebelkroete, an der die Lava haengen geblieben ist
 * (docs/fremde/15-welle10a-nether.md, Abschnitt 5.2).
 * <ul>
 *     <li>Sitzt am Ufer, oeffnet die Augen, wenn jemand auf {@link #WACH} Bloecke herankommt.</li>
 *     <li>{@link #SCHICHTEN} Schichten Kruste geben je {@link #RUESTUNG} Ruestung. Ein Treffer ab {@link #SCHWELLE} Schaden schlaegt eine ab,
 *     an der Lava waechst alle {@link #NACHWACHSEN} Ticks eine nach.</li>
 *     <li>Greift nur an, wenn man sie schlaegt oder auf sie tritt: ein Satz, der brennt, solange noch Kruste da ist.</li>
 * </ul>
 */
public class Schlackenkroete extends NeutralesWesen
{
    public static final int SCHICHTEN = 3;
    public static final double RUESTUNG = 2;
    public static final float SCHWELLE = 4;
    public static final int NACHWACHSEN = 400;
    public static final double WACH = 4;
    private static final double SATZ_WEIT = 4.5;
    /** So lange (Ticks) duckt sie sich vor dem Satz, so lange dauert er. */
    private static final int DUCKEN = 7;
    private static final int FLUG = 14;
    private static final int SATZ_PAUSE = 30;
    private static final float BRENNEN = 3;
    private static final double ZUNGE_WEIT = 4;
    private static final int SATT = 2400;
    private static final int LAVA = 3;
    private static final ResourceLocation KRUSTE_ID = Fremde.id("schlackenkruste");
    private static final RawAnimation SPRINGT = RawAnimation.begin().thenPlay("attack.satz");
    private static final RawAnimation SCHNAPPT = RawAnimation.begin().thenPlay("attack.zunge");
    private static final EntityDataAccessor<Integer> KRUSTE = SynchedEntityData.defineId(Schlackenkroete.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> OFFEN = SynchedEntityData.defineId(Schlackenkroete.class, EntityDataSerializers.BOOLEAN);

    private int waechst;
    private int satt;
    private Rauchfalter beute;
    private int schnappt;

    public Schlackenkroete(final EntityType<? extends Schlackenkroete> type, final Level level)
    {
        super(type, level);
        xpReward = 5;
        setPathfindingMalus(PathType.DANGER_FIRE, 0);
        setPathfindingMalus(PathType.DAMAGE_FIRE, 0);
        kruste(SCHICHTEN);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 24).add(Attributes.MOVEMENT_SPEED, 0.18)
                .add(Attributes.ATTACK_DAMAGE, 5).add(Attributes.KNOCKBACK_RESISTANCE, 0.5).add(Attributes.FOLLOW_RANGE, 16);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(KRUSTE, SCHICHTEN);
        builder.define(OFFEN, false);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new Satz());
        goalSelector.addGoal(4, new ZumUfer());
        // Sie sitzt stundenlang: im Mittel ein paar Schritte je Minute
        goalSelector.addGoal(6, new RandomStrollGoal(this, 0.8, 1200));
        targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
    }

    @Override
    public boolean fireImmune()
    {
        return true;
    }

    // ---------------------------------------------------------------- Kruste

    public int kruste()
    {
        return entityData.get(KRUSTE);
    }

    public void kruste(final int schichten)
    {
        entityData.set(KRUSTE, Math.clamp(schichten, 0, SCHICHTEN));
        final AttributeInstance r = getAttribute(Attributes.ARMOR);
        if (r != null)
        {
            r.removeModifier(KRUSTE_ID);
            r.addTransientModifier(new AttributeModifier(KRUSTE_ID, kruste() * RUESTUNG, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    /** Sind die Augen offen? Geschlossen sieht sie aus wie ein Haufen Magma. */
    public boolean offen()
    {
        return entityData.get(OFFEN);
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean getroffen = super.hurt(quelle, menge);
        if (getroffen && menge >= SCHWELLE && kruste() > 0 && level() instanceof ServerLevel sl)
        {
            kruste(kruste() - 1);
            waechst = 0;
            sl.playSound(null, blockPosition(), FremdeSounds.SCHLACKENKROETE_KRUSTE.get(), SoundSource.NEUTRAL, 1f, 0.9f + random.nextFloat() * 0.2f);
            sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BLACKSTONE.defaultBlockState()), getX(), getY() + 0.6, getZ(), 18, 0.4, 0.2, 0.4, 0.1);
        }
        return getroffen;
    }

    private boolean anLava(final BlockPos p)
    {
        for (final BlockPos q : BlockPos.betweenClosed(p.offset(-LAVA, -2, -LAVA), p.offset(LAVA, 0, LAVA)))
        {
            if (level().isLoaded(q) && level().getFluidState(q).is(FluidTags.LAVA))
            {
                return true;
            }
        }
        return false;
    }

    // ---------------------------------------------------------------- Verhalten

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        if (tickCount % 5 == 0)
        {
            final Player p = level().getNearestPlayer(this, WACH);
            entityData.set(OFFEN, getTarget() != null || p != null);
            if (p != null && getTarget() == null && trittAuf(p) && canAttack(p))
            {
                setTarget(p);
            }
        }
        if (tickCount % 20 == 0 && kruste() < SCHICHTEN && anLava(blockPosition()) && (waechst += 20) >= NACHWACHSEN)
        {
            waechst = 0;
            kruste(kruste() + 1);
            level().playSound(null, blockPosition(), FremdeSounds.SCHLACKENKROETE_KRUSTE.get(), SoundSource.NEUTRAL, 0.5f, 0.6f);
        }
        zunge();
    }

    private boolean trittAuf(final Player p)
    {
        final double x = p.getX() - getX();
        final double z = p.getZ() - getZ();
        return x * x + z * z < 0.75 * 0.75 && p.getY() < getY() + getBbHeight() + 0.1 && p.getY() > getY() - 0.6;
    }

    /** Schnappt nach einem Rauchfalter, der vorbeifliegt. */
    private void zunge()
    {
        if (beute != null && --schnappt <= 0)
        {
            if (beute.isAlive() && beute.distanceToSqr(this) < (ZUNGE_WEIT + 1.5) * (ZUNGE_WEIT + 1.5))
            {
                beute.discard();
                heal(2);
                satt = SATT;
            }
            beute = null;
        }
        if (satt > 0)
        {
            satt--;
        }
        else if (beute == null && tickCount % 20 == 0 && getTarget() == null && Config.LEBENSWEISE.get())
        {
            level().getEntitiesOfClass(Rauchfalter.class, getBoundingBox().inflate(ZUNGE_WEIT), f -> f.isAlive() && !f.hasCustomName() && !f.isLeashed() && hasLineOfSight(f))
                    .stream().min(Comparator.comparingDouble(this::distanceToSqr)).ifPresent(this::schnappe);
        }
    }

    public void schnappe(final Rauchfalter falter)
    {
        beute = falter;
        schnappt = 4;
        final double x = falter.getX() - getX();
        final double z = falter.getZ() - getZ();
        setYRot((float) Math.toDegrees(Math.atan2(z, x)) - 90);
        yBodyRot = getYRot();
        yHeadRot = getYRot();
        triggerAnim("ausloeser", "zunge");
        playSound(FremdeSounds.SCHLACKENKROETE_ZUNGE.get(), 0.8f, 0.8f);
    }

    @Override
    public boolean doHurtTarget(final Entity ziel)
    {
        final boolean getroffen = super.doHurtTarget(ziel);
        if (getroffen && kruste() > 0)
        {
            ziel.igniteForSeconds(BRENNEN);
        }
        return getroffen;
    }

    @Override
    public boolean causeFallDamage(final float distanz, final float faktor, final DamageSource quelle)
    {
        return super.causeFallDamage(distanz - 3, faktor, quelle);
    }

    // ---------------------------------------------------------------- Speichern, Animation

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putInt("Kruste", kruste());
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        kruste(tag.contains("Kruste") ? tag.getInt("Kruste") : SCHICHTEN);
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(Animationen.laufen(this));
        controllers.add(Animationen.ausloeser(this, "satz", SPRINGT).triggerableAnim("zunge", SCHNAPPT));
    }

    // ---------------------------------------------------------------- Ziele

    /** Kriecht heran, duckt sich und springt. Trifft jeder Satz hoechstens einmal. */
    private final class Satz extends Goal
    {
        private int pause;
        private int zeit;
        private boolean getroffen;
        private int neuerWeg;

        Satz()
        {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse()
        {
            return getTarget() != null && getTarget().isAlive();
        }

        @Override
        public void start()
        {
            zeit = 0;
            pause = 0;
            neuerWeg = 0;
        }

        @Override
        public boolean requiresUpdateEveryTick()
        {
            return true;
        }

        @Override
        public void tick()
        {
            final LivingEntity ziel = getTarget();
            if (ziel == null)
            {
                return;
            }
            getLookControl().setLookAt(ziel, 30f, 30f);
            if (zeit > 0)
            {
                springt(ziel);
                return;
            }
            if (--pause <= 0 && onGround() && distanceToSqr(ziel) < SATZ_WEIT * SATZ_WEIT && hasLineOfSight(ziel))
            {
                getNavigation().stop();
                zeit = 1;
                getroffen = false;
                triggerAnim("ausloeser", "satz");
                return;
            }
            if (--neuerWeg <= 0)
            {
                neuerWeg = 10;
                getNavigation().moveTo(ziel, 1.4);
            }
        }

        private void springt(final LivingEntity ziel)
        {
            zeit++;
            if (zeit == DUCKEN)
            {
                final Vec3 hin = ziel.position().subtract(position());
                final double weit = Math.max(0.1, hin.horizontalDistance());
                final double schub = Math.min(0.75, 0.22 + weit * 0.11);
                setDeltaMovement(hin.x / weit * schub, 0.36, hin.z / weit * schub);
                hasImpulse = true;
                playSound(FremdeSounds.SCHLACKENKROETE_SATZ.get(), 1f, 0.7f);
            }
            if (zeit > DUCKEN && !getroffen && getBoundingBox().inflate(0.35).intersects(ziel.getBoundingBox()))
            {
                getroffen = true;
                doHurtTarget(ziel);
            }
            if (zeit > DUCKEN + FLUG || zeit > DUCKEN + 4 && onGround())
            {
                zeit = 0;
                pause = SATZ_PAUSE;
            }
        }

        @Override
        public void stop()
        {
            getNavigation().stop();
        }
    }

    /** Weggelockt kriecht sie zurueck an die Lava. */
    private final class ZumUfer extends Goal
    {
        ZumUfer()
        {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse()
        {
            if (getTarget() != null || random.nextInt(reducedTickDelay(60)) != 0 || anLava(blockPosition()))
            {
                return false;
            }
            for (int i = 0; i < 12; i++)
            {
                final Vec3 p = DefaultRandomPos.getPos(Schlackenkroete.this, 12, 6);
                if (p != null && anLava(BlockPos.containing(p)))
                {
                    return getNavigation().moveTo(p.x, p.y, p.z, 1.0);
                }
            }
            return false;
        }

        @Override
        public boolean canContinueToUse()
        {
            return getTarget() == null && !getNavigation().isDone();
        }
    }
}
