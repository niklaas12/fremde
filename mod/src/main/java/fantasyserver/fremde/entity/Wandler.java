package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.List;

/**
 * Wandler (Das Unbekannte, feindlich, Schemen). Er tarnt sich als Kuh, Schaf oder Pferd.
 * <ul>
 *     <li>Getarnt sieht er aus wie das Tier und hat dessen Groesse. Er greift nicht an.</li>
 *     <li>Auffaelligkeiten: Er gibt den Laut eines anderen Tiers von sich, starrt jeden Spieler im Umkreis von
 *     {@link #STARR_WEITE} Bloecken unverwandt an und wirft keinen Schatten.</li>
 *     <li>Kommt ein Spieler im Ueberlebensmodus auf {@link #ENTTARN_WEITE} Bloecke heran, trifft oder beruehrt ihn,
 *     verwandelt er sich und greift an.</li>
 *     <li>Ist {@link #NEU_TARNEN_TICKS} Ticks lang kein Spieler in der Naehe, tarnt er sich neu.</li>
 *     <li>Getarnt zaehlt er nicht als gesichtet fuers Bestiarium.</li>
 *     <li>Drops: Wandlerhaut.</li>
 * </ul>
 */
public class Wandler extends Monster implements GeoEntity, FremdWesen
{
    public static final List<String> FORMEN = List.of("kuh", "schaf", "pferd");
    public static final double ENTTARN_WEITE = 4;
    public static final double STARR_WEITE = 16;
    public static final int NEU_TARNEN_TICKS = 600;
    private static final RawAnimation VERWANDELN = RawAnimation.begin().thenPlay("misc.verwandeln");
    private static final EntityDataAccessor<String> TARNUNG = SynchedEntityData.defineId(Wandler.class, EntityDataSerializers.STRING);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int ruhe;

    public Wandler(final EntityType<? extends Wandler> type, final Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 40).add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 8).add(Attributes.ARMOR, 4).add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(TARNUNG, "");
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.25, true)
        {
            @Override
            public boolean canUse()
            {
                return !getarnt() && super.canUse();
            }
        });
        // Getarnt: starrt jeden Spieler an, statt wie ein Tier umherzuschauen
        goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, (float) STARR_WEITE, 1.0f)
        {
            @Override
            public boolean canUse()
            {
                return getarnt() && super.canUse();
            }

            @Override
            public boolean canContinueToUse()
            {
                return getarnt() && super.canContinueToUse();
            }
        });
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, p -> !getarnt()));
    }

    // ---------------------------------------------------------------- Tarnung

    /** Die Form der Tarnung ("kuh", "schaf", "pferd"), leer, wenn er sich gezeigt hat. */
    public String tarnung()
    {
        return entityData.get(TARNUNG);
    }

    @Override
    public boolean getarnt()
    {
        return !tarnung().isEmpty();
    }

    /** Die Tiergestalt, als die er gerade erscheint, oder null. */
    public EntityType<?> tarnTyp()
    {
        return switch (tarnung())
        {
            case "kuh" -> EntityType.COW;
            case "schaf" -> EntityType.SHEEP;
            case "pferd" -> EntityType.HORSE;
            default -> null;
        };
    }

    /** Nimmt eine Tiergestalt an. */
    public void tarnen(final String form)
    {
        if (!FORMEN.contains(form))
        {
            return;
        }
        entityData.set(TARNUNG, form);
        setTarget(null);
        getNavigation().stop();
        ruhe = 0;
        refreshDimensions();
        if (level() instanceof ServerLevel sl)
        {
            sl.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 0.8, getZ(), 20, 0.4, 0.5, 0.4, 0.02);
        }
    }

    /**
     * Zeigt sich: verwandelt sich zurueck und greift den Ausloeser an (ausser Kreativ und Zuschauer).
     *
     * @return ob er getarnt war
     */
    public boolean enttarnen(final LivingEntity ausloeser)
    {
        if (!getarnt())
        {
            return false;
        }
        entityData.set(TARNUNG, "");
        refreshDimensions();
        ruhe = 0;
        if (level() instanceof ServerLevel sl)
        {
            sl.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1, getZ(), 40, 0.5, 0.9, 0.5, 0.03);
            sl.playSound(null, blockPosition(), FremdeSounds.WANDLER_VERWANDELN.get(), SoundSource.HOSTILE, 1.4f, 0.7f);
            triggerAnim("ausloeser", "verwandeln");
        }
        if (ausloeser != null && !(ausloeser instanceof Player p && (p.isCreative() || p.isSpectator())) && !(ausloeser instanceof FremdWesen))
        {
            setTarget(ausloeser);
        }
        return true;
    }

    /** Wer ihm im Ueberlebensmodus so nahe kommt, dass er sich zeigt. */
    public static boolean nahGenug(final Wandler w, final Player p)
    {
        return !p.isCreative() && !p.isSpectator() && p.isAlive() && p.distanceTo(w) <= ENTTARN_WEITE;
    }

    @Override
    public void onSyncedDataUpdated(final EntityDataAccessor<?> key)
    {
        super.onSyncedDataUpdated(key);
        if (TARNUNG.equals(key))
        {
            refreshDimensions();
        }
    }

    @Override
    protected EntityDimensions getDefaultDimensions(final Pose pose)
    {
        final EntityType<?> typ = tarnTyp();
        return typ != null ? typ.getDimensions() : super.getDefaultDimensions(pose);
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        if (getarnt())
        {
            if (tickCount % 5 == 0)
            {
                final Player nah = level().getNearestPlayer(getX(), getY(), getZ(), ENTTARN_WEITE, e -> e instanceof Player p && nahGenug(this, p));
                if (nah != null)
                {
                    enttarnen(nah);
                }
            }
            return;
        }
        // Lange niemand in der Naehe: neue Gestalt
        final boolean jemand = getTarget() != null
                || level().getNearestPlayer(getX(), getY(), getZ(), STARR_WEITE, e -> e instanceof Player p && !p.isSpectator() && !p.isCreative()) != null;
        ruhe = jemand ? 0 : ruhe + 1;
        if (ruhe >= NEU_TARNEN_TICKS)
        {
            tarnen(FORMEN.get(getRandom().nextInt(FORMEN.size())));
        }
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean getroffen = super.hurt(quelle, menge);
        if (getroffen && !level().isClientSide() && getarnt())
        {
            enttarnen(quelle.getEntity() instanceof LivingEntity l ? l : null);
        }
        return getroffen;
    }

    @Override
    protected InteractionResult mobInteract(final Player spieler, final InteractionHand hand)
    {
        // Melken, Scheren, Aufsitzen: Er zeigt sich
        if (getarnt())
        {
            if (!level().isClientSide())
            {
                enttarnen(spieler);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(spieler, hand);
    }

    @Override
    public SpawnGroupData finalizeSpawn(final ServerLevelAccessor level, final DifficultyInstance schwierigkeit, final MobSpawnType grund,
                                        final SpawnGroupData daten)
    {
        final SpawnGroupData d = super.finalizeSpawn(level, schwierigkeit, grund, daten);
        tarnen(FORMEN.get(getRandom().nextInt(FORMEN.size())));
        return d;
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putString("Tarnung", tarnung());
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        entityData.set(TARNUNG, tag.getString("Tarnung"));
    }

    // ---------------------------------------------------------------- Laute

    /** Der falsche Laut: Die Kuh bloekt wie ein Schaf, das Schaf muht, das Pferd grunzt. */
    public SoundEvent falscherLaut()
    {
        return switch (tarnung())
        {
            case "kuh" -> SoundEvents.SHEEP_AMBIENT;
            case "schaf" -> SoundEvents.COW_AMBIENT;
            case "pferd" -> SoundEvents.PIG_AMBIENT;
            default -> null;
        };
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return getarnt() ? falscherLaut() : FremdeSounds.WANDLER_RUF.get();
    }

    @Override
    public float getVoicePitch()
    {
        // Etwas zu tief, als stimme etwas nicht
        return getarnt() ? 0.75f + getRandom().nextFloat() * 0.1f : super.getVoicePitch();
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.WANDLER_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.WANDLER_TOD.get();
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        Animationen.laufenUndAngriff(this, controllers, DefaultAnimations.ATTACK_SWING);
        controllers.add(Animationen.ausloeser(this, "verwandeln", VERWANDELN));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache()
    {
        return cache;
    }
}
