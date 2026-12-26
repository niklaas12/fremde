package fantasyserver.fremde.entity;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.inhalt.FremdeEffekte;
import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

import java.util.EnumSet;

/**
 * Stueckwerk (Aberration, feindlich, Flickwesen). Ein Koerper aus Teilen anderer Wesen, der alle {@link #FORM_TICKS} Ticks die
 * {@link Form} wechselt (docs/fremde/08-aberrationen-und-jenseitige.md, Abschnitt 4). Der Wechsel ist angekuendigt: eine
 * Sekunde Zittern mit Klang, in der es nicht angreift. Die Reihenfolge ist fest (Frost, Glut, Dorn, Kraehe).
 */
public class Stueckwerk extends NeutralesWesen implements Enemy
{
    public enum Form
    {
        FROST, GLUT, DORN, KRAEHE;

        public Form naechste()
        {
            return values()[(ordinal() + 1) % values().length];
        }
    }

    public static final int FORM_TICKS = 400;
    public static final int WECHSEL_TICKS = 20;
    /** Mehrschaden durch die Schwaeche der Form. */
    public static final float SCHWAECHE = 1.5f;
    public static final int BRAND_SEKUNDEN = 3;
    /** Schaden je Sekunde fuer die Glutform im Wasser (Eimer, nicht Regen). */
    public static final float WASSER_SCHADEN = 3f;
    private static final EntityDataAccessor<Integer> FORM = SynchedEntityData.defineId(Stueckwerk.class, EntityDataSerializers.INT);
    private static final ResourceLocation KRAEHE_TEMPO = Fremde.id("stueckwerk_kraehe");
    private static final ResourceLocation DORN_STAND = Fremde.id("stueckwerk_dorn");
    private static final RawAnimation WECHSEL = RawAnimation.begin().thenPlay("misc.wechsel");
    private int formZeit;
    private int wechsel;

    public Stueckwerk(final EntityType<? extends Stueckwerk> type, final Level level)
    {
        super(type, level);
        xpReward = 20;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return net.minecraft.world.entity.PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 60)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 9)
                .add(Attributes.FOLLOW_RANGE, 32);
    }

    @Override
    protected void defineSynchedData(final SynchedEntityData.Builder builder)
    {
        super.defineSynchedData(builder);
        builder.define(FORM, 0);
    }

    public Form form()
    {
        return Form.values()[Math.floorMod(entityData.get(FORM), Form.values().length)];
    }

    /** Noch so viele Ticks bis zum naechsten Wechsel (Ankuendigung zaehlt mit). */
    public int bisWechsel()
    {
        return wechsel > 0 ? wechsel : FORM_TICKS - formZeit + WECHSEL_TICKS;
    }

    public boolean wechseltGerade()
    {
        return wechsel > 0;
    }

    public void setzeForm(final Form f)
    {
        entityData.set(FORM, f.ordinal());
        formZeit = 0;
        wechsel = 0;
        final AttributeInstance tempo = getAttribute(Attributes.MOVEMENT_SPEED);
        final AttributeInstance stand = getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (tempo != null)
        {
            tempo.removeModifier(KRAEHE_TEMPO);
            if (f == Form.KRAEHE)
            {
                tempo.addTransientModifier(new AttributeModifier(KRAEHE_TEMPO, 0.4, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            }
        }
        if (stand != null)
        {
            stand.removeModifier(DORN_STAND);
            if (f == Form.DORN)
            {
                stand.addTransientModifier(new AttributeModifier(DORN_STAND, 1.0, AttributeModifier.Operation.ADD_VALUE));
            }
        }
    }

    /** Beginnt die Ankuendigung des Wechsels: Zittern und Klang, eine Sekunde ohne Angriff. */
    public void kuendigeAn()
    {
        wechsel = WECHSEL_TICKS;
        getNavigation().stop();
        triggerAnim("ausloeser", "wechsel");
        playSound(FremdeSounds.STUECKWERK_RUF.get(), 1.2f, 0.5f);
    }

    @Override
    protected void registerGoals()
    {
        super.registerGoals();
        goalSelector.addGoal(1, new WechselGoal());
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        if (wechsel > 0)
        {
            if (--wechsel == 0)
            {
                setzeForm(form().naechste());
            }
        }
        else if (++formZeit >= FORM_TICKS)
        {
            kuendigeAn();
        }
        if (form() == Form.GLUT && isInWater() && tickCount % 20 == 0)
        {
            hurt(damageSources().drown(), WASSER_SCHADEN);
        }
    }

    @Override
    public boolean doHurtTarget(final Entity ziel)
    {
        if (wechsel > 0)
        {
            return false;
        }
        final boolean getroffen = super.doHurtTarget(ziel);
        if (getroffen && ziel instanceof LivingEntity lebend)
        {
            switch (form())
            {
                case FROST -> lebend.addEffect(new MobEffectInstance(FremdeEffekte.UNTERKUEHLUNG, 100, 0), this);
                case GLUT -> lebend.igniteForSeconds(BRAND_SEKUNDEN);
                case DORN -> lebend.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1), this);
                case KRAEHE -> lebend.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0), this);
            }
        }
        return getroffen;
    }

    /** Schadensfaktor der aktuellen Form fuer diese Quelle (Test). */
    public float faktor(final DamageSource quelle)
    {
        return switch (form())
        {
            case FROST -> quelle.is(DamageTypeTags.IS_FIRE) ? SCHWAECHE : 1f;
            case KRAEHE -> quelle.getDirectEntity() instanceof AbstractArrow ? SCHWAECHE : 1f;
            default -> 1f;
        };
    }

    @Override
    public boolean hurt(final DamageSource quelle, final float menge)
    {
        if (form() == Form.FROST && quelle.is(DamageTypeTags.IS_FREEZING))
        {
            return false;
        }
        return super.hurt(quelle, menge * faktor(quelle));
    }

    @Override
    public boolean fireImmune()
    {
        return form() == Form.GLUT || super.fireImmune();
    }

    @Override
    public boolean canFreeze()
    {
        return form() != Form.FROST && super.canFreeze();
    }

    @Override
    public boolean canBeAffected(final MobEffectInstance effekt)
    {
        return !(form() == Form.FROST && effekt.getEffect().is(FremdeEffekte.UNTERKUEHLUNG.getKey())) && super.canBeAffected(effekt);
    }

    @Override
    protected boolean shouldDespawnInPeaceful()
    {
        return true;
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putInt("Form", form().ordinal());
        tag.putInt("FormZeit", formZeit);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        setzeForm(Form.values()[Math.floorMod(tag.getInt("Form"), Form.values().length)]);
        formZeit = tag.getInt("FormZeit");
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        Animationen.laufenUndAngriff(this, controllers, DefaultAnimations.ATTACK_BITE);
        controllers.add(Animationen.ausloeser(this, "wechsel", WECHSEL));
    }

    /** Haelt das Stueckwerk waehrend der Ankuendigung still. */
    private class WechselGoal extends Goal
    {
        WechselGoal()
        {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse()
        {
            return wechsel > 0;
        }

        @Override
        public void tick()
        {
            getNavigation().stop();
        }
    }
}
