package fantasyserver.fremde.entity;

import fantasyserver.fremde.flug.Flugbann;
import fantasyserver.fremde.flug.Horst;
import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.constant.DefaultAnimations;

import java.util.Comparator;

/**
 * Windreisser (Wildnis, Himmelsjaeger, docs/fremde/06-flugbann.md). Schlanker grauweisser Falke mit sichelfoermigen Schwingen.
 * <ul>
 *     <li>Jagt nur Fliegende ({@link Flugbann#beute}). Kreist ueber dem Ziel und stoesst herab; ein Treffer gibt
 *     Flugbann. Danach dreht er ab und laesst den Getroffenen {@link Horst#RUHE_TICKS} Ticks lang in Ruhe.</li>
 *     <li>Am Boden greift er von sich aus nie an: Wer landet, ist vergessen, und er zieht nach oben ab. Findet er gar keine Beute, kreist er vorher noch
 *     {@link #GEDULD} Ticks.</li>
 *     <li>Wer ihn angreift, hat einen Kampf ({@link Horst#zuernen}): Dann dreht er nicht ab und verfolgt ihn auch zu Fuss.</li>
 *     <li>Hat er einen Horst ({@link Horst}), bleibt er dort und verteidigt ihn, dicht am Nest auch gegen Fussgaenger.</li>
 *     <li>Wenig Leben, aber schnell und schwer zu treffen: Geschossen weicht er mit {@link #AUSWEICHEN} aus.</li>
 *     <li>Drops: Windfedern.</li>
 * </ul>
 */
public class Windreisser extends NeutralesWesen implements Himmelsjaeger, Horst.Vogel, Enemy
{
    public static final double REVIER = 40;
    public static final double REVIER_BODEN = 9;
    public static final int GEDULD = 400;
    public static final float AUSWEICHEN = 0.4f;
    public static final double SUCHWEITE = 64;
    private static final double KREIS_RADIUS = 10;
    private static final double KREIS_HOEHE = 7;
    private final Horst horst = new Horst(this, REVIER, REVIER_BODEN);

    @Override
    public Horst horst()
    {
        return horst;
    }

    @Override
    public void addAdditionalSaveData(final net.minecraft.nbt.CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        horst.speichern(tag);
    }

    @Override
    public void readAdditionalSaveData(final net.minecraft.nbt.CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        horst.laden(tag);
    }

    private int ohneZiel;
    private int stossPause = 20;
    private double winkel;
    private Vec3 anker;

    public Windreisser(final EntityType<? extends Windreisser> type, final Level level)
    {
        super(type, level);
        moveControl = new Flugsteuerung(this);
        setNoGravity(true);
        xpReward = 5;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 10).add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FLYING_SPEED, 1.0).add(Attributes.ATTACK_DAMAGE, 3).add(Attributes.FOLLOW_RANGE, SUCHWEITE);
    }

    @Override
    protected PathNavigation createNavigation(final Level level)
    {
        final FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        return nav;
    }

    /** Keine Ziele aus Goals: Ziel und Flug steuert {@link #customServerAiStep()}. */
    @Override
    protected void registerGoals()
    {
    }

    // ---------------------------------------------------------------- Verhalten

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        horst.tick();
        if (anker == null)
        {
            anker = position();
        }
        if (stossPause > 0)
        {
            stossPause--;
        }
        LivingEntity ziel = getTarget();
        if (ziel instanceof Player p && (horst.gelandet(p) || !horst.jagt(p)))
        {
            setTarget(null);
            abdrehen();
            ziel = null;
        }
        else if (ziel != null && !ziel.isAlive())
        {
            setTarget(null);
            ziel = null;
        }
        if (ziel == null && tickCount % 10 == 0)
        {
            ziel = sucheBeute();
            if (ziel != null)
            {
                setTarget(ziel);
                ziel = getTarget();
            }
        }
        if (ziel == null && horst.nest() != null)
        {
            anker = Vec3.atBottomCenterOf(horst.nest());
            if (stossPause <= 0 && (horst.jagen() || horst.nachtruhe()))
            {
                return;
            }
            kreisen(anker, KREIS_RADIUS, KREIS_HOEHE + 2, stossPause > 0 ? 1.3 : 0.7);
            return;
        }
        if (ziel == null)
        {
            ohneZiel++;
            if (ohneZiel > GEDULD && !isPersistenceRequired())
            {
                // Abziehen: steil nach oben, dann verschwinden
                getMoveControl().setWantedPosition(getX() + getLookAngle().x * 8, getY() + 12, getZ() + getLookAngle().z * 8, 1.2);
                if (ohneZiel > GEDULD + 120 || getY() > level().getMaxBuildHeight())
                {
                    discard();
                }
                return;
            }
            kreisen(anker, KREIS_RADIUS + 4, KREIS_HOEHE + 4, 0.8);
            return;
        }
        ohneZiel = 0;
        anker = ziel.position();
        if (stossPause > 0)
        {
            kreisen(anker, KREIS_RADIUS, KREIS_HOEHE, 1.3);
            return;
        }
        // Sturzflug auf das Ziel
        getMoveControl().setWantedPosition(ziel.getX(), ziel.getY(0.6), ziel.getZ(), 1.9);
        if (inReichweite(ziel) && getSensing().hasLineOfSight(ziel))
        {
            stossen(ziel);
        }
    }

    /** Die Jagd ist vorbei: Mit Horst kehrt er dorthin zurueck, sonst zieht er gleich ab. */
    private void abdrehen()
    {
        anker = position();
        ohneZiel = GEDULD;
    }

    private void kreisen(final Vec3 mitte, final double radius, final double hoehe, final double tempo)
    {
        winkel += 0.07;
        getMoveControl().setWantedPosition(mitte.x + Math.cos(winkel) * radius, mitte.y + hoehe, mitte.z + Math.sin(winkel) * radius, tempo);
    }

    private LivingEntity sucheBeute()
    {
        return level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(SUCHWEITE), horst::jagt).stream()
                .min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    public boolean inReichweite(final LivingEntity ziel)
    {
        final double r = getBbWidth() + ziel.getBbWidth() + 0.8;
        return getBoundingBox().inflate(0.4).intersects(ziel.getBoundingBox()) || distanceToSqr(ziel.getX(), ziel.getY(0.5), ziel.getZ()) < r * r;
    }

    /**
     * Ein Stoss: Schaden, und Fliegende verlieren mit dem Flugbann den Flug. Danach dreht er ab, ausser der
     * Getroffene hat ihn angegriffen.
     *
     * @return ob getroffen
     */
    public boolean stossen(final LivingEntity ziel)
    {
        stossPause = 40 + getRandom().nextInt(40);
        swing(InteractionHand.MAIN_HAND);
        level().playSound(null, blockPosition(), FremdeSounds.WINDREISSER_STOSS.get(), SoundSource.HOSTILE, 1.2f, 0.9f + getRandom().nextFloat() * 0.2f);
        final boolean getroffen = doHurtTarget(ziel);
        if (getroffen)
        {
            Flugbann.bannen(ziel);
            setDeltaMovement(getDeltaMovement().scale(-0.4).add(0, 0.6, 0));
            if (ziel instanceof Player p && horst.getroffen(p))
            {
                abdrehen();
            }
        }
        return getroffen;
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        if (quelle.is(DamageTypeTags.IS_PROJECTILE) && !level().isClientSide() && getRandom().nextFloat() < AUSWEICHEN)
        {
            // Weicht mit einem Schwenk zur Seite aus
            final Vec3 seite = getLookAngle().cross(new Vec3(0, 1, 0)).normalize().scale(getRandom().nextBoolean() ? 0.8 : -0.8);
            setDeltaMovement(getDeltaMovement().add(seite));
            // Auch ein Schuss, dem er ausweicht, ist ein Angriff
            if (quelle.getEntity() instanceof Player p)
            {
                horst.zuernen(p);
            }
            return false;
        }
        return super.hurt(quelle, menge);
    }

    /** Wer ihn angreift, hat einen Kampf, in der Luft wie am Boden. */
    @Override
    public void setLastHurtByMob(final LivingEntity angreifer)
    {
        super.setLastHurtByMob(angreifer);
        if (angreifer instanceof Player p)
        {
            horst.zuernen(p);
        }
    }

    // ---------------------------------------------------------------- Flug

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
        return FremdeSounds.WINDREISSER_RUF.get();
    }

    @Override
    public int getAmbientSoundInterval()
    {
        return 160;
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.WINDREISSER_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.WINDREISSER_TOD.get();
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(Animationen.fliegenLaufen(this));
        controllers.add(Animationen.angriff(this, DefaultAnimations.ATTACK_STRIKE));
    }

    /** Fuer den Test: Ruhezeit nach einem Stoss. */
    public int stossPause()
    {
        return stossPause;
    }

    /** Fuer den Test: Ticks ohne Beute. */
    public int ohneZiel()
    {
        return ohneZiel;
    }
}
