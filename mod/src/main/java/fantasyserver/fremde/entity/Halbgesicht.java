package fantasyserver.fremde.entity;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.ausruestung.Endschatz;
import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.spawn.Endboden;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

/**
 * Halbgesicht (Tiefe Leere, neutral, Alte Erbauer): links noch Mensch, rechts schon Enderman.
 * <ul>
 *     <li>Es wird boese, wenn man seine menschliche Seite ansieht ({@link #gesehen}). Darum dreht es einem die schwarze zu und verbirgt sonst kurz
 *     das Gesicht. Wer wegsieht, den laesst es nach {@link #VERGISST} Ticks in Ruhe.</li>
 *     <li>Vor Tueren bleibt es stehen und klopft. Wer ihm aufmacht, bekommt etwas geschenkt.</li>
 * </ul>
 */
public class Halbgesicht extends NeutralesWesen
{
    public static final ResourceKey<LootTable> GESCHENK = ResourceKey.create(Registries.LOOT_TABLE, Fremde.id("gameplay/halbgesicht"));
    public static final double SICHT = 24;
    /** So lange muss man hinsehen. */
    public static final int GEDULD = 20;
    public static final int VERGISST = 200;
    public static final double ABWENDEN = 10;
    /** So schnell dreht es sich (Grad je Tick). Wer dicht herumlaeuft, ist schneller. */
    private static final float DREHT = 4;
    public static final int AUSHOLEN = 9;
    public static final double REICHWEITE = 3.3;
    public static final int SPRUNG_PAUSE = 100;
    public static final int TUER_WEIT = 10;
    public static final int TUER_PAUSE = 6000;
    public static final int WARTET = 260;
    public static final int ZUFRIEDEN = 24000;
    private static final RawAnimation VERBIRGT = RawAnimation.begin().thenPlay("misc.verbergen");
    private static final RawAnimation KLOPFT = RawAnimation.begin().thenPlay("misc.klopfen");
    private static final RawAnimation HIEB = RawAnimation.begin().thenPlay("attack.hieb");
    private static final RawAnimation VERNEIGT = RawAnimation.begin().thenPlay("misc.verneigen");

    private int angesehen;
    private int ungesehen;
    private int holtAus;
    private int schlagPause;
    private int sprungPause;
    private int tuerPause = 200;
    private int schenkt;
    private long zufriedenBis;

    public Halbgesicht(final EntityType<? extends Halbgesicht> type, final Level level)
    {
        super(type, level);
        xpReward = 10;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 44).add(Attributes.ATTACK_DAMAGE, 8).add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.3).add(Attributes.FOLLOW_RANGE, 32).add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.5, true)
        {
            @Override
            protected void checkAndPerformAttack(final LivingEntity ziel)
            {
                if (holtAus == 0 && schlagPause == 0 && distanceTo(ziel) < REICHWEITE - 0.4 && getSensing().hasLineOfSight(ziel))
                {
                    holtAus = AUSHOLEN;
                    schlagPause = 28;
                    getNavigation().stop();
                    triggerAnim("ausloeser", "hieb");
                }
            }
        });
        goalSelector.addGoal(3, new Anklopfen());
        goalSelector.addGoal(4, new Abwenden());
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    // ---------------------------------------------------------------- Die beiden Seiten

    /** Sieht man von dort seine menschliche Seite? Sie ist links von ihm. */
    public boolean menschlich(final Vec3 von)
    {
        final Vec3 hin = von.subtract(position()).multiply(1, 0, 1).normalize();
        final float w = yHeadRot * Mth.DEG_TO_RAD;
        return hin.x * Mth.cos(w) + hin.z * Mth.sin(w) > 0.15;
    }

    /** Sieht dieser Spieler ihm ins menschliche Gesicht? Kuerbis und Abgewandte Maske schuetzen wie bei Endermen. */
    public boolean gesehen(final Player p)
    {
        if (p.isSpectator() || p.hasInfiniteMaterials() || distanceToSqr(p) > SICHT * SICHT || !menschlich(p.position()) || Endschatz.abgewandt(p))
        {
            return false;
        }
        final Vec3 hin = new Vec3(getX() - p.getX(), getEyeY() - p.getEyeY(), getZ() - p.getZ());
        final double weit = hin.length();
        // Etwas grosszuegiger als beim Enderman: Das halbe Gesicht ist klein
        return p.getViewVector(1).normalize().dot(hin.scale(1 / weit)) > 1 - 0.05 / weit && p.hasLineOfSight(this);
    }

    public int angesehen()
    {
        return angesehen;
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        final ServerLevel sl = (ServerLevel) level();
        Player wer = null;
        for (final Player p : sl.players())
        {
            if (gesehen(p) && (wer == null || distanceToSqr(p) < distanceToSqr(wer)))
            {
                wer = p;
            }
        }
        final LivingEntity ziel = getTarget();
        if (ziel == null)
        {
            ungesehen = 0;
            if (wer == null)
            {
                angesehen = Math.max(0, angesehen - 1);
                return;
            }
            if (angesehen++ == 0)
            {
                triggerAnim("ausloeser", "verbergen");
                playSound(FremdeSounds.stimme(this, "atem"), 1f, 1f);
            }
            if (angesehen >= GEDULD)
            {
                angesehen = 0;
                setTarget(wer);
                playSound(FremdeSounds.stimme(this, "schrei"), 1.4f, 1f);
            }
            return;
        }
        ungesehen = wer == ziel || tickCount - getLastHurtByMobTimestamp() < VERGISST && getLastHurtByMob() == ziel ? 0 : ungesehen + 1;
        if (ungesehen > VERGISST)
        {
            setTarget(null);
            setLastHurtByMob(null);
            getNavigation().stop();
            return;
        }
        if (sprungPause == 0 && holtAus == 0 && distanceToSqr(ziel) > 6 * 6 && distanceToSqr(ziel) < SICHT * SICHT)
        {
            springe(sl, ziel);
        }
    }

    /** Steht ploetzlich hinter ihm, wenn dort Boden ist. */
    private void springe(final ServerLevel sl, final LivingEntity ziel)
    {
        sprungPause = SPRUNG_PAUSE;
        final Vec3 hinter = ziel.position().subtract(Vec3.directionFromRotation(0, ziel.getYRot()).scale(2.6));
        for (int y = 1; y >= -1; y--)
        {
            final BlockPos p = BlockPos.containing(hinter.x, ziel.getY() + y + 0.1, hinter.z);
            if (sl.getBlockState(p.below()).isFaceSturdy(sl, p.below(), Direction.UP) && sl.noCollision(this, getDimensions(getPose()).makeBoundingBox(Vec3.atBottomCenterOf(p))))
            {
                Endsprung.versetze(sl, this, Vec3.atBottomCenterOf(p), SoundEvents.ENDERMAN_TELEPORT, 0.7f);
                schlagPause = Math.max(schlagPause, 12);
                return;
            }
        }
    }

    @Override
    public boolean isImmobile()
    {
        return super.isImmobile() || holtAus > 0 || schenkt > 0;
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (!(level() instanceof ServerLevel sl) || isNoAi() || !isAlive())
        {
            return;
        }
        schlagPause = Math.max(0, schlagPause - 1);
        sprungPause = Math.max(0, sprungPause - 1);
        tuerPause = Math.max(0, tuerPause - 1);
        if (holtAus > 0 && --holtAus == 0)
        {
            final LivingEntity ziel = getTarget();
            if (ziel != null && ziel.isAlive() && distanceTo(ziel) < REICHWEITE && hasLineOfSight(ziel))
            {
                doHurtTarget(ziel);
            }
        }
        if (schenkt > 0 && --schenkt == 0)
        {
            geschenk(sl).forEach(i -> spawnAtLocation(i, 1.2f));
            final Vec3 fort = Wirrhirsch.platz(sl, this, 10, 16, null);
            if (fort != null)
            {
                Endsprung.versetze(sl, this, fort, SoundEvents.ENDERMAN_TELEPORT, 0.7f);
            }
        }
    }

    // ---------------------------------------------------------------- Tuer

    public boolean zufrieden()
    {
        return level().getGameTime() < zufriedenBis;
    }

    /** Jemand hat ihm aufgemacht. */
    public void eingelassen()
    {
        zufriedenBis = level().getGameTime() + ZUFRIEDEN;
        schenkt = 36;
        getNavigation().stop();
        triggerAnim("ausloeser", "verneigen");
    }

    public List<ItemStack> geschenk(final ServerLevel sl)
    {
        return sl.getServer().reloadableRegistries().getLootTable(GESCHENK).getRandomItems(new LootParams.Builder(sl).withParameter(LootContextParams.THIS_ENTITY, this)
                .withParameter(LootContextParams.ORIGIN, position()).create(LootContextParamSets.GIFT));
    }

    private static boolean tuer(final BlockState s)
    {
        return s.is(BlockTags.DOORS) && s.hasProperty(DoorBlock.HALF) && s.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER;
    }

    /** Fuer Tests: gleich wieder bereit. */
    public void setzeTuerPause(final int ticks)
    {
        tuerPause = ticks;
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean ok = super.hurt(quelle, menge);
        if (ok)
        {
            ungesehen = 0;
        }
        return ok;
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putInt("TuerPause", tuerPause);
        tag.putLong("ZufriedenBis", zufriedenBis);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        tuerPause = tag.getInt("TuerPause");
        zufriedenBis = tag.getLong("ZufriedenBis");
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new Bewegung<>(this, state -> state.setAndContinue(!state.isMoving() ? DefaultAnimations.IDLE : isAggressive() ? DefaultAnimations.RUN : DefaultAnimations.WALK)));
        controllers.add(Animationen.ausloeser(this, "verbergen", VERBIRGT).triggerableAnim("klopfen", KLOPFT).triggerableAnim("hieb", HIEB).triggerableAnim("verneigen", VERNEIGT));
    }

    /** Ist jemand nah, bleibt es stehen und haelt ihm die schwarze Seite hin. */
    private final class Abwenden extends Goal
    {
        private Player wer;

        Abwenden()
        {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse()
        {
            wer = getTarget() != null ? null : level().getNearestPlayer(getX(), getY(), getZ(), ABWENDEN, false);
            return wer != null;
        }

        @Override
        public boolean canContinueToUse()
        {
            return getTarget() == null && wer.isAlive() && !wer.isSpectator() && distanceToSqr(wer) < (ABWENDEN + 2) * (ABWENDEN + 2);
        }

        @Override
        public boolean requiresUpdateEveryTick()
        {
            return true;
        }

        @Override
        public void start()
        {
            getNavigation().stop();
        }

        @Override
        public void tick()
        {
            // Der andere soll schraeg rechts von ihm stehen
            final float hin = (float) (Mth.atan2(wer.getZ() - getZ(), wer.getX() - getX()) * Mth.RAD_TO_DEG) - 90f;
            final float w = Mth.approachDegrees(getYRot(), hin - 60, DREHT);
            setYRot(w);
            yBodyRot = w;
            yHeadRot = w;
            final Vec3 vorn = Vec3.directionFromRotation(0, w).scale(6);
            getLookControl().setLookAt(getX() + vorn.x, getEyeY(), getZ() + vorn.z);
        }
    }

    /** Geht zu einer geschlossenen Tuer, klopft zweimal an und wartet. */
    private final class Anklopfen extends Goal
    {
        private BlockPos tuer;
        private Vec3 davor;
        private int weg;
        private int tick;

        Anklopfen()
        {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse()
        {
            if (tuerPause > 0 || zufrieden() || getTarget() != null || schenkt > 0 || level().getNearestPlayer(getX(), getY(), getZ(), SICHT, false) == null)
            {
                return false;
            }
            tuerPause = 200;
            tuer = BlockPos.findClosestMatch(blockPosition(), TUER_WEIT, 3, p -> tuer(level().getBlockState(p)) && !level().getBlockState(p).getValue(DoorBlock.OPEN)).orElse(null);
            if (tuer == null)
            {
                return false;
            }
            final Direction d = level().getBlockState(tuer).getValue(DoorBlock.FACING);
            final Vec3 mitte = Vec3.atBottomCenterOf(tuer);
            final Vec3 a = mitte.add(Vec3.atLowerCornerOf(d.getNormal()).scale(1.3));
            final Vec3 b = mitte.add(Vec3.atLowerCornerOf(d.getNormal()).scale(-1.3));
            davor = distanceToSqr(a) < distanceToSqr(b) ? a : b;
            return Endboden.trittfest(level(), BlockPos.containing(davor));
        }

        @Override
        public boolean canContinueToUse()
        {
            return tuer != null && getTarget() == null && weg < 200 && tick < WARTET && schenkt == 0 && tuer(level().getBlockState(tuer));
        }

        @Override
        public boolean requiresUpdateEveryTick()
        {
            return true;
        }

        @Override
        public void start()
        {
            weg = 0;
            tick = 0;
        }

        @Override
        public void stop()
        {
            getNavigation().stop();
            tuer = null;
            tuerPause = TUER_PAUSE;
        }

        @Override
        public void tick()
        {
            final Vec3 mitte = Vec3.atBottomCenterOf(tuer);
            if (tick == 0 && davor.subtract(position()).horizontalDistance() > 0.7)
            {
                final boolean nah = davor.distanceToSqr(position()) < 4;
                if (weg++ % 15 == 0 && !nah)
                {
                    getNavigation().moveTo(davor.x, davor.y, davor.z, 0.9);
                }
                if (nah || getNavigation().isDone())
                {
                    // Die letzten Schritte geradeaus. Der Befehl gilt nur einen Tick
                    getNavigation().stop();
                    getMoveControl().setWantedPosition(davor.x, davor.y, davor.z, 0.8);
                }
                return;
            }
            getNavigation().stop();
            final float w = (float) (Mth.atan2(mitte.z - getZ(), mitte.x - getX()) * Mth.RAD_TO_DEG) - 90f;
            setYRot(Mth.approachDegrees(getYRot(), w, 15));
            yBodyRot = getYRot();
            getLookControl().setLookAt(mitte.x, getEyeY(), mitte.z);
            tick++;
            final int t = tick % 130;
            if (t == 20)
            {
                triggerAnim("ausloeser", "klopfen");
            }
            else if (t == 28 || t == 34 || t == 39)
            {
                playSound(FremdeSounds.stimme(Halbgesicht.this, "klopfen"), 1f, 0.9f + random.nextFloat() * 0.1f);
            }
            if (level().getBlockState(tuer).getValue(DoorBlock.OPEN))
            {
                eingelassen();
            }
        }
    }
}
