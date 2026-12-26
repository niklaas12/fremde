package fantasyserver.fremde.inhalt;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Morchelsporen (Moosmorchel, docs/fremde/03-bestiarium.md, Abschnitt 5c): auf einen Moosblock gestreut, waechst im Umkreis
 * von {@link #RADIUS} Bloecken auf Moos Moosteppich und Azaleen, unter Moosdecken haengen Leuchtbeeren herab. Anders als
 * Knochenmehl breiten sie kein Moos aus, bringen aber Leuchtbeeren. Damit kann man Hoehlen begruenen.
 */
public class MorchelsporenItem extends Item
{
    public static final int RADIUS = 3;

    public MorchelsporenItem(final Properties eigenschaften)
    {
        super(eigenschaften);
    }

    @Override
    public InteractionResult useOn(final UseOnContext ctx)
    {
        if (!ctx.getLevel().getBlockState(ctx.getClickedPos()).is(Blocks.MOSS_BLOCK))
        {
            return InteractionResult.PASS;
        }
        if (!(ctx.getLevel() instanceof ServerLevel level))
        {
            return InteractionResult.SUCCESS;
        }
        if (begruenen(level, ctx.getClickedPos(), level.getRandom()) == 0)
        {
            return InteractionResult.FAIL;
        }
        if (ctx.getPlayer() == null || !ctx.getPlayer().getAbilities().instabuild)
        {
            ctx.getItemInHand().shrink(1);
        }
        return InteractionResult.CONSUME;
    }

    /**
     * Laesst rund um {@code mitte} Pflanzen wachsen.
     *
     * @return Anzahl neuer Pflanzen
     */
    public static int begruenen(final ServerLevel level, final BlockPos mitte, final RandomSource zufall)
    {
        int n = 0;
        for (final BlockPos p : BlockPos.betweenClosed(mitte.offset(-RADIUS, -2, -RADIUS), mitte.offset(RADIUS, 2, RADIUS)))
        {
            if (!level.getBlockState(p).is(Blocks.MOSS_BLOCK))
            {
                continue;
            }
            final BlockPos oben = p.above();
            if (level.getBlockState(oben).isAir() && zufall.nextFloat() < 0.35f)
            {
                final float w = zufall.nextFloat();
                final Block pflanze = w < 0.5f ? Blocks.MOSS_CARPET : w < 0.75f ? Blocks.AZALEA : Blocks.FLOWERING_AZALEA;
                level.setBlock(oben, pflanze.defaultBlockState(), 3);
                n++;
            }
            final BlockPos unten = p.below();
            if (level.getBlockState(unten).isAir() && zufall.nextFloat() < 0.4f)
            {
                n += ranke(level, unten, 1 + zufall.nextInt(2));
            }
        }
        if (n > 0)
        {
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, mitte.getX() + 0.5, mitte.getY() + 1.0, mitte.getZ() + 0.5, 15,
                    RADIUS / 2.0, 0.6, RADIUS / 2.0, 0.02);
            level.playSound(null, mitte, SoundEvents.MOSS_PLACE, SoundSource.BLOCKS, 1f, 1f);
        }
        return n;
    }

    /** Haengende Leuchtbeeren-Ranke, {@code laenge} Bloecke lang, soweit Platz ist. */
    private static int ranke(final ServerLevel level, final BlockPos start, final int laenge)
    {
        int gesetzt = 0;
        for (int i = 0; i < laenge && level.getBlockState(start.below(i)).isAir(); i++)
        {
            gesetzt++;
        }
        for (int i = 0; i < gesetzt; i++)
        {
            final BlockState s = (i == gesetzt - 1 ? Blocks.CAVE_VINES : Blocks.CAVE_VINES_PLANT).defaultBlockState()
                    .setValue(CaveVines.BERRIES, true);
            level.setBlock(start.below(i), s, 3);
        }
        return gesetzt > 0 ? 1 : 0;
    }
}
