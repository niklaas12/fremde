package fantasyserver.fremde.entity;

import fantasyserver.fremde.fuerst.Bossregeln;
import fantasyserver.fremde.fuerst.Fuersten;
import fantasyserver.fremde.spawn.Ruhe;
import fantasyserver.fremde.unruhe.Unruhe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Gemeinsame Basis der vier Fremdfuersten (docs/fremde/02-wesen.md, Abschnitt "Fremdfuersten"): Minibosse des Unbekannten.
 * <ul>
 *     <li>Bossleiste fuer alle Spieler, die ihn sehen. Drei Phasen (ab 2/3 und ab 1/3 Leben), bei jedem Wechsel ruft er Gefolge.</li>
 *     <li>Gefolge: Wesen seiner Jahreszeit, hoechstens {@link #gefolgeMax()} zugleich. Es zerstreut sich, wenn er faellt oder weiterzieht.</li>
 *     <li>Ruhe fuer Bauende: Wer an einem bewohnten Ort steht, ist kein Ziel. Wer sich dort verschanzt, erreicht nichts:
 *     Ohne Ziel erholt sich der Fuerst nach {@link #RUHE_BIS_ERHOLUNG} Ticks.</li>
 *     <li>Faellt er durch einen Spieler, wird seine Region still ({@link Fuersten#besiegt}).</li>
 *     <li>Er despawnt nicht, zieht aber weiter, wenn lange kein Spieler in der Naehe war.</li>
 * </ul>
 */
public abstract class Fremdfuerst extends Monster implements GeoEntity, FremdWesen, Bossregeln.Boss
{
    public static final int RUHE_BIS_ERHOLUNG = 200;
    /** Alle so viele Ticks ruft er im Kampf neues Gefolge. */
    public static final int GEFOLGE_TAKT = 600;
    /** So viele Stellen probiert ein Ruf, bis das Gefolge vollzaehlig ist. */
    private static final int PLATZ_VERSUCHE = 40;
    private static final String GEFOLGE = "fremde.gefolge";
    /** So lange merkt er sich, wer ihn verletzt hat. */
    public static final int GROLL_TICKS = 6000;
    /** So lange bleibt er ohne Ziel an einem bewohnten Ort. */
    public static final int FREMD_TICKS = 1200;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent leiste;
    private final SeltenesWesen.Verweilen verweilen = new SeltenesWesen.Verweilen();
    private final Set<UUID> gefolge = new LinkedHashSet<>();
    private final Map<UUID, Long> groll = new HashMap<>();
    /** Regeln gegen sehr starke Ausruestung. */
    private final Bossregeln regeln = new Bossregeln(this);
    private int fremd;
    private Long region;
    private int phase = 1;
    private int ruhe;
    private int gefolgeUhr = GEFOLGE_TAKT / 2;

    protected Fremdfuerst(final EntityType<? extends Fremdfuerst> typ, final Level level, final BossEvent.BossBarColor farbe)
    {
        super(typ, level);
        leiste = new ServerBossEvent(getDisplayName(), farbe, BossEvent.BossBarOverlay.NOTCHED_6);
        xpReward = 150;
    }

    // ---------------------------------------------------------------- Eigenheiten der einzelnen Fuersten

    /** Typ des Gefolges. */
    protected abstract EntityType<? extends Mob> gefolgeTyp();

    /** So viele kommen je Ruf. */
    protected abstract int gefolgeJeRuf();

    protected abstract int gefolgeMax();

    /** Klang beim Rufen des Gefolges. */
    protected abstract SoundEvent rufKlang();

    /** Ob er nach einer Weile ohne Kampf weiterzieht. Ein echter Drache bleibt bei seinem Hort. */
    protected boolean ziehtWeiter()
    {
        return true;
    }

    /** Ob seine Region still wird, wenn ein Spieler ihn besiegt. */
    protected boolean bringtRuhe()
    {
        return true;
    }

    /** Kampf, einmal je Tick, nur mit lebendem Ziel. */
    protected abstract void kampf(ServerLevel level, LivingEntity ziel);

    // ---------------------------------------------------------------- Ziele

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.2, true));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 16f));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, this::erreichbar));
    }

    /** An bewohnten Orten laesst er alle in Ruhe, auch Kolonisten und Tiere. Nur wer es selbst verschuldet hat, ist dort nicht sicher. */
    public boolean erreichbar(final LivingEntity ziel)
    {
        return !Ziele.bewohnt(ziel) || ziel instanceof Player p && verschuldet(p);
    }

    /**
     * Hat dieser Spieler ihn in den letzten {@link #GROLL_TICKS} Ticks verletzt? Zuhause ist kein Freifahrtschein (docs/fremde/01-grundlagen.md,
     * Abschnitt 10a). Der Tod suehnt, sonst wartete er am Bett.
     */
    public boolean verschuldet(final Player p)
    {
        return groll.getOrDefault(p.getUUID(), 0L) > level().getGameTime();
    }

    private void grollen(final ServerLevel level)
    {
        groll.entrySet().removeIf(e -> e.getValue() <= level.getGameTime()
                || level.getPlayerByUUID(e.getKey()) instanceof Player p && p.isDeadOrDying());
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean getroffen = regeln.treffer(() -> super.hurt(quelle, menge));
        if (getroffen && !level().isClientSide() && quelle.getEntity() instanceof Player p && !p.isCreative())
        {
            groll.put(p.getUUID(), level().getGameTime() + GROLL_TICKS);
        }
        return getroffen;
    }

    /** Steht er ohne Ziel und ohne Groll in einer Siedlung herum, zieht er bald weiter: Dort wohnen Leute, die nichts dafuer koennen. */
    private boolean stoertNurNoch()
    {
        if (tickCount % 20 != 0)
        {
            return false;
        }
        fremd = getTarget() == null && groll.isEmpty() && Ziele.bewohnt(this) ? fremd + 20 : 0;
        return fremd >= FREMD_TICKS;
    }

    /** Auch die Vergeltung ({@link HurtByTargetGoal}) fragt hier nach. */
    @Override
    public boolean canAttack(final LivingEntity ziel)
    {
        return super.canAttack(ziel) && erreichbar(ziel);
    }

    /** Alle Spieler im Umkreis, denen er schaden darf. */
    protected List<Player> gegner(final double radius)
    {
        return level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(radius),
                p -> p.isAlive() && !p.isCreative() && !p.isSpectator() && p.distanceTo(this) <= radius && erreichbar(p));
    }

    // ---------------------------------------------------------------- Bossregeln

    @Override
    public Bossregeln regeln()
    {
        return regeln;
    }

    @Override
    public double gewicht()
    {
        return 0.5;
    }

    @Override
    public boolean kaempftGegen(final Player p)
    {
        return erreichbar(p);
    }

    /** Auch vom Konstruktor der Basis gerufen, dann gibt es die Regeln noch nicht. */
    @Override
    public void setHealth(final float leben)
    {
        if (regeln == null || !regeln.wehrtAb(leben))
        {
            super.setHealth(leben);
        }
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (level() instanceof ServerLevel sl && isAlive())
        {
            regeln.tick(sl);
        }
    }

    // ---------------------------------------------------------------- Ablauf

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        final ServerLevel level = (ServerLevel) level();
        leiste.setProgress(getHealth() / getMaxHealth());
        grollen(level);
        if (ziehtWeiter() && (verweilen.tick(this) || stoertNurNoch()))
        {
            weiterziehen();
            return;
        }
        if (tickCount % 20 == 0 && getTarget() != null && !erreichbar(getTarget()))
        {
            Ziele.vergessen(this);
        }
        final LivingEntity ziel = getTarget();
        if (ziel == null || !ziel.isAlive())
        {
            erholen();
            return;
        }
        ruhe = 0;
        final int jetzt = phaseNach(getHealth() / getMaxHealth());
        if (jetzt > phase)
        {
            phase = jetzt;
            rufeGefolge(level, ziel);
        }
        else if (--gefolgeUhr <= 0)
        {
            rufeGefolge(level, ziel);
        }
        kampf(level, ziel);
    }

    /** 1 bis 2/3 Leben, 2 bis 1/3 Leben, darunter 3. */
    public static int phaseFuer(final float anteil)
    {
        return anteil > 2f / 3f ? 1 : anteil > 1f / 3f ? 2 : 3;
    }

    /** Phase bei diesem Anteil seines Lebens. */
    protected int phaseNach(final float anteil)
    {
        return phaseFuer(anteil);
    }

    public int phase()
    {
        return phase;
    }

    /** Nach einer Pause beginnt der Kampf wieder in der Phase, die zu seinem Leben passt. */
    protected void phaseNeu()
    {
        phase = phaseNach(getHealth() / getMaxHealth());
    }

    /** Uebernimmt einen geaenderten Namen in die Bossleiste. */
    protected void leisteBenennen()
    {
        leiste.setName(getDisplayName());
    }

    /** Bossleiste eines Endgegners: feiner geteilt, der Himmel verdunkelt sich. */
    protected void leisteVerdunkeln()
    {
        leiste.setOverlay(BossEvent.BossBarOverlay.NOTCHED_10);
        leiste.setDarkenScreen(true);
    }

    /** Haelt die Leiste aktuell, auch wenn er gerade nicht frei handelt. */
    protected void leisteStand()
    {
        leiste.setProgress(getHealth() / getMaxHealth());
    }

    protected void leisteZeigen(final boolean an)
    {
        leiste.setVisible(an);
    }

    /** Nimmt ein Wesen, das schon da ist, ins Gefolge auf. */
    protected void nimmAuf(final Mob m)
    {
        m.getPersistentData().putBoolean(GEFOLGE, true);
        gefolge.add(m.getUUID());
    }

    private void erholen()
    {
        if (++ruhe < RUHE_BIS_ERHOLUNG || tickCount % 20 != 0 || getHealth() >= getMaxHealth())
        {
            return;
        }
        heal(getMaxHealth() * 0.02f);
        phase = Math.min(phase, phaseNach(getHealth() / getMaxHealth()));
    }

    // ---------------------------------------------------------------- Staerke nach Welt-Stufe

    /** Wie viel mal so stark der Schaden gegenueber dem Grundwert ist (1 ohne Apotheosis, auf Pinnacle ein Vielfaches). */
    protected float schadenFaktor()
    {
        final net.minecraft.world.entity.ai.attributes.AttributeInstance a = getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
        return a == null || a.getBaseValue() <= 0 ? 1f : (float) (a.getValue() / a.getBaseValue());
    }

    /** Grundschaden einer Faehigkeit, mitgewachsen mit der Welt-Stufe. */
    public float skaliert(final float basis)
    {
        return basis * schadenFaktor();
    }

    /** Ein Treffer, der die Ruestung umgeht (wie Magie, Resistenz und Verzauberungen wirken weiter). */
    public boolean durchschlag(final LivingEntity ziel, final float menge)
    {
        return ziel.hurt(damageSources().indirectMagic(this, this), menge);
    }

    // ---------------------------------------------------------------- Gefolge

    /** Ob dieses Wesen von einem Fuersten gerufen wurde. */
    public static boolean istGefolge(final Entity e)
    {
        return e.getPersistentData().getBoolean(GEFOLGE);
    }

    public List<Mob> gefolge()
    {
        if (!(level() instanceof ServerLevel sl))
        {
            return List.of();
        }
        gefolge.removeIf(id -> sl.getEntity(id) instanceof Mob m && !m.isAlive());
        return gefolge.stream().map(sl::getEntity).filter(e -> e instanceof Mob m && m.isAlive()).map(e -> (Mob) e).toList();
    }

    /**
     * Ruft Gefolge auf freie Plaetze in seiner Naehe, hoechstens bis {@link #gefolgeMax()}, und hetzt alle auf das Ziel.
     *
     * @return Anzahl der neu Gerufenen
     */
    public int rufeGefolge(final ServerLevel level, final LivingEntity ziel)
    {
        gefolgeUhr = GEFOLGE_TAKT;
        if (ziel != null && Ziele.bewohnt(ziel))
        {
            // In eine Siedlung folgt er dem Schuldigen allein: Ein Rudel dort traefe die Falschen
            return 0;
        }
        final int anzahl = Math.min(gefolgeJeRuf(), gefolgeMax() - gefolge().size());
        int n = 0;
        final EntityType<? extends Mob> typ = gefolgeTyp();
        for (int i = 0; i < PLATZ_VERSUCHE && n < anzahl; i++)
        {
            final BlockPos p = gefolgePlatz(level, typ, blockPosition().offset(getRandom().nextInt(9) - 4, 0, getRandom().nextInt(9) - 4));
            if (p == null)
            {
                continue;
            }
            final Mob m = typ.create(level);
            if (m == null)
            {
                return n;
            }
            m.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, getRandom().nextFloat() * 360, 0);
            m.finalizeSpawn(level, level.getCurrentDifficultyAt(p), MobSpawnType.MOB_SUMMONED, null);
            // Gerufene sind erwachsen und kaempfen (ein Frostwolf-Welpe taete es nicht)
            if (m instanceof net.minecraft.world.entity.AgeableMob a)
            {
                a.setAge(0);
            }
            m.getPersistentData().putBoolean(GEFOLGE, true);
            if (level.addFreshEntity(m))
            {
                gefolge.add(m.getUUID());
                level.sendParticles(ParticleTypes.POOF, m.getX(), m.getY() + 0.5, m.getZ(), 8, 0.3, 0.3, 0.3, 0.02);
                n++;
            }
        }
        if (n > 0)
        {
            level.playSound(null, blockPosition(), rufKlang(), SoundSource.HOSTILE, 3f, 1f);
            triggerAnim("ausloeser", "rufen");
        }
        if (ziel != null)
        {
            gefolge().forEach(m -> m.setTarget(ziel));
        }
        return n;
    }

    /** Freier Platz mit Boden auf gleicher Hoehe, einen Block hoeher oder tiefer, sonst null. */
    private static BlockPos gefolgePlatz(final ServerLevel level, final EntityType<?> typ, final BlockPos spalte)
    {
        for (final BlockPos p : new BlockPos[] {spalte, spalte.above(), spalte.below()})
        {
            if (level.noCollision(typ.getSpawnAABB(p.getX() + 0.5, p.getY(), p.getZ() + 0.5))
                    && !level.getBlockState(p.below()).getCollisionShape(level, p.below()).isEmpty())
            {
                return p;
            }
        }
        return null;
    }

    /** Das Gefolge verschwindet: Ohne ihren Fuersten zerstreut es sich. */
    private void gefolgeZerstreuen()
    {
        gefolge().forEach(SeltenesWesen::weiterziehen);
        gefolge.clear();
    }

    public void weiterziehen()
    {
        gefolgeZerstreuen();
        SeltenesWesen.weiterziehen(this);
    }

    // ---------------------------------------------------------------- Tod und Region

    /** Region, deren Unruhe ihn gerufen hat. Ohne Angabe (Befehl, Spawn-Ei) die Region, in der er steht. */
    public long region()
    {
        return region != null ? region : Unruhe.region(blockPosition());
    }

    public void setzeRegion(final long r)
    {
        region = r;
    }

    @Override
    public void die(final DamageSource quelle)
    {
        if (regeln.wehrtTodAb())
        {
            return;
        }
        if (!isRemoved() && !dead && level() instanceof ServerLevel sl)
        {
            if (bringtRuhe() && (getKillCredit() instanceof ServerPlayer || quelle.getEntity() instanceof ServerPlayer))
            {
                Fuersten.besiegt(sl, this);
            }
            gefolgeZerstreuen();
        }
        super.die(quelle);
    }

    // ---------------------------------------------------------------- Bossleiste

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
    public void setCustomName(final Component name)
    {
        super.setCustomName(name);
        leiste.setName(getDisplayName());
    }

    // ---------------------------------------------------------------- Allgemeines

    @Override
    public boolean removeWhenFarAway(final double abstand)
    {
        return false;
    }

    /** Laesst sich nicht in Boote und Loren setzen. */
    @Override
    protected boolean canRide(final Entity fahrzeug)
    {
        return false;
    }

    @Override
    public boolean causeFallDamage(final float distanz, final float faktor, final DamageSource quelle)
    {
        return false;
    }

    /** Gefolge und Fuerst schaden einander nicht. */
    @Override
    public boolean isAlliedTo(final Entity anderes)
    {
        return gefolge.contains(anderes.getUUID()) || super.isAlliedTo(anderes);
    }

    @Override
    protected float getSoundVolume()
    {
        return 2f;
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        verweilen.speichern(tag);
        if (region != null)
        {
            tag.putLong("Region", region);
        }
        tag.putInt("Phase", phase);
        final ListTag liste = new ListTag();
        gefolge.forEach(u -> liste.add(NbtUtils.createUUID(u)));
        tag.put("Gefolge", liste);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        verweilen.laden(tag);
        region = tag.contains("Region") ? tag.getLong("Region") : null;
        phase = Math.max(1, tag.getInt("Phase"));
        gefolge.clear();
        tag.getList("Gefolge", Tag.TAG_INT_ARRAY).forEach(e -> gefolge.add(NbtUtils.loadUUID(e)));
        if (hasCustomName())
        {
            leiste.setName(getDisplayName());
        }
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache()
    {
        return cache;
    }
}
