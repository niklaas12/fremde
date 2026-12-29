package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.constant.DefaultAnimations;

import java.util.EnumSet;
import java.util.UUID;

/**
 * Wabenhummel (Wildnis, neutral, Schwarm). Grosse, pelzige Hummeln, die Blumen anfliegen. Gereizt sticht der ganze
 * Schwarm (kurz Gift).
 * <ul>
 *     <li>Wer eine schlaegt, hat alle im Umkreis von {@link #SCHWARM_WEITE} Bloecken gegen sich, auch wenn die erste sofort stirbt. Sie
 *     zuernen {@link #ZORN_TICKS} Ticks, jeder weitere Schlag beginnt die Zeit neu.</li>
 *     <li>Mit Dornenbluete gefuettert, laesst eine Hummel Fremdhonig fallen. Danach ist sie eine Weile satt.</li>
 * </ul>
 */
public class Wabenhummel extends NeutralesWesen
{
    public static final int SATT_TICKS = 2400;
    public static final double SCHWARM_WEITE = 32;
    public static final int ZORN_TICKS = 600;
    private int satt;
    private int zorn;
    private UUID gegen;

    public Wabenhummel(final EntityType<? extends Wabenhummel> type, final Level level)
    {
        super(type, level);
        moveControl = new Vogelflug.Flattern(this);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 8).add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.FLYING_SPEED, 0.5).add(Attributes.ATTACK_DAMAGE, 2).add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    protected PathNavigation createNavigation(final Level level)
    {
        final FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        nav.setCanPassDoors(true);
        return nav;
    }

    @Override
    protected void registerGoals()
    {
        super.registerGoals();
        // Zornig schneller, als ein Spieler rennt
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.7, true));
        goalSelector.addGoal(4, new BlumenGoal());
        goalSelector.addGoal(6, new Vogelflug.Umherflattern(this, 60));
    }

    @Override
    protected InteractionResult mobInteract(final Player spieler, final InteractionHand hand)
    {
        final ItemStack stack = spieler.getItemInHand(hand);
        if (stack.is(FremdeItems.DORNENBLUETE.get()) && getTarget() == null && satt <= 0)
        {
            if (!level().isClientSide())
            {
                if (!spieler.getAbilities().instabuild)
                {
                    stack.shrink(1);
                }
                fuettern();
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(spieler, hand);
    }

    /** Koeniginhummel (seltene Art): gibt Gelee royale statt Fremdhonig. */
    public static final String KOENIGINHUMMEL = "koeniginhummel";

    /**
     * @return ob sie Honig gegeben hat (nicht, wenn sie noch satt ist)
     */
    public boolean fuettern()
    {
        if (satt > 0)
        {
            return false;
        }
        satt = SATT_TICKS;
        spawnAtLocation(new ItemStack(KOENIGINHUMMEL.equals(variante()) ? FremdeItems.GELEE_ROYALE.get() : FremdeItems.FREMDHONIG.get()));
        if (level() instanceof ServerLevel sl)
        {
            sl.sendParticles(ParticleTypes.HEART, getX(), getY() + 0.6, getZ(), 4, 0.3, 0.2, 0.3, 0.02);
        }
        return true;
    }

    public int satt()
    {
        return satt;
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        if (satt > 0)
        {
            satt--;
        }
        if (zorn > 0)
        {
            zuernen((ServerLevel) level());
        }
    }

    // ---------------------------------------------------------------- Schwarm

    /** Der Ruf des Schwarms haengt am Treffer, nicht am Ziel-Goal: Das laeuft nicht mehr, wenn die erste Hummel an ihm stirbt. */
    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean getroffen = super.hurt(quelle, menge);
        if (getroffen && level() instanceof ServerLevel sl && quelle.getEntity() instanceof LivingEntity wer && !(wer instanceof Wabenhummel))
        {
            sl.getEntitiesOfClass(Wabenhummel.class, getBoundingBox().inflate(SCHWARM_WEITE, SCHWARM_WEITE / 2, SCHWARM_WEITE), Wabenhummel::isAlive).forEach(h -> h.reize(wer));
        }
        return getroffen;
    }

    private void reize(final LivingEntity wer)
    {
        if (canAttack(wer))
        {
            zorn = ZORN_TICKS;
            gegen = wer.getUUID();
            setTarget(wer);
        }
    }

    public boolean zornig()
    {
        return zorn > 0;
    }

    /** Verliert sie ihn kurz, sucht sie ihn wieder. Nach dem Zorn ist alles vergessen. */
    private void zuernen(final ServerLevel level)
    {
        final LivingEntity wer = level.getEntity(gegen) instanceof LivingEntity l ? l : null;
        if (--zorn == 0 || wer == null || !wer.isAlive())
        {
            zorn = 0;
            Ziele.vergessen(this);
        }
        else if (getTarget() == null && zorn % 10 == 0 && distanceTo(wer) < SCHWARM_WEITE && canAttack(wer))
        {
            setTarget(wer);
        }
    }

    @Override
    public boolean doHurtTarget(final Entity ziel)
    {
        final boolean getroffen = super.doHurtTarget(ziel);
        if (getroffen && ziel instanceof LivingEntity lebend)
        {
            lebend.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 0), this);
            level().playSound(null, blockPosition(), FremdeSounds.HUMMEL_STICH.get(), SoundSource.HOSTILE, 1f, 1f);
        }
        return getroffen;
    }

    @Override
    public boolean causeFallDamage(final float distanz, final float faktor, final DamageSource quelle)
    {
        return false;
    }

    @Override
    protected void checkFallDamage(final double y, final boolean amBoden, final BlockState zustand, final BlockPos pos)
    {
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putInt("Satt", satt);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        satt = tag.getInt("Satt");
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return FremdeSounds.HUMMEL_RUF.get();
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.HUMMEL_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.HUMMEL_TOD.get();
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(Animationen.fliegenLaufen(this));
        controllers.add(Animationen.angriff(this, DefaultAnimations.ATTACK_BITE));
    }

    /**
     * Sucht ab und zu eine Blume in 10 Bloecken, fliegt hin und schwebt 3 Sekunden darueber. Kommt sie in {@link #ANFLUG} Ticks nicht an
     * (Blume hinter Glas), laesst sie es.
     */
    private class BlumenGoal extends Goal
    {
        private static final int ANFLUG = 200;
        private BlockPos ziel;
        private int schweben;
        private int anflug;

        BlumenGoal()
        {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse()
        {
            if (getTarget() != null || !level().isDay() || getRandom().nextInt(60) != 0)
            {
                return false;
            }
            final BlockPos mitte = blockPosition();
            for (int i = 0; i < 30; i++)
            {
                final BlockPos p = mitte.offset(getRandom().nextInt(21) - 10, getRandom().nextInt(9) - 5, getRandom().nextInt(21) - 10);
                if (level().getBlockState(p).is(BlockTags.FLOWERS))
                {
                    ziel = p;
                    schweben = 60;
                    anflug = ANFLUG;
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean canContinueToUse()
        {
            return ziel != null && schweben > 0 && anflug > 0 && getTarget() == null;
        }

        /** Sonst zaehlt {@link #tick} nur jeden zweiten Tick. */
        @Override
        public boolean requiresUpdateEveryTick()
        {
            return true;
        }

        @Override
        public void tick()
        {
            if (distanceToSqr(ziel.getX() + 0.5, ziel.getY() + 1.0, ziel.getZ() + 0.5) > 1.5)
            {
                // Nicht am tickCount: Der ist in einem Goal, das jeden zweiten Tick laeuft, bei jeder zweiten Hummel nie durch 10 teilbar
                if (anflug-- % 10 == 0)
                {
                    getNavigation().moveTo(getNavigation().createPath(ziel.above(), 0), 1.0);
                }
                return;
            }
            getNavigation().stop();
            schweben--;
        }

        @Override
        public void stop()
        {
            ziel = null;
        }
    }
}
