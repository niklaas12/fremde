package fantasyserver.fremde.entity;

import fantasyserver.fremde.Config;
import fantasyserver.fremde.drache.Graben;
import fantasyserver.fremde.drache.Reitdrache;
import fantasyserver.fremde.drache.Springen;
import fantasyserver.fremde.inhalt.FremdeEffekte;
import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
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
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

import java.util.Comparator;
import java.util.function.Supplier;

/**
 * Zahme Drachenverwandte (docs/fremde/13-echte-drachen.md, Abschnitt 17). Jeder kann eine Sache gut, die Taste fuer den Odem loest sie aus:
 * <ul>
 *     <li><b>Schwingdrache:</b> schneller Flieger mit wenig Ausdauer. Er sticht und vergiftet.</li>
 *     <li><b>Lindwurm:</b> schwimmt schneller als jeder andere, sein Reiter atmet unter Wasser. Er nimmt ein Boot ins Schlepptau.</li>
 *     <li><b>Wyrm:</b> taucht mit dem Reiter einige Sekunden durch lockeren Boden ({@link Graben}), ohne einen Block zu aendern.</li>
 * </ul>
 * Anders als echte Drachen haben sie weder Element noch Stufen, wachsen in {@link #BIS_GROSS} Ticks heran, zaehlen nicht fuer die Grenze
 * je Spieler. Gefallen ziehen sie sich zurueck und kehren nach einigen Spieltagen wieder ({@link fantasyserver.fremde.drache.EigeneDrachen}).
 */
public class Verwandter extends Begleiter implements Reitdrache
{
    /** Welcher Verwandte: Leben, Schaden, Ruestung und Sitzhoehe. Modell, Masse und Stimme kommen vom wilden Tier. */
    public enum Art implements StringRepresentable
    {
        SCHWINGDRACHE(60, 7, 6, 0.3, 1.12, () -> FremdeEntities.SCHWINGDRACHE.get()),
        LINDWURM(90, 8, 10, 0.24, 0.78, () -> FremdeEntities.LINDWURM.get()),
        WYRM(80, 8, 10, 0.29, 0.74, () -> FremdeEntities.WYRM.get());

        final double leben;
        final double schaden;
        final double ruestung;
        final double tempo;
        final double sitz;
        private final Supplier<EntityType<? extends Mob>> wild;

        Art(final double leben, final double schaden, final double ruestung, final double tempo, final double sitz, final Supplier<EntityType<? extends Mob>> wild)
        {
            this.leben = leben;
            this.schaden = schaden;
            this.ruestung = ruestung;
            this.tempo = tempo;
            this.sitz = sitz;
            this.wild = wild;
        }

        public EntityType<? extends Mob> wild()
        {
            return wild.get();
        }

        @Override
        public String getSerializedName()
        {
            return name().toLowerCase(java.util.Locale.ROOT);
        }

        /** Unbekanntes gilt als Schwingdrache. */
        public static Art von(final String name)
        {
            for (final Art a : values())
            {
                if (a.getSerializedName().equals(name))
                {
                    return a;
                }
            }
            return SCHWINGDRACHE;
        }
    }

    public static final int TAG = 24_000;
    public static final int BIS_GROSS = 5 * TAG;
    /** Eine Mahlzeit bringt ein Junges so viele Ticks weiter. */
    public static final int MAHLZEIT = TAG / 4;
    /** 45 Sekunden Kraftflug. */
    public static final int FLUG_AUSDAUER = 900;
    /** 8 Sekunden unter der Erde. */
    public static final int GRAB_AUSDAUER = 160;
    public static final double FLUG_TEMPO = 1.2;
    public static final double SCHWIMM_TEMPO = 1.1;
    public static final double SCHLEPP_TEMPO = 0.6;
    public static final double GRAB_TEMPO = 0.45;
    public static final int KOENNEN_PAUSE = 60;
    public static final int GIFT = 120;
    public static final double STICH_WEITE = 5;
    public static final double BOOT_WEITE = 8;
    public static final double WURF_WEITE = 3;
    private static final int LUFT_AB = 5;
    /** So viele Ticks steht er schon oben, bevor der Reiter wieder lenkt: Erst dann weiss dessen Spiel, wo er ist. */
    private static final int AUSTRITT = 5;
    private static final EntityDataAccessor<Integer> ART = SynchedEntityData.defineId(Verwandter.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> KLEIN = SynchedEntityData.defineId(Verwandter.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> AUSDAUER = SynchedEntityData.defineId(Verwandter.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> UNTEN = SynchedEntityData.defineId(Verwandter.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> BEREIT = SynchedEntityData.defineId(Verwandter.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> SCHLEPPT = SynchedEntityData.defineId(Verwandter.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation STICH = RawAnimation.begin().thenPlay("attack.stich");
    private static final RawAnimation AUSBRUCH = RawAnimation.begin().thenPlay("attack.ausbruch");

    private int wuchs;
    private int ausdauer;
    private int pause;
    private int bissPause;
    private int luft;
    private int austritt;
    private double hoeheVorher;
    private boolean kraftflug;
    private Boat boot;
    /** Die letzte Stelle, an der er sicher herauskaeme. */
    private Vec3 ausstieg;

    public Verwandter(final EntityType<? extends Verwandter> type, final Level level)
    {
        super(type, level);
        xpReward = 0;
        praege(Art.SCHWINGDRACHE, false);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Animal.createMobAttributes().add(Attributes.MAX_HEALTH, 60).add(Attributes.MOVEMENT_SPEED, 0.28).add(Attributes.ATTACK_DAMAGE, 7)
                .add(Attributes.ARMOR, 6).add(Attributes.FOLLOW_RANGE, 24).add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(ART, 0);
        builder.define(KLEIN, false);
        builder.define(AUSDAUER, 0);
        builder.define(UNTEN, false);
        builder.define(BEREIT, true);
        builder.define(SCHLEPPT, false);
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

    // ---------------------------------------------------------------- Gestalt und Wachsen

    /** Ein neuer Verwandter bei seinem Besitzer: aus dem Nest, aus dem Ei oder gefuettert. */
    public static Verwandter bringe(final ServerLevel level, final Art art, final boolean klein, final Vec3 ort, final float blick, final Player herr)
    {
        final Verwandter v = FremdeEntities.VERWANDTER.get().create(level);
        if (v == null)
        {
            return null;
        }
        v.praege(art, klein);
        v.moveTo(ort.x, ort.y, ort.z, blick, 0);
        level.addFreshEntity(v);
        v.zaehmversuch(herr, true);
        return v;
    }

    public Art art()
    {
        return Art.values()[entityData.get(ART)];
    }

    public boolean klein()
    {
        return entityData.get(KLEIN);
    }

    public void praege(final Art art, final boolean klein)
    {
        entityData.set(ART, art.ordinal());
        entityData.set(KLEIN, klein);
        getAttribute(Attributes.SCALE).setBaseValue(klein ? 0.35 : 1);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(klein ? 16 : art.leben);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(klein ? 2 : art.schaden);
        getAttribute(Attributes.ARMOR).setBaseValue(art.ruestung);
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(art.tempo);
        setHealth(getMaxHealth());
        ausdauer = ausdauerMax();
        entityData.set(AUSDAUER, ausdauer);
        refreshDimensions();
    }

    public void wachse(final int ticks)
    {
        if (!klein())
        {
            return;
        }
        wuchs += ticks;
        if (wuchs >= BIS_GROSS)
        {
            wuchs = 0;
            praege(art(), false);
            if (level() instanceof ServerLevel sl)
            {
                sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + getBbHeight(), getZ(), 20, 1, 0.6, 1, 0);
            }
            if (getOwner() instanceof Player p)
            {
                p.displayClientMessage(Component.translatable("verwandter.fremde.gross", getDisplayName()).withStyle(ChatFormatting.GOLD), false);
            }
        }
    }

    public int wuchs()
    {
        return wuchs;
    }

    /** Modell, Textur und Animationen in assets/fremde. */
    public String gestalt()
    {
        return art().getSerializedName();
    }

    @Override
    protected EntityDimensions getDefaultDimensions(final Pose pose)
    {
        return art().wild().getDimensions();
    }

    @Override
    public void onSyncedDataUpdated(final EntityDataAccessor<?> feld)
    {
        super.onSyncedDataUpdated(feld);
        if (ART.equals(feld) || KLEIN.equals(feld))
        {
            refreshDimensions();
        }
        if (UNTEN.equals(feld))
        {
            noPhysics = unten();
        }
    }

    @Override
    protected Component getTypeName()
    {
        final Component name = art().wild().getDescription();
        return klein() ? Component.translatable("verwandter.fremde.junges", name) : name;
    }

    /** Der Leib ist viel laenger als die Trefferflaeche. */
    @Override
    public AABB getBoundingBoxForCulling()
    {
        return getBoundingBox().inflate(6, 1, 6);
    }

    // ---------------------------------------------------------------- Ablauf

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        final ServerLevel level = (ServerLevel) level();
        wachse(1);
        pause = Math.max(0, pause - 1);
        bissPause = Math.max(0, bissPause - 1);
        entityData.set(BEREIT, pause == 0);
        if (tickCount % 40 == 0 && getTarget() == null && getHealth() < getMaxHealth())
        {
            heal(getMaxHealth() * 0.01f);
        }
        if (unten())
        {
            graben(level);
        }
        else
        {
            ausdauerZaehlen();
        }
        if (reiter() != null && art() == Art.LINDWURM && isInWater() && tickCount % 20 == 0)
        {
            reiter().addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 60, 0, true, false, true));
            if (reiter().isUnderWater())
            {
                // Unter 10 Sekunden Rest flackert die Nachtsicht
                reiter().addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, true, false, true));
            }
        }
        if (boot != null)
        {
            schleppen();
        }
        final LivingEntity ziel = getTarget();
        if (reiter() == null && art() == Art.SCHWINGDRACHE && !klein() && pause == 0 && ziel != null && ziel.isAlive() && distanceTo(ziel) <= STICH_WEITE)
        {
            stechen(level);
        }
    }

    // ---------------------------------------------------------------- Die Taste: jeder kann eine Sache

    @Override
    public boolean befehl(final boolean sturz)
    {
        if (sturz || klein() || !(level() instanceof ServerLevel level))
        {
            return false;
        }
        return switch (art())
        {
            case SCHWINGDRACHE -> pause == 0 && stechen(level);
            case LINDWURM -> anhaengen();
            case WYRM -> unten() ? hervor(level) : tauchen(level);
        };
    }

    @Override
    public boolean beissen()
    {
        if (bissPause > 0 || klein() || unten() || reiter() == null || !(level() instanceof ServerLevel level))
        {
            return false;
        }
        bissPause = fantasyserver.fremde.drache.Reiterbiss.PAUSE;
        playSound(SoundEvents.PHANTOM_BITE, 1f, 0.7f);
        fantasyserver.fremde.drache.Reiterbiss.beissen(level, this, reiter(), this::kampfziel);
        return true;
    }

    @Override
    public String tastenhinweis()
    {
        return "drache.fremde.tasten." + art().name().toLowerCase(java.util.Locale.ROOT);
    }

    /** Sticht den naechsten Gegner vor ihm. @return ob er getroffen hat */
    public boolean stechen(final ServerLevel level)
    {
        pause = KOENNEN_PAUSE;
        triggerAnim("ausloeser", "stich");
        level.playSound(null, blockPosition(), FremdeSounds.SCHWINGDRACHE_STICH.get(), SoundSource.NEUTRAL, 1.2f, 1.1f);
        final LivingEntity ziel = level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(STICH_WEITE), e -> kampfziel(e) && hasLineOfSight(e)).stream()
                .min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
        if (ziel == null || !ziel.hurt(level.damageSources().mobAttack(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * 1.5f))
        {
            return false;
        }
        ziel.addEffect(new MobEffectInstance(MobEffects.POISON, GIFT, 1), this);
        return true;
    }

    // ---------------------------------------------------------------- Lindwurm: Schlepptau

    public boolean schleppt()
    {
        return entityData.get(SCHLEPPT);
    }

    /** Nimmt das naechste Boot ins Schlepptau oder laesst es los. @return ob sich etwas geaendert hat */
    public boolean anhaengen()
    {
        if (boot != null)
        {
            loesen();
            return true;
        }
        boot = level().getEntitiesOfClass(Boat.class, getBoundingBox().inflate(BOOT_WEITE), b -> !b.isRemoved()).stream()
                .min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
        if (reiter() != null)
        {
            reiter().displayClientMessage(Component.translatable(boot == null ? "verwandter.fremde.keinboot" : "verwandter.fremde.boot"), true);
        }
        entityData.set(SCHLEPPT, boot != null);
        if (boot != null)
        {
            playSound(SoundEvents.LEASH_KNOT_PLACE, 1f, 0.8f);
        }
        return boot != null;
    }

    private void loesen()
    {
        boot = null;
        entityData.set(SCHLEPPT, false);
        playSound(SoundEvents.LEASH_KNOT_BREAK, 1f, 0.8f);
    }

    /** Ein Zug am Boot. Wer darin sitzt, faehrt mit. */
    public void schleppen()
    {
        if (boot.isRemoved() || boot.level() != level() || distanceTo(boot) > 2 * BOOT_WEITE || reiter() == null)
        {
            loesen();
            return;
        }
        final Vec3 zu = position().subtract(boot.position());
        final double weit = zu.horizontalDistance() - 4.5;
        if (weit > 0)
        {
            final Vec3 zug = new Vec3(zu.x, 0, zu.z).normalize().scale(Math.min(SCHLEPP_TEMPO * 1.2, weit * 0.2));
            boot.setDeltaMovement(zug.x, boot.getDeltaMovement().y, zug.z);
            boot.setYRot((float) (Math.atan2(zu.z, zu.x) * 180 / Math.PI) - 90);
            boot.hurtMarked = true;
        }
    }

    // ---------------------------------------------------------------- Wyrm: durch den Boden

    public boolean unten()
    {
        return entityData.get(UNTEN);
    }

    private void setzeUnten(final boolean ja)
    {
        entityData.set(UNTEN, ja);
        noPhysics = ja;
        setDeltaMovement(Vec3.ZERO);
        resetFallDistance();
    }

    /** Taucht mit seinem Reiter ab. @return ob der Boden es zulaesst */
    public boolean tauchen(final ServerLevel level)
    {
        if (art() != Art.WYRM || klein() || unten() || pause > 0 || ausdauer < 40 || !onGround())
        {
            return false;
        }
        if (!Graben.tauchbar(level, this))
        {
            if (reiter() != null)
            {
                reiter().displayClientMessage(Component.translatable(Graben.bewohnt(level, position()) ? "verwandter.fremde.bewohnt" : "verwandter.fremde.hart"), true);
            }
            return false;
        }
        ausstieg = position();
        austritt = 0;
        Graben.staub(level, getX(), getY(), getZ(), 40, 0.9);
        level.playSound(null, blockPosition(), FremdeSounds.WYRM_GRABEN.get(), SoundSource.NEUTRAL, 1.2f, 0.9f);
        setzeUnten(true);
        setPos(getX(), getY() - Graben.TIEFE, getZ());
        return true;
    }

    /** Ein Tick unter der Erde: Er folgt dem Blick des Reiters, solange Boden und Ausdauer reichen. */
    public void graben(final ServerLevel level)
    {
        getNavigation().stop();
        setDeltaMovement(Vec3.ZERO);
        if (austritt > 0)
        {
            if (--austritt == 0)
            {
                setzeUnten(false);
            }
            return;
        }
        ausdauer = Math.max(0, ausdauer - 1);
        if (tickCount % 10 == 0 || ausdauer == 0)
        {
            entityData.set(AUSDAUER, ausdauer);
        }
        final Player p = reiter();
        if (p == null || ausdauer == 0)
        {
            hervor(level);
            return;
        }
        if (tickCount % 10 == 0)
        {
            // Unter der Erde sieht man nichts: Sonst zeigte der Ritt jede Hoehle und jedes Erz
            p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 30, 0, true, false, false));
            p.displayClientMessage(Component.translatable("verwandter.fremde.unten", ausdauer / 20 + 1), true);
        }
        setYRot(p.getYRot());
        yBodyRot = getYRot();
        yHeadRot = getYRot();
        if (p.zza > 0)
        {
            schieben(level, blickweg(p.getXRot(), p.getYRot()));
        }
        if (tickCount % 2 == 0)
        {
            Graben.staub(level, getX(), getY() + Graben.TIEFE, getZ(), 6, 0.5);
        }
        if (tickCount % 20 == 0)
        {
            level.playSound(null, blockPosition(), FremdeSounds.WYRM_GRABEN.get(), SoundSource.NEUTRAL, 0.7f, 1f);
        }
        if (level.noCollision(this, getBoundingBox()))
        {
            // Herausgekommen, ob oben oder in einer Hoehle
            hervor(level);
        }
        else if (tickCount % 5 == 0)
        {
            final Vec3 v = Graben.ausstieg(level, this);
            ausstieg = v == null ? ausstieg : v;
        }
    }

    /** Ein ungefaehr waagerechter Blick haelt die Tiefe. */
    public static Vec3 blickweg(final float nick, final float gier)
    {
        return Vec3.directionFromRotation(Math.abs(nick) < 20 ? 0 : nick, gier).scale(GRAB_TEMPO);
    }

    /** Schiebt sich weiter, an festem Boden gleitet er entlang. @return ob er vorankam */
    public boolean schieben(final ServerLevel level, final Vec3 weg)
    {
        for (final Vec3 v : new Vec3[] {weg, new Vec3(weg.x, 0, weg.z), new Vec3(weg.x, 0, 0), new Vec3(0, 0, weg.z), new Vec3(0, weg.y, 0)})
        {
            if (v.lengthSqr() > 0.001 && Graben.platz(level, getBoundingBox().move(v)) && !Graben.bewohnt(level, position().add(v)))
            {
                setPos(position().add(v));
                return true;
            }
        }
        return false;
    }

    /** Bricht ueber sich hervor und wirft Gegner hoch. Ist ueber ihm kein Weg, nimmt er den letzten sicheren. */
    public boolean hervor(final ServerLevel level)
    {
        if (!unten() || austritt > 0)
        {
            return false;
        }
        final Vec3 v = Graben.ausstieg(level, this);
        final Vec3 ort = v != null ? v : ausstieg != null ? ausstieg : position();
        setPos(ort);
        austritt = AUSTRITT;
        pause = 20;
        triggerAnim("ausloeser", "ausbruch");
        Graben.staub(level, ort.x, ort.y, ort.z, 60, 1.1);
        level.playSound(null, blockPosition(), FremdeSounds.WYRM_AUSBRUCH.get(), SoundSource.NEUTRAL, 1.3f, 1.1f);
        for (final LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(WURF_WEITE - 1), this::kampfziel))
        {
            if (e.hurt(level.damageSources().mobAttack(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE)))
            {
                e.setDeltaMovement(e.getDeltaMovement().x, 0.7, e.getDeltaMovement().z);
                e.hurtMarked = true;
            }
        }
        if (reiter() != null)
        {
            reiter().removeEffect(MobEffects.BLINDNESS);
        }
        return true;
    }

    /** Ist jemand gerade mit einem Wyrm unter der Erde? Dann erstickt er dort nicht, und niemand trifft ihn. */
    public static boolean geborgen(final Entity wer)
    {
        return wer.getVehicle() instanceof Verwandter v && v.unten();
    }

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

    // ---------------------------------------------------------------- Fuettern und Aufsitzen

    @Override
    protected boolean zaehmfutter(final ItemStack stack)
    {
        return stack.is(ItemTags.MEAT) || art() == Art.LINDWURM && stack.is(ItemTags.FISHES);
    }

    /** Zahm kommt er zur Welt. */
    @Override
    protected boolean zaehmbar()
    {
        return false;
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

    /** Futter heilt und laesst ein Junges schneller wachsen. Leere Hand: aufsitzen, schleichend hinsetzen. */
    @Override
    public InteractionResult mobInteract(final Player spieler, final InteractionHand hand)
    {
        final ItemStack stack = spieler.getItemInHand(hand);
        final boolean client = level().isClientSide();
        if (isOwnedBy(spieler) && zaehmfutter(stack) && (klein() || getHealth() < getMaxHealth()))
        {
            if (!client)
            {
                final FoodProperties essen = stack.getFoodProperties(this);
                heal(Math.max(essen == null ? 4 : essen.nutrition(), getMaxHealth() * 0.1f));
                usePlayerItem(spieler, hand, stack);
                playSound(SoundEvents.GENERIC_EAT, 0.8f, 0.8f);
                level().broadcastEntityEvent(this, (byte) 7);
                wachse(MAHLZEIT);
            }
            return InteractionResult.sidedSuccess(client);
        }
        if (isOwnedBy(spieler) && !klein() && stack.isEmpty() && hand == InteractionHand.MAIN_HAND && !spieler.isShiftKeyDown() && !isVehicle())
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
        return super.mobInteract(spieler, hand);
    }

    // ---------------------------------------------------------------- Reiten

    @Override
    public Player reiter()
    {
        return getFirstPassenger() instanceof Player p && isOwnedBy(p) ? p : null;
    }

    /** Unter der Erde lenkt der Server: Das Spiel des Reiters hielte jeden Schritt durch den Boden fuer einen Fehler. */
    @Override
    public LivingEntity getControllingPassenger()
    {
        return unten() ? null : reiter() != null ? reiter() : super.getControllingPassenger();
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(final Entity passagier, final EntityDimensions masse, final float teil)
    {
        return new Vec3(0, art().sitz * teil, -0.1 * teil).yRot(-getYRot() * ((float) Math.PI / 180f));
    }

    /** Wer unter der Erde absteigt, kommt oben an. */
    @Override
    public Vec3 getDismountLocationForPassenger(final LivingEntity wer)
    {
        if (unten() && level() instanceof ServerLevel level)
        {
            final Vec3 v = Graben.ausstieg(level, this);
            return v != null ? v : ausstieg != null ? ausstieg : super.getDismountLocationForPassenger(wer);
        }
        return super.getDismountLocationForPassenger(wer);
    }

    @Override
    protected Vec3 getRiddenInput(final Player reiter, final Vec3 eingabe)
    {
        if (luft >= LUFT_AB && art() == Art.SCHWINGDRACHE || schwimmt())
        {
            return Vec3.ZERO;
        }
        final float vor = reiter.zza;
        return new Vec3(reiter.xxa * 0.5f, 0, vor < 0 ? vor * 0.3f : vor);
    }

    @Override
    protected float getRiddenSpeed(final Player reiter)
    {
        return (float) getAttributeValue(Attributes.MOVEMENT_SPEED);
    }

    public boolean schwimmt()
    {
        return art() == Art.LINDWURM && isInWater();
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
        if (schwimmt())
        {
            setDeltaMovement(Jungdrache.kraftflug(getDeltaMovement(), reiter.getLookAngle(), reiter.zza, springt, schleppt() ? SCHLEPP_TEMPO : SCHWIMM_TEMPO));
        }
        else if (art() == Art.SCHWINGDRACHE)
        {
            if (hatKraft(reiter) && (luft >= LUFT_AB || springt))
            {
                setDeltaMovement(Jungdrache.kraftflug(getDeltaMovement(), reiter.getLookAngle(), reiter.zza, springt, FLUG_TEMPO));
            }
            else if (luft >= LUFT_AB)
            {
                setDeltaMovement(Jungdrache.gleitflug(getDeltaMovement().add(0, -0.08, 0), Vec3.directionFromRotation(0, getYRot()), reiter.zza > 0));
            }
        }
    }

    @Override
    public void travel(final Vec3 eingabe)
    {
        if (!unten())
        {
            super.travel(eingabe);
        }
    }

    /** Darf er mit Kraft fliegen? Unter Flugbann oder erschoepft gleitet er nur noch. */
    public boolean hatKraft(final Player reiter)
    {
        return art() == Art.SCHWINGDRACHE && Config.DRACHE_FLIEGEN.get() && entityData.get(AUSDAUER) > 0 && !reiter.hasEffect(FremdeEffekte.FLUGBANN);
    }

    public boolean inDerLuft()
    {
        return art() == Art.SCHWINGDRACHE && luft >= LUFT_AB && reiter() != null;
    }

    @Override
    public boolean zaehltAlsFlug(final boolean gleitflug)
    {
        return inDerLuft() && !reiter().hasEffect(FremdeEffekte.FLUGBANN) && (kraftflug || gleitflug);
    }

    /** Vor ihnen hat am Himmel niemand Respekt. */
    @Override
    public boolean gefuerchtet()
    {
        return false;
    }

    public int ausdauerMax()
    {
        return art() == Art.WYRM ? GRAB_AUSDAUER : FLUG_AUSDAUER;
    }

    @Override
    public float ausdauerAnteil()
    {
        return art() == Art.LINDWURM ? -1 : entityData.get(AUSDAUER) / (float) ausdauerMax();
    }

    @Override
    public boolean bereit()
    {
        return entityData.get(BEREIT);
    }

    private void ausdauerZaehlen()
    {
        kraftflug = inDerLuft() && getY() - hoeheVorher > -0.05;
        hoeheVorher = getY();
        if (kraftflug)
        {
            ausdauer = Math.max(0, ausdauer - 1);
        }
        else if (luft == 0)
        {
            ausdauer = Math.min(ausdauerMax(), ausdauer + (art() == Art.WYRM ? 1 : 3));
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
        return super.isNoGravity() || inDerLuft() || unten();
    }

    @Override
    public void aiStep()
    {
        final boolean frei = !unten() && !onGround() && !isInWater() && !isInLava() && level().noCollision(this, getBoundingBox().move(0, -0.8, 0));
        luft = frei ? luft + 1 : 0;
        super.aiStep();
    }

    @Override
    public boolean causeFallDamage(final float distanz, final float faktor, final DamageSource quelle)
    {
        return false;
    }

    @Override
    public boolean canDrownInFluidType(final net.neoforged.neoforge.fluids.FluidType typ)
    {
        return art() != Art.LINDWURM && super.canDrownInFluidType(typ);
    }

    // ---------------------------------------------------------------- Allgemeines

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putString("Art", art().getSerializedName());
        tag.putBoolean("Junges", klein());
        tag.putInt("Wuchs", wuchs);
        tag.putInt("Ausdauer", ausdauer);
        if (unten() && ausstieg != null)
        {
            tag.putLong("Ausstieg", BlockPos.containing(ausstieg).asLong());
        }
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        final float leben = tag.contains("Health") ? tag.getFloat("Health") : Float.MAX_VALUE;
        praege(Art.von(tag.getString("Art")), tag.getBoolean("Junges"));
        setHealth(Math.min(leben, getMaxHealth()));
        wuchs = tag.getInt("Wuchs");
        ausdauer = tag.contains("Ausdauer") ? Math.min(tag.getInt("Ausdauer"), ausdauerMax()) : ausdauerMax();
        entityData.set(AUSDAUER, ausdauer);
        if (tag.contains("Ausstieg"))
        {
            // Unter der Erde gespeichert: Er taucht gleich wieder auf
            ausstieg = Vec3.atBottomCenterOf(BlockPos.of(tag.getLong("Ausstieg")));
            setzeUnten(true);
            ausdauer = 0;
        }
    }

    /** Ein Junges kehrt als Junges wieder. */
    @Override
    public void die(final DamageSource quelle)
    {
        // Vorher festhalten, eintragen erst, wenn ihn niemand mehr rettet (ein anderer Mod kann den Tod abbrechen)
        final CompoundTag stand = !isRemoved() && !dead && isTame() && !level().isClientSide() ? saveWithoutId(new CompoundTag()) : null;
        super.die(quelle);
        if (stand != null && dead)
        {
            fantasyserver.fremde.drache.EigeneDrachen.gefallen(this, stand);
        }
    }

    private SoundEvent stimme(final String art)
    {
        return BuiltInRegistries.SOUND_EVENT.get(fantasyserver.fremde.Fremde.id("entity." + gestalt() + "." + art));
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return unten() ? null : stimme("ambient");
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

    /** Man lebt mit ihnen. */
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
                return state.setAndContinue(art() == Art.WYRM ? DefaultAnimations.SIT : art() == Art.LINDWURM ? Lindwurm.LAUERN : DefaultAnimations.IDLE);
            }
            if (schwimmt())
            {
                return state.setAndContinue(DefaultAnimations.SWIM);
            }
            if (luft >= LUFT_AB && art() == Art.SCHWINGDRACHE)
            {
                return state.setAndContinue(DefaultAnimations.FLY);
            }
            return state.setAndContinue(state.isMoving() ? DefaultAnimations.WALK : DefaultAnimations.IDLE);
        }));
        controllers.add(new software.bernie.geckolib.animation.AnimationController<>(this, "biss", 2, state -> {
            if (swinging)
            {
                return state.setAndContinue(art() == Art.SCHWINGDRACHE ? DefaultAnimations.ATTACK_STRIKE : DefaultAnimations.ATTACK_BITE);
            }
            state.getController().forceAnimationReset();
            return software.bernie.geckolib.animation.PlayState.STOP;
        }));
        controllers.add(Animationen.ausloeser(this, "stich", STICH).triggerableAnim("ausbruch", AUSBRUCH));
    }
}
