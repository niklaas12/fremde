package fantasyserver.fremde.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animation.AnimatableManager;

/**
 * Pilzling (Grenzland, neutral, Gruppe). Kommt ihm ein Spieler zu nahe, stoesst er eine Sporenwolke aus
 * (Uebelkeit und Verlangsamung).
 */
public class Pilzling extends NeutralesWesen
{
    private static final double REICHWEITE = 3.5;
    private int abklingen;

    public Pilzling(final EntityType<? extends Pilzling> type, final Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 16).add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.ATTACK_DAMAGE, 2).add(Attributes.FOLLOW_RANGE, 16);
    }

    @Override
    protected void registerGoals()
    {
        super.registerGoals();
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
    }

    public static final String GLIMMPILZLING = "glimmpilzling";

    /** Glimmpilzling: leuchtet im Dunkeln (Renderer) und streut leuchtende Sporen. */
    @Override
    public void aiStep()
    {
        super.aiStep();
        if (level().isClientSide() && GLIMMPILZLING.equals(variante()) && getRandom().nextInt(4) == 0)
        {
            level().addParticle(ParticleTypes.GLOW, getRandomX(0.8), getY() + 1.0 + getRandom().nextDouble() * 0.8, getRandomZ(0.8), 0, 0.01, 0);
        }
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        if (abklingen > 0)
        {
            abklingen--;
            return;
        }
        if (tickCount % 10 != 0)
        {
            return;
        }
        final var ziele = level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(REICHWEITE),
                p -> !p.isSpectator() && !p.isCreative() && hasLineOfSight(p));
        if (ziele.isEmpty())
        {
            return;
        }
        sporen((ServerLevel) level(), ziele);
    }

    private void sporen(final ServerLevel level, final java.util.List<Player> ziele)
    {
        abklingen = 100;
        for (final Player p : ziele)
        {
            p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 120, 0), this);
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 0), this);
        }
        level.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, getX(), getY() + 1.0, getZ(), 40, 1.5, 0.6, 1.5, 0.01);
        level.sendParticles(ParticleTypes.MYCELIUM, getX(), getY() + 1.2, getZ(), 30, 1.2, 0.5, 1.2, 0.02);
        level.playSound(null, blockPosition(), fantasyserver.fremde.inhalt.FremdeSounds.PILZLING_SPOREN.get(), SoundSource.HOSTILE, 0.8f, 1f);
        triggerAnim("ausloeser", "sporen");
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound()
    {
        return fantasyserver.fremde.inhalt.FremdeSounds.PILZLING_RUF.get();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(final net.minecraft.world.damagesource.DamageSource quelle)
    {
        return fantasyserver.fremde.inhalt.FremdeSounds.PILZLING_SCHMERZ.get();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound()
    {
        return fantasyserver.fremde.inhalt.FremdeSounds.PILZLING_TOD.get();
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        Animationen.laufenUndAngriff(this, controllers, null);
        controllers.add(Animationen.ausloeser(this, "sporen", Animationen.SPORE));
    }

    @Override
    public boolean doHurtTarget(final net.minecraft.world.entity.Entity ziel)
    {
        if (abklingen <= 0 && ziel instanceof Player p && level() instanceof ServerLevel sl)
        {
            sporen(sl, java.util.List.of(p));
        }
        return super.doHurtTarget(ziel);
    }
}
