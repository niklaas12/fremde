package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.constant.DefaultAnimations;

/**
 * Bovistling (Wildnis, neutral, Pilzvolk). Ein runder Bovist auf kurzen Beinen.
 * <ul>
 *     <li>Beruehrt oder getroffen platzt er in eine dichte Sporenwolke: kurz Blindheit im Umkreis von 3 Bloecken.</li>
 *     <li>Danach waechst er in einer Minute wieder zusammen. Beim Platzen faellt manchmal Bovistpulver ab.</li>
 * </ul>
 */
public class Bovistling extends NeutralesWesen
{
    public static final int NACHWACHSEN = 1200;
    public static final double WOLKE_RADIUS = 3.0;
    private static final EntityDataAccessor<Boolean> GEPLATZT = SynchedEntityData.defineId(Bovistling.class, EntityDataSerializers.BOOLEAN);
    private int nachwachsen;

    public Bovistling(final EntityType<? extends Bovistling> type, final Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 10).add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.ATTACK_DAMAGE, 2).add(Attributes.FOLLOW_RANGE, 12);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(GEPLATZT, false);
    }

    public boolean geplatzt()
    {
        return entityData.get(GEPLATZT);
    }

    @Override
    protected void registerGoals()
    {
        super.registerGoals();
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
    }

    /**
     * Platzt in eine Sporenwolke: Blindheit fuer Lebewesen im Umkreis (ausser Wesen der Fremde).
     *
     * @return Anzahl geblendeter Lebewesen, -1 wenn er schon geplatzt ist
     */
    public int platzen()
    {
        if (geplatzt() || !(level() instanceof ServerLevel sl))
        {
            return -1;
        }
        entityData.set(GEPLATZT, true);
        nachwachsen = NACHWACHSEN;
        sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), getY() + 0.5, getZ(), 20, 1.0, 0.6, 1.0, 0.01);
        sl.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, getX(), getY() + 0.5, getZ(), 30, 1.5, 0.8, 1.5, 0.02);
        level().playSound(null, blockPosition(), FremdeSounds.BOVISTLING_PLATZEN.get(), SoundSource.NEUTRAL, 1.2f, 1f);
        int n = 0;
        for (final LivingEntity l : sl.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(WOLKE_RADIUS),
                e -> !(e instanceof FremdWesen) && e.isAlive() && !(e instanceof Player p && (p.isCreative() || p.isSpectator()))))
        {
            l.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60, 0), this);
            n++;
        }
        if (getRandom().nextInt(3) == 0)
        {
            spawnAtLocation(new ItemStack(FremdeItems.BOVISTPULVER.get()));
        }
        return n;
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean getroffen = super.hurt(quelle, menge);
        if (getroffen && isAlive())
        {
            platzen();
        }
        return getroffen;
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        if (geplatzt())
        {
            if (--nachwachsen <= 0)
            {
                entityData.set(GEPLATZT, false);
            }
            return;
        }
        // Beruehrung: Wer in ihn hineinlaeuft, bringt ihn zum Platzen
        if (tickCount % 5 == 0 && !level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(0.2),
                p -> !p.isCreative() && !p.isSpectator()).isEmpty())
        {
            platzen();
        }
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putInt("Nachwachsen", geplatzt() ? nachwachsen : 0);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        nachwachsen = tag.getInt("Nachwachsen");
        entityData.set(GEPLATZT, nachwachsen > 0);
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return FremdeSounds.BOVISTLING_RUF.get();
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.BOVISTLING_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.BOVISTLING_TOD.get();
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        Animationen.laufenUndAngriff(this, controllers, DefaultAnimations.ATTACK_BITE);
    }
}
