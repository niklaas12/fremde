package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.ausruestung.Ausruestung;
import fantasyserver.fremde.ausruestung.Gliederkette;
import fantasyserver.fremde.bestiarium.Art;
import fantasyserver.fremde.entity.Abkoemmling;
import fantasyserver.fremde.entity.Brutling;
import fantasyserver.fremde.entity.Brutsack;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Gliederwurm;
import fantasyserver.fremde.entity.GliederwurmGlied;
import fantasyserver.fremde.entity.Lotverderber;
import fantasyserver.fremde.entity.Stueckwerk;
import fantasyserver.fremde.entity.Tauschling;
import fantasyserver.fremde.entity.Zehrling;
import fantasyserver.fremde.inhalt.Genuegsamkeit;
import fantasyserver.fremde.spawn.Einbruch;
import fantasyserver.fremde.spawn.Spawner;
import fantasyserver.fremde.unruhe.Stufe;
import fantasyserver.fremde.wesen.Vorkommen;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.wesen.WesenRegister;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.setze;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.starr;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.weg;

/** Welle 5a: Einbruch der Wesen ausserhalb der Stufen und die sechs Aberrationen (docs/fremde/08-aberrationen-und-jenseitige.md). */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class Welle5aTests
{
    private static final String TEMPLATE = "leer";
    private static final String BATCH = "welle5a";
    private static final List<String> ABERRATIONEN = List.of("stueckwerk", "gliederwurm", "tauschling", "brutsack", "lotverderber", "zehrling");

    private static Holder<Biome> biom(final GameTestHelper h, final ResourceKey<Biome> key)
    {
        return h.getLevel().registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(key);
    }

    private static boolean gibt(final net.minecraft.world.item.Item item, final Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribut,
                                final double wert)
    {
        return new ItemStack(item).getAttributeModifiers().modifiers().stream()
                .anyMatch(m -> m.attribute().is(attribut) && Math.abs(m.modifier().amount() - wert) < 1.0E-6);
    }

    private static WesenDefinition def(final String name)
    {
        return WesenRegister.get(Fremde.id(name));
    }

    // ---------------------------------------------------------------- Einbruch

    /** Alle Aberrationen sind ausserhalb der Stufen: nie aus dem normalen Spawner, eigene Chance je Ring und Stufe. */
    @GameTest(batch = BATCH, template = TEMPLATE)
    public static void einbruchRegeln(final GameTestHelper h)
    {
        for (final String n : ABERRATIONEN)
        {
            final WesenDefinition d = def(n);
            h.assertTrue(d != null && d.ausserhalb(), n + " geladen und ausserhalb");
            for (final Spawner.Lage lage : Spawner.Lage.values())
            {
                h.assertFalse(Spawner.lagePasst(d, Vorkommen.Grund.JA, lage, "sommer"), n + " nie aus dem normalen Spawner");
            }
            h.assertTrue(Art.von(d).ring() == Art.RING_AUSSERHALB, n + " im Bestiarium ausserhalb der Ringe");
        }
        final Holder<Biome> ebene = biom(h, Biomes.PLAINS);
        final Holder<Biome> wueste = biom(h, Biomes.DESERT);
        final WesenDefinition stueck = def("stueckwerk");
        h.assertTrue(Einbruch.chance(stueck, new Spawner.Umstaende(4, Stufe.UNRUHIG, 0, "sommer", ebene, Spawner.Lage.OBERFLAECHE, 15, true)) == 0.01, "Ring 4");
        h.assertTrue(Einbruch.chance(stueck, new Spawner.Umstaende(3, Stufe.UNRUHIG, 0, "sommer", ebene, Spawner.Lage.OBERFLAECHE, 15, true)) == 0.005, "Ring 3");
        h.assertTrue(Einbruch.chance(stueck, new Spawner.Umstaende(2, Stufe.ERWACHT, 0, "sommer", ebene, Spawner.Lage.OBERFLAECHE, 15, true)) == 0, "nie Ring 2");
        h.assertTrue(Einbruch.chance(stueck, new Spawner.Umstaende(4, Stufe.WACHSAM, 0, "sommer", ebene, Spawner.Lage.OBERFLAECHE, 15, true)) == 0, "erst ab Unruhig");
        h.assertTrue(Einbruch.chance(def("brutsack"), new Spawner.Umstaende(3, Stufe.ERWACHT, 0, "sommer", ebene, Spawner.Lage.OBERFLAECHE, 15, true)) == 0,
                "Brutsack nur in Ring 4");
        final WesenDefinition zehr = def("zehrling");
        h.assertTrue(Einbruch.chance(zehr, new Spawner.Umstaende(4, Stufe.UNRUHIG, 0, "sommer", ebene, Spawner.Lage.OBERFLAECHE, 4, true)) == 0, "Zehrling nicht am Tag");
        h.assertTrue(Einbruch.chance(zehr, new Spawner.Umstaende(4, Stufe.UNRUHIG, 0, "sommer", ebene, Spawner.Lage.OBERFLAECHE, 4, false)) > 0, "Zehrling nachts");
        final WesenDefinition wurm = def("gliederwurm");
        h.assertTrue(Einbruch.chance(wurm, new Spawner.Umstaende(4, Stufe.UNRUHIG, 0, "sommer", ebene, Spawner.Lage.OBERFLAECHE, 15, true)) == 0, "Wurm nicht auf der Ebene");
        h.assertTrue(Einbruch.chance(wurm, new Spawner.Umstaende(4, Stufe.UNRUHIG, 0, "sommer", wueste, Spawner.Lage.OBERFLAECHE, 15, true)) > 0, "Wurm in der Wueste");
        h.assertTrue(Einbruch.chance(wurm, new Spawner.Umstaende(3, Stufe.UNRUHIG, 0, "sommer", ebene, Spawner.Lage.UNTERGRUND, 0, true)) > 0, "Wurm im Untergrund");
        h.succeed();
    }

    /** Die Pruefung der Daten haelt falsche Einbruch-Angaben, Eliten und Wanderung fern. */
    @GameTest(batch = BATCH, template = TEMPLATE)
    public static void einbruchDaten(final GameTestHelper h)
    {
        final WesenDefinition stueck = def("stueckwerk");
        h.assertTrue(stueck.pruefe().isEmpty(), "Stueckwerk gueltig");
        final WesenDefinition.Daten falsch = stueck.daten().mitEinbruch(Optional.of(new WesenDefinition.Einbruch(Map.of("5", 0.1, "4", 2.0), "irgendwann")));
        final List<String> fehler = new WesenDefinition(stueck.id(), stueck.entity(), falsch).pruefe();
        h.assertTrue(fehler.size() == 3, "Ring 5, Chance 2 und Stufe: " + fehler);
        final WesenDefinition.Daten d = stueck.daten();
        final WesenDefinition.Daten wandert = new WesenDefinition.Daten(d.wesen(), d.typ(), d.verhalten(), d.heimatring(), 30, d.grenze(),
                d.rueckdraengenKills(), d.aktiv(), d.biome(), d.orte(), d.vorstoss(), d.spawn(), Optional.of(Fremde.id("stueckwerk")), List.of(),
                d.familie(), d.orteSaison(), d.einbruch());
        h.assertTrue(new WesenDefinition(stueck.id(), stueck.entity(), wandert).pruefe().size() == 2, "Elite und Wanderung");
        h.succeed();
    }

    // ---------------------------------------------------------------- Stueckwerk

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void stueckwerkFormen(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 20, Blocks.STONE, 5, 4, true);
        sobaldGeladen(h, p, 8, () -> {
            final Stueckwerk w = starr(h, FremdeEntities.STUECKWERK.get(), p.east(2));
            w.setzeForm(Stueckwerk.Form.FROST);
            h.assertTrue(w.faktor(h.getLevel().damageSources().inFire()) == Stueckwerk.SCHWAECHE, "Frost: Feuer schadet mehr");
            h.assertFalse(w.canFreeze(), "Frost: friert nicht");
            w.setzeForm(Stueckwerk.Form.GLUT);
            h.assertTrue(w.fireImmune(), "Glut: feuerfest");
            w.setzeForm(Stueckwerk.Form.DORN);
            h.assertTrue(w.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) >= 1, "Dorn: unverrueckbar");
            w.setzeForm(Stueckwerk.Form.KRAEHE);
            h.assertTrue(w.getAttributeValue(Attributes.MOVEMENT_SPEED) > 0.3, "Kraehe: schnell");
            h.assertTrue(w.faktor(h.getLevel().damageSources().inFire()) == 1f, "Kraehe: Feuer normal");
            w.setzeForm(Stueckwerk.Form.FROST);
            h.assertTrue(Math.abs(w.getAttributeValue(Attributes.MOVEMENT_SPEED) - 0.3) < 1e-6, "Frost: normales Tempo");
            h.assertTrue(w.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) < 1, "Frost: Dorn-Standfestigkeit weg");
            w.kuendigeAn();
            h.assertTrue(w.wechseltGerade() && w.bisWechsel() == Stueckwerk.WECHSEL_TICKS, "Ankuendigung eine Sekunde");
            h.assertFalse(w.doHurtTarget(w), "kein Angriff waehrend der Ankuendigung");
            final Stueckwerk lebendig = setze(h, FremdeEntities.STUECKWERK.get(), p.west(2));
            lebendig.kuendigeAn();
            h.startSequence().thenWaitUntil(() -> h.assertTrue(lebendig.form() == Stueckwerk.Form.GLUT, "nach der Ankuendigung Glut"))
                    .thenExecute(() -> {
                        h.assertFalse(lebendig.wechseltGerade(), "Wechsel vorbei");
                        abbauen(h, p, 5, 4);
                        h.succeed();
                    });
        });
    }

    // ---------------------------------------------------------------- Gliederwurm

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void gliederwurmGlieder(final GameTestHelper h)
    {
        h.assertTrue(Gliederwurm.sollVerloren(80, 80) == 0 && Gliederwurm.sollVerloren(60, 80) == 1 && Gliederwurm.sollVerloren(40, 80) == 2
                && Gliederwurm.sollVerloren(19, 80) == 3, "eines je Viertel");
        final BlockPos p = plattform(h, 36, Blocks.STONE, 5, 4, true);
        sobaldGeladen(h, p, 8, () -> {
            final Gliederwurm w = starr(h, FremdeEntities.GLIEDERWURM.get(), p);
            final double tempo = w.getAttributeValue(Attributes.MOVEMENT_SPEED);
            w.hurt(h.getLevel().damageSources().generic(), 21);
            h.assertTrue(w.verloren() == 1, "ein Glied ab, sind " + w.verloren());
            h.assertTrue(w.getAttributeValue(Attributes.MOVEMENT_SPEED) > tempo, "Kopf schneller");
            final List<GliederwurmGlied> glieder = h.getLevel().getEntitiesOfClass(GliederwurmGlied.class, w.getBoundingBox().inflate(8),
                    g -> w.getUUID().equals(g.mutter()));
            h.assertTrue(glieder.size() == 1 && glieder.get(0).lebenszeit() == Gliederwurm.GLIED_TICKS, "Glied kaempft 20 Sekunden");
            w.kill();
            h.assertTrue(glieder.get(0).isRemoved(), "Glied vergeht mit dem Kopf");
            abbauen(h, p, 5, 4);
            h.succeed();
        });
    }

    // ---------------------------------------------------------------- Tauschling

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void tauschlingTauscht(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 52, Blocks.STONE, 5, 5, true);
        sobaldGeladen(h, p, 8, () -> {
            final ServerPlayer s = ueberlebender(h, p.west(3));
            final Tauschling t = starr(h, FremdeEntities.TAUSCHLING.get(), p.east(3));
            final Vec3 a = s.position();
            final Vec3 b = t.position();
            h.assertTrue(t.tauschen(s), "tauscht");
            h.assertTrue(s.position().distanceTo(b) < 0.1 && t.position().distanceTo(a) < 0.1, "Plaetze getauscht");
            // Loch ohne Boden (mehr als 3 Bloecke Fall) und Lava sind nie sicher
            h.getLevel().setBlock(p.below(), Blocks.AIR.defaultBlockState(), 2);
            h.assertFalse(Tauschling.sicher(h.getLevel(), Vec3.atBottomCenterOf(p), s), "kein tiefer Fall");
            h.getLevel().setBlock(p.north(2), Blocks.LAVA.defaultBlockState(), 2);
            h.assertFalse(Tauschling.sicher(h.getLevel(), Vec3.atBottomCenterOf(p.north(2)), s), "keine Lava");
            h.assertTrue(Tauschling.sicher(h.getLevel(), Vec3.atBottomCenterOf(p.south(2)), s), "fester Boden ist sicher");
            weg(h, s);
            abbauen(h, p, 5, 5);
            h.succeed();
        });
    }

    // ---------------------------------------------------------------- Brutsack

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void brutsackBrut(final GameTestHelper h)
    {
        h.assertTrue(Brutsack.intervall(Stufe.UNRUHIG) == Brutsack.BRUT_TICKS && Brutsack.intervall(Stufe.ERWACHT) < Brutsack.intervall(Stufe.AUFGEWUEHLT)
                && Brutsack.intervall(Stufe.AUFGEWUEHLT) < Brutsack.BRUT_TICKS, "schneller mit der Unruhe");
        final BlockPos p = plattform(h, 68, Blocks.STONE, 5, 5, true);
        sobaldGeladen(h, p, 8, () -> {
            final ServerPlayer s = ueberlebender(h, p.west(3));
            final Brutsack b = starr(h, FremdeEntities.BRUTSACK.get(), p.east(2));
            final Brutling l = b.schluepfen(s);
            h.assertTrue(l != null && b.getUUID().equals(l.mutter()) && l.getTarget() == s, "Brutling schluepft und greift an");
            h.assertTrue(b.anzahlBrut() == 1, "eine Brut");
            h.assertFalse(l.wild(), "Brut zaehlt nicht fuer die Spawn-Grenzen");
            b.kill();
            h.assertTrue(l.isRemoved(), "Brut vergeht mit dem Sack");
            weg(h, s);
            abbauen(h, p, 5, 5);
            h.succeed();
        });
    }

    // ---------------------------------------------------------------- Lotverderber

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void lotverderberFalte(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 84, Blocks.STONE, 5, 6, true);
        sobaldGeladen(h, p, 8, () -> {
            final ServerPlayer s = ueberlebender(h, p);
            final Lotverderber l = starr(h, FremdeEntities.LOTVERDERBER.get(), p.above(3));
            l.falte();
            h.assertTrue(s.hasEffect(MobEffects.SLOW_FALLING) && s.hasEffect(MobEffects.LEVITATION), "Falte: langsamer Fall und Anheben");
            l.hurt(h.getLevel().damageSources().playerAttack(s), 1);
            h.assertTrue(l.umkehr() == Lotverderber.UMKEHR_TICKS, "Treffer kehrt die Falte um");
            l.falte();
            h.assertFalse(s.hasEffect(MobEffects.LEVITATION), "Umkehr: kein Anheben");
            h.assertTrue(s.getDeltaMovement().y <= -0.6 && s.fallDistance == 0, "Umkehr: nach unten, ohne Fallschaden");
            weg(h, s);
            abbauen(h, p, 5, 6);
            h.succeed();
        });
    }

    // ---------------------------------------------------------------- Zehrling

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void zehrlingZehrt(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 100, Blocks.STONE, 5, 5, true);
        sobaldGeladen(h, p, 8, () -> {
            final ServerPlayer s = ueberlebender(h, p);
            final Zehrling z = starr(h, FremdeEntities.ZEHRLING.get(), p.above(2).east(2));
            s.getFoodData().setSaturation(5f);
            z.setHealth(30);
            h.assertTrue(z.zehren() == 1, "zehrt am Spieler");
            h.assertTrue(s.hasEffect(MobEffects.HUNGER) && s.getFoodData().getSaturationLevel() == 4f, "Hunger und weniger Saettigung");
            h.assertTrue(z.getHealth() == 30 + Zehrling.HEILUNG, "heilt sich");
            z.hurt(h.getLevel().damageSources().playerAttack(s), 1);
            h.assertTrue(z.flucht() == Zehrling.FLUCHT_TICKS, "flieht nach Treffer");
            weg(h, s);
            abbauen(h, p, 5, 5);
            h.succeed();
        });
    }

    // ---------------------------------------------------------------- Verwendungen der Materialien

    @GameTest(template = TEMPLATE, batch = BATCH, timeoutTicks = 200)
    public static void ausruestungDerAberrationen(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 116, Blocks.STONE, 6, 4, true);
        sobaldGeladen(h, p, 9, () -> {
            final ServerPlayer s = ueberlebender(h, p.west(4));
            // Gliederkette: der zweite Gegner in der Linie, nicht der daneben
            final Stueckwerk ziel = starr(h, FremdeEntities.STUECKWERK.get(), p.west(2));
            final Stueckwerk dahinter = starr(h, FremdeEntities.STUECKWERK.get(), p);
            starr(h, FremdeEntities.STUECKWERK.get(), p.west(2).south(3));
            h.assertTrue(Gliederkette.zweiter(ziel, s).orElse(null) == dahinter, "trifft den dahinter");
            // Genuegsamkeit: der Zuwachs an Erschoepfung halbiert sich
            s.getFoodData().setExhaustion(0f);
            Genuegsamkeit.daempfe(s);
            s.getFoodData().addExhaustion(2f);
            Genuegsamkeit.daempfe(s);
            h.assertTrue(Math.abs(s.getFoodData().getExhaustionLevel() - 1f) < 1e-4, "halber Hunger");
            // Lotstiefel: kein Fallschaden bis 10 Bloecke (Grundwert 3 + 7), Gliederkette: Reichweite +1
            h.assertTrue(gibt(Ausruestung.LOTSTIEFEL.get(), Attributes.SAFE_FALL_DISTANCE, 7), "Lotstiefel: sicher bis 10 Bloecke");
            h.assertTrue(gibt(Ausruestung.GLIEDERKETTE.get(), Attributes.ENTITY_INTERACTION_RANGE, Gliederkette.REICHWEITE), "Gliederkette: Reichweite");
            weg(h, s);
            abbauen(h, p, 6, 4);
            h.succeed();
        });
    }
}
