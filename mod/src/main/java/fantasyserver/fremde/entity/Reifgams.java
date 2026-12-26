package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * Reifgams (Wildnis, passiv, Herde). Flieht bei Gefahr bergauf: Von mehreren Fluchtpunkten nimmt sie den hoechsten.
 * <ul>
 *     <li>Zaehmen mit Leuchtbeeren (1 zu 3), dann mit Sattel ein Reittier fuers Gebirge: Sie steigt ganze Bloecke hoch,
 *     ohne zu springen, springt weit und nimmt kaum Fallschaden.</li>
 *     <li>Drops: Hornspaene.</li>
 * </ul>
 */
public class Reifgams extends Reittier
{
    public Reifgams(final EntityType<? extends Reifgams> type, final Level level)
    {
        super(type, level);
    }

    public static AttributeSupplier.Builder attribute()
    {
        return createBaseHorseAttributes().add(Attributes.MAX_HEALTH, 18).add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.JUMP_STRENGTH, 0.9).add(Attributes.STEP_HEIGHT, 1.6).add(Attributes.SAFE_FALL_DISTANCE, 12)
                .add(Attributes.FALL_DAMAGE_MULTIPLIER, 0.3);
    }

    @Override
    protected boolean zaehmfutter(final ItemStack stack)
    {
        return stack.is(Items.GLOW_BERRIES);
    }

    @Override
    protected void fluchtZiele()
    {
        goalSelector.addGoal(2, new BergfluchtGoal());
    }

    /**
     * Wie das Ausweichen, aber das Ziel ist der hoechste von acht Fluchtpunkten weg vom Spieler.
     */
    private class BergfluchtGoal extends Goal
    {
        private Player vor;
        private Vec3 ziel;

        BergfluchtGoal()
        {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse()
        {
            // Der naechste, vor dem sie scheut: Ein Schleichender davor haelt sie nicht auf
            vor = level().getNearestPlayer(getX(), getY(), getZ(), 10, e -> e instanceof Player p && scheutVor(p));
            if (vor == null)
            {
                return false;
            }
            ziel = null;
            for (int i = 0; i < 8; i++)
            {
                final Vec3 p = DefaultRandomPos.getPosAway(Reifgams.this, 14, 7, vor.position());
                if (p != null && (ziel == null || p.y > ziel.y))
                {
                    ziel = p;
                }
            }
            return ziel != null && vor.distanceToSqr(ziel) > vor.distanceToSqr(Reifgams.this);
        }

        @Override
        public void start()
        {
            getNavigation().moveTo(ziel.x, ziel.y, ziel.z, distanceToSqr(vor) < 25 ? 1.9 : 1.5);
        }

        @Override
        public boolean canContinueToUse()
        {
            return !getNavigation().isDone();
        }

        @Override
        public void stop()
        {
            vor = null;
        }
    }

    @Override
    protected SoundEvent getAmbientSound()
    {
        return FremdeSounds.REIFGAMS_RUF.get();
    }

    @Override
    protected SoundEvent getHurtSound(final DamageSource quelle)
    {
        return FremdeSounds.REIFGAMS_SCHMERZ.get();
    }

    @Override
    protected SoundEvent getDeathSound()
    {
        return FremdeSounds.REIFGAMS_TOD.get();
    }
}
