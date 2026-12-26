package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.level.BlockEvent;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

import java.util.EnumSet;

/**
 * Grundhuene (Huenen, neutral, gross, tiefer Untergrund, docs/fremde/02-wesen.md). Ein gebueckter Riese, der unter dem Fels schlaeft.
 * <ul>
 *     <li>Spawnt schlafend (nicht aus dem Spawn-Ei). Im Schlaf ruehrt er sich nicht.</li>
 *     <li>Laerm: Jeder Block, den ein Spieler (nicht kreativ) naeher als {@link #LAERM_WEITE} Bloecke abbaut, zaehlt. Ab
 *     {@link #LAERM_SCHWELLE} wacht er auf und greift den an, der zuletzt gegraben hat. Alle {@link #LAERM_ABKLINGEN} Ticks
 *     vergisst er einen Schlag. Ein Treffer weckt ihn sofort.</li>
 *     <li>Wach ist er {@link #WACH_TICKS} Ticks feindlich und kaempft wie der Riese (Felswurf, Stampfen), nie an bewohnten Orten.
 *     Danach setzt er sich wieder und schlaeft ein, sobald er kein Ziel mehr hat.</li>
 *     <li>Drops: Riesenknochen.</li>
 * </ul>
 */
public class Grundhuene extends Riese
{
    public static final double LAERM_WEITE = 12;
    public static final int LAERM_SCHWELLE = 12;
    public static final int LAERM_ABKLINGEN = 200;
    public static final int WACH_TICKS = 1200;
    private static final EntityDataAccessor<Boolean> SCHLAEFT = SynchedEntityData.defineId(Grundhuene.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation SCHLAF = RawAnimation.begin().thenLoop("misc.sleep");
    private static final RawAnimation WERFEN = RawAnimation.begin().thenPlay("attack.werfen");
    private static final RawAnimation STAMPFEN = RawAnimation.begin().thenPlay("attack.stampfen");
    private int laerm;
    private int wach;

    public Grundhuene(final EntityType<? extends Grundhuene> type, final Level level)
    {
        super(type, level);
        xpReward = 40;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 160).add(Attributes.MOVEMENT_SPEED, 0.22)
                .add(Attributes.ATTACK_DAMAGE, 14).add(Attributes.ATTACK_KNOCKBACK, 1.5).add(Attributes.ARMOR, 12)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.FOLLOW_RANGE, 24).add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(SCHLAEFT, false);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new SchlafGoal());
        super.registerGoals();
    }

    public boolean schlaeft()
    {
        return entityData.get(SCHLAEFT);
    }

    public int laerm()
    {
        return laerm;
    }

    public void einschlafen()
    {
        entityData.set(SCHLAEFT, true);
        getNavigation().stop();
        Ziele.vergessen(this);
        laerm = 0;
        wach = 0;
    }

    /** Wacht auf und greift den Stoerenfried an (wenn er angreifbar ist). An bewohnten Orten nur, wenn der ihn getroffen hat. */
    public void aufwachen(final LivingEntity stoerenfried)
    {
        if (!schlaeft())
        {
            return;
        }
        entityData.set(SCHLAEFT, false);
        wach = WACH_TICKS;
        laerm = 0;
        if (level() instanceof ServerLevel sl)
        {
            sl.playSound(null, blockPosition(), FremdeSounds.stimme(this, "ambient"), SoundSource.HOSTILE, 3f, 0.6f);
            sl.sendParticles(ParticleTypes.POOF, getX(), getY() + 1.5, getZ(), 30, 1.2, 1.0, 1.2, 0.02);
            ortPruefen();
        }
        if (stoerenfried != null && canAttack(stoerenfried) && (!bewohnt() || getLastHurtByMob() == stoerenfried))
        {
            setTarget(stoerenfried);
        }
    }

    /** Ein Spieler hat in der Naehe einen Block abgebaut. */
    public void laerm(final Player spieler)
    {
        if (!schlaeft())
        {
            return;
        }
        if (++laerm >= LAERM_SCHWELLE)
        {
            aufwachen(spieler);
        }
    }

    /** Abbau in der Naehe schlafender Grundhuenen weckt sie nach und nach (Kreativmodus ausgenommen). */
    public static void onBlockAbbau(final BlockEvent.BreakEvent event)
    {
        if (!(event.getLevel() instanceof ServerLevel level) || event.getPlayer().isCreative() || event.getPlayer().isSpectator())
        {
            return;
        }
        for (final Grundhuene g : level.getEntitiesOfClass(Grundhuene.class, new AABB(event.getPos()).inflate(LAERM_WEITE),
                g -> g.isAlive() && g.schlaeft() && g.distanceToSqr(event.getPos().getCenter()) <= LAERM_WEITE * LAERM_WEITE))
        {
            g.laerm(event.getPlayer());
        }
    }

    /** Feindlich nur, solange er wach ist, und nie an bewohnten Orten. Die Unruhe-Stufe spielt keine Rolle. */
    @Override
    public boolean feindlich()
    {
        return !schlaeft() && wach > 0 && !bewohnt();
    }

    @Override
    public void setTarget(final LivingEntity ziel)
    {
        super.setTarget(schlaeft() ? null : ziel);
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean getroffen = super.hurt(quelle, menge);
        if (getroffen && schlaeft())
        {
            aufwachen(quelle.getEntity() instanceof LivingEntity l ? l : null);
        }
        return getroffen;
    }

    @Override
    public SpawnGroupData finalizeSpawn(final ServerLevelAccessor level, final DifficultyInstance schwierigkeit, final MobSpawnType grund,
                                        final SpawnGroupData daten)
    {
        final SpawnGroupData d = super.finalizeSpawn(level, schwierigkeit, grund, daten);
        if (grund != MobSpawnType.SPAWN_EGG)
        {
            einschlafen();
        }
        else
        {
            wach = WACH_TICKS;
        }
        return d;
    }

    @Override
    protected void customServerAiStep()
    {
        if (schlaeft())
        {
            getNavigation().stop();
            if (laerm > 0 && tickCount % LAERM_ABKLINGEN == 0)
            {
                laerm--;
            }
            return;
        }
        super.customServerAiStep();
        if (wach > 0)
        {
            wach--;
        }
        if (wach == 0 && (getTarget() == null || !getTarget().isAlive()))
        {
            einschlafen();
        }
    }

    /** Fuer den Test: Restzeit, die er wach bleibt. */
    public void setzeWach(final int ticks)
    {
        wach = ticks;
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Schlaeft", schlaeft());
        tag.putInt("Laerm", laerm);
        tag.putInt("Wach", wach);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        entityData.set(SCHLAEFT, tag.getBoolean("Schlaeft"));
        laerm = tag.getInt("Laerm");
        wach = tag.getInt("Wach");
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return schlaeft() ? null : FremdeSounds.stimme(this, "ambient");
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.stimme(this, "hurt");
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.stimme(this, "death");
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new Bewegung<>(this, state -> {
            if (schlaeft())
            {
                return state.setAndContinue(SCHLAF);
            }
            return state.setAndContinue(state.isMoving() ? DefaultAnimations.WALK : DefaultAnimations.IDLE);
        }));
        controllers.add(Animationen.angriff(this, DefaultAnimations.ATTACK_SWING));
        controllers.add(Animationen.ausloeser(this, "werfen", WERFEN).triggerableAnim("stampfen", STAMPFEN));
    }

    /** Haelt ihn im Schlaf still. */
    private class SchlafGoal extends Goal
    {
        SchlafGoal()
        {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse()
        {
            return schlaeft();
        }

        @Override
        public void start()
        {
            getNavigation().stop();
        }
    }
}
