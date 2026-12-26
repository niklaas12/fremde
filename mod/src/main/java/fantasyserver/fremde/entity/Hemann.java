package fantasyserver.fremde.entity;

import fantasyserver.fremde.bestiarium.BestiariumWissen;
import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.kryptid.Kryptiden;
import fantasyserver.fremde.kryptid.SpurBlock;
import fantasyserver.fremde.spawn.Ruhe;
import fantasyserver.fremde.zivil.Zivilisation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

/**
 * Hemann (docs/fremde/10-kryptiden.md, Abschnitt 3.6): unsichtbarer Rufer im Nachtwald. Wer ihm auf {@link #SPRUNG_WEITE} Bloecke
 * nahe kommt, dem springt er auf den Ruecken: langsam und hungrig, bis der Spieler im Licht (Blocklicht ab {@link #LICHT}) oder unter
 * einem Dach steht, hoechstens {@link #REITEN_TICKS} Ticks. Danach ist er fort. Startwerte.
 */
public class Hemann extends KryptidWesen
{
    public static final double SPRUNG_WEITE = 6.0;
    public static final int LICHT = 12;
    public static final int DACH_HOEHE = 8;
    public static final int REITEN_TICKS = 3600;

    private static final EntityDataAccessor<Boolean> VERBORGEN = SynchedEntityData.defineId(Hemann.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation REITEN = RawAnimation.begin().thenLoop("misc.reiten");

    private int geritten;

    public Hemann(final EntityType<? extends Hemann> type, final Level level)
    {
        super(type, level);
        xpReward = 5;
        // Unsichtbar oder auf dem Ruecken eines Spielers darf er das Bauen nicht stoeren
        blocksBuilding = false;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return net.minecraft.world.entity.PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 1)
                .add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(VERBORGEN, true);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 16f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    public int spurForm()
    {
        return SpurBlock.KLEIN;
    }

    @Override
    public boolean scheuJetzt()
    {
        return false;
    }

    public boolean verborgen()
    {
        return entityData.get(VERBORGEN);
    }

    /** Nicht ueber setInvisible: Das setzen Traenke zurueck. */
    @Override
    public boolean isInvisible()
    {
        return verborgen() || super.isInvisible();
    }

    @Override
    public boolean getarnt()
    {
        return verborgen();
    }

    @Override
    public int getAmbientSoundInterval()
    {
        return 160;
    }

    @Override
    protected float getSoundVolume()
    {
        return 1.6f;
    }

    /** Ob er diesem Spieler gerade auf den Ruecken springen wuerde. */
    public boolean opfer(final Player p)
    {
        return p.isAlive() && !p.isCreative() && !p.isSpectator() && !p.isPassenger() && p.getPassengers().isEmpty()
                && p.distanceToSqr(this) <= SPRUNG_WEITE * SPRUNG_WEITE && p.hasLineOfSight(this) && !gerettet(p)
                && !Ruhe.bewohnt(Zivilisation.grad((ServerLevel) level(), p.blockPosition()));
    }

    /** Licht oder Dach vertreibt ihn. Blaetter und Staemme sind kein Dach. */
    public static boolean gerettet(final Player p)
    {
        final BlockPos kopf = BlockPos.containing(p.getEyePosition());
        if (p.level().getBrightness(LightLayer.BLOCK, kopf) >= LICHT)
        {
            return true;
        }
        for (int i = 1; i <= DACH_HOEHE; i++)
        {
            final BlockPos oben = kopf.above(i);
            final BlockState s = p.level().getBlockState(oben);
            if (!s.is(BlockTags.LEAVES) && !s.is(BlockTags.LOGS) && !s.getCollisionShape(p.level(), oben).isEmpty())
            {
                return true;
            }
        }
        return false;
    }

    /** Springt dem Spieler auf den Ruecken. */
    public boolean springe(final ServerPlayer p)
    {
        if (!startRiding(p, true))
        {
            return false;
        }
        entityData.set(VERBORGEN, false);
        geritten = 0;
        // Der Getragene selbst bekommt das Paket sonst nicht (nur wer ihn verfolgt)
        p.connection.send(new ClientboundSetPassengersPacket(p));
        level().playSound(null, p.blockPosition(), FremdeSounds.HEMANN_SPRUNG.get(), SoundSource.NEUTRAL, 1.2f, 1f);
        Kryptiden.erfahren(p, this, BestiariumWissen.GESICHTET);
        return true;
    }

    /** Laesst los und verschwindet. */
    public void verschwinde()
    {
        final Entity traeger = getVehicle();
        stopRiding();
        if (traeger instanceof ServerPlayer p)
        {
            p.connection.send(new ClientboundSetPassengersPacket(p));
        }
        if (level() instanceof ServerLevel sl)
        {
            sl.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.8, getZ(), 12, 0.3, 0.5, 0.3, 0.02);
        }
        discard();
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (!(level() instanceof ServerLevel sl) || !isAlive() || isNoAi())
        {
            return;
        }
        if (getVehicle() instanceof ServerPlayer p)
        {
            reite(p);
            return;
        }
        if (tickCount % 10 != 0)
        {
            return;
        }
        if (!verborgen() || sl.isDay() && !Ereigniswesen.bleibt(this))
        {
            verschwinde();
            return;
        }
        for (final ServerPlayer p : sl.players())
        {
            if (opfer(p) && springe(p))
            {
                return;
            }
        }
    }

    private void reite(final ServerPlayer p)
    {
        geritten++;
        if (geritten % 20 == 1)
        {
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1), this);
            p.addEffect(new MobEffectInstance(MobEffects.HUNGER, 40, 0), this);
        }
        if (geritten % 10 == 0)
        {
            final boolean gerettet = gerettet(p);
            if (gerettet)
            {
                Kryptiden.erfahren(p, this, BestiariumWissen.ERFORSCHT);
            }
            if (gerettet || geritten >= REITEN_TICKS || !p.isAlive() || p.isCreative() || p.isSpectator())
            {
                verschwinde();
            }
        }
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        // Ein Sturz des Traegers gilt auch fuer Mitreitende. Ein Sprung vom Felsen schuettelt ihn nicht ab
        if (isPassenger() && quelle.is(DamageTypeTags.IS_FALL))
        {
            return false;
        }
        final boolean getroffen = super.hurt(quelle, menge);
        if (getroffen && isAlive() && !isNoAi())
        {
            if (isPassenger())
            {
                verschwinde();
            }
            else if (quelle.getEntity() instanceof ServerPlayer p && opfer(p))
            {
                springe(p);
            }
        }
        return getroffen;
    }

    // ---------------------------------------------------------------- auf dem Ruecken

    @Override
    public Vec3 getVehicleAttachmentPoint(final Entity traeger)
    {
        return traeger instanceof Player p ? Vec3.directionFromRotation(0, p.yBodyRot).scale(0.35).add(0, 1.25, 0) : super.getVehicleAttachmentPoint(traeger);
    }

    @Override
    public void rideTick()
    {
        super.rideTick();
        if (getVehicle() instanceof Player p)
        {
            setYRot(p.yBodyRot);
            yBodyRot = p.yBodyRot;
            yHeadRot = p.yHeadRot;
        }
    }

    @Override
    public boolean isInWall()
    {
        return !isPassenger() && super.isInWall();
    }

    /** Auf dem Ruecken wird er nicht gespeichert: Beim naechsten Anmelden ist er fort. */
    @Override
    public boolean shouldBeSaved()
    {
        return verborgen() && super.shouldBeSaved();
    }

    @Override
    public void registerControllers(final software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new Bewegung<>(this, s -> s.setAndContinue(isPassenger() ? REITEN
                : s.isMoving() ? DefaultAnimations.WALK : DefaultAnimations.IDLE)));
    }
}
