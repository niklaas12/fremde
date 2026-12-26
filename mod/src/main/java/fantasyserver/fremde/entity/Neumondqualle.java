package fantasyserver.fremde.entity;

import fantasyserver.fremde.bestiarium.Bestiarium;
import fantasyserver.fremde.inhalt.FremdeEffekte;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.FremdeSounds;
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
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.SmoothSwimmingLookControl;
import net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Neumondqualle (legendaere Art, Ring 3, Tiefsee, nur nachts bei Neumond, passiv, Fangarmwesen). Eine riesige,
 * durchscheinende Qualle mit leuchtenden Fangfaeden; das Gegenstueck zum Mondhirsch.
 * <ul>
 *     <li>Ihre Fangfaeden nesseln jeden, der sie beruehrt ({@link #NESSEL_SCHADEN} Schaden und Gift), ausser Spieler, die
 *     schleichen, und Wesen der Fremde.</li>
 *     <li>Beruehren (Rechtsklick mit leerer Hand): Tiefensegen fuer einen Spieltag (Wasseratmung, unter Wasser Nachtsicht,
 *     Wesen der Fremde im Wasser greifen nur an, wenn man sie zuerst angreift) und eine Tiefenperle. Pro Spieler einmal je Erscheinen.</li>
 *     <li>Erlegen: Quallenkrone. Die Region faellt auf "Erwacht", und die Neumondqualle kehrt fuer diesen Spieler nie wieder.
 *     Getroffen sinkt sie ab.</li>
 *     <li>Bei Tagesanbruch zieht sie weiter.</li>
 * </ul>
 */
public class Neumondqualle extends WaterAnimal implements GeoEntity, SeltenesWesen
{
    public static final float NESSEL_SCHADEN = 3f;
    public static final int NESSEL_ABKLINGEN = 20;
    public static final int SEGEN_DAUER = FremdeEffekte.MONDSEGEN_DAUER;
    private static final RawAnimation SEGNEN = RawAnimation.begin().thenPlay("attack.cast");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final Verweilen verweilen = new Verweilen();
    private final Set<UUID> gesegnet = new HashSet<>();
    private int nesselAbklingen;

    public Neumondqualle(final EntityType<? extends Neumondqualle> type, final Level level)
    {
        super(type, level);
        moveControl = new SmoothSwimmingMoveControl(this, 85, 10, 0.02f, 0.1f, true);
        lookControl = new SmoothSwimmingLookControl(this, 10);
        xpReward = 30;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 120).add(Attributes.MOVEMENT_SPEED, 0.4)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected PathNavigation createNavigation(final Level level)
    {
        return new WaterBoundPathNavigation(this, level);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(4, new RandomSwimmingGoal(this, 0.8, 60));
    }

    @Override
    public void travel(final Vec3 eingabe)
    {
        if (isControlledByLocalInstance() && isInWater())
        {
            // SmoothSwimmingMoveControl hebt jeden Tick um 0.005 an: ausgleichen, sonst treibt das Wesen in Ruhe zur Oberflaeche
            setDeltaMovement(getDeltaMovement().add(0, -0.005, 0));
            moveRelative(getSpeed(), eingabe);
            move(MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(0.9));
            return;
        }
        super.travel(eingabe);
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (level().isClientSide())
        {
            // leuchtende Blaeschen steigen ueber ihr auf: der Hinweis, dass sie in der Naehe ist
            if (getRandom().nextInt(2) == 0)
            {
                level().addParticle(ParticleTypes.GLOW, getRandomX(0.8), getY() + getBbHeight(), getRandomZ(0.8), 0, 0.08, 0);
            }
            if (getRandom().nextInt(3) == 0)
            {
                level().addParticle(ParticleTypes.BUBBLE_COLUMN_UP, getRandomX(0.6), getY() + getBbHeight(), getRandomZ(0.6), 0, 0.1, 0);
            }
            return;
        }
        final ServerLevel level = (ServerLevel) level();
        // Benannt bleibt sie auch bei Tag (01, Abschnitt 10)
        if (level.isDay() && !hasCustomName() || verweilen.tick(this))
        {
            schimmer(level);
            SeltenesWesen.weiterziehen(this);
            return;
        }
        if (nesselAbklingen > 0)
        {
            nesselAbklingen--;
        }
        else
        {
            nesseln();
        }
    }

    /**
     * Nesselt alle, die sie gerade beruehren.
     *
     * @return Anzahl genesselter
     */
    public int nesseln()
    {
        int n = 0;
        for (final LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.3), this::nesseltVor))
        {
            if (e.hurt(damageSources().mobAttack(this), NESSEL_SCHADEN))
            {
                e.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 0), this);
                n++;
            }
        }
        if (n > 0)
        {
            nesselAbklingen = NESSEL_ABKLINGEN;
            playSound(FremdeSounds.LICHTQUALLE_NESSELN.get(), 1.2f, 0.6f);
        }
        return n;
    }

    private boolean nesseltVor(final LivingEntity e)
    {
        if (e == this || e instanceof FremdWesen || !e.isAlive())
        {
            return false;
        }
        return !(e instanceof Player p) || !p.isCreative() && !p.isSpectator() && !p.isShiftKeyDown();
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
            segne(sp);
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    /**
     * Tiefensegen und Tiefenperle, pro Spieler einmal je Erscheinen.
     *
     * @return true, wenn der Spieler gesegnet wurde
     */
    public boolean segne(final ServerPlayer spieler)
    {
        if (!gesegnet.add(spieler.getUUID()))
        {
            spieler.displayClientMessage(Component.translatable("entity.fremde.neumondqualle.schon_gesegnet").withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        spieler.addEffect(new MobEffectInstance(FremdeEffekte.TIEFENSEGEN, SEGEN_DAUER, 0), this);
        spieler.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, SEGEN_DAUER, 0), this);
        final ItemStack perle = new ItemStack(FremdeItems.TIEFENPERLE.get());
        if (!spieler.getInventory().add(perle))
        {
            spieler.drop(perle, false);
        }
        Bestiarium.gezaehmt(this, spieler);
        spieler.displayClientMessage(Component.translatable("entity.fremde.neumondqualle.segen").withStyle(ChatFormatting.AQUA), true);
        final ServerLevel level = (ServerLevel) level();
        level.sendParticles(ParticleTypes.GLOW, getX(), getY() + getBbHeight() / 2, getZ(), 40, 1.2, 0.8, 1.2, 0.05);
        level.playSound(null, blockPosition(), FremdeSounds.NEUMONDQUALLE_SEGEN.get(), SoundSource.NEUTRAL, 1.5f, 1f);
        triggerAnim("ausloeser", "segnen");
        return true;
    }

    public boolean gesegnet(final UUID spieler)
    {
        return gesegnet.contains(spieler);
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean getroffen = super.hurt(quelle, menge);
        if (getroffen && !level().isClientSide() && isInWater())
        {
            // getroffen sinkt sie ab
            setDeltaMovement(getDeltaMovement().add(0, -0.4, 0));
        }
        return getroffen;
    }

    private void schimmer(final ServerLevel level)
    {
        level.sendParticles(ParticleTypes.GLOW, getX(), getY() + 1, getZ(), 30, 1.2, 0.8, 1.2, 0.03);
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
    public boolean wild()
    {
        return false;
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
        gesegnet.forEach(u -> liste.add(NbtUtils.createUUID(u)));
        tag.put("Gesegnet", liste);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        verweilen.laden(tag);
        gesegnet.clear();
        tag.getList("Gesegnet", Tag.TAG_INT_ARRAY).forEach(e -> gesegnet.add(NbtUtils.loadUUID(e)));
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return FremdeSounds.NEUMONDQUALLE_RUF.get();
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.NEUMONDQUALLE_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.NEUMONDQUALLE_TOD.get();
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar c)
    {
        c.add(Animationen.schwimmenLaufen(this));
        c.add(Animationen.ausloeser(this, "segnen", SEGNEN));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache()
    {
        return cache;
    }
}
