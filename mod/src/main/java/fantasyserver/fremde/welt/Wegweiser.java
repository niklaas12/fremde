package fantasyserver.fremde.welt;

import fantasyserver.fremde.Fremde;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

/**
 * Findet Bauwerke allein aus dem Weltsamen: Es laedt keinen Chunk und kostet fast nichts. Dafuer kennt es nur solche, die ein Raster haben
 * (Festung, Bastion, auch die Festungen von YUNG).
 */
public final class Wegweiser
{
    /** Orte, zu denen eine Pechkraehe fuehrt. */
    public static final TagKey<Structure> KRAEHENZIEL = TagKey.create(Registries.STRUCTURE, Fremde.id("pechkraehenziel"));
    private static final int HOEHE = 48;

    private Wegweiser()
    {
    }

    /**
     * @param felder so viele Rasterfelder rundum werden angesehen, 0 nur das eigene. Ein Feld ist etwa 430 Bloecke breit
     * @return Mitte des Chunks, in dem das naechste Bauwerk beginnt, oder null
     */
    public static BlockPos naechstes(final ServerLevel level, final BlockPos von, final TagKey<Structure> art, final int felder)
    {
        final var stand = level.getChunkSource().getGeneratorState();
        final ChunkPos hier = new ChunkPos(von);
        BlockPos aus = null;
        for (final Holder<StructureSet> satz : stand.possibleStructureSets())
        {
            if (!(satz.value().placement() instanceof RandomSpreadStructurePlacement raster)
                    || satz.value().structures().stream().noneMatch(e -> e.structure().is(art)))
            {
                continue;
            }
            for (int x = -felder; x <= felder; x++)
            {
                for (int z = -felder; z <= felder; z++)
                {
                    final ChunkPos c = raster.getPotentialStructureChunk(stand.getLevelSeed(), hier.x + x * raster.spacing(), hier.z + z * raster.spacing());
                    final BlockPos p = c.getMiddleBlockPosition(HOEHE);
                    if ((aus == null || flach(von, p) < flach(von, aus)) && raster.isStructureChunk(stand, c.x, c.z) && steht(level, satz.value(), art, p))
                    {
                        aus = p;
                    }
                }
            }
        }
        return aus;
    }

    /** Waechst dort ein Biom, in dem eines dieser Bauwerke stehen darf? */
    private static boolean steht(final ServerLevel level, final StructureSet satz, final TagKey<Structure> art, final BlockPos p)
    {
        final Holder<Biome> biom = level.getUncachedNoiseBiome(QuartPos.fromBlock(p.getX()), QuartPos.fromBlock(p.getY()), QuartPos.fromBlock(p.getZ()));
        return satz.structures().stream().anyMatch(e -> e.structure().is(art) && e.structure().value().biomes().contains(biom));
    }

    public static double flach(final BlockPos a, final BlockPos b)
    {
        final double x = a.getX() - b.getX();
        final double z = a.getZ() - b.getZ();
        return x * x + z * z;
    }
}
