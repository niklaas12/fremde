package fantasyserver.fremde.test;

import com.mojang.authlib.GameProfile;
import fantasyserver.fremde.bestiarium.Bestiarium;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.network.registration.NetworkRegistry;

import java.util.UUID;

import static fantasyserver.fremde.test.TestHilfe.kreativer;

/**
 * Gemeinsame Helfer fuer GameTests. Neue Testklassen nutzen sie per {@code import static}, statt sie zu kopieren.
 */
final class TestHilfe
{
    private TestHilfe()
    {
    }

    /** Plattform hoch ueber dem Testfeld, als geschlossene Kammer (mit Waenden und Decke) oder offen. */
    static BlockPos plattform(final GameTestHelper h, final int oben, final Block boden, final int r, final int hoehe, final boolean kammer)
    {
        final BlockPos p = h.absolutePos(new BlockPos(2, 0, 2)).above(oben);
        TestChunks.laden(h, p, r + 4);
        for (int dx = -r; dx <= r; dx++)
        {
            for (int dz = -r; dz <= r; dz++)
            {
                final boolean rand = Math.abs(dx) == r || Math.abs(dz) == r;
                h.getLevel().setBlock(p.offset(dx, -1, dz), boden.defaultBlockState(), 2);
                for (int dy = 0; dy <= hoehe; dy++)
                {
                    h.getLevel().setBlock(p.offset(dx, dy, dz), (kammer && (rand || dy == hoehe) ? Blocks.STONE : Blocks.AIR).defaultBlockState(), 2);
                }
            }
        }
        return p;
    }

    /** Entfernt Bloecke und Wesen. Raeumt auch {@code hoehe + 2} Bloecke darueber und darunter: Nachbartests brauchen mehr Abstand. */
    static void abbauen(final GameTestHelper h, final BlockPos p, final int r, final int hoehe)
    {
        for (int dx = -r; dx <= r; dx++)
        {
            for (int dz = -r; dz <= r; dz++)
            {
                for (int dy = hoehe; dy >= -1; dy--)
                {
                    h.getLevel().setBlock(p.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
        h.getLevel().getEntitiesOfClass(Entity.class, new AABB(p).inflate(r + 2, hoehe + 2, r + 2), e -> !(e instanceof ServerPlayer)).forEach(Entity::discard);
    }

    /**
     * Zaehlt die Zivilisation neu, vor jedem Test, der eine unbewohnte Gegend braucht. Vorsorge: Vermutet, aber nicht nachgewiesen ist, dass alte
     * Zaehlungen geraeumter Testplaetze stehen bleiben und die Region dann als bewohnt gilt.
     */
    static void unbewohnt(final GameTestHelper h, final BlockPos p)
    {
        fantasyserver.fremde.zivil.Zivilisation.allesNeuZaehlen();
    }

    /** Setzt ein Wesen, das nicht despawnt, mit eigenem Verhalten. */
    static <T extends Entity> T setze(final GameTestHelper h, final EntityType<T> typ, final BlockPos p)
    {
        final T e = typ.create(h.getLevel());
        e.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 0, 0);
        if (e instanceof Mob m)
        {
            m.setPersistenceRequired();
        }
        h.getLevel().addFreshEntity(e);
        return e;
    }

    /** Wesen ohne eigenes Handeln: Der Test loest jede Faehigkeit selbst aus. */
    static <T extends Mob> T starr(final GameTestHelper h, final EntityType<T> typ, final BlockPos p)
    {
        final T f = setze(h, typ, p);
        f.setNoAi(true);
        ohneKrit(f);
        return f;
    }

    /** Echter Spieler im Ueberlebensmodus (Mock-Spieler sind immer kreativ). Danach {@link #weg} aufrufen. */
    static ServerPlayer ueberlebender(final GameTestHelper h, final BlockPos p)
    {
        final CommonListenerCookie keks = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "test-ueberlebender"), false);
        final ServerPlayer s = new ServerPlayer(h.getLevel().getServer(), h.getLevel(), keks.gameProfile(), keks.clientInformation());
        anmelden(h, s, keks);
        s.setGameMode(GameType.SURVIVAL);
        s.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 0, 0);
        return s;
    }

    /** Statt {@code kreativer(h)}: derselbe kreative Mock-Spieler, aber mit einer Verbindung wie bei {@link #anmelden}. */
    static ServerPlayer kreativer(final GameTestHelper h)
    {
        final CommonListenerCookie keks = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "test-mock-player"), false);
        final ServerPlayer s = new ServerPlayer(h.getLevel().getServer(), h.getLevel(), keks.gameProfile(), keks.clientInformation())
        {
            @Override
            public boolean isSpectator()
            {
                return false;
            }

            @Override
            public boolean isCreative()
            {
                return true;
            }
        };
        anmelden(h, s, keks);
        return s;
    }

    /**
     * Meldet einen Testspieler an. Alle Kanaele gelten als ausgehandelt, wie bei NeoForges eigenen Mock-Verbindungen. Ohne das stuerzt
     * der Server ab, sobald eine Mod beim Betreten ungeprueft ein Paket schickt (Apothic Spawners im Lauf {@code test.sh kompat}).
     */
    static void anmelden(final GameTestHelper h, final ServerPlayer s, final CommonListenerCookie keks)
    {
        final Connection verbindung = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(verbindung);
        NetworkRegistry.configureMockConnection(verbindung);
        h.getLevel().getServer().getPlayerList().placeNewPlayer(verbindung, s, keks);
        nachFehlschlagWeg(h, s);
        // Andere Mods schenken beim ersten Betreten etwas (Tide legt das Angeljournal in die Hand). Tests erwarten eine leere Hand.
        // Geschenke von fremde (Bestiarium) bleiben.
        for (int i = 0; i < s.getInventory().getContainerSize(); i++)
        {
            final String ns = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getInventory().getItem(i).getItem()).getNamespace();
            if (!ns.equals("minecraft") && !ns.equals(fantasyserver.fremde.Fremde.MOD_ID))
            {
                s.getInventory().setItem(i, net.minecraft.world.item.ItemStack.EMPTY);
            }
        }
    }

    /**
     * Scheitert der Test, meldet sich sein Spieler trotzdem ab. Bliebe er stehen, risse er andere Tests mit: Wesen ohne Spieler in 128 Bloecken
     * verschwinden, sobald irgendwo in der Welt einer ist, und Angreifer finden ihn.
     */
    private static void nachFehlschlagWeg(final GameTestHelper h, final ServerPlayer s)
    {
        final GameTestInfo info = net.neoforged.fml.util.ObfuscationReflectionHelper.getPrivateValue(GameTestHelper.class, h, "testInfo");
        info.addListener(new GameTestListener()
        {
            @Override
            public void testStructureLoaded(final GameTestInfo test)
            {
            }

            @Override
            public void testPassed(final GameTestInfo test, final GameTestRunner runner)
            {
            }

            @Override
            public void testFailed(final GameTestInfo test, final GameTestRunner runner)
            {
                if (h.getLevel().getServer().getPlayerList().getPlayer(s.getUUID()) == s)
                {
                    weg(h, s);
                }
            }

            @Override
            public void testAddedForRerun(final GameTestInfo alt, final GameTestInfo neu, final GameTestRunner runner)
            {
            }
        });
    }

    /** Zahl der Datendateien im Ordner {@code data/fremde/fremde/<ordner>}: So braucht ein neues Wesen keine neuen Zahlen in den Tests. */
    static int dateien(final GameTestHelper h, final String ordner)
    {
        return (int) h.getLevel().getServer().getResourceManager().listResources("fremde/" + ordner, id -> id.getPath().endsWith(".json")).keySet().stream()
                .filter(id -> id.getNamespace().equals(fantasyserver.fremde.Fremde.MOD_ID)).count();
    }

    /** Vor jeder Messung von Schaden durch einen Angreifer: Apothic Attributes gibt jedem 5 % Chance auf anderthalbfachen Schaden, auch mit Geschossen. */
    static void ohneKrit(final net.minecraft.world.entity.LivingEntity angreifer)
    {
        net.minecraft.core.registries.BuiltInRegistries.ATTRIBUTE.getHolder(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("apothic_attributes", "crit_chance"))
                .map(angreifer::getAttribute).ifPresent(krit -> krit.setBaseValue(0));
    }

    /** Liegende Erfahrung. Gleiche Kugeln fasst Minecraft zusammen: Wert mal Anzahl, und die Anzahl steht nur im Speicherstand. */
    static int erfahrung(final GameTestHelper h, final BlockPos p, final int r)
    {
        return h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class, new AABB(p).inflate(r)).stream().mapToInt(o -> {
            final net.minecraft.nbt.CompoundTag tag = o.saveWithoutId(new net.minecraft.nbt.CompoundTag());
            return tag.getInt("Value") * tag.getInt("Count");
        }).sum();
    }

    static void weg(final GameTestHelper h, final ServerPlayer s)
    {
        Bestiarium.abgemeldet(s.getUUID());
        h.getLevel().getServer().getPlayerList().remove(s);
    }

    /**
     * Laedt die Umgebung und fuehrt den Test erst aus, wenn Wesen dort gefunden werden und ticken. Direkt nach {@link TestChunks#laden}
     * ist das unter Last noch nicht so: Dann findet die Umkreissuche frisch gesetzte Wesen nicht, und der Test wackelt.
     */
    static void sobaldGeladen(final GameTestHelper h, final BlockPos p, final int r, final Runnable test)
    {
        TestChunks.laden(h, p, r);
        h.startSequence().thenWaitUntil(() -> {
            for (int x = p.getX() - r >> 4; x <= p.getX() + r >> 4; x++)
            {
                for (int z = p.getZ() - r >> 4; z <= p.getZ() + r >> 4; z++)
                {
                    final boolean geladen = h.getLevel().isPositionEntityTicking(new BlockPos(x << 4, p.getY(), z << 4));
                    if (!geladen)
                    {
                        verschnaufen(h);
                    }
                    h.assertTrue(geladen, "Chunks noch nicht geladen");
                }
            }
        }).thenExecute(test);
    }

    /**
     * In {@code thenWaitUntil}: Stimmt das Licht schon? Es wird in einem eigenen Thread berechnet. Der Server tickt im Test ungebremst und
     * liesse ihm unter Last sonst zu wenig Zeit, bevor die Frist des Tests ablaeuft.
     */
    static void lichtDa(final GameTestHelper h, final boolean stimmt, final String sonst)
    {
        if (!stimmt)
        {
            verschnaufen(h);
        }
        h.assertTrue(stimmt, sonst);
    }

    private static int zuletztVerschnauft = -1;

    /**
     * Haelt den Server hoechstens einmal je Tick kurz an. Er tickt im Test ungebremst, das Laden der Chunks braucht aber echte Zeit:
     * Unter Last laeuft sonst die Frist des Tests ab, bevor die Chunks da sind. 50 ms: Das Laden dauerte schon 4 Sekunden, bei 25 ms waren
     * damit 160 der ueblichen 200 Ticks verbraucht.
     */
    private static void verschnaufen(final GameTestHelper h)
    {
        final int tick = h.getLevel().getServer().getTickCount();
        if (tick != zuletztVerschnauft)
        {
            zuletztVerschnauft = tick;
            java.util.concurrent.locks.LockSupport.parkNanos(50_000_000L);
        }
    }
}
