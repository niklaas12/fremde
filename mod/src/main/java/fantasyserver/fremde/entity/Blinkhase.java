package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

/**
 * Blinkhase (Splitterland, friedlich, Versetzte Tiere): Bei Gefahr ist er ein paar Bloecke weiter, ohne den Weg dazwischen zu nehmen, auch auf
 * der naechsten Insel. An der alten Stelle steht noch kurz sein Nachbild. Faellt er von der Insel, blinkt er zurueck.
 */
public class Blinkhase extends NeutralesWesen
{
    public static final int PAUSE = 50;
    /** So lange (Ticks) steht das Nachbild. */
    public static final int NACHBILD_DAUER = 16;
    /** Nach so vielen Ticks der Animation (0,5 s) ist er fort. */
    private static final int FORT = 5;
    private static final double RENNER = 8;
    private static final double NAH = 3.5;
    private static final double JAEGER = 4.5;
    private static final RawAnimation BLINKT = RawAnimation.begin().thenPlay("misc.blinken");
    private static final EntityDataAccessor<Vector3f> NACHBILD = SynchedEntityData.defineId(Blinkhase.class, EntityDataSerializers.VECTOR3);

    private int pause;
    private int blinkt;
    private int uebersieht;
    private Vec3 vor = Vec3.ZERO;
    private Vec3 halt;
    /** Nur auf dem Client. */
    private int nachbildZeit;

    public Blinkhase(final EntityType<? extends Blinkhase> type, final Level level)
    {
        super(type, level);
        xpReward = 2;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 7).add(Attributes.MOVEMENT_SPEED, 0.32).add(Attributes.FOLLOW_RANGE, 16)
                .add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.SAFE_FALL_DISTANCE, 6);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(NACHBILD, new Vector3f());
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    public boolean blinkt()
    {
        return blinkt > 0;
    }

    @Override
    public boolean isImmobile()
    {
        return super.isImmobile() || blinkt > 0;
    }

    /** Springt gleich fort von dieser Stelle. @return ob er es kann */
    public boolean erschrickt(final Vec3 wovor)
    {
        if (pause > 0 || blinkt > 0 || level().isClientSide())
        {
            return false;
        }
        Lebensweise.wecke(this);
        vor = wovor;
        pause = PAUSE;
        blinkt = FORT;
        getNavigation().stop();
        triggerAnim("ausloeser", "blinken");
        return true;
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean getroffen = super.hurt(quelle, menge);
        if (getroffen && isAlive())
        {
            final Vec3 wo = quelle.getSourcePosition();
            erschrickt(wo == null ? position() : wo);
        }
        return getroffen;
    }

    private Vec3 gefahr()
    {
        for (final Player p : level().players())
        {
            final double weit = p.isShiftKeyDown() ? 0 : p.isSprinting() ? RENNER : NAH;
            if (!p.isCreative() && !p.isSpectator() && p.distanceToSqr(this) < weit * weit && hasLineOfSight(p))
            {
                return p.position();
            }
        }
        if (uebersieht > 0)
        {
            return null;
        }
        final PathfinderMob jaeger = level().getEntitiesOfClass(PathfinderMob.class, getBoundingBox().inflate(JAEGER), j -> j != this && Beziehungen.jagt(j, this))
                .stream().findFirst().orElse(null);
        if (jaeger == null)
        {
            return null;
        }
        // Die Haelfte der Jagden bemerkt er zu spaet, sonst wuerden die Rudel nie satt
        uebersieht = 200;
        return random.nextBoolean() ? jaeger.position() : null;
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (!(level() instanceof ServerLevel sl) || isNoAi() || !isAlive())
        {
            return;
        }
        pause = Math.max(0, pause - 1);
        uebersieht = Math.max(0, uebersieht - 1);
        if (blinkt > 0)
        {
            if (--blinkt == 0)
            {
                springe(sl);
            }
            return;
        }
        if (onGround())
        {
            halt = position();
        }
        else if (halt != null && fallDistance > 5 && pause == 0)
        {
            // Die Insel ist weg: zurueck auf festen Boden
            pause = PAUSE;
            blinke(sl, halt);
            return;
        }
        final Vec3 wovor = pause == 0 && tickCount % 4 == 0 ? gefahr() : null;
        if (wovor != null)
        {
            erschrickt(wovor);
        }
    }

    private void springe(final ServerLevel sl)
    {
        Vec3 ziel = random.nextInt(4) == 0 ? null : Wirrhirsch.platz(sl, this, 4, 8, vor);
        if (ziel == null)
        {
            // Auch ueber die Leere hinweg auf die naechste Insel
            ziel = Wirrhirsch.platz(sl, this, 8, 15, vor);
        }
        if (ziel != null)
        {
            blinke(sl, ziel);
        }
    }

    private void blinke(final ServerLevel sl, final Vec3 ziel)
    {
        entityData.set(NACHBILD, position().toVector3f());
        Endsprung.versetze(sl, this, ziel, FremdeSounds.stimme(this, "blinken"), 1f);
        halt = ziel;
    }

    // ---------------------------------------------------------------- Nachbild (Client)

    @Override
    public void onSyncedDataUpdated(final EntityDataAccessor<?> feld)
    {
        super.onSyncedDataUpdated(feld);
        if (NACHBILD.equals(feld) && level().isClientSide() && tickCount > 5)
        {
            nachbildZeit = NACHBILD_DAUER;
        }
    }

    @Override
    public void tick()
    {
        super.tick();
        nachbildZeit = Math.max(0, nachbildZeit - 1);
    }

    /** 1 bis 0, 0 = kein Nachbild. */
    public float nachbild(final float teil)
    {
        return Math.max(0, nachbildZeit - teil) / NACHBILD_DAUER;
    }

    public Vec3 nachbildOrt()
    {
        return new Vec3(entityData.get(NACHBILD));
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putInt("BlinkPause", pause);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        pause = tag.getInt("BlinkPause");
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new Bewegung<>(this, state -> state.setAndContinue(state.isMoving() ? DefaultAnimations.WALK : DefaultAnimations.IDLE)));
        controllers.add(Animationen.ausloeser(this, "blinken", BLINKT));
    }
}
