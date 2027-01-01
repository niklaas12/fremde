package fantasyserver.fremde.test;

import fantasyserver.fremde.Config;
import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.spawn.Endboden;
import fantasyserver.fremde.spawn.Spawner;
import fantasyserver.fremde.unruhe.Stufe;
import fantasyserver.fremde.unruhe.Unruhe;
import fantasyserver.fremde.unruhe.UnruheDaten;
import fantasyserver.fremde.welt.Ringe;
import fantasyserver.fremde.welt.Welt;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.wesen.WesenRegister;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Welle 10c: Ringe, Ortssuche und Obergrenzen im End (docs/fremde/19-welle10c-end.md). */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public final class EndWeltTests
{
    private static final String TEMPLATE = "leer";
    private static final String BATCH = "end_welt";

    private EndWeltTests()
    {
    }

    private static ServerLevel end(final GameTestHelper h)
    {
        return h.getLevel().getServer().getLevel(Level.END);
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void ringeUmDieDracheninsel(final GameTestHelper h)
    {
        final ServerLevel e = end(h);
        final int[] abstand = {500, 2000, 5500, 8000, 12000};
        for (int r = 0; r < 5; r++)
        {
            h.assertTrue(Ringe.ring(Ringe.ringWert(e, new BlockPos(0, 60, -abstand[r]))) == r, "End, " + abstand[r] + " Bloecke von der Mitte: Ring " + r);
            h.assertTrue(Language.getInstance().has(Welt.END.ringText(r)) && Language.getInstance().has(Welt.END.ringText(r) + ".zeile"), "Text zu Ring " + r);
        }
        h.assertTrue(Welt.von(e) == Welt.END && Welt.END.ringName(1).equals("Splitterland"), "eigene Welt, eigene Namen");
        h.assertTrue(UnruheDaten.get(e) != UnruheDaten.get(h.getLevel().getServer()) && Unruhe.tat(e, new BlockPos(300, 60, 0), 10) == 0, "eigene Unruhe, auf der Dracheninsel keine");
        h.succeed();
    }

    /** Auf Inseln nur natuerlicher Endstein, dazwischen die Leere. Ein eigenes Haus bleibt leer. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 400)
    public static void inselnUndLeere(final GameTestHelper h)
    {
        final ServerLevel e = end(h);
        // Zwischen der Hauptinsel und den aeusseren Inseln ist immer Leere
        final BlockPos p = new BlockPos(600, 60, 0);
        final ChunkPos c = new ChunkPos(p);
        e.getChunkSource().addRegionTicket(TicketType.FORCED, c, 1, c);
        e.getChunk(p);
        for (final BlockPos q : BlockPos.betweenClosed(p.offset(-2, -1, -2), p.offset(2, 3, 2)))
        {
            e.setBlock(q, Blocks.AIR.defaultBlockState(), 2);
        }
        final RandomSource zufall = RandomSource.create(7);
        int n = 0;
        for (int i = 0; i < 1000; i++)
        {
            final Spawner.Ort o = Endboden.ort(e, p.getX(), p.getZ(), 62, zufall).orElse(null);
            n += o == null ? 0 : 1;
            h.assertTrue(o == null || o.lage() == Spawner.Lage.LEERE && o.pos().getY() >= 48 && o.pos().getY() <= 68, "ueber der Leere nahe der Hoehe des Spielers: " + o);
            final Spawner.Ort tief = Endboden.ort(e, p.getX(), p.getZ(), -40, zufall).orElse(null);
            h.assertTrue(tief == null || tief.pos().getY() >= 30, "nie dicht am Ende der Welt: " + tief);
        }
        h.assertTrue(Math.abs(n / 1000.0 - Endboden.LEERE_ANTEIL) < 0.06, "nur ein Teil der Leere zaehlt: " + n);
        for (final Block b : new Block[] {Blocks.END_STONE, Blocks.END_STONE_BRICKS, Blocks.PURPUR_BLOCK, Blocks.OBSIDIAN, Blocks.STONE_SLAB})
        {
            e.setBlock(p, b.defaultBlockState(), 2);
            final var o = Endboden.ort(e, p.getX(), p.getZ(), 62, RandomSource.create(3));
            h.assertTrue(b == Blocks.END_STONE ? o.isPresent() && o.get().lage() == Spawner.Lage.ENDBODEN && o.get().pos().equals(p.above()) : o.isEmpty(), b + ": " + o);
        }
        e.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
        e.getChunkSource().removeRegionTicket(TicketType.FORCED, c, 1, c);
        h.succeed();
    }

    /** Auf der Dracheninsel nichts, draussen nur Arten des Ends, in der Leere nur Treiber. */
    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void artenDesEnds(final GameTestHelper h)
    {
        final ServerLevel e = end(h);
        final java.util.Set<String> gesehen = new java.util.TreeSet<>();
        for (int ring = 0; ring < 5; ring++)
        {
            for (final var biom : List.of(Biomes.THE_END, Biomes.END_MIDLANDS, Biomes.END_HIGHLANDS, Biomes.END_BARRENS, Biomes.SMALL_END_ISLANDS))
            {
                for (final Spawner.Lage lage : new Spawner.Lage[] {Spawner.Lage.ENDBODEN, Spawner.Lage.LEERE})
                {
                    for (int i = 0; i < 40; i++)
                    {
                        final WesenDefinition d = Spawner.auswahl(e, new Spawner.Umstaende(ring, Stufe.ERWACHT, 0, null, SpawnerTests.biom(h, biom), lage, 0, false), 0, 0);
                        h.assertTrue(d == null || d.welt() == Welt.END && ring > 0 && biom != Biomes.THE_END, "End: " + (d == null ? "" : d.id()) + " in Ring " + ring);
                        h.assertTrue(d == null || (lage == Spawner.Lage.LEERE) == List.of("leerenqualle", "leerenrochen", "abgrundwal").contains(d.id().getPath()), "am richtigen Ort: " + (d == null ? "" : d.id() + " " + lage));
                        if (d != null)
                        {
                            gesehen.add(ring + d.id().getPath());
                        }
                    }
                }
            }
        }
        h.assertTrue(gesehen.containsAll(List.of("1blinkhase", "1chorusbock", "1leerenqualle", "2steinsetzer", "2versatzwolf", "3leerenrochen", "3schalenwanderer", "3halbgesicht", "4vergessener", "4abgrundwal"))
                && !gesehen.contains("1versatzwolf") && !gesehen.contains("2halbgesicht") && !gesehen.contains("3vergessener"), "Arten nach Ring: " + gesehen);
        h.assertTrue(Spawner.obergrenze(Welt.END, 0, false) == Config.END_CAP_SPIELER.get() && Spawner.obergrenzeGesamt(Welt.END) == Config.END_CAP_GLOBAL.get(), "eigene Obergrenzen");
        for (final var id : List.of("blinkhase", "chorusbock", "leerenqualle", "steinsetzer", "versatzwolf", "leerenrochen", "schalenwanderer", "halbgesicht", "vergessener", "abgrundwal"))
        {
            final WesenDefinition d = WesenRegister.get(Fremde.id(id));
            h.assertTrue(d != null && d.welt() == Welt.END && d.pruefe().isEmpty(), id + ": " + (d == null ? "fehlt" : d.pruefe()));
        }
        h.succeed();
    }
}
