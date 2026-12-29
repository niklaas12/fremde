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

    /**
     * Rueckmeldung vom 2026-12-29: Der Schwingdrache packt am Boden. Der Server haelt den Getragenen dabei weiter fuer stehend, deshalb endete die
     * Aufsicht, bevor er fiel. Auch wer am Boden nur weggestossen wird, landet nicht im Loch daneben, selbst wenn Licht bis zum Grund faellt.
     */
    @GameTest(template = TEMPLATE, batch = "landung_griff", timeoutTicks = 400)
    public static void vomBodenGeholtNichtInsLoch(final GameTestHelper h)
    {
        // Eine dicke Platte mit einem 9 Bloecke weiten, 14 tiefen Schacht
        final BlockPos p = plattform(h, 60, Blocks.STONE, 14, 14, false);
        for (final BlockPos b : BlockPos.betweenClosed(p.offset(-14, 0, -14), p.offset(14, 13, 14)))
        {
            if (Math.abs(b.getX() - p.getX()) > 4 || Math.abs(b.getZ() - p.getZ()) > 4)
            {
                h.getLevel().setBlock(b, Blocks.STONE.defaultBlockState(), 2);
            }
        }
        final BlockPos rand = p.offset(-8, 14, 0);
        TestHilfe.sobaldGeladen(h, p, 18, () -> {
            TestHilfe.unbewohnt(h, p);
            final ServerPlayer s = ueberlebender(h, rand);
            final fantasyserver.fremde.entity.Schwingdrache d = TestHilfe.starr(h, fantasyserver.fremde.entity.FremdeEntities.SCHWINGDRACHE.get(), rand.above(3));
            // Neue Spieler sind 60 Ticks lang unverwundbar
            h.startSequence().thenIdle(70).thenWaitUntil(() -> h.assertTrue(Flugbann.imFreien(h.getLevel(), p.above()) && h.getLevel().canSeeSky(rand.above()), "Licht fertig"))
                    .thenExecute(() -> {
                h.assertTrue(Landung.oben(h.getLevel(), rand) && !Landung.oben(h.getLevel(), p), "der Schacht ist unten, obwohl Licht hineinfaellt");
                s.setOnGround(true);
                h.assertTrue(d.greifen(s), "packt zu");
                d.loslassen();
                h.assertTrue(s.onGround() && Landung.beaufsichtigt(s), "losgelassen: beaufsichtigt, obwohl der Server ihn fuer stehend haelt");
                Landung.pruefe(s);
                h.assertTrue(Landung.beaufsichtigt(s), "auch im naechsten Tick noch");
                s.setOnGround(false);
                s.moveTo(p.above().getCenter());
                h.assertTrue(Landung.pruefe(s) && s.getY() >= rand.getY() && !Landung.beaufsichtigt(s), "steht wieder oben: " + s.getY());

                // Unten im Schacht packt er nicht zu, auch bei freiem Himmel
                final fantasyserver.fremde.entity.Schwingdrache e = TestHilfe.starr(h, fantasyserver.fremde.entity.FremdeEntities.SCHWINGDRACHE.get(), p.above(3));
                s.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
                h.assertTrue(fantasyserver.fremde.entity.Schwingdrache.bodenbeute(s) && !e.greifen(s), "nicht im Schacht");
                e.discard();

                // Am Boden getroffen und ins Loch gestossen
                s.moveTo(rand.getX() + 0.5, rand.getY(), rand.getZ() + 0.5);
                s.setOnGround(true);
                s.invulnerableTime = 0;
                h.assertTrue(s.hurt(h.getLevel().damageSources().mobAttack(d), 1) && Landung.beaufsichtigt(s), "Treffer am Boden zaehlt");
                s.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
                h.assertTrue(Landung.pruefe(s) && s.getY() >= rand.getY(), "nicht im Loch");

                // Bleibt er stehen, endet die Aufsicht. Wer danach selbst hinuntersteigt, bleibt unten
                s.invulnerableTime = 0;
                s.hurt(h.getLevel().damageSources().mobAttack(d), 1);
                for (int i = 0; i <= Landung.STOSS_TICKS; i++)
                {
                    s.setOnGround(true);
                    Landung.pruefe(s);
                }
                h.assertFalse(Landung.beaufsichtigt(s), "steht sicher");
                s.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
                h.assertFalse(Landung.pruefe(s), "selbst hinuntergestiegen");
                d.discard();
                weg(h, s);
                abbauen(h, p, 14, 15);
            }).thenSucceed();
        });
    }

    /**
     * User vom 2026-12-29: Der Schwingdrache darf weiter packen, solange niemand in Hoehlen rutscht. Oben kein Platz: zurueck an den Ort des
     * Griffs. Wer sich im Griff abmeldet, steht danach auch dort.
     */
    @GameTest(template = TEMPLATE, batch = "landung_zurueck", timeoutTicks = 600)
    public static void ohnePlatzObenZurueckZumOrtDesGriffs(final GameTestHelper h)
    {
        // Eine geschlossene Kammer als Hoehle, ihr Dach voller Laub: Dort passt niemand hin. Nur in der Mitte steht er unter einem Vordach frei
        final BlockPos p = plattform(h, 100, Blocks.STONE, 7, 6, true);
        final BlockPos stand = p.above(8);
        for (final BlockPos b : BlockPos.betweenClosed(p.offset(-7, 7, -7), p.offset(7, 7, 7)))
        {
            h.getLevel().setBlock(b, Blocks.OAK_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true), 2);
        }
        h.getLevel().setBlock(stand.below(), Blocks.STONE.defaultBlockState(), 2);
        TestHilfe.sobaldGeladen(h, p, 10, () -> {
            TestHilfe.unbewohnt(h, p);
            final ServerPlayer s = ueberlebender(h, stand);
            final fantasyserver.fremde.entity.Schwingdrache d = TestHilfe.starr(h, fantasyserver.fremde.entity.FremdeEntities.SCHWINGDRACHE.get(), stand.above(3));
            h.startSequence().thenIdle(70)
                    .thenWaitUntil(() -> h.assertTrue(!Flugbann.imFreien(h.getLevel(), p.above()) && h.getLevel().canSeeSky(stand.above()), "Licht fertig"))
                    .thenExecute(() -> {
                        h.assertTrue(d.greifen(s), "packt zu");
                        d.loslassen();
                        // Jetzt ist auch dieser Platz von oben nicht mehr zu finden
                        h.getLevel().setBlock(stand.above(4), Blocks.STONE.defaultBlockState(), 2);
                        h.getLevel().setBlock(stand.above(5), Blocks.OAK_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true), 2);
                        s.moveTo(p.getX() + 3.5, p.getY(), p.getZ() + 0.5);
                        h.assertTrue(Landung.pruefe(s) && s.position().distanceTo(net.minecraft.world.phys.Vec3.atBottomCenterOf(stand)) < 0.6, "steht am Ort des Griffs: " + s.position().subtract(p.getCenter()));
                        h.getLevel().setBlock(stand.above(4), Blocks.AIR.defaultBlockState(), 2);
                        h.getLevel().setBlock(stand.above(5), Blocks.AIR.defaultBlockState(), 2);
                        d.discard();
                    })
                    .thenWaitUntil(() -> h.assertTrue(h.getLevel().canSeeSky(stand.above()), "Licht fertig"))
                    .thenExecute(() -> {
                        final fantasyserver.fremde.entity.Schwingdrache e = TestHilfe.starr(h, fantasyserver.fremde.entity.FremdeEntities.SCHWINGDRACHE.get(), stand.above(3));
                        s.moveTo(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5);
                        h.assertTrue(e.greifen(s), "packt wieder zu");
                        e.setPos(e.position().add(0, 4, 0));
                        e.positionRider(s);
                        h.assertTrue(s.getY() > stand.getY() + 3, "haengt oben: " + (s.getY() - stand.getY()));
                        weg(h, s);
                        h.assertTrue(!e.haelt(s) && s.getVehicle() == null && Math.abs(s.getY() - stand.getY()) < 0.1, "abgemeldet am Boden: " + (s.getY() - stand.getY()));
                        e.discard();
                        abbauen(h, p, 7, 14);
                    }).thenSucceed();
        });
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
