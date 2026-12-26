package fantasyserver.fremde.entity;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.inhalt.GlutfeuerBlock;
import fantasyserver.fremde.zivil.Zivilisation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

/**
 * Glutwurm (Fremdfuerst des Sommers, Wuehlwuermer).
 * <ul>
 *     <li>Graebt sich (nur optisch, ohne Blockschaden) ein und ist unten schnell und unverwundbar, hoechstens {@link #TAUCHZEIT} Ticks.
 *     Seine Spur ist kurzlebiges Glutfeuer (nie dort, wo gebaut wurde).</li>
 *     <li>Unter dem Ziel haelt er {@link #VORWARNUNG} Ticks inne, der Boden bebt. Dann bricht er aus und schleudert alles hoch.</li>
 *     <li>Danach bleibt er mindestens {@link #OBEN_ZORN} Ticks oben: Das ist die Zeit, ihn zu treffen.</li>
 *     <li>Feuerfest, wasserempfindlich. Gefolge: Glutfalter.</li>
 * </ul>
 */
public class Glutwurm extends Fremdfuerst
{
    public static final int OBEN = 160;
    public static final int OBEN_ZORN = 110;
    public static final int TAUCHZEIT = 100;
    /** So lange taucht er sichtbar ab (misc.abtauchen, 0,9 s). */
    private static final int ABTAUCHEN = 18;
    public static final int VORWARNUNG = 15;
    public static final double AUSBRUCH_RADIUS = 3.5;
    public static final float AUSBRUCH_SCHADEN = 12f;
    private static final ResourceLocation TAUCHTEMPO = Fremde.id("glutwurm_tauchen");
    private static final EntityDataAccessor<Boolean> EINGEGRABEN = SynchedEntityData.defineId(Glutwurm.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation UNTEN = RawAnimation.begin().thenPlay("misc.abtauchen").thenLoop("misc.eingegraben");
    private static final RawAnimation AUFTAUCHEN = RawAnimation.begin().thenPlay("misc.auftauchen");
    private static final RawAnimation RUFEN = RawAnimation.begin().thenPlay("misc.rufen");

    private int oben = OBEN / 2;
    private int getaucht;
    private int vorwarnung;

    public Glutwurm(final EntityType<? extends Glutwurm> typ, final Level level)
    {
        super(typ, level, BossEvent.BossBarColor.YELLOW);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 320).add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.ATTACK_DAMAGE, 14).add(Attributes.ARMOR, 8).add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.FOLLOW_RANGE, 40).add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(EINGEGRABEN, false);
    }

    /** Wird nicht gespeichert: Nach dem Laden ist er oben. */
    public boolean eingegraben()
    {
        return entityData.get(EINGEGRABEN);
    }

    @Override
    protected EntityType<? extends Mob> gefolgeTyp()
    {
        return FremdeEntities.GLUTFALTER.get();
    }

    @Override
    protected int gefolgeJeRuf()
    {
        return 3;
    }

    @Override
    protected int gefolgeMax()
    {
        return 6;
    }

    @Override
    protected SoundEvent rufKlang()
    {
        return FremdeSounds.GLUTWURM_RUFEN.get();
    }

    // ---------------------------------------------------------------- Graben

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        if (eingegraben() && getTarget() == null && level() instanceof ServerLevel sl)
        {
            // Ziel verloren: kommt ohne Angriff wieder hoch
            hochkommen(sl);
        }
    }

    @Override
    protected void kampf(final ServerLevel level, final LivingEntity ziel)
    {
        if (!eingegraben())
        {
            if (--oben <= 0 && onGround() && !isInWater())
            {
                eingraben(level);
            }
            return;
        }
        if (vorwarnung > 0)
        {
            getNavigation().stop();
            setDeltaMovement(0, getDeltaMovement().y, 0);
            staub(level, 20, AUSBRUCH_RADIUS / 2);
            if (--vorwarnung == 0)
            {
                ausbrechen(level);
            }
            return;
        }
        getaucht++;
        if (getaucht <= ABTAUCHEN)
        {
            // Erst ganz hinab, dann los: Sonst glitte der sichtbare Leib schraeg davon
            getNavigation().stop();
            setDeltaMovement(0, getDeltaMovement().y, 0);
            return;
        }
        if (getaucht % 3 == 0)
        {
            staub(level, 8, 0.6);
            glutspur(level);
        }
        final double dx = ziel.getX() - getX();
        final double dz = ziel.getZ() - getZ();
        if (dx * dx + dz * dz < 2.25 || getaucht >= TAUCHZEIT)
        {
            vorwarnung = VORWARNUNG;
            level.playSound(null, blockPosition(), FremdeSounds.GLUTWURM_GRABEN.get(), SoundSource.HOSTILE, 2f, 0.7f);
        }
    }

    public void eingraben(final ServerLevel level)
    {
        getaucht = 0;
        vorwarnung = 0;
        entityData.set(EINGEGRABEN, true);
        staub(level, 60, 1.2);
        level.playSound(null, blockPosition(), FremdeSounds.GLUTWURM_GRABEN.get(), SoundSource.HOSTILE, 2f, 1f);
        final AttributeInstance tempo = getAttribute(Attributes.MOVEMENT_SPEED);
        if (tempo != null)
        {
            tempo.addOrUpdateTransientModifier(new AttributeModifier(TAUCHTEMPO, 0.8, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
    }

    private void hochkommen(final ServerLevel level)
    {
        entityData.set(EINGEGRABEN, false);
        oben = phase() >= 3 ? OBEN_ZORN : OBEN;
        vorwarnung = 0;
        final AttributeInstance tempo = getAttribute(Attributes.MOVEMENT_SPEED);
        if (tempo != null)
        {
            tempo.removeModifier(TAUCHTEMPO);
        }
        staub(level, 80, 1.5);
        triggerAnim("ausloeser", "auftauchen");
    }

    /** Bricht aus dem Boden und schleudert alles im Umkreis hoch. */
    public void ausbrechen(final ServerLevel level)
    {
        hochkommen(level);
        level.sendParticles(ParticleTypes.LAVA, getX(), getY() + 0.5, getZ(), 24, 1.2, 0.4, 1.2, 0);
        level.playSound(null, blockPosition(), FremdeSounds.GLUTWURM_AUSBRECHEN.get(), SoundSource.HOSTILE, 3f, 0.7f);
        for (final LivingEntity l : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(AUSBRUCH_RADIUS), this::treffbar))
        {
            if (l.hurt(damageSources().mobAttack(this), skaliert(AUSBRUCH_SCHADEN)))
            {
                l.setDeltaMovement(l.getDeltaMovement().x, 0.9, l.getDeltaMovement().z);
                l.hurtMarked = true;
            }
        }
    }

    private boolean treffbar(final LivingEntity l)
    {
        return l.isAlive() && !(l instanceof FremdWesen) && l.distanceToSqr(this) <= AUSBRUCH_RADIUS * AUSBRUCH_RADIUS && erreichbar(l)
                && !(l instanceof Player p && (p.isCreative() || p.isSpectator()));
    }

    /** Glutfeuer auf freiem Boden unter ihm. Ersetzt keine Pflanzen und brennt nie, wo gebaut wurde. */
    private void glutspur(final ServerLevel level)
    {
        final BlockPos p = blockPosition();
        if (level.getBlockState(p).isAir() && Zivilisation.grad(level, p) <= Glutfalter.ZIVIL_GRENZE)
        {
            GlutfeuerBlock.setze(level, p);
        }
    }

    private void staub(final ServerLevel level, final int menge, final double breite)
    {
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(blockPosition().below())), getX(), getY() + 0.2, getZ(),
                menge, breite, 0.2, breite, 0.15);
        level.sendParticles(ParticleTypes.FLAME, getX(), getY() + 0.2, getZ(), Math.max(1, menge / 6), breite, 0.1, breite, 0.02);
    }

    // ---------------------------------------------------------------- Eingegraben: unangreifbar und ohne Biss

    @Override
    public boolean isInvulnerableTo(final DamageSource quelle)
    {
        return eingegraben() && !quelle.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || super.isInvulnerableTo(quelle);
    }

    @Override
    public boolean isPickable()
    {
        return !eingegraben() && super.isPickable();
    }

    @Override
    public boolean isPushable()
    {
        return false;
    }

    @Override
    protected void doPush(final Entity anderes)
    {
        if (!eingegraben())
        {
            super.doPush(anderes);
        }
    }

    /** Unten holt er nicht zum Biss aus: Der Schlag ginge ins Leere und verbrauchte die Abklingzeit. */
    @Override
    public boolean isWithinMeleeAttackRange(final LivingEntity ziel)
    {
        return !eingegraben() && super.isWithinMeleeAttackRange(ziel);
    }

    @Override
    public boolean doHurtTarget(final Entity ziel)
    {
        if (eingegraben())
        {
            return false;
        }
        final boolean getroffen = super.doHurtTarget(ziel);
        if (getroffen)
        {
            ziel.igniteForSeconds(4);
        }
        return getroffen;
    }

    @Override
    public boolean fireImmune()
    {
        return true;
    }

    @Override
    public boolean isSensitiveToWater()
    {
        return true;
    }

    // ---------------------------------------------------------------- Klang und Bewegung

    @Override
    protected SoundEvent getAmbientSound()
    {
        return eingegraben() ? null : FremdeSounds.GLUTWURM_RUF.get();
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.GLUTWURM_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.GLUTWURM_TOD.get();
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new Bewegung<>(this, state -> {
            if (eingegraben())
            {
                return state.setAndContinue(UNTEN);
            }
            return state.setAndContinue(state.isMoving() ? DefaultAnimations.WALK : DefaultAnimations.IDLE);
        }));
        controllers.add(Animationen.angriff(this, DefaultAnimations.ATTACK_BITE));
        controllers.add(Animationen.ausloeser(this, "rufen", RUFEN).triggerableAnim("auftauchen", AUFTAUCHEN));
    }
}
