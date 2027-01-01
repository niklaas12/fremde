package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

/**
 * Leerenrochen (Tiefe Leere, friedlich, Leerentreiber): von oben Endstein, von unten Sternenhimmel.
 * <ul>
 *     <li>Er taucht unter den Inseln hindurch. Darunter legt er sich manchmal auf den Ruecken und weidet die Unterseite ab.</li>
 *     <li>Wer mit Elytren gleitet, den begleitet er eine Weile wie ein Delfin ein Schiff. In seinem {@link #sog Sog} verliert man keine Hoehe.</li>
 * </ul>
 * Spieler bewegt jeder Client selbst. Darum laeuft {@link #tick} auf beiden Seiten.
 */
public class Leerenrochen extends NeutralesWesen
{
    public static final double TEMPO = 0.2;
    public static final double TEMPO_FLUG = 1.7;
    /** So lange zieht er jemanden mit, danach ruht er. */
    public static final int BEGLEITEN = 600;
    public static final int PAUSE = 1200;
    public static final double SUCHE = 40;
    public static final double SOG_WEIT = 16;
    public static final double SOG_TEMPO = 1.15;
    /** Gleicht aus, was ein Gleitender sonst sinkt. */
    private static final double SOG_HUB = 0.28;
    /** Mit so viel Abstand taucht er unter einer Insel durch. */
    private static final double TIEFER = 3;
    private static final int UNTEN = 16;
    private static final RawAnimation WEIDEN = RawAnimation.begin().thenLoop("misc.weiden");
    private static final EntityDataAccessor<Boolean> BEGLEITET = SynchedEntityData.defineId(Leerenrochen.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> WEIDET = SynchedEntityData.defineId(Leerenrochen.class, EntityDataSerializers.BOOLEAN);

    private double hoehe = Double.NaN;
    private float kurs;
    private double insel = Double.NaN;
    private int flieger = -1;
    private int begleitet;
    private int pause;
    private int flieht;
    private int weidet;

    public Leerenrochen(final EntityType<? extends Leerenrochen> type, final Level level)
    {
        super(type, level);
        setNoGravity(true);
        // Allgemeine Ziele (Heimkehr, Scheu) sollen ihn nicht steuern: Er lenkt selbst
        moveControl = new net.minecraft.world.entity.ai.control.MoveControl(this)
        {
            @Override
            public void tick()
            {
            }
        };
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 30).add(Attributes.MOVEMENT_SPEED, 0.2).add(Attributes.FLYING_SPEED, 0.2)
                .add(Attributes.FOLLOW_RANGE, 40).add(Attributes.KNOCKBACK_RESISTANCE, 0.6);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(BEGLEITET, false);
        builder.define(WEIDET, false);
    }

    @Override
    protected void registerGoals()
    {
    }

    public boolean begleitet()
    {
        return entityData.get(BEGLEITET);
    }

    public boolean weidet()
    {
        return entityData.get(WEIDET);
    }

    // ---------------------------------------------------------------- Sog

    /** So zieht er jemanden mit: Der Flug richtet sich nach dem Blick, steiler als leicht bergauf geht es nicht. Wer hinabsticht, faellt heraus. */
    public static Vec3 sog(final Vec3 v, final Vec3 blick)
    {
        if (blick.y < -0.5 || v.lengthSqr() > 1.6 * 1.6)
        {
            return v;
        }
        final double y = Math.min(0.12, blick.y);
        final Vec3 flach = blick.multiply(1, 0, 1);
        if (flach.lengthSqr() < 1.0E-4)
        {
            return v;
        }
        final Vec3 hin = flach.normalize().scale(Math.sqrt(1 - y * y) * SOG_TEMPO).add(0, y * SOG_TEMPO + SOG_HUB, 0);
        return v.lerp(hin, 0.07);
    }

    @Override
    public void tick()
    {
        super.tick();
        if (!begleitet())
        {
            return;
        }
        for (final Player p : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(SOG_WEIT), Player::isFallFlying))
        {
            if (p.isLocalPlayer() || !level().isClientSide() && !(p instanceof ServerPlayer))
            {
                p.setDeltaMovement(sog(p.getDeltaMovement(), p.getLookAngle()));
            }
        }
    }

    // ---------------------------------------------------------------- Flug

    /** Unterseite der Insel ueber oder unter dieser Stelle, oder NaN, wenn dort keine schwebt. */
    public static double unterseite(final Level level, final int x, final int z)
    {
        if (!level.hasChunkAt(x, z))
        {
            return Double.NaN;
        }
        final int oben = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
        final int unten = level.getMinBuildHeight();
        final BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(x, unten, z);
        for (int y = unten; y < oben; y++)
        {
            if (!level.getBlockState(p.setY(y)).isAir())
            {
                // Was bis ganz nach unten reicht, schwebt nicht
                return y < unten + 3 ? Double.NaN : y;
            }
        }
        return Double.NaN;
    }

    private double inselVoraus()
    {
        double tiefste = Double.NaN;
        final Vec3 vorn = Vec3.directionFromRotation(0, kurs);
        for (int i = 0; i <= 4; i++)
        {
            final double u = unterseite(level(), Mth.floor(getX() + vorn.x * i * 4), Mth.floor(getZ() + vorn.z * i * 4));
            if (!Double.isNaN(u) && !(u > tiefste))
            {
                tiefste = u;
            }
        }
        return tiefste;
    }

    private Player sucheFlieger(final ServerLevel sl)
    {
        final Player p = sl.getNearestPlayer(getX(), getY(), getZ(), SUCHE, e -> e instanceof Player q && q.isFallFlying() && !q.isSpectator());
        return p;
    }

    /** Er gesellt sich zu jemandem, der gleitet. */
    public void begleite(final Player p)
    {
        flieger = p.getId();
        begleitet = BEGLEITEN;
        weidet = 0;
        entityData.set(WEIDET, false);
        entityData.set(BEGLEITET, true);
        playSound(FremdeSounds.stimme(this, "gruss"), 1.5f, 1f);
    }

    private void lassAb()
    {
        flieger = -1;
        begleitet = 0;
        pause = PAUSE;
        entityData.set(BEGLEITET, false);
        kurs = getYRot();
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        final ServerLevel sl = (ServerLevel) level();
        if (Double.isNaN(hoehe))
        {
            hoehe = getY();
            kurs = getYRot();
        }
        pause = Math.max(0, pause - 1);
        flieht = Math.max(0, flieht - 1);
        if (begleitet > 0)
        {
            fliegeVoraus(sl);
            return;
        }
        if (pause == 0 && flieht == 0 && (tickCount + getId()) % 10 == 0)
        {
            final Player p = sucheFlieger(sl);
            if (p != null)
            {
                begleite(p);
                return;
            }
        }
        if ((tickCount + getId()) % 10 == 0)
        {
            insel = inselVoraus();
        }
        if (tickCount % 40 == 0)
        {
            kurs += (random.nextFloat() - 0.5f) * 30;
        }
        if (horizontalCollision)
        {
            kurs += 8;
        }
        final boolean darunter = !Double.isNaN(insel);
        double soll = darunter ? Math.min(hoehe, insel - TIEFER) : hoehe;
        double tempo = flieht > 0 ? TEMPO * 2.5 : TEMPO;
        weide(sl, darunter);
        if (weidet > 0)
        {
            soll = insel - 1.1;
            tempo = TEMPO * 0.25;
        }
        else if (flieht > 0)
        {
            soll -= 14;
        }
        if (darunter && getY() > insel - 1)
        {
            // Erst hinunter, dann vor: sonst stiesse er mit der Kante zusammen
            tempo *= 0.2;
        }
        soll = Math.max(sl.getMinBuildHeight() + UNTEN, soll);
        final Vec3 vorn = Vec3.directionFromRotation(0, kurs).scale(tempo).add(0, Mth.clamp((soll - getY()) * 0.08, -0.3, 0.2), 0);
        setDeltaMovement(getDeltaMovement().lerp(vorn, 0.15));
        drehe(kurs, 3);
    }

    private void weide(final ServerLevel sl, final boolean darunter)
    {
        if (weidet > 0)
        {
            weidet = darunter && flieht == 0 ? weidet - 1 : 0;
            entityData.set(WEIDET, weidet > 0);
            if (weidet % 12 == 0 && weidet > 0)
            {
                sl.sendParticles(new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.END_STONE.defaultBlockState()), getX(), getY() + 1, getZ(), 5, 0.8, 0.1, 0.8, 0);
            }
            return;
        }
        if (darunter && flieht == 0 && random.nextInt(300) == 0 && !Double.isNaN(unterseite(sl, getBlockX(), getBlockZ())))
        {
            weidet = 160 + random.nextInt(160);
            entityData.set(WEIDET, true);
        }
    }

    private void fliegeVoraus(final ServerLevel sl)
    {
        begleitet--;
        if (!(sl.getEntity(flieger) instanceof Player p) || !p.isFallFlying() || begleitet == 0 || distanceToSqr(p) > 80 * 80)
        {
            lassAb();
            return;
        }
        final Vec3 blick = p.getLookAngle();
        final Vec3 hin = p.position().add(blick.x * 9, blick.y * 9 - 0.6, blick.z * 9).subtract(position());
        final double weit = hin.length();
        final Vec3 soll = weit < 0.5 ? Vec3.ZERO : hin.scale(Mth.clamp(weit * 0.25, 0.2, TEMPO_FLUG) / weit);
        setDeltaMovement(getDeltaMovement().lerp(soll, 0.3));
        drehe((float) (Mth.atan2(blick.z, blick.x) * Mth.RAD_TO_DEG) - 90f, 12);
    }

    private void drehe(final float ziel, final float schritt)
    {
        final float w = Mth.approachDegrees(getYRot(), ziel, schritt);
        setYRot(w);
        yBodyRot = w;
        yHeadRot = w;
    }

    public void setzeKurs(final float grad)
    {
        kurs = grad;
    }

    @Override
    public void travel(final Vec3 eingabe)
    {
        if (isControlledByLocalInstance())
        {
            move(MoverType.SELF, getDeltaMovement());
        }
        calculateEntityAnimation(false);
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean ok = super.hurt(quelle, menge);
        if (ok && !level().isClientSide() && quelle.getSourcePosition() != null)
        {
            final Vec3 v = position().subtract(quelle.getSourcePosition());
            if (begleitet > 0)
            {
                lassAb();
            }
            kurs = (float) (Mth.atan2(v.z, v.x) * Mth.RAD_TO_DEG) - 90f;
            flieht = 200;
        }
        return ok;
    }

    @Override
    public boolean causeFallDamage(final float distanz, final float faktor, final DamageSource quelle)
    {
        return false;
    }

    @Override
    protected void checkFallDamage(final double y, final boolean amBoden, final BlockState zustand, final BlockPos pos)
    {
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putFloat("Kurs", kurs);
        tag.putInt("Pause", pause);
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
        pause = tag.getInt("Pause");
        hoehe = tag.contains("Hoehe") ? tag.getDouble("Hoehe") : Double.NaN;
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new Bewegung<>(this, 10, state -> state.setAndContinue(weidet() ? WEIDEN : begleitet() ? DefaultAnimations.RUN : DefaultAnimations.FLY)));
    }
}
