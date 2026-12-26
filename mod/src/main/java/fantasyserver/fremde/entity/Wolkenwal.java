package fantasyserver.fremde.entity;

import fantasyserver.fremde.bestiarium.Bestiarium;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Wolkenwal (Ring 3, passiv, gross, Wolkenzieher). Zieht singend ueber der Wolkendecke dahin und greift nie an.
 * <ul>
 *     <li>Blas: Alle 10 bis 15 Sekunden steigt eine Wolkensaeule aus seinem Ruecken. Wer darin gleitet, fliegt oder faellt, wird
 *     bis zu {@link #BLAS_HOEHE} Bloecke hochgetragen.</li>
 *     <li>Mitreisen: Rechtsklick mit leerer Hand, bis zu {@link #PLAETZE} Reisende. Er laesst sich nicht lenken. Wer hoch oben
 *     absteigt, bekommt Langsamen Fall.</li>
 *     <li>Geschenk: Wer {@link #REISE_TICKS} Ticks mitreist, bekommt Himmelsambra, pro Spieler und Wal einmal.</li>
 *     <li>Getroffen wirft er Reisende ab und steigt davon.</li>
 *     <li>Himmelsambra ruft ihn ({@link #komm}): Er sinkt zum Rufenden herab und wartet dort eine Minute.</li>
 * </ul>
 */
public class Wolkenwal extends Wolkenwesen
{
    public static final double MIN_HOEHE = 206;
    public static final int PLAETZE = 2;
    public static final int REISE_TICKS = 1200;
    public static final int FALL_TICKS = 1200;
    public static final int RUF_TICKS = 1200;
    public static final int FLUCHT_TICKS = 160;
    public static final int BLAS_TICKS = 30;
    public static final double BLAS_RADIUS = 5;
    public static final double BLAS_HOEHE = 26;
    public static final double BLAS_SCHUB = 1.1;

    private final Map<UUID, Integer> reise = new HashMap<>();
    private final Set<UUID> beschenkt = new HashSet<>();
    private double gelaende = Double.NEGATIVE_INFINITY;
    private float kurs;
    private int flucht;
    private int blas;
    private int blasPause = 100;
    private UUID rufer;
    private int ruf;

    public Wolkenwal(final EntityType<? extends Wolkenwal> type, final Level level)
    {
        super(type, level);
        xpReward = 15;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 100).add(Attributes.ARMOR, 4)
                .add(Attributes.MOVEMENT_SPEED, 0.2).add(Attributes.FLYING_SPEED, 0.3).add(Attributes.FOLLOW_RANGE, 32)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    // ---------------------------------------------------------------- Ziehen

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        final ServerLevel level = (ServerLevel) level();
        if (Double.isNaN(hoehe))
        {
            hoehe = Math.min(level.getMaxBuildHeight() - 12, Math.max(getY(), MIN_HOEHE + getRandom().nextInt(8)));
            kurs = getYRot();
        }
        if (tickCount % 20 == 0)
        {
            reisen(20);
            gelaende = gelaendeVoraus(level);
        }
        if (flucht > 0)
        {
            flucht--;
            voraus(Math.min(level.getMaxBuildHeight() - 8, getY() + 6), 3.0);
            return;
        }
        tickeBlas(level);
        if (ruf > 0)
        {
            ruf--;
            final Player p = rufer == null ? null : level.getPlayerByUUID(rufer);
            if (p == null || !p.isAlive() || isVehicle() || p.distanceToSqr(this) > SICHTWEITE_QUADRAT)
            {
                ruf = 0;
            }
            else
            {
                wartenBei(p);
                return;
            }
        }
        // gemaechlich geradeaus mit sanften Kurven, ueber Berge hinweg
        kurs += (getRandom().nextFloat() - 0.5f) * 2f;
        voraus(Math.min(level.getMaxBuildHeight() - 8, Math.max(hoehe, gelaende + 10)), 1.0);
    }

    private void voraus(final double y, final double tempo)
    {
        getMoveControl().setWantedPosition(getX() - Mth.sin(kurs * Mth.DEG_TO_RAD) * 10, y, getZ() + Mth.cos(kurs * Mth.DEG_TO_RAD) * 10, tempo);
    }

    /** Hoechster Boden unter ihm und 16 Bloecke voraus (nur geladene Chunks). */
    private double gelaendeVoraus(final ServerLevel level)
    {
        double h = Double.NEGATIVE_INFINITY;
        for (int d = 0; d <= 16; d += 8)
        {
            final BlockPos p = BlockPos.containing(getX() - Mth.sin(kurs * Mth.DEG_TO_RAD) * d, getY(), getZ() + Mth.cos(kurs * Mth.DEG_TO_RAD) * d);
            if (level.isLoaded(p))
            {
                h = Math.max(h, level.getHeight(Heightmap.Types.MOTION_BLOCKING, p.getX(), p.getZ()));
            }
        }
        return h;
    }

    /** Schwebt neben dem Rufenden, sodass man aufsteigen kann. */
    private void wartenBei(final Player p)
    {
        final Vec3 weg = new Vec3(getX() - p.getX(), 0, getZ() - p.getZ());
        final Vec3 seite = weg.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : weg.normalize();
        final Vec3 ziel = p.position().add(seite.scale(4.5)).add(0, 0.5, 0);
        getMoveControl().setWantedPosition(ziel.x, ziel.y, ziel.z, 2.0);
        kurs = getYRot();
    }

    /** Himmelsambra: kommt zum Spieler und wartet dort bis zu {@link #RUF_TICKS} Ticks. */
    public void komm(final Player spieler)
    {
        rufer = spieler.getUUID();
        ruf = RUF_TICKS;
    }

    public boolean gerufen()
    {
        return ruf > 0;
    }

    public double zugHoehe()
    {
        return hoehe;
    }

    // ---------------------------------------------------------------- Blas

    private void tickeBlas(final ServerLevel level)
    {
        if (blas > 0)
        {
            if (--blas % 2 == 0)
            {
                aufwind();
                level.sendParticles(ParticleTypes.CLOUD, getX(), getY() + getBbHeight() + 1, getZ(), 12, 0.5, 0.5, 0.5, 0.05);
                level.sendParticles(ParticleTypes.CLOUD, getX(), getY() + getBbHeight() + BLAS_HOEHE / 2, getZ(), 14, 1.2, BLAS_HOEHE / 5, 1.2, 0.02);
            }
        }
        else if (--blasPause <= 0)
        {
            blase();
        }
    }

    /** Stoesst eine Wolkensaeule aus. */
    public void blase()
    {
        blas = BLAS_TICKS;
        blasPause = 200 + getRandom().nextInt(101);
        playSound(FremdeSounds.WOLKENWAL_BLAS.get(), 3f, 1f);
    }

    /**
     * Hebt alle Spieler in der Saeule ueber seinem Ruecken an, ausser sie reisen mit oder stehen auf festem Boden.
     *
     * @return Anzahl gehobener Spieler
     */
    public int aufwind()
    {
        final double oben = getY() + getBbHeight();
        final AABB saeule = new AABB(getX() - BLAS_RADIUS, oben - 1, getZ() - BLAS_RADIUS, getX() + BLAS_RADIUS, oben + BLAS_HOEHE, getZ() + BLAS_RADIUS);
        int n = 0;
        for (final Player p : level().getEntitiesOfClass(Player.class, saeule, p -> !p.isSpectator() && !p.isPassenger() && !p.onGround()))
        {
            final Vec3 v = p.getDeltaMovement();
            p.setDeltaMovement(v.x, Math.max(v.y, BLAS_SCHUB), v.z);
            p.resetFallDistance();
            p.hurtMarked = true;
            n++;
        }
        return n;
    }

    // ---------------------------------------------------------------- Mitreisen

    @Override
    public InteractionResult mobInteract(final Player spieler, final InteractionHand hand)
    {
        if (hand != InteractionHand.MAIN_HAND || !spieler.getItemInHand(hand).isEmpty() || spieler.isSecondaryUseActive()
                || spieler.isPassenger() || getPassengers().size() >= PLAETZE)
        {
            return super.mobInteract(spieler, hand);
        }
        if (!level().isClientSide() && flucht <= 0)
        {
            spieler.startRiding(this);
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    @Override
    protected boolean canAddPassenger(final Entity mitreisender)
    {
        return getPassengers().size() < PLAETZE;
    }

    /** Zwei Plaetze hintereinander zwischen den Wolkenbauschen. */
    @Override
    protected Vec3 getPassengerAttachmentPoint(final Entity mitreisender, final EntityDimensions masse, final float groesse)
    {
        final double z = getPassengers().indexOf(mitreisender) <= 0 ? 0.6 : -0.9;
        return new Vec3(0, getBbHeight(), z).yRot(-getYRot() * Mth.DEG_TO_RAD);
    }

    @Override
    protected void removePassenger(final Entity mitreisender)
    {
        super.removePassenger(mitreisender);
        if (!level().isClientSide() && mitreisender instanceof Player p)
        {
            reise.remove(p.getUUID());
            if (p.isAlive() && getY() - level().getHeight(Heightmap.Types.MOTION_BLOCKING, getBlockX(), getBlockZ()) > 4)
            {
                p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, FALL_TICKS, 0, false, false, true));
            }
        }
    }

    /**
     * Zaehlt die Reisezeit und verschenkt Himmelsambra (oeffentlich fuer den Test).
     */
    public void reisen(final int schritt)
    {
        for (final Entity e : getPassengers())
        {
            if (e instanceof ServerPlayer p && reise.merge(p.getUUID(), schritt, Integer::sum) >= REISE_TICKS && beschenkt.add(p.getUUID()))
            {
                final ItemStack ambra = new ItemStack(FremdeItems.HIMMELSAMBRA.get());
                if (!p.getInventory().add(ambra))
                {
                    p.drop(ambra, false);
                }
                Bestiarium.gezaehmt(this, p);
                p.displayClientMessage(Component.translatable("entity.fremde.wolkenwal.geschenk").withStyle(ChatFormatting.AQUA), true);
                level().playSound(null, blockPosition(), FremdeSounds.WOLKENWAL_RUF.get(), SoundSource.NEUTRAL, 3f, 1.1f);
            }
        }
    }

    public boolean beschenkt(final UUID spieler)
    {
        return beschenkt.contains(spieler);
    }

    // ---------------------------------------------------------------- Treffer

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean getroffen = super.hurt(quelle, menge);
        if (getroffen && !level().isClientSide() && isAlive())
        {
            ejectPassengers();
            ruf = 0;
            flucht = FLUCHT_TICKS;
            final Entity von = quelle.getEntity();
            if (von != null)
            {
                kurs = kursWegVon(von);
            }
        }
        return getroffen;
    }

    public boolean flieht()
    {
        return flucht > 0;
    }

    // ---------------------------------------------------------------- Speichern, Sounds, Animation

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        final ListTag liste = new ListTag();
        beschenkt.forEach(u -> liste.add(NbtUtils.createUUID(u)));
        tag.put("Beschenkt", liste);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Hoehe"))
        {
            kurs = getYRot();
        }
        beschenkt.clear();
        tag.getList("Beschenkt", Tag.TAG_INT_ARRAY).forEach(e -> beschenkt.add(NbtUtils.loadUUID(e)));
    }

    @Override
    public boolean isPushable()
    {
        return false;
    }

    @Override
    public boolean isPushedByFluid()
    {
        return false;
    }

    @Override
    public int getAmbientSoundInterval()
    {
        return 400;
    }

    @Override
    protected float getSoundVolume()
    {
        return 4f;
    }
}
