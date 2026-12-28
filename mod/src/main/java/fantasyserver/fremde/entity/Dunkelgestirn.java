package fantasyserver.fremde.entity;

import fantasyserver.fremde.spawn.Ruhe;
import fantasyserver.fremde.zivil.Zivilisation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

/**
 * Dunkelgestirn (Jenseitige, neutral, Himmelsfremde), docs/fremde/08-aberrationen-und-jenseitige.md, Abschnitt 5.2.
 * <ul>
 *     <li>Schwebt {@link #HOEHE_MIN} bis {@link #HOEHE_MAX} Bloecke ueber dem Boden, nie ueber {@link #HOEHE_GRENZE}.</li>
 *     <li>Saugt Licht: Spieler in {@link #DUNKEL} Bloecken haben Dunkelheit.</li>
 *     <li>Zieht Pfeile und liegende Gegenstaende in {@link #SOG} Bloecken an. Sie kreisen um das Gestirn und gehen nicht verloren:
 *     Sie fallen bei seinem Tod herunter oder nach {@link #HALTEN_TICKS} Ticks.</li>
 *     <li>Neutral, bis man es trifft. Dann alle {@link #PULS_ALLE} Ticks ein Leerenpuls, eine Sekunde angekuendigt:
 *     durchschlagender Schaden und ein Zug nach innen fuer alle in {@link #PULS_RADIUS} Bloecken.</li>
 *     <li>Fuersten-Profil der Welt-Stufen.</li>
 * </ul>
 */
public class Dunkelgestirn extends SchwebeWesen implements Jenseitiges, fantasyserver.fremde.fuerst.Bossregeln.Boss
{
    public static final double DUNKEL = 24;
    public static final double SOG = 16;
    public static final double UMLAUF = 3.0;
    public static final double SOG_TEMPO = 0.15;
    public static final int MAX_BEUTE = 32;
    public static final int HALTEN_TICKS = 6000;
    public static final int PULS_ALLE = 80;
    public static final int PULS_WARNUNG = 20;
    public static final double PULS_RADIUS = 12;
    public static final float PULS_ANTEIL = 0.6f;
    public static final int HOEHE_MIN = 8;
    public static final int HOEHE_MAX = 14;
    public static final int HOEHE_GRENZE = 180;
    private static final String GEHALTEN = "fremde_gestirn_seit";
    /** So lange nach dem Laden darf ein gehaltener Gegenstand noch fehlen (sein Chunk laedt spaeter). */
    private static final int LADEZEIT = 200;
    private static final RawAnimation PULS = RawAnimation.begin().thenPlay("attack.puls");
    private final List<UUID> beute = new ArrayList<>();
    private final ServerBossEvent leiste;
    /** Regeln gegen sehr starke Ausruestung. */
    private final fantasyserver.fremde.fuerst.Bossregeln regeln = new fantasyserver.fremde.fuerst.Bossregeln(this);
    private int puls = PULS_ALLE;
    private int hoehe;

    public Dunkelgestirn(final EntityType<? extends Dunkelgestirn> type, final Level level)
    {
        super(type, level);
        leiste = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);
        leiste.setVisible(false);
        hoehe = HOEHE_MIN + getRandom().nextInt(HOEHE_MAX - HOEHE_MIN + 1);
        xpReward = 80;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return net.minecraft.world.entity.PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 150)
                .add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.FLYING_SPEED, 0.25)
                .add(Attributes.ATTACK_DAMAGE, 10)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1)
                .add(Attributes.FOLLOW_RANGE, 48);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(5, new SchwebenGoal());
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 32f));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    @Override
    public int entrueckung()
    {
        return 0;
    }

    @Override
    public double entrueckungReichweite()
    {
        return 0;
    }

    @Override
    public boolean fuerstenProfil()
    {
        return true;
    }

    @Override
    public boolean isPushable()
    {
        return false;
    }

    public int beuteAnzahl()
    {
        return beute.size();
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
        return 0.6;
    }

    @Override
    public boolean kaempftGegen(final Player p)
    {
        return !Ziele.bewohnt(p) && !fantasyserver.fremde.koenig.Koenig.verschont(this, p);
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
    public boolean hurt(final net.minecraft.world.damagesource.DamageSource quelle, final float menge)
    {
        return regeln.treffer(() -> super.hurt(quelle, menge));
    }

    // ---------------------------------------------------------------- Takt

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (!(level() instanceof ServerLevel s) || !isAlive())
        {
            return;
        }
        if (tickCount % 20 == 0)
        {
            verdunkle();
        }
        sog(s);
        regeln.tick(s);
        final boolean zornig = getTarget() != null;
        leiste.setVisible(zornig);
        leiste.setProgress(getHealth() / getMaxHealth());
        if (!zornig)
        {
            puls = PULS_ALLE;
            return;
        }
        puls--;
        if (puls == PULS_WARNUNG)
        {
            triggerAnim("ausloeser", "puls");
            s.playSound(null, blockPosition(), SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.HOSTILE, 2f, 0.6f);
        }
        if (puls <= 0)
        {
            puls = PULS_ALLE;
            puls(s);
        }
    }

    /** Dunkelheit fuer alle Spieler in Reichweite. @return Anzahl */
    public int verdunkle()
    {
        int n = 0;
        for (final Player p : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(DUNKEL),
                p -> !p.isSpectator() && !p.isCreative() && p.distanceToSqr(this) <= DUNKEL * DUNKEL))
        {
            p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0, true, false, false), this);
            n++;
        }
        return n;
    }

    /**
     * Leerenpuls: durchschlagender Schaden ({@link #PULS_ANTEIL} des Schadens) und ein Zug zum Gestirn fuer alle Spieler in
     * {@link #PULS_RADIUS} Bloecken. @return Anzahl getroffener Spieler
     */
    public int puls(final ServerLevel s)
    {
        final Vec3 mitte = getBoundingBox().getCenter();
        s.sendParticles(ParticleTypes.SONIC_BOOM, mitte.x, mitte.y, mitte.z, 1, 0, 0, 0, 0);
        for (int i = 0; i < 48; i++)
        {
            final double w = i * Math.PI * 2 / 48;
            s.sendParticles(ParticleTypes.REVERSE_PORTAL, mitte.x + Math.cos(w) * PULS_RADIUS, mitte.y, mitte.z + Math.sin(w) * PULS_RADIUS,
                    2, 0.2, 0.2, 0.2, 0);
        }
        s.playSound(null, blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 2f, 0.5f);
        final float schaden = (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * PULS_ANTEIL;
        int n = 0;
        for (final Player p : s.getEntitiesOfClass(Player.class, getBoundingBox().inflate(PULS_RADIUS),
                p -> !p.isSpectator() && !p.isCreative() && p.distanceToSqr(mitte) <= PULS_RADIUS * PULS_RADIUS && !Ziele.bewohnt(p)
                        && !fantasyserver.fremde.koenig.Koenig.verschont(this, p)))
        {
            p.hurt(damageSources().indirectMagic(this, this), schaden);
            final Vec3 zug = mitte.subtract(p.position()).normalize().scale(0.9);
            p.push(zug.x, zug.y * 0.5, zug.z);
            p.hurtMarked = true;
            n++;
        }
        return n;
    }

    // ---------------------------------------------------------------- Sog

    private static boolean beute(final Entity e)
    {
        return e instanceof ItemEntity || e instanceof AbstractArrow;
    }

    /** Zieht Pfeile und Gegenstaende an und laesst sie kreisen. */
    public void sog(final ServerLevel s)
    {
        final Vec3 mitte = getBoundingBox().getCenter();
        if (beute.size() < MAX_BEUTE)
        {
            for (final Entity e : s.getEntities(this, getBoundingBox().inflate(SOG), Dunkelgestirn::beute))
            {
                if (beute.size() >= MAX_BEUTE)
                {
                    break;
                }
                if (!e.getPersistentData().contains(GEHALTEN) && e.distanceToSqr(mitte) <= SOG * SOG)
                {
                    fange(e, s.getGameTime());
                }
            }
        }
        final List<UUID> weg = new ArrayList<>();
        for (int i = 0; i < beute.size(); i++)
        {
            final Entity e = s.getEntity(beute.get(i));
            if (e == null || e.isRemoved())
            {
                // Aufgesammelt oder mit einem anderen verschmolzen: Der Platz wird frei
                if (e != null || tickCount > LADEZEIT)
                {
                    weg.add(beute.get(i));
                }
                continue;
            }
            if (s.getGameTime() - e.getPersistentData().getLong(GEHALTEN) >= HALTEN_TICKS)
            {
                loslassen(e);
                // Die Marke bleibt: Sonst finge es ihn im naechsten Tick wieder ein, und er fiele nie
                e.getPersistentData().putLong(GEHALTEN, s.getGameTime());
                weg.add(beute.get(i));
                continue;
            }
            e.setDeltaMovement(Vec3.ZERO);
            final Vec3 ort = e.position();
            final double d = ort.distanceTo(mitte);
            if (d > UMLAUF + 0.3)
            {
                final Vec3 neu = ort.add(mitte.subtract(ort).scale(SOG_TEMPO / d));
                e.setPos(neu.x, neu.y, neu.z);
            }
            else
            {
                final double w = s.getGameTime() * 0.05 + i * Math.PI * 2 / Math.max(1, beute.size());
                e.setPos(mitte.x + Math.cos(w) * UMLAUF, mitte.y + Math.sin(w * 2) * 0.4, mitte.z + Math.sin(w) * UMLAUF);
            }
        }
        beute.removeAll(weg);
    }

    private void fange(final Entity e, final long jetzt)
    {
        e.getPersistentData().putLong(GEHALTEN, jetzt);
        e.setNoGravity(true);
        if (e instanceof ItemEntity item)
        {
            item.setUnlimitedLifetime();
        }
        beute.add(e.getUUID());
    }

    private static void loslassen(final Entity e)
    {
        e.getPersistentData().remove(GEHALTEN);
        e.setNoGravity(false);
        if (e instanceof ItemEntity item)
        {
            item.setExtendedLifetime();
        }
    }

    /** Laesst alles fallen, was es haelt. */
    public void allesLoslassen()
    {
        if (level() instanceof ServerLevel s)
        {
            for (final UUID id : beute)
            {
                final Entity e = s.getEntity(id);
                if (e != null)
                {
                    loslassen(e);
                }
            }
        }
        beute.clear();
    }

    @Override
    public void die(final net.minecraft.world.damagesource.DamageSource quelle)
    {
        if (regeln.wehrtTodAb())
        {
            return;
        }
        super.die(quelle);
        if (!level().isClientSide())
        {
            allesLoslassen();
            leiste.setVisible(false);
        }
    }

    @Override
    public void remove(final RemovalReason grund)
    {
        if (grund.shouldDestroy())
        {
            allesLoslassen();
        }
        super.remove(grund);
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
        final ListTag l = new ListTag();
        beute.forEach(id -> l.add(NbtUtils.createUUID(id)));
        tag.put("Beute", l);
        tag.putInt("Hoehe", hoehe);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        beute.clear();
        tag.getList("Beute", Tag.TAG_INT_ARRAY).forEach(t -> beute.add(NbtUtils.loadUUID(t)));
        if (tag.contains("Hoehe"))
        {
            hoehe = tag.getInt("Hoehe");
        }
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar c)
    {
        c.add(Animationen.fliegenLaufen(this));
        c.add(Animationen.ausloeser(this, "puls", PULS));
    }

    /** Schwebt hoch ueber dem Boden, ueber dem Ziel oder langsam treibend. */
    private final class SchwebenGoal extends Goal
    {
        /**
         * Nicht darunter: Minecraft setzt jede Geschwindigkeit unter 0,003 je Tick auf null. Mit 0,6 beschleunigte es genau so
         * wenig (0,25 x 0,6 x 0,02) und kam nie in Fahrt.
         */
        private static final double TEMPO = 1.0;

        private Vec3 wunsch;

        SchwebenGoal()
        {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse()
        {
            return true;
        }

        @Override
        public boolean requiresUpdateEveryTick()
        {
            return true;
        }

        @Override
        public void tick()
        {
            if (tickCount % 40 == 0)
            {
                waehleOrt();
            }
            // FlyingMoveControl fliegt je Auftrag nur einen Tick weit: jeden Tick erneuern, bis es dort ist
            if (wunsch != null && wunsch.distanceToSqr(position()) > 0.25)
            {
                getMoveControl().setWantedPosition(wunsch.x, wunsch.y, wunsch.z, TEMPO);
            }
        }

        private void waehleOrt()
        {
            final Entity ziel = getTarget();
            final double x = (ziel != null ? ziel.getX() : getX()) + (getRandom().nextDouble() - 0.5) * (ziel != null ? 8 : 16);
            final double z = (ziel != null ? ziel.getZ() : getZ()) + (getRandom().nextDouble() - 0.5) * (ziel != null ? 8 : 16);
            final BlockPos bp = BlockPos.containing(x, 0, z);
            // Zieht nie von aussen an einen bewohnten Ort, auch nicht einem Ziel hinterher (Ruhe fuer Bauende)
            if (!level().hasChunkAt(bp) || bewohnt(bp) && !bewohnt(blockPosition()))
            {
                return;
            }
            final double y = Math.min(HOEHE_GRENZE, level().getHeight(Heightmap.Types.MOTION_BLOCKING, bp.getX(), bp.getZ()) + hoehe);
            wunsch = new Vec3(x, y, z);
        }

        private boolean bewohnt(final BlockPos ort)
        {
            return level() instanceof ServerLevel s && Ruhe.bewohnt(Zivilisation.grad(s, ort));
        }
    }
}
