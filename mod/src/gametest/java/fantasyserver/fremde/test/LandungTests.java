package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.ausruestung.Ausruestung;
import fantasyserver.fremde.ausruestung.Satz;
import fantasyserver.fremde.ausruestung.Schutzanzeige;
import fantasyserver.fremde.flug.Flugbann;
import fantasyserver.fremde.flug.Landung;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.weg;

/**
 * Rueckmeldung vom 2026-12-27: Drachenruestungen zeigen ihre Wirkung, Himmelsjaeger lassen Fliegende in Hoehlen in Ruhe, und wer aus der
 * Luft geholt wird, landet nicht in einer Hoehle.
 */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class LandungTests
{
    private static final String TEMPLATE = "leer";
    private static final String BATCH = "landung";

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 600)
    public static void ausDerLuftGeholtNichtInDieHoehle(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 150, Blocks.STONE, 7, 6, true);
        final BlockPos dach = p.above(7);
        final ServerPlayer s = ueberlebender(h, p);
        h.startSequence().thenWaitUntil(() -> h.assertTrue(!Flugbann.imFreien(h.getLevel(), p.above()) && Flugbann.imFreien(h.getLevel(), dach.above(4)), "Licht fertig"))
                .thenExecute(() -> {
                    s.getAbilities().mayfly = true;
                    s.getAbilities().flying = true;
                    s.setOnGround(false);
                    // In der Hoehle: weder Beute noch Bannfeld, und wer dort getroffen wird, bleibt dort
                    s.moveTo(p.above().getCenter());
                    Flugbann.pruefe(h.getLevel(), s, 20);
                    final boolean inHoehle = Flugbann.beute(s) || Flugbann.imBannfeld(s);
                    final int flugzeit = Flugbann.zustand(s).flugTicks();
                    final double kreis = Flugbann.kreismitte(s).y;
                    Landung.beginne(s);
                    final boolean aufsicht = Landung.beaufsichtigt(s);

                    // Im Freien getroffen, danach unter der Erde: zurueck an die Oberflaeche
                    s.moveTo(dach.above(4).getCenter());
                    s.setOnGround(false);
                    Flugbann.bannen(s);
                    final boolean beginnt = Landung.beaufsichtigt(s) && !Landung.pruefe(s);
                    s.moveTo(p.above().getCenter());
                    s.setOnGround(false);
                    final boolean gesetzt = Landung.pruefe(s);
                    final double y = s.getY();
                    final boolean vorbei = !Landung.beaufsichtigt(s);
                    weg(h, s);
                    Flugbann.abgemeldet(s.getUUID());
                    abbauen(h, p, 7, 7);
                    h.assertTrue(!inHoehle && flugzeit == 0, "in der Hoehle keine Beute, Flugzeit " + flugzeit);
                    h.assertTrue(kreis >= dach.getY(), "Jaeger kreisen ueber der Oberflaeche: " + kreis);
                    h.assertFalse(aufsicht, "in der Hoehle Getroffene bleiben dort");
                    h.assertTrue(beginnt, "nach dem Treffer beaufsichtigt");
                    h.assertTrue(gesetzt && y >= dach.getY() && vorbei, "steht auf der Oberflaeche: " + y + " statt " + dach.getY());
                }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void drachenruestungZeigtWirkung(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 100, Blocks.STONE, 2, 3, false);
        final ServerPlayer s = ueberlebender(h, p);
        for (final Satz satz : Satz.ECHTE_DRACHEN)
        {
            for (final Schutzanzeige.Wirkung w : Schutzanzeige.wirkungen(satz))
            {
                h.assertTrue(w.anteil() > 0 && Language.getInstance().has("schutz.fremde." + w.art()), satz + ": " + w.art());
            }
            h.assertTrue(!Schutzanzeige.zeilen(satz, null).isEmpty(), satz + " zeigt etwas an");
        }
        final int ohne = Schutzanzeige.zeilen(Satz.DRACHEN, s).size();
        s.setItemSlot(EquipmentSlot.HEAD, Ausruestung.RUESTUNGEN.get(Satz.DRACHEN).get(ArmorItem.Type.HELMET).get().getDefaultInstance());
        s.setItemSlot(EquipmentSlot.FEET, Ausruestung.RUESTUNGEN.get(Satz.DRACHEN).get(ArmorItem.Type.BOOTS).get().getDefaultInstance());
        final var mit = Schutzanzeige.zeilen(Satz.DRACHEN, s);
        weg(h, s);
        abbauen(h, p, 2, 3);
        h.assertTrue(ohne == 3 && mit.size() == 6, "je Teil und getragen: " + ohne + ", " + mit.size());
        h.assertTrue(mit.get(4).getString().contains("40"), "zwei Teile halten 40 % Feuer ab: " + mit.get(4).getString());
        h.assertTrue(Schutzanzeige.zeilen(Satz.MOOSFELL, null).isEmpty(), "andere Ruestungen unveraendert");
        h.succeed();
    }
}
