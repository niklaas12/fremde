package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.BovistpulverGeschoss;
import fantasyserver.fremde.entity.Dornling;
import fantasyserver.fremde.entity.Flimmergeist;
import fantasyserver.fremde.entity.Fluesterer;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Glutmade;
import fantasyserver.fremde.entity.Glutschakal;
import fantasyserver.fremde.entity.Grabwuehler;
import fantasyserver.fremde.entity.Grundhuene;
import fantasyserver.fremde.entity.Irrlicht;
import fantasyserver.fremde.entity.Knochensammler;
import fantasyserver.fremde.entity.Moorgaenger;
import fantasyserver.fremde.entity.Riese;
import fantasyserver.fremde.entity.Sandlaeufer;
import fantasyserver.fremde.entity.Schneegeist;
import fantasyserver.fremde.entity.SchwebeWesen;
import fantasyserver.fremde.entity.Tiefenschleicher;
import fantasyserver.fremde.entity.Weidenmutter;
import fantasyserver.fremde.inhalt.FremdeEffekte;
import fantasyserver.fremde.spawn.Ruhe;
import fantasyserver.fremde.spawn.Spawner;
import fantasyserver.fremde.zivil.Zivilisation;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.kreativer;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.setze;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.starr;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.weg;

/**
 * Verhalten der Monster, Geister und Riesen. Tests mit Spielern haben einen eigenen Batch: Der Fluesterer spuert Spieler auch durch
 * Waende und liesse sonst von seinem Schwein ab.
 */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class VerhaltenMonsterTests
{
    private static final String TEMPLATE = "leer";
    private static final String BATCH = "verhalten_monster";
    private static final String BATCH_SPIELER = "verhalten_monster_spieler";
    private static final String BATCH_SIEDLUNG = "verhalten_monster_siedlung";

    /** Wie {@code setze}, mit gerader oder ungerader Kennung: Goals laufen nur, wenn tickCount + Kennung gerade ist. */
    private static <T extends Mob> T mitKennung(final GameTestHelper h, final EntityType<T> typ, final BlockPos p, final boolean ungerade)
    {
        T e = typ.create(h.getLevel());
        while ((e.getId() % 2 != 0) != ungerade)
        {
            e = typ.create(h.getLevel());
        }
        e.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 0, 0);
        e.setPersistenceRequired();
        h.getLevel().addFreshEntity(e);
        return e;
    }

    private static ItemEntity lege(final GameTestHelper h, final Item was, final BlockPos p)
    {
        final ItemEntity e = new ItemEntity(h.getLevel(), p.getX() + 0.5, p.getY(), p.getZ() + 0.5, new ItemStack(was), 0, 0, 0);
        h.getLevel().addFreshEntity(e);
        return e;
    }

    private static double winkel(final Entity um, final Entity wer)
    {
        return Math.atan2(wer.getZ() - um.getZ(), wer.getX() - um.getX());
    }

    // ---------------------------------------------------------------- Schwebende Geister

    /** Kommt heran und kreist um das Ziel, statt auf der Stelle zu stehen. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 500)
    public static void schneegeistUmkreist(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 10, Blocks.STONE, 7, 6, true);
        sobaldGeladen(h, p, 10, () -> {
            final Schneegeist g = setze(h, FremdeEntities.SCHNEEGEIST.get(), p.west(5));
            final Pig schwein = starr(h, EntityType.PIG, p);
            schwein.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.LEATHER_BOOTS));
            g.setTarget(schwein);
            final double[] stand = new double[2];
            h.startSequence()
                    .thenWaitUntil(() -> h.assertTrue(g.distanceTo(schwein) < 4, "kommt heran: " + g.distanceTo(schwein)))
                    .thenExecute(() -> stand[0] = winkel(schwein, g))
                    .thenExecuteFor(150, () -> {
                        final double jetzt = winkel(schwein, g);
                        stand[1] += Mth.wrapDegrees(Math.toDegrees(jetzt - stand[0]));
                        stand[0] = jetzt;
                    })
                    .thenExecute(() -> {
                        h.assertTrue(Math.abs(stand[1]) > 90, "kreist um das Ziel, kam nur " + Math.round(stand[1]) + " Grad weit");
                        h.assertTrue(g.distanceTo(schwein) <= Schneegeist.FROST_RADIUS, "bleibt in Reichweite: " + g.distanceTo(schwein));
                        abbauen(h, p, 7, 6);
                    })
                    .thenSucceed();
        });
    }

    /** Nach {@link SchwebeWesen#ZORN_TICKS} ist der Angreifer vergessen, und er kehrt nicht als Ziel zurueck. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = SchwebeWesen.ZORN_TICKS + 200)
    public static void schwebendeVergessenDenAngreifer(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 30, Blocks.STONE, 6, 5, true);
        sobaldGeladen(h, p, 9, () -> {
            final Schneegeist g = setze(h, FremdeEntities.SCHNEEGEIST.get(), p.west(3));
            final Pig schwein = starr(h, EntityType.PIG, p.east(1));
            schwein.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.LEATHER_BOOTS));
            h.startSequence()
                    .thenIdle(5)
                    .thenExecute(() -> g.hurt(h.getLevel().damageSources().mobAttack(schwein), 1f))
                    .thenWaitUntil(() -> h.assertTrue(g.getTarget() == schwein && g.zorn() > 0, "gereizt"))
                    .thenWaitUntil(() -> h.assertTrue(g.getTarget() == null, "noch gereizt"))
                    .thenExecuteFor(20, () -> h.assertTrue(g.getTarget() == null, "Ziel kehrt nach dem Zorn zurueck"))
                    .thenExecute(() -> {
                        h.assertTrue(schwein.isAlive(), "das Schwein lebt noch");
                        abbauen(h, p, 6, 5);
                    })
                    .thenSucceed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 300)
    public static void flimmergeistHitztNichtDurchWaende(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 50, Blocks.STONE, 4, 4, true);
        sobaldGeladen(h, p, 7, () -> {
            wand(h, p, Blocks.STONE);
            final Flimmergeist g = setze(h, FremdeEntities.FLIMMERGEIST.get(), p.west(1));
            final Pig schwein = starr(h, EntityType.PIG, p.east(1));
            g.setTarget(schwein);
            h.startSequence()
                    .thenExecuteFor(40, () -> h.assertTrue(schwein.getHealth() == schwein.getMaxHealth(), "Hitzestoss durch die Wand"))
                    .thenExecute(() -> wand(h, p, Blocks.AIR))
                    .thenWaitUntil(() -> h.assertTrue(schwein.getHealth() < schwein.getMaxHealth(), "Hitzestoss bei freier Sicht"))
                    .thenExecute(() -> abbauen(h, p, 4, 4))
                    .thenSucceed();
        });
    }

    /** Trennt die Kammer (r 4, Hoehe 4) in zwei Haelften. */
    private static void wand(final GameTestHelper h, final BlockPos p, final Block aus)
    {
        for (int dz = -3; dz <= 3; dz++)
        {
            for (int dy = 0; dy < 4; dy++)
            {
                h.getLevel().setBlock(p.offset(0, dy, dz), aus.defaultBlockState(), 2);
            }
        }
    }

    // ---------------------------------------------------------------- Sammeln und Fressen

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 300)
    public static void knochensammlerSammeltMitUngeraderKennung(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 70, Blocks.STONE, 6, 3, true);
        sobaldGeladen(h, p, 9, () -> {
            final Knochensammler k = mitKennung(h, FremdeEntities.KNOCHENSAMMLER.get(), p.west(3), true);
            k.setzeNest(null);
            lege(h, Items.STICK, p.east(2));
            h.startSequence()
                    .thenWaitUntil(() -> h.assertTrue(k.beute().size() == 1, "hebt den Stock auf"))
                    .thenExecute(() -> abbauen(h, p, 6, 3))
                    .thenSucceed();
        });
    }

    /** Der naehere Gegenstand ist eingemauert: Nach einer Weile laesst er davon ab und nimmt den anderen. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 600)
    public static void knochensammlerGibtUnerreichbaresAuf(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 90, Blocks.STONE, 7, 4, true);
        sobaldGeladen(h, p, 10, () -> {
            final BlockPos zelle = p.west(1);
            for (final BlockPos q : BlockPos.betweenClosed(zelle.offset(-1, 0, -1), zelle.offset(1, 1, 1)))
            {
                if (!q.equals(zelle))
                {
                    h.getLevel().setBlock(q, Blocks.STONE.defaultBlockState(), 2);
                }
            }
            final Knochensammler k = mitKennung(h, FremdeEntities.KNOCHENSAMMLER.get(), p.west(5), false);
            k.setzeNest(null);
            final ItemEntity drin = lege(h, Items.STICK, zelle);
            final ItemEntity frei = lege(h, Items.BONE, p.east(5));
            h.startSequence()
                    .thenWaitUntil(() -> h.assertTrue(!frei.isAlive() && k.beute().size() == 1, "nimmt den erreichbaren Knochen"))
                    .thenExecute(() -> {
                        h.assertTrue(drin.isAlive(), "der eingemauerte Stock liegt noch da");
                        abbauen(h, p, 7, 4);
                    })
                    .thenSucceed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 300)
    public static void grabwuehlerFrisstMitUngeraderKennung(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 110, Blocks.STONE, 6, 3, true);
        sobaldGeladen(h, p, 9, () -> {
            final Grabwuehler g = mitKennung(h, FremdeEntities.GRABWUEHLER.get(), p.west(3), true);
            final ItemEntity fleisch = lege(h, Items.PORKCHOP, p.east(2));
            h.startSequence()
                    .thenWaitUntil(() -> h.assertTrue(!fleisch.isAlive() && g.isAlive(), "frisst das Fleisch"))
                    .thenExecute(() -> abbauen(h, p, 6, 3))
                    .thenSucceed();
        });
    }

    // ---------------------------------------------------------------- Hinterhalt

    /** Im Wasser gespawnt lauert er sofort. Nimmt die Weidenmutter ein Ziel, taucht das lauernde Gefolge auf und hilft. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void moorgaengerLauertUndHilft(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 130, Blocks.STONE, 4, 7, true);
        for (final BlockPos q : BlockPos.betweenClosed(p.offset(-3, 0, -3), p.offset(3, 1, 3)))
        {
            h.getLevel().setBlock(q, Blocks.WATER.defaultBlockState(), 2);
        }
        sobaldGeladen(h, p, 7, () -> {
            final Mob mob = Spawner.spawne(h.getLevel(), FremdeEntities.MOORGAENGER.get(), p.above(), MobSpawnType.EVENT);
            h.assertTrue(mob instanceof Moorgaenger, "spawnt im Wasser");
            final Moorgaenger m = (Moorgaenger) mob;
            m.setPersistenceRequired();
            h.assertTrue(m.lauert(), "lauert schon beim Spawn");
            final Weidenmutter w = starr(h, FremdeEntities.WEIDENMUTTER.get(), p.offset(2, 2, 0));
            final Pig schwein = starr(h, EntityType.PIG, p.offset(-2, 2, 0));
            w.setTarget(schwein);
            h.assertTrue(!m.lauert() && m.getTarget() == schwein, "taucht auf und greift mit an");
            abbauen(h, p, 4, 7);
            h.succeed();
        });
    }

    /** Wird der Sand unter Eingegrabenen ersetzt, bleiben sie nicht fuer immer liegen. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void eingegrabeneBrauchenBoden(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 150, Blocks.TERRACOTTA, 4, 3, true);
        sobaldGeladen(h, p, 7, () -> {
            final Sandlaeufer s = setze(h, FremdeEntities.SANDLAEUFER.get(), p.west(2));
            final Glutmade m = setze(h, FremdeEntities.GLUTMADE.get(), p.east(2));
            s.eingraben();
            m.eingraben();
            h.startSequence()
                    .thenExecuteFor(30, () -> h.assertTrue(s.eingegraben() && m.eingegraben(), "auf Terrakotta bleiben sie eingegraben"))
                    .thenExecute(() -> {
                        for (final BlockPos q : BlockPos.betweenClosed(p.offset(-4, -1, -4), p.offset(4, -1, 4)))
                        {
                            h.getLevel().setBlock(q, Blocks.STONE.defaultBlockState(), 2);
                        }
                    })
                    .thenWaitUntil(() -> h.assertTrue(!s.eingegraben() && !m.eingegraben(), "ohne grabbaren Boden kommen sie heraus"))
                    .thenExecute(() -> abbauen(h, p, 4, 3))
                    .thenSucceed();
        });
    }

    /** Ein Kreativer steht naeher: Der Hinterhalt gilt trotzdem dem Spieler dahinter. */
    @GameTest(template = TEMPLATE, batch = BATCH_SPIELER, timeoutTicks = 200)
    public static void kreativeVerdeckenKeinenHinterhalt(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 10, Blocks.TERRACOTTA, 6, 3, true);
        sobaldGeladen(h, p, 9, () -> {
            final ServerPlayer k = kreativer(h);
            k.moveTo(p.getX() - 1.5, p.getY(), p.getZ() + 0.5, 0, 0);
            final ServerPlayer s = ueberlebender(h, p.east(4));
            final Sandlaeufer l = setze(h, FremdeEntities.SANDLAEUFER.get(), p);
            l.eingraben();
            h.startSequence()
                    .thenWaitUntil(() -> h.assertTrue(!l.eingegraben(), "bricht hervor"))
                    .thenExecute(() -> {
                        h.assertTrue(l.getTarget() == s, "und greift den Ueberlebenden an");
                        weg(h, k);
                        weg(h, s);
                        abbauen(h, p, 6, 3);
                    })
                    .thenSucceed();
        });
    }

    // ---------------------------------------------------------------- Ziel vergessen

    /** Der Blinde verliert die Spur des Angreifers hinter der Mauer, und das Ziel kehrt nicht zurueck. */
    @GameTest(template = TEMPLATE, batch = BATCH_SPIELER, timeoutTicks = 400)
    public static void tiefenschleicherVerliertDieSpur(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 30, Blocks.STONE, 8, 3, true);
        sobaldGeladen(h, p, 11, () -> {
            for (final BlockPos q : BlockPos.betweenClosed(p.offset(0, 0, -7), p.offset(0, 2, 7)))
            {
                h.getLevel().setBlock(q, Blocks.STONE.defaultBlockState(), 2);
            }
            final ServerPlayer s = ueberlebender(h, p.west(7));
            final Tiefenschleicher t = setze(h, FremdeEntities.TIEFENSCHLEICHER.get(), p.east(3));
            h.startSequence()
                    .thenIdle(5)
                    .thenExecute(() -> t.hurt(h.getLevel().damageSources().playerAttack(s), 1f))
                    .thenWaitUntil(() -> h.assertTrue(t.getTarget() == s, "wehrt sich"))
                    .thenWaitUntil(() -> h.assertTrue(t.getTarget() == null, "verliert die Spur"))
                    .thenExecuteFor(20, () -> h.assertTrue(t.getTarget() == null, "Ziel kehrt zurueck"))
                    .thenExecute(() -> {
                        weg(h, s);
                        abbauen(h, p, 8, 3);
                    })
                    .thenSucceed();
        });
    }

    /** Auch nach dem Ende der Benebelung bleibt das Ziel vergessen. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void bovistpulverLaesstVergessen(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 170, Blocks.STONE, 5, 4, true);
        sobaldGeladen(h, p, 8, () -> {
            final Dornling d = setze(h, FremdeEntities.DORNLING.get(), p.west(3));
            final Pig schwein = starr(h, EntityType.PIG, p.east(3));
            h.startSequence()
                    .thenIdle(5)
                    .thenExecute(() -> d.hurt(h.getLevel().damageSources().mobAttack(schwein), 1f))
                    .thenWaitUntil(() -> h.assertTrue(d.getTarget() == schwein, "wehrt sich"))
                    .thenExecute(() -> {
                        h.assertTrue(BovistpulverGeschoss.wolke(h.getLevel(), d.position()) >= 1 && d.hasEffect(FremdeEffekte.BENEBELT), "benebelt");
                        d.removeEffect(FremdeEffekte.BENEBELT);
                    })
                    .thenExecuteFor(20, () -> h.assertTrue(d.getTarget() == null, "Ziel kehrt nach der Wolke zurueck"))
                    .thenExecute(() -> abbauen(h, p, 5, 4))
                    .thenSucceed();
        });
    }

    // ---------------------------------------------------------------- Einzelne Arten

    /** Er steht vor dem Schwein, geht aber erst herum und fluestert in dessen Ruecken. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 400)
    public static void fluestererKommtVonHinten(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 190, Blocks.STONE, 8, 3, true);
        sobaldGeladen(h, p, 11, () -> {
            final Pig schwein = starr(h, EntityType.PIG, p);
            schwein.setYHeadRot(0);
            schwein.setYBodyRot(0);
            // Blick nach Sueden, der Fluesterer kommt von dort
            final Fluesterer f = setze(h, FremdeEntities.FLUESTERER.get(), p.south(5));
            f.setTarget(schwein);
            h.startSequence()
                    .thenWaitUntil(() -> h.assertTrue(schwein.hasEffect(MobEffects.CONFUSION), "fluestert"))
                    .thenExecute(() -> {
                        h.assertTrue(f.getZ() < schwein.getZ() + 0.5, "fluestert von vorn: " + (f.getZ() - schwein.getZ()));
                        abbauen(h, p, 8, 3);
                    })
                    .thenSucceed();
        });
    }

    /** Das Licht schwebt auf Brusthoehe: Wer hineinlaeuft, loescht es. */
    @GameTest(template = TEMPLATE, batch = BATCH_SPIELER, timeoutTicks = 200)
    public static void irrlichtVerlischtBeiBeruehrung(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 50, Blocks.STONE, 4, 4, true);
        sobaldGeladen(h, p, 7, () -> {
            final ServerPlayer s = ueberlebender(h, p);
            final Irrlicht nah = starr(h, FremdeEntities.IRRLICHT.get(), p.above());
            nah.moveTo(p.getX() + 0.5, p.getY() + 1.5, p.getZ() + 0.5, 0, 0);
            final Irrlicht daneben = starr(h, FremdeEntities.IRRLICHT.get(), p.offset(2, 1, 0));
            h.startSequence()
                    .thenWaitUntil(() -> h.assertTrue(nah.isRemoved(), "verlischt bei Beruehrung"))
                    .thenExecute(() -> {
                        h.assertTrue(daneben.isAlive(), "ohne Beruehrung nicht");
                        weg(h, s);
                        abbauen(h, p, 4, 4);
                    })
                    .thenSucceed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void glutschakalRueckzugInEchtenTicks(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 210, Blocks.STONE, 4, 3, true);
        sobaldGeladen(h, p, 7, () -> {
            final Glutschakal s = setze(h, FremdeEntities.GLUTSCHAKAL.get(), p);
            final Pig schwein = starr(h, EntityType.PIG, p.east(1));
            h.assertTrue(s.doHurtTarget(schwein), "beisst");
            final int anfang = s.rueckzug();
            h.startSequence()
                    .thenIdle(10)
                    .thenExecute(() -> {
                        final int vergangen = anfang - s.rueckzug();
                        h.assertTrue(vergangen >= 9 && vergangen <= 11, "zaehlt jeden Tick, in 10 Ticks waren es " + vergangen);
                        abbauen(h, p, 4, 3);
                    })
                    .thenSucceed();
        });
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void grundhueneAusDemEiIstWach(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 230, Blocks.STONE, 5, 5, true);
        sobaldGeladen(h, p, 8, () -> {
            final Grundhuene g = FremdeEntities.GRUNDHUENE.get().create(h.getLevel());
            g.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 0, 0);
            EventHooks.finalizeMobSpawn(g, h.getLevel(), h.getLevel().getCurrentDifficultyAt(p), MobSpawnType.SPAWN_EGG, null);
            h.getLevel().addFreshEntity(g);
            h.startSequence()
                    .thenExecuteFor(20, () -> h.assertFalse(g.schlaeft(), "aus dem Spawn-Ei schlaeft er nicht gleich ein"))
                    .thenExecute(() -> g.setzeWach(1))
                    .thenWaitUntil(() -> {
                        // Mit Ziel bliebe er wach: Spieler anderer Tests koennen in seiner Naehe stehen
                        g.setTarget(null);
                        h.assertTrue(g.schlaeft(), "nach der Wachzeit schlaeft er ein");
                    })
                    .thenExecute(() -> abbauen(h, p, 5, 5))
                    .thenSucceed();
        });
    }

    // ---------------------------------------------------------------- Ruhe fuer Bauende

    /** Genug Werkbaenke, Faesser und Lagerfeuer fuer einen bewohnten Ort, alle im Chunk von {@code p}. */
    private static List<BlockPos> siedlung(final GameTestHelper h, final BlockPos p)
    {
        final List<BlockPos> orte = new ArrayList<>();
        for (int i = 0; i < 24; i++)
        {
            final BlockPos q = new BlockPos((p.getX() & ~15) + i % 16, p.getY() + i / 16, (p.getZ() & ~15) + 8);
            final Block b = i < 8 ? Blocks.CRAFTING_TABLE : i < 20 ? Blocks.BARREL : Blocks.CAMPFIRE;
            h.getLevel().setBlock(q, b.defaultBlockState(), 2);
            Zivilisation.geaendert(h.getLevel(), q);
            orte.add(q);
        }
        return orte;
    }

    /** An bewohnten Orten laesst der Riese von Spielern ab, und Laerm weckt den Grundhuenen nur. Ein Treffer reizt ihn auch dort. */
    @GameTest(template = TEMPLATE, batch = BATCH_SIEDLUNG, timeoutTicks = 200)
    public static void riesenLassenBauendeInRuhe(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 10, Blocks.STONE, 8, 8, true);
        sobaldGeladen(h, p, 12, () -> {
            final List<BlockPos> lager = siedlung(h, p.above(11));
            final double grad = Zivilisation.grad(h.getLevel(), p);
            h.assertTrue(Ruhe.bewohnt(grad), "Testort ist bewohnt: " + grad);
            final ServerPlayer s = ueberlebender(h, p.south(6));
            s.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 4));

            final Grundhuene g = starr(h, FremdeEntities.GRUNDHUENE.get(), p);
            g.einschlafen();
            g.aufwachen(s);
            h.assertTrue(!g.schlaeft() && g.getTarget() == null, "Laerm weckt ihn, er greift aber nicht an");
            g.einschlafen();
            g.hurt(h.getLevel().damageSources().playerAttack(s), 1f);
            h.assertTrue(!g.schlaeft() && g.getTarget() == s, "ein Treffer reizt ihn");
            g.discard();

            final Riese riese = setze(h, FremdeEntities.RIESE.get(), p);
            riese.setTarget(s);
            h.startSequence()
                    .thenIdle(5)
                    .thenExecute(() -> {
                        h.assertTrue(s.isAlive() && riese.getTarget() == null, "der Riese laesst von ihm ab");
                        for (final BlockPos q : lager)
                        {
                            h.getLevel().setBlock(q, Blocks.AIR.defaultBlockState(), 2);
                            Zivilisation.geaendert(h.getLevel(), q);
                        }
                        weg(h, s);
                        abbauen(h, p, 8, 8);
                    })
                    .thenSucceed();
        });
    }
}
