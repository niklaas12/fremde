package fantasyserver.fremde.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.constant.DefaultAnimations;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Frostmotte (verborgene Art, Ring 2, kalte und verschneite Biome, Winter, nachts, passiv). Eine grosse weisse Motte.
 * <ul>
 *     <li>Fliegt zur naechsten Lichtquelle (ab Licht {@link #MIN_LICHT}) in {@link #SUCH_RADIUS} Bloecken und umkreist sie.</li>
 *     <li>Kommt ein Spieler ohne zu schleichen auf {@link #SCHEU} Bloecke heran, flattert sie davon.</li>
 *     <li>Beute: Reifstaub (Zutat der Reiflaterne).</li>
 * </ul>
 */
public class Frostmotte extends PathfinderMob implements GeoEntity, SeltenesWesen
{
    public static final int SUCH_RADIUS = 12;
    public static final int MIN_LICHT = 10;
    public static final double SCHEU = 5;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final Verweilen verweilen = new Verweilen();
    private BlockPos licht;
    private double winkel;
    private int fluchtTicks;
    private Vec3 fluchtZiel;

    public Frostmotte(final EntityType<? extends Frostmotte> type, final Level level)
    {
        super(type, level);
        moveControl = new Vogelflug.Flattern(this);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 4).add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.FLYING_SPEED, 0.5);
    }

    @Override
    protected PathNavigation createNavigation(final Level level)
    {
        final FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        return nav;
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(6, new Vogelflug.Umherflattern(this, 30));
    }

    /**
     * Naechste Lichtquelle in {@link #SUCH_RADIUS} Bloecken (Licht des Blocks selbst, nicht Tageslicht).
     */
    public BlockPos sucheLicht()
    {
        final BlockPos hier = blockPosition();
        BlockPos best = null;
        double abstand = Double.MAX_VALUE;
        for (final BlockPos p : BlockPos.betweenClosed(hier.offset(-SUCH_RADIUS, -4, -SUCH_RADIUS), hier.offset(SUCH_RADIUS, 4, SUCH_RADIUS)))
        {
            final BlockState s = level().getBlockState(p);
            if (s.getLightEmission(level(), p) >= MIN_LICHT)
            {
                final double d = p.distSqr(hier);
                if (d < abstand)
                {
                    abstand = d;
                    best = p.immutable();
                }
            }
        }
        return best;
    }

    public BlockPos licht()
    {
        return licht;
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        if (verweilen.tick(this))
        {
            SeltenesWesen.weiterziehen(this);
            return;
        }
        if (fluchtTicks > 0)
        {
            fluchtTicks--;
            if (fluchtZiel != null)
            {
                // Die Steuerung vergisst sein Ziel nach jedem Tick: ohne Erneuern stuende sie nach einem Ruck in der Luft
                getMoveControl().setWantedPosition(fluchtZiel.x, fluchtZiel.y, fluchtZiel.z, 1.6);
            }
            return;
        }
        final Player nah = level().getNearestPlayer(getX(), getY(), getZ(), SCHEU, e -> e instanceof Player p && Mondhirsch.verscheucht(p));
        if (nah != null)
        {
            fliehen(nah.position());
            return;
        }
        if (tickCount % 40 == 0)
        {
            licht = sucheLicht();
        }
        if (licht != null)
        {
            winkel += 0.08;
            getMoveControl().setWantedPosition(licht.getX() + 0.5 + Math.cos(winkel) * 1.6, licht.getY() + 1.2 + Math.sin(winkel * 0.7) * 0.4,
                    licht.getZ() + 0.5 + Math.sin(winkel) * 1.6, 0.8);
        }
    }

    /**
     * Flattert vom Spieler weg und schraeg nach oben.
     */
    public void fliehen(final Vec3 von)
    {
        final Vec3 weg = position().subtract(von).multiply(1, 0, 1).normalize().scale(10);
        fluchtZiel = new Vec3(getX() + weg.x, getY() + 4, getZ() + weg.z);
        getMoveControl().setWantedPosition(fluchtZiel.x, fluchtZiel.y, fluchtZiel.z, 1.6);
        getNavigation().stop();
        licht = null;
        fluchtTicks = 60;
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (level().isClientSide() && getRandom().nextInt(5) == 0)
        {
            level().addParticle(ParticleTypes.SNOWFLAKE, getRandomX(0.5), getY() + 0.2, getRandomZ(0.5), 0, -0.02, 0);
        }
    }

    @Override
    public boolean causeFallDamage(final float distanz, final float faktor, final DamageSource quelle)
    {
        return false;
    }

    @Override
    protected void checkFallDamage(final double y, final boolean amBoden, final BlockState zustand, final BlockPos pos)
    {
    }

    @Override
    public boolean removeWhenFarAway(final double abstand)
    {
        return false;
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        verweilen.speichern(tag);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        verweilen.laden(tag);
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return null;
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return SoundEvents.BAT_HURT;
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return SoundEvents.POWDER_SNOW_BREAK;
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new Bewegung<>(this, state -> state.setAndContinue(DefaultAnimations.FLY)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache()
    {
        return cache;
    }
}
