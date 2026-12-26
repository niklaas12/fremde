package fantasyserver.fremde.inhalt;

import fantasyserver.fremde.entity.FremdeEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.Bucketable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.Fluids;

import javax.annotation.Nullable;

/**
 * Lichtqualle im Eimer. Wie ein Fischeimer: Ausleeren setzt Wasser und die Qualle. Ausgesetzte Quallen bleiben und
 * geben Lichtgelee ab (siehe Lichtqualle).
 */
public class LichtquallenEimer extends BucketItem
{
    public LichtquallenEimer(final Properties eigenschaften)
    {
        super(Fluids.WATER, eigenschaften);
    }

    @Override
    public void checkExtraContent(@Nullable final Player spieler, final Level level, final ItemStack stack, final BlockPos pos)
    {
        if (level instanceof ServerLevel sl)
        {
            final Entity e = FremdeEntities.LICHTQUALLE.get().spawn(sl, stack, null, pos, MobSpawnType.BUCKET, true, false);
            if (e instanceof Bucketable b)
            {
                b.loadFromBucketTag(stack.getOrDefault(DataComponents.BUCKET_ENTITY_DATA, CustomData.EMPTY).copyTag());
                b.setFromBucket(true);
            }
            level.gameEvent(spieler, GameEvent.ENTITY_PLACE, pos);
        }
    }

    @Override
    protected void playEmptySound(@Nullable final Player spieler, final LevelAccessor level, final BlockPos pos)
    {
        level.playSound(spieler, pos, SoundEvents.BUCKET_EMPTY_FISH, SoundSource.NEUTRAL, 1f, 1f);
    }
}
