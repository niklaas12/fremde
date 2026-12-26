package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.welt.Jahreszeit;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import software.bernie.geckolib.animation.AnimatableManager;

/**
 * Schneehermelin (Wildnis, passiv). Klein und flink, im Winter weiss, sonst braun.
 * <ul>
 *     <li>Zaehmen mit Eiern (1 zu 3). Zahm folgt es und hat eine feine Nase: Ist eine verborgene oder legendaere Art in
 *     {@link #WITTERUNG} Bloecken Naehe, wird es unruhig und fiept. Es verraet nicht, wo.</li>
 *     <li>Ohne Jahreszeiten richtet sich das Fell nach dem Biom (verschneit = weiss).</li>
 * </ul>
 */
public class Schneehermelin extends Begleiter
{
    public static final double WITTERUNG = 48;
    private static final EntityDataAccessor<Boolean> WINTERFELL = SynchedEntityData.defineId(Schneehermelin.class, EntityDataSerializers.BOOLEAN);
    private int fiepPause;

    public Schneehermelin(final EntityType<? extends Schneehermelin> type, final Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Animal.createMobAttributes().add(Attributes.MAX_HEALTH, 8).add(Attributes.MOVEMENT_SPEED, 0.34);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(WINTERFELL, false);
    }

    public boolean winterfell()
    {
        return entityData.get(WINTERFELL);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(2, new PanicGoal(this, 1.8));
        goalSelector.addGoal(3, new AvoidEntityGoal<>(this, Player.class, 8f, 1.5, 1.9,
                p -> !isTame() && p instanceof Player s && !s.isCreative() && !s.isSpectator() && !s.isShiftKeyDown() && !zaehmfutter(s.getMainHandItem())
                        && !zaehmfutter(s.getOffhandItem())));
        goalSelector.addGoal(4, new TemptGoal(this, 1.1, this::zaehmfutter, false));
        goalSelector.addGoal(5, new FollowOwnerGoal(this, 1.2, 6f, 2f));
        goalSelector.addGoal(6, new BreedGoal(this, 1.0));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override
    protected boolean zaehmfutter(final ItemStack stack)
    {
        return stack.is(Items.EGG);
    }

    @Override
    public boolean isFood(final ItemStack stack)
    {
        return stack.is(Items.EGG);
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        // Gleich im ersten Tick: Sonst waere es im Schnee erst 5 Sekunden braun
        if (tickCount % 100 == 1)
        {
            fellFuer(Jahreszeit.aktuell(level()));
        }
        if (fiepPause > 0)
        {
            fiepPause--;
        }
        else if (isTame() && tickCount % 40 == 0 && wittert())
        {
            fiepen();
        }
    }

    /**
     * Winterfell im Winter. Ohne Jahreszeit (null) entscheidet das Biom: Wo es schneit, ist es weiss.
     */
    public void fellFuer(final String saison)
    {
        final boolean winter = saison != null ? "winter".equals(saison)
                : level().getBiome(blockPosition()).value().getPrecipitationAt(blockPosition()) == Biome.Precipitation.SNOW;
        entityData.set(WINTERFELL, winter);
    }

    /**
     * @return ob eine verborgene oder legendaere Art in {@link #WITTERUNG} Bloecken ist
     */
    public boolean wittert()
    {
        return !level().getEntitiesOfClass(Mob.class, getBoundingBox().inflate(WITTERUNG), e -> e instanceof SeltenesWesen s && !s.zahm() && e.isAlive()).isEmpty();
    }

    /** Unruhig: fiept und huepft, dann eine Weile Ruhe. */
    public void fiepen()
    {
        fiepPause = 200;
        level().playSound(null, blockPosition(), FremdeSounds.HERMELIN_FIEPEN.get(), SoundSource.NEUTRAL, 1f, 1f);
        if (level() instanceof ServerLevel sl)
        {
            sl.sendParticles(ParticleTypes.NOTE, getX(), getY() + 0.8, getZ(), 3, 0.3, 0.2, 0.3, 0.5);
        }
        if (onGround() && !isInSittingPose())
        {
            jumpFromGround();
        }
    }

    @Override
    public boolean canMate(final Animal anderes)
    {
        return anderes instanceof Schneehermelin h && isTame() && h.isTame() && super.canMate(anderes);
    }

    @Override
    public AgeableMob getBreedOffspring(final ServerLevel level, final AgeableMob partner)
    {
        final Schneehermelin junges = FremdeEntities.SCHNEEHERMELIN.get().create(level);
        if (junges != null && getOwnerUUID() != null)
        {
            junges.setOwnerUUID(getOwnerUUID());
            junges.setTame(true, true);
        }
        return junges;
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Winterfell", winterfell());
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        entityData.set(WINTERFELL, tag.getBoolean("Winterfell"));
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return FremdeSounds.HERMELIN_RUF.get();
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.HERMELIN_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.HERMELIN_TOD.get();
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(bewegung(false));
    }
}
