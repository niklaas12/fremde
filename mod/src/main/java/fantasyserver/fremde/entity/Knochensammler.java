package fantasyserver.fremde.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.constant.DefaultAnimations;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Knochensammler (Grenzland, neutral). Sammelt liegende Gegenstaende aus der Welt ein (nie aus Inventaren).
 * Beim Tod laesst er alles fallen. Solange er Beute traegt, despawnt er nicht.
 * <p>
 * Nest: Kurz nach dem Spawn legt er 6 bis 16 Bloecke entfernt einen Knochenhort an (nie in Zivilisation, nie naeher als 32 Bloecke
 * an einem anderen Hort). Ab 3 Gegenstaenden traegt er seine Beute dorthin. Der Hort haengt nicht an der Spielregel mobGriefing: Er ersetzt nur Luft und
 * Gras in der Wildnis, und ohne ihn faende die Einladung des Koenigs kein Ziel.
 */
public class Knochensammler extends NeutralesWesen
{
    public static final int PLAETZE = 9;
    public static final int ABLIEFERN_AB = 3;
    public static final int HORT_ABSTAND = 32;
    private final List<ItemStack> beute = new ArrayList<>();
    private BlockPos nest;
    private boolean nestVersucht;

    public Knochensammler(final EntityType<? extends Knochensammler> type, final Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.FOLLOW_RANGE, 20);
    }

    @Override
    protected void registerGoals()
    {
        super.registerGoals();
        goalSelector.addGoal(3, new NestGoal());
        goalSelector.addGoal(4, new SammelnGoal());
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.9));
    }

    public List<ItemStack> beute()
    {
        return beute;
    }

    /**
     * Legt einen Gegenstand in den Sack.
     *
     * @return true, wenn alles aufgenommen wurde
     */
    public boolean nimm(final ItemEntity item)
    {
        if (beute.size() >= PLAETZE || item.isRemoved())
        {
            return false;
        }
        beute.add(item.getItem().copy());
        item.discard();
        level().playSound(null, blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.HOSTILE, 0.6f, 0.7f);
        return true;
    }

    public BlockPos nest()
    {
        return nest;
    }

    public void setzeNest(final BlockPos pos)
    {
        nest = pos;
        nestVersucht = true;
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        if (!nestVersucht && tickCount > 20)
        {
            nestVersucht = true;
            nest = nestAnlegen((ServerLevel) level(), blockPosition(), getRandom()).orElse(null);
        }
    }

    /**
     * Sucht eine freie Stelle und legt dort einen Knochenhort an.
     */
    public static java.util.Optional<BlockPos> nestAnlegen(final ServerLevel level, final BlockPos mitte, final net.minecraft.util.RandomSource zufall)
    {
        for (int i = 0; i < 16; i++)
        {
            final double winkel = zufall.nextDouble() * Math.PI * 2;
            final double abstand = 6 + zufall.nextDouble() * 10;
            final BlockPos xz = BlockPos.containing(mitte.getX() + Math.cos(winkel) * abstand, mitte.getY(), mitte.getZ() + Math.sin(winkel) * abstand);
            if (!level.isLoaded(xz))
            {
                continue;
            }
            final BlockPos p = level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, xz);
            if (nestPasst(level, p))
            {
                level.setBlock(p, fantasyserver.fremde.inhalt.FremdeItems.KNOCHENHORT.get().defaultBlockState(), 3);
                net.minecraft.world.RandomizableContainer.setBlockEntityLootTable(level, zufall, p,
                        fantasyserver.fremde.inhalt.KnochenhortBlockEntity.LOOT);
                return java.util.Optional.of(p);
            }
        }
        return java.util.Optional.empty();
    }

    public static boolean nestPasst(final ServerLevel level, final BlockPos p)
    {
        return level.getBlockState(p).canBeReplaced() && level.getFluidState(p).isEmpty()
                && level.getBlockState(p.below()).isFaceSturdy(level, p.below(), net.minecraft.core.Direction.UP)
                && fantasyserver.fremde.zivil.Zivilisation.grad(level, p) <= 0 && !hortInNaehe(level, p, HORT_ABSTAND);
    }

    public static boolean hortInNaehe(final ServerLevel level, final BlockPos p, final int radius)
    {
        final int r = (radius >> 4) + 1;
        final int cx = p.getX() >> 4;
        final int cz = p.getZ() >> 4;
        for (int x = cx - r; x <= cx + r; x++)
        {
            for (int z = cz - r; z <= cz + r; z++)
            {
                final net.minecraft.world.level.chunk.LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null)
                {
                    continue;
                }
                for (final net.minecraft.world.level.block.entity.BlockEntity be : chunk.getBlockEntities().values())
                {
                    if (be instanceof fantasyserver.fremde.inhalt.KnochenhortBlockEntity && be.getBlockPos().closerThan(p, radius))
                    {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /**
     * Legt die Beute im Hort ab. Was nicht passt, behaelt er.
     *
     * @return false, wenn der Hort nicht mehr da ist
     */
    public boolean ablegen()
    {
        if (nest == null || !(level().getBlockEntity(nest) instanceof fantasyserver.fremde.inhalt.KnochenhortBlockEntity hort))
        {
            nest = null;
            return false;
        }
        final List<ItemStack> rest = new ArrayList<>();
        for (final ItemStack s : beute)
        {
            final ItemStack r = hort.einlagern(s);
            if (!r.isEmpty())
            {
                rest.add(r);
            }
        }
        beute.clear();
        beute.addAll(rest);
        level().playSound(null, nest, SoundEvents.BONE_BLOCK_PLACE, SoundSource.HOSTILE, 0.8f, 0.8f);
        return true;
    }

    @Override
    public boolean requiresCustomPersistence()
    {
        return !beute.isEmpty() || super.requiresCustomPersistence();
    }

    @Override
    protected void dropCustomDeathLoot(final ServerLevel level, final DamageSource quelle, final boolean vonSpieler)
    {
        super.dropCustomDeathLoot(level, quelle, vonSpieler);
        beute.forEach(this::spawnAtLocation);
        beute.clear();
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        final HolderLookup.Provider p = registryAccess();
        final ListTag liste = new ListTag();
        beute.forEach(s -> liste.add(s.save(p)));
        tag.put("Beute", liste);
        if (nest != null)
        {
            tag.put("Nest", net.minecraft.nbt.NbtUtils.writeBlockPos(nest));
        }
        tag.putBoolean("NestVersucht", nestVersucht);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        beute.clear();
        final ListTag liste = tag.getList("Beute", Tag.TAG_COMPOUND);
        for (int i = 0; i < liste.size(); i++)
        {
            ItemStack.parse(registryAccess(), liste.getCompound(i)).ifPresent(beute::add);
        }
        nest = net.minecraft.nbt.NbtUtils.readBlockPos(tag, "Nest").orElse(null);
        nestVersucht = tag.getBoolean("NestVersucht");
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getAmbientSound()
    {
        return fantasyserver.fremde.inhalt.FremdeSounds.KNOCHENSAMMLER_RUF.get();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getHurtSound(final net.minecraft.world.damagesource.DamageSource quelle)
    {
        return fantasyserver.fremde.inhalt.FremdeSounds.KNOCHENSAMMLER_SCHMERZ.get();
    }

    @Override
    protected net.minecraft.sounds.SoundEvent getDeathSound()
    {
        return fantasyserver.fremde.inhalt.FremdeSounds.KNOCHENSAMMLER_TOD.get();
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        Animationen.laufenUndAngriff(this, controllers, DefaultAnimations.ATTACK_SWING);
    }

    /**
     * Traegt die Beute ab {@link #ABLIEFERN_AB} Gegenstaenden ins Nest.
     */
    private class NestGoal extends Goal
    {
        /** Nach so vielen Takten (je 2 Ticks) gibt er einen Weg auf und wartet ebenso lange bis zum naechsten Versuch. */
        private static final int AUFGEBEN = 600;
        private int zeit;
        private int pause;

        NestGoal()
        {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse()
        {
            if (pause > 0)
            {
                pause--;
                return false;
            }
            return nest != null && beute.size() >= ABLIEFERN_AB && getTarget() == null;
        }

        @Override
        public boolean canContinueToUse()
        {
            return nest != null && !beute.isEmpty() && getTarget() == null && zeit > 0;
        }

        @Override
        public void start()
        {
            zeit = AUFGEBEN;
            getNavigation().moveTo(nest.getX() + 0.5, nest.getY(), nest.getZ() + 0.5, 1.0);
        }

        @Override
        public void tick()
        {
            zeit--;
            if (nest.closerToCenterThan(position(), 2.5))
            {
                if (!ablegen() || !beute.isEmpty())
                {
                    // Hort weg oder voll: Beute behalten und nicht mehr hinlaufen
                    nest = null;
                }
            }
            else if (zeit % 10 == 0 && getNavigation().isDone())
            {
                getNavigation().moveTo(nest.getX() + 0.5, nest.getY(), nest.getZ() + 0.5, 1.0);
            }
        }

        @Override
        public void stop()
        {
            if (zeit <= 0)
            {
                pause = AUFGEBEN;
            }
            getNavigation().stop();
        }
    }

    /**
     * Geht zum naechsten liegenden Gegenstand in 12 Bloecken und hebt ihn auf.
     */
    private class SammelnGoal extends Goal
    {
        /** So viele Takte (je 2 Ticks) versucht er, einen Gegenstand zu erreichen. */
        private static final int AUFGEBEN = 100;
        private final Set<UUID> unerreichbar = new HashSet<>();
        private ItemEntity ziel;
        private int suche;
        private int zeit;

        SammelnGoal()
        {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse()
        {
            // Eigener Zaehler: Goals laufen nur jeden zweiten Tick, ein Takt nach tickCount traefe bei der Haelfte aller Tiere nie
            if (--suche > 0 || beute.size() >= PLAETZE || getTarget() != null)
            {
                return false;
            }
            suche = 5;
            final List<ItemEntity> items = level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(12),
                    i -> i.isAlive() && !i.getItem().isEmpty() && !i.hasPickUpDelay() && !unerreichbar.contains(i.getUUID()));
            ziel = items.stream().min((a, b) -> Double.compare(distanceToSqr(a), distanceToSqr(b))).orElse(null);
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
            return ziel != null && ziel.isAlive() && beute.size() < PLAETZE && getTarget() == null && zeit > 0;
        }

        @Override
        public void start()
        {
            zeit = AUFGEBEN;
            getNavigation().moveTo(ziel, 1.1);
        }

        @Override
        public void tick()
        {
            zeit--;
            if (distanceToSqr(ziel) < 2.5)
            {
                nimm(ziel);
                ziel = null;
            }
            else if (getNavigation().isDone())
            {
                getNavigation().moveTo(ziel, 1.1);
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
}
