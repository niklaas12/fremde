package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.drache.Drachenelement;
import fantasyserver.fremde.drache.Drachenhort;
import fantasyserver.fremde.drache.DrachenhortBlock;
import fantasyserver.fremde.drache.Drachenstufe;
import fantasyserver.fremde.drache.Heiligtum;
import fantasyserver.fremde.drache.HortDaten;
import fantasyserver.fremde.drache.SiegelsteinBlock;
import fantasyserver.fremde.entity.EchterDrache;
import fantasyserver.fremde.entity.Hortwaechter;
import fantasyserver.fremde.inhalt.FremdeItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.function.BiConsumer;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.unbewohnt;
import static fantasyserver.fremde.test.TestHilfe.weg;

/** Welle 8f: Heilige Drachen, ihr Heiligtum und die Siegelsteine (docs/fremde/13-echte-drachen.md, Abschnitt 18). */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class Welle8fTests
{
    private static final String TEMPLATE = "leer";
    private static final int HALLE = 15;
    private static final int HOCH = 11;
    private static final long REGION = 8_660_866L;

    /** Halle mit Heiligtum in der Mitte. */
    private static void mitHeiligtum(final GameTestHelper h, final Drachenelement element, final BiConsumer<BlockPos, EchterDrache> test)
    {
        final BlockPos p = plattform(h, 12, Blocks.STONE, HALLE, HOCH, true);
        sobaldGeladen(h, p, HALLE + 2, () -> {
            unbewohnt(h, p);
            final EchterDrache d = Drachenhort.errichte(h.getLevel(), p, REGION, element, Drachenstufe.HEILIG);
            h.assertTrue(d != null, "Heiligtum laesst sich errichten");
            // Der Drache soll nur tun, was der Test ausloest
            d.setNoAi(true);
            h.startSequence().thenIdle(2).thenExecute(() -> test.accept(p, d));
        });
    }

    private static void fertig(final GameTestHelper h, final BlockPos p, final ServerPlayer... spieler)
    {
        HortDaten.get(h.getLevel()).entferne(p);
        HortDaten.get(h.getLevel()).setzeRuhe(REGION, 0);
        for (final ServerPlayer s : spieler)
        {
            weg(h, s);
        }
        abbauen(h, p, HALLE, HOCH);
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "welle8f_ruhe", timeoutTicks = 300)
    public static void heiligerRuhtUndGreiftNichtAn(final GameTestHelper h)
    {
        mitHeiligtum(h, Drachenelement.LICHT, (p, d) -> {
            final ServerLevel l = h.getLevel();
            final HortDaten daten = HortDaten.get(l);
            final List<BlockPos> steine = daten.hort(p).siegel();
            h.assertTrue(steine.size() == Heiligtum.SIEGEL && steine.stream().allMatch(q -> Heiligtum.steht(l, q)
                    && l.getBlockState(q).getValue(SiegelsteinBlock.ELEMENT) == Drachenelement.LICHT), "vier Siegelsteine: " + steine);
            h.assertTrue(steine.stream().noneMatch(q -> new AABB(q).intersects(d.getBoundingBox())), "keiner steht im Drachen");
            h.assertTrue(l.getEntitiesOfClass(Hortwaechter.class, new AABB(p).inflate(HALLE)).isEmpty(), "keine Waechter");
            h.assertTrue(d.heilig() && d.schlaeft() && d.getAttributeBaseValue(Attributes.MAX_HEALTH) == 975, "ruht: " + d.schlaeft() + ", " + d.getMaxHealth());
            final HortDaten kopie = HortDaten.laden(daten.save(new CompoundTag(), l.registryAccess()), l.registryAccess());
            h.assertTrue(kopie.hort(p).stufe() == Drachenstufe.HEILIG && kopie.hort(p).siegel().equals(steine) && p.equals(kopie.hortMitSiegel(steine.getFirst())), "gespeichert");

            final ServerPlayer s = ueberlebender(h, p.offset(-12, 0, 0));
            final ServerPlayer t = ueberlebender(h, p.offset(-12, 0, 3));
            for (int i = 0; i < 3 * EchterDrache.LAERM_SCHWELLE; i++)
            {
                d.laerm(s);
            }
            h.assertTrue(d.schlaeft(), "Laerm stoert ihn nicht");
            d.hurt(l.damageSources().playerAttack(s), 1);
            h.assertTrue(!d.schlaeft() && d.erreichbar(s) && d.getTarget() == s, "wer zuschlaegt, wird sein Gegner");
            h.assertFalse(d.erreichbar(t), "wer nur zusieht, nicht");
            Drachenhort.frevel(l, p, t);
            h.assertTrue(d.erreichbar(t), "wer stiehlt, schon");
            d.einschlafen();
            h.assertTrue(d.schlaeft() && !d.erreichbar(s) && !d.erreichbar(t), "danach ist es vergessen");
            fertig(h, p, s, t);
        });
    }

    @GameTest(template = TEMPLATE, batch = "welle8f_siegel", timeoutTicks = 300)
    public static void siegelHeilenBisSieBrechen(final GameTestHelper h)
    {
        mitHeiligtum(h, Drachenelement.FEUER, (p, d) -> {
            final ServerLevel l = h.getLevel();
            final List<BlockPos> steine = HortDaten.get(l).hort(p).siegel();
            final ServerPlayer s = ueberlebender(h, steine.getFirst().offset(-2, 0, 0));
            l.explode(null, steine.getFirst().getX() + 0.5, steine.getFirst().getY() + 3, steine.getFirst().getZ() + 0.5, 3f, net.minecraft.world.level.Level.ExplosionInteraction.BLOCK);
            h.assertTrue(Heiligtum.stehende(l, p).size() == 4, "nicht sprengbar");
            s.gameMode.destroyBlock(steine.getFirst());
            h.assertTrue(l.getBlockState(steine.getFirst()).is(FremdeItems.SIEGELSTEIN.get()) && !Heiligtum.steht(l, steine.getFirst()), "der Stein bleibt als Ruine");
            h.assertTrue(!d.schlaeft() && d.taumelt() && d.erreichbar(s), "der Drache taumelt und wird zornig");
            d.setHealth(d.getMaxHealth() / 2);
            final float vorher = d.getHealth();
            h.assertTrue(Heiligtum.heile(l, d) == 3, "drei Siegel stehen");
            h.assertTrue(Math.abs(d.getHealth() - vorher - 3 * Heiligtum.HEILUNG * d.getMaxHealth()) < 0.1f, "jedes heilt: " + (d.getHealth() - vorher));
            for (final BlockPos q : steine.subList(1, 4))
            {
                s.setPos(q.getX() + 2.5, q.getY(), q.getZ() + 0.5);
                s.gameMode.destroyBlock(q);
            }
            final float danach = d.getHealth();
            h.assertTrue(Heiligtum.heile(l, d) == 0 && d.getHealth() == danach, "ohne Siegel keine Heilung");
            s.gameMode.destroyBlock(steine.getLast());
            h.assertTrue(l.getBlockState(steine.getLast()).isAir(), "die Ruine laesst sich wegraeumen");
            d.einschlafen();
            h.assertTrue(Heiligtum.stehende(l, p).size() == 4, "kommt er zur Ruhe, stehen die Siegel wieder");
            fertig(h, p, s);
        });
    }

    @GameTest(template = TEMPLATE, batch = "welle8f_sieg", timeoutTicks = 300)
    public static void nachDemSiegErloeschenDieSiegel(final GameTestHelper h)
    {
        mitHeiligtum(h, Drachenelement.DUNKELHEIT, (p, d) -> {
            final ServerLevel l = h.getLevel();
            final List<BlockPos> steine = HortDaten.get(l).hort(p).siegel();
            d.kill();
            h.assertTrue(HortDaten.get(l).hort(p) == null && !l.getBlockState(p).getValue(DrachenhortBlock.BEWACHT), "die Opfergaben gehoeren dem Sieger");
            h.assertTrue(steine.stream().noneMatch(q -> Heiligtum.steht(l, q)), "die Siegel erloeschen");
            fertig(h, p);
        });
    }

    @GameTest(template = TEMPLATE, batch = "welle8f_platz", timeoutTicks = 200)
    public static void ohnePlatzKeinHeiligtum(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 12, Blocks.STONE, 3, HOCH, false);
        sobaldGeladen(h, p, HALLE, () -> {
            h.assertTrue(Heiligtum.plaetze(h.getLevel(), p).size() < Heiligtum.MINDESTENS, "kein Boden fuer die Steine");
            h.assertTrue(Drachenhort.errichte(h.getLevel(), p, REGION, Drachenelement.LUFT, Drachenstufe.HEILIG) == null && h.getLevel().getBlockState(p).isAir()
                    && HortDaten.get(h.getLevel()).hort(p) == null, "dann entsteht nichts");
            fertig(h, p);
        });
    }
}
