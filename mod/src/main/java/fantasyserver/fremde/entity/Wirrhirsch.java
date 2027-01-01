package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

/**
 * Wirrhirsch (Tiefe Glut, passiv, Herde, Gefallene Tiere). Ein Sporenhirsch, der im Nether geblieben ist
 * (docs/fremde/17-nether-nachschub.md, Abschnitt 2.4). Erschrickt einer, verschwindet die ganze Herde und steht einige Bloecke weiter wieder da.
 * Wo ein Hirsch verschwindet, bleibt manchmal Wirrgeweih liegen.
 */
public class Wirrhirsch extends NeutralesWesen
{
    /** So lange springt die Herde danach nicht wieder. */
    public static final int PAUSE = 200;
    public static final int WEIT_MIN = 6;
    public static final int WEIT_MAX = 11;
    public static final float SPLITTER_CHANCE = 0.2f;
    public static final int SPLITTER_PAUSE = 24000;
    /** misc.flackern: 0,55 s, nach 0,2 s ist er fort. */
    private static final int FLACKERN = 11;
    private static final int FORT = 4;
    private static final int FLUCHT = 80;
    private static final double HERDE = 16;
    private static final double RENNER = 9;
    private static final double NAH = 4;
    private static final double JAEGER = 5;
    private static final RawAnimation FLACKERT = RawAnimation.begin().thenPlay("misc.flackern");

    private int pause;
    private int flackert;
    private int flucht;
    private int uebersieht;
    private boolean galopp;
    private long naechsterSplitter;
    private Vec3 vor = Vec3.ZERO;

    public Wirrhirsch(final EntityType<? extends Wirrhirsch> type, final Level level)
    {
        super(type, level);
        xpReward = 4;
        setPathfindingMalus(PathType.DANGER_FIRE, 0);
        setPathfindingMalus(PathType.DAMAGE_FIRE, 0);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 28).add(Attributes.MOVEMENT_SPEED, 0.25).add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.6)
        {
            @Override
            protected boolean shouldPanic()
            {
                return flucht > 0 && flackert == 0;
            }
        });
        goalSelector.addGoal(3, new AvoidEntityGoal<>(this, Player.class, 10f, 1.0, 1.3, p -> !p.isShiftKeyDown()));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 10f));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override
    public boolean fireImmune()
    {
        return true;
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean getroffen = super.hurt(quelle, menge);
        if (getroffen && isAlive() && quelle.getEntity() instanceof LivingEntity l)
        {
            erschrickt(l.position());
        }
        return getroffen;
    }

    // ---------------------------------------------------------------- Flackern

    /** Die ganze Herde springt fort von dieser Stelle, wenn sie es nicht eben erst getan hat, und laeuft weiter. */
    public void erschrickt(final Vec3 wovor)
    {
        if (level().isClientSide())
        {
            return;
        }
        for (final Wirrhirsch w : level().getEntitiesOfClass(Wirrhirsch.class, getBoundingBox().inflate(HERDE, 8, HERDE), Wirrhirsch::isAlive))
        {
            w.vor = wovor;
            w.flucht = FLUCHT;
            if (w.pause <= 0 && w.flackert == 0)
            {
                w.pause = PAUSE;
                w.flackert = FLACKERN;
                w.getNavigation().stop();
                w.triggerAnim("ausloeser", "flackern");
            }
        }
    }

    /** Fuer Tests. */
    public boolean flackert()
    {
        return flackert > 0;
    }

    @Override
    public boolean isImmobile()
    {
        return super.isImmobile() || flackert > 0;
    }

    /** Nicht in customServerAiStep: Das ruht, solange er flackert ({@link #isImmobile}). */
    @Override
    public void aiStep()
    {
        super.aiStep();
        if (!(level() instanceof ServerLevel sl) || isNoAi() || !isAlive())
        {
            return;
        }
        pause = Math.max(0, pause - 1);
        flucht = Math.max(0, flucht - 1);
        uebersieht = Math.max(0, uebersieht - 1);
        if (flackert > 0 && --flackert == FLACKERN - FORT)
        {
            springe(sl);
        }
        if (pause == 0 && (tickCount + getId()) % 5 == 0)
        {
            final Vec3 gefahr = gefahr();
            if (gefahr != null)
            {
                erschrickt(gefahr);
            }
        }
    }

    private void springe(final ServerLevel sl)
    {
        final Vec3 ziel = platz(sl, this, WEIT_MIN, WEIT_MAX, vor);
        if (ziel == null)
        {
            return;
        }
        if (sl.getGameTime() >= naechsterSplitter && getRandom().nextFloat() < SPLITTER_CHANCE)
        {
            naechsterSplitter = sl.getGameTime() + SPLITTER_PAUSE;
            spawnAtLocation(FremdeItems.WIRRGEWEIH.get());
        }
        versetze(sl, this, ziel);
    }

    private Vec3 gefahr()
    {
        for (final Player p : level().players())
        {
            final double weit = p.isShiftKeyDown() ? 0 : p.isSprinting() ? RENNER : NAH;
            if (!p.isCreative() && !p.isSpectator() && p.distanceToSqr(this) < weit * weit && hasLineOfSight(p))
            {
                return p.position();
            }
        }
        if (uebersieht > 0)
        {
            return null;
        }
        final PathfinderMob jaeger = level().getEntitiesOfClass(PathfinderMob.class, getBoundingBox().inflate(JAEGER), j -> j != this && Beziehungen.jagt(j, this))
                .stream().findFirst().orElse(null);
        if (jaeger == null)
        {
            return null;
        }
        // Die Haelfte der Jagden bemerkt er zu spaet, sonst wuerden die Rudel nie satt
        uebersieht = 200;
        return getRandom().nextBoolean() ? jaeger.position() : null;
    }

    // ---------------------------------------------------------------- Versetzen, auch fuer den Wirrpfeil

    /**
     * Ein freier Platz auf festem Boden, nie in oder neben Lava, Wasser oder Feuer, hoechstens 4 Bloecke hoeher oder tiefer.
     *
     * @param weg wovon er sich entfernen soll, oder {@code null}
     * @return der Platz, oder {@code null}
     */
    public static Vec3 platz(final ServerLevel sl, final LivingEntity wer, final int min, final int max, final Vec3 weg)
    {
        for (int i = 0; i < 40; i++)
        {
            final double w = wer.getRandom().nextDouble() * Mth.TWO_PI;
            final double r = min + wer.getRandom().nextDouble() * (max - min);
            final double x = Math.floor(wer.getX() + Math.cos(w) * r) + 0.5;
            final double z = Math.floor(wer.getZ() + Math.sin(w) * r) + 0.5;
            // In der ersten Haelfte der Versuche nur fort von der Gefahr
            if (weg != null && i < 20 && weg.distanceToSqr(x, weg.y, z) <= weg.distanceToSqr(wer.getX(), weg.y, wer.getZ()))
            {
                continue;
            }
            for (int dy = 0; dy <= 8; dy++)
            {
                final BlockPos p = BlockPos.containing(x, wer.getY() + (dy + 1) / 2 * (dy % 2 == 0 ? -1 : 1) + 0.01, z);
                if (!sl.isLoaded(p) || !sl.getWorldBorder().isWithinBounds(p))
                {
                    break;
                }
                if (sicher(sl, p) && sl.noCollision(wer, wer.getDimensions(wer.getPose()).makeBoundingBox(x, p.getY(), z)))
                {
                    return new Vec3(x, p.getY(), z);
                }
            }
        }
        return null;
    }

    private static boolean sicher(final ServerLevel sl, final BlockPos p)
    {
        final BlockState boden = sl.getBlockState(p.below());
        if (!boden.isFaceSturdy(sl, p.below(), Direction.UP) || boden.is(Blocks.MAGMA_BLOCK) || boden.is(BlockTags.CAMPFIRES))
        {
            return false;
        }
        for (final BlockPos q : BlockPos.betweenClosed(p.offset(-1, -1, -1), p.offset(1, 0, 1)))
        {
            if (!sl.getFluidState(q).isEmpty() || sl.getBlockState(q).is(BlockTags.FIRE))
            {
                return false;
            }
        }
        return true;
    }

    public static void versetze(final ServerLevel sl, final LivingEntity wer, final Vec3 ziel)
    {
        final Vec3 her = wer.position();
        wer.stopRiding();
        wer.teleportTo(ziel.x, ziel.y, ziel.z);
        wer.resetFallDistance();
        for (final Vec3 v : new Vec3[] {her, ziel})
        {
            sl.sendParticles(ParticleTypes.WARPED_SPORE, v.x, v.y + wer.getBbHeight() / 2, v.z, 25, 0.4, 0.6, 0.4, 0.02);
            sl.sendParticles(ParticleTypes.PORTAL, v.x, v.y + wer.getBbHeight() / 2, v.z, 15, 0.3, 0.5, 0.3, 0.4);
            sl.playSound(null, v.x, v.y, v.z, FremdeSounds.WIRRHIRSCH_FLACKERN.get(), wer.getSoundSource(), 0.7f, 0.9f + wer.getRandom().nextFloat() * 0.3f);
        }
    }

    // ---------------------------------------------------------------- Speichern, Animation

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putLong("NaechsterSplitter", naechsterSplitter);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        naechsterSplitter = tag.getLong("NaechsterSplitter");
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new Bewegung<>(this, state -> {
            if (!state.isMoving())
            {
                galopp = false;
                return state.setAndContinue(DefaultAnimations.IDLE);
            }
            final float schnell = walkAnimation.speed();
            galopp = schnell > (galopp ? 0.55f : 0.75f);
            return state.setAndContinue(galopp ? DefaultAnimations.RUN : DefaultAnimations.WALK);
        }));
        controllers.add(Animationen.ausloeser(this, "flackern", FLACKERT));
    }
}
