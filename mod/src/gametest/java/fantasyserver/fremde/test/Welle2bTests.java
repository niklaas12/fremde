package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.BovistpulverGeschoss;
import fantasyserver.fremde.entity.Bovistling;
import fantasyserver.fremde.entity.Erzschnecke;
import fantasyserver.fremde.entity.FremdWesen;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Glutfalter;
import fantasyserver.fremde.entity.Grabwuehler;
import fantasyserver.fremde.entity.Sandlaeufer;
import fantasyserver.fremde.entity.Staublaeufer;
import fantasyserver.fremde.entity.Steinschild;
import fantasyserver.fremde.inhalt.FremdeEffekte;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.inhalt.GlutfeuerBlock;
import fantasyserver.fremde.spawn.Spawner;
import fantasyserver.fremde.wesen.WesenRegister;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static fantasyserver.fremde.test.TestHilfe.kreativer;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;

/**
 * Welle 2b (Wildnis, Trockenland und Untergrund): Glutfalter, Sandlaeufer, Steinschild, Grabwuehler, Staublaeufer,
 * Erzschnecke und Bovistling (docs/fremde/02-wesen.md und 05-systematik.md).
 */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class Welle2bTests
{
    private static final String TEMPLATE = "leer";

    /** Plattform hoch ueber dem Testfeld, damit Bloecke und Wesen die anderen Tests nicht stoeren. */
    private static BlockPos plattform(final GameTestHelper h, final int x, final int z, final net.minecraft.world.level.block.Block boden, final int r)
    {
        final BlockPos p = h.absolutePos(new BlockPos(x, 0, z)).above(90);
        TestChunks.laden(h, p, r + 4);
        for (int dx = -r; dx <= r; dx++)
        {
            for (int dz = -r; dz <= r; dz++)
            {
                h.getLevel().setBlock(p.offset(dx, -1, dz), boden.defaultBlockState(), 3);
                for (int dy = 0; dy < 4; dy++)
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
                for (int dy = -1; dy < 4; dy++)
                {
                    h.getLevel().setBlock(p.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
        h.getLevel().getEntitiesOfClass(Entity.class, new AABB(p).inflate(r + 8),
                e -> e instanceof FremdWesen || e instanceof ItemEntity || e.getType() == EntityType.PIG).forEach(Entity::discard);
    }

    private static <T extends Entity> T setze(final GameTestHelper h, final EntityType<T> typ, final BlockPos p)
    {
        final T e = typ.create(h.getLevel());
        e.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 0f, 0f);
        // Wilde Wesen despawnen sofort, wenn irgendwo ein Spieler weiter als 128 Bloecke weg ist (Mock-Spieler anderer Tests)
        if (e instanceof net.minecraft.world.entity.Mob mob)
        {
            mob.setPersistenceRequired();
        }
        h.getLevel().addFreshEntity(e);
        return e;
    }

    @GameTest(template = TEMPLATE)
    public static void datenVollstaendig(final GameTestHelper h)
    {
        for (final String n : List.of("glutfalter", "sandlaeufer", "steinschild", "grabwuehler", "staublaeufer", "erzschnecke", "bovistling"))
        {
            final var def = WesenRegister.get(Fremde.id(n));
            h.assertTrue(def != null && def.heimatring() == 2, n + " fehlt oder nicht in Ring 2");
            final LootTable t = h.getLevel().getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Fremde.id("entities/" + n)));
            h.assertTrue(t != LootTable.EMPTY, "Loot-Tabelle fehlt: " + n);
        }
        h.assertTrue(FremdeSounds.SOUNDS.getEntries().size() >= 82, "Sounds registriert: " + FremdeSounds.SOUNDS.getEntries().size());
        h.assertTrue(h.getLevel().getRecipeManager().byKey(Fremde.id("spiegelei")).isPresent(), "Rezept Spiegelei");
        h.assertTrue(h.getLevel().potionBrewing().hasMix(PotionContents.createItemStack(Items.POTION, Potions.AWKWARD),
                new ItemStack(FremdeItems.GLUTSTAUB.get())), "Glutstaub braut Feuerresistenz");
        h.succeed();
    }

    // eigener Batch: Bauten gleichzeitiger Tests zaehlen in der Region als Zivilisation, dann setzt er kein Feuer
    @GameTest(template = TEMPLATE, batch = "glutfalter", timeoutTicks = 160)
    public static void glutfalterGlutUndFangen(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 1, 1, Blocks.GRASS_BLOCK, 3);
        final Glutfalter falter = setze(h, FremdeEntities.GLUTFALTER.get(), p.above(2));
        final BlockPos glut = falter.glutSetzen(h.getLevel());
        h.assertTrue(glut != null && GlutfeuerBlock.istGlut(h.getLevel(), glut), "Glutfeuer auf dem Gras, Zivilisation "
                + fantasyserver.fremde.zivil.Zivilisation.grad(h.getLevel(), p));
        h.assertTrue(falter.fireImmune(), "feuerfest");
        final ServerPlayer spieler = kreativer(h);
        spieler.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE));
        falter.interact(spieler, InteractionHand.MAIN_HAND);
        h.assertTrue(falter.isRemoved(), "Falter ist in der Flasche");
        h.assertTrue(spieler.getInventory().contains(new ItemStack(FremdeItems.GLUTGLAS_ITEM.get()))
                || spieler.getMainHandItem().is(FremdeItems.GLUTGLAS_ITEM.get()), "Glutglas erhalten");
        h.runAfterDelay(GlutfeuerBlock.DAUER_MAX + 10, () -> {
            h.assertFalse(GlutfeuerBlock.istGlut(h.getLevel(), glut), "Glutfeuer erlischt von selbst");
            h.assertTrue(h.getLevel().getBlockState(glut.below()).is(Blocks.GRASS_BLOCK), "Boden unversehrt");
            abbauen(h, p, 3);
            h.getLevel().getServer().getPlayerList().remove(spieler);
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE)
    public static void sandlaeuferLauert(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 3, 1, Blocks.SAND, 3);
        final Sandlaeufer s = setze(h, FremdeEntities.SANDLAEUFER.get(), p);
        final var opfer = setze(h, EntityType.PIG, p.offset(2, 0, 0));
        h.assertTrue(s.grabbarerBoden(), "Sand ist grabbar");
        s.eingraben();
        h.assertTrue(s.eingegraben() && s.getTarget() == null, "eingegraben, ohne Ziel");
        s.hurt(h.getLevel().damageSources().mobAttack(opfer), 1f);
        h.assertFalse(s.eingegraben(), "Treffer: bricht hervor");
        s.eingraben();
        s.auftauchen(opfer);
        h.assertTrue(!s.eingegraben() && s.getTarget() == opfer, "taucht auf und nimmt das Ziel");
        for (int i = 0; i < 3; i++)
        {
            opfer.invulnerableTime = 0;
            opfer.setHealth(opfer.getMaxHealth());
            s.doHurtTarget(opfer);
        }
        h.assertTrue(opfer.hasEffect(MobEffects.POISON), "jeder dritte Treffer vergiftet");
        abbauen(h, p, 3);
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void steinschildSperrtAder(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 5, 1, Blocks.STONE, 4);
        // Die Umkreissuche findet Wesen erst in geladenen Chunks
        TestHilfe.sobaldGeladen(h, p, 6, () -> {
            final BlockPos erz = p.offset(2, 0, 0);
            h.assertTrue(Spawner.spawne(h.getLevel(), FremdeEntities.STEINSCHILD.get(), p, MobSpawnType.EVENT) == null, "ohne Erz kein Spawn");
            h.getLevel().setBlock(erz, Blocks.IRON_ORE.defaultBlockState(), 3);
            h.assertTrue(Steinschild.erzInDerNaehe(h.getLevel(), p, 6), "Erz in der Naehe");
            final var mob = Spawner.spawne(h.getLevel(), FremdeEntities.STEINSCHILD.get(), p, MobSpawnType.EVENT);
            h.assertTrue(mob instanceof Steinschild, "mit Erz spawnt er");
            final Steinschild st = (Steinschild) mob;
            st.setPersistenceRequired();
            h.assertTrue(st.ruht() && Steinschild.gesperrt(h.getLevel(), erz), "ruht und sperrt die Ader");
            final var spieler = FakePlayerFactory.getMinecraft(h.getLevel());
            final BlockEvent.BreakEvent abbau = new BlockEvent.BreakEvent(h.getLevel(), erz, h.getLevel().getBlockState(erz), spieler);
            NeoForge.EVENT_BUS.post(abbau);
            h.assertTrue(abbau.isCanceled(), "Abbau des Erzes verhindert");
            h.assertTrue(st.fuettern() && st.weitergezogen() && !Steinschild.gesperrt(h.getLevel(), erz), "gefuettert zieht er weiter");
            final BlockEvent.BreakEvent nochmal = new BlockEvent.BreakEvent(h.getLevel(), erz, h.getLevel().getBlockState(erz), spieler);
            NeoForge.EVENT_BUS.post(nochmal);
            h.assertFalse(nochmal.isCanceled(), "Ader frei");
            h.assertFalse(st.fuettern(), "nur einmal");
            abbauen(h, p, 4);
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE)
    public static void grabwuehlerFrisstUndGraebt(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 7, 1, Blocks.RED_SAND, 2);
        final Grabwuehler g = setze(h, FremdeEntities.GRABWUEHLER.get(), p);
        final ItemEntity fleisch = new ItemEntity(h.getLevel(), p.getX() + 1.5, p.getY(), p.getZ() + 0.5, new ItemStack(Items.BEEF, 2));
        final ItemEntity erde = new ItemEntity(h.getLevel(), p.getX() + 1.5, p.getY(), p.getZ() + 0.5, new ItemStack(Items.DIRT));
        h.getLevel().addFreshEntity(fleisch);
        h.getLevel().addFreshEntity(erde);
        h.assertFalse(g.frissFleisch(erde), "keine Erde");
        h.assertTrue(g.frissFleisch(fleisch) && fleisch.getItem().getCount() == 1, "frisst ein Stueck Fleisch");
        h.assertTrue(g.grabungBeenden(false).isEmpty(), "ohne Fund nichts");
        final ItemStack fund = g.grabungBeenden(true);
        h.assertTrue(fund.is(Items.BONE) || fund.is(Items.BONE_MEAL), "Fund ist Knochen oder Knochenmehl");
        abbauen(h, p, 2);
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void staublaeuferLegtEier(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 9, 1, Blocks.SAND, 2);
        sobaldGeladen(h, p, 2, () -> {
            final ServerPlayer spieler = kreativer(h);
            final Staublaeufer s = setze(h, FremdeEntities.STAUBLAEUFER.get(), p);
            h.assertFalse(s.eiLegen(), "wild legt er keine Eier");
            h.assertFalse(s.isFood(new ItemStack(Items.WHEAT_SEEDS)), "wild nicht zuechtbar");
            s.zaehmversuch(spieler, true);
            h.assertTrue(s.isTame() && !s.wild(), "mit Samen gezaehmt");
            h.assertTrue(s.isFood(new ItemStack(Items.WHEAT_SEEDS)), "zahm mit Samen zuechtbar");
            h.assertTrue(s.eiLegen(), "zahm legt er ein Ei");
            h.assertTrue(!h.getLevel().getEntitiesOfClass(ItemEntity.class, s.getBoundingBox().inflate(3),
                    i -> i.getItem().is(FremdeItems.STAUBLAEUFER_EI.get())).isEmpty(), "Ei liegt am Boden");
            abbauen(h, p, 2);
            h.getLevel().getServer().getPlayerList().remove(spieler);
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE)
    public static void erzschneckeZeigtErz(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 11, 1, Blocks.STONE, 2);
        final Erzschnecke e = setze(h, FremdeEntities.ERZSCHNECKE.get(), p);
        h.assertTrue(e.naechsteAder().isEmpty(), "kein Erz in Reichweite");
        final BlockPos erz = p.offset(8, 0, 0);
        h.getLevel().setBlock(erz, Blocks.COPPER_ORE.defaultBlockState(), 3);
        // Neu gesucht wird nach mehr als 4 Bloecken Bewegung (oder nach 10 Sekunden ohne bekannte Ader)
        e.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 5.5);
        final var richtung = e.spur(h.getLevel());
        h.assertTrue(richtung.isPresent() && richtung.get().x > 0.8, "Spur zeigt nach Osten zum Erz: " + richtung);
        h.getLevel().setBlock(erz, Blocks.STONE.defaultBlockState(), 3);
        h.assertTrue(e.naechsteAder().isEmpty(), "Ader abgebaut: keine Spur mehr");
        abbauen(h, p, 2);
        h.getLevel().setBlock(erz, Blocks.AIR.defaultBlockState(), 3);
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void bovistlingPlatzt(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 13, 1, Blocks.STONE, 2);
        final Bovistling b = setze(h, FremdeEntities.BOVISTLING.get(), p);
        final var schwein = setze(h, EntityType.PIG, p.offset(1, 0, 0));
        final int geblendet = b.platzen();
        h.assertTrue(geblendet >= 1 && schwein.hasEffect(MobEffects.BLINDNESS), "Sporenwolke blendet: " + geblendet);
        h.assertTrue(b.geplatzt(), "geplatzt");
        h.assertTrue(b.platzen() == -1, "platzt erst nach dem Nachwachsen wieder");
        abbauen(h, p, 2);
        h.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public static void bovistpulverBenebelt(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 15, 1, Blocks.STONE, 3);
        sobaldGeladen(h, p, 7, () -> {
            final var schwein = setze(h, EntityType.PIG, p.offset(3, 0, 0));
            final var dornling = setze(h, FremdeEntities.DORNLING.get(), p);
            dornling.setTarget(schwein);
            final int n = BovistpulverGeschoss.wolke(h.getLevel(), Vec3.atCenterOf(p));
            h.assertTrue(n >= 1 && dornling.getTarget() == null && dornling.hasEffect(FremdeEffekte.BENEBELT), "Dornling benebelt, Ziel verloren");
            h.assertFalse(schwein.hasEffect(FremdeEffekte.BENEBELT), "nur Wesen der Fremde");
            dornling.setTarget(schwein);
            h.assertTrue(dornling.getTarget() == null, "benebelt nimmt er kein neues Ziel");
            abbauen(h, p, 3);
            h.succeed();
        });
    }
}
