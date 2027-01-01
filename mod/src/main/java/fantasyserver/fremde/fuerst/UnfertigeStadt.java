package fantasyserver.fremde.fuerst;

import com.mojang.serialization.MapCodec;
import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.welt.Ringe;
import fantasyserver.fremde.welt.Welt;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * Die unfertige Stadt als Bauwerk des Ends (docs/fremde/20-letzter-erbauer.md): nur im Vergessen (Ring 4). Vor dem Tor muss fester Boden liegen, der
 * Rest darf ueber die Insel hinausragen, denn sie bringt ihren eigenen Fels mit.
 */
public class UnfertigeStadt extends Structure
{
    public static final MapCodec<UnfertigeStadt> CODEC = simpleCodec(UnfertigeStadt::new);
    public static final ResourceLocation VORLAGE = Fremde.id("unfertige_stadt");
    /** Die Stadt, wie er sie sich gedacht hat. */
    public static final ResourceLocation FERTIG = Fremde.id("letzter_bau");
    public static final ResourceKey<Structure> SCHLUESSEL = ResourceKey.create(Registries.STRUCTURE, VORLAGE);
    /** Bauwerke, denen sie nicht zu nahe kommt. */
    public static final TagKey<StructureSet> MEIDET = TagKey.create(Registries.STRUCTURE_SET, Fremde.id("unfertige_stadt_meidet"));
    public static final int ABSTAND = 6;
    /** So viele Felder vor dem Vorplatz muss Boden sein, von einem zum naechsten hoechstens einen Block hoeher oder tiefer. */
    private static final int DAVOR = 10;
    private static final int TIEFSTE = 40;
    /** Suchweite des Alten Lots in Feldern des Rasters. */
    private static final int SUCHWEITE = 2;

    public static final DeferredRegister<StructureType<?>> TYPEN = DeferredRegister.create(Registries.STRUCTURE_TYPE, Fremde.MOD_ID);
    public static final DeferredRegister<StructurePieceType> TEILE = DeferredRegister.create(Registries.STRUCTURE_PIECE, Fremde.MOD_ID);
    public static final DeferredHolder<StructureType<?>, StructureType<UnfertigeStadt>> TYP = TYPEN.register("unfertige_stadt", () -> () -> CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> TEIL = TEILE.register("unfertige_stadt", () -> (StructurePieceType) Teil::new);

    public UnfertigeStadt(final StructureSettings einstellungen)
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
        final ServerLevel end = server == null ? null : Welt.END.level(server);
        final BlockPos mitte = ctx.chunkPos().getMiddleBlockPosition(0);
        if (end == null || end.getChunkSource().getGenerator() != ctx.chunkGenerator() || Ringe.ring(Ringe.ringWert(end, mitte)) < 4 || zuNah(end, ctx.chunkPos()))
        {
            return Optional.empty();
        }
        final StructureTemplate vorlage = ctx.structureTemplateManager().getOrCreate(VORLAGE);
        for (final Rotation r : Rotation.getShuffled(ctx.random()))
        {
            final BlockPos halb = new BlockPos(vorlage.getSize().getX() / 2, 0, vorlage.getSize().getZ() / 2);
            final BlockPos ecke = mitte.subtract(StructureTemplate.transform(halb, Mirror.NONE, r, BlockPos.ZERO));
            final int y = eingang(ctx, ecke, r);
            if (y >= TIEFSTE)
            {
                final BlockPos ort = ecke.atY(y - Bauplatz.BODEN - Bauplatz.VERSATZ.getY());
                return Optional.of(new GenerationStub(ort, teile -> teile.addPiece(new Teil(ctx.structureTemplateManager(), ort, r))));
            }
        }
        return Optional.empty();
    }

    private static boolean zuNah(final ServerLevel end, final ChunkPos c)
    {
        for (final Holder<StructureSet> satz : end.registryAccess().registryOrThrow(Registries.STRUCTURE_SET).getTagOrEmpty(MEIDET))
        {
            if (end.getChunkSource().getGeneratorState().hasStructureChunkInRange(satz, c.x, c.z, ABSTAND))
            {
                return true;
            }
        }
        return false;
    }

    /** Hoehe, auf der man vor dem Vorplatz steht, oder -1, wenn dort keine Insel ist. */
    private static int eingang(final GenerationContext ctx, final BlockPos ecke, final Rotation r)
    {
        int erste = -1;
        int letzte = -1;
        for (int weit = 1; weit <= DAVOR; weit++)
        {
            final BlockPos p = ecke.offset(StructureTemplate.transform(Bauplatz.VERSATZ.offset(Bauplatz.EINGANG_X, 0, Bauplatz.VORPLATZ_Z - weit), Mirror.NONE, r, BlockPos.ZERO));
            final int y = ctx.chunkGenerator().getBaseHeight(p.getX(), p.getZ(), Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
            if (y < TIEFSTE || letzte >= 0 && Math.abs(y - letzte) > 1)
            {
                return -1;
            }
            erste = erste < 0 ? y : erste;
            letzte = y;
        }
        return erste;
    }

    // ---------------------------------------------------------------- Suche

    /** Die naechste unfertige Stadt, auch wenn dort noch niemand war. */
    public static BlockPos naechste(final ServerLevel end, final BlockPos von)
    {
        final Holder<Structure> bau = end.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolder(SCHLUESSEL).orElse(null);
        if (bau == null)
        {
            return null;
        }
        final var fund = end.getChunkSource().getGenerator().findNearestMapStructure(end, HolderSet.direct(bau), von, SUCHWEITE, false);
        return fund == null ? null : fund.getFirst();
    }

    /** Liegt diese Stelle in einer unfertigen Stadt? Dort spawnt nichts. */
    public static boolean darin(final ServerLevel level, final BlockPos pos)
    {
        return level.structureManager().getStructureWithPieceAt(pos, h -> h.is(SCHLUESSEL)).isValid();
    }

    // ---------------------------------------------------------------- Teil

    public static class Teil extends TemplateStructurePiece
    {
        public Teil(final StructureTemplateManager vorlagen, final BlockPos ort, final Rotation r)
        {
            super(TEIL.get(), 0, vorlagen, VORLAGE, VORLAGE.toString(), Suendenbruch.einstellungen(r), ort);
        }

        public Teil(final StructurePieceSerializationContext ctx, final CompoundTag tag)
        {
            super(TEIL.get(), tag, ctx.structureTemplateManager(), id -> Suendenbruch.einstellungen(Rotation.valueOf(tag.getString("Drehung"))));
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
