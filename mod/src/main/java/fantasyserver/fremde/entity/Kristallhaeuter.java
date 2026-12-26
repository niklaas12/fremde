package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

/**
 * Kristallhaeuter (Das Unbekannte, neutral, Tiefenwesen). Ein schwerer Hoehlenkoloss mit Kristallen auf dem Ruecken.
 * <ul>
 *     <li>Er spiegelt jedes Geschoss zum Schuetzen zurueck ({@link #SPIEGEL}), ohne selbst Schaden zu nehmen. Wer auf ihn
 *     schiesst, reizt ihn.</li>
 *     <li>Sonst friedlich, gereizt schlaegt er hart zu. Nah ran muss man also.</li>
 *     <li>Drops: Kristallsplitter, Amethystscherben.</li>
 * </ul>
 */
public class Kristallhaeuter extends NeutralesWesen implements FremdWesen
{
    public static final double SPIEGEL_WEITE = 64;
    private static final RawAnimation SPIEGELN = RawAnimation.begin().thenPlay("misc.spiegeln");

    /** Zurueck zum Schuetzen, mit dem alten Tempo. Ohne Schuetzen einfach umgedreht. */
    public static final ProjectileDeflection SPIEGEL = (geschoss, wer, zufall) -> {
        final Entity schuetze = geschoss.getOwner();
        final double tempo = Math.max(0.8, geschoss.getDeltaMovement().length());
        if (schuetze != null && schuetze.isAlive() && schuetze.level() == geschoss.level() && schuetze.distanceTo(geschoss) <= SPIEGEL_WEITE)
        {
            final Vec3 weg = schuetze.getEyePosition().subtract(geschoss.position());
            final double weit = weg.horizontalDistance();
            // etwas hoeher zielen, damit Pfeile trotz Schwerkraft ankommen
            final Vec3 richtung = weg.add(0, weit * 0.06, 0).normalize();
            geschoss.setDeltaMovement(richtung.scale(tempo));
            geschoss.hasImpulse = true;
        }
        else
        {
            ProjectileDeflection.REVERSE.deflect(geschoss, wer, zufall);
        }
        if (wer instanceof Kristallhaeuter k)
        {
            k.gespiegelt(schuetze);
        }
    };

    public Kristallhaeuter(final EntityType<? extends Kristallhaeuter> type, final Level level)
    {
        super(type, level);
        xpReward = 20;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return net.minecraft.world.entity.PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 120).add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.ATTACK_DAMAGE, 13).add(Attributes.ATTACK_KNOCKBACK, 1.0).add(Attributes.ARMOR, 14)
                .add(Attributes.ARMOR_TOUGHNESS, 6).add(Attributes.KNOCKBACK_RESISTANCE, 0.8).add(Attributes.FOLLOW_RANGE, 24)
                .add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override
    protected void registerGoals()
    {
        super.registerGoals();
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
    }

    @Override
    public ProjectileDeflection deflection(final Projectile geschoss)
    {
        return isAlive() ? SPIEGEL : ProjectileDeflection.NONE;
    }

    /** Ein Geschoss ist abgeprallt: Glanz, Klang, und der Schuetze hat ihn gereizt. */
    public void gespiegelt(final Entity schuetze)
    {
        if (!(level() instanceof ServerLevel sl))
        {
            return;
        }
        sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + getBbHeight() * 0.7, getZ(), 8, 0.6, 0.4, 0.6, 0.05);
        sl.playSound(null, blockPosition(), FremdeSounds.KRISTALLHAEUTER_SPIEGELN.get(), SoundSource.HOSTILE, 1.4f, 1.2f);
        triggerAnim("ausloeser", "spiegeln");
        if (schuetze instanceof LivingEntity l && !(l instanceof FremdWesen) && !(l instanceof Player p && (p.isCreative() || p.isSpectator())))
        {
            setLastHurtByMob(l);
            setTarget(l);
        }
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (level().isClientSide() && getRandom().nextInt(30) == 0)
        {
            level().addParticle(ParticleTypes.END_ROD, getRandomX(0.6), getY() + getBbHeight() * (0.6 + getRandom().nextDouble() * 0.4),
                    getRandomZ(0.6), 0, 0.01, 0);
        }
    }

    @Override
    protected void playStepSound(final BlockPos pos, final BlockState block)
    {
        playSound(FremdeSounds.KRISTALLHAEUTER_SCHRITT.get(), 0.6f, 0.7f);
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return FremdeSounds.KRISTALLHAEUTER_RUF.get();
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.KRISTALLHAEUTER_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.KRISTALLHAEUTER_TOD.get();
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        Animationen.laufenUndAngriff(this, controllers, DefaultAnimations.ATTACK_SWING);
        controllers.add(Animationen.ausloeser(this, "spiegeln", SPIEGELN));
    }
}
