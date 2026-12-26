package fantasyserver.fremde.ausruestung;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Hammer aus Riesenknochen: baut mit einem Block auch die acht Bloecke daneben ab (3 mal 3, quer zur Blickrichtung). Geduckt nur
 * einen. Er nimmt nur Bloecke mit, die eine Spitzhacke braucht und die nicht haerter sind als der angeschlagene. Jeder Block
 * kostet Haltbarkeit und laeuft durch die normale Pruefung, Schutzgebiete (MineColonies) bleiben also geschuetzt.
 * <p>
 * Er schlaegt nur am Block, auf den der Spieler blickt. Bricht eine andere Mod mit ihm weitere Bloecke (VeinMiner baut ganze Erzadern
 * ab), schlaegt er dort nicht noch einmal 3 mal 3 (docs/fremde/11-kompatibilitaet.md, Abschnitt 2).
 */
public class Riesenhammer extends PickaxeItem
{
    /** Je Block langsamer als eine Spitzhacke, dafuer neun auf einmal. */
    static final float TEMPO = 0.5f;
    private static boolean amSchlagen;

    public Riesenhammer(final Tier stufe, final Properties eigenschaften)
    {
        super(stufe, eigenschaften);
    }

    @Override
    public float getDestroySpeed(final ItemStack stack, final BlockState zustand)
    {
        final float t = super.getDestroySpeed(stack, zustand);
        return t > 1f ? t * TEMPO : t;
    }

    @Override
    public boolean mineBlock(final ItemStack stack, final Level level, final BlockState zustand, final BlockPos pos, final LivingEntity wer)
    {
        final boolean ergebnis = super.mineBlock(stack, level, zustand, pos, wer);
        flaeche(stack, level, zustand, pos, wer, BlockTags.MINEABLE_WITH_PICKAXE);
        return ergebnis;
    }

    /** Baut die acht Bloecke um den abgebauten mit ab, soweit das Werkzeug fuer sie da ist. */
    static void flaeche(final ItemStack stack, final Level level, final BlockState zustand, final BlockPos pos, final LivingEntity wer, final TagKey<Block> art)
    {
        if (!amSchlagen && wer instanceof ServerPlayer spieler && !spieler.isShiftKeyDown() && zustand.is(art)
                && spieler.pick(spieler.blockInteractionRange() + 1, 1f, false) instanceof BlockHitResult blick && blick.getBlockPos().equals(pos))
        {
            amSchlagen = true;
            try
            {
                ringsum(stack, level, zustand, pos, spieler, blick.getDirection().getAxis(), art);
            }
            finally
            {
                amSchlagen = false;
            }
        }
    }

    private static void ringsum(final ItemStack stack, final Level level, final BlockState mitte, final BlockPos pos, final ServerPlayer spieler,
                                final Direction.Axis achse, final TagKey<Block> art)
    {
        final float haerte = mitte.getDestroySpeed(level, pos);
        for (int a = -1; a <= 1; a++)
        {
            for (int b = -1; b <= 1; b++)
            {
                if (a == 0 && b == 0 || stack.isEmpty())
                {
                    continue;
                }
                final BlockPos p = switch (achse)
                {
                    case X -> pos.offset(0, a, b);
                    case Y -> pos.offset(a, 0, b);
                    case Z -> pos.offset(a, b, 0);
                };
                final BlockState z = level.getBlockState(p);
                final float h = z.getDestroySpeed(level, p);
                if (z.is(art) && h >= 0 && h <= haerte && stack.isCorrectToolForDrops(z) && !z.hasBlockEntity())
                {
                    spieler.gameMode.destroyBlock(p);
                }
            }
        }
    }
}
