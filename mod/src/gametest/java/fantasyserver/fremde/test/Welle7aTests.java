package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.ausruestung.Ausruestung;
import fantasyserver.fremde.drache.Lager;
import fantasyserver.fremde.drache.LagerDaten;
import fantasyserver.fremde.drache.Schulter;
import fantasyserver.fremde.drache.SchuppentotemBlock;
import fantasyserver.fremde.entity.Flugdrache;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Glutsalamander;
import fantasyserver.fremde.entity.Schuppenaeltester;
import fantasyserver.fremde.entity.Schuppling;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.GlutfeuerBlock;
import fantasyserver.fremde.spawn.Spawner;
import fantasyserver.fremde.welt.FremdeDaten;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.UUID;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.ohneKrit;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.setze;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.starr;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.weg;

/**
 * Welle 7a: Drachen, die kleinen Arten (docs/fremde/12-drachen.md). Lager halten 128 Bloecke Abstand voneinander: Jeder Test, der eines
 * errichtet, liegt deshalb in einem Batch fuer sich.
 */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class Welle7aTests
{
    private static final String TEMPLATE = "leer";
    private static final String BATCH = "welle7a";
    private static final String BATCH_KLETTERN = "welle7a_klettern";
    private static final String BATCH_LAGER = "welle7a_lager";
    private static final String BATCH_GROLL = "welle7a_groll";
    private static final String BATCH_TAUSCH = "welle7a_tausch";
    private static final String BATCH_SALAMANDER = "welle7a_salamander";

    private static void stamm(final ServerLevel l, final BlockPos fuss, final int hoehe)
    {
        for (int i = 0; i < hoehe; i++)
        {
            l.setBlock(fuss.above(i), Blocks.OAK_LOG.defaultBlockState(), 2);
        }
    }

    private static Flugdrache zahm(final GameTestHelper h, final BlockPos p, final ServerPlayer s)
    {
        final Flugdrache f = setze(h, FremdeEntities.FLUGDRACHE.get(), p);
        f.tame(s);
        return f;
    }

    private static void aufsteigen(final GameTestHelper h, final Flugdrache f, final ServerPlayer s)
    {
        s.setShiftKeyDown(true);
        f.mobInteract(s, InteractionHand.MAIN_HAND);
        s.setShiftKeyDown(false);
        h.assertTrue(f.getVehicle() == s && Schulter.auf(s) == f, "sitzt auf der Schulter");
    }

    /** Frisch angemeldete Spieler nehmen 60 Ticks lang keinen Schaden: Ohne das Warten waere jede Pruefung auf keinen Schaden wertlos. */
    private static void verwundbar(final GameTestHelper h, final ServerPlayer s)
    {
        h.assertTrue(s.tickCount > 62, "noch geschuetzt");
    }

    // ---------------------------------------------------------------- Flugdrache

    /** Er haftet still am Stamm, gleitet dann davon, sinkt langsam und landet unverletzt. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 400)
    public static void flugdracheGleitet(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 10, Blocks.STONE, 14, 11, true);
        sobaldGeladen(h, p, 16, () -> {
            stamm(h.getLevel(), p.west(11), 10);
            final Flugdrache f = setze(h, FremdeEntities.FLUGDRACHE.get(), p.west(10).above(6));
            f.hafte(Direction.WEST, 30);
            final double[] sinken = {0};
            h.onEachTick(() -> sinken[0] = f.gleitet() ? Math.min(sinken[0], f.getDeltaMovement().y) : sinken[0]);
            h.startSequence().thenIdle(15).thenExecute(() -> {
                h.assertTrue(f.haltung() == Flugdrache.HAFTET, "haftet noch");
                h.assertTrue(Math.abs(f.getY() - p.getY() - 6) < 0.05, "ruehrt sich nicht: " + f.getY());
            }).thenWaitUntil(() -> h.assertTrue(f.gleitet(), "gleitet los")).thenWaitUntil(() -> h.assertTrue(f.onGround() && !f.gleitet(), "gelandet")).thenExecute(() -> {
                h.assertTrue(f.position().distanceTo(Vec3.atBottomCenterOf(p.west(10))) > 6, "weit geglitten: " + f.position());
                h.assertTrue(sinken[0] > -0.2, "sinkt langsam: " + sinken[0]);
                h.assertTrue(f.getHealth() == f.getMaxHealth(), "unverletzt");
                abbauen(h, p, 14, 11);
                h.succeed();
            });
        });
    }

    /** Ein wilder klettert von selbst einen Stamm hinauf und haftet oben. */
    @GameTest(template = TEMPLATE, batch = BATCH_KLETTERN, timeoutTicks = 2400)
    public static void flugdracheKlettert(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 10, Blocks.STONE, 8, 9, true);
        sobaldGeladen(h, p, 10, () -> {
            for (final BlockPos s : List.of(p.offset(-4, 0, -4), p.offset(0, 0, -4), p.offset(4, 0, -4), p.offset(-4, 0, 0), p.offset(4, 0, 0),
                    p.offset(-4, 0, 4), p.offset(0, 0, 4), p.offset(4, 0, 4)))
            {
                stamm(h.getLevel(), s, 7);
            }
            // Nachts schlaeft er
            final long zeit = h.getLevel().getDayTime();
            h.getLevel().setDayTime(6000);
            final Flugdrache f = setze(h, FremdeEntities.FLUGDRACHE.get(), p);
            h.startSequence().thenWaitUntil(() -> h.assertTrue(f.haltung() == Flugdrache.HAFTET && f.getY() > p.getY() + 3, "oben am Stamm")).thenExecute(() -> {
                h.getLevel().setDayTime(zeit);
                abbauen(h, p, 8, 9);
                h.succeed();
            });
        });
    }

    /** Wer nicht schleicht, erschreckt ihn. Schleichende, Futter in der Hand und Besitzer nicht. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void flugdracheErschrickt(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 40, Blocks.STONE, 8, 9, true);
        sobaldGeladen(h, p, 10, () -> {
            stamm(h.getLevel(), p.west(5), 8);
            final Flugdrache f = setze(h, FremdeEntities.FLUGDRACHE.get(), p.west(4).above(2));
            f.hafte(Direction.WEST, 2000);
            final ServerPlayer s = ueberlebender(h, p.west(2));
            s.setShiftKeyDown(true);
            h.assertFalse(f.erschreckt(s), "schleicht");
            h.startSequence().thenIdle(20).thenExecute(() -> {
                h.assertTrue(f.haltung() == Flugdrache.HAFTET, "bleibt haengen");
                s.setShiftKeyDown(false);
                s.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SPIDER_EYE));
                h.assertFalse(f.erschreckt(s), "Futter");
                s.getInventory().clearContent();
                h.assertTrue(f.erschreckt(s), "erschreckt");
            }).thenWaitUntil(() -> h.assertTrue(f.haltung() == Flugdrache.FREI, "springt ab")).thenExecute(() -> {
                f.tame(s);
                h.assertFalse(f.erschreckt(s), "zahm");
                weg(h, s);
                abbauen(h, p, 8, 9);
                h.succeed();
            });
        });
    }

    /** Schulter: aufsteigen, unverwundbar, halber Fallschaden, absetzen mit Schleichen und Blick nach unten, aber nicht schon beim Aufsteigen. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void flugdracheSchulter(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 70, Blocks.STONE, 5, 5, true);
        sobaldGeladen(h, p, 8, () -> {
            final ServerPlayer s = ueberlebender(h, p);
            final ServerPlayer fremder = ueberlebender(h, p.east(3));
            final Flugdrache f = zahm(h, p.east(), s);
            fremder.setShiftKeyDown(true);
            f.mobInteract(fremder, InteractionHand.MAIN_HAND);
            h.assertFalse(f.isPassenger(), "nur beim Besitzer");
            s.setXRot(80);
            aufsteigen(h, f, s);
            h.assertTrue(Schulter.verstaut(s), "Kopie beim Spieler");
            h.assertFalse(f.hurt(h.getLevel().damageSources().generic(), 3f), "unverwundbar");
            h.assertFalse(f.isPickable(), "nicht im Weg");
            s.setShiftKeyDown(true);
            h.startSequence().thenIdle(5).thenExecute(() -> {
                h.assertTrue(f.getVehicle() == s, "die Geste zum Aufsteigen setzt ihn nicht ab");
                h.assertTrue(f.getY() > s.getY() + 0.9 && f.getY() < s.getY() + 1.6, "Schulterhoehe: " + (f.getY() - s.getY()));
                h.assertTrue(f.position().multiply(1, 0, 1).distanceTo(s.position().multiply(1, 0, 1)) < 0.6, "nah am Hals");
                s.setShiftKeyDown(false);
            }).thenWaitUntil(() -> verwundbar(h, s)).thenExecute(() -> {
                s.causeFallDamage(13f, 1f, h.getLevel().damageSources().fall());
                h.assertTrue(s.getHealth() == 15f, "halber Fallschaden: " + s.getHealth());
                s.setShiftKeyDown(true);
                s.setXRot(0);
            }).thenIdle(3).thenExecute(() -> {
                h.assertTrue(f.getVehicle() == s, "Schleichen allein genuegt nicht");
                s.setXRot(80);
            }).thenWaitUntil(() -> h.assertFalse(f.isPassenger(), "abgesetzt")).thenExecute(() -> {
                h.assertFalse(Schulter.verstaut(s), "keine Kopie mehr");
                h.assertTrue(f.isAlive() && f.isTame(), "noch da");
                weg(h, s);
                weg(h, fremder);
                abbauen(h, p, 5, 5);
                h.succeed();
            });
        });
    }

    /** Abmelden (beide Wege) und Tod: Er wird verstaut und wieder aufgesetzt, ein toter kommt nicht wieder. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void flugdracheBleibtBeimSpieler(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 90, Blocks.STONE, 5, 5, true);
        sobaldGeladen(h, p, 8, () -> {
            final ServerPlayer s = ueberlebender(h, p);
            final Flugdrache f = zahm(h, p.east(), s);
            f.setCustomName(net.minecraft.network.chat.Component.literal("Zipp"));
            aufsteigen(h, f, s);
            final UUID id = f.getUUID();
            // Verbindung getrennt: Minecraft wirft Passagiere ab, bevor es das Abmelden meldet
            s.disconnect();
            h.assertTrue(f.isRemoved() && Schulter.verstaut(s), "verstaut");
            final ServerPlayer t = ueberlebender(h, p);
            t.getPersistentData().merge(s.getPersistentData());
            weg(h, s);
            Schulter.hole(t);
            final Flugdrache g = Schulter.auf(t);
            h.assertTrue(g != null && g.getUUID().equals(id) && g.isTame() && g.getCustomName().getString().equals("Zipp"), "derselbe ist wieder da");
            // Von Kick und Serverende gemeldetes Abmelden
            weg(h, t);
            h.assertTrue(g.isRemoved() && Schulter.verstaut(t), "auch auf diesem Weg verstaut");
            final ServerPlayer u = ueberlebender(h, p);
            u.getPersistentData().merge(t.getPersistentData());
            Schulter.hole(u);
            final Flugdrache k = Schulter.auf(u);
            h.assertTrue(k != null, "zum dritten Mal da");
            k.kill();
            h.startSequence().thenWaitUntil(() -> h.assertTrue(k.isRemoved(), "gestorben")).thenExecute(() -> {
                h.assertFalse(Schulter.verstaut(u), "kommt nicht wieder");
                weg(h, u);
                abbauen(h, p, 5, 5);
                h.succeed();
            });
        });
    }

    /** In den Nether und zurueck: Er kommt mit. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 400)
    public static void flugdracheWechseltDimension(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 110, Blocks.STONE, 5, 5, true);
        sobaldGeladen(h, p, 8, () -> {
            final ServerPlayer s = ueberlebender(h, p);
            final Flugdrache f = zahm(h, p.east(), s);
            aufsteigen(h, f, s);
            final UUID id = f.getUUID();
            final ServerLevel nether = h.getLevel().getServer().getLevel(Level.NETHER);
            // Als Zuschauer ohne eigene Chunks: Sonst erzeugt der Server im Hintergrund hunderte Netherchunks und bremst die folgenden Tests
            final var regel = h.getLevel().getGameRules().getRule(GameRules.RULE_SPECTATORSGENERATECHUNKS);
            final boolean vorher = regel.get();
            regel.set(false, h.getLevel().getServer());
            s.setGameMode(GameType.SPECTATOR);
            h.assertTrue(s.changeDimension(new DimensionTransition(nether, new Vec3(8.5, 200, 8.5), Vec3.ZERO, 0, 0, DimensionTransition.DO_NOTHING)) != null, "im Nether");
            final Flugdrache g = Schulter.auf(s);
            h.assertTrue(g != null && g.level() == nether && g.getUUID().equals(id), "kommt mit");
            s.changeDimension(new DimensionTransition(h.getLevel(), Vec3.atBottomCenterOf(p), Vec3.ZERO, 0, 0, DimensionTransition.DO_NOTHING));
            final Flugdrache k = Schulter.auf(s);
            h.assertTrue(k != null && k.level() == h.getLevel() && k.getUUID().equals(id), "und wieder zurueck");
            s.setGameMode(GameType.SURVIVAL);
            regel.set(vorher, h.getLevel().getServer());
            weg(h, s);
            abbauen(h, p, 5, 5);
            h.succeed();
        });
    }

    // ---------------------------------------------------------------- Glutsalamander

    /** Feuerfest, vertraegt Regen, aber kein Wasser. Schneebaelle schaden, sein Biss setzt in Brand. */
    @GameTest(template = TEMPLATE, batch = BATCH_SALAMANDER, timeoutTicks = 200)
    public static void salamanderElemente(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 10, Blocks.STONE, 6, 5, true);
        sobaldGeladen(h, p, 8, () -> {
            final ServerPlayer s = ueberlebender(h, p.east(3));
            final Glutsalamander g = starr(h, FremdeEntities.GLUTSALAMANDER.get(), p);
            h.assertFalse(g.hurt(h.getLevel().damageSources().lava(), 5f) || g.hurt(h.getLevel().damageSources().onFire(), 5f), "feuerfest");
            ohneKrit(s);
            final Snowball ball = new Snowball(h.getLevel(), s);
            h.assertTrue(g.hurt(h.getLevel().damageSources().thrown(ball, s), 0f), "Schneeball trifft");
            h.assertTrue(Math.abs(g.getMaxHealth() - g.getHealth() - Glutsalamander.SCHNEEBALL) < 0.01, "Schneeballschaden: " + g.getHealth());
            h.assertFalse(Glutsalamander.lavaInDerNaehe(h.getLevel(), p, 5), "keine Lava");
            h.getLevel().setBlock(p.west(4), Blocks.LAVA.defaultBlockState(), 2);
            h.assertTrue(Glutsalamander.lavaInDerNaehe(h.getLevel(), p, 5), "Lava");
            h.getLevel().setBlock(p.west(4), Blocks.AIR.defaultBlockState(), 2);
            final Glutsalamander nass = setze(h, FremdeEntities.GLUTSALAMANDER.get(), p.south(3));
            h.getLevel().setBlock(p.south(3), Blocks.WATER.defaultBlockState(), 3);
            h.startSequence().thenWaitUntil(() -> h.assertTrue(nass.getHealth() < nass.getMaxHealth(), "Wasser schadet")).thenWaitUntil(() -> verwundbar(h, s)).thenExecute(() -> {
                h.assertTrue(g.doHurtTarget(s) && s.getRemainingFireTicks() > 40, "Biss setzt in Brand");
                weg(h, s);
                abbauen(h, p, 6, 5);
                h.succeed();
            });
        });
    }

    /** Sein Glutfeuer brennt, solange er schlaeft. Loescht es jemand, geht er auf den naechsten Spieler los. */
    @GameTest(template = TEMPLATE, batch = BATCH_SALAMANDER, timeoutTicks = 600)
    public static void salamanderSchlaeftImFeuer(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 30, Blocks.STONE, 6, 5, true);
        sobaldGeladen(h, p, 8, () -> {
            final ServerPlayer s = ueberlebender(h, p.east(3));
            final Glutsalamander g = starr(h, FremdeEntities.GLUTSALAMANDER.get(), p);
            TestHilfe.unbewohnt(h, p);
            g.legeDich();
            h.assertTrue(g.schlaeft() && GlutfeuerBlock.istGlut(h.getLevel(), p), "schlaeft im Feuer, bewohnt " + fantasyserver.fremde.zivil.Zivilisation.grad(h.getLevel(), p));
            h.startSequence().thenIdle(GlutfeuerBlock.DAUER_MAX + 60).thenExecute(() -> {
                h.assertTrue(GlutfeuerBlock.istGlut(h.getLevel(), p), "brennt weiter");
                g.pruefeFeuer();
                h.assertTrue(g.schlaeft() && g.getTarget() == null, "schlaeft ruhig");
                h.getLevel().setBlock(p, Blocks.AIR.defaultBlockState(), 3);
                g.pruefeFeuer();
                h.assertTrue(!g.schlaeft() && g.getTarget() == s, "geweckt und wuetend");
                g.setTarget(null);
                g.legeDich();
                g.wache();
                h.assertTrue(GlutfeuerBlock.istGlut(h.getLevel(), p), "neues Feuer");
            }).thenWaitUntil(() -> h.assertFalse(GlutfeuerBlock.istGlut(h.getLevel(), p), "erlischt ohne ihn")).thenExecute(() -> {
                weg(h, s);
                abbauen(h, p, 6, 5);
                h.succeed();
            });
        });
    }

    /** Schwimmt oben auf tiefer Lava und findet von selbst hinein. Vorher darf er einmal schlafen (bis zu 1200 Ticks). */
    @GameTest(template = TEMPLATE, batch = BATCH_SALAMANDER, timeoutTicks = 3000)
    public static void salamanderSchwimmtInLava(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 50, Blocks.STONE, 7, 7, true);
        sobaldGeladen(h, p, 9, () -> {
            for (final BlockPos q : BlockPos.betweenClosed(p.offset(-6, 0, -6), p.offset(6, 2, 6)))
            {
                h.getLevel().setBlock(q, (q.getX() < p.getX() ? Blocks.STONE : Blocks.LAVA).defaultBlockState(), 2);
            }
            final Glutsalamander drin = setze(h, FremdeEntities.GLUTSALAMANDER.get(), p.east(3).above());
            final Glutsalamander land = setze(h, FremdeEntities.GLUTSALAMANDER.get(), p.west(3).above(3));
            final boolean[] war = {false};
            h.onEachTick(() -> war[0] |= land.isInLava());
            h.startSequence().thenWaitUntil(() -> h.assertTrue(drin.getY() > p.getY() + 2.4, "taucht auf: " + (drin.getY() - p.getY()))).thenIdle(40)
                    .thenExecute(() -> h.assertTrue(drin.getY() > p.getY() + 2.3 && drin.getHealth() == drin.getMaxHealth(), "treibt oben: " + (drin.getY() - p.getY())))
                    .thenWaitUntil(() -> h.assertTrue(war[0], "geht in die Lava")).thenExecute(() -> {
                        h.assertTrue(land.getHealth() == land.getMaxHealth(), "unverletzt");
                        abbauen(h, p, 7, 7);
                        h.succeed();
                    });
        });
    }

    // ---------------------------------------------------------------- Lager

    /** Der erste errichtet das Totem, weitere schliessen sich an, bis das Lager voll ist. Aus dem Ei gruendet keiner. */
    @GameTest(template = TEMPLATE, batch = BATCH_LAGER, timeoutTicks = 200)
    public static void lagerEntsteht(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 10, Blocks.GRASS_BLOCK, 10, 6, false);
        sobaldGeladen(h, p, 12, () -> {
            final ServerLevel l = h.getLevel();
            final LagerDaten daten = LagerDaten.get(l);
            h.assertTrue(daten.naechstes(l, p, Lager.ABSTAND) == null, "kein Lager vorher");
            final Schuppling ei = starr(h, FremdeEntities.SCHUPPLING.get(), p);
            ei.finalizeSpawn(l, l.getCurrentDifficultyAt(p), MobSpawnType.SPAWN_EGG, null);
            Lager.einrichten(l, ei);
            h.assertTrue(ei.lager() == null && ei.wild(), "aus dem Ei kein Lager");
            final Schuppling erster = (Schuppling) Spawner.spawne(l, FremdeEntities.SCHUPPLING.get(), p.east(2), MobSpawnType.EVENT);
            erster.setNoAi(true);
            Lager.einrichten(l, erster);
            final BlockPos totem = erster.lager();
            h.assertTrue(totem != null && l.getBlockState(totem).is(FremdeItems.SCHUPPENTOTEM.get()) && l.getBlockState(totem).getValue(SchuppentotemBlock.WILD), "wildes Totem");
            h.assertTrue(!erster.wild() && !erster.removeWhenFarAway(200), "bleibt");
            h.assertTrue(totem.equals(daten.naechstes(l, p, Lager.ANSCHLUSS)), "gemeldet");
            Lager.einrichten(l, ei);
            h.assertTrue(totem.equals(ei.lager()), "auch der aus dem Ei schliesst sich an");
            for (int i = 0; i < Lager.MITGLIEDER; i++)
            {
                Lager.einrichten(l, starr(h, FremdeEntities.SCHUPPLING.get(), p.offset(-3 + i, 0, 4)));
            }
            h.startSequence().thenExecuteAfter(2, () -> {
                final long voll = Lager.mitglieder(l, totem).stream().filter(x -> !(x instanceof Schuppenaeltester)).count();
                h.assertTrue(Lager.mitglieder(l, totem).size() == Lager.MITGLIEDER && voll >= Lager.MITGLIEDER - 1, "voll: " + voll);
                final CompoundTag tag = new CompoundTag();
                erster.getOffers();
                erster.addAdditionalSaveData(tag);
                final Schuppling neu = starr(h, FremdeEntities.SCHUPPLING.get(), p.west(5));
                neu.readAdditionalSaveData(tag);
                h.assertTrue(totem.equals(neu.lager()) && neu.gruender() && neu.getOffers().size() == erster.getOffers().size()
                        && ItemStack.isSameItem(neu.getOffers().getFirst().getResult(), erster.getOffers().getFirst().getResult()), "gespeichert");
                final LagerDaten geladen = laden(h, daten);
                h.assertTrue(totem.equals(geladen.naechstes(l, p, Lager.ANSCHLUSS)), "Lager gespeichert");
                l.setBlock(totem, Blocks.AIR.defaultBlockState(), 3);
                h.assertTrue(daten.naechstes(l, p, Lager.ABSTAND) == null, "ohne Totem kein Lager");
                abbauen(h, p, 10, 6);
                h.succeed();
            });
        });
    }

    private static LagerDaten laden(final GameTestHelper h, final LagerDaten daten)
    {
        return LagerDaten.laden(daten.save(new CompoundTag(), h.getLevel().registryAccess()), h.getLevel().registryAccess());
    }

    /** Wer einen angreift oder das wilde Totem abbaut, dem grollen alle, drei Spieltage lang. Anderen nicht. */
    @GameTest(template = TEMPLATE, batch = BATCH_GROLL, timeoutTicks = 200)
    public static void lagerGrollt(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 10, Blocks.GRASS_BLOCK, 10, 6, false);
        sobaldGeladen(h, p, 12, () -> {
            final ServerLevel l = h.getLevel();
            Lager.errichte(l, p, false);
            final Schuppling a = starr(h, FremdeEntities.SCHUPPLING.get(), p.east(3));
            final Schuppling b = starr(h, FremdeEntities.SCHUPPLING.get(), p.west(3));
            a.setzeLager(p);
            b.setzeLager(p);
            final ServerPlayer taeter = ueberlebender(h, p.north(4));
            final ServerPlayer zeuge = ueberlebender(h, p.south(4));
            h.startSequence().thenExecuteAfter(2, () -> {
                h.assertFalse(a.grollt(taeter), "friedlich");
                a.hurt(l.damageSources().playerAttack(taeter), 2f);
                h.assertTrue(a.grollt(taeter) && b.grollt(taeter) && b.getTarget() == taeter, "alle gegen den Angreifer");
                h.assertTrue(!a.grollt(zeuge) && !b.grollt(zeuge), "nicht gegen andere");
                b.mobInteract(taeter, InteractionHand.MAIN_HAND);
                h.assertFalse(taeter.containerMenu instanceof MerchantMenu, "kein Tausch mit ihm");
                final long heute = FremdeDaten.get(l.getServer()).spieltag();
                final LagerDaten daten = LagerDaten.get(l);
                h.assertTrue(laden(h, daten).grollt(p, taeter.getUUID(), heute + Lager.GROLL_TAGE - 1), "bis zum dritten Tag, auch gespeichert");
                h.assertFalse(laden(h, daten).grollt(p, taeter.getUUID(), heute + Lager.GROLL_TAGE), "danach vergessen");
                NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(l, p, l.getBlockState(p), zeuge));
                h.assertTrue(a.grollt(zeuge) && b.getTarget() == zeuge, "Totem abgebaut");
                weg(h, taeter);
                weg(h, zeuge);
                abbauen(h, p, 10, 6);
                h.succeed();
            });
        });
    }

    /** Das Handelsfenster: bezahlen, Ware nehmen, Vorrat endet, neuer Spieltag fuellt auf. Zu weit weg schliesst es. */
    @GameTest(template = TEMPLATE, batch = BATCH_TAUSCH, timeoutTicks = 200)
    public static void schupplingTauscht(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 10, Blocks.STONE, 12, 5, true);
        sobaldGeladen(h, p, 14, () -> {
            final Schuppling a = setze(h, FremdeEntities.SCHUPPLING.get(), p);
            final ServerPlayer s = ueberlebender(h, p.east(2));
            h.assertTrue(a.getOffers().size() == Schuppling.ANGEBOTE, "drei Angebote");
            a.mobInteract(s, InteractionHand.MAIN_HAND);
            h.assertTrue(s.containerMenu instanceof MerchantMenu && a.getTradingPlayer() == s, "Fenster offen");
            final MerchantMenu menu = (MerchantMenu) s.containerMenu;
            final MerchantOffer angebot = a.getOffers().getFirst();
            menu.getSlot(0).set(angebot.getCostA().copy());
            h.assertTrue(ItemStack.isSameItem(menu.getSlot(2).getItem(), angebot.getResult()), "Ware liegt bereit");
            menu.quickMoveStack(s, 2);
            h.assertTrue(s.getInventory().countItem(angebot.getResult().getItem()) == angebot.getResult().getCount(), "Ware erhalten");
            h.assertTrue(angebot.getUses() == 1 && menu.getSlot(0).getItem().isEmpty(), "bezahlt");
            angebot.setToOutOfStock();
            a.fuelleAuf();
            h.assertTrue(angebot.isOutOfStock(), "am selben Tag bleibt es leer");
            final CompoundTag tag = new CompoundTag();
            a.addAdditionalSaveData(tag);
            tag.putLong("GefuelltAm", -7);
            a.readAdditionalSaveData(tag);
            a.fuelleAuf();
            h.assertFalse(a.getOffers().getFirst().isOutOfStock(), "neuer Tag, neuer Vorrat");
            s.moveTo(p.getX() + 10.5, p.getY(), p.getZ() + 10.5);
            h.startSequence().thenWaitUntil(() -> h.assertTrue(a.getTradingPlayer() == null && !(s.containerMenu instanceof MerchantMenu), "Fenster zu")).thenExecute(() -> {
                final Schuppenaeltester alt = starr(h, FremdeEntities.SCHUPPENAELTESTER.get(), p.west(3));
                h.assertTrue(alt.getOffers().stream().anyMatch(o -> o.getResult().is(FremdeItems.SCHUPPENTOTEM_ITEM.get())), "Totem beim Aeltesten");
                weg(h, s);
                abbauen(h, p, 12, 5);
                h.succeed();
            });
        });
    }

    /** Pfeile von vorn faengt der Schild, von hinten nicht. Der Aelteste hat keinen. */
    @GameTest(template = TEMPLATE, batch = BATCH_TAUSCH)
    public static void schupplingSchild(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 30, Blocks.STONE, 6, 5, true);
        final ServerLevel l = h.getLevel();
        final Schuppling a = starr(h, FremdeEntities.SCHUPPLING.get(), p);
        a.yBodyRot = 0; // Blick nach Sueden
        final Arrow vorn = new Arrow(EntityType.ARROW, l);
        vorn.setPos(p.getX() + 0.5, p.getY() + 1, p.getZ() + 4.5);
        final Arrow hinten = new Arrow(EntityType.ARROW, l);
        hinten.setPos(p.getX() + 0.5, p.getY() + 1, p.getZ() - 3.5);
        h.assertFalse(a.hurt(l.damageSources().arrow(vorn, null), 4f), "Schild");
        h.assertTrue(a.getHealth() == a.getMaxHealth(), "unverletzt");
        h.assertTrue(a.hurt(l.damageSources().arrow(hinten, null), 4f), "von hinten");
        final Schuppenaeltester alt = starr(h, FremdeEntities.SCHUPPENAELTESTER.get(), p.west(2));
        alt.yBodyRot = 0;
        h.assertTrue(alt.hurt(l.damageSources().arrow(vorn, null), 4f), "Aeltester ohne Schild");
        abbauen(h, p, 6, 5);
        h.succeed();
    }

    // ---------------------------------------------------------------- Gegenstaende

    @GameTest(template = TEMPLATE, batch = BATCH)
    public static void totemBeute(final GameTestHelper h)
    {
        final BlockPos p = h.absolutePos(BlockPos.ZERO);
        final BlockState eigen = FremdeItems.SCHUPPENTOTEM.get().defaultBlockState();
        final List<ItemStack> gesetzt = Block.getDrops(eigen, h.getLevel(), p, null);
        h.assertTrue(gesetzt.size() == 1 && gesetzt.getFirst().is(FremdeItems.SCHUPPENTOTEM_ITEM.get()), "eigenes Totem: " + gesetzt);
        final List<ItemStack> wild = Block.getDrops(eigen.setValue(SchuppentotemBlock.WILD, true), h.getLevel(), p, null);
        h.assertTrue(wild.size() == 1 && wild.getFirst().is(Items.STICK), "wildes Totem: " + wild);
        h.succeed();
    }

    /** Salamanderstiefel: Magma und Lagerfeuer nie, anderes Feuer ein Viertel weniger. Segelhaut braut Langsamen Fall. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void materialien(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 130, Blocks.STONE, 4, 4, true);
        sobaldGeladen(h, p, 6, () -> {
            final ServerPlayer s = ueberlebender(h, p);
            s.setItemSlot(EquipmentSlot.FEET, new ItemStack(Ausruestung.SALAMANDERSTIEFEL.get()));
            h.startSequence().thenWaitUntil(() -> verwundbar(h, s)).thenExecute(() -> {
                h.assertFalse(s.hurt(h.getLevel().damageSources().hotFloor(), 4f), "Magmablock");
                h.assertFalse(s.hurt(h.getLevel().damageSources().campfire(), 4f), "Lagerfeuer");
                h.assertTrue(s.hurt(h.getLevel().damageSources().onFire(), 4f), "Feuer trifft");
                h.assertTrue(Math.abs(20f - s.getHealth() - 3f) < 0.3f, "ein Viertel weniger: " + s.getHealth());
                s.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
                s.invulnerableTime = 0;
                h.assertTrue(s.hurt(h.getLevel().damageSources().hotFloor(), 4f), "ohne Stiefel schon");
                final ItemStack trank = h.getLevel().potionBrewing().mix(new ItemStack(FremdeItems.SEGELHAUT.get()), PotionContents.createItemStack(Items.POTION, Potions.AWKWARD));
                h.assertTrue(trank.get(DataComponents.POTION_CONTENTS).is(Potions.SLOW_FALLING), "Langsamer Fall");
                weg(h, s);
                abbauen(h, p, 4, 4);
                h.succeed();
            });
        });
    }
}
