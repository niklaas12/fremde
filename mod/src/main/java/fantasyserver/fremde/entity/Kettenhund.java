package fantasyserver.fremde.entity;

import fantasyserver.fremde.Config;
import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;

/**
 * Kettenhund (Aschenland, feindlich, Rudel, Gefallene Tiere). Ein Frostwolf, den jemand im Nether an die Kette gelegt hat.
 * <p>
 * <b>Er jagt, was rennt</b> (docs/fremde/15-welle10a-nether.md, Abschnitt 5.4). Bemerkt das Rudel jemanden, umkreist es ihn. Wer steht oder
 * geht, dem tut es nichts und verliert nach {@link #GEDULD} Ticks das Interesse. Wer sprintet, faehrt, reitet oder gleitet, wird gejagt, bis er
 * {@link #STILL} Ticks lang nicht mehr rennt. Wer zuschlaegt, wird gejagt, bis einer aufgibt. Eine {@link Russwolke} beendet beides.
 * <p>
 * Dazu der Kettenzug: Er holt sichtbar aus und reisst das Ziel ein Stueck heran, nie in Lava und nie ueber einen Abgrund.
 * Alle Werte sind Startwerte.
 */
public class Kettenhund extends Monster implements GeoEntity, FremdWesen
{
    /** So weit bemerkt er jemanden, so weit haelt er beim Umkreisen Abstand. */
    public static final double BEMERKT = 20;
    public static final double KREIS = 8;
    public static final int GEDULD = 600;
    public static final int STILL = 100;
    /** So lange beachtet das Rudel danach niemanden mehr. */
    public static final int DESINTERESSE = 1200;
    private static final double RUDEL = 16;
    /** So lange (Ticks) muss jemand rennen, bis das Rudel losschlaegt: Ein kurzer Sprung ist noch keine Flucht. */
    private static final int ANLAUF = 15;
    /** Haelt der Gejagte so lange still, beissen sie schon nicht mehr und kreisen nur noch. */
    private static final int INNEHALTEN = 20;
    private static final double FAHRT = 0.12;

    public static final int KETTE_PAUSE = 160;
    public static final int AUSHOLEN = 12;
    public static final double ZUG = 3;
    private static final int KETTE_DAUER = 28;
    private static final int KETTE_SICHTBAR = 10;
    private static final double KETTE_NAH = 4;
    private static final double KETTE_WEIT = 12;
    private static final RawAnimation WIRFT = RawAnimation.begin().thenPlay("attack.kette");
    /** Entity-ID dessen, an dem die Kette gerade haengt, sonst 0. */
    private static final EntityDataAccessor<Integer> GEKETTET = SynchedEntityData.defineId(Kettenhund.class, EntityDataSerializers.INT);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private Player beobachtet;
    private int geduld;
    private int desinteresse;
    /** Hat das Ziel selbst zugeschlagen? Dann hilft Stehenbleiben nicht. */
    private boolean herausgefordert;
    private int rennt;
    private int still;
    private Vec3 zuletzt;
    private int kettePause;
    private int ketteHaengt;
    private int schritte;

    public Kettenhund(final EntityType<? extends Kettenhund> type, final Level level)
    {
        super(type, level);
        setPathfindingMalus(PathType.DANGER_FIRE, 0);
        setPathfindingMalus(PathType.DAMAGE_FIRE, 0);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 22).add(Attributes.MOVEMENT_SPEED, 0.33)
                .add(Attributes.ATTACK_DAMAGE, 5).add(Attributes.FOLLOW_RANGE, 32);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(GEKETTET, 0);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new Kettenzug());
        goalSelector.addGoal(2, new Umkreisen());
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.25, true)
        {
            @Override
            public boolean canUse()
            {
                return !haeltInne() && super.canUse();
            }

            @Override
            public boolean canContinueToUse()
            {
                return !haeltInne() && super.canContinueToUse();
            }
        });
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 12f));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override
    public boolean fireImmune()
    {
        return true;
    }

    // ---------------------------------------------------------------- Regel: Er jagt, was rennt

    private List<Kettenhund> rudel()
    {
        return level().getEntitiesOfClass(Kettenhund.class, getBoundingBox().inflate(RUDEL, 8, RUDEL), Kettenhund::isAlive);
    }

    /** Wen das Rudel gerade umkreist, ohne ihn anzugreifen. */
    public Player beobachtet()
    {
        return beobachtet;
    }

    private boolean haeltInne()
    {
        return getTarget() != null && !herausgefordert && still >= INNEHALTEN;
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        desinteresse = Math.max(0, desinteresse - 1);
        kettePause = Math.max(0, kettePause - 1);
        if (ketteHaengt > 0 && --ketteHaengt == 0)
        {
            entityData.set(GEKETTET, 0);
        }
        final LivingEntity ziel = getTarget();
        if (ziel != null)
        {
            beobachtet = null;
            jagen(ziel);
        }
        else if (beobachtet != null)
        {
            belauern();
        }
        else if (desinteresse == 0 && (tickCount + getId()) % 10 == 0 && !Lebensweise.schlaeft(this))
        {
            herausgefordert = false;
            level().players().stream().filter(p -> p.distanceToSqr(this) < BEMERKT * BEMERKT && taugt(p) && hasLineOfSight(p))
                    .min(Comparator.comparingDouble(this::distanceToSqr)).ifPresent(p -> rudel().forEach(k -> k.bemerkt(p)));
        }
    }

    private boolean taugt(final Player p)
    {
        return p.isAlive() && canAttack(p) && !Russwolke.verbirgt(this, p);
    }

    private void bemerkt(final Player p)
    {
        if (getTarget() == null && beobachtet == null && desinteresse == 0 && !Lebensweise.schlaeft(this))
        {
            beobachtet = p;
            geduld = GEDULD;
            rennt = 0;
            zuletzt = null;
        }
    }

    private void belauern()
    {
        final Player p = beobachtet;
        if (--geduld <= 0 || p.level() != level() || !taugt(p) || distanceToSqr(p) > 32 * 32)
        {
            // Aus den Augen verloren oder langweilig geworden
            verliertInteresse();
            return;
        }
        rennt = eilt(p) ? rennt + 1 : Math.max(0, rennt - 1);
        if (rennt >= ANLAUF || !Config.NETHER_HUND_NUR_RENNENDE.get() && geduld < GEDULD - 60)
        {
            rudel().forEach(k -> k.jagt(p, false));
        }
    }

    private void jagen(final LivingEntity ziel)
    {
        if (herausgefordert || !(ziel instanceof Player p) || !Config.NETHER_HUND_NUR_RENNENDE.get())
        {
            still = 0;
            return;
        }
        still = eilt(p) ? 0 : still + 1;
        if (still >= STILL)
        {
            verliertInteresse();
        }
    }

    /** Sprintet, gleitet oder wird getragen. Wer nur geht, geschoben oder herangezogen wird, eilt nicht. */
    private boolean eilt(final Player p)
    {
        // Wer Busse traegt, den jagen sie nicht. Wer selbst zuschlaegt, den schuetzt das nicht (herausgefordert)
        if (fantasyserver.fremde.inhalt.Fuerstenschatz.traegt(p, fantasyserver.fremde.inhalt.FremdeItems.BUSSSTEIN.get()))
        {
            return false;
        }
        final Vec3 jetzt = p.position();
        final double weg = zuletzt == null ? 0 : jetzt.subtract(zuletzt).horizontalDistance();
        zuletzt = jetzt;
        return p.isSprinting() || p.isFallFlying() || p.isPassenger() && weg > FAHRT;
    }

    private void jagt(final LivingEntity ziel, final boolean trotz)
    {
        if (getTarget() == ziel)
        {
            herausgefordert |= trotz;
            return;
        }
        if (getTarget() != null || !canAttack(ziel))
        {
            return;
        }
        desinteresse = 0;
        beobachtet = null;
        herausgefordert = trotz;
        still = 0;
        zuletzt = null;
        setTarget(ziel);
    }

    /** Das ganze Rudel laesst ab und beachtet eine Weile niemanden. */
    public void verliertInteresse()
    {
        for (final Kettenhund k : rudel())
        {
            k.beobachtet = null;
            k.herausgefordert = false;
            k.still = 0;
            k.desinteresse = DESINTERESSE;
            Ziele.vergessen(k);
            k.getNavigation().stop();
        }
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean getroffen = super.hurt(quelle, menge);
        if (getroffen && !level().isClientSide() && quelle.getEntity() instanceof LivingEntity e && !(e instanceof Kettenhund))
        {
            rudel().forEach(k -> k.jagt(e, true));
        }
        return getroffen;
    }

    // ---------------------------------------------------------------- Kettenzug

    /** Wen die Kette gerade haelt (Client: zum Zeichnen). */
    public Entity gekettet()
    {
        final int id = entityData.get(GEKETTET);
        return id == 0 ? null : level().getEntity(id);
    }

    /** Fuehrt der Zug an dieser Stelle ueber festen, ungefaehrlichen Boden? Geprueft wird ein Block mehr, als er zieht, in voller Breite. */
    public boolean zugSicher(final LivingEntity ziel)
    {
        final Vec3 hin = position().subtract(ziel.position()).multiply(1, 0, 1).normalize();
        final Vec3 quer = new Vec3(-hin.z, 0, hin.x).scale(0.7);
        for (double weit = 0; weit <= ZUG + 1; weit += 0.5)
        {
            for (int seite = -1; seite <= 1; seite++)
            {
                if (!sicher(BlockPos.containing(ziel.position().add(hin.scale(weit)).add(quer.scale(seite)))))
                {
                    return false;
                }
            }
        }
        return true;
    }

    private boolean sicher(final BlockPos fuss)
    {
        for (int y = 1; y >= -3; y--)
        {
            final BlockPos p = fuss.above(y);
            final BlockState s = level().getBlockState(p);
            if (s.getFluidState().is(FluidTags.LAVA) || s.is(BlockTags.FIRE) || s.is(BlockTags.CAMPFIRES) || s.is(Blocks.MAGMA_BLOCK))
            {
                return false;
            }
            if (y <= 0 && !s.getCollisionShape(level(), p).isEmpty())
            {
                return true;
            }
        }
        return false;
    }

    private void ziehen(final LivingEntity ziel)
    {
        final Vec3 hin = position().subtract(ziel.position()).multiply(1, 0, 1);
        final double weit = Math.min(ZUG, hin.length() - 1.5) * (1 - ziel.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
        level().playSound(null, this, FremdeSounds.KETTENHUND_WURF.get(), SoundSource.HOSTILE, 1.2f, 1f);
        entityData.set(GEKETTET, ziel.getId());
        ketteHaengt = KETTE_SICHTBAR;
        if (weit <= 0)
        {
            return;
        }
        // Ein flacher Sprung: Die Luft bremst je Tick um 9 Prozent, nach etwa sieben Ticks ist er wieder am Boden
        final Vec3 schwung = hin.normalize().scale(weit / 5.3);
        ziel.setDeltaMovement(schwung.x, 0.25, schwung.z);
        ziel.hasImpulse = true;
        ziel.hurtMarked = true;
        if (ziel instanceof ServerPlayer p)
        {
            p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(p));
            p.hurtMarked = false;
        }
    }

    /** Holt aus, wirft, reisst zurueck. Wer rechtzeitig hinter eine Ecke kommt, entgeht der Kette. */
    private final class Kettenzug extends Goal
    {
        private int tick;

        Kettenzug()
        {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean erreichbar(final LivingEntity ziel, final double weit)
        {
            return ziel.isAlive() && !ziel.isPassenger() && distanceToSqr(ziel) <= weit * weit && getSensing().hasLineOfSight(ziel) && zugSicher(ziel);
        }

        @Override
        public boolean canUse()
        {
            final LivingEntity ziel = getTarget();
            return kettePause == 0 && ziel != null && !haeltInne() && onGround() && distanceToSqr(ziel) >= KETTE_NAH * KETTE_NAH && erreichbar(ziel, KETTE_WEIT);
        }

        @Override
        public boolean canContinueToUse()
        {
            return tick < KETTE_DAUER && getTarget() != null;
        }

        @Override
        public boolean requiresUpdateEveryTick()
        {
            return true;
        }

        @Override
        public void start()
        {
            tick = 0;
            getNavigation().stop();
            triggerAnim("ausloeser", "kette");
            // Die anderen werfen nicht gleichzeitig
            rudel().forEach(k -> k.kettePause = Math.max(k.kettePause, 50));
            kettePause = KETTE_PAUSE;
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
            if (++tick == AUSHOLEN && !haeltInne() && erreichbar(ziel, KETTE_WEIT + 2))
            {
                ziehen(ziel);
            }
        }
    }

    // ---------------------------------------------------------------- Umkreisen

    /** Zieht seinen Kreis um den Beobachteten oder um einen Gejagten, der stehen geblieben ist. */
    private final class Umkreisen extends Goal
    {
        private int richtung;
        private int neuerWeg;

        Umkreisen()
        {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private LivingEntity mitte()
        {
            return getTarget() == null ? beobachtet : haeltInne() ? getTarget() : null;
        }

        @Override
        public boolean canUse()
        {
            return mitte() != null;
        }

        @Override
        public boolean requiresUpdateEveryTick()
        {
            return true;
        }

        @Override
        public void start()
        {
            richtung = getRandom().nextBoolean() ? 1 : -1;
            neuerWeg = 0;
        }

        @Override
        public void tick()
        {
            final LivingEntity m = mitte();
            if (m == null)
            {
                return;
            }
            getLookControl().setLookAt(m, 30f, 30f);
            if (--neuerWeg > 0)
            {
                return;
            }
            // Ein Stueck vor ihm auf dem Kreis: So laeuft er durch, statt staendig anzukommen und neu anzusetzen
            neuerWeg = 6;
            final double winkel = Math.atan2(getZ() - m.getZ(), getX() - m.getX()) + 0.5 * richtung;
            if (!getNavigation().moveTo(m.getX() + Math.cos(winkel) * KREIS, m.getY(), m.getZ() + Math.sin(winkel) * KREIS, 0.9))
            {
                richtung = -richtung;
            }
        }

        @Override
        public void stop()
        {
            getNavigation().stop();
        }
    }

    // ---------------------------------------------------------------- Klang und Bild

    /** Das Schleifen der Ketten traegt 24 Bloecke weit: Man hoert ihn, bevor man ihn sieht. */
    @Override
    protected void playStepSound(final BlockPos pos, final BlockState block)
    {
        if (++schritte % 2 == 0)
        {
            playSound(FremdeSounds.KETTENHUND_KETTE.get(), 1.5f, 0.85f + getRandom().nextFloat() * 0.3f);
        }
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return FremdeSounds.KETTENHUND_RUF.get();
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.KETTENHUND_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.KETTENHUND_TOD.get();
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new Bewegung<>(this, state -> state.setAndContinue(!state.isMoving() ? DefaultAnimations.IDLE
                : walkAnimation.speed() > 0.8f ? DefaultAnimations.RUN : DefaultAnimations.WALK)));
        controllers.add(Animationen.angriff(this, DefaultAnimations.ATTACK_BITE));
        controllers.add(Animationen.ausloeser(this, "kette", WIRFT));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache()
    {
        return cache;
    }
}
