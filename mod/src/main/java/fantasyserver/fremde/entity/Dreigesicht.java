package fantasyserver.fremde.entity;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.inhalt.FremdeSounds;
import java.util.List;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

/**
 * Dreigesicht (Aschenland, neutral, Hoellenwerk): drei Koepfe auf einem Pfahl, von denen immer nur einer wach ist.
 * <ul>
 *     <li>Weint es, loescht es Brennende und heilt, wer dicht bei ihm steht. Lacht es, tauscht es einen Goldbarren gegen etwas aus dem Nether.
 *     Zuernt es, geht es auf jeden Spieler los.</li>
 *     <li>Die Laune wechselt von selbst, ein Schlag macht es sofort wuetend. Der Wechsel dauert eine Sekunde, solange tut es nichts.</li>
 * </ul>
 */
public class Dreigesicht extends NeutralesWesen
{
    public enum Laune
    {
        WEINT("weinen"), LACHT("lachen"), ZUERNT("zuernen");

        final String stimme;

        Laune(final String stimme)
        {
            this.stimme = stimme;
        }
    }

    public static final ResourceKey<LootTable> TAUSCH = ResourceKey.create(Registries.LOOT_TABLE, Fremde.id("gameplay/dreigesicht"));
    public static final int WECHSEL = 20;
    public static final double TROST = 5;
    /** So lange bleibt es nach einem Schlag wuetend. */
    public static final int ZORN = 600;
    /** Kopfstoss (attack.kopfstoss trifft bei 0,6 s). */
    public static final int AUSHOLEN = 12;
    public static final double STOSS = 3;
    private static final int TAUSCHZEIT = 20;
    private static final RawAnimation DREHT = RawAnimation.begin().thenPlay("misc.wechsel");
    private static final RawAnimation KOPFSTOSS = RawAnimation.begin().thenPlay("attack.kopfstoss");
    private static final EntityDataAccessor<Integer> LAUNE = SynchedEntityData.defineId(Dreigesicht.class, EntityDataSerializers.INT);

    private int rest = 400;
    private int wechselt;
    private int holtAus;
    private int pause;
    private int tauscht;

    public Dreigesicht(final EntityType<? extends Dreigesicht> type, final Level level)
    {
        super(type, level);
        xpReward = 8;
        setPathfindingMalus(PathType.LAVA, -1);
        setPathfindingMalus(PathType.DANGER_FIRE, 0);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 54).add(Attributes.ARMOR, 6).add(Attributes.ATTACK_DAMAGE, 9)
                .add(Attributes.MOVEMENT_SPEED, 0.24).add(Attributes.KNOCKBACK_RESISTANCE, 0.7).add(Attributes.FOLLOW_RANGE, 18).add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(LAUNE, Laune.LACHT.ordinal());
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.25, true)
        {
            @Override
            protected void checkAndPerformAttack(final LivingEntity ziel)
            {
                if (holtAus == 0 && pause == 0 && distanceTo(ziel) < STOSS && getSensing().hasLineOfSight(ziel))
                {
                    holeAus();
                }
            }
        });
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true)
        {
            @Override
            public boolean canUse()
            {
                return laune() == Laune.ZUERNT && wechselt == 0 && super.canUse();
            }
        });
    }

    @Override
    public boolean fireImmune()
    {
        return true;
    }

    // ---------------------------------------------------------------- Laune

    public Laune laune()
    {
        return Laune.values()[Math.floorMod(entityData.get(LAUNE), 3)];
    }

    public void setzeLaune(final Laune neu, final int dauer)
    {
        rest = dauer;
        if (neu == laune())
        {
            return;
        }
        entityData.set(LAUNE, neu.ordinal());
        wechselt = WECHSEL;
        holtAus = 0;
        if (neu != Laune.ZUERNT && getTarget() != null)
        {
            Ziele.vergessen(this);
        }
        triggerAnim("ausloeser", "wechsel");
        playSound(FremdeSounds.stimme(this, "wechsel"), 1.2f, 0.8f);
    }

    /** 20 bis 40 Sekunden. */
    private int dauer()
    {
        return 400 + random.nextInt(400);
    }

    @Override
    public boolean isImmobile()
    {
        return super.isImmobile() || holtAus > 0;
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
        if (wechselt > 0)
        {
            if (--wechselt == 0)
            {
                playSound(FremdeSounds.stimme(this, laune().stimme), 1.2f, 1f);
            }
            return;
        }
        if (holtAus > 0)
        {
            if (--holtAus == 0)
            {
                stosse(sl);
            }
            return;
        }
        if (--rest <= 0)
        {
            setzeLaune(Laune.values()[(laune().ordinal() + 1 + random.nextInt(2)) % 3], dauer());
            return;
        }
        if (tauscht > 0 && --tauscht == 0)
        {
            wirfZu(sl);
        }
        if (laune() == Laune.WEINT && tickCount % 20 == 0)
        {
            troeste(sl);
        }
        else if (tickCount % 12 == 0)
        {
            zeige(sl, laune() == Laune.LACHT ? ParticleTypes.WAX_ON : laune() == Laune.ZUERNT ? ParticleTypes.SMALL_FLAME : ParticleTypes.FALLING_WATER, 1);
        }
    }

    private void zeige(final ServerLevel sl, final ParticleOptions was, final int n)
    {
        sl.sendParticles(was, getX(), getY() + 0.4 + 0.75 * laune().ordinal(), getZ(), n, 0.4, 0.2, 0.4, 0.01);
    }

    /** @return wie viele es getroestet hat */
    public int troeste(final ServerLevel sl)
    {
        zeige(sl, ParticleTypes.FALLING_WATER, 8);
        int n = 0;
        for (final LivingEntity l : sl.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(TROST), l -> l != this && l.isAlive() && l.distanceTo(this) <= TROST
                && !(l instanceof net.minecraft.world.entity.monster.Enemy)))
        {
            l.clearFire();
            l.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0, true, true), this);
            n++;
        }
        return n;
    }

    // ---------------------------------------------------------------- Tausch

    @Override
    protected InteractionResult mobInteract(final Player p, final InteractionHand hand)
    {
        final ItemStack stack = p.getItemInHand(hand);
        if (!stack.is(Tags.Items.INGOTS_GOLD) || laune() != Laune.LACHT || tauscht > 0)
        {
            return super.mobInteract(p, hand);
        }
        if (level() instanceof ServerLevel)
        {
            if (wechselt > 0)
            {
                return InteractionResult.PASS;
            }
            stack.consume(1, p);
            tauscht = TAUSCHZEIT;
            getNavigation().stop();
            getLookControl().setLookAt(p);
            playSound(FremdeSounds.stimme(this, "lachen"), 1.2f, 1.1f);
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    private void wirfZu(final ServerLevel sl)
    {
        final Player p = sl.getNearestPlayer(this, 10);
        final Vec3 hin = p == null ? Vec3.directionFromRotation(0, getYRot()) : p.position().subtract(position()).normalize();
        for (final ItemStack stack : beute(sl))
        {
            final var i = spawnAtLocation(stack, 1.4f);
            if (i != null)
            {
                i.setDeltaMovement(hin.x * 0.25, 0.2, hin.z * 0.25);
            }
        }
        zeige(sl, ParticleTypes.WAX_ON, 10);
    }

    public List<ItemStack> beute(final ServerLevel sl)
    {
        return sl.getServer().reloadableRegistries().getLootTable(TAUSCH).getRandomItems(new LootParams.Builder(sl).withParameter(LootContextParams.THIS_ENTITY, this)
                .withParameter(LootContextParams.ORIGIN, position()).create(LootContextParamSets.GIFT));
    }

    // ---------------------------------------------------------------- Kampf

    public void holeAus()
    {
        holtAus = AUSHOLEN;
        pause = 34;
        getNavigation().stop();
        triggerAnim("ausloeser", "kopfstoss");
    }

    private void stosse(final ServerLevel sl)
    {
        final Vec3 vor = Vec3.directionFromRotation(0, getYRot());
        for (final LivingEntity l : sl.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(STOSS), l -> l != this && l.isAlive()
                && (l == getTarget() || l instanceof Player && getTarget() != null) && canAttack(l) && l.distanceTo(this) <= STOSS + 0.4))
        {
            final Vec3 v = l.position().subtract(position()).multiply(1, 0, 1);
            if ((v.length() < 1 || v.normalize().dot(vor) > 0.4) && doHurtTarget(l))
            {
                l.push(vor.x * 0.7, 0.3, vor.z * 0.7);
                l.hurtMarked = true;
            }
        }
        sl.sendParticles(ParticleTypes.POOF, getX() + vor.x * 1.8, getY() + 0.3, getZ() + vor.z * 1.8, 12, 0.4, 0.1, 0.4, 0.05);
        playSound(FremdeSounds.stimme(this, "hurt"), 1.4f, 0.5f);
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean getroffen = super.hurt(quelle, menge);
        if (getroffen && isAlive() && !level().isClientSide() && quelle.getEntity() instanceof LivingEntity l && l != this && canAttack(l))
        {
            setzeLaune(Laune.ZUERNT, ZORN);
            setTarget(l);
        }
        return getroffen;
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putInt("Laune", laune().ordinal());
        tag.putInt("LauneRest", rest);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Laune"))
        {
            entityData.set(LAUNE, tag.getInt("Laune"));
            rest = tag.getInt("LauneRest");
        }
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new Bewegung<>(this, state -> state.setAndContinue(state.isMoving() ? DefaultAnimations.WALK : DefaultAnimations.IDLE)));
        controllers.add(Animationen.ausloeser(this, "wechsel", DREHT).triggerableAnim("kopfstoss", KOPFSTOSS));
    }
}
