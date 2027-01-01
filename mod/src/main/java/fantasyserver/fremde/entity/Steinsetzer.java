package fantasyserver.fremde.entity;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.inhalt.FremdeSounds;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

/**
 * Steinsetzer (Die Stille, neutral, Alte Erbauer): Er setzt einen Stein auf den anderen, und dann faellt alles um.
 * <ul>
 *     <li>Der Turm besteht nur aus {@link #STAPEL} und {@link #HOEHE}, gezeichnet vom Renderer. Kein Block aendert sich.</li>
 *     <li>Mit {@link #ZIEGEL_NOETIG} Endsteinziegeln (gereicht oder hingelegt) haelt der Turm. Er verneigt sich und gibt etwas Altes.
 *     Danach ist er einen Tag lang zufrieden.</li>
 *     <li>Wer durch den Turm laeuft, wirft ihn um.</li>
 * </ul>
 */
public class Steinsetzer extends NeutralesWesen
{
    public static final ResourceKey<LootTable> GESCHENK = ResourceKey.create(Registries.LOOT_TABLE, Fremde.id("gameplay/steinsetzer"));
    public static final int ZIEGEL_NOETIG = 4;
    public static final int TURM = 6;
    /** So hoch ist ein Stein im Turm (Bloecke). */
    public static final float STEIN = 0.3f;
    public static final int ZUFRIEDEN = 24000;
    /** So lange steht ein fertiger Turm. */
    public static final int STEHT = 1200;
    public static final int AUSHOLEN = 10;
    public static final double REICHWEITE = 2.9;
    private static final int SETZEN = 48;
    private static final int ABGESETZT = 20;
    private static final RawAnimation SETZT = RawAnimation.begin().thenPlay("misc.setzen");
    private static final RawAnimation HIEB = RawAnimation.begin().thenPlay("attack.hieb");
    private static final RawAnimation VERNEIGT = RawAnimation.begin().thenPlay("misc.verneigen");
    private static final EntityDataAccessor<Optional<BlockPos>> STAPEL = SynchedEntityData.defineId(Steinsetzer.class, EntityDataSerializers.OPTIONAL_BLOCK_POS);
    private static final EntityDataAccessor<Integer> HOEHE = SynchedEntityData.defineId(Steinsetzer.class, EntityDataSerializers.INT);
    /** Die untersten Steine, die gerade sitzen. */
    private static final EntityDataAccessor<Integer> ZIEGEL = SynchedEntityData.defineId(Steinsetzer.class, EntityDataSerializers.INT);

    private int ruhe = 60;
    private int holtAus;
    private int schlagPause;
    private int steht;
    private int schenkt;
    private long zufriedenBis;

    public Steinsetzer(final EntityType<? extends Steinsetzer> type, final Level level)
    {
        super(type, level);
        xpReward = 8;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 40).add(Attributes.ARMOR, 4).add(Attributes.ATTACK_DAMAGE, 7)
                .add(Attributes.MOVEMENT_SPEED, 0.24).add(Attributes.KNOCKBACK_RESISTANCE, 0.3).add(Attributes.FOLLOW_RANGE, 24).add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(STAPEL, Optional.empty());
        builder.define(HOEHE, 0);
        builder.define(ZIEGEL, 0);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.3, true)
        {
            @Override
            protected void checkAndPerformAttack(final LivingEntity ziel)
            {
                if (holtAus == 0 && schlagPause == 0 && distanceTo(ziel) < REICHWEITE - 0.3 && getSensing().hasLineOfSight(ziel))
                {
                    holeAus();
                }
            }
        });
        goalSelector.addGoal(3, new Aufheben());
        goalSelector.addGoal(4, new Bauen());
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    // ---------------------------------------------------------------- Turm

    public Optional<BlockPos> stapel()
    {
        return entityData.get(STAPEL);
    }

    public int hoehe()
    {
        return entityData.get(HOEHE);
    }

    public int ziegel()
    {
        return entityData.get(ZIEGEL);
    }

    public boolean fertig()
    {
        return steht > 0;
    }

    /** Auch auf dem Client: alle Ziegel gegeben, der Turm steht. */
    public boolean fertigZuSehen()
    {
        return ziegel() >= ZIEGEL_NOETIG && hoehe() >= TURM;
    }

    public boolean zufrieden()
    {
        return level().getGameTime() < zufriedenBis;
    }

    /** Beginnt an dieser Stelle einen Turm. */
    public void beginne(final BlockPos wo)
    {
        entityData.set(STAPEL, Optional.of(wo.immutable()));
        entityData.set(HOEHE, 0);
    }

    /** Legt einen Stein darauf. */
    public void lege()
    {
        entityData.set(HOEHE, Math.min(TURM, hoehe() + 1));
        playSound(FremdeSounds.stimme(this, "setzen"), 1f, 0.9f + random.nextFloat() * 0.2f);
    }

    private void leere()
    {
        entityData.set(HOEHE, 0);
        entityData.set(STAPEL, Optional.empty());
        steht = 0;
    }

    /** Der Turm faellt um. Gegebene Ziegel bleiben ihm. */
    public void stuerztEin(final ServerLevel sl)
    {
        stapel().ifPresent(p -> sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.END_STONE_BRICKS.defaultBlockState()), p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5,
                12 + 6 * hoehe(), 0.3, 0.3, 0.3, 0.1));
        playSound(FremdeSounds.stimme(this, "einsturz"), 1f, 0.8f);
        leere();
        ruhe = 200 + random.nextInt(300);
    }

    private boolean eben(final BlockPos p)
    {
        if (!level().getBlockState(p.below()).isFaceSturdy(level(), p.below(), Direction.UP))
        {
            return false;
        }
        for (int y = 0; y < 2; y++)
        {
            if (!level().getBlockState(p.above(y)).isAir())
            {
                return false;
            }
        }
        return level().getEntitiesOfClass(LivingEntity.class, new AABB(p).expandTowards(0, 1, 0)).isEmpty();
    }

    /** Ein freier Platz ein bis drei Schritte neben ihm. */
    public BlockPos bauplatz()
    {
        for (int i = 0; i < 20; i++)
        {
            final BlockPos p = blockPosition().offset(random.nextInt(7) - 3, 0, random.nextInt(7) - 3);
            for (int y = 1; y >= -1; y--)
            {
                if (p.distManhattan(blockPosition()) >= 2 && eben(p.above(y)))
                {
                    return p.above(y);
                }
            }
        }
        return null;
    }

    // ---------------------------------------------------------------- Ziegel und Geschenk

    /** Nimmt bis zu so viele Ziegel an. @return wie viele er genommen hat */
    public int nimm(final int n)
    {
        if (zufrieden() || getTarget() != null || schenkt > 0)
        {
            return 0;
        }
        final int genommen = Math.min(n, ZIEGEL_NOETIG - ziegel());
        if (genommen <= 0)
        {
            return 0;
        }
        entityData.set(ZIEGEL, ziegel() + genommen);
        playSound(FremdeSounds.stimme(this, "freude"), 1f, 1f);
        if (ziegel() >= ZIEGEL_NOETIG)
        {
            vollende();
        }
        return genommen;
    }

    private void vollende()
    {
        if (stapel().isEmpty())
        {
            Optional.ofNullable(bauplatz()).ifPresent(this::beginne);
        }
        if (stapel().isPresent())
        {
            entityData.set(HOEHE, TURM);
            steht = STEHT;
        }
        zufriedenBis = level().getGameTime() + ZUFRIEDEN;
        schenkt = 30;
        getNavigation().stop();
        triggerAnim("ausloeser", "verneigen");
    }

    @Override
    protected InteractionResult mobInteract(final Player p, final InteractionHand hand)
    {
        final ItemStack stack = p.getItemInHand(hand);
        if (!stack.is(Items.END_STONE_BRICKS))
        {
            return super.mobInteract(p, hand);
        }
        if (!level().isClientSide())
        {
            getLookControl().setLookAt(p);
            final int genommen = nimm(1);
            if (genommen == 0)
            {
                return InteractionResult.PASS;
            }
            stack.consume(genommen, p);
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    private void schenke(final ServerLevel sl)
    {
        final Player p = sl.getNearestPlayer(this, 12);
        final Vec3 hin = p == null ? Vec3.directionFromRotation(0, getYRot()) : p.position().subtract(position()).normalize();
        for (final ItemStack stack : geschenk(sl))
        {
            final ItemEntity i = spawnAtLocation(stack, 1.4f);
            if (i != null)
            {
                i.setDeltaMovement(hin.x * 0.2, 0.15, hin.z * 0.2);
            }
        }
        sl.sendParticles(ParticleTypes.REVERSE_PORTAL, getX(), getY() + 1.6, getZ(), 20, 0.3, 0.4, 0.3, 0.03);
    }

    public List<ItemStack> geschenk(final ServerLevel sl)
    {
        return sl.getServer().reloadableRegistries().getLootTable(GESCHENK).getRandomItems(new LootParams.Builder(sl).withParameter(LootContextParams.THIS_ENTITY, this)
                .withParameter(LootContextParams.ORIGIN, position()).create(LootContextParamSets.GIFT));
    }

    // ---------------------------------------------------------------- Ablauf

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
        ruhe = Math.max(0, ruhe - 1);
        schlagPause = Math.max(0, schlagPause - 1);
        if (holtAus > 0 && --holtAus == 0)
        {
            schlage();
        }
        if (schenkt > 0 && --schenkt == 0)
        {
            schenke(sl);
        }
        if (steht > 0 && --steht == 0)
        {
            entityData.set(ZIEGEL, 0);
            leere();
            ruhe = 400;
        }
        else if (steht == 0 && hoehe() > 0 && tickCount % 4 == 0 && stapel().isPresent())
        {
            final BlockPos p = stapel().get();
            final AABB turm = new AABB(p.getX() + 0.25, p.getY(), p.getZ() + 0.25, p.getX() + 0.75, p.getY() + hoehe() * STEIN, p.getZ() + 0.75);
            if (distanceToSqr(Vec3.atBottomCenterOf(p)) > 16 * 16 || !sl.getEntitiesOfClass(LivingEntity.class, turm, e -> e != this && e.isAlive() && !e.isSpectator()).isEmpty())
            {
                stuerztEin(sl);
            }
        }
    }

    // ---------------------------------------------------------------- Kampf

    private void holeAus()
    {
        holtAus = AUSHOLEN;
        schlagPause = 32;
        getNavigation().stop();
        triggerAnim("ausloeser", "hieb");
    }

    private void schlage()
    {
        final LivingEntity ziel = getTarget();
        if (ziel != null && ziel.isAlive() && distanceTo(ziel) < REICHWEITE && hasLineOfSight(ziel))
        {
            doHurtTarget(ziel);
        }
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        stapel().ifPresent(p -> tag.putLong("Stapel", p.asLong()));
        tag.putInt("Hoehe", hoehe());
        tag.putInt("Ziegel", ziegel());
        tag.putInt("Steht", steht);
        tag.putLong("ZufriedenBis", zufriedenBis);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        entityData.set(STAPEL, tag.contains("Stapel") ? Optional.of(BlockPos.of(tag.getLong("Stapel"))) : Optional.empty());
        entityData.set(HOEHE, tag.getInt("Hoehe"));
        entityData.set(ZIEGEL, tag.getInt("Ziegel"));
        steht = tag.getInt("Steht");
        zufriedenBis = tag.getLong("ZufriedenBis");
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new Bewegung<>(this, state -> state.setAndContinue(state.isMoving() ? DefaultAnimations.WALK : DefaultAnimations.IDLE)));
        controllers.add(Animationen.ausloeser(this, "setzen", SETZT).triggerableAnim("hieb", HIEB).triggerableAnim("verneigen", VERNEIGT));
    }

    /** Geht zum Turm, setzt Stein um Stein und sieht ihm beim Umfallen zu. */
    private final class Bauen extends Goal
    {
        private int tick;
        private int weg;

        Bauen()
        {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse()
        {
            if (ruhe > 0 || fertig() || zufrieden() || getTarget() != null || !onGround() || isLeashed())
            {
                return false;
            }
            if (stapel().isEmpty())
            {
                final BlockPos p = bauplatz();
                if (p == null)
                {
                    ruhe = 100;
                    return false;
                }
                beginne(p);
            }
            return true;
        }

        @Override
        public boolean canContinueToUse()
        {
            return stapel().isPresent() && !fertig() && getTarget() == null && weg < 200;
        }

        @Override
        public boolean requiresUpdateEveryTick()
        {
            return true;
        }

        @Override
        public void start()
        {
            tick = 0;
            weg = 0;
        }

        @Override
        public void stop()
        {
            getNavigation().stop();
            if (weg >= 200 && !fertig())
            {
                leere();
            }
            ruhe = Math.max(ruhe, 100);
        }

        @Override
        public void tick()
        {
            final BlockPos p = stapel().orElse(null);
            if (p == null || schenkt > 0)
            {
                return;
            }
            final Vec3 mitte = Vec3.atBottomCenterOf(p);
            getLookControl().setLookAt(mitte.x, mitte.y + hoehe() * STEIN, mitte.z);
            final double weit = mitte.subtract(position()).horizontalDistance();
            if (tick == 0 && (weit > 1.9 || Math.abs(mitte.y - getY()) > 1.5))
            {
                final Vec3 her = position().subtract(mitte).multiply(1, 0, 1).normalize().scale(1.4).add(mitte);
                if (weg++ % 15 == 0 && weit >= 3)
                {
                    getNavigation().moveTo(her.x, mitte.y, her.z, 0.8);
                }
                if (weit < 3 || getNavigation().isDone())
                {
                    // Der Wegfinder haelt bis zu einen Block vorher an, die letzten Schritte geht er so. Der Befehl gilt nur einen Tick
                    getNavigation().stop();
                    getMoveControl().setWantedPosition(her.x, mitte.y, her.z, 0.7);
                }
                return;
            }
            getNavigation().stop();
            final float w = (float) (Mth.atan2(mitte.z - getZ(), mitte.x - getX()) * Mth.RAD_TO_DEG) - 90f;
            setYRot(Mth.approachDegrees(getYRot(), w, 12));
            yBodyRot = getYRot();
            tick++;
            if (hoehe() >= TURM)
            {
                // Er tritt zurueck und schaut. Dann faellt alles um
                if (tick > 40)
                {
                    stuerztEin((ServerLevel) level());
                }
                return;
            }
            if (tick == 1)
            {
                triggerAnim("ausloeser", "setzen");
            }
            else if (tick == ABGESETZT)
            {
                lege();
            }
            else if (tick >= SETZEN + 20)
            {
                tick = 0;
            }
        }
    }

    /** Hebt Endsteinziegel auf, die jemand hingelegt hat. */
    private final class Aufheben extends Goal
    {
        private ItemEntity ziel;
        private int zeit;

        Aufheben()
        {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private ItemEntity suche()
        {
            return level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(7, 2, 7), i -> i.isAlive() && i.getItem().is(Items.END_STONE_BRICKS) && !i.hasPickUpDelay())
                    .stream().min(java.util.Comparator.comparingDouble(Steinsetzer.this::distanceToSqr)).orElse(null);
        }

        @Override
        public boolean canUse()
        {
            // Mit der ID: Neue Ziele waehlt ein Wesen nur in jedem zweiten Tick
            if ((tickCount + getId()) % 10 != 0 || zufrieden() || getTarget() != null || schenkt > 0 || ziegel() >= ZIEGEL_NOETIG)
            {
                return false;
            }
            ziel = suche();
            return ziel != null;
        }

        @Override
        public boolean canContinueToUse()
        {
            return ziel != null && ziel.isAlive() && zeit < 200 && !zufrieden() && getTarget() == null;
        }

        @Override
        public void start()
        {
            zeit = 0;
        }

        @Override
        public boolean requiresUpdateEveryTick()
        {
            return true;
        }

        @Override
        public void tick()
        {
            getLookControl().setLookAt(ziel);
            if (distanceToSqr(ziel) < 1.8 * 1.8)
            {
                final int genommen = nimm(ziel.getItem().getCount());
                ziel.getItem().shrink(genommen);
                if (ziel.getItem().isEmpty())
                {
                    ziel.discard();
                }
                ziel = null;
            }
            else if (zeit++ % 10 == 0)
            {
                getNavigation().moveTo(ziel, 1.0);
            }
        }

        @Override
        public void stop()
        {
            getNavigation().stop();
            ziel = null;
        }
    }
}
