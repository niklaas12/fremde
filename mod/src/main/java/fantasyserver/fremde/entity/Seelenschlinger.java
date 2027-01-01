package fantasyserver.fremde.entity;

import fantasyserver.fremde.ausruestung.Ausruestung;
import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Seelenschlinger (Tiefe Glut, feindlich, einzeln oder zu zweit, Gefallene Tiere). Ein Moorschlinger, der im Nether geblieben ist
 * (docs/fremde/17-nether-nachschub.md, Abschnitt 2.5).
 * <ul>
 *     <li>Schwimmt unter Seelensand und Seelenerde und verlaesst beides nie. Nur die Flosse schaut heraus. Im Sand trifft man ihn nur halb.</li>
 *     <li>Er sieht nichts, er hoert Schritte ({@link #laut}): Wer schleicht, still steht, leise Sohlen traegt oder anderswo steht, den findet er nicht.
 *     Er schwimmt zu der Stelle, an der er zuletzt jemanden gehoert hat, und gibt nach {@link #VERGISST} Ticks auf.</li>
 *     <li>Ausbruch mit {@link #AUSHOLEN} Ticks Ansage. Die letzten {@link #FESTGELEGT} Ticks steht die Stelle fest. Beisst er ins Leere, liegt er
 *     {@link #GESTRANDET} Ticks oben und nimmt doppelten Schaden.</li>
 * </ul>
 */
public class Seelenschlinger extends Monster implements GeoEntity, FremdWesen
{
    public static final double HOERT = 14;
    /** So nah an die Stelle kommt er, dann bricht er aus. */
    public static final double NAH = 3;
    public static final double BISS = 1.7;
    /** Bis das Maul zuschnappt (attack.ausbruch, 0,72 s). */
    public static final int AUSHOLEN = 15;
    public static final int FESTGELEGT = 6;
    public static final int GESTRANDET = 60;
    public static final int PAUSE = 45;
    public static final int VERGISST = 80;
    private static final int TAKT = 5;
    /** So weit muss man sich je {@link #TAKT} bewegen, damit er es hoert. */
    private static final double SCHRITT = 0.25;
    private static final int ENDE = 30;
    private static final byte TAUCHT = 0;
    private static final byte OBEN = 1;
    private static final byte LIEGT = 2;
    private static final RawAnimation AUSBRUCH = RawAnimation.begin().thenPlay("attack.ausbruch");
    private static final RawAnimation LIEGEN = RawAnimation.begin().thenLoop("misc.gestrandet");
    private static final EntityDataAccessor<Byte> ZUSTAND = SynchedEntityData.defineId(Seelenschlinger.class, EntityDataSerializers.BYTE);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final Map<UUID, Vec3> schritte = new HashMap<>();
    private Vec3 spur;
    private int seit;
    private int angriff;
    private int liegt;
    private int pause;
    private Vec3 ziel = Vec3.ZERO;

    public Seelenschlinger(final EntityType<? extends Seelenschlinger> type, final Level level)
    {
        super(type, level);
        xpReward = 15;
        setPathfindingMalus(PathType.DANGER_FIRE, 0);
        setPathfindingMalus(PathType.DAMAGE_FIRE, 0);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 45).add(Attributes.ARMOR, 2).add(Attributes.ATTACK_DAMAGE, 11)
                .add(Attributes.MOVEMENT_SPEED, 0.29).add(Attributes.KNOCKBACK_RESISTANCE, 0.9).add(Attributes.FOLLOW_RANGE, 24).add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(ZUSTAND, TAUCHT);
    }

    @Override
    public void onSyncedDataUpdated(final EntityDataAccessor<?> was)
    {
        super.onSyncedDataUpdated(was);
        if (ZUSTAND.equals(was))
        {
            refreshDimensions();
        }
    }

    @Override
    protected EntityDimensions getDefaultDimensions(final Pose haltung)
    {
        final EntityDimensions d = super.getDefaultDimensions(haltung);
        return taucht() ? d.scale(1, 0.5f) : d;
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(2, new DerSpurNach());
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.6));
    }

    public boolean taucht()
    {
        return entityData.get(ZUSTAND) == TAUCHT;
    }

    public boolean gestrandet()
    {
        return entityData.get(ZUSTAND) == LIEGT;
    }

    public boolean greiftAn()
    {
        return angriff > 0;
    }

    @Override
    public boolean fireImmune()
    {
        return true;
    }

    @Override
    public boolean isPushable()
    {
        return false;
    }

    // ---------------------------------------------------------------- Nur Seelensand und Seelenerde

    /** Liegt der naechste feste Block bis drei Bloecke unter dieser Stelle in seinem Reich? */
    public static boolean seelenboden(final BlockGetter level, final double x, final double y, final double z)
    {
        final BlockPos.MutableBlockPos p = BlockPos.containing(x, y + 0.6, z).mutable();
        for (int i = 0; i < 5; i++)
        {
            final BlockState b = level.getBlockState(p);
            if (!b.getCollisionShape(level, p).isEmpty())
            {
                return b.is(BlockTags.SOUL_SPEED_BLOCKS);
            }
            p.move(0, -1, 0);
        }
        return false;
    }

    /** Was ihn auch schiebt: Ueber den Rand kommt er nicht. */
    @Override
    public void move(final MoverType art, final Vec3 weg)
    {
        if (!level().isClientSide() && weg.horizontalDistanceSqr() > 1.0e-7)
        {
            final Vec3 voraus = weg.multiply(1, 0, 1).normalize().scale(0.6);
            if (!seelenboden(level(), getX() + weg.x + voraus.x, getY(), getZ() + weg.z + voraus.z))
            {
                setDeltaMovement(getDeltaMovement().multiply(0, 1, 0));
                super.move(art, new Vec3(0, weg.y, 0));
                return;
            }
        }
        super.move(art, weg);
    }

    @Override
    protected PathNavigation createNavigation(final Level level)
    {
        return new GroundPathNavigation(this, level)
        {
            @Override
            protected PathFinder createPathFinder(final int weite)
            {
                nodeEvaluator = new WalkNodeEvaluator()
                {
                    @Override
                    public PathType getPathType(final PathfindingContext ctx, final int x, final int y, final int z)
                    {
                        final PathType t = super.getPathType(ctx, x, y, z);
                        return t != PathType.OPEN && t.getMalus() >= 0 && !ctx.getBlockState(new BlockPos(x, y - 1, z)).is(BlockTags.SOUL_SPEED_BLOCKS) ? PathType.BLOCKED : t;
                    }
                };
                nodeEvaluator.setCanPassDoors(false);
                return new PathFinder(nodeEvaluator, weite);
            }
        };
    }

    // ---------------------------------------------------------------- Hoeren

    /** Hoert er diesen Schritt? {@code weit}: wie weit sich der Spieler seit dem letzten Mal bewegt hat. */
    public boolean laut(final Player p, final double weit)
    {
        return weit > SCHRITT && !p.isCreative() && !p.isSpectator() && p.isAlive() && !p.isShiftKeyDown() && !p.isPassenger()
                && !p.getItemBySlot(EquipmentSlot.FEET).is(Ausruestung.LEISE_SOHLEN.get())
                && seelenboden(level(), p.getX(), p.getY(), p.getZ()) && !Ziele.bewohnt(p);
    }

    private void lausche()
    {
        Player wer = null;
        for (final Player p : level().players())
        {
            if (p.distanceToSqr(this) > HOERT * HOERT)
            {
                schritte.remove(p.getUUID());
                continue;
            }
            final Vec3 vorher = schritte.put(p.getUUID(), p.position());
            if (vorher != null && laut(p, vorher.subtract(p.position()).horizontalDistance()) && (wer == null || p.distanceToSqr(this) < wer.distanceToSqr(this)))
            {
                wer = p;
            }
        }
        if (wer != null)
        {
            hoere(wer);
        }
    }

    private void hoere(final LivingEntity wer)
    {
        if (getTarget() != wer)
        {
            setTarget(wer);
        }
        if (getTarget() == wer)
        {
            spur = wer.position();
            seit = 0;
        }
    }

    /** Nicht in customServerAiStep: Das ruht, solange er ausbricht oder daliegt ({@link #isImmobile}). */
    @Override
    public void aiStep()
    {
        super.aiStep();
        if (!(level() instanceof ServerLevel sl) || isNoAi() || !isAlive())
        {
            return;
        }
        pause = Math.max(0, pause - 1);
        seit++;
        if (tickCount % TAKT == 0)
        {
            lausche();
        }
        if (getTarget() != null && (seit > VERGISST || !getTarget().isAlive()))
        {
            Ziele.vergessen(this);
            spur = null;
        }
        if (liegt > 0)
        {
            if (--liegt == 0)
            {
                tauche();
            }
            return;
        }
        if (angriff > 0)
        {
            angriff++;
            greife(sl);
            return;
        }
        if (tickCount % 3 == 0 && getDeltaMovement().horizontalDistanceSqr() > 4.0E-4)
        {
            staub(sl, 3, 0.3);
        }
    }

    private void tauche()
    {
        entityData.set(ZUSTAND, TAUCHT);
        pause = PAUSE;
        playSound(FremdeSounds.stimme(this, "tauchen"), 1f, 0.9f);
        if (level() instanceof ServerLevel sl)
        {
            staub(sl, 25, 0.6);
        }
    }

    private void staub(final ServerLevel sl, final int n, final double breit)
    {
        final BlockState boden = getBlockStateOn();
        if (!boden.isAir())
        {
            sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, boden), getX(), getY() + 0.15, getZ(), n, breit, 0.1, breit, 0.1);
        }
    }

    // ---------------------------------------------------------------- Ausbruch

    @Override
    public boolean isImmobile()
    {
        return super.isImmobile() || angriff > 0 || liegt > 0;
    }

    /** Bricht an dieser Stelle hervor. */
    public void brichAus(final Vec3 wo)
    {
        if (angriff > 0 || liegt > 0)
        {
            return;
        }
        angriff = 1;
        ziel = wo;
        getNavigation().stop();
        triggerAnim("ausloeser", "ausbruch");
        playSound(FremdeSounds.stimme(this, "tauchen"), 1.4f, 0.6f);
    }

    private void greife(final ServerLevel sl)
    {
        if (angriff <= AUSHOLEN - FESTGELEGT && spur != null && seit < TAKT * 2)
        {
            ziel = spur;
        }
        if (angriff < AUSHOLEN)
        {
            final Vec3 hin = ziel.subtract(position());
            final float w = Mth.approachDegrees(getYRot(), (float) (Mth.atan2(hin.z, hin.x) * Mth.RAD_TO_DEG) - 90f, 24);
            setYRot(w);
            yBodyRot = w;
            yHeadRot = w;
            if (angriff % 3 == 0)
            {
                // Dort bebt der Boden: So sieht man, wo er zubeisst
                final Vec3 v = stelle();
                sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, getBlockStateOn()), v.x, v.y + 0.1, v.z, 12, 0.6, 0.1, 0.6, 0.12);
            }
            return;
        }
        if (angriff == AUSHOLEN)
        {
            entityData.set(ZUSTAND, OBEN);
            playSound(FremdeSounds.stimme(this, "ausbruch"), 1.5f, 0.7f);
            staub(sl, 40, 0.8);
            if (beisse(sl) == 0)
            {
                stopTriggeredAnim("ausloeser", "ausbruch");
                angriff = 0;
                liegt = GESTRANDET;
                entityData.set(ZUSTAND, LIEGT);
            }
            return;
        }
        if (angriff >= ENDE)
        {
            angriff = 0;
            tauche();
        }
    }

    private Vec3 stelle()
    {
        final Vec3 hin = ziel.subtract(position()).multiply(1, 0, 1);
        final double weit = hin.length();
        return weit < 0.1 ? position() : position().add(hin.scale(Math.min(1, NAH / weit)));
    }

    /** @return wie viele er erwischt hat */
    private int beisse(final ServerLevel sl)
    {
        final Vec3 v = stelle();
        int n = 0;
        for (final LivingEntity l : sl.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(NAH + BISS, 1.5, NAH + BISS),
                l -> l != this && l.isAlive() && !(l instanceof FremdWesen) && canAttack(l) && l.position().subtract(v).horizontalDistance() <= BISS + l.getBbWidth() / 2))
        {
            if (doHurtTarget(l))
            {
                n++;
            }
        }
        return n;
    }

    /** Beute schlaegt er ueber {@link Beziehungen}, der Ausbruch ist dann nur zu sehen. */
    @Override
    public void swing(final InteractionHand hand)
    {
        if (!level().isClientSide() && angriff == 0 && liegt == 0)
        {
            triggerAnim("ausloeser", "ausbruch");
        }
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final float wieviel = quelle.is(DamageTypeTags.BYPASSES_INVULNERABILITY) ? menge : gestrandet() ? menge * 2 : taucht() ? menge / 2 : menge;
        final boolean getroffen = super.hurt(quelle, wieviel);
        if (getroffen && isAlive() && !level().isClientSide() && quelle.getEntity() instanceof LivingEntity l && l != this && canAttack(l))
        {
            hoere(l);
        }
        return getroffen;
    }

    // ---------------------------------------------------------------- Klang, Animation

    @Override
    protected SoundEvent getAmbientSound()
    {
        return FremdeSounds.stimme(this, "ambient");
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.stimme(this, "hurt");
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.stimme(this, "death");
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new Bewegung<>(this, state -> state.setAndContinue(gestrandet() ? LIEGEN : state.isMoving() ? DefaultAnimations.WALK : DefaultAnimations.IDLE)));
        controllers.add(Animationen.ausloeser(this, "ausbruch", AUSBRUCH));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache()
    {
        return cache;
    }

    /** Schwimmt dorthin, wo er zuletzt etwas gehoert hat. Hoert er dort nichts mehr, bricht er nicht aus. */
    private final class DerSpurNach extends Goal
    {
        DerSpurNach()
        {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse()
        {
            return getTarget() != null && spur != null;
        }

        @Override
        public boolean requiresUpdateEveryTick()
        {
            return true;
        }

        @Override
        public void tick()
        {
            if (spur == null)
            {
                return;
            }
            getLookControl().setLookAt(spur);
            final double weit = spur.subtract(position()).horizontalDistance();
            if (weit < NAH && Math.abs(spur.y - getY()) < 2.5 && pause == 0 && seit < TAKT * 2)
            {
                brichAus(spur);
            }
            else if (tickCount % 5 == 0 && weit > 1)
            {
                getNavigation().moveTo(spur.x, spur.y, spur.z, 1.0);
            }
        }

        @Override
        public void stop()
        {
            getNavigation().stop();
        }
    }
}
