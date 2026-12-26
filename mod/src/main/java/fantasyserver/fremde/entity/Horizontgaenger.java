package fantasyserver.fremde.entity;

import fantasyserver.fremde.bestiarium.Art;
import fantasyserver.fremde.bestiarium.Bestiarium;
import fantasyserver.fremde.inhalt.Entrueckung;
import fantasyserver.fremde.selten.Selten;
import fantasyserver.fremde.spawn.Einbruch;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Horizontgaenger (Jenseitiger, nie feindlich, Himmelsfremde), docs/fremde/08-aberrationen-und-jenseitige.md, Abschnitt 5.2.
 * <ul>
 *     <li>Steht {@link #NAH} bis {@link #FERN} Bloecke vom naechsten Spieler entfernt, nur in der Daemmerung. Kommt man naeher,
 *     weicht er im gleichen Tempo zurueck. Er ist nicht zu verletzen.</li>
 *     <li>Wer ihn {@link #BLICK_TICKS} Ticks lang ansieht, bekommt eine Minute Entrueckung II.</li>
 *     <li>Ins Bestiarium kommt er nur durch das Fernrohr ({@link #durchsFernrohr}).</li>
 * </ul>
 */
public class Horizontgaenger extends NeutralesWesen implements Jenseitiges
{
    public static final double NAH = 70;
    public static final double FERN = 100;
    /** Unter diesem Abstand weicht er zurueck. */
    public static final double HALTE = 75;
    public static final double TEMPO_MAX = 0.6;
    public static final double SICHT = 128;
    public static final int BLICK_TICKS = 40;
    public static final int ENTRUECKUNG_TICKS = 1200;
    private final Map<UUID, Integer> blicke = new HashMap<>();
    private final Set<UUID> gesichtet = new HashSet<>();
    private boolean platziert;
    private boolean daemmerwesen;

    public Horizontgaenger(final EntityType<? extends Horizontgaenger> type, final Level level)
    {
        super(type, level);
        setNoGravity(true);
        noPhysics = true;
        xpReward = 0;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return net.minecraft.world.entity.PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 200)
                .add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.ATTACK_DAMAGE, 0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1)
                .add(Attributes.FOLLOW_RANGE, SICHT);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, (float) SICHT, 1f));
    }

    @Override
    public SpawnGroupData finalizeSpawn(final ServerLevelAccessor level, final DifficultyInstance schwierigkeit, final MobSpawnType grund,
                                        final SpawnGroupData daten)
    {
        daemmerwesen = grund == MobSpawnType.EVENT;
        return super.finalizeSpawn(level, schwierigkeit, grund, daten);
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

    /** Das Bestiarium findet ihn nicht von selbst, nur durchs Fernrohr. */
    @Override
    public boolean getarnt()
    {
        return true;
    }

    @Override
    public boolean isInvulnerableTo(final DamageSource quelle)
    {
        return !quelle.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }

    @Override
    public boolean isPushable()
    {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(final double abstandQuadrat)
    {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(final double abstandQuadrat)
    {
        return abstandQuadrat < 200 * 200;
    }

    /** Gilt als schon aufgestellt: bleibt, wo er ist (Tests, Befehl an Ort und Stelle). */
    public void festhalten()
    {
        platziert = true;
    }

    private Player naechster()
    {
        return level().getNearestPlayer(getX(), getY(), getZ(), FERN + 60, p -> !p.isSpectator());
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (!(level() instanceof ServerLevel s))
        {
            return;
        }
        setDeltaMovement(Vec3.ZERO);
        if (!platziert)
        {
            platziert = true;
            if (!stelleAuf(s))
            {
                discard();
                return;
            }
        }
        if (daemmerwesen && !Selten.zeitPasst("daemmerung", s.getDayTime()))
        {
            discard();
            return;
        }
        final Player p = naechster();
        if (p == null)
        {
            return;
        }
        weiche(p.position());
        for (final ServerPlayer sp : s.getPlayers(x -> !x.isSpectator() && x.distanceToSqr(this) < SICHT * SICHT))
        {
            if (siehtHin(sp))
            {
                angesehen(sp, 1);
                if (sp.isScoping())
                {
                    durchsFernrohr(sp);
                }
            }
            else
            {
                blicke.remove(sp.getUUID());
            }
        }
    }

    /** Stellt sich {@link #NAH} bis {@link #FERN} Bloecke vom naechsten Spieler auf. @return ob ein Platz gefunden wurde */
    private boolean stelleAuf(final ServerLevel s)
    {
        final Player p = naechster();
        if (p == null)
        {
            return true;
        }
        for (int i = 0; i < 12; i++)
        {
            final double winkel = getRandom().nextDouble() * Math.PI * 2;
            final double weit = NAH + getRandom().nextDouble() * (FERN - NAH);
            final int x = (int) Math.floor(p.getX() + Math.cos(winkel) * weit);
            final int z = (int) Math.floor(p.getZ() + Math.sin(winkel) * weit);
            if (!s.hasChunkAt(new BlockPos(x, 0, z)))
            {
                continue;
            }
            final int y = s.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (!s.getFluidState(new BlockPos(x, y - 1, z)).isEmpty())
            {
                continue;
            }
            // Der Einbruch prueft nur seinen Spawnort, er stellt sich aber bis zu 100 Bloecke weiter weg auf
            if (Einbruch.bewohntNahe(s, new BlockPos(x, y, z), Einbruch.ABSTAND_BEWOHNT))
            {
                continue;
            }
            moveTo(x + 0.5, y, z + 0.5, getYRot(), 0);
            return true;
        }
        return false;
    }

    /**
     * Neuer Standort, wenn ein Spieler bei {@code spieler} steht: Unter {@link #HALTE} Bloecken weicht er zurueck, hoechstens
     * {@link #TEMPO_MAX} Bloecke je Tick. Nur waagrecht, die Hoehe kommt vom Boden.
     */
    public static Vec3 fluchtPunkt(final Vec3 selbst, final Vec3 spieler)
    {
        final Vec3 weg = new Vec3(selbst.x - spieler.x, 0, selbst.z - spieler.z);
        final double d = weg.length();
        if (d >= HALTE)
        {
            return selbst;
        }
        final Vec3 richtung = d < 1.0E-3 ? new Vec3(1, 0, 0) : weg.scale(1 / d);
        return selbst.add(richtung.scale(Math.min(TEMPO_MAX, HALTE - d)));
    }

    private void weiche(final Vec3 spieler)
    {
        final Vec3 ziel = fluchtPunkt(position(), spieler);
        if (ziel == position())
        {
            return;
        }
        final BlockPos bp = BlockPos.containing(ziel);
        if (!level().hasChunkAt(bp))
        {
            return;
        }
        final int y = level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bp.getX(), bp.getZ());
        setPos(ziel.x, y, ziel.z);
    }

    /** Ob der Spieler gerade auf ihn blickt (auch auf grosse Entfernung). */
    public boolean siehtHin(final Player p)
    {
        final Vec3 auge = p.getEyePosition();
        final Vec3 ende = auge.add(p.getViewVector(1f).scale(SICHT));
        return getBoundingBox().inflate(1).clip(auge, ende).isPresent() && p.hasLineOfSight(this);
    }

    /**
     * Der Spieler sieht ihn {@code ticks} Ticks lang an. Nach {@link #BLICK_TICKS} bekommt er Entrueckung II.
     *
     * @return ob die Entrueckung jetzt kam
     */
    public boolean angesehen(final ServerPlayer p, final int ticks)
    {
        final int n = blicke.merge(p.getUUID(), ticks, Integer::sum);
        if (n < BLICK_TICKS)
        {
            return false;
        }
        blicke.remove(p.getUUID());
        Entrueckung.steigere(p, 2, ENTRUECKUNG_TICKS);
        return true;
    }

    /** Durchs Fernrohr gesehen: zaehlt im Bestiarium als Fund, einmal je Spieler und Horizontgaenger. @return ob gezaehlt */
    public boolean durchsFernrohr(final ServerPlayer p)
    {
        if (Bestiarium.kuenstlich(this) || !gesichtet.add(p.getUUID()))
        {
            return false;
        }
        final Art art = Art.von(this);
        if (art == null)
        {
            return false;
        }
        Bestiarium.gefunden(p, art);
        return true;
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Platziert", platziert);
        tag.putBoolean("Daemmerwesen", daemmerwesen);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        platziert = tag.getBoolean("Platziert");
        daemmerwesen = tag.getBoolean("Daemmerwesen");
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar c)
    {
        c.add(Animationen.laufen(this));
    }
}
