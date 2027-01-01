package fantasyserver.fremde.test;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import fantasyserver.fremde.Config;
import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.spawn.Netherboden;
import fantasyserver.fremde.spawn.Spawner;
import fantasyserver.fremde.unruhe.Stufe;
import fantasyserver.fremde.unruhe.Unruhe;
import fantasyserver.fremde.unruhe.UnruheDaten;
import fantasyserver.fremde.welt.FremdeDaten;
import fantasyserver.fremde.welt.Ringe;
import fantasyserver.fremde.welt.Ringwechsel;
import fantasyserver.fremde.welt.Welt;
import fantasyserver.fremde.wesen.Front;
import fantasyserver.fremde.wesen.FrontStand;
import fantasyserver.fremde.wesen.Vorkommen;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.wesen.WesenRegister;
import fantasyserver.fremde.zivil.ZivilRegister;
import fantasyserver.fremde.zivil.Zivilisation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Optional;

/** Welle 10a: Ringe, Unruhe, Zivilisation und Ortssuche im Nether (docs/fremde/15-welle10a-nether.md). */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NetherWeltTests
{
    private static final String TEMPLATE = "leer";
    private static final String BATCH = "nether_welt";

    private NetherWeltTests()
    {
    }

    static ServerLevel nether(final GameTestHelper h)
    {
        return h.getLevel().getServer().getLevel(Level.NETHER);
    }

    /** Stelle im Nether, so weit von der Mitte nach Osten. */
    static BlockPos imNether(final GameTestHelper h, final int abstand, final int y)
    {
        final BlockPos spawn = h.getLevel().getSharedSpawnPos();
        return new BlockPos(spawn.getX() / 8 + abstand, y, spawn.getZ() / 8);
    }

    static WesenDefinition art(final GameTestHelper h, final String json)
    {
        return new WesenDefinition(Fremde.id("test"), Fremde.id("test"), WesenDefinition.Daten.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json)).getOrThrow());
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void ringeUmDenPunktUnterDemSpawn(final GameTestHelper h)
    {
        final ServerLevel n = nether(h);
        final int[] abstand = {100, 700, 1700, 2700, 3700};
        for (int r = 0; r < 5; r++)
        {
            h.assertTrue(Ringe.ring(Ringe.ringWert(n, imNether(h, abstand[r], 64))) == r, "Nether, " + abstand[r] + " Bloecke: Ring " + r);
            h.assertTrue(Language.getInstance().has(Welt.NETHER.ringText(r)) && Language.getInstance().has(Welt.NETHER.ringText(r) + ".zeile"), "Text zu Ring " + r);
        }
        h.assertTrue(Welt.NETHER.ringName(1).equals("Vorh\u00f6lle") && Ringe.name(1).equals("Grenzland"), "eigene Namen");
        final BlockPos p = h.getLevel().getSharedSpawnPos().east(1700);
        h.assertTrue(Ringe.ring(Ringe.ringWert(h.getLevel(), p)) == 0, "in der Oberwelt sind 1700 Bloecke noch Heimatland");
        h.assertTrue(Welt.von(h.getLevel().getServer().getLevel(Level.END)) == null, "im End gibt es noch nichts");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void frontStehtImHeimatring(final GameTestHelper h)
    {
        final WesenDefinition d = art(h, "{\"typ\":\"rudel\",\"verhalten\":\"passiv\",\"welt\":\"nether\",\"herkunft\":\"fremde:moosbock\",\"heimatring\":2,\"wanderzeit\":0,"
                + "\"biome\":{\"basis\":[\"minecraft:nether_wastes\"]}}");
        h.assertTrue(d.pruefe().isEmpty(), "gueltig: " + d.pruefe());
        h.assertTrue(d.welt() == Welt.NETHER && d.daten().herkunft().equals(Optional.of(Fremde.id("moosbock"))), "Welt und Herkunft gelesen");
        h.assertTrue(Front.grundfront(d, new FrontStand(0, 0), 5000) == 2 && Front.einwanderung(d, new FrontStand(0, 0), 5000) == 1, "wandert nie");
        final var wueste = SpawnerTests.biom(h, Biomes.NETHER_WASTES);
        final double[] soll = {0, 0, 1, 0.7, 0.49};
        for (int r = 0; r < 5; r++)
        {
            // Jahreszeit, Kataklysmus und Zivilisation duerfen nichts verschieben
            final double ist = Vorkommen.berechne(d, 2, 1, "winter", "aschesommer", wueste, r, 1.5, 0.3, 0.03).anteil();
            h.assertTrue(Math.abs(ist - soll[r]) < 1e-9, "Ring " + r + ": " + soll[r] + ", ist " + ist);
        }
        h.assertTrue(Vorkommen.berechne(d, 2, 1, null, null, SpawnerTests.biom(h, Biomes.WARPED_FOREST), 2, 0, 0.3, 0.03).anteil() == 0, "nur im eigenen Biom");
        h.assertTrue(!art(h, "{\"typ\":\"rudel\",\"verhalten\":\"passiv\",\"welt\":\"nether\",\"heimatring\":0,\"wanderzeit\":5,\"biome\":{\"basis\":[\"minecraft:nether_wastes\"]}}")
                .pruefe().isEmpty(), "Ring 0 und Wandern sind im Nether Fehler");
        h.assertTrue(WesenRegister.get(Fremde.id("moosbock")).welt() == Welt.OBERWELT, "ohne Angabe gilt die Oberwelt");
        h.succeed();
    }

    /** Spielstaende bis 0.10.0 kennen nur die Oberwelt. Ihre Datei und ihr Aufbau bleiben gleich. */
    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void unruheJeWelt(final GameTestHelper h)
    {
        final CompoundTag alt = new CompoundTag();
        final ListTag liste = new ListTag();
        final CompoundTag e = new CompoundTag();
        e.putInt("x", 3);
        e.putInt("z", -2);
        e.putDouble("wert", 42.5);
        e.putLong("stand", 100);
        e.putLong("anwesend", 100);
        liste.add(e);
        alt.put("regionen", liste);
        h.assertTrue(UnruheDaten.laden(alt, h.getLevel().registryAccess()).eintrag(UnruheDaten.region(3, -2)).wert() == 42.5, "alter Spielstand lesbar");

        final var server = h.getLevel().getServer();
        final ServerLevel n = nether(h);
        final long jetzt = FremdeDaten.get(server).aktiveTicks();
        final BlockPos p = imNether(h, 3700, 64);
        final long region = Unruhe.region(p);
        h.assertTrue(UnruheDaten.get(server) == UnruheDaten.get(server.overworld()) && UnruheDaten.get(n) != UnruheDaten.get(server), "getrennte Daten");
        final double oben = Unruhe.wert(server, p);
        UnruheDaten.get(n).setze(region, 0, jetzt);
        final double punkte = Unruhe.tat(n, p, 10);
        h.assertTrue(punkte > 0 && Math.abs(Unruhe.wert(n, p) - punkte) < 0.01, "Taten im Nether zaehlen dort: " + Unruhe.wert(n, p));
        h.assertTrue(Math.abs(Unruhe.wert(server, p) - oben) < 1e-6, "aber nicht in der Oberwelt");
        h.assertTrue(Unruhe.tat(n, imNether(h, 100, 64), 10) == 0, "auf der Schwelle nie");
        for (int dx = -2; dx <= 2; dx++)
        {
            for (int dz = -2; dz <= 2; dz++)
            {
                UnruheDaten.get(n).setze(UnruheDaten.region(UnruheDaten.regionX(region) + dx, UnruheDaten.regionZ(region) + dz), 0, jetzt);
            }
        }
        h.succeed();
    }

    /** Die Beispiele aus dem Plan. Portal und Schienen nur dort. */
    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void bewohntImNether(final GameTestHelper h)
    {
        final List<ZivilRegister.Gruppe> g = ZivilRegister.gruppen(Welt.NETHER);
        final double voll = Config.NETHER_ZIVIL_PUNKTE_VOLL.get();
        nah(h, grad(g, voll, "nether_portal", 1, "licht", 9), 0.347, "Portal mit 9 Lampen");
        nah(h, grad(g, voll, "nether_schienen", 128, "licht", 32), 0.453, "Gleis mit 32 Lampen");
        nah(h, grad(g, voll, "licht", 100, "licht", 100), 0.2, "100 Fackeln");
        h.assertTrue(ZivilRegister.gruppen().stream().noneMatch(x -> x.id().getPath().startsWith("nether_")), "in der Oberwelt zaehlen Portal und Schienen nicht");
        h.succeed();
    }

    /** Laternen und Truhen einer Festung machen sie nicht bewohnt, ein Lager daneben und ein Portal darin zaehlen. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 400)
    public static void festungenSindNichtBewohnt(final GameTestHelper h)
    {
        final ServerLevel n = nether(h);
        final var bau = n.registryAccess().registryOrThrow(Registries.STRUCTURE).getOrThrow(BuiltinStructures.FORTRESS);
        final var gen = n.getChunkSource().getGenerator();
        final ChunkPos c = new ChunkPos(900, 900);
        final var start = bau.generate(n.registryAccess(), gen, gen.getBiomeSource(), n.getChunkSource().randomState(), n.getStructureManager(), 5, c, 0, n, b -> true);
        h.assertTrue(start.isValid(), "Festung geplant");
        // Nur der Plan, kein Bau: Es geht darum, was innerhalb und ausserhalb der Teile steht
        final BlockPos innen = start.getPieces().get(0).getBoundingBox().getCenter();
        final var chunk = n.getChunkAt(innen);
        n.getChunk(c.x, c.z).setStartForStructure(bau, start);
        chunk.addReferenceForStructure(bau, c.toLong());
        final List<ZivilRegister.Gruppe> g = ZivilRegister.gruppen(Welt.NETHER);
        // Die Testwelt bleibt von Lauf zu Lauf erhalten
        n.setBlock(innen.atY(120), Blocks.AIR.defaultBlockState(), 2);
        final int vorher = java.util.Arrays.stream(Zivilisation.zaehle(chunk, g)).sum();
        n.setBlock(innen, Blocks.LANTERN.defaultBlockState(), 2);
        h.assertTrue(java.util.Arrays.stream(Zivilisation.zaehle(chunk, g)).sum() == vorher, "Laterne in der Festung zaehlt nicht");
        n.setBlock(innen, Blocks.RAIL.defaultBlockState(), 2 | 16);
        h.assertTrue(java.util.Arrays.stream(Zivilisation.zaehle(chunk, g)).sum() == vorher + 1, "Schienen zaehlen auch dort");
        n.setBlock(innen, Blocks.AIR.defaultBlockState(), 2);
        n.setBlock(innen.atY(120), Blocks.LANTERN.defaultBlockState(), 2);
        h.assertTrue(java.util.Arrays.stream(Zivilisation.zaehle(chunk, g)).sum() == vorher + 1, "eine Laterne ueber der Festung zaehlt");
        h.succeed();
    }

    private static double grad(final List<ZivilRegister.Gruppe> g, final double voll, final String a, final long na, final String b, final long nb)
    {
        final long[] s = new long[g.size()];
        for (int i = 0; i < s.length; i++)
        {
            final String id = g.get(i).id().getPath();
            s[i] = id.equals(a) ? na : id.equals(b) ? nb : 0;
        }
        return Zivilisation.bewerte(s, g, voll).grad();
    }

    private static void nah(final GameTestHelper h, final double ist, final double soll, final String was)
    {
        h.assertTrue(Math.abs(ist - soll) < 0.005, was + ": " + soll + " erwartet, ist " + ist);
    }

    /** Eine Kammer im Nether: natuerlicher Boden ja, gebauter nein, an der Lava nur Uferbewohner, ueber der Decke nichts. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 400)
    public static void nurNatuerlicherBoden(final GameTestHelper h)
    {
        final ServerLevel n = nether(h);
        final BlockPos p = imNether(h, 40, 60);
        n.getChunkSource().addRegionTicket(TicketType.FORCED, new ChunkPos(p), 1, new ChunkPos(p));
        n.getChunk(p);
        kammer(n, p, Blocks.NETHERRACK);
        h.assertTrue(Netherboden.lage(n, p) == Spawner.Lage.NETHERBODEN, "Netherrack");
        for (final Block b : new Block[] {Blocks.SOUL_SAND, Blocks.WARPED_NYLIUM, Blocks.BASALT, Blocks.MAGMA_BLOCK})
        {
            n.setBlock(p.below(), b.defaultBlockState(), 2);
            h.assertTrue(Netherboden.lage(n, p) == Spawner.Lage.NETHERBODEN, b + " ist natuerlich");
        }
        for (final Block b : new Block[] {Blocks.COBBLESTONE, Blocks.NETHER_BRICKS, Blocks.POLISHED_BLACKSTONE, Blocks.STONE_SLAB, Blocks.BEDROCK})
        {
            n.setBlock(p.below(), b.defaultBlockState(), 2);
            h.assertTrue(Netherboden.lage(n, p) == null, b + " ist kein natuerlicher Boden");
        }
        n.setBlock(p.below(), Blocks.NETHERRACK.defaultBlockState(), 2);
        n.setBlock(p.offset(2, -1, 0), Blocks.LAVA.defaultBlockState(), 2);
        h.assertTrue(Netherboden.lage(n, p) == Spawner.Lage.LAVAUFER, "dicht an der Lava ist Ufer");
        h.assertTrue(Netherboden.ort(n, p.getX(), p.getZ(), 128, RandomSource.create(1)).isEmpty(), "auf der Netherdecke nichts");

        kammer(n, p, Blocks.COBBLESTONE);
        for (int i = 0; i < 40; i++)
        {
            final var ort = Netherboden.ort(n, p.getX(), p.getZ(), p.getY(), RandomSource.create(i));
            h.assertTrue(ort.isEmpty() || ort.get().pos().getY() != p.getY(), "nie auf gebautem Boden");
        }
        n.getChunkSource().removeRegionTicket(TicketType.FORCED, new ChunkPos(p), 1, new ChunkPos(p));
        h.succeed();
    }

    static void kammer(final ServerLevel n, final BlockPos p, final Block boden)
    {
        for (final BlockPos q : BlockPos.betweenClosed(p.offset(-5, -2, -5), p.offset(5, 4, 5)))
        {
            n.setBlock(q, (q.getY() < p.getY() ? boden : q.getY() == p.getY() + 4 ? Blocks.NETHERRACK : Blocks.AIR).defaultBlockState(), 2);
        }
    }

    /** Jede Welt hat ihre Arten, ihre Orte und ihre Obergrenzen. */
    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void artenBleibenInIhrerWelt(final GameTestHelper h)
    {
        final ServerLevel n = nether(h);
        for (int ring = 0; ring < 5; ring++)
        {
            for (final var biom : List.of(Biomes.NETHER_WASTES, Biomes.CRIMSON_FOREST, Biomes.WARPED_FOREST, Biomes.SOUL_SAND_VALLEY, Biomes.BASALT_DELTAS))
            {
                for (final Spawner.Lage lage : Spawner.Lage.values())
                {
                    final var u = new Spawner.Umstaende(ring, Stufe.ERWACHT, 0, null, SpawnerTests.biom(h, biom), lage, 0, false);
                    final WesenDefinition imNether = Spawner.auswahl(n, u, 0, 0);
                    h.assertTrue(imNether == null || imNether.welt() == Welt.NETHER && ring > 0, "im Nether: " + (imNether == null ? "" : imNether.id()) + " in Ring " + ring);
                    final WesenDefinition oben = Spawner.auswahl(h.getLevel(), u, 0, 0);
                    h.assertTrue(oben == null || oben.welt() == Welt.OBERWELT, "in der Oberwelt: " + (oben == null ? "" : oben.id()));
                }
            }
        }
        h.assertTrue(Spawner.obergrenze(Welt.NETHER, 0, false) == Config.NETHER_CAP_SPIELER.get() && Spawner.obergrenzeGesamt(Welt.NETHER) == Config.NETHER_CAP_GLOBAL.get()
                && Spawner.obergrenze(Welt.OBERWELT, 4, false) == Spawner.obergrenze(4, false), "eigene Obergrenzen");
        h.succeed();
    }

    /** Nach dem Portal erscheint auch der Ring, in dem man ankommt. */
    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void schriftzugBeiDerAnkunft(final GameTestHelper h)
    {
        final Ringwechsel.Stand s = new Ringwechsel.Stand();
        s.ankunft();
        h.assertTrue(!s.schritt(0) && s.schritt(0) && !s.schritt(0), "zwei Sekunden nach der Ankunft, einmal");
        s.ankunft();
        h.assertFalse(s.schritt(0) || s.schritt(0) || s.schritt(0), "nicht bei jedem Gang durchs Portal");
        h.succeed();
    }

    /** Ein Wesen der Oberwelt, das im Nether faellt, draengt seine Art nicht zurueck, macht dort aber unruhig. */
    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void zurueckdraengenNurObenGezaehlt(final GameTestHelper h)
    {
        final ServerLevel n = nether(h);
        final var bock = FremdeEntities.MOOSBOCK.get().create(n);
        final BlockPos p = imNether(h, 3700, 64);
        bock.moveTo(p, 0, 0);
        final var s = TestHilfe.kreativer(h);
        final long jetzt = FremdeDaten.get(n.getServer()).aktiveTicks();
        UnruheDaten.get(n).setze(Unruhe.region(p), 0, jetzt);
        h.assertTrue(fantasyserver.fremde.wesen.Zurueckdraengen.getoetet(bock, s) == fantasyserver.fremde.wesen.Zurueckdraengen.Ergebnis.ZAEHLT_NICHT, "zaehlt nicht fuers Zurueckdraengen");
        h.assertTrue(Unruhe.wert(n, p) > 0, "aber fuer die Unruhe");
        for (int dx = -2; dx <= 2; dx++)
        {
            for (int dz = -2; dz <= 2; dz++)
            {
                UnruheDaten.get(n).setze(Unruhe.region(p.offset(dx * 128, 0, dz * 128)), 0, jetzt);
            }
        }
        TestHilfe.weg(h, s);
        h.succeed();
    }
}
