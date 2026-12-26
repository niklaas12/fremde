package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.Tags;
import software.bernie.geckolib.animation.AnimatableManager;

/**
 * Staublaeufer (Wildnis, passiv, Herde, Laufvoegel). Der kleine Verwandte des Riesenlaeufers, schnell und scheu.
 * <ul>
 *     <li>Mit Samen zaehmbar (1 zu 3). Zahm ist er ein Nutztier: Er legt alle 5 bis 10 Minuten ein grosses Ei.</li>
 *     <li>Zahme Staublaeufer lassen sich mit Samen zuechten.</li>
 * </ul>
 */
public class Staublaeufer extends Begleiter
{
    public static final int EI_MIN = 6000;
    public static final int EI_MAX = 12000;
    private int eiZeit = EI_MIN;

    public Staublaeufer(final EntityType<? extends Staublaeufer> type, final Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Animal.createMobAttributes().add(Attributes.MAX_HEALTH, 10).add(Attributes.MOVEMENT_SPEED, 0.36);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.8));
        goalSelector.addGoal(2, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(3, new AvoidEntityGoal<>(this, Player.class, 12f, 1.4, 1.9, p -> !isTame() && !((Player) p).isCreative() && !p.isSpectator()));
        goalSelector.addGoal(4, new BreedGoal(this, 1.0));
        goalSelector.addGoal(5, new TemptGoal(this, 1.1, Ingredient.of(Tags.Items.SEEDS), false)
        {
            @Override
            public boolean canUse()
            {
                return isTame() && super.canUse();
            }
        });
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 6f));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override
    protected boolean zaehmfutter(final ItemStack stack)
    {
        return stack.is(Tags.Items.SEEDS);
    }

    @Override
    public boolean isFood(final ItemStack stack)
    {
        return isTame() && stack.is(Tags.Items.SEEDS);
    }

    @Override
    public boolean canMate(final Animal anderer)
    {
        return anderer instanceof Staublaeufer s && isTame() && s.isTame() && super.canMate(anderer);
    }

    @Override
    public AgeableMob getBreedOffspring(final ServerLevel level, final AgeableMob partner)
    {
        final Staublaeufer kueken = FremdeEntities.STAUBLAEUFER.get().create(level);
        if (kueken != null && getOwnerUUID() != null)
        {
            kueken.setOwnerUUID(getOwnerUUID());
            kueken.setTame(true, true);
        }
        return kueken;
    }

    /**
     * Zahme, erwachsene Staublaeufer legen ab und zu ein grosses Ei.
     *
     * @return ob gelegt
     */
    public boolean eiLegen()
    {
        if (!isTame() || isBaby())
        {
            return false;
        }
        spawnAtLocation(new ItemStack(FremdeItems.STAUBLAEUFER_EI.get()));
        level().playSound(null, blockPosition(), FremdeSounds.STAUBLAEUFER_EI.get(), SoundSource.NEUTRAL, 1f, 1f);
        eiZeit = EI_MIN + getRandom().nextInt(EI_MAX - EI_MIN + 1);
        return true;
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        if (isTame() && !isBaby() && --eiZeit <= 0)
        {
            eiLegen();
        }
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putInt("EiZeit", eiZeit);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        eiZeit = tag.contains("EiZeit") ? tag.getInt("EiZeit") : EI_MIN;
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return FremdeSounds.STAUBLAEUFER_RUF.get();
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.STAUBLAEUFER_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.STAUBLAEUFER_TOD.get();
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(bewegung(false));
    }
}
