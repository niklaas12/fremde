package fantasyserver.fremde.kryptid;

import com.mojang.serialization.Codec;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Schratzel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import java.util.ArrayList;
import java.util.List;

/**
 * Erdstall (docs/fremde/10-kryptiden.md, Abschnitt 3.2): enge Gaenge unter der Erde, 1 breit und 2 hoch, mit Knicken, einer
 * Sitznische und Lichtnischen. Ein Treppengang fuehrt nach oben. Beim Entstehen sitzen 2 bis 3 Schratzeln darin.
 * Startwerte: {@link #TIEFE_MIN} bis {@link #TIEFE_MAX} Bloecke unter der Oberflaeche, {@link #LAENGE_MIN} bis {@link #LAENGE_MAX}
 * Bloecke lang. Alles bleibt hoechstens {@link #RAND} Bloecke vom Ursprung, damit der Bau im erlaubten Bereich der Weltgenerierung
 * bleibt. Bricht ab, wenn der Gang Hoehlen, Wasser oder die Oberflaeche treffen wuerde.
 */
public class ErdstallFeature extends Feature<NoneFeatureConfiguration>
{
    public static final int TIEFE_MIN = 4;
    public static final int TIEFE_MAX = 8;
    public static final int LAENGE_MIN = 12;
    public static final int LAENGE_MAX = 24;
    public static final int RAND = 13;

    public ErdstallFeature(final Codec<NoneFeatureConfiguration> codec)
    {
        super(codec);
    }

    @Override
    public boolean place(final FeaturePlaceContext<NoneFeatureConfiguration> ctx)
    {
        final WorldGenLevel level = ctx.level();
        final BlockPos o = ctx.origin();
        final int oben = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, o.getX(), o.getZ());
        if (oben <= level.getSeaLevel() + 1)
        {
            return false;
        }
        final int tiefe = TIEFE_MIN + ctx.random().nextInt(TIEFE_MAX - TIEFE_MIN + 1);
        final List<BlockPos> gang = baue(level, ctx.random(), new BlockPos(o.getX(), oben - tiefe - 3, o.getZ()), Heightmap.Types.OCEAN_FLOOR_WG);
        if (gang == null)
        {
            return false;
        }
        bevoelkere(level, ctx.random(), gang);
        return true;
    }

    private static boolean fest(final WorldGenLevel level, final BlockPos p)
    {
        final BlockState s = level.getBlockState(p);
        return s.isSolidRender(level, p) && s.getFluidState().isEmpty();
    }

    /**
     * Baut einen Erdstall mit dem Gangboden bei start. Liefert die Gangfelder (Boden) oder null, wenn der Platz nicht passt
     * (dann ist nichts veraendert). Die Hoehenkarte bestimmt, wo der Treppengang die Oberflaeche erreicht (bei der Weltgenerierung
     * die WG-Karte, sonst OCEAN_FLOOR).
     */
    public static List<BlockPos> baue(final WorldGenLevel level, final RandomSource zufall, final BlockPos start, final Heightmap.Types karte)
    {
        Direction richtung = Direction.Plane.HORIZONTAL.getRandomDirection(zufall);
        final Direction zurueck = richtung.getOpposite();
        final int laenge = LAENGE_MIN + zufall.nextInt(LAENGE_MAX - LAENGE_MIN + 1);
        final List<BlockPos> gang = new ArrayList<>();
        final List<Direction> richtungen = new ArrayList<>();
        BlockPos p = start;
        int bisKnick = 3 + zufall.nextInt(4);
        for (int i = 0; i < laenge; i++)
        {
            gang.add(p);
            richtungen.add(richtung);
            BlockPos weiter = p.relative(richtung);
            if (--bisKnick <= 0 || !imRand(start, weiter))
            {
                final Direction links = richtung.getCounterClockWise();
                final Direction rechts = richtung.getClockWise();
                final Direction erst = zufall.nextBoolean() ? links : rechts;
                richtung = imRand(start, p.relative(erst)) && !gang.contains(p.relative(erst)) ? erst : erst.getOpposite();
                weiter = p.relative(richtung);
                bisKnick = 3 + zufall.nextInt(4);
            }
            if (!imRand(start, weiter) || gang.contains(weiter))
            {
                break;
            }
            p = weiter;
        }
        // Treppengang nach oben, entgegen der ersten Richtung
        final List<BlockPos> treppe = new ArrayList<>();
        for (int k = 1; k <= TIEFE_MAX + 4; k++)
        {
            final BlockPos q = start.relative(zurueck, k).above(k);
            treppe.add(q);
            if (q.getY() + 2 >= level.getHeight(karte, q.getX(), q.getZ()))
            {
                break;
            }
            if (k == TIEFE_MAX + 4)
            {
                return null;
            }
        }
        for (final BlockPos g : gang)
        {
            if (!fest(level, g) || !fest(level, g.above()) || !fest(level, g.above(2)) || !fest(level, g.below()))
            {
                return null;
            }
        }
        final BlockState luft = Blocks.CAVE_AIR.defaultBlockState();
        for (final BlockPos g : gang)
        {
            level.setBlock(g, luft, 2);
            level.setBlock(g.above(), luft, 2);
        }
        for (final BlockPos q : treppe)
        {
            for (int h = 0; h < 3; h++)
            {
                if (!level.getBlockState(q.above(h)).isAir())
                {
                    level.setBlock(q.above(h), luft, 2);
                }
            }
        }
        // Sitznische am Ende, Lichtnischen an den Waenden
        final BlockPos ende = gang.get(gang.size() - 1);
        final Direction seite = richtungen.get(richtungen.size() - 1).getClockWise();
        if (fest(level, ende.relative(seite)) && fest(level, ende.relative(seite).above()))
        {
            level.setBlock(ende.relative(seite), luft, 2);
            level.setBlock(ende.relative(seite).above(), luft, 2);
        }
        final int nischen = 2 + zufall.nextInt(2);
        for (int n = 0; n < nischen && gang.size() > 3; n++)
        {
            final int i = 1 + zufall.nextInt(gang.size() - 2);
            final Direction s = zufall.nextBoolean() ? richtungen.get(i).getClockWise() : richtungen.get(i).getCounterClockWise();
            final BlockPos wand = gang.get(i).above().relative(s);
            if (fest(level, wand))
            {
                level.setBlock(wand, Kryptiden.lichtnische().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, s.getOpposite()), 2);
            }
        }
        return gang;
    }

    private static boolean imRand(final BlockPos start, final BlockPos p)
    {
        return Math.abs(p.getX() - start.getX()) <= RAND && Math.abs(p.getZ() - start.getZ()) <= RAND;
    }

    /** Setzt 2 bis 3 Schratzeln in den Gang, mit dem Erdstall als Zuhause. */
    public static void bevoelkere(final ServerLevelAccessor level, final RandomSource zufall, final List<BlockPos> gang)
    {
        final int anzahl = 2 + zufall.nextInt(2);
        for (int i = 0; i < anzahl; i++)
        {
            final BlockPos p = gang.get(zufall.nextInt(gang.size()));
            final Schratzel s = FremdeEntities.SCHRATZEL.get().create(level.getLevel());
            if (s == null)
            {
                continue;
            }
            s.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, zufall.nextFloat() * 360f, 0f);
            s.setzeZuhause(p);
            s.finalizeSpawn(level, level.getCurrentDifficultyAt(p), MobSpawnType.STRUCTURE, null);
            level.addFreshEntity(s);
        }
    }
}
