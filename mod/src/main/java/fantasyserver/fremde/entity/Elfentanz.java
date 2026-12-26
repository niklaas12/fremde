package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.kryptid.Reigen;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.constant.DefaultAnimations;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Elfentanz (Feenvolk, 2026-12-22). Ein Pilzring, in dem bei Vollmond sechs Elfen tanzen (Spawn: {@link fantasyserver.fremde.kryptid.Feenvolk}).
 * Wer naeher als {@link #RING} kommt, wird in den Reigen gezogen ({@link Reigen}). Jeder Spieler tanzt in einem Ring nur einmal; ist der
 * letzte Taenzer fort, vergeht der Ring. Ein Schlag eines Spielers zerreisst ihn und gibt alle Taenzer frei. Bei Tag vergeht er von selbst.
 * Alle Zahlen sind Startwerte (10-kryptiden.md, Abschnitt Feenvolk).
 */
public class Elfentanz extends NeutralesWesen implements Kryptid, Ereigniswesen
{
    /** Wer naeher an die Mitte kommt (waagerecht, in Bloecken), tanzt mit. */
    public static final double RING = 2.6;
    private final Set<UUID> getanzt = new HashSet<>();

    public Elfentanz(final EntityType<? extends Elfentanz> type, final Level level)
    {
        super(type, level);
        xpReward = 0;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return net.minecraft.world.entity.PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20)
                .add(Attributes.MOVEMENT_SPEED, 0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1);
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
    public boolean removeWhenFarAway(final double abstand)
    {
        return false;
    }

    @Override
    public boolean isPushable()
    {
        return false;
    }

    @Override
    protected void doPush(final net.minecraft.world.entity.Entity anderes)
    {
    }

    /** Hat dieser Spieler in diesem Ring schon getanzt? */
    public boolean hatGetanzt(final UUID spieler)
    {
        return getanzt.contains(spieler);
    }

    public void merke(final UUID spieler)
    {
        getanzt.add(spieler);
    }

    /** Die Elfen loesen sich in Lichtfunken auf. */
    public void vergehe()
    {
        if (level() instanceof ServerLevel sl)
        {
            sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 0.8, getZ(), 30, 1.8, 0.5, 1.8, 0.02);
            playSound(FremdeSounds.ELFENTANZ_TOD.get(), 1f, 0.8f);
        }
        discard();
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        // Leere und /kill
        if (quelle.is(DamageTypeTags.BYPASSES_INVULNERABILITY))
        {
            return super.hurt(quelle, menge);
        }
        if (!level().isClientSide() && quelle.getEntity() instanceof Player p && !Reigen.tanzt(p))
        {
            Reigen.zerreisse((ServerLevel) level(), this);
            return false;
        }
        return false;
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (!(level() instanceof ServerLevel sl))
        {
            return;
        }
        if (sl.isDay() && !Ereigniswesen.bleibt(this) && !Reigen.hatTaenzer(this))
        {
            vergehe();
            return;
        }
        if (tickCount % 20 == 0)
        {
            sl.sendParticles(ParticleTypes.NOTE, getX() + (random.nextDouble() - 0.5) * 4, getY() + 1.6, getZ() + (random.nextDouble() - 0.5) * 4,
                    1, 0, 0, 0, random.nextDouble());
        }
        for (final ServerPlayer p : sl.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(1, 1.5, 1), p -> !p.isSpectator() && !p.isCreative()))
        {
            final double dx = p.getX() - getX();
            final double dz = p.getZ() - getZ();
            if (dx * dx + dz * dz < RING * RING && !hatGetanzt(p.getUUID()) && !Reigen.tanzt(p))
            {
                Reigen.beginne(sl, this, p);
            }
        }
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new software.bernie.geckolib.animation.AnimationController<>(this, "reigen", 0, state -> state.setAndContinue(DefaultAnimations.IDLE)));
    }
}
