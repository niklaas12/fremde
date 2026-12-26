package fantasyserver.fremde.entity;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.kryptid.KadaverBlock;
import fantasyserver.fremde.kryptid.Kryptiden;
import fantasyserver.fremde.kryptid.SpurBlock;
import fantasyserver.fremde.zivil.Zivilisation;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

/**
 * Ziegensauger (docs/fremde/10-kryptiden.md, Abschnitt 3.4): saugt nachts wilde Herden aus und laesst blutleere Kadaver zurueck
 * ({@link KadaverBlock}). Greift nur Spieler an, die allein sind ({@link Kryptiden#allein}). Kommt ein zweiter dazu, flieht er. Tiere
 * mit Namen, Leine oder Besitzer und Herden nahe bei Siedlungen ({@link #HERDE_ZIVIL}) laesst er in Ruhe. Startwerte.
 */
public class Ziegensauger extends KryptidWesen implements Enemy
{
    public static final TagKey<EntityType<?>> BEUTE = TagKey.create(Registries.ENTITY_TYPE, Fremde.id("ziegensauger_beute"));
    public static final int SCHWAECHE_TICKS = 100;
    /** Nach einer Beute so lange satt. */
    public static final int SATT_TICKS = 6000;
    public static final int SAUGEN_TICKS = 40;
    public static final float HEILUNG = 10f;
    /** Ab so viel Zivilisation gilt eine Herde als Viehbestand. */
    public static final double HERDE_ZIVIL = 0.1;

    private static final RawAnimation SAUGEN = RawAnimation.begin().thenPlay("misc.saugen");

    private int satt;
    private int saugt;

    public Ziegensauger(final EntityType<? extends Ziegensauger> type, final Level level)
    {
        super(type, level);
        xpReward = 10;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return net.minecraft.world.entity.PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 35)
                .add(Attributes.MOVEMENT_SPEED, 0.33)
                .add(Attributes.ATTACK_DAMAGE, 6)
                .add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new Flucht(this, 1.5));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2, true));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, p -> jagt((Player) p)));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Animal.class, 20, true, false, this::beute));
    }

    @Override
    public int spurForm()
    {
        return SpurBlock.PFOTE;
    }

    /** Scheut keine Blicke. Nur auf der Flucht vor zwei Spielern gilt er als scheu. */
    @Override
    public boolean scheuJetzt()
    {
        return flieht() && super.scheuJetzt();
    }

    @Override
    protected boolean shouldDespawnInPeaceful()
    {
        return true;
    }

    /** Nachts und nur, wer allein ist. */
    public boolean jagt(final Player p)
    {
        return !level().isDay() && !flieht() && Kryptiden.allein(p);
    }

    /** Wildes, ausgewachsenes Tier, das niemandem gehoert. */
    public boolean beute(final LivingEntity e)
    {
        return satt <= 0 && !flieht() && e instanceof Animal a && a.getType().is(BEUTE) && !a.isBaby() && !a.hasCustomName() && !a.isLeashed()
                && !(a instanceof TamableAnimal t && t.isTame()) && !(a instanceof AbstractHorse h && h.isTamed())
                && level() instanceof ServerLevel sl && Zivilisation.grad(sl, a.blockPosition()) < HERDE_ZIVIL;
    }

    public int satt()
    {
        return satt;
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        if (satt > 0)
        {
            satt--;
        }
        if (saugt > 0)
        {
            saugt--;
            getNavigation().stop();
            return;
        }
        if (tickCount % 10 == 0 && getTarget() instanceof Player p && !Kryptiden.allein(p))
        {
            Ziele.vergessen(this);
            fliehe(p);
        }
    }

    @Override
    public boolean doHurtTarget(final Entity ziel)
    {
        final boolean getroffen = super.doHurtTarget(ziel);
        if (getroffen && ziel instanceof Player p)
        {
            p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, SCHWAECHE_TICKS, 0), this);
        }
        return getroffen;
    }

    /** Statt der Beute bleibt ein Kadaver. Rueckgabe false: keine Drops. */
    @Override
    public boolean killedEntity(final ServerLevel sl, final LivingEntity opfer)
    {
        if (!(opfer instanceof Animal) || !opfer.getType().is(BEUTE))
        {
            return super.killedEntity(sl, opfer);
        }
        KadaverBlock.lege(sl, opfer.blockPosition(), opfer.getDirection(), this);
        opfer.discard();
        satt = SATT_TICKS;
        saugt = SAUGEN_TICKS;
        setTarget(null);
        heal(HEILUNG);
        triggerAnim("ausloeser", "saugen");
        sl.playSound(null, blockPosition(), FremdeSounds.ZIEGENSAUGER_SAUGEN.get(), SoundSource.HOSTILE, 1f, 1f);
        return false;
    }

    @Override
    public void addAdditionalSaveData(final CompoundTag tag)
    {
        super.addAdditionalSaveData(tag);
        tag.putInt("Satt", satt);
    }

    @Override
    public void readAdditionalSaveData(final CompoundTag tag)
    {
        super.readAdditionalSaveData(tag);
        satt = tag.getInt("Satt");
    }

    @Override
    public void registerControllers(final software.bernie.geckolib.animation.AnimatableManager.ControllerRegistrar controllers)
    {
        Animationen.laufenUndAngriff(this, controllers, DefaultAnimations.ATTACK_BITE);
        controllers.add(Animationen.ausloeser(this, "saugen", SAUGEN));
    }
}
