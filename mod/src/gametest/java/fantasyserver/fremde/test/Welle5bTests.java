package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.ausruestung.Ausruestung;
import fantasyserver.fremde.bestiarium.Art;
import fantasyserver.fremde.bestiarium.Bestiarium;
import fantasyserver.fremde.bestiarium.BestiariumWissen;
import fantasyserver.fremde.entity.FahlerGast;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Horizontgaenger;
import fantasyserver.fremde.entity.Tiefenchor;
import fantasyserver.fremde.inhalt.Entrueckung;
import fantasyserver.fremde.inhalt.FremdeEffekte;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.spawn.Einbruch;
import fantasyserver.fremde.spawn.Spawner;
import fantasyserver.fremde.unruhe.Stufe;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.wesen.WesenRegister;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.EffectCure;
import net.neoforged.neoforge.common.EffectCures;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.setze;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.starr;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.weg;

/**
 * Welle 5b: Entrueckung, Fahler Gast, Horizontgaenger und Tiefenchor (docs/fremde/08-aberrationen-und-jenseitige.md). Die Tests
 * liegen 40 Bloecke uebereinander, weiter als jede Reichweite der Entrueckung.
 */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class Welle5bTests
{
    private static final String TEMPLATE = "leer";
    private static final String BATCH = "welle5b";
    private static final List<String> JENSEITIGE = List.of("fahler_gast", "horizontgaenger", "tiefenchor");

    private static Holder<Biome> biom(final GameTestHelper h, final ResourceKey<Biome> key)
    {
        return h.getLevel().registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(key);
    }

    private static WesenDefinition def(final String name)
    {
        return WesenRegister.get(Fremde.id(name));
    }

    private static Spawner.Umstaende umstaende(final int ring, final Stufe stufe, final Holder<Biome> biom, final Spawner.Lage lage, final boolean tag)
    {
        return new Spawner.Umstaende(ring, stufe, 0, "sommer", biom, lage, tag ? 15 : 4, tag);
    }

    private static int wissen(final ServerPlayer s, final String name)
    {
        return Bestiarium.wissen(s).eintrag(Fremde.id(name)).stufe();
    }

    // ---------------------------------------------------------------- Einbruch

    /** Jenseitige brechen erst ab Aufgewuehlt und nur in Ring 4 ein, haben kein Spawn-Ei und stehen ausserhalb der Ringe. */
    @GameTest(batch = BATCH, template = TEMPLATE)
    public static void einbruchJenseitige(final GameTestHelper h)
    {
        for (final String n : JENSEITIGE)
        {
            final WesenDefinition d = def(n);
            h.assertTrue(d != null && d.ausserhalb() && d.pruefe().isEmpty(), n + " geladen, gueltig und ausserhalb");
            h.assertTrue(d.daten().einbruch().get().abStufe().orElse(null) == Stufe.AUFGEWUEHLT, n + " ab Aufgewuehlt");
            h.assertTrue(Art.von(d).ring() == Art.RING_AUSSERHALB, n + " im Bestiarium ausserhalb der Ringe");
            h.assertFalse(BuiltInRegistries.ITEM.containsKey(Fremde.id(n + "_spawn_egg")), n + " ohne Spawn-Ei");
        }
        final Holder<Biome> ebene = biom(h, Biomes.PLAINS);
        final WesenDefinition gast = def("fahler_gast");
        h.assertTrue(Einbruch.chance(gast, umstaende(4, Stufe.AUFGEWUEHLT, ebene, Spawner.Lage.OBERFLAECHE, false)) == 0.003, "Gast nachts in Ring 4");
        h.assertTrue(Einbruch.chance(gast, umstaende(4, Stufe.UNRUHIG, ebene, Spawner.Lage.OBERFLAECHE, false)) == 0, "Gast nicht bei Unruhig");
        h.assertTrue(Einbruch.chance(gast, umstaende(3, Stufe.ERWACHT, ebene, Spawner.Lage.OBERFLAECHE, false)) == 0, "Gast nie in Ring 3");
        h.assertTrue(Einbruch.chance(gast, umstaende(4, Stufe.ERWACHT, ebene, Spawner.Lage.OBERFLAECHE, true)) == 0, "Gast nicht am Tag");
        final WesenDefinition horizont = def("horizontgaenger");
        final Spawner.Umstaende abend = umstaende(4, Stufe.AUFGEWUEHLT, ebene, Spawner.Lage.OBERFLAECHE, true);
        h.assertTrue(Einbruch.chance(horizont, abend, 12500) > 0, "Horizontgaenger in der Abenddaemmerung");
        h.assertTrue(Einbruch.chance(horizont, abend, 23000) > 0, "Horizontgaenger in der Morgendaemmerung");
        h.assertTrue(Einbruch.chance(horizont, abend, 6000) == 0, "Horizontgaenger nicht mittags");
        h.assertTrue(Einbruch.chance(horizont, abend) == 0, "ohne Tageszeit keine Daemmerung");
        final WesenDefinition chor = def("tiefenchor");
        h.assertTrue(Einbruch.chance(chor, umstaende(4, Stufe.AUFGEWUEHLT, biom(h, Biomes.DEEP_OCEAN), Spawner.Lage.WASSER, true)) == 0.002,
                "Chor in der Tiefsee");
        h.assertTrue(Einbruch.chance(chor, umstaende(4, Stufe.AUFGEWUEHLT, biom(h, Biomes.WARM_OCEAN), Spawner.Lage.WASSER, true)) == 0,
                "Chor nicht im flachen Meer");
        // Daemmerung gibt es auch ohne Einbruch (Seehals)
        final WesenDefinition.Daten d = def("stueckwerk").daten();
        final WesenDefinition.Spawn abends = new WesenDefinition.Spawn(d.spawn().licht(), "daemmerung", d.spawn().gruppe(), d.spawn().gewicht());
        final WesenDefinition.Daten normal = new WesenDefinition.Daten(d.wesen(), d.typ(), d.verhalten(), d.heimatring(), d.wanderzeit(), d.grenze(),
                d.rueckdraengenKills(), d.aktiv(), d.biome(), d.orte(), d.vorstoss(), abends, d.elite(), d.varianten(), d.familie(), d.orteSaison(),
                Optional.empty());
        h.assertTrue(new WesenDefinition(Fremde.id("probe"), Fremde.id("stueckwerk"), normal).pruefe().isEmpty(), "Daemmerung ohne Einbruch");
        h.succeed();
    }

    // ---------------------------------------------------------------- Entrueckung

    /** Stufen, Schutz durch den Fahlen Schleier, Chorstein, Milch hilft nicht, Wirkung und Abbau im Licht. */
    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 300)
    public static void entrueckungStufen(final GameTestHelper h)
    {
        final Set<EffectCure> heilungen = new HashSet<>();
        FremdeEffekte.ENTRUECKUNG.value().fillEffectCures(heilungen, new MobEffectInstance(FremdeEffekte.ENTRUECKUNG, 100));
        h.assertTrue(heilungen.isEmpty(), "weder Milch noch Totem");
        final BlockPos p = plattform(h, 20, Blocks.STONE, 4, 4, true);
        sobaldGeladen(h, p, 6, () -> {
            final ServerPlayer s = ueberlebender(h, p);
            h.assertTrue(Entrueckung.steigere(s, 1, 400) == 1, "Stufe I");
            h.assertTrue(Entrueckung.steigere(s, 3, 400) == 3, "Stufe III");
            h.assertTrue(Entrueckung.steigere(s, 1, 400) == 3, "niedrigere Stufe senkt nicht");
            s.removeEffectsCuredBy(EffectCures.MILK);
            h.assertTrue(Entrueckung.stufe(s) == 3, "Milch hilft nicht");
            Entrueckung.wirke(s, 3, 0);
            h.assertTrue(s.hasEffect(MobEffects.WEAKNESS) && s.hasEffect(MobEffects.DARKNESS) && s.hasEffect(MobEffects.CONFUSION),
                    "Leere: Schwaeche, Dunkelheit, Uebelkeit");
            s.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Ausruestung.FAHLER_SCHLEIER.get()));
            h.assertTrue(Entrueckung.steigere(s, 1, 400) == 2, "Schleier begrenzt auf II");
            h.assertTrue(Entrueckung.steigere(s, 3, 400) == 2, "Schleier haelt bei II");
            s.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
            final ItemStack stein = new ItemStack(FremdeItems.CHORSTEIN.get());
            s.setItemInHand(InteractionHand.MAIN_HAND, stein);
            stein.use(h.getLevel(), s, InteractionHand.MAIN_HAND);
            h.assertTrue(Entrueckung.stufe(s) == 1 && stein.isEmpty(), "Chorstein nimmt eine Stufe und ist verbraucht");
            h.getLevel().setBlock(p.above(2), Blocks.SEA_LANTERN.defaultBlockState(), 3);
            h.startSequence().thenWaitUntil(() -> TestHilfe.lichtDa(h, Entrueckung.hell(s), "Licht"))
                    .thenExecute(() -> {
                        h.assertTrue(Entrueckung.abbau(s, Entrueckung.ABBAU_TICKS - 60) == 1, "vor einer Minute noch da");
                        h.assertTrue(Entrueckung.abbau(s, 60) == 0, "nach einer Minute im Licht weg");
                        weg(h, s);
                        abbauen(h, p, 4, 4);
                        h.succeed();
                    });
        });
    }

    // ---------------------------------------------------------------- Fahler Gast

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 300)
    public static void fahlerGastVerbeugung(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 60, Blocks.STONE, 6, 4, true);
        sobaldGeladen(h, p, 8, () -> {
            final ServerPlayer s = ueberlebender(h, p.west(4));
            final FahlerGast g = starr(h, FremdeEntities.FAHLER_GAST.get(), p.east(4));
            h.assertTrue(Entrueckung.aura(s) == 1 && Entrueckung.stufe(s) == 1, "in 16 Bloecken Entrueckung I");
            h.assertTrue(g.pruefeErwiderung() == null, "ohne Verbeugung nichts");
            g.verbeuge();
            h.assertTrue(g.verbeugtSich(), "verbeugt sich");
            h.assertTrue(g.pruefeErwiderung() == null, "nicht ohne Schleichen");
            s.setShiftKeyDown(true);
            s.lookAt(EntityAnchorArgument.Anchor.EYES, g.getBoundingBox().getCenter());
            s.setYHeadRot(s.getYRot());
            h.assertTrue(g.blickt(s), "sieht ihn an");
            h.assertTrue(g.pruefeErwiderung() == s && g.gehtGerade(), "Verbeugung erwidert, er geht");
            h.assertTrue(wissen(s, "fahler_gast") >= BestiariumWissen.BEOBACHTET, "zaehlt als beobachtet");
            h.startSequence().thenWaitUntil(() -> h.assertTrue(g.isRemoved(), "verschwunden"))
                    .thenExecute(() -> {
                        weg(h, s);
                        abbauen(h, p, 6, 4);
                        h.succeed();
                    });
        });
    }

    // ---------------------------------------------------------------- Horizontgaenger

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void horizontgaengerBlick(final GameTestHelper h)
    {
        final Vec3 weg = Horizontgaenger.fluchtPunkt(Vec3.ZERO, new Vec3(10, 0, 0));
        h.assertTrue(Math.abs(weg.x + Horizontgaenger.TEMPO_MAX) < 1e-6 && weg.z == 0, "weicht zurueck: " + weg);
        h.assertTrue(Horizontgaenger.fluchtPunkt(Vec3.ZERO, new Vec3(90, 0, 0)) == Vec3.ZERO, "bleibt, wenn man weit weg ist");
        final BlockPos p = plattform(h, 100, Blocks.STONE, 5, 7, true);
        sobaldGeladen(h, p, 8, () -> {
            final ServerPlayer s = ueberlebender(h, p.west(3));
            final Horizontgaenger g = starr(h, FremdeEntities.HORIZONTGAENGER.get(), p.east(3));
            g.festhalten();
            h.assertTrue(g.isInvulnerableTo(h.getLevel().damageSources().playerAttack(s)) && !g.hurt(h.getLevel().damageSources().playerAttack(s), 10),
                    "unverwundbar");
            h.assertTrue(g.getarnt(), "das Bestiarium findet ihn nicht von selbst");
            h.assertFalse(g.angesehen(s, Horizontgaenger.BLICK_TICKS - 1), "kurz hinsehen reicht nicht");
            h.assertTrue(g.angesehen(s, 1) && Entrueckung.stufe(s) == 2, "zwei Sekunden: Entrueckung II");
            h.assertTrue(g.durchsFernrohr(s) && !g.durchsFernrohr(s), "durchs Fernrohr einmal gezaehlt");
            h.assertTrue(wissen(s, "horizontgaenger") >= BestiariumWissen.GESICHTET, "gesichtet");
            g.discard();
            weg(h, s);
            abbauen(h, p, 5, 7);
            h.succeed();
        });
    }

    // ---------------------------------------------------------------- Tiefenchor

    private static BlockPos becken(final GameTestHelper h, final int hoehe, final int r, final int tiefe)
    {
        final BlockPos p = h.absolutePos(new BlockPos(1, 0, 1)).above(hoehe);
        TestChunks.laden(h, p, r + 4);
        for (int dx = -r - 1; dx <= r + 1; dx++)
        {
            for (int dz = -r - 1; dz <= r + 1; dz++)
            {
                final boolean rand = Math.abs(dx) > r || Math.abs(dz) > r;
                h.getLevel().setBlock(p.offset(dx, -1, dz), Blocks.STONE.defaultBlockState(), 3);
                for (int dy = 0; dy < tiefe + 3; dy++)
                {
                    final Block b = dy < tiefe ? (rand ? Blocks.STONE : Blocks.WATER) : Blocks.AIR;
                    h.getLevel().setBlock(p.offset(dx, dy, dz), b.defaultBlockState(), 3);
                }
            }
        }
        return p;
    }

    private static void leeren(final GameTestHelper h, final BlockPos p, final int r, final int hoehe)
    {
        for (int dx = -r - 1; dx <= r + 1; dx++)
        {
            for (int dz = -r - 1; dz <= r + 1; dz++)
            {
                for (int dy = -1; dy <= hoehe; dy++)
                {
                    h.getLevel().setBlock(p.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
    }

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 300)
    public static void tiefenchorSingt(final GameTestHelper h)
    {
        h.assertTrue(Tiefenchor.liedStufe(5) == 2 && Tiefenchor.liedStufe(4) == 1 && Tiefenchor.liedStufe(3) == 0, "jeder Gefallene eine Stufe weniger");
        final BlockPos p = becken(h, 140, 7, 4);
        sobaldGeladen(h, p, 10, () -> {
            final Tiefenchor erster = setze(h, FremdeEntities.TIEFENCHOR.get(), p.above(1));
            h.startSequence().thenWaitUntil(() -> h.assertTrue(erster.chor() != null && erster.zaehle() == Tiefenchor.SAENGER,
                            "fuenf Saenger, sind " + erster.zaehle()))
                    .thenExecute(() -> {
                        final List<Tiefenchor> chor = h.getLevel().getEntitiesOfClass(Tiefenchor.class, erster.getBoundingBox().inflate(16),
                                t -> erster.chor().equals(t.chor()));
                        h.assertTrue(chor.size() == Tiefenchor.SAENGER && chor.stream().allMatch(t -> t.mitte().equals(erster.mitte())),
                                "alle im selben Chor");
                        final ServerPlayer s = ueberlebender(h, p.east(9).above(4));
                        h.assertTrue(Entrueckung.aura(s) == 2, "Lied: Entrueckung II");
                        h.assertFalse(fantasyserver.fremde.entity.Uferschlinger.beute(s), "an Land keine Beute");
                        erster.kill();
                        final Tiefenchor zweiter = chor.stream().filter(t -> t != erster).findFirst().orElseThrow();
                        h.startSequence().thenWaitUntil(() -> h.assertTrue(zweiter.lebende() == 4, "vier Saenger"))
                                .thenExecute(() -> {
                                    Entrueckung.senke(s, 3);
                                    h.assertTrue(Entrueckung.aura(s) == 1, "vier Saenger: Entrueckung I");
                                    chor.forEach(t -> t.discard());
                                    weg(h, s);
                                    leeren(h, p, 7, 7);
                                    h.succeed();
                                });
                    });
        });
    }

    // ---------------------------------------------------------------- Ausruestung

    @GameTest(batch = BATCH, template = TEMPLATE)
    public static void ausruestungDerJenseitigen(final GameTestHelper h)
    {
        final ItemStack schleier = new ItemStack(Ausruestung.FAHLER_SCHLEIER.get());
        h.assertTrue(schleier.is(ItemTags.HEAD_ARMOR) && schleier.is(ItemTags.TRIMMABLE_ARMOR), "Schleier ist ein Helm");
        h.assertTrue(new ItemStack(FremdeItems.GELBES_TUCH.get()).is(ItemTags.TRIM_MATERIALS), "Gelbes Tuch ist Besatz");
        h.assertTrue(h.getLevel().getRecipeManager().byKey(Fremde.id("fahler_schleier")).isPresent(), "Rezept des Schleiers");
        h.succeed();
    }
}
