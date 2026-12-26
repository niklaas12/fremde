package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.spawn.Spawner;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Strohwaechter (verborgene Art, Ring 1, Ebene, Herbst, Daemmerung, neutral). Eine lebendige Vogelscheuche: steht reglos
 * auf dem Feld und dreht nur den Kopf. Wer sie angreift, wird mit Kraehen beworfen: Sie ruft Aschkraehen, die den
 * Angreifer verfolgen (hoechstens alle 10 Sekunden, hoechstens 6 Kraehen um sie herum).
 * Beute: Strohwaechterkopf.
 */
public class Strohwaechter extends PathfinderMob implements GeoEntity, SeltenesWesen
{
    public static final int RUF_ABKLINGEN = 200;
    public static final int KRAEHEN_MAX = 6;
    private static final RawAnimation RUFEN = RawAnimation.begin().thenPlay("attack.cast");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final Verweilen verweilen = new Verweilen();
    private int rufAbklingen;

    public Strohwaechter(final EntityType<? extends Strohwaechter> type, final Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 30).add(Attributes.MOVEMENT_SPEED, 0.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 16f, 1f));
        goalSelector.addGoal(2, new RandomLookAroundGoal(this));
    }

    /** Nur der Kopf dreht sich. Sonst zieht der Koerper nach, sobald der Kopf einen Moment stillsteht. */
    @Override
    protected BodyRotationControl createBodyControl()
    {
        return new BodyRotationControl(this)
        {
            @Override
            public void clientTick()
            {
                yBodyRot = getYRot();
            }
        };
    }

    @Override
    public boolean isPushable()
    {
        return false;
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean getroffen = super.hurt(quelle, menge);
        if (getroffen && isAlive() && level() instanceof ServerLevel level && quelle.getEntity() instanceof LivingEntity angreifer
                && !(angreifer instanceof Aschkraehe) && canAttack(angreifer))
        {
            rufeKraehen(level, angreifer);
        }
        return getroffen;
    }

    /**
     * @return Anzahl gerufener Kraehen
     */
    public int rufeKraehen(final ServerLevel level, final LivingEntity angreifer)
    {
        if (rufAbklingen > 0)
        {
            return 0;
        }
        rufAbklingen = RUF_ABKLINGEN;
        final int da = level.getEntitiesOfClass(Aschkraehe.class, getBoundingBox().inflate(24)).size();
        int n = 0;
        for (int i = 0; i < 3 && da + n < KRAEHEN_MAX; i++)
        {
            final BlockPos p = blockPosition().offset(getRandom().nextInt(7) - 3, 2 + getRandom().nextInt(2), getRandom().nextInt(7) - 3);
            final Mob kraehe = Spawner.spawne(level, FremdeEntities.ASCHKRAEHEN.get(), p, MobSpawnType.MOB_SUMMONED);
            if (kraehe != null)
            {
                kraehe.setTarget(angreifer);
                n++;
            }
        }
        level.playSound(null, blockPosition(), FremdeSounds.KRAEHE_RUF.get(), SoundSource.NEUTRAL, 1.5f, 0.6f);
        triggerAnim("ausloeser", "rufen");
        return n;
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (rufAbklingen > 0)
        {
            rufAbklingen--;
        }
        if (verweilen.tick(this))
        {
            SeltenesWesen.weiterziehen(this);
        }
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
        return SoundEvents.GRASS_HIT;
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return SoundEvents.GRASS_BREAK;
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        Animationen.laufenUndAngriff(this, controllers, null);
        controllers.add(Animationen.ausloeser(this, "rufen", RUFEN));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache()
    {
        return cache;
    }
}
