package fantasyserver.fremde.fuerst;

import com.mojang.serialization.MapCodec;
import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.welt.Ringe;
import fantasyserver.fremde.welt.Welt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Der Bruch des Suendenbocks als Bauwerk des Nethers (docs/fremde/16-welle10b-nether.md, Abschnitt 5): nur in der Verdammnis (Ring 4), der Eingang
 * liegt an einer Hoehle auf festem Boden, und in {@link #ABSTAND} Chunks Umkreis darf keine Festung und keine Bastion geplant sein.
 */
public class Suendenbruch extends Structure
{
    public static final MapCodec<Suendenbruch> CODEC = simpleCodec(Suendenbruch::new);
    public static final ResourceLocation VORLAGE = Fremde.id("suendenbruch");
    public static final ResourceKey<Structure> SCHLUESSEL = ResourceKey.create(Registries.STRUCTURE, VORLAGE);
    /** Bauwerke, denen er nicht zu nahe kommt. */
    public static final TagKey<StructureSet> MEIDET = TagKey.create(Registries.STRUCTURE_SET, Fremde.id("suendenbruch_meidet"));
    public static final int ABSTAND = 8;
    /** Tiefster Eingang: ueber dem Lavameer. */
    private static final int EINGANG_AB = 34;
    /** So viele Felder vor dem Vorplatz muessen begehbar sein, von einem zum naechsten hoechstens einen Block hoeher oder tiefer. */
    private static final int DAVOR = 14;
    /** Vom Mittelpunkt bis knapp ueber den Rand des Bruchs. */
    private static final int RAND = 32;
    /** Suchweite des Busssteins in Feldern des Rasters. */
    private static final int SUCHWEITE = 2;

    public static final DeferredRegister<StructureType<?>> TYPEN = DeferredRegister.create(Registries.STRUCTURE_TYPE, Fremde.MOD_ID);
    public static final DeferredRegister<StructurePieceType> TEILE = DeferredRegister.create(Registries.STRUCTURE_PIECE, Fremde.MOD_ID);
    public static final DeferredHolder<StructureType<?>, StructureType<Suendenbruch>> TYP = TYPEN.register("suendenbruch", () -> () -> CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> TEIL = TEILE.register("suendenbruch", () -> (StructurePieceType) Teil::new);

    public Suendenbruch(final StructureSettings einstellungen)
    {
        super(einstellungen);
    }

    public static void register(final IEventBus modBus)
    {
        TYPEN.register(modBus);
        TEILE.register(modBus);
    }

    @Override
    public StructureType<?> type()
    {
        return TYP.get();
    }

    // ---------------------------------------------------------------- Ort

    @Override
    protected Optional<GenerationStub> findGenerationPoint(final GenerationContext ctx)
    {
        final MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        final ServerLevel nether = server == null ? null : Welt.NETHER.level(server);
        final BlockPos mitte = ctx.chunkPos().getMiddleBlockPosition(0);
        // Nur im Nether dieser Welt: Der Ring haengt am Weltspawn, den der Generator selbst nicht kennt
        if (nether == null || nether.getChunkSource().getGenerator() != ctx.chunkGenerator() || Ringe.ring(Ringe.ringWert(nether, mitte)) < 4
                || imDelta(ctx, mitte) || zuNah(nether, ctx.chunkPos()))
        {
            return Optional.empty();
        }
        final StructureTemplate vorlage = ctx.structureTemplateManager().getOrCreate(VORLAGE);
        for (final Rotation r : Rotation.getShuffled(ctx.random()))
        {
            final BlockPos ecke = ecke(vorlage, r, mitte);
            final int y = eingang(ctx, ecke, r);
            if (y >= 0)
            {
                final BlockPos ort = ecke.atY(y - Bruch.KANTE - Bruch.VERSATZ.getY());
                return Optional.of(new GenerationStub(ort, teile -> teile.addPiece(new Teil(ctx.structureTemplateManager(), ort, r))));
            }
        }
        return Optional.empty();
    }

    /** Ursprung der Vorlage, damit ihre Mitte bei mitte liegt. */
    private static BlockPos ecke(final StructureTemplate vorlage, final Rotation r, final BlockPos mitte)
    {
        final BlockPos halb = new BlockPos(vorlage.getSize().getX() / 2, 0, vorlage.getSize().getZ() / 2);
        return mitte.subtract(StructureTemplate.transform(halb, Mirror.NONE, r, BlockPos.ZERO));
    }

    /** Im Basaltdelta liefe Lava in den Bruch. Geprueft werden die Mitte und die Raender. */
    private static boolean imDelta(final GenerationContext ctx, final BlockPos mitte)
    {
        for (int dx = -RAND; dx <= RAND; dx += RAND)
        {
            for (int dz = -RAND; dz <= RAND; dz += RAND)
            {
                if (ctx.biomeSource().getNoiseBiome(QuartPos.fromBlock(mitte.getX() + dx), QuartPos.fromBlock(64), QuartPos.fromBlock(mitte.getZ() + dz),
                        ctx.randomState().sampler()).is(Biomes.BASALT_DELTAS))
                {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean zuNah(final ServerLevel nether, final ChunkPos c)
    {
        for (final Holder<StructureSet> satz : nether.registryAccess().registryOrThrow(Registries.STRUCTURE_SET).getTagOrEmpty(MEIDET))
        {
            if (nether.getChunkSource().getGeneratorState().hasStructureChunkInRange(satz, c.x, c.z, ABSTAND))
            {
                return true;
            }
        }
        return false;
    }

    /** Hoehe, auf der man vor dem Vorplatz steht, oder -1. Von dort muss ein Weg {@link #DAVOR} Felder weit hinausfuehren. */
    private static int eingang(final GenerationContext ctx, final BlockPos ecke, final Rotation r)
    {
        final List<NoiseColumn> davor = new ArrayList<>();
        for (int weit = 1; weit <= DAVOR; weit++)
        {
            final BlockPos p = ecke.offset(StructureTemplate.transform(Bruch.VERSATZ.offset(Bruch.EINGANG_X, 0, Bruch.VORPLATZ_Z - weit), Mirror.NONE, r, BlockPos.ZERO));
            davor.add(ctx.chunkGenerator().getBaseColumn(p.getX(), p.getZ(), ctx.heightAccessor(), ctx.randomState()));
        }
        final int decke = ctx.heightAccessor().getMinBuildHeight() + ctx.chunkGenerator().getGenDepth() - 6;
        final int bis = Math.min(decke, 127) - (Bruch.GROESSE.getY() - Bruch.KANTE) - 3;
        final List<Integer> hoehen = new ArrayList<>();
        for (int y = EINGANG_AB; y <= bis; y++)
        {
            if (weg(davor, y))
            {
                hoehen.add(y);
            }
        }
        return hoehen.isEmpty() ? -1 : hoehen.get(ctx.random().nextInt(hoehen.size()));
    }

    private static boolean weg(final List<NoiseColumn> davor, final int ab)
    {
        int y = ab;
        for (final NoiseColumn s : davor)
        {
            if (begehbar(s, y))
            {
                continue;
            }
            if (begehbar(s, y - 1))
            {
                y--;
            }
            else if (begehbar(s, y + 1))
            {
                y++;
            }
            else
            {
                return false;
            }
        }
        return true;
    }

    private static boolean begehbar(final NoiseColumn s, final int y)
    {
        return s.getBlock(y - 1).blocksMotion() && luft(s.getBlock(y)) && luft(s.getBlock(y + 1)) && luft(s.getBlock(y + 2));
    }

    private static boolean luft(final BlockState z)
    {
        return z.isAir();
    }

    // ---------------------------------------------------------------- Suche

    /** Der naechste Bruch, auch wenn dort noch niemand war. */
    public static BlockPos naechster(final ServerLevel nether, final BlockPos von)
    {
        final Holder<Structure> bau = nether.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolder(SCHLUESSEL).orElse(null);
        if (bau == null)
        {
            return null;
        }
        final var fund = nether.getChunkSource().getGenerator().findNearestMapStructure(nether, HolderSet.direct(bau), von, SUCHWEITE, false);
        return fund == null ? null : fund.getFirst();
    }

    /** Liegt diese Stelle in einem Bruch? Dort spawnt nichts. */
    public static boolean darin(final ServerLevel level, final BlockPos pos)
    {
        return level.structureManager().getStructureWithPieceAt(pos, h -> h.is(SCHLUESSEL)).isValid();
    }

    // ---------------------------------------------------------------- Teil

    /** Baut die Vorlage an eine Stelle. Auch fuer Tests. */
    public static StructurePlaceSettings einstellungen(final Rotation r)
    {
        return new StructurePlaceSettings().setRotation(r).setLiquidSettings(LiquidSettings.IGNORE_WATERLOGGING);
    }

    public static class Teil extends TemplateStructurePiece
    {
        public Teil(final StructureTemplateManager vorlagen, final BlockPos ort, final Rotation r)
        {
            super(TEIL.get(), 0, vorlagen, VORLAGE, VORLAGE.toString(), einstellungen(r), ort);
        }

        public Teil(final StructurePieceSerializationContext ctx, final CompoundTag tag)
        {
            super(TEIL.get(), tag, ctx.structureTemplateManager(), id -> einstellungen(Rotation.valueOf(tag.getString("Drehung"))));
        }

        @Override
        protected void addAdditionalSaveData(final StructurePieceSerializationContext ctx, final CompoundTag tag)
        {
            super.addAdditionalSaveData(ctx, tag);
            tag.putString("Drehung", placeSettings.getRotation().name());
        }

        @Override
        protected void handleDataMarker(final String name, final BlockPos pos, final ServerLevelAccessor level, final RandomSource zufall, final BoundingBox grenze)
        {
        }
    }
}
