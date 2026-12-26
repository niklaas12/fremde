package fantasyserver.fremde.entity;

import fantasyserver.fremde.spawn.Spawner;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Grundrochen (Himmelsrochen, passiv, flache Meere, docs/fremde/02-wesen.md). Der junge Wolkenrochen, der noch am Meeresgrund lebt.
 * <ul>
 *     <li>Scheu, weicht Spielern aus. Er gleitet ruhig ueber den Grund und liegt dazwischen auf ihm.</li>
 *     <li>Bei Gewitter steigt er auf: Unter offenem Himmel wuerfelt er jede Sekunde mit {@link #AUFSTIEG_CHANCE}, dann bricht er aus
 *     dem Wasser und wird zum Wolkenrochen ({@link #aufsteigen()}).</li>
 * </ul>
 */
public class Grundrochen extends Schwimmwesen
{
    public static final float AUFSTIEG_CHANCE = 0.02f;
    /** So tief sucht er unter einem Schwimmziel nach dem Grund. */
    private static final int GRUND_SUCHE = 32;

    public Grundrochen(final EntityType<? extends Grundrochen> type, final Level level)
    {
        super(type, level);
        xpReward = 3;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 14).add(Attributes.MOVEMENT_SPEED, 1.0);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(2, new AvoidEntityGoal<>(this, Player.class, 5f, 1.2, 1.6,
                p -> p instanceof Player s && !s.isCreative() && !s.isSpectator()));
        goalSelector.addGoal(4, new RandomSwimmingGoal(this, 0.8, 40)
        {
            @Override
            protected Vec3 getPosition()
            {
                return zumGrund(super.getPosition());
            }
        });
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
    }

    /** Senkt ein Schwimmziel bis auf den Grund ab. */
    private Vec3 zumGrund(final Vec3 ziel)
    {
        if (ziel == null)
        {
            return null;
        }
        BlockPos p = BlockPos.containing(ziel);
        for (int i = 0; i < GRUND_SUCHE && level().getFluidState(p.below()).is(FluidTags.WATER); i++)
        {
            p = p.below();
        }
        return Vec3.atBottomCenterOf(p);
    }

    /** Ohne Ziel sinkt er sacht ab und bleibt am Grund liegen. */
    @Override
    public void travel(final Vec3 eingabe)
    {
        super.travel(eingabe);
        if (isControlledByLocalInstance() && isInWater() && getNavigation().isDone())
        {
            setDeltaMovement(getDeltaMovement().add(0, -0.005, 0));
        }
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (level() instanceof ServerLevel sl && tickCount % 20 == 0 && isInWater() && sl.isThundering()
                && sl.canSeeSkyFromBelowWater(blockPosition()) && getRandom().nextFloat() < AUFSTIEG_CHANCE)
        {
            aufsteigen();
        }
    }

    /**
     * Steigt aus dem Wasser auf und wird zum Wolkenrochen. Der Wolkenrochen erscheint ueber der Wasseroberflaeche.
     *
     * @return der neue Wolkenrochen, oder null, wenn kein Platz war
     */
    public Mob aufsteigen()
    {
        if (!(level() instanceof ServerLevel sl))
        {
            return null;
        }
        BlockPos p = blockPosition();
        for (int i = 0; i < 32 && sl.getFluidState(p).is(FluidTags.WATER); i++)
        {
            p = p.above();
        }
        final Mob rochen = Spawner.spawne(sl, FremdeEntities.WOLKENROCHEN.get(), p.above(), MobSpawnType.CONVERSION);
        if (rochen == null)
        {
            return null;
        }
        if (hasCustomName())
        {
            rochen.setCustomName(getCustomName());
        }
        sl.sendParticles(ParticleTypes.SPLASH, getX(), p.getY() + 0.2, getZ(), 40, 1.2, 0.2, 1.2, 0.2);
        sl.sendParticles(ParticleTypes.CLOUD, getX(), p.getY() + 1.0, getZ(), 20, 1.0, 0.5, 1.0, 0.02);
        sl.playSound(null, p, SoundEvents.GENERIC_SPLASH, SoundSource.NEUTRAL, 1.5f, 0.8f);
        discard();
        return rochen;
    }
}
