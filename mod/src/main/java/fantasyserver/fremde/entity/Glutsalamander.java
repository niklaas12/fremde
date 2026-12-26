package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.inhalt.GlutfeuerBlock;
import fantasyserver.fremde.zivil.Zivilisation;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveToBlockGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

import java.util.EnumSet;

/**
 * Glutsalamander (Tiefe Fremde, neutral; docs/fremde/12-drachen.md, Abschnitt 4).
 * <ul>
 *     <li>Feuerfest. Schwimmt halb eingetaucht in Lava und kommt nur in deren Naehe vor ({@link #lavaInDerNaehe}).</li>
 *     <li>An Land rollt er sich ein und schlaeft in einem kleinen Glutfeuer, das brennt, solange er schlaeft. Loescht es jemand, ist er
 *     auf den naechsten Spieler wuetend. Das Feuer entsteht nur auf freiem, unbebautem Boden.</li>
 *     <li>Wasser und Schneebaelle verletzen ihn, Regen nicht. Sein Biss setzt in Brand.</li>
 * </ul>
 */
public class Glutsalamander extends NeutralesWesen
{
    public static final int LAVA_WEITE = 8;
    public static final double WECK_WEITE = 8.0;
    public static final int BRAND_SEKUNDEN = 4;
    public static final float SCHNEEBALL = 3f;
    /** So lange bleibt er nach dem Schlaf wach. Sonst laege er fast nur an Land und kaeme kaum in die Lava. */
    public static final int WACHZEIT = 1200;

    private static final RawAnimation SCHLAFEN = RawAnimation.begin().thenLoop("misc.schlafen");
    private static final EntityDataAccessor<Boolean> SCHLAEFT = SynchedEntityData.defineId(Glutsalamander.class, EntityDataSerializers.BOOLEAN);

    private BlockPos glutbett;

    public Glutsalamander(final EntityType<? extends Glutsalamander> type, final Level level)
    {
        super(type, level);
        xpReward = 6;
        setPathfindingMalus(PathType.LAVA, 0);
        setPathfindingMalus(PathType.DANGER_FIRE, 0);
        setPathfindingMalus(PathType.DAMAGE_FIRE, 0);
        setPathfindingMalus(PathType.WATER, -1);
        setPathfindingMalus(PathType.WATER_BORDER, 8);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 24)
                .add(Attributes.MOVEMENT_SPEED, 0.23)
                .add(Attributes.ATTACK_DAMAGE, 5)
                .add(Attributes.FOLLOW_RANGE, 24);
    }

    /** Lava in der Naehe? Nur dort spawnt er (Spawner). */
    public static boolean lavaInDerNaehe(final LevelReader level, final BlockPos p, final int r)
    {
        for (final BlockPos q : BlockPos.withinManhattan(p, r, r / 2, r))
        {
            if (level.getFluidState(q).is(FluidTags.LAVA))
            {
                return true;
            }
        }
        return false;
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(SCHLAEFT, false);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this)
        {
            // In der Lava traegt ihn canStandOnFluid. FloatGoal wuerde ihn dort huepfen lassen
            @Override
            public boolean canUse()
            {
                return isInWater() && super.canUse();
            }
        });
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.3, true));
        goalSelector.addGoal(2, new Schlaf(this));
        goalSelector.addGoal(3, new ZurLava(this));
        goalSelector.addGoal(5, new RandomStrollGoal(this, 1.0, 80));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    @Override
    protected PathNavigation createNavigation(final Level level)
    {
        return new LavaNavigation(this, level);
    }

    // ---------------------------------------------------------------- Lava und Wasser

    @Override
    public boolean fireImmune()
    {
        return true;
    }

    @Override
    public boolean canStandOnFluid(final FluidState fluid)
    {
        return fluid.is(FluidTags.LAVA);
    }

    @Override
    public boolean isSensitiveToWater()
    {
        return true;
    }

    /** Regen macht ihm nichts, nur Wasser, in dem er steht. */
    @Override
    public boolean isInWaterRainOrBubble()
    {
        return isInWaterOrBubble();
    }

    @Override
    public void tick()
    {
        super.tick();
        treibe();
    }

    /** Traegt ihn an der Oberflaeche der Lava, wie den Schreiter, nur zuegiger. */
    private void treibe()
    {
        if (!isInLava())
        {
            return;
        }
        if (CollisionContext.of(this).isAbove(LiquidBlock.STABLE_SHAPE, blockPosition(), true) && !level().getFluidState(blockPosition().above()).is(FluidTags.LAVA))
        {
            setOnGround(true);
        }
        else
        {
            setDeltaMovement(getDeltaMovement().scale(0.5).add(0, 0.08, 0));
        }
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean getroffen = super.hurt(quelle, quelle.getDirectEntity() instanceof Snowball ? Math.max(menge, SCHNEEBALL) : menge);
        if (getroffen && !level().isClientSide())
        {
            wache();
        }
        return getroffen;
    }

    @Override
    public boolean doHurtTarget(final Entity ziel)
    {
        final boolean ok = super.doHurtTarget(ziel);
        if (ok)
        {
            ziel.igniteForSeconds(BRAND_SEKUNDEN);
        }
        return ok;
    }

    // ---------------------------------------------------------------- Schlaf im Feuer

    public boolean schlaeft()
    {
        return entityData.get(SCHLAEFT);
    }

    /** Legt sich hin. Wo der Boden frei und unbebaut ist, entzuendet er sein Glutfeuer. */
    public void legeDich()
    {
        getNavigation().stop();
        entityData.set(SCHLAEFT, true);
        glutbett = null;
        final BlockPos p = blockPosition();
        if (level() instanceof ServerLevel sl && sl.getBlockState(p).isAir() && Zivilisation.grad(sl, p) <= Glutfalter.ZIVIL_GRENZE && GlutfeuerBlock.setze(sl, p))
        {
            glutbett = p;
        }
    }

    public void wache()
    {
        entityData.set(SCHLAEFT, false);
        glutbett = null;
    }

    /** Ob hier einer in seinem Feuer schlaeft: Dann erlischt es nicht von selbst (GlutfeuerBlock). */
    public static boolean naehrt(final ServerLevel level, final BlockPos feuer)
    {
        return !level.getEntitiesOfClass(Glutsalamander.class, new AABB(feuer).inflate(1), g -> g.isAlive() && g.schlaeft() && feuer.equals(g.glutbett)).isEmpty();
    }

    /** Sein Feuer ist aus, und er war es nicht: Er wacht auf und geht auf den naechsten Spieler los. */
    public void pruefeFeuer()
    {
        if (glutbett == null || GlutfeuerBlock.istGlut(level(), glutbett))
        {
            return;
        }
        wache();
        level().playSound(null, blockPosition(), FremdeSounds.GLUTSALAMANDER_WUT.get(), SoundSource.NEUTRAL, 1f, 1f);
        final Player p = level().getNearestPlayer(getX(), getY(), getZ(), WECK_WEITE, e -> e instanceof Player s && !s.isCreative() && !s.isSpectator());
        if (p != null)
        {
            setTarget(p);
        }
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new Bewegung<>(this, state -> {
            if (schlaeft())
            {
                return state.setAndContinue(SCHLAFEN);
            }
            if (!state.isMoving())
            {
                return state.setAndContinue(DefaultAnimations.IDLE);
            }
            return state.setAndContinue(isInLava() ? DefaultAnimations.SWIM : DefaultAnimations.WALK);
        }));
        controllers.add(Animationen.angriff(this, DefaultAnimations.ATTACK_BITE));
    }

    private static class Schlaf extends Goal
    {
        private final Glutsalamander tier;
        private int rest;
        private int wachBis;

        Schlaf(final Glutsalamander tier)
        {
            this.tier = tier;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse()
        {
            return tier.tickCount >= wachBis && tier.getTarget() == null && tier.onGround() && !tier.isInLava() && !tier.isInWater() && tier.random.nextInt(reducedTickDelay(200)) == 0;
        }

        @Override
        public boolean canContinueToUse()
        {
            return rest > 0 && tier.schlaeft() && tier.getTarget() == null && !tier.isInWater();
        }

        @Override
        public void start()
        {
            rest = 600 + tier.random.nextInt(600);
            tier.legeDich();
        }

        @Override
        public boolean requiresUpdateEveryTick()
        {
            return true;
        }

        @Override
        public void tick()
        {
            if (--rest % 5 == 0)
            {
                tier.pruefeFeuer();
            }
        }

        @Override
        public void stop()
        {
            wachBis = tier.tickCount + WACHZEIT;
            tier.wache();
        }
    }

    /** Zurueck in die Lava, wenn er eine Weile an Land war. */
    private static class ZurLava extends MoveToBlockGoal
    {
        private final Glutsalamander tier;

        ZurLava(final Glutsalamander tier)
        {
            super(tier, 1.1, LAVA_WEITE, 3);
            this.tier = tier;
        }

        @Override
        public BlockPos getMoveToTarget()
        {
            return blockPos;
        }

        @Override
        public boolean canUse()
        {
            return !tier.isInLava() && super.canUse();
        }

        @Override
        public boolean canContinueToUse()
        {
            return !tier.isInLava() && isValidTarget(tier.level(), blockPos);
        }

        @Override
        protected boolean isValidTarget(final LevelReader level, final BlockPos pos)
        {
            return level.getBlockState(pos).is(Blocks.LAVA) && level.getBlockState(pos.above()).isAir();
        }
    }

    /** Geht auch durch Lava und Feuer. */
    private static class LavaNavigation extends GroundPathNavigation
    {
        LavaNavigation(final Glutsalamander tier, final Level level)
        {
            super(tier, level);
        }

        @Override
        protected boolean hasValidPathType(final PathType typ)
        {
            return typ == PathType.LAVA || typ == PathType.DAMAGE_FIRE || typ == PathType.DANGER_FIRE || super.hasValidPathType(typ);
        }

        @Override
        public boolean isStableDestination(final BlockPos pos)
        {
            return level.getBlockState(pos).is(Blocks.LAVA) || super.isStableDestination(pos);
        }
    }
}
