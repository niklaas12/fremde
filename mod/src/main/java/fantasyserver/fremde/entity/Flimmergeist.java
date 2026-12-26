package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

/**
 * Flimmergeist (Tiefe Fremde, neutral, Lichtgeister). Hitzeflimmern mit Willen.
 * <ul>
 *     <li>Trugbilder harmloser Wesen: Ist ein Spieler in der Naehe, laesst er hin und wieder Kaninchen oder Guerteltiere
 *     erscheinen. Sie verschwinden, sobald man sie trifft, und nach {@link #TRUGBILD_TICKS} Ticks von selbst. Keine Beute.</li>
 *     <li>Getroffen erzeugt er {@link #SPIEGEL_ANZAHL} Trugbilder von sich selbst und springt ein Stueck weg. Die Trugbilder
 *     zerplatzen beim ersten Treffer und geben nichts.</li>
 *     <li>Gereizt: Hitzestoss aus der Naehe, setzt kurz in Brand. Feuerfest.</li>
 *     <li>Drops: Flimmerstaub.</li>
 * </ul>
 */
public class Flimmergeist extends SchwebeWesen
{
    public static final String TRUGBILD_TAG = "fremde.trugbild";
    public static final int TRUGBILD_TICKS = 600;
    public static final int SPIEGEL_ANZAHL = 2;
    public static final int SPIEGEL_PAUSE = 200;
    public static final int HARMLOS_PAUSE = 900;
    public static final double HARMLOS_RADIUS = 16;
    public static final int HITZE_PAUSE = 40;
    private static final EntityDataAccessor<Boolean> TRUGBILD = SynchedEntityData.defineId(Flimmergeist.class, EntityDataSerializers.BOOLEAN);
    private static final List<EntityType<? extends Mob>> HARMLOS = List.of(EntityType.RABBIT, EntityType.ARMADILLO);

    private final List<UUID> trugbilder = new ArrayList<>();
    private int lebenszeit = -1;
    private int spiegelPause;
    private int harmlosPause = 200;
    private int hitzePause;

    public Flimmergeist(final EntityType<? extends Flimmergeist> type, final Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 18).add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.FLYING_SPEED, 0.45).add(Attributes.ATTACK_DAMAGE, 3).add(Attributes.FOLLOW_RANGE, 20);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(TRUGBILD, false);
    }

    /** Ein Trugbild: zerplatzt beim ersten Treffer, keine Beute, zaehlt fuer nichts. */
    public boolean trugbild()
    {
        return entityData.get(TRUGBILD);
    }

    private void alsTrugbild(final int ticks)
    {
        entityData.set(TRUGBILD, true);
        lebenszeit = ticks;
    }

    @Override
    public boolean wild()
    {
        return !trugbild();
    }

    @Override
    public boolean shouldBeSaved()
    {
        return !trugbild() && super.shouldBeSaved();
    }

    @Override
    protected boolean shouldDropLoot()
    {
        return !trugbild();
    }

    @Override
    public int getBaseExperienceReward()
    {
        return trugbild() ? 0 : super.getBaseExperienceReward();
    }

    @Override
    protected void registerGoals()
    {
        super.registerGoals();
        goalSelector.addGoal(2, new HitzeGoal());
    }

    @Override
    public boolean fireImmune()
    {
        return true;
    }

    @Override
    protected InteractionResult mobInteract(final Player spieler, final InteractionHand hand)
    {
        return InteractionResult.PASS;
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        if (isInvulnerableTo(quelle) || quelle.is(DamageTypeTags.IS_FIRE))
        {
            return false;
        }
        if (trugbild())
        {
            if (!level().isClientSide())
            {
                zerplatzen((ServerLevel) level(), this);
            }
            return false;
        }
        final boolean ok = super.hurt(quelle, menge);
        if (ok && isAlive() && !level().isClientSide() && quelle.getEntity() instanceof LivingEntity angreifer && spiegelPause <= 0)
        {
            spiegeln((ServerLevel) level(), angreifer);
        }
        return ok;
    }

    /**
     * Erzeugt Trugbilder von sich selbst, die den Angreifer ebenfalls angehen, und springt weg.
     *
     * @return Anzahl der Trugbilder
     */
    public int spiegeln(final ServerLevel level, final LivingEntity angreifer)
    {
        spiegelPause = SPIEGEL_PAUSE;
        int n = 0;
        for (int i = 0; i < SPIEGEL_ANZAHL; i++)
        {
            final Flimmergeist bild = FremdeEntities.FLIMMERGEIST.get().create(level);
            if (bild == null)
            {
                continue;
            }
            final double winkel = getRandom().nextDouble() * Math.PI * 2;
            bild.moveTo(getX() + Math.cos(winkel) * 2, getY() + 0.3, getZ() + Math.sin(winkel) * 2, getYRot(), 0);
            bild.alsTrugbild(TRUGBILD_TICKS / 3);
            bild.setTarget(angreifer);
            if (level.addFreshEntity(bild))
            {
                trugbilder.add(bild.getUUID());
                n++;
            }
        }
        level.sendParticles(ParticleTypes.WHITE_ASH, getX(), getY() + 0.8, getZ(), 30, 1.5, 0.8, 1.5, 0.02);
        level.playSound(null, blockPosition(), FremdeSounds.FLIMMERGEIST_TRUGBILD.get(), SoundSource.NEUTRAL, 1f, 1f);
        // wegspringen, damit man nicht weiss, welcher der echte ist
        for (int i = 0; i < 8; i++)
        {
            if (randomTeleport(getX() + (getRandom().nextDouble() - 0.5) * 10, getY() + getRandom().nextInt(3) - 1,
                    getZ() + (getRandom().nextDouble() - 0.5) * 10, false))
            {
                break;
            }
        }
        return n;
    }

    /**
     * Ein Trugbild eines harmlosen Wesens (Kaninchen oder Guerteltier) in der Naehe.
     */
    public Mob harmlosesTrugbild(final ServerLevel level)
    {
        final EntityType<? extends Mob> art = HARMLOS.get(getRandom().nextInt(HARMLOS.size()));
        final Mob bild = art.create(level);
        if (bild == null)
        {
            return null;
        }
        final double winkel = getRandom().nextDouble() * Math.PI * 2;
        final BlockPos boden = level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                BlockPos.containing(getX() + Math.cos(winkel) * 5, getY(), getZ() + Math.sin(winkel) * 5));
        bild.moveTo(boden.getX() + 0.5, boden.getY(), boden.getZ() + 0.5, getRandom().nextFloat() * 360, 0);
        bild.finalizeSpawn(level, level.getCurrentDifficultyAt(boden), MobSpawnType.EVENT, null);
        bild.addTag(TRUGBILD_TAG);
        if (!level.addFreshEntity(bild))
        {
            return null;
        }
        trugbilder.add(bild.getUUID());
        level.sendParticles(ParticleTypes.WHITE_ASH, bild.getX(), bild.getY() + 0.4, bild.getZ(), 15, 0.4, 0.4, 0.4, 0.01);
        return bild;
    }

    /** Laesst ein Trugbild (eigenes oder harmloses) verschwinden. */
    public static void zerplatzen(final ServerLevel level, final Entity bild)
    {
        level.sendParticles(ParticleTypes.WHITE_ASH, bild.getX(), bild.getY() + bild.getBbHeight() / 2, bild.getZ(), 25, 0.4, 0.4, 0.4, 0.02);
        level.sendParticles(ParticleTypes.SMOKE, bild.getX(), bild.getY() + bild.getBbHeight() / 2, bild.getZ(), 6, 0.2, 0.2, 0.2, 0.01);
        level.playSound(null, bild.blockPosition(), FremdeSounds.FLIMMERGEIST_ZERPLATZEN.get(), SoundSource.NEUTRAL, 0.8f, 1.2f);
        bild.discard();
    }

    public static boolean istTrugbild(final Entity e)
    {
        return e instanceof Flimmergeist f ? f.trugbild() : e.getTags().contains(TRUGBILD_TAG);
    }

    /** Harmlose Trugbilder zerplatzen beim ersten Treffer statt Schaden zu nehmen. */
    public static void onDamage(final LivingIncomingDamageEvent event)
    {
        final LivingEntity e = event.getEntity();
        if (!(e instanceof Flimmergeist) && e.getTags().contains(TRUGBILD_TAG))
        {
            event.setCanceled(true);
            if (e.level() instanceof ServerLevel level)
            {
                zerplatzen(level, e);
            }
        }
    }

    /** Trugbilder ueberdauern kein Entladen: Beim Laden aus dem Speicher verschwinden sie. */
    public static void onJoin(final EntityJoinLevelEvent event)
    {
        if (event.loadedFromDisk() && event.getEntity().getTags().contains(TRUGBILD_TAG))
        {
            event.setCanceled(true);
        }
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (level().isClientSide())
        {
            if (getRandom().nextInt(trugbild() ? 6 : 3) == 0)
            {
                level().addParticle(ParticleTypes.WHITE_ASH, getRandomX(0.6), getY() + getRandom().nextDouble() * 1.2, getRandomZ(0.6), 0, 0.02, 0);
            }
            return;
        }
        final ServerLevel level = (ServerLevel) level();
        if (trugbild())
        {
            if (--lebenszeit <= 0)
            {
                zerplatzen(level, this);
            }
            return;
        }
        if (spiegelPause > 0)
        {
            spiegelPause--;
        }
        if (hitzePause > 0)
        {
            hitzePause--;
        }
        if (tickCount % 20 == 0)
        {
            trugbilderPflegen(level);
        }
        if (--harmlosPause <= 0)
        {
            harmlosPause = HARMLOS_PAUSE + getRandom().nextInt(HARMLOS_PAUSE);
            final Player nah = level.getNearestPlayer(this, HARMLOS_RADIUS);
            if (nah != null && !nah.isSpectator() && getTarget() == null && trugbilder.isEmpty())
            {
                harmlosesTrugbild(level);
            }
        }
    }

    /** Raeumt Trugbilder ab, die verschwunden oder abgelaufen sind. */
    private void trugbilderPflegen(final ServerLevel level)
    {
        trugbilder.removeIf(id -> {
            final Entity e = level.getEntity(id);
            if (e == null || !e.isAlive())
            {
                return true;
            }
            if (e.tickCount > TRUGBILD_TICKS)
            {
                zerplatzen(level, e);
                return true;
            }
            return false;
        });
    }

    /** Anzahl der Trugbilder, die noch da sind (Test). */
    public int trugbildAnzahl()
    {
        return trugbilder.size();
    }

    @Override
    public void remove(final RemovalReason grund)
    {
        // Mit dem Geist vergehen seine harmlosen Trugbilder
        if (!level().isClientSide() && grund.shouldDestroy() && !trugbild())
        {
            for (final UUID id : trugbilder)
            {
                final Entity e = ((ServerLevel) level()).getEntity(id);
                if (e != null && e.isAlive())
                {
                    zerplatzen((ServerLevel) level(), e);
                }
            }
            trugbilder.clear();
        }
        super.remove(grund);
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putInt("SpiegelPause", spiegelPause);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        spiegelPause = tag.getInt("SpiegelPause");
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return trugbild() ? null : FremdeSounds.FLIMMERGEIST_RUF.get();
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.FLIMMERGEIST_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.FLIMMERGEIST_TOD.get();
    }

    /**
     * Gereizt: an das Ziel heran und aus der Naehe ein Hitzestoss (Schaden und kurz Brand). Trugbilder tun nur so.
     */
    private class HitzeGoal extends Goal
    {
        private int neu;

        HitzeGoal()
        {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse()
        {
            return getTarget() != null && getTarget().isAlive();
        }

        /** Die Flugsteuerung haelt ein Ziel nur einen Tick lang fest: Es muss jeden Tick neu gesetzt werden. */
        @Override
        public boolean requiresUpdateEveryTick()
        {
            return true;
        }

        @Override
        public void stop()
        {
            getNavigation().stop();
        }

        @Override
        public void tick()
        {
            final LivingEntity ziel = getTarget();
            if (ziel == null)
            {
                return;
            }
            getLookControl().setLookAt(ziel, 30f, 30f);
            if (!getSensing().hasLineOfSight(ziel))
            {
                // Hinter einer Wand: erst den Weg zum Ziel suchen, kein Hitzestoss durch Bloecke
                if (--neu <= 0)
                {
                    neu = 20;
                    getNavigation().moveTo(ziel, 1.1);
                }
                return;
            }
            neu = 0;
            getNavigation().stop();
            if (distanceTo(ziel) > 1.5)
            {
                final Vec3 p = ziel.position().add(0, 1, 0);
                getMoveControl().setWantedPosition(p.x, p.y, p.z, 1.1);
            }
            if (!trugbild() && hitzePause <= 0 && distanceTo(ziel) < 2.5)
            {
                hitzePause = HITZE_PAUSE;
                swing(InteractionHand.MAIN_HAND);
                if (doHurtTarget(ziel))
                {
                    ziel.igniteForSeconds(2);
                }
            }
        }
    }
}
