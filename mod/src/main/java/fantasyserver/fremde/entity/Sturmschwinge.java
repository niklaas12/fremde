package fantasyserver.fremde.entity;

import fantasyserver.fremde.flug.Flugbann;
import fantasyserver.fremde.flug.Horst;
import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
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
 * Sturmschwinge (Das Unbekannte, Himmelsjaeger, docs/fremde/06-flugbann.md). Riesiger Greif der aeussersten Fremde.
 * <ul>
 *     <li>Jagt nur Fliegende ({@link Flugbann#beute}) und laesst sie nicht los: Sie verfolgt ihr Ziel ueber weite Strecken
 *     ({@link #VERFOLGWEITE}) und auch ueber Ringgrenzen hinweg, schneller als ein Kreativflieger im Sprint.</li>
 *     <li>Landet die Beute oder fliegt sie ueber einen freien Ort, kreist sie noch {@link #WARTEN} Ticks darueber, ohne
 *     anzugreifen. Hebt die Beute wieder ab, geht die Jagd weiter, sonst zieht sie ab.</li>
 *     <li>Ihr Stoss gibt {@link #BANN_SEKUNDEN} Sekunden Flugbann und schleudert das Ziel zurueck.</li>
 *     <li>Hat sie einen Horst ({@link Horst}), bleibt sie dort und verteidigt ihn, dicht am Nest auch gegen Fussgaenger.</li>
 *     <li>Drops: Sturmschwingenfeder (selten), Windfedern, Federn.</li>
 * </ul>
 */
public class Sturmschwinge extends NeutralesWesen implements Himmelsjaeger, Horst.Vogel, Enemy
{
    public static final double REVIER = 60;
    public static final double REVIER_BODEN = 14;
    public static final int BANN_SEKUNDEN = 30;
    public static final double SUCHWEITE = 96;
    public static final double VERFOLGWEITE = 160;
    public static final double STURZ_WEITE = 28;
    public static final int WARTEN = 200;
    public static final int GEDULD = 400;
    public static final double RUECKSTOSS = 2.2;
    private static final double KREIS_RADIUS = 14;
    private static final double KREIS_HOEHE = 10;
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
    private int warten;
    private int stossPause = 30;
    private int abzug = -1;
    private double winkel;
    private Vec3 anker;

    public Sturmschwinge(final EntityType<? extends Sturmschwinge> type, final Level level)
    {
        super(type, level);
        moveControl = new Flugsteuerung(this);
        setNoGravity(true);
        xpReward = 30;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 80).add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FLYING_SPEED, 1.2).add(Attributes.ATTACK_DAMAGE, 10).add(Attributes.ARMOR, 6)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6).add(Attributes.FOLLOW_RANGE, SUCHWEITE);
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
        if (abzug >= 0)
        {
            abziehen();
            return;
        }
        LivingEntity ziel = getTarget();
        if (ziel != null && (!ziel.isAlive() || ziel.level() != level() || distanceToSqr(ziel) > VERFOLGWEITE * VERFOLGWEITE))
        {
            setTarget(null);
            ziel = null;
        }
        if (ziel instanceof Player p && horst.nest() != null && !horst.jagt(p))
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
            warten = 0;
            ohneZiel = 0;
            anker = Vec3.atBottomCenterOf(horst.nest());
            kreisen(anker, KREIS_RADIUS, KREIS_HOEHE, 0.8);
            return;
        }
        if (ziel == null)
        {
            warten = 0;
            if (++ohneZiel > GEDULD && !isPersistenceRequired())
            {
                abzug = 0;
                return;
            }
            kreisen(anker, KREIS_RADIUS + 6, KREIS_HOEHE + 4, 0.8);
            return;
        }
        ohneZiel = 0;
        anker = Flugbann.kreismitte(ziel);
        if (ziel instanceof Player p && !horst.jagt(p))
        {
            // Gelandet oder ueber einem freien Ort: darueber kreisen und warten, ob die Beute wieder abhebt
            if (++warten > WARTEN)
            {
                setTarget(null);
                if (!isPersistenceRequired())
                {
                    abzug = 0;
                }
                return;
            }
            kreisen(anker, KREIS_RADIUS, KREIS_HOEHE + 6, 1.0);
            return;
        }
        warten = 0;
        final double abstand = Math.sqrt(distanceToSqr(ziel));
        if (stossPause > 0)
        {
            kreisen(anker, KREIS_RADIUS, KREIS_HOEHE, 1.5);
            return;
        }
        if (abstand > STURZ_WEITE)
        {
            // Verfolgung: hoch und schnell hinter der Beute her
            getMoveControl().setWantedPosition(ziel.getX(), ziel.getY() + 6, ziel.getZ(), 1.7);
            return;
        }
        // Sturzflug
        getMoveControl().setWantedPosition(ziel.getX(), ziel.getY(0.6), ziel.getZ(), 2.0);
        if (inReichweite(ziel) && getSensing().hasLineOfSight(ziel))
        {
            stossen(ziel);
        }
    }

    private void abziehen()
    {
        abzug++;
        getMoveControl().setWantedPosition(getX() + getLookAngle().x * 10, getY() + 14, getZ() + getLookAngle().z * 10, 1.3);
        if (abzug > 120 || getY() > level().getMaxBuildHeight())
        {
            discard();
        }
    }

    private void kreisen(final Vec3 mitte, final double radius, final double hoehe, final double tempo)
    {
        winkel += 0.05;
        getMoveControl().setWantedPosition(mitte.x + Math.cos(winkel) * radius, mitte.y + hoehe, mitte.z + Math.sin(winkel) * radius, tempo);
    }

    private LivingEntity sucheBeute()
    {
        return level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(SUCHWEITE), horst::jagt).stream()
                .min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    public boolean inReichweite(final LivingEntity ziel)
    {
        final double r = getBbWidth() * 0.5 + ziel.getBbWidth() + 1.2;
        return getBoundingBox().inflate(0.6).intersects(ziel.getBoundingBox()) || distanceToSqr(ziel.getX(), ziel.getY(0.5), ziel.getZ()) < r * r;
    }

    /**
     * Ein Stoss: Schaden, {@link #BANN_SEKUNDEN} Sekunden Flugbann, und das Ziel wird zurueckgeschleudert. Danach steigt
     * sie wieder auf und kreist, bevor sie erneut herabstoesst.
     *
     * @return ob getroffen
     */
    public boolean stossen(final LivingEntity ziel)
    {
        stossPause = 60 + getRandom().nextInt(40);
        swing(InteractionHand.MAIN_HAND);
        level().playSound(null, blockPosition(), FremdeSounds.STURMSCHWINGE_STOSS.get(), SoundSource.HOSTILE, 2.0f, 0.9f + getRandom().nextFloat() * 0.2f);
        final boolean getroffen = doHurtTarget(ziel);
        if (getroffen)
        {
            Flugbann.bannen(ziel, BANN_SEKUNDEN);
            schleudern(ziel);
            setDeltaMovement(getDeltaMovement().scale(-0.3).add(0, 0.8, 0));
        }
        return getroffen;
    }

    /** Schleudert das Ziel von ihr weg und etwas nach oben (der Langsame Fall aus dem Bann faengt es auf). */
    public void schleudern(final LivingEntity ziel)
    {
        Vec3 weg = new Vec3(ziel.getX() - getX(), 0, ziel.getZ() - getZ());
        if (weg.lengthSqr() < 1.0E-4)
        {
            weg = new Vec3(getLookAngle().x, 0, getLookAngle().z);
        }
        if (weg.lengthSqr() < 1.0E-4)
        {
            weg = new Vec3(1, 0, 0);
        }
        final double widerstand = 1 - ziel.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
        final Vec3 stoss = weg.normalize().scale(RUECKSTOSS * widerstand).add(0, 0.6 * widerstand, 0);
        ziel.setDeltaMovement(ziel.getDeltaMovement().scale(0.2).add(stoss));
        ziel.hurtMarked = true;
    }

    /** Wird sie von einem Fliegenden getroffen, nimmt sie ihn sofort ins Ziel. Spieler am Boden greift sie nie an. */
    @Override
    public void setLastHurtByMob(final LivingEntity angreifer)
    {
        super.setLastHurtByMob(angreifer);
        if (angreifer instanceof Player p && horst.nest() != null)
        {
            horst.zuernen(p);
            abzug = -1;
        }
        else if (angreifer instanceof Player p && Flugbann.beute(p))
        {
            setTarget(p);
            abzug = -1;
        }
    }

    @Override
    public void tick()
    {
        super.tick();
        if (level().isClientSide() && !onGround() && tickCount % 22 == 0)
        {
            level().playLocalSound(getX(), getY(), getZ(), FremdeSounds.STURMSCHWINGE_SCHWINGEN.get(), SoundSource.HOSTILE, 1.5f,
                    0.8f + getRandom().nextFloat() * 0.2f, false);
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
    protected float getSoundVolume()
    {
        return 2.5f;
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return FremdeSounds.STURMSCHWINGE_RUF.get();
    }

    @Override
    public int getAmbientSoundInterval()
    {
        return 200;
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.STURMSCHWINGE_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.STURMSCHWINGE_TOD.get();
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(Animationen.fliegenLaufen(this));
        controllers.add(Animationen.angriff(this, DefaultAnimations.ATTACK_STRIKE));
    }

    // ---------------------------------------------------------------- Fuer den Test

    /** Ruhezeit nach einem Stoss. */
    public int stossPause()
    {
        return stossPause;
    }

    /** Ticks, die die Beute schon am Boden oder ueber einem freien Ort ist. */
    public int warten()
    {
        return warten;
    }

    /** Ob sie abzieht. */
    public boolean ziehtAb()
    {
        return abzug >= 0;
    }
}
