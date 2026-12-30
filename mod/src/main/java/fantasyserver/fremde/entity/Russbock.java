package fantasyserver.fremde.entity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathType;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

import java.util.List;

/**
 * Russbock (Vorhoelle, passiv, Herde, Gefallene Tiere). Ein Moosbock, der im Nether geblieben ist.
 * <ul>
 *     <li>Weicht vor Spielern zurueck, wer schleicht, kommt nah heran.</li>
 *     <li>Erschrickt er (Schlag, Jaeger, jemand rennt auf ihn zu), schuettelt er sich: {@link Russwolke}. Die Herde stiebt darin
 *     auseinander, danach dauert es {@link #PAUSE} Ticks bis zur naechsten Wolke.</li>
 *     <li>Weidet, ruht und haelt zusammen: {@link Lebensweise}.</li>
 * </ul>
 */
public class Russbock extends NeutralesWesen
{
    public static final int PAUSE = 400;
    /** So lange schuettelt er sich, nach {@link #STAUBT} Ticks steht die Wolke. */
    private static final int SCHUETTELN = 18;
    private static final int STAUBT = 8;
    private static final int FLUCHT = 100;
    private static final double HERDE = 16;
    private static final double RENNER = 6;
    private static final double JAEGER = 5;
    private static final RawAnimation SCHUETTELT = RawAnimation.begin().thenPlay("misc.schuetteln");

    private int pause;
    private int schuettelt;
    private int flucht;
    private int uebersieht;
    private boolean galopp;

    public Russbock(final EntityType<? extends Russbock> type, final Level level)
    {
        super(type, level);
        setPathfindingMalus(PathType.DANGER_FIRE, 0);
        setPathfindingMalus(PathType.DAMAGE_FIRE, 0);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 16).add(Attributes.MOVEMENT_SPEED, 0.23);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new StiebtDavon());
        goalSelector.addGoal(3, new AvoidEntityGoal<>(this, Player.class, 8f, 1.0, 1.3, p -> !p.isShiftKeyDown()));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.9));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8f));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override
    public boolean fireImmune()
    {
        return true;
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean getroffen = super.hurt(quelle, menge);
        if (getroffen && isAlive() && quelle.getEntity() instanceof LivingEntity)
        {
            erschrickt();
        }
        return getroffen;
    }

    /** Schuettelt den Russ ab, wenn die Herde es nicht eben erst getan hat, und die ganze Herde laeuft davon. */
    public void erschrickt()
    {
        if (level().isClientSide())
        {
            return;
        }
        final List<Russbock> herde = level().getEntitiesOfClass(Russbock.class, getBoundingBox().inflate(HERDE, 8, HERDE), Russbock::isAlive);
        if (pause <= 0)
        {
            schuettelt = SCHUETTELN;
            getNavigation().stop();
            triggerAnim("ausloeser", "schuetteln");
            herde.forEach(r -> r.pause = PAUSE);
            pause = PAUSE;
        }
        herde.forEach(r -> r.flucht = FLUCHT);
        flucht = FLUCHT;
    }

    /** Nicht in customServerAiStep: Das ruht, solange er sich schuettelt ({@link #isImmobile}). */
    @Override
    public void aiStep()
    {
        super.aiStep();
        if (level().isClientSide() || isNoAi() || !isAlive())
        {
            return;
        }
        pause = Math.max(0, pause - 1);
        flucht = Math.max(0, flucht - 1);
        uebersieht = Math.max(0, uebersieht - 1);
        if (schuettelt > 0 && --schuettelt == SCHUETTELN - STAUBT && level() instanceof ServerLevel sl)
        {
            Russwolke.entsteht(sl, position());
        }
        if (pause == 0 && (tickCount + getId()) % 10 == 0 && inGefahr())
        {
            erschrickt();
        }
    }

    private boolean inGefahr()
    {
        if (level().players().stream().anyMatch(p -> p.isSprinting() && !p.isCreative() && !p.isSpectator() && p.distanceToSqr(this) < RENNER * RENNER && hasLineOfSight(p)))
        {
            return true;
        }
        if (uebersieht > 0 || level().getEntitiesOfClass(PathfinderMob.class, getBoundingBox().inflate(JAEGER), j -> j != this && Beziehungen.jagt(j, this)).isEmpty())
        {
            return false;
        }
        // Die Haelfte der Jagden bemerkt er zu spaet, sonst wuerden die Rudel nie satt
        uebersieht = 200;
        return getRandom().nextBoolean();
    }

    /** Fuer Tests. */
    public boolean schuettelt()
    {
        return schuettelt > 0;
    }

    @Override
    public boolean isImmobile()
    {
        return super.isImmobile() || schuettelt > 0;
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new Bewegung<>(this, state -> {
            if (!state.isMoving())
            {
                galopp = false;
                return state.setAndContinue(DefaultAnimations.IDLE);
            }
            final float schnell = walkAnimation.speed();
            galopp = schnell > (galopp ? 0.55f : 0.75f);
            return state.setAndContinue(galopp ? DefaultAnimations.RUN : DefaultAnimations.WALK);
        }));
        controllers.add(Animationen.ausloeser(this, "schuetteln", SCHUETTELT));
    }

    /** Laeuft kopflos durch den Russ davon. */
    private final class StiebtDavon extends PanicGoal
    {
        StiebtDavon()
        {
            super(Russbock.this, 1.7);
        }

        @Override
        protected boolean shouldPanic()
        {
            return flucht > 0 && schuettelt == 0;
        }
    }
}
