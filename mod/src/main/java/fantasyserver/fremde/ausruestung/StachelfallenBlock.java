package fantasyserver.fremde.ausruestung;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Stachelfalle aus Dornenfasern: Monster, die hindurchgehen, werden langsam und nehmen jede halbe Sekunde {@link #SCHADEN} Schaden.
 * Spieler, Haustiere, Dorfbewohner und Kolonisten spueren nichts davon (Ruhe fuer Bauende).
 */
public class StachelfallenBlock extends Block
{
    public static final MapCodec<StachelfallenBlock> CODEC = simpleCodec(StachelfallenBlock::new);
    public static final float SCHADEN = 1f;
    private static final VoxelShape FORM = box(0, 0, 0, 16, 6, 16);
    private static final Vec3 BREMSE = new Vec3(0.5, 0.75, 0.5);

    public StachelfallenBlock(final Properties eigenschaften)
    {
        super(eigenschaften);
    }

    @Override
    protected MapCodec<? extends Block> codec()
    {
        return CODEC;
    }

    /** Monster, aber keine gezaehmten Wesen. */
    public static boolean istGegner(final Entity e)
    {
        return e instanceof LivingEntity && e instanceof Enemy && !(e instanceof OwnableEntity o && o.getOwnerUUID() != null);
    }

    @Override
    protected void entityInside(final BlockState zustand, final Level level, final BlockPos pos, final Entity e)
    {
        if (!istGegner(e))
        {
            return;
        }
        e.makeStuckInBlock(zustand, BREMSE);
        if (!level.isClientSide())
        {
            e.hurt(level.damageSources().sweetBerryBush(), SCHADEN);
        }
    }

    @Override
    protected VoxelShape getShape(final BlockState zustand, final BlockGetter level, final BlockPos pos, final CollisionContext kontext)
    {
        return FORM;
    }

    @Override
    protected boolean canSurvive(final BlockState zustand, final LevelReader level, final BlockPos pos)
    {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(final BlockState zustand, final Direction seite, final BlockState nachbar, final LevelAccessor level, final BlockPos pos,
                                     final BlockPos nachbarPos)
    {
        return canSurvive(zustand, level, pos) ? super.updateShape(zustand, seite, nachbar, level, pos, nachbarPos) : Blocks.AIR.defaultBlockState();
    }
}
