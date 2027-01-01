package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.drache.Drachenelement;
import fantasyserver.fremde.drache.Drachenstufe;
import fantasyserver.fremde.drache.EigeneDrachen;
import fantasyserver.fremde.entity.EchterDrache;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Jungdrache;
import fantasyserver.fremde.entity.Wabenhummel;
import fantasyserver.fremde.fuerst.Bossregeln;
import fantasyserver.fremde.spawn.Staerke;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.setze;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.starr;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.unbewohnt;
import static fantasyserver.fremde.test.TestHilfe.weg;

/** 0.6.0, Rueckmeldung vom 2026-12-29: Hummelschwarm, Schutzherzen gegen Drachen, junge Drachen fliegen, langer Odem, Drachen kommen nach. */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class Welle10aTests
{
    private static final String TEMPLATE = "leer";
    private static final int R = 9;
    private static final int HOCH = 16;
    private static final int PINNACLE = 4;
    private static final TicketType<ChunkPos> FERN = TicketType.create("fremde_test_fern", Comparator.comparingLong(ChunkPos::toLong));

    private static Jungdrache eigener(final GameTestHelper h, final BlockPos p, final ServerPlayer s, final Drachenelement e, final Drachenstufe stufe)
    {
        final Jungdrache d = starr(h, FremdeEntities.JUNGDRACHE.get(), p);
        d.praege(e, false);
        d.setzeStufe(stufe, false);
        d.setHealth(d.getMaxHealth());
        d.zaehmversuch(s, true);
        s.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        return d;
    }

    /** Auch wenn die erste Hummel am ersten Schlag stirbt, kommt der ganze Schwarm. Nach dem Zorn ist Ruhe. */
    @GameTest(template = TEMPLATE, batch = "welle10a_hummeln", timeoutTicks = 300)
    public static void hummelnSchwaermenAus(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 12, Blocks.STONE, R, 6, true);
        sobaldGeladen(h, p, R + 2, () -> {
            final ServerPlayer s = ueberlebender(h, p.west(6));
            final Wabenhummel erste = setze(h, FremdeEntities.WABENHUMMEL.get(), p.east(5).above(2));
            final List<Wabenhummel> schwarm = Stream.of(p.east(6), p.north(6), p.south(6), p.above(3)).map(q -> setze(h, FremdeEntities.WABENHUMMEL.get(), q.above(1))).toList();
            erste.hurt(h.getLevel().damageSources().playerAttack(s), 100);
            h.assertTrue(erste.isDeadOrDying(), "die erste stirbt sofort");
            h.assertTrue(schwarm.stream().allMatch(w -> w.zornig() && w.getTarget() == s), "alle anderen gehen auf ihn los");
            h.startSequence().thenIdle(5).thenExecute(() -> schwarm.getFirst().setTarget(null)).thenWaitUntil(() ->
                    h.assertTrue(schwarm.getFirst().getTarget() == s, "sucht ihn wieder")).thenWaitUntil(() ->
                    h.assertTrue(schwarm.stream().anyMatch(w -> w.distanceTo(s) < 3), "sie erreichen ihn")).thenExecute(() -> {
                weg(h, s);
            }).thenIdle(3).thenExecute(() -> {
                h.assertTrue(schwarm.stream().noneMatch(w -> w.zornig() || w.getTarget() != null), "ist er fort, ist Ruhe");
                abbauen(h, p, R, 6);
            }).thenSucceed();
        });
    }

    /** Drachen sperren Schutzherzen, junge kuerzer. Auch ein Treffer, den sie ganz schlucken, zaehlt. Faellt der Drache, ist es vorbei. */
    @GameTest(template = TEMPLATE, batch = "welle10a_schutz", timeoutTicks = 700)
    public static void drachenSperrenSchutzherzen(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 12, Blocks.STONE, R, HOCH, true);
        sobaldGeladen(h, p, R + 2, () -> {
            unbewohnt(h, p);
            final ServerLevel l = h.getLevel();
            final ServerPlayer s = ueberlebender(h, p.north(7));
            final EchterDrache d = starr(h, FremdeEntities.ERDDRACHE.get(), p);
            Staerke.merkeStufe(d, PINNACLE);
            long vorher = 0;
            double nach = 1;
            for (final Drachenstufe stufe : Drachenstufe.values())
            {
                d.setzeStufe(stufe);
                h.assertTrue(d.regeln().schutzSperre() > vorher && d.regeln().schutzNachwuchs() < nach, "mit dem Alter strenger: " + stufe);
                vorher = d.regeln().schutzSperre();
                nach = d.regeln().schutzNachwuchs();
            }
            d.setzeStufe(Drachenstufe.JUNG);
            h.assertTrue(d.regeln().schutzSperre() == 100, "jung fuenf Sekunden auf Pinnacle: " + d.regeln().schutzSperre());
            s.getAttribute(Attributes.MAX_ABSORPTION).setBaseValue(100);
            // Neue Spieler sind 60 Ticks lang unverwundbar
            h.startSequence().thenIdle(70).thenExecute(() -> {
                d.setTarget(s);
                s.setAbsorptionAmount(40);
                s.hurt(l.damageSources().mobAttack(d), 1);
                h.assertTrue(s.getHealth() == s.getMaxHealth() && s.getAbsorptionAmount() < 40, "die Schutzherzen schlucken ihn ganz");
                h.assertTrue(Bossregeln.verwundet(s) && Bossregeln.schutzGesperrt(s), "und doch reisst er eine Wunde");
                s.setAbsorptionAmount(100);
            }).thenIdle(3).thenExecute(() -> {
                h.assertTrue(s.getAbsorptionAmount() < 40, "neue Schutzherzen verfallen: " + s.getAbsorptionAmount());
            }).thenIdle(100).thenExecute(() -> {
                final float da = s.getAbsorptionAmount();
                s.setAbsorptionAmount(100);
                h.runAfterDelay(2, () -> h.assertTrue(s.getAbsorptionAmount() < da + 2 && s.getAbsorptionAmount() < 45, "danach nur langsam: " + s.getAbsorptionAmount()));
            }).thenIdle(5).thenExecute(d::kill).thenIdle(3).thenExecute(() -> {
                h.assertFalse(Bossregeln.schutzGesperrt(s), "faellt er, ist es vorbei");
                s.setAbsorptionAmount(30);
            }).thenIdle(3).thenExecute(() -> {
                h.assertTrue(s.getAbsorptionAmount() == 30, "wieder frei");
                weg(h, s);
                abbauen(h, p, R, HOCH);
            }).thenSucceed();
        });
    }

    /** Ein junger wilder Drache hebt im Kampf ab, schwer verletzt bleibt er am Boden. */
    @GameTest(template = TEMPLATE, batch = "welle10a_jung", timeoutTicks = 500)
    public static void jungeDrachenFliegen(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 12, Blocks.STONE, R, HOCH, true);
        sobaldGeladen(h, p, R + 2, () -> {
            unbewohnt(h, p);
            final ServerPlayer s = ueberlebender(h, p.north(6));
            final EchterDrache d = setze(h, FremdeEntities.FEUERDRACHE.get(), p.south(3));
            d.setzeStufe(Drachenstufe.JUNG);
            d.setHealth(d.getMaxHealth() * 0.6f);
            d.setTarget(s);
            h.startSequence().thenWaitUntil(() -> {
                s.setHealth(s.getMaxHealth());
                d.setTarget(s);
                h.assertTrue(d.fliegt(), "hebt ab");
            }).thenWaitUntil(() -> {
                s.setHealth(s.getMaxHealth());
                h.assertTrue(d.getY() > p.getY() + 1.5, "ist in der Luft");
            }).thenExecute(() -> d.setHealth(d.getMaxHealth() * 0.2f)).thenWaitUntil(() -> {
                s.setHealth(s.getMaxHealth());
                h.assertTrue(!d.fliegt() && d.onGround(), "schwer verletzt am Boden");
            }).thenExecute(() -> {
                d.discard();
                final Jungdrache mein = eigener(h, p, s, Drachenelement.FEUER, Drachenstufe.JUNG);
                mein.setNoAi(false);
                mein.mobInteract(s, InteractionHand.MAIN_HAND);
                h.assertTrue(s.getVehicle() == mein && mein.hatKraft(s), "der eigene traegt schon jung");
                final Jungdrache gross = eigener(h, p.south(5), s, Drachenelement.FEUER, Drachenstufe.ERWACHSEN);
                h.assertTrue(mein.tempo() < gross.tempo() && mein.ausdauerMax() < gross.ausdauerMax(), "aber langsamer und kuerzer");
                s.stopRiding();
                EigeneDrachen.get(h.getLevel().getServer()).vergiss(s.getUUID());
                weg(h, s);
                abbauen(h, p, R, HOCH);
            }).thenSucceed();
        });
    }

    /** Im Unbekannten leben sie am dichtesten. An bewohnten Orten bleibt alles, wie es war. */
    @GameTest(template = TEMPLATE)
    public static void imUnbekanntenMehrLeben(final GameTestHelper h)
    {
        for (final fantasyserver.fremde.unruhe.Stufe st : fantasyserver.fremde.unruhe.Stufe.values())
        {
            h.assertTrue(fantasyserver.fremde.spawn.Spawner.chance(st, 4, false) > 1.5 * fantasyserver.fremde.spawn.Spawner.chance(st, 1, false), "Ring 4 weit vor Ring 1: " + st);
            h.assertTrue(fantasyserver.fremde.spawn.Spawner.chance(st, 4, true) == fantasyserver.fremde.spawn.Spawner.chance(st, 1, true)
                    && fantasyserver.fremde.spawn.Spawner.chance(st, 4, true) <= 0.54, "zuhause ueberall gleich ruhig: " + st);
        }
        h.assertTrue(fantasyserver.fremde.spawn.Spawner.obergrenze(4, false) == 28 && fantasyserver.fremde.spawn.Spawner.obergrenze(1, false) == 15
                && fantasyserver.fremde.spawn.Spawner.obergrenze(4, true) == 12, "Obergrenzen");
        h.assertTrue(fantasyserver.fremde.spawn.Spawner.obergrenzeFeindlich(4, false) == 14 && fantasyserver.fremde.spawn.Spawner.obergrenzeFeindlich(4, true) == 4, "feindliche");
        h.succeed();
    }

    /** Drei Sekunden Odem mit sechs Stoessen, danach ist Schluss. */
    @GameTest(template = TEMPLATE, batch = "welle10a_odem", timeoutTicks = 400)
    public static void odemHaeltAn(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 12, Blocks.STONE, R, HOCH, true);
        sobaldGeladen(h, p, R + 2, () -> {
            final ServerPlayer s = ueberlebender(h, p.north(7));
            final Jungdrache d = eigener(h, p, s, Drachenelement.ERDE, Drachenstufe.ERWACHSEN);
            d.goalSelector.removeAllGoals(g -> true);
            d.targetSelector.removeAllGoals(g -> true);
            d.setNoAi(false);
            final Zombie z = starr(h, EntityType.ZOMBIE, p.south(5));
            z.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
            z.setHealth(1000);
            final int[] n = new int[2];
            final float[] leben = {1000};
            h.onEachTick(() -> {
                if (d.isAlive() && n[0] < 200 && !z.isRemoved())
                {
                    d.setPos(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
                    d.setYRot(0);
                    d.setTarget(z);
                    n[0] += d.speit() ? 1 : 0;
                    n[1] += z.getHealth() < leben[0] ? 1 : 0;
                    leben[0] = z.getHealth();
                }
            });
            h.startSequence().thenWaitUntil(() -> h.assertTrue(d.speit(), "speit")).thenWaitUntil(() -> h.assertFalse(d.speit(), "noch nicht fertig")).thenExecute(() -> {
                h.assertTrue(n[0] >= 58 && n[0] <= 63, "drei Sekunden: " + n[0]);
                h.assertTrue(n[1] == 6, "sechs Stoesse: " + n[1]);
                EigeneDrachen.get(h.getLevel().getServer()).vergiss(s.getUUID());
                weg(h, s);
                abbauen(h, p, R, HOCH);
            }).thenSucceed();
        });
    }

    /** Sein Besitzer ist weit fort, sein Gebiet entladen: Er kommt nach, sobald dort Platz ist. Wer sitzt, bleibt. */
    @GameTest(template = TEMPLATE, batch = "welle10a_nachkommen", timeoutTicks = 2000)
    public static void dracheKommtNach(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 12, Blocks.STONE, R, HOCH, false);
        final BlockPos fern = p.offset(1600, 0, 0);
        final ServerLevel l = h.getLevel();
        final ChunkPos c = new ChunkPos(fern);
        final Jungdrache[] d = new Jungdrache[2];
        sobaldGeladen(h, p, R + 2, () -> {
            // Ueber dem Abgrund ist kein Platz: Noch darf keiner kommen
            final ServerPlayer s = ueberlebender(h, p.above(70));
            final EigeneDrachen alle = EigeneDrachen.get(l.getServer());
            l.getChunkSource().addRegionTicket(FERN, c, 3, c);
            h.startSequence().thenWaitUntil(() -> {
                // Auch die Nachbarn: In einem Gebiet, das noch nicht tickt, gaebe es die Drachen fuer den Server gar nicht
                TestHilfe.lichtDa(h, BlockPos.betweenClosedStream(fern.offset(-8, 0, -8), fern.offset(8, 0, 8)).allMatch(l::isPositionEntityTicking), "die Ferne ist noch nicht geladen");
            }).thenExecute(() -> {
                for (int i = 0; i < 2; i++)
                {
                    final BlockPos q = fern.offset(0, 0, i * 5 - 2);
                    BlockPos.betweenClosed(q.offset(-2, -1, -2), q.offset(2, -1, 2)).forEach(b -> l.setBlock(b, Blocks.STONE.defaultBlockState(), 2));
                    d[i] = eigener(h, q, s, Drachenelement.LUFT, Drachenstufe.ERWACHSEN);
                    d[i].setNoAi(false);
                }
                d[1].setOrderedToSit(true);
            }).thenIdle(25).thenExecute(() -> {
                h.assertTrue(alle.save(new CompoundTag(), l.registryAccess()).getList("orte", net.minecraft.nbt.Tag.TAG_COMPOUND).size() == 1, "nur der folgende ist gemerkt");
                h.assertTrue(d[0].isAlive() && d[0].distanceTo(s) > 1000, "ueber dem Abgrund ist kein Platz: Er wartet");
                l.getChunkSource().removeRegionTicket(FERN, c, 3, c);
            }).thenWaitUntil(() -> {
                TestHilfe.lichtDa(h, l.getEntity(d[0].getUUID()) == null && l.getEntity(d[1].getUUID()) == null, "noch geladen");
            }).thenExecute(() -> {
                h.assertTrue(EigeneDrachen.laden(alle.save(new CompoundTag(), l.registryAccess()), l.registryAccess()).anzahl(s.getUUID()) == 2, "beide gemerkt");
                s.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
            }).thenWaitUntil(() -> {
                TestHilfe.lichtDa(h, l.getEntity(d[0].getUUID()) instanceof Jungdrache da && da.distanceTo(s) < 16, "noch nicht da: " + alle.save(new CompoundTag(), l.registryAccess()).get("orte"));
            }).thenIdle(40).thenExecute(() -> {
                final Jungdrache da = (Jungdrache) l.getEntity(d[0].getUUID());
                h.assertTrue(da != null && da.isOwnedBy(s) && da.stufe() == Drachenstufe.ERWACHSEN, "derselbe Drache");
                h.assertTrue(l.noCollision(da), "steckt nirgends fest");
                h.assertFalse(l.getEntity(d[1].getUUID()) instanceof Jungdrache sitzt && sitzt.distanceTo(s) < 100, "wer sitzen soll, bleibt");
                alle.vergiss(s.getUUID());
                weg(h, s);
                abbauen(h, p, R, HOCH);
            }).thenSucceed();
        });
    }
}
