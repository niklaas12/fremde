package fantasyserver.fremde.entity;

import fantasyserver.fremde.kryptid.SpurBlock;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DefaultAnimations;

/**
 * Waldschrat (docs/fremde/10-kryptiden.md, Abschnitt 3.1), neutral und scheu. Startwerte: Wer ihm nach einer Flucht naeher als
 * {@link #VERFOLGT_WEITE} Bloecke kommt, wird alle {@link #WURF_TICKS} Ticks mit einem Ast beworfen. Er holt {@link #AUSHOLEN} Ticks
 * aus, erst dann fliegt der Ast. Wird er getroffen oder steht ein Spieler naeher als {@link #NAH} Bloecke, schlaegt er zu. Variante:
 * Schneeschrat.
 */
public class Waldschrat extends KryptidWesen
{
    public static final double VERFOLGT_WEITE = 12.0;
    public static final int WURF_TICKS = 40;
    /** Bis der Ast die Hand verlaesst (attack.werfen bei 0,35 s, dazu 2 Ticks Uebergang). */
    public static final int AUSHOLEN = 9;
    public static final double NAH = 3.0;
    private static final RawAnimation WERFEN = RawAnimation.begin().thenPlay("attack.werfen");

    private int letzterWurf = -WURF_TICKS;
    private int holtAus;
    private LivingEntity wurfziel;

    public Waldschrat(final EntityType<? extends Waldschrat> type, final Level level)
    {
        super(type, level);
        xpReward = 10;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return net.minecraft.world.entity.PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 60)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 8)
                .add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new Flucht(this, 1.5));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2, true));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    @Override
    public int spurForm()
    {
        return SpurBlock.GROSS;
    }

    /** Kreative und Zuschauer zaehlen nicht, auf Friedlich niemand. */
    private boolean ernst(final Player p)
    {
        return !p.isCreative() && canAttack(p);
    }

    @Override
    public void aiStep()
    {
        super.aiStep();
        if (holtAus > 0 && !level().isClientSide() && --holtAus == 0)
        {
            if (wurfziel.isAlive() && wurfziel.level() == level() && isAlive())
            {
                werfe(wurfziel);
            }
            wurfziel = null;
        }
        if (level().isClientSide() || tickCount % 10 != 0 || zahm())
        {
            return;
        }
        final Player nah = level().getNearestPlayer(getX(), getY(), getZ(), NAH, p -> ernst((Player) p));
        // Wer hinter einer Wand steht, ist ihm nicht zu nah gekommen
        if (nah != null && getTarget() == null && hasLineOfSight(nah))
        {
            setTarget(nah);
            return;
        }
        if (gesehen() && getTarget() == null && tickCount - letzterWurf >= WURF_TICKS)
        {
            final Player verfolger = level().getNearestPlayer(getX(), getY(), getZ(), VERFOLGT_WEITE, p -> ernst((Player) p));
            if (verfolger != null && hasLineOfSight(verfolger))
            {
                holeAus(verfolger);
            }
        }
    }

    /** Holt zum Wurf aus (oeffentlich fuer Tests). */
    public void holeAus(final LivingEntity ziel)
    {
        letzterWurf = tickCount;
        wurfziel = ziel;
        holtAus = AUSHOLEN;
        lookAt(ziel, 360f, 360f);
        triggerAnim("ausloeser", "werfen");
    }

    /** Der Ast verlaesst die Hand. */
    private void werfe(final LivingEntity ziel)
    {
        final Ast ast = new Ast(level(), this);
        final double dx = ziel.getX() - getX();
        final double dy = ziel.getEyeY() - 0.5 - ast.getY();
        final double dz = ziel.getZ() - getZ();
        ast.shoot(dx, dy + Math.sqrt(dx * dx + dz * dz) * 0.12, dz, 1.2f, 4f);
        level().addFreshEntity(ast);
        level().playSound(null, getX(), getY(), getZ(), SoundEvents.WITCH_THROW, SoundSource.HOSTILE, 0.8f, 0.6f);
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        Animationen.laufenUndAngriff(this, controllers, DefaultAnimations.ATTACK_SWING);
        controllers.add(Animationen.ausloeser(this, "werfen", WERFEN));
    }
}
