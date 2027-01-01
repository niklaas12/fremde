package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.FremdeSounds;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.IShearable;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

/**
 * Chorusbock (Splitterland, friedlich, Herde, Versetzte Tiere): Aus ihm waechst Chorus.
 * <ul>
 *     <li>Wer ihn erschreckt, den schickt er fort: ein Stoss mit der Stirn in die Luft, und der andere steht ein paar Schritte weiter auf festem Boden.</li>
 *     <li>Kommt er gleich wieder, geht die ganze Herde.</li>
 *     <li>Mit der Schere gibt er Chorusknospen, sie wachsen nach.</li>
 * </ul>
 */
public class Chorusbock extends NeutralesWesen implements IShearable
{
    /** So lange merkt sich die Herde, dass sie schon einmal jemanden fortgeschickt hat. */
    public static final int GEREIZT = 300;
    /** In dieser Zeit danach tut sie noch nichts: Der andere soll merken, was geschehen ist. */
    public static final int SCHONFRIST = 40;
    public static final int HERDE_PAUSE = 400;
    public static final int NACHWACHSEN = 8000;
    /** Der Stoss trifft nach so vielen Ticks (attack.stoss, 0,45 s). */
    public static final int STOSS = 9;
    /** Weiter weg wirkt sein Blick nicht. */
    public static final double REICHT = 12;
    private static final double HERDE = 16;
    private static final double RENNER = 8;
    private static final double NAH = 3;
    private static final double JAEGER = 5;
    private static final RawAnimation STOESST = RawAnimation.begin().thenPlay("attack.stoss");
    private static final EntityDataAccessor<Boolean> GESCHOREN = SynchedEntityData.defineId(Chorusbock.class, EntityDataSerializers.BOOLEAN);

    private int gereizt;
    private int ruhe;
    private int stoesst;
    private int geht;
    private int waechst;
    private int uebersieht;
    private boolean galopp;
    private LivingEntity wen;
    private Vec3 vor = Vec3.ZERO;

    public Chorusbock(final EntityType<? extends Chorusbock> type, final Level level)
    {
        super(type, level);
        xpReward = 3;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.24).add(Attributes.FOLLOW_RANGE, 20)
                .add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.SAFE_FALL_DISTANCE, 8);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(GESCHOREN, false);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.85));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override
    public boolean isImmobile()
    {
        return super.isImmobile() || stoesst > 0 || geht > 0;
    }

    private List<Chorusbock> herde()
    {
        return level().getEntitiesOfClass(Chorusbock.class, getBoundingBox().inflate(HERDE, 8, HERDE), Chorusbock::isAlive);
    }

    public boolean stoesst()
    {
        return stoesst > 0;
    }

    public boolean geht()
    {
        return geht > 0;
    }

    /** Beim ersten Mal schickt er den Stoerer fort, beim zweiten Mal geht die Herde. Ist der Stoerer zu weit weg, geht sie gleich. */
    public void erschrickt(final LivingEntity wovor)
    {
        if (level().isClientSide() || ruhe > 0 || stoesst > 0 || geht > 0)
        {
            return;
        }
        final List<Chorusbock> herde = herde();
        if (gereizt == 0 && distanceTo(wovor) <= REICHT && herde.stream().noneMatch(Chorusbock::stoesst))
        {
            herde.forEach(b -> {
                Lebensweise.wecke(b);
                b.gereizt = GEREIZT;
                b.ruhe = SCHONFRIST;
            });
            wen = wovor;
            stoesst = STOSS;
            getNavigation().stop();
            dreh(wovor.position());
            triggerAnim("ausloeser", "stoss");
            return;
        }
        int n = 0;
        for (final Chorusbock b : herde)
        {
            Lebensweise.wecke(b);
            b.ruhe = HERDE_PAUSE;
            b.vor = wovor.position();
            b.geht = 3 + 3 * n++;
            b.getNavigation().stop();
        }
    }

    private void dreh(final Vec3 wohin)
    {
        final Vec3 v = wohin.subtract(position());
        final float w = (float) (net.minecraft.util.Mth.atan2(v.z, v.x) * net.minecraft.util.Mth.RAD_TO_DEG) - 90f;
        setYRot(w);
        yBodyRot = w;
        yHeadRot = w;
    }

    /** Schickt ihn fort. @return ob es einen sicheren Platz gab */
    public boolean schickeFort(final ServerLevel sl, final LivingEntity wer)
    {
        if (!wer.isAlive() || wer.level() != level() || wer.distanceTo(this) > REICHT + 4 || wer instanceof Player p && (p.isCreative() || p.isSpectator())
                || wer.getType().is(net.neoforged.neoforge.common.Tags.EntityTypes.TELEPORTING_NOT_SUPPORTED))
        {
            return false;
        }
        final Vec3 ziel = Wirrhirsch.platz(sl, wer, 7, 11, position());
        if (ziel == null)
        {
            return false;
        }
        Endsprung.versetze(sl, wer, ziel, FremdeSounds.stimme(this, "versetzen"), 1f);
        return true;
    }

    private LivingEntity gefahr()
    {
        for (final Player p : level().players())
        {
            final double weit = p.isShiftKeyDown() ? 0 : p.isSprinting() ? RENNER : NAH;
            if (!p.isCreative() && !p.isSpectator() && p.distanceToSqr(this) < weit * weit && hasLineOfSight(p))
            {
                return p;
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
        return random.nextBoolean() ? jaeger : null;
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean getroffen = super.hurt(quelle, menge);
        if (getroffen && isAlive() && quelle.getEntity() instanceof LivingEntity l && l != this)
        {
            erschrickt(l);
        }
        return getroffen;
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (!(level() instanceof ServerLevel sl) || isNoAi() || !isAlive())
        {
            return;
        }
        gereizt = Math.max(0, gereizt - 1);
        ruhe = Math.max(0, ruhe - 1);
        uebersieht = Math.max(0, uebersieht - 1);
        if (geschoren() && --waechst <= 0)
        {
            entityData.set(GESCHOREN, false);
        }
        if (stoesst > 0)
        {
            if (--stoesst == 0 && wen != null)
            {
                schickeFort(sl, wen);
                wen = null;
            }
            return;
        }
        if (geht > 0)
        {
            final Vec3 ziel = --geht == 0 ? Wirrhirsch.platz(sl, this, 10, 16, vor) : null;
            if (ziel != null)
            {
                Endsprung.versetze(sl, this, ziel, FremdeSounds.stimme(this, "versetzen"), 1.2f);
            }
            return;
        }
        final LivingEntity wer = ruhe == 0 && tickCount % 4 == 0 ? gefahr() : null;
        if (wer != null)
        {
            erschrickt(wer);
        }
    }

    // ---------------------------------------------------------------- Schere

    public boolean geschoren()
    {
        return entityData.get(GESCHOREN);
    }

    @Override
    public boolean isShearable(@Nullable final Player spieler, final ItemStack item, final Level level, final BlockPos pos)
    {
        return isAlive() && !geschoren();
    }

    @Override
    public List<ItemStack> onSheared(@Nullable final Player spieler, final ItemStack item, final Level level, final BlockPos pos)
    {
        if (level.isClientSide())
        {
            return List.of();
        }
        level.playSound(null, this, SoundEvents.CHORUS_FLOWER_DEATH, spieler == null ? SoundSource.BLOCKS : SoundSource.PLAYERS, 1f, 1f);
        entityData.set(GESCHOREN, true);
        waechst = NACHWACHSEN;
        return List.of(new ItemStack(FremdeItems.CHORUSKNOSPE.get(), 1 + random.nextInt(2)));
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Geschoren", geschoren());
        tag.putInt("Waechst", waechst);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        entityData.set(GESCHOREN, tag.getBoolean("Geschoren"));
        waechst = tag.getInt("Waechst");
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
        controllers.add(Animationen.ausloeser(this, "stoss", STOESST));
    }
}
