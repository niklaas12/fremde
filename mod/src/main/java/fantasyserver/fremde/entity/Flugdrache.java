package fantasyserver.fremde.entity;

import fantasyserver.fremde.drache.Schulter;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

import java.util.EnumSet;

/**
 * Flugdrache (Grenzland, passiv; docs/fremde/12-drachen.md, Abschnitt 4). Vorbild ist die echte Gleitechse Draco.
 * <ul>
 *     <li>Laeuft Staemme hinauf, haftet eine Weile daran und gleitet dann davon. Erschreckt springt er vom Stamm oder von der Kante ab.
 *     Er steigt nie von selbst, faellt nur langsam und nimmt keinen Fallschaden.</li>
 *     <li>Zaehmen mit Spinnenauge oder Glutstaub (1 zu 3). Zahm steigt er auf die Schulter: siehe {@link Schulter}. Dort sitzt er als
 *     Passagier des Spielers, ist unverwundbar und nicht anklickbar.</li>
 * </ul>
 */
public class Flugdrache extends Begleiter
{
    public static final int FREI = 0;
    public static final int KLETTERT = 1;
    public static final int HAFTET = 2;
    /** So schnell sinkt er hoechstens (Bloecke je Tick), und so schnell kommt er dabei voran. */
    public static final double SINKEN = 0.1;
    public static final double GLEITTEMPO = 0.3;
    /** Ab so vielen freien Bloecken unter der Kante gleitet er los. */
    public static final int TIEFE = 3;
    public static final double SCHRECK_WEITE = 5.0;
    /** Neigung des Blicks, ab der Schleichen ihn von der Schulter setzt. */
    public static final float BODENBLICK = 60f;

    private static final RawAnimation KLETTERN = RawAnimation.begin().thenLoop("misc.klettern");
    private static final RawAnimation HAFTEN = RawAnimation.begin().thenLoop("misc.haften");
    private static final EntityDataAccessor<Integer> HALTUNG = SynchedEntityData.defineId(Flugdrache.class, EntityDataSerializers.INT);

    private Vec3 gleitRichtung;
    private int gleitTicks;
    private int haftTicks;
    private Direction wand = Direction.NORTH;
    private boolean absetzenBereit;

    public Flugdrache(final EntityType<? extends Flugdrache> type, final Level level)
    {
        super(type, level);
        xpReward = 2;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Animal.createMobAttributes().add(Attributes.MAX_HEALTH, 6).add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(HALTUNG, FREI);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(2, new PanicGoal(this, 1.6));
        goalSelector.addGoal(3, new AvoidEntityGoal<>(this, Player.class, 6f, 1.3, 1.6, p -> p instanceof Player s && erschreckt(s)));
        goalSelector.addGoal(4, new TemptGoal(this, 1.1, this::zaehmfutter, false));
        goalSelector.addGoal(5, new FollowOwnerGoal(this, 1.2, 6f, 2f));
        goalSelector.addGoal(6, new BreedGoal(this, 1.0));
        goalSelector.addGoal(7, new Klettern(this));
        goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
    }

    @Override
    protected boolean zaehmfutter(final ItemStack stack)
    {
        return stack.is(Items.SPIDER_EYE) || stack.is(FremdeItems.GLUTSTAUB.get());
    }

    @Override
    public boolean isFood(final ItemStack stack)
    {
        return zaehmfutter(stack);
    }

    public int haltung()
    {
        return entityData.get(HALTUNG);
    }

    private void setzeHaltung(final int wert)
    {
        entityData.set(HALTUNG, wert);
    }

    public boolean gleitet()
    {
        return gleitRichtung != null;
    }

    /** Vor wem ein wilder Flugdrache Reissaus nimmt: nicht vor Schleichenden und nicht vor Futter. */
    public boolean erschreckt(final Player p)
    {
        return !isTame() && !p.isCreative() && !p.isSpectator() && !p.isShiftKeyDown() && !zaehmfutter(p.getMainHandItem()) && !zaehmfutter(p.getOffhandItem());
    }

    // ---------------------------------------------------------------- Klettern, Haften, Gleiten

    /** Am Stamm haengt er ohne Gewicht. */
    @Override
    public boolean isNoGravity()
    {
        return haltung() != FREI || super.isNoGravity();
    }

    @Override
    public boolean causeFallDamage(final float tiefe, final float faktor, final DamageSource quelle)
    {
        return false;
    }

    /** Haelt sich an der Wand in dieser Richtung fest, danach gleitet er davon. */
    public void hafte(final Direction richtung, final int ticks)
    {
        gleitRichtung = null;
        wand = richtung;
        haftTicks = ticks;
        getNavigation().stop();
        setDeltaMovement(Vec3.ZERO);
        setzeHaltung(HAFTET);
    }

    /** Springt ab und gleitet in diese Richtung, bis er landet oder gegen einen Stamm stoesst. */
    public void gleite(final Vec3 richtung)
    {
        final Vec3 r = richtung.multiply(1, 0, 1);
        gleitRichtung = r.lengthSqr() < 1.0E-4 ? Vec3.directionFromRotation(0, getYRot()) : r.normalize();
        gleitTicks = 0;
        haftTicks = 0;
        setzeHaltung(FREI);
        getNavigation().stop();
        setDeltaMovement(gleitRichtung.x * GLEITTEMPO, 0.36, gleitRichtung.z * GLEITTEMPO);
        hasImpulse = true;
        level().playSound(null, blockPosition(), FremdeSounds.FLUGDRACHE_GLEITEN.get(), SoundSource.NEUTRAL, 0.6f, 1f);
    }

    /** Geht es in dieser Richtung hinter der Kante mindestens {@link #TIEFE} Bloecke hinunter? */
    public boolean kante(final Vec3 richtung)
    {
        final Vec3 r = richtung.multiply(1, 0, 1).normalize().scale(2);
        final BlockPos p = BlockPos.containing(getX() + r.x, getY() + 0.1, getZ() + r.z);
        for (int i = 0; i <= TIEFE; i++)
        {
            final BlockPos q = p.below(i);
            if (!level().getBlockState(q).getCollisionShape(level(), q).isEmpty() || !level().getFluidState(q).isEmpty())
            {
                return false;
            }
        }
        return true;
    }

    private boolean stamm(final BlockPos p)
    {
        return level().getBlockState(p).is(BlockTags.LOGS);
    }

    private void blickeNach(final Vec3 r)
    {
        final float gier = (float) (Mth.atan2(-r.x, r.z) * Mth.RAD_TO_DEG);
        setYRot(gier);
        yBodyRot = gier;
        yHeadRot = gier;
    }

    @Override
    public void aiStep()
    {
        if (!level().isClientSide() && !isPassenger() && isEffectiveAi())
        {
            bewege();
        }
        super.aiStep();
    }

    private void bewege()
    {
        if (haftTicks > 0)
        {
            setDeltaMovement(Vec3.ZERO);
            blickeNach(Vec3.atLowerCornerOf(wand.getNormal()));
            if (!stamm(blockPosition().relative(wand)))
            {
                haftTicks = 0;
                setzeHaltung(FREI);
            }
            else if (--haftTicks == 0)
            {
                gleite(Vec3.atLowerCornerOf(wand.getOpposite().getNormal()).yRot((random.nextFloat() - 0.5f) * 2f));
            }
            return;
        }
        if (gleitRichtung != null)
        {
            gleitTicks++;
            final boolean gelandet = gleitTicks > 4 && (onGround() || horizontalCollision) || isInWater() || gleitTicks > 400;
            if (!gelandet)
            {
                final double y = getDeltaMovement().y;
                setDeltaMovement(gleitRichtung.x * GLEITTEMPO, Math.max(y, -SINKEN), gleitRichtung.z * GLEITTEMPO);
                blickeNach(gleitRichtung);
                return;
            }
            final Direction vorn = Direction.getNearest(gleitRichtung.x, 0, gleitRichtung.z);
            gleitRichtung = null;
            // Gegen einen Stamm geglitten: Er haelt sich fest
            if (!onGround() && stamm(blockPosition().relative(vorn)))
            {
                hafte(vorn, 60 + random.nextInt(140));
            }
            return;
        }
        if (haltung() == FREI && !onGround() && !isInWater() && getDeltaMovement().y < -SINKEN)
        {
            setDeltaMovement(getDeltaMovement().x, -SINKEN, getDeltaMovement().z);
        }
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        if (tickCount % 5 == 0 && !isTame() && !gleitet() && (haltung() == HAFTET || onGround()))
        {
            final Player p = level().getNearestPlayer(getX(), getY(), getZ(), SCHRECK_WEITE, e -> e instanceof Player s && erschreckt(s));
            if (p != null)
            {
                fliehe(p);
            }
        }
    }

    /**
     * Gleitet vor jemandem davon, wenn er am Stamm haengt oder an einer Kante sitzt.
     *
     * @return ob er abgesprungen ist
     */
    public boolean fliehe(final Entity vor)
    {
        final Vec3 weg = position().subtract(vor.position()).multiply(1, 0, 1);
        if (haltung() == HAFTET)
        {
            // Nie durch den Stamm: Zeigt der Fluchtweg zur Rinde, springt er seitlich ab
            final Vec3 rinde = Vec3.atLowerCornerOf(wand.getNormal());
            final double zur = weg.normalize().dot(rinde);
            gleite(zur > -0.2 ? weg.normalize().subtract(rinde.scale(zur + 0.5)) : weg);
            return true;
        }
        if (onGround() && kante(weg))
        {
            gleite(weg);
            return true;
        }
        return false;
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean getroffen = super.hurt(quelle, menge);
        if (getroffen && !level().isClientSide() && isAlive() && haltung() == HAFTET && quelle.getEntity() != null)
        {
            fliehe(quelle.getEntity());
        }
        return getroffen;
    }

    // ---------------------------------------------------------------- Schulter

    public boolean aufSchulter()
    {
        return getVehicle() instanceof Player;
    }

    @Override
    public InteractionResult mobInteract(final Player spieler, final InteractionHand hand)
    {
        if (isTame() && isOwnedBy(spieler) && spieler.isShiftKeyDown() && hand == InteractionHand.MAIN_HAND && spieler.getItemInHand(hand).isEmpty())
        {
            if (spieler instanceof ServerPlayer sp)
            {
                Schulter.steigAuf(this, sp);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(spieler, hand);
    }

    /** Vor dem Aufsteigen: Sitzen, Haften und Gleiten enden. */
    public void bereitmachen()
    {
        setOrderedToSit(false);
        setInSittingPose(false);
        getNavigation().stop();
        gleitRichtung = null;
        haftTicks = 0;
        setzeHaltung(FREI);
        // Zum Aufsteigen wird geschlichen und nach unten gesehen. Erst danach zaehlt dieselbe Geste als Absetzen
        absetzenBereit = false;
    }

    @Override
    protected boolean isImmobile()
    {
        return super.isImmobile() || aufSchulter();
    }

    @Override
    public boolean isPickable()
    {
        return !aufSchulter() && super.isPickable();
    }

    @Override
    public boolean canBeSeenAsEnemy()
    {
        return !aufSchulter() && super.canBeSeenAsEnemy();
    }

    @Override
    public boolean isInvulnerableTo(final DamageSource quelle)
    {
        return aufSchulter() && !quelle.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || super.isInvulnerableTo(quelle);
    }

    /** Linke Schulter, ein wenig hinter dem Kopf, damit er in der Ich-Ansicht nicht im Bild sitzt. Wandert mit, wenn der Spieler sich duckt. */
    @Override
    public Vec3 getVehicleAttachmentPoint(final Entity traeger)
    {
        if (!(traeger instanceof Player p))
        {
            return super.getVehicleAttachmentPoint(traeger);
        }
        final double g = p.yBodyRot * Mth.DEG_TO_RAD;
        final double breite = p.getBbWidth() / 0.6;
        final Vec3 links = new Vec3(Math.cos(g), 0, Math.sin(g)).scale(0.36 * breite);
        final Vec3 hinten = new Vec3(Math.sin(g), 0, -Math.cos(g)).scale(0.08 * breite);
        final Vec3 platz = p.position().add(links).add(hinten).add(0, p.getBbHeight() * 0.77, 0);
        return p.getPassengerRidingPosition(this).subtract(platz);
    }

    @Override
    public void rideTick()
    {
        super.rideTick();
        if (getVehicle() instanceof Player p)
        {
            setYRot(p.yBodyRot);
            yBodyRot = p.yBodyRot;
            yHeadRot = p.yBodyRot;
            if (p instanceof ServerPlayer sp)
            {
                aufSchulterTick(sp);
            }
        }
    }

    private void aufSchulterTick(final ServerPlayer sp)
    {
        final boolean geste = sp.isShiftKeyDown() && sp.getXRot() > BODENBLICK;
        absetzenBereit |= !geste;
        if (!sp.isAlive() || sp.isSpectator() || sp.isSleeping() || geste && absetzenBereit)
        {
            stopRiding();
        }
        else if (tickCount % Schulter.SICHERN == 0)
        {
            Schulter.sichere(this, sp);
        }
    }

    @Override
    public void removeVehicle()
    {
        final Entity traeger = getVehicle();
        super.removeVehicle();
        if (traeger instanceof ServerPlayer sp && getVehicle() == null)
        {
            Schulter.abgestiegen(this, sp);
        }
    }

    // ---------------------------------------------------------------- Nachwuchs, Bewegung

    @Override
    public boolean canMate(final Animal anderes)
    {
        return anderes instanceof Flugdrache f && isTame() && f.isTame() && super.canMate(anderes);
    }

    @Override
    public AgeableMob getBreedOffspring(final ServerLevel level, final AgeableMob partner)
    {
        final Flugdrache junges = FremdeEntities.FLUGDRACHE.get().create(level);
        if (junges != null && getOwnerUUID() != null)
        {
            junges.setOwnerUUID(getOwnerUUID());
            junges.setTame(true, true);
        }
        return junges;
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new Bewegung<>(this, state -> {
            if (aufSchulter())
            {
                return state.setAndContinue(DefaultAnimations.IDLE);
            }
            if (isInSittingPose())
            {
                return state.setAndContinue(DefaultAnimations.SIT);
            }
            if (haltung() != FREI)
            {
                return state.setAndContinue(haltung() == KLETTERT ? KLETTERN : HAFTEN);
            }
            if (!onGround() && !isInWater())
            {
                return state.setAndContinue(DefaultAnimations.FLY);
            }
            return state.setAndContinue(state.isMoving() ? DefaultAnimations.WALK : DefaultAnimations.IDLE);
        }));
    }

    /** Sucht einen Stamm, laeuft ihn hinauf und haftet oben. */
    static class Klettern extends Goal
    {
        static final int SUCHWEITE = 8;
        static final int HOEHE = 6;
        static final int DAUER = 300;
        private final Flugdrache tier;
        private BlockPos stamm;
        private Direction richtung;
        private int ticks;
        private double startY;

        Klettern(final Flugdrache tier)
        {
            this.tier = tier;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse()
        {
            return !tier.isTame() && tier.onGround() && !tier.gleitet() && tier.haltung() == FREI && tier.random.nextInt(reducedTickDelay(120)) == 0 && suche();
        }

        /** Ein mindestens drei Bloecke hoher Stamm mit freier Seite, vor der man stehen kann. */
        boolean suche()
        {
            for (int i = 0; i < 24; i++)
            {
                final BlockPos p = tier.blockPosition().offset(tier.random.nextInt(2 * SUCHWEITE + 1) - SUCHWEITE, 0, tier.random.nextInt(2 * SUCHWEITE + 1) - SUCHWEITE);
                if (!tier.stamm(p) || !tier.stamm(p.above()) || !tier.stamm(p.above(2)))
                {
                    continue;
                }
                for (final Direction d : Direction.Plane.HORIZONTAL.shuffledCopy(tier.random))
                {
                    final BlockPos davor = p.relative(d.getOpposite());
                    if (tier.level().getBlockState(davor).getCollisionShape(tier.level(), davor).isEmpty()
                            && tier.level().getBlockState(davor.above()).getCollisionShape(tier.level(), davor.above()).isEmpty())
                    {
                        stamm = p;
                        richtung = d;
                        return true;
                    }
                }
            }
            return false;
        }

        @Override
        public boolean canContinueToUse()
        {
            return ticks < DAUER && !tier.gleitet() && tier.haltung() != HAFTET && !tier.isTame() && tier.stamm(stamm);
        }

        @Override
        public boolean requiresUpdateEveryTick()
        {
            return true;
        }

        @Override
        public void start()
        {
            ticks = 0;
            startY = tier.getY();
            final BlockPos davor = stamm.relative(richtung.getOpposite());
            tier.getNavigation().moveTo(davor.getX() + 0.5, davor.getY(), davor.getZ() + 0.5, 0, 1.1);
        }

        @Override
        public void tick()
        {
            ticks++;
            final BlockPos davor = stamm.relative(richtung.getOpposite());
            final double dx = davor.getX() + 0.5 - tier.getX();
            final double dz = davor.getZ() + 0.5 - tier.getZ();
            if (tier.haltung() == FREI)
            {
                if (dx * dx + dz * dz > 0.36)
                {
                    if (tier.getNavigation().isDone())
                    {
                        ticks = tier.onGround() ? DAUER : ticks;
                    }
                    return;
                }
                tier.getNavigation().stop();
                tier.setzeHaltung(KLETTERT);
            }
            // Zur Rinde ruecken und hinauf, bis der Stamm oder der freie Platz endet
            final double nah = 0.5 - tier.getBbWidth() / 2 - 0.02;
            tier.setDeltaMovement(Mth.clamp(dx + richtung.getStepX() * nah, -0.1, 0.1), 0.12, Mth.clamp(dz + richtung.getStepZ() * nah, -0.1, 0.1));
            tier.blickeNach(Vec3.atLowerCornerOf(richtung.getNormal()));
            final BlockPos hier = tier.blockPosition();
            final BlockPos darueber = hier.above();
            final boolean oben = !tier.stamm(darueber.relative(richtung)) || !tier.level().getBlockState(darueber).getCollisionShape(tier.level(), darueber).isEmpty();
            if (oben && tier.getY() - hier.getY() > 0.4 || tier.getY() - startY >= HOEHE)
            {
                tier.hafte(richtung, 100 + tier.random.nextInt(200));
            }
        }

        @Override
        public void stop()
        {
            if (tier.haltung() == KLETTERT)
            {
                tier.setzeHaltung(FREI);
            }
        }
    }
}
