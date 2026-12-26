package fantasyserver.fremde.entity;

import fantasyserver.fremde.bestiarium.Bestiarium;
import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.horse.AbstractChestedHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.EnumSet;

/**
 * Horntraeger (Tiefe Fremde, neutral, gross, Hufwild). Ein massiges Herdentier mit breitem Hornschild.
 * <ul>
 *     <li>Gereizt greift er mit einem Ansturm an: kurz scharren, dann geradeaus losstuermen. Wer den Ansturm mit dem
 *     Schild abfaengt, verliert den Schild fuer 5 Sekunden (wie bei einer Axt). Die Herde hilft mit.</li>
 *     <li>Mit Heuballen zaehmbar (1 zu 3). Zahm ist er ein Lasttier: Truhe anlegen (15 Plaetze, wie beim Esel), mit
 *     Sattel reiten. Keine Zucht.</li>
 *     <li>Drops: Leder und rohes Rindfleisch.</li>
 * </ul>
 */
public class Horntraeger extends AbstractChestedHorse implements GeoEntity, Variantentraeger
{
    public static final int ANLAUF_TICKS = 20;
    public static final int LAUF_TICKS = 50;
    public static final int PAUSE_TICKS = 40;
    private static final EntityDataAccessor<Boolean> STUERMT = SynchedEntityData.defineId(Horntraeger.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<String> VARIANTE = SynchedEntityData.defineId(Horntraeger.class, EntityDataSerializers.STRING);
    /** Goldhorn (seltene Art): als Reittier schneller und sprungkraeftiger. */
    public static final String GOLDHORN = "goldhorn";
    public static final double GOLD_TEMPO = 0.27;
    public static final double GOLD_SPRUNG = 0.95;
    private static final RawAnimation RENNEN = RawAnimation.begin().thenLoop("move.run");
    private static final RawAnimation SCHARREN = RawAnimation.begin().thenPlay("misc.scharren");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public Horntraeger(final EntityType<? extends Horntraeger> type, final Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return createBaseChestedHorseAttributes().add(Attributes.MAX_HEALTH, 45).add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.ATTACK_DAMAGE, 7).add(Attributes.ARMOR, 4).add(Attributes.KNOCKBACK_RESISTANCE, 0.7)
                .add(Attributes.FOLLOW_RANGE, 24).add(Attributes.STEP_HEIGHT, 1.1);
    }

    /** Feste Werte statt der zufaelligen Pferdewerte. */
    @Override
    protected void randomizeAttributes(final RandomSource zufall)
    {
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(STUERMT, false);
        builder.define(VARIANTE, "");
    }

    @Override
    public String variante()
    {
        return entityData.get(VARIANTE);
    }

    @Override
    protected net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.LootTable> getDefaultLootTable()
    {
        return Varianten.loot(this, super.getDefaultLootTable());
    }

    @Override
    public void setzeVariante(final String variante)
    {
        entityData.set(VARIANTE, variante == null ? "" : variante);
        if (GOLDHORN.equals(variante) && !level().isClientSide())
        {
            getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(GOLD_TEMPO);
            getAttribute(Attributes.JUMP_STRENGTH).setBaseValue(GOLD_SPRUNG);
        }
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

    public boolean stuermt()
    {
        return entityData.get(STUERMT);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new AnsturmGoal());
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.7));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 6f));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this)
        {
            @Override
            public boolean canUse()
            {
                return !isTamed() && super.canUse();
            }
        }.setAlertOthers());
    }

    @Override
    protected void addBehaviourGoals()
    {
    }

    @Override
    public boolean canEatGrass()
    {
        return false;
    }

    /** Kein Aufbaeumen wie beim Pferd: Sonst erstarrt er bei jedem dritten Treffer eine Sekunde, auch mitten im Ansturm. */
    @Override
    protected boolean canPerformRearing()
    {
        return false;
    }

    protected boolean zaehmfutter(final ItemStack stack)
    {
        return stack.is(Items.HAY_BLOCK);
    }

    @Override
    public InteractionResult mobInteract(final Player spieler, final InteractionHand hand)
    {
        final ItemStack stack = spieler.getItemInHand(hand);
        if (!isTamed() && !isBaby() && zaehmfutter(stack) && getTarget() == null)
        {
            if (!level().isClientSide())
            {
                if (!spieler.getAbilities().instabuild)
                {
                    stack.shrink(1);
                }
                zaehmversuch(spieler, getRandom().nextInt(3) == 0);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (!isTamed())
        {
            return InteractionResult.PASS;
        }
        return super.mobInteract(spieler, hand);
    }

    public void zaehmversuch(final Player spieler, final boolean erfolg)
    {
        if (erfolg)
        {
            tameWithName(spieler);
            Ziele.vergessen(this);
            getNavigation().stop();
            setPersistenceRequired();
            Bestiarium.gezaehmt(this, spieler);
        }
        else
        {
            level().broadcastEntityEvent(this, (byte) 6);
        }
    }

    @Override
    public void setTarget(final LivingEntity ziel)
    {
        super.setTarget(isTamed() ? null : ziel);
    }

    @Override
    public boolean wild()
    {
        return !isTamed();
    }

    @Override
    public boolean removeWhenFarAway(final double abstand)
    {
        return !isTamed();
    }

    @Override
    public boolean canMate(final Animal anderes)
    {
        return false;
    }

    @Override
    public AgeableMob getBreedOffspring(final ServerLevel level, final AgeableMob partner)
    {
        return null;
    }

    /**
     * Trifft das Ziel mit dem Ansturm: Ein erhobener Schild wird gebrochen (5 Sekunden Abklingzeit), dann Schaden
     * und starker Rueckstoss.
     *
     * @return ob getroffen
     */
    public boolean rammen(final LivingEntity ziel)
    {
        if (ziel instanceof Player p && p.isBlocking())
        {
            p.disableShield();
        }
        final boolean getroffen = doHurtTarget(ziel);
        if (getroffen)
        {
            final Vec3 r = ziel.position().subtract(position()).normalize();
            ziel.knockback(1.6, -r.x, -r.z);
            ziel.hurtMarked = true;
        }
        return getroffen;
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return FremdeSounds.HORNTRAEGER_RUF.get();
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.HORNTRAEGER_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.HORNTRAEGER_TOD.get();
    }

    @Override
    protected SoundEvent getAngrySound()
    {
        return FremdeSounds.HORNTRAEGER_RUF.get();
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new Bewegung<>(this, state -> {
            if (stuermt())
            {
                return state.setAndContinue(RENNEN);
            }
            return state.setAndContinue(state.isMoving() ? DefaultAnimations.WALK : DefaultAnimations.IDLE);
        }));
        controllers.add(Animationen.ausloeser(this, "scharren", SCHARREN));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache()
    {
        return cache;
    }

    /**
     * Ansturm in drei Phasen: scharren (stehen, Blick aufs Ziel), stuermen (geradeaus aufs Ziel, schnell), Pause.
     */
    private class AnsturmGoal extends Goal
    {
        private int phase;
        private int zeit;

        AnsturmGoal()
        {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse()
        {
            final LivingEntity ziel = getTarget();
            return !isTamed() && !isVehicle() && ziel != null && ziel.isAlive() && distanceToSqr(ziel) < 24 * 24;
        }

        @Override
        public boolean canContinueToUse()
        {
            return canUse();
        }

        @Override
        public void start()
        {
            phase = 0;
            zeit = ANLAUF_TICKS;
            getNavigation().stop();
            triggerAnim("ausloeser", "scharren");
        }

        @Override
        public void stop()
        {
            entityData.set(STUERMT, false);
            getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick()
        {
            return true;
        }

        @Override
        public void tick()
        {
            final LivingEntity ziel = getTarget();
            if (ziel == null)
            {
                return;
            }
            getLookControl().setLookAt(ziel, 30f, 30f);
            zeit--;
            switch (phase)
            {
                case 0 -> {
                    if (zeit <= 0)
                    {
                        phase = 1;
                        zeit = LAUF_TICKS;
                        entityData.set(STUERMT, true);
                        level().playSound(null, blockPosition(), FremdeSounds.HORNTRAEGER_ANSTURM.get(), SoundSource.HOSTILE, 1.5f, 1f);
                    }
                }
                case 1 -> {
                    getNavigation().moveTo(ziel, 2.4);
                    final double reichweite = getBbWidth() * 0.5 + ziel.getBbWidth() * 0.5 + 1.2;
                    if (distanceToSqr(ziel) <= reichweite * reichweite && getSensing().hasLineOfSight(ziel))
                    {
                        rammen(ziel);
                        pause();
                    }
                    else if (zeit <= 0)
                    {
                        pause();
                    }
                }
                default -> {
                    if (zeit <= 0)
                    {
                        start();
                    }
                }
            }
        }

        private void pause()
        {
            phase = 2;
            zeit = PAUSE_TICKS;
            entityData.set(STUERMT, false);
            getNavigation().stop();
        }
    }
}
