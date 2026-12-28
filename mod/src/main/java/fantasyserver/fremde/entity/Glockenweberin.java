package fantasyserver.fremde.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveToBlockGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.navigation.AmphibiousPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.phys.AABB;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.constant.DefaultAnimations;

/**
 * Glockenweberin (Spinnentiere, neutral, Seen: Ort "see", docs/fremde/02-wesen.md). Eine Wasserspinne, die unter Wasser eine
 * Luftglocke aus Seide mit sich traegt.
 * <ul>
 *     <li>Luftglocke: Spieler im Wasser naeher als {@link #GLOCKE_RADIUS} Bloecke bekommen jede Sekunde {@link #LUFT_PRO_SEKUNDE}
 *     Luft zurueck, solange sie sie nicht angreifen.</li>
 *     <li>An Land erstickt sie nicht: Sie atmet Luft wie jede Spinne. Sie laeuft dort langsam und sucht das naechste Wasser.</li>
 *     <li>Neutral: Wer sie angreift, wird gebissen ({@link #GIFT_TICKS} Ticks Gift) und bekommt keine Luft mehr von ihr.</li>
 * </ul>
 */
public class Glockenweberin extends Schwimmwesen
{
    public static final double GLOCKE_RADIUS = 2.5;
    public static final int LUFT_PRO_SEKUNDE = 90;
    public static final int GIFT_TICKS = 60;
    public static final float LANDTEMPO = 0.2f;
    /** So weit sucht sie an Land nach Wasser. */
    public static final int WASSER_WEITE = 16;

    public Glockenweberin(final EntityType<? extends Glockenweberin> type, final Level level)
    {
        super(type, level);
        xpReward = 4;
        // An Land viel schneller als ein Fisch, der dort nur zappelt
        moveControl = new SmoothSwimmingMoveControl(this, 85, 10, 0.02f, LANDTEMPO, true);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 14).add(Attributes.MOVEMENT_SPEED, 0.9)
                .add(Attributes.ATTACK_DAMAGE, 3).add(Attributes.FOLLOW_RANGE, 12).add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.3, true));
        goalSelector.addGoal(3, new InsWasser());
        goalSelector.addGoal(4, new RandomSwimmingGoal(this, 0.6, 30));
        goalSelector.addGoal(5, new RandomStrollGoal(this, 0.8, 60)
        {
            @Override
            public boolean canUse()
            {
                return !isInWater() && super.canUse();
            }
        });
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    @Override
    protected PathNavigation createNavigation(final Level level)
    {
        return new AmphibiousPathNavigation(this, level);
    }

    /** Sie traegt ihre Luft bei sich und atmet auch die an Land. */
    @Override
    protected void handleAirSupply(final int luft)
    {
    }

    /** WaterAnimal fuellt die Luft im Wasser in handleAirSupply auf, das hier leer ist: Ohne diese Methode ertrinkt sie. */
    @Override
    public boolean canDrownInFluidType(final net.neoforged.neoforge.fluids.FluidType typ)
    {
        return false;
    }

    @Override
    protected boolean zappelt()
    {
        return false;
    }

    /** An Land: zum naechsten Wasser. */
    private class InsWasser extends MoveToBlockGoal
    {
        InsWasser()
        {
            super(Glockenweberin.this, 1.0, WASSER_WEITE, 6);
        }

        @Override
        public boolean canUse()
        {
            return !isInWater() && super.canUse();
        }

        @Override
        public boolean canContinueToUse()
        {
            return !isInWater() && super.canContinueToUse();
        }

        @Override
        protected int nextStartTick(final PathfinderMob wer)
        {
            return reducedTickDelay(40 + wer.getRandom().nextInt(40));
        }

        /** Das Wasser selbst, nicht der Block darueber. */
        @Override
        protected BlockPos getMoveToTarget()
        {
            return blockPos;
        }

        @Override
        public double acceptedDistance()
        {
            return 0.3;
        }

        @Override
        protected boolean isValidTarget(final LevelReader level, final BlockPos p)
        {
            return level.getFluidState(p).is(FluidTags.WATER) && level.getBlockState(p).getCollisionShape(level, p).isEmpty();
        }
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (level() instanceof ServerLevel && tickCount % 20 == 0 && isInWater())
        {
            luftGeben();
        }
    }

    /**
     * Gibt Spielern in der Glocke Luft.
     *
     * @return Anzahl der Spieler, die Luft bekommen haben
     */
    public int luftGeben()
    {
        int n = 0;
        for (final Player p : level().getEntitiesOfClass(Player.class, new AABB(blockPosition()).inflate(GLOCKE_RADIUS),
                p -> p.isAlive() && p.isInWater() && p != getTarget() && distanceToSqr(p) <= GLOCKE_RADIUS * GLOCKE_RADIUS * 1.6))
        {
            if (p.getAirSupply() < p.getMaxAirSupply())
            {
                p.setAirSupply(Math.min(p.getMaxAirSupply(), p.getAirSupply() + LUFT_PRO_SEKUNDE));
                n++;
            }
        }
        if (n > 0 && level() instanceof ServerLevel sl)
        {
            sl.sendParticles(ParticleTypes.BUBBLE_COLUMN_UP, getX(), getY() + 0.3, getZ(), 8, 0.4, 0.2, 0.4, 0.05);
        }
        return n;
    }

    @Override
    public boolean doHurtTarget(final Entity ziel)
    {
        final boolean getroffen = super.doHurtTarget(ziel);
        if (getroffen && ziel instanceof LivingEntity l)
        {
            l.addEffect(new MobEffectInstance(MobEffects.POISON, GIFT_TICKS, 0), this);
        }
        return getroffen;
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar c)
    {
        super.registerControllers(c);
        c.add(Animationen.angriff(this, DefaultAnimations.ATTACK_BITE));
    }
}
