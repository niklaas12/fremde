package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.spawn.Netherboden;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

import java.util.EnumSet;

/**
 * Glutreiher (Die Verdammnis, passiv, einzeln oder zu zweit, Russgefieder). Ein Riesenlaeufer, der im Nether geblieben ist
 * (docs/fremde/17-nether-nachschub.md, Abschnitt 2.6). Watet durch Lava, in der er stehen kann, und sticht nach Fischen, die es nicht gibt. Dabei
 * verliert er ab und zu eine Glutfeder, hoechstens alle {@link #FEDER_PAUSE} Ticks. Tiefe Lava meidet seine Wegfindung.
 */
public class Glutreiher extends NeutralesWesen
{
    public static final int FEDER_PAUSE = 12000;
    public static final float FEDER_CHANCE = 0.25f;
    /** attack.fischen dauert 2,2 s, nach 1,1 s sticht er zu. */
    public static final int FISCHEN = 44;
    private static final int STICHT = 22;
    private static final int FLUCHT = 100;
    private static final int WEITE = 12;
    private static final RawAnimation FISCHT = RawAnimation.begin().thenPlay("attack.fischen");

    private int fischt;
    private int flucht;
    private boolean rennt;
    private long naechsteFeder;

    public Glutreiher(final EntityType<? extends Glutreiher> type, final Level level)
    {
        super(type, level);
        xpReward = 5;
        // Nicht 0: Zufaellige Spaziergaenge fuehren am Ufer entlang, in die Lava nur, wer dort hin will
        setPathfindingMalus(PathType.LAVA, 4);
        setPathfindingMalus(PathType.DANGER_FIRE, 0);
        setPathfindingMalus(PathType.DAMAGE_FIRE, 0);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 30).add(Attributes.MOVEMENT_SPEED, 0.24).add(Attributes.FOLLOW_RANGE, 24)
                .add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this)
        {
            @Override
            public boolean canUse()
            {
                return !isInLava() && super.canUse();
            }
        });
        goalSelector.addGoal(1, new PanicGoal(this, 1.7)
        {
            @Override
            protected boolean shouldPanic()
            {
                return flucht > 0;
            }
        });
        goalSelector.addGoal(3, new AvoidEntityGoal<>(this, Player.class, 10f, 1.1, 1.6, p -> !p.isShiftKeyDown()));
        goalSelector.addGoal(4, new Waten());
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 12f));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    // ---------------------------------------------------------------- Lava

    @Override
    public boolean fireImmune()
    {
        return true;
    }

    /** Er steht mit seinen Beinen am Grund, statt zu schwimmen. */
    @Override
    protected boolean isAffectedByFluids()
    {
        return !isInLava();
    }

    @Override
    public boolean isPushedByFluid(final net.neoforged.neoforge.fluids.FluidType art)
    {
        return !isInLava();
    }

    /** Lava, in der er stehen kann: einen Block tief, mit festem Grund und Platz darueber. */
    public static boolean seicht(final BlockGetter level, final BlockPos p)
    {
        return level.getFluidState(p).is(FluidTags.LAVA) && level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP)
                && level.getBlockState(p.above()).isAir() && level.getBlockState(p.above(2)).isAir();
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
                        return t == PathType.LAVA && !seicht(ctx.level(), new BlockPos(x, y, z)) ? PathType.BLOCKED : t;
                    }
                };
                nodeEvaluator.setCanPassDoors(false);
                return new PathFinder(nodeEvaluator, weite);
            }

            @Override
            public boolean isStableDestination(final BlockPos p)
            {
                return seicht(level, p) || super.isStableDestination(p);
            }
        };
    }

    // ---------------------------------------------------------------- Fischen

    /** Richtung zu Lava, die er vom Platz aus erreicht, oder {@code null}. */
    private Vec3 lava()
    {
        final int von = getRandom().nextInt(8);
        for (int i = 0; i < 8; i++)
        {
            final double w = (von + i) * Math.PI / 4;
            final Vec3 r = new Vec3(Math.cos(w), 0, Math.sin(w));
            final BlockPos p = BlockPos.containing(position().add(r.scale(1.6)));
            if (level().getFluidState(p).is(FluidTags.LAVA) || level().getBlockState(p).isAir() && level().getFluidState(p.below()).is(FluidTags.LAVA))
            {
                return r;
            }
        }
        return null;
    }

    /** Sticht nach Lava in seiner Naehe. @return ob welche da ist */
    public boolean fische()
    {
        final Vec3 r = fischt > 0 ? null : lava();
        if (r == null)
        {
            return false;
        }
        fischt = FISCHEN;
        getNavigation().stop();
        final float w = (float) (Mth.atan2(r.z, r.x) * Mth.RAD_TO_DEG) - 90f;
        setYRot(w);
        yBodyRot = w;
        yHeadRot = w;
        triggerAnim("ausloeser", "fischen");
        return true;
    }

    public boolean fischt()
    {
        return fischt > 0;
    }

    @Override
    public boolean isImmobile()
    {
        return super.isImmobile() || fischt > 0;
    }

    /** Nicht in customServerAiStep: Das ruht, solange er fischt ({@link #isImmobile}). */
    @Override
    public void aiStep()
    {
        super.aiStep();
        if (!(level() instanceof ServerLevel sl) || isNoAi() || !isAlive())
        {
            return;
        }
        flucht = Math.max(0, flucht - 1);
        if (fischt > 0 && --fischt == FISCHEN - STICHT)
        {
            final Vec3 v = position().add(Vec3.directionFromRotation(0, getYRot()).scale(1.5));
            sl.sendParticles(ParticleTypes.LAVA, v.x, v.y + 0.6, v.z, 6, 0.2, 0.1, 0.2, 0);
            playSound(FremdeSounds.GLUTREIHER_FISCHEN.get(), 1f, 0.9f + getRandom().nextFloat() * 0.3f);
            if (sl.getGameTime() >= naechsteFeder && getRandom().nextFloat() < FEDER_CHANCE)
            {
                feder(sl);
            }
        }
    }

    /** Die Feder treibt ans naechste Ufer. */
    public void feder(final ServerLevel sl)
    {
        naechsteFeder = sl.getGameTime() + FEDER_PAUSE;
        final BlockPos ufer = BlockPos.findClosestMatch(blockPosition(), 6, 3, p -> Netherboden.lage(sl, p) != null).orElse(blockPosition());
        final ItemEntity e = new ItemEntity(sl, ufer.getX() + 0.5, ufer.getY() + 0.2, ufer.getZ() + 0.5, new ItemStack(FremdeItems.GLUTFEDER.get()), 0, 0.1, 0);
        e.setDefaultPickUpDelay();
        sl.addFreshEntity(e);
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean getroffen = super.hurt(quelle, menge);
        if (getroffen && isAlive() && !level().isClientSide() && quelle.getEntity() instanceof LivingEntity)
        {
            if (fischt > 0)
            {
                fischt = 0;
                stopTriggeredAnim("ausloeser", "fischen");
            }
            flucht = FLUCHT;
        }
        return getroffen;
    }

    // ---------------------------------------------------------------- Speichern, Animation

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putLong("NaechsteFeder", naechsteFeder);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        naechsteFeder = tag.getLong("NaechsteFeder");
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new Bewegung<>(this, state -> {
            if (!state.isMoving())
            {
                rennt = false;
                return state.setAndContinue(DefaultAnimations.IDLE);
            }
            final float schnell = walkAnimation.speed();
            rennt = schnell > (rennt ? 0.6f : 0.8f);
            return state.setAndContinue(rennt ? DefaultAnimations.RUN : DefaultAnimations.WALK);
        }));
        controllers.add(Animationen.ausloeser(this, "fischen", FISCHT));
    }

    /** Geht in seichte Lava, sonst ans Ufer, steht dort eine Weile und sticht ab und zu zu. */
    private final class Waten extends Goal
    {
        private BlockPos platz;
        private int naechste = 60 + getRandom().nextInt(200);
        private int rest;
        private int bis;

        Waten()
        {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse()
        {
            if (tickCount < naechste || Lebensweise.schlaeft(Glutreiher.this))
            {
                return false;
            }
            naechste = tickCount + 100;
            platz = suche();
            return platz != null && getNavigation().moveTo(platz.getX() + 0.5, platz.getY(), platz.getZ() + 0.5, 0.8);
        }

        private BlockPos suche()
        {
            BlockPos ufer = null;
            for (int i = 0; i < 60; i++)
            {
                final BlockPos p = blockPosition().offset(getRandom().nextInt(2 * WEITE + 1) - WEITE, getRandom().nextInt(5) - 3, getRandom().nextInt(2 * WEITE + 1) - WEITE);
                if (!level().isLoaded(p))
                {
                    continue;
                }
                if (seicht(level(), p))
                {
                    return p;
                }
                if (ufer == null && level() instanceof ServerLevel sl && Netherboden.lage(sl, p) != null
                        && Direction.Plane.HORIZONTAL.stream().anyMatch(d -> sl.getFluidState(p.relative(d).below()).is(FluidTags.LAVA)))
                {
                    ufer = p;
                }
            }
            return ufer;
        }

        @Override
        public void start()
        {
            rest = 300 + getRandom().nextInt(400);
            bis = tickCount + 300;
        }

        @Override
        public boolean canContinueToUse()
        {
            return rest > 0 && (tickCount < bis || da());
        }

        private boolean da()
        {
            return distanceToSqr(platz.getX() + 0.5, getY(), platz.getZ() + 0.5) < 2.25;
        }

        @Override
        public void tick()
        {
            if (!getNavigation().isDone())
            {
                return;
            }
            rest -= 2;
            if (getRandom().nextInt(50) == 0)
            {
                fische();
            }
        }

        @Override
        public void stop()
        {
            getNavigation().stop();
            naechste = tickCount + 200 + getRandom().nextInt(400);
        }
    }
}
