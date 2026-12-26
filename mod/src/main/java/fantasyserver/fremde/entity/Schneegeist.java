package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * Schneegeist (Tiefe Fremde, neutral, Lichtgeister). Eine schwebende Gestalt aus Schnee.
 * <ul>
 *     <li>Wer ihn stoert (trifft oder anruempelt), wird eingefroren wie im Pulverschnee: Solange der Stoerenfried
 *     hoechstens {@link #FROST_RADIUS} Bloecke entfernt ist, steigt dessen Frost. Ganz durchgefroren nimmt er alle
 *     {@link #FROST_TAKT} Ticks {@link #FROST_SCHADEN} Frostschaden. Lederruestung schuetzt wie im Pulverschnee.</li>
 *     <li>Selbst frostfest, Feuer schadet doppelt.</li>
 *     <li>Bei Neuschnee haeufiger (Spawn-Feld {@code niederschlag}).</li>
 *     <li>Drops: Frostessenz.</li>
 * </ul>
 */
public class Schneegeist extends SchwebeWesen
{
    public static final double FROST_RADIUS = 5.0;
    /** Frost pro Tick; Vanilla taut ausserhalb von Pulverschnee 2 pro Tick ab, netto also +2. */
    public static final int FROST_PRO_TICK = 4;
    public static final int FROST_TAKT = 40;
    public static final float FROST_SCHADEN = 2f;

    public Schneegeist(final EntityType<? extends Schneegeist> type, final Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 16).add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.FLYING_SPEED, 0.4).add(Attributes.FOLLOW_RANGE, 20);
    }

    @Override
    protected void registerGoals()
    {
        super.registerGoals();
        goalSelector.addGoal(2, new UmkreisenGoal());
    }

    @Override
    public boolean canFreeze()
    {
        return false;
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        if (quelle.is(net.minecraft.world.damagesource.DamageTypes.FREEZE))
        {
            return false;
        }
        return super.hurt(quelle, quelle.is(DamageTypeTags.IS_FIRE) ? menge * 2 : menge);
    }

    @Override
    public void push(final net.minecraft.world.entity.Entity anderes)
    {
        super.push(anderes);
        // Anrempeln stoert ihn ebenso
        if (!level().isClientSide() && anderes instanceof Player p && !p.isCreative() && !p.isSpectator() && getTarget() == null)
        {
            erzuernen(p);
        }
    }

    @Override
    protected InteractionResult mobInteract(final Player spieler, final InteractionHand hand)
    {
        return InteractionResult.PASS;
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (level().isClientSide())
        {
            if (getRandom().nextInt(4) == 0)
            {
                level().addParticle(ParticleTypes.SNOWFLAKE, getRandomX(0.5), getY() + getRandom().nextDouble() * 1.4, getRandomZ(0.5), 0, -0.02, 0);
            }
            return;
        }
        final LivingEntity ziel = getTarget();
        if (ziel != null && ziel.isAlive() && distanceTo(ziel) <= FROST_RADIUS && hasLineOfSight(ziel))
        {
            einfrieren((ServerLevel) level(), ziel);
        }
    }

    /**
     * Ein Tick Frost fuer das Ziel. Wer nicht frieren kann (Lederruestung, Kreativ), bleibt verschont.
     *
     * @return ob das Ziel Frost bekommen hat
     */
    public boolean einfrieren(final ServerLevel level, final LivingEntity ziel)
    {
        if (!ziel.canFreeze() || ziel instanceof Player p && (p.isCreative() || p.isSpectator()))
        {
            return false;
        }
        ziel.setTicksFrozen(Math.min(ziel.getTicksRequiredToFreeze() + 60, ziel.getTicksFrozen() + FROST_PRO_TICK));
        if (tickCount % 5 == 0)
        {
            level.sendParticles(ParticleTypes.SNOWFLAKE, ziel.getX(), ziel.getY() + 1, ziel.getZ(), 3, 0.3, 0.5, 0.3, 0.01);
        }
        if (ziel.isFullyFrozen() && tickCount % FROST_TAKT == 0)
        {
            ziel.hurt(damageSources().freeze(), FROST_SCHADEN);
            level.playSound(null, ziel.blockPosition(), FremdeSounds.SCHNEEGEIST_FROST.get(), SoundSource.HOSTILE, 0.8f, 1f);
        }
        return true;
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return FremdeSounds.SCHNEEGEIST_RUF.get();
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.SCHNEEGEIST_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.SCHNEEGEIST_TOD.get();
    }

    /**
     * Gereizt: in 3 Bloecken Abstand um das Ziel schweben, damit der Frost wirkt.
     */
    private class UmkreisenGoal extends Goal
    {
        private int richtung = 1;
        private int wendeSperre;
        private int neu;

        UmkreisenGoal()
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
        public void start()
        {
            richtung = getRandom().nextBoolean() ? 1 : -1;
            neu = 0;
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
                // Hinter einer Wand: erst den Weg zum Ziel suchen
                if (--neu <= 0)
                {
                    neu = 20;
                    getNavigation().moveTo(ziel, 1.2);
                }
                return;
            }
            neu = 0;
            getNavigation().stop();
            if (wendeSperre > 0)
            {
                wendeSperre--;
            }
            else if (horizontalCollision)
            {
                richtung = -richtung;
                wendeSperre = 20;
            }
            // Immer ein Stueck voraus auf dem Kreis um das Ziel
            final double winkel = Math.atan2(getZ() - ziel.getZ(), getX() - ziel.getX()) + richtung * 0.4;
            final Vec3 p = ziel.position().add(Math.cos(winkel) * 3, 1.2, Math.sin(winkel) * 3);
            getMoveControl().setWantedPosition(p.x, p.y, p.z, 1.2);
        }
    }
}
