package fantasyserver.fremde.test;

import fantasyserver.fremde.Config;
import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.FremdWesen;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Lebensweise;
import fantasyserver.fremde.entity.Moosbock;
import fantasyserver.fremde.spawn.Belebung;
import fantasyserver.fremde.spawn.Spawner;
import fantasyserver.fremde.unruhe.Stufe;
import fantasyserver.fremde.welt.Ringe;
import fantasyserver.fremde.welt.Welt;
import fantasyserver.fremde.wesen.Heimat;
import fantasyserver.fremde.wesen.Vorkommen;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.wesen.WesenRegister;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.setze;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.weg;

/** Mehr Leben nach aussen, belebte Gegenden beim Laden und Lieblingsbiome (docs/fremde/18-nether-eigene.md, Abschnitte 2 bis 4). */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BelebungTests
{
    private static final String TEMPLATE = "leer";

    private BelebungTests()
    {
    }

    private static Holder<Biome> biom(final GameTestHelper h, final ResourceKey<Biome> b)
    {
        return h.getLevel().registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(b);
    }

    // ---------------------------------------------------------------- Spawnrate je Ring

    @GameTest(template = TEMPLATE, batch = "belebung_regeln")
    public static void nachAussenImmerMehr(final GameTestHelper h)
    {
        for (int r = 1; r < 5; r++)
        {
            h.assertTrue(Spawner.ringFaktor(r) > Spawner.ringFaktor(r - 1), "Ring " + r + " dichter als Ring " + (r - 1));
            for (final Welt w : Welt.values())
            {
                h.assertTrue(Spawner.obergrenze(w, r, false) >= Spawner.obergrenze(w, r - 1, false) && Spawner.obergrenzeFeindlich(w, r, false) >= Spawner.obergrenzeFeindlich(w, r - 1, false), "Obergrenzen " + w + " Ring " + r);
                h.assertTrue(Spawner.obergrenze(w, r, true) == Spawner.obergrenze(w, 0, true), "bewohnt ueberall gleich " + w);
            }
            // Himmelsjaeger und Einbrueche: Chance mal Ausgleich bleibt, wie sie vorher war
            h.assertTrue(Spawner.ringFaktor(r) * Spawner.ausgleich(r) <= new double[] {1, 1, 1, 1.2, 1.7}[r] + 0.001, "Flugbann-Monster nicht oefter in Ring " + r);
        }
        h.assertTrue(Spawner.obergrenze(Welt.NETHER, 4, false) == 2 * Config.NETHER_CAP_SPIELER.get(), "Nether, Ring 4 doppelt so voll");
        h.succeed();
    }

    // ---------------------------------------------------------------- Lieblingsbiome

    @GameTest(template = TEMPLATE, batch = "belebung_regeln")
    public static void jedeArtHatEinLieblingsbiom(final GameTestHelper h)
    {
        final List<String> falsch = new ArrayList<>();
        int mit = 0;
        for (final WesenDefinition def : WesenRegister.alle())
        {
            final List<String> heimat = Heimat.von(def);
            final List<String> orte = def.daten().orte();
            final boolean ohne = def.ausserhalb() || "fuerst".equals(def.daten().typ()) || def.daten().biome().basis().contains("#fremde:ueberall") || orte.stream().anyMatch(o -> List.of("himmel", "wolken", "ereignis").contains(o));
            if (heimat.isEmpty())
            {
                if (!ohne)
                {
                    falsch.add(def.id().getPath() + " hat keins");
                }
                continue;
            }
            mit++;
            // Wer im Untergrund lebt, kommt dort unabhaengig vom Biom vor
            final boolean ueberall = orte.stream().anyMatch(o -> o.contains("untergrund") || o.equals("hoehle"));
            final boolean gibtEs = h.getLevel().registryAccess().registryOrThrow(Registries.BIOME).holders()
                    .anyMatch(b -> Vorkommen.passt(b, heimat) && (ueberall || Vorkommen.passt(b, def.daten().biome().basis())));
            if (!gibtEs)
            {
                falsch.add(def.id().getPath() + ": " + heimat + " liegt nicht in seinen Biomen");
            }
        }
        h.assertTrue(falsch.isEmpty(), String.join(", ", falsch));
        h.assertTrue(mit > 80, "viele haben eins: " + mit);
        final WesenDefinition bock = WesenRegister.get(Fremde.id("moosbock"));
        final var wald = biom(h, Biomes.FOREST);
        final var wueste = biom(h, Biomes.DESERT);
        h.assertTrue(Heimat.faktor(bock, wald, List.of(wueste)) == Heimat.ZUHAUSE && Heimat.faktor(bock, wueste, List.of(wueste, wald)) == 1 && Heimat.faktor(bock, wueste, List.of(wueste)) == Heimat.FERN,
                "zuhause oft, am Rand wie sonst, fern selten");
        h.succeed();
    }

    /** Ein Moosbock in der Ebene geht in den Wald zurueck. Wer umgezogen ist, bleibt. */
    @GameTest(template = TEMPLATE, batch = "belebung_heimkehr", timeoutTicks = 3000)
    public static void verlaufeneGehenHeim(final GameTestHelper h)
    {
        final int r = 22;
        final BlockPos p = plattform(h, 20, Blocks.GRASS_BLOCK, r, 5, true);
        h.getLevel().setDayTime(1000);
        sobaldGeladen(h, p, r, () -> {
            faerbe(h, p, r + 8, p.getX() + 6);
            final Moosbock bock = setzeFrei(h, p.offset(-14, 0, -6));
            final Moosbock treu = setzeFrei(h, p.offset(-14, 0, 6));
            treu.getPersistentData().putBoolean(Lebensweise.UMGEZOGEN, true);
            final List<String> heimat = Heimat.von(bock.getType());
            h.assertTrue(!Heimat.daheim(h.getLevel(), bock.blockPosition(), heimat) && Heimat.naechste(h.getLevel(), bock.blockPosition(), heimat) != null, "steht in der Ebene, der Wald ist in der Naehe");
            // Geweckt wollen sie sonst alles zugleich: grasen, trinken, ruhen
            bock.goalSelector.removeAllGoals(g -> !g.getClass().getSimpleName().equals("Heimkehr"));
            h.startSequence().thenWaitUntil(() -> {
                if (h.getTick() % 40 == 0)
                {
                    Lebensweise.wecke(bock);
                    Lebensweise.wecke(treu);
                }
                h.assertTrue(Heimat.daheim(h.getLevel(), bock.blockPosition(), heimat), "geht heim: " + (bock.getX() - p.getX()));
            }).thenExecute(() -> {
                h.assertTrue(treu.goalSelector.getAvailableGoals().stream().noneMatch(g -> g.isRunning() && g.getGoal().getClass().getSimpleName().equals("Heimkehr")), "der Umgezogene geht nicht heim");
                faerbe(h, p, r + 8, Integer.MAX_VALUE);
                abbauen(h, p, r, 5);
                TestChunks.freigeben(h, p, r);
            }).thenSucceed();
        });
    }

    /** Ohne Persistenz: Wer die hat, etwa durch ein Namensschild, geht nicht heim. */
    private static Moosbock setzeFrei(final GameTestHelper h, final BlockPos p)
    {
        final Moosbock m = FremdeEntities.MOOSBOCK.get().create(h.getLevel());
        m.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 0, 0);
        m.getPersistentData().putBoolean(Belebung.ANSAESSIG, true);
        h.getLevel().addFreshEntity(m);
        return m;
    }

    /** Westlich der Grenze Ebene, ab dort Wald. */
    private static void faerbe(final GameTestHelper h, final BlockPos p, final int r, final int abX)
    {
        for (int x = p.getX() - r >> 4; x <= p.getX() + r >> 4; x++)
        {
            for (int z = p.getZ() - r >> 4; z <= p.getZ() + r >> 4; z++)
            {
                final LevelChunk c = h.getLevel().getChunk(x, z);
                c.fillBiomesFromNoise((qx, qy, qz, s) -> biom(h, qx * 4 >= abX ? Biomes.FOREST : Biomes.PLAINS), h.getLevel().getChunkSource().randomState().sampler());
            }
        }
    }

    // ---------------------------------------------------------------- Belebung beim Laden

    /** Weit draussen entstehen Wesen, ohne dass ein Spieler in der Naehe war, bis das Ziel erreicht ist. */
    @GameTest(template = TEMPLATE, batch = "belebung_laden", timeoutTicks = 1200)
    public static void frischGeladenIstSchonBewohnt(final GameTestHelper h)
    {
        final BlockPos fern = new BlockPos(Config.ringGrenzen()[3] + 800, 80, 400);
        h.assertTrue(Ringe.ring(Ringe.ringWert(h.getLevel(), fern)) == 4, "Testort liegt in Ring 4");
        h.getLevel().setDayTime(1000);
        sobaldGeladen(h, fern, 40, () -> {
            h.startSequence().thenExecuteAfter(20, () -> {
                final AABB um = new AABB(fern).inflate(Belebung.UMKREIS + 20, 400, Belebung.UMKREIS + 20);
                int n = 0;
                int gruppen = 0;
                for (int i = 0; i < 400; i++)
                {
                    final int neu = Belebung.belebe(h.getLevel(), Welt.OBERWELT, new ChunkPos(fern), 80, h.getLevel().getRandom());
                    n += neu;
                    gruppen += neu > 0 ? 1 : 0;
                }
                final List<Mob> da = h.getLevel().getEntitiesOfClass(Mob.class, um, m -> m instanceof FremdWesen);
                final int ziel = Belebung.ziel(Spawner.obergrenze(Welt.OBERWELT, 4, false));
                h.assertTrue(n >= ziel && n <= ziel * 2 + 1 && da.size() >= n, "Ziel " + ziel + ", entstanden " + n + " in " + gruppen + " Gruppen, da " + da.size());
                h.assertTrue(da.stream().allMatch(m -> m.getPersistentData().getBoolean(Belebung.ANSAESSIG)), "alle ansaessig");
                da.forEach(Entity::discard);
                TestChunks.freigeben(h, fern, 40);
            }).thenSucceed();
        });
    }

    /** Der ganze Weg im laufenden Betrieb: Chunks laden, wuerfeln, warten, bis jemand in der Naehe ist, beleben. */
    @GameTest(template = TEMPLATE, batch = "belebung_betrieb", timeoutTicks = 2400)
    public static void geladeneChunksBelebenSichSelbst(final GameTestHelper h)
    {
        final BlockPos fern = new BlockPos(-Config.ringGrenzen()[3] - 1600, 200, h.getLevel().getRandom().nextInt(200) * 16);
        final var regeln = h.getLevel().getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING);
        final AABB um = new AABB(fern).inflate(130, 400, 130);
        h.getLevel().setDayTime(1000);
        final ServerPlayer s = TestHilfe.kreativer(h);
        s.getAbilities().flying = true;
        s.setPos(fern.getX(), 200, fern.getZ());
        regeln.set(true, h.getLevel().getServer());
        TestHilfe.sobaldGeladen(h, fern, 90, () -> {
            final List<Mob> ansaessig = new ArrayList<>();
            h.startSequence().thenWaitUntil(() -> {
                ansaessig.clear();
                ansaessig.addAll(h.getLevel().getEntitiesOfClass(Mob.class, um, m -> m.getPersistentData().getBoolean(Belebung.ANSAESSIG)));
                h.assertTrue(ansaessig.size() >= 3, "nur " + ansaessig.size() + " Ansaessige, es warten " + Belebung.wartend(Welt.OBERWELT));
            }).thenExecute(() -> {
                regeln.set(false, h.getLevel().getServer());
                h.assertTrue(ansaessig.stream().allMatch(m -> m instanceof FremdWesen), "nur Wesen der Fremde");
                h.getLevel().getEntitiesOfClass(Mob.class, um).forEach(Entity::discard);
                TestChunks.freigeben(h, fern, 90);
                weg(h, s);
            }).thenSucceed();
        });
    }

    /** Im Heimatland und an bewohnten Orten belebt das Laden nichts, und je weiter draussen, desto oefter. */
    @GameTest(template = TEMPLATE, batch = "belebung_heimatland", timeoutTicks = 600)
    public static void belebungHaeltSichAnDieRegeln(final GameTestHelper h)
    {
        for (int r = 1; r < 5; r++)
        {
            h.assertTrue(Belebung.chance(Stufe.STILL, r) > Belebung.chance(Stufe.STILL, r - 1), "Ring " + r);
        }
        h.assertTrue(Belebung.chance(Stufe.STILL, 1) < 0.1 && Belebung.chance(Stufe.values()[4], 4) < 0.6, "nicht jeder Chunk");
        final BlockPos p = h.getLevel().getSharedSpawnPos();
        h.assertTrue(Ringe.ring(Ringe.ringWert(h.getLevel(), p)) == 0, "am Spawn ist Heimatland");
        sobaldGeladen(h, p, 20, () -> {
        final int vorher = Spawner.anzahl(h.getLevel());
        for (int i = 0; i < 40; i++)
        {
            Belebung.belebe(h.getLevel(), Welt.OBERWELT, new ChunkPos(p), p.getY(), h.getLevel().getRandom());
        }
        h.assertTrue(Spawner.anzahl(h.getLevel()) == vorher, "Heimatland bleibt frei");
        TestChunks.freigeben(h, p, 20);
        h.succeed();
        });
    }

    /** Andere verschwinden ab 32 Bloecken nach und nach, Ansaessige bleiben. */
    @GameTest(template = TEMPLATE, batch = "belebung_bleibt", timeoutTicks = 600)
    public static void ansaessigeBleiben(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.STONE, 4, 5, true);
        sobaldGeladen(h, p, 6, () -> {
            final ServerPlayer s = ueberlebender(h, p.offset(56, 0, 0));
            final Moosbock wohnt = setzeFrei(h, p.east(2));
            final Moosbock zieht = setzeFrei(h, p.west(2));
            zieht.getPersistentData().remove(Belebung.ANSAESSIG);
            h.startSequence().thenExecuteAfter(5, () -> {
                for (int i = 0; i < 20000; i++)
                {
                    wohnt.setNoActionTime(2000);
                    wohnt.checkDespawn();
                    if (!zieht.isRemoved())
                    {
                        zieht.setNoActionTime(2000);
                        zieht.checkDespawn();
                    }
                }
                h.assertTrue(zieht.isRemoved(), "wer nicht ansaessig ist, verschwindet");
                h.assertTrue(!wohnt.isRemoved(), "Ansaessige bleiben");
                h.assertTrue(wohnt.getNoActionTime() == 0, "und regen sich, auch wenn niemand dicht dabei ist");
                weg(h, s);
                abbauen(h, p, 4, 5);
                TestChunks.freigeben(h, p, 6);
            }).thenSucceed();
        });
    }
}
