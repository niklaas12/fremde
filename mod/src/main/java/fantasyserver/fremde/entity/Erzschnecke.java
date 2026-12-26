package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.Optional;

/**
 * Erzschnecke (Wildnis, passiv, Tiefenwesen). Eine grosse Schnecke mit steinernem Haus, unter Tage.
 * <ul>
 *     <li>Ihre Schleimspur leuchtet alle paar Sekunden auf und zeigt die Richtung zur naechsten Erzader in 16 Bloecken.</li>
 *     <li>Sie kriecht langsam zur Ader, frisst aber nichts ab.</li>
 *     <li>Ihr Haus enthaelt Erzkruemel (Beute: Nuggets und etwas Rohkupfer).</li>
 * </ul>
 */
public class Erzschnecke extends PathfinderMob implements GeoEntity, Variantentraeger
{
    public static final int SUCH_RADIUS = 16;
    public static final int SPUR_INTERVALL = 60;
    /** Kristallschnecke (seltene Art): zeigt zu Diamant, Smaragd und Amethyst statt zu gewoehnlichem Erz. */
    public static final String KRISTALLSCHNECKE = "kristallschnecke";
    private static final net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block> KRISTALLE =
            net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BLOCK, fantasyserver.fremde.Fremde.id("kristalle"));
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private BlockPos ader;
    private BlockPos gesuchtAb;
    private int suchTick = -1000;

    private static final net.minecraft.network.syncher.EntityDataAccessor<String> VARIANTE =
            net.minecraft.network.syncher.SynchedEntityData.defineId(Erzschnecke.class, net.minecraft.network.syncher.EntityDataSerializers.STRING);

    @Override
    protected void defineSynchedData(final net.minecraft.network.syncher.SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(VARIANTE, "");
    }

    @Override
    public String variante()
    {
        return entityData.get(VARIANTE);
    }

    @Override
    public void setzeVariante(final String variante)
    {
        entityData.set(VARIANTE, variante == null ? "" : variante);
    }

    @Override
    protected net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.LootTable> getDefaultLootTable()
    {
        return Varianten.loot(this, super.getDefaultLootTable());
    }

    @Override
    public void addAdditionalSaveData(final net.minecraft.nbt.CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putString("Variante", variante());
    }

    @Override
    public void readAdditionalSaveData(final net.minecraft.nbt.CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        setzeVariante(tag.getString("Variante"));
    }

    public Erzschnecke(final EntityType<? extends Erzschnecke> type, final Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.08)
                .add(Attributes.ARMOR, 10).add(Attributes.KNOCKBACK_RESISTANCE, 0.6);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 1.0, 0.02f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    /**
     * Gesuchte Bloecke: Erz, bei der Kristallschnecke nur Kristalle (Block-Tag fremde:kristalle).
     */
    public boolean zielBlock(final net.minecraft.world.level.block.state.BlockState state)
    {
        return KRISTALLSCHNECKE.equals(variante()) ? state.is(KRISTALLE) : state.is(Tags.Blocks.ORES);
    }

    /**
     * Naechste Erzader in 16 Bloecken. Gesucht wird neu, wenn sie sich mehr als 4 Bloecke bewegt hat, die Ader weg ist
     * oder sie seit 10 Sekunden keine Ader kennt.
     */
    public Optional<BlockPos> naechsteAder()
    {
        final BlockPos hier = blockPosition();
        if (ader != null && !zielBlock(level().getBlockState(ader)))
        {
            ader = null;
            gesuchtAb = null;
        }
        if (gesuchtAb == null || gesuchtAb.distSqr(hier) > 16 || ader == null && tickCount - suchTick >= 200)
        {
            gesuchtAb = hier;
            suchTick = tickCount;
            ader = null;
            double best = Double.MAX_VALUE;
            for (final BlockPos p : BlockPos.betweenClosed(hier.offset(-SUCH_RADIUS, -SUCH_RADIUS, -SUCH_RADIUS), hier.offset(SUCH_RADIUS, SUCH_RADIUS, SUCH_RADIUS)))
            {
                if (zielBlock(level().getBlockState(p)))
                {
                    final double d = p.distSqr(hier);
                    if (d < best && d <= SUCH_RADIUS * SUCH_RADIUS)
                    {
                        best = d;
                        ader = p.immutable();
                    }
                }
            }
        }
        return Optional.ofNullable(ader);
    }

    /**
     * Laesst die Spur aufleuchten: eine kurze Linie leuchtender Partikel am Boden in Richtung der Ader.
     *
     * @return die Richtung (normiert) oder leer, wenn keine Ader in Reichweite ist
     */
    public Optional<Vec3> spur(final ServerLevel level)
    {
        final Optional<BlockPos> a = naechsteAder();
        if (a.isEmpty())
        {
            return Optional.empty();
        }
        final Vec3 ziel = Vec3.atCenterOf(a.get());
        final Vec3 richtung = ziel.subtract(position()).normalize();
        for (int i = 1; i <= 6; i++)
        {
            final Vec3 p = position().add(richtung.scale(i * 0.5));
            level.sendParticles(ParticleTypes.GLOW, p.x, getY() + 0.1, p.z, 2, 0.05, 0.02, 0.05, 0.0);
        }
        level.playSound(null, blockPosition(), FremdeSounds.ERZSCHNECKE_SPUR.get(), SoundSource.NEUTRAL, 0.5f, 1f);
        return Optional.of(richtung);
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        if (tickCount % SPUR_INTERVALL == 0 && level() instanceof ServerLevel sl)
        {
            spur(sl).ifPresent(r -> {
                if (ader != null && ader.distSqr(blockPosition()) > 9 && !getNavigation().isInProgress())
                {
                    getNavigation().moveTo(ader.getX() + 0.5, ader.getY(), ader.getZ() + 0.5, 1.0);
                }
            });
        }
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return FremdeSounds.ERZSCHNECKE_RUF.get();
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.ERZSCHNECKE_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.ERZSCHNECKE_TOD.get();
    }

    @Override
    public int getAmbientSoundInterval()
    {
        return 300;
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        Animationen.laufenUndAngriff(this, controllers, null);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache()
    {
        return cache;
    }
}
