package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Das feindliche Hoellenwerk (docs/fremde/18-nether-eigene.md, Abschnitt 1): Wesen, die nie ein Tier waren. Hier steht nur, was
 * {@link Flammenrad}, {@link Greifling}, {@link Kettenlaterne} und {@link Scherbenkern} gemeinsam haben.
 */
public abstract class Hoellenwerk extends Monster implements GeoEntity, FremdWesen
{
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    protected Hoellenwerk(final EntityType<? extends Hoellenwerk> type, final Level level)
    {
        super(type, level);
    }

    @Override
    protected void registerGoals()
    {
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public boolean fireImmune()
    {
        return true;
    }

    /** Wen seine Flaechenangriffe treffen: Spieler und das eigene Ziel, sonst niemanden. */
    protected boolean trifft(final LivingEntity l)
    {
        return l != this && l.isAlive() && (l == getTarget() || l instanceof Player && !(getTarget() == null)) && canAttack(l);
    }

    protected void schaue(final Vec3 hin, final float tempo)
    {
        final Vec3 v = hin.subtract(position());
        final float w = Mth.approachDegrees(getYRot(), (float) (Mth.atan2(v.z, v.x) * Mth.RAD_TO_DEG) - 90f, tempo);
        setYRot(w);
        yBodyRot = w;
        yHeadRot = w;
    }

    protected void laut(final String stimme, final float laut, final float hoehe)
    {
        playSound(FremdeSounds.stimme(this, stimme), laut, hoehe);
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return FremdeSounds.stimme(this, "ambient");
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.stimme(this, "hurt");
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.stimme(this, "death");
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache()
    {
        return cache;
    }
}
