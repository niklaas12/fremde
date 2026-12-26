package fantasyserver.fremde.entity;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.inhalt.FremdeEffekte;
import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.constant.DefaultAnimations;

import java.util.EnumSet;
import java.util.Objects;

/**
 * Frostwolf (Wildnis, feindlich, Rudel). Das Rudel umkreist sein Ziel, bevor es angreift. Bisse verursachen Unterkuehlung.
 * <ul>
 *     <li>Welpen: In kalten Biomen ist ab und zu ein Welpe im Rudel ({@link #WELPEN_CHANCE} je Wolf). Welpen greifen nicht an
 *     und lassen sich mit Fleisch zaehmen (1 zu 3). Zahm folgt er, kaempft fuer seinen Besitzer und ist gegen Unterkuehlung immun.</li>
 *     <li>Zahme Woelfe lassen sich mit Fleisch zuechten, die Jungen sind gleich zahm.</li>
 * </ul>
 */
public class Frostwolf extends Begleiter
{
    public static final float WELPEN_CHANCE = 0.12f;
    public static final TagKey<Biome> KALT = TagKey.create(Registries.BIOME, Fremde.id("kalt"));
    private int umkreisen;
    private LivingEntity letztesZiel;

    public Frostwolf(final EntityType<? extends Frostwolf> type, final Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Animal.createMobAttributes().add(Attributes.MAX_HEALTH, 16).add(Attributes.MOVEMENT_SPEED, 0.32)
                .add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.FOLLOW_RANGE, 32);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(2, new UmkreisenGoal());
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.25, true));
        goalSelector.addGoal(4, new FollowOwnerGoal(this, 1.1, 8f, 3f));
        goalSelector.addGoal(5, new net.minecraft.world.entity.ai.goal.BreedGoal(this, 1.0));
        goalSelector.addGoal(6, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.9));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8f));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        targetSelector.addGoal(3, new HurtByTargetGoal(this)
        {
            /** Wilde rufen nur Wilde, Zahme nur die desselben Besitzers, auch wenn der gerade nicht da ist. */
            @Override
            protected void alertOther(final Mob andere, final LivingEntity angreifer)
            {
                if (andere instanceof Frostwolf w && Objects.equals(w.getOwnerUUID(), getOwnerUUID()))
                {
                    super.alertOther(andere, angreifer);
                }
            }
        }.setAlertOthers());
        targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, p -> !isTame() && !isBaby()));
    }

    @Override
    protected boolean zaehmfutter(final ItemStack stack)
    {
        return stack.is(ItemTags.MEAT);
    }

    /** Wilde Welpen greifen nie an, auch nicht getroffen oder vom Rudel gerufen. Das Rudel hilft ihnen trotzdem. */
    @Override
    public void setTarget(final LivingEntity ziel)
    {
        super.setTarget(isBaby() && !isTame() ? null : ziel);
    }

    @Override
    protected boolean zaehmbar()
    {
        return isBaby();
    }

    @Override
    public boolean isFood(final ItemStack stack)
    {
        return stack.is(ItemTags.MEAT);
    }

    @Override
    public SpawnGroupData finalizeSpawn(final ServerLevelAccessor level, final DifficultyInstance schwierigkeit, final MobSpawnType art,
                                        final SpawnGroupData daten)
    {
        final SpawnGroupData ergebnis = super.finalizeSpawn(level, schwierigkeit, art, daten);
        if (art != MobSpawnType.BREEDING && art != MobSpawnType.SPAWN_EGG && level.getBiome(blockPosition()).is(KALT)
                && getRandom().nextFloat() < WELPEN_CHANCE)
        {
            setAge(-24000);
        }
        return ergebnis;
    }

    @Override
    public boolean doHurtTarget(final Entity ziel)
    {
        final boolean getroffen = super.doHurtTarget(ziel);
        if (getroffen && ziel instanceof LivingEntity lebend)
        {
            lebend.addEffect(new MobEffectInstance(FremdeEffekte.UNTERKUEHLUNG, 100, 0), this);
        }
        return getroffen;
    }

    @Override
    public boolean canBeAffected(final MobEffectInstance effekt)
    {
        return !(isTame() && effekt.getEffect().is(FremdeEffekte.UNTERKUEHLUNG.getKey())) && super.canBeAffected(effekt);
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        if (quelle.getEntity() != null && quelle.getEntity() == getTarget())
        {
            umkreisen = 0;
        }
        return super.hurt(quelle, menge);
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        final LivingEntity ziel = getTarget();
        if (ziel != letztesZiel)
        {
            letztesZiel = ziel;
            umkreisen = ziel != null && !isTame() ? 50 + getRandom().nextInt(40) : 0;
        }
        if (!isTame() && !level().isDay() && getRandom().nextInt(1600) == 0)
        {
            level().playSound(null, blockPosition(), FremdeSounds.FROSTWOLF_HEULEN.get(), SoundSource.HOSTILE, 2f, 1f);
        }
    }

    /** Noch so viele Ticks wird umkreist (Test). */
    public int umkreisen()
    {
        return umkreisen;
    }

    @Override
    public boolean canMate(final Animal anderes)
    {
        return anderes instanceof Frostwolf w && isTame() && w.isTame() && !isInSittingPose() && !w.isInSittingPose() && super.canMate(anderes);
    }

    @Override
    public AgeableMob getBreedOffspring(final ServerLevel level, final AgeableMob partner)
    {
        final Frostwolf welpe = FremdeEntities.FROSTWOLF.get().create(level);
        if (welpe != null && getOwnerUUID() != null)
        {
            welpe.setOwnerUUID(getOwnerUUID());
            welpe.setTame(true, true);
        }
        return welpe;
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return FremdeSounds.FROSTWOLF_RUF.get();
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.FROSTWOLF_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.FROSTWOLF_TOD.get();
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(bewegung(false));
        controllers.add(Animationen.angriff(this, DefaultAnimations.ATTACK_BITE));
    }

    /**
     * Wild: Hat der Wolf ein neues Ziel, umkreist er es einige Sekunden im Abstand von 5 Bloecken, bevor er zubeisst.
     * Ein Treffer durch das Ziel bricht das Umkreisen sofort ab.
     */
    private class UmkreisenGoal extends Goal
    {
        private int richtung;
        private int neuerWeg;

        UmkreisenGoal()
        {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse()
        {
            final LivingEntity ziel = getTarget();
            return umkreisen > 0 && ziel != null && ziel.isAlive() && distanceToSqr(ziel) < 20 * 20;
        }

        @Override
        public void start()
        {
            richtung = getRandom().nextBoolean() ? 1 : -1;
            neuerWeg = 0;
        }

        /** Sonst liefe {@link #umkreisen} nur jeden zweiten Tick ab. */
        @Override
        public boolean requiresUpdateEveryTick()
        {
            return true;
        }

        @Override
        public void tick()
        {
            final LivingEntity ziel = getTarget();
            if (ziel == null)
            {
                return;
            }
            umkreisen = Math.max(0, umkreisen - 1);
            getLookControl().setLookAt(ziel, 30f, 30f);
            if (--neuerWeg > 0)
            {
                return;
            }
            // Ein Stueck vor ihm auf dem Kreis: So laeuft er durch, statt staendig anzukommen und neu anzusetzen
            neuerWeg = 5;
            final double winkel = Math.atan2(getZ() - ziel.getZ(), getX() - ziel.getX()) + 0.6 * richtung;
            if (!getNavigation().moveTo(ziel.getX() + Math.cos(winkel) * 5, ziel.getY(), ziel.getZ() + Math.sin(winkel) * 5, 1.15))
            {
                richtung = -richtung;
            }
        }

        @Override
        public void stop()
        {
            getNavigation().stop();
        }
    }
}
