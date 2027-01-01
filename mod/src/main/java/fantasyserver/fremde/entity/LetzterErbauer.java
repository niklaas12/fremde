package fantasyserver.fremde.entity;

import fantasyserver.fremde.Config;
import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.fuerst.Bauplan;
import fantasyserver.fremde.fuerst.Bauplatz;
import fantasyserver.fremde.fuerst.Baustelle;
import fantasyserver.fremde.fuerst.Bossregeln;
import fantasyserver.fremde.fuerst.GrundsteinBlockEntity;
import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.spawn.Staerke;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;

/**
 * Der Letzte Erbauer (Das Vergessen, Boss, Alte Erbauer, docs/fremde/20-letzter-erbauer.md): der Einzige, der noch einen Plan hat.
 * <ul>
 *     <li>Er wartet an seinem Tisch, bis jemand ein Altes Lot an den Grundstein haelt.</li>
 *     <li>Alle paar Sekunden geht er auf sein Podest und baut den Platz um ({@link Baustelle}): Vorher leuchtet der Grundriss. Hell ist sicher,
 *     rot nicht ({@link #schlag}). Danach ist er erschoepft, dann trifft man ihn am besten.</li>
 *     <li>Mit jeder Phase wird er mehr Enderman und baut schlechter: erst sauber, dann schief, zuletzt nur noch Loecher.</li>
 *     <li>Nach seinem Ende steht die Stadt einmal fertig da ({@link GrundsteinBlockEntity#feiere}).</li>
 * </ul>
 * Niemand faellt dabei aus der Welt: Unter dem Platz liegt ein Keller mit zwei Treppen.
 */
public class LetzterErbauer extends Fremdfuerst
{
    public enum Lage
    {
        WARTET, ERWACHEN, KAMPF, HIEB, WURF, VERSETZT, ZEICHNET, SCHLAG, ERSCHOEPFT
    }

    private record Einschlag(Vec3 ort, int faellig)
    {
    }

    public static final int WACH_AB = 60;
    /** So lange leuchtet der Grundriss, je Phase. */
    private static final int[] ANSAGE = {64, 56, 50};
    /** So lange kaempft er zu Fuss, bis er wieder baut. */
    private static final int[] BIS_PLAN = {140, 110, 80};
    public static final int ERSCHOEPFT_DAUER = 70;
    public static final int VERLASSEN = 600;
    private static final double NAH = 4.4;
    private static final double OHNE_PLATZ = 40;
    private static final int UNERREICHT = 50;
    private static final int VERSATZ_DAUER = 14;
    /** So lange faellt die Decke. */
    private static final int DECKE_FAELLT = 14;
    private static final int STEIN_FAELLT = 24;
    private static final DustParticleOptions LILA = new DustParticleOptions(new Vector3f(0.82f, 0.42f, 0.96f), 1.3f);
    private static final net.minecraft.resources.ResourceLocation GRUPPE = Fremde.id("letzter_erbauer.gruppe");
    private static final net.minecraft.resources.ResourceLocation SCHNELLER = Fremde.id("letzter_erbauer.schneller");

    private static final EntityDataAccessor<Integer> LAGE = SynchedEntityData.defineId(LetzterErbauer.class, EntityDataSerializers.INT);
    /** Phase, wie man sie ihm ansieht. */
    private static final EntityDataAccessor<Integer> GESTALT = SynchedEntityData.defineId(LetzterErbauer.class, EntityDataSerializers.INT);

    private static final RawAnimation STEHEN = RawAnimation.begin().thenLoop("misc.idle");
    private static final RawAnimation GEHEN = RawAnimation.begin().thenLoop("move.walk");
    private static final RawAnimation RECHNET = RawAnimation.begin().thenLoop("misc.rechnen");
    private static final RawAnimation ERWACHT = RawAnimation.begin().thenPlay("misc.erwachen").thenLoop("misc.idle");
    private static final RawAnimation HIEBE = RawAnimation.begin().thenPlay("attack.hieb").thenLoop("misc.idle");
    private static final RawAnimation WIRFT = RawAnimation.begin().thenLoop("attack.wurf");
    private static final RawAnimation ZEICHNET = RawAnimation.begin().thenLoop("misc.zeichnen");
    private static final RawAnimation SCHLAEGT = RawAnimation.begin().thenPlay("attack.schlag").thenLoop("misc.erschoepft");
    private static final RawAnimation MUEDE = RawAnimation.begin().thenLoop("misc.erschoepft");
    private static final RawAnimation FORT = RawAnimation.begin().thenPlay("misc.versetzen").thenLoop("misc.idle");

    private Bauplatz platz;
    private Baustelle baustelle;
    private int uhr;
    private int pause;
    private int bisPlan = 60;
    private int unerreicht;
    private int verlassen;
    private int gruppe = 1;
    private int wuerfe;
    private Bauplan letzter;
    private Vec3 versatzNach = Vec3.ZERO;
    /** Nach dem Versetzen geht es damit weiter. */
    private Lage danach = Lage.KAMPF;
    private final Set<UUID> dabei = new HashSet<>();
    private final Set<Bauplan> erklaert = EnumSet.noneOf(Bauplan.class);
    private final List<Einschlag> einschlaege = new ArrayList<>();
    private boolean nachLaden;
    private boolean beendet;

    public LetzterErbauer(final EntityType<? extends LetzterErbauer> typ, final Level level)
    {
        super(typ, level, BossEvent.BossBarColor.PURPLE);
        xpReward = 500;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 460)
                .add(Attributes.ATTACK_DAMAGE, 15)
                .add(Attributes.ARMOR, 8)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1)
                .add(Attributes.STEP_HEIGHT, 1.1)
                .add(Attributes.FOLLOW_RANGE, 64);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(LAGE, Lage.KAMPF.ordinal());
        builder.define(GESTALT, 1);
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

    public boolean wartet()
    {
        return lage() == Lage.WARTET;
    }

    /** 1 fast noch ein Mensch, 2 halb, 3 kaum noch. */
    public int gestalt()
    {
        return entityData.get(GESTALT);
    }

    public Bauplatz platz()
    {
        return platz;
    }

    public Baustelle baustelle()
    {
        return baustelle;
    }

    /** So viel Schaden dringt gerade durch. */
    public float anteil()
    {
        return switch (lage())
        {
            case ZEICHNET, SCHLAG -> 0.5f;
            case ERSCHOEPFT -> 1.5f;
            default -> 1;
        };
    }

    private GrundsteinBlockEntity stein()
    {
        return platz != null && level().getBlockEntity(platz.stein()) instanceof GrundsteinBlockEntity be ? be : null;
    }

    // ---------------------------------------------------------------- Warten

    /** Stellt ihn an seinen Tisch. */
    public void anPlatz(final Bauplatz wo)
    {
        platz = wo;
        baustelle = new Baustelle(this, wo);
        heimkehr();
        setze(Lage.WARTET);
    }

    private void heimkehr()
    {
        stelle(platz.punkt(Bauplatz.PLATZ), platz.blick().toYRot());
    }

    private void stelle(final Vec3 p, final float gier)
    {
        moveTo(p.x, p.y, p.z, gier, 0);
        setYBodyRot(gier);
        setYHeadRot(gier);
        yBodyRotO = gier;
        yHeadRotO = gier;
        setDeltaMovement(Vec3.ZERO);
        resetFallDistance();
    }

    public void wecke(final Player wer)
    {
        if (!(level() instanceof ServerLevel sl) || !wartet())
        {
            return;
        }
        // Die Welt-Stufe gilt ab dem Kampf, nicht ab dem Tag, an dem die Stadt entdeckt wurde
        Staerke.fuerstNeu(this, wer);
        setHealth(getMaxHealth());
        regeln().erhole();
        phaseNeu();
        verlassen = 0;
        pause = 20;
        bisPlan = 60;
        erklaert.clear();
        letzter = null;
        setze(Lage.ERWACHEN);
        klang(FremdeSounds.ERBAUER_ERWACHEN.get(), 3f, 1f);
        melde(sl, Component.translatable("boss.fremde.letzter_erbauer.erwacht").withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    /** Der Kampf ist verloren oder abgebrochen: Er geht zurueck an seinen Tisch, der Platz ist wieder leer. */
    public void aufhoeren()
    {
        if (!(level() instanceof ServerLevel sl))
        {
            return;
        }
        if (baustelle != null)
        {
            baustelle.raeume(sl);
        }
        einschlaege.clear();
        setTarget(null);
        dabei.clear();
        verlassen = 0;
        gruppe(1);
        setHealth(getMaxHealth());
        phaseNeu();
        gestaltNach(1);
        if (platz == null)
        {
            setze(Lage.KAMPF);
            return;
        }
        heimkehr();
        setze(Lage.WARTET);
        if (stein() != null)
        {
            stein().wartet();
        }
    }

    // ---------------------------------------------------------------- Gegner

    private boolean imPlatz(final Entity e)
    {
        return e.level() == level() && (platz != null ? platz.raum().contains(e.position().add(0, 0.1, 0)) : e.distanceTo(this) <= OHNE_PLATZ);
    }

    @Override
    public boolean erreichbar(final LivingEntity ziel)
    {
        return ziel instanceof Player p && p.isAlive() && !p.isCreative() && !p.isSpectator() && !wartet() && imPlatz(p);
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
        zuschlag(Attributes.MAX_HEALTH, GRUPPE, Config.ERST_GRUPPE_LEBEN.get() * (Math.min(gruppe, 5) - 1) + Config.ERST_GRUPPE_LEBEN.get() * 2 / 3 * Math.max(0, gruppe - 5));
        zuschlag(Attributes.ATTACK_DAMAGE, GRUPPE, Math.min(1, Config.ERST_GRUPPE_SCHADEN.get() * (gruppe - 1)));
        setHealth(getMaxHealth() * voll);
    }

    private void zuschlag(final net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> was, final net.minecraft.resources.ResourceLocation id, final double wert)
    {
        final AttributeInstance a = getAttribute(was);
        if (a != null)
        {
            a.addOrReplacePermanentModifier(new AttributeModifier(id, wert, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    private void gestaltNach(final int phase)
    {
        entityData.set(GESTALT, phase);
        zuschlag(Attributes.MOVEMENT_SPEED, SCHNELLER, 0.12 * (phase - 1));
    }

    // ---------------------------------------------------------------- Schaden an ihm

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        if (level().isClientSide())
        {
            return super.hurt(quelle, menge);
        }
        float durch = menge;
        if (!quelle.is(DamageTypeTags.BYPASSES_INVULNERABILITY))
        {
            final Lage l = lage();
            if (l == Lage.WARTET || l == Lage.ERWACHEN || quelle.getEntity() != null && !imPlatz(quelle.getEntity()))
            {
                return false;
            }
            durch *= anteil();
        }
        return super.hurt(quelle, durch);
    }

    @Override
    public boolean isInvulnerableTo(final DamageSource quelle)
    {
        return super.isInvulnerableTo(quelle) || quelle.is(DamageTypeTags.IS_FALL) || quelle.is(DamageTypeTags.IS_DROWNING) || quelle.is(DamageTypes.IN_WALL) || quelle.is(DamageTypes.CRAMMING);
    }

    @Override
    public double gewicht()
    {
        return 0.75;
    }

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
            // Wer beim Umbau richtig steht, soll auch stehen bleiben duerfen
            case WARTET, ERWACHEN, ZEICHNET, SCHLAG, ERSCHOEPFT -> false;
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
        leisteZeigen(!wartet());
        if (nachLaden)
        {
            nachLaden = false;
            aufhoeren();
            return;
        }
        if (wartet())
        {
            setDeltaMovement(0, Math.min(0, getDeltaMovement().y), 0);
            getNavigation().stop();
            if (platz != null && tickCount % 40 == 0 && position().distanceToSqr(platz.punkt(Bauplatz.PLATZ)) > 1)
            {
                heimkehr();
            }
            return;
        }
        if (sl.getDifficulty() == Difficulty.PEACEFUL)
        {
            aufhoeren();
            return;
        }
        uhr++;
        final List<Player> alle = gegner();
        verlassen = alle.isEmpty() ? verlassen + 1 : 0;
        if (verlassen >= VERLASSEN)
        {
            aufhoeren();
            return;
        }
        alle.forEach(p -> dabei.add(p.getUUID()));
        if (dabei.size() > gruppe && tickCount % 20 == 0)
        {
            gruppe(dabei.size());
        }
        waehleZiel(alle);
        super.customServerAiStep();
        if (phase() != gestalt())
        {
            wandle(sl);
        }
        einschlagTick(sl, alle);
        if (baustelle != null && baustelle.tick(sl))
        {
            setze(Lage.SCHLAG);
            schlag(sl, alle);
        }
        ablauf(sl, alle);
    }

    @Override
    protected void kampf(final ServerLevel level, final LivingEntity ziel)
    {
    }

    /** Ein Stueck Mensch faellt von ihm ab. */
    private void wandle(final ServerLevel sl)
    {
        final boolean weiter = phase() > gestalt();
        gestaltNach(phase());
        if (weiter)
        {
            klang(FremdeSounds.ERBAUER_SCHREI.get(), 3f, 1.1f - 0.15f * phase());
            sl.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY() + 2, getZ(), 90, 0.6, 1.2, 0.6, 0.15);
            melde(sl, Component.translatable("boss.fremde.letzter_erbauer.phase" + phase()).withStyle(ChatFormatting.LIGHT_PURPLE));
            bisPlan = Math.min(bisPlan, 30);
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
        if (lage() != Lage.KAMPF)
        {
            getNavigation().stop();
            setDeltaMovement(0, getDeltaMovement().y, 0);
        }
        switch (lage())
        {
            case ERWACHEN ->
            {
                if (uhr >= WACH_AB)
                {
                    setze(Lage.KAMPF);
                }
            }
            case KAMPF -> frei(sl, alle);
            case HIEB -> hieb();
            case WURF -> wurf(sl, alle);
            case VERSETZT -> versetzt(sl);
            case ZEICHNET ->
            {
                if (uhr % 10 == 1)
                {
                    klang(FremdeSounds.ERBAUER_ZEICHNEN.get(), 2.5f, 0.8f + 0.5f * baustelle.fortschritt());
                }
                if (baustelle.stand() != Baustelle.Stand.ANSAGE)
                {
                    setze(Lage.KAMPF);
                }
            }
            case SCHLAG ->
            {
                if (baustelle.plan() == Bauplan.DECKE && uhr == DECKE_FAELLT)
                {
                    deckeTrifft(sl, alle);
                }
                if (uhr >= 20)
                {
                    // Herunter zu ihnen, dort steht er dann schwer atmend
                    versetze(unten(alle), Lage.ERSCHOEPFT);
                }
            }
            case ERSCHOEPFT ->
            {
                if (uhr >= ERSCHOEPFT_DAUER)
                {
                    pause = 10;
                    setze(Lage.KAMPF);
                }
            }
            default ->
            {
            }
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
        pause = Math.max(0, pause - 1);
        if (baustelle != null && baustelle.stand() == Baustelle.Stand.LEER && --bisPlan <= 0 && alle.stream().anyMatch(p -> platz.hoehe(p.getY()) > Bauplatz.BODEN - 1))
        {
            // Wer im Keller hockt, dem baut er nichts: Er kommt selbst hinunter
            baue(sl, naechster());
            return;
        }
        final double weit = Math.sqrt(Mth.square(z.getX() - getX()) + Mth.square(z.getZ() - getZ()));
        final double hoch = z.getY() - getY();
        getLookControl().setLookAt(z, 30, 30);
        if (weit < NAH - 0.6 && Math.abs(hoch) < 2.5)
        {
            unerreicht = 0;
            getNavigation().stop();
            dreheZu(z.position(), 20);
            if (pause == 0)
            {
                setze(Lage.HIEB);
            }
            return;
        }
        if (tickCount % 8 == 0 && !getNavigation().moveTo(z, 1.1))
        {
            unerreicht += 8;
        }
        final boolean steht = getNavigation().isDone() || getNavigation().getPath() != null && !getNavigation().getPath().canReach();
        unerreicht = steht ? unerreicht + 1 : Math.max(0, unerreicht - 1);
        if (pause > 0)
        {
            return;
        }
        if (unerreicht >= UNERREICHT || gestalt() > 1 && weit > 9 && getRandom().nextInt(50) == 0)
        {
            unerreicht = 0;
            final Vec3 nach = platzBei(z);
            if (nach != null)
            {
                versetze(nach, Lage.HIEB);
            }
            else
            {
                wuerfe = 2 + gestalt();
                setze(Lage.WURF);
            }
        }
        else if ((weit > 7 || hoch > 3) && getRandom().nextInt(40) == 0)
        {
            wuerfe = 2 + gestalt();
            setze(Lage.WURF);
        }
    }

    private Bauplan naechster()
    {
        final List<Bauplan> wahl = new ArrayList<>(List.of(Bauplan.values()));
        wahl.remove(letzter);
        // Der erste ist der einfachste, und zuletzt faellt ihm vor allem Wegnehmen ein
        final Bauplan p = letzter == null ? Bauplan.MAUERN : gestalt() == 3 && letzter != Bauplan.BRUECKE && getRandom().nextBoolean() ? Bauplan.BRUECKE : wahl.get(getRandom().nextInt(wahl.size()));
        letzter = p;
        return p;
    }

    /** Geht auf sein Podest und zeichnet. Auch fuer Tests. */
    public void baue(final ServerLevel sl, final Bauplan plan)
    {
        puff(sl);
        heimkehr();
        puff(sl);
        bisPlan = BIS_PLAN[gestalt() - 1];
        baustelle.beginne(sl, plan, gestalt(), ANSAGE[gestalt() - 1]);
        setze(Lage.ZEICHNET);
        if (erklaert.add(plan))
        {
            melde(sl, Component.translatable("boss.fremde.letzter_erbauer.plan." + plan.schluessel()).withStyle(ChatFormatting.LIGHT_PURPLE));
        }
    }

    // ---------------------------------------------------------------- Umbau

    /** Der Grundriss wird ernst. Sicher ist, wer auf einer hellen Platte steht, oder wer sich anders zu helfen weiss. */
    private void schlag(final ServerLevel sl, final List<Player> alle)
    {
        klang(FremdeSounds.ERBAUER_SCHLAG.get(), 4f, 1f);
        switch (baustelle.plan())
        {
            case MAUERN ->
            {
                welle(sl);
                alle.stream().filter(p -> !aufHell(p, Bauplatz.BODEN + 3.5) && sieht(p)).forEach(p -> treffe(p, 16, 0.9, 0.35));
            }
            case TUERME ->
            {
                steigt(sl);
                alle.stream().filter(p -> platz.hoehe(p.getY()) < Bauplatz.GERUEST - 1.5).forEach(p -> treffe(p, 16, 0, 0.5));
            }
            default ->
            {
            }
        }
    }

    private void deckeTrifft(final ServerLevel sl, final List<Player> alle)
    {
        klang(FremdeSounds.ERBAUER_EINSTURZ.get(), 4f, 0.8f);
        alle.stream().filter(baustelle::unterDerDecke).forEach(p -> treffe(p, 18, 0, 0));
        int n = 0;
        for (final BlockPos p : baustelle.rot())
        {
            if (n++ % 9 == 0)
            {
                sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.END_STONE_BRICKS.defaultBlockState()), p.getX() + 0.5, p.getY() + 1.2, p.getZ() + 0.5, 8, 0.8, 0.2, 0.8, 0.1);
            }
        }
    }

    /** Steht er auf einer hellen Platte, nicht hoeher als so? */
    private boolean aufHell(final Player p, final double bis)
    {
        return platz.hoehe(p.getY()) < bis && baustelle.hell().contains(BlockPos.containing(p.getX(), platz.feld(Bauplatz.FELD).getY(), p.getZ())) && platz.hoehe(p.getY()) > Bauplatz.BODEN - 1;
    }

    private boolean sieht(final Player p)
    {
        final Vec3 von = platz.punkt(Bauplatz.PLATZ).add(0, 3, 0);
        return level().clip(new ClipContext(von, p.getEyePosition(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
    }

    /** Vom Podest aus laeuft ein Schlag ueber den ganzen Platz. */
    private void welle(final ServerLevel sl)
    {
        for (int z = 2; z < 47; z += 3)
        {
            for (int x = 2; x < 46; x += 4)
            {
                final Vec3 p = platz.punkt(new Vec3(x, Bauplatz.BODEN + 1, z));
                sl.sendParticles(ParticleTypes.SWEEP_ATTACK, p.x, p.y, p.z, 1, 0.6, 0.4, 0.6, 0);
            }
        }
    }

    /** Aus allen Fugen steigt die Leere. */
    private void steigt(final ServerLevel sl)
    {
        for (int z = 2; z < 56; z += 3)
        {
            for (int x = 1; x < 46; x += 3)
            {
                final Vec3 p = platz.punkt(new Vec3(x, Bauplatz.BODEN + 0.3, z));
                sl.sendParticles(ParticleTypes.REVERSE_PORTAL, p.x, p.y, p.z, 7, 0.7, 0.2, 0.7, 0.12);
            }
        }
    }

    /** Nach dem Schlag kommt er herunter: auf festen Boden in der Naehe eines Gegners, sonst vor sein Podest. */
    private Vec3 unten(final List<Player> alle)
    {
        final Vec3 davor = platz.punkt(new Vec3(23.5, Bauplatz.BODEN, 44.5));
        final LivingEntity z = getTarget();
        if (z != null && alle.contains(z))
        {
            final Vec3 bei = platzBei(z);
            if (bei != null)
            {
                return bei;
            }
        }
        final Vec3 frei = freierPlatz(davor, 8);
        return frei != null ? frei : platz.punkt(Bauplatz.PLATZ);
    }

    // ---------------------------------------------------------------- Angriffe

    /** Zwei Hiebe: bei 0,6 s quer mit der Kelle, bei 1,3 s von oben mit dem Lot. Zuletzt holt er mit dem langen Arm rundum aus. */
    private void hieb()
    {
        if (getTarget() != null && (uhr < 9 || uhr > 14 && uhr < 22))
        {
            dreheZu(getTarget().position(), 14);
        }
        if (uhr == 12)
        {
            klang(FremdeSounds.ERBAUER_HIEB.get(), 1.5f, 1f);
            schwung(gestalt() == 3 ? -1 : 0.2, NAH, 12, 0.7);
        }
        if (uhr == 26)
        {
            klang(FremdeSounds.ERBAUER_HIEB.get(), 1.5f, 0.7f);
            schwung(0.75, NAH + 1, 15, 0.5);
        }
        if (uhr >= 44)
        {
            pause = 18 - 4 * gestalt();
            setze(Lage.KAMPF);
        }
    }

    private void schwung(final double breit, final double weit, final float schaden, final double stoss)
    {
        final Vec3 v = Vec3.directionFromRotation(0, getYRot());
        for (final Player p : gegner())
        {
            final Vec3 d = p.position().subtract(position());
            if (d.horizontalDistance() <= weit && Math.abs(d.y) < 3.2 && d.multiply(1, 0, 1).normalize().dot(v) > breit)
            {
                treffe(p, schaden, stoss, 0.25);
            }
        }
    }

    /** Steine von oben, alle 12 Ticks einer auf jeden. Wo sie landen, sieht man vorher. */
    private void wurf(final ServerLevel sl, final List<Player> alle)
    {
        if (getTarget() != null)
        {
            dreheZu(getTarget().position(), 10);
        }
        if (uhr % 12 == 8 && wuerfe-- > 0)
        {
            klang(FremdeSounds.ERBAUER_HIEB.get(), 1.5f, 1.3f);
            for (final Player p : alle)
            {
                final Vec3 vor = getRandom().nextBoolean() ? Vec3.ZERO : p.getKnownMovement().multiply(10, 0, 10);
                einschlaege.add(new Einschlag(boden(p.position().add(vor.length() > 4 ? vor.normalize().scale(4) : vor)), tickCount + STEIN_FAELLT));
            }
        }
        if (wuerfe <= 0 && uhr % 12 == 0)
        {
            pause = 20;
            setze(Lage.KAMPF);
        }
    }

    /** Oberkante des Bodens darunter. Fliegt jemand, kommt der Stein zu ihm. */
    private Vec3 boden(final Vec3 ort)
    {
        for (int i = 0; i < 4; i++)
        {
            final BlockPos p = BlockPos.containing(ort.x, ort.y + 0.3 - i, ort.z);
            if (!level().getBlockState(p).getCollisionShape(level(), p).isEmpty())
            {
                return new Vec3(ort.x, p.getY() + level().getBlockState(p).getCollisionShape(level(), p).max(net.minecraft.core.Direction.Axis.Y), ort.z);
            }
        }
        return ort;
    }

    private void einschlagTick(final ServerLevel sl, final List<Player> alle)
    {
        for (final Iterator<Einschlag> i = einschlaege.iterator(); i.hasNext(); )
        {
            final Einschlag e = i.next();
            final int rest = e.faellig - tickCount;
            if (rest % 5 == 0)
            {
                Bossregeln.ring(sl, null, LILA, e.ort, 1.7);
            }
            if (rest <= 12)
            {
                sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.END_STONE_BRICKS.defaultBlockState()), e.ort.x, e.ort.y + rest * 0.8 + 0.4, e.ort.z, 8, 0.25, 0.25, 0.25, 0);
            }
            if (rest > 0)
            {
                continue;
            }
            i.remove();
            level().playSound(null, e.ort.x, e.ort.y, e.ort.z, FremdeSounds.ERBAUER_EINSTURZ.get(), SoundSource.HOSTILE, 1.5f, 1.3f);
            sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.END_STONE_BRICKS.defaultBlockState()), e.ort.x, e.ort.y + 0.3, e.ort.z, 40, 0.7, 0.2, 0.7, 0.15);
            for (final Player p : alle)
            {
                if (p.position().subtract(e.ort).horizontalDistance() <= 1.7 && Math.abs(p.getY() - e.ort.y) < 2.2)
                {
                    treffe(p, 9, 0, 0.2);
                }
            }
        }
    }

    private void treffe(final Player p, final float schaden, final double stoss, final double hoch)
    {
        if (p.hurt(damageSources().mobAttack(this), skaliert(schaden)) && (stoss > 0 || hoch > 0))
        {
            final Vec3 weg = p.position().subtract(position()).multiply(1, 0, 1).normalize();
            p.push(weg.x * stoss, hoch, weg.z * stoss);
            p.hurtMarked = true;
        }
    }

    // ---------------------------------------------------------------- Versetzen

    private void versetze(final Vec3 nach, final Lage dann)
    {
        versatzNach = nach;
        danach = dann;
        setze(Lage.VERSETZT);
        klang(FremdeSounds.ERBAUER_VERSETZEN.get(), 1.5f, 0.8f);
    }

    /** Wo er gleich steht, sieht man vorher. */
    private void versetzt(final ServerLevel sl)
    {
        sl.sendParticles(ParticleTypes.PORTAL, versatzNach.x, versatzNach.y + 1.6, versatzNach.z, 14, 0.4, 1.1, 0.4, 0.2);
        if (uhr < VERSATZ_DAUER)
        {
            return;
        }
        puff(sl);
        final LivingEntity z = getTarget();
        stelle(versatzNach, z == null ? getYRot() : (float) (Mth.atan2(z.getZ() - versatzNach.z, z.getX() - versatzNach.x) * Mth.RAD_TO_DEG) - 90);
        puff(sl);
        setze(danach);
    }

    private void puff(final ServerLevel sl)
    {
        sl.sendParticles(ParticleTypes.PORTAL, getX(), getY() + 1.6, getZ(), 60, 0.5, 1.2, 0.5, 0.4);
        klang(FremdeSounds.ERBAUER_VERSETZEN.get(), 1.2f, 1.1f);
    }

    /** Ein fester Platz zwei bis drei Bloecke neben ihm, auf seiner Hoehe. */
    private Vec3 platzBei(final LivingEntity z)
    {
        final Vec3 hinten = z.position().add(Vec3.directionFromRotation(0, z.getYRot()).scale(-2.6));
        final Vec3 a = steht(hinten) ? hinten : null;
        return a != null ? a : freierPlatz(z.position(), 4);
    }

    private Vec3 freierPlatz(final Vec3 um, final int weit)
    {
        for (int i = 0; i < 40; i++)
        {
            final Vec3 p = um.add(getRandom().nextInt(weit * 2 + 1) - weit, 0, getRandom().nextInt(weit * 2 + 1) - weit);
            for (int y = 1; y >= -2; y--)
            {
                final Vec3 q = new Vec3(Math.floor(p.x) + 0.5, Math.floor(p.y) + y, Math.floor(p.z) + 0.5);
                if (q.distanceToSqr(um) > 2 && steht(q))
                {
                    return q;
                }
            }
        }
        return null;
    }

    /** Ist dort fester Boden, der bleibt, und Platz fuer ihn? */
    private boolean steht(final Vec3 p)
    {
        final BlockPos unten = BlockPos.containing(p.x, p.y - 0.5, p.z);
        final boolean rot = baustelle != null && baustelle.stand() == Baustelle.Stand.ANSAGE && baustelle.rot().contains(unten);
        return !rot && Math.abs(p.y - Math.round(p.y)) < 0.1 && !level().getBlockState(unten).getCollisionShape(level(), unten).isEmpty()
                && (platz == null || platz.raum().contains(p)) && level().noCollision(this, getDimensions(getPose()).makeBoundingBox(p.x, p.y + 0.01, p.z));
    }

    private void dreheZu(final Vec3 ort, final float hoechstens)
    {
        final float soll = (float) (Mth.atan2(ort.z - getZ(), ort.x - getX()) * Mth.RAD_TO_DEG) - 90;
        final float neu = Mth.approachDegrees(getYRot(), soll, hoechstens);
        setYRot(neu);
        setYBodyRot(neu);
        setYHeadRot(neu);
    }

    // ---------------------------------------------------------------- Ende

    @Override
    public void die(final DamageSource quelle)
    {
        super.die(quelle);
        if (isDeadOrDying() && !beendet && level() instanceof ServerLevel sl)
        {
            beendet = true;
            einschlaege.clear();
            if (baustelle != null)
            {
                baustelle.raeume(sl);
            }
            if (stein() != null)
            {
                melde(sl, Component.translatable("boss.fremde.letzter_erbauer.fertig").withStyle(ChatFormatting.LIGHT_PURPLE));
                stein().fort(sl);
            }
        }
    }

    // ---------------------------------------------------------------- Kleines

    private void melde(final ServerLevel sl, final Component text)
    {
        for (final ServerPlayer p : sl.players())
        {
            if (imPlatz(p))
            {
                p.displayClientMessage(text, true);
            }
        }
    }

    private void klang(final SoundEvent k, final float laut, final float hoch)
    {
        level().playSound(null, blockPosition(), k, SoundSource.HOSTILE, laut, hoch);
    }

    @Override
    protected boolean shouldDespawnInPeaceful()
    {
        return false;
    }

    @Override
    public boolean isPushable()
    {
        return false;
    }

    @Override
    protected EntityType<? extends Mob> gefolgeTyp()
    {
        return FremdeEntities.VERGESSENER.get();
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
        return FremdeSounds.ERBAUER_SCHREI.get();
    }

    @Override
    protected boolean ziehtWeiter()
    {
        return false;
    }

    @Override
    protected boolean bringtRuhe()
    {
        return platz == null;
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return FremdeSounds.ERBAUER_RUF.get();
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.ERBAUER_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.ERBAUER_TOD.get();
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Wartet", wartet());
        if (platz != null)
        {
            tag.put("Stein", NbtUtils.writeBlockPos(platz.stein()));
            tag.putString("Drehung", platz.drehung().name());
        }
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        platz = NbtUtils.readBlockPos(tag, "Stein").map(p -> new Bauplatz(p, Rotation.valueOf(tag.getString("Drehung")))).orElse(null);
        baustelle = platz == null ? null : new Baustelle(this, platz);
        nachLaden = platz != null && !tag.getBoolean("Wartet");
        if (platz != null)
        {
            setze(Lage.WARTET);
        }
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new AnimationController<>(this, "bewegung", 4, state -> state.setAndContinue(switch (lage())
        {
            case WARTET -> RECHNET;
            case ERWACHEN -> ERWACHT;
            case KAMPF -> state.isMoving() ? GEHEN : STEHEN;
            case HIEB -> HIEBE;
            case WURF -> WIRFT;
            case VERSETZT -> FORT;
            case ZEICHNET -> ZEICHNET;
            case SCHLAG -> SCHLAEGT;
            case ERSCHOEPFT -> MUEDE;
        })));
    }
}
