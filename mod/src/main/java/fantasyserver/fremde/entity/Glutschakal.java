package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.constant.DefaultAnimations;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.EnumSet;

/**
 * Glutschakal (Tiefe Fremde, feindlich, Rudel, Wolfsartige). Das Sommer-Gegenstueck zum Frostwolf: Rudeljaeger der Wueste.
 * <ul>
 *     <li>Bisse setzen das Ziel {@link #BRAND_SEKUNDEN} Sekunden in Brand. Er selbst ist feuerfest.</li>
 *     <li>Zuschnappen und zurueckweichen: Nach jedem Biss zieht er sich kurz zurueck, dann greift er wieder an.
 *     So wechseln sich die Tiere eines Rudels ab.</li>
 *     <li>Drops: Glutfell fuer Kleidung gegen Hitze.</li>
 * </ul>
 */
public class Glutschakal extends Monster implements GeoEntity, FremdWesen
{
    public static final int BRAND_SEKUNDEN = 3;
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int rueckzug;

    public Glutschakal(final EntityType<? extends Glutschakal> type, final Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 14).add(Attributes.MOVEMENT_SPEED, 0.33)
                .add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.FOLLOW_RANGE, 32);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new RueckzugGoal());
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.3, true));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.9));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, null));
    }

    @Override
    public boolean fireImmune()
    {
        return true;
    }

    @Override
    public boolean doHurtTarget(final Entity ziel)
    {
        final boolean getroffen = super.doHurtTarget(ziel);
        if (getroffen)
        {
            ziel.igniteForSeconds(BRAND_SEKUNDEN);
            rueckzug = 30 + getRandom().nextInt(25);
        }
        return getroffen;
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        // Hier statt im Goal: Goals laufen nur jeden zweiten Tick
        if (rueckzug > 0)
        {
            rueckzug--;
        }
    }

    /** Noch so viele Ticks Rueckzug nach dem letzten Biss (Test). */
    public int rueckzug()
    {
        return rueckzug;
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return FremdeSounds.SCHAKAL_RUF.get();
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.SCHAKAL_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.SCHAKAL_TOD.get();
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

    /**
     * Nach einem Biss: weg vom Ziel, den Blick auf ihm, bis die Zeit um ist.
     */
    private class RueckzugGoal extends Goal
    {
        RueckzugGoal()
        {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse()
        {
            return rueckzug > 0 && getTarget() != null;
        }

        @Override
        public void start()
        {
            final LivingEntity ziel = getTarget();
            final Vec3 weg = DefaultRandomPos.getPosAway(Glutschakal.this, 8, 4, ziel.position());
            if (weg != null)
            {
                getNavigation().moveTo(weg.x, weg.y, weg.z, 1.4);
            }
        }

        @Override
        public void tick()
        {
            final LivingEntity ziel = getTarget();
            if (ziel != null)
            {
                getLookControl().setLookAt(ziel, 30f, 30f);
            }
        }

        @Override
        public boolean canContinueToUse()
        {
            return rueckzug > 0 && getTarget() != null;
        }

        @Override
        public void stop()
        {
            rueckzug = 0;
            getNavigation().stop();
        }
    }
}
