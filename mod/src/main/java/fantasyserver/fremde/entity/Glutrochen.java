package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

/**
 * Glutrochen (Tiefe Glut, passiv, gross, Gefallene Tiere). Gleitet halb eingetaucht ueber den Lavasee
 * (docs/fremde/16-welle10b-nether.md, Abschnitt 2.1).
 * <ul>
 *     <li>Mit Feuerschutz und leerer Hand steigt man auf, bis zu zweit. Er schwimmt, wohin er will. Nach einer Magmacreme folgt er
 *     {@link #LENKEN} Ticks lang dem Blick des vorderen Reiters und streift hoechstens alle {@link #HAUT_WIEDER} Ticks eine Gluthaut ab.</li>
 *     <li>Wer auf ihm sitzt, verbrennt nicht ({@link #onSchaden}). Laeuft der Feuerschutz ab, bringt er seine Reiter ans naechste Ufer, das er
 *     geradeaus erreicht.</li>
 *     <li>Geschlagen taucht er ab. Schlaegt ihn ein Reiter, wirft er alle ab.</li>
 * </ul>
 * Er bewegt sich ohne Wegfindung: Der Server setzt jeden Tick die Richtung und prueft voraus, ob dort noch Lava ist.
 */
public class Glutrochen extends NeutralesWesen
{
    public static final double TEMPO = 0.18;
    public static final double TEMPO_REITER = 0.27;
    /** So tief liegt sein Bauch unter der Oberflaeche. Die Fuesse der Reiter bleiben damit darueber. */
    public static final double TIEFGANG = 0.25;
    public static final int LENKEN = 1200;
    public static final int HAUT_WIEDER = 12000;
    /** Weniger Feuerschutz als das: Er sucht das Ufer. */
    public static final int FEUERSCHUTZ_REST = 200;
    public static final int UFER_WEITE = 48;
    public static final int TAUCHEN = 80;
    private static final double SITZ = 0.95;
    private static final int[] AUSWEICHEN = {0, 25, -25, 50, -50, 80, -80, 115, -115, 150, -150, 180};
    private static final RawAnimation SPRINGT = RawAnimation.begin().thenPlay("misc.springen");
    private static final RawAnimation SCHUETTELT = RawAnimation.begin().thenPlay("misc.schuetteln");

    private float kurs = Float.NaN;
    private int lenken;
    private int haut;
    private int tauchen;
    private int sprung;
    private int sprungPause = 400;
    private Vec3 ufer;
    private int uferSuche;

    public Glutrochen(final EntityType<? extends Glutrochen> type, final Level level)
    {
        super(type, level);
        xpReward = 6;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 40).add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8).add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    protected void registerGoals()
    {
    }

    @Override
    public boolean fireImmune()
    {
        return true;
    }

    @Override
    public boolean isPushedByFluid()
    {
        return false;
    }

    @Override
    public boolean isPushable()
    {
        return !isVehicle() && super.isPushable();
    }

    @Override
    public boolean causeFallDamage(final float distanz, final float faktor, final DamageSource quelle)
    {
        return false;
    }

    // ---------------------------------------------------------------- Lava

    private static boolean lava(final Level level, final BlockPos p)
    {
        return level.isLoaded(p) && level.getFluidState(p).is(FluidTags.LAVA);
    }

    private static boolean frei(final Level level, final BlockPos p)
    {
        return level.getBlockState(p).getCollisionShape(level, p).isEmpty() && level.getFluidState(p).isEmpty();
    }

    /** Hoehe der Lavaoberflaeche ueber ihm, oder NaN ausserhalb der Lava. */
    public double oberflaeche()
    {
        final BlockPos.MutableBlockPos p = blockPosition().mutable();
        if (!lava(level(), p) && !lava(level(), p.move(0, -1, 0)))
        {
            return Double.NaN;
        }
        for (int i = 0; i < 24 && lava(level(), p.above()); i++)
        {
            p.move(0, 1, 0);
        }
        return p.getY() + level().getFluidState(p).getHeight(level(), p);
    }

    /** Offener See: tief genug, freie Luft darueber und ringsum Lava. Nur dort erscheint er ({@link fantasyserver.fremde.spawn.Netherboden}). */
    public static boolean see(final Level level, final BlockPos p)
    {
        if (!lava(level, p) || !lava(level, p.below()) || !frei(level, p.above()) || !frei(level, p.above(2)) || !frei(level, p.above(3)))
        {
            return false;
        }
        for (final int r : new int[] {3, 6})
        {
            for (final Direction d : Direction.Plane.HORIZONTAL)
            {
                final BlockPos q = p.relative(d, r);
                if (!lava(level, q) || !frei(level, q.above()))
                {
                    return false;
                }
            }
        }
        return true;
    }

    private static Vec3 richtung(final float winkel)
    {
        return new Vec3(-Mth.sin(winkel * Mth.DEG_TO_RAD), 0, Mth.cos(winkel * Mth.DEG_TO_RAD));
    }

    /** Ist in dieser Richtung so weit noch Lava mit freier Luft darueber, breit genug fuer ihn? */
    private boolean offen(final double spiegel, final float winkel, final double weit)
    {
        final Vec3 hin = richtung(winkel);
        final Vec3 quer = new Vec3(-hin.z, 0, hin.x);
        for (double d = 1.5; d <= weit; d += 1.5)
        {
            for (final double q : new double[] {-1.2, 0, 1.2})
            {
                final Vec3 o = position().add(hin.scale(d)).add(quer.scale(q));
                final BlockPos p = BlockPos.containing(o.x, spiegel - 0.3, o.z);
                if (!lava(level(), p) || !frei(level(), p.above()) || !frei(level(), p.above(2)))
                {
                    return false;
                }
            }
        }
        return true;
    }

    // ---------------------------------------------------------------- Bewegen

    @Override
    public void travel(final Vec3 eingabe)
    {
        if ((isInLava() || sprung > 0) && isControlledByLocalInstance())
        {
            move(MoverType.SELF, getDeltaMovement());
            calculateEntityAnimation(false);
            return;
        }
        super.travel(eingabe);
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        if (Float.isNaN(kurs))
        {
            kurs = getYRot();
        }
        haut = Math.max(0, haut - 1);
        lenken = isVehicle() ? Math.max(0, lenken - 1) : 0;
        tauchen = isVehicle() ? 0 : Math.max(0, tauchen - 1);
        for (final Entity r : getPassengers())
        {
            r.clearFire();
        }
        if (sprung > 0)
        {
            fliegen();
            return;
        }
        final double spiegel = oberflaeche();
        if (Double.isNaN(spiegel))
        {
            gestrandet();
            return;
        }
        ufern();
        final Player lenker = lenken > 0 && getFirstPassenger() instanceof Player p ? p : null;
        final double rest = ufer == null ? 99 : ufer.subtract(position()).horizontalDistance();
        float soll;
        double tempo = isVehicle() ? TEMPO_REITER : tauchen > 0 ? TEMPO_REITER * 1.3 : TEMPO;
        if (ufer != null)
        {
            final Vec3 hin = ufer.subtract(position());
            soll = (float) (Mth.atan2(hin.z, hin.x) * Mth.RAD_TO_DEG) - 90f;
            tempo *= Mth.clamp((rest - 2.2) / 3, 0, 1);
        }
        else if (lenker != null)
        {
            soll = lenker.getYRot();
            if (!offen(spiegel, getYRot(), 2.5))
            {
                tempo = 0;
            }
        }
        else
        {
            kurs += (random.nextFloat() - 0.5f) * 5f;
            soll = kurs;
            for (final int w : AUSWEICHEN)
            {
                if (offen(spiegel, kurs + w, 6))
                {
                    soll = kurs + w;
                    break;
                }
            }
            kurs = soll;
            if (!offen(spiegel, getYRot(), 2))
            {
                tempo *= 0.15;
            }
        }
        drehe(Mth.approachDegrees(getYRot(), soll, isVehicle() ? 5 : 3));
        final double tief = tauchen > 0 && lava(level(), blockPosition().below()) ? 2.4 : TIEFGANG;
        final Vec3 v = getDeltaMovement();
        final Vec3 zug = richtung(getYRot()).scale(tempo);
        setDeltaMovement(Mth.lerp(0.2, v.x, zug.x), Mth.clamp((spiegel - tief - getY()) * 0.25, -0.12, 0.16), Mth.lerp(0.2, v.z, zug.z));
        hasImpulse = true;
        if (!isVehicle() && tauchen == 0 && --sprungPause <= 0)
        {
            sprungPause = 600 + random.nextInt(1200);
            if (offen(spiegel, getYRot(), 9) && lava(level(), blockPosition().below()))
            {
                springe();
            }
        }
    }

    private void drehe(final float winkel)
    {
        setYRot(winkel);
        yBodyRot = winkel;
        yHeadRot = winkel;
    }

    /** Schnellt in einem flachen Bogen aus der Lava. */
    public void springe()
    {
        sprung = 40;
        setDeltaMovement(richtung(getYRot()).scale(0.3).add(0, 0.55, 0));
        triggerAnim("ausloeser", "springen");
        platsch(FremdeSounds.GLUTROCHEN_SPRINGEN.get());
    }

    private void fliegen()
    {
        sprung--;
        setDeltaMovement(getDeltaMovement().add(0, -0.05, 0));
        if (getDeltaMovement().y < 0 && isInLava())
        {
            sprung = 0;
            platsch(SoundEvents.BUCKET_EMPTY_LAVA);
        }
    }

    private void platsch(final net.minecraft.sounds.SoundEvent klang)
    {
        level().playSound(null, blockPosition(), klang, SoundSource.NEUTRAL, 1f, 0.8f);
        if (level() instanceof ServerLevel sl)
        {
            sl.sendParticles(ParticleTypes.LAVA, getX(), getY() + 0.6, getZ(), 12, 0.9, 0.1, 0.9, 0);
        }
    }

    /** Ohne Lava unter sich rutscht er auf die naechste zu. */
    private void gestrandet()
    {
        if (tickCount % 30 != 0 || !onGround())
        {
            return;
        }
        BlockPos.findClosestMatch(blockPosition(), 10, 3, q -> lava(level(), q)).ifPresent(q -> {
            final Vec3 hin = Vec3.atCenterOf(q).subtract(position()).multiply(1, 0, 1).normalize();
            drehe((float) (Mth.atan2(hin.z, hin.x) * Mth.RAD_TO_DEG) - 90f);
            setDeltaMovement(hin.scale(0.45).add(0, 0.35, 0));
            hasImpulse = true;
        });
    }

    // ---------------------------------------------------------------- Reiter

    /** Ob die Hitze diesem Reiter noch eine Weile nichts tut. */
    public static boolean feuerfest(final Entity wer, final int nochTicks)
    {
        if (wer.fireImmune() || wer instanceof Player p && p.getAbilities().invulnerable)
        {
            return true;
        }
        final MobEffectInstance schutz = wer instanceof LivingEntity l ? l.getEffect(MobEffects.FIRE_RESISTANCE) : null;
        return schutz != null && (schutz.isInfiniteDuration() || schutz.getDuration() > nochTicks);
    }

    /** Das Ufer, an das er seine Reiter gerade bringt, oder null. */
    public Vec3 ufer()
    {
        return ufer;
    }

    public boolean gelenkt()
    {
        return lenken > 0;
    }

    private void ufern()
    {
        if (getPassengers().stream().allMatch(r -> feuerfest(r, FEUERSCHUTZ_REST)))
        {
            ufer = null;
            uferSuche = 0;
            return;
        }
        if (ufer == null && --uferSuche <= 0)
        {
            uferSuche = 40;
            ufer = naechstesUfer();
            getPassengers().forEach(r -> melde(r, "meldung.fremde.glutrochen_ufer"));
        }
    }

    /** Das naechste Ufer, das er ohne Umweg erreicht: In 48 Richtungen bis zum Ende der Lava, dann muss dort jemand stehen koennen. */
    public Vec3 naechstesUfer()
    {
        final double spiegel = oberflaeche();
        if (Double.isNaN(spiegel))
        {
            return null;
        }
        Vec3 bestes = null;
        double weit = UFER_WEITE;
        for (int i = 0; i < 48; i++)
        {
            final Vec3 hin = richtung(i * 7.5f);
            for (double d = 1; d < weit; d++)
            {
                final BlockPos p = BlockPos.containing(getX() + hin.x * d, spiegel - 0.3, getZ() + hin.z * d);
                if (lava(level(), p))
                {
                    continue;
                }
                final BlockPos s = stand(p);
                if (s != null)
                {
                    bestes = Vec3.atBottomCenterOf(s);
                    weit = d;
                }
                break;
            }
        }
        return bestes;
    }

    /** Fester, ungefaehrlicher Stand an dieser Stelle, bis zwei Bloecke ueber dem Lavaspiegel, oder null. */
    private BlockPos stand(final BlockPos spiegel)
    {
        for (int i = 0; i <= 3; i++)
        {
            final BlockPos s = spiegel.above(i);
            final BlockPos boden = s.below();
            final BlockState b = level().getBlockState(boden);
            if (level().isLoaded(s) && b.isFaceSturdy(level(), boden, Direction.UP) && frei(level(), s) && frei(level(), s.above()))
            {
                return s;
            }
        }
        return null;
    }

    private static void melde(final Entity wer, final String text)
    {
        if (wer instanceof Player p)
        {
            p.displayClientMessage(Component.translatable(text), true);
        }
    }

    @Override
    protected InteractionResult mobInteract(final Player p, final InteractionHand hand)
    {
        final ItemStack stack = p.getItemInHand(hand);
        if (stack.is(Items.MAGMA_CREAM))
        {
            if (!level().isClientSide())
            {
                fuettern(p, stack);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (!stack.isEmpty() || hand != InteractionHand.MAIN_HAND || p.isSecondaryUseActive() || p.getVehicle() == this)
        {
            return super.mobInteract(p, hand);
        }
        if (!level().isClientSide())
        {
            if (!feuerfest(p, FEUERSCHUTZ_REST))
            {
                melde(p, "meldung.fremde.glutrochen_heiss");
            }
            else if (canAddPassenger(p))
            {
                p.startRiding(this);
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    /**
     * Magmacreme: Sitzt der Spender auf ihm, folgt er eine Weile dessen Blick. Dazu streift er eine Gluthaut ab, wenn schon genug nachgewachsen ist.
     *
     * @return ob er sie genommen hat
     */
    public boolean fuettern(final Player p, final ItemStack stack)
    {
        final boolean reitet = getFirstPassenger() == p;
        if (haut > 0 && !reitet)
        {
            melde(p, "meldung.fremde.glutrochen_satt");
            return false;
        }
        if (reitet)
        {
            lenken = LENKEN;
        }
        if (haut <= 0)
        {
            haut = HAUT_WIEDER;
            // Gleich in die Tasche: In der Lava waere sie fort
            p.getInventory().placeItemBackInInventory(new ItemStack(FremdeItems.GLUTHAUT.get()));
            triggerAnim("ausloeser", "schuetteln");
            playSound(FremdeSounds.GLUTROCHEN_HAEUTEN.get(), 1f, 1f);
        }
        stack.consume(1, p);
        playSound(SoundEvents.GENERIC_EAT, 0.8f, 0.7f);
        setPersistenceRequired();
        return true;
    }

    @Override
    protected boolean canAddPassenger(final Entity wer)
    {
        return getPassengers().size() < 2;
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(final Entity wer, final EntityDimensions masse, final float groesse)
    {
        final double vor = getPassengers().size() < 2 ? 0 : getPassengers().indexOf(wer) == 0 ? 0.45 : -0.45;
        return new Vec3(0, SITZ, vor).scale(groesse).yRot(-getYRot() * Mth.DEG_TO_RAD);
    }

    /** Setzt den Reiter auf festen Boden, wenn welcher in der Naehe ist, sonst bleibt er ueber dem Ruecken. */
    @Override
    public Vec3 getDismountLocationForPassenger(final LivingEntity wer)
    {
        final double spiegel = oberflaeche();
        final BlockPos mitte = BlockPos.containing(getX(), Double.isNaN(spiegel) ? getY() : spiegel - 0.3, getZ());
        Vec3 bester = null;
        for (final BlockPos q : BlockPos.betweenClosed(mitte.offset(-4, 0, -4), mitte.offset(4, 0, 4)))
        {
            final BlockPos s = stand(q);
            if (s == null)
            {
                continue;
            }
            final Vec3 o = Vec3.atBottomCenterOf(s);
            final AABB platz = wer.getDimensions(wer.getPose()).makeBoundingBox(o);
            if ((bester == null || o.distanceToSqr(position()) < bester.distanceToSqr(position())) && level().noCollision(wer, platz))
            {
                bester = o;
            }
        }
        return bester == null ? super.getDismountLocationForPassenger(wer) : bester;
    }

    /** Auf seinem Ruecken verbrennt niemand: Weder Lava noch Feuer noch was davon nachbrennt. */
    public static void onSchaden(final LivingIncomingDamageEvent e)
    {
        final DamageSource q = e.getSource();
        if (e.getEntity().getVehicle() instanceof Glutrochen && (q.is(DamageTypes.LAVA) || q.is(DamageTypes.IN_FIRE) || q.is(DamageTypes.ON_FIRE) || q.is(DamageTypes.HOT_FLOOR)))
        {
            e.setCanceled(true);
        }
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean getroffen = super.hurt(quelle, menge);
        if (getroffen && !level().isClientSide())
        {
            if (quelle.getEntity() != null && getPassengers().contains(quelle.getEntity()))
            {
                ejectPassengers();
            }
            if (!isVehicle())
            {
                tauchen = TAUCHEN;
                kurs += 90 + random.nextInt(180);
            }
        }
        return getroffen;
    }

    public boolean taucht()
    {
        return tauchen > 0;
    }

    // ---------------------------------------------------------------- Speichern, Animation

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putInt("Haut", haut);
        tag.putInt("Lenken", lenken);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        haut = tag.getInt("Haut");
        lenken = tag.getInt("Lenken");
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new Bewegung<>(this, state -> state.setAndContinue(!state.isMoving() ? DefaultAnimations.IDLE : isInLava() ? DefaultAnimations.SWIM : DefaultAnimations.WALK)));
        controllers.add(Animationen.ausloeser(this, "springen", SPRINGT).triggerableAnim("schuetteln", SCHUETTELT));
    }
}
