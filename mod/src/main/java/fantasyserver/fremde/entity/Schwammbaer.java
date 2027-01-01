package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathType;
import net.neoforged.neoforge.common.IShearable;

import java.util.List;

/**
 * Schwammbaer (Aschenland, neutral, gross, Gefallene Tiere). Ein Moorbaer, dem im Nether der Ruecken zugewachsen ist
 * (docs/fremde/17-nether-nachschub.md, Abschnitt 2.3). Frisst Pilze, schlaeft viel ({@link Lebensweise}), jagt Warzlinge. Mit der Schere erntet man
 * die Rueckenpilze, sie wachsen nach. Wach nimmt er das oft uebel, schleichend oder im Schlaf selten.
 */
public class Schwammbaer extends Aschbaer implements IShearable
{
    public static final int NACHWACHSEN_MIN = 12000;
    public static final int NACHWACHSEN_ZUFALL = 12000;
    private static final EntityDataAccessor<Boolean> GEERNTET = SynchedEntityData.defineId(Schwammbaer.class, EntityDataSerializers.BOOLEAN);
    private int nachwachsen;

    public Schwammbaer(final EntityType<? extends Schwammbaer> type, final Level level)
    {
        super(type, level);
        xpReward = 8;
        setPathfindingMalus(PathType.DANGER_FIRE, 0);
        setPathfindingMalus(PathType.DAMAGE_FIRE, 0);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 60).add(Attributes.MOVEMENT_SPEED, 0.24)
                .add(Attributes.ATTACK_DAMAGE, 10).add(Attributes.ARMOR, 4).add(Attributes.KNOCKBACK_RESISTANCE, 0.6)
                .add(Attributes.FOLLOW_RANGE, 24).add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(GEERNTET, false);
    }

    @Override
    public boolean fireImmune()
    {
        return true;
    }

    /** Hunger, Honig und Winterschlaf hat er oben gelassen. */
    @Override
    public boolean hungrig()
    {
        return false;
    }

    @Override
    protected boolean legtVorrat()
    {
        return false;
    }

    @Override
    protected String schlafSaison()
    {
        return "";
    }

    // ---------------------------------------------------------------- Rueckenpilze

    public boolean geerntet()
    {
        return entityData.get(GEERNTET);
    }

    public void setzeGeerntet(final boolean wert)
    {
        entityData.set(GEERNTET, wert);
        nachwachsen = wert ? NACHWACHSEN_MIN + getRandom().nextInt(NACHWACHSEN_ZUFALL) : 0;
    }

    @Override
    public boolean isShearable(final Player spieler, final ItemStack item, final Level level, final BlockPos pos)
    {
        return isAlive() && !geerntet();
    }

    @Override
    public List<ItemStack> onSheared(final Player spieler, final ItemStack item, final Level level, final BlockPos pos)
    {
        level.playSound(null, this, SoundEvents.MOOSHROOM_SHEAR, SoundSource.PLAYERS, 1f, 0.8f);
        if (level.isClientSide())
        {
            return List.of();
        }
        setzeGeerntet(true);
        if (getRandom().nextFloat() < (Lebensweise.schlaeft(this) ? Math.min(WECKCHANCE_LEISE, weckchance(spieler)) : weckchance(spieler)))
        {
            wuetend(spieler);
        }
        return List.of(new ItemStack(FremdeItems.RUECKENPILZ.get(), 2 + getRandom().nextInt(2)));
    }

    public void wuetend(final Player spieler)
    {
        level().playSound(null, blockPosition(), bruellSound(), SoundSource.HOSTILE, 2f, 1f);
        triggerAnim("ausloeser", "bruellen");
        setTarget(spieler);
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (!level().isClientSide() && geerntet() && --nachwachsen <= 0)
        {
            setzeGeerntet(false);
        }
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Geerntet", geerntet());
        tag.putInt("Nachwachsen", nachwachsen);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        entityData.set(GEERNTET, tag.getBoolean("Geerntet"));
        nachwachsen = tag.getInt("Nachwachsen");
    }

    // ---------------------------------------------------------------- Stimme

    @Override
    protected SoundEvent bruellSound()
    {
        return FremdeSounds.stimme(this, "bruellen");
    }

    @Override
    protected SoundEvent schnarchSound()
    {
        return FremdeSounds.stimme(this, "schnarchen");
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return FremdeSounds.stimme(this, Lebensweise.schlaeft(this) ? "schnarchen" : "ambient");
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.stimme(this, "hurt");
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.stimme(this, "death");
    }
}
