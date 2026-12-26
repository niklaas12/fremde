package fantasyserver.fremde.entity;

import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.constant.DefaultAnimations;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;

/**
 * Dornling (Grenzland, feindlich, Gruppe). Treffer verlangsamen. Die Gruppe ruft sich gegenseitig zu Hilfe und umzingelt ihr Ziel:
 * Beim Anlauf nimmt jeder eine eigene Seite. Ein einzelner greift geradeaus an.
 */
public class Dornling extends Monster implements GeoEntity, Variantentraeger
{
    private static final net.minecraft.network.syncher.EntityDataAccessor<String> VARIANTE =
            net.minecraft.network.syncher.SynchedEntityData.defineId(Dornling.class, net.minecraft.network.syncher.EntityDataSerializers.STRING);
    /** Umzingeln (Startwerte): ab diesem Abstand, auf diesem Kreis um das Ziel und hoechstens so viele Ticks lang. */
    public static final double ANLAUF = 12.0;
    public static final double KREIS = 3.0;
    public static final int GEDULD = 60;
    /** So lange (Ticks) greift er danach geradeaus an, bevor er sich neu aufstellt. */
    public static final int ANGRIFF = 200;
    /** Findet er so oft hintereinander keinen Weg, laesst er es. Einmal genuegt nicht: Im Sprung sucht niemand einen Weg. */
    private static final int FEHLVERSUCHE = 15;
    /** So genau (Bogenmass) muss er auf seiner Seite stehen. */
    private static final double GENAU = 0.5;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int angriffBis;

    public Dornling(final EntityType<? extends Dornling> type, final Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 12).add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.ATTACK_DAMAGE, 3).add(Attributes.ARMOR, 2).add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    protected void defineSynchedData(final net.minecraft.network.syncher.SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(VARIANTE, "");
    }

    @Override
    public String variante()
    {
        return entityData.get(VARIANTE);
    }

    @Override
    public void setzeVariante(final String variante)
    {
        entityData.set(VARIANTE, variante == null ? "" : variante);
    }

    @Override
    protected net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.LootTable> getDefaultLootTable()
    {
        return Varianten.loot(this, super.getDefaultLootTable());
    }

    @Override
    public void addAdditionalSaveData(final net.minecraft.nbt.CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putString("Variante", variante());
    }

    @Override
    public void readAdditionalSaveData(final net.minecraft.nbt.CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        setzeVariante(tag.getString("Variante"));
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new UmzingelnGoal());
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, false));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.9));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    private static double winkel(final Entity um, final Entity wer)
    {
        return Math.atan2(wer.getZ() - um.getZ(), wer.getX() - um.getX());
    }

    /**
     * Wie weit (Bogenmass, mit Richtung) er noch um das Ziel laufen muss, bis er auf seiner Seite steht. Die Gruppe verteilt sich
     * gleichmaessig, gezaehlt ab dem ersten: Der bleibt auf seiner Seite und greift gleich an. Allein immer 0.
     */
    public double umweg(final LivingEntity ziel)
    {
        final List<Dornling> gruppe = level().getEntitiesOfClass(Dornling.class, getBoundingBox().inflate(16), d -> d.isAlive() && d.getTarget() == ziel);
        gruppe.sort(Comparator.comparingInt(Entity::getId));
        final int platz = gruppe.indexOf(this);
        if (platz <= 0)
        {
            return 0;
        }
        final double seite = winkel(ziel, gruppe.get(0)) + Math.PI * 2 * platz / gruppe.size();
        return Math.toRadians(Mth.wrapDegrees(Math.toDegrees(seite - winkel(ziel, this))));
    }

    /** Laeuft im Bogen auf seine Seite des Ziels. Ein Treffer durch das Ziel bricht das sofort ab. */
    private final class UmzingelnGoal extends Goal
    {
        private int geduld;
        private int neuerWeg;
        private int vergeblich;

        UmzingelnGoal()
        {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean getroffen(final LivingEntity ziel)
        {
            return getLastHurtByMob() == ziel && tickCount - getLastHurtByMobTimestamp() < 20;
        }

        @Override
        public boolean canUse()
        {
            final LivingEntity ziel = getTarget();
            if (ziel == null || !ziel.isAlive() || tickCount < angriffBis || getroffen(ziel))
            {
                return false;
            }
            final double abstand = distanceToSqr(ziel);
            return abstand <= ANLAUF * ANLAUF && abstand > KREIS * KREIS && Math.abs(umweg(ziel)) > GENAU;
        }

        @Override
        public boolean canContinueToUse()
        {
            final LivingEntity ziel = getTarget();
            return ziel != null && ziel.isAlive() && geduld > 0 && !getroffen(ziel) && Math.abs(umweg(ziel)) > GENAU;
        }

        @Override
        public void start()
        {
            geduld = GEDULD;
            neuerWeg = 0;
            vergeblich = 0;
        }

        /** Sonst liefe die Geduld nur jeden zweiten Tick ab. */
        @Override
        public boolean requiresUpdateEveryTick()
        {
            return true;
        }

        @Override
        public void tick()
        {
            final LivingEntity ziel = getTarget();
            geduld--;
            if (ziel == null)
            {
                return;
            }
            getLookControl().setLookAt(ziel, 30f, 30f);
            if (--neuerWeg > 0)
            {
                return;
            }
            // Ein Stueck vor ihm auf dem Kreis, damit er aussen herum laeuft und nicht durch das Ziel hindurch
            final double w = winkel(ziel, Dornling.this) + Mth.clamp(umweg(ziel), -0.8, 0.8);
            if (getNavigation().moveTo(ziel.getX() + Math.cos(w) * KREIS, ziel.getY(), ziel.getZ() + Math.sin(w) * KREIS, 1.25))
            {
                neuerWeg = 5;
                vergeblich = 0;
            }
            else if (++vergeblich >= FEHLVERSUCHE)
            {
                geduld = 0;
            }
        }

        @Override
        public void stop()
        {
            angriffBis = tickCount + ANGRIFF;
            getNavigation().stop();
        }
    }

    @Override
    public boolean doHurtTarget(final Entity ziel)
    {
        final boolean getroffen = super.doHurtTarget(ziel);
        if (getroffen && ziel instanceof LivingEntity lebend)
        {
            lebend.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 0), this);
        }
        return getroffen;
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound()
    {
        return fantasyserver.fremde.inhalt.FremdeSounds.DORNLING_RUF.get();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(final net.minecraft.world.damagesource.DamageSource quelle)
    {
        return fantasyserver.fremde.inhalt.FremdeSounds.DORNLING_SCHMERZ.get();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound()
    {
        return fantasyserver.fremde.inhalt.FremdeSounds.DORNLING_TOD.get();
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
