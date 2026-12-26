package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.spawn.Ruhe;
import fantasyserver.fremde.zivil.Zivilisation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

import java.util.List;

/**
 * Weidenmutter (Tiefe Fremde, neutral, gross, Wandelgewaechse). Eine Gestalt aus Weidenaesten mit einem Gefolge aus Moorgaengern.
 * <ul>
 *     <li>Gefolge: Beim Spawn kommen {@link #GEFOLGE} Moorgaenger mit, bevorzugt ins Wasser. Nie an bewohnten Orten.</li>
 *     <li>Pflege: Alle {@link #PFLEGE_TAKT} Ticks heilt sie wilde Wesen der Fremde im Umkreis von {@link #PFLEGE_RADIUS}
 *     Bloecken um {@link #PFLEGE_HEILUNG} Leben und gibt ihnen Resistenz. Deshalb muss sie zuerst fallen.</li>
 *     <li>Neutral: Greift jemand sie oder ein Wesen in ihrer Naehe an, wird sie boese. Ihre Ranken halten fest (Langsamkeit).</li>
 *     <li>Feuer schadet anderthalbfach.</li>
 *     <li>Drops: Weidenherz (Curios: Regeneration in der Natur), Stoecke, Ranken.</li>
 * </ul>
 */
public class Weidenmutter extends NeutralesWesen implements FremdWesen
{
    public static final int GEFOLGE = 2;
    public static final int PFLEGE_TAKT = 40;
    public static final double PFLEGE_RADIUS = 10;
    public static final float PFLEGE_HEILUNG = 2f;
    public static final int RANKEN_TICKS = 40;
    private static final RawAnimation PFLEGEN = RawAnimation.begin().thenPlay("misc.pflegen");

    public Weidenmutter(final EntityType<? extends Weidenmutter> type, final Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 60).add(Attributes.MOVEMENT_SPEED, 0.18)
                .add(Attributes.ATTACK_DAMAGE, 6).add(Attributes.ARMOR, 4).add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
                .add(Attributes.FOLLOW_RANGE, 24).add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1, true));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    @Override
    public SpawnGroupData finalizeSpawn(final ServerLevelAccessor level, final DifficultyInstance schwierigkeit, final MobSpawnType grund,
                                        final SpawnGroupData daten)
    {
        final SpawnGroupData d = super.finalizeSpawn(level, schwierigkeit, grund, daten);
        if (grund != MobSpawnType.SPAWN_EGG)
        {
            gefolgeRufen(level.getLevel());
        }
        return d;
    }

    /**
     * Ruft das Gefolge: {@link #GEFOLGE} Moorgaenger, bevorzugt ins Wasser in der Naehe. Nicht an bewohnten Orten.
     *
     * @return Anzahl der Moorgaenger
     */
    public int gefolgeRufen(final ServerLevel level)
    {
        if (Ruhe.bewohnt(Zivilisation.grad(level, blockPosition())))
        {
            return 0;
        }
        int n = 0;
        for (int i = 0; i < GEFOLGE; i++)
        {
            final BlockPos ort = gefolgeOrt(level);
            final Moorgaenger m = FremdeEntities.MOORGAENGER.get().create(level);
            if (m == null)
            {
                continue;
            }
            m.moveTo(ort.getX() + 0.5, ort.getY(), ort.getZ() + 0.5, getRandom().nextFloat() * 360, 0);
            m.finalizeSpawn(level, level.getCurrentDifficultyAt(ort), MobSpawnType.MOB_SUMMONED, null);
            if (level.addFreshEntity(m))
            {
                n++;
            }
        }
        return n;
    }

    /** Wasser in bis zu 6 Bloecken, sonst freier Boden neben ihr. */
    private BlockPos gefolgeOrt(final ServerLevel level)
    {
        final BlockPos mitte = blockPosition();
        for (int i = 0; i < 16; i++)
        {
            final BlockPos p = mitte.offset(getRandom().nextInt(13) - 6, getRandom().nextInt(5) - 2, getRandom().nextInt(13) - 6);
            if (level.getFluidState(p).is(FluidTags.WATER) && level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty())
            {
                return p;
            }
        }
        for (int i = 0; i < 8; i++)
        {
            final BlockPos p = mitte.offset(getRandom().nextInt(7) - 3, 0, getRandom().nextInt(7) - 3);
            if (level.getBlockState(p).getCollisionShape(level, p).isEmpty() && level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty()
                    && !level.getBlockState(p.below()).getCollisionShape(level, p.below()).isEmpty())
            {
                return p;
            }
        }
        return mitte;
    }

    /** Wilde Wesen der Fremde, die sie pflegt (nicht sie selbst, keine gezaehmten). */
    public List<LivingEntity> schuetzlinge()
    {
        return level().getEntitiesOfClass(LivingEntity.class, new AABB(blockPosition()).inflate(PFLEGE_RADIUS),
                e -> e != this && e.isAlive() && e instanceof FremdWesen f && f.wild() && distanceTo(e) <= PFLEGE_RADIUS);
    }

    /**
     * Ein Pflegeschritt: heilt und schuetzt die Schuetzlinge. Wurde einer von einem Spieler angegriffen, nimmt sie ihn ins Ziel.
     *
     * @return Anzahl der Schuetzlinge
     */
    public int pflegen(final ServerLevel level)
    {
        final List<LivingEntity> liste = schuetzlinge();
        for (final LivingEntity e : liste)
        {
            if (e.getHealth() < e.getMaxHealth())
            {
                e.heal(PFLEGE_HEILUNG);
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, e.getX(), e.getY() + e.getBbHeight() * 0.7, e.getZ(), 4, 0.3, 0.3, 0.3, 0);
            }
            e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, PFLEGE_TAKT + 20, 0, true, false), this);
            if (getTarget() == null && e.getLastHurtByMob() instanceof Player p && !p.isCreative() && !p.isSpectator()
                    && e.tickCount - e.getLastHurtByMobTimestamp() < PFLEGE_TAKT * 2)
            {
                setTarget(p);
            }
        }
        // Wer erst spaeter in die Naehe kommt, hilft auch
        if (getTarget() != null && getTarget().isAlive())
        {
            gefolgeSchicken(getTarget());
        }
        if (!liste.isEmpty())
        {
            triggerAnim("ausloeser", "pflegen");
        }
        return liste.size();
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (!level().isClientSide() && tickCount % PFLEGE_TAKT == 0)
        {
            pflegen((ServerLevel) level());
        }
    }

    @Override
    public boolean doHurtTarget(final Entity ziel)
    {
        final boolean getroffen = super.doHurtTarget(ziel);
        if (getroffen && ziel instanceof LivingEntity l)
        {
            // Ranken halten fest
            l.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, RANKEN_TICKS, 3), this);
        }
        return getroffen;
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        return super.hurt(quelle, quelle.is(DamageTypeTags.IS_FIRE) ? menge * 1.5f : menge);
    }

    @Override
    public void setTarget(final LivingEntity ziel)
    {
        final LivingEntity vorher = getTarget();
        super.setTarget(ziel);
        // Nur bei einem neuen Ziel: Das Ziel-Goal setzt dasselbe Ziel staendig neu
        if (getTarget() != null && getTarget() != vorher && !level().isClientSide())
        {
            gefolgeSchicken(getTarget());
        }
    }

    /** Ihr Gefolge hilft: Moorgaenger ohne Ziel greifen mit an. Lauernde muessen dafuer erst auftauchen. */
    private void gefolgeSchicken(final LivingEntity ziel)
    {
        for (final Moorgaenger m : level().getEntitiesOfClass(Moorgaenger.class, getBoundingBox().inflate(PFLEGE_RADIUS), Entity::isAlive))
        {
            if (m.lauert())
            {
                m.auftauchen(ziel);
            }
            else if (m.getTarget() == null)
            {
                m.setTarget(ziel);
            }
        }
    }

    @Override
    protected InteractionResult mobInteract(final Player spieler, final InteractionHand hand)
    {
        return InteractionResult.PASS;
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return FremdeSounds.WEIDENMUTTER_RUF.get();
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.WEIDENMUTTER_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.WEIDENMUTTER_TOD.get();
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        Animationen.laufenUndAngriff(this, controllers, DefaultAnimations.ATTACK_SWING);
        controllers.add(Animationen.ausloeser(this, "pflegen", PFLEGEN));
    }
}
