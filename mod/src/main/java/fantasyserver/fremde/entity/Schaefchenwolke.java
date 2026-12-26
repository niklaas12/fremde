package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.IShearable;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.constant.DefaultAnimations;

import java.util.List;

/**
 * Schaefchenwolke (Ring 2, passiv, Herde, Wolkenzieher). Huepft von Wolke zu Wolke und grast auf der Wolkendecke.
 * <ul>
 *     <li>Scheren: 1 bis 3 Wolkenflaum. Das Vlies waechst in {@link #NACHWACHSEN} Ticks nach.</li>
 *     <li>Begleitet einen Wolkenwal in der Naehe. Reist jemand auf ihm mit, kommt sie bis auf Armlaenge heran.</li>
 *     <li>Getroffen fluechtet die ganze Herde nach oben.</li>
 *     <li>Bei Regen tropft es aus ihr.</li>
 * </ul>
 */
public class Schaefchenwolke extends Wolkenwesen implements IShearable
{
    public static final int NACHWACHSEN = 3600;
    public static final int FLUCHT_TICKS = 160;
    public static final double HERDE = 24;
    public static final double WAL_SUCHE = 48;
    private static final EntityDataAccessor<Boolean> GESCHOREN = SynchedEntityData.defineId(Schaefchenwolke.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> GRAST = SynchedEntityData.defineId(Schaefchenwolke.class, EntityDataSerializers.BOOLEAN);

    private int nachwachsen;
    private int flucht;
    private float fluchtKurs;
    private int pause;
    private int unterwegs;
    private Vec3 ziel;
    private Wolkenwal wal;
    private double platzWinkel;

    public Schaefchenwolke(final EntityType<? extends Schaefchenwolke> type, final Level level)
    {
        super(type, level);
        xpReward = 2;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 8).add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.FLYING_SPEED, 0.3).add(Attributes.FOLLOW_RANGE, 32);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(GESCHOREN, false);
        builder.define(GRAST, false);
    }

    // ---------------------------------------------------------------- Huepfen und grasen

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (level().isClientSide() && level().isRaining() && getRandom().nextInt(3) == 0)
        {
            level().addParticle(ParticleTypes.FALLING_WATER, getRandomX(0.5), getY(), getRandomZ(0.5), 0, 0, 0);
        }
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        if (Double.isNaN(hoehe))
        {
            hoehe = Math.max(getY(), WOLKENDECKE);
        }
        if (geschoren() && --nachwachsen <= 0)
        {
            setzeGeschoren(false);
        }
        if (flucht > 0)
        {
            flucht--;
            entityData.set(GRAST, false);
            getMoveControl().setWantedPosition(getX() - Mth.sin(fluchtKurs * Mth.DEG_TO_RAD) * 10, Math.min(level().getMaxBuildHeight() - 4, hoehe + 14),
                    getZ() + Mth.cos(fluchtKurs * Mth.DEG_TO_RAD) * 10, 2.0);
            return;
        }
        if (tickCount % 40 == 0)
        {
            sucheWal();
        }
        if (wal != null && wal.isAlive() && !wal.isRemoved())
        {
            entityData.set(GRAST, false);
            final Vec3 platz = platzBeimWal();
            getMoveControl().setWantedPosition(platz.x, platz.y, platz.z, 1.4);
            return;
        }
        if (pause > 0)
        {
            pause--;
            entityData.set(GRAST, true);
            return;
        }
        if (ziel == null)
        {
            ziel = naechsteWolke();
            unterwegs = 200;
        }
        entityData.set(GRAST, false);
        if (position().distanceToSqr(ziel) < 1 || --unterwegs <= 0)
        {
            ziel = null;
            pause = 60 + getRandom().nextInt(80);
            return;
        }
        getMoveControl().setWantedPosition(ziel.x, ziel.y, ziel.z, 0.7);
    }

    /** Naechster Wolkenwal im Umkreis (oeffentlich fuer den Test). */
    public Wolkenwal sucheWal()
    {
        final Wolkenwal vorher = wal;
        wal = level().getEntitiesOfClass(Wolkenwal.class, getBoundingBox().inflate(WAL_SUCHE), w -> w.isAlive() && !w.flieht()).stream()
                .min((a, b) -> Double.compare(a.distanceToSqr(this), b.distanceToSqr(this))).orElse(null);
        if (wal != vorher)
        {
            platzWinkel = getRandom().nextDouble() * Math.PI * 2;
            ziel = null;
        }
        return wal;
    }

    /** Platz neben dem Wal, mit Reisenden auf Armlaenge an ihren Sitz heran. */
    public Vec3 platzBeimWal()
    {
        final double radius = wal.isVehicle() ? 2.4 : 6;
        return new Vec3(wal.getX() + Math.cos(platzWinkel) * radius, wal.getY() + wal.getBbHeight() + 0.4, wal.getZ() + Math.sin(platzWinkel) * radius);
    }

    /** Ein Punkt auf der Wolkendecke in der Naehe, zur Herde hin, wenn sie weiter weg ist. */
    private Vec3 naechsteWolke()
    {
        final List<Schaefchenwolke> herde = level().getEntitiesOfClass(Schaefchenwolke.class, getBoundingBox().inflate(HERDE), e -> e != this && e.isAlive());
        Vec3 mitte = position();
        if (!herde.isEmpty())
        {
            mitte = Vec3.ZERO;
            for (final Schaefchenwolke s : herde)
            {
                mitte = mitte.add(s.position());
            }
            mitte = mitte.scale(1.0 / herde.size());
        }
        return new Vec3(mitte.x + (getRandom().nextDouble() - 0.5) * 14, hoehe, mitte.z + (getRandom().nextDouble() - 0.5) * 14);
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean getroffen = super.hurt(quelle, menge);
        if (getroffen && level() instanceof ServerLevel level)
        {
            level.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.5, getZ(), 10, 0.4, 0.3, 0.4, 0.03);
            final Entity von = quelle.getEntity();
            level.getEntitiesOfClass(Schaefchenwolke.class, getBoundingBox().inflate(HERDE)).forEach(s -> s.fluechten(von));
        }
        return getroffen;
    }

    public void fluechten(final Entity von)
    {
        flucht = FLUCHT_TICKS;
        ziel = null;
        wal = null;
        fluchtKurs = kursWegVon(von);
    }

    public boolean flieht()
    {
        return flucht > 0;
    }

    // ---------------------------------------------------------------- Scheren

    public boolean geschoren()
    {
        return entityData.get(GESCHOREN);
    }

    public void setzeGeschoren(final boolean wert)
    {
        entityData.set(GESCHOREN, wert);
        nachwachsen = wert ? NACHWACHSEN : 0;
    }

    @Override
    public boolean isShearable(final Player spieler, final ItemStack item, final Level level, final BlockPos pos)
    {
        return isAlive() && !geschoren();
    }

    @Override
    public List<ItemStack> onSheared(final Player spieler, final ItemStack item, final Level level, final BlockPos pos)
    {
        if (level.isClientSide())
        {
            return List.of();
        }
        level.playSound(null, this, FremdeSounds.SCHAEFCHENWOLKE_SCHUR.get(), spieler == null ? SoundSource.BLOCKS : SoundSource.PLAYERS, 1f, 1f);
        setzeGeschoren(true);
        return List.of(new ItemStack(FremdeItems.WOLKENFLAUM.get(), 1 + getRandom().nextInt(3)));
    }

    /** Der Flaum faellt sonst durch die Wolken: Er landet gleich beim Scherenden. */
    @Override
    public void spawnShearedDrop(final Level level, final BlockPos pos, final ItemStack drop)
    {
        final Player p = level.getNearestPlayer(this, 8);
        if (p == null || !p.getInventory().add(drop))
        {
            spawnAtLocation(drop);
        }
    }

    /** Ohne Vlies kein Flaum. */
    @Override
    protected boolean shouldDropLoot()
    {
        return super.shouldDropLoot() && !geschoren();
    }

    // ---------------------------------------------------------------- Speichern, Sounds, Animation

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Geschoren", geschoren());
        tag.putInt("Nachwachsen", nachwachsen);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        entityData.set(GESCHOREN, tag.getBoolean("Geschoren"));
        nachwachsen = tag.getInt("Nachwachsen");
    }

    @Override
    public int getAmbientSoundInterval()
    {
        return 240;
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new Bewegung<>(this, 6,
                state -> state.setAndContinue(entityData.get(GRAST) ? DefaultAnimations.IDLE : DefaultAnimations.FLY)));
    }
}
