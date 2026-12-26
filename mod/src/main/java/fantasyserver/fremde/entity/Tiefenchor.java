package fantasyserver.fremde.entity;

import fantasyserver.fremde.bestiarium.Bestiarium;
import fantasyserver.fremde.spawn.Spawner;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.SmoothSwimmingLookControl;
import net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

/**
 * Tiefenchor (Jenseitige, feindlich, Himmelsfremde), docs/fremde/08-aberrationen-und-jenseitige.md, Abschnitt 5.2.
 * <ul>
 *     <li>{@link #SAENGER} blinde Saenger bilden im tiefen Wasser einen Ring um eine Mitte. Der erste ruft beim ersten Tick die
 *     anderen herbei.</li>
 *     <li>Ihr Lied bewirkt Entrueckung II fuer alle Spieler in {@link #LIED} Bloecken, auch ueber Wasser. Jeder Saenger, der faellt,
 *     schwaecht sie um eine Stufe: mit vier noch Stufe I, mit drei keine mehr.</li>
 *     <li>Schwimmer werden langsam zur Mitte gezogen. Sie greifen nur an, wer im Wasser ist oder im Boot sitzt, und entfernen sich
 *     hoechstens {@link #LEINE} Bloecke von der Mitte.</li>
 * </ul>
 */
public class Tiefenchor extends WaterAnimal implements Enemy, GeoEntity, FremdWesen, Jenseitiges
{
    public static final int SAENGER = 5;
    public static final double RING = 4;
    public static final double LIED = 24;
    public static final double LEINE = 16;
    /** Zug des ganzen Chors je {@link #ZUG_ALLE} Ticks, in Bloecken je Tick. */
    public static final double ZUG = 0.06;
    public static final int ZUG_ALLE = 5;
    public static final int SCHLAG_ABKLINGEN = 30;
    private static final RawAnimation SCHLAG = RawAnimation.begin().thenPlay("attack.schlag");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private UUID chor;
    private Vec3 mitte;
    private int platz;
    private int lebende = SAENGER;
    private int schlagAbklingen;

    public Tiefenchor(final EntityType<? extends Tiefenchor> type, final Level level)
    {
        super(type, level);
        // Ohne Auftrieb: travel() zieht im Wasser nicht nach unten, sonst stiegen die Saenger zur Oberflaeche
        moveControl = new SmoothSwimmingMoveControl(this, 85, 10, 0.02f, 0.1f, false);
        lookControl = new SmoothSwimmingLookControl(this, 10);
        xpReward = 15;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 80).add(Attributes.MOVEMENT_SPEED, 1.0)
                .add(Attributes.ATTACK_DAMAGE, 8).add(Attributes.FOLLOW_RANGE, LIED);
    }

    @Override
    protected PathNavigation createNavigation(final Level level)
    {
        return new WaterBoundPathNavigation(this, level);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(1, new ChorGoal());
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, false, false, Uferschlinger::beute));
    }

    // ---------------------------------------------------------------- Chor

    public UUID chor()
    {
        return chor;
    }

    public Vec3 mitte()
    {
        return mitte;
    }

    /** Ordnet den Saenger einem Chor zu (vor dem Hinzufuegen zur Welt). */
    public void binde(final UUID chor, final Vec3 mitte, final int platz)
    {
        this.chor = chor;
        this.mitte = mitte;
        this.platz = platz;
    }

    /** Der erste Saenger gruendet den Chor und ruft die anderen an ihre Plaetze im Ring. */
    public void gruende(final ServerLevel level)
    {
        binde(UUID.randomUUID(), position(), 0);
        final MobSpawnType grund = Bestiarium.kuenstlich(this) ? MobSpawnType.COMMAND : MobSpawnType.EVENT;
        for (int i = 1; i < SAENGER; i++)
        {
            final int n = i;
            Spawner.spawne(level, getType(), BlockPos.containing(platzImRing(i, ringZeit())), grund, m -> {
                if (m instanceof Tiefenchor t)
                {
                    t.binde(chor, mitte, n);
                }
            });
        }
        lebende = zaehle();
    }

    /** Uhr des Rings: die Weltzeit, damit alle Saenger auch nach dem Laden dieselbe haben. */
    public int ringZeit()
    {
        return (int) level().getGameTime();
    }

    /** Platz eines Saengers im Ring, der Ring dreht sich langsam. */
    public Vec3 platzImRing(final int platz, final int zeit)
    {
        final double winkel = platz * Math.PI * 2 / SAENGER + zeit * 0.004;
        return mitte.add(Math.cos(winkel) * RING, 0, Math.sin(winkel) * RING);
    }

    /** Lebende Saenger dieses Chors. */
    public int zaehle()
    {
        if (chor == null)
        {
            return 1;
        }
        return level().getEntitiesOfClass(Tiefenchor.class, new AABB(BlockPos.containing(mitte)).inflate(LEINE + 16),
                t -> t.isAlive() && chor.equals(t.chor)).size();
    }

    public int lebende()
    {
        return lebende;
    }

    /** Stufe des Lieds nach der Zahl der Saenger: fuenf Stufe II, vier Stufe I, darunter keine. */
    public static int liedStufe(final int lebende)
    {
        return Math.max(0, Math.min(2, lebende - 3));
    }

    @Override
    public int entrueckung()
    {
        return liedStufe(lebende);
    }

    @Override
    public double entrueckungReichweite()
    {
        return LIED;
    }

    @Override
    public boolean shouldDespawnInPeaceful()
    {
        return true;
    }

    @Override
    public boolean removeWhenFarAway(final double abstandQuadrat)
    {
        return abstandQuadrat > 96 * 96;
    }

    @Override
    public void travel(final Vec3 eingabe)
    {
        if (isControlledByLocalInstance() && isInWater())
        {
            moveRelative(getSpeed(), eingabe);
            move(MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(0.9));
            return;
        }
        super.travel(eingabe);
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (!(level() instanceof ServerLevel s))
        {
            return;
        }
        if (chor == null)
        {
            gruende(s);
        }
        if (tickCount % 20 == 0)
        {
            lebende = zaehle();
        }
        if (schlagAbklingen > 0)
        {
            schlagAbklingen--;
        }
        if (getTarget() != null && !Uferschlinger.beute(getTarget()))
        {
            Ziele.vergessen(this);
        }
        if (tickCount % ZUG_ALLE == 0)
        {
            ziehe();
        }
    }

    /** Zieht Schwimmer im Lied zur Mitte. Jeder Saenger zieht seinen Anteil. @return Anzahl gezogener Spieler */
    public int ziehe()
    {
        if (mitte == null || lebende <= 0)
        {
            return 0;
        }
        final List<Player> schwimmer = level().getEntitiesOfClass(Player.class, new AABB(BlockPos.containing(mitte)).inflate(LIED),
                p -> !p.isSpectator() && !p.isCreative() && p.isInWater() && !(p.getVehicle() instanceof Boat)
                        && p.distanceToSqr(mitte) <= LIED * LIED && p.distanceToSqr(mitte) > 1 && !fantasyserver.fremde.koenig.Koenig.verschont(this, p));
        for (final Player p : schwimmer)
        {
            final Vec3 zug = mitte.subtract(p.position()).normalize().scale(ZUG / lebende);
            p.push(zug.x, zug.y, zug.z);
            p.hurtMarked = true;
        }
        return schwimmer.size();
    }

    // ---------------------------------------------------------------- Speichern

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        if (chor != null)
        {
            tag.putUUID("Chor", chor);
            tag.putDouble("MitteX", mitte.x);
            tag.putDouble("MitteY", mitte.y);
            tag.putDouble("MitteZ", mitte.z);
            tag.putInt("Platz", platz);
        }
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("Chor"))
        {
            binde(tag.getUUID("Chor"), new Vec3(tag.getDouble("MitteX"), tag.getDouble("MitteY"), tag.getDouble("MitteZ")), tag.getInt("Platz"));
        }
    }

    /** Haelt den Platz im Ring. Ein Ziel in der Naehe der Mitte wird angegriffen. */
    private final class ChorGoal extends Goal
    {
        private static final int PFAD_ALLE = 10;
        private int pfad;

        ChorGoal()
        {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse()
        {
            return mitte != null && isInWater();
        }

        @Override
        public boolean requiresUpdateEveryTick()
        {
            return true;
        }

        @Override
        public void stop()
        {
            getNavigation().stop();
        }

        /** Schwimmt ueber die Navigation: SmoothSwimmingMoveControl bewegt sich nur, solange es einen Pfad gibt. */
        @Override
        public void tick()
        {
            final boolean neuerPfad = --pfad <= 0;
            if (neuerPfad)
            {
                pfad = PFAD_ALLE;
            }
            final LivingEntity ziel = getTarget();
            if (ziel != null && ziel.distanceToSqr(mitte) < LEINE * LEINE)
            {
                getLookControl().setLookAt(ziel, 30f, 30f);
                if (neuerPfad)
                {
                    getNavigation().moveTo(ziel, 1.3);
                }
                final double reichweite = 1.8 + ziel.getBbWidth() / 2;
                if (schlagAbklingen <= 0 && distanceToSqr(ziel) <= reichweite * reichweite && getSensing().hasLineOfSight(ziel))
                {
                    schlagAbklingen = SCHLAG_ABKLINGEN;
                    triggerAnim("ausloeser", "schlag");
                    doHurtTarget(ziel);
                }
                return;
            }
            final Vec3 p = platzImRing(platz, ringZeit());
            if (neuerPfad && distanceToSqr(p) > 1)
            {
                getNavigation().moveTo(p.x, p.y, p.z, 0.6);
            }
            getLookControl().setLookAt(mitte.x, mitte.y + 1, mitte.z);
        }
    }

    // ---------------------------------------------------------------- Sounds und Animation

    @Override
    public int getAmbientSoundInterval()
    {
        return 160;
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return fantasyserver.fremde.inhalt.FremdeSounds.stimme(this, "ambient");
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return fantasyserver.fremde.inhalt.FremdeSounds.stimme(this, "hurt");
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return fantasyserver.fremde.inhalt.FremdeSounds.stimme(this, "death");
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar c)
    {
        c.add(Animationen.schwimmenLaufen(this));
        c.add(Animationen.ausloeser(this, "schlag", SCHLAG));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache()
    {
        return cache;
    }
}
