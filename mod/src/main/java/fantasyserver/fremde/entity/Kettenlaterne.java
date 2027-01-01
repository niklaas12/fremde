package fantasyserver.fremde.entity;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

/**
 * Kettenlaterne (Tiefe Glut, feindlich, Hoellenwerk): ein schwebender Kaefig mit einer Seele darin.
 * <ul>
 *     <li>Holt {@link #AUSHOLEN} Ticks aus und wirft ihre Ketten {@link #WEIT} Bloecke weit. Ohne Sichtlinie finden sie kein Ziel.</li>
 *     <li>Wer daran haengt, wird langsam herangezogen. Ein Treffer auf den Kaefig sprengt die Kette, ebenso eine Ecke dazwischen.</li>
 *     <li>Zerbricht der Kaefig, dankt die Seele dem, der sie befreit hat.</li>
 * </ul>
 */
public class Kettenlaterne extends Hoellenwerk
{
    public static final double WEIT = 14;
    /** Wurf der Animation attack.kette bei 0,7 s. */
    public static final int AUSHOLEN = 14;
    public static final int HAELT = 120;
    public static final int PAUSE = 100;
    public static final int TAUMELT = 40;
    /** So nah zieht sie, dann verbrennt die Seele, was sie erreicht. */
    public static final double NAH = 2.6;
    public static final float DANK = 6;
    private static final int VERDECKT = 12;
    private static final DustParticleOptions EISEN = new DustParticleOptions(new Vector3f(0.36f, 0.39f, 0.44f), 0.9f);
    private static final RawAnimation KETTE = RawAnimation.begin().thenPlay("attack.kette");
    private static final EntityDataAccessor<Integer> GEFANGEN = SynchedEntityData.defineId(Kettenlaterne.class, EntityDataSerializers.INT);

    private LivingEntity gefangen;
    private int holtAus;
    private int haelt;
    private int verdeckt;
    private int taumelt;
    private int pause = 30;

    public Kettenlaterne(final EntityType<? extends Kettenlaterne> type, final Level level)
    {
        super(type, level);
        xpReward = 12;
        moveControl = new Vogelflug.Flattern(this);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 32).add(Attributes.ARMOR, 6).add(Attributes.ATTACK_DAMAGE, 5)
                .add(Attributes.MOVEMENT_SPEED, 0.25).add(Attributes.FLYING_SPEED, 0.4).add(Attributes.KNOCKBACK_RESISTANCE, 0.4).add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(GEFANGEN, 0);
    }

    @Override
    protected void registerGoals()
    {
        super.registerGoals();
        goalSelector.addGoal(3, new Umkreisen());
        goalSelector.addGoal(6, new Vogelflug.Umherflattern(this, 60));
    }

    @Override
    protected PathNavigation createNavigation(final Level level)
    {
        final FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        nav.setCanPassDoors(true);
        return nav;
    }

    @Override
    public boolean causeFallDamage(final float distanz, final float faktor, final DamageSource quelle)
    {
        return false;
    }

    @Override
    protected void checkFallDamage(final double y, final boolean amBoden, final BlockState zustand, final BlockPos pos)
    {
    }

    // ---------------------------------------------------------------- Ketten

    public LivingEntity gefangen()
    {
        return gefangen;
    }

    public boolean taumelt()
    {
        return taumelt > 0;
    }

    @Override
    public boolean isImmobile()
    {
        return super.isImmobile() || holtAus > 0 || taumelt > 0;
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
        if (taumelt > 0)
        {
            taumelt--;
            return;
        }
        if (gefangen != null)
        {
            ziehe(sl);
            return;
        }
        final LivingEntity ziel = getTarget();
        if (holtAus > 0)
        {
            if (ziel != null)
            {
                schaue(ziel.position(), 20);
            }
            if (--holtAus == 0)
            {
                wirf(sl, ziel);
            }
        }
        else if (ziel != null && pause == 0 && distanceTo(ziel) < WEIT && hasLineOfSight(ziel))
        {
            holeAus();
        }
    }

    public void holeAus()
    {
        holtAus = AUSHOLEN;
        pause = PAUSE;
        getNavigation().stop();
        triggerAnim("ausloeser", "kette");
        laut("ambient", 1.5f, 1.2f);
    }

    private void wirf(final ServerLevel sl, final LivingEntity ziel)
    {
        laut("kette", 1.4f, 0.7f);
        if (ziel == null || !ziel.isAlive() || distanceTo(ziel) > WEIT || !hasLineOfSight(ziel) || !canAttack(ziel))
        {
            return;
        }
        gefangen = ziel;
        haelt = HAELT;
        verdeckt = 0;
        entityData.set(GEFANGEN, ziel.getId());
        ziel.hurt(damageSources().mobAttack(this), 2);
    }

    private void ziehe(final ServerLevel sl)
    {
        verdeckt = hasLineOfSight(gefangen) ? 0 : verdeckt + 1;
        if (--haelt <= 0 || !gefangen.isAlive() || gefangen.level() != level() || distanceTo(gefangen) > WEIT + 6 || verdeckt > VERDECKT || !canAttack(gefangen))
        {
            reisse(sl, 0);
            return;
        }
        schaue(gefangen.position(), 20);
        final Vec3 von = position().add(0, 0.6, 0);
        final Vec3 bis = gefangen.position().add(0, gefangen.getBbHeight() * 0.55, 0);
        final Vec3 her = von.subtract(bis);
        final int glieder = Math.max(2, (int) (her.length() * 2.5));
        if (haelt % 2 == 0)
        {
            for (int i = 1; i < glieder; i++)
            {
                final Vec3 p = bis.add(her.scale(i / (double) glieder));
                sl.sendParticles(i % 5 == 0 ? ParticleTypes.SOUL_FIRE_FLAME : EISEN, p.x, p.y, p.z, 1, 0, 0, 0, 0);
            }
        }
        if (her.length() > NAH && haelt % 4 == 0)
        {
            // Spieler bewegen sich selbst: Ein Ruck alle vier Ticks, gegen den man anlaufen kann, statt eines Zugs in jedem Tick
            final Vec3 zug = her.normalize().scale(0.3);
            gefangen.setDeltaMovement(gefangen.getDeltaMovement().multiply(0.3, 0.6, 0.3).add(zug.x, Math.max(0.04, zug.y * 0.8), zug.z));
            gefangen.fallDistance = 0;
            gefangen.hurtMarked = true;
        }
        if (haelt % 20 == 0)
        {
            gefangen.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 1), this);
            if (her.length() <= NAH + 0.8)
            {
                doHurtTarget(gefangen);
            }
        }
    }

    private void reisse(final ServerLevel sl, final int taumel)
    {
        laut("reissen", 1.2f, 1.1f);
        final Vec3 p = gefangen.position().add(0, 1, 0);
        sl.sendParticles(EISEN, p.x, p.y, p.z, 14, 0.3, 0.4, 0.3, 0.1);
        gefangen = null;
        entityData.set(GEFANGEN, 0);
        taumelt = taumel;
        pause = PAUSE;
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean getroffen = super.hurt(quelle, menge);
        if (getroffen && gefangen != null && level() instanceof ServerLevel sl)
        {
            reisse(sl, TAUMELT);
        }
        return getroffen;
    }

    @Override
    public void die(final DamageSource quelle)
    {
        super.die(quelle);
        if (level() instanceof ServerLevel sl && isDeadOrDying())
        {
            laut("frei", 1.2f, 1.3f);
            sl.sendParticles(ParticleTypes.SOUL, getX(), getY() + 1.6, getZ(), 8, 0.2, 0.3, 0.2, 0.05);
            if (quelle.getEntity() instanceof Player p)
            {
                p.heal(DANK);
                sl.sendParticles(ParticleTypes.HEART, p.getX(), p.getY() + 2, p.getZ(), 3, 0.3, 0.2, 0.3, 0);
            }
        }
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new Bewegung<>(this, state -> state.setAndContinue(state.isMoving() ? DefaultAnimations.FLY : DefaultAnimations.IDLE)));
        controllers.add(Animationen.ausloeser(this, "kette", KETTE));
    }

    /** Haelt Abstand und schwebt etwas hoeher als ihr Ziel. */
    private final class Umkreisen extends Goal
    {
        Umkreisen()
        {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse()
        {
            return getTarget() != null;
        }

        @Override
        public void tick()
        {
            final LivingEntity ziel = getTarget();
            if (ziel == null)
            {
                return;
            }
            getLookControl().setLookAt(ziel);
            if (tickCount % 10 < 2)
            {
                final Vec3 weg = position().subtract(ziel.position()).multiply(1, 0, 1);
                final Vec3 seite = weg.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : weg.normalize().yRot(0.35f);
                final Vec3 p = ziel.position().add(seite.scale(7)).add(0, 2.2, 0);
                getNavigation().moveTo(p.x, p.y, p.z, 1.1);
            }
        }
    }
}
