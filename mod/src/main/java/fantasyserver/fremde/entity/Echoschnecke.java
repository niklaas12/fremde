package fantasyserver.fremde.entity;

import fantasyserver.fremde.bestiarium.Bestiarium;
import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Echoschnecke (verborgene Art, Ring 4, Tiefes Dunkel, immer, passiv, Tiefenwesen). Eine dunkle Schnecke mit einem Gehaeuse
 * aus Sculk, das tuerkis pulsiert.
 * <ul>
 *     <li>Erschreckt (getroffen oder ein Spieler kommt auf {@link #SCHEU} Bloecke heran, ohne zu schleichen) zieht sie sich
 *     {@link #VERSTECK_TICKS} lang in ihr Gehaeuse zurueck: Sie bewegt sich nicht und nimmt nur ein Viertel Schaden.</li>
 *     <li>Mit Amethystscherben gefuettert laesst sie eine Echoscherbe zurueck, hoechstens einmal pro Spieler und Begegnung.</li>
 * </ul>
 */
public class Echoschnecke extends PathfinderMob implements GeoEntity, SeltenesWesen
{
    public static final double SCHEU = 4;
    public static final int VERSTECK_TICKS = 100;
    private static final EntityDataAccessor<Boolean> VERBORGEN = SynchedEntityData.defineId(Echoschnecke.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation VERBERGEN = RawAnimation.begin().thenLoop("misc.hide");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final Verweilen verweilen = new Verweilen();
    private final Set<UUID> gefuettert = new HashSet<>();
    private int versteck;

    public Echoschnecke(final EntityType<? extends Echoschnecke> type, final Level level)
    {
        super(type, level);
        xpReward = 5;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 16).add(Attributes.MOVEMENT_SPEED, 0.12)
                .add(Attributes.ARMOR, 4);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(VERBORGEN, false);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    public boolean verborgen()
    {
        return entityData.get(VERBORGEN);
    }

    @Override
    protected boolean isImmobile()
    {
        return verborgen() || super.isImmobile();
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (level().isClientSide())
        {
            // das Gehaeuse pulsiert
            if (!verborgen() && getRandom().nextInt(20) == 0)
            {
                level().addParticle(ParticleTypes.SCULK_CHARGE_POP, getRandomX(0.4), getY() + 0.6, getRandomZ(0.4), 0, 0.02, 0);
            }
            return;
        }
        if (!isAlive())
        {
            return;
        }
        if (verweilen.tick(this))
        {
            SeltenesWesen.weiterziehen(this);
            return;
        }
        if (versteck > 0)
        {
            if (--versteck == 0)
            {
                // Steht der Stoerenfried noch da, bleibt sie drin, statt alle fuenf Sekunden kurz hervorzukommen
                if (gestoert())
                {
                    versteck = VERSTECK_TICKS;
                }
                else
                {
                    entityData.set(VERBORGEN, false);
                }
            }
        }
        else if (tickCount % 5 == 0 && gestoert())
        {
            verbergen();
        }
    }

    /** Ein Spieler in der Naehe, der nicht schleicht. */
    private boolean gestoert()
    {
        return level().getNearestPlayer(getX(), getY(), getZ(), SCHEU, e -> e instanceof Player p && Mondhirsch.verscheucht(p)) != null;
    }

    /** Zieht sich ins Gehaeuse zurueck. */
    public void verbergen()
    {
        if (versteck <= 0)
        {
            level().playSound(null, blockPosition(), FremdeSounds.ECHOSCHNECKE_VERBERGEN.get(), SoundSource.NEUTRAL, 1f, 1f);
        }
        versteck = VERSTECK_TICKS;
        entityData.set(VERBORGEN, true);
        getNavigation().stop();
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final float wirkt = verborgen() && !quelle.is(DamageTypeTags.BYPASSES_INVULNERABILITY) ? menge / 4f : menge;
        final boolean getroffen = super.hurt(quelle, wirkt);
        if (getroffen && !level().isClientSide() && isAlive())
        {
            verbergen();
        }
        return getroffen;
    }

    @Override
    public InteractionResult mobInteract(final Player spieler, final InteractionHand hand)
    {
        final ItemStack stack = spieler.getItemInHand(hand);
        if (!stack.is(Items.AMETHYST_SHARD))
        {
            return super.mobInteract(spieler, hand);
        }
        if (spieler instanceof ServerPlayer sp && fuettern(sp))
        {
            stack.consume(1, spieler);
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    /**
     * Gefuettert laesst sie eine Echoscherbe zurueck, pro Spieler einmal je Begegnung. Nicht, solange sie im Gehaeuse ist.
     *
     * @return true, wenn sie gefressen hat
     */
    public boolean fuettern(final ServerPlayer spieler)
    {
        if (verborgen())
        {
            return false;
        }
        if (!gefuettert.add(spieler.getUUID()))
        {
            spieler.displayClientMessage(Component.translatable("entity.fremde.echoschnecke.satt").withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        spawnAtLocation(new ItemStack(Items.ECHO_SHARD));
        Bestiarium.gezaehmt(this, spieler);
        final ServerLevel level = (ServerLevel) level();
        level.sendParticles(ParticleTypes.SCULK_SOUL, getX(), getY() + 0.6, getZ(), 6, 0.3, 0.2, 0.3, 0.02);
        level.playSound(null, blockPosition(), FremdeSounds.ECHOSCHNECKE_FRESSEN.get(), SoundSource.NEUTRAL, 1f, 1f);
        return true;
    }

    public boolean gefuettert(final UUID spieler)
    {
        return gefuettert.contains(spieler);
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
        final ListTag liste = new ListTag();
        gefuettert.forEach(u -> liste.add(NbtUtils.createUUID(u)));
        tag.put("Gefuettert", liste);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        verweilen.laden(tag);
        gefuettert.clear();
        tag.getList("Gefuettert", Tag.TAG_INT_ARRAY).forEach(e -> gefuettert.add(NbtUtils.loadUUID(e)));
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return FremdeSounds.ECHOSCHNECKE_RUF.get();
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.ECHOSCHNECKE_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.ECHOSCHNECKE_TOD.get();
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar c)
    {
        c.add(new Bewegung<>(this, state -> {
            if (verborgen())
            {
                return state.setAndContinue(VERBERGEN);
            }
            return state.setAndContinue(state.isMoving() ? DefaultAnimations.WALK : DefaultAnimations.IDLE);
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache()
    {
        return cache;
    }
}
