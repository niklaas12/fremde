package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Grabwuehler (Wildnis, neutral, Aasgaenger). Dachsartig, nachts in Badlands und Savanne.
 * <ul>
 *     <li>Graebt nachts nach Knochen (nur Animation, keine Blockaenderung). Manchmal bleibt Knochenmehl liegen.</li>
 *     <li>Frisst liegen gebliebenes Fleisch.</li>
 *     <li>Beute: Knochenmehl, selten ein Fossilsplitter (Dekoration, im Bestiarium als Fund vermerkt).</li>
 * </ul>
 */
public class Grabwuehler extends NeutralesWesen
{
    public static final int GRABEN_TICKS = 60;
    public static final double FUTTER_RADIUS = 12.0;
    private static final RawAnimation GRABEN = RawAnimation.begin().thenPlay("misc.graben");

    public Grabwuehler(final EntityType<? extends Grabwuehler> type, final Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 18).add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.ARMOR, 2).add(Attributes.FOLLOW_RANGE, 16);
    }

    @Override
    protected void registerGoals()
    {
        super.registerGoals();
        goalSelector.addGoal(3, new FressenGoal());
        goalSelector.addGoal(4, new GrabenGoal());
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.9));
    }

    /**
     * Frisst ein liegendes Stueck Fleisch (eins vom Stapel) und heilt sich.
     *
     * @return ob gefressen
     */
    public boolean frissFleisch(final ItemEntity stueck)
    {
        if (!stueck.isAlive() || !stueck.getItem().is(ItemTags.MEAT))
        {
            return false;
        }
        stueck.getItem().shrink(1);
        if (stueck.getItem().isEmpty())
        {
            stueck.discard();
        }
        heal(4f);
        level().playSound(null, blockPosition(), FremdeSounds.GRABWUEHLER_FRESSEN.get(), SoundSource.NEUTRAL, 1f, 1f);
        return true;
    }

    /**
     * Ende einer Grabung: Mit 1 zu 3 bleibt Knochenmehl liegen.
     *
     * @return der Fund oder leer
     */
    public ItemStack grabungBeenden(final boolean fund)
    {
        if (!fund)
        {
            return ItemStack.EMPTY;
        }
        final ItemStack stack = new ItemStack(getRandom().nextInt(4) == 0 ? Items.BONE : Items.BONE_MEAL);
        spawnAtLocation(stack.copy());
        return stack;
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return FremdeSounds.GRABWUEHLER_RUF.get();
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.GRABWUEHLER_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.GRABWUEHLER_TOD.get();
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        Animationen.laufenUndAngriff(this, controllers, DefaultAnimations.ATTACK_BITE);
        controllers.add(Animationen.ausloeser(this, "graben", GRABEN));
    }

    /** Geht zu liegendem Fleisch in 12 Bloecken und frisst es. */
    private class FressenGoal extends Goal
    {
        /** So viele Takte (je 2 Ticks) versucht er, ein Stueck zu erreichen. */
        private static final int AUFGEBEN = 100;
        private final Set<UUID> unerreichbar = new HashSet<>();
        private ItemEntity ziel;
        private int suche;
        private int zeit;

        FressenGoal()
        {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse()
        {
            // Eigener Zaehler: Goals laufen nur jeden zweiten Tick, ein Takt nach tickCount traefe bei der Haelfte aller Tiere nie
            if (--suche > 0 || getTarget() != null)
            {
                return false;
            }
            suche = 10;
            final List<ItemEntity> liste = level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(FUTTER_RADIUS),
                    i -> i.getItem().is(ItemTags.MEAT) && !unerreichbar.contains(i.getUUID()));
            ziel = liste.isEmpty() ? null : liste.getFirst();
            if (ziel == null && !unerreichbar.isEmpty())
            {
                // Nichts anderes da: spaeter noch einmal versuchen
                unerreichbar.clear();
                suche = AUFGEBEN;
            }
            return ziel != null;
        }

        @Override
        public boolean canContinueToUse()
        {
            return ziel != null && ziel.isAlive() && getTarget() == null && zeit > 0;
        }

        @Override
        public void start()
        {
            zeit = AUFGEBEN;
        }

        @Override
        public void tick()
        {
            if (distanceToSqr(ziel) < 2.0)
            {
                frissFleisch(ziel);
                ziel = null;
                return;
            }
            if (zeit-- % 5 == 0)
            {
                getNavigation().moveTo(ziel, 1.0);
            }
        }

        @Override
        public void stop()
        {
            if (ziel != null && zeit <= 0)
            {
                unerreichbar.add(ziel.getUUID());
            }
            ziel = null;
            getNavigation().stop();
        }
    }

    /** Nachts: haelt an und graebt 3 Sekunden (nur Animation und Partikel). */
    private class GrabenGoal extends Goal
    {
        private int zeit;

        GrabenGoal()
        {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse()
        {
            return getTarget() == null && !level().isDay() && onGround() && getRandom().nextInt(300) == 0;
        }

        /** {@link #GRABEN_TICKS} zaehlt echte Ticks, passend zur Animation. */
        @Override
        public boolean requiresUpdateEveryTick()
        {
            return true;
        }

        @Override
        public void start()
        {
            zeit = GRABEN_TICKS;
            getNavigation().stop();
            triggerAnim("ausloeser", "graben");
        }

        @Override
        public boolean canContinueToUse()
        {
            return zeit > 0 && getTarget() == null;
        }

        @Override
        public void tick()
        {
            zeit--;
            if (zeit % 15 == 0 && level() instanceof ServerLevel sl)
            {
                sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level().getBlockState(blockPosition().below())),
                        getX(), getY() + 0.1, getZ(), 8, 0.3, 0.1, 0.3, 0.05);
                level().playSound(null, blockPosition(), FremdeSounds.GRABWUEHLER_GRABEN.get(), SoundSource.NEUTRAL, 0.7f, 1f);
            }
            if (zeit == 0)
            {
                grabungBeenden(getRandom().nextInt(3) == 0);
            }
        }
    }
}
