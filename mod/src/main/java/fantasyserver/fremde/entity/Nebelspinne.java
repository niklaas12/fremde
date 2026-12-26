package fantasyserver.fremde.entity;

import fantasyserver.fremde.spawn.Ruhe;
import fantasyserver.fremde.zivil.Zivilisation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/**
 * Nebelspinne (Spinnentiere, Sumpf, docs/fremde/02-wesen.md). Gebaut wie die Grubenweberin. Startwerte.
 * <ul>
 *     <li>Feindlich. Am hellen Tag ohne Regen ist sie unsichtbar, solange sie niemanden jagt.</li>
 *     <li>Spannt nachts oder bei Regen Netze dicht ueber das Wasser (nicht an bewohnten Orten, nur mit mobGriefing).</li>
 * </ul>
 */
public class Nebelspinne extends Grubenweberin
{
    public Nebelspinne(final EntityType<? extends Nebelspinne> type, final Level level)
    {
        super(type, level);
        xpReward = 8;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 18).add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.FOLLOW_RANGE, 20);
    }

    /** Nacht oder Regen: Dann sieht man sie und dann spannt sie. */
    public static boolean nebelzeit(final Level level)
    {
        return level.isNight() || level.isRaining();
    }

    /** Ob man sie gerade sieht. */
    public boolean sichtbar()
    {
        return nebelzeit(level()) || getTarget() != null;
    }

    @Override
    public void tick()
    {
        super.tick();
        if (!level().isClientSide() && tickCount % 10 == 0)
        {
            setInvisible(!sichtbar());
        }
    }

    @Override
    public boolean darfSpannen(final ServerLevel level)
    {
        return nebelzeit(level) && !Ruhe.bewohnt(Zivilisation.grad(level, blockPosition()))
                && net.neoforged.neoforge.event.EventHooks.canEntityGrief(level, this);
    }

    /** Netze haengen in der Luft dicht ueber dem Wasser. */
    @Override
    protected boolean netzOrt(final ServerLevel level, final BlockPos p)
    {
        return level.getBlockState(p).isAir() && level.getFluidState(p.below()).is(FluidTags.WATER);
    }

    @Override
    protected int netzHoehe()
    {
        return -1;
    }
}
