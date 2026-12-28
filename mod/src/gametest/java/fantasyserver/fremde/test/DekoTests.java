package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.zauberdeko.Deko;
import fantasyserver.fremde.zauberdeko.DekoBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.kreativer;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.setze;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.weg;

/** Deko aus src/zauberdeko (0.5.0): Rezepte, Beute, Halt, Lampen, Wolkenkissen. */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DekoTests
{
    private static final String TEMPLATE = "leer";

    private DekoTests()
    {
    }

    private static Block block(final String name)
    {
        return BuiltInRegistries.BLOCK.get(Fremde.id(name));
    }

    @GameTest(template = TEMPLATE, batch = "deko")
    public static void dekoVollstaendig(final GameTestHelper h)
    {
        final ServerLevel l = h.getLevel();
        final Set<Item> herstellbar = new HashSet<>();
        l.getRecipeManager().getRecipes().forEach(r -> herstellbar.add(r.value().getResultItem(l.registryAccess()).getItem()));
        final TreeSet<String> fehler = new TreeSet<>();
        h.assertTrue(Deko.REIHE.size() == 30, "30 Bloecke, sind " + Deko.REIHE.size());
        for (final var g : Deko.REIHE)
        {
            final BlockState s = ((BlockItem) g.get()).getBlock().defaultBlockState();
            final String name = g.getId().getPath();
            if (!herstellbar.contains(g.get()))
            {
                fehler.add(name + " ohne Rezept");
            }
            final List<ItemStack> beute = Block.getDrops(s, l, h.absolutePos(BlockPos.ZERO), null);
            if (beute.size() != 1 || !beute.getFirst().is(g.get()))
            {
                fehler.add(name + " laesst " + beute + " fallen");
            }
            if (!s.is(BlockTags.MINEABLE_WITH_PICKAXE) && !s.is(BlockTags.MINEABLE_WITH_AXE))
            {
                fehler.add(name + " ohne Werkzeug");
            }
        }
        // Die Tags aus src/main muessen neben den ergaenzten stehen bleiben
        h.assertTrue(block("drachenaltar").defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE), "alte Tags erhalten");
        h.assertTrue(fehler.isEmpty(), fehler.toString());
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "deko", timeoutTicks = 300)
    public static void haltUndLampe(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 60, Blocks.STONE, 4, 4, false);
        sobaldGeladen(h, p, 6, () -> {
            final ServerLevel l = h.getLevel();
            final BlockPos decke = p.above(2).west(2);
            l.setBlock(decke.above(), Blocks.STONE.defaultBlockState(), 3);
            l.setBlock(decke, block("geweihleuchter").defaultBlockState(), 3);
            l.setBlock(p.east(2), block("baerenteppich").defaultBlockState(), 3);
            h.assertTrue(l.getBlockState(decke).getLightEmission(l, decke) == 15, "Leuchter leuchtet");
            final ServerPlayer s = kreativer(h);
            l.getBlockState(decke).useWithoutItem(l, s, new BlockHitResult(Vec3.atCenterOf(decke), Direction.NORTH, decke, false));
            h.assertTrue(!l.getBlockState(decke).getValue(DekoBlock.AN) && l.getBlockState(decke).getLightEmission(l, decke) == 0, "ausgeschaltet");
            l.setBlock(decke.above(), Blocks.AIR.defaultBlockState(), 3);
            h.assertTrue(l.getBlockState(decke).isAir(), "ohne Decke faellt der Leuchter");
            l.setBlock(p.east(2).below(), Blocks.AIR.defaultBlockState(), 3);
            h.assertTrue(l.getBlockState(p.east(2)).isAir(), "ohne Boden faellt der Teppich");
            weg(h, s);
            abbauen(h, p, 4, 4);
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, batch = "deko", timeoutTicks = 400)
    public static void wolkenkissenFaengtAuf(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 90, Blocks.STONE, 3, 16, false);
        sobaldGeladen(h, p, 5, () -> {
            h.getLevel().setBlock(p, block("wolkenkissen").defaultBlockState(), 3);
            final Pig weich = setze(h, EntityType.PIG, p.above(12));
            final Pig hart = setze(h, EntityType.PIG, p.west(2).above(12));
            weich.goalSelector.removeAllGoals(g -> true);
            hart.goalSelector.removeAllGoals(g -> true);
            h.startSequence()
                    .thenWaitUntil(() -> h.assertTrue(hart.getHealth() < hart.getMaxHealth() && weich.getY() < p.getY() + 2, "faellt noch"))
                    .thenIdle(40)
                    .thenExecute(() -> {
                        h.assertTrue(weich.getHealth() == weich.getMaxHealth(), "auf dem Kissen verletzt");
                        abbauen(h, p, 3, 16);
                    })
                    .thenSucceed();
        });
    }
}
