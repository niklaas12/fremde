package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.SmoothSwimmingLookControl;
import net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.EnumSet;
import java.util.UUID;

/**
 * Gezeitenschlinge (Tiefe Fremde, feindlich, Fangarmwesen, docs/fremde/02-wesen.md). Ein krakenartiges Wesen der Tiefsee.
 * <ul>
 *     <li>Lauert in der Tiefe und jagt nur, wer im Wasser ist oder im Boot sitzt.</li>
 *     <li>Greift aus {@link #GREIFWEITE} Bloecken mit einem Fangarm zu: Wer im Boot sitzt, wird herausgerissen. Der Griff
 *     haelt {@link #GRIFF_DAUER} Ticks, zieht in die Tiefe und wuergt jede Sekunde ({@link #WUERGE_SCHADEN} Schaden).</li>
 *     <li>Wer sie trifft, kommt frei. Danach greift sie {@link #GRIFF_ABKLINGEN} Ticks lang nicht mehr zu.</li>
 *     <li>Drops: Gezeitenperle (Zutat fuer Unterwasser-Ausruestung, Rezepte folgen).</li>
 * </ul>
 */
public class Gezeitenschlinge extends WaterAnimal implements Enemy, GeoEntity, Variantentraeger
{
    public static final double GREIFWEITE = 4.0;
    public static final int GRIFF_DAUER = 100;
    public static final int GRIFF_ABKLINGEN = 200;
    public static final float WUERGE_SCHADEN = 2f;
    public static final double ZUG_NACH_UNTEN = 0.08;
    public static final int BISS_ABKLINGEN = 40;
    /** So oft (Ticks) sucht sie den Weg zur Beute neu. */
    private static final int WEG_TAKT = 5;
    private static final RawAnimation PACKEN = RawAnimation.begin().thenPlay("attack.packen");

    private static final net.minecraft.network.syncher.EntityDataAccessor<String> VARIANTE =
            net.minecraft.network.syncher.SynchedEntityData.defineId(Gezeitenschlinge.class, net.minecraft.network.syncher.EntityDataSerializers.STRING);
    /** Perlmuttschlinge (seltene Art): feindlich wie jede Gezeitenschlinge, mehr Gezeitenperlen und Perlmutt. */
    public static final String PERLMUTTSCHLINGE = "perlmuttschlinge";

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private UUID gepackt;
    private int griff;
    private int griffAbklingen;
    private int bissAbklingen;

    public Gezeitenschlinge(final EntityType<? extends Gezeitenschlinge> type, final Level level)
    {
        super(type, level);
        moveControl = new SmoothSwimmingMoveControl(this, 85, 10, 0.02f, 0.1f, true);
        lookControl = new SmoothSwimmingLookControl(this, 10);
        xpReward = 15;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 60).add(Attributes.MOVEMENT_SPEED, 0.9)
                .add(Attributes.ATTACK_DAMAGE, 6).add(Attributes.ARMOR, 4).add(Attributes.KNOCKBACK_RESISTANCE, 0.5)
                .add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    protected PathNavigation createNavigation(final Level level)
    {
        return new WaterBoundPathNavigation(this, level);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(1, new JagdGoal());
        goalSelector.addGoal(4, new RandomSwimmingGoal(this, 0.8, 20));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, Uferschlinger::beute));
    }

    @Override
    public boolean shouldDespawnInPeaceful()
    {
        return true;
    }

    @Override
    public void travel(final Vec3 eingabe)
    {
        if (isControlledByLocalInstance() && isInWater())
        {
            // SmoothSwimmingMoveControl hebt jeden Tick um 0.005 an: ausgleichen, sonst treibt sie bei der Jagd zur Oberflaeche
            setDeltaMovement(getDeltaMovement().add(0, -0.005, 0));
            moveRelative(getSpeed(), eingabe);
            move(MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(0.9));
            if (getTarget() == null)
            {
                // ohne Beute sinkt sie langsam in die Tiefe und lauert dort
                setDeltaMovement(getDeltaMovement().add(0, -0.005, 0));
            }
            return;
        }
        super.travel(eingabe);
    }

    // ---------------------------------------------------------------- Griff

    /** Ob sie gerade diesen Spieler im Griff hat. */
    public boolean haelt(final Player spieler)
    {
        return gepackt != null && gepackt.equals(spieler.getUUID());
    }

    /**
     * Packt einen Spieler mit dem Fangarm und reisst ihn aus dem Boot.
     *
     * @return ob sie zugepackt hat (nicht waehrend der Abklingzeit und nicht, solange sie schon jemanden haelt)
     */
    public boolean packen(final Player spieler)
    {
        if (gepackt != null || griffAbklingen > 0 || spieler.isCreative() || spieler.isSpectator())
        {
            return false;
        }
        if (spieler.getVehicle() instanceof Boat)
        {
            spieler.stopRiding();
        }
        gepackt = spieler.getUUID();
        griff = GRIFF_DAUER;
        triggerAnim("ausloeser", "packen");
        level().playSound(null, blockPosition(), FremdeSounds.GEZEITENSCHLINGE_PACKEN.get(), SoundSource.HOSTILE, 1.4f, 1f);
        return true;
    }

    public void loslassen()
    {
        if (gepackt != null)
        {
            griffAbklingen = GRIFF_ABKLINGEN;
        }
        gepackt = null;
        griff = 0;
    }

    /** Zieht den Gepackten zu sich und nach unten; sie selbst taucht mit ab (jeden Tick, solange der Griff haelt). */
    public void ziehen(final Player spieler)
    {
        final Vec3 zu = position().subtract(spieler.position());
        final Vec3 zug = zu.horizontalDistance() > 1.5 ? new Vec3(zu.x, 0, zu.z).normalize().scale(0.1) : Vec3.ZERO;
        spieler.setDeltaMovement(spieler.getDeltaMovement().scale(0.4).add(zug.x, -ZUG_NACH_UNTEN, zug.z));
        spieler.hurtMarked = true;
        if (isInWater())
        {
            setDeltaMovement(getDeltaMovement().add(0, -0.02, 0));
        }
        if (griff % 20 == 0)
        {
            spieler.hurt(damageSources().mobAttack(this), WUERGE_SCHADEN);
            if (level() instanceof ServerLevel sl)
            {
                sl.sendParticles(ParticleTypes.BUBBLE, spieler.getX(), spieler.getY() + 1, spieler.getZ(), 8, 0.3, 0.4, 0.3, 0.05);
            }
        }
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (level().isClientSide())
        {
            return;
        }
        if (griffAbklingen > 0)
        {
            griffAbklingen--;
        }
        if (bissAbklingen > 0)
        {
            bissAbklingen--;
        }
        if (gepackt != null)
        {
            final Player p = level().getPlayerByUUID(gepackt);
            if (p == null || !p.isAlive() || p.isCreative() || p.isSpectator() || distanceToSqr(p) > 100 || --griff <= 0)
            {
                loslassen();
            }
            else
            {
                ziehen(p);
            }
        }
        // Wer an Land kommt, ist sicher (ausser sie haelt ihn gerade). setTarget(null) reicht nicht: Das Ziel-Goal setzte ihn gleich wieder ein
        final LivingEntity ziel = getTarget();
        if (ziel != null && !Uferschlinger.beute(ziel) && !(ziel instanceof Player p && haelt(p)))
        {
            Ziele.vergessen(this);
        }
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean getroffen = super.hurt(quelle, menge);
        // Wer zurueckschlaegt, kommt frei
        if (getroffen && gepackt != null && quelle.getEntity() != null && gepackt.equals(quelle.getEntity().getUUID()))
        {
            loslassen();
        }
        return getroffen;
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putInt("GriffAbklingen", griffAbklingen);
        tag.putString("Variante", variante());
    }

    @Override
    protected void defineSynchedData(final net.minecraft.network.syncher.SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(VARIANTE, "");
    }

    @Override
    public String variante()
    {
        return entityData.get(VARIANTE);
    }

    @Override
    protected net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.LootTable> getDefaultLootTable()
    {
        return Varianten.loot(this, super.getDefaultLootTable());
    }

    @Override
    public void setzeVariante(final String variante)
    {
        entityData.set(VARIANTE, variante == null ? "" : variante);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        griffAbklingen = tag.getInt("GriffAbklingen");
        setzeVariante(tag.getString("Variante"));
    }

    /** Fuer den Test: verbleibende Abklingzeit des Griffs. */
    public int griffAbklingen()
    {
        return griffAbklingen;
    }

    /**
     * Schwimmt auf das Ziel zu, packt aus der Greifweite zu und beisst, wenn sie nicht greifen kann. Der Weg laeuft ueber die Wegfindung:
     * Die Schwimmsteuerung bewegt sich nur, solange ein Weg laeuft, eine blosse Zielposition beachtet sie nicht.
     */
    private final class JagdGoal extends Goal
    {
        private int wegPause;

        JagdGoal()
        {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse()
        {
            return getTarget() != null && getTarget().isAlive() && isInWater();
        }

        @Override
        public void start()
        {
            wegPause = 0;
        }

        @Override
        public void stop()
        {
            getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick()
        {
            return true;
        }

        @Override
        public void tick()
        {
            final LivingEntity ziel = getTarget();
            if (ziel == null)
            {
                return;
            }
            getLookControl().setLookAt(ziel, 30f, 30f);
            if (ziel instanceof Player p && haelt(p))
            {
                // mit der Beute in die Tiefe: der Zug kommt aus ziehen()
                getNavigation().stop();
                return;
            }
            final Boat boot = ziel.getVehicle() instanceof Boat b ? b : null;
            final double zielY = boot != null ? boot.getY() - 1.5 : ziel.getY();
            if (--wegPause <= 0)
            {
                wegPause = WEG_TAKT;
                getNavigation().moveTo(ziel.getX(), zielY, ziel.getZ(), 0, 1.3);
            }
            if (!getSensing().hasLineOfSight(ziel))
            {
                return;
            }
            final double abstand = distanceToSqr(ziel);
            if (abstand <= GREIFWEITE * GREIFWEITE && ziel instanceof Player p && packen(p))
            {
                return;
            }
            final double biss = 1.2 + getBbWidth() / 2 + ziel.getBbWidth() / 2;
            if (abstand <= biss * biss && bissAbklingen <= 0)
            {
                bissAbklingen = BISS_ABKLINGEN;
                doHurtTarget(ziel);
            }
        }
    }

    // ---------------------------------------------------------------- Sounds und Animation

    @Override
    protected SoundEvent getAmbientSound()
    {
        return FremdeSounds.GEZEITENSCHLINGE_RUF.get();
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.GEZEITENSCHLINGE_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.GEZEITENSCHLINGE_TOD.get();
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar c)
    {
        c.add(Animationen.schwimmenLaufen(this));
        c.add(Animationen.ausloeser(this, "packen", PACKEN));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache()
    {
        return cache;
    }
}
