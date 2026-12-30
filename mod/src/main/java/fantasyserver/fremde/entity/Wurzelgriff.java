package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Die Wurzeln der {@link Klagewurz}: halten fest wie eine {@link Dornenranke}, stechen aber nicht. Geschlagen wird von der Pflanze. */
public class Wurzelgriff extends Dornenranke
{
    public Wurzelgriff(final EntityType<? extends Wurzelgriff> typ, final Level level)
    {
        super(typ, level);
    }

    @Override
    protected void halten(final ServerLevel level, final LivingEntity gefangener)
    {
    }

    @Override
    protected BlockState splitter()
    {
        return Blocks.SOUL_SAND.defaultBlockState();
    }

    @Override
    protected SoundEvent reissKlang()
    {
        return FremdeSounds.KLAGEWURZ_SCHMERZ.get();
    }

    @Override
    protected SoundEvent fangKlang()
    {
        return FremdeSounds.KLAGEWURZ_SCHLAG.get();
    }
}
