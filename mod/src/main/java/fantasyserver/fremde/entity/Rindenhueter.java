package fantasyserver.fremde.entity;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.zivil.Zivilisation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.constant.DefaultAnimations;

import java.lang.reflect.Method;

/**
 * Rindenhueter (Wildnis, neutral, gross). Ein Baumwesen alter Waelder. Faellt ein Spieler in {@link #REICHWEITE} Bloecken
 * Baeume (Stamm abbauen, auch mit TreeChop), wird er feindlich.
 * <ul>
 *     <li>Mit Knochenmehl besaenftigt: Er greift nicht mehr an, nimmt das Faellen hin, pflanzt Setzlinge auf Gras (nie in
 *     Zivilisation) und laesst ab und zu Harz fallen. Besaenftigte bleiben in der Welt.</li>
 * </ul>
 */
public class Rindenhueter extends NeutralesWesen
{
    public static final double REICHWEITE = 16;
    private static final EntityDataAccessor<Boolean> BESAENFTIGT = SynchedEntityData.defineId(Rindenhueter.class, EntityDataSerializers.BOOLEAN);
    private int harzIn = 2400;
    private int pflanzenIn = 1200;

    public Rindenhueter(final EntityType<? extends Rindenhueter> type, final Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 60).add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.ATTACK_DAMAGE, 9).add(Attributes.ARMOR, 6).add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
                .add(Attributes.FOLLOW_RANGE, 24).add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(BESAENFTIGT, false);
    }

    public boolean besaenftigt()
    {
        return entityData.get(BESAENFTIGT);
    }

    @Override
    protected void registerGoals()
    {
        super.registerGoals();
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6));
    }

    @Override
    protected InteractionResult mobInteract(final Player spieler, final InteractionHand hand)
    {
        final ItemStack stack = spieler.getItemInHand(hand);
        if (stack.is(Items.BONE_MEAL) && !besaenftigt())
        {
            if (!level().isClientSide())
            {
                if (!spieler.getAbilities().instabuild)
                {
                    stack.shrink(1);
                }
                besaenftigen();
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(spieler, hand);
    }

    public void besaenftigen()
    {
        entityData.set(BESAENFTIGT, true);
        Ziele.vergessen(this);
        setPersistenceRequired();
        if (level() instanceof ServerLevel sl)
        {
            sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 2, getZ(), 15, 0.6, 0.8, 0.6, 0.02);
        }
    }

    @Override
    public void setTarget(final net.minecraft.world.entity.LivingEntity ziel)
    {
        super.setTarget(besaenftigt() && ziel instanceof Player ? null : ziel);
    }

    /** Wird zornig auf diesen Spieler (Baum gefaellt). */
    public void zornig(final Player spieler)
    {
        if (besaenftigt() || spieler.isCreative() || spieler.isSpectator() || level().getDifficulty() == Difficulty.PEACEFUL)
        {
            return;
        }
        if (getTarget() != spieler)
        {
            level().playSound(null, blockPosition(), FremdeSounds.RINDENHUETER_ZORN.get(), SoundSource.HOSTILE, 1.5f, 1f);
        }
        setTarget(spieler);
    }

    /** Ein Stamm wurde abgebaut: alle Rindenhueter in Reichweite werden zornig. */
    public static void baumGefaellt(final Level level, final BlockPos pos, final Player spieler)
    {
        if (spieler == null || level.isClientSide())
        {
            return;
        }
        level.getEntitiesOfClass(Rindenhueter.class, new AABB(pos).inflate(REICHWEITE)).forEach(r -> r.zornig(spieler));
    }

    public static void onBlockAbbau(final BlockEvent.BreakEvent event)
    {
        if (event.getState().is(BlockTags.LOGS) && event.getLevel() instanceof Level level)
        {
            baumGefaellt(level, event.getPos(), event.getPlayer());
        }
    }

    /**
     * TreeChop (optional): Jeder Hieb loest {@code ChopEvent.FinishChopEvent} aus. Ohne TreeChop passiert nichts.
     */
    @SuppressWarnings("unchecked")
    public static void treeChopAnbinden()
    {
        try
        {
            final Class<? extends Event> klasse = (Class<? extends Event>) Class.forName("ht.treechop.api.ChopEvent$FinishChopEvent");
            final Method level = klasse.getMethod("getLevel");
            final Method spieler = klasse.getMethod("getPlayer");
            final Method pos = klasse.getMethod("getChoppedBlockPos");
            NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, (Class<Event>) klasse, e -> {
                try
                {
                    baumGefaellt((Level) level.invoke(e), (BlockPos) pos.invoke(e), (Player) spieler.invoke(e));
                }
                catch (final ReflectiveOperationException fehler)
                {
                    Fremde.LOGGER.warn("TreeChop-Event nicht lesbar", fehler);
                }
            });
            Fremde.LOGGER.info("TreeChop erkannt: Faellen mit TreeChop erzuernt Rindenhueter");
        }
        catch (final ClassNotFoundException fehlt)
        {
            // TreeChop nicht installiert
        }
        catch (final ReflectiveOperationException | RuntimeException | LinkageError fehler)
        {
            Fremde.LOGGER.warn("TreeChop-Anbindung fehlgeschlagen", fehler);
        }
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        if (!besaenftigt() || !(level() instanceof ServerLevel level))
        {
            return;
        }
        if (--harzIn <= 0)
        {
            harzIn = 2400 + getRandom().nextInt(2400);
            spawnAtLocation(new ItemStack(FremdeItems.HARZ.get()));
        }
        if (--pflanzenIn <= 0)
        {
            pflanzenIn = 1200 + getRandom().nextInt(1200);
            pflanze(level);
        }
    }

    /**
     * Pflanzt einen Setzling auf einen Grasblock in 6 Bloecken, unter freiem Himmel, nie in Zivilisation und nur mit mobGriefing.
     *
     * @return Position des Setzlings oder null
     */
    public BlockPos pflanze(final ServerLevel level)
    {
        if (!net.neoforged.neoforge.event.EventHooks.canEntityGrief(level, this))
        {
            return null;
        }
        for (int i = 0; i < 12; i++)
        {
            final int x = getBlockX() + getRandom().nextInt(13) - 6;
            final int z = getBlockZ() + getRandom().nextInt(13) - 6;
            final BlockPos oben = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
            if (Math.abs(oben.getY() - getBlockY()) > 4 || !level.getBlockState(oben.below()).is(Blocks.GRASS_BLOCK)
                    || !level.getBlockState(oben).isAir() || Zivilisation.grad(level, oben) > 0.05)
            {
                continue;
            }
            final float temperatur = level.getBiome(oben).value().getBaseTemperature();
            final BlockState setzling = temperatur < 0.3f ? Blocks.SPRUCE_SAPLING.defaultBlockState()
                    : getRandom().nextBoolean() ? Blocks.OAK_SAPLING.defaultBlockState() : Blocks.BIRCH_SAPLING.defaultBlockState();
            level.setBlock(oben, setzling, 3);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, oben.getX() + 0.5, oben.getY() + 0.5, oben.getZ() + 0.5, 6, 0.3, 0.3, 0.3, 0.02);
            return oben;
        }
        return null;
    }

    @Override
    public boolean removeWhenFarAway(final double abstand)
    {
        return !besaenftigt() && super.removeWhenFarAway(abstand);
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Besaenftigt", besaenftigt());
        tag.putInt("HarzIn", harzIn);
        tag.putInt("PflanzenIn", pflanzenIn);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        entityData.set(BESAENFTIGT, tag.getBoolean("Besaenftigt"));
        harzIn = tag.contains("HarzIn") ? tag.getInt("HarzIn") : 2400;
        pflanzenIn = tag.contains("PflanzenIn") ? tag.getInt("PflanzenIn") : 1200;
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return FremdeSounds.RINDENHUETER_RUF.get();
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.RINDENHUETER_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.RINDENHUETER_TOD.get();
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        Animationen.laufenUndAngriff(this, controllers, DefaultAnimations.ATTACK_SWING);
    }
}
