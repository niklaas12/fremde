package fantasyserver.fremde.entity;

import fantasyserver.fremde.Fremde;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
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
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import software.bernie.geckolib.animation.AnimatableManager;

import java.util.List;

/**
 * Duenenfuchs (verborgene Art, Ring 2, Wueste und Badlands, nachts, passiv). Ein kleiner Fuchs mit sehr grossen Ohren.
 * <ul>
 *     <li>Scheu: flieht vor Spielern, die nicht schleichen und kein Kaninchen in der Hand haben.</li>
 *     <li>Zaehmen mit rohem Kaninchen (1 zu 3). Zahm folgt er, zieht nie weiter und hoert eingegrabene Sandlaeufer:
 *     In {@link #HOER_RADIUS} Bloecken leuchten sie auf.</li>
 *     <li>Zahm graebt er alle {@link #FUND_ABKLINGEN} Ticks ein Fundstueck aus (Beute fremde:gameplay/duenenfuchs_fund).</li>
 * </ul>
 */
public class Duenenfuchs extends Begleiter implements SeltenesWesen
{
    public static final double HOER_RADIUS = 16;
    public static final int FUND_ABKLINGEN = 6000;
    public static final ResourceKey<LootTable> FUND = ResourceKey.create(Registries.LOOT_TABLE, Fremde.id("gameplay/duenenfuchs_fund"));

    private final Verweilen verweilen = new Verweilen();
    private int fundAbklingen = FUND_ABKLINGEN;

    public Duenenfuchs(final EntityType<? extends Duenenfuchs> type, final Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Animal.createMobAttributes().add(Attributes.MAX_HEALTH, 10).add(Attributes.MOVEMENT_SPEED, 0.33);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(2, new PanicGoal(this, 1.9));
        goalSelector.addGoal(3, new AvoidEntityGoal<>(this, Player.class, 12f, 1.5, 2.0,
                p -> !isTame() && p instanceof Player s && Mondhirsch.verscheucht(s) && !zaehmfutter(s.getMainHandItem())
                        && !zaehmfutter(s.getOffhandItem())));
        goalSelector.addGoal(4, new TemptGoal(this, 1.1, this::zaehmfutter, false));
        goalSelector.addGoal(5, new FollowOwnerGoal(this, 1.2, 6f, 2f));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override
    protected boolean zaehmfutter(final ItemStack stack)
    {
        return stack.is(Items.RABBIT);
    }

    @Override
    public boolean isFood(final ItemStack stack)
    {
        return false;
    }

    @Override
    public boolean wild()
    {
        return false;
    }

    @Override
    public boolean zahm()
    {
        return isTame();
    }

    @Override
    public boolean removeWhenFarAway(final double abstand)
    {
        return false;
    }

    @Override
    public AgeableMob getBreedOffspring(final ServerLevel level, final AgeableMob partner)
    {
        return null;
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        if (!isTame())
        {
            if (verweilen.tick(this))
            {
                SeltenesWesen.weiterziehen(this);
            }
            return;
        }
        if (tickCount % 40 == 0)
        {
            lauschen();
        }
        if (fundAbklingen > 0)
        {
            fundAbklingen--;
        }
        else if (!isOrderedToSit() && onGround())
        {
            graben((ServerLevel) level());
        }
    }

    /**
     * Laesst eingegrabene Sandlaeufer in {@link #HOER_RADIUS} Bloecken aufleuchten.
     *
     * @return wie viele er gehoert hat
     */
    public int lauschen()
    {
        final List<Sandlaeufer> gehoert = level().getEntitiesOfClass(Sandlaeufer.class, new AABB(blockPosition()).inflate(HOER_RADIUS),
                s -> s.isAlive() && s.eingegraben());
        gehoert.forEach(s -> s.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0, false, false)));
        if (!gehoert.isEmpty() && getRandom().nextInt(4) == 0)
        {
            level().playSound(null, blockPosition(), SoundEvents.FOX_SNIFF, SoundSource.NEUTRAL, 1f, 1.3f);
        }
        return gehoert.size();
    }

    /**
     * Graebt ein Fundstueck aus.
     *
     * @return die Gegenstaende
     */
    public List<ItemStack> graben(final ServerLevel level)
    {
        fundAbklingen = FUND_ABKLINGEN;
        final LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, position())
                .withParameter(LootContextParams.THIS_ENTITY, this).create(LootContextParamSets.GIFT);
        final List<ItemStack> fund = level.getServer().reloadableRegistries().getLootTable(FUND).getRandomItems(params);
        fund.forEach(this::spawnAtLocation);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(blockPosition().below())),
                getX(), getY() + 0.1, getZ(), 16, 0.3, 0.1, 0.3, 0.05);
        level.playSound(null, blockPosition(), SoundEvents.BRUSH_SAND, SoundSource.NEUTRAL, 1f, 1f);
        return fund;
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putInt("Fund", fundAbklingen);
        verweilen.speichern(tag);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        fundAbklingen = tag.contains("Fund") ? tag.getInt("Fund") : FUND_ABKLINGEN;
        verweilen.laden(tag);
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return SoundEvents.FOX_AMBIENT;
    }

    @Override
    public float getVoicePitch()
    {
        return super.getVoicePitch() * 1.3f;
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return SoundEvents.FOX_HURT;
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return SoundEvents.FOX_DEATH;
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(bewegung(false));
    }
}
