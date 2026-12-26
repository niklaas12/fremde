package fantasyserver.fremde.entity;

import fantasyserver.fremde.drache.Drachenhort;
import fantasyserver.fremde.kompat.Herkunft;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

import java.util.EnumSet;

/**
 * Hortwaechter (verborgen, Ring 4, Drakonoide; docs/fremde/12-drachen.md, Abschnitt 12). Nur am Hort eines {@link EchterDrache}.
 * Er schlaeft mit dem Drachen. Wer aufrecht naeher als {@link #HOERWEITE} Bloecke kommt, weckt ihn, wer schleicht, erst ab
 * {@link #SCHLEICHWEITE}. Trifft er jemanden oder wird er getroffen, wacht auch der Drache auf.
 */
public class Hortwaechter extends NeutralesWesen implements Enemy, Ereigniswesen
{
    public static final double HOERWEITE = 7;
    public static final double SCHLEICHWEITE = 2;
    public static final int RUHE_BIS_SCHLAF = 400;
    private static final EntityDataAccessor<Boolean> SCHLAEFT = SynchedEntityData.defineId(Hortwaechter.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation SCHLAF = RawAnimation.begin().thenLoop("misc.schlafen");
    private static final RawAnimation STICH = RawAnimation.begin().thenPlay("attack.stich");

    private BlockPos hort;
    private BlockPos posten;
    private int ruhe;

    public Hortwaechter(final EntityType<? extends Hortwaechter> type, final Level level)
    {
        super(type, level);
        xpReward = 20;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 50).add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.ATTACK_DAMAGE, 9).add(Attributes.ARMOR, 12).add(Attributes.KNOCKBACK_RESISTANCE, 0.4)
                .add(Attributes.FOLLOW_RANGE, 24);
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
        goalSelector.addGoal(0, new SchlafGoal());
        super.registerGoals();
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, e -> !schlaeft() && feind(e)));
    }

    private boolean feind(final LivingEntity e)
    {
        return e instanceof Player p && p.isAlive() && !p.isCreative() && !p.isSpectator() && !Ziele.bewohnt(p) && !Herkunft.drachenblut(p);
    }

    public BlockPos hort()
    {
        return hort;
    }

    public void setzeHort(final BlockPos pos)
    {
        hort = pos.immutable();
        posten = blockPosition();
        setPersistenceRequired();
        einschlafen();
    }

    public boolean schlaeft()
    {
        return entityData.get(SCHLAEFT);
    }

    private void einschlafen()
    {
        entityData.set(SCHLAEFT, true);
        ruhe = 0;
        getNavigation().stop();
        Ziele.vergessen(this);
    }

    public void wecke(final LivingEntity wer)
    {
        entityData.set(SCHLAEFT, false);
        ruhe = 0;
        if (wer != null && getTarget() == null && canAttack(wer) && (feind(wer) || getLastHurtByMob() == wer))
        {
            setTarget(wer);
        }
    }

    private void weckeDrachen(final Entity wer)
    {
        if (hort != null && level() instanceof ServerLevel sl)
        {
            final EchterDrache d = Drachenhort.drache(sl, hort);
            if (d != null && d.schlaeft() && d.distanceToSqr(this) < 32 * 32)
            {
                d.wecke(wer instanceof LivingEntity l ? l : null);
            }
        }
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean getroffen = super.hurt(quelle, menge);
        if (getroffen && !level().isClientSide())
        {
            wecke(quelle.getEntity() instanceof LivingEntity l ? l : null);
            weckeDrachen(quelle.getEntity());
        }
        return getroffen;
    }

    @Override
    public boolean doHurtTarget(final Entity ziel)
    {
        final boolean getroffen = super.doHurtTarget(ziel);
        if (getroffen)
        {
            weckeDrachen(ziel);
        }
        return getroffen;
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        if (tickCount % 10 != 0)
        {
            return;
        }
        if (schlaeft())
        {
            level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(HOERWEITE), p -> feind(p)
                            && distanceTo(p) <= (p.isShiftKeyDown() ? SCHLEICHWEITE : HOERWEITE) && hasLineOfSight(p))
                    .stream().findFirst().ifPresent(this::wecke);
            return;
        }
        if (getTarget() != null || hort == null || !(level() instanceof ServerLevel sl))
        {
            ruhe = 0;
            return;
        }
        ruhe += 10;
        final EchterDrache d = Drachenhort.drache(sl, hort);
        if (ruhe > RUHE_BIS_SCHLAF && (d == null || d.schlaeft()))
        {
            if (posten == null || posten.closerToCenterThan(position(), 2) || ruhe > 2 * RUHE_BIS_SCHLAF)
            {
                einschlafen();
            }
            else
            {
                getNavigation().moveTo(posten.getX() + 0.5, posten.getY(), posten.getZ() + 0.5, 0.9);
            }
        }
    }

    @Override
    public boolean removeWhenFarAway(final double abstand)
    {
        return hort == null && super.removeWhenFarAway(abstand);
    }

    /** Drache und Waechter schaden einander nicht. */
    @Override
    public boolean isAlliedTo(final Entity anderes)
    {
        return anderes instanceof EchterDrache || anderes instanceof Hortwaechter || super.isAlliedTo(anderes);
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Schlaeft", schlaeft());
        if (hort != null && posten != null)
        {
            tag.putLong("Hort", hort.asLong());
            tag.putLong("Posten", posten.asLong());
        }
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        entityData.set(SCHLAEFT, tag.getBoolean("Schlaeft"));
        if (tag.contains("Hort"))
        {
            hort = BlockPos.of(tag.getLong("Hort"));
            posten = BlockPos.of(tag.getLong("Posten"));
        }
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new Bewegung<>(this, state -> {
            if (schlaeft())
            {
                return state.setAndContinue(SCHLAF);
            }
            return state.setAndContinue(state.isMoving() ? DefaultAnimations.WALK : DefaultAnimations.IDLE);
        }));
        controllers.add(Animationen.angriff(this, STICH));
    }

    private class SchlafGoal extends Goal
    {
        SchlafGoal()
        {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse()
        {
            return schlaeft();
        }
    }
}
