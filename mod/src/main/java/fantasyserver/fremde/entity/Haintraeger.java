package fantasyserver.fremde.entity;

import fantasyserver.fremde.bestiarium.Bestiarium;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.selten.Selten;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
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
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Haintraeger (legendaere Art, Kolosse, Ring 2 und 3, Ebene, Wald und Berge, tagsueber bei Regen, passiv). Ein riesiger,
 * uralter Panzerkoloss mit einem kleinen Hain auf dem Ruecken.
 * <ul>
 *     <li>Pfluecken (Rechtsklick mit leerer Hand): eine Hainbluete, pro Spieler einmal je Erscheinen.</li>
 *     <li>Erlegen: Uraltpanzer. Die Region faellt auf "Erwacht", und er kehrt fuer diesen Spieler nie wieder.
 *     Geschosse prallen an seinem Panzer ab.</li>
 *     <li>Hoert der Regen auf, zieht er nach {@link #TROCKEN_ABZUG} Ticks weiter, benannt bleibt er.</li>
 * </ul>
 */
public class Haintraeger extends PathfinderMob implements GeoEntity, SeltenesWesen
{
    private static final RawAnimation PFLUECKEN = RawAnimation.begin().thenPlay("misc.pfluecken");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final Verweilen verweilen = new Verweilen();
    private final Set<UUID> gepflueckt = new HashSet<>();
    /** Ticks seit dem Ende des Regens. Nach {@link #TROCKEN_ABZUG} zieht er weiter. */
    private int trocken;
    public static final int TROCKEN_ABZUG = 600;

    public Haintraeger(final EntityType<? extends Haintraeger> type, final Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 300).add(Attributes.ARMOR, 16).add(Attributes.ARMOR_TOUGHNESS, 8)
                .add(Attributes.MOVEMENT_SPEED, 0.12).add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.STEP_HEIGHT, 2.1);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (level().isClientSide())
        {
            if (getRandom().nextInt(10) == 0)
            {
                level().addParticle(ParticleTypes.SPORE_BLOSSOM_AIR, getRandomX(1.0), getY() + getBbHeight() + 0.3, getRandomZ(1.0), 0, -0.01, 0);
            }
            return;
        }
        trocken = level().isRaining() ? 0 : trocken + 1;
        if (trocken > TROCKEN_ABZUG && !hasCustomName() || verweilen.tick(this))
        {
            SeltenesWesen.weiterziehen(this);
        }
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        if (quelle.is(DamageTypeTags.IS_PROJECTILE))
        {
            playSound(SoundEvents.SHIELD_BLOCK, 1f, 0.6f);
            return false;
        }
        return super.hurt(quelle, menge);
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
            pfluecken(sp);
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    /**
     * Eine Hainbluete, pro Spieler einmal je Erscheinen. Zaehlt im Bestiarium als erforscht.
     *
     * @return true, wenn der Spieler eine Bluete bekommen hat
     */
    public boolean pfluecken(final ServerPlayer spieler)
    {
        if (!gepflueckt.add(spieler.getUUID()))
        {
            spieler.displayClientMessage(Component.translatable("entity.fremde.haintraeger.schon_gepflueckt").withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        final ItemStack bluete = new ItemStack(FremdeItems.HAINBLUETE_ITEM.get());
        if (!spieler.getInventory().add(bluete))
        {
            spieler.drop(bluete, false);
        }
        Bestiarium.gezaehmt(this, spieler);
        spieler.displayClientMessage(Component.translatable("entity.fremde.haintraeger.gepflueckt").withStyle(ChatFormatting.GREEN), true);
        final ServerLevel level = (ServerLevel) level();
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + getBbHeight(), getZ(), 20, 1.0, 0.4, 1.0, 0.02);
        level.playSound(null, blockPosition(), SoundEvents.AZALEA_LEAVES_BREAK, SoundSource.NEUTRAL, 1.5f, 1f);
        triggerAnim("ausloeser", "pfluecken");
        return true;
    }

    public boolean gepflueckt(final UUID spieler)
    {
        return gepflueckt.contains(spieler);
    }

    @Override
    public void die(final DamageSource quelle)
    {
        if (!level().isClientSide() && !isRemoved() && !dead && quelle.getEntity() instanceof ServerPlayer spieler)
        {
            Selten.legendeErlegt(spieler.serverLevel(), this, spieler);
        }
        super.die(quelle);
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
        gepflueckt.forEach(u -> liste.add(NbtUtils.createUUID(u)));
        tag.put("Gepflueckt", liste);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        verweilen.laden(tag);
        gepflueckt.clear();
        tag.getList("Gepflueckt", Tag.TAG_INT_ARRAY).forEach(e -> gepflueckt.add(NbtUtils.loadUUID(e)));
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return SoundEvents.SNIFFER_IDLE;
    }

    @Override
    public float getVoicePitch()
    {
        return super.getVoicePitch() * 0.6f;
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return SoundEvents.TURTLE_HURT;
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return SoundEvents.TURTLE_DEATH;
    }

    @Override
    protected float getSoundVolume()
    {
        return 1.5f;
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        Animationen.laufenUndAngriff(this, controllers, null);
        controllers.add(Animationen.ausloeser(this, "pfluecken", PFLUECKEN));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache()
    {
        return cache;
    }
}
