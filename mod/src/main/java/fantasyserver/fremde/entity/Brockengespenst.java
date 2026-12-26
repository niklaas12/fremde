package fantasyserver.fremde.entity;

import fantasyserver.fremde.bestiarium.BestiariumWissen;
import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.kryptid.Kryptiden;
import fantasyserver.fremde.kryptid.Vorzeichen;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.constant.DefaultAnimations;

/**
 * Brockengespenst (docs/fremde/10-kryptiden.md, Abschnitt 3.5): steht riesig im Nebel der Gipfel und ist nicht zu greifen. Wer ihm
 * nahe ist, hoert schwere Schritte hinter sich. Naeher als {@link #NAH} Bloecke loest es sich auf, ebenso wenn das Wetter aufklart oder
 * nach {@link #DAUER} Ticks. Startwerte.
 */
public class Brockengespenst extends NeutralesWesen implements Kryptid, Ereigniswesen
{
    public static final double NAH = 24.0;
    public static final double SCHRITT_WEITE = 96.0;
    public static final double SCHRITT_HINTER = 6.0;
    public static final int DAUER = 3600;

    public Brockengespenst(final EntityType<? extends Brockengespenst> type, final Level level)
    {
        super(type, level);
        xpReward = 0;
        noPhysics = true;
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return net.minecraft.world.entity.PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 100)
                .add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.ATTACK_DAMAGE, 1)
                .add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    protected void registerGoals()
    {
    }

    @Override
    public int spurForm()
    {
        return -1;
    }

    @Override
    public boolean isInvulnerableTo(final DamageSource quelle)
    {
        return !quelle.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    @Override
    public boolean isPushable()
    {
        return false;
    }

    @Override
    protected void doPush(final Entity e)
    {
    }

    /** Es steht nur da. */
    @Override
    public void travel(final Vec3 eingabe)
    {
    }

    /** Nach dem Laden begaenne {@link #DAUER} von vorn: Was nicht bleiben soll, wird nicht gespeichert. */
    @Override
    public boolean shouldBeSaved()
    {
        return Ereigniswesen.bleibt(this) && super.shouldBeSaved();
    }

    /** Loest sich im Nebel auf. */
    public void vergehe()
    {
        if (level() instanceof ServerLevel sl)
        {
            for (final ServerPlayer p : sl.players())
            {
                // force: auch jenseits von 32 Bloecken zu sehen
                sl.sendParticles(p, ParticleTypes.CLOUD, true, getX(), getY() + getBbHeight() / 2, getZ(), 80, 1.0, 2.4, 1.0, 0.02);
            }
        }
        discard();
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (!(level() instanceof ServerLevel sl) || isNoAi())
        {
            return;
        }
        if (tickCount % 10 == 0)
        {
            if (!Ereigniswesen.bleibt(this) && (tickCount > DAUER || !Vorzeichen.nebel(sl, blockPosition())))
            {
                vergehe();
                return;
            }
            final Player nah = sl.getNearestPlayer(this, SCHRITT_WEITE);
            if (nah != null)
            {
                final float gier = (float) Math.toDegrees(Math.atan2(getX() - nah.getX(), nah.getZ() - getZ()));
                setYRot(gier);
                yBodyRot = gier;
                yHeadRot = gier;
                if (nah.distanceToSqr(this) < NAH * NAH)
                {
                    if (nah instanceof ServerPlayer sp)
                    {
                        Kryptiden.erfahren(sp, this, BestiariumWissen.ERFORSCHT);
                    }
                    vergehe();
                    return;
                }
            }
        }
        // fuenf schwere Schritte, dann Stille
        if (tickCount % 24 == 0 && tickCount % 240 < 120)
        {
            for (final ServerPlayer p : sl.players())
            {
                if (!p.isSpectator() && p.distanceToSqr(this) <= SCHRITT_WEITE * SCHRITT_WEITE)
                {
                    schritt(p);
                }
            }
        }
    }

    /** Ein Schritt hinter dem Spieler, den nur er hoert. */
    private void schritt(final ServerPlayer p)
    {
        final Vec3 hinten = p.position().subtract(Vec3.directionFromRotation(0, p.getYRot()).scale(SCHRITT_HINTER));
        p.connection.send(new ClientboundSoundPacket(FremdeSounds.BROCKENGESPENST_SCHRITT, SoundSource.HOSTILE, hinten.x, hinten.y, hinten.z, 1f, 0.8f,
                random.nextLong()));
    }

    @Override
    public void registerControllers(final software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(DefaultAnimations.genericIdleController(this));
    }
}
