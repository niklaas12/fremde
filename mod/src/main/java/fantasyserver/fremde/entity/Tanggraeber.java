package fantasyserver.fremde.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

/**
 * Tanggraeber (Aasgaenger, neutral, Strand, docs/fremde/02-wesen.md). Ein gedrungener Aasfresser, der Strandgut durchwuehlt.
 * <ul>
 *     <li>Graben: Alle {@link #GRAB_PAUSE_MIN} bis {@link #GRAB_PAUSE_MAX} Ticks graebt er, wenn er auf Sand oder Kies steht und kein
 *     Ziel hat. Nach {@link #GRAB_DAUER} Ticks laesst er einen Fund liegen ({@link #fund}): meist Tang, Knochen oder Faden, selten
 *     Eisen- oder Goldklumpen, Prismarin oder eine Nautilusschale (Startwerte).</li>
 *     <li>Neutral: wehrt sich mit Bissen.</li>
 * </ul>
 */
public class Tanggraeber extends NeutralesWesen
{
    public static final int GRAB_PAUSE_MIN = 600;
    public static final int GRAB_PAUSE_MAX = 1200;
    public static final int GRAB_DAUER = 20;
    private static final RawAnimation GRABEN = RawAnimation.begin().thenPlay("attack.graben");
    /** Fundliste: Gegenstand und Gewicht. */
    private static final Object[][] FUNDE = {{Items.KELP, 30}, {Items.BONE, 20}, {Items.STRING, 14}, {Items.SEAGRASS, 10}, {Items.IRON_NUGGET, 10},
            {Items.GOLD_NUGGET, 6}, {Items.PRISMARINE_SHARD, 5}, {Items.PRISMARINE_CRYSTALS, 3}, {Items.NAUTILUS_SHELL, 2}};
    private int grabPause = GRAB_PAUSE_MIN;
    private int graebt;
    private boolean unterwegs;

    public Tanggraeber(final EntityType<? extends Tanggraeber> type, final Level level)
    {
        super(type, level);
        xpReward = 4;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 16).add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.ATTACK_DAMAGE, 3).add(Attributes.FOLLOW_RANGE, 16);
    }

    @Override
    protected void registerGoals()
    {
        super.registerGoals();
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
    }

    /** Ob er hier graben kann: Sand oder Kies unter den Pfoten. */
    public boolean grabgrund()
    {
        final BlockState unten = level().getBlockState(blockPosition().below());
        return unten.is(BlockTags.SAND) || unten.is(net.minecraft.world.level.block.Blocks.GRAVEL);
    }

    /** Ein zufaelliger Fund nach den Gewichten. */
    public static ItemStack fund(final net.minecraft.util.RandomSource zufall)
    {
        int summe = 0;
        for (final Object[] f : FUNDE)
        {
            summe += (Integer) f[1];
        }
        int wurf = zufall.nextInt(summe);
        for (final Object[] f : FUNDE)
        {
            wurf -= (Integer) f[1];
            if (wurf < 0)
            {
                return new ItemStack((Item) f[0]);
            }
        }
        return new ItemStack(Items.KELP);
    }

    /** Geht zu einer sandigen Stelle am Wasser, wenn eine in der Naehe ist. */
    private boolean strandgut(final ServerLevel level)
    {
        for (int i = 0; i < 24; i++)
        {
            final BlockPos p = blockPosition().offset(getRandom().nextInt(17) - 8, getRandom().nextInt(5) - 2, getRandom().nextInt(17) - 8);
            final BlockState unten = level.getBlockState(p.below());
            if ((unten.is(BlockTags.SAND) || unten.is(net.minecraft.world.level.block.Blocks.GRAVEL)) && Strandlaeufer.wasserlinie(level, p))
            {
                return getNavigation().moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 1.0);
            }
        }
        return false;
    }

    /** Beginnt zu graben, wenn er kann. */
    public boolean grabenBeginnen()
    {
        if (graebt > 0 || getTarget() != null || !grabgrund())
        {
            return false;
        }
        graebt = GRAB_DAUER;
        getNavigation().stop();
        triggerAnim("ausloeser", "graben");
        return true;
    }

    public boolean graebt()
    {
        return graebt > 0;
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        if (!(level() instanceof ServerLevel sl))
        {
            return;
        }
        if (graebt > 0)
        {
            getNavigation().stop();
            if (graebt % 4 == 0)
            {
                sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level().getBlockState(blockPosition().below())),
                        getX(), getY() + 0.1, getZ(), 6, 0.3, 0.1, 0.3, 0.1);
            }
            if (--graebt == 0)
            {
                spawnAtLocation(fund(getRandom()));
            }
            return;
        }
        if (--grabPause <= 0)
        {
            if (!unterwegs && getTarget() == null && strandgut(sl))
            {
                // Erst zur Wasserlinie, wo das Strandgut liegt, und dort graben
                unterwegs = true;
                grabPause = 80;
                return;
            }
            unterwegs = false;
            grabPause = GRAB_PAUSE_MIN + getRandom().nextInt(GRAB_PAUSE_MAX - GRAB_PAUSE_MIN);
            grabenBeginnen();
        }
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putInt("GrabPause", grabPause);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        grabPause = tag.contains("GrabPause") ? tag.getInt("GrabPause") : GRAB_PAUSE_MIN;
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        Animationen.laufenUndAngriff(this, controllers, DefaultAnimations.ATTACK_BITE);
        controllers.add(Animationen.ausloeser(this, "graben", GRABEN));
    }
}
