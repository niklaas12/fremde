package fantasyserver.fremde.entity;

import fantasyserver.fremde.drache.Drachenelement;
import fantasyserver.fremde.drache.Drachenhort;
import fantasyserver.fremde.drache.Drachenstufe;
import fantasyserver.fremde.drache.HortDaten;
import fantasyserver.fremde.drache.Zureiten;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.kompat.Herkunft;
import fantasyserver.fremde.unruhe.Unruhe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

/**
 * Gemeinsame Basis der echten Drachen (docs/fremde/13-echte-drachen.md). Jedes Element ist eine eigene Art mit eigener Klasse
 * ({@link Feuerdrache}, {@link Erddrache}, {@link Wasserdrache}, {@link Luftdrache},
 * {@link Lichtdrache}, {@link Schattendrache}), die {@link Drachenstufe} ist eine gespeicherte Eigenschaft.
 * <ul>
 *     <li>Ab Erwachsen gehoert er zu einem {@link Drachenhort} und schlaeft neben seinem Gold. Ihn wecken Hortfrevel, Laerm
 *     ({@link #LAERM_SCHWELLE} abgebaute Bloecke in {@link #LAERM_WEITE} Bloecken), kaempfende Hortwaechter und ein Schlag. Nach
 *     {@link #RUHE_BIS_SCHLAF} Ticks ohne Gegner schlaeft er wieder ein.</li>
 *     <li>Jung streift er umher, beachtet nur, wer ihm auf {@link #JUNG_WEITE} Bloecke nahe kommt, und flieht unter einem Viertel Leben.</li>
 *     <li>Kampf in drei Phasen: Biss und Schwanzhieb, ab zwei Dritteln Leben dazu der Odem, ab einem Drittel auch Flug und Sturzangriffe
 *     (jung schon ab zwei Dritteln). Alt kommt das Elementarfeld dazu ({@link #FELD_DAUER}), uralt der Drachenruf, vor dem nur Deckung schuetzt.</li>
 *     <li>Erstgeboren kaempft er am Drachenaltar nach eigenen Regeln ({@link fantasyserver.fremde.drache.Urkampf}).</li>
 *     <li>Heilig ruht er wach an seinem {@link fantasyserver.fremde.drache.Heiligtum}. Laerm stoert ihn nicht, und er wehrt sich nur gegen
 *     jene, die ihn schlagen, bestehlen oder ein Siegel brechen. Solange ein Siegelstein steht, schliessen sich seine Wunden.</li>
 *     <li>Einen Dieb verfolgt er bis {@link #JAGD_WEITE} Bloecke vom Hort und hoechstens {@link #JAGD_DAUER} Ticks. Aus der Hoehle kommt er auf
 *     Wegen, die nur er kennt: Steht der Dieb weit weg unter freiem Himmel, erscheint er ueber ihm. Auch an bewohnten Orten greift
 *     er ihn an, aber nur ihn, und die Unruhe der Region steigt.</li>
 * </ul>
 */
public abstract class EchterDrache extends Fremdfuerst implements Ereigniswesen
{
    public static final double LAERM_WEITE = 12;
    public static final int LAERM_SCHWELLE = 12;
    public static final int LAERM_ABKLINGEN = 200;
    public static final int RUHE_BIS_SCHLAF = 400;
    public static final double JAGD_WEITE = 256;
    public static final int JAGD_DAUER = 6000;
    /** Ab dieser Entfernung holt er den Dieb unter freiem Himmel ein. */
    public static final double EINHOLEN_AB = 40;
    /** Jagt er den Dieb an einem bewohnten Ort, steigt dort alle so viele Ticks die Unruhe um {@link #HEIMSUCHEN_UNRUHE}. */
    public static final int HEIMSUCHEN_TAKT = 1200;
    public static final double HEIMSUCHEN_UNRUHE = 2;
    public static final double ODEM_WEITE = 10;
    public static final double ODEM_WEITE_JUNG = 6;
    /** Je Stoss, alle {@link #ODEM_TAKT} Ticks. */
    public static final float ODEM_SCHADEN = 7.5f;
    public static final int ODEM_TAKT = 10;
    public static final int ODEM_TAKT_ERST = 8;
    public static final int ODEM_PAUSE = 200;
    public static final float SCHWANZ_SCHADEN = 9f;
    public static final double SCHWANZ_WEITE = 5.5;
    public static final int SCHWANZ_PAUSE = 100;
    public static final float STURZ_SCHADEN = 14f;
    public static final int FLUG_PAUSE = 300;
    /** Jung greift er nur an, wer so nah kommt oder ihn schlaegt. */
    public static final double JUNG_WEITE = 14;
    /** So lange flieht er schwer verletzt, dann ist er fort. */
    public static final int FLUCHT_DAUER = 600;
    public static final float FLUCHT_AB = 0.25f;
    /** Elementarfeld: Vorwarnung, dann Wirkung bis {@link #FELD_DAUER}. */
    public static final int FELD_WARNUNG = 40;
    public static final int FELD_DAUER = 240;
    public static final int FELD_PAUSE = 500;
    public static final double FELD_RADIUS = 8;
    /** Erstgeborene ab der dritten Phase. */
    public static final double FELD_RADIUS_GROSS = 14;
    public static final int FELD_PAUSE_GROSS = 340;
    public static final int FLUG_PAUSE_KURZ = 100;
    /** Schaden von Drachenruf und letztem Atem: wie der Schrei des Waechters, aber wer daran stirbt, liest, was geholfen haette. */
    public static final ResourceKey<net.minecraft.world.damagesource.DamageType> SCHREI = ResourceKey.create(Registries.DAMAGE_TYPE, fantasyserver.fremde.Fremde.id("drachenschrei"));
    /** Drachenruf: so viele Ticks bleiben, um in Deckung zu gehen. */
    public static final int RUF_LADEN = 80;
    public static final int RUF_PAUSE = 700;
    public static final double RUF_WEITE = 24;
    public static final float RUF_SCHADEN = 18f;
    /** So viele Ticks taumelt ein Heiliger, wenn ein Siegel bricht. */
    public static final int TAUMELN = 70;
    private static final int ODEM_AB = 18;
    /** Drei Sekunden, jung anderthalb. Die Animationen attack.feuer_lang und attack.feuer sind genauso lang. */
    public static final int ODEM_DAUER = 60;
    public static final int ODEM_DAUER_JUNG = 30;
    private static final int ODEM_NACH = 8;
    /** So viel Grad je Tick dreht er sich beim Speien hoechstens mit: Wer seitlich laeuft, kommt heraus. */
    private static final float ODEM_DREHEN = 2.5f;
    private static final int SCHWANZ_TRIFFT = 12;
    private static final int STURZ_FRIST = 50;
    private static final double BETT_WEITE = 5;
    private static final TicketType<ChunkPos> TICKET = TicketType.create("fremde_feuerdrache", Comparator.comparingLong(ChunkPos::toLong), 100);

    private static final EntityDataAccessor<Boolean> SCHLAEFT = SynchedEntityData.defineId(EchterDrache.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> STUFE = SynchedEntityData.defineId(EchterDrache.class, EntityDataSerializers.INT);
    /** Wohin er gerade speit, so lang wie die Weite, sonst null. Das Bild macht der Client ({@link fantasyserver.fremde.drache.Odem}). */
    private static final EntityDataAccessor<org.joml.Vector3f> ODEM_STROM = SynchedEntityData.defineId(EchterDrache.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Boolean> FLIEGT = SynchedEntityData.defineId(EchterDrache.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation SCHLAF = RawAnimation.begin().thenLoop("misc.schlafen");
    private static final RawAnimation RUFEN = RawAnimation.begin().thenPlay("misc.rufen");
    private static final RawAnimation SCHWANZ = RawAnimation.begin().thenPlay("attack.schwanz");
    private static final RawAnimation ODEM = RawAnimation.begin().thenPlay("attack.feuer");
    private static final RawAnimation ODEM_LANG = RawAnimation.begin().thenPlay("attack.feuer_lang");

    private BlockPos hort;
    private BlockPos bett;
    private UUID dieb;
    private int jagd;
    private int laerm;
    private int ohneZiel;
    private int odem;
    private int odemPause = 60;
    private int zuletztGespien;
    private int schwanz;
    private int schwanzPause;
    /** Rest beim Verkuerzen der Pausen */
    private double eile;
    private int flugPause;
    private int sturz;
    private int kreis;
    private int stuerze;
    private double winkel;
    private int flucht;
    private int feld;
    private int feldPause = 100;
    private Vec3 feldMitte = Vec3.ZERO;
    private int ruf;
    private int rufPause = 200;
    private boolean jungerGerufen;
    private Zureiten ritt;
    private int taumelt;
    /** Nur bei Erstgeborenen. */
    private fantasyserver.fremde.drache.Urkampf ur;
    /** Wer einen Heiligen gereizt hat. Alle anderen laesst er in Ruhe. */
    private final java.util.Set<UUID> zorn = new java.util.HashSet<>();

    protected EchterDrache(final EntityType<? extends EchterDrache> typ, final Level level, final BossEvent.BossBarColor farbe)
    {
        super(typ, level, farbe);
        xpReward = Drachenstufe.ERWACHSEN.erfahrung;
    }

    /** Werte der Stufe Erwachsen, die anderen Stufen setzt {@link #setzeStufe}. */
    public static AttributeSupplier.Builder attribute()
    {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, Drachenstufe.ERWACHSEN.leben).add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.ATTACK_DAMAGE, Drachenstufe.ERWACHSEN.schaden).add(Attributes.ATTACK_KNOCKBACK, 1).add(Attributes.ARMOR, 12)
                .add(Attributes.ARMOR_TOUGHNESS, 4).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, 48)
                .add(Attributes.STEP_HEIGHT, 1.6);
    }

    // ---------------------------------------------------------------- Eigenheiten der Elemente

    public abstract Drachenelement element();

    /** Der Odem trifft ein Wesen. @return ob er Schaden gemacht hat */
    protected abstract boolean odemTrifft(ServerLevel level, LivingEntity e, float schaden);

    /** Wie eng der Odem ist: 1 waere eine Linie, 0 ein Halbkreis. */
    protected double odemEnge()
    {
        return 0.8;
    }

    /** Was der Odem am Boden hinterlaesst. */
    protected void odemBoden(final ServerLevel level, final BlockPos p)
    {
    }

    /** Ob ihm gerade nicht die Schwaeche seines Elements den Atem nimmt. */
    public boolean odemBereit()
    {
        return true;
    }

    /** Partikel des Elementarfelds, alle 5 Ticks. */
    protected abstract void feldBild(ServerLevel level, Vec3 mitte, boolean warnung);

    /** Wirkung des Elementarfelds in jedem Tick nach der Vorwarnung. @param t Ticks seit Ende der Vorwarnung, ab 1 */
    protected abstract void feldWirkt(ServerLevel level, List<LivingEntity> darin, int t);

    /** Ob er sein Elementarfeld gerade legen kann. */
    protected boolean feldBereit()
    {
        return true;
    }

    /** So hoch reicht das Elementarfeld ueber den Boden. */
    protected double feldHoehe()
    {
        return 3;
    }

    /** Ohne Fluegel fliegt er nie: Statt abzuheben springt er, die Schwerkraft wirkt weiter. */
    protected boolean hatFluegel()
    {
        return true;
    }

    /** Ob er sich gerade schwimmend bewegt, nur fuer die Darstellung. */
    protected boolean schwimmt()
    {
        return false;
    }

    /** Ob ihn seine Fluegel gerade tragen. */
    public boolean flugBereit()
    {
        return true;
    }

    /** Ab dieser Phase fliegt er auch auf einen nahen Gegner zu. */
    protected int flugAbPhase()
    {
        return 3;
    }

    /** So viele Ticks bleibt er nach einem Flug am Boden. */
    protected int flugPause()
    {
        return FLUG_PAUSE;
    }

    /** Eigene Handlung des Elements, bevor er zuschlaegt oder speit. @return ob er damit beschaeftigt ist */
    protected boolean eigenes(final ServerLevel level, final LivingEntity ziel)
    {
        return false;
    }

    /** Ob gerade {@link #eigenes} seine Schritte lenkt. */
    protected boolean beschaeftigt()
    {
        return false;
    }

    /** So viele Sturzangriffe, bis er landet. */
    protected int stuerzeJeFlug()
    {
        return 2;
    }

    /** So viele Ticks kreist er vor jedem Sturzangriff. */
    protected int kreisen()
    {
        return 50;
    }

    /** Ende eines Sturzangriffs. */
    protected void aufprall(final ServerLevel level)
    {
    }

    // ---------------------------------------------------------------- Stufe

    public Drachenstufe stufe()
    {
        return Drachenstufe.values()[entityData.get(STUFE)];
    }

    /** Setzt Leben, Schaden, Groesse und Erfahrung der Stufe. Der Anteil des Lebens bleibt, Zuschlaege der Welt-Stufe auch. */
    public void setzeStufe(final Drachenstufe s)
    {
        final float anteil = getHealth() / getMaxHealth();
        entityData.set(STUFE, s.ordinal());
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(s.leben);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(s.schaden);
        getAttribute(Attributes.SCALE).setBaseValue(s.groesse);
        fantasyserver.fremde.spawn.Staerke.profilErneuern(this);
        setHealth(getMaxHealth() * anteil);
        xpReward = s.erfahrung;
        ur = s != Drachenstufe.ERSTGEBOREN ? null : ur != null ? ur : new fantasyserver.fremde.drache.Urkampf(this);
        if (ur != null)
        {
            leisteVerdunkeln();
        }
        leisteBenennen();
    }

    /** Wilde Drachen, die von selbst erscheinen, sind jung. Aeltere haben einen Hort, der ihre Stufe setzt. */
    @Override
    public SpawnGroupData finalizeSpawn(final ServerLevelAccessor level, final DifficultyInstance schwierigkeit, final MobSpawnType grund, final SpawnGroupData daten)
    {
        final SpawnGroupData d = super.finalizeSpawn(level, schwierigkeit, grund, daten);
        if (grund == MobSpawnType.EVENT || grund == MobSpawnType.NATURAL)
        {
            setzeStufe(Drachenstufe.JUNG);
        }
        return d;
    }

    /** Alter Feuerdrache, Junger Erddrache. */
    @Override
    protected Component getTypeName()
    {
        return Component.translatable("drache.fremde.stufe." + stufe().getSerializedName(), super.getTypeName());
    }

    @Override
    protected ResourceKey<LootTable> getDefaultLootTable()
    {
        final ResourceKey<LootTable> k = super.getDefaultLootTable();
        return stufe() == Drachenstufe.ERWACHSEN ? k : ResourceKey.create(Registries.LOOT_TABLE, k.location().withSuffix("_" + stufe().getSerializedName()));
    }

    /** Faehigkeiten wachsen mit der Stufe wie der Biss. */
    @Override
    public float skaliert(final float basis)
    {
        return (float) (super.skaliert(basis) * stufe().schaden / Drachenstufe.ERWACHSEN.schaden);
    }

    @Override
    protected boolean bringtRuhe()
    {
        return stufe() != Drachenstufe.JUNG && !istGefolge(this);
    }

    /** Gerufene Geschwister eines Erstgeborenen hinterlassen nichts: Sonst waere sein Kampf eine Quelle fuer Drachenherzen. */
    @Override
    protected boolean shouldDropLoot()
    {
        return super.shouldDropLoot() && (stufe() == Drachenstufe.JUNG || !istGefolge(this));
    }

    public SoundEvent stimme(final String art)
    {
        return FremdeSounds.stimme(this, art);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(SCHLAEFT, false);
        builder.define(STUFE, Drachenstufe.ERWACHSEN.ordinal());
        builder.define(FLIEGT, false);
        builder.define(ODEM_STROM, new org.joml.Vector3f());
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new StillGoal());
        super.registerGoals();
    }

    // ---------------------------------------------------------------- Hort und Schlaf

    /** Bindet ihn an seinen Hort. Er legt sich gleich schlafen. */
    public void setzeHort(final BlockPos pos, final BlockPos platz)
    {
        hort = pos.immutable();
        bett = platz.immutable();
        einschlafen();
    }

    public BlockPos hort()
    {
        return hort;
    }

    /** Nimmt ein Wesen in sein Gefolge auf: Sie schaden einander nicht, und es verschwindet mit ihm. */
    public void nimm(final Mob m)
    {
        nimmAuf(m);
    }

    public void nimmWaechter(final Hortwaechter w)
    {
        nimmAuf(w);
    }

    public boolean schlaeft()
    {
        return entityData.get(SCHLAEFT);
    }

    public boolean fliegt()
    {
        return entityData.get(FLIEGT);
    }

    public void einschlafen()
    {
        landen();
        odem = 0;
        schwanz = 0;
        feld = 0;
        ruf = 0;
        jungerGerufen = false;
        dieb = null;
        laerm = 0;
        ohneZiel = 0;
        taumelt = 0;
        zorn.clear();
        if (heilig() && hort != null && level() instanceof ServerLevel sl)
        {
            fantasyserver.fremde.drache.Heiligtum.erneuere(sl, hort);
        }
        entityData.set(SCHLAEFT, true);
        getNavigation().stop();
        Ziele.vergessen(this);
        leisteZeigen(false);
    }

    /** Wacht auf und geht auf den Stoerenfried los, wenn er ihn angreifen darf. Seine Waechter wachen mit auf. */
    public void wecke(final LivingEntity wer)
    {
        reize(wer);
        if (schlaeft())
        {
            entityData.set(SCHLAEFT, false);
            laerm = 0;
            ohneZiel = 0;
            leisteZeigen(true);
            phaseNeu();
            if (level() instanceof ServerLevel sl)
            {
                sl.playSound(null, blockPosition(), stimme("ambient"), SoundSource.HOSTILE, 4f, 0.8f);
                sl.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1.5, getZ(), 30, 1.4, 0.8, 1.4, 0.02);
                triggerAnim("ausloeser", "rufen");
                if (heilig() && !fantasyserver.fremde.drache.Heiligtum.stehende(sl, hort).isEmpty())
                {
                    gegner(RUF_WEITE).forEach(p -> p.displayClientMessage(Component.translatable("drache.fremde.siegel.hinweis").withStyle(net.minecraft.ChatFormatting.GOLD), true));
                }
                sl.getEntitiesOfClass(Hortwaechter.class, getBoundingBox().inflate(24), w -> hort != null && hort.equals(w.hort())).forEach(w -> w.wecke(wer));
            }
        }
        if (wer != null && getTarget() == null && canAttack(wer))
        {
            setTarget(wer);
        }
    }

    public boolean heilig()
    {
        return stufe() == Drachenstufe.HEILIG;
    }

    /** Merkt sich, wer ihn gereizt hat. Fuer ein Tier haftet sein Besitzer. */
    private void reize(final LivingEntity wer)
    {
        final LivingEntity w = wer instanceof net.minecraft.world.entity.OwnableEntity o && o.getOwner() != null ? o.getOwner() : wer;
        if (w instanceof Player p && !p.isCreative())
        {
            zorn.add(p.getUUID());
        }
    }

    // ---------------------------------------------------------------- Erstgeboren

    public boolean erstgeboren()
    {
        return stufe() == Drachenstufe.ERSTGEBOREN;
    }

    /** Der Kampf eines Erstgeborenen, sonst null (auch auf dem Client). */
    public fantasyserver.fremde.drache.Urkampf urkampf()
    {
        return ur;
    }

    @Override
    protected int phaseNach(final float anteil)
    {
        return erstgeboren() ? fantasyserver.fremde.drache.Urkampf.phaseFuer(anteil) : super.phaseNach(anteil);
    }

    /** Bricht ab, was er gerade tut, und kommt auf den Boden. */
    public void halte()
    {
        landen();
        odem = 0;
        schwanz = 0;
        ruf = 0;
    }

    /** Verschwindet in Rauch und steht dort. */
    public void versetze(final ServerLevel level, final BlockPos p)
    {
        rauchwolke(level);
        teleportTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
        rauchwolke(level);
    }

    /** Jemand hat einen Siegelstein gebrochen. Er taumelt kurz und wehrt sich dann. @param rest so viele stehen noch */
    public void siegelGebrochen(final Player wer, final int rest)
    {
        wecke(wer);
        halte();
        taumelt = TAUMELN;
        playSound(stimme("hurt"), 4f, 0.6f);
        gegner(RUF_WEITE).forEach(p -> p.displayClientMessage((rest == 0 ? Component.translatable("drache.fremde.siegel.letztes")
                : Component.translatable("drache.fremde.siegel.rest", rest)).withStyle(net.minecraft.ChatFormatting.GOLD), true));
    }

    public boolean taumelt()
    {
        return taumelt > 0;
    }

    public void laerm(final Player wer)
    {
        if (!heilig() && schlaeft() && ++laerm >= LAERM_SCHWELLE)
        {
            wecke(wer);
        }
    }

    /** Hortfrevel: Er wacht auf und verfolgt den Dieb. */
    public void verfolge(final Player wer)
    {
        if (!wer.getUUID().equals(dieb))
        {
            jagd = 0;
        }
        dieb = wer.getUUID();
        wecke(wer);
        if (canAttack(wer))
        {
            setTarget(wer);
        }
    }

    public boolean verfolgt(final Player p)
    {
        return p.getUUID().equals(dieb);
    }

    /** Der Dieb ist auch zuhause nicht sicher, solange der Drache ihn jagt. */
    @Override
    public boolean verschuldet(final Player p)
    {
        return verfolgt(p) || super.verschuldet(p);
    }

    /** Spieler mit Drachenblut laesst er in Ruhe, solange sie nicht stehlen oder zuschlagen. */
    @Override
    public boolean erreichbar(final LivingEntity ziel)
    {
        if (stufe() == Drachenstufe.JUNG && ziel != getTarget() && ziel != getLastHurtByMob() && distanceTo(ziel) > JUNG_WEITE)
        {
            return false;
        }
        if (heilig() && ziel instanceof Player p && !zorn.contains(p.getUUID()) && !verfolgt(p))
        {
            return false;
        }
        return super.erreichbar(ziel) && !(ziel instanceof Player p && !verfolgt(p) && getLastHurtByMob() != p && !erstgeboren() && Herkunft.drachenblut(p));
    }

    @Override
    public boolean canAttack(final LivingEntity ziel)
    {
        return !schlaeft() && super.canAttack(ziel);
    }

    // ---------------------------------------------------------------- Bezwingen (jung)

    /** Das Drachenzaumzeug anlegen und aufsitzen ({@link Zureiten}). */
    @Override
    protected InteractionResult mobInteract(final Player spieler, final InteractionHand hand)
    {
        if (!spieler.getItemInHand(hand).is(FremdeItems.DRACHENZAUMZEUG.get()))
        {
            return super.mobInteract(spieler, hand);
        }
        if (!level().isClientSide() && ritt == null)
        {
            ritt = Zureiten.beginne(this, spieler);
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    public Zureiten ritt()
    {
        return ritt;
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(final Entity passagier, final EntityDimensions masse, final float teil)
    {
        return new Vec3(0, 1.8 * teil, -0.15 * teil).yRot(-getYRot() * Mth.DEG_TO_RAD);
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        if (ritt != null && quelle.getEntity() instanceof Player)
        {
            // Wer zuschlaegt, waehrend jemand ihn zureitet, wuerde den Sieg zerstoeren
            return false;
        }
        if (!level().isClientSide() && !isInvulnerableTo(quelle) && quelle.getEntity() instanceof LivingEntity e)
        {
            reize(e);
        }
        if (!level().isClientSide() && schlaeft() && !isInvulnerableTo(quelle))
        {
            wecke(quelle.getEntity() instanceof LivingEntity e ? e : null);
        }
        return super.hurt(quelle, menge);
    }

    // ---------------------------------------------------------------- Bossregeln

    @Override
    public boolean sperrtSchutz()
    {
        return true;
    }

    /** Je Stufe mehr. Drachen, die einem Erstgeborenen helfen, zaehlen wie andere Erwachsene. */
    @Override
    public double gewicht()
    {
        return switch (stufe())
        {
            case JUNG -> 0.25;
            case ERWACHSEN -> 0.5;
            case ALT -> 0.6;
            case URALT -> 0.7;
            case HEILIG -> 0.8;
            case ERSTGEBOREN -> 0.9;
        };
    }

    /** Nicht beim Zureiten, nicht in seinem Feld (Lichtinseln), nicht vor dem letzten Atem (Deckung). Helfer schlagen nicht auch noch ein. */
    @Override
    public boolean stehenZaehlt()
    {
        return stufe() != Drachenstufe.JUNG && !istGefolge(this) && feld <= 0 && ruf <= 0 && ritt == null && (ur == null || !ur.laedt());
    }

    @Override
    public double verwundbar()
    {
        return taumelt > 0 ? 1.5 : 1;
    }

    // ---------------------------------------------------------------- Ablauf

    /** Kommt gerade Odem aus seinem Maul? */
    public boolean speit()
    {
        return entityData.get(ODEM_STROM).lengthSquared() > 0;
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        final org.joml.Vector3f strom = entityData.get(ODEM_STROM);
        if (level().isClientSide())
        {
            fantasyserver.fremde.drache.Odem.zeige(level(), getRandom(), maul(), strom, element(), odemEnge());
        }
        else if (strom.lengthSquared() > 0 && tickCount > zuletztGespien + 1)
        {
            entityData.set(ODEM_STROM, new org.joml.Vector3f());
        }
    }

    @Override
    protected boolean ziehtWeiter()
    {
        return hort == null && stufe() == Drachenstufe.JUNG;
    }

    @Override
    protected void customServerAiStep()
    {
        final ServerLevel level = (ServerLevel) level();
        if (tickCount % 100 == 0 && !hortPruefen(level))
        {
            return;
        }
        if (schlaeft())
        {
            schlafen(level);
            return;
        }
        if (ritt != null)
        {
            if (!ritt.tick(level))
            {
                ritt = null;
            }
            return;
        }
        if (heilig() && tickCount % 20 == 0)
        {
            fantasyserver.fremde.drache.Heiligtum.heile(level, this);
        }
        if (taumelt > 0)
        {
            taumelt--;
            getNavigation().stop();
            if (taumelt % 5 == 0)
            {
                level.sendParticles(ParticleTypes.ENCHANTED_HIT, getX(), getY() + getBbHeight(), getZ(), 12, 1.2, 0.4, 1.2, 0.1);
            }
            return;
        }
        if (ur != null && !ur.tick(level))
        {
            leisteStand();
            return;
        }
        super.customServerAiStep();
        if (isRemoved())
        {
            return;
        }
        if (stufe() == Drachenstufe.JUNG)
        {
            // Er streift umher: Seine Leiste sieht nur, wer ihn gereizt hat
            leisteZeigen(getTarget() != null);
        }
        if (dieb != null)
        {
            jagen(level);
        }
        final boolean allein = getTarget() == null || !getTarget().isAlive();
        ohneZiel = allein && dieb == null ? ohneZiel + 1 : 0;
        if (allein)
        {
            odem = 0;
            schwanz = 0;
            feld = 0;
            ruf = 0;
            if (dieb == null && fliegt())
            {
                landen();
            }
        }
        if (ohneZiel > RUHE_BIS_SCHLAF && hort != null)
        {
            heimkehren(level);
        }
    }

    /** Gibt es seinen Hort noch, und ist er dort der Richtige? Ein verirrter Doppelgaenger verschwindet. */
    private boolean hortPruefen(final ServerLevel level)
    {
        if (hort == null)
        {
            return true;
        }
        final HortDaten.Hort h = HortDaten.get(level).hort(hort);
        if (h == null)
        {
            hort = null;
            if (schlaeft())
            {
                wecke(null);
            }
            return true;
        }
        if (!h.drache().equals(getUUID()))
        {
            weiterziehen();
            return false;
        }
        return true;
    }

    private void schlafen(final ServerLevel level)
    {
        if (getTarget() != null)
        {
            Ziele.vergessen(this);
        }
        if (laerm > 0 && tickCount % LAERM_ABKLINGEN == 0)
        {
            laerm--;
        }
        if (tickCount % 20 == 0 && getHealth() < getMaxHealth())
        {
            heal(getMaxHealth() * 0.02f);
        }
        if (heilig())
        {
            // Er schlaeft nicht, er schaut
            final Player nah = level.getNearestPlayer(this, 16);
            if (nah != null)
            {
                getLookControl().setLookAt(nah, 4f, 30f);
            }
            if (tickCount % 6 == 0)
            {
                final double w = tickCount * 0.08;
                level.sendParticles(ParticleTypes.END_ROD, getX() + Math.cos(w) * getBbWidth(), getY() + 0.4, getZ() + Math.sin(w) * getBbWidth(), 1, 0, 0, 0, 0.01);
            }
            return;
        }
        if (tickCount % 80 == 0)
        {
            level.playSound(null, blockPosition(), stimme("schnarchen"), SoundSource.HOSTILE, 1f, 1f);
            final Vec3 maul = maul();
            level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, maul.x, getY() + 0.6, maul.z, 2, 0.1, 0.1, 0.1, 0.005);
        }
    }

    /** Zurueck an den Hort, wo auch immer er gerade ist, und weiterschlafen. */
    public void heimkehren(final ServerLevel level)
    {
        if (bett != null && level.isLoaded(bett) && distanceToSqr(Vec3.atBottomCenterOf(bett)) > BETT_WEITE * BETT_WEITE)
        {
            rauchwolke(level);
            teleportTo(bett.getX() + 0.5, bett.getY(), bett.getZ() + 0.5);
            rauchwolke(level);
        }
        einschlafen();
    }

    private void rauchwolke(final ServerLevel level)
    {
        level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1.2, getZ(), 40, 1.5, 1.0, 1.5, 0.03);
    }

    /** Ein Tick der Jagd auf den Dieb. */
    public void jagen(final ServerLevel level)
    {
        final Player p = level.getPlayerByUUID(dieb);
        if (p == null || !p.isAlive() || p.isCreative() || p.isSpectator() || ++jagd > JAGD_DAUER
                || hort != null && p.blockPosition().atY(0).distSqr(hort.atY(0)) > JAGD_WEITE * JAGD_WEITE)
        {
            dieb = null;
            jagd = 0;
            Ziele.vergessen(this);
            // Wer sonst noch in der Naehe kaempft, wird im naechsten Tick wieder zum Ziel
            ohneZiel = RUHE_BIS_SCHLAF;
            return;
        }
        if (tickCount % 20 == 0)
        {
            // Er und sein Hort bleiben geladen, solange er jagt
            level.getChunkSource().addRegionTicket(TICKET, chunkPosition(), 3, chunkPosition());
            if (hort != null)
            {
                level.getChunkSource().addRegionTicket(TICKET, new ChunkPos(hort), 2, new ChunkPos(hort));
            }
        }
        if (tickCount % 10 == 0 && distanceToSqr(p) > EINHOLEN_AB * EINHOLEN_AB && level.canSeeSky(p.blockPosition().above()))
        {
            einholen(level, p);
        }
        if (jagd % HEIMSUCHEN_TAKT == 0 && Ziele.bewohnt(p))
        {
            Unruhe.folge(level, p.blockPosition(), HEIMSUCHEN_UNRUHE);
        }
        if (!erreichbar(p))
        {
            // Er kommt nicht heran: Er wartet
            if (!hatFluegel())
            {
                getNavigation().stop();
                getLookControl().setLookAt(p, 6f, 40f);
            }
            else if (level.canSeeSky(blockPosition().above()))
            {
                abheben();
            }
            if (fliegt() && hatFluegel())
            {
                kreisen(p.position(), 18, 20);
            }
        }
        else if (getTarget() == null)
        {
            setTarget(p);
        }
    }

    /** Erscheint in der Luft ueber dem Dieb. */
    public void einholen(final ServerLevel level, final Player p)
    {
        rauchwolke(level);
        final double w = getRandom().nextDouble() * Math.PI * 2;
        teleportTo(p.getX() + Math.cos(w) * 14, Math.min(level.getMaxBuildHeight() - 6, p.getY() + 20), p.getZ() + Math.sin(w) * 14);
        abheben();
        kreis = 60;
        level.playSound(null, blockPosition(), stimme("ambient"), SoundSource.HOSTILE, 5f, 0.9f);
    }

    // ---------------------------------------------------------------- Kampf

    @Override
    protected void kampf(final ServerLevel level, final LivingEntity ziel)
    {
        eile += 1 / pausenFaktor();
        final int schritt = (int) eile;
        eile -= schritt;
        odemPause = Math.max(0, odemPause - schritt);
        schwanzPause = Math.max(0, schwanzPause - schritt);
        flugPause = Math.max(0, flugPause - 1);
        if (flieht())
        {
            fliehen(level, ziel);
            return;
        }
        feldTick(level, ziel);
        if (ruf > 0)
        {
            rufen(level);
            return;
        }
        if (fliegt())
        {
            fliegen(ziel);
            return;
        }
        if (odem > 0)
        {
            getNavigation().stop();
            getLookControl().setLookAt(ziel, odem < ODEM_AB ? 6f : ODEM_DREHEN, 40f);
            odem++;
            final int bis = ODEM_AB + (stufe() == Drachenstufe.JUNG ? ODEM_DAUER_JUNG : ODEM_DAUER);
            if (odem >= ODEM_AB && odem < bis)
            {
                // Der Odem eines Erstgeborenen ist dichter
                speien(level, (odem - ODEM_AB) % (erstgeboren() ? ODEM_TAKT_ERST : ODEM_TAKT) == 2);
                if ((odem - ODEM_AB) % 20 == 19)
                {
                    playSound(stimme("odem"), 2f, 0.9f);
                }
            }
            odem = odem >= bis + ODEM_NACH ? 0 : odem;
            return;
        }
        if (schwanz > 0)
        {
            getNavigation().stop();
            if (--schwanz == 0)
            {
                schwanzhieb();
            }
            return;
        }
        if (eigenes(level, ziel))
        {
            return;
        }
        final double abstand = distanceTo(ziel);
        if (stufe().ab(Drachenstufe.URALT) && --rufPause <= 0 && abstand < RUF_WEITE && phase() >= 2)
        {
            rufBeginnt(level, ziel);
        }
        else if ((phase() >= 2 || erstgeboren()) && odemPause <= 0 && abstand < odemWeite() && odemBereit() && hasLineOfSight(ziel))
        {
            odem = 1;
            odemPause = ODEM_PAUSE;
            triggerAnim("ausloeser", stufe() == Drachenstufe.JUNG ? "feuer" : "feuer_lang");
            playSound(stimme("odem"), 3f, 1f);
        }
        else if (schwanzPause <= 0 && abstand < schwanzWeite() && getRandom().nextInt(15) == 0)
        {
            schwanz = SCHWANZ_TRIFFT;
            schwanzPause = SCHWANZ_PAUSE;
            triggerAnim("ausloeser", "schwanz");
        }
        else if (flugPause <= 0 && flugBereit()
                && (erstgeboren() || stufe() == Drachenstufe.JUNG ? phase() >= 2 : phase() >= flugAbPhase() || abstand > 16) && hoehenluft() >= 3)
        {
            abheben();
        }
    }

    @Override
    public boolean isWithinMeleeAttackRange(final LivingEntity ziel)
    {
        return taumelt <= 0 && !(ur != null && ur.laedt()) && odem <= 0 && schwanz <= 0 && ruf <= 0 && !flieht() && !fliegt() && super.isWithinMeleeAttackRange(ziel);
    }

    // ---------------------------------------------------------------- Flucht (jung)

    /** Schwer verletzt kaempft ein junger Drache nicht weiter. */
    public boolean flieht()
    {
        return stufe() == Drachenstufe.JUNG && getHealth() < getMaxHealth() * FLUCHT_AB && getTarget() != null;
    }

    private void fliehen(final ServerLevel level, final LivingEntity vor)
    {
        odem = 0;
        schwanz = 0;
        if (fliegt())
        {
            // Schwer verletzt traegt es ihn nicht mehr: Sonst koennte man ihm nie das Zaumzeug anlegen
            landen();
        }
        if (++flucht > FLUCHT_DAUER)
        {
            rauchwolke(level);
            weiterziehen();
            return;
        }
        if (getNavigation().isDone())
        {
            final Vec3 weg = DefaultRandomPos.getPosAway(this, 16, 7, vor.position());
            if (weg != null)
            {
                getNavigation().moveTo(weg.x, weg.y, weg.z, 1.25);
            }
        }
    }

    // ---------------------------------------------------------------- Elementarfeld (ab Alt)

    /** Legt das Feld unter den Gegner. Nach {@link #FELD_WARNUNG} Ticks beginnt es zu wirken. */
    public void feldLegen(final Vec3 mitte)
    {
        feld = 1;
        feldMitte = mitte;
        feldPause = grossesFeld() ? FELD_PAUSE_GROSS : FELD_PAUSE;
        playSound(stimme("odem"), 2f, 0.6f);
    }

    private void feldTick(final ServerLevel level, final LivingEntity ziel)
    {
        if (feld <= 0)
        {
            if (stufe().ab(Drachenstufe.ALT) && --feldPause <= 0 && feldBereit() && distanceTo(ziel) < 20)
            {
                feldLegen(ziel.position());
            }
            return;
        }
        if (feld % 5 == 0)
        {
            // Ein grosses Feld braucht mehr Partikel, um gleich dicht zu wirken
            for (int i = feldRadius() > FELD_RADIUS ? 3 : 1; i > 0; i--)
            {
                feldBild(level, feldMitte, feld < FELD_WARNUNG);
            }
        }
        if (feld > FELD_WARNUNG)
        {
            feldWirkt(level, imFeld(level), feld - FELD_WARNUNG);
        }
        feld = feld >= FELD_DAUER ? 0 : feld + 1;
    }

    /** Ab seiner dritten Phase beherrscht das Element eines Erstgeborenen den Platz. */
    private boolean grossesFeld()
    {
        return erstgeboren() && phase() >= 3;
    }

    public double feldRadius()
    {
        return grossesFeld() ? FELD_RADIUS_GROSS : FELD_RADIUS;
    }

    /** Wirkt das Feld gerade, und steht dieses Wesen darin? */
    public boolean stehtImFeld(final Entity e)
    {
        return feld > FELD_WARNUNG && e.position().subtract(feldMitte).horizontalDistance() <= feldRadius() && Math.abs(e.getY() - feldMitte.y) < 4;
    }

    protected Vec3 feldMitte()
    {
        return feldMitte;
    }

    /** Alle, denen das Feld schadet. */
    public List<LivingEntity> imFeld(final ServerLevel level)
    {
        final double r = feldRadius();
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(feldMitte.x - r, feldMitte.y - 3, feldMitte.z - r,
                        feldMitte.x + r, feldMitte.y + feldHoehe(), feldMitte.z + r),
                e -> e.position().subtract(feldMitte).horizontalDistance() <= r && schadet(e));
    }

    // ---------------------------------------------------------------- Drachenruf (uralt)

    /** Er holt Luft. Einmal je Kampf ruft er dabei einen jungen Drachen seines Elements. */
    public void rufBeginnt(final ServerLevel level, final LivingEntity ziel)
    {
        ruf = 1;
        rufPause = RUF_PAUSE;
        odem = 0;
        schwanz = 0;
        triggerAnim("ausloeser", "rufen");
        level.playSound(null, blockPosition(), stimme("ambient"), SoundSource.HOSTILE, 5f, 0.5f);
        bedrohte(level).forEach(p -> fantasyserver.fremde.drache.Deckung.ansage(p, "drache.fremde.ruf", RUF_LADEN));
        if (!jungerGerufen && !erstgeboren() && !Ziele.bewohnt(ziel))
        {
            jungerGerufen = rufeJungen(level, ziel) != null;
        }
    }

    /** Ein junger Drache kommt ihm zu Hilfe. Er gehoert zum Gefolge und verschwindet mit ihm. */
    public EchterDrache rufeJungen(final ServerLevel level, final LivingEntity ziel)
    {
        final BlockPos p = Drachenhort.platzFuer(level, blockPosition(), getType(), Drachenstufe.JUNG, 4, 8);
        if (p == null || !(getType().create(level) instanceof EchterDrache d))
        {
            return null;
        }
        d.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, getRandom().nextFloat() * 360, 0);
        d.setzeStufe(Drachenstufe.JUNG);
        nimmAuf(d);
        if (!level.addFreshEntity(d))
        {
            return null;
        }
        level.sendParticles(ParticleTypes.POOF, d.getX(), d.getY() + 1, d.getZ(), 20, 0.8, 0.6, 0.8, 0.02);
        d.setTarget(ziel);
        return d;
    }

    /** Wen der Ruf treffen koennte, auch wer gerade knapp ausser Reichweite ist. */
    private List<net.minecraft.server.level.ServerPlayer> bedrohte(final ServerLevel level)
    {
        return level.players().stream().filter(p -> distanceTo(p) <= RUF_WEITE + 8 && schadet(p)).toList();
    }

    /** Holt er gerade zum Drachenruf aus? */
    public boolean ruft()
    {
        return ruf > 0;
    }

    /** Verlangt sein Feld gerade, etwas Bestimmtes zu tun (springen, ducken, Inseln zerstoeren)? */
    public boolean feldFordert()
    {
        return feld > 0 && switch (element())
        {
            case ERDE, LUFT, LICHT -> true;
            default -> false;
        };
    }

    private void rufen(final ServerLevel level)
    {
        getNavigation().stop();
        setDeltaMovement(getDeltaMovement().multiply(0.5, 0.5, 0.5));
        if (ruf % 4 == 0)
        {
            // Luft stroemt zu ihm hin
            for (int i = 0; i < 8; i++)
            {
                final double w = getRandom().nextDouble() * Math.PI * 2;
                level.sendParticles(ParticleTypes.CLOUD, getX() + Math.cos(w) * 6, getY() + 1.5, getZ() + Math.sin(w) * 6, 0, -Math.cos(w), 0.05, -Math.sin(w), 0.4);
            }
        }
        bedrohte(level).forEach(p -> fantasyserver.fremde.drache.Deckung.zeige(this, p, RUF_WEITE, RUF_LADEN - ruf));
        if (++ruf > RUF_LADEN)
        {
            ruf = 0;
            druckwelle(level);
        }
    }

    /** Trifft alle, die er sehen kann. Wer hinter etwas steht, bleibt unversehrt. @return Anzahl der Getroffenen */
    public int druckwelle(final ServerLevel level)
    {
        level.playSound(null, blockPosition(), stimme("ambient"), SoundSource.HOSTILE, 6f, 0.7f);
        level.sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + 1.5, getZ(), 12, 3, 1, 3, 0);
        int n = 0;
        for (final LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(RUF_WEITE), this::schadet))
        {
            if (distanceTo(e) <= RUF_WEITE && hasLineOfSight(e) && e.hurt(level.damageSources().source(SCHREI, this), skaliert(RUF_SCHADEN)))
            {
                e.knockback(2.2, getX() - e.getX(), getZ() - e.getZ());
                n++;
            }
        }
        return n;
    }

    // ---------------------------------------------------------------- Odem und Hieb

    public double odemWeite()
    {
        return stufe() == Drachenstufe.JUNG ? ODEM_WEITE_JUNG : ODEM_WEITE + (stufe().groesse - Drachenstufe.ERWACHSEN.groesse) * 5;
    }

    private double schwanzWeite()
    {
        return SCHWANZ_WEITE * stufe().groesse;
    }

    /** Erstgeborene lassen auf hohen Welt-Stufen weniger Zeit zwischen zwei Angriffen. */
    private double pausenFaktor()
    {
        return erstgeboren() ? fantasyserver.fremde.spawn.Staerke.stufenWert(fantasyserver.fremde.Config.ERST_PAUSEN.get(), fantasyserver.fremde.spawn.Staerke.stufe(this), 1) : 1;
    }

    /** Treffer eines Erstgeborenen verfallen nicht, nur weil kurz vorher ein anderer kam. */
    protected void nachsetzbar(final LivingEntity e)
    {
        if (erstgeboren() && e instanceof Player)
        {
            e.invulnerableTime = 0;
        }
    }

    private Vec3 maul()
    {
        return new Vec3(getX(), getY() + getBbHeight() * 0.75, getZ()).add(Vec3.directionFromRotation(0, yHeadRot).scale(getBbWidth() * 0.9));
    }

    public boolean schadet(final LivingEntity e)
    {
        return e != this && e.isAlive() && !(e instanceof FremdWesen) && !isAlliedTo(e) && !(e instanceof Player p && (p.isCreative() || p.isSpectator()))
                && erreichbar(e);
    }

    /**
     * Ein Stoss des Odems in Blickrichtung.
     *
     * @param trifft ob er in diesem Tick Schaden macht und am Boden wirkt, sonst nur das Bild
     * @return Anzahl der Getroffenen
     */
    public int speien(final ServerLevel level, final boolean trifft)
    {
        final double weite = odemWeite();
        final Vec3 von = maul();
        final LivingEntity ziel = getTarget();
        final Vec3 zum = ziel == null ? Vec3.ZERO : ziel.getEyePosition().subtract(von);
        // Das Maul eines Erstgeborenen sitzt hoch: Wer dicht vor ihm steht, waere sonst im toten Winkel
        final double steil = erstgeboren() ? 4 : 0.7;
        final double neigung = ziel == null ? -0.1 : Mth.clamp(zum.y / Math.max(1, zum.horizontalDistance()), -steil, steil);
        final Vec3 richtung = Vec3.directionFromRotation(0, yHeadRot).add(0, neigung, 0).normalize();
        entityData.set(ODEM_STROM, richtung.scale(weite).toVector3f());
        zuletztGespien = tickCount;
        if (!trifft)
        {
            return 0;
        }
        int n = 0;
        for (final LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(weite), this::schadet))
        {
            final Vec3 hin = e.getBoundingBox().getCenter().subtract(von);
            if (hin.length() <= weite && (hin.length() < 1.5 || hin.normalize().dot(richtung) > odemEnge()) && hasLineOfSight(e))
            {
                nachsetzbar(e);
                if (odemTrifft(level, e, skaliert(ODEM_SCHADEN)))
                {
                    n++;
                }
            }
        }
        for (int i = 0; i < 4; i++)
        {
            final Vec3 p = von.add(richtung.scale(3 + getRandom().nextDouble() * (weite - 3)));
            odemBoden(level, BlockPos.containing(p.x + getRandom().nextGaussian(), getY() + 1, p.z + getRandom().nextGaussian()));
        }
        return n;
    }

    /** Fegt alle in {@link #SCHWANZ_WEITE} Bloecken weg. @return Anzahl der Getroffenen */
    public int schwanzhieb()
    {
        int n = 0;
        for (final LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(schwanzWeite(), 1, schwanzWeite()), this::schadet))
        {
            if (distanceTo(e) > schwanzWeite() + 1 || !hasLineOfSight(e))
            {
                continue;
            }
            nachsetzbar(e);
            if (e.hurt(damageSources().mobAttack(this), skaliert(SCHWANZ_SCHADEN)))
            {
                e.knockback(1.6, getX() - e.getX(), getZ() - e.getZ());
                n++;
            }
        }
        return n;
    }

    // ---------------------------------------------------------------- Flug

    /** Freie Bloecke ueber seinem Ruecken, hoechstens 10. */
    private int hoehenluft()
    {
        int n = 0;
        while (n < 10 && level().noCollision(this, getBoundingBox().move(0, n + 1, 0)))
        {
            n++;
        }
        return n;
    }

    public void abheben()
    {
        if (!fliegt() && flugBereit())
        {
            entityData.set(FLIEGT, true);
            setNoGravity(hatFluegel());
            getNavigation().stop();
            kreis = (int) Math.round(kreisen() * pausenFaktor());
            sturz = 0;
            stuerze = 0;
        }
    }

    protected void landen()
    {
        entityData.set(FLIEGT, false);
        setNoGravity(false);
        // In seiner zweiten Phase ist ein Erstgeborener fast nur in der Luft
        flugPause = erstgeboren() && phase() == 2 ? Math.min(FLUG_PAUSE_KURZ, flugPause()) : flugPause();
    }

    protected void fliegen(final LivingEntity ziel)
    {
        if (sturz > 0)
        {
            sturz--;
            steuere(ziel.position().add(0, ziel.getBbHeight() * 0.3, 0), 1.0);
            if (getBoundingBox().inflate(0.8).intersects(ziel.getBoundingBox()))
            {
                stossen(ziel);
                sturz = 0;
            }
            if (sturz == 0)
            {
                kreis = (int) Math.round(kreisen() * pausenFaktor());
                stuerze++;
                aufprall((ServerLevel) level());
            }
            return;
        }
        kreisen(ziel.position(), 9, Math.min(9, 2 + hoehenluft()));
        if (--kreis <= 0)
        {
            if (stuerze >= stuerzeJeFlug() && distanceTo(ziel) < 24)
            {
                landen();
            }
            else
            {
                sturz = STURZ_FRIST;
                playSound(stimme("ambient"), 2f, 1.2f);
            }
        }
    }

    public boolean stossen(final LivingEntity ziel)
    {
        nachsetzbar(ziel);
        final boolean getroffen = ziel.hurt(damageSources().mobAttack(this), skaliert(STURZ_SCHADEN));
        if (getroffen)
        {
            ziel.knockback(1.2, getX() - ziel.getX(), getZ() - ziel.getZ());
        }
        return getroffen;
    }

    private void kreisen(final Vec3 mitte, final double radius, final double hoehe)
    {
        winkel += 0.05;
        steuere(mitte.add(Math.cos(winkel) * radius, hoehe, Math.sin(winkel) * radius), 0.6);
    }

    private void steuere(final Vec3 wohin, final double tempo)
    {
        final Vec3 weg = wohin.subtract(position());
        if (weg.lengthSqr() < 0.25)
        {
            return;
        }
        setDeltaMovement(getDeltaMovement().scale(0.8).add(weg.normalize().scale(tempo * 0.25)));
        final float gier = (float) (Mth.atan2(weg.z, weg.x) * Mth.RAD_TO_DEG) - 90f;
        setYRot(Mth.approachDegrees(getYRot(), gier, 10f));
        yBodyRot = getYRot();
        yHeadRot = getYRot();
    }

    // ---------------------------------------------------------------- Gefolge und Tod

    @Override
    protected EntityType<? extends Mob> gefolgeTyp()
    {
        return FremdeEntities.HORTWAECHTER.get();
    }

    @Override
    protected int gefolgeJeRuf()
    {
        return stufe() == Drachenstufe.JUNG || erstgeboren() || istGefolge(this) ? 0 : 2;
    }

    @Override
    protected int gefolgeMax()
    {
        return stufe() == Drachenstufe.JUNG ? 0 : 4;
    }

    @Override
    protected SoundEvent rufKlang()
    {
        return stimme("ambient");
    }

    @Override
    public void die(final DamageSource quelle)
    {
        if (regeln().wehrtTodAb())
        {
            return;
        }
        final boolean faellt = !isRemoved() && !dead;
        super.die(quelle);
        if (faellt && hort != null && level() instanceof ServerLevel sl)
        {
            Drachenhort.gefallen(sl, hort);
        }
        if (faellt && ur != null && level() instanceof ServerLevel sl)
        {
            ur.gefallen(sl);
        }
    }

    /** Auf Friedlich schlaeft er weiter: Sein Hort bliebe sonst fuer immer bewacht. */
    @Override
    protected boolean shouldDespawnInPeaceful()
    {
        return stufe() == Drachenstufe.JUNG && hort == null;
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return schlaeft() ? null : stimme("ambient");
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
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putString("Stufe", stufe().getSerializedName());
        tag.putBoolean("Schlaeft", schlaeft());
        if (ur != null)
        {
            ur.speichern(tag);
        }
        if (hort != null && bett != null)
        {
            tag.putLong("Hort", hort.asLong());
            tag.putLong("Bett", bett.asLong());
        }
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Stufe"))
        {
            final boolean frisch = !tag.contains("Health");
            setzeStufe(Drachenstufe.von(tag.getString("Stufe")));
            if (frisch)
            {
                setHealth(getMaxHealth());
            }
            else
            {
                setHealth(tag.getFloat("Health"));
            }
        }
        if (ur != null)
        {
            ur.laden(tag);
        }
        if (tag.contains("Hort"))
        {
            hort = BlockPos.of(tag.getLong("Hort"));
            bett = BlockPos.of(tag.getLong("Bett"));
        }
        // Gejagt wird nach dem Laden nicht weiter, geflogen auch nicht
        entityData.set(FLIEGT, false);
        setNoGravity(false);
        entityData.set(SCHLAEFT, tag.getBoolean("Schlaeft"));
        leisteZeigen(!schlaeft());
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new Bewegung<>(this, 8, state -> {
            if (schlaeft())
            {
                return state.setAndContinue(heilig() ? DefaultAnimations.SIT : SCHLAF);
            }
            if (fliegt())
            {
                return state.setAndContinue(DefaultAnimations.FLY);
            }
            if (schwimmt())
            {
                return state.setAndContinue(DefaultAnimations.SWIM);
            }
            return state.setAndContinue(state.isMoving() ? DefaultAnimations.WALK : DefaultAnimations.IDLE);
        }));
        controllers.add(Regung.von(this, () -> schlaeft() ? heilig() ? Regung.Lage.SITZT : Regung.Lage.KEINE
                : fliegt() || swinging || isAggressive() || isInWater() ? Regung.Lage.KEINE : Regung.Lage.STEHT, hatFluegel()));
        controllers.add(Animationen.angriff(this, DefaultAnimations.ATTACK_BITE));
        controllers.add(Animationen.ausloeser(this, "rufen", RUFEN).triggerableAnim("schwanz", SCHWANZ).triggerableAnim("feuer", ODEM).triggerableAnim("feuer_lang", ODEM_LANG));
    }

    /** Im Schlaf, in der Luft, auf der Flucht, beim Speien und Rufen steuern keine anderen Goals. */
    private class StillGoal extends Goal
    {
        StillGoal()
        {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse()
        {
            return schlaeft() || taumelt > 0 || ur != null && ur.laedt() || fliegt() || odem > 0 || schwanz > 0 || ruf > 0 || flieht() || beschaeftigt();
        }
    }
}
