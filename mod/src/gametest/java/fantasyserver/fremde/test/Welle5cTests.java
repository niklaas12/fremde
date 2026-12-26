package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.ausruestung.Ausruestung;
import fantasyserver.fremde.bestiarium.Art;
import fantasyserver.fremde.entity.Dunkelgestirn;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Traumschlaefer;
import fantasyserver.fremde.inhalt.Entrueckung;
import fantasyserver.fremde.inhalt.FremdeEffekte;
import fantasyserver.fremde.spawn.Einbruch;
import fantasyserver.fremde.spawn.Spawner;
import fantasyserver.fremde.unruhe.Stufe;
import fantasyserver.fremde.welt.FremdeDaten;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.wesen.WesenRegister;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.starr;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.weg;

/**
 * Welle 5c: Dunkelgestirn und Traumschlaefer (docs/fremde/08-aberrationen-und-jenseitige.md, Abschnitt 5.2). Die Tests liegen
 * weit auseinander: Der Traumschlaefer bringt in 48 Bloecken Entrueckung, das Gestirn in 24 Bloecken Dunkelheit.
 */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class Welle5cTests
{
    private static final String TEMPLATE = "leer";
    private static final String BATCH = "welle5c";

    private static WesenDefinition def(final String name)
    {
        return WesenRegister.get(Fremde.id(name));
    }

    // ---------------------------------------------------------------- Einbruch und Traum

    /** Beide brechen nur in Ring 4 ab Aufgewuehlt ein. Der Traum vervielfacht Aberrationen, die Traumruhe haelt sie fern. */
    @GameTest(batch = BATCH, template = TEMPLATE)
    public static void einbruchUndTraum(final GameTestHelper h)
    {
        final var ebene = h.getLevel().registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.PLAINS);
        for (final String n : List.of("dunkelgestirn", "traumschlaefer"))
        {
            final WesenDefinition d = def(n);
            h.assertTrue(d != null && d.ausserhalb() && d.pruefe().isEmpty(), n + " geladen und gueltig");
            h.assertTrue(Art.von(d).ring() == Art.RING_AUSSERHALB, n + " ausserhalb der Ringe");
            h.assertFalse(BuiltInRegistries.ITEM.containsKey(Fremde.id(n + "_spawn_egg")), n + " ohne Spawn-Ei");
            h.assertFalse(Einbruch.aberration(d), n + " ist keine Aberration");
            h.assertTrue(Einbruch.chance(d, new Spawner.Umstaende(4, Stufe.UNRUHIG, 0, "sommer", ebene, Spawner.Lage.OBERFLAECHE, 15, true)) == 0,
                    n + " nicht bei Unruhig");
        }
        h.assertTrue(Einbruch.chance(def("traumschlaefer"), new Spawner.Umstaende(4, Stufe.AUFGEWUEHLT, 0, "sommer", ebene, Spawner.Lage.OBERFLAECHE,
                15, true)) == 0.001, "Traumschlaefer 0,1 %");
        h.assertTrue(Einbruch.aberration(def("stueckwerk")), "Stueckwerk ist eine Aberration");
        final Spawner.Umstaende unruhig = new Spawner.Umstaende(4, Stufe.UNRUHIG, 0, "sommer", ebene, Spawner.Lage.OBERFLAECHE, 15, true);
        final WesenDefinition traum = Einbruch.wuerfeln(unruhig, -1, RandomSource.create(1), 1000, false);
        h.assertTrue(traum != null && Einbruch.aberration(traum), "im Traum kommen Aberrationen");
        h.assertTrue(Einbruch.wuerfeln(unruhig, -1, RandomSource.create(1), 1000, true) == null, "in der Traumruhe keine");
        h.succeed();
    }

    // ---------------------------------------------------------------- Dunkelgestirn

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 300)
    public static void dunkelgestirnSog(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.STONE, 6, 9, true);
        sobaldGeladen(h, p, 8, () -> {
            final Dunkelgestirn g = starr(h, FremdeEntities.DUNKELGESTIRN.get(), p.above(5));
            h.assertTrue(g.fuerstenProfil(), "Fuersten-Profil");
            final ServerPlayer s = ueberlebender(h, p.west(3));
            h.assertTrue(g.verdunkle() == 1 && s.hasEffect(MobEffects.DARKNESS), "Dunkelheit in 24 Bloecken");
            // Der frische Spieler ist kurz unverwundbar: gezaehlt wird der Treffer, sichtbar ist der Zug zum Gestirn
            s.setDeltaMovement(Vec3.ZERO);
            h.assertTrue(g.puls(h.getLevel()) == 1 && s.getDeltaMovement().y > 0, "Leerenpuls trifft und zieht");
            s.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, new ItemStack(fantasyserver.fremde.inhalt.FremdeItems.GELBES_ZEICHEN.get()));
            h.assertTrue(g.puls(h.getLevel()) == 0, "Gelbes Zeichen: der Leerenpuls verschont den Traeger");
            s.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, ItemStack.EMPTY);
            final ItemEntity stein = new ItemEntity(h.getLevel(), p.getX() + 3.5, p.getY(), p.getZ() + 0.5, new ItemStack(Items.COBBLESTONE));
            h.getLevel().addFreshEntity(stein);
            h.startSequence().thenWaitUntil(() -> h.assertTrue(g.beuteAnzahl() == 1 && stein.isNoGravity(), "Stein wird angezogen"))
                    .thenWaitUntil(() -> h.assertTrue(stein.position().distanceTo(g.getBoundingBox().getCenter()) < Dunkelgestirn.UMLAUF + 0.5,
                            "Stein kreist"))
                    .thenExecute(() -> {
                        g.kill();
                        h.assertFalse(stein.isNoGravity(), "beim Tod faellt der Stein");
                        stein.discard();
                        weg(h, s);
                        abbauen(h, p, 6, 9);
                        h.succeed();
                    });
        });
    }

    // ---------------------------------------------------------------- Traumschlaefer

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 300)
    public static void traumschlaeferWacht(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 110, Blocks.STONE, 7, 5, true);
        sobaldGeladen(h, p, 10, () -> {
            final Traumschlaefer t = starr(h, FremdeEntities.TRAUMSCHLAEFER.get(), p);
            final ServerPlayer s = ueberlebender(h, p.west(5));
            h.assertTrue(!t.wach() && t.entrueckung() == 1 && t.fuerstenProfil(), "schlaeft und traeumt");
            h.assertTrue(Traumschlaefer.traeumtNahe(h.getLevel(), Vec3.atCenterOf(p.east(40))), "Traum reicht weit");
            final FremdeDaten daten = FremdeDaten.get(h.getLevel().getServer());
            final long region = fantasyserver.fremde.unruhe.Unruhe.region(p.east(40));
            daten.setzeEinbruchRuhe(region, daten.aktiveTicks() + 1000);
            h.assertFalse(fantasyserver.fremde.spawn.Einbruch.erlaubt(h.getLevel(), p.west(5), p.east(40), false), "Abklingzeit der Region");
            h.assertTrue(fantasyserver.fremde.spawn.Einbruch.erlaubt(h.getLevel(), p.west(5), p.east(40), true), "im Traum ohne Abklingzeit");
            daten.setzeEinbruchRuhe(region, 0);
            h.assertTrue(Entrueckung.aura(s) == 1, "Entrueckung I in 48 Bloecken");
            t.setHealth(100);
            h.startSequence().thenWaitUntil(() -> h.assertTrue(t.getHealth() > 100, "heilt im Schlaf"))
                    .thenExecute(() -> {
                        t.hurt(h.getLevel().damageSources().playerAttack(s), 5);
                        h.assertTrue(t.wach() && t.entrueckung() == 0, "getroffen wacht er auf");
                        h.assertFalse(Traumschlaefer.traeumtNahe(h.getLevel(), Vec3.atCenterOf(p)), "wach traeumt er nicht");
                        s.setDeltaMovement(Vec3.ZERO);
                        h.assertTrue(t.traumschlag(h.getLevel()) == 1 && s.getDeltaMovement().x < 0, "Traumschlag trifft und stoesst weg");
                        t.einschlafen();
                        h.assertTrue(!t.wach() && t.getHealth() == t.getMaxHealth(), "schlaeft wieder ein und heilt ganz");
                        t.kill();
                        h.assertTrue(FremdeDaten.get(h.getLevel().getServer()).traumRuht(p.east(50), Traumschlaefer.TRAUM), "Traumruhe");
                        weg(h, s);
                        abbauen(h, p, 7, 5);
                        h.succeed();
                    });
        });
    }

    /** Wach folgt auf das Ausholen ein Stampfer, der Spieler am Boden trifft (durch den Traumschlag allein waere es weniger). */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 500)
    public static void traumschlaeferStampft(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 170, Blocks.STONE, 7, 5, true);
        sobaldGeladen(h, p, 10, () -> {
            final Traumschlaefer t = FremdeEntities.TRAUMSCHLAEFER.get().create(h.getLevel());
            t.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 0, 0);
            t.setPersistenceRequired();
            h.getLevel().addFreshEntity(t);
            final ServerPlayer s = ueberlebender(h, p.west(5));
            final int[] stampfer = {0};
            t.wecken();
            h.onEachTick(() -> {
                s.setHealth(s.getMaxHealth());
                s.setPos(p.getX() - 4.5, p.getY(), p.getZ() + 0.5);
                s.setOnGround(true);
                if (s.getLastDamageSource() != null && s.getLastDamageSource().is(net.minecraft.world.damagesource.DamageTypes.MOB_ATTACK))
                {
                    stampfer[0]++;
                }
            });
            h.startSequence().thenWaitUntil(() -> h.assertTrue(stampfer[0] > 0, "Stampfer trifft")).thenExecute(() -> {
                t.discard();
                weg(h, s);
                abbauen(h, p, 7, 5);
                h.succeed();
            });
        });
    }

    /** Ein Schlag endet wieder, sonst spielt die Angriffsanimation nur ein einziges Mal (alle drei Basisklassen). */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void schlagEndet(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 200, Blocks.STONE, 4, 4, true);
        sobaldGeladen(h, p, 6, () -> {
            final List<net.minecraft.world.entity.Mob> alle = List.of(FremdeEntities.GRABWUEHLER.get().create(h.getLevel()),
                    FremdeEntities.BRUTLING.get().create(h.getLevel()), FremdeEntities.FROSTWOLF.get().create(h.getLevel()));
            // Ohne Welt-Takt: der Brutling verginge ohne seinen Sack
            alle.forEach(m -> {
                m.setPos(Vec3.atBottomCenterOf(p));
                m.swing(InteractionHand.MAIN_HAND);
                h.assertTrue(m.swinging, "schlaegt zu");
                for (int i = 0; i < 10; i++)
                {
                    m.aiStep();
                }
                h.assertFalse(m.swinging, "Schlag endet: " + m.getType());
            });
            abbauen(h, p, 4, 4);
            h.succeed();
        });
    }

    // ---------------------------------------------------------------- Traumfaenger

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void traumfaengerHalbiert(final GameTestHelper h)
    {
        h.assertTrue(h.getLevel().getRecipeManager().byKey(Fremde.id("traumfaenger")).isPresent(), "Rezept des Traumfaengers");
        final BlockPos p = plattform(h, 60, Blocks.STONE, 4, 4, true);
        sobaldGeladen(h, p, 6, () -> {
            final ServerPlayer s = ueberlebender(h, p);
            s.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Ausruestung.TRAUMFAENGER.get()));
            Entrueckung.steigere(s, 1, 400);
            h.assertTrue(s.getEffect(FremdeEffekte.ENTRUECKUNG).getDuration() == 200, "halb so lange");
            weg(h, s);
            abbauen(h, p, 4, 4);
            h.succeed();
        });
    }
}
