package fantasyserver.fremde.entity;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.List;

/**
 * Lotverderber (Aberration, neutral, Fehlformen, schwebt). Um ihn liegt eine Schwerefalte ({@link #RADIUS} Bloecke): Spieler
 * darin bekommen Langsamen Fall und werden sanft bis knapp ueber ihn angehoben. Beim Verlassen wirkt der Langsame Fall noch
 * {@link #NACHWIRKUNG} Ticks. Wer ihn trifft, loest die Umkehr aus: {@link #UMKEHR_TICKS} Ticks lang werden alle in der Falte
 * zu Boden gedrueckt, ohne Fallschaden (docs/fremde/08-aberrationen-und-jenseitige.md, Abschnitt 4). Das Anheben zaehlt nicht
 * als Fliegen, der Flugbann beachtet es nicht.
 */
public class Lotverderber extends SchwebeWesen
{
    public static final double RADIUS = 6;
    public static final int NACHWIRKUNG = 100;
    public static final int UMKEHR_TICKS = 60;
    /** So oft erneuert die Falte ihre Wirkung. Kuerzer als die Schwebe (10 Ticks), sonst sackte man zwischendurch ab. */
    private static final int FALTE_ALLE = 5;
    private static final RawAnimation UMKEHR = RawAnimation.begin().thenPlay("misc.umkehr");
    private int umkehr;

    public Lotverderber(final EntityType<? extends Lotverderber> type, final Level level)
    {
        super(type, level);
        xpReward = 18;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return net.minecraft.world.entity.PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 50)
                .add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.FLYING_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 6)
                .add(Attributes.FOLLOW_RANGE, 24);
    }

    public int umkehr()
    {
        return umkehr;
    }

    /** Spieler in der Falte (ohne Zuschauer, Kreative und wer an einem bewohnten Ort steht). */
    public List<Player> inDerFalte()
    {
        return level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(RADIUS),
                p -> !p.isSpectator() && !p.isCreative() && p.distanceToSqr(this) <= RADIUS * RADIUS && !Ziele.bewohnt(p));
    }

    /** Ein Tick der Schwerefalte. Oeffentlich fuer Tests. */
    public void falte()
    {
        for (final Player p : inDerFalte())
        {
            if (umkehr > 0)
            {
                final Vec3 v = p.getDeltaMovement();
                p.setDeltaMovement(v.x * 0.5, Math.min(v.y, -0.6), v.z * 0.5);
                p.resetFallDistance();
                p.removeEffect(MobEffects.LEVITATION);
                p.hurtMarked = true;
                continue;
            }
            p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, NACHWIRKUNG, 0, true, false), this);
            if (p.getY() < getY() + 1)
            {
                p.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 10, 0, true, false), this);
            }
        }
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        if (umkehr > 0 && --umkehr == 0)
        {
            // Nach der Umkehr landet niemand hart: Langsamer Fall fuer alle in der Falte
            inDerFalte().forEach(p -> p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, NACHWIRKUNG, 0, true, false), this));
        }
        // Die Umkehr drueckt jeden Tick, die Effekte muessen nicht jeden Tick neu zum Spieler
        if (umkehr > 0 || tickCount % FALTE_ALLE == 0)
        {
            falte();
        }
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean ok = super.hurt(quelle, menge);
        if (ok && quelle.getEntity() instanceof ServerPlayer && umkehr == 0)
        {
            umkehr = UMKEHR_TICKS;
            triggerAnim("ausloeser", "umkehr");
        }
        return ok;
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(Animationen.schweben(this));
        controllers.add(Animationen.ausloeser(this, "umkehr", UMKEHR));
    }
}
