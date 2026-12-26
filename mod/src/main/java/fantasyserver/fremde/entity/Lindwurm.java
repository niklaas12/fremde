package fantasyserver.fremde.entity;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.drache.Griff;
import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.spawn.Ruhe;
import fantasyserver.fremde.zivil.Zivilisation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.SmoothSwimmingLookControl;
import net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.AmphibiousPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.decoration.LeashFenceKnotEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.UUID;

/**
 * Lindwurm (Tiefe Fremde, feindlich, Lindwuermer, docs/fremde/12-drachen.md, Abschnitt 11). Ein fluegelloser Drache, der in Suempfen und
 * grossen Seen lauert.
 * <ul>
 *     <li>Jagt, wer im Wasser ist oder im Boot sitzt. Er packt zu und schleppt seine Beute ans naechste Ufer, das Boot gleich mit. Wer ihn
 *     trifft, kommt frei. Danach packt er {@link #GRIFF_ABKLINGEN} Ticks lang nicht mehr zu. Ohne Ufer in {@link #UFER_SUCHE} Bloecken
 *     beisst er nur.</li>
 *     <li>Im Wasser ist er schnell und gepanzert ({@link #WASSER_PANZER}), an Land langsam und verwundbar. Dort kaempft er hoechstens
 *     {@link #LANDZEIT} Ticks und kriecht dann zurueck ins Wasser.</li>
 *     <li><b>Koeder</b> (Sage von Klagenfurt): Ein Rind, an einem Zaun angeleint, lockt ihn aus {@link #KOEDER_WEITE} Bloecken an Land.
 *     Dort frisst er es {@link #FRESSEN} Ticks lang und ist danach {@link #SATT} Ticks satt.</li>
 *     <li>Satt laesst er sich mit Rindfleisch zaehmen ({@link #mobInteract}).</li>
 *     <li>An bewohnten Orten greift er keinen Spieler an und holt keine Koeder.</li>
 * </ul>
 */
public class Lindwurm extends Monster implements GeoEntity, FremdWesen, Griff.Greifer
{
    /** Was ihn anlockt, wenn es an einem Zaun angeleint ist. */
    public static final TagKey<EntityType<?>> KOEDER = TagKey.create(Registries.ENTITY_TYPE, Fremde.id("lindwurm_koeder"));
    public static final double KOEDER_WEITE = 48;
    public static final int FRESSEN = 240;
    /** Zwei Spieltage. */
    public static final int SATT = 48000;
    /** So viele Stuecke Rindfleisch zaehmen einen Satten. */
    public static final int HAPPEN = 5;
    public static final int GRIFF_DAUER = 240;
    public static final int GRIFF_ABKLINGEN = 240;
    public static final float GRIFF_SCHADEN = 2f;
    public static final int BISS_ABKLINGEN = 36;
    public static final int UFER_SUCHE = 28;
    public static final int LANDZEIT = 500;
    /** Zusaetzliche Ruestung, solange er im Wasser ist. */
    public static final double WASSER_PANZER = 14;
    /** So nah muss jemand an Land sein, damit er ihn dort von sich aus angreift. */
    public static final double LAND_WEITE = 8;
    /** Der Gehaltene haengt so weit vor ihm im Maul. */
    private static final double MAUL = 1.5;
    private static final int WEG_TAKT = 8;
    private static final int RUECKZUG_FRIST = 800;
    private static final net.minecraft.resources.ResourceLocation PANZER = Fremde.id("lindwurm_wasser");
    private static final EntityDataAccessor<Boolean> LAUERT = SynchedEntityData.defineId(Lindwurm.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> FRISST = SynchedEntityData.defineId(Lindwurm.class, EntityDataSerializers.BOOLEAN);
    static final RawAnimation LAUERN = RawAnimation.begin().thenLoop("misc.lauern");
    private static final RawAnimation KAUEN = RawAnimation.begin().thenLoop("misc.fressen");
    private static final RawAnimation PACKEN = RawAnimation.begin().thenPlay("attack.packen");
    private static final RawAnimation BISS = RawAnimation.begin().thenPlay("attack.bite");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private UUID gepackt;
    private Boat boot;
    private Vec3 ufer;
    private int griff;
    private int griffAbklingen;
    private int bissAbklingen;
    private int landzeit;
    private int rueckzug;
    private int fressen;
    private int satt;
    private int gefuettert;
    private LivingEntity koeder;
    private BlockPos wasser;

    public Lindwurm(final EntityType<? extends Lindwurm> type, final Level level)
    {
        super(type, level);
        moveControl = new SmoothSwimmingMoveControl(this, 85, 10, 0.1f, 0.2f, true);
        lookControl = new SmoothSwimmingLookControl(this, 20);
        setPathfindingMalus(PathType.WATER, 0f);
        setPathfindingMalus(PathType.WATER_BORDER, 0f);
        xpReward = 30;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 100).add(Attributes.MOVEMENT_SPEED, 0.5)
                .add(Attributes.ATTACK_DAMAGE, 9).add(Attributes.ARMOR, 2).add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
                .add(Attributes.FOLLOW_RANGE, 28).add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override
    protected PathNavigation createNavigation(final Level level)
    {
        return new AmphibiousPathNavigation(this, level);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(LAUERT, false);
        builder.define(FRISST, false);
    }

    @Override
    protected void registerGoals()
    {
        // Kein FloatGoal: Er sinkt auf den Grund und lauert dort
        goalSelector.addGoal(1, new WurmGoal());
        goalSelector.addGoal(5, new RandomSwimmingGoal(this, 0.7, 160));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, this::beute));
    }

    // ---------------------------------------------------------------- Beute

    /** Wer im Wasser oder im Boot ist, und an Land, wer ihm zu nahe kommt. Nie jemand an einem bewohnten Ort. */
    public boolean beute(final LivingEntity e)
    {
        if (e instanceof Player p && (p.isCreative() || p.isSpectator() || Ziele.bewohnt(p) || zutraulich(p)))
        {
            return false;
        }
        return imWasser(e) || !isInWater() && rueckzug <= 0 && distanceToSqr(e) <= LAND_WEITE * LAND_WEITE;
    }

    /** Satt laesst er jeden heran, der ihm Rindfleisch hinhaelt und ihn nicht verletzt hat. */
    public boolean zutraulich(final Player p)
    {
        return satt > 0 && getLastHurtByMob() != p && (p.getMainHandItem().is(Items.BEEF) || p.getOffhandItem().is(Items.BEEF));
    }

    /** Wer den Satten weiter fuettert, dem gehoert er nach {@link #HAPPEN} Stuecken Rindfleisch (docs/fremde/13-echte-drachen.md, Abschnitt 17). */
    @Override
    protected InteractionResult mobInteract(final Player p, final InteractionHand hand)
    {
        final ItemStack stack = p.getItemInHand(hand);
        if (!stack.is(Items.BEEF))
        {
            return super.mobInteract(p, hand);
        }
        if (!(level() instanceof ServerLevel sl))
        {
            return InteractionResult.CONSUME;
        }
        if (!zutraulich(p) || getTarget() != null)
        {
            p.displayClientMessage(Component.translatable("verwandter.fremde.lindwurm.hungrig"), true);
            return InteractionResult.SUCCESS;
        }
        stack.consume(1, p);
        gefuettert++;
        sl.playSound(null, blockPosition(), FremdeSounds.LINDWURM_FRESSEN.get(), SoundSource.NEUTRAL, 1f, 1f);
        if (gefuettert < HAPPEN)
        {
            sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 1.4, getZ(), 6, 0.8, 0.4, 0.8, 0);
            p.displayClientMessage(Component.translatable("verwandter.fremde.lindwurm.happen", gefuettert, HAPPEN), true);
            return InteractionResult.SUCCESS;
        }
        final Verwandter v = Verwandter.bringe(sl, Verwandter.Art.LINDWURM, false, position(), getYRot(), p);
        if (v != null)
        {
            v.setCustomName(getCustomName());
            discard();
            p.displayClientMessage(Component.translatable("verwandter.fremde.lindwurm.zahm").withStyle(net.minecraft.ChatFormatting.GOLD), false);
        }
        return InteractionResult.SUCCESS;
    }

    private static boolean imWasser(final LivingEntity e)
    {
        return e.isInWater() || e.getVehicle() instanceof Boat;
    }

    /** Im Wasser verfolgt er niemanden an Land, und auf dem Rueckzug laesst er sich nicht aufhalten. */
    @Override
    public void setTarget(final LivingEntity ziel)
    {
        if (ziel instanceof Player p && !level().isClientSide() && (Ziele.bewohnt(p) || zutraulich(p)) || ziel != null && rueckzug > 0 && !imWasser(ziel))
        {
            return;
        }
        super.setTarget(ziel);
    }

    // ---------------------------------------------------------------- Griff

    @Override
    public boolean haelt(final Player spieler)
    {
        return gepackt != null && gepackt.equals(spieler.getUUID());
    }

    /** Ob er gerade dieses Boot schleppt. */
    public boolean schleppt(final Boat welches)
    {
        return boot != null && boot == welches;
    }

    private boolean haeltJemanden()
    {
        return gepackt != null || boot != null;
    }

    /**
     * Packt einen Schwimmer oder das Boot, in dem jemand sitzt, und sucht das naechste Ufer.
     *
     * @return ob er zugepackt hat (nicht waehrend der Abklingzeit, nicht ohne Ufer und nicht an bewohnten Orten)
     */
    public boolean packen(final Player spieler)
    {
        if (haeltJemanden() || griffAbklingen > 0 || !(level() instanceof ServerLevel sl) || !beute(spieler))
        {
            return false;
        }
        final Vec3 ort = ufer(sl, this, UFER_SUCHE);
        if (ort == null)
        {
            // Kein Ufer in der Naehe: Die naechsten Bisse sucht er nicht wieder
            griffAbklingen = GRIFF_ABKLINGEN / 4;
            return false;
        }
        if (spieler.getVehicle() instanceof Boat b)
        {
            boot = b;
        }
        else
        {
            gepackt = spieler.getUUID();
            if (!spieler.startRiding(this, true))
            {
                gepackt = null;
                return false;
            }
        }
        ufer = ort;
        griff = GRIFF_DAUER;
        triggerAnim("ausloeser", "packen");
        level().playSound(null, blockPosition(), FremdeSounds.LINDWURM_PACKEN.get(), SoundSource.HOSTILE, 1.6f, 1f);
        return true;
    }

    public void loslassen()
    {
        if (haeltJemanden())
        {
            griffAbklingen = GRIFF_ABKLINGEN;
        }
        // Erst vergessen, dann absetzen: Solange er haelt, verhindert Griff das Absteigen
        gepackt = null;
        boot = null;
        ufer = null;
        griff = 0;
        ejectPassengers();
    }

    private void halten()
    {
        griff--;
        final Entity opfer = boot != null ? boot : level().getPlayerByUUID(gepackt);
        final boolean gueltig = boot != null ? !boot.isRemoved() && boot.isVehicle() && distanceToSqr(boot) < 144
                : opfer instanceof Player p && p.isAlive() && !p.isCreative() && !p.isSpectator() && p.getVehicle() == this;
        if (!gueltig || griff <= 0)
        {
            loslassen();
            return;
        }
        final Player beute = opfer instanceof Player p ? p : opfer.getFirstPassenger() instanceof Player p ? p : null;
        if (beute != null)
        {
            Griff.hinweis(beute, GRIFF_DAUER - griff);
        }
        if (boot != null)
        {
            ziehen(boot);
        }
        else if (griff % 20 == 0)
        {
            opfer.hurt(damageSources().mobAttack(this), GRIFF_SCHADEN);
        }
        // An Land angekommen: Er spuckt die Beute aus und kaempft dort weiter
        if (haeltJemanden() && !isInWater() && onGround())
        {
            absetzen();
        }
    }

    /** Zieht ein Boot hinter sich her. Der Spieler darin steuert es selbst, deshalb kommt der Zug als Bewegung bei ihm an. */
    public void ziehen(final Boat b)
    {
        final Vec3 zu = position().subtract(b.position());
        final double abstand = zu.horizontalDistance();
        final Vec3 zug = abstand > 1.6 ? new Vec3(zu.x, 0, zu.z).normalize().scale(Math.min(0.45, 0.12 * abstand)) : Vec3.ZERO;
        b.setDeltaMovement(zug.x, b.getDeltaMovement().y, zug.z);
        b.hurtMarked = true;
    }

    private void absetzen()
    {
        final Player p = boot != null ? boot.getPassengers().stream().filter(Player.class::isInstance).map(Player.class::cast).findFirst().orElse(null)
                : level().getPlayerByUUID(gepackt);
        final Boat b = boot;
        loslassen();
        if (b != null)
        {
            b.ejectPassengers();
        }
        if (p != null)
        {
            setTarget(p);
            beissen(p);
        }
    }

    /**
     * Das naechste Ufer um ihn herum: fester, trockener Boden auf Hoehe des Wasserspiegels oder einen Block darueber, auf dem er Platz hat.
     *
     * @return der Platz oder null
     */
    public static Vec3 ufer(final ServerLevel level, final Entity wurm, final int weite)
    {
        final double spiegel = Seehals.spiegel(level, wurm.getBlockX(), wurm.getY(), wurm.getBlockZ());
        if (Double.isNaN(spiegel))
        {
            return null;
        }
        final int hoehe = Mth.floor(spiegel) + 1;
        for (int r = 2; r <= weite; r++)
        {
            Vec3 bester = null;
            double kurz = Double.MAX_VALUE;
            for (int i = -r; i <= r; i++)
            {
                for (final int[] d : new int[][] {{i, -r}, {i, r}, {-r, i}, {r, i}})
                {
                    final Vec3 v = trocken(level, wurm, wurm.getBlockX() + d[0], hoehe, wurm.getBlockZ() + d[1]);
                    if (v != null && v.distanceToSqr(wurm.position()) < kurz)
                    {
                        kurz = v.distanceToSqr(wurm.position());
                        bester = v;
                    }
                }
            }
            if (bester != null)
            {
                return bester;
            }
        }
        return null;
    }

    private static Vec3 trocken(final ServerLevel level, final Entity wurm, final int x, final int hoehe, final int z)
    {
        for (int y = hoehe - 1; y <= hoehe; y++)
        {
            final BlockPos p = new BlockPos(x, y, z);
            if (level.isLoaded(p) && level.getFluidState(p).isEmpty() && level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP))
            {
                final Vec3 v = Vec3.atBottomCenterOf(p);
                final AABB platz = wurm.getType().getSpawnAABB(v.x, v.y, v.z);
                if (level.noCollision(wurm, platz) && !level.containsAnyLiquid(platz))
                {
                    return v;
                }
            }
        }
        return null;
    }

    // ---------------------------------------------------------------- Koeder

    /** Das naechste angeleinte Rind an einem Zaun, das ihn lockt, oder null. */
    public LivingEntity sucheKoeder()
    {
        if (!(level() instanceof ServerLevel sl) || satt > 0)
        {
            return null;
        }
        return sl.getEntitiesOfClass(Mob.class, getBoundingBox().inflate(KOEDER_WEITE), this::lockt).stream()
                .min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    /** Angeleint an einem Zaun, in Reichweite und nicht an einem bewohnten Ort: Weidevieh in Siedlungen holt er nie. */
    public boolean lockt(final LivingEntity e)
    {
        return e instanceof Mob m && m.isAlive() && m.getType().is(KOEDER) && m.getLeashHolder() instanceof LeashFenceKnotEntity
                && distanceToSqr(m) <= KOEDER_WEITE * KOEDER_WEITE && level() instanceof ServerLevel sl && !Ruhe.bewohnt(Zivilisation.grad(sl, m.blockPosition()));
    }

    /** Schlaegt den Koeder und beginnt zu fressen. */
    public void fressen(final LivingEntity rind)
    {
        triggerAnim("ausloeser", "biss");
        rind.hurt(damageSources().mobAttack(this), 1000);
        koeder = null;
        fressen = FRESSEN;
        satt = SATT;
        entityData.set(FRISST, true);
        getNavigation().stop();
    }

    public boolean frisst()
    {
        return entityData.get(FRISST);
    }

    private void fertigGefressen()
    {
        fressen = 0;
        entityData.set(FRISST, false);
    }

    // ---------------------------------------------------------------- Ablauf

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (level().isClientSide() || !isAlive())
        {
            return;
        }
        griffAbklingen = Math.max(0, griffAbklingen - 1);
        bissAbklingen = Math.max(0, bissAbklingen - 1);
        satt = Math.max(0, satt - 1);
        if (getTarget() instanceof Player p && zutraulich(p))
        {
            // Jemand haelt ihm Rindfleisch hin
            Ziele.vergessen(this);
        }
        rueckzug = Math.max(0, rueckzug - 1);
        panzern();
        if (haeltJemanden())
        {
            halten();
        }
        else if (isVehicle() && getFirstPassenger() instanceof Player)
        {
            // Nach dem Laden der Welt weiss er nicht mehr, wen er hielt
            ejectPassengers();
        }
        if (fressen > 0 && isEffectiveAi())
        {
            kauen();
        }
        if (isInWater())
        {
            landzeit = 0;
            rueckzug = 0;
            if (tickCount % 20 == 0 && offen(blockPosition()))
            {
                wasser = blockPosition();
            }
        }
        else if (fressen <= 0 && !haeltJemanden() && getTarget() != null && ++landzeit > LANDZEIT)
        {
            zurueckziehen();
        }
        final LivingEntity ziel = getTarget();
        // Im Wasser jagt er nur, was im Wasser ist, und niemanden, der sich an einen bewohnten Ort rettet
        if (ziel != null && !haeltJemanden() && (isInWater() && !imWasser(ziel) || ziel instanceof Player p && Ziele.bewohnt(p)))
        {
            Ziele.vergessen(this);
        }
        if (tickCount % 10 == 0)
        {
            entityData.set(LAUERT, isInWater() && getTarget() == null && koeder == null && !haeltJemanden() && getNavigation().isDone());
        }
        if (tickCount % 40 == 0 && koeder == null && getTarget() == null && !haeltJemanden() && fressen <= 0 && rueckzug <= 0)
        {
            koeder = sucheKoeder();
        }
    }

    /** Legt den Panzer im Wasser an und an Land ab. */
    private void panzern()
    {
        final AttributeInstance ruestung = getAttribute(Attributes.ARMOR);
        if (ruestung != null && ruestung.hasModifier(PANZER) != isInWater())
        {
            if (isInWater())
            {
                ruestung.addTransientModifier(new AttributeModifier(PANZER, WASSER_PANZER, AttributeModifier.Operation.ADD_VALUE));
            }
            else
            {
                ruestung.removeModifier(PANZER);
            }
        }
    }

    private void kauen()
    {
        if (--fressen <= 0 || getTarget() != null)
        {
            fertigGefressen();
            return;
        }
        if (fressen % 20 == 0 && level() instanceof ServerLevel sl)
        {
            final Vec3 maul = maul(1.6);
            sl.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.BEEF)), maul.x, maul.y + 0.3, maul.z, 8, 0.25, 0.1, 0.25, 0.05);
            sl.playSound(null, blockPosition(), FremdeSounds.LINDWURM_FRESSEN.get(), SoundSource.HOSTILE, 1.2f, 0.9f + random.nextFloat() * 0.2f);
        }
    }

    /** Wasser, in dem er Platz hat: Direkt am Rand endet sein Weg vor der Kante, weil er breiter als ein Block ist. */
    private boolean offen(final BlockPos p)
    {
        for (int dx = -1; dx <= 1; dx++)
        {
            for (int dz = -1; dz <= 1; dz++)
            {
                if (!level().getFluidState(p.offset(dx, 0, dz)).is(FluidTags.WATER))
                {
                    return false;
                }
            }
        }
        return true;
    }

    /** Laesst vom Ziel ab und kriecht ins Wasser zurueck, falls er welches kennt. */
    public void zurueckziehen()
    {
        landzeit = 0;
        Ziele.vergessen(this);
        if (wasser == null)
        {
            wasser = BlockPos.findClosestMatch(blockPosition(), 16, 6, this::offen).orElse(null);
        }
        rueckzug = wasser == null ? 0 : RUECKZUG_FRIST;
    }

    public void beissen(final LivingEntity ziel)
    {
        bissAbklingen = BISS_ABKLINGEN;
        triggerAnim("ausloeser", "biss");
        doHurtTarget(ziel);
    }

    public boolean inReichweite(final Entity ziel)
    {
        final double r = 1.6 + getBbWidth() / 2 + ziel.getBbWidth() / 2;
        return distanceToSqr(ziel) <= r * r;
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean getroffen = super.hurt(quelle, menge);
        if (getroffen && quelle.getEntity() instanceof Player)
        {
            gefuettert = 0;
        }
        if (getroffen && haeltJemanden() && quelle.getEntity() instanceof Player p && (haelt(p) || boot != null && p.getVehicle() == boot))
        {
            // Wer zurueckschlaegt, kommt frei
            loslassen();
        }
        return getroffen;
    }

    // ---------------------------------------------------------------- Der Gehaltene

    private Vec3 maul(final double weit)
    {
        return position().add(Vec3.directionFromRotation(0, yBodyRot).scale(weit));
    }

    @Override
    protected void positionRider(final Entity wer, final MoveFunction setze)
    {
        final Vec3 v = maul(MAUL);
        setze.accept(wer, v.x, v.y + 0.2, v.z);
    }

    /** Abgesetzt wird, wo der Gehaltene gerade ist, und nicht oben auf dem Ruecken. In einer Wand landet er nicht. */
    @Override
    public Vec3 getDismountLocationForPassenger(final LivingEntity wer)
    {
        final Vec3 v = wer.position();
        return level().noCollision(wer, wer.getDimensions(wer.getPose()).makeBoundingBox(v)) ? v : position();
    }

    /** Der Gehaltene darf ihn schlagen, obwohl er auf ihm sitzt. */
    @Override
    public boolean canRiderInteract()
    {
        return true;
    }

    @Override
    public boolean canBeRiddenUnderFluidType(final net.neoforged.neoforge.fluids.FluidType art, final Entity wer)
    {
        return true;
    }

    // ---------------------------------------------------------------- Bewegung

    @Override
    public void travel(final Vec3 eingabe)
    {
        if (isControlledByLocalInstance() && isInWater())
        {
            // SmoothSwimmingMoveControl hebt jeden Tick um 0.005 an: ausgleichen. Ohne Ziel sinkt er auf den Grund und lauert dort
            final boolean ruht = getTarget() == null && koeder == null && !haeltJemanden();
            setDeltaMovement(getDeltaMovement().add(0, ruht ? -0.01 : -0.005, 0));
            moveRelative(getSpeed(), eingabe);
            move(MoverType.SELF, getDeltaMovement());
            final Vec3 v = getDeltaMovement();
            // Am Ufer stemmt er sich hoch
            setDeltaMovement(horizontalCollision && !getNavigation().isDone() ? new Vec3(v.x * 0.9, Math.max(v.y, 0.32), v.z * 0.9) : v.scale(0.9));
            return;
        }
        super.travel(eingabe);
    }

    @Override
    public boolean isPushedByFluid()
    {
        return false;
    }

    @Override
    public int getMaxHeadYRot()
    {
        return 40;
    }

    /** Der Leib ist viel laenger als die Trefferflaeche: Sonst verschwaende er, sobald der Kopf aus dem Bild ist. */
    @Override
    public AABB getBoundingBoxForCulling()
    {
        return getBoundingBox().inflate(6, 1, 6);
    }

    // ---------------------------------------------------------------- Spawn

    /** Fuer den Spawner: genug offenes Wasser, in der Mitte zwei Bloecke tief. Suempfe sind flach und voller Inseln, deshalb reichen zwei Drittel. */
    public static boolean spawnOrt(final ServerLevel level, final BlockPos pos)
    {
        final double mitte = Seehals.spiegel(level, pos.getX(), pos.getY(), pos.getZ());
        if (Double.isNaN(mitte) || !level.getFluidState(BlockPos.containing(pos.getX(), mitte - 2, pos.getZ())).is(FluidTags.WATER))
        {
            return false;
        }
        int nass = 0;
        for (int dx = -8; dx <= 8; dx += 4)
        {
            for (int dz = -8; dz <= 8; dz += 4)
            {
                if (level.isLoaded(pos.offset(dx, 0, dz)) && Math.abs(Seehals.spiegel(level, pos.getX() + dx, mitte, pos.getZ() + dz) - mitte) < 0.2)
                {
                    nass++;
                }
            }
        }
        return nass >= 17;
    }

    // ---------------------------------------------------------------- Speichern

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putInt("Satt", satt);
        tag.putInt("Gefuettert", gefuettert);
        tag.putInt("GriffAbklingen", griffAbklingen);
        if (wasser != null)
        {
            tag.putLong("Wasser", wasser.asLong());
        }
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        satt = tag.getInt("Satt");
        gefuettert = tag.getInt("Gefuettert");
        griffAbklingen = tag.getInt("GriffAbklingen");
        wasser = tag.contains("Wasser") ? BlockPos.of(tag.getLong("Wasser")) : null;
    }

    // ---------------------------------------------------------------- Fuer den Test

    public int griffAbklingen()
    {
        return griffAbklingen;
    }

    public boolean satt()
    {
        return satt > 0;
    }

    public boolean ziehtSichZurueck()
    {
        return rueckzug > 0;
    }

    /**
     * Ein Goal fuer alles, was ihn bewegt, damit sich nichts in die Quere kommt. Reihenfolge: Beute ans Ufer schleppen, fressen, jagen,
     * zum Koeder kriechen, zurueck ins Wasser.
     */
    private final class WurmGoal extends Goal
    {
        private int wegPause;

        WurmGoal()
        {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse()
        {
            return haeltJemanden() || fressen > 0 || getTarget() != null || koeder != null || !isInWater();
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

        private void gehe(final double x, final double y, final double z, final double tempo)
        {
            if (--wegPause <= 0)
            {
                wegPause = WEG_TAKT;
                getNavigation().moveTo(x, y, z, 0, tempo);
            }
        }

        @Override
        public void tick()
        {
            if (haeltJemanden())
            {
                gehe(ufer.x, ufer.y, ufer.z, 1.2);
                return;
            }
            if (fressen > 0)
            {
                getNavigation().stop();
                return;
            }
            final LivingEntity ziel = getTarget();
            if (ziel != null)
            {
                koeder = null;
                jagen(ziel);
                return;
            }
            if (koeder != null)
            {
                if (!lockt(koeder))
                {
                    koeder = null;
                    return;
                }
                getLookControl().setLookAt(koeder, 20f, 20f);
                gehe(koeder.getX(), koeder.getY(), koeder.getZ(), 1.0);
                if (inReichweite(koeder))
                {
                    fressen(koeder);
                }
                return;
            }
            if (!isInWater())
            {
                if (wasser == null && tickCount % 100 == 0)
                {
                    zurueckziehen();
                }
                if (wasser != null)
                {
                    gehe(wasser.getX() + 0.5, wasser.getY(), wasser.getZ() + 0.5, 1.2);
                    if (getNavigation().isDone())
                    {
                        // Die letzten Schritte ueber die Boeschung geht er geradeaus
                        getMoveControl().setWantedPosition(wasser.getX() + 0.5, wasser.getY(), wasser.getZ() + 0.5, 1.2);
                    }
                }
            }
        }

        private void jagen(final LivingEntity ziel)
        {
            getLookControl().setLookAt(ziel, 30f, 30f);
            final Boat b = ziel.getVehicle() instanceof Boat x ? x : null;
            gehe(ziel.getX(), b != null ? b.getY() - 1 : ziel.getY(), ziel.getZ(), isInWater() ? 1.3 : 1.1);
            if (!inReichweite(b != null ? b : ziel) || !getSensing().hasLineOfSight(ziel))
            {
                return;
            }
            if (isInWater() && ziel instanceof Player p && packen(p))
            {
                return;
            }
            if (bissAbklingen <= 0)
            {
                beissen(ziel);
            }
        }
    }

    // ---------------------------------------------------------------- Sounds und Animation

    @Override
    protected SoundEvent getAmbientSound()
    {
        return entityData.get(LAUERT) ? null : FremdeSounds.LINDWURM_RUF.get();
    }

    @Override
    public int getAmbientSoundInterval()
    {
        return 160;
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.LINDWURM_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.LINDWURM_TOD.get();
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar c)
    {
        c.add(new Bewegung<>(this, 6, state -> {
            if (frisst())
            {
                return state.setAndContinue(KAUEN);
            }
            if (isInWater())
            {
                return state.setAndContinue(entityData.get(LAUERT) ? LAUERN : DefaultAnimations.SWIM);
            }
            return state.setAndContinue(state.isMoving() ? DefaultAnimations.WALK : DefaultAnimations.IDLE);
        }));
        c.add(Animationen.ausloeser(this, "packen", PACKEN).triggerableAnim("biss", BISS));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache()
    {
        return cache;
    }
}
