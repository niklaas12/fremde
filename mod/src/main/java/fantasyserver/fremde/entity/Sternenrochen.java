package fantasyserver.fremde.entity;

import fantasyserver.fremde.bestiarium.Bestiarium;
import fantasyserver.fremde.inhalt.FremdeEffekte;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.selten.Selten;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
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
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Sternenrochen (legendaere Art, Ring 4, ueberall an der Oberflaeche, nur nachts bei klarem Himmel, passiv, Himmelsrochen).
 * Das Gegenstueck zum Wolkenrochen: Er bannt nicht, er schuetzt.
 * <ul>
 *     <li>Er gleitet in weiten Kreisen {@link #KREIS_HOEHE} Bloecke ueber dem Ort, an dem er erschienen ist, und zieht einen
 *     Schweif aus Sternenstaub hinter sich her.</li>
 *     <li>Neugier: Steht ein Spieler im Umkreis von {@link #NEUGIER} Bloecken still und schleicht, sinkt er zu ihm herab, bis
 *     man ihn beruehren kann. Wer sich ihm auf {@link #SCHEU} Bloecke aufrecht naehert oder ihn trifft, verscheucht ihn: Er
 *     steigt {@link #AUFSTIEG_TICKS} Ticks lang wieder auf.</li>
 *     <li>Beruehren (Rechtsklick mit leerer Hand): Himmelssegen fuer einen Spieltag und eine Sternenschuppe, pro Spieler einmal
 *     je Erscheinen.</li>
 *     <li>Erlegen: Sternenhaut. Die Region faellt auf "Erwacht", und der Sternenrochen kehrt fuer diesen Spieler nie wieder.</li>
 *     <li>Bei Tagesanbruch oder Regen zieht er weiter.</li>
 * </ul>
 */
public class Sternenrochen extends PathfinderMob implements GeoEntity, SeltenesWesen
{
    public static final int KREIS_HOEHE = 24;
    public static final double NEUGIER = 48;
    public static final double SCHEU = 10;
    public static final int AUFSTIEG_TICKS = 100;
    /** So hoch ueber dem Spieler schwebt er, wenn er neugierig herabgesunken ist (Unterseite in Reichweite). */
    public static final double SCHWEBE_HOEHE = 2.5;

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final Verweilen verweilen = new Verweilen();
    private final Set<UUID> gesegnet = new HashSet<>();
    private final Map<UUID, Vec3> letztePos = new HashMap<>();
    private double hoehe = Double.NaN;
    private float kurs;
    private int aufstieg;
    private Player neugierig;

    public Sternenrochen(final EntityType<? extends Sternenrochen> type, final Level level)
    {
        super(type, level);
        moveControl = new Flugsteuerung(this);
        setNoGravity(true);
        xpReward = 40;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 120).add(Attributes.ARMOR, 4)
                .add(Attributes.MOVEMENT_SPEED, 0.2).add(Attributes.FLYING_SPEED, 0.3).add(Attributes.FOLLOW_RANGE, 48)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected PathNavigation createNavigation(final Level level)
    {
        final FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        return nav;
    }

    @Override
    protected void registerGoals()
    {
    }

    // ---------------------------------------------------------------- Gleiten und Neugier

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (level().isClientSide())
        {
            // Schweif aus Sternenstaub
            if (tickCount % 2 == 0)
            {
                final double r = Mth.DEG_TO_RAD * getYRot();
                level().addParticle(ParticleTypes.END_ROD, getX() + Mth.sin((float) r) * 3 + (getRandom().nextDouble() - 0.5),
                        getY() + 0.3, getZ() - Mth.cos((float) r) * 3 + (getRandom().nextDouble() - 0.5), 0, -0.01, 0);
            }
            if (getRandom().nextInt(4) == 0)
            {
                level().addParticle(ParticleTypes.FIREWORK, getRandomX(1.0), getY() + 0.5, getRandomZ(1.0), 0, -0.02, 0);
            }
        }
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        final ServerLevel level = (ServerLevel) level();
        if (Double.isNaN(hoehe))
        {
            hoehe = Math.min(level.getMaxBuildHeight() - 4, getY() + KREIS_HOEHE);
            kurs = getYRot();
        }
        if (!hasCustomName() && (level.isDay() || level.isRaining()) || verweilen.tick(this))
        {
            SeltenesWesen.weiterziehen(this);
            return;
        }
        if (tickCount % 20 == 0)
        {
            neugierig = aufstieg > 0 ? null : stillerSchleicher(level);
            merkePositionen(level);
        }
        if (tickCount % 5 == 0 && aufstieg <= 0
                && level.getNearestPlayer(getX(), getY(), getZ(), SCHEU, e -> e instanceof Player p && Mondhirsch.verscheucht(p)) != null)
        {
            aufsteigen();
        }
        if (aufstieg > 0)
        {
            aufstieg--;
            getMoveControl().setWantedPosition(getX() - Mth.sin(kurs * Mth.DEG_TO_RAD) * 10, hoehe + 8, getZ() + Mth.cos(kurs * Mth.DEG_TO_RAD) * 10, 2.0);
            return;
        }
        if (neugierig != null && neugierig.isAlive())
        {
            // langsam herab zum stillen Schleicher, knapp ueber seinen Kopf
            getMoveControl().setWantedPosition(neugierig.getX(), neugierig.getY() + SCHWEBE_HOEHE, neugierig.getZ(), 0.6);
            return;
        }
        // weite Kreise in seiner Hoehe
        kurs += 1.5f;
        getMoveControl().setWantedPosition(getX() - Mth.sin(kurs * Mth.DEG_TO_RAD) * 10, hoehe, getZ() + Mth.cos(kurs * Mth.DEG_TO_RAD) * 10, 1.0);
    }

    /**
     * @return der naechste Spieler in Sicht, der schleicht und seit der letzten Pruefung (eine Sekunde) still stand. Wer unter Tage oder
     * unter Dach schleicht, zaehlt nicht: Sonst drueckte der Rochen dort gegen den Boden
     */
    private Player stillerSchleicher(final ServerLevel level)
    {
        Player bester = null;
        double abstand = NEUGIER * NEUGIER;
        for (final ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(NEUGIER, 64, NEUGIER)))
        {
            final Vec3 vorher = letztePos.get(p.getUUID());
            final double d = p.distanceToSqr(this);
            if (p.isShiftKeyDown() && !p.isSpectator() && vorher != null && vorher.distanceToSqr(p.position()) < 0.01 && d < abstand
                    && getSensing().hasLineOfSight(p))
            {
                bester = p;
                abstand = d;
            }
        }
        return bester;
    }

    /** Merkt sich die Spielerpositionen fuer die Stillstand-Pruefung (oeffentlich fuer den Test). */
    public void merkePositionen(final ServerLevel level)
    {
        letztePos.clear();
        level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(NEUGIER, 64, NEUGIER)).forEach(p -> letztePos.put(p.getUUID(), p.position()));
    }

    /** Verscheucht: steigt eine Weile auf und vergisst seine Neugier. */
    public void aufsteigen()
    {
        aufstieg = AUFSTIEG_TICKS;
        neugierig = null;
    }

    public boolean steigtAuf()
    {
        return aufstieg > 0;
    }

    public Player neugierig()
    {
        return neugierig;
    }

    public double kreisHoehe()
    {
        return hoehe;
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean getroffen = super.hurt(quelle, menge);
        if (getroffen && !level().isClientSide() && isAlive())
        {
            aufsteigen();
        }
        return getroffen;
    }

    // ---------------------------------------------------------------- Beruehren und Erlegen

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
     * Himmelssegen und Sternenschuppe, pro Spieler einmal je Erscheinen.
     *
     * @return true, wenn der Spieler gesegnet wurde
     */
    public boolean segne(final ServerPlayer spieler)
    {
        if (!gesegnet.add(spieler.getUUID()))
        {
            spieler.displayClientMessage(Component.translatable("entity.fremde.sternenrochen.schon_gesegnet").withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        spieler.addEffect(new MobEffectInstance(FremdeEffekte.HIMMELSSEGEN, FremdeEffekte.HIMMELSSEGEN_DAUER, 0), this);
        final ItemStack schuppe = new ItemStack(FremdeItems.STERNENSCHUPPE.get());
        if (!spieler.getInventory().add(schuppe))
        {
            spieler.drop(schuppe, false);
        }
        Bestiarium.gezaehmt(this, spieler);
        spieler.displayClientMessage(Component.translatable("entity.fremde.sternenrochen.segen").withStyle(ChatFormatting.AQUA), true);
        final ServerLevel level = (ServerLevel) level();
        level.sendParticles(ParticleTypes.END_ROD, spieler.getX(), spieler.getY() + 1.5, spieler.getZ(), 30, 0.6, 0.8, 0.6, 0.02);
        level.playSound(null, blockPosition(), FremdeSounds.STERNENROCHEN_SEGEN.get(), SoundSource.NEUTRAL, 1.5f, 1f);
        return true;
    }

    public boolean gesegnet(final UUID spieler)
    {
        return gesegnet.contains(spieler);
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

    // ---------------------------------------------------------------- Speichern, Sounds, Animation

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
        if (!Double.isNaN(hoehe))
        {
            tag.putDouble("Hoehe", hoehe);
        }
        final ListTag liste = new ListTag();
        gesegnet.forEach(u -> liste.add(NbtUtils.createUUID(u)));
        tag.put("Gesegnet", liste);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        verweilen.laden(tag);
        if (tag.contains("Hoehe"))
        {
            hoehe = tag.getDouble("Hoehe");
            kurs = getYRot();
        }
        gesegnet.clear();
        tag.getList("Gesegnet", Tag.TAG_INT_ARRAY).forEach(e -> gesegnet.add(NbtUtils.loadUUID(e)));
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
    public boolean isPushedByFluid()
    {
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return FremdeSounds.STERNENROCHEN_RUF.get();
    }

    @Override
    public int getAmbientSoundInterval()
    {
        return 300;
    }

    @Override
    protected float getSoundVolume()
    {
        return 3f;
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.STERNENROCHEN_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.STERNENROCHEN_TOD.get();
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(Animationen.fliegenLaufen(this));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache()
    {
        return cache;
    }
}
