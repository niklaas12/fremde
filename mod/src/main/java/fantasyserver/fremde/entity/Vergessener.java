package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeSounds;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.VanillaGameEvent;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Vergessener (Das Vergessen, feindlich, Alte Erbauer): laenger als ein Enderman und ohne Augen. Er hoert ({@link #onGeraeusch}).
 * <ul>
 *     <li>Schritte, Bloecke, Tueren und aufschlagende Geschosse locken ihn an, das juengste Geraeusch zaehlt. Wer schleicht, macht keins.</li>
 *     <li>Wo es war, fegt er mit beiden Armen ueber den Boden. Danach bleibt er stehen und lauscht.</li>
 *     <li>Er hat nie ein Ziel, nur eine Stelle: Ein Schneeball in die andere Richtung schickt ihn fort.</li>
 * </ul>
 */
public class Vergessener extends Monster implements GeoEntity, FremdWesen
{
    public static final int AUSHOLEN = 14;
    public static final double FEGT = 4.2;
    public static final int LAUSCHEN = 60;
    /** So lange merkt er sich eine Stelle. */
    public static final int MERKT = 160;
    private static final double DA = 2.6;
    private static final RawAnimation LAUSCHT = RawAnimation.begin().thenLoop("misc.lauschen");
    private static final RawAnimation TASTET = RawAnimation.begin().thenPlay("attack.tasten");
    private static final EntityDataAccessor<Boolean> STILL = SynchedEntityData.defineId(Vergessener.class, EntityDataSerializers.BOOLEAN);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private Vec3 spur;
    private int seit;
    private int holtAus;
    private int lauscht;
    private int pause;

    public Vergessener(final EntityType<? extends Vergessener> type, final Level level)
    {
        super(type, level);
        xpReward = 15;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 60).add(Attributes.ATTACK_DAMAGE, 11).add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6).add(Attributes.FOLLOW_RANGE, 32).add(Attributes.STEP_HEIGHT, 1.6).add(Attributes.ATTACK_KNOCKBACK, 1);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(STILL, false);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new DemGeraeuschNach());
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.55));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    // ---------------------------------------------------------------- Hoeren

    /** Wie weit man das hoert (Bloecke), 0 fuer nichts. */
    public static double weite(final Holder<GameEvent> was, final Entity wer)
    {
        if (was.is(GameEvent.STEP) || was.is(GameEvent.HIT_GROUND) || was.is(GameEvent.SWIM))
        {
            return wer.isSteppingCarefully() ? 0 : wer.isSprinting() || was.is(GameEvent.HIT_GROUND) ? 22 : 14;
        }
        if (was.is(GameEvent.BLOCK_PLACE) || was.is(GameEvent.BLOCK_DESTROY) || was.is(GameEvent.EXPLODE) || was.is(GameEvent.BLOCK_OPEN) || was.is(GameEvent.BLOCK_CLOSE)
                || was.is(GameEvent.PROJECTILE_LAND) || was.is(GameEvent.NOTE_BLOCK_PLAY) || was.is(GameEvent.INSTRUMENT_PLAY))
        {
            return 26;
        }
        return was.is(GameEvent.EAT) || was.is(GameEvent.ELYTRA_GLIDE) || was.is(GameEvent.PROJECTILE_SHOOT) ? 12 : 0;
    }

    /** Alles, was ein Spieler tut oder wirft. Abgebrochene Ereignisse (Leise Sohlen) kommen hier nicht an. */
    public static void onGeraeusch(final VanillaGameEvent e)
    {
        if (!(e.getLevel() instanceof ServerLevel sl) || e.getCause() == null)
        {
            return;
        }
        final Entity wer = e.getCause();
        final Player p = wer instanceof Player q ? q : wer instanceof Projectile g && g.getOwner() instanceof Player q ? q : null;
        if (p == null || p.isSpectator() || p.hasInfiniteMaterials())
        {
            return;
        }
        final double weit = weite(e.getVanillaEvent(), wer);
        if (weit > 0)
        {
            final Vec3 wo = e.getEventPosition();
            sl.getEntitiesOfClass(Vergessener.class, AABB.ofSize(wo, 2 * weit, 2 * weit, 2 * weit), v -> v.isAlive() && v.distanceToSqr(wo) < weit * weit).forEach(v -> v.hoere(wo));
        }
    }

    /** Dort war etwas. Das juengste Geraeusch zaehlt. */
    public void hoere(final Vec3 wo)
    {
        if (holtAus > 0 || isNoAi())
        {
            return;
        }
        if (spur == null)
        {
            playSound(FremdeSounds.stimme(this, "gehoert"), 1.2f, 1f);
        }
        spur = wo;
        seit = 0;
        still(0);
    }

    public Vec3 spur()
    {
        return spur;
    }

    public boolean lauscht()
    {
        return entityData.get(STILL);
    }

    public boolean holtAus()
    {
        return holtAus > 0;
    }

    private void still(final int ticks)
    {
        lauscht = ticks;
        entityData.set(STILL, ticks > 0);
    }

    @Override
    public boolean isImmobile()
    {
        return super.isImmobile() || holtAus > 0 || lauscht > 0;
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (!(level() instanceof ServerLevel sl) || isNoAi() || !isAlive())
        {
            return;
        }
        pause = Math.max(0, pause - 1);
        if (lauscht > 0 && --lauscht == 0)
        {
            still(0);
        }
        if (holtAus > 0)
        {
            if (--holtAus == 0)
            {
                fege(sl);
            }
            return;
        }
        if (spur != null && ++seit > MERKT)
        {
            spur = null;
        }
        if (spur == null && lauscht == 0 && random.nextInt(240) == 0)
        {
            getNavigation().stop();
            still(LAUSCHEN);
        }
        if (pause == 0 && tickCount % 4 == 0)
        {
            // Wer ihn streift, den spuert er auch ohne Laut
            final Player p = sl.getNearestPlayer(getX(), getY(), getZ(), 2, true);
            if (p != null && !p.hasInfiniteMaterials() && getBoundingBox().inflate(0.35).intersects(p.getBoundingBox()))
            {
                taste(p.position());
            }
        }
    }

    // ---------------------------------------------------------------- Fegen

    /** Holt dorthin aus. */
    public void taste(final Vec3 wo)
    {
        holtAus = AUSHOLEN;
        spur = null;
        still(0);
        getNavigation().stop();
        final Vec3 hin = wo.subtract(position());
        if (hin.horizontalDistanceSqr() > 0.01)
        {
            final float w = (float) (Mth.atan2(hin.z, hin.x) * Mth.RAD_TO_DEG) - 90f;
            setYRot(w);
            yBodyRot = w;
            yHeadRot = w;
        }
        triggerAnim("ausloeser", "tasten");
        playSound(FremdeSounds.stimme(this, "tasten"), 1.2f, 0.8f);
    }

    private void fege(final ServerLevel sl)
    {
        pause = 20;
        final Vec3 vorn = Vec3.directionFromRotation(0, getYRot());
        LivingEntity getroffen = null;
        for (final LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(FEGT, 1, FEGT), e -> e != this && e.isAlive() && !(e instanceof FremdWesen) && !(e instanceof EnderMan)))
        {
            final Vec3 hin = e.position().subtract(position()).multiply(1, 0, 1);
            final double weit = hin.length() - e.getBbWidth() / 2;
            if (weit < FEGT && (weit < 1.2 || hin.normalize().dot(vorn) > 0.4) && hasLineOfSight(e) && doHurtTarget(e) && e instanceof Player)
            {
                getroffen = e;
            }
        }
        final Vec3 v = position().add(vorn.scale(2.4));
        sl.sendParticles(ParticleTypes.SWEEP_ATTACK, v.x, v.y + 0.5, v.z, 3, 0.8, 0.1, 0.8, 0);
        if (getroffen != null)
        {
            hoere(getroffen.position());
        }
        else
        {
            still(LAUSCHEN);
        }
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean ok = super.hurt(quelle, menge);
        if (ok && !level().isClientSide() && quelle.getEntity() instanceof LivingEntity wer && quelle.getSourcePosition() != null)
        {
            hoere(wer.position());
        }
        return ok;
    }

    /** Folgt dem letzten Geraeusch und fegt, wo es war. */
    private final class DemGeraeuschNach extends Goal
    {
        private Vec3 wohin;
        private int fest;

        DemGeraeuschNach()
        {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse()
        {
            return spur != null && holtAus == 0;
        }

        @Override
        public boolean requiresUpdateEveryTick()
        {
            return true;
        }

        @Override
        public void start()
        {
            wohin = null;
            fest = 0;
        }

        @Override
        public void stop()
        {
            getNavigation().stop();
        }

        @Override
        public void tick()
        {
            if (spur == null)
            {
                return;
            }
            getLookControl().setLookAt(spur.x, spur.y + 1, spur.z, 30, 30);
            if (spur.subtract(position()).horizontalDistance() < DA && Math.abs(spur.y - getY()) < 3.5)
            {
                if (pause == 0)
                {
                    taste(spur);
                }
                return;
            }
            if (wohin == null || wohin.distanceToSqr(spur) > 1 || getNavigation().isDone())
            {
                // Kommt er nicht hin (Leere, Mauer), fegt er vergebens ins Leere und lauscht
                if (wohin != null && getNavigation().isDone() && ++fest > 30)
                {
                    fest = 0;
                    taste(spur);
                    return;
                }
                wohin = spur;
                getNavigation().moveTo(spur.x, spur.y, spur.z, 1.35);
            }
        }
    }

    // ---------------------------------------------------------------- Klang und Bild

    @Override
    protected SoundEvent getAmbientSound()
    {
        return FremdeSounds.stimme(this, "ambient");
    }

    @Override
    public int getAmbientSoundInterval()
    {
        return 240;
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.stimme(this, "hurt");
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.stimme(this, "death");
    }

    /** Man hoert ihn nicht gehen. */
    @Override
    protected void playStepSound(final BlockPos pos, final net.minecraft.world.level.block.state.BlockState block)
    {
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new Bewegung<>(this, state -> state.setAndContinue(lauscht() ? LAUSCHT : !state.isMoving() ? DefaultAnimations.IDLE
                : walkAnimation.speed() > 0.7f ? DefaultAnimations.RUN : DefaultAnimations.WALK)));
        controllers.add(Animationen.ausloeser(this, "tasten", TASTET));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache()
    {
        return cache;
    }
}
