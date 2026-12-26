package fantasyserver.fremde.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

/**
 * Tauschling (Aberration, neutral, Flickwesen). Wird nur durch Treffer gereizt. Dann tauscht er alle {@link #TAUSCH_TICKS}
 * Ticks den Platz mit seinem Ziel, wenn beide Orte sicher sind: keine Lava, kein Wasser, kein Feuer, hoechstens
 * {@link #MAX_FALL} Bloecke Fall (docs/fremde/08-aberrationen-und-jenseitige.md, Abschnitt 4).
 */
public class Tauschling extends NeutralesWesen
{
    public static final int TAUSCH_TICKS = 160;
    public static final int MAX_FALL = 3;
    private static final RawAnimation TAUSCH = RawAnimation.begin().thenPlay("misc.tausch");
    private int tausch = TAUSCH_TICKS;

    public Tauschling(final EntityType<? extends Tauschling> type, final Level level)
    {
        super(type, level);
        xpReward = 15;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return net.minecraft.world.entity.PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 45)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.ATTACK_DAMAGE, 7)
                .add(Attributes.FOLLOW_RANGE, 32);
    }

    @Override
    protected void registerGoals()
    {
        super.registerGoals();
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        final LivingEntity ziel = getTarget();
        if (ziel == null || !ziel.isAlive())
        {
            tausch = TAUSCH_TICKS;
            return;
        }
        if (--tausch <= 0)
        {
            tausch = TAUSCH_TICKS;
            tauschen(ziel);
        }
    }

    /**
     * Tauscht den Platz mit dem Ziel, wenn beide Orte fuer den jeweils anderen sicher sind.
     *
     * @return ob getauscht wurde
     */
    public boolean tauschen(final LivingEntity ziel)
    {
        final Vec3 hier = position();
        final Vec3 dort = ziel.position();
        if (ziel.level() != level() || !sicher(level(), hier, ziel) || !sicher(level(), dort, this))
        {
            return false;
        }
        level().playSound(null, hier.x, hier.y, hier.z, SoundEvents.CHORUS_FRUIT_TELEPORT, SoundSource.HOSTILE, 1f, 0.6f);
        // Wer reitet, saesse nach dem Tausch wieder auf seinem Reittier: erst absteigen (wie bei der Chorusfrucht)
        ziel.stopRiding();
        stopRiding();
        ziel.teleportTo(hier.x, hier.y, hier.z);
        ziel.resetFallDistance();
        teleportTo(dort.x, dort.y, dort.z);
        resetFallDistance();
        getNavigation().stop();
        level().playSound(null, dort.x, dort.y, dort.z, SoundEvents.CHORUS_FRUIT_TELEPORT, SoundSource.HOSTILE, 1f, 0.6f);
        triggerAnim("ausloeser", "tausch");
        return true;
    }

    /** Ob {@code wer} an {@code ort} sicher stehen kann. */
    public static boolean sicher(final Level level, final Vec3 ort, final Entity wer)
    {
        if (!level.noCollision(wer, wer.getBoundingBox().move(ort.subtract(wer.position()))))
        {
            return false;
        }
        final BlockPos fuss = BlockPos.containing(ort);
        for (int dy = 0; dy < Math.ceil(wer.getBbHeight()) + 1; dy++)
        {
            if (gefaehrlich(level, fuss.above(dy)))
            {
                return false;
            }
        }
        for (int fall = 0; fall <= MAX_FALL; fall++)
        {
            final BlockPos unten = fuss.below(fall + 1);
            if (gefaehrlich(level, unten))
            {
                return false;
            }
            if (!level.getBlockState(unten).getCollisionShape(level, unten).isEmpty())
            {
                return true;
            }
        }
        return false;
    }

    private static boolean gefaehrlich(final Level level, final BlockPos pos)
    {
        final BlockState s = level.getBlockState(pos);
        return !level.getFluidState(pos).isEmpty() || level.getFluidState(pos).is(FluidTags.LAVA) || s.is(BlockTags.FIRE)
                || s.is(Blocks.MAGMA_BLOCK) || s.is(Blocks.CACTUS) || s.is(Blocks.SWEET_BERRY_BUSH) || s.is(Blocks.POWDER_SNOW);
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        Animationen.laufenUndAngriff(this, controllers, null);
        controllers.add(Animationen.ausloeser(this, "tausch", TAUSCH));
    }
}
