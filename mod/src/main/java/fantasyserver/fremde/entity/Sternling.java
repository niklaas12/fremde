package fantasyserver.fremde.entity;

import fantasyserver.fremde.bestiarium.Art;
import fantasyserver.fremde.bestiarium.Bestiarium;
import fantasyserver.fremde.bestiarium.BestiariumWissen;
import fantasyserver.fremde.bestiarium.Faehrte;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.List;

/**
 * Sternling (verborgene Art, Ring 4, ueberall an der Oberflaeche, nachts bei klarem Himmel, passiv, Lichtgeister). Ein
 * kleines Lichtwesen wie ein gefallener Stern.
 * <ul>
 *     <li>Er hupft umher und flieht schnell vor jedem, der ihm auf {@link #FLUCHT} Bloecke nahe kommt, ohne zu schleichen.</li>
 *     <li>Wer ihn schleichend mit leerer Hand beruehrt, darf sich etwas wuenschen: Er verraet eine Art, die im Bestiarium
 *     noch fehlt, mit Ring und Jahreszeit. Fehlt keine mehr, gibt er Sternenglueck (Vanilla-Glueck fuer {@link #GLUECK_TICKS}
 *     Ticks, einen Spieltag). Dazu {@link #STAUB_MIN} bis {@link #STAUB_MAX} Sternstaub. Danach steigt er
 *     zum Himmel auf und verschwindet.</li>
 *     <li>Bei Tagesanbruch oder wenn es zu regnen beginnt, zieht er weiter.</li>
 * </ul>
 */
public class Sternling extends PathfinderMob implements GeoEntity, SeltenesWesen
{
    public static final float FLUCHT = 8f;
    public static final int GLUECK_TICKS = 24_000;
    public static final int STAUB_MIN = 1;
    public static final int STAUB_MAX = 2;
    public static final int AUFSTIEG_TICKS = 40;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final Verweilen verweilen = new Verweilen();
    private int aufstieg;

    public Sternling(final EntityType<? extends Sternling> type, final Level level)
    {
        super(type, level);
        xpReward = 3;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 6).add(Attributes.MOVEMENT_SPEED, 0.3);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Player.class, FLUCHT, 1.6, 2.2, p -> p instanceof Player s && Mondhirsch.verscheucht(s)));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    public boolean steigtAuf()
    {
        return aufstieg > 0;
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (level().isClientSide())
        {
            if (getRandom().nextInt(steigtAuf() ? 1 : 5) == 0)
            {
                level().addParticle(ParticleTypes.END_ROD, getRandomX(0.5), getY() + getRandom().nextDouble() * 0.5, getRandomZ(0.5), 0, 0.01, 0);
            }
            return;
        }
        final ServerLevel level = (ServerLevel) level();
        if (aufstieg > 0)
        {
            setDeltaMovement(0, 0.35, 0);
            if (--aufstieg == 0)
            {
                level.sendParticles(ParticleTypes.FIREWORK, getX(), getY() + 0.3, getZ(), 20, 0.2, 0.2, 0.2, 0.05);
                discard();
            }
            return;
        }
        if (!hasCustomName() && (level.isDay() || level.isRaining()) || verweilen.tick(this))
        {
            SeltenesWesen.weiterziehen(this);
        }
    }

    @Override
    public InteractionResult mobInteract(final Player spieler, final InteractionHand hand)
    {
        if (hand != InteractionHand.MAIN_HAND || !spieler.getItemInHand(hand).isEmpty())
        {
            return super.mobInteract(spieler, hand);
        }
        if (spieler instanceof ServerPlayer sp)
        {
            wuensche(sp);
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    /**
     * Der Wunsch: nur schleichend und nur einmal, danach steigt er auf.
     *
     * @return true, wenn der Wunsch erfuellt ist
     */
    public boolean wuensche(final ServerPlayer spieler)
    {
        if (steigtAuf())
        {
            return false;
        }
        if (!spieler.isShiftKeyDown())
        {
            spieler.displayClientMessage(Component.translatable("entity.fremde.sternling.schleichen").withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        final ItemStack staub = new ItemStack(FremdeItems.STERNSTAUB.get(), STAUB_MIN + getRandom().nextInt(STAUB_MAX - STAUB_MIN + 1));
        if (!spieler.getInventory().add(staub))
        {
            spieler.drop(staub, false);
        }
        // Erst eintragen, damit er sich nicht selbst verraet
        Bestiarium.gezaehmt(this, spieler);
        final Art art = fehlende(spieler);
        if (art == null)
        {
            spieler.addEffect(new MobEffectInstance(MobEffects.LUCK, GLUECK_TICKS, 0), this);
        }
        else
        {
            spieler.sendSystemMessage(Component.translatable("entity.fremde.sternling.verrat", art.anzeigename(),
                    Faehrte.von(spieler.getServer(), art).text()).withStyle(ChatFormatting.YELLOW));
        }
        spieler.displayClientMessage(Component.translatable("entity.fremde.sternling.wunsch").withStyle(ChatFormatting.YELLOW), true);
        level().playSound(null, blockPosition(), FremdeSounds.STERNLING_WUNSCH.get(), SoundSource.NEUTRAL, 1.2f, 1f);
        aufstieg = AUFSTIEG_TICKS;
        setNoGravity(true);
        noPhysics = true;
        getNavigation().stop();
        return true;
    }

    /** Eine zufaellige Art, die der Spieler noch nicht kennt, lieber eine, die gerade irgendwo vorkommt. Sonst null. */
    private Art fehlende(final ServerPlayer spieler)
    {
        final BestiariumWissen wissen = Bestiarium.wissen(spieler);
        final List<Art> fehlen = Art.alle().stream().filter(a -> wissen.stufe(a.id()) == BestiariumWissen.UNBEKANNT).toList();
        final List<Art> auffindbar = fehlen.stream().filter(a -> Faehrte.von(spieler.getServer(), a).irgendwo()).toList();
        final List<Art> wahl = auffindbar.isEmpty() ? fehlen : auffindbar;
        return wahl.isEmpty() ? null : wahl.get(getRandom().nextInt(wahl.size()));
    }

    @Override
    public boolean causeFallDamage(final float distanz, final float faktor, final DamageSource quelle)
    {
        return false;
    }

    @Override
    protected void checkFallDamage(final double y, final boolean amBoden, final BlockState zustand, final BlockPos pos)
    {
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
        tag.putInt("Aufstieg", aufstieg);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        verweilen.laden(tag);
        // Sonst hinge er nach dem Laden schwerelos in der Luft und erfuellte einen zweiten Wunsch
        aufstieg = tag.getInt("Aufstieg");
        noPhysics = aufstieg > 0;
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return FremdeSounds.STERNLING_RUF.get();
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.STERNLING_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.STERNLING_TOD.get();
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        Animationen.laufenUndAngriff(this, controllers, null);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache()
    {
        return cache;
    }
}
