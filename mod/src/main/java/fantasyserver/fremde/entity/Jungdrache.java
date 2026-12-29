package fantasyserver.fremde.entity;

import fantasyserver.fremde.Config;
import fantasyserver.fremde.drache.Drachenelement;
import fantasyserver.fremde.drache.Drachengabe;
import fantasyserver.fremde.drache.Drachenherz;
import fantasyserver.fremde.drache.Drachenstufe;
import fantasyserver.fremde.drache.EigeneDrachen;
import fantasyserver.fremde.drache.Springen;
import fantasyserver.fremde.inhalt.FremdeEffekte;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.spawn.Staerke;
import fantasyserver.fremde.welt.FremdeDaten;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Der eigene Drache (docs/fremde/13-echte-drachen.md, Abschnitte 5 und 6), frueher nur der Jungdrache aus dem Ei. Element und
 * {@link Drachenstufe} sind gespeicherte Eigenschaften.
 * <ul>
 *     <li><b>Herkunft:</b> Aus dem Ei beginnt er als Schluepfling und erreicht die hoechste Stufe. Ein bezwungener beginnt jung und wird
 *     hoechstens {@code drachen.wildHoechstens}.</li>
 *     <li><b>Wachsen:</b> bis Erwachsen mit der Zeit, der Schluepfling nur satt. Danach frisst er das Drachenherz eines aelteren Drachen
 *     seines Elements.</li>
 *     <li><b>Reiten</b> ab Jung, auch in der Luft, jung langsamer und nicht so lange. Steigen und Geradeausfliegen kosten Ausdauer, Sinken nicht. Unter Flugbann oder
 *     erschoepft gleitet er zu Boden.</li>
 *     <li><b>Folgen:</b> Er kommt nach, wohin sein Besitzer in dieser Welt auch reist, sobald dort Platz fuer ihn ist ({@link EigeneDrachen}).</li>
 *     <li><b>Tod:</b> Er zieht sich zurueck und kehrt nach einigen Spieltagen wieder ({@link EigeneDrachen}).</li>
 * </ul>
 */
public class Jungdrache extends Begleiter implements fantasyserver.fremde.drache.Reitdrache
{
    public static final int TAG = 24_000;
    public static final int BIS_JUNG = 5 * TAG;
    public static final int BIS_ERWACHSEN = 15 * TAG;
    /** So lange ist er alt, bevor er uralt werden kann. */
    public static final int BIS_URALT = 30 * TAG;
    public static final int BIS_HEILIG = 30 * TAG;
    /** Eine Mahlzeit saettigt den Schluepfling einen Spieltag, hoechstens zwei auf Vorrat. */
    public static final int SATT = TAG;
    public static final double SINKEN = 0.14;
    public static final double GLEITEN = 0.55;
    public static final double STEIGEN = 0.42;
    /** Ausdauer je Sprung eines Drachen ohne Fluegel, in Ticks. */
    public static final int SPRUNG_KOSTEN = 120;
    private static final double SPRUNG_HOCH = 0.95;
    private static final double SPRUNG_WEIT = 1.3;
    public static final int ODEM_PAUSE = 160;
    /** Drei Sekunden, als Schluepfling anderthalb, nach {@link #ODEM_AUFTAKT} Ticks Luftholen. */
    public static final int ODEM_DAUER = 60;
    public static final int ODEM_DAUER_KLEIN = 30;
    public static final int ODEM_AUFTAKT = 7;
    /** Je Stoss, alle 10 Ticks. */
    public static final float ODEM_SCHADEN = 7.5f;
    private static final double ODEM_ENGE = 0.8;
    public static final int STURZ_PAUSE = 200;
    public static final int STURZ_DAUER = 24;
    public static final double STURZ_TEMPO = 1.5;
    public static final float STURZ_SCHADEN = 14f;
    private static final double[] LEBEN_KLEIN = {20, 3};
    /** So viele Ticks ohne Boden unter sich, bis er die Schwingen oeffnet. */
    private static final int LUFT_AB = 5;
    private static final EntityDataAccessor<Integer> STUFE = SynchedEntityData.defineId(Jungdrache.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ELEMENT = SynchedEntityData.defineId(Jungdrache.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> KLEIN = SynchedEntityData.defineId(Jungdrache.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> AUSDAUER = SynchedEntityData.defineId(Jungdrache.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STURZ = SynchedEntityData.defineId(Jungdrache.class, EntityDataSerializers.INT);
    /** Traegt er das Aussehen eines Erstgeborenen? */
    private static final EntityDataAccessor<Boolean> URKLEID = SynchedEntityData.defineId(Jungdrache.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> ODEM_BEREIT = SynchedEntityData.defineId(Jungdrache.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<org.joml.Vector3f> ODEM_STROM = SynchedEntityData.defineId(Jungdrache.class, EntityDataSerializers.VECTOR3);
    private static final RawAnimation SPEIEN = RawAnimation.begin().thenPlay("attack.feuer_reiter");
    private static final RawAnimation SPEIEN_KLEIN = RawAnimation.begin().thenPlay("attack.feuer_klein");
    private static final ParticleOptions STEIN = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState());

    private boolean ausEi = true;
    /** Hat er schon eine Urschuppe bekommen? Dann wechselt jede weitere nur noch das Aussehen. */
    private boolean urschuppe;
    private int wuchs;
    private int satt = SATT;
    private int luft;
    private int odem;
    private int odemPause;
    private int zuletztGespien;
    private int nachgeholt;
    private int sturzPause;
    private int bissPause;
    /** Worauf der Reiter beim Odem zeigte: Es wird auch getroffen, wenn es kein Gegner ist. */
    private LivingEntity anvisiert;
    private int ausdauer;
    private double hoeheVorher;
    private boolean abgesprungen;
    private boolean kraftflug;
    private int freilassen;
    private int weltStufe = -1;
    private boolean truhe;
    private final SimpleContainer gepaeck = new SimpleContainer(27);
    private final Set<UUID> gestossen = new HashSet<>();

    public Jungdrache(final EntityType<? extends Jungdrache> type, final Level level)
    {
        super(type, level);
        xpReward = 0;
        setzeStufe(Drachenstufe.ERWACHSEN, false);
        setHealth(getMaxHealth());
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Animal.createMobAttributes().add(Attributes.MAX_HEALTH, 100).add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.ATTACK_DAMAGE, 6).add(Attributes.ARMOR, 6).add(Attributes.FOLLOW_RANGE, 24).add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(STUFE, Drachenstufe.ERWACHSEN.ordinal());
        builder.define(ELEMENT, 0);
        builder.define(KLEIN, false);
        builder.define(URKLEID, false);
        builder.define(AUSDAUER, 0);
        builder.define(STURZ, 0);
        builder.define(ODEM_BEREIT, true);
        builder.define(ODEM_STROM, new org.joml.Vector3f());
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.2, true));
        goalSelector.addGoal(5, new FollowOwnerGoal(this, 1.1, 10f, 4f));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8f));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        targetSelector.addGoal(3, new HurtByTargetGoal(this));
    }

    // ---------------------------------------------------------------- Element, Stufe, Gestalt

    public Drachenelement element()
    {
        return Drachenelement.values()[entityData.get(ELEMENT)];
    }

    public Drachenstufe stufe()
    {
        return Drachenstufe.values()[entityData.get(STUFE)];
    }

    /** Frisch geschluepft, noch vor der Stufe Jung. */
    public boolean schluepfling()
    {
        return entityData.get(KLEIN);
    }

    public boolean ausEi()
    {
        return ausEi;
    }

    public int wuchs()
    {
        return wuchs;
    }

    public void setzeWuchs(final int ticks)
    {
        wuchs = ticks;
    }

    /** Ein neuer Drache: aus dem Ei als Schluepfling, bezwungen als junger. */
    public void praege(final Drachenelement element, final boolean ei)
    {
        entityData.set(ELEMENT, element.ordinal());
        ausEi = ei;
        wuchs = 0;
        setzeStufe(Drachenstufe.JUNG, ei);
        setHealth(getMaxHealth());
    }

    /** Werte und Groesse der Stufe. Der Anteil des Lebens bleibt. */
    public void setzeStufe(final Drachenstufe s, final boolean klein)
    {
        final float anteil = getHealth() / getMaxHealth();
        entityData.set(STUFE, s.ordinal());
        entityData.set(KLEIN, klein);
        getAttribute(Attributes.SCALE).setBaseValue(klein ? feuerling() ? 0.5 : 0.3 : s.groesse);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(klein ? LEBEN_KLEIN[0] : Math.round(s.leben * Config.DRACHE_LEBEN.get()));
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(klein ? LEBEN_KLEIN[1] : s.schaden * Config.DRACHE_SCHADEN.get());
        getAttribute(Attributes.ARMOR).setBaseValue(element() == Drachenelement.ERDE ? 12 : element() == Drachenelement.LUFT ? 4 : 6);
        getAttribute(Attributes.STEP_HEIGHT).setBaseValue(hatFluegel() ? 1.1 : 2.1);
        setHealth(Math.max(1, getMaxHealth() * anteil));
        ausdauer = ausdauerMax();
        entityData.set(AUSDAUER, ausdauer);
        refreshDimensions();
    }

    /** Feuerschluepflinge haben ein eigenes Modell, alle anderen das ihres Elements. */
    private boolean feuerling()
    {
        return element() == Drachenelement.FEUER;
    }

    /** Modell, Textur und Animationen in assets/fremde. */
    public String gestalt()
    {
        return schluepfling() && feuerling() ? "jungdrache" : BuiltInRegistries.ENTITY_TYPE.getKey(fantasyserver.fremde.drache.Drachenhort.typ(element())).getPath();
    }

    public boolean urkleid()
    {
        return entityData.get(URKLEID);
    }

    /** Heilige haben eine eigene Faerbung, und eine Urschuppe gibt ihm das Aussehen eines Erstgeborenen. */
    public String textur()
    {
        return gestalt() + (urkleid() && !schluepfling() ? "_erst" : stufe() == Drachenstufe.HEILIG ? "_heilig" : "");
    }

    /** Hoehe des Sitzplatzes ohne die Groesse der Stufe. Jedes Element ist anders gebaut. */
    private double ruecken()
    {
        return switch (element())
        {
            case FEUER -> schluepfling() ? 1.2 : 1.9;
            case ERDE -> 1.9;
            case WASSER -> 1.25;
            case LUFT -> 1.45;
            case LICHT -> 1.8;
            case DUNKELHEIT -> 1.7;
        };
    }

    /** Erddrachen haben keine Fluegel: Sie laufen schneller und springen weit. */
    public boolean hatFluegel()
    {
        return element() != Drachenelement.ERDE;
    }

    @Override
    protected EntityDimensions getDefaultDimensions(final Pose pose)
    {
        return schluepfling() && feuerling() ? super.getDefaultDimensions(pose) : FremdeEntities.FEUERDRACHE.get().getDimensions();
    }

    @Override
    public void onSyncedDataUpdated(final EntityDataAccessor<?> feld)
    {
        super.onSyncedDataUpdated(feld);
        if (STUFE.equals(feld) || KLEIN.equals(feld) || ELEMENT.equals(feld))
        {
            refreshDimensions();
        }
    }

    @Override
    protected Component getTypeName()
    {
        final Component art = fantasyserver.fremde.drache.Drachenhort.typ(element()).getDescription();
        return schluepfling() ? Component.translatable("drache.fremde.schluepfling", art) : Component.translatable("drache.fremde.stufe." + stufe().getSerializedName(), art);
    }

    // ---------------------------------------------------------------- Wachsen

    /** Die hoechste Stufe, die er erreichen kann. Heilig werden nur Drachen aus dem Ei. */
    public Drachenstufe hoechstens()
    {
        return ausEi ? Drachenstufe.HEILIG : Config.DRACHE_WILD.get().stufe;
    }

    /** Die naechste Stufe oder null, wenn er ausgewachsen ist. */
    public Drachenstufe naechste()
    {
        return schluepfling() ? Drachenstufe.JUNG : stufe() == hoechstens() || stufe().ab(hoechstens()) ? null : Drachenstufe.values()[stufe().ordinal() + 1];
    }

    /** Ticks, die er in dieser Stufe verbringen muss. */
    private int noetig()
    {
        return schluepfling() ? BIS_JUNG : stufe() == Drachenstufe.JUNG ? BIS_ERWACHSEN : stufe() == Drachenstufe.ALT ? BIS_URALT : stufe() == Drachenstufe.URALT ? BIS_HEILIG : 0;
    }

    /** Braucht der naechste Schritt ein Drachenherz? */
    private boolean brauchtHerz()
    {
        return naechste() != null && naechste().ab(Drachenstufe.ALT);
    }

    public void wachse(final int ticks)
    {
        if (schluepfling() && satt <= 0)
        {
            return;
        }
        satt = Math.max(0, satt - ticks);
        wuchs = Math.min(wuchs + ticks, Math.max(noetig(), 1));
        if (naechste() != null && !brauchtHerz() && wuchs >= noetig())
        {
            aufsteigen();
        }
    }

    private void aufsteigen()
    {
        setzeStufe(naechste(), false);
        wuchs = 0;
        if (level() instanceof ServerLevel sl)
        {
            sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + getBbHeight(), getZ(), 20, 1, 0.6, 1, 0);
            playSound(stimme("ambient"), 1.5f, 1f);
            if (getOwner() instanceof Player p)
            {
                p.displayClientMessage(Component.translatable("drache.fremde.gewachsen", getDisplayName()).withStyle(ChatFormatting.GOLD), false);
            }
        }
    }

    /** Warum er dieses Herz nicht frisst, als Textschluessel, oder null. */
    public String herzPasstNicht(final ItemStack stack)
    {
        if (!brauchtHerz())
        {
            return naechste() == null ? "drache.fremde.herz.ausgewachsen" : "drache.fremde.herz.zufrueh";
        }
        final Drachenherz.Herkunft von = stack.get(Drachenherz.HERKUNFT);
        if (von == null || von.element() != element() || !von.stufe().ab(naechste()))
        {
            return "drache.fremde.herz.falsch";
        }
        return wuchs < noetig() ? "drache.fremde.herz.zufrueh" : null;
    }

    private void zeigeStand(final Player p)
    {
        final Component rest;
        if (naechste() == null)
        {
            rest = Component.translatable("drache.fremde.stand.fertig");
        }
        else
        {
            final int tage = (int) Math.ceil(Math.max(0, noetig() - wuchs) / (double) TAG);
            final Component ziel = Component.translatable("drache.fremde.stufenname." + naechste().getSerializedName());
            rest = brauchtHerz() ? Component.translatable("drache.fremde.stand.herz", ziel, tage) : Component.translatable("drache.fremde.stand.tage", ziel, tage);
        }
        p.displayClientMessage(Component.translatable("drache.fremde.stand", getDisplayName(), Component.translatable(ausEi ? "drache.fremde.herkunft.ei" : "drache.fremde.herkunft.wild"),
                rest).withStyle(ChatFormatting.GOLD), false);
        if (schluepfling() && satt <= 0)
        {
            p.displayClientMessage(Component.translatable("drache.fremde.stand.hungrig"), false);
        }
    }

    // ---------------------------------------------------------------- Ablauf

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        final ServerLevel level = (ServerLevel) level();
        wachse(1);
        odemPause = Math.max(0, odemPause - 1);
        sturzPause = Math.max(0, sturzPause - 1);
        bissPause = Math.max(0, bissPause - 1);
        freilassen = Math.max(0, freilassen - 1);
        entityData.set(ODEM_BEREIT, odemPause == 0);
        if (tickCount % 100 == 1 && isTame() && getOwnerUUID() != null)
        {
            EigeneDrachen.get(level.getServer()).melde(getOwnerUUID(), getUUID());
            staerken();
        }
        if (tickCount % 20 == 3)
        {
            EigeneDrachen.get(level.getServer()).merkeOrt(this);
        }
        if (tickCount % 40 == 0 && getTarget() == null && getHealth() < getMaxHealth())
        {
            heal(getMaxHealth() * 0.01f);
        }
        if (getControllingPassenger() instanceof Player p && tickCount % 20 == 0)
        {
            Drachengabe.auffrischen(p);
        }
        ausdauerZaehlen();
        final LivingEntity ziel = getTarget();
        if (!isVehicle() && ziel != null && ziel.isAlive() && distanceTo(ziel) <= odemWeite() * 0.8 && hasLineOfSight(ziel))
        {
            odemBeginnt();
        }
        if (odem > 0)
        {
            odem++;
            final int t = odem - ODEM_AUFTAKT;
            if (t > (schluepfling() ? ODEM_DAUER_KLEIN : ODEM_DAUER) || reiter() == null && (ziel == null || !ziel.isAlive()))
            {
                odem = 0;
            }
            else if (t > 0)
            {
                speien(level, t % 10 == 3);
                if (t % 20 == 19)
                {
                    playSound(fantasyserver.fremde.drache.Drachenhort.klang(element(), "odem"), 0.6f, schluepfling() ? 1.8f : 1.1f);
                }
            }
        }
        if (stuerzt())
        {
            stossen(level);
        }
    }

    /** Waechst mit der Welt-Stufe seines Besitzers wie ein wilder Drache mit der des Gegners. */
    private void staerken()
    {
        if (Config.STUFEN_AKTIV.get() && Staerke.apotheosisDa() && getOwner() instanceof Player p)
        {
            final int s = Staerke.weltStufe(p);
            if (s != weltStufe)
            {
                weltStufe = s;
                final float anteil = getHealth() / getMaxHealth();
                Staerke.fuerstProfil(this, s);
                setHealth(Math.max(1, getMaxHealth() * anteil));
            }
        }
    }

    private float skaliert(final float basis)
    {
        return (float) (basis * getAttributeValue(Attributes.ATTACK_DAMAGE) / Drachenstufe.ERWACHSEN.schaden);
    }

    /** Wen Odem und Sturz treffen: nur Gegner. Nie Spieler, zahme Tiere, Dorfbewohner oder friedliches Vieh. */
    public boolean trifft(final LivingEntity e)
    {
        return kampfziel(e) || e == anvisiert && reiter() != null && fantasyserver.fremde.drache.Reiterbiss.erlaubt(this, e);
    }

    // ---------------------------------------------------------------- Odem

    public double odemWeite()
    {
        return schluepfling() ? 5 : stufe() == Drachenstufe.JUNG ? 6 : 10;
    }

    public boolean odemBeginnt()
    {
        if (odemPause > 0 || odem > 0 || isInSittingPose())
        {
            return false;
        }
        anvisiert = reiter() != null && level() instanceof ServerLevel s
                ? fantasyserver.fremde.drache.Reiterbiss.anvisiert(s, this, reiter(), fantasyserver.fremde.drache.Reiterbiss.ZIEL_WEITE).orElse(null) : null;
        odem = 1;
        odemPause = ODEM_PAUSE;
        triggerAnim("ausloeser", schluepfling() ? "feuer_klein" : "feuer");
        playSound(fantasyserver.fremde.drache.Drachenhort.klang(element(), "odem"), 0.8f, schluepfling() ? 1.8f : 1.2f);
        return true;
    }

    /** Kommt gerade Odem aus seinem Maul? */
    public boolean speit()
    {
        return entityData.get(ODEM_STROM).lengthSquared() > 0;
    }

    private Vec3 maul()
    {
        return position().add(0, getBbHeight() * 0.75, 0).add(Vec3.directionFromRotation(0, getYRot()).scale(getBbWidth() * 0.6));
    }

    /** Ein Stoss des Odems in Blickrichtung. Der Boden bleibt, wie er ist. @return Anzahl der Getroffenen */
    public int speien(final ServerLevel level, final boolean trifft)
    {
        final double weite = odemWeite();
        final Vec3 blick;
        final LivingEntity ziel = getTarget();
        final Vec3 von = maul();
        if (getControllingPassenger() instanceof Player p)
        {
            blick = p.getLookAngle();
        }
        else
        {
            blick = ziel == null ? Vec3.directionFromRotation(0, yHeadRot) : ziel.getBoundingBox().getCenter().subtract(von).normalize();
        }
        entityData.set(ODEM_STROM, blick.scale(weite).toVector3f());
        zuletztGespien = tickCount;
        int n = 0;
        if (trifft)
        {
            for (final LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(weite), this::trifft))
            {
                final Vec3 hin = e.getBoundingBox().getCenter().subtract(von);
                if (hin.length() <= weite + 1 && (hin.length() < 2 || hin.normalize().dot(blick) > ODEM_ENGE) && hasLineOfSight(e) && odemTrifft(level, e))
                {
                    n++;
                }
            }
        }
        return n;
    }

    private boolean odemTrifft(final ServerLevel level, final LivingEntity e)
    {
        final Drachenelement element = element();
        if (element == Drachenelement.FEUER)
        {
            e.igniteForSeconds(4);
        }
        final boolean ja = e.hurt(level.damageSources().source(switch (element)
        {
            case FEUER -> DamageTypes.IN_FIRE;
            case ERDE, WASSER -> DamageTypes.MOB_PROJECTILE;
            case LUFT -> DamageTypes.WIND_CHARGE;
            case LICHT, DUNKELHEIT -> DamageTypes.INDIRECT_MAGIC;
        }, this), skaliert(ODEM_SCHADEN));
        if (ja)
        {
            switch (element)
            {
                case ERDE -> e.addEffect(new MobEffectInstance(FremdeEffekte.BRUECHIG, Erddrache.BRUECHIG), this);
                case WASSER -> e.knockback(1.4, getX() - e.getX(), getZ() - e.getZ());
                case LUFT -> Luftdrache.wirfHoch(e, 0.7);
                case LICHT ->
                {
                    e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100), this);
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60), this);
                }
                case DUNKELHEIT -> heal(skaliert(ODEM_SCHADEN) * Schattendrache.ZEHREN);
                default ->
                {
                }
            }
        }
        return ja;
    }

    // ---------------------------------------------------------------- Sturzangriff

    public boolean stuerzt()
    {
        return entityData.get(STURZ) > 0;
    }

    /** Aus der Luft in Blickrichtung hinab. Der Schwung entsteht beim Reiter ({@link #tickRidden}), der Schaden hier. */
    public boolean stuerzen()
    {
        if (sturzPause > 0 || !getragen())
        {
            return false;
        }
        sturzPause = STURZ_PAUSE;
        gestossen.clear();
        entityData.set(STURZ, STURZ_DAUER);
        playSound(stimme("ambient"), 1.5f, 1.3f);
        return true;
    }

    /** @return Anzahl der Getroffenen */
    public int stossen(final ServerLevel level)
    {
        int n = 0;
        for (final LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(1), this::trifft))
        {
            if (gestossen.add(e.getUUID()) && e.hurt(level.damageSources().mobAttack(this), skaliert(STURZ_SCHADEN)))
            {
                e.knockback(1.2, getX() - e.getX(), getZ() - e.getZ());
                n++;
            }
        }
        final int rest = onGround() ? 0 : entityData.get(STURZ) - 1;
        entityData.set(STURZ, rest);
        if (rest == 0 && element() == Drachenelement.ERDE && onGround())
        {
            level.sendParticles(STEIN, getX(), getY() + 0.2, getZ(), 50, 2, 0.2, 2, 0.2);
            playSound(SoundEvents.GENERIC_EXPLODE.value(), 0.7f, 0.6f);
        }
        return n;
    }

    // ---------------------------------------------------------------- Folgen

    /** Kommt er von selbst nach? Nicht, wenn er sitzen soll, angeleint ist oder jemanden traegt. */
    public boolean folgt()
    {
        // Nicht isAlive: Das ist schon falsch, waehrend sein Gebiet entladen wird
        return isTame() && !isDeadOrDying() && !isOrderedToSit() && !isPassenger() && !isVehicle() && !mayBeLeashed();
    }

    /** Vanilla probiert zehn zufaellige Stellen dicht am Besitzer. Ein grosser Drache passt dort selten hin: Er sucht rundum und weiter weg. */
    @Override
    public void tryToTeleportToOwner()
    {
        if (getOwner() instanceof net.minecraft.server.level.ServerPlayer p && p.level() == level() && folgt() && tickCount >= nachgeholt)
        {
            nachgeholt = tickCount + 20;
            final net.minecraft.core.BlockPos platz = fantasyserver.fremde.drache.EigeneDrachen.platzBei(p, getBbWidth(), getBbHeight());
            if (platz != null)
            {
                komme(platz);
            }
        }
    }

    public void komme(final net.minecraft.core.BlockPos platz)
    {
        Ziele.vergessen(this);
        getNavigation().stop();
        setDeltaMovement(Vec3.ZERO);
        fallDistance = 0;
        moveTo(platz.getX() + 0.5, platz.getY(), platz.getZ() + 0.5, getYRot(), getXRot());
    }

    /** Sein Gebiet wird entladen: Hier findet ihn {@link EigeneDrachen} wieder. */
    @Override
    public void onRemovedFromLevel()
    {
        super.onRemovedFromLevel();
        if (level() instanceof ServerLevel sl)
        {
            if (getRemovalReason() == null || getRemovalReason() == RemovalReason.UNLOADED_TO_CHUNK)
            {
                EigeneDrachen.get(sl.getServer()).merkeOrt(this);
            }
            else
            {
                EigeneDrachen.get(sl.getServer()).vergissOrt(getUUID());
            }
        }
    }

    // ---------------------------------------------------------------- Zaehmen, Fuettern, Aufsitzen

    @Override
    protected boolean zaehmfutter(final ItemStack stack)
    {
        return stack.is(ItemTags.MEAT);
    }

    /** Nur aus dem Ei oder bezwungen. */
    @Override
    protected boolean zaehmbar()
    {
        return false;
    }

    @Override
    public void zaehmversuch(final Player spieler, final boolean erfolg)
    {
        super.zaehmversuch(spieler, erfolg);
        if (erfolg && level() instanceof ServerLevel sl)
        {
            EigeneDrachen.get(sl.getServer()).melde(spieler.getUUID(), getUUID());
        }
    }

    @Override
    public boolean isFood(final ItemStack stack)
    {
        return false;
    }

    @Override
    public boolean canMate(final Animal anderes)
    {
        return false;
    }

    @Override
    public AgeableMob getBreedOffspring(final ServerLevel level, final AgeableMob partner)
    {
        return null;
    }

    public boolean reitbar()
    {
        return !schluepfling();
    }

    /**
     * Fleisch heilt und saettigt, ein Drachenherz laesst ihn altern, das Zaumzeug zeigt seinen Stand und laesst ihn schleichend frei.
     * Leere Hand: ab Jung aufsitzen, schleichend hinsetzen. Ein Erddrache traegt eine Truhe, sie oeffnet sich, wenn er sitzt.
     */
    @Override
    public InteractionResult mobInteract(final Player spieler, final InteractionHand hand)
    {
        final ItemStack stack = spieler.getItemInHand(hand);
        final boolean client = level().isClientSide();
        if (!isOwnedBy(spieler))
        {
            return super.mobInteract(spieler, hand);
        }
        if (stack.is(FremdeItems.DRACHENZAUMZEUG.get()))
        {
            if (!client)
            {
                zaumzeug(spieler);
            }
            return InteractionResult.sidedSuccess(client);
        }
        if (stack.is(FremdeItems.DRACHENHERZ.get()))
        {
            if (!client)
            {
                final String grund = herzPasstNicht(stack);
                if (grund == null)
                {
                    usePlayerItem(spieler, hand, stack);
                    aufsteigen();
                }
                else
                {
                    spieler.displayClientMessage(Component.translatable(grund).withStyle(ChatFormatting.GOLD), true);
                }
            }
            return InteractionResult.sidedSuccess(client);
        }
        if (stack.is(fantasyserver.fremde.drache.Erstgeborene.URSCHUPPE.get()))
        {
            if (!client)
            {
                final String grund = trageUrschuppe(spieler, hand, stack);
                spieler.displayClientMessage(Component.translatable(grund, getDisplayName()).withStyle(ChatFormatting.GOLD), true);
            }
            return InteractionResult.sidedSuccess(client);
        }
        if (zaehmfutter(stack) && (getHealth() < getMaxHealth() || schluepfling()))
        {
            if (!client)
            {
                if (getHealth() >= getMaxHealth() && satt > SATT)
                {
                    spieler.displayClientMessage(Component.translatable("drache.fremde.satt"), true);
                    return InteractionResult.SUCCESS;
                }
                final FoodProperties essen = stack.getFoodProperties(this);
                heal(Math.max(essen == null ? 4 : essen.nutrition(), getMaxHealth() * 0.05f));
                satt = Math.min(2 * SATT, satt + SATT);
                usePlayerItem(spieler, hand, stack);
                playSound(SoundEvents.GENERIC_EAT, 0.8f, 0.8f);
            }
            return InteractionResult.sidedSuccess(client);
        }
        if (stack.is(Items.CHEST) && element() == Drachenelement.ERDE && reitbar() && stufe().ab(Drachenstufe.ERWACHSEN) && !truhe)
        {
            if (!client)
            {
                truhe = true;
                usePlayerItem(spieler, hand, stack);
                playSound(SoundEvents.DONKEY_CHEST, 1f, 0.8f);
            }
            return InteractionResult.sidedSuccess(client);
        }
        if (reitbar() && stack.isEmpty() && hand == InteractionHand.MAIN_HAND)
        {
            if (!spieler.isShiftKeyDown() && !isVehicle())
            {
                if (!client)
                {
                    setOrderedToSit(false);
                    setInSittingPose(false);
                    getNavigation().stop();
                    Ziele.vergessen(this);
                    spieler.startRiding(this);
                }
                return InteractionResult.sidedSuccess(client);
            }
            if (truhe && !client && isOrderedToSit())
            {
                spieler.openMenu(new SimpleMenuProvider((id, inv, p) -> ChestMenu.threeRows(id, inv, gepaeck), getDisplayName()));
                return InteractionResult.SUCCESS;
            }
        }
        return super.mobInteract(spieler, hand);
    }

    /** Dicht am Fels nie in den Stein absetzen: sonst drueckt das Spiel den Reiter in die naechste Hoehle. */
    @Override
    public Vec3 getDismountLocationForPassenger(final LivingEntity wer)
    {
        final Vec3 oben = super.getDismountLocationForPassenger(wer);
        for (final Vec3 v : new Vec3[] {oben, wer.position(), position()})
        {
            if (level().noCollision(wer, wer.getDimensions(net.minecraft.world.entity.Pose.STANDING).makeBoundingBox(v)))
            {
                return v;
            }
        }
        return oben;
    }

    /** Nur das Aussehen aendert sich, keine Werte. Die erste Schuppe wird verbraucht. @return Schluessel der Meldung */
    private String trageUrschuppe(final Player spieler, final InteractionHand hand, final ItemStack stack)
    {
        if (fantasyserver.fremde.drache.Erstgeborene.Urschuppe.element(stack) != element())
        {
            return "drache.fremde.urschuppe.element";
        }
        if (schluepfling() || !stufe().ab(Drachenstufe.ERWACHSEN))
        {
            return "drache.fremde.urschuppe.jung";
        }
        if (!urschuppe)
        {
            urschuppe = true;
            usePlayerItem(spieler, hand, stack);
        }
        entityData.set(URKLEID, !urkleid());
        playSound(SoundEvents.ARMOR_EQUIP_NETHERITE.value(), 1.5f, 0.6f);
        ((ServerLevel) level()).sendParticles(element().teilchen(), getX(), getY() + 1.2, getZ(), 60, 1.2, 0.8, 1.2, 0.05);
        return urkleid() ? "drache.fremde.urschuppe.an" : "drache.fremde.urschuppe.aus";
    }

    private void zaumzeug(final Player p)
    {
        if (!p.isShiftKeyDown())
        {
            zeigeStand(p);
            return;
        }
        if (freilassen == 0)
        {
            freilassen = 100;
            p.displayClientMessage(Component.translatable("drache.fremde.frei.sicher").withStyle(ChatFormatting.RED), true);
            return;
        }
        if (level() instanceof ServerLevel sl)
        {
            packeAus();
            EigeneDrachen.get(sl.getServer()).streiche(getUUID());
            sl.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 1, getZ(), 40, 1.2, 0.8, 1.2, 0.05);
            p.displayClientMessage(Component.translatable("drache.fremde.frei", getDisplayName()).withStyle(ChatFormatting.GOLD), false);
            discard();
        }
    }

    public boolean hatTruhe()
    {
        return truhe;
    }

    public SimpleContainer gepaeck()
    {
        return gepaeck;
    }

    private void packeAus()
    {
        if (truhe)
        {
            truhe = false;
            spawnAtLocation(Items.CHEST);
            gepaeck.removeAllItems().forEach(this::spawnAtLocation);
        }
    }

    // ---------------------------------------------------------------- Reiten und Fliegen

    @Override
    public LivingEntity getControllingPassenger()
    {
        return getFirstPassenger() instanceof Player p && isOwnedBy(p) ? p : super.getControllingPassenger();
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(final Entity passagier, final EntityDimensions masse, final float teil)
    {
        return new Vec3(0, ruecken() * teil, -0.15 * teil).yRot(-getYRot() * ((float) Math.PI / 180f));
    }

    @Override
    protected Vec3 getRiddenInput(final Player reiter, final Vec3 eingabe)
    {
        if (luft >= LUFT_AB || schwimmt())
        {
            return Vec3.ZERO;
        }
        final float vor = reiter.zza;
        return new Vec3(reiter.xxa * 0.5f, 0, vor < 0 ? vor * 0.3f : vor);
    }

    @Override
    protected float getRiddenSpeed(final Player reiter)
    {
        return (float) getAttributeValue(Attributes.MOVEMENT_SPEED) * (hatFluegel() ? 1f : 1.5f);
    }

    /** Laeuft auf beiden Seiten, bewegt aber nur beim lenkenden Spieler. */
    @Override
    protected void tickRidden(final Player reiter, final Vec3 eingabe)
    {
        super.tickRidden(reiter, eingabe);
        setRot(reiter.getYRot(), reiter.getXRot() * 0.5f);
        yRotO = getYRot();
        yBodyRot = getYRot();
        yHeadRot = getYRot();
        final boolean springt = Springen.gedrueckt(reiter);
        final boolean kraft = hatKraft(reiter);
        if (schwimmt())
        {
            // Unter Wasser so schnell wie in der Luft und ohne Ausdauer
            setDeltaMovement(kraftflug(getDeltaMovement(), reiter.getLookAngle(), reiter.zza, springt, tempo()));
        }
        else if (stuerzt() && luft >= LUFT_AB)
        {
            setDeltaMovement(Vec3.directionFromRotation(Math.max(20, reiter.getXRot()), getYRot()).scale(STURZ_TEMPO));
        }
        else if (!hatFluegel())
        {
            if (springt && onGround() && entityData.get(AUSDAUER) >= SPRUNG_KOSTEN)
            {
                final Vec3 vorn = Vec3.directionFromRotation(0, getYRot()).scale(reiter.zza > 0 ? SPRUNG_WEIT : 0);
                setDeltaMovement(vorn.x, SPRUNG_HOCH, vorn.z);
                hasImpulse = true;
            }
        }
        else if (kraft && (luft >= LUFT_AB || springt))
        {
            setDeltaMovement(kraftflug(getDeltaMovement(), reiter.getLookAngle(), reiter.zza, springt, tempo()));
        }
        else if (luft >= LUFT_AB)
        {
            setDeltaMovement(gleitflug(getDeltaMovement().add(0, -0.08, 0), Vec3.directionFromRotation(0, getYRot()), reiter.zza > 0));
        }
    }

    /** Wasserdrachen schwimmen, wie andere fliegen. */
    public boolean schwimmt()
    {
        return element() == Drachenelement.WASSER && isInWater();
    }

    @Override
    public boolean canDrownInFluidType(final net.neoforged.neoforge.fluids.FluidType typ)
    {
        return element() != Drachenelement.WASSER && super.canDrownInFluidType(typ);
    }

    /** Bloecke je Tick im Kraftflug. */
    public double tempo()
    {
        return stufe() == Drachenstufe.HEILIG ? 1.1 : stufe() == Drachenstufe.URALT ? 1.0 : stufe() == Drachenstufe.ALT ? 0.9 : stufe() == Drachenstufe.ERWACHSEN ? 0.8 : 0.65;
    }

    /** Der naechste Schwung im Kraftflug: vorwaerts in Blickrichtung, die Sprungtaste hebt, ohne Taste steht er in der Luft. */
    public static Vec3 kraftflug(final Vec3 schwung, final Vec3 blick, final float vor, final boolean springt, final double tempo)
    {
        Vec3 ziel = vor > 0 ? blick.scale(tempo) : vor < 0 ? new Vec3(blick.x, 0, blick.z).scale(-tempo * 0.25) : Vec3.ZERO;
        if (springt)
        {
            ziel = new Vec3(ziel.x, Math.max(ziel.y, STEIGEN), ziel.z);
        }
        return schwung.lerp(ziel, 0.35);
    }

    /** Der naechste Schwung im Gleiten: langsam sinkend, mit gedrueckter Vorwaertstaste voran, nie aufwaerts. */
    public static Vec3 gleitflug(final Vec3 schwung, final Vec3 vorn, final boolean voran)
    {
        final Vec3 ziel = vorn.scale(voran ? GLEITEN : GLEITEN * 0.4);
        return new Vec3(schwung.x + (ziel.x - schwung.x) * 0.12, Math.max(Math.min(schwung.y, 0), -SINKEN), schwung.z + (ziel.z - schwung.z) * 0.12);
    }

    /** Darf er mit Kraft fliegen? Unter Flugbann oder erschoepft gleitet er nur noch. */
    public boolean hatKraft(final Player reiter)
    {
        return hatFluegel() && Config.DRACHE_FLIEGEN.get() && entityData.get(AUSDAUER) > 0 && !reiter.hasEffect(FremdeEffekte.FLUGBANN);
    }

    /** Traegt er gerade jemanden durch die Luft? Ein Sprung ist kein Flug. */
    public boolean inDerLuft()
    {
        return hatFluegel() && getragen();
    }

    /** Hat er mit seinem Reiter gerade keinen Boden unter sich, ob im Flug oder im Sprung? */
    private boolean getragen()
    {
        return luft >= LUFT_AB && getControllingPassenger() instanceof Player;
    }

    /** Zaehlt der Ritt fuer den Flugbann? Mit Kraft immer, im Gleiten wie Elytren. Wer schon gebannt zu Boden gleitet, zaehlt nicht. */
    public boolean zaehltAlsFlug(final boolean gleitflug)
    {
        return inDerLuft() && getControllingPassenger() instanceof Player p && !p.hasEffect(FremdeEffekte.FLUGBANN) && (kraftflug || gleitflug);
    }

    /** Alte Drachen meiden selbst die Himmelsjaeger. */
    public boolean gefuerchtet()
    {
        return !schluepfling() && stufe().ab(Drachenstufe.ALT);
    }

    /** 40, 60, 90, 120 oder 150 Sekunden, Luftdrachen das Doppelte. Fuer Erddrachen zaehlt jeder Sprung {@link #SPRUNG_KOSTEN}. */
    public int ausdauerMax()
    {
        final int s = stufe() == Drachenstufe.HEILIG ? 150 : stufe() == Drachenstufe.URALT ? 120 : stufe() == Drachenstufe.ALT ? 90 : stufe() == Drachenstufe.ERWACHSEN ? 60 : 40;
        return s * switch (element())
        {
            case ERDE -> 10;
            case LUFT -> 40;
            default -> 20;
        };
    }

    public float ausdauerAnteil()
    {
        return entityData.get(AUSDAUER) / (float) ausdauerMax();
    }

    @Override
    public Player reiter()
    {
        return getControllingPassenger() instanceof Player p ? p : null;
    }

    @Override
    public boolean befehl(final boolean sturz)
    {
        return sturz ? stuerzen() : odemBeginnt();
    }

    @Override
    public boolean beissen()
    {
        if (bissPause > 0 || odem > 0 || schluepfling() || reiter() == null || !(level() instanceof ServerLevel s))
        {
            return false;
        }
        bissPause = fantasyserver.fremde.drache.Reiterbiss.PAUSE;
        playSound(SoundEvents.PHANTOM_BITE, 1.2f, 0.6f);
        fantasyserver.fremde.drache.Reiterbiss.beissen(s, this, reiter(), this::kampfziel);
        return true;
    }

    @Override
    public String tastenhinweis()
    {
        return hatFluegel() ? "drache.fremde.tasten" : "drache.fremde.tasten.erde";
    }

    @Override
    public boolean bereit()
    {
        return odemBereit();
    }

    public boolean odemBereit()
    {
        return entityData.get(ODEM_BEREIT);
    }

    /** Wer in der Luft nicht sinkt, verbraucht Ausdauer. Am Boden kehrt sie dreimal so schnell zurueck. */
    private void ausdauerZaehlen()
    {
        kraftflug = inDerLuft() && !stuerzt() && getY() - hoeheVorher > -0.05;
        final boolean hinauf = getY() - hoeheVorher > 0.3;
        hoeheVorher = getY();
        if (!hatFluegel() && luft > 0 && hinauf && !abgesprungen && getControllingPassenger() instanceof Player)
        {
            abgesprungen = true;
            ausdauer = Math.max(0, ausdauer - SPRUNG_KOSTEN);
            entityData.set(AUSDAUER, ausdauer);
        }
        abgesprungen &= luft > 0;
        if (kraftflug)
        {
            ausdauer = Math.max(0, ausdauer - 1);
        }
        else if (luft == 0)
        {
            ausdauer = Math.min(ausdauerMax(), ausdauer + 3);
        }
        if (tickCount % 10 == 0 || ausdauer == 0)
        {
            // Nach voelliger Erschoepfung erst wieder ab einer Sekunde
            entityData.set(AUSDAUER, entityData.get(AUSDAUER) == 0 && ausdauer < 20 ? 0 : ausdauer);
        }
    }

    /** Schwebt unter dem Reiter: Vanilla haelt ihn sonst fuer einen Betrueger und wirft ihn vom Server. */
    @Override
    public boolean isNoGravity()
    {
        return super.isNoGravity() || inDerLuft();
    }

    @Override
    public void aiStep()
    {
        final boolean frei = !onGround() && !isInWater() && !isInLava() && level().noCollision(this, getBoundingBox().move(0, -0.8, 0));
        luft = frei ? luft + 1 : 0;
        super.aiStep();
        final org.joml.Vector3f strom = entityData.get(ODEM_STROM);
        if (strom.lengthSquared() == 0)
        {
            return;
        }
        if (level().isClientSide())
        {
            // Im Sattel folgt das Bild dem Blick ohne den Umweg ueber den Server
            fantasyserver.fremde.drache.Odem.zeige(level(), getRandom(), maul(),
                    reiter() == null ? strom : reiter().getLookAngle().scale(strom.length()).toVector3f(), element(), ODEM_ENGE);
        }
        else if (tickCount > zuletztGespien + 1)
        {
            entityData.set(ODEM_STROM, new org.joml.Vector3f());
        }
    }

    @Override
    public boolean causeFallDamage(final float distanz, final float faktor, final DamageSource quelle)
    {
        return false;
    }

    /** Eigenes Feuer und das anderer Drachen tun dem Feuerdrachen nichts. */
    @Override
    public boolean fireImmune()
    {
        return element() == Drachenelement.FEUER;
    }

    // ---------------------------------------------------------------- Tod

    @Override
    public void die(final DamageSource quelle)
    {
        // Vorher festhalten, eintragen erst, wenn ihn niemand mehr rettet (ein anderer Mod kann den Tod abbrechen)
        final CompoundTag stand = !isRemoved() && !dead && isTame() && !level().isClientSide() ? saveWithoutId(new CompoundTag()) : null;
        super.die(quelle);
        if (stand != null && dead)
        {
            EigeneDrachen.gefallen(this, stand);
        }
    }

    // ---------------------------------------------------------------- Allgemeines

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putString("Element", element().getSerializedName());
        tag.putString("Stufe", stufe().getSerializedName());
        tag.putBoolean("Schluepfling", schluepfling());
        tag.putBoolean("AusEi", ausEi);
        tag.putBoolean("Urschuppe", urschuppe);
        tag.putBoolean("Urkleid", urkleid());
        tag.putInt("Wuchs", wuchs);
        tag.putInt("Satt", satt);
        tag.putInt("Ausdauer", ausdauer);
        if (truhe)
        {
            tag.put("Truhe", ContainerHelper.saveAllItems(new CompoundTag(), gepaeck.getItems(), registryAccess()));
        }
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        final float leben = tag.contains("Health") ? tag.getFloat("Health") : Float.MAX_VALUE;
        entityData.set(ELEMENT, Drachenelement.von(tag.getString("Element")).ordinal());
        ausEi = !tag.contains("AusEi") || tag.getBoolean("AusEi");
        urschuppe = tag.getBoolean("Urschuppe");
        entityData.set(URKLEID, tag.getBoolean("Urkleid"));
        setzeStufe(Drachenstufe.von(tag.getString("Stufe")), tag.getBoolean("Schluepfling"));
        setHealth(Math.min(leben, getMaxHealth()));
        wuchs = tag.getInt("Wuchs");
        satt = tag.contains("Satt") ? tag.getInt("Satt") : SATT;
        if (tag.contains("Ausdauer"))
        {
            ausdauer = Math.min(tag.getInt("Ausdauer"), ausdauerMax());
            entityData.set(AUSDAUER, ausdauer);
        }
        truhe = tag.contains("Truhe");
        gepaeck.clearContent();
        if (truhe)
        {
            ContainerHelper.loadAllItems(tag.getCompound("Truhe"), gepaeck.getItems(), registryAccess());
        }
    }

    private SoundEvent stimme(final String art)
    {
        final SoundEvent s = BuiltInRegistries.SOUND_EVENT.get(fantasyserver.fremde.Fremde.id("entity." + gestalt() + "." + art));
        return s != null ? s : FremdeSounds.stimme(this, art);
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return stimme("ambient");
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return stimme("hurt");
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return stimme("death");
    }

    @Override
    protected float getSoundVolume()
    {
        return 0.6f;
    }

    /** Ausgewachsene melden sich selten: Man lebt mit ihnen. */
    @Override
    public int getAmbientSoundInterval()
    {
        return 400;
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new Bewegung<>(this, state -> {
            if (isInSittingPose())
            {
                return state.setAndContinue(DefaultAnimations.SIT);
            }
            if (schwimmt())
            {
                return state.setAndContinue(DefaultAnimations.SWIM);
            }
            if (luft >= LUFT_AB)
            {
                return state.setAndContinue(DefaultAnimations.FLY);
            }
            return state.setAndContinue(state.isMoving() ? DefaultAnimations.WALK : DefaultAnimations.IDLE);
        }));
        controllers.add(Regung.von(this, () -> getTarget() != null || swinging || luft > 0 || isInWater() ? Regung.Lage.KEINE
                : isInSittingPose() ? Regung.Lage.SITZT : Regung.Lage.STEHT, hatFluegel()));
        controllers.add(Animationen.angriff(this, DefaultAnimations.ATTACK_BITE));
        controllers.add(Animationen.ausloeser(this, "feuer", SPEIEN).triggerableAnim("feuer_klein", SPEIEN_KLEIN));
    }
}
