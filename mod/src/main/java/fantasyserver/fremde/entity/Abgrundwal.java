package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.spawn.Endboden;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

/**
 * Abgrundwal (Das Vergessen, friedlich, Leerentreiber): zieht tief unter den Inseln dahin. Sein Maul ist ein Kescher.
 * <ul>
 *     <li>Stuerzt in seiner Naehe jemand in die Leere, taucht er unter ihm auf, faengt ihn und bringt ihn auf die naechste Insel.</li>
 *     <li>Auf das Abgrundhorn hin kommt er an die Kante und traegt einen in Blickrichtung weiter.</li>
 * </ul>
 */
public class Abgrundwal extends NeutralesWesen
{
    public enum Zustand
    {
        TREIBT, FAENGT, TRAEGT, KOMMT, WARTET
    }

    public static final double TEMPO = 0.12;
    public static final double TRAGEN = 0.55;
    public static final double KOMMEN = 1.3;
    /** So weit weg (waagerecht) bemerkt er jemanden, der stuerzt. */
    public static final double BEMERKT = 96;
    /** Wer so tief ist und schon so weit gefallen, dem hilft nichts anderes mehr. */
    public static final double TIEF = 30;
    public static final float GEFALLEN = 8;
    public static final int RUHE = 200;
    public static final int WARTEN = 400;
    public static final int HOECHSTENS = 1200;
    public static final int INSEL_WEIT = 128;
    /** Alle so viele Ticks gibt er jemandem, den er gefangen hat, auch etwas mit. */
    public static final int GABE_PAUSE = 24000;
    private static final double SITZ = 1.85;
    private static final double VORN = 1.7;
    private static final String GABE = "fremde.walgabe";
    private static final RawAnimation OFFEN = RawAnimation.begin().thenLoop("misc.offen");
    private static final RawAnimation SEIHT = RawAnimation.begin().thenPlay("misc.seihen");
    private static final EntityDataAccessor<Integer> ZUSTAND = SynchedEntityData.defineId(Abgrundwal.class, EntityDataSerializers.INT);

    private double hoehe = Double.NaN;
    private float kurs;
    private int ruhe;
    private int flieht;
    private int zeit;
    private double abstand;
    private Player wen;
    private Vec3 ziel;
    private Vec3 treffpunkt;
    /** Wo der stand, der ihn gerufen hat. */
    private Vec3 einstieg;

    public Abgrundwal(final EntityType<? extends Abgrundwal> type, final Level level)
    {
        super(type, level);
        setNoGravity(true);
        noPhysics = true;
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
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 120).add(Attributes.MOVEMENT_SPEED, 0.2).add(Attributes.FLYING_SPEED, 0.2)
                .add(Attributes.FOLLOW_RANGE, 64).add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(ZUSTAND, 0);
    }

    @Override
    protected void registerGoals()
    {
    }

    public Zustand zustand()
    {
        return Zustand.values()[Mth.clamp(entityData.get(ZUSTAND), 0, Zustand.values().length - 1)];
    }

    private void werde(final Zustand z)
    {
        entityData.set(ZUSTAND, z.ordinal());
        zeit = 0;
        if (z == Zustand.TREIBT)
        {
            wen = null;
            ziel = null;
            treffpunkt = null;
            ruhe = RUHE;
            kurs = getYRot();
        }
    }

    public Vec3 ziel()
    {
        return ziel;
    }

    // ---------------------------------------------------------------- Fangen

    /** Faellt dieser Spieler in die Leere, ohne dass noch Boden unter ihm waere? */
    public static boolean stuerzt(final Player p)
    {
        return p.isAlive() && !p.isSpectator() && !p.onGround() && !p.isPassenger() && !p.isFallFlying() && !p.getAbilities().flying && p.fallDistance > GEFALLEN
                && p.getY() < p.level().getMinBuildHeight() + TIEF && p.level().getHeight(Heightmap.Types.MOTION_BLOCKING, p.getBlockX(), p.getBlockZ()) <= p.level().getMinBuildHeight();
    }

    /** Taucht unter ihm auf. */
    public void fange(final Player p)
    {
        wen = p;
        abstand = 10;
        werde(Zustand.FAENGT);
        stelleUnter(p);
        playSound(FremdeSounds.stimme(this, "gesang"), 3f, 1f);
    }

    private Vec3 vorn()
    {
        return Vec3.directionFromRotation(0, getYRot());
    }

    private void stelleUnter(final Player p)
    {
        final Vec3 v = vorn().scale(VORN);
        teleportTo(p.getX() - v.x, p.getY() - SITZ - abstand, p.getZ() - v.z);
        setDeltaMovement(Vec3.ZERO);
    }

    private void nimmAuf(final Player p)
    {
        p.resetFallDistance();
        if (p.startRiding(this, true))
        {
            playSound(FremdeSounds.stimme(this, "fang"), 1.5f, 1f);
            final Vec3 z = naechsteInsel((ServerLevel) level(), position(), null);
            werde(Zustand.TRAEGT);
            ziel = z != null ? z : Endboden.letzterBoden(p);
        }
        else
        {
            werde(Zustand.TREIBT);
        }
    }

    /**
     * Die naechste Stelle, an der man stehen kann, von dort in alle Richtungen gesucht, nur in geladenen Chunks.
     *
     * @param blick nur in diese Richtung (je 30 Grad daneben) und erst hinter einem Stueck Leere, oder {@code null}
     */
    public static Vec3 naechsteInsel(final ServerLevel sl, final Vec3 von, final Vec3 blick)
    {
        Vec3 beste = null;
        double bis = INSEL_WEIT;
        for (int i = 0; i < 64; i++)
        {
            final Vec3 hin = Vec3.directionFromRotation(0, i * 360f / 64);
            if (blick != null && hin.dot(blick.multiply(1, 0, 1).normalize()) < 0.86)
            {
                continue;
            }
            int leer = blick == null ? 4 : 0;
            for (double d = 2; d < bis; d += 2)
            {
                final int x = Mth.floor(von.x + hin.x * d);
                final int z = Mth.floor(von.z + hin.z * d);
                if (!sl.hasChunkAt(x, z))
                {
                    break;
                }
                final int oben = sl.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
                if (oben <= sl.getMinBuildHeight())
                {
                    leer++;
                }
                else if (leer >= 4)
                {
                    final BlockPos p = new BlockPos(x, oben, z);
                    if (Endboden.trittfest(sl, p))
                    {
                        beste = Vec3.atBottomCenterOf(p);
                        bis = d;
                        break;
                    }
                }
            }
        }
        return beste;
    }

    /** Traegt alle, die in seinem Maul sitzen, dorthin. */
    public void trage(final Vec3 wohin)
    {
        werde(Zustand.TRAEGT);
        ziel = wohin;
    }

    private void setzeAb(final ServerLevel sl)
    {
        final Vec3 wo = ziel;
        werde(Zustand.TREIBT);
        for (final Entity e : java.util.List.copyOf(getPassengers()))
        {
            e.stopRiding();
            if (wo != null)
            {
                e.teleportTo(wo.x, wo.y, wo.z);
            }
            e.resetFallDistance();
            if (e instanceof Player p)
            {
                gibMit(sl, p);
            }
        }
        playSound(FremdeSounds.stimme(this, "gesang"), 3f, 1.1f);
    }

    /** Beim ersten Mal, und dann hoechstens einmal am Tag, bleibt etwas Tran an einem haengen. */
    private void gibMit(final ServerLevel sl, final Player p)
    {
        final CompoundTag t = p.getPersistentData();
        if (t.contains(GABE) && sl.getGameTime() - t.getLong(GABE) < GABE_PAUSE)
        {
            return;
        }
        t.putLong(GABE, sl.getGameTime());
        final ItemStack tran = new ItemStack(FremdeItems.ABGRUNDTRAN.get());
        if (!p.getInventory().add(tran))
        {
            p.drop(tran, false);
        }
    }

    // ---------------------------------------------------------------- Horn

    /** Hat er Zeit und hoert er es? Dann kommt er zu dieser Kante. */
    public boolean komm(final Player p)
    {
        if (zustand() != Zustand.TREIBT || flieht > 0)
        {
            return false;
        }
        final Vec3 blick = Vec3.directionFromRotation(0, p.getYRot());
        werde(Zustand.KOMMT);
        wen = p;
        einstieg = p.position();
        treffpunkt = p.position().add(blick.scale(3.4)).add(0, -SITZ - 0.2, 0);
        kurs = p.getYRot();
        playSound(FremdeSounds.stimme(this, "gesang"), 4f, 0.9f);
        return true;
    }

    @Override
    protected InteractionResult mobInteract(final Player p, final InteractionHand hand)
    {
        if (zustand() != Zustand.WARTET || p.isSecondaryUseActive())
        {
            return super.mobInteract(p, hand);
        }
        if (!level().isClientSide())
        {
            steigEin(p);
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    /** Steigt ins Maul. Los geht es, sobald der sitzt, der ihn gerufen hat, oder nach drei Sekunden. */
    public void steigEin(final Player p)
    {
        if (p.startRiding(this))
        {
            zeit = p == wen ? WARTEN - 60 : Math.max(zeit, WARTEN - 100);
        }
    }

    @Override
    protected boolean canAddPassenger(final Entity wer)
    {
        return getPassengers().size() < 2;
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(final Entity wer, final EntityDimensions masse, final float groesse)
    {
        final int i = getPassengers().indexOf(wer);
        final double quer = getPassengers().size() < 2 ? 0 : i == 0 ? 0.7 : -0.7;
        return new Vec3(quer, SITZ, VORN).scale(groesse).yRot(-getYRot() * Mth.DEG_TO_RAD);
    }

    /** Sein Maul ist sein Koerper: Wer darin sitzt, sitzt trocken und still. */
    @Override
    public boolean shouldRiderSit()
    {
        return true;
    }

    // ---------------------------------------------------------------- Ablauf

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        final ServerLevel sl = (ServerLevel) level();
        if (Double.isNaN(hoehe))
        {
            hoehe = sl.getMinBuildHeight() + 6 + random.nextInt(12);
            kurs = getYRot();
        }
        zeit++;
        ruhe = Math.max(0, ruhe - 1);
        flieht = Math.max(0, flieht - 1);
        switch (zustand())
        {
            case FAENGT -> faengt();
            case TRAEGT -> traegt(sl);
            case KOMMT -> kommt();
            case WARTET -> wartet(sl);
            default -> treibt(sl);
        }
    }

    private void treibt(final ServerLevel sl)
    {
        if (isVehicle())
        {
            ejectPassengers();
        }
        if (ruhe == 0 && (tickCount + getId()) % 4 == 0)
        {
            for (final Player p : sl.players())
            {
                if (stuerzt(p) && p.position().subtract(position()).horizontalDistance() < BEMERKT)
                {
                    fange(p);
                    return;
                }
            }
        }
        if (tickCount % 60 == 0)
        {
            kurs += (random.nextFloat() - 0.5f) * 24;
        }
        if (flieht == 0 && random.nextInt(700) == 0)
        {
            triggerAnim("ausloeser", "seihen");
            sl.sendParticles(ParticleTypes.END_ROD, getX() + vorn().x * 4, getY() + 2, getZ() + vorn().z * 4, 30, 1.6, 1, 1.6, 0.01);
        }
        ziehe(kurs, flieht > 0 ? 0.6 : TEMPO, hoehe - (flieht > 0 ? 8 : 0), 0.35);
    }

    private void faengt()
    {
        if (wen == null || !wen.isAlive() || wen.isRemoved() || wen.level() != level() || wen.onGround() || wen.isFallFlying() || zeit > 60)
        {
            werde(Zustand.TREIBT);
            return;
        }
        abstand = Math.max(0, abstand - 1);
        stelleUnter(wen);
        if (abstand == 0 || wen.getY() < level().getMinBuildHeight() - 40)
        {
            nimmAuf(wen);
        }
    }

    private void traegt(final ServerLevel sl)
    {
        if (!isVehicle())
        {
            werde(Zustand.TREIBT);
            return;
        }
        getPassengers().forEach(Entity::resetFallDistance);
        if (ziel == null)
        {
            if (zeit % 20 == 0)
            {
                ziel = naechsteInsel(sl, position(), null);
            }
            ziehe(kurs, TRAGEN, 60, 0.5);
            return;
        }
        final Vec3 hin = ziel.subtract(position());
        final double weit = hin.horizontalDistance();
        final double hoch = ziel.y - SITZ + 0.4;
        if (weit < 4.5 && Math.abs(hoch - getY()) < 1.5 || zeit > HOECHSTENS)
        {
            setzeAb(sl);
            return;
        }
        // Erst hinauf, dann hinueber: unterwegs steht dann keine Insel im Weg
        final boolean oben = Math.abs(hoch - getY()) < 1.5;
        ziehe(weit < 1 ? getYRot() : (float) (Mth.atan2(hin.z, hin.x) * Mth.RAD_TO_DEG) - 90f, oben ? TRAGEN : 0.02, hoch, 0.6);
    }

    private void kommt()
    {
        if (wen == null || !wen.isAlive() || wen.level() != level() || treffpunkt == null || zeit > 400)
        {
            werde(Zustand.TREIBT);
            return;
        }
        final Vec3 hin = treffpunkt.subtract(position());
        if (hin.lengthSqr() < 0.6)
        {
            setPos(treffpunkt);
            setDeltaMovement(Vec3.ZERO);
            werde(Zustand.WARTET);
            return;
        }
        final double weit = hin.horizontalDistance();
        // Unter der Insel hindurch, erst vor der Kante steigt er auf
        final double tief = weit > 6 ? Math.min(treffpunkt.y, hoehe + 6) : treffpunkt.y;
        final Vec3 v = new Vec3(hin.x, 0, hin.z).normalize().scale(Math.min(KOMMEN, weit * 0.2)).add(0, Mth.clamp((tief - getY()) * 0.2, -0.8, 0.8), 0);
        setDeltaMovement(getDeltaMovement().lerp(v, 0.4));
        drehe(weit > 8 ? (float) (Mth.atan2(hin.z, hin.x) * Mth.RAD_TO_DEG) - 90f : kurs, 8);
    }

    private void wartet(final ServerLevel sl)
    {
        setDeltaMovement(getDeltaMovement().scale(0.6));
        drehe(kurs, 8);
        if (zeit < WARTEN)
        {
            return;
        }
        if (!isVehicle())
        {
            werde(Zustand.TREIBT);
            return;
        }
        final Vec3 z = naechsteInsel(sl, position(), Vec3.directionFromRotation(0, kurs));
        if (z != null)
        {
            trage(z);
        }
        else
        {
            // Dort draussen ist nichts: Er setzt sie wieder ab, wo sie herkamen
            getPassengers().forEach(e -> {
                if (e instanceof Player p)
                {
                    p.displayClientMessage(net.minecraft.network.chat.Component.translatable("item.fremde.abgrundhorn.keine"), true);
                }
            });
            ziel = wen == null ? null : einstieg;
            setzeAb(sl);
        }
    }

    private void ziehe(final float wohin, final double tempo, final double y, final double steigen)
    {
        final Vec3 v = Vec3.directionFromRotation(0, wohin).scale(tempo).add(0, Mth.clamp((y - getY()) * 0.15, -steigen, steigen), 0);
        setDeltaMovement(getDeltaMovement().lerp(v, 0.15));
        drehe(wohin, zustand() == Zustand.TRAEGT ? 5 : 1.5f);
    }

    private void drehe(final float wohin, final float schritt)
    {
        final float w = Mth.approachDegrees(getYRot(), wohin, schritt);
        setYRot(w);
        yBodyRot = w;
        yHeadRot = w;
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

    /** Wer darin sitzt, lenkt ihn nicht. */
    @Override
    public LivingEntity getControllingPassenger()
    {
        return null;
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean ok = super.hurt(quelle, menge);
        if (ok && !level().isClientSide() && quelle.getSourcePosition() != null && !isVehicle())
        {
            werde(Zustand.TREIBT);
            final Vec3 v = position().subtract(quelle.getSourcePosition());
            kurs = (float) (Mth.atan2(v.z, v.x) * Mth.RAD_TO_DEG) - 90f;
            flieht = 200;
        }
        return ok;
    }

    @Override
    public boolean isPushable()
    {
        return false;
    }

    @Override
    protected void pushEntities()
    {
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
    public int getAmbientSoundInterval()
    {
        return 500;
    }

    @Override
    protected float getSoundVolume()
    {
        return 2.5f;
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
        if (zustand() == Zustand.TRAEGT && ziel != null)
        {
            tag.putDouble("ZielX", ziel.x);
            tag.putDouble("ZielY", ziel.y);
            tag.putDouble("ZielZ", ziel.z);
        }
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        kurs = tag.getFloat("Kurs");
        hoehe = tag.contains("Hoehe") ? tag.getDouble("Hoehe") : Double.NaN;
        if (tag.contains("ZielY"))
        {
            // Wer sich mitten im Flug abmeldet, wird weitergetragen
            trage(new Vec3(tag.getDouble("ZielX"), tag.getDouble("ZielY"), tag.getDouble("ZielZ")));
        }
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new Bewegung<>(this, 10, state -> state.setAndContinue(zustand() == Zustand.TREIBT || zustand() == Zustand.KOMMT ? DefaultAnimations.FLY : OFFEN)));
        controllers.add(Animationen.ausloeser(this, "seihen", SEIHT));
    }
}
