package fantasyserver.fremde.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.constant.DefaultAnimations;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.UUID;

/**
 * Kleines feindliches Wesen, das an ein Mutterwesen gebunden ist (Glied des Gliederwurms, Brutling des Brutsacks):
 * Es vergeht, wenn das Mutterwesen nicht mehr lebt, und nach Ablauf seiner Lebenszeit. Kein Wesen der Systematik: kein
 * Bestiarium, keine Beute, zaehlt nicht fuer die Spawn-Grenzen ({@link #wild()} = false), nimmt aber die Welt-Stufen mit.
 */
public abstract class Abkoemmling extends PathfinderMob implements GeoEntity, FremdWesen, Enemy
{
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private UUID mutter;
    private int lebenszeit = -1;

    protected Abkoemmling(final EntityType<? extends Abkoemmling> type, final Level level)
    {
        super(type, level);
        xpReward = 0;
    }

    /** Bindet den Abkoemmling an sein Mutterwesen. {@code ticks} &lt; 0: lebt so lange wie die Mutter. */
    public void binden(final Entity mutter, final int ticks)
    {
        this.mutter = mutter.getUUID();
        this.lebenszeit = ticks;
        if (mutter instanceof net.minecraft.world.entity.Mob m && m.getTarget() != null)
        {
            setTarget(m.getTarget());
        }
    }

    public UUID mutter()
    {
        return mutter;
    }

    public int lebenszeit()
    {
        return lebenszeit;
    }

    /** Alle lebenden Abkoemmlinge einer Mutter im Umkreis von 48 Bloecken vergehen sofort. */
    public static void allesVergeht(final LivingEntity mutter)
    {
        mutter.level().getEntitiesOfClass(Abkoemmling.class, mutter.getBoundingBox().inflate(48), a -> mutter.getUUID().equals(a.mutter))
                .forEach(Entity::discard);
    }

    @Override
    public boolean wild()
    {
        return false;
    }

    /** Beendet den Schlag nach einigen Ticks, wie Monster es tut. Daran haengt {@link Animationen#angriff}. */
    @Override
    public void aiStep()
    {
        updateSwingTime();
        super.aiStep();
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2, true));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        if (lebenszeit > 0 && --lebenszeit == 0)
        {
            discard();
            return;
        }
        if (tickCount % 20 == 0 && level() instanceof ServerLevel s)
        {
            final Entity m = mutter == null ? null : s.getEntity(mutter);
            if (!(m instanceof LivingEntity l) || !l.isAlive())
            {
                discard();
            }
        }
    }

    @Override
    public boolean removeWhenFarAway(final double abstand)
    {
        return true;
    }

    @Override
    protected boolean shouldDespawnInPeaceful()
    {
        return true;
    }

    @Override
    protected net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.LootTable> getDefaultLootTable()
    {
        return net.minecraft.world.level.storage.loot.BuiltInLootTables.EMPTY;
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        if (mutter != null)
        {
            tag.putUUID("Mutter", mutter);
        }
        tag.putInt("Lebenszeit", lebenszeit);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        mutter = tag.hasUUID("Mutter") ? tag.getUUID("Mutter") : null;
        lebenszeit = tag.contains("Lebenszeit") ? tag.getInt("Lebenszeit") : -1;
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        Animationen.laufenUndAngriff(this, controllers, DefaultAnimations.ATTACK_BITE);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache()
    {
        return cache;
    }
}
