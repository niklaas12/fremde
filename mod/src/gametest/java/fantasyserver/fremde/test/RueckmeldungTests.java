package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.FahlerGast;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Glockenweberin;
import fantasyserver.fremde.entity.Gnom;
import fantasyserver.fremde.entity.Irrlicht;
import fantasyserver.fremde.inhalt.Einladung;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.koenig.KoenigDaten;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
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

/** Rueckmeldungen aus dem Spieltest vom 2026-12-23. */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class RueckmeldungTests
{
    private static final String TEMPLATE = "leer";
    private static final String BATCH = "rueckmeldung";

    /** Laeuft der Gnom und trifft ihn ein Blick, steht er sofort und voellig still: Ort, Leib und Kopf. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 300)
    public static void gnomStehtStill(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.STONE, 7, 4, true);
        sobaldGeladen(h, p, 9, () -> {
            final Gnom g = setze(h, FremdeEntities.GNOM.get(), p.west(5));
            final ServerPlayer s = ueberlebender(h, p.north(5));
            s.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(p.above(20)));
            final List<String> lagen = new ArrayList<>();
            h.startSequence()
                    .thenIdle(5)
                    .thenWaitUntil(() -> {
                        // Immer wieder: Ein zufaelliger Spaziergang nimmt ihm sonst den Weg
                        g.getNavigation().moveTo(p.getX() + 5.5, p.getY(), p.getZ() + 0.5, 1.2);
                        h.assertTrue(g.getX() > p.getX() - 2 && g.getDeltaMovement().horizontalDistance() > 0.01, "laeuft");
                    })
                    .thenExecute(() -> {
                        s.lookAt(EntityAnchorArgument.Anchor.EYES, g.getEyePosition());
                        s.setYHeadRot(s.getYRot());
                    })
                    .thenIdle(3)
                    .thenExecute(() -> h.assertTrue(g.erstarrt(), "erstarrt"))
                    .thenExecuteFor(60, () -> {
                        s.lookAt(EntityAnchorArgument.Anchor.EYES, g.getEyePosition());
                        s.setYHeadRot(s.getYRot());
                        // Mit dem Blick im Ruecken soll er sich umsehen und weitergehen wollen
                        g.getLookControl().setLookAt(s);
                        g.getNavigation().moveTo(p.getX() + 5.5, p.getY(), p.getZ() + 0.5, 1.2);
                        final String lage = String.format("%.4f %.4f %.2f %.2f %.2f", g.getX(), g.getZ(), g.yBodyRot, g.getYHeadRot(), g.getXRot());
                        if (!lagen.contains(lage))
                        {
                            lagen.add(lage);
                        }
                    })
                    .thenExecute(() -> {
                        h.assertTrue(lagen.size() == 1, "bewegt sich als Stein: " + lagen);
                        weg(h, s);
                        abbauen(h, p, 7, 4);
                    })
                    .thenSucceed();
        });
    }

    /** An Land erstickt die Glockenweberin nicht, sie laeuft ins Wasser zurueck. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 900)
    public static void glockenweberinAnLand(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 40, Blocks.STONE, 8, 5, true);
        for (int dx = 0; dx < 3; dx++)
        {
            for (int dz = -1; dz <= 1; dz++)
            {
                h.getLevel().setBlock(p.offset(4 + dx, -2, dz), Blocks.STONE.defaultBlockState(), 2);
                h.getLevel().setBlock(p.offset(4 + dx, -1, dz), Blocks.WATER.defaultBlockState(), 2);
            }
        }
        sobaldGeladen(h, p, 10, () -> {
            final Glockenweberin g = setze(h, FremdeEntities.GLOCKENWEBERIN.get(), p.west(5));
            g.setAirSupply(1);
            final int[] gesprungen = {0};
            h.onEachTick(() -> gesprungen[0] += g.isAlive() && !g.isInWater() && g.getY() > p.getY() + 0.3 ? 1 : 0);
            h.startSequence()
                    .thenIdle(40)
                    .thenExecute(() -> h.assertTrue(g.getHealth() == g.getMaxHealth(), "erstickt an Land"))
                    .thenWaitUntil(() -> h.assertTrue(g.isInWater(), "noch an Land bei " + (g.getX() - p.getX())))
                    .thenExecute(() -> {
                        h.assertTrue(g.getHealth() == g.getMaxHealth() && gesprungen[0] == 0, "unversehrt und ohne Zappeln, gesprungen " + gesprungen[0]);
                        abbauen(h, p, 8, 5);
                        for (int dx = 0; dx < 3; dx++)
                        {
                            for (int dz = -1; dz <= 1; dz++)
                            {
                                h.getLevel().setBlock(p.offset(4 + dx, -2, dz), Blocks.AIR.defaultBlockState(), 2);
                            }
                        }
                    })
                    .thenSucceed();
        });
    }

    /** Ein Licht dreht sich nie, auch wenn es unterwegs ist. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 300)
    public static void irrlichtGleitetStarr(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 60, Blocks.STONE, 8, 6, true);
        sobaldGeladen(h, p, 10, () -> {
            final Irrlicht i = setze(h, FremdeEntities.IRRLICHT.get(), p.west(5).above(2));
            i.goalSelector.removeAllGoals(g -> true);
            final double[] ruck = {0};
            final Vec3[] zuletzt = {i.position(), Vec3.ZERO};
            h.startSequence()
                    .thenExecuteFor(80, () -> {
                        i.getMoveControl().setWantedPosition(p.getX() + 5.5, p.getY() + 2, p.getZ() + 0.5, 1);
                        final Vec3 schritt = i.position().subtract(zuletzt[0]);
                        ruck[0] = Math.max(ruck[0], schritt.subtract(zuletzt[1]).length());
                        zuletzt[0] = i.position();
                        zuletzt[1] = schritt;
                        h.assertTrue(i.getYRot() == 0 && i.yBodyRot == 0 && i.getYHeadRot() == 0, "dreht sich");
                    })
                    .thenExecute(() -> {
                        h.assertTrue(i.getX() > p.getX() + 1, "kommt voran, steht bei " + (i.getX() - p.getX()));
                        h.assertTrue(ruck[0] < 0.05, "ruckt um " + ruck[0]);
                        i.discard();
                        abbauen(h, p, 8, 6);
                    })
                    .thenSucceed();
        });
    }

    /**
     * Kennt die Welt keinen freien Hort, laesst der Gast trotzdem eine Einladung da, auch einer aus dem Ei und auch im Kreativmodus. Der
     * Hort entsteht, sobald der Eingeladene in der Naehe ist.
     */
    @GameTest(template = TEMPLATE, batch = "rueckmeldung_einladung", timeoutTicks = 400)
    public static void einladungOhneBekanntenHort(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 60, Blocks.STONE, 8, 4, false);
        sobaldGeladen(h, p, 10, () -> {
            final KoenigDaten d = KoenigDaten.get(h.getLevel().getServer());
            final ServerPlayer s = kreativer(h);
            s.moveTo(p.getX() - 3.5, p.getY(), p.getZ() + 0.5);
            final FahlerGast g = starr(h, FremdeEntities.FAHLER_GAST.get(), p.east(4));
            h.assertTrue(g.gastgeber() == s, "auch vor Kreativen verbeugt er sich");
            TestHilfe.unbewohnt(h, p);
            h.assertTrue(Einladung.suche(h.getLevel(), s.blockPosition(), d) == null, "kein Hort bekannt");
            g.verbeuge();
            s.setShiftKeyDown(true);
            s.lookAt(EntityAnchorArgument.Anchor.EYES, g.getBoundingBox().getCenter());
            s.setYHeadRot(s.getYRot());
            h.assertTrue(g.pruefeErwiderung() == s, "erwidert");
            final BlockPos stelle = d.einladungVon(h.getLevel(), s.getUUID());
            h.assertTrue(stelle != null && d.zugesagt(h.getLevel(), stelle), "Stelle zugesagt: " + stelle);
            h.assertTrue(Einladung.passt(h.getLevel(), stelle) && Math.sqrt(stelle.distSqr(p)) >= Einladung.STELLE_MIN - 100, "still, in Ring 4, ein Stueck Weg");
            final ItemStack karte = s.getInventory().items.stream().filter(i -> i.is(FremdeItems.EINLADUNG.get())).findFirst().orElseThrow();
            h.assertTrue(Einladung.pruefe(karte, h.getLevel(), s) && stelle.equals(Einladung.ziel(karte)), "Karte gilt, der Hort wartet");
            // Zum Pruefen wird die zugesagte Stelle hierher verlegt
            d.einladungWeg(h.getLevel(), stelle);
            d.sageZu(h.getLevel(), p, s.getUUID());
            karte.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA, Einladung.karte(p, s.getUUID()).get(net.minecraft.core.component.DataComponents.CUSTOM_DATA));
            h.assertTrue(Einladung.pruefe(karte, h.getLevel(), s), "gilt weiter");
            final BlockPos hort = Einladung.ziel(karte);
            h.assertTrue(h.getLevel().getBlockState(hort).is(FremdeItems.KNOCHENHORT.get()) && !d.zugesagt(h.getLevel(), hort)
                    && s.getUUID().equals(d.eingeladen(h.getLevel(), hort)), "der Hort ist entstanden: " + hort);
            h.getLevel().removeBlock(hort, false);
            h.assertTrue(d.einladungVon(h.getLevel(), s.getUUID()) == null, "aufgeraeumt");
            g.discard();
            weg(h, s);
            abbauen(h, p, 8, 4);
            h.succeed();
        });
    }
}
