package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.Entrueckung;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.koenig.Koenig;
import fantasyserver.fremde.koenig.KoenigDaten;
import fantasyserver.fremde.welt.FremdeDaten;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Der Koenig in Gelb (Jenseitige, Hof von Karkosa), docs/fremde/08-aberrationen-und-jenseitige.md, Abschnitt 5.1.
 * Er kommt nur durch das Stueck ({@link fantasyserver.fremde.koenig.Vorhang}) und ist das maechtigste Wesen des Mods. Er geht nicht: Wo er
 * nicht gesehen wird, steht er ploetzlich ({@link #versetzenTick}). Was er liest, geschieht: Regieanweisungen muss die Buehne befolgen
 * ({@link Regie}). Drei Szenen nach seinem Leben:
 * <ul>
 *     <li>Szene I, der Hof: Er steht und liest. Fahle Gaeste kommen in Wellen ({@link #WELLE}). Das Gelbe Zeichen markiert einen
 *     Spieler: Wer Sicht auf den Koenig hat, nimmt alle {@link #ZEICHEN_ALLE} Ticks durchschlagenden Schaden.</li>
 *     <li>Szene II, die Maske: Er steht hinter Spielern, die ihn nicht ansehen. Zwei Sonnen wandern als Lichtstreifen ueber die Buehne. Zeitweise
 *     verbirgt er sich in einem der Gaeste: Nur ein Treffer auf diesen zaehlt.</li>
 *     <li>Szene III, Karkosa: Alle nehmen Entrueckung III. Jeder Spieler wirft Schatten, die wachsen und schaden. Er tauscht mit Spielern den
 *     Platz, und jeder sieht Abbilder von ihm, wo keine sind (Client). Bei {@link #FALSCHER_VORHANG} seines Lebens faellt der Vorhang, zum Schein.</li>
 * </ul>
 * Ist niemand mehr in {@link #BUEHNE} Bloecken, klappt er das Buch zu und geht, ohne zu heilen. Er stirbt nie: Ist sein Leben verbraucht, ist das
 * Stueck zu Ende. Er verneigt sich, laesst seine Gaben da und geht ({@link #abgangTick}). Das Stueck zerfaellt. Alle Werte sind Startwerte.
 */
public class KoenigInGelb extends NeutralesWesen implements Enemy, Jenseitiges, fantasyserver.fremde.fuerst.Bossregeln.Boss
{
    public static final double BUEHNE = 64;
    public static final int RUHE_TICKS = 100;
    public static final double KAMPF = 48;
    public static final int WELLE_ALLE = 600;
    public static final int[] WELLE = {4, 6};
    public static final int HOF_MAX = 10;
    public static final int ZEICHEN_ALLE = 40;
    public static final float ZEICHEN_ANTEIL = 0.18f;
    public static final int SONNEN_ALLE = 300;
    public static final int SONNEN_WARNUNG = 20;
    public static final int SONNEN_DAUER = 60;
    public static final double SONNEN_WEITE = 16;
    public static final double SONNEN_BREITE = 1.2;
    public static final float SONNEN_ANTEIL = 0.5f;
    public static final int VERSTECK_ALLE = 400;
    public static final int VERSTECK_DAUER = 200;
    public static final int KARKOSA_ALLE = 100;
    public static final int SCHATTEN_ALLE = 40;
    public static final int SCHATTEN_DAUER = 300;
    public static final int SCHATTEN_HOECHSTENS = 40;
    public static final double SCHATTEN_MAX = 3;
    public static final float SCHATTEN_ANTEIL = 0.15f;
    /** Ein Treffer nimmt ihm hoechstens diesen Teil seines Lebens, das Doppelte, solange er die Zeile verloren hat. */
    public static final float TREFFER = 0.015f;
    /** So viele Ticks stockt er, wenn alle die Regieanweisung befolgt haben. */
    public static final int STOCKT_DAUER = 120;
    public static final float STOCKT_MEHR = 1.5f;
    /** Ticks zwischen zwei Regieanweisungen je Szene. */
    public static final int[] REGIE_ALLE = {420, 340, 260};
    public static final int REGIE_ANSAGE = 50;
    public static final int REGIE_DAUER = 40;
    public static final float REGIE_ANTEIL = 0.6f;
    /** Ticks zwischen zwei Ortswechseln in Szene II und III. */
    public static final int[] VERSETZEN_ALLE = {60, 60, 40};
    /** So lange laesst er sich ansehen, dann sieht er zurueck. */
    public static final int GEDULD = 80;
    /** So viele Ticks steht er da, bevor er zuschlaegt. Wer sich umdreht und ihn ansieht, wird nicht geschlagen. */
    public static final int AUSHOLEN = 16;
    public static final double SCHLAG_WEITE = 4.5;
    public static final int TAUSCH_ALLE = 300;
    /** Bei diesem Teil seines Lebens faellt der Vorhang zum Schein. */
    public static final float FALSCHER_VORHANG = 1 / 6f;
    public static final int VORHANG_DAUER = 130;
    public static final int ABGANG_GABEN = 70;
    public static final int ABGANG_DAUER = 190;
    /** Er bewegt sich ruckweise, so viele Ticks je Bild (siehe {@link #getTick}). */
    public static final int RUCK = 4;
    private static final EntityDataAccessor<Integer> SZENE = SynchedEntityData.defineId(KoenigInGelb.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> VERBORGEN = SynchedEntityData.defineId(KoenigInGelb.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> GEHT = SynchedEntityData.defineId(KoenigInGelb.class, EntityDataSerializers.BOOLEAN);
    private static final Vector3f GELB = new Vector3f(0.9f, 0.78f, 0.2f);
    private static final Vector3f SONNE = new Vector3f(1f, 0.6f, 0.15f);
    private static final RawAnimation LESEN = RawAnimation.begin().thenLoop("misc.lesen");
    private static final RawAnimation STEHEN = RawAnimation.begin().thenLoop("misc.idle");
    private static final RawAnimation GEHEN = RawAnimation.begin().thenLoop("move.walk");
    private static final RawAnimation OHNE_MASKE = RawAnimation.begin().thenLoop("misc.ohne_maske");
    private static final RawAnimation SCHLAG = RawAnimation.begin().thenPlay("attack.schlag");
    private static final RawAnimation ABGANG = RawAnimation.begin().thenPlay("misc.abgang");
    private static final RawAnimation RUF = RawAnimation.begin().thenPlay("misc.ruf");

    /** Was er vorliest, muss die Buehne tun, sonst trifft es sie. */
    public enum Regie
    {
        KNIEN, STILLSTEHEN, ABWENDEN, SCHWEIGEN;

        /** Befolgt der Spieler die Anweisung gerade? Schweigen prueft {@link #hurt}. */
        boolean befolgt(final KoenigInGelb k, final Player p, final Vec3 stand)
        {
            return switch (this)
            {
                case KNIEN -> p.isShiftKeyDown() || p.isCrouching();
                case STILLSTEHEN -> stand == null || p.position().distanceToSqr(stand) < 1;
                case ABWENDEN -> !k.blicktAn(p, 0.3);
                case SCHWEIGEN -> true;
            };
        }
    }

    /** Ein wachsender Schatten in Szene III. */
    public static final class Schatten
    {
        public final Vec3 ort;
        public int alter;

        Schatten(final Vec3 ort)
        {
            this.ort = ort;
        }

        public double radius()
        {
            return Math.min(SCHATTEN_MAX, 0.8 + alter * 0.03);
        }
    }

    private final ServerBossEvent leiste;
    /** Regeln gegen sehr starke Ausruestung. */
    private final fantasyserver.fremde.fuerst.Bossregeln regeln = new fantasyserver.fremde.fuerst.Bossregeln(this);
    private final Set<UUID> hof = new LinkedHashSet<>();
    private final List<Schatten> schatten = new ArrayList<>();
    private final Set<UUID> sonnenGetroffen = new HashSet<>();
    private final Set<UUID> beteiligt = new HashSet<>();
    private UUID rufer;
    private BlockPos buehne;
    private int einsam;
    private int welle = 60;
    private int wellen;
    private UUID zeichen;
    private int sonnen = SONNEN_ALLE / 2;
    private int sonnenLauf = -1;
    private boolean sonnenX;
    private Vec3 sonnenMitte = Vec3.ZERO;
    private int versteck = VERSTECK_ALLE / 2;
    private int verborgenRest;
    private UUID traeger;
    private boolean durchTraeger;
    private Regie regie;
    private int regieLauf;
    private int bisRegie = 200;
    private final Map<UUID, Vec3> regieStand = new HashMap<>();
    private final Set<UUID> regieBruch = new HashSet<>();
    private int stockt;
    private int bisVersetzen = 60;
    private int gesehen;
    private int ausholen = -1;
    private UUID opfer;
    private int bisTausch = TAUSCH_ALLE / 2;
    private boolean vorhangGefallen;
    private int vorhang;
    private int abgang = -1;
    private DamageSource letzterSchlag;

    public KoenigInGelb(final EntityType<? extends KoenigInGelb> type, final Level level)
    {
        super(type, level);
        leiste = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.NOTCHED_6);
        xpReward = 6000;
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return net.minecraft.world.entity.PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 2400)
                .add(Attributes.MOVEMENT_SPEED, 0.22)
                .add(Attributes.ATTACK_DAMAGE, 36)
                .add(Attributes.ARMOR, 14)
                .add(Attributes.ARMOR_TOUGHNESS, 8)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1)
                .add(Attributes.FOLLOW_RANGE, KAMPF);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(SZENE, 1);
        builder.define(VERBORGEN, false);
        builder.define(GEHT, false);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 24f));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, false, false, null));
    }

    // ---------------------------------------------------------------- Zustand

    public int szene()
    {
        return entityData.get(SZENE);
    }

    public boolean verborgen()
    {
        return entityData.get(VERBORGEN);
    }

    /** Ist das Stueck zu Ende und er auf dem Weg hinaus? */
    public boolean geht()
    {
        return entityData.get(GEHT);
    }

    /** Hat er die Zeile verloren? Dann trifft jeder Schlag schwerer. */
    public boolean stockt()
    {
        return stockt > 0;
    }

    public Regie regie()
    {
        return regie;
    }

    public UUID zeichen()
    {
        return zeichen;
    }

    public List<Schatten> schatten()
    {
        return schatten;
    }

    @Override
    public int entrueckung()
    {
        return 2;
    }

    @Override
    public double entrueckungReichweite()
    {
        return 32;
    }

    @Override
    public boolean fuerstenProfil()
    {
        return true;
    }

    @Override
    public boolean removeWhenFarAway(final double abstandQuadrat)
    {
        return false;
    }

    @Override
    public boolean isPushable()
    {
        return !verborgen();
    }

    @Override
    public boolean isPickable()
    {
        return !verborgen() && super.isPickable();
    }

    @Override
    protected void pushEntities()
    {
        if (!verborgen())
        {
            super.pushEntities();
        }
    }

    /** Der Auftritt durch das Stueck: Er merkt sich den Leser und erscheint mit dem Leben, mit dem er zuletzt gegangen ist. */
    public void auftritt(final ServerPlayer leser, final float rest)
    {
        rufer = leser.getUUID();
        beteiligt.add(rufer);
        buehne = blockPosition();
        setHealth(getMaxHealth() * rest);
        entityData.set(SZENE, Fremdfuerst.phaseFuer(rest));
        vorhangGefallen = rest <= FALSCHER_VORHANG;
    }

    /** Wer das Stueck gelesen oder gegen ihn oder seinen Hof gekaempft hat. Der Tod nimmt ihn von der Buehne. */
    public boolean beteiligt(final Player p)
    {
        return beteiligt.contains(p.getUUID());
    }

    public void beteilige(final DamageSource quelle)
    {
        if (!level().isClientSide() && quelle.getEntity() instanceof Player p)
        {
            beteiligt.add(p.getUUID());
        }
    }

    /** Wer zuhause ist und nichts damit zu tun hat, gehoert nicht zum Stueck: Er schadet ihm nicht und spielt nicht fuer ihn weiter. */
    private boolean unbeteiligt(final LivingEntity e)
    {
        return !(e instanceof Player p && beteiligt(p)) && Ziele.bewohnt(e);
    }

    @Override
    public boolean canAttack(final LivingEntity ziel)
    {
        return super.canAttack(ziel) && !unbeteiligt(ziel);
    }

    /** Spieler in Reichweite, denen er schadet (ohne Kreative und Zuschauer). */
    public List<Player> gegner(final double r)
    {
        return level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(r),
                p -> p.isAlive() && !p.isCreative() && !p.isSpectator() && p.distanceToSqr(this) <= r * r && !unbeteiligt(p));
    }

    /** Alle, die zusehen, auch Kreative: Solange jemand da ist, spielt er weiter. */
    public List<Player> publikum(final double r)
    {
        return level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(r),
                p -> p.isAlive() && !p.isSpectator() && p.distanceToSqr(this) <= r * r && !unbeteiligt(p));
    }

    /** Sieht der Spieler ihn an? {@code enge}: Kosinus des halben Blickwinkels. */
    public boolean blicktAn(final Player p, final double enge)
    {
        final Vec3 zu = getBoundingBox().getCenter().subtract(p.getEyePosition()).normalize();
        return p.getViewVector(1f).dot(zu) > enge && p.hasLineOfSight(this);
    }

    private float schaden(final float anteil)
    {
        return (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * anteil;
    }

    /** Durchschlagender Treffer (wie Magie). */
    public boolean durchschlag(final LivingEntity ziel, final float menge)
    {
        return ziel.hurt(damageSources().indirectMagic(this, this), menge);
    }

    // ---------------------------------------------------------------- Ablauf

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (!(level() instanceof ServerLevel s) || !isAlive())
        {
            return;
        }
        if (abgang >= 0)
        {
            abgangTick(s);
            return;
        }
        regeln.tick(s);
        // Die Leiste zeigt nicht sein Leben, sondern wie weit das Stueck ist
        leiste.setProgress(Mth.clamp(1 - getHealth() / getMaxHealth(), 0f, 1f));
        if (buehne == null)
        {
            buehne = blockPosition();
        }
        beteiligt.removeIf(id -> s.getPlayerByUUID(id) instanceof Player p && p.isDeadOrDying());
        final List<Player> publikum = publikum(BUEHNE);
        if (publikum.isEmpty())
        {
            if (++einsam >= RUHE_TICKS)
            {
                zuklappen(s);
            }
            return;
        }
        einsam = 0;
        if (vorhang > 0)
        {
            vorhangTick(s, publikum);
            return;
        }
        final int jetzt = Math.max(szene(), Fremdfuerst.phaseFuer(getHealth() / getMaxHealth()));
        if (jetzt != szene())
        {
            szeneWechsel(s, jetzt);
        }
        if (szene() == 3 && !vorhangGefallen && getHealth() <= getMaxHealth() * FALSCHER_VORHANG)
        {
            falscherVorhang(s);
            return;
        }
        if (tickCount % 20 == 0)
        {
            leisteBenennen(s);
        }
        final List<Player> gegner = gegner(KAMPF);
        getNavigation().stop();
        setDeltaMovement(Vec3.ZERO);
        stockt = Math.max(0, stockt - 1);
        if (stockt > 0 && tickCount % 4 == 0)
        {
            s.sendParticles(ParticleTypes.ENCHANT, getX(), getY() + 2.4, getZ(), 12, 0.6, 1, 0.6, 0.4);
        }
        if (--welle <= 0)
        {
            welle = WELLE_ALLE;
            rufeHof(s, WELLE[Math.min(wellen++, WELLE.length - 1)]);
        }
        zeichenTick(s, gegner);
        if (!isNoAi())
        {
            regieTick(s, publikum);
            if (szene() > 1 && !verborgen())
            {
                versetzenTick(s, gegner);
            }
            if (szene() == 3 && regie == null && --bisTausch <= 0)
            {
                bisTausch = TAUSCH_ALLE;
                if (!gegner.isEmpty())
                {
                    tausche(s, gegner.get(getRandom().nextInt(gegner.size())));
                }
            }
        }
        if (szene() == 2)
        {
            sonnenTick(s, gegner);
            versteckTick(s);
        }
        if (szene() == 3 && tickCount % KARKOSA_ALLE == 0)
        {
            gegner.forEach(p -> {
                if (p instanceof ServerPlayer sp)
                {
                    Entrueckung.steigere(sp, 3, KARKOSA_ALLE * 2, beteiligt(sp));
                }
            });
        }
        if (szene() == 3 && tickCount % SCHATTEN_ALLE == 0)
        {
            gegner.forEach(p -> wirfSchatten(p.position()));
        }
        schattenTick(s, gegner);
    }

    /** Ueber der Leiste steht die Szene, nach dem falschen Vorhang der Name dessen, der noch liest. */
    private void leisteBenennen(final ServerLevel s)
    {
        final Player leser = rufer == null ? null : s.getPlayerByUUID(rufer);
        leiste.setName(vorhangGefallen && leser != null ? leser.getName().copy() : Component.translatable("entity.fremde.koenig_in_gelb.szene." + szene()));
    }

    private static void titel(final Player p, final Component text, final int ticks)
    {
        if (p instanceof ServerPlayer sp)
        {
            sp.connection.send(new ClientboundSetTitlesAnimationPacket(4, ticks, 8));
            sp.connection.send(new ClientboundSetSubtitleTextPacket(text));
            sp.connection.send(new ClientboundSetTitleTextPacket(Component.empty()));
        }
    }

    private static Component anweisung(final String schluessel)
    {
        return Component.translatable("entity.fremde.koenig_in_gelb." + schluessel).withStyle(ChatFormatting.ITALIC, ChatFormatting.YELLOW);
    }

    // ---------------------------------------------------------------- Regieanweisungen

    private void regieTick(final ServerLevel s, final List<Player> publikum)
    {
        if (regie == null)
        {
            if (--bisRegie <= 0)
            {
                regieBeginnt(s, Regie.values()[getRandom().nextInt(Regie.values().length)]);
            }
            return;
        }
        regieLauf++;
        final int probe = regieLauf - REGIE_ANSAGE;
        if (probe < 0)
        {
            return;
        }
        for (final Player p : gegner(KAMPF))
        {
            if (probe == 0)
            {
                regieStand.put(p.getUUID(), p.position());
            }
            else if (!regie.befolgt(this, p, regieStand.get(p.getUUID())))
            {
                regieBruch.add(p.getUUID());
            }
        }
        if (probe >= REGIE_DAUER)
        {
            regieEndet(s, publikum);
        }
    }

    /** Er liest eine Anweisung vor. Erst nach {@link #REGIE_ANSAGE} Ticks gilt sie. Oeffentlich fuer Tests. */
    public void regieBeginnt(final ServerLevel s, final Regie r)
    {
        regie = r;
        regieLauf = 0;
        regieStand.clear();
        regieBruch.clear();
        s.playSound(null, blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.HOSTILE, 3f, 0.4f);
        publikum(BUEHNE).forEach(p -> titel(p, anweisung("regie." + r.name().toLowerCase(java.util.Locale.ROOT)), REGIE_ANSAGE + REGIE_DAUER));
    }

    /** Wer nicht gehorcht hat, den trifft es. Haben alle gehorcht, verliert er die Zeile. @return wie viele nicht gehorcht haben */
    public int regieEndet(final ServerLevel s, final List<Player> publikum)
    {
        final List<Player> gegner = gegner(KAMPF);
        int n = 0;
        for (final Player p : gegner)
        {
            if (regieBruch.contains(p.getUUID()))
            {
                n++;
                durchschlag(p, schaden(REGIE_ANTEIL));
                s.playSound(null, p.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 2f, 0.6f);
                p.displayClientMessage(anweisung("regie.bruch"), true);
            }
        }
        if (n == 0 && !gegner.isEmpty())
        {
            stockt = STOCKT_DAUER;
            ausholen = -1;
            s.playSound(null, blockPosition(), SoundEvents.BOOK_PUT, SoundSource.HOSTILE, 3f, 0.5f);
            publikum.forEach(p -> p.displayClientMessage(anweisung("regie.stockt"), true));
        }
        regie = null;
        bisRegie = REGIE_ALLE[szene() - 1];
        return n;
    }

    // ---------------------------------------------------------------- Er geht nicht, er steht da

    private void versetzenTick(final ServerLevel s, final List<Player> gegner)
    {
        if (stockt > 0 || regie != null || gegner.isEmpty())
        {
            // Solange er vorliest oder die Zeile sucht, bleibt er, wo er ist
            return;
        }
        final List<Player> sehend = gegner.stream().filter(p -> blicktAn(p, 0.5)).toList();
        if (ausholen >= 0)
        {
            zuschlagen(s, gegner, ausholen--);
            return;
        }
        if (!sehend.isEmpty())
        {
            // Angesehen steht er voellig still. Zu lange laesst er sich das nicht gefallen
            if (++gesehen >= GEDULD)
            {
                gesehen = 0;
                blickZurueck(s, sehend.get(getRandom().nextInt(sehend.size())));
            }
            return;
        }
        gesehen = Math.max(0, gesehen - 2);
        if (--bisVersetzen <= 0)
        {
            bisVersetzen = VERSETZEN_ALLE[szene() - 1];
            hinter(s, gegner.get(getRandom().nextInt(gegner.size())));
        }
    }

    private void zuschlagen(final ServerLevel s, final List<Player> gegner, final int rest)
    {
        final Player p = gegner.stream().filter(g -> g.getUUID().equals(opfer)).findFirst().orElse(null);
        if (p == null || rest > 0)
        {
            return;
        }
        if (!blicktAn(p, 0.6) && distanceTo(p) <= SCHLAG_WEITE)
        {
            doHurtTarget(p);
        }
    }

    /** Er steht hinter ihm. @return ob dort Platz war */
    public boolean hinter(final ServerLevel s, final Player p)
    {
        for (final int seite : new int[] {180, 150, -150, 120, -120, 90, -90})
        {
            final Vec3 ort = p.position().add(Vec3.directionFromRotation(0, p.getYRot() + seite).scale(2.8));
            for (final double hoch : new double[] {0, 1, -1})
            {
                if (s.noCollision(this, getDimensions(getPose()).makeBoundingBox(ort.x, ort.y + hoch, ort.z)))
                {
                    versetze(s, ort.add(0, hoch, 0), p);
                    opfer = p.getUUID();
                    ausholen = AUSHOLEN;
                    if (p instanceof ServerPlayer sp)
                    {
                        // Nur er hoert es
                        sp.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.SOUL_ESCAPE.value()), SoundSource.HOSTILE,
                                getX(), getY() + 2, getZ(), 2f, 0.5f, getRandom().nextLong()));
                    }
                    return true;
                }
            }
        }
        return false;
    }

    /** Ohne Weg, ohne Laut: Eben war er dort, jetzt ist er hier. */
    private void versetze(final ServerLevel s, final Vec3 ort, final Player zu)
    {
        s.sendParticles(new DustParticleOptions(GELB, 1.5f), getX(), getY() + 1.5, getZ(), 20, 0.3, 1, 0.3, 0);
        final float gier = (float) (Mth.atan2(zu.getZ() - ort.z, zu.getX() - ort.x) * Mth.RAD_TO_DEG) - 90f;
        teleportTo(ort.x, ort.y, ort.z);
        setYRot(gier);
        yBodyRot = gier;
        yHeadRot = gier;
    }

    /** Wer ihn zu lange ansieht, den sieht er an: Der Blick springt herum, und er steht hinter ihm. */
    public void blickZurueck(final ServerLevel s, final Player p)
    {
        if (p instanceof ServerPlayer sp)
        {
            Entrueckung.steigere(sp, szene(), KARKOSA_ALLE, beteiligt(sp));
            sp.connection.teleport(sp.getX(), sp.getY(), sp.getZ(), sp.getYRot() + 180, 0);
        }
        p.displayClientMessage(anweisung("blick"), true);
        hinter(s, p);
    }

    /** Der Koenig und ein Spieler tauschen den Platz, wenn der Spieler dort sicher stuende. @return ob es geschah */
    public boolean tausche(final ServerLevel s, final Player p)
    {
        final Vec3 meiner = position();
        final Vec3 seiner = p.position();
        final BlockPos boden = blockPosition().below();
        if (p.isPassenger() || verborgen() || !s.noCollision(p, p.getDimensions(p.getPose()).makeBoundingBox(meiner))
                || s.getBlockState(boden).getCollisionShape(s, boden).isEmpty() && s.getBlockState(boden.below()).getCollisionShape(s, boden.below()).isEmpty()
                || !s.noCollision(this, getDimensions(getPose()).makeBoundingBox(seiner)))
        {
            return false;
        }
        if (p instanceof ServerPlayer sp)
        {
            sp.connection.teleport(meiner.x, meiner.y, meiner.z, sp.getYRot() + 180, sp.getXRot());
        }
        else
        {
            p.teleportTo(meiner.x, meiner.y, meiner.z);
        }
        p.resetFallDistance();
        versetze(s, seiner, p);
        ausholen = -1;
        publikum(BUEHNE).forEach(z -> z.displayClientMessage(anweisung("tausch"), true));
        s.playSound(null, p.blockPosition(), SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.HOSTILE, 1.5f, 0.4f);
        return true;
    }

    // ---------------------------------------------------------------- Der falsche Vorhang

    /** Das Stueck scheint zu Ende: Er ist fort, die Leiste auch. Eine Weile geschieht nichts. */
    public void falscherVorhang(final ServerLevel s)
    {
        vorhangGefallen = true;
        vorhang = VORHANG_DAUER;
        regie = null;
        zeichen = null;
        ausholen = -1;
        schatten.clear();
        hofAufloesen();
        entityData.set(VERBORGEN, true);
        setInvisible(true);
        leiste.setVisible(false);
        s.playSound(null, blockPosition(), SoundEvents.BOOK_PUT, SoundSource.HOSTILE, 3f, 0.5f);
        publikum(BUEHNE).forEach(p -> titel(p, anweisung("vorhang"), 60));
    }

    private void vorhangTick(final ServerLevel s, final List<Player> publikum)
    {
        if (--vorhang > 0)
        {
            return;
        }
        entityData.set(VERBORGEN, false);
        setInvisible(false);
        leisteBenennen(s);
        leiste.setVisible(true);
        final Player leser = publikum.stream().filter(p -> p.getUUID().equals(rufer)).findFirst().orElse(publikum.get(0));
        hinter(s, leser);
        bisRegie = REGIE_ALLE[2] / 2;
        publikum.forEach(p -> titel(p, anweisung("zugabe"), 50));
        s.playSound(null, blockPosition(), SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.HOSTILE, 1.5f, 0.4f);
    }

    public void szeneWechsel(final ServerLevel s, final int neu)
    {
        entityData.set(SZENE, neu);
        if (verborgen())
        {
            enthuellen(s);
        }
        leisteBenennen(s);
        ausholen = -1;
        zeichen = null;
        sonnenLauf = -1;
        sonnen = SONNEN_ALLE / 2;
        versteck = VERSTECK_ALLE / 2;
        triggerAnim("ausloeser", "ruf");
        s.playSound(null, blockPosition(), neu == 3 ? SoundEvents.WITHER_SPAWN : SoundEvents.EVOKER_PREPARE_SUMMON, SoundSource.HOSTILE, 2f, 0.5f);
        for (final Player p : gegner(BUEHNE))
        {
            p.displayClientMessage(Component.translatable("entity.fremde.koenig_in_gelb.szene." + neu), true);
            if (neu == 3 && p instanceof ServerPlayer sp)
            {
                Entrueckung.steigere(sp, 3, KARKOSA_ALLE * 2, beteiligt(sp));
            }
        }
        if (neu == 3)
        {
            s.sendParticles(ParticleTypes.SQUID_INK, getX(), getEyeY(), getZ(), 30, 0.3, 0.3, 0.3, 0.05);
        }
    }

    // ---------------------------------------------------------------- Hof

    public List<FahlerGast> hof()
    {
        if (!(level() instanceof ServerLevel s))
        {
            return List.of();
        }
        hof.removeIf(id -> !(s.getEntity(id) instanceof FahlerGast g) || !g.isAlive());
        return hof.stream().map(s::getEntity).map(e -> (FahlerGast) e).toList();
    }

    /** Ein Gast meldet sich bei ihm: Nach dem Laden kennt er seinen Hof sonst nicht mehr (Obergrenze, Versteck, Abgang). */
    void aufnehmen(final FahlerGast g)
    {
        hof.add(g.getUUID());
    }

    /** Ruft bis zu {@code anzahl} Fahle Gaeste, hoechstens {@link #HOF_MAX} zugleich. @return so viele kamen */
    public int rufeHof(final ServerLevel s, final int anzahl)
    {
        int n = 0;
        for (int i = 0; i < anzahl * 4 && n < anzahl && hof().size() < HOF_MAX; i++)
        {
            final double w = getRandom().nextDouble() * Math.PI * 2;
            final double r = 3 + getRandom().nextDouble() * 4;
            final BlockPos p = platz(s, BlockPos.containing(getX() + Math.cos(w) * r, getY(), getZ() + Math.sin(w) * r));
            if (p == null)
            {
                continue;
            }
            final FahlerGast g = FremdeEntities.FAHLER_GAST.get().create(s);
            if (g == null)
            {
                break;
            }
            g.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, getRandom().nextFloat() * 360, 0);
            g.finalizeSpawn(s, s.getCurrentDifficultyAt(p), MobSpawnType.MOB_SUMMONED, null);
            g.zumHof(this);
            if (s.addFreshEntity(g))
            {
                hof.add(g.getUUID());
                s.sendParticles(ParticleTypes.WHITE_ASH, g.getX(), g.getY() + 1, g.getZ(), 20, 0.3, 0.8, 0.3, 0.02);
                n++;
            }
        }
        if (n > 0)
        {
            triggerAnim("ausloeser", "ruf");
            s.playSound(null, blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.HOSTILE, 2f, 0.5f);
        }
        return n;
    }

    /** Freier Platz fuer einen Gast mit Boden, bis zu drei Bloecke ueber oder unter der Spalte, sonst null. */
    private static BlockPos platz(final ServerLevel s, final BlockPos spalte)
    {
        for (int dy = 3; dy >= -3; dy--)
        {
            final BlockPos p = spalte.above(dy);
            if (s.noCollision(FremdeEntities.FAHLER_GAST.get().getSpawnAABB(p.getX() + 0.5, p.getY(), p.getZ() + 0.5))
                    && !s.getBlockState(p.below()).getCollisionShape(s, p.below()).isEmpty())
            {
                return p;
            }
        }
        return null;
    }

    private void hofAufloesen()
    {
        hof().forEach(Entity::discard);
        hof.clear();
    }

    // ---------------------------------------------------------------- Gelbes Zeichen

    private void zeichenTick(final ServerLevel s, final List<Player> gegner)
    {
        Player ziel = zeichen == null ? null : gegner.stream().filter(p -> p.getUUID().equals(zeichen)).findFirst().orElse(null);
        if (ziel == null)
        {
            if (gegner.isEmpty())
            {
                return;
            }
            ziel = gegner.get(getRandom().nextInt(gegner.size()));
            zeichen = ziel.getUUID();
            ziel.displayClientMessage(Component.translatable("entity.fremde.koenig_in_gelb.zeichen"), true);
        }
        if (tickCount % 5 == 0)
        {
            s.sendParticles(new DustParticleOptions(GELB, 1.6f), ziel.getX(), ziel.getY() + ziel.getBbHeight() + 0.7, ziel.getZ(), 4, 0.15, 0.15, 0.15, 0);
            ziel.addEffect(new MobEffectInstance(MobEffects.GLOWING, 10, 0, false, false));
        }
        if (tickCount % ZEICHEN_ALLE == 0)
        {
            zeichenTrifft(ziel);
        }
    }

    /** Das Zeichen trifft, wenn der Markierte Sicht auf den Koenig hat. @return ob es traf */
    public boolean zeichenTrifft(final Player ziel)
    {
        if (!hasLineOfSight(ziel))
        {
            return false;
        }
        durchschlag(ziel, schaden(ZEICHEN_ANTEIL));
        return true;
    }

    // ---------------------------------------------------------------- Zwei Sonnen

    private void sonnenTick(final ServerLevel s, final List<Player> gegner)
    {
        if (sonnenLauf < 0)
        {
            if (--sonnen <= 0)
            {
                sonnenAufgang(s);
            }
            return;
        }
        sonnenLauf++;
        final double[] lage = sonnenLage(sonnenLauf);
        if (lage == null)
        {
            sonnenLauf = -1;
            sonnen = SONNEN_ALLE;
            return;
        }
        if (sonnenLauf % 2 == 0)
        {
            sonnenStreifen(s, lage[0], sonnenLauf <= SONNEN_WARNUNG);
            sonnenStreifen(s, lage[1], sonnenLauf <= SONNEN_WARNUNG);
        }
        if (sonnenLauf > SONNEN_WARNUNG)
        {
            for (final Player p : gegner)
            {
                if (imStreifen(p.position(), lage) && sonnenGetroffen.add(p.getUUID()))
                {
                    durchschlag(p, schaden(SONNEN_ANTEIL));
                }
            }
        }
    }

    /** Ansage, dann eine Sekunde Vorwarnung, dann wandern die Streifen. Oeffentlich fuer Tests. */
    public void sonnenAufgang(final ServerLevel s)
    {
        sonnenLauf = 0;
        sonnenX = getRandom().nextBoolean();
        sonnenMitte = position();
        sonnenGetroffen.clear();
        s.playSound(null, blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 2f, 0.6f);
        gegner(BUEHNE).forEach(p -> p.displayClientMessage(Component.translatable("entity.fremde.koenig_in_gelb.sonnen"), true));
    }

    /** Lage der beiden Streifen entlang der Achse (vom Mittelpunkt aus), null nach dem Ende. Waehrend der Warnung an den Raendern. */
    public static double[] sonnenLage(final int lauf)
    {
        if (lauf <= SONNEN_WARNUNG)
        {
            return new double[] {-SONNEN_WEITE, SONNEN_WEITE};
        }
        final double t = (lauf - SONNEN_WARNUNG) / (double) SONNEN_DAUER;
        if (t > 1)
        {
            return null;
        }
        final double a = -SONNEN_WEITE + 2 * SONNEN_WEITE * t;
        return new double[] {a, -a};
    }

    private boolean imStreifen(final Vec3 ort, final double[] lage)
    {
        final double entlang = sonnenX ? ort.x - sonnenMitte.x : ort.z - sonnenMitte.z;
        final double quer = sonnenX ? ort.z - sonnenMitte.z : ort.x - sonnenMitte.x;
        return Math.abs(quer) <= SONNEN_WEITE && Math.abs(ort.y - sonnenMitte.y) < 6
                && (Math.abs(entlang - lage[0]) <= SONNEN_BREITE || Math.abs(entlang - lage[1]) <= SONNEN_BREITE);
    }

    private void sonnenStreifen(final ServerLevel s, final double lage, final boolean warnung)
    {
        for (double q = -SONNEN_WEITE; q <= SONNEN_WEITE; q += 2)
        {
            final double x = sonnenMitte.x + (sonnenX ? lage : q);
            final double z = sonnenMitte.z + (sonnenX ? q : lage);
            s.sendParticles(warnung ? ParticleTypes.WAX_ON : new DustParticleOptions(SONNE, 2f), x, sonnenMitte.y + 0.6, z, 1, 0, 0.4, 0, 0);
        }
    }

    // ---------------------------------------------------------------- Maskenspiel

    private void versteckTick(final ServerLevel s)
    {
        if (verborgen())
        {
            final Entity t = traeger == null ? null : s.getEntity(traeger);
            if (!(t instanceof FahlerGast g) || !g.isAlive() || --verborgenRest <= 0)
            {
                enthuellen(s);
                return;
            }
            setPos(g.getX(), g.getY(), g.getZ());
            if (tickCount % 5 == 0)
            {
                s.sendParticles(new DustParticleOptions(GELB, 1f), g.getX(), g.getY() + 1.2, g.getZ(), 3, 0.3, 0.5, 0.3, 0);
                s.sendParticles(ParticleTypes.SMOKE, g.getX() + 0.6, g.getY() + 0.05, g.getZ() + 0.6, 2, 0.2, 0, 0.2, 0);
            }
        }
        else if (--versteck <= 0)
        {
            versteck = VERSTECK_ALLE;
            verbergen(s);
        }
    }

    /** Er verbirgt sich in einem Gast (braucht zwei). @return ob es gelang */
    public boolean verbergen(final ServerLevel s)
    {
        final List<FahlerGast> gaeste = hof();
        if (gaeste.size() < 2)
        {
            return false;
        }
        final FahlerGast g = gaeste.get(getRandom().nextInt(gaeste.size()));
        traeger = g.getUUID();
        verborgenRest = VERSTECK_DAUER;
        entityData.set(VERBORGEN, true);
        setInvisible(true);
        getNavigation().stop();
        s.sendParticles(ParticleTypes.WHITE_ASH, getX(), getY() + 1.5, getZ(), 40, 0.4, 1, 0.4, 0.02);
        s.playSound(null, blockPosition(), SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.HOSTILE, 1.5f, 0.5f);
        return true;
    }

    public void enthuellen(final ServerLevel s)
    {
        entityData.set(VERBORGEN, false);
        setInvisible(false);
        traeger = null;
        s.sendParticles(ParticleTypes.WHITE_ASH, getX(), getY() + 1.5, getZ(), 40, 0.4, 1, 0.4, 0.02);
        s.playSound(null, blockPosition(), SoundEvents.ILLUSIONER_PREPARE_MIRROR, SoundSource.HOSTILE, 1.5f, 0.6f);
    }

    public boolean istTraeger(final Entity e)
    {
        return verborgen() && e.getUUID().equals(traeger);
    }

    /** Ein Treffer auf den Gast, in dem er steckt: Der Schlag gilt ihm, und er zeigt sich. */
    public boolean trefferAlsGast(final DamageSource quelle, final float menge)
    {
        if (level() instanceof ServerLevel s)
        {
            enthuellen(s);
        }
        durchTraeger = true;
        try
        {
            return hurt(quelle, menge);
        }
        finally
        {
            durchTraeger = false;
        }
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        if (geht() && !quelle.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY))
        {
            return false;
        }
        beteilige(quelle);
        if (regie == Regie.SCHWEIGEN && regieLauf > REGIE_ANSAGE && quelle.getEntity() instanceof Player p)
        {
            regieBruch.add(p.getUUID());
        }
        if (verborgen() && !durchTraeger && !quelle.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY))
        {
            return false;
        }
        letzterSchlag = quelle;
        return regeln.treffer(() -> super.hurt(quelle, menge));
    }

    /** Wie viel ein Treffer hoechstens nimmt. Nach allen anderen berechnet ({@link fantasyserver.fremde.koenig.Koenig}). */
    public float begrenzt(final float menge)
    {
        return stockt() ? Math.min(menge * STOCKT_MEHR, getMaxHealth() * TREFFER * 2) : Math.min(menge, getMaxHealth() * TREFFER);
    }

    // ---------------------------------------------------------------- Bossregeln

    @Override
    public fantasyserver.fremde.fuerst.Bossregeln regeln()
    {
        return regeln;
    }

    @Override
    public double gewicht()
    {
        return 1;
    }

    @Override
    public boolean kaempftGegen(final Player p)
    {
        return !unbeteiligt(p);
    }

    /** Er gibt selbst Anweisungen, auch die, stehen zu bleiben. */
    @Override
    public boolean stehenZaehlt()
    {
        return false;
    }

    @Override
    public double verwundbar()
    {
        return stockt() ? STOCKT_MEHR : 1;
    }

    // ---------------------------------------------------------------- Karkosa: Schatten

    public void wirfSchatten(final Vec3 ort)
    {
        if (schatten.size() >= SCHATTEN_HOECHSTENS)
        {
            schatten.remove(0);
        }
        schatten.add(new Schatten(ort));
    }

    private void schattenTick(final ServerLevel s, final List<Player> gegner)
    {
        schatten.removeIf(sch -> ++sch.alter > SCHATTEN_DAUER);
        if (schatten.isEmpty())
        {
            return;
        }
        if (tickCount % 5 == 0)
        {
            for (final Schatten sch : schatten)
            {
                final double r = sch.radius();
                s.sendParticles(ParticleTypes.SQUID_INK, sch.ort.x, sch.ort.y + 0.1, sch.ort.z, (int) (r * 3), r * 0.5, 0, r * 0.5, 0);
            }
        }
        if (tickCount % 20 == 0)
        {
            for (final Player p : gegner)
            {
                if (imSchatten(p.position()))
                {
                    durchschlag(p, schaden(SCHATTEN_ANTEIL));
                }
            }
        }
    }

    public boolean imSchatten(final Vec3 ort)
    {
        for (final Schatten sch : schatten)
        {
            final double dx = ort.x - sch.ort.x;
            final double dz = ort.z - sch.ort.z;
            final double r = sch.radius();
            if (dx * dx + dz * dz <= r * r && Math.abs(ort.y - sch.ort.y) < 2)
            {
                return true;
            }
        }
        return false;
    }

    // ---------------------------------------------------------------- Ende

    /** Niemand mehr da: Er klappt das Buch zu und geht, ohne zu heilen. */
    public void zuklappen(final ServerLevel s)
    {
        KoenigDaten.get(s.getServer()).setzeKoenigRest(getHealth() / getMaxHealth());
        hofAufloesen();
        s.sendParticles(new DustParticleOptions(GELB, 2.5f), getX(), getY() + 1.5, getZ(), 60, 0.6, 1.2, 0.6, 0);
        s.playSound(null, blockPosition(), SoundEvents.BOOK_PUT, SoundSource.HOSTILE, 2f, 0.5f);
        leiste.setVisible(false);
        discard();
    }

    /** Er stirbt nicht. Ist sein Leben verbraucht, ist das Stueck zu Ende. */
    @Override
    public void setHealth(final float leben)
    {
        if (regeln != null && regeln.wehrtAb(leben))
        {
            return;
        }
        if (leben <= 0 && level() instanceof ServerLevel s && !isRemoved())
        {
            super.setHealth(1);
            if (!geht())
            {
                abgangBeginnt(s);
            }
            return;
        }
        super.setHealth(leben);
    }

    @Override
    public void die(final DamageSource quelle)
    {
        if (!regeln.wehrtTodAb() && level() instanceof ServerLevel s && !isRemoved() && !geht())
        {
            super.setHealth(1);
            abgangBeginnt(s);
        }
    }

    /** Der Befehl /kill nimmt ihn ohne Auftritt und ohne Gaben von der Buehne. */
    @Override
    public void kill()
    {
        hofAufloesen();
        leiste.setVisible(false);
        discard();
    }

    /** Das Ende: Alles haelt inne, der Hof verneigt sich, und der Koenig klappt das Buch zu. */
    public void abgangBeginnt(final ServerLevel s)
    {
        abgang = 0;
        entityData.set(GEHT, true);
        entityData.set(VERBORGEN, false);
        setInvisible(false);
        vorhang = 0;
        regie = null;
        zeichen = null;
        stockt = 0;
        ausholen = -1;
        schatten.clear();
        getNavigation().stop();
        setTarget(null);
        hof().forEach(FahlerGast::entlassen);
        hof.clear();
        leiste.setVisible(false);
        triggerAnim("ausloeser", "abgang");
        s.playSound(null, blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.HOSTILE, 2f, 0.5f);
        publikum(BUEHNE).forEach(p -> titel(p, anweisung("ende"), 60));
    }

    private void abgangTick(final ServerLevel s)
    {
        abgang++;
        setDeltaMovement(Vec3.ZERO);
        final Player naechster = s.getNearestPlayer(getX(), getY(), getZ(), BUEHNE, false);
        if (abgang < ABGANG_GABEN && naechster != null)
        {
            drehe((float) (Mth.atan2(naechster.getZ() - getZ(), naechster.getX() - getX()) * Mth.RAD_TO_DEG) - 90f);
        }
        else if (abgang == ABGANG_GABEN)
        {
            gaben(s);
            if (naechster != null)
            {
                drehe((float) (Mth.atan2(getZ() - naechster.getZ(), getX() - naechster.getX()) * Mth.RAD_TO_DEG) - 90f);
            }
        }
        else if (abgang > ABGANG_GABEN + 10)
        {
            // Er geht einfach, durch alles hindurch, und sieht sich nicht um
            final Vec3 weg = Vec3.directionFromRotation(0, getYRot()).scale(0.11);
            setPos(getX() + weg.x, getY(), getZ() + weg.z);
            drehe(getYRot());
            if (abgang % 4 == 0)
            {
                s.sendParticles(new DustParticleOptions(GELB, 2f), getX(), getY() + 1.4, getZ(), 6, 0.5, 1.1, 0.5, 0);
            }
        }
        if (abgang >= ABGANG_DAUER)
        {
            s.sendParticles(new DustParticleOptions(GELB, 2.5f), getX(), getY() + 1.5, getZ(), 60, 0.6, 1.2, 0.6, 0);
            s.playSound(null, blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.HOSTILE, 2f, 0.4f);
            discard();
        }
    }

    private void drehe(final float gier)
    {
        setYRot(gier);
        yBodyRot = gier;
        yHeadRot = gier;
    }

    /** Was er dalaesst: Beute und Erfahrung wie nach einem Sieg, der Eintrag im Bestiarium, und das Stueck zerfaellt. */
    private void gaben(final ServerLevel s)
    {
        final List<Player> sieger = gegner(BUEHNE);
        final Player erster = lastHurtByPlayer != null ? lastHurtByPlayer : sieger.isEmpty() ? null : sieger.get(0);
        if (erster != null)
        {
            setLastHurtByPlayer(erster);
        }
        final DamageSource quelle = letzterSchlag != null ? letzterSchlag : erster != null ? damageSources().playerAttack(erster) : damageSources().generic();
        dropAllDeathLoot(s, quelle);
        for (final Player p : sieger)
        {
            fantasyserver.fremde.bestiarium.Bestiarium.getoetet(this, p);
            if (p instanceof ServerPlayer sp)
            {
                sp.awardStat(net.minecraft.stats.Stats.ENTITY_KILLED.get(getType()));
                net.minecraft.advancements.CriteriaTriggers.PLAYER_KILLED_ENTITY.trigger(sp, this, quelle);
            }
            p.displayClientMessage(anweisung("abschied"), false);
        }
        final KoenigDaten d = KoenigDaten.get(s.getServer());
        d.setzeKoenigRest(1f);
        stueckZerfaellt(s, d);
        s.playSound(null, blockPosition(), SoundEvents.BOOK_PUT, SoundSource.HOSTILE, 2f, 0.5f);
    }

    /** Das Stueck zerfaellt bei allen auf der Buehne und beim Leser. Fuer sie (die Sieger) ruht es {@link Koenig#RUHE_TAGE}. */
    private void stueckZerfaellt(final ServerLevel s, final KoenigDaten d)
    {
        final Set<ServerPlayer> alle = new HashSet<>();
        gegner(BUEHNE).forEach(p -> {
            if (p instanceof ServerPlayer sp)
            {
                alle.add(sp);
            }
        });
        if (rufer != null && s.getServer().getPlayerList().getPlayer(rufer) instanceof ServerPlayer sp)
        {
            alle.add(sp);
        }
        final long jetzt = FremdeDaten.get(s.getServer()).aktiveTicks();
        for (final ServerPlayer sp : alle)
        {
            d.setzeStueckRuhe(sp.getUUID(), jetzt + Koenig.RUHE_TAGE * FremdeDaten.TICKS_PRO_TAG, jetzt);
            if (sp.getInventory().clearOrCountMatchingItems(st -> st.is(FremdeItems.STUECK.get()), -1, sp.inventoryMenu.getCraftSlots()) > 0)
            {
                sp.displayClientMessage(Component.translatable("item.fremde.stueck.zerfaellt"), false);
            }
        }
    }

    @Override
    public boolean doHurtTarget(final Entity ziel)
    {
        triggerAnim("ausloeser", "schlag");
        return super.doHurtTarget(ziel);
    }

    // ---------------------------------------------------------------- Bossleiste und Speichern

    @Override
    public void startSeenByPlayer(final ServerPlayer spieler)
    {
        super.startSeenByPlayer(spieler);
        leiste.addPlayer(spieler);
    }

    @Override
    public void stopSeenByPlayer(final ServerPlayer spieler)
    {
        super.stopSeenByPlayer(spieler);
        leiste.removePlayer(spieler);
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putInt("Szene", szene());
        tag.putInt("Welle", welle);
        tag.putInt("Wellen", wellen);
        tag.putInt("Abgang", abgang);
        tag.putBoolean("VorhangGefallen", vorhangGefallen);
        if (rufer != null)
        {
            tag.putUUID("Rufer", rufer);
        }
        if (buehne != null)
        {
            tag.putLong("Buehne", buehne.asLong());
        }
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        entityData.set(SZENE, Math.max(1, tag.getInt("Szene")));
        welle = tag.contains("Welle") ? tag.getInt("Welle") : welle;
        wellen = tag.getInt("Wellen");
        abgang = tag.contains("Abgang") ? tag.getInt("Abgang") : -1;
        entityData.set(GEHT, abgang >= 0);
        leiste.setVisible(abgang < 0);
        vorhangGefallen = tag.getBoolean("VorhangGefallen");
        rufer = tag.hasUUID("Rufer") ? tag.getUUID("Rufer") : null;
        if (rufer != null)
        {
            beteiligt.add(rufer);
        }
        buehne = tag.contains("Buehne") ? BlockPos.of(tag.getLong("Buehne")) : null;
    }

    /** Er bewegt sich nicht wie etwas Lebendiges, sondern in Bildern, wie von einer zu langsamen Hand weitergeblaettert. */
    @Override
    public double getTick(final Object wesen)
    {
        return tickCount - tickCount % RUCK;
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar c)
    {
        c.add(new Bewegung<>(this, 8, state -> state.setAndContinue(
                szene() == 1 && !geht() ? LESEN : state.isMoving() ? GEHEN : STEHEN)));
        c.add(new AnimationController<>(this, "maske", 0, state -> szene() == 3 ? state.setAndContinue(OHNE_MASKE) : PlayState.STOP));
        c.add(Animationen.ausloeser(this, "schlag", SCHLAG).triggerableAnim("ruf", RUF).triggerableAnim("abgang", ABGANG));
    }
}
