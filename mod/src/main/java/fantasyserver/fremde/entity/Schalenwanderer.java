package fantasyserver.fremde.entity;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.inhalt.FremdeSounds;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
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
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

/**
 * Schalenwanderer (Tiefe Leere, neutral, Versetzte Tiere): ein Einsiedlerkrebs in einer leeren Shulkerschale.
 * <ul>
 *     <li>Wer ihm eine Shulkerschale gibt oder hinlegt, sieht ihn umziehen. Die alte Schale und was darin lag, bleibt zurueck.</li>
 *     <li>Treffen sich zwei, tauschen sie manchmal ihre Schalen.</li>
 *     <li>Getroffen zieht er sich erst zurueck: {@link #ZU} Ticks lang kommt kaum etwas durch, Geschosse gar nicht. Danach zwickt er.</li>
 * </ul>
 */
public class Schalenwanderer extends NeutralesWesen
{
    public static final ResourceKey<LootTable> GESCHENK = ResourceKey.create(Registries.LOOT_TABLE, Fremde.id("gameplay/schalenwanderer"));
    /** Farben der Schale, mal die blasse Textur. Weiss ist die blasse selbst. */
    public static final int[] FARBEN = {0xFFFFFF, 0xC58FD8, 0x8FD0C4, 0xEBD98F, 0xEFA0B4, 0x9AA4E0, 0x9C93A4};
    public static final int ZU = 60;
    public static final float ZU_SCHADEN = 0.2f;
    public static final int UMZUG = 40;
    public static final int ZUFRIEDEN = 24000;
    public static final int AUSHOLEN = 8;
    public static final double REICHWEITE = 2.3;
    private static final RawAnimation GESCHLOSSEN = RawAnimation.begin().thenLoop("misc.zu");
    private static final RawAnimation TAUSCHT = RawAnimation.begin().thenPlay("misc.tauschen");
    private static final RawAnimation ZWICKT = RawAnimation.begin().thenPlay("attack.zwicken");
    private static final EntityDataAccessor<Integer> FARBE = SynchedEntityData.defineId(Schalenwanderer.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> IST_ZU = SynchedEntityData.defineId(Schalenwanderer.class, EntityDataSerializers.BOOLEAN);

    private int zu;
    private int offen;
    private int umzug;
    private int neueFarbe;
    private boolean schenkt;
    private int holtAus;
    private int schlagPause;
    private int tauschPause = 1200;
    private long zufriedenBis;

    public Schalenwanderer(final EntityType<? extends Schalenwanderer> type, final Level level)
    {
        super(type, level);
        entityData.set(FARBE, random.nextInt(FARBEN.length));
        xpReward = 6;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 26).add(Attributes.ARMOR, 8).add(Attributes.ATTACK_DAMAGE, 5)
                .add(Attributes.MOVEMENT_SPEED, 0.2).add(Attributes.KNOCKBACK_RESISTANCE, 0.5).add(Attributes.FOLLOW_RANGE, 20).add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(FARBE, 0);
        builder.define(IST_ZU, false);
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
                if (zu == 0 && umzug == 0 && holtAus == 0 && schlagPause == 0 && distanceTo(ziel) < REICHWEITE - 0.2 && getSensing().hasLineOfSight(ziel))
                {
                    holtAus = AUSHOLEN;
                    schlagPause = 30;
                    triggerAnim("ausloeser", "zwicken");
                }
            }
        });
        goalSelector.addGoal(3, new SchaleHolen());
        goalSelector.addGoal(5, new Besuch());
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 6));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    // ---------------------------------------------------------------- Schale

    public int farbe()
    {
        return Math.floorMod(entityData.get(FARBE), FARBEN.length);
    }

    public boolean istZu()
    {
        return entityData.get(IST_ZU);
    }

    public boolean ziehtUm()
    {
        return umzug > 0;
    }

    public boolean zufrieden()
    {
        return level().getGameTime() < zufriedenBis;
    }

    private boolean nimmtSchale()
    {
        return !zufrieden() && umzug == 0 && !istZu() && getTarget() == null;
    }

    /** Steigt in die neue Schale um. Mit Geschenk bleibt zurueck, was in der alten lag. */
    private void ziehUm(final int farbe, final boolean geschenk)
    {
        umzug = UMZUG;
        neueFarbe = farbe;
        schenkt = geschenk;
        getNavigation().stop();
        triggerAnim("ausloeser", "tauschen");
        playSound(FremdeSounds.stimme(this, "umzug"), 1f, 1f);
    }

    /** Nimmt eine Shulkerschale an. */
    public boolean nimm()
    {
        if (!nimmtSchale())
        {
            return false;
        }
        zufriedenBis = level().getGameTime() + ZUFRIEDEN;
        ziehUm((farbe() + 1 + random.nextInt(FARBEN.length - 1)) % FARBEN.length, true);
        return true;
    }

    @Override
    protected InteractionResult mobInteract(final Player p, final InteractionHand hand)
    {
        final ItemStack stack = p.getItemInHand(hand);
        if (!stack.is(Items.SHULKER_SHELL))
        {
            return super.mobInteract(p, hand);
        }
        if (!level().isClientSide())
        {
            if (!nimm())
            {
                return InteractionResult.PASS;
            }
            stack.consume(1, p);
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    public List<ItemStack> geschenk(final ServerLevel sl)
    {
        return sl.getServer().reloadableRegistries().getLootTable(GESCHENK).getRandomItems(new LootParams.Builder(sl).withParameter(LootContextParams.THIS_ENTITY, this)
                .withParameter(LootContextParams.ORIGIN, position()).create(LootContextParamSets.GIFT));
    }

    @Override
    public boolean isImmobile()
    {
        return super.isImmobile() || zu > 0 || umzug > 0 || holtAus > 0;
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (!(level() instanceof ServerLevel sl) || isNoAi() || !isAlive())
        {
            return;
        }
        offen = Math.max(0, offen - 1);
        schlagPause = Math.max(0, schlagPause - 1);
        tauschPause = Math.max(0, tauschPause - 1);
        if (zu > 0 && --zu == 0)
        {
            entityData.set(IST_ZU, false);
            offen = 80;
            playSound(SoundEvents.SHULKER_OPEN, 0.8f, 1.2f);
        }
        if (holtAus > 0 && --holtAus == 0)
        {
            final LivingEntity ziel = getTarget();
            if (ziel != null && ziel.isAlive() && distanceTo(ziel) < REICHWEITE && hasLineOfSight(ziel))
            {
                doHurtTarget(ziel);
            }
        }
        if (umzug > 0 && --umzug == UMZUG / 2)
        {
            entityData.set(FARBE, neueFarbe);
            sl.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.SHULKER_SHELL)), getX(), getY() + 0.8, getZ(), 14, 0.3, 0.2, 0.3, 0.08);
            if (schenkt)
            {
                geschenk(sl).forEach(i -> spawnAtLocation(i, 0.6f));
            }
        }
    }

    // ---------------------------------------------------------------- Kampf

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        if (level().isClientSide() || quelle.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY))
        {
            return super.hurt(quelle, menge);
        }
        if (istZu())
        {
            if (quelle.getDirectEntity() instanceof Projectile)
            {
                playSound(SoundEvents.SHULKER_HURT_CLOSED, 0.8f, 1.2f);
                return false;
            }
            return super.hurt(quelle, menge * ZU_SCHADEN);
        }
        final boolean ok = super.hurt(quelle, menge);
        if (ok && isAlive() && offen == 0 && umzug == 0 && quelle.getEntity() instanceof LivingEntity)
        {
            zu = ZU;
            holtAus = 0;
            entityData.set(IST_ZU, true);
            getNavigation().stop();
            playSound(SoundEvents.SHULKER_CLOSE, 0.8f, 1.2f);
        }
        return ok;
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putInt("Farbe", farbe());
        tag.putInt("TauschPause", tauschPause);
        tag.putLong("ZufriedenBis", zufriedenBis);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Farbe"))
        {
            entityData.set(FARBE, tag.getInt("Farbe"));
        }
        tauschPause = tag.getInt("TauschPause");
        zufriedenBis = tag.getLong("ZufriedenBis");
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new Bewegung<>(this, state -> state.setAndContinue(istZu() ? GESCHLOSSEN : state.isMoving() ? DefaultAnimations.WALK : DefaultAnimations.IDLE)));
        controllers.add(Animationen.ausloeser(this, "tauschen", TAUSCHT).triggerableAnim("zwicken", ZWICKT));
    }

    /** Geht zu einer Shulkerschale, die jemand hingelegt hat. */
    private final class SchaleHolen extends Goal
    {
        private ItemEntity ziel;
        private int zeit;

        SchaleHolen()
        {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse()
        {
            // Mit der ID: Neue Ziele waehlt ein Wesen nur in jedem zweiten Tick
            if ((tickCount + getId()) % 10 != 0 || !nimmtSchale())
            {
                return false;
            }
            ziel = level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(8, 2, 8), i -> i.isAlive() && i.getItem().is(Items.SHULKER_SHELL) && !i.hasPickUpDelay())
                    .stream().min(Comparator.comparingDouble(Schalenwanderer.this::distanceToSqr)).orElse(null);
            return ziel != null;
        }

        @Override
        public boolean canContinueToUse()
        {
            return ziel != null && ziel.isAlive() && zeit < 240 && nimmtSchale();
        }

        @Override
        public boolean requiresUpdateEveryTick()
        {
            return true;
        }

        @Override
        public void start()
        {
            zeit = 0;
        }

        @Override
        public void tick()
        {
            getLookControl().setLookAt(ziel);
            if (distanceToSqr(ziel) < 1.7 * 1.7)
            {
                if (nimm())
                {
                    ziel.getItem().shrink(1);
                    if (ziel.getItem().isEmpty())
                    {
                        ziel.discard();
                    }
                }
                ziel = null;
            }
            else if (zeit++ % 10 == 0)
            {
                getNavigation().moveTo(ziel, 1.2);
            }
        }

        @Override
        public void stop()
        {
            getNavigation().stop();
            ziel = null;
        }
    }

    /** Ab und zu besucht er einen anderen, und sie tauschen die Schalen. */
    private final class Besuch extends Goal
    {
        private Schalenwanderer anderer;
        private int zeit;

        Besuch()
        {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean bereit(final Schalenwanderer w)
        {
            return w.isAlive() && w.tauschPause == 0 && w.umzug == 0 && !w.istZu() && w.getTarget() == null;
        }

        @Override
        public boolean canUse()
        {
            if ((tickCount + getId()) % 20 != 0 || !bereit(Schalenwanderer.this))
            {
                return false;
            }
            anderer = level().getEntitiesOfClass(Schalenwanderer.class, getBoundingBox().inflate(10, 3, 10), w -> w != Schalenwanderer.this && w.farbe() != farbe() && bereit(w))
                    .stream().findFirst().orElse(null);
            return anderer != null;
        }

        @Override
        public boolean canContinueToUse()
        {
            return anderer != null && zeit < 240 && bereit(Schalenwanderer.this) && bereit(anderer);
        }

        @Override
        public boolean requiresUpdateEveryTick()
        {
            return true;
        }

        @Override
        public void start()
        {
            zeit = 0;
        }

        @Override
        public void tick()
        {
            getLookControl().setLookAt(anderer);
            if (distanceToSqr(anderer) < 2.4 * 2.4)
            {
                final int meine = farbe();
                tauschPause = 12000;
                anderer.tauschPause = 12000;
                ziehUm(anderer.farbe(), false);
                anderer.ziehUm(meine, false);
            }
            else if (zeit++ % 10 == 0)
            {
                getNavigation().moveTo(anderer, 1);
            }
        }

        @Override
        public void stop()
        {
            getNavigation().stop();
            if (zeit >= 240)
            {
                tauschPause = 1200;
            }
            anderer = null;
        }
    }

    /** Fuer Tests: sofort wieder tauschbereit. */
    public void setzeTauschPause(final int ticks)
    {
        tauschPause = ticks;
    }

    /** Fuer Tests. */
    public void setzeFarbe(final int farbe)
    {
        entityData.set(FARBE, farbe);
    }
}
