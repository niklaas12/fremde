package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.spawn.Netherboden;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Versunkener (Die Verdammnis, feindlich, gross, Schuldtraeger). Steckt bis zur Brust im Boden (docs/fremde/16-welle10b-nether.md, Abschnitt 2.3).
 * <ul>
 *     <li>Ohne Ziel sinkt er ein und sieht aus wie Geroell. Ab {@link #WECKT} Bloecken graebt er sich hervor.</li>
 *     <li>Armhieb mit {@link #AUSHOLEN} Ticks Ansage, {@link #WEITE} Bloecke weit nach vorn. Trifft er niemanden, steckt er {@link #STECKEN} Ticks
 *     fest und nimmt doppelten Schaden.</li>
 *     <li>Er verlaesst natuerlichen Boden nie: Die Wegfindung kennt keinen anderen, und {@link #move} haelt ihn am Rand auf. Wer auf gebautem
 *     Boden steht, den gibt er nach {@link #AUFGEBEN} Ticks auf, ausser er wurde von ihm geschlagen.</li>
 * </ul>
 */
public class Versunkener extends Monster implements GeoEntity, FremdWesen
{
    public static final double WECKT = 9;
    public static final double WEITE = 4.5;
    /** Bis die Faust aufschlaegt (attack.hieb bei 0,8 s, dazu 2 Ticks Uebergang). */
    public static final int AUSHOLEN = 18;
    public static final int STECKEN = 40;
    public static final int PAUSE = 50;
    public static final int AUFGEBEN = 100;
    /** So viele Ticks ohne Ziel, dann sinkt er ein. */
    public static final int EINSINKEN = 200;
    /** Halber Winkel vor ihm, den der Hieb ueberstreicht (Kosinus). */
    private static final double BOGEN = 0.35;
    /** In den letzten Ticks dreht er sich nicht mehr mit: So kann man seitlich ausweichen. */
    private static final int FESTGELEGT = 7;
    private static final RawAnimation LAUERN = RawAnimation.begin().thenLoop("misc.lauern");
    private static final RawAnimation STECKT = RawAnimation.begin().thenLoop("misc.stecken");
    private static final RawAnimation HIEB = RawAnimation.begin().thenPlay("attack.hieb");
    private static final EntityDataAccessor<Boolean> LAUERT = SynchedEntityData.defineId(Versunkener.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> FEST = SynchedEntityData.defineId(Versunkener.class, EntityDataSerializers.BOOLEAN);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int holtAus;
    private int pause;
    private int steckt;
    private int ruhe;
    private int entzogen;

    public Versunkener(final EntityType<? extends Versunkener> type, final Level level)
    {
        super(type, level);
        xpReward = 25;
        setPathfindingMalus(PathType.DANGER_FIRE, 0);
        setPathfindingMalus(PathType.DAMAGE_FIRE, 0);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 110).add(Attributes.ARMOR, 6).add(Attributes.ATTACK_DAMAGE, 13)
                .add(Attributes.MOVEMENT_SPEED, 0.12).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, 20).add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(LAUERT, false);
        builder.define(FEST, false);
    }

    @Override
    public void onSyncedDataUpdated(final EntityDataAccessor<?> was)
    {
        super.onSyncedDataUpdated(was);
        if (LAUERT.equals(was))
        {
            refreshDimensions();
        }
    }

    @Override
    protected EntityDimensions getDefaultDimensions(final Pose haltung)
    {
        final EntityDimensions d = super.getDefaultDimensions(haltung);
        return lauert() ? d.scale(1, 0.4f) : d;
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.3, true)
        {
            @Override
            protected void checkAndPerformAttack(final LivingEntity ziel)
            {
                if (holtAus <= 0 && steckt <= 0 && pause <= 0 && distanceTo(ziel) < WEITE - 0.7 && getSensing().hasLineOfSight(ziel))
                {
                    holeAus();
                }
            }
        });
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8)
        {
            @Override
            public boolean canUse()
            {
                return !lauert() && super.canUse();
            }
        });
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, p -> weckt(p)));
    }

    /** Wen er von sich aus angreift: nah genug, auf natuerlichem Boden und nicht an einem bewohnten Ort. */
    public boolean weckt(final LivingEntity p)
    {
        return distanceToSqr(p) < WECKT * WECKT && natuerlich(p.getX(), p.getY(), p.getZ()) && !Ziele.bewohnt(p);
    }

    @Override
    public boolean fireImmune()
    {
        return true;
    }

    @Override
    public boolean isPushable()
    {
        return false;
    }

    // ---------------------------------------------------------------- Nur natuerlicher Boden

    /** Ist der naechste feste Block bis drei Bloecke unter dieser Stelle natuerlicher Netherboden? */
    private boolean natuerlich(final double x, final double y, final double z)
    {
        final BlockPos.MutableBlockPos p = BlockPos.containing(x, y + 0.6, z).mutable();
        for (int i = 0; i < 5; i++)
        {
            final BlockState b = level().getBlockState(p);
            if (!b.getCollisionShape(level(), p).isEmpty())
            {
                return b.is(Netherboden.NATUERLICH);
            }
            p.move(0, -1, 0);
        }
        return false;
    }

    /** Was ihn auch schiebt: Ueber den Rand des natuerlichen Bodens kommt er nicht. */
    @Override
    public void move(final MoverType art, final Vec3 weg)
    {
        if (!level().isClientSide() && weg.horizontalDistanceSqr() > 1.0e-7)
        {
            final Vec3 voraus = weg.multiply(1, 0, 1).normalize().scale(0.9);
            if (!natuerlich(getX() + weg.x + voraus.x, getY(), getZ() + weg.z + voraus.z))
            {
                setDeltaMovement(getDeltaMovement().multiply(0, 1, 0));
                super.move(art, new Vec3(0, weg.y, 0));
                return;
            }
        }
        super.move(art, weg);
    }

    @Override
    protected PathNavigation createNavigation(final Level level)
    {
        return new GroundPathNavigation(this, level)
        {
            @Override
            protected PathFinder createPathFinder(final int weite)
            {
                nodeEvaluator = new WalkNodeEvaluator()
                {
                    @Override
                    public PathType getPathType(final PathfindingContext ctx, final int x, final int y, final int z)
                    {
                        final PathType t = super.getPathType(ctx, x, y, z);
                        return t != PathType.OPEN && t.getMalus() >= 0 && !ctx.getBlockState(new BlockPos(x, y - 1, z)).is(Netherboden.NATUERLICH) ? PathType.BLOCKED : t;
                    }
                };
                nodeEvaluator.setCanPassDoors(false);
                return new PathFinder(nodeEvaluator, weite);
            }
        };
    }

    // ---------------------------------------------------------------- Lauern

    public boolean lauert()
    {
        return entityData.get(LAUERT);
    }

    public void lauere()
    {
        getNavigation().stop();
        entityData.set(LAUERT, true);
    }

    public void taucheAuf()
    {
        if (lauert())
        {
            entityData.set(LAUERT, false);
            pause = 25;
            playSound(FremdeSounds.VERSUNKENER_AUFTAUCHEN.get(), 1.4f, 0.8f);
            staub(50, 1.2);
        }
    }

    private void staub(final int n, final double breit)
    {
        final BlockState boden = level().getBlockState(getOnPos());
        if (level() instanceof ServerLevel sl && !boden.isAir())
        {
            sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, boden), getX(), getY() + 0.2, getZ(), n, breit, 0.2, breit, 0.15);
        }
    }

    /** Steckt er nach einem Fehlschlag fest? */
    public boolean fest()
    {
        return entityData.get(FEST);
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        pause = Math.max(0, pause - 1);
        final LivingEntity ziel = getTarget();
        if (steckt > 0)
        {
            getNavigation().stop();
            if (--steckt == 0)
            {
                entityData.set(FEST, false);
                pause = 10;
            }
            return;
        }
        if (holtAus > 0)
        {
            getNavigation().stop();
            if (ziel != null && holtAus > FESTGELEGT)
            {
                final Vec3 hin = ziel.position().subtract(position());
                drehe((float) (Mth.atan2(hin.z, hin.x) * Mth.RAD_TO_DEG) - 90f);
            }
            if (--holtAus == 0)
            {
                schlage();
            }
            return;
        }
        if (ziel == null)
        {
            entzogen = 0;
            if (lauert())
            {
                if (tickCount % 40 == 0 && level() instanceof ServerLevel sl)
                {
                    sl.sendParticles(ParticleTypes.SMOKE, getX(), getY() + 0.7, getZ(), 2, 0.3, 0.1, 0.3, 0.01);
                }
            }
            else if (++ruhe > EINSINKEN && onGround())
            {
                lauere();
            }
            return;
        }
        ruhe = 0;
        taucheAuf();
        if (tickCount % 20 == 0)
        {
            entzogen = ziel instanceof Player && ziel != getLastHurtByMob() && !natuerlich(ziel.getX(), ziel.getY(), ziel.getZ()) ? entzogen + 20 : 0;
            if (entzogen >= AUFGEBEN)
            {
                entzogen = 0;
                Ziele.vergessen(this);
            }
        }
    }

    private void drehe(final float winkel)
    {
        final float w = Mth.approachDegrees(getYRot(), winkel, 12);
        setYRot(w);
        yBodyRot = w;
        yHeadRot = w;
    }

    // ---------------------------------------------------------------- Hieb

    public boolean holtAus()
    {
        return holtAus > 0;
    }

    public void holeAus()
    {
        holtAus = AUSHOLEN;
        pause = PAUSE;
        triggerAnim("ausloeser", "hieb");
        playSound(FremdeSounds.VERSUNKENER_HIEB.get(), 1.2f, 0.7f);
    }

    /** Faehrt mit dem Arm vor sich nieder. Trifft er niemanden, steckt er fest. @return Anzahl Getroffener */
    public int schlage()
    {
        if (!(level() instanceof ServerLevel sl))
        {
            return 0;
        }
        final Vec3 blick = Vec3.directionFromRotation(0, getYRot());
        sl.playSound(null, blockPosition(), FremdeSounds.VERSUNKENER_EINSCHLAG.get(), SoundSource.HOSTILE, 1.6f, 0.7f);
        final Vec3 vorn = position().add(blick.scale(2.6));
        final BlockState boden = sl.getBlockState(BlockPos.containing(vorn.x, vorn.y - 0.5, vorn.z));
        if (!boden.isAir())
        {
            sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, boden), vorn.x, vorn.y + 0.1, vorn.z, 40, 1, 0.1, 1, 0.2);
        }
        int n = 0;
        for (final LivingEntity l : sl.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(WEITE, 1, WEITE),
                l -> l != this && l.isAlive() && !(l instanceof FremdWesen) && l.distanceTo(this) <= WEITE && canAttack(l) && hasLineOfSight(l)))
        {
            final Vec3 hin = l.position().subtract(position()).multiply(1, 0, 1);
            if ((hin.lengthSqr() < 1.5 || hin.normalize().dot(blick) > BOGEN) && doHurtTarget(l))
            {
                n++;
            }
        }
        if (n == 0)
        {
            steckt = STECKEN;
            entityData.set(FEST, true);
        }
        return n;
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        return super.hurt(quelle, fest() && !quelle.is(DamageTypeTags.BYPASSES_INVULNERABILITY) ? menge * 2 : menge);
    }

    // ---------------------------------------------------------------- Speichern, Klang, Animation

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Lauert", lauert());
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        entityData.set(LAUERT, tag.getBoolean("Lauert"));
    }

    /** Eingesunken bleibt er still. */
    @Override
    protected SoundEvent getAmbientSound()
    {
        return lauert() ? null : FremdeSounds.stimme(this, "ambient");
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.stimme(this, "hurt");
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.stimme(this, "death");
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new Bewegung<>(this, state -> state.setAndContinue(fest() ? STECKT : lauert() ? LAUERN : state.isMoving() ? DefaultAnimations.WALK : DefaultAnimations.IDLE)));
        controllers.add(Animationen.ausloeser(this, "hieb", HIEB));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache()
    {
        return cache;
    }
}
