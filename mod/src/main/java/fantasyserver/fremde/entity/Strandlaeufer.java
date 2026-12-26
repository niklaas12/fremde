package fantasyserver.fremde.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;

import java.util.Comparator;
import java.util.EnumSet;

/**
 * Strandlaeufer (Laufvoegel, passiv, Strand, docs/fremde/02-wesen.md). Kleine Strandvoegel, die im Schwarm ueber den Sand rennen.
 * <ul>
 *     <li>Scheu: Der ganze Schwarm rennt vor Spielern davon, die naeher als {@link #SCHEU} Bloecke kommen und nicht schleichen.</li>
 *     <li>Getroffen geraten sie in Panik. Sie fliegen nicht.</li>
 * </ul>
 */
public class Strandlaeufer extends NeutralesWesen
{
    public static final float SCHEU = 6f;
    /** So nah muss ein Artgenosse sein, damit er mitrennt, wenn einer aus dem Schwarm aufgescheucht wird. Startwert. */
    public static final double SCHWARM = 8.0;

    public Strandlaeufer(final EntityType<? extends Strandlaeufer> type, final Level level)
    {
        super(type, level);
        xpReward = 1;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 4).add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 0).add(Attributes.FOLLOW_RANGE, 16);
    }

    /** Wer sie aufscheucht: Spieler, die nicht schleichen (kreative eingeschlossen, die Voegel kennen keinen Unterschied). */
    public static boolean scheucht(final net.minecraft.world.entity.LivingEntity e)
    {
        return e instanceof Player p && !p.isSpectator() && !p.isShiftKeyDown();
    }

    private boolean aufgescheucht(final Player p)
    {
        return p.distanceToSqr(this) <= SCHEU * SCHEU && getSensing().hasLineOfSight(p);
    }

    /** Vor wem er davonrennt: Der Spieler ist ihm selbst oder einem aus seinem Schwarm zu nah gekommen. Sonst null. */
    public Player scheucher()
    {
        final double weit = SCHEU + SCHWARM;
        Player naechster = null;
        for (final Player p : level().players())
        {
            if (scheucht(p) && p.isAlive() && p.distanceToSqr(this) <= weit * weit
                    && (naechster == null || p.distanceToSqr(this) < naechster.distanceToSqr(this))
                    && (aufgescheucht(p) || !level().getEntitiesOfClass(Strandlaeufer.class, getBoundingBox().inflate(SCHWARM),
                    v -> v != this && v.isAlive() && v.getType() == getType() && v.aufgescheucht(p)).isEmpty()))
            {
                naechster = p;
            }
        }
        return naechster;
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.8));
        goalSelector.addGoal(2, new Davonrennen(this));
        goalSelector.addGoal(4, new Schwarmlauf());
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(Animationen.laufen(this));
    }

    /**
     * Wie {@link AvoidEntityGoal}, aber fuer den ganzen Schwarm. Dessen Suche uebersieht ausserdem kreative Spieler und auf Friedlich alle
     * ({@code TargetingConditions.forCombat}).
     */
    private static class Davonrennen extends AvoidEntityGoal<Player>
    {
        private final Strandlaeufer vogel;

        Davonrennen(final Strandlaeufer vogel)
        {
            super(vogel, Player.class, SCHEU, 1.5, 1.9, Strandlaeufer::scheucht);
            this.vogel = vogel;
        }

        @Override
        public boolean canUse()
        {
            toAvoid = vogel.scheucher();
            if (toAvoid == null)
            {
                return false;
            }
            final Vec3 weg = DefaultRandomPos.getPosAway(mob, 16, 7, toAvoid.position());
            if (weg == null || toAvoid.distanceToSqr(weg) < toAvoid.distanceToSqr(mob))
            {
                return false;
            }
            path = pathNav.createPath(weg.x, weg.y, weg.z, 0);
            return path != null;
        }
    }

    /** Ob das eine Stelle dicht am Wasser ist: fester Boden, Luft darueber und Wasser gleich daneben. */
    public static boolean wasserlinie(final Level level, final BlockPos p)
    {
        if (!level.getBlockState(p).getCollisionShape(level, p).isEmpty() || !level.getFluidState(p).isEmpty()
                || !level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP))
        {
            return false;
        }
        for (final Direction d : Direction.Plane.HORIZONTAL)
        {
            if (level.getFluidState(p.relative(d).below()).is(FluidTags.WATER) || level.getFluidState(p.relative(d)).is(FluidTags.WATER))
            {
                return true;
            }
        }
        return false;
    }

    /**
     * Der Schwarm rennt als Ganzes ein Stueck an der Wasserlinie entlang, haelt an und rennt weiter. Es fuehrt immer derselbe (die kleinste
     * Nummer), die anderen laufen ihm nach.
     */
    private final class Schwarmlauf extends Goal
    {
        private int naechster = 40 + getRandom().nextInt(100);

        Schwarmlauf()
        {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        private Strandlaeufer anfuehrer()
        {
            return level().getEntitiesOfClass(Strandlaeufer.class, getBoundingBox().inflate(2 * SCHWARM), v -> v.isAlive() && v.getType() == getType()).stream()
                    .min(Comparator.comparingInt(Entity::getId)).orElse(Strandlaeufer.this);
        }

        @Override
        public boolean canUse()
        {
            if (tickCount < naechster)
            {
                return false;
            }
            final Strandlaeufer vorn = anfuehrer();
            if (vorn != Strandlaeufer.this)
            {
                naechster = tickCount + 10;
                if (distanceToSqr(vorn) < 9)
                {
                    return false;
                }
                final Vec3 ziel = vorn.position().add(getRandom().nextGaussian() * 1.2, 0, getRandom().nextGaussian() * 1.2);
                return getNavigation().moveTo(ziel.x, ziel.y, ziel.z, distanceToSqr(vorn) > 36 ? 1.5 : 1.25);
            }
            naechster = tickCount + 60 + getRandom().nextInt(100);
            for (int i = 0; i < 24; i++)
            {
                final BlockPos p = blockPosition().offset(getRandom().nextInt(17) - 8, getRandom().nextInt(5) - 2, getRandom().nextInt(17) - 8);
                if (p.distSqr(blockPosition()) > 9 && wasserlinie(level(), p))
                {
                    return getNavigation().moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 1.25);
                }
            }
            return false;
        }

        @Override
        public boolean canContinueToUse()
        {
            return !getNavigation().isDone();
        }
    }
}
