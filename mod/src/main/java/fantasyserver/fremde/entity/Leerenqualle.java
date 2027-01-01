package fantasyserver.fremde.entity;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.inhalt.FremdeSounds;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.util.ObfuscationReflectionHelper;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;

/**
 * Leerenqualle (Splitterland, friedlich, Leerentreiber): treibt zwischen den Inseln.
 * <ul>
 *     <li>Man kann auf ihr landen: kein Fallschaden, und sie wirft einen wieder hoch. Wer schleicht, bleibt liegen.</li>
 *     <li>Wer auf ihr steht, den traegt sie in seine Blickrichtung. Vor einer Insel steigt sie bis an die Kante und haelt dort.</li>
 * </ul>
 * Spieler bewegt jeder Client selbst, alles andere der Server. Darum laeuft {@link #tick} auf beiden Seiten.
 */
public class Leerenqualle extends SchwebeWesen
{
    public static final double TREIBEN = 0.035;
    public static final double TRAGEN = 0.13;
    public static final double STEIGEN = 0.07;
    /** Hoeher als so viele Bloecke wirft sie niemanden. */
    public static final double WURF_MAX = 7;
    /** Auf dem Server ist die Glocke so viel flacher: Sonst haenge ein Spieler, der sie etwas tiefer sieht, fuer ihn in ihr fest. */
    private static final double FLACHER = 0.35;
    /** So weit bleibt sie ueber dem Ende der Welt. */
    private static final int UNTEN = 24;
    private static final RawAnimation FEDERT = RawAnimation.begin().thenPlay("misc.federn");
    private static java.lang.reflect.Field flugzaehler;

    private final Map<LivingEntity, Double> wuerfe = new HashMap<>();
    private float kurs;
    private double hoehe = Double.NaN;
    private int flieht;

    public Leerenqualle(final EntityType<? extends Leerenqualle> type, final Level level)
    {
        super(type, level);
        xpReward = 3;
        kurs = random.nextFloat() * 360;
        // Kein anderes Verhalten greift ihr ins Steuer, sie treibt nur
        moveControl = new net.minecraft.world.entity.ai.control.MoveControl(this)
        {
            @Override
            public void tick()
            {
                mob.setZza(0);
                mob.setYya(0);
            }
        };
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 26).add(Attributes.MOVEMENT_SPEED, 0.2).add(Attributes.FLYING_SPEED, 0.2)
                .add(Attributes.FOLLOW_RANGE, 16).add(Attributes.KNOCKBACK_RESISTANCE, 0.8);
    }

    /** Sie sucht keine Wege und wehrt sich nicht, sie treibt nur. */
    @Override
    protected void registerGoals()
    {
    }

    // ---------------------------------------------------------------- Landeplatz

    @Override
    public boolean canBeCollidedWith()
    {
        return isAlive();
    }

    @Override
    public boolean isPushable()
    {
        return false;
    }

    /** Sie schiebt niemanden von sich herunter. */
    @Override
    protected void pushEntities()
    {
    }

    @Override
    protected AABB makeBoundingBox()
    {
        final AABB b = super.makeBoundingBox();
        return level() == null || level().isClientSide() ? b : b.setMaxY(b.maxY - FLACHER * getScale());
    }

    /** Die Faeden haengen weit unter ihr. */
    @Override
    public AABB getBoundingBoxForCulling()
    {
        return super.getBoundingBoxForCulling().expandTowards(0, -2.5, 0);
    }

    /** Oberseite, wie man sie sieht. */
    public double oben()
    {
        return getY() + getBbHeight();
    }

    /** Steht es auf ihr, oder ist es gerade ein wenig in sie eingesunken? */
    public boolean traegt(final Entity e)
    {
        final AABB ich = getBoundingBox();
        final AABB es = e.getBoundingBox();
        return e != this && e.isAlive() && !e.isPassenger() && !(e instanceof Leerenqualle) && es.maxX > ich.minX && es.minX < ich.maxX && es.maxZ > ich.minZ && es.minZ < ich.maxZ
                && e.getY() > ich.maxY - 0.4 && e.getY() < oben() + 0.25;
    }

    /** Alle, die gerade auf ihr stehen. Ob ein Spieler steht, weiss der Server nicht immer, darum zaehlt bei ihnen nur der Ort. */
    public List<LivingEntity> lasten()
    {
        return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0, 1, 0), e -> !e.isSpectator() && traegt(e)
                && (e instanceof Player p ? !p.getAbilities().flying : e.onGround() || e.getDeltaMovement().y <= 0.05 && e.getY() < getBoundingBox().maxY));
    }

    /** Faengt den Sturz ab. Laeuft auf beiden Seiten. */
    public static void onSturz(final LivingFallEvent event)
    {
        final LivingEntity e = event.getEntity();
        if (e instanceof Leerenqualle)
        {
            return;
        }
        final List<Leerenqualle> da = e.level().getEntitiesOfClass(Leerenqualle.class, e.getBoundingBox().inflate(0.4, 1, 0.4), q -> q.isAlive() && e.getY() > q.getY());
        if (!da.isEmpty())
        {
            event.setCanceled(true);
            da.getFirst().gelandet(e, event.getDistance());
        }
    }

    /** Jemand faellt auf sie. */
    private void gelandet(final LivingEntity e, final float tief)
    {
        if (tief < 0.8f)
        {
            return;
        }
        if (!level().isClientSide())
        {
            triggerAnim("ausloeser", "federn");
            playSound(FremdeSounds.stimme(this, "federn"), 1f, Mth.clamp(1.3f - tief * 0.04f, 0.6f, 1.3f));
        }
        if (!e.isSuppressingBounce() && (e instanceof Player p ? p.isLocalPlayer() : !level().isClientSide()))
        {
            wuerfe.put(e, wurf(tief));
        }
    }

    /** Anfangsgeschwindigkeit nach einem Sturz aus dieser Hoehe: etwas hoeher als 85 Prozent davon, hoechstens {@link #WURF_MAX} Bloecke. */
    public static double wurf(final double tief)
    {
        final double hoch = Math.min(WURF_MAX, tief * 0.85 + 0.8);
        return 0.42 * Math.sqrt(hoch / 1.25) * (1 + hoch * 0.012);
    }

    @Override
    public void tick()
    {
        super.tick();
        if (!wuerfe.isEmpty())
        {
            wuerfe.forEach((e, v) -> {
                e.setDeltaMovement(e.getDeltaMovement().multiply(1, 0, 1).add(0, v, 0));
                e.hasImpulse = true;
                e.setOnGround(false);
            });
            wuerfe.clear();
            return;
        }
        final Vec3 weg = position().subtract(xo, yo, zo);
        for (final LivingEntity e : lasten())
        {
            if (e instanceof ServerPlayer s)
            {
                schwebtNicht(s);
            }
            else if (e instanceof Player p ? p.isLocalPlayer() : !level().isClientSide())
            {
                nimmMit(e, weg);
            }
        }
    }

    private void nimmMit(final LivingEntity e, final Vec3 weg)
    {
        final double oben = getBoundingBox().maxY;
        // Wer gerade abspringt oder noch faellt, faehrt nicht mit
        if (e.getDeltaMovement().y > 0.05 || !e.onGround() && e.getY() > oben)
        {
            return;
        }
        if (weg.lengthSqr() > 1.0E-7 && weg.lengthSqr() < 1)
        {
            e.move(MoverType.SHULKER, weg);
        }
        if (e.getY() < oben)
        {
            // Sie ist ihm entgegengestiegen. Ohne das fiele er durch sie hindurch
            final float tief = e.fallDistance;
            e.setPos(e.getX(), oben, e.getZ());
            e.setDeltaMovement(e.getDeltaMovement().multiply(1, 0, 1));
            e.resetFallDistance();
            gelandet(e, tief);
        }
        e.setOnGround(true);
    }

    /** Unter ihm ist kein Block. Ohne das wuerfe ein Server mit allow-flight=false ihn nach vier Sekunden hinaus. */
    private static void schwebtNicht(final ServerPlayer p)
    {
        try
        {
            if (flugzaehler == null)
            {
                flugzaehler = ObfuscationReflectionHelper.findField(ServerGamePacketListenerImpl.class, "aboveGroundTickCount");
            }
            flugzaehler.setInt(p.connection, 0);
        }
        catch (final ReflectiveOperationException | RuntimeException e)
        {
            Fremde.LOGGER.debug("Flugzaehler nicht erreichbar", e);
        }
    }

    // ---------------------------------------------------------------- Treiben

    @Override
    public boolean hurt(final net.minecraft.world.damagesource.DamageSource quelle, final float menge)
    {
        final boolean ok = super.hurt(quelle, menge);
        if (ok && quelle.getSourcePosition() != null)
        {
            final Vec3 v = position().subtract(quelle.getSourcePosition());
            kurs = (float) (Mth.atan2(v.z, v.x) * Mth.RAD_TO_DEG) - 90f;
            flieht = 100;
        }
        return ok;
    }

    public void setzeKurs(final float grad)
    {
        kurs = grad;
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        final ServerLevel sl = (ServerLevel) level();
        flieht = Math.max(0, flieht - 1);
        if (Double.isNaN(hoehe))
        {
            hoehe = getY();
        }
        final Player lenker = lasten().stream().filter(Player.class::isInstance).map(Player.class::cast).findFirst().orElse(null);
        double tempo = lenker != null ? TRAGEN : flieht > 0 ? TRAGEN * 0.8 : TREIBEN;
        if (lenker != null)
        {
            kurs = Mth.approachDegrees(kurs, lenker.getYRot(), 3);
            hoehe = getY() + (lenker.getXRot() < -35 ? 1 : 0);
        }
        else if (tickCount % 40 == 0)
        {
            kurs += (random.nextFloat() - 0.5f) * 30;
        }
        final Vec3 vorn = Vec3.directionFromRotation(0, kurs);
        final double land = landVoraus(sl, vorn);
        if (!Double.isNaN(land))
        {
            if (lenker != null)
            {
                // Bis an die Kante steigen, dann heran
                if (oben() < land - 0.2)
                {
                    hoehe = land - getBbHeight();
                    tempo = 0;
                }
            }
            else
            {
                kurs += 5;
                tempo *= 0.5;
                if (ueberLand(sl))
                {
                    hoehe = Math.max(hoehe, land + 3);
                }
            }
        }
        hoehe = Mth.clamp(hoehe, sl.getMinBuildHeight() + UNTEN, sl.getMaxBuildHeight() - 20);
        final double steigt = Mth.clamp((hoehe - getY()) * 0.1, -STEIGEN, STEIGEN);
        final Vec3 soll = vorn.multiply(1, 0, 1).normalize().scale(tempo).add(0, steigt, 0);
        // travel bremst danach auf 0,91
        setDeltaMovement(getDeltaMovement().lerp(soll, 0.25));
        final float w = Mth.approachDegrees(getYRot(), kurs, 2);
        setYRot(w);
        yBodyRot = w;
        yHeadRot = w;
    }

    private boolean ueberLand(final ServerLevel sl)
    {
        return sl.getHeight(Heightmap.Types.MOTION_BLOCKING, getBlockX(), getBlockZ()) > sl.getMinBuildHeight();
    }

    /** Oberkante der Insel dicht voraus, oder NaN, wenn da nur Leere ist oder sie laengst darueber schwebt. */
    private double landVoraus(final ServerLevel sl, final Vec3 vorn)
    {
        for (double weit = 1; weit <= 3; weit++)
        {
            final Vec3 p = position().add(vorn.scale(getBbWidth() / 2 + weit));
            final int oben = sl.hasChunkAt((int) Math.floor(p.x), (int) Math.floor(p.z)) ? sl.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(p.x), (int) Math.floor(p.z))
                    : sl.getMinBuildHeight();
            if (oben > sl.getMinBuildHeight() && oben > getY() - 1)
            {
                return oben;
            }
        }
        return Double.NaN;
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putFloat("Kurs", kurs);
        if (!Double.isNaN(hoehe))
        {
            tag.putDouble("Hoehe", hoehe);
        }
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        kurs = tag.getFloat("Kurs");
        hoehe = tag.contains("Hoehe") ? tag.getDouble("Hoehe") : Double.NaN;
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        super.registerControllers(controllers);
        controllers.add(Animationen.ausloeser(this, "federn", FEDERT));
    }
}
