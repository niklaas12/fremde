package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.FremdWesen;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Irrlicht;
import fantasyserver.fremde.entity.Knochensammler;
import fantasyserver.fremde.spawn.Spawner;
import fantasyserver.fremde.unruhe.Stufe;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.wesen.WesenRegister;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/**
 * M6: Spawner und die Wesen aus Welle 1 (docs/fremde/01-grundlagen.md, Abschnitt 10). Laeuft mit: gradlew runGameTestServer
 */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class SpawnerTests
{
    private static final String TEMPLATE = "leer";

    private static WesenDefinition def(final String name)
    {
        final WesenDefinition d = WesenRegister.get(Fremde.id(name));
        if (d == null) throw new IllegalStateException("Wesen fehlt: " + name);
        return d;
    }

    private static Holder<Biome> biom(final GameTestHelper helper, final ResourceKey<Biome> key)
    {
        return helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(key);
    }

    private static double g(final WesenDefinition d, final Spawner.Umstaende u)
    {
        return Spawner.gewicht(d, d.heimatring(), 1.0, u, 0, 0.3, 0.03);
    }

    private static Spawner.Umstaende u(final GameTestHelper h, final int ring, final Stufe stufe, final double zivil, final String saison,
                                       final ResourceKey<Biome> biom, final Spawner.Lage lage, final int licht, final boolean tag)
    {
        return new Spawner.Umstaende(ring, stufe, zivil, saison, biom(h, biom), lage, licht, tag);
    }

    @GameTest(template = TEMPLATE)
    public static void wesenSindRegistriert(final GameTestHelper helper)
    {
        for (final WesenDefinition d : WesenRegister.alle())
        {
            final EntityType<?> typ = BuiltInRegistries.ENTITY_TYPE.getOptional(d.entity()).orElse(null);
            helper.assertTrue(typ != null, "Kein Entity-Typ fuer " + d.id());
            helper.assertTrue(typ.getCategory() == MobCategory.MISC, d.id() + " muss MISC sein (Vanilla-Caps unberuehrt)");
            final Entity e = typ.create(helper.getLevel());
            helper.assertTrue(e instanceof Mob && e instanceof FremdWesen, d.id() + " ist kein Wesen der Fremde");
            e.discard();
        }
        helper.succeed();
    }

    /**
     * Eigener Batch: Die Wesen (auch Fuersten) greifen sonst Nachbartests an, und deren Wesen verfaelschen die Zaehlung. Das Raster waechst
     * mit jeder neuen Art um 3 Bloecke je 5 Arten nach Sueden und muss ganz geladen sein: In einem Chunk, der noch nicht bereit ist, findet
     * die Zaehlung nichts.
     */
    @GameTest(template = TEMPLATE, batch = "alle_wesen", timeoutTicks = 200)
    public static void alleWesenSpawnen(final GameTestHelper helper)
    {
        TestHilfe.sobaldGeladen(helper, helper.absolutePos(new BlockPos(6, 8, tiefe() / 2)), tiefe() / 2 + 8, () -> spawneAlle(helper));
    }

    /** Laenge des Rasters: 5 Arten je Reihe, 3 Bloecke Abstand. */
    private static int tiefe()
    {
        return (WesenRegister.alle().size() + 4) / 5 * 3;
    }

    private static void raeumeRaster(final GameTestHelper helper)
    {
        helper.getLevel().getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(helper.absolutePos(BlockPos.ZERO)).expandTowards(12, 0, tiefe()).inflate(40),
                e -> e instanceof FremdWesen).forEach(Entity::discard);
    }

    private static void spawneAlle(final GameTestHelper helper)
    {
        int x = 0;
        final java.util.List<String> nichtGezaehlt = new java.util.ArrayList<>();
        final java.util.List<Mob> gespawnt = new java.util.ArrayList<>();
        // Der Wanderer ist fest wie ein Block und versperrt den Platz neben sich: er kommt zuletzt
        final java.util.List<WesenDefinition> liste = new java.util.ArrayList<>(WesenRegister.alle());
        liste.sort(java.util.Comparator.comparing(d -> d.id().getPath().equals("wanderer")));
        for (final WesenDefinition d : liste)
        {
            // kompaktes Raster (5 je Reihe): Eine lange Reihe ragt je nach Lage des Tests in nicht geladene Chunks
            final BlockPos p = helper.absolutePos(new BlockPos((x / 2) % 5 * 3, 8, (x / 2) / 5 * 3));
            final Mob mob = Spawner.spawne(helper.getLevel(), BuiltInRegistries.ENTITY_TYPE.get(d.entity()), p, MobSpawnType.COMMAND);
            helper.assertTrue(mob != null && mob.isAlive(), d.id() + " nicht gespawnt");
            helper.assertTrue(mob.getHealth() > 0, d.id() + " ohne Leben (Attribute fehlen?)");
            gespawnt.add(mob);
            if (!(mob instanceof FremdWesen w && w.wild()))
            {
                nichtGezaehlt.add(d.id().getPath());
            }
            x += 2;
        }
        final int nahe = Spawner.anzahlNahe(helper.getLevel(), helper.absolutePos(BlockPos.ZERO));
        // Himmelsjaeger zaehlen nicht fuer die Caps (eigene Obergrenze im Flugbann)
        final long erwartet = WesenRegister.alle().stream().filter(d -> !fantasyserver.fremde.flug.Flugbann.himmelsjaeger(d) && !fantasyserver.fremde.spawn.Wolkenmeer.wolkenwesen(d)
                && !d.daten().orte().contains(fantasyserver.fremde.kryptid.Vorzeichen.ORT)).count();
        if (nahe < erwartet)
        {
            // Wesen in einem nicht bereiten Chunk kennt die Welt noch nicht (getEntity findet sie nicht)
            final java.util.List<String> unsichtbar = gespawnt.stream().filter(m -> helper.getLevel().getEntity(m.getId()) == null)
                    .map(m -> BuiltInRegistries.ENTITY_TYPE.getKey(m.getType()).getPath()).toList();
            gespawnt.forEach(Entity::discard);
            helper.fail("Cap-Zaehlung findet die Wesen nicht: " + nahe + " von " + erwartet + ", nicht wild: " + nichtGezaehlt + ", Chunk nicht bereit: " + unsichtbar);
        }
        helper.runAfterDelay(5, () -> {
            raeumeRaster(helper);
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE)
    public static void tageszeitUndLicht(final GameTestHelper h)
    {
        final WesenDefinition bock = def("moosbock");
        h.assertTrue(g(bock, u(h, 1, Stufe.STILL, 0, "sommer", Biomes.FOREST, Spawner.Lage.OBERFLAECHE, 15, true)) > 0, "Moosbock am Tag im Wald");
        h.assertTrue(g(bock, u(h, 1, Stufe.STILL, 0, "sommer", Biomes.FOREST, Spawner.Lage.OBERFLAECHE, 4, false)) == 0, "Moosbock nicht nachts");
        h.assertTrue(g(bock, u(h, 1, Stufe.STILL, 0, "sommer", Biomes.DESERT, Spawner.Lage.OBERFLAECHE, 15, true)) == 0, "Moosbock nicht in der Wueste");

        final WesenDefinition dorn = def("dornling");
        h.assertTrue(g(dorn, u(h, 1, Stufe.STILL, 0, "sommer", Biomes.FOREST, Spawner.Lage.OBERFLAECHE, 15, true)) == 0, "Dornling nicht bei Licht");
        h.assertTrue(g(dorn, u(h, 1, Stufe.STILL, 0, "sommer", Biomes.FOREST, Spawner.Lage.OBERFLAECHE, 4, false)) > 0, "Dornling im Dunkeln");
        h.assertTrue(g(dorn, u(h, 1, Stufe.AUFGEWUEHLT, 0, "sommer", Biomes.FOREST, Spawner.Lage.OBERFLAECHE, 15, true)) > 0, "Aufgewuehlt: auch bei Licht");
        h.assertTrue(g(dorn, u(h, 1, Stufe.AUFGEWUEHLT, 0.6, "sommer", Biomes.FOREST, Spawner.Lage.OBERFLAECHE, 15, true)) == 0, "nie bei hoher Zivilisation");
        h.assertTrue(g(dorn, u(h, 1, Stufe.STILL, 0, "winter", Biomes.FOREST, Spawner.Lage.OBERFLAECHE, 4, false)) == 0, "Dornling nicht im Winter");
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void sonderorte(final GameTestHelper h)
    {
        final WesenDefinition pilz = def("pilzling");
        h.assertTrue(g(pilz, u(h, 1, Stufe.STILL, 0, "herbst", Biomes.PLAINS, Spawner.Lage.UNTERGRUND, 0, true)) > 0, "Pilzling unter Tage");
        h.assertTrue(g(pilz, u(h, 1, Stufe.STILL, 0, "herbst", Biomes.PLAINS, Spawner.Lage.OBERFLAECHE, 4, false)) == 0, "Pilzling nicht auf der Ebene");
        h.assertTrue(g(pilz, u(h, 1, Stufe.STILL, 0, "herbst", Biomes.DARK_FOREST, Spawner.Lage.OBERFLAECHE, 4, false)) > 0, "Pilzling im Dunkelwald");
        h.assertTrue(g(def("moosbock"), u(h, 1, Stufe.STILL, 0, "sommer", Biomes.FOREST, Spawner.Lage.UNTERGRUND, 0, true)) == 0, "Moosbock nicht unter Tage");
        h.assertTrue(g(def("moosbock"), u(h, 1, Stufe.STILL, 0, "sommer", Biomes.FOREST, Spawner.Lage.WASSER, 15, true)) == 0, "Moosbock nicht im Wasser");
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void ringUndHaeufigkeit(final GameTestHelper h)
    {
        final WesenDefinition bock = def("moosbock");
        final double heimat = g(bock, u(h, 1, Stufe.STILL, 0, "sommer", Biomes.FOREST, Spawner.Lage.OBERFLAECHE, 15, true));
        final double aussen = g(bock, u(h, 3, Stufe.STILL, 0, "sommer", Biomes.FOREST, Spawner.Lage.OBERFLAECHE, 15, true));
        final double spawn = g(bock, u(h, 0, Stufe.STILL, 0, "sommer", Biomes.FOREST, Spawner.Lage.OBERFLAECHE, 15, true));
        h.assertTrue(Math.abs(heimat - 10) < 1e-9, "Heimat: Gewicht 10, ist " + heimat);
        h.assertTrue(Math.abs(aussen - 10 * 0.49) < 1e-9, "Ring 3: 49 %, ist " + aussen);
        h.assertTrue(spawn == 0, "Ring 0 frei, solange der Moosbock nicht gewandert ist, ist " + spawn);
        h.succeed();
    }

    /** Am ersten Tag kommt im Heimatland nichts, egal in welcher Jahreszeit, welchem Biom, an welchem Ort und bei welcher Unruhe. */
    @GameTest(template = TEMPLATE)
    public static void heimatlandAmAnfangLeer(final GameTestHelper h)
    {
        final List<Holder.Reference<Biome>> biome = h.getLevel().registryAccess().registryOrThrow(Registries.BIOME).holders().toList();
        for (final WesenDefinition d : WesenRegister.alle())
        {
            if (d.heimatring() == 0)
            {
                continue;
            }
            for (final String saison : WesenDefinition.SAISONS)
            {
                for (final Holder<Biome> b : biome)
                {
                    h.assertTrue(fantasyserver.fremde.wesen.Vorkommen.berechne(d, d.heimatring(), 1, saison, null, b, 0, 0, 0.3, 0.03).anteil() == 0,
                            d.id() + " im Heimatland am ersten Tag: " + saison + ", " + b.unwrapKey().map(k -> k.location().toString()).orElse("?"));
                }
            }
        }
        h.succeed();
    }

    /** Im Heimatland zaehlt die Haeufigkeit absolut, und sein Schutz gilt am Spawnort. */
    @GameTest(template = TEMPLATE)
    public static void heimatlandHaeufigkeitUndGrenze(final GameTestHelper h)
    {
        h.assertTrue(Spawner.findetStatt(0, 0.1, 0.05) && !Spawner.findetStatt(0, 0.1, 0.5), "Heimatland: 10 % heisst 10 %");
        h.assertTrue(!Spawner.findetStatt(0, 0, 0), "Heimatland: nichts heisst nichts");
        h.assertTrue(Spawner.findetStatt(1, 0.1, 0.5), "ausserhalb zaehlt nur das Verhaeltnis");
        h.assertTrue(Spawner.ringAmOrt(1, 0) == 0, "Spieler knapp ausserhalb: Spawnort im Heimatland bleibt frei");
        h.assertTrue(Spawner.ringAmOrt(0, 1) == 0 && Spawner.ringAmOrt(2, 1) == 2, "sonst gilt der Ring am Spieler");
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void gruppenUndAuswahl(final GameTestHelper h)
    {
        final RandomSource r = RandomSource.create(1);
        for (int i = 0; i < 50; i++)
        {
            final int still = Spawner.gruppe(def("dornling"), Stufe.STILL, r);
            final int wild = Spawner.gruppe(def("dornling"), Stufe.AUFGEWUEHLT, r);
            h.assertTrue(still >= 3 && still <= 5, "Dornlinge still 3-5: " + still);
            h.assertTrue(wild >= 5 && wild <= 7, "Dornlinge aufgewuehlt 5-7: " + wild);
            h.assertTrue(Spawner.gruppe(def("knochensammler"), Stufe.ERWACHT, r) == 1, "Einzelgaenger bleibt allein");
        }
        h.assertTrue("b".equals(Spawner.waehle(List.of("a", "b"), List.of(0.0, 1.0), r)), "Gewicht 0 nie gewaehlt");
        h.assertTrue(Spawner.waehle(List.of("a"), List.of(0.0), r) == null, "nichts waehlbar");
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void irrlichtUnverwundbar(final GameTestHelper h)
    {
        final Irrlicht licht = FremdeEntities.IRRLICHT.get().create(h.getLevel());
        licht.moveTo(h.absolutePos(new BlockPos(1, 4, 1)).getCenter());
        h.getLevel().addFreshEntity(licht);
        licht.hurt(h.getLevel().damageSources().generic(), 100);
        h.assertTrue(licht.isAlive(), "Irrlicht darf nicht sterben");
        licht.setzeVariante(Irrlicht.ROT);
        final CompoundTag tag = new CompoundTag();
        licht.saveWithoutId(tag);
        final Irrlicht kopie = FremdeEntities.IRRLICHT.get().create(h.getLevel());
        kopie.load(tag);
        h.assertTrue(kopie.farbe() == Irrlicht.ROT, "Variante nicht gespeichert");
        licht.verloeschen(h.getLevel(), null);
        h.assertTrue(licht.isRemoved(), "Verloeschen entfernt das Irrlicht");
        kopie.discard();
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void knochensammlerSammelt(final GameTestHelper h)
    {
        final Knochensammler k = FremdeEntities.KNOCHENSAMMLER.get().create(h.getLevel());
        k.moveTo(h.absolutePos(new BlockPos(1, 2, 1)).getCenter());
        h.getLevel().addFreshEntity(k);
        h.assertFalse(k.requiresCustomPersistence(), "leer darf er despawnen");
        final ItemEntity item = new ItemEntity(h.getLevel(), k.getX(), k.getY(), k.getZ(), new ItemStack(Items.BONE, 5));
        h.getLevel().addFreshEntity(item);
        h.assertTrue(k.nimm(item), "Knochen nicht aufgenommen");
        h.assertTrue(item.isRemoved() && k.beute().size() == 1 && k.beute().get(0).getCount() == 5, "Beute falsch");
        h.assertTrue(k.requiresCustomPersistence(), "mit Beute darf er nicht despawnen");
        final CompoundTag tag = new CompoundTag();
        k.saveWithoutId(tag);
        final Knochensammler kopie = FremdeEntities.KNOCHENSAMMLER.get().create(h.getLevel());
        kopie.load(tag);
        h.assertTrue(kopie.beute().size() == 1 && kopie.beute().get(0).is(Items.BONE), "Beute nicht gespeichert");
        k.discard();
        kopie.discard();
        h.succeed();
    }
}
