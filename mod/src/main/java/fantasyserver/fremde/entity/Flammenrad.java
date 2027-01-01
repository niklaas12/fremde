package fantasyserver.fremde.entity;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

/**
 * Flammenrad (Aschenland, feindlich, Hoellenwerk). Es kann nur eins: geradeaus.
 * <ul>
 *     <li>Eine Sekunde dreht es auf der Stelle durch, die letzten {@link #FEST} Ticks steht die Richtung fest. Dann rollt es los und nimmt mit, was im Weg steht.</li>
 *     <li>Kracht es gegen eine Wand, kippt es um und nimmt {@link #LIEGEZEIT} Ticks lang doppelten Schaden. Vor Abgruenden und Lava haelt es an.</li>
 * </ul>
 */
public class Flammenrad extends Hoellenwerk
{
    public static final byte ROLLT = 0;
    public static final byte ANLAUF = 1;
    public static final byte STURM = 2;
    public static final byte LIEGT = 3;
    public static final int ANLAUFZEIT = 20;
    public static final int FEST = 6;
    public static final int STURMZEIT = 24;
    public static final int LIEGEZEIT = 60;
    public static final int PAUSE = 45;
    public static final double NAH = 2.5;
    public static final double WEIT = 18;
    private static final double TEMPO = 0.8;
    private static final RawAnimation DREHT = RawAnimation.begin().thenLoop("misc.anlauf");
    private static final RawAnimation LIEGEN = RawAnimation.begin().thenLoop("misc.umgefallen");
    private static final EntityDataAccessor<Byte> ZUSTAND = SynchedEntityData.defineId(Flammenrad.class, EntityDataSerializers.BYTE);

    private final Set<UUID> getroffen = new HashSet<>();
    private Vec3 richtung = Vec3.ZERO;
    private int zeit;
    private int pause = 20;

    public Flammenrad(final EntityType<? extends Flammenrad> type, final Level level)
    {
        super(type, level);
        xpReward = 12;
        setPathfindingMalus(PathType.LAVA, -1);
        setPathfindingMalus(PathType.DANGER_FIRE, 0);
        setPathfindingMalus(PathType.DAMAGE_FIRE, 0);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 38).add(Attributes.ARMOR, 4).add(Attributes.ATTACK_DAMAGE, 9)
                .add(Attributes.MOVEMENT_SPEED, 0.26).add(Attributes.KNOCKBACK_RESISTANCE, 0.6).add(Attributes.FOLLOW_RANGE, 24).add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(ZUSTAND, ROLLT);
    }

    @Override
    protected void registerGoals()
    {
        super.registerGoals();
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.9));
    }

    public byte zustand()
    {
        return entityData.get(ZUSTAND);
    }

    private void setze(final byte neu)
    {
        entityData.set(ZUSTAND, neu);
        zeit = 0;
    }

    @Override
    public boolean isImmobile()
    {
        return super.isImmobile() || zustand() != ROLLT;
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
        zeit++;
        switch (zustand())
        {
            case ANLAUF -> anlauf(sl);
            case STURM -> sturm(sl);
            case LIEGT ->
            {
                if (zeit >= LIEGEZEIT)
                {
                    setze(ROLLT);
                    pause = PAUSE;
                }
            }
            default ->
            {
                final LivingEntity ziel = getTarget();
                if (ziel != null && pause == 0 && onGround())
                {
                    final double weit = distanceTo(ziel);
                    if (weit > NAH && weit < WEIT && Math.abs(ziel.getY() - getY()) < 3 && getSensing().hasLineOfSight(ziel))
                    {
                        nimmAnlauf(ziel.position());
                    }
                    else if (tickCount % 10 == 0)
                    {
                        // Zu nah oder verdeckt: weiterrollen, bis es wieder freie Bahn hat
                        final Vec3 weg = weit <= NAH ? position().add(position().subtract(ziel.position()).multiply(1, 0, 1).normalize().scale(6)) : ziel.position();
                        getNavigation().moveTo(weg.x, weg.y, weg.z, 1.2);
                    }
                }
            }
        }
    }

    public void nimmAnlauf(final Vec3 wohin)
    {
        if (zustand() != ROLLT)
        {
            return;
        }
        getNavigation().stop();
        richtung = wohin.subtract(position()).multiply(1, 0, 1).normalize();
        setze(ANLAUF);
        laut("anlauf", 1.5f, 0.7f);
    }

    private void anlauf(final ServerLevel sl)
    {
        if (zeit < ANLAUFZEIT - FEST && getTarget() != null)
        {
            richtung = getTarget().position().subtract(position()).multiply(1, 0, 1).normalize();
        }
        schaue(position().add(richtung), 30);
        final Vec3 hinten = position().subtract(richtung.scale(0.9));
        sl.sendParticles(ParticleTypes.FLAME, hinten.x, hinten.y + 0.1, hinten.z, 3, 0.1, 0.05, 0.1, 0.06);
        sl.sendParticles(ParticleTypes.LARGE_SMOKE, hinten.x, hinten.y + 0.2, hinten.z, 1, 0.1, 0.1, 0.1, 0.02);
        if (zeit >= ANLAUFZEIT)
        {
            getroffen.clear();
            setze(STURM);
            setDeltaMovement(richtung.x * TEMPO, getDeltaMovement().y, richtung.z * TEMPO);
        }
    }

    private void sturm(final ServerLevel sl)
    {
        schaue(position().add(richtung), 60);
        sl.sendParticles(ParticleTypes.FLAME, getX(), getY() + 0.1, getZ(), 2, 0.1, 0.05, 0.1, 0.01);
        for (final LivingEntity l : sl.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.35, 0, 0.35), this::trifft))
        {
            if (getroffen.add(l.getUUID()) && doHurtTarget(l))
            {
                l.igniteForSeconds(4);
                l.push(richtung.x * 0.9, 0.35, richtung.z * 0.9);
                l.hurtMarked = true;
            }
        }
        if (horizontalCollision && zeit > 1)
        {
            krache(sl);
        }
        else if (zeit >= STURMZEIT || onGround() && !boden(position().add(richtung.scale(1.4))))
        {
            setDeltaMovement(getDeltaMovement().multiply(0.2, 1, 0.2));
            setze(ROLLT);
            pause = PAUSE;
        }
        else
        {
            setDeltaMovement(richtung.x * TEMPO, getDeltaMovement().y, richtung.z * TEMPO);
        }
    }

    /** Trittfester Boden bis zu drei Bloecke darunter? Lava und Abgruende sind keiner. */
    private boolean boden(final Vec3 wo)
    {
        final BlockPos.MutableBlockPos p = BlockPos.containing(wo.x, wo.y + 1.1, wo.z).mutable();
        for (int i = 0; i < 5; i++)
        {
            if (!level().getBlockState(p).getCollisionShape(level(), p).isEmpty())
            {
                return true;
            }
            if (!level().getFluidState(p).isEmpty())
            {
                return false;
            }
            p.move(0, -1, 0);
        }
        return false;
    }

    private void krache(final ServerLevel sl)
    {
        setDeltaMovement(richtung.x * -0.25, 0.2, richtung.z * -0.25);
        setze(LIEGT);
        laut("krachen", 1.5f, 0.8f);
        sl.sendParticles(ParticleTypes.LAVA, getX(), getY() + 0.6, getZ(), 12, 0.4, 0.3, 0.4, 0);
        sl.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.6, getZ(), 12, 0.5, 0.3, 0.5, 0.05);
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        return super.hurt(quelle, zustand() == LIEGT && !quelle.is(DamageTypeTags.BYPASSES_INVULNERABILITY) ? menge * 2 : menge);
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new Bewegung<>(this, state -> state.setAndContinue(switch (zustand())
        {
            case ANLAUF -> DREHT;
            case STURM -> DefaultAnimations.RUN;
            case LIEGT -> LIEGEN;
            default -> state.isMoving() ? DefaultAnimations.WALK : DefaultAnimations.IDLE;
        })));
    }
}
