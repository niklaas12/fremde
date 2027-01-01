package fantasyserver.fremde.ausruestung;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.StandingAndWallBlockItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;
import org.joml.Vector3f;

/**
 * Letzter Bauplan, vom Letzten Erbauer: merkt sich ein kleines Bauwerk und baut es noch einmal.
 * <ol>
 *     <li>Zwei Ecken anklicken, hoechstens {@link #SEITE} Bloecke je Seite.</li>
 *     <li>Irgendwo hinklicken: Es entsteht dort, so gedreht, wie man steht, aus den Bloecken im eigenen Inventar.</li>
 *     <li>Geduckt in die Luft klicken: Der Plan ist wieder leer.</li>
 * </ol>
 * Es gilt, was von Hand auch gilt: Jeder Block kostet sein Gegenstueck, kommt nur an freie Stellen, und jeder wird einzeln angemeldet
 * ({@link EventHooks#onBlockPlace}), Schutzgebiete entscheiden also mit. Behaelter und alles, was etwas in sich traegt, nimmt der Plan nicht auf.
 */
public class LetzterBauplan extends Item
{
    public static final int SEITE = 9;
    public static final int PAUSE = 20;
    private static final String ECKE = "Ecke";
    private static final String BLOECKE = "Bloecke";
    private static final String BLICK = "Blick";
    private static final DustParticleOptions LILA = new DustParticleOptions(new Vector3f(0.85f, 0.5f, 1f), 1f);
    /** Was ein Block ueber seine Lage sagt, bleibt erhalten. Alles andere (Kerzen, Wasser, Reife, Ladung) faengt von vorn an. */
    private static final List<Property<?>> LAGE = List.of(BlockStateProperties.FACING, BlockStateProperties.HORIZONTAL_FACING, BlockStateProperties.AXIS, BlockStateProperties.HORIZONTAL_AXIS,
            BlockStateProperties.HALF, BlockStateProperties.STAIRS_SHAPE, BlockStateProperties.SLAB_TYPE, BlockStateProperties.ROTATION_16, BlockStateProperties.ATTACH_FACE, BlockStateProperties.OPEN,
            BlockStateProperties.HANGING, BlockStateProperties.NORTH, BlockStateProperties.EAST, BlockStateProperties.SOUTH, BlockStateProperties.WEST, BlockStateProperties.UP, BlockStateProperties.DOWN,
            BlockStateProperties.NORTH_WALL, BlockStateProperties.EAST_WALL, BlockStateProperties.SOUTH_WALL, BlockStateProperties.WEST_WALL);

    /** Ein Block des Plans, gemessen von der Ecke, an der er angelegt wird. */
    public record Teil(BlockPos ort, BlockState zustand)
    {
    }

    public LetzterBauplan(final Properties eigenschaften)
    {
        super(eigenschaften);
    }

    private static CompoundTag daten(final ItemStack stack)
    {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    }

    public static boolean beschrieben(final ItemStack stack)
    {
        return daten(stack).contains(BLOECKE);
    }

    @Override
    public boolean isFoil(final ItemStack stack)
    {
        return beschrieben(stack);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(final Level level, final Player p, final InteractionHand hand)
    {
        final ItemStack stack = p.getItemInHand(hand);
        if (!p.isSecondaryUseActive() || daten(stack).isEmpty())
        {
            return InteractionResultHolder.pass(stack);
        }
        if (!level.isClientSide())
        {
            stack.remove(DataComponents.CUSTOM_DATA);
            sage(p, "leer");
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public InteractionResult useOn(final UseOnContext ctx)
    {
        final Player p = ctx.getPlayer();
        if (p == null)
        {
            return InteractionResult.PASS;
        }
        if (ctx.getLevel() instanceof ServerLevel sl)
        {
            final ItemStack stack = ctx.getItemInHand();
            final CompoundTag tag = daten(stack);
            if (tag.contains(BLOECKE))
            {
                final BlockPos an = sl.getBlockState(ctx.getClickedPos()).canBeReplaced() ? ctx.getClickedPos() : ctx.getClickedPos().relative(ctx.getClickedFace());
                baue(sl, p, stack, an);
                p.getCooldowns().addCooldown(this, PAUSE);
            }
            else
            {
                ecke(sl, p, stack, tag, ctx.getClickedPos());
            }
        }
        return InteractionResult.sidedSuccess(ctx.getLevel().isClientSide());
    }

    private static void sage(final Player p, final String was, final Object... mehr)
    {
        p.displayClientMessage(Component.translatable("item.fremde.letzter_bauplan." + was, mehr), true);
    }

    // ---------------------------------------------------------------- Aufnehmen

    private static void ecke(final ServerLevel sl, final Player p, final ItemStack stack, final CompoundTag tag, final BlockPos pos)
    {
        final BlockPos erste = NbtUtils.readBlockPos(tag, ECKE).orElse(null);
        final String hier = sl.dimension().location().toString();
        if (erste == null || !tag.getString("Welt").equals(hier))
        {
            final CompoundTag neu = new CompoundTag();
            neu.put(ECKE, NbtUtils.writeBlockPos(pos));
            neu.putString("Welt", hier);
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(neu));
            zeige(sl, pos, pos);
            sage(p, "ecke");
            return;
        }
        if (Math.abs(erste.getX() - pos.getX()) >= SEITE || Math.abs(erste.getY() - pos.getY()) >= SEITE || Math.abs(erste.getZ() - pos.getZ()) >= SEITE)
        {
            sage(p, "zu_gross", SEITE);
            return;
        }
        final Direction blick = p.getDirection();
        final List<Teil> teile = lies(sl, erste, pos, blick);
        if (teile.isEmpty())
        {
            stack.remove(DataComponents.CUSTOM_DATA);
            sage(p, "nichts");
            return;
        }
        final CompoundTag neu = new CompoundTag();
        final ListTag liste = new ListTag();
        for (final Teil t : teile)
        {
            final CompoundTag c = new CompoundTag();
            c.put("Ort", NbtUtils.writeBlockPos(t.ort()));
            c.put("Block", NbtUtils.writeBlockState(t.zustand()));
            liste.add(c);
        }
        neu.put(BLOECKE, liste);
        neu.putInt(BLICK, blick.get2DDataValue());
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(neu));
        zeige(sl, erste, pos);
        sl.playSound(null, p.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1f, 0.8f);
        sage(p, "gemerkt", teile.size());
    }

    /** Angelegt wird der Plan an der unteren Ecke, die dem Zeichner am naechsten und links von ihm liegt: Beim Bauen waechst er von einem weg. */
    public static List<Teil> lies(final ServerLevel sl, final BlockPos a, final BlockPos b, final Direction blick)
    {
        final Direction rechts = blick.getClockWise();
        final BlockPos min = BlockPos.min(a, b);
        final BlockPos max = BlockPos.max(a, b);
        final int x = blick.getStepX() + rechts.getStepX() > 0 ? min.getX() : max.getX();
        final int z = blick.getStepZ() + rechts.getStepZ() > 0 ? min.getZ() : max.getZ();
        final BlockPos ecke = new BlockPos(x, min.getY(), z);
        final List<Teil> teile = new ArrayList<>();
        for (final BlockPos p : BlockPos.betweenClosed(min, max))
        {
            final BlockState roh = sl.getBlockState(p);
            if (taugt(sl, p, roh))
            {
                teile.add(new Teil(p.subtract(ecke), nurLage(roh)));
            }
        }
        teile.sort(Comparator.comparingInt(t -> t.ort().getY()));
        return teile;
    }

    /**
     * Nur Bloecke, die es als Gegenstand gibt, die nichts enthalten und die man ueberhaupt abbauen kann. Der Gegenstand muss genau diesen Block
     * meinen: Ein Kessel voll Lava kostete sonst nur einen leeren Kessel. Leuchtflechten zaehlen je Seite, deshalb bleiben sie draussen.
     */
    private static boolean taugt(final ServerLevel sl, final BlockPos p, final BlockState z)
    {
        return !z.isAir() && !(z.getBlock() instanceof EntityBlock) && !(z.getBlock() instanceof MultifaceBlock) && z.getDestroySpeed(sl, p) >= 0 && z.getBlock().asItem() instanceof BlockItem b
                && (b.getBlock() == z.getBlock() || b instanceof StandingAndWallBlockItem) && !z.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)
                && !z.hasProperty(BlockStateProperties.BED_PART);
    }

    private static BlockState nurLage(final BlockState roh)
    {
        BlockState z = roh.getBlock().defaultBlockState();
        for (final Property<?> e : LAGE)
        {
            z = uebernimm(z, roh, e);
        }
        // Von Hand gesetztes Laub verwelkt nicht
        return z.hasProperty(BlockStateProperties.PERSISTENT) ? z.setValue(BlockStateProperties.PERSISTENT, true) : z;
    }

    private static <T extends Comparable<T>> BlockState uebernimm(final BlockState z, final BlockState von, final Property<T> e)
    {
        return von.hasProperty(e) ? z.setValue(e, von.getValue(e)) : z;
    }

    private static void zeige(final ServerLevel sl, final BlockPos a, final BlockPos b)
    {
        final BlockPos min = BlockPos.min(a, b);
        final BlockPos max = BlockPos.max(a, b).offset(1, 1, 1);
        for (int i = 0; i <= 8; i++)
        {
            final double x = min.getX() + (max.getX() - min.getX()) * i / 8.0;
            final double y = min.getY() + (max.getY() - min.getY()) * i / 8.0;
            final double z = min.getZ() + (max.getZ() - min.getZ()) * i / 8.0;
            for (int k = 0; k < 4; k++)
            {
                final double u = (k & 1) == 0 ? 0 : 1;
                final double v = (k & 2) == 0 ? 0 : 1;
                sl.sendParticles(LILA, x, min.getY() + (max.getY() - min.getY()) * u, min.getZ() + (max.getZ() - min.getZ()) * v, 1, 0, 0, 0, 0);
                sl.sendParticles(LILA, min.getX() + (max.getX() - min.getX()) * u, y, min.getZ() + (max.getZ() - min.getZ()) * v, 1, 0, 0, 0, 0);
                sl.sendParticles(LILA, min.getX() + (max.getX() - min.getX()) * u, min.getY() + (max.getY() - min.getY()) * v, z, 1, 0, 0, 0, 0);
            }
        }
    }

    // ---------------------------------------------------------------- Bauen

    /** @return wie viele Bloecke gesetzt wurden */
    public static int baue(final ServerLevel sl, final Player p, final ItemStack plan, final BlockPos an)
    {
        final CompoundTag tag = daten(plan);
        final Rotation dreh = drehung(Direction.from2DDataValue(tag.getInt(BLICK)), p.getDirection());
        final Map<String, Integer> fehlt = new TreeMap<>();
        int gesetzt = 0;
        int imWeg = 0;
        // Was sich an anderen festhaelt (Fackeln, Laternen), kommt zuletzt, und notfalls noch einmal
        final List<Tag> offen = new ArrayList<>(tag.getList(BLOECKE, Tag.TAG_COMPOUND));
        final List<Tag> spaeter = new ArrayList<>();
        for (int i = 0; i < offen.size(); i++)
        {
            final CompoundTag c = (CompoundTag) offen.get(i);
            final BlockPos pos = an.offset(NbtUtils.readBlockPos(c, "Ort").orElse(BlockPos.ZERO).rotate(dreh));
            final BlockState z = NbtUtils.readBlockState(sl.holderLookup(Registries.BLOCK), c.getCompound("Block")).rotate(sl, pos, dreh);
            if (z.isAir())
            {
                continue;
            }
            if (sl.getBlockState(pos).equals(z))
            {
                // Steht schon: So laesst sich ein angefangener Bau mit Nachschub fertigstellen
                continue;
            }
            if (!z.canSurvive(sl, pos) && !spaeter.contains(c))
            {
                spaeter.add(c);
                offen.add(c);
                continue;
            }
            if (!darf(sl, p, plan, pos, z))
            {
                imWeg++;
                continue;
            }
            final Item was = z.getBlock().asItem();
            final int kostet = z.hasProperty(BlockStateProperties.SLAB_TYPE) && z.getValue(BlockStateProperties.SLAB_TYPE) == SlabType.DOUBLE ? 2 : 1;
            if (!p.hasInfiniteMaterials() && p.getInventory().countItem(was) < kostet)
            {
                fehlt.merge(was.getDescriptionId(), kostet, Integer::sum);
                continue;
            }
            if (setze(sl, p, pos, z))
            {
                if (!p.hasInfiniteMaterials())
                {
                    p.getInventory().clearOrCountMatchingItems(s -> s.is(was), kostet, p.inventoryMenu.getCraftSlots());
                }
                gesetzt++;
            }
            else
            {
                imWeg++;
            }
        }
        p.inventoryMenu.broadcastChanges();
        if (gesetzt > 0)
        {
            sl.playSound(null, an, SoundEvents.STONE_PLACE, SoundSource.PLAYERS, 1f, 0.8f);
        }
        if (!fehlt.isEmpty())
        {
            final Map.Entry<String, Integer> meist = fehlt.entrySet().stream().max(Map.Entry.comparingByValue()).orElseThrow();
            sage(p, "fehlt", fehlt.values().stream().mapToInt(Integer::intValue).sum(), meist.getValue(), Component.translatable(meist.getKey()));
        }
        else
        {
            sage(p, imWeg > 0 ? "im_weg" : gesetzt > 0 ? "gebaut" : "steht", imWeg > 0 ? imWeg : gesetzt);
        }
        return gesetzt;
    }

    private static Rotation drehung(final Direction von, final Direction nach)
    {
        return switch (Math.floorMod(nach.get2DDataValue() - von.get2DDataValue(), 4))
        {
            case 1 -> Rotation.CLOCKWISE_90;
            case 2 -> Rotation.CLOCKWISE_180;
            case 3 -> Rotation.COUNTERCLOCKWISE_90;
            default -> Rotation.NONE;
        };
    }

    private static boolean darf(final ServerLevel sl, final Player p, final ItemStack plan, final BlockPos pos, final BlockState z)
    {
        return sl.isInWorldBounds(pos) && sl.isLoaded(pos) && sl.mayInteract(p, pos) && p.mayUseItemAt(pos, Direction.UP, plan) && sl.getBlockState(pos).canBeReplaced()
                && sl.getFluidState(pos).isEmpty() && z.canSurvive(sl, pos) && sl.isUnobstructed(z, pos, CollisionContext.of(p));
    }

    private static boolean setze(final ServerLevel sl, final Player p, final BlockPos pos, final BlockState z)
    {
        final BlockSnapshot vorher = BlockSnapshot.create(sl.dimension(), sl, pos);
        sl.setBlock(pos, Block.updateFromNeighbourShapes(z, sl, pos), Block.UPDATE_ALL);
        if (EventHooks.onBlockPlace(p, vorher, Direction.UP))
        {
            vorher.restore(Block.UPDATE_ALL);
            return false;
        }
        return true;
    }

    /** Die Zutaten, das Haeufigste zuerst. */
    @Override
    public void appendHoverText(final ItemStack stack, final TooltipContext ctx, final List<Component> zeilen, final TooltipFlag art)
    {
        super.appendHoverText(stack, ctx, zeilen, art);
        final CompoundTag tag = daten(stack);
        if (!tag.contains(BLOECKE))
        {
            return;
        }
        final Map<Item, Integer> zutaten = new java.util.HashMap<>();
        for (final Tag t : tag.getList(BLOECKE, Tag.TAG_COMPOUND))
        {
            final BlockState z = NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), ((CompoundTag) t).getCompound("Block"));
            zutaten.merge(z.getBlock().asItem(), z.hasProperty(BlockStateProperties.SLAB_TYPE) && z.getValue(BlockStateProperties.SLAB_TYPE) == SlabType.DOUBLE ? 2 : 1, Integer::sum);
        }
        zutaten.entrySet().stream().sorted(Map.Entry.<Item, Integer>comparingByValue().reversed()).limit(6)
                .forEach(e -> zeilen.add(Component.literal(e.getValue() + " x ").append(e.getKey().getDescription()).withStyle(ChatFormatting.GRAY)));
        if (zutaten.size() > 6)
        {
            zeilen.add(Component.translatable("item.fremde.letzter_bauplan.mehr", zutaten.size() - 6).withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
