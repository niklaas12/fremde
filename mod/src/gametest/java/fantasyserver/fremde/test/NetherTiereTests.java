package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.Beziehungen;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Kettenhund;
import fantasyserver.fremde.entity.Lebensweise;
import fantasyserver.fremde.entity.Russbock;
import fantasyserver.fremde.entity.Russwolke;
import fantasyserver.fremde.spawn.Spawner;
import fantasyserver.fremde.unruhe.Stufe;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.setze;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.starr;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.weg;

/** Welle 10a, Schritt 3: Russbock, Russwolke, Kettenhund und der Rhythmus ohne Tag und Nacht (docs/fremde/15-welle10a-nether.md, Abschnitt 5). */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NetherTiereTests
{
    private static final String TEMPLATE = "leer";
    private static final int R = 12;
    private static final int HOCH = 6;

    private NetherTiereTests()
    {
    }

    /** Haelt ihn wach und satt: Es geht nur um die Regel, nach der er angreift. */
    private static Kettenhund hund(final GameTestHelper h, final BlockPos p)
    {
        final Kettenhund k = setze(h, FremdeEntities.KETTENHUND.get(), p);
        k.getPersistentData().putInt(Lebensweise.RHYTHMUS, wach(h));
        return k;
    }

    private static int wach(final GameTestHelper h)
    {
        return (int) Math.floorMod(12000 - h.getLevel().getGameTime(), 24000L);
    }

    private static void gesund(final LivingEntity e)
    {
        e.setHealth(e.getMaxHealth());
    }

    /** Die wichtigste Zusage: Wer geht oder steht, dem tut das Rudel nichts. Wer rennt, wird gejagt, wer stehen bleibt, kommt davon. */
    @GameTest(template = TEMPLATE, batch = "nether_hund", timeoutTicks = 2400)
    public static void hundJagtNurWasRennt(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.NETHERRACK, R, HOCH, true);
        sobaldGeladen(h, p, R, () -> {
            final Kettenhund a = hund(h, p.offset(7, 0, 0));
            final Kettenhund b = hund(h, p.offset(7, 0, 2));
            final ServerPlayer s = ueberlebender(h, p.west(2));
            final boolean[] geht = {true};
            final double[] naechste = {99};
            h.onEachTick(() -> {
                if (geht[0])
                {
                    // Schrittgeschwindigkeit: 0,2 Bloecke je Tick hin und her
                    final double weg = Math.abs((h.getTick() * 0.2) % 8 - 4) - 2;
                    s.setPos(p.getX() + 0.5 + weg, p.getY(), p.getZ() + 0.5);
                }
                else
                {
                    gesund(s);
                }
            });
            h.startSequence().thenWaitUntil(() -> h.assertTrue(a.beobachtet() == s && b.beobachtet() == s, "Das Rudel bemerkt ihn"))
                    .thenExecuteFor(300, () -> {
                        h.assertTrue(a.getTarget() == null && b.getTarget() == null && s.getHealth() == s.getMaxHealth(), "greift einen Gehenden an");
                        naechste[0] = Math.min(naechste[0], Math.max(a.distanceTo(s), b.distanceTo(s)));
                    })
                    .thenExecute(() -> {
                        geht[0] = false;
                        s.setSprinting(true);
                    })
                    .thenWaitUntil(() -> h.assertTrue(a.getTarget() == s && b.getTarget() == s, "Wer rennt, wird vom ganzen Rudel gejagt"))
                    .thenExecuteFor(150, () -> h.assertTrue(a.getTarget() == s, "laesst nicht ab, solange er rennt"))
                    .thenExecute(() -> s.setSprinting(false))
                    .thenExecuteFor(Kettenhund.STILL - 20, () -> h.assertTrue(a.getTarget() == s, "zu frueh abgelassen"))
                    .thenExecuteAfter(60, () -> h.assertTrue(a.getTarget() == null && b.getTarget() == null && a.beobachtet() == null, "Stehenbleiben beendet die Jagd"))
                    .thenExecute(() -> s.setSprinting(true))
                    .thenExecuteFor(60, () -> h.assertTrue(a.getTarget() == null && b.getTarget() == null, "danach beachten sie ihn eine Weile nicht"))
                    .thenExecute(() -> {
                        weg(h, s);
                        abbauen(h, p, R, HOCH);
                        h.succeed();
                    });
        });
    }

    /** Wer selbst zuschlaegt, dem hilft Stehenbleiben nicht. Eine Russwolke schon. */
    @GameTest(template = TEMPLATE, batch = "nether_wolke", timeoutTicks = 2400)
    public static void russwolkeVerbirgt(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.NETHERRACK, R, HOCH, true);
        sobaldGeladen(h, p, R, () -> {
            final Kettenhund a = hund(h, p.offset(7, 0, 0));
            final Kettenhund b = hund(h, p.offset(7, 0, 2));
            final Husk husk = setze(h, EntityType.HUSK, p.offset(6, 0, -4));
            final ServerPlayer s = ueberlebender(h, p.west(4));
            h.onEachTick(() -> gesund(s));
            final Russbock[] bock = new Russbock[1];
            h.startSequence()
                    .thenExecute(() -> a.hurt(h.getLevel().damageSources().playerAttack(s), 1))
                    .thenExecuteFor(Kettenhund.STILL + 80, () -> h.assertTrue(a.getTarget() == s && b.getTarget() == s, "Wer zuschlaegt, wird weiter gejagt"))
                    .thenWaitUntil(() -> h.assertTrue(husk.getTarget() == s, "Auch der Wuestenzombie jagt ihn"))
                    .thenExecute(() -> {
                        bock[0] = setze(h, FremdeEntities.RUSSBOCK.get(), s.blockPosition().south(2));
                        bock[0].erschrickt();
                        h.assertTrue(bock[0].schuettelt(), "schuettelt sich");
                    })
                    .thenWaitUntil(() -> h.assertTrue(a.getTarget() == null && b.getTarget() == null && husk.getTarget() == null, "verlieren ihn aus den Augen"))
                    .thenExecute(() -> {
                        h.assertTrue(Russwolke.verbirgt(husk, s), "steht in der Wolke");
                        husk.setTarget(s);
                        h.assertTrue(husk.getTarget() == null, "Durch den Russ findet niemand ein Ziel");
                        // Dieselbe Herde hat gerade keinen Russ mehr
                        bock[0].erschrickt();
                    })
                    .thenExecuteAfter(Russwolke.DAUER, () -> h.assertFalse(Russwolke.verbirgt(husk, s), "Die Wolke verzieht sich, und die Herde macht nicht sofort eine neue"))
                    .thenWaitUntil(() -> h.assertTrue(husk.getTarget() == s, "Danach sieht er ihn wieder"))
                    .thenExecute(() -> {
                        h.assertTrue(a.getTarget() == null && b.getTarget() == null, "Die Hunde haben das Interesse verloren");
                        weg(h, s);
                        abbauen(h, p, R, HOCH);
                        h.succeed();
                    });
        });
    }

    /** Die Kette zieht etwa drei Bloecke heran, aber nie durch Lava, Feuer oder ueber einen Abgrund. */
    @GameTest(template = TEMPLATE, batch = "nether_kette", timeoutTicks = 1200)
    public static void ketteZiehtNieInLava(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.NETHERRACK, R, HOCH, true);
        sobaldGeladen(h, p, R, () -> {
            final Kettenhund k = hund(h, p.east(4));
            final Pig ziel = setze(h, EntityType.PIG, p.west(5));
            ziel.goalSelector.removeAllGoals(g -> true);
            h.assertTrue(k.zugSicher(ziel), "Fester Boden: sicher");
            for (final var b : List.of(Blocks.LAVA, Blocks.FIRE, Blocks.MAGMA_BLOCK, Blocks.AIR))
            {
                for (final BlockPos wo : List.of(p.west(3), p.west(2), p.west(3).south()))
                {
                    final BlockPos q = b == Blocks.FIRE ? wo : wo.below();
                    final var vorher = h.getLevel().getBlockState(q);
                    h.getLevel().setBlock(q, b.defaultBlockState(), 2 | 16);
                    h.assertFalse(k.zugSicher(ziel), "zieht ueber " + b + " bei " + wo.subtract(p));
                    h.getLevel().setBlock(q, vorher, 2 | 16);
                }
            }
            final double[] vor = new double[1];
            k.setTarget(ziel);
            h.onEachTick(() -> gesund(ziel));
            h.startSequence().thenWaitUntil(() -> {
                h.assertTrue(k.gekettet() == ziel, "wirft die Kette");
                vor[0] = ziel.getX();
            }).thenExecuteAfter(14, () -> {
                final double weit = ziel.getX() - vor[0];
                h.assertTrue(weit > 2 && weit < 4.5, "zieht etwa drei Bloecke heran, waren " + weit);
                h.assertTrue(k.gekettet() == null, "Die Kette loest sich wieder");
                abbauen(h, p, R, HOCH);
                h.succeed();
            });
        });
    }

    /** Eine Herde ruht gemeinsam, wer dazukommt, uebernimmt ihren Rhythmus. */
    @GameTest(template = TEMPLATE, batch = "nether_rhythmus", timeoutTicks = 1600)
    public static void ruhenOhneTagUndNacht(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.CRIMSON_NYLIUM, 6, HOCH, true);
        sobaldGeladen(h, p, 6, () -> {
            final Russbock a = setze(h, FremdeEntities.RUSSBOCK.get(), p.west(2));
            final int schlaf = (int) Math.floorMod(1000 - h.getLevel().getGameTime(), 24000L);
            a.getPersistentData().putInt(Lebensweise.RHYTHMUS, schlaf);
            final Russbock b = setze(h, FremdeEntities.RUSSBOCK.get(), p.east(2));
            h.assertTrue(Lebensweise.ruhezeit(a) && Lebensweise.ruhezeit(b), "Ruhezeit");
            h.assertTrue(b.getPersistentData().getInt(Lebensweise.RHYTHMUS) == schlaf, "uebernimmt den Rhythmus der Herde");
            h.onEachTick(() -> List.of(a, b).stream().filter(r -> !Lebensweise.schlaeft(r)).forEach(Lebensweise::wecke));
            h.startSequence().thenWaitUntil(() -> h.assertTrue(Lebensweise.schlaeft(a) && Lebensweise.schlaeft(b), "ruhen gemeinsam"))
                    .thenExecute(() -> List.of(a, b).forEach(r -> r.getPersistentData().putInt(Lebensweise.RHYTHMUS, wach(h))))
                    .thenWaitUntil(() -> h.assertTrue(Lebensweise.tun(a) == Lebensweise.Tun.FRISST || Lebensweise.tun(b) == Lebensweise.Tun.FRISST, "stehen auf und weiden Nylium"))
                    .thenExecute(() -> {
                        h.assertTrue(h.getLevel().getBlockState(a.blockPosition().below()).is(Blocks.CRIMSON_NYLIUM), "Der Boden bleibt, wie er ist");
                        final Kettenhund k = starr(h, FremdeEntities.KETTENHUND.get(), p.south(3));
                        h.assertTrue(Beziehungen.beute(k, a) && !Beziehungen.beute(k, k), "Russboecke sind Beute der Kettenhunde");
                        abbauen(h, p, 6, HOCH);
                        h.succeed();
                    });
        });
    }

    /** Die Haelfte der Jagden bemerkt der Bock zu spaet: Sonst wuerde das Rudel nie satt. */
    @GameTest(template = TEMPLATE, batch = "nether_jagd", timeoutTicks = 3000)
    public static void hundReisstRussbock(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.NETHERRACK, 9, HOCH, true);
        sobaldGeladen(h, p, 12, () -> {
            final Kettenhund k = hund(h, p.west(7));
            final Russbock bock = setze(h, FremdeEntities.RUSSBOCK.get(), p.east(1));
            bock.getPersistentData().putInt(Lebensweise.RHYTHMUS, wach(h));
            h.onEachTick(() -> {
                if (bock.isAlive())
                {
                    Beziehungen.wecke(k);
                }
            });
            h.startSequence().thenWaitUntil(() -> h.assertTrue(bock.isDeadOrDying(), "der Bock lebt noch, Hund in " + k.distanceTo(bock)))
                    .thenExecute(() -> {
                        h.assertTrue(k.getTarget() == null && k.isAlive(), "kein Kampfziel");
                        abbauen(h, p, 9, HOCH);
                        h.succeed();
                    });
        });
    }

    private static Set<String> arten(final GameTestHelper h, final int ring, final ResourceKey<Biome> biom)
    {
        final Set<String> aus = new TreeSet<>();
        final var u = new Spawner.Umstaende(ring, Stufe.STILL, 0, null, SpawnerTests.biom(h, biom), Spawner.Lage.NETHERBODEN, 0, false);
        for (double wurf = 0; wurf < 1; wurf += 0.02)
        {
            final var def = Spawner.auswahl(NetherWeltTests.nether(h), u, 0, wurf);
            if (def != null)
            {
                aus.add(def.entity().getPath());
            }
        }
        return aus;
    }

    /** Der Russbock lebt ab Ring 1, der Kettenhund ab Ring 2, beide in ihren Biomen, keiner auf der Schwelle. */
    @GameTest(template = TEMPLATE, batch = "nether_welt")
    public static void heimatDerNethertiere(final GameTestHelper h)
    {
        final List<String> falsch = new ArrayList<>();
        final var pruefe = new Object()
        {
            void dass(final int ring, final ResourceKey<Biome> biom, final String art, final boolean soll)
            {
                if (arten(h, ring, biom).contains(art) != soll)
                {
                    falsch.add(art + (soll ? " fehlt" : " zu viel") + " in Ring " + ring + ", " + biom.location().getPath());
                }
            }
        };
        for (final var biom : List.of(Biomes.NETHER_WASTES, Biomes.CRIMSON_FOREST, Biomes.WARPED_FOREST, Biomes.SOUL_SAND_VALLEY, Biomes.BASALT_DELTAS))
        {
            pruefe.dass(0, biom, "russbock", false);
            pruefe.dass(0, biom, "kettenhund", false);
            pruefe.dass(1, biom, "kettenhund", false);
        }
        pruefe.dass(1, Biomes.NETHER_WASTES, "russbock", true);
        pruefe.dass(1, Biomes.CRIMSON_FOREST, "russbock", true);
        pruefe.dass(1, Biomes.BASALT_DELTAS, "russbock", false);
        pruefe.dass(2, Biomes.SOUL_SAND_VALLEY, "kettenhund", true);
        pruefe.dass(2, Biomes.BASALT_DELTAS, "kettenhund", true);
        pruefe.dass(2, Biomes.CRIMSON_FOREST, "kettenhund", false);
        h.assertTrue(falsch.isEmpty(), "" + falsch);
        h.succeed();
    }
}
