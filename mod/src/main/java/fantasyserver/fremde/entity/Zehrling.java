package fantasyserver.fremde.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.List;

/**
 * Zehrling (Aberration, neutral, Fehlformen, schwebt, nachts). Greift nie selbst an. Spieler im Umkreis von {@link #RADIUS}
 * Bloecken bekommen jede Sekunde Hunger und verlieren Saettigung, er heilt sich daran. Getroffen flieht er {@link #FLUCHT_TICKS}
 * Ticks und kehrt dann an den Ort zurueck, an dem er getroffen wurde (docs/fremde/08-aberrationen-und-jenseitige.md, Abschnitt 4).
 */
public class Zehrling extends SchwebeWesen
{
    public static final double RADIUS = 8;
    public static final int FLUCHT_TICKS = 600;
    /** Heilung je gezehrtem Spieler und Sekunde. */
    public static final float HEILUNG = 1f;
    /** So lange (Ticks) versucht er hoechstens, an den Ort zurueckzukehren. */
    private static final int RUECKWEG_TICKS = 1200;
    private static final RawAnimation ZEHREN = RawAnimation.begin().thenPlay("misc.zehren");
    private int flucht;
    private Vec3 rueckkehr;
    private Vec3 fluchtVon;
    private int rueckweg;

    public Zehrling(final EntityType<? extends Zehrling> type, final Level level)
    {
        super(type, level);
        xpReward = 18;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return net.minecraft.world.entity.PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 70)
                .add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.FLYING_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 5)
                .add(Attributes.FOLLOW_RANGE, 24);
    }

    public int flucht()
    {
        return flucht;
    }

    @Override
    protected void registerGoals()
    {
        // Auf der Flucht und auf dem Rueckweg streift er nicht umher
        goalSelector.addGoal(5, new WaterAvoidingRandomFlyingGoal(this, 0.6)
        {
            @Override
            public boolean canUse()
            {
                return flucht == 0 && rueckkehr == null && super.canUse();
            }

            @Override
            public boolean canContinueToUse()
            {
                return flucht == 0 && rueckkehr == null && super.canContinueToUse();
            }
        });
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, (float) RADIUS));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    /** Spieler im Umkreis (ohne Zuschauer, Kreative und wer an einem bewohnten Ort steht). */
    public List<Player> inReichweite()
    {
        return level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(RADIUS),
                p -> !p.isSpectator() && !p.isCreative() && p.distanceToSqr(this) <= RADIUS * RADIUS && !Ziele.bewohnt(p));
    }

    /** Eine Sekunde Zehren. Oeffentlich fuer Tests. @return Anzahl gezehrter Spieler */
    public int zehren()
    {
        final List<Player> opfer = inReichweite();
        for (final Player p : opfer)
        {
            p.addEffect(new MobEffectInstance(MobEffects.HUNGER, 60, 1), this);
            p.getFoodData().setSaturation(Math.max(0f, p.getFoodData().getSaturationLevel() - 1f));
            heal(HEILUNG);
        }
        if (!opfer.isEmpty() && tickCount % 60 == 0)
        {
            triggerAnim("ausloeser", "zehren");
        }
        return opfer.size();
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        setTarget(null);
        if (tickCount % 20 == 0)
        {
            zehren();
        }
        if (flucht > 0)
        {
            flucht--;
            rueckweg = 0;
            fliehe();
        }
        else if (rueckkehr != null)
        {
            if (getNavigation().isDone() && tickCount % 20 == 0)
            {
                getNavigation().moveTo(rueckkehr.x, rueckkehr.y, rueckkehr.z, 1.0);
            }
            if (position().distanceToSqr(rueckkehr) < 4 || ++rueckweg > RUECKWEG_TICKS)
            {
                rueckkehr = null;
                getNavigation().stop();
            }
        }
    }

    /**
     * Zieht vom Angreifer fort, zwei Bloecke ueber dem Ort des Treffers und hoeher nur ueber Hindernisse. FlyingMoveControl fliegt je
     * Auftrag nur einen Tick weit, deshalb jeden Tick.
     */
    private void fliehe()
    {
        final Vec3 von = fluchtVon != null ? fluchtVon : rueckkehr;
        if (von == null)
        {
            return;
        }
        getNavigation().stop();
        final Vec3 weg = position().subtract(von).multiply(1, 0, 1);
        final Vec3 r = weg.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : weg.normalize();
        final double hoehe = horizontalCollision || rueckkehr == null ? getY() + 2 : rueckkehr.y + 2;
        getMoveControl().setWantedPosition(getX() + r.x * 10, hoehe, getZ() + r.z * 10, 1.4);
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        final boolean ok = super.hurt(quelle, menge);
        if (ok && quelle.getEntity() instanceof Player p)
        {
            if (flucht == 0)
            {
                rueckkehr = position();
            }
            flucht = FLUCHT_TICKS;
            fluchtVon = p.position();
        }
        return ok;
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putInt("Flucht", flucht);
        if (rueckkehr != null)
        {
            tag.putDouble("RueckX", rueckkehr.x);
            tag.putDouble("RueckY", rueckkehr.y);
            tag.putDouble("RueckZ", rueckkehr.z);
        }
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        flucht = tag.getInt("Flucht");
        rueckkehr = tag.contains("RueckX") ? new Vec3(tag.getDouble("RueckX"), tag.getDouble("RueckY"), tag.getDouble("RueckZ")) : null;
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(Animationen.schweben(this));
        controllers.add(Animationen.ausloeser(this, "zehren", ZEHREN));
    }
}
