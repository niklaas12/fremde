package fantasyserver.fremde.entity;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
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
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

/**
 * Scherbenkern (Verdammnis, feindlich, Hoellenwerk): ein gluehender Kern, um den sechs Basaltplatten kreisen.
 * <ul>
 *     <li>Jeder Treffer kostet eine Platte statt Leben, egal wie stark er ist. Sind alle weg, liegt der Kern {@link #OFFEN} Ticks frei und flieht.
 *     Danach sammelt er alle wieder ein.</li>
 *     <li>Birst nach {@link #AUSHOLEN} Ticks Ansage und trifft alle in {@link #RADIUS} Bloecken. Je mehr Platten, desto staerker, ohne gar nicht.</li>
 * </ul>
 */
public class Scherbenkern extends Hoellenwerk
{
    public static final int ALLE = 6;
    public static final int OFFEN = 160;
    /** Stoss der Animation attack.bersten bei 0,9 s. */
    public static final int AUSHOLEN = 18;
    public static final double RADIUS = 4.5;
    public static final int PAUSE = 70;
    private static final RawAnimation BERSTEN = RawAnimation.begin().thenPlay("attack.bersten");
    private static final EntityDataAccessor<Integer> PLATTEN = SynchedEntityData.defineId(Scherbenkern.class, EntityDataSerializers.INT);

    private int offen;
    private int birst;
    private int pause = 30;

    public Scherbenkern(final EntityType<? extends Scherbenkern> type, final Level level)
    {
        super(type, level);
        xpReward = 20;
        moveControl = new Vogelflug.Flattern(this);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 60).add(Attributes.ARMOR, 4).add(Attributes.ATTACK_DAMAGE, 14)
                .add(Attributes.MOVEMENT_SPEED, 0.25).add(Attributes.FLYING_SPEED, 0.5).add(Attributes.KNOCKBACK_RESISTANCE, 0.8).add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(PLATTEN, ALLE);
    }

    @Override
    protected void registerGoals()
    {
        super.registerGoals();
        goalSelector.addGoal(3, new NaehernOderFliehen());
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

    // ---------------------------------------------------------------- Platten

    public int platten()
    {
        return entityData.get(PLATTEN);
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        if (platten() == 0 || quelle.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || level().isClientSide())
        {
            return super.hurt(quelle, menge);
        }
        final boolean getroffen = super.hurt(quelle, Math.min(menge, 1));
        if (getroffen && isAlive() && level() instanceof ServerLevel sl)
        {
            verliere(sl);
        }
        return getroffen;
    }

    private void verliere(final ServerLevel sl)
    {
        entityData.set(PLATTEN, platten() - 1);
        laut("platte", 1.4f, 0.8f);
        sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BASALT.defaultBlockState()), getX(), getY() + 1, getZ(), 30, 0.7, 0.5, 0.7, 0.1);
        if (platten() == 0)
        {
            offen = OFFEN;
            birst = 0;
            stopTriggeredAnim("ausloeser", "bersten");
            sl.sendParticles(ParticleTypes.LAVA, getX(), getY() + 1, getZ(), 16, 0.3, 0.3, 0.3, 0);
        }
    }

    @Override
    public boolean isImmobile()
    {
        return super.isImmobile() || birst > 0;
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
        if (platten() == 0)
        {
            if (tickCount % 4 == 0)
            {
                sl.sendParticles(ParticleTypes.FLAME, getX(), getY() + 1, getZ(), 2, 0.3, 0.3, 0.3, 0.02);
            }
            if (--offen <= 0)
            {
                entityData.set(PLATTEN, ALLE);
                pause = PAUSE;
                laut("sammeln", 1.6f, 0.7f);
                sl.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1, getZ(), 14, 0.7, 0.5, 0.7, 0.02);
            }
            return;
        }
        if (birst > 0)
        {
            if (--birst == 0)
            {
                berste(sl);
            }
            else if (birst % 3 == 0)
            {
                sl.sendParticles(ParticleTypes.FLAME, getX(), getY() + 1, getZ(), 8, 0.2, 0.2, 0.2, 0.08);
            }
            return;
        }
        if (getTarget() != null && pause == 0 && distanceTo(getTarget()) < RADIUS - 1 && hasLineOfSight(getTarget()))
        {
            holeAus();
        }
    }

    public void holeAus()
    {
        birst = AUSHOLEN;
        pause = PAUSE;
        getNavigation().stop();
        setDeltaMovement(Vec3.ZERO);
        triggerAnim("ausloeser", "bersten");
        laut("sammeln", 1.4f, 1.2f);
    }

    /** @return wie viele er trifft */
    private int berste(final ServerLevel sl)
    {
        laut("bersten", 1.2f, 1.3f);
        sl.sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + 1, getZ(), 4, 1.2, 0.4, 1.2, 0);
        sl.sendParticles(ParticleTypes.LAVA, getX(), getY() + 1, getZ(), 24, 1.5, 0.4, 1.5, 0);
        final float schaden = (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * (0.4f + 0.1f * platten());
        int n = 0;
        for (final LivingEntity l : sl.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(RADIUS), l -> trifft(l) && l.distanceTo(this) <= RADIUS && hasLineOfSight(l)))
        {
            if (l.hurt(damageSources().mobAttack(this), schaden))
            {
                final Vec3 weg = l.position().subtract(position()).multiply(1, 0, 1).normalize();
                l.push(weg.x * 0.9, 0.35, weg.z * 0.9);
                l.hurtMarked = true;
                n++;
            }
        }
        return n;
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new Bewegung<>(this, state -> state.setAndContinue(state.isMoving() ? DefaultAnimations.FLY : DefaultAnimations.IDLE)));
        controllers.add(Animationen.ausloeser(this, "bersten", BERSTEN));
    }

    /** Mit Platten geht er auf sein Ziel zu, ohne Platten davon. */
    private final class NaehernOderFliehen extends Goal
    {
        NaehernOderFliehen()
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
            if (tickCount % 10 >= 2)
            {
                return;
            }
            if (platten() > 0)
            {
                getNavigation().moveTo(ziel.getX(), ziel.getY() + 0.5, ziel.getZ(), 1.0);
                return;
            }
            final Vec3 weg = position().subtract(ziel.position()).multiply(1, 0, 1);
            final Vec3 p = position().add((weg.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : weg.normalize()).yRot(random.nextFloat() - 0.5f).scale(7)).add(0, 1, 0);
            getNavigation().moveTo(p.x, p.y, p.z, 1.5);
        }
    }
}
