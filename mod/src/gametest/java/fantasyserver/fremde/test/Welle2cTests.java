package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.FremdWesen;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Lichtqualle;
import fantasyserver.fremde.entity.Moorgaenger;
import fantasyserver.fremde.entity.Uferschlinger;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.inhalt.Moorherz;
import fantasyserver.fremde.spawn.Spawner;
import fantasyserver.fremde.unruhe.Stufe;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.wesen.WesenRegister;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.Item;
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

import static fantasyserver.fremde.test.TestHilfe.kreativer;

/**
 * Welle 2c (Wildnis, Wasser): Moorgaenger, Uferschlinger und Lichtqualle (docs/fremde/02-wesen.md).
 */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class Welle2cTests
{
    private static final String TEMPLATE = "leer";

    /** Becken hoch ueber dem Testfeld: Steinboden, darueber {@code tiefe} Bloecke Wasser, darueber Luft. */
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

    private static void abbauen(final GameTestHelper h, final BlockPos p, final int r, final int tiefe)
    {
        for (int dx = -r - 1; dx <= r + 1; dx++)
        {
            for (int dz = -r - 1; dz <= r + 1; dz++)
            {
                for (int dy = -1; dy < tiefe + 3; dy++)
                {
                    h.getLevel().setBlock(p.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
        h.getLevel().getEntitiesOfClass(Entity.class, new AABB(p).inflate(r + 2, 4, r + 2),
                e -> e instanceof FremdWesen || e instanceof ItemEntity || e instanceof Boat || e.getType() == EntityType.PIG).forEach(Entity::discard);
    }

    private static <T extends Entity> T setze(final GameTestHelper h, final EntityType<T> typ, final BlockPos p)
    {
        final T e = typ.create(h.getLevel());
        e.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 0f, 0f);
        if (e instanceof net.minecraft.world.entity.Mob mob)
        {
            mob.setPersistenceRequired();
        }
        h.getLevel().addFreshEntity(e);
        return e;
    }

    private static double gewicht(final GameTestHelper h, final String wesen, final ResourceKey<Biome> biom, final Spawner.Lage lage,
                                  final String saison, final boolean tag)
    {
        final WesenDefinition d = WesenRegister.get(Fremde.id(wesen));
        final var holder = h.getLevel().registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(biom);
        return Spawner.gewicht(d, d.heimatring(), 1.0, new Spawner.Umstaende(2, Stufe.STILL, 0, saison, holder, lage, 0, tag), 0, 0.3, 0.03);
    }

    @GameTest(template = TEMPLATE)
    public static void datenVollstaendig(final GameTestHelper h)
    {
        for (final String n : List.of("moorgaenger", "uferschlinger", "lichtqualle"))
        {
            final var def = WesenRegister.get(Fremde.id(n));
            h.assertTrue(def != null && def.heimatring() == 2, n + " fehlt oder nicht in Ring 2");
            final LootTable t = h.getLevel().getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Fremde.id("entities/" + n)));
            h.assertTrue(t != LootTable.EMPTY, "Loot-Tabelle fehlt: " + n);
        }
        h.assertTrue(FremdeSounds.SOUNDS.getEntries().size() >= 95, "Sounds registriert: " + FremdeSounds.SOUNDS.getEntries().size());
        final TagKey<Item> talisman = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("curios", "charm"));
        h.assertTrue(new ItemStack(FremdeItems.MOORHERZ.get()).is(talisman), "Moorherz passt in den Curios-Talisman-Slot");
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void wasserwesenNurImPassendenWasser(final GameTestHelper h)
    {
        h.assertTrue(gewicht(h, "moorgaenger", Biomes.SWAMP, Spawner.Lage.WASSER, "herbst", false) > 0, "Moorgaenger im Sumpfwasser");
        h.assertTrue(gewicht(h, "moorgaenger", Biomes.SWAMP, Spawner.Lage.OBERFLAECHE, "herbst", false) == 0, "Moorgaenger nicht an Land");
        h.assertTrue(gewicht(h, "moorgaenger", Biomes.RIVER, Spawner.Lage.WASSER, "herbst", false) == 0, "Moorgaenger nicht in jedem Fluss");
        h.assertTrue(gewicht(h, "uferschlinger", Biomes.RIVER, Spawner.Lage.WASSER, "sommer", true) > 0, "Uferschlinger im Fluss");
        h.assertTrue(gewicht(h, "uferschlinger", Biomes.OCEAN, Spawner.Lage.WASSER, "sommer", true) == 0, "Uferschlinger nicht im offenen Meer");
        h.assertTrue(gewicht(h, "lichtqualle", Biomes.OCEAN, Spawner.Lage.WASSER, "winter", false) > 0, "Lichtqualle nachts im Meer");
        h.assertTrue(gewicht(h, "lichtqualle", Biomes.OCEAN, Spawner.Lage.WASSER, "winter", true) == 0, "Lichtqualle nicht am Tag");

        final BlockPos p = becken(h, 100, 1, 3);
        final BlockPos unter = Spawner.imWasser(h.getLevel(), p.above(3));
        h.assertTrue(unter != null && unter.getY() < p.getY() + 3 && h.getLevel().getFluidState(unter).isSource(), "Platz unter der Oberflaeche: " + unter);
        h.assertTrue(Spawner.imWasser(h.getLevel(), p.offset(2, 3, 0)) == null, "Kein Wasser am Rand");
        abbauen(h, p, 1, 3);
        h.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100, batch = "welle2c_lichtqualle")
    public static void lichtqualleNesseltUndEimer(final GameTestHelper h)
    {
        final BlockPos p = becken(h, 108, 2, 3);
        final Lichtqualle qualle = setze(h, FremdeEntities.LICHTQUALLE.get(), p.above());
        final Pig schwein = setze(h, EntityType.PIG, p.above());
        // Sofort, bevor die Qualle von selbst nesselt (danach ist das Schwein kurz unverwundbar)
        h.assertTrue(qualle.nesseln() >= 1, "Schwein wird genesselt");
        h.runAfterDelay(2, () -> {
            h.assertTrue(schwein.hasEffect(MobEffects.POISON), "Gift nach dem Nesseln");
            h.assertTrue(qualle.wild(), "Wilde Qualle zaehlt fuer die Caps");

            h.assertTrue(qualle.isAlive(), "Qualle lebt vor dem Fangen");
            final ServerPlayer spieler = FakePlayerFactory.getMinecraft(h.getLevel());
            spieler.getInventory().clearContent();
            spieler.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
            qualle.interact(spieler, InteractionHand.MAIN_HAND);
            h.assertTrue(qualle.isRemoved(), "Qualle ist im Eimer");
            // Je nach Spielmodus landet der volle Eimer in der Hand oder im Inventar
            final ItemStack eimer = spieler.getMainHandItem().is(FremdeItems.LICHTQUALLEN_EIMER.get()) ? spieler.getMainHandItem()
                    : spieler.getInventory().items.stream().filter(s -> s.is(FremdeItems.LICHTQUALLEN_EIMER.get())).findFirst().orElse(ItemStack.EMPTY);
            h.assertTrue(!eimer.isEmpty(), "Lichtqualle im Eimer erhalten");

            final BlockPos aus = p.offset(1, 1, 1);
            FremdeItems.LICHTQUALLEN_EIMER.get().checkExtraContent(spieler, h.getLevel(), eimer, aus);
            final List<Lichtqualle> neu = h.getLevel().getEntitiesOfClass(Lichtqualle.class, new AABB(aus).inflate(1.5));
            h.assertTrue(neu.size() == 1, "Ausgesetzte Qualle: " + neu.size());
            final Lichtqualle zahm = neu.get(0);
            h.assertTrue(zahm.fromBucket() && !zahm.wild() && zahm.isPersistenceRequired(), "Ausgesetzte Qualle bleibt und zaehlt nicht");
            final ItemEntity gelee = zahm.geleeAbgeben();
            h.assertTrue(gelee != null && gelee.getItem().is(FremdeItems.LICHTGELEE_ITEM.get()), "Lichtgelee abgegeben");

            h.getLevel().setBlock(p.offset(-2, 0, -2), FremdeItems.LICHTGELEE.get().defaultBlockState()
                    .setValue(fantasyserver.fremde.inhalt.LichtgeleeBlock.WATERLOGGED, true), 3);
            h.assertTrue(h.getLevel().getBlockState(p.offset(-2, 0, -2)).getLightEmission() == 14, "Lichtgelee leuchtet unter Wasser");
            abbauen(h, p, 2, 3);
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public static void uferschlingerJagtNurImWasserUndRammt(final GameTestHelper h)
    {
        final BlockPos p = becken(h, 116, 2, 3);
        final Uferschlinger aal = setze(h, FremdeEntities.UFERSCHLINGER.get(), p.above());
        final Pig schwimmer = setze(h, EntityType.PIG, p.offset(1, 1, 0));
        final Pig anLand = setze(h, EntityType.PIG, p.offset(0, 3, 4));
        final Boat boot = setze(h, EntityType.BOAT, p.offset(-1, 3, -1));
        final Pig ruderer = setze(h, EntityType.PIG, p.offset(-1, 3, -1));
        h.startSequence().thenWaitUntil(() -> h.assertTrue(Uferschlinger.beute(schwimmer), "Schwimmer ist Beute")).thenExecute(() -> {
            h.assertFalse(Uferschlinger.beute(anLand), "An Land ist man sicher");
            ruderer.startRiding(boot, true);
            h.assertTrue(Uferschlinger.beute(ruderer), "Wer im Boot sitzt, ist Beute");

            h.assertTrue(aal.rammen(boot), "Boot gerammt");
            h.assertTrue(boot.isRemoved(), "Boot zerbricht");
            final List<ItemEntity> reste = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(p).inflate(6),
                    i -> i.getItem().is(Items.OAK_BOAT));
            h.assertTrue(!reste.isEmpty(), "Boot faellt als Gegenstand ins Wasser");
            final Boat zweites = setze(h, EntityType.BOAT, p.offset(1, 3, 1));
            h.assertFalse(aal.rammen(zweites), "Abklingzeit nach dem Rammen");
            abbauen(h, p, 2, 3);
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 400)
    public static void moorgaengerLauertUndPackt(final GameTestHelper h)
    {
        final BlockPos p = becken(h, 124, 3, 2);
        final Moorgaenger moor = setze(h, FremdeEntities.MOORGAENGER.get(), p);
        moor.lauern();
        h.assertTrue(moor.lauert(), "Lauert untergetaucht");
        h.assertTrue(moor.canBreatheUnderwater(), "Atmet unter Wasser");
        moor.hurt(h.getLevel().damageSources().generic(), 1f);
        h.assertFalse(moor.lauert(), "Schnellt bei einem Treffer hervor");

        // Der Test-Spieler gilt immer als Kreativspieler (GameTestHelper)
        final ServerPlayer spieler = kreativer(h);
        spieler.moveTo(p.getX() + 0.5, p.getY() + 2, p.getZ() + 2.5);
        moor.packen(spieler);
        h.assertTrue(moor.haelt(spieler), "Packt zu");
        moor.invulnerableTime = 0;
        moor.hurt(h.getLevel().damageSources().playerAttack(spieler), 1f);
        h.assertFalse(moor.haelt(spieler), "Wer zurueckschlaegt, kommt frei");
        moor.packen(spieler);
        // Sein erster Tick laesst ihn los. Unter Last tickt der Chunk nicht gleich, deshalb keine feste Wartezeit
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(moor.tickCount > 0, "tickt noch nicht"))
                .thenExecute(() -> h.assertFalse(moor.haelt(spieler), "Kreativspieler werden nicht festgehalten"))
                .thenExecute(() -> {
                    abbauen(h, p, 3, 2);
                    h.getLevel().getServer().getPlayerList().remove(spieler);
                })
                .thenSucceed();
    }

    @GameTest(template = TEMPLATE)
    public static void moorherzNurImSumpf(final GameTestHelper h)
    {
        final ServerPlayer spieler = FakePlayerFactory.getMinecraft(h.getLevel());
        spieler.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        h.assertFalse(Moorherz.traegt(spieler), "Ohne Moorherz");
        spieler.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(FremdeItems.MOORHERZ.get()));
        h.assertTrue(Moorherz.traegt(spieler), "Moorherz in der Nebenhand");
        // Der Fake-Spieler steht weder im Wasser noch im Sumpf: keine Wirkung
        h.assertFalse(Moorherz.wirkt(spieler), "Ausserhalb von Wasser und Sumpf keine Wirkung");
        spieler.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        h.succeed();
    }
}
