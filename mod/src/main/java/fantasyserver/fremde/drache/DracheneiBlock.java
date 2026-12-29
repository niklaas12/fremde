package fantasyserver.fremde.drache;

import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Jungdrache;
import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Drachenei (docs/fremde/12-drachen.md, Abschnitt 12). Es reift nur am passenden Ort: Feuer direkt neben Lava oder einem brennenden
 * Lagerfeuer, Erde unter Y {@link #TIEFE} ohne Himmel. Und nur, solange ein
 * Spieler naeher als {@link #NAEHE} Bloecke ist. Jeder zufaellige Block-Tick (im Mittel alle 68 Sekunden) bringt es mit Chance 1 zu
 * {@link #CHANCE} eine von drei Stufen weiter, zusammen etwa drei Spieltage. Der Schluepfling gehoert dem naechsten Spieler,
 * der noch einen Drachen haben darf ({@link EigeneDrachen#platz}, ab Werk jeder).
 */
public class DracheneiBlock extends Block
{
    public static final IntegerProperty SCHLUPF = IntegerProperty.create("schlupf", 0, 2);
    public static final double NAEHE = 32;
    public static final int CHANCE = 18;
    /** Darunter ist es fuer ein Erddrachenei tief genug. */
    public static final int TIEFE = 0;
    /** Ab hier liegt ein Luftdrachenei hoch genug. */
    public static final int HOEHE = 160;
    private static final VoxelShape FORM = Block.box(3, 0, 3, 13, 14, 13);

    private final Drachenelement element;

    public DracheneiBlock(final Drachenelement element, final Properties eigenschaften)
    {
        super(eigenschaften);
        this.element = element;
        registerDefaultState(stateDefinition.any().setValue(SCHLUPF, 0));
    }

    @Override
    protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder)
    {
        builder.add(SCHLUPF);
    }

    @Override
    protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext ctx)
    {
        return FORM;
    }

    public Drachenelement element()
    {
        return element;
    }

    /** Liegt es dort, wo sein Element zu Hause ist? */
    public static boolean ortPasst(final ServerLevel level, final BlockPos pos, final Drachenelement element)
    {
        return switch (element)
        {
            case FEUER -> warm(level, pos);
            case ERDE -> pos.getY() < TIEFE && !level.canSeeSky(pos.above());
            case WASSER -> level.getFluidState(pos.above()).is(FluidTags.WATER);
            case LUFT -> pos.getY() >= HOEHE && level.canSeeSky(pos.above());
            case LICHT -> level.isDay() && level.canSeeSky(pos.above());
            case DUNKELHEIT -> level.getBrightness(LightLayer.BLOCK, pos) == 0 && level.getBrightness(LightLayer.SKY, pos) == 0;
        };
    }

    public static boolean warm(final BlockGetter level, final BlockPos pos)
    {
        for (final BlockPos p : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1)))
        {
            if (level.getFluidState(p).is(FluidTags.LAVA) || CampfireBlock.isLitCampfire(level.getBlockState(p)))
            {
                return true;
            }
        }
        return false;
    }

    @Override
    protected void randomTick(final BlockState state, final ServerLevel level, final BlockPos pos, final RandomSource zufall)
    {
        if (zufall.nextInt(CHANCE) == 0)
        {
            brueten(level, pos, state);
        }
    }

    /** Ein Brutschritt. @return ob es weitergereift oder geschluepft ist */
    public static boolean brueten(final ServerLevel level, final BlockPos pos, final BlockState state)
    {
        final Player nah = level.getNearestPlayer(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, NAEHE,
                e -> e instanceof Player p && p.isAlive() && !p.isSpectator() && EigeneDrachen.platz(p));
        final Drachenelement element = state.getBlock() instanceof DracheneiBlock b ? b.element : Drachenelement.FEUER;
        if (nah == null || !ortPasst(level, pos, element))
        {
            return false;
        }
        final int stufe = state.getValue(SCHLUPF);
        if (stufe < 2)
        {
            level.setBlock(pos, state.setValue(SCHLUPF, stufe + 1), Block.UPDATE_ALL);
            level.playSound(null, pos, FremdeSounds.FALKENEI_KNACKEN.get(), SoundSource.BLOCKS, 1f, 0.6f);
            return true;
        }
        return schluepfen(level, pos, nah, element) != null;
    }

    public static Jungdrache schluepfen(final ServerLevel level, final BlockPos pos, final Player herr, final Drachenelement element)
    {
        final Jungdrache d = FremdeEntities.JUNGDRACHE.get().create(level);
        if (d == null)
        {
            return null;
        }
        level.removeBlock(pos, false);
        level.playSound(null, pos, FremdeSounds.FALKENEI_SCHLUEPFEN.get(), SoundSource.BLOCKS, 1.2f, 0.7f);
        level.sendParticles(element.teilchen(), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 20, 0.3, 0.3, 0.3, 0.03);
        d.praege(element, true);
        d.moveTo(pos.getX() + 0.5, pos.getY() + 0.1, pos.getZ() + 0.5, level.getRandom().nextFloat() * 360f, 0f);
        level.addFreshEntity(d);
        d.zaehmversuch(herr, true);
        return d;
    }
}
