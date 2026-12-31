package fantasyserver.fremde.entity;

import fantasyserver.fremde.Config;
import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.ausruestung.Ausruestung;
import fantasyserver.fremde.bestiarium.Bestiarium;
import fantasyserver.fremde.fuerst.Bossregeln;
import fantasyserver.fremde.fuerst.Bruch;
import fantasyserver.fremde.fuerst.BussketteBlock;
import fantasyserver.fremde.fuerst.BussschaleBlockEntity;
import fantasyserver.fremde.fuerst.Last;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.spawn.Staerke;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Suendenbock (docs/fremde/16-welle10b-nether.md, Abschnitt 5): Boss der Verdammnis. Er liegt angekettet im {@link Bruch}, bis jemand einen Bussstein in die
 * Schale legt.
 * <ul>
 *     <li>Er traegt fuenf {@link Last}en, jede gibt ihm eine Faehigkeit. Solange er alle traegt, dringt kaum Schaden durch ({@link #anteil()}).</li>
 *     <li>Nach dem passenden Angriff haengt die Last eine Weile herab. Wer mit leerer Hand hingeht, nimmt sie ihm ab und traegt sie selbst.</li>
 *     <li>Unter {@link #KNIET_AB} seines Lebens bricht er in die Knie. Dann kann man ihn erschlagen oder mit Seelenbalsam erloesen.</li>
 *     <li>Er verlaesst seinen Bruch nie. Sind alle fort, legt er sich wieder hin.</li>
 * </ul>
 */
public class Suendenbock extends Fremdfuerst
{
    public enum Lage
    {
        SCHLAF, ERWACHEN, KAMPF, HORNSTOSS, STAMPFEN, SCHARREN, RAMME, BETAEUBT, SOG, KETTEN, NEID, DUCKEN, SPRUNG, GLUT, ERSCHOEPFT, KNIEN, ERLOEST
    }

    private enum Angriff
    {
        NAH, FERN, ZAUBER
    }

    private enum Schlagart
    {
        KETTE, GLUT, SPIEGEL
    }

    /** So viel Schaden dringt durch, je nachdem wie viele Lasten man ihm abgenommen hat. Drei reichen fuer vollen Schaden. */
    private static final float[] ANTEIL = {0.1f, 0.3f, 0.6f, 1f, 1.15f, 1.3f};
    public static final float KNIET_AB = 0.15f;
    /** Steht er wieder auf, hat er so viel Leben. */
    public static final float STEHT_AUF_MIT = 0.35f;
    public static final int KNIEN_DAUER = 300;
    /** So lange kann ihn im Knien nichts treffen: Der letzte Hieb soll die Wahl nicht wegnehmen. */
    public static final int KNIEN_SCHONUNG = 40;
    public static final int ERLOEST_DAUER = 120;
    public static final int WACH_AB = 60;
    /** So lange haengt eine Last herab. */
    public static final int HAENGT_DAUER = 140;
    public static final int SCHALE_DAUER = 300;
    /** Nach so vielen Ticks ohne jemanden im Bruch legt er sich hin. */
    public static final int VERLASSEN = 600;
    /** Wer mit einer Last so lange draussen ist, verliert sie. */
    private static final int DRAUSSEN = 100;
    private static final int EFFEKT_DAUER = 260;
    /** Alle so viele Ticks nutzt er eine Last. */
    private static final int LAST_ALLE = 150;
    private static final double NAH = 4.6;
    private static final double WEIT_WEG = 16;
    private static final double OHNE_BRUCH = 40;
    private static final int RAMME_HOECHSTENS = 48;
    private static final double RAMME_TEMPO = 0.95;
    private static final int SPRUNG_DAUER = 24;
    private static final int GLUT_DAUER = 100;
    private static final net.minecraft.resources.ResourceLocation LEICHTER = Fremde.id("suendenbock.leichter");
    private static final net.minecraft.resources.ResourceLocation GRUPPE = Fremde.id("suendenbock.gruppe");
    public static final ResourceKey<LootTable> ERLOEST_BEUTE = ResourceKey.create(Registries.LOOT_TABLE, Fremde.id("entities/suendenbock_erloest"));

    private static final EntityDataAccessor<Integer> LAGE = SynchedEntityData.defineId(Suendenbock.class, EntityDataSerializers.INT);
    /** Lasten, die an ihm zu sehen sind (Bits nach {@link Last#bit()}). */
    private static final EntityDataAccessor<Integer> TRAEGT = SynchedEntityData.defineId(Suendenbock.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> HAENGT = SynchedEntityData.defineId(Suendenbock.class, EntityDataSerializers.INT);

    private static final RawAnimation STEHEN = RawAnimation.begin().thenLoop("misc.idle");
    private static final RawAnimation GEHEN = RawAnimation.begin().thenLoop("move.walk");
    private static final RawAnimation SCHLAFEN = RawAnimation.begin().thenLoop("misc.schlafen");
    private static final RawAnimation ERWACHT = RawAnimation.begin().thenPlay("misc.erwachen").thenLoop("misc.idle");
    private static final RawAnimation STOSS = RawAnimation.begin().thenPlay("attack.hornstoss").thenLoop("misc.idle");
    private static final RawAnimation STAMPF = RawAnimation.begin().thenPlay("attack.stampfen").thenLoop("misc.idle");
    private static final RawAnimation SCHARRT = RawAnimation.begin().thenLoop("misc.scharren");
    private static final RawAnimation RAMMT = RawAnimation.begin().thenLoop("move.ramme");
    private static final RawAnimation TAUMELT = RawAnimation.begin().thenLoop("misc.betaeubt");
    private static final RawAnimation RUFT = RawAnimation.begin().thenLoop("misc.ruf");
    private static final RawAnimation DUCKT = RawAnimation.begin().thenLoop("misc.ducken");
    private static final RawAnimation SPRINGT = RawAnimation.begin().thenLoop("move.sprung");
    private static final RawAnimation KNIET = RawAnimation.begin().thenLoop("misc.knien");

    /** Angekuendigter Einschlag am Boden. */
    private static final class Einschlag
    {
        final Vec3 ort;
        final Schlagart art;
        final double radius;
        final float schaden;
        int rest;

        Einschlag(final Vec3 ort, final Schlagart art, final double radius, final float schaden, final int rest)
        {
            this.ort = ort;
            this.art = art;
            this.radius = radius;
            this.schaden = schaden;
            this.rest = rest;
        }
    }

    private Bruch bruch;
    private int uhr;
    private int pause;
    private int bisLast = 60;
    private int naechste;
    /** Haengt herab, sobald der laufende Angriff vorbei ist. */
    private Last danach;
    private final Map<Last, Integer> haengend = new EnumMap<>(Last.class);
    private final Map<Last, UUID> traeger = new EnumMap<>(Last.class);
    private final Map<Last, Integer> draussen = new EnumMap<>(Last.class);
    private final Map<Last, Integer> inSchale = new EnumMap<>(Last.class);
    private final List<Einschlag> einschlaege = new ArrayList<>();
    private final Map<UUID, Integer> fallschutz = new HashMap<>();
    private final Set<UUID> getroffen = new HashSet<>();
    private final Set<UUID> gezogen = new HashSet<>();
    private final Set<UUID> dabei = new HashSet<>();
    private Vec3 richtung = Vec3.ZERO;
    private Vec3 sprungVon = Vec3.ZERO;
    private Vec3 sprungNach = Vec3.ZERO;
    private boolean zurKanzel;
    private int verlassen;
    private int unerreicht;
    private int gruppe = 1;
    private UUID neidAuf;
    private Angriff neidArt = Angriff.NAH;
    private long neidSeit = Long.MIN_VALUE / 2;
    private boolean knieFaellig;
    private boolean erzwungen;
    private boolean nachLaden;
    private boolean beendet;

    public Suendenbock(final EntityType<? extends Suendenbock> typ, final Level level)
    {
        super(typ, level, BossEvent.BossBarColor.RED);
        xpReward = 400;
    }

    /** So lang darf ein Weg werden: Vom Platz ueber beide Rampen bis zum Eingang sind es gut 75 Bloecke. */
    private static final int WEGWEITE = 112;

    public static AttributeSupplier.Builder attribute()
    {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 420)
                .add(Attributes.ATTACK_DAMAGE, 14)
                .add(Attributes.ARMOR, 8)
                .add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1)
                .add(Attributes.STEP_HEIGHT, 1.1)
                .add(Attributes.FOLLOW_RANGE, WEGWEITE);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(LAGE, Lage.KAMPF.ordinal());
        builder.define(TRAEGT, 31);
        builder.define(HAENGT, 0);
    }

    // ---------------------------------------------------------------- Zustand

    public Lage lage()
    {
        return Lage.values()[Mth.clamp(entityData.get(LAGE), 0, Lage.values().length - 1)];
    }

    private void setze(final Lage neu)
    {
        entityData.set(LAGE, neu.ordinal());
        uhr = 0;
    }

    public boolean schlaeft()
    {
        return lage() == Lage.SCHLAF;
    }

    /** Ist die Last an ihm zu sehen, auf dem Ruecken oder herabhaengend? */
    public boolean traegt(final Last l)
    {
        return (entityData.get(TRAEGT) & l.bit()) != 0;
    }

    public boolean haengt(final Last l)
    {
        return (entityData.get(HAENGT) & l.bit()) != 0;
    }

    public int abgenommen()
    {
        return Last.values().length - Integer.bitCount(entityData.get(TRAEGT));
    }

    /** So viel Schaden dringt gerade durch. */
    public float anteil()
    {
        return ANTEIL[abgenommen()] * (lage() == Lage.BETAEUBT ? 1.5f : 1f);
    }

    public Bruch bruch()
    {
        return bruch;
    }

    public UUID traeger(final Last l)
    {
        return traeger.get(l);
    }

    private void bits(final EntityDataAccessor<Integer> feld, final Last l, final boolean an)
    {
        entityData.set(feld, an ? entityData.get(feld) | l.bit() : entityData.get(feld) & ~l.bit());
    }

    private BussschaleBlockEntity schale()
    {
        return bruch != null && level().getBlockEntity(bruch.schale()) instanceof BussschaleBlockEntity be ? be : null;
    }

    // ---------------------------------------------------------------- Schlaf

    /** Legt ihn angekettet an seinen Platz. */
    public void anSchale(final Bruch wo)
    {
        bruch = wo;
        heimkehr();
        setze(Lage.SCHLAF);
    }

    private void heimkehr()
    {
        final Vec3 p = bruch.punkt(Bruch.PLATZ);
        final float gier = bruch.blick().toYRot();
        moveTo(p.x, p.y, p.z, gier, 0);
        setYBodyRot(gier);
        setYHeadRot(gier);
        yBodyRotO = gier;
        yHeadRotO = gier;
        setDeltaMovement(Vec3.ZERO);
    }

    public void wecke(final Player wer)
    {
        if (!(level() instanceof ServerLevel sl) || !schlaeft())
        {
            return;
        }
        // Die Welt-Stufe gilt ab dem Kampf, nicht ab dem Tag, an dem der Bruch entdeckt wurde
        Staerke.fuerstNeu(this, wer);
        setHealth(getMaxHealth());
        regeln().erhole();
        verlassen = 0;
        pause = 20;
        bisLast = 80;
        naechste = getRandom().nextInt(Last.values().length);
        setze(Lage.ERWACHEN);
        klang(FremdeSounds.SUENDENBOCK_ERWACHEN.get(), 3f, 1f);
        melde(sl, Component.translatable("boss.fremde.suendenbock.erwacht").withStyle(ChatFormatting.RED));
    }

    /** Der Kampf ist verloren oder abgebrochen: Er legt sich hin, alle Lasten kehren zu ihm zurueck. */
    public void einschlafen()
    {
        if (!(level() instanceof ServerLevel sl))
        {
            return;
        }
        alleFrei(sl);
        for (final Last l : Last.values())
        {
            bits(TRAEGT, l, true);
        }
        noPhysics = false;
        setNoGravity(false);
        setTarget(null);
        dabei.clear();
        verlassen = 0;
        gruppe(1);
        leichter();
        setHealth(getMaxHealth());
        if (bruch == null)
        {
            setze(Lage.KAMPF);
            return;
        }
        heimkehr();
        setze(Lage.SCHLAF);
        if (schale() != null)
        {
            schale().schlaeft();
        }
    }

    /** Niemand traegt mehr etwas, auch nicht nach einer Niederlage. */
    private void alleFrei(final ServerLevel sl)
    {
        traeger.forEach((l, id) -> {
            if (sl.getServer().getPlayerList().getPlayer(id) instanceof ServerPlayer p)
            {
                p.removeEffect(l.effekt());
            }
        });
        traeger.clear();
        haengend.clear();
        inSchale.clear();
        draussen.clear();
        einschlaege.clear();
        gezogen.clear();
        fallschutz.clear();
        danach = null;
        knieFaellig = false;
        entityData.set(HAENGT, 0);
    }

    // ---------------------------------------------------------------- Gegner

    /** Ueber Leben und Tod entscheidet, wer im Bruch steht. Ausserhalb davon gibt es fuer ihn niemanden. */
    private boolean imBruch(final Entity e)
    {
        return e.level() == level() && (bruch != null ? bruch.raum().contains(e.position().add(0, 0.1, 0)) : e.distanceTo(this) <= OHNE_BRUCH);
    }

    @Override
    public boolean erreichbar(final LivingEntity ziel)
    {
        return ziel instanceof Player p && p.isAlive() && !p.isCreative() && !p.isSpectator() && !schlaeft() && lage() != Lage.ERLOEST && imBruch(p);
    }

    private List<Player> gegner()
    {
        return level().players().stream().filter(this::erreichbar).map(p -> (Player) p).toList();
    }

    @Override
    public boolean kaempftGegen(final Player p)
    {
        return erreichbar(p);
    }

    private void gruppe(final int n)
    {
        gruppe = Math.max(1, n);
        final float voll = getHealth() / getMaxHealth();
        zuschlag(Attributes.MAX_HEALTH, Config.ERST_GRUPPE_LEBEN.get() * (Math.min(gruppe, 5) - 1) + Config.ERST_GRUPPE_LEBEN.get() * 2 / 3 * Math.max(0, gruppe - 5));
        zuschlag(Attributes.ATTACK_DAMAGE, Math.min(1, Config.ERST_GRUPPE_SCHADEN.get() * (gruppe - 1)));
        setHealth(getMaxHealth() * voll);
    }

    private void zuschlag(final net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> was, final double wert)
    {
        final AttributeInstance a = getAttribute(was);
        if (a != null)
        {
            a.addOrReplacePermanentModifier(new AttributeModifier(GRUPPE, wert, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    /** Mit jeder Last, die ihm fehlt, laeuft er leichter. */
    private void leichter()
    {
        final AttributeInstance a = getAttribute(Attributes.MOVEMENT_SPEED);
        if (a != null)
        {
            a.addOrUpdateTransientModifier(new AttributeModifier(LEICHTER, 0.07 * abgenommen(), AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
    }

    // ---------------------------------------------------------------- Lasten

    private void haenge(final Last l)
    {
        if (!traegt(l) || haengt(l))
        {
            return;
        }
        haengend.put(l, HAENGT_DAUER);
        bits(HAENGT, l, true);
        klang(FremdeSounds.SUENDENBOCK_LAST.get(), 2f, 1f);
        melde((ServerLevel) level(), Component.translatable("boss.fremde.suendenbock.haengt", l.anzeige()));
    }

    /** Nimmt ihm eine herabhaengende Last ab. Haengen mehrere, die, die als Naechste wieder hinaufrutscht. */
    public boolean nimm(final Player p)
    {
        final Last l = haengend.entrySet().stream().min(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(null);
        if (l == null || !erreichbar(p))
        {
            return false;
        }
        haengend.remove(l);
        bits(HAENGT, l, false);
        bits(TRAEGT, l, false);
        leichter();
        lade(p, l);
        return true;
    }

    private void lade(final Player p, final Last l)
    {
        traeger.put(l, p.getUUID());
        draussen.remove(l);
        wirke(p, l);
        level().playSound(null, p.blockPosition(), FremdeSounds.SUENDENBOCK_LAST.get(), SoundSource.PLAYERS, 1.5f, 0.8f);
        melde((ServerLevel) level(), Component.translatable("boss.fremde.suendenbock.traegt", p.getDisplayName(), l.anzeige()));
    }

    private static void wirke(final Player p, final Last l)
    {
        p.addEffect(new MobEffectInstance(l.effekt(), EFFEKT_DAUER, 0, false, false, true));
    }

    /** Die Last kehrt auf seinen Ruecken zurueck. */
    private void zurueck(final Last l)
    {
        final UUID id = traeger.remove(l);
        if (id != null && level().getPlayerByUUID(id) instanceof Player p)
        {
            p.removeEffect(l.effekt());
        }
        inSchale.remove(l);
        draussen.remove(l);
        bits(TRAEGT, l, true);
        leichter();
        melde((ServerLevel) level(), Component.translatable("boss.fremde.suendenbock.zurueck", l.anzeige()));
    }

    /** Legt eine getragene Last in die Schale. */
    public boolean ablegen(final Player p)
    {
        final Last l = traeger.entrySet().stream().filter(e -> e.getValue().equals(p.getUUID())).map(Map.Entry::getKey).findFirst().orElse(null);
        if (l == null)
        {
            return false;
        }
        traeger.remove(l);
        p.removeEffect(l.effekt());
        inSchale.put(l, SCHALE_DAUER);
        klangBei(bruch == null ? p.position() : Vec3.atCenterOf(bruch.schale()), FremdeSounds.SUENDENBOCK_LAST.get(), 1.2f);
        melde((ServerLevel) level(), Component.translatable("boss.fremde.suendenbock.schale", l.anzeige()));
        return true;
    }

    public boolean aufheben(final Player p)
    {
        final Last l = inSchale.entrySet().stream().min(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(null);
        if (l == null || !erreichbar(p))
        {
            return false;
        }
        inSchale.remove(l);
        lade(p, l);
        return true;
    }

    private void lastenTick(final ServerLevel sl)
    {
        for (final Last l : Last.values())
        {
            if (haengend.containsKey(l) && haengend.merge(l, -1, Integer::sum) <= 0)
            {
                haengend.remove(l);
                bits(HAENGT, l, false);
            }
            if (inSchale.containsKey(l))
            {
                if (tickCount % 4 == 0 && bruch != null)
                {
                    final Vec3 s = Vec3.atCenterOf(bruch.schale());
                    sl.sendParticles(l.staub(), s.x, s.y + 0.7, s.z, 2, 0.2, 0.15, 0.2, 0);
                }
                if (inSchale.merge(l, -1, Integer::sum) <= 0)
                {
                    zurueck(l);
                }
            }
            if (traeger.containsKey(l))
            {
                traegerTick(sl, l);
            }
        }
    }

    private void traegerTick(final ServerLevel sl, final Last l)
    {
        final Player p = sl.getPlayerByUUID(traeger.get(l));
        if (p == null || !p.isAlive())
        {
            zurueck(l);
            return;
        }
        if (imBruch(p))
        {
            draussen.remove(l);
        }
        else if (draussen.merge(l, 1, Integer::sum) > DRAUSSEN)
        {
            zurueck(l);
            return;
        }
        if (tickCount % 20 == 0)
        {
            wirke(p, l);
        }
        if (tickCount % 5 == 0)
        {
            sl.sendParticles(l.staub(), p.getX(), p.getY() + 1.1, p.getZ(), 1, 0.3, 0.35, 0.3, 0);
        }
    }

    // ---------------------------------------------------------------- Interaktion

    @Override
    protected InteractionResult mobInteract(final Player p, final InteractionHand hand)
    {
        final ItemStack stack = p.getItemInHand(hand);
        if (hand == InteractionHand.MAIN_HAND && stack.isEmpty() && entityData.get(HAENGT) != 0)
        {
            return level().isClientSide() || nimm(p) ? InteractionResult.sidedSuccess(level().isClientSide()) : InteractionResult.PASS;
        }
        if (stack.is(Ausruestung.SEELENBALSAM.get()) && lage() == Lage.KNIEN)
        {
            if (!level().isClientSide())
            {
                stack.consume(1, p);
                erloese();
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(p, hand);
    }

    // ---------------------------------------------------------------- Schaden

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        if (level().isClientSide())
        {
            return super.hurt(quelle, menge);
        }
        float durch = menge;
        final boolean hart = quelle.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
        if (!hart)
        {
            final Lage l = lage();
            if (l == Lage.SCHLAF || l == Lage.ERWACHEN || l == Lage.ERLOEST || l == Lage.KNIEN && uhr < KNIEN_SCHONUNG || quelle.getEntity() != null && !imBruch(quelle.getEntity()))
            {
                return false;
            }
            if (quelle.getEntity() instanceof Player p)
            {
                neidAuf = p.getUUID();
                neidSeit = level().getGameTime();
                neidArt = quelle.getDirectEntity() == p && !quelle.is(DamageTypeTags.IS_PROJECTILE) ? quelle.is(net.neoforged.neoforge.common.Tags.DamageTypes.IS_MAGIC) ? Angriff.ZAUBER : Angriff.NAH
                        : quelle.getDirectEntity() instanceof AbstractArrow || quelle.is(DamageTypeTags.IS_PROJECTILE) ? Angriff.FERN : Angriff.ZAUBER;
            }
            durch *= anteil();
        }
        final boolean vorher = erzwungen;
        erzwungen = hart;
        try
        {
            return super.hurt(quelle, durch);
        }
        finally
        {
            erzwungen = vorher;
        }
    }

    @Override
    public boolean isInvulnerableTo(final DamageSource quelle)
    {
        return super.isInvulnerableTo(quelle) || quelle.is(DamageTypeTags.IS_FALL) || quelle.is(DamageTypeTags.IS_FIRE) || quelle.is(DamageTypeTags.IS_DROWNING)
                || quelle.is(net.minecraft.world.damagesource.DamageTypes.IN_WALL) || quelle.is(net.minecraft.world.damagesource.DamageTypes.CRAMMING);
    }

    /** Vor dem letzten Rest bricht er in die Knie, statt zu sterben: Wer kaempft, soll sich entscheiden koennen. */
    @Override
    public void setHealth(final float leben)
    {
        if (regeln() != null && isAddedToLevel() && !level().isClientSide() && !erzwungen && !beendet)
        {
            final Lage l = lage();
            final float grenze = getMaxHealth() * KNIET_AB;
            if (l != Lage.SCHLAF && l != Lage.KNIEN && l != Lage.ERLOEST && leben < grenze && getHealth() >= grenze)
            {
                knieFaellig = true;
                super.setHealth(grenze);
                return;
            }
        }
        super.setHealth(leben);
    }

    @Override
    public double gewicht()
    {
        return 0.7;
    }

    /** Die Mindestdauer rechnet mit abgenommenen Lasten: Mit allen fuenf geht es kaum voran, egal wie stark man ist. */
    @Override
    public double verwundbar()
    {
        return anteil();
    }

    @Override
    public boolean stehenZaehlt()
    {
        return switch (lage())
        {
            case SCHLAF, ERWACHEN, BETAEUBT, ERSCHOEPFT, KNIEN, ERLOEST -> false;
            default -> true;
        };
    }

    // ---------------------------------------------------------------- Ablauf

    @Override
    protected void registerGoals()
    {
        // Was er tut, steht in customServerAiStep
    }

    @Override
    protected void customServerAiStep()
    {
        final ServerLevel sl = (ServerLevel) level();
        leisteZeigen(!schlaeft());
        if (nachLaden)
        {
            // Mitten im Kampf gespeichert: Wer was trug, weiss niemand mehr
            nachLaden = false;
            einschlafen();
            return;
        }
        if (schlaeft())
        {
            schlafen();
            return;
        }
        if (sl.getDifficulty() == Difficulty.PEACEFUL)
        {
            einschlafen();
            return;
        }
        uhr++;
        final List<Player> alle = gegner();
        if (lage() != Lage.ERLOEST)
        {
            verlassen = alle.isEmpty() ? verlassen + 1 : 0;
            if (verlassen >= VERLASSEN)
            {
                einschlafen();
                return;
            }
            alle.forEach(p -> dabei.add(p.getUUID()));
            if (dabei.size() > gruppe && tickCount % 20 == 0)
            {
                gruppe(dabei.size());
            }
            waehleZiel(alle);
        }
        super.customServerAiStep();
        lastenTick(sl);
        einschlagTick(sl);
        schuetzeVorSturz(sl);
        ablauf(sl, alle);
    }

    @Override
    protected void kampf(final ServerLevel level, final LivingEntity ziel)
    {
    }

    private void schlafen()
    {
        setDeltaMovement(0, Math.min(0, getDeltaMovement().y), 0);
        getNavigation().stop();
        if (bruch != null && tickCount % 40 == 0 && position().distanceToSqr(bruch.punkt(Bruch.PLATZ)) > 1)
        {
            heimkehr();
        }
    }

    private void waehleZiel(final List<Player> alle)
    {
        final LivingEntity alt = getTarget();
        if (alt != null && alle.contains(alt) && tickCount % 80 != 0)
        {
            return;
        }
        setTarget(alle.stream().min(Comparator.comparingDouble(p -> p.distanceToSqr(this) + (p == alt ? 40 : 0) + Math.abs(p.getY() - getY()) * 6)).orElse(null));
    }

    private void ablauf(final ServerLevel sl, final List<Player> alle)
    {
        final Lage l = lage();
        if (knieFaellig && l != Lage.SPRUNG && l != Lage.KNIEN)
        {
            knien(sl);
            return;
        }
        if (l != Lage.KAMPF)
        {
            getNavigation().stop();
            if (l != Lage.RAMME && l != Lage.SPRUNG)
            {
                setDeltaMovement(0, getDeltaMovement().y, 0);
            }
        }
        switch (l)
        {
            case ERWACHEN ->
            {
                if (uhr == 46)
                {
                    klang(FremdeSounds.SUENDENBOCK_BRUELLEN.get(), 3f, 1f);
                }
                if (uhr >= WACH_AB)
                {
                    setze(Lage.KAMPF);
                }
            }
            case KAMPF -> frei(sl, alle);
            case HORNSTOSS -> hornstoss(sl);
            case STAMPFEN -> stampfen(sl);
            case SCHARREN -> scharren();
            case RAMME -> ramme(sl);
            case SOG -> sog(sl, alle);
            case KETTEN -> ketten(sl, alle);
            case NEID -> neid(sl);
            case DUCKEN -> ducken(sl);
            case SPRUNG -> sprung(sl);
            case GLUT -> glut(sl, alle);
            case BETAEUBT -> fertigNach(60, 10);
            case ERSCHOEPFT -> fertigNach(50, 10);
            case KNIEN -> kniet(sl);
            case ERLOEST -> loestSich(sl);
            default ->
            {
            }
        }
    }

    private void fertigNach(final int ticks, final int danachPause)
    {
        if (uhr >= ticks)
        {
            pause = danachPause;
            setze(Lage.KAMPF);
        }
    }

    /** Der Angriff ist vorbei: Kurz steht er schwer atmend da, und die Last haengt herab. */
    private void erschoepft()
    {
        if (danach != null)
        {
            haenge(danach);
            danach = null;
            setze(Lage.ERSCHOEPFT);
        }
        else
        {
            pause = 12;
            setze(Lage.KAMPF);
        }
    }

    // ---------------------------------------------------------------- Freier Kampf

    private void frei(final ServerLevel sl, final List<Player> alle)
    {
        final LivingEntity z = getTarget();
        if (z == null)
        {
            getNavigation().stop();
            return;
        }
        if (bruch != null && !bruch.raum().contains(position()))
        {
            springe(sl, bruch.punkt(Bruch.PLATZ), false);
            return;
        }
        getLookControl().setLookAt(z, 30, 30);
        final double weit = abstand(z);
        // Weite Wege findet er in Teilstuecken. Dort seltener suchen, denn eine Suche ueber alle Ebenen kostet mehrere Millisekunden
        if (tickCount % (weit > WEIT_WEG ? 20 : 8) == 0 && weit > NAH - 1.4)
        {
            getNavigation().moveTo(z, 1);
        }
        unerreicht = weit > NAH && getNavigation().isDone() ? unerreicht + 1 : 0;
        bisLast--;
        if (--pause > 0)
        {
            return;
        }
        if (bisLast <= 0 && nutzeLast(sl, alle, z))
        {
            bisLast = LAST_ALLE - 10 * gruppe;
            return;
        }
        if (unerreicht > 50)
        {
            unerreicht = 0;
            final Vec3 platz = platzBei(z);
            if (platz != null)
            {
                springe(sl, platz, false);
            }
            else
            {
                einschlaege.add(new Einschlag(boden(z.position()), Schlagart.GLUT, 1.8, skaliert(9), 24));
                pause = 30;
            }
            return;
        }
        if (weit <= NAH && Math.abs(z.getY() - getY()) < 2.5)
        {
            dreheZu(z.position(), 180);
            setze(alle.stream().filter(p -> abstand(p) < NAH).count() > 1 || getRandom().nextInt(3) == 0 ? Lage.STAMPFEN : Lage.HORNSTOSS);
        }
    }

    /** Reihum die naechste Last, deren Angriff gerade Sinn hat. */
    private boolean nutzeLast(final ServerLevel sl, final List<Player> alle, final LivingEntity z)
    {
        final Last[] lasten = Last.values();
        for (int i = 0; i < lasten.length; i++)
        {
            final Last l = lasten[(naechste + i) % lasten.length];
            if (traegt(l) && !haengt(l) && beginne(sl, l, alle, z))
            {
                naechste = (naechste + i + 1) % lasten.length;
                danach = l;
                return true;
            }
        }
        return false;
    }

    private boolean beginne(final ServerLevel sl, final Last l, final List<Player> alle, final LivingEntity z)
    {
        switch (l)
        {
            case ZORN ->
            {
                final Player p = alle.stream().filter(a -> Math.abs(a.getY() - getY()) < 2 && abstand(a) > 5 && hasLineOfSight(a)).max(Comparator.comparingDouble(this::abstand)).orElse(null);
                if (p == null)
                {
                    return false;
                }
                setTarget(p);
                setze(Lage.SCHARREN);
                klang(FremdeSounds.SUENDENBOCK_SCHARREN.get(), 2f, 1f);
            }
            case GIER ->
            {
                if (alle.stream().noneMatch(a -> abstand(a) > 6))
                {
                    return false;
                }
                setze(Lage.SOG);
                klang(FremdeSounds.SUENDENBOCK_BRUELLEN.get(), 3f, 0.8f);
            }
            case TRAEGHEIT -> setze(Lage.KETTEN);
            case NEID ->
            {
                if (sl.getGameTime() - neidSeit > 200 || neidAuf == null || !(sl.getPlayerByUUID(neidAuf) instanceof Player p) || !erreichbar(p))
                {
                    return false;
                }
                setze(Lage.NEID);
                klang(FremdeSounds.SUENDENBOCK_BRUELLEN.get(), 2f, 1.4f);
            }
            case HOCHMUT ->
            {
                if (bruch == null)
                {
                    return false;
                }
                springe(sl, bruch.punkt(Bruch.KANZEL), true);
            }
        }
        return true;
    }

    /** Fuer Tests: Er beginnt jetzt den Angriff zu dieser Last. @return ob er es kann */
    public boolean nutze(final Last l)
    {
        final List<Player> alle = gegner();
        if (alle.isEmpty() || !(level() instanceof ServerLevel sl))
        {
            return false;
        }
        waehleZiel(alle);
        if (!traegt(l) || !beginne(sl, l, alle, getTarget()))
        {
            return false;
        }
        danach = l;
        return true;
    }

    /** Fuer Tests: Diese Last haengt herab. */
    public void zeige(final Last l)
    {
        haenge(l);
    }

    // ---------------------------------------------------------------- Angriffe

    private double abstand(final Entity e)
    {
        return Math.sqrt(Mth.square(e.getX() - getX()) + Mth.square(e.getZ() - getZ()));
    }

    private void dreheZu(final Vec3 ort, final float hoechstens)
    {
        final float soll = (float) (Mth.atan2(ort.z - getZ(), ort.x - getX()) * Mth.RAD_TO_DEG) - 90;
        final float neu = Mth.approachDegrees(getYRot(), soll, hoechstens);
        setYRot(neu);
        setYBodyRot(neu);
        setYHeadRot(neu);
    }

    private Vec3 vorn()
    {
        return Vec3.directionFromRotation(0, getYRot());
    }

    /** Ansage, Hieb bei 0,7 s, Pause. */
    private void hornstoss(final ServerLevel sl)
    {
        if (uhr < 10 && getTarget() != null)
        {
            dreheZu(getTarget().position(), 12);
        }
        if (uhr == 14)
        {
            klang(FremdeSounds.SUENDENBOCK_STOSS.get(), 1.5f, 1f);
            final Vec3 v = vorn();
            for (final Player p : gegner())
            {
                final Vec3 d = p.position().subtract(position());
                if (abstand(p) <= NAH && Math.abs(d.y) < 3 && d.multiply(1, 0, 1).normalize().dot(v) > 0.4)
                {
                    treffe(p, 14, 1.1, 0.35);
                }
            }
        }
        if (uhr >= 28)
        {
            pause = 14;
            setze(Lage.KAMPF);
        }
    }

    /** Beide Hufe schlagen bei 0,9 s auf. */
    private void stampfen(final ServerLevel sl)
    {
        if (uhr == 18)
        {
            welle(sl, 5.2, 10);
        }
        if (uhr >= 34)
        {
            if (danach != null)
            {
                erschoepft();
            }
            else
            {
                pause = 16;
                setze(Lage.KAMPF);
            }
        }
    }

    private void welle(final ServerLevel sl, final double weit, final float schaden)
    {
        klang(FremdeSounds.SUENDENBOCK_AUFSCHLAG.get(), 2f, 1f);
        sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BLACKSTONE.defaultBlockState()), getX(), getY() + 0.2, getZ(), 90, weit * 0.45, 0.1, weit * 0.45, 0.2);
        for (final Player p : gegner())
        {
            if (abstand(p) <= weit && Math.abs(p.getY() - getY()) < 2)
            {
                treffe(p, schaden, 0.6, 0.45);
            }
        }
    }

    private void treffe(final Player p, final float schaden, final double stoss, final double hoch)
    {
        if (p.hurt(damageSources().mobAttack(this), skaliert(schaden)))
        {
            final Vec3 weg = p.position().subtract(position()).multiply(1, 0, 1).normalize();
            if (!fantasyserver.fremde.ausruestung.Hornhelm.geradeAbgefangen(p))
            {
                p.push(weg.x * stoss, hoch, weg.z * stoss);
                p.hurtMarked = true;
            }
        }
    }

    /** Zorn: Er scharrt und zielt. In den letzten 8 Ticks steht die Richtung fest. */
    private void scharren()
    {
        final LivingEntity z = getTarget();
        if (z != null && uhr < 20)
        {
            dreheZu(z.position(), 14);
        }
        if (tickCount % 3 == 0 && level() instanceof ServerLevel sl)
        {
            final Vec3 v = vorn();
            sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX() - v.x, getY() + 0.2, getZ() - v.z, 1, 0.4, 0, 0.4, 0.01);
            // Zeigt die Bahn
            for (int i = 3; i < 16; i += 2)
            {
                sl.sendParticles(Last.ZORN.staub(), getX() + v.x * i, getY() + 0.2, getZ() + v.z * i, 1, 0.2, 0, 0.2, 0);
            }
        }
        if (uhr >= 28)
        {
            richtung = vorn();
            getroffen.clear();
            setze(Lage.RAMME);
            klang(FremdeSounds.SUENDENBOCK_BRUELLEN.get(), 2f, 1.2f);
        }
    }

    private void ramme(final ServerLevel sl)
    {
        setDeltaMovement(richtung.x * RAMME_TEMPO, getDeltaMovement().y, richtung.z * RAMME_TEMPO);
        final AABB maul = getBoundingBox().inflate(0.4, 0, 0.4).move(richtung.scale(0.6));
        for (final Player p : gegner())
        {
            if (maul.intersects(p.getBoundingBox()) && getroffen.add(p.getUUID()))
            {
                treffe(p, 18, 1.9, 0.5);
            }
        }
        if (tickCount % 4 == 0)
        {
            klang(SoundEvents.RAVAGER_STEP, 1.5f, 0.8f);
        }
        if (horizontalCollision && uhr > 2)
        {
            klang(FremdeSounds.SUENDENBOCK_AUFSCHLAG.get(), 3f, 0.8f);
            sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BLACKSTONE.defaultBlockState()), getX() + richtung.x * 1.8, getY() + 1.6, getZ() + richtung.z * 1.8, 60, 0.6, 0.8, 0.6, 0.2);
            setDeltaMovement(Vec3.ZERO);
            haengeSofort();
            setze(Lage.BETAEUBT);
        }
        else if (uhr >= RAMME_HOECHSTENS || amAbgrund() || bruch != null && !bruch.raum().inflate(-1.4, 0, -1.4).contains(position()))
        {
            setDeltaMovement(Vec3.ZERO);
            erschoepft();
        }
    }

    private void haengeSofort()
    {
        if (danach != null)
        {
            haenge(danach);
            danach = null;
        }
    }

    /** Zwei Bloecke weiter geht es mehr als eine Stufe hinunter. */
    private boolean amAbgrund()
    {
        final Vec3 v = position().add(richtung.scale(2));
        for (int i = 0; i <= 2; i++)
        {
            final BlockPos p = BlockPos.containing(v.x, getY() + 0.5 - i, v.z);
            if (!level().getBlockState(p).getCollisionShape(level(), p).isEmpty())
            {
                return false;
            }
        }
        return true;
    }

    /** Gier: Zwei Sekunden Ansage. Wer dann keine Deckung hat, wird auf seine Ebene gerissen, gleich danach stampft er. */
    private void sog(final ServerLevel sl, final List<Player> alle)
    {
        for (final Player p : alle)
        {
            if (uhr <= 40 && tickCount % 4 == 0 && hasLineOfSight(p))
            {
                linie(sl, Last.GIER.staub(), p.position().add(0, 1, 0), position().add(0, 2.2, 0));
            }
        }
        if (uhr == 40)
        {
            gezogen.clear();
            alle.stream().filter(p -> hasLineOfSight(p) && p.distanceTo(this) > 4).forEach(p -> {
                gezogen.add(p.getUUID());
                p.hurt(damageSources().mobAttack(this), skaliert(4));
            });
            klang(FremdeSounds.SUENDENBOCK_KETTE.get(), 3f, 0.7f);
        }
        if (uhr > 40)
        {
            for (final Player p : alle)
            {
                if (!gezogen.contains(p.getUUID()))
                {
                    continue;
                }
                if (abstand(p) < 3.5 && Math.abs(p.getY() - getY()) < 2)
                {
                    gezogen.remove(p.getUUID());
                    continue;
                }
                final Vec3 d = position().subtract(p.position());
                final Vec3 flach = d.multiply(1, 0, 1).normalize().scale(Math.min(1.1, 0.35 + abstand(p) * 0.06));
                p.setDeltaMovement(flach.x, d.y > 1 ? 0.55 : d.y < -1 ? Math.min(0.1, p.getDeltaMovement().y) : 0.12, flach.z);
                p.hurtMarked = true;
                fallschutz.put(p.getUUID(), 60);
            }
        }
        if (uhr >= 62)
        {
            gezogen.clear();
            setze(Lage.STAMPFEN);
        }
    }

    /** Traegheit: Ketten spannen sich ueber die naechsten Wege, und unter jedem bricht eine hervor. */
    private void ketten(final ServerLevel sl, final List<Player> alle)
    {
        if (uhr == 1)
        {
            klang(FremdeSounds.SUENDENBOCK_KETTE.get(), 3f, 1f);
        }
        if (uhr == 18)
        {
            klang(FremdeSounds.SUENDENBOCK_AUFSCHLAG.get(), 2f, 1f);
            if (bruch != null && !alle.isEmpty())
            {
                Bruch.SPERREN.stream().sorted(Comparator.comparingDouble(s -> {
                    final Vec3 m = Vec3.atCenterOf(bruch.feld(s.von().relative(s.achse(), s.laenge() / 2)));
                    return alle.stream().mapToDouble(p -> p.position().distanceToSqr(m)).min().orElse(0);
                })).limit(3).forEach(s -> BussketteBlock.spanne(sl, bruch.felder(s), bruch.achse(s), FremdeItems.BUSSKETTE.get().defaultBlockState()));
            }
            alle.forEach(p -> einschlaege.add(new Einschlag(boden(p.position()), Schlagart.KETTE, 1.7, skaliert(8), 22)));
        }
        if (uhr >= 40)
        {
            erschoepft();
        }
    }

    /** Neid: wiederholt, womit ihn zuletzt jemand traf. */
    private void neid(final ServerLevel sl)
    {
        final Player p = neidAuf == null ? null : sl.getPlayerByUUID(neidAuf);
        if (p == null || !erreichbar(p))
        {
            erschoepft();
            return;
        }
        dreheZu(p.position(), 16);
        if (uhr <= 24)
        {
            if (uhr % 3 == 0)
            {
                linie(sl, Last.NEID.staub(), position().add(0, 2.2, 0), p.position().add(0, 1, 0));
            }
            return;
        }
        final int t = uhr - 24;
        switch (neidArt)
        {
            case NAH ->
            {
                // Drei Hiebe, jeder mit einem Satz nach vorn
                if (t % 11 == 4 && t < 34)
                {
                    final Vec3 v = vorn();
                    final double satz = Math.min(1.3, Math.max(0, abstand(p) - 2.5) * 0.3);
                    if (!amAbgrundNach(v))
                    {
                        move(net.minecraft.world.entity.MoverType.SELF, new Vec3(v.x * satz * 2, 0, v.z * satz * 2));
                    }
                    klang(FremdeSounds.SUENDENBOCK_STOSS.get(), 1.5f, 1.3f);
                    sl.sendParticles(ParticleTypes.SWEEP_ATTACK, getX() + v.x * 2.6, getY() + 1.4, getZ() + v.z * 2.6, 3, 0.6, 0.3, 0.6, 0);
                    gegner().stream().filter(q -> abstand(q) < NAH && Math.abs(q.getY() - getY()) < 3
                            && q.position().subtract(position()).multiply(1, 0, 1).normalize().dot(v) > 0.3).forEach(q -> treffe(q, 9, 0.4, 0.1));
                }
            }
            case FERN ->
            {
                if (t % 6 == 2)
                {
                    schiesse(sl, p);
                }
            }
            case ZAUBER ->
            {
                if (t % 10 == 1 && t < 32)
                {
                    einschlaege.add(new Einschlag(boden(p.position()), Schlagart.SPIEGEL, 2, skaliert(9), 18));
                }
            }
        }
        if (t >= 38)
        {
            erschoepft();
        }
    }

    private boolean amAbgrundNach(final Vec3 v)
    {
        richtung = v;
        return amAbgrund();
    }

    private void schiesse(final ServerLevel sl, final Player p)
    {
        final Arrow pfeil = new Arrow(sl, this, new ItemStack(net.minecraft.world.item.Items.ARROW), null);
        final Vec3 von = position().add(vorn().scale(1.8)).add(0, 2.4, 0);
        pfeil.setPos(von);
        final Vec3 d = p.getEyePosition().subtract(0, 0.4, 0).subtract(von);
        pfeil.shoot(d.x, d.y + d.horizontalDistance() * 0.06, d.z, 2.2f, 2f);
        // Schaden = Grundwert mal Tempo
        pfeil.setBaseDamage(skaliert(6) / 2.2);
        pfeil.pickup = AbstractArrow.Pickup.DISALLOWED;
        sl.addFreshEntity(pfeil);
        klang(SoundEvents.CROSSBOW_SHOOT, 1.5f, 0.7f);
    }

    // ---------------------------------------------------------------- Sprung und Glut

    /** Freier Platz neben dem Ziel, auf dem er stehen kann. */
    private Vec3 platzBei(final LivingEntity z)
    {
        for (int r = 0; r <= 4; r++)
        {
            for (int dx = -r; dx <= r; dx++)
            {
                for (int dz = -r; dz <= r; dz++)
                {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r)
                    {
                        continue;
                    }
                    for (int dy = 1; dy >= -1; dy--)
                    {
                        final Vec3 p = new Vec3(z.getBlockX() + dx + 0.5, z.getBlockY() + dy, z.getBlockZ() + dz + 0.5);
                        final BlockPos unten = BlockPos.containing(p).below();
                        if ((bruch == null || bruch.raum().contains(p)) && !level().getBlockState(unten).getCollisionShape(level(), unten).isEmpty()
                                && level().noCollision(this, getDimensions(getPose()).makeBoundingBox(p)))
                        {
                            return p;
                        }
                    }
                }
            }
        }
        return null;
    }

    private void springe(final ServerLevel sl, final Vec3 wohin, final boolean kanzel)
    {
        sprungNach = wohin;
        zurKanzel = kanzel;
        setze(Lage.DUCKEN);
        klang(FremdeSounds.SUENDENBOCK_SCHARREN.get(), 1.5f, 0.8f);
    }

    private void ducken(final ServerLevel sl)
    {
        dreheZu(sprungNach, 20);
        if (uhr % 4 == 0)
        {
            Bossregeln.ring(sl, null, Last.HOCHMUT.staub(), sprungNach, 3.6);
        }
        if (uhr >= 18)
        {
            sprungVon = position();
            noPhysics = true;
            setNoGravity(true);
            setze(Lage.SPRUNG);
            klang(FremdeSounds.SUENDENBOCK_SPRUNG.get(), 2f, 1f);
        }
    }

    private void sprung(final ServerLevel sl)
    {
        final double t = Math.min(1, uhr / (double) SPRUNG_DAUER);
        final double bogen = 4 * t * (1 - t) * (2.5 + Math.abs(sprungNach.y - sprungVon.y) * 0.25);
        final Vec3 ort = sprungVon.lerp(sprungNach, t).add(0, bogen, 0);
        setPos(ort);
        setDeltaMovement(Vec3.ZERO);
        if (uhr % 5 == 0)
        {
            Bossregeln.ring(sl, null, Last.HOCHMUT.staub(), sprungNach, 3.6);
        }
        if (t < 1)
        {
            return;
        }
        noPhysics = false;
        setNoGravity(false);
        welle(sl, 3.8, 10);
        if (zurKanzel)
        {
            setze(Lage.GLUT);
            klang(FremdeSounds.SUENDENBOCK_BRUELLEN.get(), 3f, 1f);
        }
        else
        {
            pause = 20;
            setze(Lage.KAMPF);
        }
    }

    private void glut(final ServerLevel sl, final List<Player> alle)
    {
        if (getTarget() != null)
        {
            dreheZu(getTarget().position(), 8);
        }
        if (uhr % 11 == 6 && uhr < GLUT_DAUER - 12)
        {
            for (final Player p : alle)
            {
                // Mal auf sie, mal dorthin, wohin sie laufen
                final Vec3 vor = getRandom().nextBoolean() ? Vec3.ZERO : p.getKnownMovement().multiply(12, 0, 12);
                final Vec3 ort = boden(p.position().add(vor.length() > 5 ? vor.normalize().scale(5) : vor));
                einschlaege.add(new Einschlag(ort, Schlagart.GLUT, 1.8, skaliert(8), 24));
            }
            klang(SoundEvents.BLAZE_SHOOT, 2f, 0.6f);
        }
        if (uhr >= GLUT_DAUER)
        {
            erschoepft();
        }
    }

    // ---------------------------------------------------------------- Einschlaege

    /** Oberkante des Bodens unter dieser Stelle. */
    private Vec3 boden(final Vec3 ort)
    {
        for (int i = 0; i < 12; i++)
        {
            final BlockPos p = BlockPos.containing(ort.x, ort.y + 0.3 - i, ort.z);
            if (!level().getBlockState(p).getCollisionShape(level(), p).isEmpty())
            {
                return new Vec3(ort.x, p.getY() + level().getBlockState(p).getCollisionShape(level(), p).max(net.minecraft.core.Direction.Axis.Y), ort.z);
            }
        }
        return ort;
    }

    private void einschlagTick(final ServerLevel sl)
    {
        for (final Iterator<Einschlag> i = einschlaege.iterator(); i.hasNext(); )
        {
            final Einschlag e = i.next();
            final ParticleOptions staub = switch (e.art)
            {
                case KETTE -> Last.TRAEGHEIT.staub();
                case GLUT -> Last.ZORN.staub();
                case SPIEGEL -> Last.NEID.staub();
            };
            if (e.rest % 5 == 0)
            {
                Bossregeln.ring(sl, null, (net.minecraft.core.particles.DustParticleOptions) staub, e.ort, e.radius);
            }
            if (e.art == Schlagart.GLUT && e.rest > 0 && e.rest <= 12)
            {
                // Die Glut faellt sichtbar vom Himmel
                sl.sendParticles(ParticleTypes.FLAME, e.ort.x, e.ort.y + e.rest * 0.8, e.ort.z, 3, 0.15, 0.2, 0.15, 0.01);
                sl.sendParticles(ParticleTypes.LAVA, e.ort.x, e.ort.y + e.rest * 0.8, e.ort.z, 1, 0.1, 0.1, 0.1, 0);
            }
            if (--e.rest > 0)
            {
                continue;
            }
            i.remove();
            schlageEin(sl, e);
        }
    }

    private void schlageEin(final ServerLevel sl, final Einschlag e)
    {
        switch (e.art)
        {
            case KETTE ->
            {
                klangBei(e.ort, FremdeSounds.SUENDENBOCK_KETTE.get(), 1.3f);
                sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.CHAIN.defaultBlockState()), e.ort.x, e.ort.y + 0.6, e.ort.z, 40, 0.5, 0.6, 0.5, 0.1);
            }
            case GLUT ->
            {
                klangBei(e.ort, SoundEvents.GENERIC_EXPLODE.value(), 1.3f);
                sl.sendParticles(ParticleTypes.EXPLOSION, e.ort.x, e.ort.y + 0.4, e.ort.z, 2, 0.6, 0.1, 0.6, 0);
                sl.sendParticles(ParticleTypes.FLAME, e.ort.x, e.ort.y + 0.3, e.ort.z, 25, 0.8, 0.2, 0.8, 0.04);
            }
            case SPIEGEL ->
            {
                klangBei(e.ort, SoundEvents.EVOKER_CAST_SPELL, 0.7f);
                sl.sendParticles(ParticleTypes.WITCH, e.ort.x, e.ort.y + 0.5, e.ort.z, 40, 0.8, 0.6, 0.8, 0.1);
            }
        }
        for (final Player p : gegner())
        {
            if (p.position().subtract(e.ort).horizontalDistance() > e.radius || Math.abs(p.getY() - e.ort.y) > 2.2)
            {
                continue;
            }
            final boolean traf = e.art == Schlagart.KETTE ? p.hurt(damageSources().mobAttack(this), e.schaden) : durchschlag(p, e.schaden);
            if (traf && e.art == Schlagart.KETTE)
            {
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 3), this);
            }
            if (traf && e.art == Schlagart.GLUT)
            {
                p.igniteForSeconds(3);
            }
        }
    }

    private void schuetzeVorSturz(final ServerLevel sl)
    {
        fallschutz.entrySet().removeIf(e -> {
            if (sl.getPlayerByUUID(e.getKey()) instanceof Player p)
            {
                p.resetFallDistance();
            }
            e.setValue(e.getValue() - 1);
            return e.getValue() <= 0;
        });
    }

    // ---------------------------------------------------------------- Die beiden Enden

    private void knien(final ServerLevel sl)
    {
        knieFaellig = false;
        danach = null;
        einschlaege.clear();
        gezogen.clear();
        setDeltaMovement(Vec3.ZERO);
        setze(Lage.KNIEN);
        klang(FremdeSounds.SUENDENBOCK_KNIEN.get(), 3f, 1f);
        melde(sl, Component.translatable("boss.fremde.suendenbock.kniet").withStyle(ChatFormatting.GOLD));
    }

    private void kniet(final ServerLevel sl)
    {
        if (uhr % 10 == 0)
        {
            sl.sendParticles(ParticleTypes.SOUL, getX(), getY() + 1.6, getZ(), 2, 0.9, 0.5, 0.9, 0.02);
        }
        if (uhr >= KNIEN_DAUER)
        {
            setHealth(getMaxHealth() * STEHT_AUF_MIT);
            regeln().erhole();
            pause = 20;
            setze(Lage.KAMPF);
            klang(FremdeSounds.SUENDENBOCK_BRUELLEN.get(), 3f, 0.9f);
            melde(sl, Component.translatable("boss.fremde.suendenbock.steht_auf").withStyle(ChatFormatting.RED));
        }
    }

    /** Alle Lasten fallen von ihm ab. */
    public void erloese()
    {
        if (!(level() instanceof ServerLevel sl) || lage() != Lage.KNIEN)
        {
            return;
        }
        alleFrei(sl);
        entityData.set(TRAEGT, 0);
        setze(Lage.ERLOEST);
        klang(FremdeSounds.SUENDENBOCK_ERLOEST.get(), 3f, 1f);
        for (final Last l : Last.values())
        {
            sl.sendParticles(l.staub(), getX(), getY() + 2.4, getZ(), 40, 1.1, 0.5, 1.1, 0.1);
        }
    }

    private void loestSich(final ServerLevel sl)
    {
        if (uhr % 4 == 0)
        {
            sl.sendParticles(ParticleTypes.SOUL, getX(), getY() + 1.8, getZ(), 2 + uhr / 20, 0.9, 1, 0.9, 0.04);
            sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1.8, getZ(), 2, 0.9, 1, 0.9, 0.03);
        }
        if (uhr < ERLOEST_DAUER)
        {
            return;
        }
        for (final UUID id : dabei)
        {
            if (sl.getPlayerByUUID(id) instanceof Player p && imBruch(p))
            {
                Bestiarium.gezaehmt(this, p);
            }
        }
        final LootTable beute = sl.getServer().reloadableRegistries().getLootTable(ERLOEST_BEUTE);
        beute.getRandomItems(new LootParams.Builder(sl).withParameter(LootContextParams.ORIGIN, position()).withParameter(LootContextParams.THIS_ENTITY, this)
                .create(LootContextParamSets.GIFT)).forEach(this::spawnAtLocation);
        ExperienceOrb.award(sl, position().add(0, 1, 0), xpReward);
        sl.sendParticles(ParticleTypes.SOUL, getX(), getY() + 1.8, getZ(), 80, 1, 1.2, 1, 0.08);
        melde(sl, Component.translatable("boss.fremde.suendenbock.erloest").withStyle(ChatFormatting.GOLD));
        ende(sl);
        discard();
    }

    @Override
    public void die(final DamageSource quelle)
    {
        super.die(quelle);
        if (isDeadOrDying() && !beendet && level() instanceof ServerLevel sl)
        {
            alleFrei(sl);
            ende(sl);
        }
    }

    private void ende(final ServerLevel sl)
    {
        beendet = true;
        noPhysics = false;
        if (schale() != null)
        {
            schale().fort(sl);
        }
    }

    // ---------------------------------------------------------------- Kleines

    private void melde(final ServerLevel sl, final Component text)
    {
        for (final ServerPlayer p : sl.players())
        {
            if (imBruch(p))
            {
                p.displayClientMessage(text, true);
            }
        }
    }

    private void klang(final SoundEvent k, final float laut, final float hoch)
    {
        level().playSound(null, blockPosition(), k, SoundSource.HOSTILE, laut, hoch);
    }

    private void klangBei(final Vec3 ort, final SoundEvent k, final float hoch)
    {
        level().playSound(null, ort.x, ort.y, ort.z, k, SoundSource.HOSTILE, 1.5f, hoch);
    }

    private static void linie(final ServerLevel sl, final ParticleOptions art, final Vec3 von, final Vec3 nach)
    {
        final int n = (int) (von.distanceTo(nach) / 0.8);
        for (int i = 1; i < n; i++)
        {
            final Vec3 p = von.lerp(nach, i / (double) n);
            sl.sendParticles(art, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
    }

    /** Ketten auf seinem Weg reisst er nieder. */
    @Override
    public void aiStep()
    {
        super.aiStep();
        if (level() instanceof ServerLevel sl && !schlaeft() && isAlive() && tickCount % 2 == 0)
        {
            final AABB b = getBoundingBox().inflate(0.5, 0, 0.5);
            for (final BlockPos p : BlockPos.betweenClosed(BlockPos.containing(b.minX, b.minY + 0.1, b.minZ), BlockPos.containing(b.maxX, b.maxY, b.maxZ)))
            {
                if (sl.getBlockState(p).is(FremdeItems.BUSSKETTE.get()))
                {
                    sl.destroyBlock(p, false);
                }
            }
        }
    }

    @Override
    protected boolean shouldDespawnInPeaceful()
    {
        return false;
    }

    @Override
    public boolean fireImmune()
    {
        return true;
    }

    @Override
    public boolean isPushable()
    {
        return false;
    }

    @Override
    protected EntityType<? extends Mob> gefolgeTyp()
    {
        return FremdeEntities.BUESSER.get();
    }

    /** Er kaempft allein. */
    @Override
    protected int gefolgeJeRuf()
    {
        return 0;
    }

    @Override
    protected int gefolgeMax()
    {
        return 0;
    }

    @Override
    protected SoundEvent rufKlang()
    {
        return FremdeSounds.SUENDENBOCK_BRUELLEN.get();
    }

    @Override
    protected boolean ziehtWeiter()
    {
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return FremdeSounds.SUENDENBOCK_RUF.get();
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.SUENDENBOCK_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.SUENDENBOCK_TOD.get();
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Schlaeft", schlaeft());
        if (bruch != null)
        {
            tag.put("Schale", NbtUtils.writeBlockPos(bruch.schale()));
            tag.putString("Drehung", bruch.drehung().name());
        }
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        bruch = NbtUtils.readBlockPos(tag, "Schale").map(p -> new Bruch(p, net.minecraft.world.level.block.Rotation.valueOf(tag.getString("Drehung")))).orElse(null);
        nachLaden = bruch != null && !tag.getBoolean("Schlaeft");
        if (bruch != null)
        {
            setze(Lage.SCHLAF);
        }
        setNoGravity(false);
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new AnimationController<>(this, "bewegung", 4, state -> state.setAndContinue(switch (lage())
        {
            case SCHLAF -> SCHLAFEN;
            case ERWACHEN -> ERWACHT;
            case KAMPF -> state.isMoving() ? GEHEN : STEHEN;
            case HORNSTOSS -> STOSS;
            case STAMPFEN, KETTEN -> STAMPF;
            case SCHARREN -> SCHARRT;
            case RAMME -> RAMMT;
            case BETAEUBT, ERSCHOEPFT -> TAUMELT;
            case SOG, GLUT, NEID -> RUFT;
            case DUCKEN -> DUCKT;
            case SPRUNG -> SPRINGT;
            case KNIEN -> KNIET;
            case ERLOEST -> STEHEN;
        })));
        for (final Last l : Last.values())
        {
            final RawAnimation haengen = RawAnimation.begin().thenLoop("last." + l.schluessel());
            controllers.add(new AnimationController<>(this, "last_" + l.schluessel(), 6, state -> haengt(l) ? state.setAndContinue(haengen) : PlayState.STOP));
        }
    }
}
