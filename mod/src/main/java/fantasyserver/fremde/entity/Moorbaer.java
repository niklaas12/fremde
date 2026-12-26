package fantasyserver.fremde.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MoveToBlockGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;

/**
 * Moorbaer (Baeren, Sumpf, docs/fremde/02-wesen.md). Der Baer der Moore, gebaut wie der Aschbaer. Startwerte.
 * <ul>
 *     <li>Neutral, nie hungrig auf Spieler. Er jagt Moorgaenger, die ihm zu nahe kommen.</li>
 *     <li>Fischt: Steht er im flachen Wasser, schlaegt er alle {@link #FISCH_PAUSE} bis doppelt so viele Ticks nach einem Fisch.
 *     Jeden zweiten laesst er liegen.</li>
 * </ul>
 */
public class Moorbaer extends Aschbaer
{
    public static final int FISCH_PAUSE = 900;
    public static final float LIEGEN_LASSEN = 0.5f;
    private int fischPause = FISCH_PAUSE / 2;

    public Moorbaer(final EntityType<? extends Moorbaer> type, final Level level)
    {
        super(type, level);
        xpReward = 12;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 60).add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.ATTACK_DAMAGE, 9).add(Attributes.ARMOR, 4).add(Attributes.KNOCKBACK_RESISTANCE, 0.6)
                .add(Attributes.FOLLOW_RANGE, 20).add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void registerGoals()
    {
        super.registerGoals();
        goalSelector.addGoal(4, new WatenGoal());
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Moorgaenger.class, true));
    }

    @Override
    public boolean hungrig()
    {
        return false;
    }

    @Override
    protected boolean legtVorrat()
    {
        return false;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound()
    {
        return schlaeft() ? null : fantasyserver.fremde.inhalt.FremdeSounds.stimme(this, "ambient");
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(final net.minecraft.world.damagesource.DamageSource quelle)
    {
        return fantasyserver.fremde.inhalt.FremdeSounds.stimme(this, "hurt");
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound()
    {
        return fantasyserver.fremde.inhalt.FremdeSounds.stimme(this, "death");
    }

    /** Steht im Wasser, der Kopf ist frei. */
    public boolean imFlachwasser()
    {
        return isInWater() && !isUnderWater();
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        if (schlaeft() || getTarget() != null || !(level() instanceof ServerLevel sl))
        {
            return;
        }
        if (fischPause > 0)
        {
            fischPause--;
        }
        else if (imFlachwasser())
        {
            // Faellig bleibt er, bis er im Wasser steht: An Land verfiele der Fang sonst fast immer
            fischPause = FISCH_PAUSE + getRandom().nextInt(FISCH_PAUSE);
            fischen(sl);
        }
    }

    public int fischPause()
    {
        return fischPause;
    }

    /** Fuer den Test: Ticks bis zum naechsten Fisch. */
    public void setzeFischPause(final int ticks)
    {
        fischPause = ticks;
    }

    /**
     * Schlaegt nach einem Fisch, wenn er im flachen Wasser steht.
     *
     * @return der Fang, oder leer, wenn er nicht im Wasser steht
     */
    public ItemStack fischen(final ServerLevel level)
    {
        if (!imFlachwasser())
        {
            return ItemStack.EMPTY;
        }
        swing(InteractionHand.MAIN_HAND);
        level.playSound(null, blockPosition(), SoundEvents.GENERIC_SPLASH, SoundSource.NEUTRAL, 0.8f, 1f);
        level.sendParticles(ParticleTypes.SPLASH, getX(), getY() + 0.6, getZ(), 12, 0.6, 0.2, 0.6, 0.1);
        final ItemStack fang = new ItemStack(getRandom().nextFloat() < 0.7f ? Items.COD : Items.SALMON);
        if (getRandom().nextFloat() < LIEGEN_LASSEN)
        {
            spawnAtLocation(fang.copy());
        }
        else
        {
            heal(2f);
        }
        return fang;
    }

    /**
     * Ist der naechste Fisch faellig, watet er in flaches Wasser in der Naehe. Von selbst geht er nie hinein: Das Umherstreifen meidet Wasser.
     */
    private class WatenGoal extends MoveToBlockGoal
    {
        WatenGoal()
        {
            super(Moorbaer.this, 0.8, 10, 2);
        }

        private boolean faellig()
        {
            return !schlaeft() && fischPause <= 0 && getTarget() == null;
        }

        @Override
        public boolean canUse()
        {
            return faellig() && super.canUse();
        }

        @Override
        public boolean canContinueToUse()
        {
            return faellig() && super.canContinueToUse();
        }

        @Override
        protected int nextStartTick(final PathfinderMob mob)
        {
            return reducedTickDelay(100 + mob.getRandom().nextInt(100));
        }

        /** Grund unter genau einem Block Wasser. */
        @Override
        protected boolean isValidTarget(final LevelReader level, final BlockPos grund)
        {
            return level.getFluidState(grund.above()).is(FluidTags.WATER) && level.getBlockState(grund.above(2)).isAir()
                    && level.getBlockState(grund).isFaceSturdy(level, grund, Direction.UP);
        }
    }
}
