package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.spawn.Netherboden;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

/**
 * Aschenhase (Vorhoelle, passiv, Gefallene Tiere). Ein Distelhase, der im Nether geblieben ist (docs/fremde/17-nether-nachschub.md, Abschnitt 2.1).
 * <ul>
 *     <li>Rennt jemand auf ihn zu oder kommt ein Jaeger zu nah, graebt er sich ein. Nur die Ohren schauen heraus, und kein Jaeger findet ihn
 *     ({@link Getarnt}).</li>
 *     <li>Mit einer Schaufel hebt man ihn unversehrt heraus. Dabei bleibt Aschenflaum zurueck, hoechstens alle {@link #FLAUM_PAUSE} Ticks.</li>
 * </ul>
 */
public class Aschenhase extends NeutralesWesen implements Getarnt
{
    public static final int FLAUM_PAUSE = 12000;
    /** So lange graebt er (misc.graben, 0,8 s). */
    public static final int GRABEN = 16;
    /** So lange bleibt er mindestens eingegraben. Solange Gefahr da ist, laenger. */
    public static final int UNTEN = 120;
    /** Danach graebt er sich so lange nicht wieder ein. */
    public static final int PAUSE = 160;
    private static final int FLUCHT = 60;
    private static final double RENNER = 6;
    private static final double JAEGER = 5;
    private static final RawAnimation GRAEBT = RawAnimation.begin().thenPlay("misc.graben");
    private static final RawAnimation VERGRABEN_ANIM = RawAnimation.begin().thenLoop("misc.vergraben");
    private static final EntityDataAccessor<Boolean> VERGRABEN = SynchedEntityData.defineId(Aschenhase.class, EntityDataSerializers.BOOLEAN);

    private int graebt;
    private int unten;
    private int pause;
    private int flucht;
    private int uebersieht;
    private long naechsterFlaum;

    public Aschenhase(final EntityType<? extends Aschenhase> type, final Level level)
    {
        super(type, level);
        xpReward = 1;
        setPathfindingMalus(PathType.DANGER_FIRE, 0);
        setPathfindingMalus(PathType.DAMAGE_FIRE, 0);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 6).add(Attributes.MOVEMENT_SPEED, 0.3);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(VERGRABEN, false);
    }

    @Override
    public void onSyncedDataUpdated(final EntityDataAccessor<?> was)
    {
        super.onSyncedDataUpdated(was);
        if (VERGRABEN.equals(was))
        {
            refreshDimensions();
        }
    }

    @Override
    protected EntityDimensions getDefaultDimensions(final Pose haltung)
    {
        final EntityDimensions d = super.getDefaultDimensions(haltung);
        return vergraben() ? d.scale(1, 0.45f) : d;
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.7)
        {
            @Override
            protected boolean shouldPanic()
            {
                return flucht > 0;
            }
        });
        goalSelector.addGoal(3, new AvoidEntityGoal<>(this, Player.class, 7f, 1.2, 1.6, p -> !p.isShiftKeyDown()));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.9));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8f));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override
    public boolean fireImmune()
    {
        return true;
    }

    // ---------------------------------------------------------------- Eingraben

    public boolean vergraben()
    {
        return entityData.get(VERGRABEN);
    }

    @Override
    public boolean getarnt()
    {
        return vergraben();
    }

    /** Graebt sich ein, wenn der Boden es zulaesst. @return ob er angefangen hat */
    public boolean grabe()
    {
        if (graebt > 0 || vergraben() || pause > 0 || !onGround() || !getBlockStateOn().is(Netherboden.NATUERLICH))
        {
            return false;
        }
        graebt = GRABEN;
        flucht = 0;
        getNavigation().stop();
        triggerAnim("ausloeser", "graben");
        playSound(FremdeSounds.stimme(this, "graben"), 0.8f, 1.1f);
        return true;
    }

    public void komm(final boolean erschrocken)
    {
        if (!vergraben())
        {
            return;
        }
        entityData.set(VERGRABEN, false);
        pause = PAUSE;
        flucht = erschrocken ? FLUCHT : 0;
        playSound(FremdeSounds.stimme(this, "graben"), 0.8f, 1.3f);
        staub(12);
    }

    private void staub(final int n)
    {
        final BlockState boden = getBlockStateOn();
        if (level() instanceof ServerLevel sl && !boden.isAir())
        {
            sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, boden), getX(), getY() + 0.1, getZ(), n, 0.25, 0.1, 0.25, 0.08);
        }
    }

    @Override
    public boolean isImmobile()
    {
        return super.isImmobile() || graebt > 0 || vergraben();
    }

    @Override
    public boolean isPushable()
    {
        return !vergraben() && super.isPushable();
    }

    /** Nicht in customServerAiStep: Das ruht, solange er vergraben ist ({@link #isImmobile}). */
    @Override
    public void aiStep()
    {
        super.aiStep();
        if (level().isClientSide() || isNoAi() || !isAlive())
        {
            return;
        }
        pause = Math.max(0, pause - 1);
        flucht = Math.max(0, flucht - 1);
        uebersieht = Math.max(0, uebersieht - 1);
        if (graebt > 0)
        {
            if (graebt % 4 == 0)
            {
                staub(6);
            }
            if (--graebt == 0)
            {
                entityData.set(VERGRABEN, true);
                unten = UNTEN;
            }
            return;
        }
        if (vergraben())
        {
            if (--unten <= 0)
            {
                if (jemandNah())
                {
                    unten = 40;
                }
                else
                {
                    komm(false);
                }
            }
            return;
        }
        if (pause == 0 && (tickCount + getId()) % 5 == 0 && inGefahr())
        {
            grabe();
        }
    }

    private boolean jemandNah()
    {
        return level().players().stream().anyMatch(p -> !p.isCreative() && !p.isSpectator() && !p.isShiftKeyDown() && p.distanceToSqr(this) < JAEGER * JAEGER)
                || !level().getEntitiesOfClass(PathfinderMob.class, getBoundingBox().inflate(JAEGER), j -> j != this && Beziehungen.beute(j, this)).isEmpty();
    }

    private boolean inGefahr()
    {
        if (level().players().stream().anyMatch(p -> p.isSprinting() && !p.isCreative() && !p.isSpectator() && p.distanceToSqr(this) < RENNER * RENNER && hasLineOfSight(p)))
        {
            return true;
        }
        if (uebersieht > 0 || level().getEntitiesOfClass(PathfinderMob.class, getBoundingBox().inflate(JAEGER), j -> j != this && Beziehungen.jagt(j, this)).isEmpty())
        {
            return false;
        }
        // Die Haelfte der Jagden bemerkt er zu spaet, sonst wuerden die Jaeger nie satt
        uebersieht = 200;
        return getRandom().nextBoolean();
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean getroffen = super.hurt(quelle, menge);
        if (getroffen && isAlive() && !level().isClientSide() && quelle.getEntity() instanceof LivingEntity)
        {
            komm(true);
            graebt = 0;
            flucht = FLUCHT;
        }
        return getroffen;
    }

    @Override
    protected InteractionResult mobInteract(final Player spieler, final InteractionHand hand)
    {
        final ItemStack stack = spieler.getItemInHand(hand);
        if (!vergraben() || !stack.is(ItemTags.SHOVELS))
        {
            return super.mobInteract(spieler, hand);
        }
        if (level() instanceof ServerLevel sl)
        {
            komm(true);
            stack.hurtAndBreak(1, spieler, LivingEntity.getSlotForHand(hand));
            if (sl.getGameTime() >= naechsterFlaum)
            {
                naechsterFlaum = sl.getGameTime() + FLAUM_PAUSE;
                spawnAtLocation(FremdeItems.ASCHENFLAUM.get());
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    // ---------------------------------------------------------------- Speichern, Klang, Animation

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Vergraben", vergraben());
        tag.putLong("NaechsterFlaum", naechsterFlaum);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        entityData.set(VERGRABEN, tag.getBoolean("Vergraben"));
        naechsterFlaum = tag.getLong("NaechsterFlaum");
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return vergraben() ? null : super.getAmbientSound();
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new Bewegung<>(this, state -> state.setAndContinue(vergraben() ? VERGRABEN_ANIM : state.isMoving() ? DefaultAnimations.WALK : DefaultAnimations.IDLE)));
        controllers.add(Animationen.ausloeser(this, "graben", GRAEBT));
    }
}
