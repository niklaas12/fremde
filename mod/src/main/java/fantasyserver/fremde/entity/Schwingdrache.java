package fantasyserver.fremde.entity;

import fantasyserver.fremde.drache.Griff;
import fantasyserver.fremde.flug.Flugbann;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

import java.util.Comparator;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Schwingdrache (Das Unbekannte, feindlich, Lindwuermer, docs/fremde/12-drachen.md, Abschnitt 11). Ein Wyvern mit Giftstachel.
 * <ul>
 *     <li>Kreist ueber seinem Nest in den Bergen und stoesst auf Spieler am Boden herab, die unter freiem Himmel stehen
 *     ({@link #bodenbeute}). Der erste Stoss packt zu: Er traegt die Beute hoechstens {@link #TRAGHOEHE} Bloecke hoch und laesst sie fallen.
 *     Ein Treffer auf ihn befreit den Getragenen sofort. Danach packt er {@link #GRIFF_ABKLINGEN} Ticks lang nicht mehr zu, sondern sticht.</li>
 *     <li>Der Stachel vergiftet.</li>
 *     <li>Kommt er von selbst, baut er ein Nest mit einem Jungen ({@link fantasyserver.fremde.drache.SchwingennestBlock}).</li>
 *     <li>Himmelsjaeger: Fliegende verfolgt er wie die Sturmschwinge und belegt sie mit {@link #BANN_SEKUNDEN} Sekunden Flugbann. Er
 *     kommt deshalb ueber beide Spawner, aus dem Flugbann und in den Bergen von selbst.</li>
 *     <li>An bewohnten Orten greift er niemanden an und packt niemanden.</li>
 * </ul>
 */
public class Schwingdrache extends NeutralesWesen implements Himmelsjaeger, Enemy, Griff.Greifer
{
    public static final int TRAGHOEHE = 6;
    public static final int GRIFF_DAUER = 100;
    public static final int GRIFF_ABKLINGEN = 400;
    public static final float GRIFF_SCHADEN = 4f;
    public static final int GIFT = 120;
    public static final int BANN_SEKUNDEN = 20;
    public static final double SUCHWEITE_HIMMEL = 96;
    public static final double SUCHWEITE_BODEN = 40;
    public static final double VERFOLGWEITE = 128;
    public static final double STURZ_WEITE = 28;
    public static final int WARTEN = 200;
    public static final int GEDULD = 400;
    /** So lange verfolgt er den, der ihm das Junge genommen hat. */
    public static final int RAUB_TICKS = 6000;
    /** So hoch ueber dem Nest erscheint er, wenn der normale Spawner ihn ruft. */
    public static final int SPAWN_HOEHE = 8;
    /** So viele Ticks versucht er einen Sturzflug, bevor er wieder aufsteigt (Felsvorsprung im Weg). */
    private static final int STURZ_FRIST = 80;
    private static final double KREIS_RADIUS = 13;
    private static final double KREIS_HOEHE = 11;
    /** Der Getragene haengt so weit unter ihm. */
    private static final double HAENGT = 1.8;
    private static final EntityDataAccessor<Boolean> TRAEGT = SynchedEntityData.defineId(Schwingdrache.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation TRAGEN = RawAnimation.begin().thenLoop("misc.tragen");
    private static final RawAnimation STICH = RawAnimation.begin().thenPlay("attack.stich");

    private UUID gepackt;
    private double startHoehe;
    private int griff;
    private int griffAbklingen;
    private int stossPause = 30;
    private int sturz;
    private int warten;
    private int ohneZiel;
    private int abzug = -1;
    private double winkel;
    private Vec3 nest;
    /** Aus dem Flugbann gerufen: Er zieht nach der Jagd wieder ab, statt zu bleiben. */
    private boolean gerufen;
    private UUID dieb;
    private long diebBis;
    private BlockPos horst;
    private boolean horstGesucht;

    public Schwingdrache(final EntityType<? extends Schwingdrache> type, final Level level)
    {
        super(type, level);
        moveControl = new Flugsteuerung(this);
        setNoGravity(true);
        xpReward = 30;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 90).add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FLYING_SPEED, 1.05).add(Attributes.ATTACK_DAMAGE, 8).add(Attributes.ARMOR, 8)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.7).add(Attributes.FOLLOW_RANGE, SUCHWEITE_HIMMEL);
    }

    @Override
    protected PathNavigation createNavigation(final Level level)
    {
        final FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        return nav;
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(TRAEGT, false);
    }

    /** Keine Ziele aus Goals: Ziel und Flug steuert {@link #customServerAiStep()}. */
    @Override
    protected void registerGoals()
    {
    }

    @Override
    public boolean shouldDespawnInPeaceful()
    {
        return true;
    }

    // ---------------------------------------------------------------- Beute

    /**
     * Beute am Boden: im Ueberlebensmodus, unter freiem Himmel, nicht unter Wasser, nicht auf Friedlich, ohne Himmelssegen und nie an einem
     * bewohnten Ort. Ein Dach ueber dem Kopf rettet.
     */
    public static boolean bodenbeute(final Player p)
    {
        return imFreien(p) && !Ziele.bewohnt(p);
    }

    private static boolean imFreien(final Player p)
    {
        return p.isAlive() && !p.isCreative() && !p.isSpectator() && !p.isPassenger() && !p.isUnderWater() && !Flugbann.fliegt(p)
                && p.level().getDifficulty() != Difficulty.PEACEFUL && !Flugbann.gesegnet(p) && p.level().canSeeSky(p.blockPosition().above());
    }

    /** Wer ihm das Junge genommen hat, ist {@link #RAUB_TICKS} Ticks lang auch zuhause Beute, zu Fuss und im Flug. Ein Dach rettet trotzdem. */
    public boolean diebesbeute(final Player p)
    {
        return p.getUUID().equals(dieb) && level().getGameTime() < diebBis && (imFreien(p)
                || p.isAlive() && Flugbann.fliegt(p) && Flugbann.imFreien(p) && p.level().getDifficulty() != Difficulty.PEACEFUL && !Flugbann.gesegnet(p) && !Flugbann.gefuerchtet(p));
    }

    public boolean jagdbar(final LivingEntity e)
    {
        return !(e instanceof Player p) || Flugbann.beute(p) || bodenbeute(p) || diebesbeute(p);
    }

    private LivingEntity sucheBeute()
    {
        final LivingEntity raeuber = dieb == null ? null : naechster(SUCHWEITE_HIMMEL, this::diebesbeute);
        if (raeuber != null)
        {
            return raeuber;
        }
        final LivingEntity flieger = naechster(SUCHWEITE_HIMMEL, Flugbann::beute);
        return flieger != null ? flieger : naechster(SUCHWEITE_BODEN, p -> bodenbeute(p) && getSensing().hasLineOfSight(p));
    }

    private Player naechster(final double weite, final Predicate<Player> wer)
    {
        return level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(weite), wer).stream()
                .min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    // ---------------------------------------------------------------- Ablauf

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        if (nest == null)
        {
            nest = position();
            // Der Flugbann setzt das Ziel schon beim Rufen
            gerufen = getTarget() != null && !isPersistenceRequired();
            if (!gerufen && !isPersistenceRequired() && !horstGesucht)
            {
                baueNest((ServerLevel) level());
            }
        }
        if (dieb != null && (level().getGameTime() >= diebBis || level().getPlayerByUUID(dieb) instanceof Player p && p.isDeadOrDying()))
        {
            dieb = null;
        }
        stossPause = Math.max(0, stossPause - 1);
        griffAbklingen = Math.max(0, griffAbklingen - 1);
        if (gepackt != null)
        {
            tragen();
            return;
        }
        if (isVehicle() && getFirstPassenger() instanceof Player)
        {
            // Nach dem Laden der Welt weiss er nicht mehr, wen er trug
            loslassen();
        }
        if (abzug >= 0)
        {
            abziehen();
            return;
        }
        LivingEntity ziel = getTarget();
        if (ziel != null && (!ziel.isAlive() || ziel.level() != level() || distanceToSqr(ziel) > VERFOLGWEITE * VERFOLGWEITE))
        {
            setTarget(null);
            ziel = null;
        }
        if (ziel == null && tickCount % 10 == 0)
        {
            ziel = sucheBeute();
            setTarget(ziel);
        }
        if (ziel == null)
        {
            warten = 0;
            if (gerufen && ++ohneZiel > GEDULD)
            {
                abzug = 0;
                return;
            }
            kreisen(nest, KREIS_RADIUS + 5, KREIS_HOEHE + 5, 0.5);
            return;
        }
        ohneZiel = 0;
        if (!jagdbar(ziel))
        {
            // Unter einem Dach oder als Unbeteiligter an einem bewohnten Ort: darueber kreisen, dann aufgeben
            if (++warten > WARTEN)
            {
                aufgeben();
                return;
            }
            kreisen(Flugbann.kreismitte(ziel), KREIS_RADIUS, KREIS_HOEHE + 5, 0.8);
            return;
        }
        warten = 0;
        jagen(ziel);
    }

    private void aufgeben()
    {
        setTarget(null);
        warten = 0;
        stossPause = 100;
        if (gerufen)
        {
            abzug = 0;
        }
    }

    private void jagen(final LivingEntity ziel)
    {
        if (stossPause > 0)
        {
            sturz = 0;
            kreisen(ziel.position(), KREIS_RADIUS, KREIS_HOEHE, 1.2);
            return;
        }
        final boolean fliegt = ziel instanceof Player p && Flugbann.fliegt(p);
        if (Math.sqrt(distanceToSqr(ziel)) > STURZ_WEITE)
        {
            getMoveControl().setWantedPosition(ziel.getX(), ziel.getY() + (fliegt ? 6 : KREIS_HOEHE), ziel.getZ(), 1.6);
            return;
        }
        if (++sturz > STURZ_FRIST)
        {
            stossPause = 60;
            return;
        }
        getMoveControl().setWantedPosition(ziel.getX(), ziel.getY() + (fliegt ? 0.6 : 1.2), ziel.getZ(), 1.6);
        if (!inReichweite(ziel) || !getSensing().hasLineOfSight(ziel))
        {
            return;
        }
        if (fliegt)
        {
            stossen(ziel);
        }
        else if (!(ziel instanceof Player p) || !greifen(p))
        {
            stechen(ziel);
        }
    }

    private void abziehen()
    {
        abzug++;
        getMoveControl().setWantedPosition(getX() + getLookAngle().x * 10, getY() + 14, getZ() + getLookAngle().z * 10, 1.3);
        if (abzug > 120 || getY() > level().getMaxBuildHeight())
        {
            discard();
        }
    }

    private void kreisen(final Vec3 mitte, final double radius, final double hoehe, final double tempo)
    {
        winkel += 0.05;
        getMoveControl().setWantedPosition(mitte.x + Math.cos(winkel) * radius, mitte.y + hoehe, mitte.z + Math.sin(winkel) * radius, tempo);
    }

    public boolean inReichweite(final LivingEntity ziel)
    {
        return getBoundingBox().inflate(0.9).intersects(ziel.getBoundingBox());
    }

    // ---------------------------------------------------------------- Nest

    /** Ein Nest mit einem Jungen auf dem Fels unter ihm, nie an einem bewohnten Ort. @return der Platz oder null */
    public BlockPos baueNest(final ServerLevel level)
    {
        horstGesucht = true;
        for (int i = 0; i < 24; i++)
        {
            final int x = getBlockX() + getRandom().nextInt(17) - 8;
            final int z = getBlockZ() + getRandom().nextInt(17) - 8;
            for (int y = getBlockY(); y > getBlockY() - 24; y--)
            {
                final BlockPos p = new BlockPos(x, y, z);
                if (!level.isLoaded(p) || level.getBlockState(p.below()).canBeReplaced())
                {
                    continue;
                }
                if (level.getBlockState(p).canBeReplaced() && level.getFluidState(p).isEmpty() && level.getBlockState(p.above()).isAir()
                        && level.getBlockState(p.below()).isFaceSturdy(level, p.below(), net.minecraft.core.Direction.UP)
                        && !(level.getBlockState(p.below()).getBlock() instanceof net.minecraft.world.level.block.LeavesBlock) && level.canSeeSky(p)
                        && !fantasyserver.fremde.drache.Graben.bewohnt(level, p.getCenter()))
                {
                    level.setBlockAndUpdate(p, FremdeItems.SCHWINGENNEST.get().defaultBlockState());
                    horst = p;
                    return p;
                }
                break;
            }
        }
        return null;
    }

    /** Jemand hat ihm das Junge genommen. Bis zu seinem Tod oder {@link #RAUB_TICKS} Ticks lang verfolgt er ihn auch an bewohnte Orte. */
    public void beraubt(final Player p)
    {
        dieb = p.getUUID();
        diebBis = level().getGameTime() + RAUB_TICKS;
        stossPause = 40;
        abzug = -1;
        if (canAttack(p))
        {
            setTarget(p);
        }
    }

    /** Zieht er weiter, ohne dass jemand da war, verschwindet auch sein Nest. */
    @Override
    public void remove(final RemovalReason grund)
    {
        if (grund == RemovalReason.DISCARDED && horst != null && level() instanceof ServerLevel sl && sl.isLoaded(horst)
                && sl.getBlockState(horst).is(FremdeItems.SCHWINGENNEST.get()))
        {
            sl.removeBlock(horst, false);
        }
        super.remove(grund);
    }

    @Override
    public void addAdditionalSaveData(final net.minecraft.nbt.CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("HorstGesucht", horstGesucht);
        if (horst != null)
        {
            tag.putLong("Horst", horst.asLong());
        }
    }

    @Override
    public void readAdditionalSaveData(final net.minecraft.nbt.CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        horstGesucht = tag.getBoolean("HorstGesucht");
        horst = tag.contains("Horst") ? BlockPos.of(tag.getLong("Horst")) : null;
    }

    // ---------------------------------------------------------------- Angriffe

    /** Stoss gegen einen Fliegenden: Schaden, Flugbann und Gift. */
    public boolean stossen(final LivingEntity ziel)
    {
        final boolean getroffen = stechen(ziel);
        if (getroffen)
        {
            Flugbann.bannen(ziel, BANN_SEKUNDEN);
        }
        return getroffen;
    }

    /** Sticht im Vorbeiflug zu und steigt wieder auf. */
    public boolean stechen(final LivingEntity ziel)
    {
        stossPause = 60 + getRandom().nextInt(40);
        triggerAnim("ausloeser", "stich");
        level().playSound(null, blockPosition(), FremdeSounds.SCHWINGDRACHE_STICH.get(), SoundSource.HOSTILE, 1.6f, 0.9f + getRandom().nextFloat() * 0.2f);
        final boolean getroffen = doHurtTarget(ziel);
        if (getroffen)
        {
            ziel.addEffect(new MobEffectInstance(MobEffects.POISON, GIFT), this);
        }
        setDeltaMovement(getDeltaMovement().scale(-0.2).add(0, 0.6, 0));
        return getroffen;
    }

    @Override
    public boolean haelt(final Player spieler)
    {
        return gepackt != null && gepackt.equals(spieler.getUUID());
    }

    /**
     * Packt einen Spieler am Boden und nimmt ihn mit in die Luft.
     *
     * @return ob er zugepackt hat (nicht waehrend der Abklingzeit an bewohnten Orten nur den Raeuber seines Jungen)
     */
    public boolean greifen(final Player p)
    {
        if (gepackt != null || griffAbklingen > 0 || Flugbann.fliegt(p) || !bodenbeute(p) && !diebesbeute(p))
        {
            return false;
        }
        // Nie in Schluchten, Schaechten und Hoehleneingaengen: Dort kann niemand dafuer sorgen, dass er sicher landet
        if (!(p instanceof net.minecraft.server.level.ServerPlayer sp) || !fantasyserver.fremde.flug.Landung.sicher(sp))
        {
            return false;
        }
        // Er fasst von oben zu: Steht dort etwas im Weg, sticht er lieber
        final Vec3 ueber = new Vec3(p.getX(), p.getY() + HAENGT, p.getZ());
        if (!level().noCollision(this, getDimensions(getPose()).makeBoundingBox(ueber)))
        {
            return false;
        }
        gepackt = p.getUUID();
        final Vec3 stand = p.position();
        if (!p.startRiding(this, true))
        {
            gepackt = null;
            return false;
        }
        fantasyserver.fremde.flug.Landung.gepackt(sp, stand);
        startHoehe = stand.y;
        setPos(ueber);
        setDeltaMovement(Vec3.ZERO);
        griff = GRIFF_DAUER;
        entityData.set(TRAEGT, true);
        swing(InteractionHand.MAIN_HAND);
        level().playSound(null, blockPosition(), FremdeSounds.SCHWINGDRACHE_GREIFEN.get(), SoundSource.HOSTILE, 2f, 0.9f + getRandom().nextFloat() * 0.2f);
        p.hurt(damageSources().mobAttack(this), GRIFF_SCHADEN);
        return true;
    }

    /** Steigt mit der Beute bis {@link #TRAGHOEHE} Bloecke ueber den Ort des Griffs und laesst sie dort fallen. */
    private void tragen()
    {
        final Player p = level().getPlayerByUUID(gepackt);
        if (p == null || !p.isAlive() || p.isCreative() || p.isSpectator() || p.getVehicle() != this || --griff <= 0
                || p.getY() >= startHoehe + TRAGHOEHE - 0.4 || verticalCollision && !verticalCollisionBelow)
        {
            loslassen();
            return;
        }
        Griff.hinweis(p, GRIFF_DAUER - griff);
        getMoveControl().setWantedPosition(getX(), startHoehe + TRAGHOEHE + HAENGT, getZ(), 0.28);
    }

    /** Oeffnet die Faenge. Der Getragene faellt von dort, wo er gerade ist. */
    public void loslassen()
    {
        if (gepackt != null)
        {
            griffAbklingen = GRIFF_ABKLINGEN;
            stossPause = 70;
        }
        // Erst vergessen, dann absetzen: Solange er haelt, verhindert Griff das Absteigen
        gepackt = null;
        griff = 0;
        entityData.set(TRAEGT, false);
        for (final Entity e : java.util.List.copyOf(getPassengers()))
        {
            e.stopRiding();
            e.resetFallDistance();
            e.setDeltaMovement(Vec3.ZERO);
            if (e instanceof net.minecraft.server.level.ServerPlayer p)
            {
                fantasyserver.fremde.flug.Landung.beginne(p);
            }
        }
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean getroffen = super.hurt(quelle, menge);
        // Jeder Treffer zaehlt, auch der Pfeil eines Freundes
        if (getroffen && gepackt != null && quelle.getEntity() != null && !level().isClientSide())
        {
            loslassen();
        }
        return getroffen;
    }

    /** Wer ihn trifft, wird sein Ziel, wenn er ihn jagen darf. Sonst laesst er sich nicht reizen. */
    @Override
    public void setLastHurtByMob(final LivingEntity angreifer)
    {
        super.setLastHurtByMob(angreifer);
        if (angreifer != null && angreifer != this && canAttack(angreifer) && jagdbar(angreifer))
        {
            setTarget(angreifer);
            abzug = -1;
        }
    }

    // ---------------------------------------------------------------- Der Getragene

    @Override
    protected void positionRider(final Entity wer, final MoveFunction setze)
    {
        final double y = getY() - HAENGT;
        setze.accept(wer, getX(), gepackt == null ? y : Math.min(y, startHoehe + TRAGHOEHE), getZ());
    }

    @Override
    public Vec3 getDismountLocationForPassenger(final LivingEntity wer)
    {
        final Vec3 v = wer.position();
        return level().noCollision(wer, wer.getDimensions(wer.getPose()).makeBoundingBox(v)) ? v : position();
    }

    /** Der Getragene darf ihn schlagen, obwohl er an ihm haengt. */
    @Override
    public boolean canRiderInteract()
    {
        return true;
    }

    // ---------------------------------------------------------------- Flug

    @Override
    public void tick()
    {
        super.tick();
        if (level().isClientSide() && !onGround() && tickCount % 22 == 0)
        {
            level().playLocalSound(getX(), getY(), getZ(), FremdeSounds.SCHWINGDRACHE_SCHWINGEN.get(), SoundSource.HOSTILE, 1.5f,
                    0.8f + getRandom().nextFloat() * 0.2f, false);
        }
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

    @Override
    public boolean isPushedByFluid()
    {
        return false;
    }

    /** Schwingen und Schwanz ragen weit ueber die Trefferflaeche hinaus. */
    @Override
    public AABB getBoundingBoxForCulling()
    {
        return getBoundingBox().inflate(4, 1, 4);
    }

    @Override
    protected float getSoundVolume()
    {
        return 2.5f;
    }

    @Override
    public int getAmbientSoundInterval()
    {
        return 220;
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new Bewegung<>(this, 5, state -> {
            if (entityData.get(TRAEGT))
            {
                return state.setAndContinue(TRAGEN);
            }
            if (!onGround())
            {
                return state.setAndContinue(DefaultAnimations.FLY);
            }
            return state.setAndContinue(state.isMoving() ? DefaultAnimations.WALK : DefaultAnimations.IDLE);
        }));
        controllers.add(Animationen.angriff(this, DefaultAnimations.ATTACK_STRIKE));
        controllers.add(Animationen.ausloeser(this, "stich", STICH));
    }

    // ---------------------------------------------------------------- Fuer den Test

    public int stossPause()
    {
        return stossPause;
    }

    public int griffAbklingen()
    {
        return griffAbklingen;
    }

    public int warten()
    {
        return warten;
    }

    public boolean ziehtAb()
    {
        return abzug >= 0;
    }
}
