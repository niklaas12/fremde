package fantasyserver.fremde.entity;

import fantasyserver.fremde.drache.Graben;
import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Wyrm (Tiefe Fremde, feindlich, Lindwuermer, docs/fremde/13-echte-drachen.md, Abschnitt 17). Ein Drache ohne Fluegel und Beine, der durch
 * den Wuestensand taucht.
 * <ul>
 *     <li>Unter der Erde ist er unsichtbar und unverwundbar. Er spuert Schritte bis {@link #SPUERT} Bloecke weit. Wer schleicht oder auf
 *     festem Stein steht, bleibt unbemerkt.</li>
 *     <li>Unter seiner Beute bebt der Boden {@link #ANSAGE} Ticks lang an einer festen Stelle, dann bricht er hervor: Wer weggeht, wird nicht getroffen.</li>
 *     <li>Danach kaempft er {@link #OBEN} Ticks an der Oberflaeche und taucht wieder ab.</li>
 *     <li>Er taucht nur durch lockeren Boden ({@link Graben#BODEN}), aendert keinen Block und laesst bewohnte Orte in Ruhe.</li>
 * </ul>
 */
public class Wyrm extends Monster implements GeoEntity, FremdWesen
{
    public static final double SPUERT = 22;
    public static final int ANSAGE = 26;
    public static final int OBEN = 180;
    public static final double AUSBRUCH_WEITE = 2.4;
    public static final double TEMPO = 0.32;
    /** So lange kann seine Beute still sein, bis er sie vergisst. */
    public static final int VERGISST = 80;
    /** So nah greift er auch an der Oberflaeche von selbst an. */
    private static final double NAH = 9;
    private static final EntityDataAccessor<Boolean> UNTEN = SynchedEntityData.defineId(Wyrm.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation AUSBRUCH = RawAnimation.begin().thenPlay("attack.ausbruch");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int ansage;
    private int oben;
    private int still;
    private int steckt;

    public Wyrm(final EntityType<? extends Wyrm> type, final Level level)
    {
        super(type, level);
        xpReward = 30;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 110).add(Attributes.MOVEMENT_SPEED, 0.27).add(Attributes.ATTACK_DAMAGE, 10)
                .add(Attributes.ARMOR, 10).add(Attributes.KNOCKBACK_RESISTANCE, 0.8).add(Attributes.FOLLOW_RANGE, 28).add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(UNTEN, false);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2, true));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    public boolean unten()
    {
        return entityData.get(UNTEN);
    }

    // ---------------------------------------------------------------- Spueren

    /** Spuert er diesen Spieler durch den Boden? Schritte, aber kein Schleichen und keinen festen Stein. */
    public boolean spuert(final Player p)
    {
        return jagdbar(p) && p.onGround() && !p.isShiftKeyDown() && distanceToSqr(p) <= SPUERT * SPUERT && lockererStand(p);
    }

    private static boolean jagdbar(final Player p)
    {
        return p.isAlive() && !p.isCreative() && !p.isSpectator() && !Ziele.bewohnt(p);
    }

    private static boolean lockererStand(final LivingEntity e)
    {
        return Graben.locker(e.level().getBlockState(BlockPos.containing(e.getX(), e.getY() - 0.2, e.getZ())));
    }

    // ---------------------------------------------------------------- Ablauf

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        final ServerLevel level = (ServerLevel) level();
        if (getTarget() instanceof Player p && !jagdbar(p))
        {
            Ziele.vergessen(this);
        }
        if (unten())
        {
            getNavigation().stop();
            unterDerErde(level);
            return;
        }
        oben++;
        if (getTarget() == null && tickCount % 10 == 0)
        {
            final Player nah = level.getNearestPlayer(getX(), getY(), getZ(), NAH, e -> e instanceof Player p && jagdbar(p) && hasLineOfSight(p));
            setTarget(nah);
        }
        if (oben > OBEN && onGround() && tickCount % 10 == 0)
        {
            abtauchen();
        }
    }

    /** @return ob er unter der Erde ist */
    public boolean abtauchen()
    {
        if (unten() || !(level() instanceof ServerLevel level) || !Graben.tauchbar(level, this))
        {
            return unten();
        }
        Graben.staub(level, getX(), getY(), getZ(), 40, 0.9);
        level.playSound(null, blockPosition(), FremdeSounds.WYRM_GRABEN.get(), SoundSource.HOSTILE, 1.5f, 0.8f);
        setzeUnten(true);
        setPos(getX(), getY() - Graben.TIEFE, getZ());
        ansage = 0;
        still = 0;
        steckt = 0;
        return true;
    }

    private void setzeUnten(final boolean ja)
    {
        entityData.set(UNTEN, ja);
        noPhysics = ja;
        setNoGravity(ja);
        setDeltaMovement(Vec3.ZERO);
        oben = 0;
    }

    /** Ein Tick unter der Erde: spueren, verfolgen, ankuendigen, ausbrechen. */
    public void unterDerErde(final ServerLevel level)
    {
        if (!Graben.platz(level, getBoundingBox()))
        {
            // Jemand hat festen Boden um ihn gesetzt
            auftauchen(level);
            return;
        }
        if (ansage > 0)
        {
            Graben.staub(level, getX(), getY() + Graben.TIEFE, getZ(), 14, 0.8);
            if (--ansage == 0)
            {
                ausbrechen(level);
            }
            return;
        }
        LivingEntity ziel = getTarget();
        if (ziel == null || !ziel.isAlive())
        {
            if (tickCount % 10 == 0)
            {
                ziel = level.getNearestPlayer(getX(), getY(), getZ(), SPUERT, e -> e instanceof Player p && spuert(p));
                setTarget(ziel);
            }
            if (ziel == null)
            {
                return;
            }
        }
        // Wer schleicht oder auf Stein steht, ist nicht mehr zu spueren
        still = ziel instanceof Player p && !spuert(p) ? still + 1 : 0;
        if (still > VERGISST || steckt > VERGISST)
        {
            Ziele.vergessen(this);
            setTarget(null);
            still = 0;
            steckt = 0;
            return;
        }
        final Vec3 hin = new Vec3(ziel.getX() - getX(), 0, ziel.getZ() - getZ());
        if (hin.length() < 1)
        {
            if (still == 0)
            {
                ansage = ANSAGE;
                level.playSound(null, ziel.blockPosition(), FremdeSounds.WYRM_GRABEN.get(), SoundSource.HOSTILE, 2f, 0.6f);
            }
            return;
        }
        steckt = schritt(level, hin.normalize().scale(Math.min(TEMPO, hin.length()))) ? 0 : steckt + 1;
        if (tickCount % 2 == 0)
        {
            Graben.staub(level, getX(), getY() + Graben.TIEFE, getZ(), 6, 0.5);
        }
        if (tickCount % 24 == 0)
        {
            level.playSound(null, blockPosition().above(3), FremdeSounds.WYRM_GRABEN.get(), SoundSource.HOSTILE, 1f, 0.9f);
        }
    }

    /** Ein Stueck durch den Boden, dabei folgt er der Oberflaeche. */
    private boolean schritt(final ServerLevel level, final Vec3 weg)
    {
        final double x = getX() + weg.x;
        final double z = getZ() + weg.z;
        final double decke = Graben.oberflaeche(level, x, getY() + Graben.TIEFE, z);
        final double y = Double.isNaN(decke) ? getY() : getY() + Math.clamp(decke - Graben.TIEFE - getY(), -0.4, 0.4);
        final Vec3 neu = new Vec3(x, y, z);
        if (Graben.bewohnt(level, neu) || !Graben.platz(level, getBoundingBox().move(neu.subtract(position()))))
        {
            return false;
        }
        setPos(neu);
        setYRot((float) (Math.atan2(weg.z, weg.x) * 180 / Math.PI) - 90);
        yBodyRot = getYRot();
        yHeadRot = getYRot();
        return true;
    }

    /** @return ob er herausgekommen ist */
    public boolean auftauchen(final ServerLevel level)
    {
        final Vec3 v = Graben.ausstieg(level, this);
        if (v == null)
        {
            return false;
        }
        setzeUnten(false);
        setPos(v);
        return true;
    }

    /** Bricht senkrecht hervor und wirft hoch, wer noch darueber steht. @return Anzahl der Getroffenen, -1 ohne Ausgang */
    public int ausbrechen(final ServerLevel level)
    {
        if (!auftauchen(level))
        {
            Ziele.vergessen(this);
            return -1;
        }
        triggerAnim("ausloeser", "ausbruch");
        Graben.staub(level, getX(), getY(), getZ(), 80, 1.2);
        level.playSound(null, blockPosition(), FremdeSounds.WYRM_AUSBRUCH.get(), SoundSource.HOSTILE, 2f, 1f);
        int n = 0;
        for (final LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(position(), position()).inflate(AUSBRUCH_WEITE, 2.5, AUSBRUCH_WEITE),
                e -> e != this && !(e instanceof FremdWesen) && (!(e instanceof Player p) || jagdbar(p))))
        {
            if (doHurtTarget(e))
            {
                e.setDeltaMovement(e.getDeltaMovement().x, 0.85, e.getDeltaMovement().z);
                e.hurtMarked = true;
                n++;
            }
        }
        return n;
    }

    // ---------------------------------------------------------------- Unter der Erde nicht zu fassen

    @Override
    public boolean isInvulnerableTo(final DamageSource quelle)
    {
        return unten() && !quelle.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || super.isInvulnerableTo(quelle);
    }

    @Override
    public boolean isInvisible()
    {
        return unten() || super.isInvisible();
    }

    @Override
    public boolean isPickable()
    {
        return !unten() && super.isPickable();
    }

    @Override
    public boolean isPushable()
    {
        return !unten() && super.isPushable();
    }

    @Override
    public void travel(final Vec3 eingabe)
    {
        if (!unten())
        {
            super.travel(eingabe);
        }
    }

    /** Der Leib ist viel laenger als die Trefferflaeche. */
    @Override
    public AABB getBoundingBoxForCulling()
    {
        return getBoundingBox().inflate(6, 1, 6);
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Unten", unten());
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        if (tag.getBoolean("Unten"))
        {
            setzeUnten(true);
        }
    }

    // ---------------------------------------------------------------- Klaenge und Animation

    @Override
    protected SoundEvent getAmbientSound()
    {
        return unten() ? null : FremdeSounds.WYRM_RUF.get();
    }

    @Override
    public int getAmbientSoundInterval()
    {
        return 160;
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.WYRM_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.WYRM_TOD.get();
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar c)
    {
        c.add(new Bewegung<>(this, 6, state -> state.setAndContinue(state.isMoving() ? DefaultAnimations.WALK : DefaultAnimations.IDLE)));
        c.add(Animationen.angriff(this, DefaultAnimations.ATTACK_BITE));
        c.add(Animationen.ausloeser(this, "ausbruch", AUSBRUCH));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache()
    {
        return cache;
    }
}
