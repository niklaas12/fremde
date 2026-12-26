package fantasyserver.fremde.entity;

import fantasyserver.fremde.Fremde;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.constant.DefaultAnimations;

/**
 * Gliederwurm (Aberration, feindlich, Flickwesen). Je verlorenem Viertel seines Lebens loest sich ein Glied und kaempft
 * {@link #GLIED_TICKS} Ticks allein weiter ({@link GliederwurmGlied}, hoechstens {@link #MAX_GLIEDER}). Der Kopf wird mit jedem
 * verlorenen Glied schneller. Faellt der Kopf, vergehen die Glieder sofort (docs/fremde/08-aberrationen-und-jenseitige.md,
 * Abschnitt 4). Die Darstellung blendet die verlorenen Glieder vom Schwanz her aus.
 */
public class Gliederwurm extends NeutralesWesen implements Enemy
{
    public static final int MAX_GLIEDER = 4;
    public static final int GLIED_TICKS = 400;
    /** Mehr Tempo je verlorenem Glied (Anteil am Grundwert). */
    public static final double TEMPO_JE_GLIED = 0.15;
    private static final EntityDataAccessor<Integer> VERLOREN = SynchedEntityData.defineId(Gliederwurm.class, EntityDataSerializers.INT);
    private static final ResourceLocation TEMPO = Fremde.id("gliederwurm_tempo");

    public Gliederwurm(final EntityType<? extends Gliederwurm> type, final Level level)
    {
        super(type, level);
        xpReward = 20;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return net.minecraft.world.entity.PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 80)
                .add(Attributes.MOVEMENT_SPEED, 0.22)
                .add(Attributes.ATTACK_DAMAGE, 10)
                .add(Attributes.FOLLOW_RANGE, 32);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(VERLOREN, 0);
    }

    /** Anzahl der abgeloesten Glieder (0 bis {@link #MAX_GLIEDER}). */
    public int verloren()
    {
        return entityData.get(VERLOREN);
    }

    /** Wie viele Glieder bei diesem Leben abgeloest sein muessen: eines je verlorenem Viertel. */
    public static int sollVerloren(final float leben, final float max)
    {
        return Math.min(MAX_GLIEDER, (int) Math.floor((1f - leben / max) * 4f + 1e-4f));
    }

    @Override
    protected void registerGoals()
    {
        super.registerGoals();
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean ok = super.hurt(quelle, menge);
        if (ok && isAlive() && level() instanceof ServerLevel)
        {
            while (verloren() < sollVerloren(getHealth(), getMaxHealth()))
            {
                loeseGlied();
            }
        }
        return ok;
    }

    /** Ein Glied loest sich hinter dem Kopf und kaempft weiter. */
    public GliederwurmGlied loeseGlied()
    {
        final int n = verloren() + 1;
        entityData.set(VERLOREN, n);
        setzeTempo(n);
        if (!(level() instanceof ServerLevel s))
        {
            return null;
        }
        final Vec3 hinten = position().add(Vec3.directionFromRotation(0, getYRot()).scale(-1.5));
        final GliederwurmGlied glied = FremdeEntities.GLIEDERWURM_GLIED.get().create(s);
        if (glied == null)
        {
            return null;
        }
        glied.moveTo(hinten.x, getY(), hinten.z, getYRot(), 0);
        if (!s.noCollision(glied))
        {
            // Mit der Wand im Ruecken steckte es im Stein und erstickte: dann loest es sich, wo der Kopf ist
            glied.moveTo(getX(), getY(), getZ(), getYRot(), 0);
        }
        glied.finalizeSpawn(s, s.getCurrentDifficultyAt(blockPosition()), MobSpawnType.MOB_SUMMONED, null);
        glied.binden(this, GLIED_TICKS);
        s.addFreshEntity(glied);
        return glied;
    }

    private void setzeTempo(final int n)
    {
        final AttributeInstance tempo = getAttribute(Attributes.MOVEMENT_SPEED);
        if (tempo != null)
        {
            tempo.removeModifier(TEMPO);
            if (n > 0)
            {
                tempo.addTransientModifier(new AttributeModifier(TEMPO, n * TEMPO_JE_GLIED, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            }
        }
    }

    @Override
    public void die(final DamageSource quelle)
    {
        super.die(quelle);
        if (!level().isClientSide)
        {
            Abkoemmling.allesVergeht(this);
        }
    }

    @Override
    protected boolean shouldDespawnInPeaceful()
    {
        return true;
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putInt("Verloren", verloren());
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        entityData.set(VERLOREN, tag.getInt("Verloren"));
        setzeTempo(verloren());
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        Animationen.laufenUndAngriff(this, controllers, DefaultAnimations.ATTACK_BITE);
    }
}
