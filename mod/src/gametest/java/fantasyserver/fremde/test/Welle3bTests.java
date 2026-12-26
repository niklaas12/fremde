package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.Flimmergeist;
import fantasyserver.fremde.entity.Fluesterer;
import fantasyserver.fremde.entity.FremdWesen;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Moorgaenger;
import fantasyserver.fremde.entity.Schneegeist;
import fantasyserver.fremde.entity.Tiefenschleicher;
import fantasyserver.fremde.entity.Weidenmutter;
import fantasyserver.fremde.inhalt.Fluesterstaub;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.inhalt.Weidenherz;
import fantasyserver.fremde.spawn.Spawner;
import fantasyserver.fremde.unruhe.Stufe;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.wesen.WesenRegister;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/**
 * Welle 3b (Tiefe Fremde, Geister und Untergrund): Fluesterer, Schneegeist, Flimmergeist, Tiefenschleicher und Weidenmutter
 * (docs/fremde/02-wesen.md und 05-systematik.md).
 */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class Welle3bTests
{
    private static final String TEMPLATE = "leer";

    /**
     * Plattform in eigener Hoehe je Test (150 bis 182): Die Nachbartests im Raster liegen nur wenige Bloecke entfernt
     * und trennen sich ueber die Hoehe (bis 132 belegt).
     */
    private static BlockPos plattform(final GameTestHelper h, final int hoehe, final Block boden, final int r)
    {
        final BlockPos p = h.absolutePos(new BlockPos(1, 0, 1)).above(hoehe);
        TestChunks.laden(h, p, r + 4);
        for (int dx = -r; dx <= r; dx++)
        {
            for (int dz = -r; dz <= r; dz++)
            {
                h.getLevel().setBlock(p.offset(dx, -1, dz), boden.defaultBlockState(), 3);
                for (int dy = 0; dy < 5; dy++)
                {
                    h.getLevel().setBlock(p.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
        return p;
    }

    private static void abbauen(final GameTestHelper h, final BlockPos p, final int r)
    {
        for (int dx = -r; dx <= r; dx++)
        {
            for (int dz = -r; dz <= r; dz++)
            {
                for (int dy = -1; dy <= 4; dy++)
                {
                    h.getLevel().setBlock(p.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
        h.getLevel().getEntitiesOfClass(Entity.class, AABB.encapsulatingFullBlocks(p.offset(-r - 2, -2, -r - 2), p.offset(r + 2, 6, r + 2)),
                e -> e instanceof FremdWesen || e instanceof ItemEntity || e.getType() == EntityType.PIG || e.getType() == EntityType.RABBIT
                        || e.getType() == EntityType.ARMADILLO).forEach(Entity::discard);
    }

    private static <T extends Entity> T setze(final GameTestHelper h, final EntityType<T> typ, final BlockPos p)
    {
        final T e = typ.create(h.getLevel());
        e.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 0f, 0f);
        if (e instanceof Mob mob)
        {
            mob.setPersistenceRequired();
        }
        h.getLevel().addFreshEntity(e);
        return e;
    }

    private static Holder<Biome> biom(final GameTestHelper h, final ResourceKey<Biome> key)
    {
        return h.getLevel().registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(key);
    }

    private static double gewicht(final GameTestHelper h, final WesenDefinition d, final String saison, final ResourceKey<Biome> biom,
                                  final Spawner.Lage lage, final int licht, final boolean tag, final boolean niederschlag)
    {
        return Spawner.gewicht(d, d.heimatring(), 1.0, new Spawner.Umstaende(3, Stufe.STILL, 0, saison, biom(h, biom), lage, licht, tag, niederschlag),
                0, 0.3, 0.03);
    }

    /** Stellt den Spieler an den Ort und dreht Koerper und Kopf in die Blickrichtung. */
    private static void blick(final ServerPlayer s, final BlockPos p, final float gier)
    {
        s.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, gier, 0f);
        s.setYHeadRot(gier);
        s.yHeadRotO = gier;
    }

    private static void haendeLeeren(final ServerPlayer s)
    {
        s.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        s.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        s.setShiftKeyDown(false);
    }

    @GameTest(template = TEMPLATE)
    public static void datenUndRegeln(final GameTestHelper h)
    {
        for (final String n : List.of("fluesterer", "schneegeist", "flimmergeist", "tiefenschleicher", "weidenmutter"))
        {
            final var def = WesenRegister.get(Fremde.id(n));
            h.assertTrue(def != null && def.heimatring() == 3, n + " fehlt oder nicht in Ring 3");
            h.assertTrue(def.pruefe().isEmpty(), n + ": " + def.pruefe());
            final LootTable t = h.getLevel().getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Fremde.id("entities/" + n)));
            h.assertTrue(t != LootTable.EMPTY, "Loot-Tabelle fehlt: " + n);
        }
        h.assertTrue(WesenRegister.get(Fremde.id("fluesterer")).daten().familie().equals(Fremde.id("schemen")), "Fluesterer bei den Schemen");
        h.assertTrue(WesenRegister.get(Fremde.id("schneegeist")).daten().familie().equals(Fremde.id("lichtgeister")), "Schneegeist bei den Lichtgeistern");
        h.assertTrue(WesenRegister.get(Fremde.id("weidenmutter")).daten().familie().equals(Fremde.id("wandelgewaechse")), "Weidenmutter bei den Wandelgewaechsen");
        h.assertTrue(WesenRegister.get(Fremde.id("tiefenschleicher")).daten().familie().equals(Fremde.id("tiefenwesen")), "Tiefenschleicher bei den Tiefenwesen");
        h.assertTrue(FremdeSounds.SOUNDS.getEntries().size() >= 139, "Sounds registriert: " + FremdeSounds.SOUNDS.getEntries().size());

        // Schneegeist: bei Schneefall doppelt so haeufig
        final WesenDefinition geist = WesenRegister.get(Fremde.id("schneegeist"));
        final double klar = gewicht(h, geist, "winter", Biomes.SNOWY_PLAINS, Spawner.Lage.OBERFLAECHE, 4, true, false);
        final double schnee = gewicht(h, geist, "winter", Biomes.SNOWY_PLAINS, Spawner.Lage.OBERFLAECHE, 4, true, true);
        h.assertTrue(klar > 0 && Math.abs(schnee - 2 * klar) < 1.0E-9, "Neuschnee verdoppelt: " + klar + " / " + schnee);
        // andere Wesen bleiben bei Regen gleich
        final WesenDefinition schleicher = WesenRegister.get(Fremde.id("tiefenschleicher"));
        h.assertTrue(gewicht(h, schleicher, "sommer", Biomes.PLAINS, Spawner.Lage.UNTERGRUND, 0, true, true)
                == gewicht(h, schleicher, "sommer", Biomes.PLAINS, Spawner.Lage.UNTERGRUND, 0, true, false), "ohne Feld kein Wettereinfluss");
        h.assertTrue(gewicht(h, schleicher, "sommer", Biomes.PLAINS, Spawner.Lage.OBERFLAECHE, 0, false, false) == 0, "Tiefenschleicher nur im Untergrund");
        // Fluesterer nur nachts, Flimmergeist nur tags
        final WesenDefinition fl = WesenRegister.get(Fremde.id("fluesterer"));
        h.assertTrue(gewicht(h, fl, "sommer", Biomes.PLAINS, Spawner.Lage.OBERFLAECHE, 0, false, false) > 0, "Fluesterer nachts");
        h.assertTrue(gewicht(h, fl, "sommer", Biomes.PLAINS, Spawner.Lage.OBERFLAECHE, 0, true, false) == 0, "Fluesterer nicht am Tag");
        final WesenDefinition flimmer = WesenRegister.get(Fremde.id("flimmergeist"));
        h.assertTrue(gewicht(h, flimmer, "sommer", Biomes.DESERT, Spawner.Lage.OBERFLAECHE, 15, true, false) > 0, "Flimmergeist tags in der Wueste");
        // Weidenmutter nur in Sommer und Herbst
        final WesenDefinition mutter = WesenRegister.get(Fremde.id("weidenmutter"));
        h.assertTrue(gewicht(h, mutter, "herbst", Biomes.SWAMP, Spawner.Lage.OBERFLAECHE, 4, false, false) > 0, "Weidenmutter im Herbst");
        h.assertTrue(gewicht(h, mutter, "winter", Biomes.SWAMP, Spawner.Lage.OBERFLAECHE, 4, false, false) == 0, "nicht im Winter");
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void fluestererScheutDenBlick(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 150, Blocks.STONE, 6);
        final Fluesterer f = setze(h, FremdeEntities.FLUESTERER.get(), p.south(5));
        final ServerPlayer s = FakePlayerFactory.getMinecraft(h.getLevel());
        haendeLeeren(s);
        // Blick nach Sueden (+z), genau auf ihn
        blick(s, p, 0f);
        h.assertTrue(Fluesterer.angesehen(s, f, 1f), "direkt angesehen");
        h.assertTrue(Fluesterer.sichtbarFuer(s, f, 1f), "dann sichtbar");
        blick(s, p, 180f);
        h.assertFalse(Fluesterer.angesehen(s, f, 1f), "abgewandt");
        h.assertFalse(Fluesterer.sichtbarFuer(s, f, 1f), "dann unsichtbar");
        blick(s, p, 40f);
        h.assertFalse(Fluesterer.angesehen(s, f, 1f), "aus dem Augenwinkel zaehlt nicht");
        // Fluesterstaub laesst ihn leuchten, dann ist er immer zu sehen
        h.assertTrue(Fluesterstaub.streuen(h.getLevel(), s) >= 1, "Fluesterstaub trifft ihn (entfernt: " + f.isRemoved() + ")");
        h.assertTrue(f.hasEffect(MobEffects.GLOWING), "er leuchtet");
        h.assertTrue(Fluesterer.sichtbarFuer(s, f, 1f), "leuchtend auch abgewandt sichtbar");
        // Fluestern: Schaden und Uebelkeit
        final var schwein = setze(h, EntityType.PIG, p.south(4));
        final float vorher = schwein.getHealth();
        h.assertTrue(f.fluestern(schwein), "Fluestern trifft");
        h.assertTrue(schwein.hasEffect(MobEffects.CONFUSION) && schwein.getHealth() < vorher, "Uebelkeit und Schaden");
        abbauen(h, p, 6);
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void schneegeistFriertEin(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 158, Blocks.SNOW_BLOCK, 4);
        final Schneegeist g = setze(h, FremdeEntities.SCHNEEGEIST.get(), p.above(1));
        final var schwein = setze(h, EntityType.PIG, p.east(2));
        for (int i = 0; i < 40; i++)
        {
            g.einfrieren(h.getLevel(), schwein);
        }
        h.assertTrue(schwein.isFullyFrozen(), "Stoerenfried friert ein: " + schwein.getTicksFrozen());
        final var lederschwein = setze(h, EntityType.PIG, p.west(2));
        lederschwein.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.LEATHER_BOOTS));
        h.assertFalse(g.einfrieren(h.getLevel(), lederschwein), "Leder schuetzt");
        h.assertTrue(lederschwein.getTicksFrozen() == 0, "kein Frost mit Leder");
        h.assertFalse(g.canFreeze(), "selbst frostfest");
        g.hurt(h.getLevel().damageSources().onFire(), 2f);
        h.assertTrue(Math.abs(g.getHealth() - 12f) < 0.01f, "Feuer schadet doppelt: " + g.getHealth());
        final ServerPlayer s = FakePlayerFactory.getMinecraft(h.getLevel());
        g.setTarget(null);
        g.push(s);
        h.assertTrue(g.getTarget() == s && g.zorn() > 0, "Anrempeln stoert ihn");
        g.setTarget(null);
        abbauen(h, p, 4);
        h.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public static void flimmergeistSpiegeltSich(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 166, Blocks.SAND, 6);
        TestHilfe.sobaldGeladen(h, p, 12, () -> {
            final Flimmergeist f = setze(h, FremdeEntities.FLIMMERGEIST.get(), p.above(1));
            final var schwein = setze(h, EntityType.PIG, p.east(3));
            h.assertTrue(f.spiegeln(h.getLevel(), schwein) == Flimmergeist.SPIEGEL_ANZAHL, "zwei Trugbilder");
            final List<Flimmergeist> bilder = h.getLevel().getEntitiesOfClass(Flimmergeist.class, new AABB(p).inflate(12, 4, 12), Flimmergeist::trugbild);
            h.assertTrue(bilder.size() == Flimmergeist.SPIEGEL_ANZAHL, "Trugbilder in der Welt: " + bilder.size());
            final Flimmergeist bild = bilder.get(0);
            h.assertTrue(!bild.wild() && !bild.shouldBeSaved(), "Trugbild zaehlt nicht und wird nicht gespeichert");
            h.assertTrue(bild.getTarget() == schwein, "Trugbild geht den Angreifer an");
            h.assertFalse(bild.hurt(h.getLevel().damageSources().generic(), 1f), "Trugbild nimmt keinen Schaden");
            h.assertTrue(bild.isRemoved(), "Trugbild zerplatzt beim Treffer");
            // harmlose Trugbilder
            final Mob harmlos = f.harmlosesTrugbild(h.getLevel());
            h.assertTrue(harmlos != null && Flimmergeist.istTrugbild(harmlos), "Kaninchen oder Guerteltier erscheint");
            h.assertFalse(harmlos.hurt(h.getLevel().damageSources().generic(), 1f), "harmloses Trugbild nimmt keinen Schaden");
            h.assertTrue(harmlos.isRemoved(), "und zerplatzt");
            final Mob zweites = f.harmlosesTrugbild(h.getLevel());
            h.assertTrue(zweites != null, "zweites Trugbild");
            f.discard();
            h.assertTrue(zweites.isRemoved(), "mit dem Geist vergehen seine Trugbilder");
            abbauen(h, p, 6);
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE)
    public static void tiefenschleicherJagtLicht(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 174, Blocks.STONE, 6);
        final Tiefenschleicher t = setze(h, FremdeEntities.TIEFENSCHLEICHER.get(), p);
        final ServerPlayer s = FakePlayerFactory.getMinecraft(h.getLevel());
        haendeLeeren(s);
        s.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 10.5, 0f, 0f);
        h.assertFalse(t.wahrnehmbar(s), "ohne Licht nicht wahrnehmbar");
        s.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.TORCH));
        h.assertTrue(t.wahrnehmbar(s), "Fackel in der Hand lockt");
        s.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(FremdeItems.LEUCHTDRUESE.get()));
        h.assertFalse(t.wahrnehmbar(s), "Leuchtdruese lockt nicht");
        s.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.LAVA_BUCKET));
        h.assertTrue(t.wahrnehmbar(s), "Lavaeimer in der Nebenhand lockt (Tag)");
        h.assertTrue(Tiefenschleicher.lockt(new ItemStack(FremdeItems.GLUTGLAS_ITEM.get())), "Glutglas lockt");
        h.assertFalse(Tiefenschleicher.lockt(new ItemStack(Items.STONE)), "Stein lockt nicht");
        haendeLeeren(s);
        s.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 3.5, 0f, 0f);
        h.assertTrue(t.wahrnehmbar(s), "nah und laut: gehoert");
        s.setShiftKeyDown(true);
        h.assertFalse(t.wahrnehmbar(s), "schleichend nicht gehoert");
        haendeLeeren(s);
        abbauen(h, p, 6);
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void weidenmutterPflegtIhrGefolge(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 182, Blocks.MUD, 6);
        final Weidenmutter w = setze(h, FremdeEntities.WEIDENMUTTER.get(), p);
        final Moorgaenger m = setze(h, FremdeEntities.MOORGAENGER.get(), p.east(3));
        final var schwein = setze(h, EntityType.PIG, p.west(3));
        m.setHealth(20f);
        schwein.setHealth(5f);
        h.assertTrue(w.pflegen(h.getLevel()) >= 1, "pflegt Wesen der Fremde");
        h.assertTrue(Math.abs(m.getHealth() - 22f) < 0.01f && m.hasEffect(MobEffects.DAMAGE_RESISTANCE), "heilt und schuetzt");
        h.assertTrue(schwein.getHealth() == 5f, "Schwein nicht geheilt");
        final int gefolge = w.gefolgeRufen(h.getLevel());
        h.assertTrue(gefolge == Weidenmutter.GEFOLGE, "Gefolge aus Moorgaengern: " + gefolge);
        w.setTarget(schwein);
        h.assertTrue(m.getTarget() == schwein, "Gefolge hilft");
        h.assertTrue(w.doHurtTarget(schwein) && schwein.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "Ranken halten fest");
        w.setTarget(null);
        w.hurt(h.getLevel().damageSources().onFire(), 4f);
        h.assertTrue(Math.abs(w.getHealth() - 54f) < 0.01f, "Feuer schadet anderthalbfach: " + w.getHealth());
        // Weidenherz in der Nebenhand
        final ServerPlayer s = FakePlayerFactory.getMinecraft(h.getLevel());
        haendeLeeren(s);
        h.assertFalse(Weidenherz.traegt(s), "ohne Herz");
        s.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(FremdeItems.WEIDENHERZ.get()));
        h.assertTrue(Weidenherz.traegt(s), "Herz in der Nebenhand");
        s.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
        h.assertTrue(Weidenherz.wirkt(s) == h.getLevel().getBiome(s.blockPosition()).is(Weidenherz.NATUR), "wirkt nur in Naturbiomen");
        haendeLeeren(s);
        abbauen(h, p, 6);
        h.succeed();
    }
}
