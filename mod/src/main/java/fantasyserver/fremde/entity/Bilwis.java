package fantasyserver.fremde.entity;

import fantasyserver.fremde.kryptid.SpurBlock;
import fantasyserver.fremde.spawn.Ruhe;
import fantasyserver.fremde.zivil.Zivilisation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.constant.DefaultAnimations;

/**
 * Bilwis (Schrate, Kornschrat aus Bayern und Franken, docs/fremde/10-kryptiden.md, Abschnitt 3.1). Klein, strohfarben, mit
 * Sicheln an den grossen Zehen. Startwerte.
 * <ul>
 *     <li>Scheu wie alle Kryptiden. Wer ihn angreift, dem schlaegt er mit den Sicheln zurueck.</li>
 *     <li>Bilwisschnitt: Alle {@link #SCHNITT_PAUSE} bis doppelt so viele Ticks laeuft er schnurgerade
 *     {@link #SCHNITT_MIN} bis {@link #SCHNITT_MAX} Schritte weit und maeht dabei Gras und Farn (nie Getreide). Nicht an
 *     bewohnten Orten, nur mit mobGriefing. Die Schneise ist eine Spur.</li>
 * </ul>
 */
public class Bilwis extends KryptidWesen
{
    public static final int SCHNITT_PAUSE = 1600;
    public static final int SCHNITT_MIN = 8;
    public static final int SCHNITT_MAX = 16;
    private int schnittPause = SCHNITT_PAUSE / 3;
    private Direction richtung = Direction.NORTH;
    private int rest;
    private BlockPos zuletzt;

    public Bilwis(final EntityType<? extends Bilwis> type, final Level level)
    {
        super(type, level);
        xpReward = 6;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 30).add(Attributes.MOVEMENT_SPEED, 0.32)
                .add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.FOLLOW_RANGE, 16);
    }

    @Override
    protected void registerGoals()
    {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new Flucht(this, 1.7));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2, true));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8)
        {
            /** Nicht waehrend eines Schnitts: Sonst biegt er mitten in der Schneise ab. */
            @Override
            public boolean canUse()
            {
                return !schneidet() && super.canUse();
            }

            @Override
            public boolean canContinueToUse()
            {
                return !schneidet() && super.canContinueToUse();
            }
        });
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    @Override
    public int spurForm()
    {
        return SpurBlock.GROSS;
    }

    /** Was er maeht: Gras und Farn, kein Getreide und keine Blumen. */
    public static boolean halm(final BlockState s)
    {
        return s.is(Blocks.SHORT_GRASS) || s.is(Blocks.TALL_GRASS) || s.is(Blocks.FERN) || s.is(Blocks.LARGE_FERN);
    }

    public boolean darfSchneiden(final ServerLevel level)
    {
        return !Ruhe.bewohnt(Zivilisation.grad(level, blockPosition())) && net.neoforged.neoforge.event.EventHooks.canEntityGrief(level, this);
    }

    public boolean schneidet()
    {
        return rest > 0;
    }

    /** Die Richtung, in der auf den naechsten Schritten das meiste Gras steht. Ohne Gras eine zufaellige. */
    private Direction besteRichtung(final ServerLevel level)
    {
        Direction beste = Direction.Plane.HORIZONTAL.getRandomDirection(getRandom());
        int meiste = 0;
        for (final Direction d : Direction.Plane.HORIZONTAL)
        {
            int halme = 0;
            for (int i = 1; i <= SCHNITT_MIN; i++)
            {
                for (int y = -1; y <= 1; y++)
                {
                    halme += halm(level.getBlockState(blockPosition().relative(d, i).above(y))) ? 1 : 0;
                }
            }
            if (halme > meiste)
            {
                meiste = halme;
                beste = d;
            }
        }
        return beste;
    }

    /** Beginnt einen Schnitt in diese Richtung (oeffentlich fuer Tests). */
    public void beginneSchnitt(final Direction d, final int schritte)
    {
        richtung = d;
        zuletzt = null;
        rest = schritte;
    }

    /**
     * Maeht unter und vor ihm.
     *
     * @return so viele Halme hat er gemaeht
     */
    public int maehen(final ServerLevel level)
    {
        if (!darfSchneiden(level))
        {
            return 0;
        }
        int gemaeht = 0;
        for (final BlockPos p : new BlockPos[] {blockPosition(), blockPosition().relative(richtung)})
        {
            for (final BlockPos q : new BlockPos[] {p, p.above()})
            {
                if (halm(level.getBlockState(q)) && level.destroyBlock(q, false, this))
                {
                    gemaeht++;
                }
            }
        }
        return gemaeht;
    }

    @Override
    protected void customServerAiStep()
    {
        super.customServerAiStep();
        if (!(level() instanceof ServerLevel sl))
        {
            return;
        }
        if (flieht() || getTarget() != null)
        {
            rest = 0;
            return;
        }
        if (rest > 0)
        {
            maehen(sl);
            if (tickCount % 10 == 0)
            {
                final BlockPos vor = blockPosition().relative(richtung, 3);
                getNavigation().moveTo(vor.getX() + 0.5, vor.getY(), vor.getZ() + 0.5, 1.0);
                // Haengt er an einer Wand oder einem Graben, ist die Schneise zu Ende
                if (tickCount % 20 == 0)
                {
                    rest = zuletzt != null && zuletzt.equals(blockPosition()) ? 1 : rest;
                    zuletzt = blockPosition();
                }
                rest--;
            }
            return;
        }
        if (--schnittPause <= 0)
        {
            schnittPause = SCHNITT_PAUSE + getRandom().nextInt(SCHNITT_PAUSE);
            if (darfSchneiden(sl))
            {
                beginneSchnitt(besteRichtung(sl), SCHNITT_MIN + getRandom().nextInt(SCHNITT_MAX - SCHNITT_MIN + 1));
            }
        }
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        Animationen.laufenUndAngriff(this, controllers, DefaultAnimations.ATTACK_SWING);
    }
}
