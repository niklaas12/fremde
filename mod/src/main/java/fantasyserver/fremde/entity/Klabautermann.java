package fantasyserver.fremde.entity;

import fantasyserver.fremde.bestiarium.Bestiarium;
import fantasyserver.fremde.bestiarium.BestiariumWissen;
import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.kryptid.Kryptiden;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

/**
 * Klabautermann (Feenvolk, 2026-12-22). Faehrt unsichtbar in Booten auf dem Meer mit ({@link fantasyserver.fremde.kryptid.Feenvolk#anheuern}).
 * Solange er an Bord ist, gleitet das Boot schneller. Zieht ein Gewitter auf oder lauert ein feindliches Wesen im Wasser, klopft er
 * an die Planken und ist dabei kurz zu sehen. Wer ihn in diesem Moment ansieht, bekommt Pech, und er geht von Bord.
 * Alle Zahlen sind Startwerte (10-kryptiden.md, Abschnitt Feenvolk).
 */
public class Klabautermann extends NeutralesWesen implements Kryptid, Ereigniswesen
{
    /** Schub je Tick, solange das Boot faehrt und langsamer ist als {@link #HOECHSTTEMPO}. */
    public static final double SCHUB = 1.04;
    public static final double HOECHSTTEMPO = 0.5;
    public static final int SICHTBAR_TICKS = 40;
    public static final int KLOPF_PAUSE = 1200;
    public static final int STURM_VORAUS = 2400;
    public static final double UNGETUEM_WEITE = 24.0;
    public static final double BLICK_WEITE = 16.0;
    public static final int PECH_TICKS = 6000;
    /** Sein Platz am Bug: Bloecke vor der Bootsmitte. */
    public static final double BUG = 0.7;
    private static final RawAnimation SITZEN = RawAnimation.begin().thenLoop("misc.sitzen");
    private static final RawAnimation KLOPFEN = RawAnimation.begin().thenPlay("misc.klopfen");
    private int sichtbar;
    private int klopfPause;

    public Klabautermann(final EntityType<? extends Klabautermann> type, final Level level)
    {
        super(type, level);
        xpReward = 0;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return net.minecraft.world.entity.PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 10)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.FOLLOW_RANGE, 16);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8f));
    }

    @Override
    public int spurForm()
    {
        return -1;
    }

    public int sichtbar()
    {
        return sichtbar;
    }

    /**
     * Schiebt das Boot an, wenn ein Spieler es lenkt und es schon faehrt.
     *
     * @return ob geschoben wurde
     */
    public boolean schiebe(final Boat boot)
    {
        final Vec3 v = boot.getDeltaMovement();
        final double tempo = v.horizontalDistance();
        if (!(boot.getControllingPassenger() instanceof Player) || tempo < 0.05 || tempo >= HOECHSTTEMPO
                || !boot.level().getFluidState(boot.blockPosition()).isSource() && !boot.level().getFluidState(boot.blockPosition().below()).isSource())
        {
            return false;
        }
        final double f = Math.min(SCHUB, HOECHSTTEMPO / tempo);
        boot.setDeltaMovement(v.x * f, v.y, v.z * f);
        return true;
    }

    /** Zieht ein Gewitter auf, oder lauert ein feindliches Wesen im Wasser? */
    public boolean gefahr(final ServerLevel level)
    {
        if (level.getGameRules().getBoolean(GameRules.RULE_WEATHER_CYCLE) && level.getLevelData() instanceof ServerLevelData d && gewitterNaht(d))
        {
            return true;
        }
        return !level.getEntitiesOfClass(Mob.class, getBoundingBox().inflate(UNGETUEM_WEITE), m -> m instanceof Enemy && m.isInWater() && m.isAlive()).isEmpty();
    }

    /**
     * Beginnt binnen {@link #STURM_VORAUS} Ticks ein Gewitter? Vanilla zaehlt Regen und Donner getrennt, und die Zeit laeuft bis zum
     * naechsten Wechsel, also auch bis zum Ende. Ein Gewitter ist es erst, wenn beides zugleich an ist.
     */
    public static boolean gewitterNaht(final ServerLevelData d)
    {
        final int donner = d.getThunderTime();
        final int regen = d.getRainTime();
        // 0 heisst: Vanilla wuerfelt die Zeit erst im naechsten Tick
        if (d.getClearWeatherTime() > 0 || donner <= 0 || regen <= 0)
        {
            return false;
        }
        final int beginn = Math.max(d.isThundering() ? 0 : donner, d.isRaining() ? 0 : regen);
        final int schluss = Math.min(d.isThundering() ? donner : Integer.MAX_VALUE, d.isRaining() ? regen : Integer.MAX_VALUE);
        return beginn > 0 && beginn < STURM_VORAUS && beginn < schluss;
    }

    /** Klopft an die Planken und zeigt sich fuer {@link #SICHTBAR_TICKS}. */
    public void klopfe()
    {
        sichtbar = SICHTBAR_TICKS;
        klopfPause = KLOPF_PAUSE;
        setInvisible(false);
        playSound(FremdeSounds.KLABAUTERMANN_KLOPFEN.get(), 1.2f, 1f);
        triggerAnim("ausloeser", "klopfen");
        for (final Entity e : getVehicle() != null ? getVehicle().getPassengers() : java.util.List.<Entity>of())
        {
            if (e instanceof ServerPlayer sp)
            {
                sp.displayClientMessage(Component.translatable("klabautermann.fremde.klopft"), true);
            }
        }
    }

    /** Jemand hat ihn beim Klopfen angesehen: Pech fuer ihn, und der Klabautermann geht von Bord. */
    public void gesehen(final ServerPlayer spieler)
    {
        spieler.addEffect(new MobEffectInstance(MobEffects.UNLUCK, PECH_TICKS));
        spieler.displayClientMessage(Component.translatable("klabautermann.fremde.pech"), true);
        Kryptiden.erfahren(spieler, this, BestiariumWissen.BEOBACHTET);
        vergehe();
    }

    public void vergehe()
    {
        if (level() instanceof ServerLevel sl)
        {
            sl.sendParticles(ParticleTypes.SPLASH, getX(), getY() + 0.4, getZ(), 20, 0.3, 0.3, 0.3, 0.05);
            playSound(FremdeSounds.KLABAUTERMANN_TOD.get(), 0.8f, 1f);
        }
        discard();
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        if (!level().isClientSide() && quelle.getEntity() instanceof Player)
        {
            vergehe();
            return false;
        }
        return super.hurt(quelle, menge);
    }

    /** Ein Boot bewegt der Client, der es lenkt. Auf dem Server steht seine Geschwindigkeit immer auf 0. */
    @Override
    public void rideTick()
    {
        super.rideTick();
        if (getVehicle() instanceof Boat boot && boot.isControlledByLocalInstance())
        {
            schiebe(boot);
        }
    }

    /**
     * Er hockt vorn am Bug statt auf dem hinteren Platz (0,6 hinter der Mitte): Wer rudert, kann sich nur um 105 Grad umdrehen und saehe
     * ihn hinter sich nie.
     */
    @Override
    public Vec3 getVehicleAttachmentPoint(final Entity traeger)
    {
        final Vec3 v = super.getVehicleAttachmentPoint(traeger);
        return traeger instanceof Boat boot
                ? v.subtract(Vec3.directionFromRotation(0, boot.getYRot()).scale(BUG + (boot.getPassengers().size() > 1 ? 0.6 : 0))) : v;
    }

    /** Blick und Schlag gehen sonst durch Mitfahrer im selben Boot hindurch. Unsichtbar soll er nicht im Weg sein. */
    @Override
    public boolean canRiderInteract()
    {
        return !isInvisible();
    }

    /** Am Bug ragt er ins Ufer, wenn das Boot anlegt. */
    @Override
    public boolean isInWall()
    {
        return !isPassenger() && super.isInWall();
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (!(level() instanceof ServerLevel sl))
        {
            return;
        }
        if (!(getVehicle() instanceof Boat boot))
        {
            setInvisible(false);
            if (tickCount > 40 && !Ereigniswesen.bleibt(this))
            {
                vergehe();
            }
            return;
        }
        // Steigt der Spieler aus, geht auch er
        if (!boot.hasPassenger(e -> e instanceof Player) && !Ereigniswesen.bleibt(this))
        {
            vergehe();
            return;
        }
        if (klopfPause > 0)
        {
            klopfPause--;
        }
        if (sichtbar > 0)
        {
            sichtbar--;
            if (tickCount % 5 == 0)
            {
                for (final ServerPlayer sp : sl.players())
                {
                    if (!sp.isSpectator() && sp.distanceToSqr(this) < BLICK_WEITE * BLICK_WEITE && Bestiarium.angeschaut(sp, BLICK_WEITE) == this)
                    {
                        gesehen(sp);
                        return;
                    }
                }
            }
        }
        else if (klopfPause <= 0 && tickCount % 20 == 0 && gefahr(sl))
        {
            klopfe();
        }
        setInvisible(sichtbar <= 0);
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new Bewegung<>(this, state -> {
            if (isPassenger())
            {
                return state.setAndContinue(SITZEN);
            }
            return state.setAndContinue(state.isMoving() ? DefaultAnimations.WALK : DefaultAnimations.IDLE);
        }));
        controllers.add(Animationen.ausloeser(this, "klopfen", KLOPFEN));
    }
}
