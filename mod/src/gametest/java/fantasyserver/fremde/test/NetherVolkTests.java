package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.Buesser;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Klagewurz;
import fantasyserver.fremde.entity.Pechkraehe;
import fantasyserver.fremde.entity.Rauchfalter;
import fantasyserver.fremde.entity.Schlackenkroete;
import fantasyserver.fremde.inhalt.BuessermalBlock;
import fantasyserver.fremde.inhalt.FremdeEffekte;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.spawn.Spawner;
import fantasyserver.fremde.unruhe.Stufe;
import fantasyserver.fremde.welt.Wegweiser;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.ZombifiedPiglin;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.kreativer;
import static fantasyserver.fremde.test.TestHilfe.ohneKrit;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.setze;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.starr;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.unbewohnt;
import static fantasyserver.fremde.test.TestHilfe.weg;

/** Welle 10a, Schritte 4 und 5: Schlackenkroete, Klagewurz, Rauchfalter, Pechkraehe und Buesser (docs/fremde/15-welle10a-nether.md, Abschnitt 5). */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public final class NetherVolkTests
{
    private static final String TEMPLATE = "leer";
    private static final int HOCH = 6;

    private NetherVolkTests()
    {
    }

    private static void gesund(final LivingEntity e)
    {
        e.setHealth(e.getMaxHealth());
        e.invulnerableTime = 0;
    }

    private static ItemEntity wirf(final GameTestHelper h, final BlockPos p, final Item was, final int zahl, final ServerPlayer werfer)
    {
        final ItemEntity i = new ItemEntity(h.getLevel(), p.getX() + 0.5, p.getY() + 0.2, p.getZ() + 0.5, new ItemStack(was, zahl));
        i.setDeltaMovement(Vec3.ZERO);
        if (werfer != null)
        {
            i.setThrower(werfer);
        }
        h.getLevel().addFreshEntity(i);
        return i;
    }

    // ---------------------------------------------------------------- Schlackenkroete

    /** Harte Treffer schlagen Schichten ab, schwache nicht. Nur an der Lava waechst sie nach. */
    @GameTest(template = TEMPLATE, batch = "nether_kruste", timeoutTicks = 1600)
    public static void krusteSpringtAbUndWaechstNach(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.NETHERRACK, 7, HOCH, true);
        sobaldGeladen(h, p, 7, () -> {
            final Schlackenkroete k = setze(h, FremdeEntities.SCHLACKENKROETE.get(), p);
            k.goalSelector.removeAllGoals(g -> true);
            final var schlag = h.getLevel().damageSources().generic();
            h.assertTrue(k.kruste() == 3 && k.getAttributeValue(Attributes.ARMOR) >= 6, "drei Schichten, 6 Ruestung: " + k.getAttributeValue(Attributes.ARMOR));
            k.hurt(schlag, 3);
            h.assertTrue(k.kruste() == 3, "ein schwacher Treffer");
            for (int i = 2; i >= 0; i--)
            {
                gesund(k);
                k.hurt(schlag, 5);
                h.assertTrue(k.kruste() == i, "Schichten: " + k.kruste() + " statt " + i);
            }
            h.assertTrue(k.getAttributeValue(Attributes.ARMOR) < 1, "ohne Kruste keine Ruestung");
            gesund(k);
            h.startSequence().thenExecuteAfter(Schlackenkroete.NACHWACHSEN + 60, () -> {
                h.assertTrue(k.kruste() == 0, "ohne Lava waechst nichts nach");
                h.getLevel().setBlock(k.blockPosition().offset(2, -1, 0), Blocks.LAVA.defaultBlockState(), 2 | 16);
            }).thenWaitUntil(() -> h.assertTrue(k.kruste() == 1, "an der Lava waechst eine Schicht nach")).thenExecute(() -> {
                abbauen(h, p, 7, HOCH);
                h.succeed();
            });
        });
    }

    /** Wer daneben steht, dem tut sie nichts, sie sieht ihn nur an. Wer auf sie tritt, den springt sie an, und er brennt. */
    @GameTest(template = TEMPLATE, batch = "nether_satz", timeoutTicks = 1600)
    public static void kroeteWehrtSichNurWennManSieTritt(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.NETHERRACK, 7, HOCH, true);
        sobaldGeladen(h, p, 7, () -> {
            final Schlackenkroete k = setze(h, FremdeEntities.SCHLACKENKROETE.get(), p);
            ohneKrit(k);
            final ServerPlayer s = ueberlebender(h, p.east(6));
            h.startSequence().thenExecuteAfter(20, () -> h.assertFalse(k.offen(), "Augen zu, solange niemand nah ist"))
                    .thenExecute(() -> s.setPos(k.getX() + (k.getX() > p.getX() + 0.5 ? -2 : 2), p.getY(), k.getZ()))
                    .thenWaitUntil(() -> h.assertTrue(k.offen(), "oeffnet die Augen"))
                    .thenExecuteFor(100, () -> h.assertTrue(k.getTarget() == null && s.getHealth() == s.getMaxHealth(), "greift an, obwohl man nur daneben steht"))
                    .thenExecute(() -> s.setPos(k.getX() + 0.3, k.getY() + 0.3, k.getZ()))
                    .thenWaitUntil(() -> h.assertTrue(k.getTarget() == s, "getreten"))
                    // Zur Mitte hin: Sie schlendert, und an der Wand stuende er sonst darin
                    .thenExecute(() -> s.setPos(k.getX() + (k.getX() > p.getX() + 0.5 ? -3 : 3), p.getY(), k.getZ()))
                    .thenWaitUntil(() -> h.assertTrue(s.getHealth() < s.getMaxHealth() && s.isOnFire(), "springt und zuendet an: Leben " + s.getHealth() + ", brennt " + s.isOnFire() + ", Ziel " + k.getTarget() + ", Abstand " + k.position().subtract(s.position())
                            + ", Mitte " + k.position().subtract(p.getCenter()) + ", Kruste " + k.kruste()))
                    .thenExecute(() -> {
                        weg(h, s);
                        abbauen(h, p, 7, HOCH);
                        h.succeed();
                    });
        });
    }

    @GameTest(template = TEMPLATE, batch = "nether_zunge", timeoutTicks = 800)
    public static void kroeteFaengtRauchfalter(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.NETHERRACK, 4, 4, true);
        sobaldGeladen(h, p, 4, () -> {
            final Schlackenkroete k = setze(h, FremdeEntities.SCHLACKENKROETE.get(), p);
            final Rauchfalter f = setze(h, FremdeEntities.RAUCHFALTER.get(), p.east(2).above());
            h.startSequence().thenWaitUntil(() -> h.assertTrue(f.isRemoved(), "frisst ihn")).thenExecute(() -> {
                h.assertTrue(k.getTarget() == null, "kein Kampf");
                abbauen(h, p, 4, 4);
                h.succeed();
            });
        });
    }

    // ---------------------------------------------------------------- Klagewurz

    /** Wer der Warnung folgt, kommt davon. Wer bleibt, wird gehalten, bis die Pflanze getroffen wird oder er eine Schere nimmt. */
    @GameTest(template = TEMPLATE, batch = "nether_klagewurz", timeoutTicks = 2000)
    public static void klagewurzWarntHaeltUndLaesstLos(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.SOUL_SAND, 9, HOCH, true);
        unbewohnt(h, p);
        sobaldGeladen(h, p, 9, () -> {
            final Klagewurz k = setze(h, FremdeEntities.KLAGEWURZ.get(), p);
            ohneKrit(k);
            final ServerPlayer s = ueberlebender(h, p.east(2));
            final BlockPos fern = p.east(7);
            final int[] seit = {0};
            h.startSequence().thenWaitUntil(() -> h.assertTrue(k.warnt(), "warnt"))
                    .thenExecute(() -> seit[0] = (int) h.getTick())
                    .thenExecuteFor(Klagewurz.WARNUNG - 6, () -> h.assertTrue(k.haelt() == null && s.getHealth() == s.getMaxHealth(), "greift schon waehrend der Warnung"))
                    .thenExecute(() -> s.setPos(fern.getX() + 0.5, fern.getY(), fern.getZ() + 0.5))
                    .thenExecuteFor(60, () -> h.assertTrue(k.haelt() == null, "Wer weggeht, wird nicht gegriffen"))
                    .thenExecute(() -> s.setPos(p.getX() + 2.5, p.getY(), p.getZ() + 0.5))
                    .thenWaitUntil(() -> h.assertTrue(k.haelt() == s && s.getAttributeValue(Attributes.MOVEMENT_SPEED) < 0.001, "haelt fest"))
                    .thenWaitUntil(() -> h.assertTrue(s.getHealth() < s.getMaxHealth(), "schlaegt zu"))
                    .thenExecute(() -> k.hurt(h.getLevel().damageSources().playerAttack(s), 2))
                    .thenExecuteAfter(1, () -> h.assertTrue(k.haelt() == null && s.getAttributeValue(Attributes.MOVEMENT_SPEED) > 0.05, "Ein Treffer loest den Griff"))
                    .thenExecuteFor(Klagewurz.PAUSE - 10, () -> h.assertFalse(k.warnt() || k.haelt() != null, "braucht danach Ruhe"))
                    .thenExecute(() -> {
                        gesund(s);
                        s.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
                    })
                    .thenWaitUntil(() -> h.assertTrue(s.getMainHandItem().getDamageValue() == 1, "Die Schere schneidet ihn los"))
                    .thenExecuteAfter(2, () -> {
                        h.assertTrue(k.haelt() == null && s.getHealth() == s.getMaxHealth(), "ohne einen Schlag");
                        weg(h, s);
                        abbauen(h, p, 9, HOCH);
                        h.succeed();
                    });
        });
    }

    /** Nie zwei im Umkreis von 24 Bloecken. */
    @GameTest(template = TEMPLATE, batch = "nether_wurzel_abstand", timeoutTicks = 400)
    public static void klagewurzStehtAllein(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.SOUL_SAND, 5, HOCH, true);
        sobaldGeladen(h, p, 5, () -> {
            final var typ = FremdeEntities.KLAGEWURZ.get();
            final var erste = Spawner.spawne(h.getLevel(), typ, p, MobSpawnType.EVENT);
            h.assertTrue(erste != null, "die erste waechst");
            // Weit und breit kein Spieler: Sie verschwaende sonst sofort
            erste.setPersistenceRequired();
            h.startSequence().thenExecuteAfter(2, () -> {
                h.assertTrue(Spawner.spawne(h.getLevel(), typ, p.east(3), MobSpawnType.EVENT) == null, "eine zweite daneben nicht");
                erste.discard();
                abbauen(h, p, 5, HOCH);
                h.succeed();
            });
        });
    }

    // ---------------------------------------------------------------- Rauchfalter

    /** Ein ruhiger Zombifizierter Piglin oder ein Spieler schreckt sie nicht. Ein Wuestenzombie schon: erstarren, dann davon. */
    @GameTest(template = TEMPLATE, batch = "nether_falter", timeoutTicks = 1200)
    public static void rauchfalterWarnen(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.NETHERRACK, 14, HOCH, true);
        sobaldGeladen(h, p, 14, () -> {
            final List<Rauchfalter> schwarm = List.of(setze(h, FremdeEntities.RAUCHFALTER.get(), p.above()), setze(h, FremdeEntities.RAUCHFALTER.get(), p.south(2).above()));
            final ZombifiedPiglin ruhig = starr(h, EntityType.ZOMBIFIED_PIGLIN, p.offset(5, 0, 5));
            final ServerPlayer s = kreativer(h);
            s.setPos(p.getX() + 0.5, p.getY(), p.getZ() - 3.5);
            final Husk[] husk = new Husk[1];
            final double[] vorher = new double[1];
            h.startSequence()
                    .thenExecuteFor(120, () -> h.assertTrue(schwarm.stream().noneMatch(Rauchfalter::flieht), "erschrickt vor Spieler oder ruhigem Piglin"))
                    .thenExecute(() -> {
                        ruhig.discard();
                        husk[0] = starr(h, EntityType.HUSK, p.west(12));
                    })
                    .thenWaitUntil(() -> h.assertTrue(schwarm.stream().allMatch(Rauchfalter::erstarrt), "der Schwarm erstarrt"))
                    .thenExecute(() -> vorher[0] = schwarm.stream().mapToDouble(f -> f.distanceTo(husk[0])).sum())
                    .thenWaitUntil(() -> h.assertTrue(schwarm.stream().noneMatch(Rauchfalter::erstarrt), "dann loest er sich"))
                    .thenWaitUntil(() -> {
                        final double jetzt = schwarm.stream().mapToDouble(f -> f.distanceTo(husk[0])).sum();
                        h.assertTrue(jetzt > vorher[0] + 4, "stiebt in die Gegenrichtung: " + vorher[0] + " -> " + jetzt);
                    })
                    .thenExecute(() -> {
                        weg(h, s);
                        abbauen(h, p, 14, HOCH);
                        h.succeed();
                    });
        });
    }

    /** Sie tanzen um Licht und begleiten, wer eine Laterne traegt. */
    @GameTest(template = TEMPLATE, batch = "nether_falterlicht", timeoutTicks = 2400)
    public static void rauchfalterSuchenLicht(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.NETHERRACK, 12, HOCH, true);
        sobaldGeladen(h, p, 12, () -> {
            final BlockPos licht = p.offset(6, 2, 0);
            h.getLevel().setBlock(licht, Blocks.GLOWSTONE.defaultBlockState(), 2);
            final List<Rauchfalter> schwarm = new ArrayList<>();
            for (int i = 0; i < 4; i++)
            {
                schwarm.add(setze(h, FremdeEntities.RAUCHFALTER.get(), p.offset(0, 1, i - 2)));
            }
            final int[] nah = {0};
            final ServerPlayer s = kreativer(h);
            s.setPos(p.getX() - 9.5, p.getY(), p.getZ() + 0.5);
            h.startSequence().thenWaitUntil(() -> {
                nah[0] = schwarm.stream().allMatch(f -> f.distanceToSqr(licht.getCenter()) < 4 * 4) ? nah[0] + 1 : 0;
                h.assertTrue(nah[0] > 20, "alle tanzen um den Glowstone");
            }).thenExecute(() -> {
                s.setPos(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
                s.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.LANTERN));
            }).thenWaitUntil(() -> h.assertTrue(schwarm.stream().filter(f -> f.distanceTo(s) < 3).count() >= 2, "zwei begleiten den Laternentraeger")).thenExecute(() -> {
                weg(h, s);
                abbauen(h, p, 12, HOCH);
                h.succeed();
            });
        });
    }

    // ---------------------------------------------------------------- Pechkraehe

    /** Gold am Boden nimmt sie mit, erlegt gibt sie es her. Kennt sie keinen Ort, legt sie den Klumpen zurueck. */
    @GameTest(template = TEMPLATE, batch = "nether_gold", timeoutTicks = 1600)
    public static void pechkraeheSammeltGold(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.NETHERRACK, 8, HOCH, true);
        sobaldGeladen(h, p, 8, () -> {
            final ServerPlayer s = ueberlebender(h, p.west(6));
            s.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
            final Pechkraehe k = setze(h, FremdeEntities.PECHKRAEHE.get(), p);
            final ItemEntity klumpen = wirf(h, p.east(3), Items.GOLD_NUGGET, 3, s);
            final ItemEntity stein = wirf(h, p.east(2), Items.COBBLESTONE, 1, null);
            final ItemEntity[] barren = new ItemEntity[1];
            h.startSequence().thenWaitUntil(() -> h.assertTrue(klumpen.getOwner() == k, "Hier gibt es keine Festung: Sie legt den Klumpen zurueck"))
                    .thenExecute(() -> {
                        h.assertTrue(klumpen.getItem().getCount() == 3 && !k.traegt() && k.ziel() == null, "und behaelt nichts");
                        barren[0] = wirf(h, p.west(3), Items.GOLD_INGOT, 2, null);
                    })
                    .thenWaitUntil(() -> h.assertTrue(k.traegt() && barren[0].isRemoved(), "hebt den Barren auf"))
                    .thenExecute(() -> {
                        h.assertTrue(stein.isAlive() && klumpen.isAlive(), "sonst nichts");
                        k.hurt(h.getLevel().damageSources().generic(), 100);
                    })
                    .thenExecuteAfter(2, () -> {
                        final int zahl = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(p).inflate(9), i -> i.getItem().is(Items.GOLD_INGOT)).stream()
                                .mapToInt(i -> i.getItem().getCount()).sum();
                        h.assertTrue(zahl == 2, "gibt die Barren wieder her: " + zahl);
                        weg(h, s);
                        abbauen(h, p, 8, HOCH);
                        h.succeed();
                    });
        });
    }

    /** Nach dem Zeigen ist Schluss, ohne Absturz. */
    @GameTest(template = TEMPLATE, batch = "nether_zeigen", timeoutTicks = 1600)
    public static void pechkraeheHoertAufZuZeigen(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.NETHERRACK, 6, HOCH, true);
        sobaldGeladen(h, p, 6, () -> {
            final ServerPlayer s = kreativer(h);
            s.setPos(p.getBottomCenter());
            // Nur jeden zweiten Tick wird geprueft, ob sie noch fuehrt. Zwei mit aufeinanderfolgenden Nummern treffen beide Faelle
            final List<Pechkraehe> beide = List.of(setze(h, FremdeEntities.PECHKRAEHE.get(), p.east(2)), setze(h, FremdeEntities.PECHKRAEHE.get(), p.west(2)));
            h.assertTrue((beide.get(0).getId() + beide.get(1).getId()) % 2 == 1, "beide Faelle");
            beide.forEach(k -> {
                k.setPersistenceRequired();
                k.fuehre(s, p.south(20));
            });
            h.startSequence().thenWaitUntil(() -> h.assertTrue(beide.stream().allMatch(Pechkraehe::zeigt), "zeigen"))
                    .thenWaitUntil(() -> h.assertTrue(beide.stream().allMatch(k -> k.isAlive() && k.ziel() == null && !k.zeigt()), "hoeren auf")).thenIdle(5).thenExecute(() -> {
                        weg(h, s);
                        abbauen(h, p, 6, HOCH);
                        h.succeed();
                    });
        });
    }

    /** Sie fliegt voraus, wartet auf ihren Gast und zeigt am Ende den Rest des Wegs. */
    @GameTest(template = TEMPLATE, batch = "nether_fuehren", timeoutTicks = 3000)
    public static void pechkraeheFuehrtUndWartet(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.NETHERRACK, 26, HOCH, true);
        sobaldGeladen(h, p, 26, () -> {
            final ServerPlayer s = kreativer(h);
            final BlockPos von = p.west(23);
            s.setPos(von.getX() + 0.5, von.getY(), von.getZ() + 0.5);
            final Pechkraehe k = setze(h, FremdeEntities.PECHKRAEHE.get(), von.east(2));
            final BlockPos ziel = p.east(60);
            k.fuehre(s, ziel);
            final boolean[] folgt = {false};
            h.onEachTick(() -> {
                if (folgt[0] && k.distanceToSqr(s) > 6 * 6)
                {
                    s.setPos(s.position().add(k.position().subtract(s.position()).multiply(1, 0, 1).normalize().scale(0.25)));
                }
            });
            h.startSequence().thenWaitUntil(() -> h.assertTrue(k.getX() - s.getX() > 10, "fliegt voraus"))
                    .thenExecuteFor(200, () -> h.assertTrue(k.distanceTo(s) < 30 && !k.zeigt(), "wartet auf ihn, Abstand " + k.distanceTo(s)))
                    .thenExecute(() -> folgt[0] = true)
                    .thenWaitUntil(() -> h.assertTrue(k.zeigt() && k.onGround(), "setzt sich und zeigt"))
                    .thenExecute(() -> {
                        final Vec3 blick = Vec3.directionFromRotation(0, k.getYRot());
                        h.assertTrue(blick.x > 0.9, "zeigt zum Ziel: " + blick);
                        h.assertTrue(k.getX() > p.getX() + 10, "war weit genug: " + (k.getX() - p.getX()));
                    })
                    .thenWaitUntil(() -> h.assertTrue(k.ziel() == null && !k.zeigt(), "danach geht sie wieder ihrer Wege"))
                    .thenExecute(() -> {
                        weg(h, s);
                        abbauen(h, p, 26, HOCH);
                        h.succeed();
                    });
        });
    }

    /** Was der Wegweiser aus dem Weltsamen errechnet, steht dort auch wirklich. */
    @GameTest(template = TEMPLATE, batch = "nether_wegweiser", timeoutTicks = 400)
    public static void wegweiserStimmt(final GameTestHelper h)
    {
        final ServerLevel n = NetherWeltTests.nether(h);
        int gefunden = 0;
        for (final BlockPos von : List.of(new BlockPos(9000, 64, 9000), new BlockPos(-7000, 64, 3000), new BlockPos(2000, 64, -12000)))
        {
            final long start = System.nanoTime();
            final BlockPos z = Wegweiser.naechstes(n, von, Wegweiser.KRAEHENZIEL, 1);
            Fremde.LOGGER.info("Wegweiser brauchte {} ms", (System.nanoTime() - start) / 1_000_000d);
            if (z == null)
            {
                continue;
            }
            // Testwelten haben keine Bauwerke, also wird es hier probeweise entworfen
            final var chunks = n.getChunkSource();
            final boolean steht = chunks.getGeneratorState().possibleStructureSets().stream().flatMap(satz -> satz.value().structures().stream())
                    .filter(e -> e.structure().is(Wegweiser.KRAEHENZIEL)).anyMatch(e -> e.structure().value().generate(n.registryAccess(), chunks.getGenerator(),
                            chunks.getGenerator().getBiomeSource(), chunks.randomState(), n.getStructureManager(), n.getSeed(), new ChunkPos(z), 0, n,
                            e.structure().value().biomes()::contains).isValid());
            h.assertTrue(steht, "In " + new ChunkPos(z) + " beginnt nichts, errechnet von " + von);
            gefunden++;
        }
        h.assertTrue(gefunden >= 2, "Im Umkreis von einem Feld liegt fast immer etwas, gefunden: " + gefunden);
        h.assertTrue(Wegweiser.naechstes(h.getLevel(), BlockPos.ZERO, Wegweiser.KRAEHENZIEL, 1) == null, "in der Oberwelt nicht");
        h.succeed();
    }

    // ---------------------------------------------------------------- Buesser

    /** Wer schleichend mitgeht, den fuehren sie, legen die Steine nieder und hinterlassen ein Mal. Am selben Tag kein zweites. */
    @GameTest(template = TEMPLATE, batch = "nether_buesser", timeoutTicks = 6000)
    public static void buesserFuehrenZumMal(final GameTestHelper h)
    {
        final int r = 22;
        final BlockPos p = plattform(h, 20, Blocks.NETHERRACK, r, HOCH, true);
        unbewohnt(h, p);
        sobaldGeladen(h, p, r, () -> {
            final List<Buesser> zug = new ArrayList<>();
            for (int i = 0; i < 4; i++)
            {
                zug.add(setze(h, FremdeEntities.BUESSER.get(), p.east(i * 2)));
            }
            zug.get(3).stein(false);
            final ServerPlayer s = kreativer(h);
            s.setShiftKeyDown(false);
            h.onEachTick(() -> {
                final Buesser erster = zug.getFirst().erster();
                s.setPos(erster.getX() + 2, p.getY(), erster.getZ());
            });
            final BlockPos[] mal = new BlockPos[1];
            h.startSequence()
                    .thenExecuteFor(Buesser.MIT + 40, () -> h.assertTrue(zug.getFirst().gast() == null, "Wer aufrecht geht, den beachten sie nicht"))
                    .thenExecute(() -> s.setShiftKeyDown(true))
                    .thenWaitUntil(() -> h.assertTrue(zug.stream().allMatch(b -> b.gast() == s), "alle fuehren ihn"))
                    .thenWaitUntil(() -> {
                        h.assertTrue(zug.stream().allMatch(Buesser::kniet), "alle knien, Schritte: " + zug.getFirst().erster().position());
                        mal[0] = zug.getFirst().mal();
                    })
                    .thenWaitUntil(() -> h.assertTrue(h.getLevel().getBlockState(mal[0]).getBlock() instanceof BuessermalBlock, "das Mal steht"))
                    .thenExecute(() -> {
                        h.assertTrue(zug.stream().noneMatch(Buesser::stein), "alle Steine sind niedergelegt");
                        zug.forEach(b -> b.stein(true));
                        h.assertFalse(zug.getFirst().darf(s), "am selben Spieltag kein zweites");
                        final ServerLevel l = h.getLevel();
                        l.getBlockState(mal[0]).useWithoutItem(l, s, new net.minecraft.world.phys.BlockHitResult(mal[0].getCenter(), net.minecraft.core.Direction.UP, mal[0], false));
                        h.assertTrue(l.getBlockState(mal[0]).isAir(), "geoeffnet zerfaellt es");
                        final List<ItemEntity> fund = l.getEntitiesOfClass(ItemEntity.class, new AABB(mal[0]).inflate(3));
                        h.assertTrue(fund.stream().anyMatch(i -> i.getItem().is(FremdeItems.BUSSSTEIN.get())) && fund.size() >= 4, "ein Bussstein und mehr: " + fund);
                    })
                    .thenWaitUntil(() -> h.assertTrue(zug.stream().noneMatch(Buesser::kniet), "stehen wieder auf"))
                    .thenExecute(() -> {
                        weg(h, s);
                        abbauen(h, p, r, HOCH);
                        h.succeed();
                    });
        });
    }

    /** Sie gehen hintereinander, nicht im Haufen. */
    @GameTest(template = TEMPLATE, batch = "nether_zug", timeoutTicks = 1600)
    public static void buesserGehenInEinerReihe(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.NETHERRACK, 16, HOCH, true);
        sobaldGeladen(h, p, 16, () -> {
            final List<Buesser> zug = new ArrayList<>();
            for (int i = 0; i < 4; i++)
            {
                zug.add(setze(h, FremdeEntities.BUESSER.get(), p.offset(i % 2 * 3, 0, i / 2 * 3)));
            }
            final int[] gut = {0};
            h.startSequence().thenWaitUntil(() -> {
                final List<Buesser> r = zug.stream().sorted(java.util.Comparator.comparing(b -> b.getUUID())).toList();
                boolean reihe = r.stream().allMatch(b -> b.erster() == r.getFirst());
                for (int i = 1; i < r.size(); i++)
                {
                    reihe &= r.get(i).distanceTo(r.get(i - 1)) < 4;
                }
                gut[0] += reihe && r.getFirst().distanceTo(r.getLast()) > 4 ? 1 : 0;
                h.assertTrue(gut[0] > 60, "eine Reihe, " + gut[0]);
            }).thenExecute(() -> {
                abbauen(h, p, 16, HOCH);
                h.succeed();
            });
        });
    }

    /** Wer einen schlaegt, traegt dessen Last: langsamer und kein Sprinten. Gegenwehr gibt es nicht. */
    @GameTest(template = TEMPLATE, batch = "nether_last", timeoutTicks = 600)
    public static void buesserGebenIhreLastWeiter(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.NETHERRACK, 6, HOCH, true);
        sobaldGeladen(h, p, 6, () -> {
            final Buesser b = setze(h, FremdeEntities.BUESSER.get(), p);
            final ServerPlayer s = ueberlebender(h, p.east(3));
            final double tempo = s.getAttributeValue(Attributes.MOVEMENT_SPEED);
            b.hurt(h.getLevel().damageSources().playerAttack(s), 2);
            h.assertTrue(s.hasEffect(FremdeEffekte.BUSSLAST) && !b.stein(), "Der Stein wechselt den Traeger");
            h.assertTrue(s.getAttributeValue(Attributes.MOVEMENT_SPEED) < tempo, "langsamer");
            s.setSprinting(true);
            s.removeEffect(FremdeEffekte.BUSSLAST);
            gesund(b);
            b.hurt(h.getLevel().damageSources().playerAttack(s), 2);
            h.assertFalse(s.hasEffect(FremdeEffekte.BUSSLAST), "Ohne Stein gibt es nichts weiterzugeben");
            s.addEffect(new net.minecraft.world.effect.MobEffectInstance(FremdeEffekte.BUSSLAST, 200));
            // Testspieler ticken nicht von selbst
            s.doTick();
            h.assertFalse(s.isSprinting(), "kein Sprinten");
            h.startSequence().thenExecuteAfter(40, () -> {
                h.assertTrue(b.getTarget() == null && s.getHealth() == s.getMaxHealth(), "wehrt sich nicht");
                weg(h, s);
                abbauen(h, p, 6, HOCH);
                h.succeed();
            });
        });
    }

    // ---------------------------------------------------------------- Heimat

    private static Set<String> arten(final GameTestHelper h, final int ring, final ResourceKey<Biome> biom, final Spawner.Lage lage)
    {
        final Set<String> aus = new TreeSet<>();
        final var u = new Spawner.Umstaende(ring, Stufe.STILL, 0, null, SpawnerTests.biom(h, biom), lage, 0, false);
        for (double wurf = 0; wurf < 1; wurf += 0.01)
        {
            final var def = Spawner.auswahl(NetherWeltTests.nether(h), u, 0, wurf);
            if (def != null)
            {
                aus.add(def.entity().getPath());
            }
        }
        return aus;
    }

    /** Die Tabelle aus Abschnitt 5 der Planung. */
    @GameTest(template = TEMPLATE, batch = "nether_heimat")
    public static void heimatDesNethervolks(final GameTestHelper h)
    {
        final var boden = Spawner.Lage.NETHERBODEN;
        final var ufer = Spawner.Lage.LAVAUFER;
        final Set<String> eins = arten(h, 1, Biomes.NETHER_WASTES, ufer);
        h.assertTrue(eins.containsAll(Set.of("schlackenkroete")), "am Ufer in Ring 1: " + eins);
        h.assertFalse(arten(h, 1, Biomes.NETHER_WASTES, boden).contains("schlackenkroete"), "abseits der Lava keine Kroete");
        h.assertFalse(arten(h, 1, Biomes.CRIMSON_FOREST, ufer).contains("schlackenkroete"), "im Karmesinwald keine Kroete");
        h.assertTrue(arten(h, 1, Biomes.WARPED_FOREST, boden).contains("pechkraehe"), "Pechkraehe im Wirrwald");
        h.assertFalse(arten(h, 1, Biomes.SOUL_SAND_VALLEY, boden).contains("pechkraehe"), "keine im Seelensandtal");
        for (final String s : List.of("klagewurz", "rauchfalter", "buesser"))
        {
            h.assertFalse(arten(h, 1, Biomes.SOUL_SAND_VALLEY, boden).contains(s), s + " erst ab Ring 2");
            h.assertTrue(arten(h, 2, Biomes.SOUL_SAND_VALLEY, boden).contains(s), s + " fehlt in Ring 2");
        }
        h.assertFalse(arten(h, 2, Biomes.BASALT_DELTAS, boden).contains("klagewurz"), "keine Klagewurz in den Basaltdeltas");
        h.succeed();
    }
}
