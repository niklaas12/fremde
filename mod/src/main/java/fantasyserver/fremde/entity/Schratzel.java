package fantasyserver.fremde.entity;

import fantasyserver.fremde.kryptid.Kryptiden;
import fantasyserver.fremde.kryptid.SpurBlock;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

/**
 * Schratzel (docs/fremde/10-kryptiden.md, Abschnitt 3.2): klein, grau, passiv und scheu. Lebt im Erdstall (Zuhause), nimmt Brot
 * aus den Lichtnischen ({@link fantasyserver.fremde.kryptid.LichtnischeBlockEntity}). Wer einen toetet, ist verlegt. Als
 * Totenwache sitzt er still, flieht nicht und ist bei Tagesanbruch fort.
 */
public class Schratzel extends KryptidWesen
{
    private static final EntityDataAccessor<Boolean> TOTENWACHE = SynchedEntityData.defineId(Schratzel.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation SITZEN = RawAnimation.begin().thenLoop("misc.sitzen");

    public Schratzel(final EntityType<? extends Schratzel> type, final Level level)
    {
        super(type, level);
        xpReward = 3;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return net.minecraft.world.entity.PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 10)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 1)
                .add(Attributes.FOLLOW_RANGE, 16);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(TOTENWACHE, false);
    }

    @Override
    protected void registerGoals()
    {
        ziele(1.5);
        goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 1.0));
    }

    public boolean totenwache()
    {
        return entityData.get(TOTENWACHE);
    }

    public void setzeTotenwache(final boolean wert)
    {
        entityData.set(TOTENWACHE, wert);
        if (wert)
        {
            setPersistenceRequired();
        }
    }

    @Override
    public boolean scheuJetzt()
    {
        return super.scheuJetzt() && !totenwache();
    }

    @Override
    public int spurForm()
    {
        return SpurBlock.KLEIN;
    }

    /** Eine Totenwache sitzt still, auch nach einem Treffer: weder Panik noch Umherstreifen. Im Wasser haelt sie sich oben. */
    @Override
    protected boolean isImmobile()
    {
        return totenwache() && !isInWater() || super.isImmobile();
    }

    @Override
    public void aiStep()
    {
        if (totenwache() && !level().isClientSide())
        {
            getNavigation().stop();
            setDeltaMovement(0, getDeltaMovement().y, 0);
            if (level().isDay())
            {
                discard();
                return;
            }
        }
        super.aiStep();
    }

    @Override
    public void die(final DamageSource quelle)
    {
        if (!level().isClientSide() && quelle.getEntity() instanceof Player p && !p.isCreative())
        {
            Kryptiden.zorn(p);
        }
        super.die(quelle);
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Totenwache", totenwache());
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        setzeTotenwache(tag.getBoolean("Totenwache"));
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new Bewegung<>(this, state -> {
            if (totenwache())
            {
                return state.setAndContinue(SITZEN);
            }
            return state.setAndContinue(state.isMoving() ? DefaultAnimations.WALK : DefaultAnimations.IDLE);
        }));
    }
}
