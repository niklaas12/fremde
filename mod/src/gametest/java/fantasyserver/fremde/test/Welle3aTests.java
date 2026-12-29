package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.Aschbaer;
import fantasyserver.fremde.entity.Bernsteinkaefer;
import fantasyserver.fremde.entity.FremdWesen;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Glutmade;
import fantasyserver.fremde.entity.Glutschakal;
import fantasyserver.fremde.entity.Horntraeger;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.inhalt.HonigvorratBlock;
import fantasyserver.fremde.spawn.Spawner;
import fantasyserver.fremde.unruhe.Stufe;
import fantasyserver.fremde.welt.Jahreszeit;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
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
 * Welle 3a (Tiefe Fremde, Landwesen): Horntraeger, Aschbaer, Bernsteinkaefer, Glutschakal und Glutmade
 * (docs/fremde/02-wesen.md und 05-systematik.md).
 */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class Welle3aTests
{
    private static final String TEMPLATE = "leer";

    /** Plattform hoch ueber dem Testfeld, optional mit Dach (kein Himmel, wie in einer Hoehle). */
    private static BlockPos plattform(final GameTestHelper h, final int x, final int z, final Block boden, final int r, final boolean dach)
    {
        final BlockPos p = h.absolutePos(new BlockPos(x, 0, z)).above(100);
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
                h.getLevel().setBlock(p.offset(dx, 4, dz), (dach ? Blocks.STONE : Blocks.AIR).defaultBlockState(), 3);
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
        h.getLevel().getEntitiesOfClass(Entity.class, new AABB(p).inflate(r + 8),
                e -> e instanceof FremdWesen || e instanceof ItemEntity || e.getType() == EntityType.PIG).forEach(Entity::discard);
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

    private static Holder<Biome> biom(final GameTestHelper h, final ResourceKey<Biome> key)
    {
        return h.getLevel().registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(key);
    }

    private static double gewicht(final GameTestHelper h, final WesenDefinition d, final String saison, final ResourceKey<Biome> biom,
                                  final Spawner.Lage lage)
    {
        return Spawner.gewicht(d, d.heimatring(), 1.0, new Spawner.Umstaende(3, Stufe.STILL, 0, saison, biom(h, biom), lage, 4, true),
                0, 0.3, 0.03);
    }

    @GameTest(template = TEMPLATE)
    public static void datenUndRegeln(final GameTestHelper h)
    {
        for (final String n : List.of("horntraeger", "aschbaer", "bernsteinkaefer", "glutschakal", "glutmade"))
        {
            final var def = WesenRegister.get(Fremde.id(n));
            h.assertTrue(def != null && def.heimatring() == 3, n + " fehlt oder nicht in Ring 3");
            h.assertTrue(def.pruefe().isEmpty(), n + ": " + def.pruefe());
            final LootTable t = h.getLevel().getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Fremde.id("entities/" + n)));
            h.assertTrue(t != LootTable.EMPTY, "Loot-Tabelle fehlt: " + n);
        }
        h.assertTrue(WesenRegister.get(Fremde.id("aschbaer")).daten().familie().equals(Fremde.id("baeren")), "Aschbaer bei den Baeren");
        h.assertTrue(WesenRegister.get(Fremde.id("glutmade")).daten().familie().equals(Fremde.id("wuehlwuermer")), "Glutmade bei den Wuehlwuermern");
        h.assertTrue(FremdeSounds.SOUNDS.getEntries().size() >= 119, "Sounds registriert: " + FremdeSounds.SOUNDS.getEntries().size());
        h.assertTrue(new ItemStack(FremdeItems.GLUTSCHLEIM.get()).getBurnTime(RecipeType.SMELTING) == 3200,
                "Glutschleim brennt 3200 Ticks: " + new ItemStack(FremdeItems.GLUTSCHLEIM.get()).getBurnTime(RecipeType.SMELTING));
        // Winterschlaf ueber orte_saison: im Winter nur im Untergrund, sonst nur an der Oberflaeche im Wald
        final WesenDefinition baer = WesenRegister.get(Fremde.id("aschbaer"));
        h.assertTrue(gewicht(h, baer, "winter", Biomes.FOREST, Spawner.Lage.UNTERGRUND) > 0, "Winter: Aschbaer im Untergrund");
        h.assertTrue(gewicht(h, baer, "winter", Biomes.DRIPSTONE_CAVES, Spawner.Lage.UNTERGRUND) > 0, "Winter: auch in Hoehlenbiomen");
        h.assertTrue(gewicht(h, baer, "winter", Biomes.FOREST, Spawner.Lage.OBERFLAECHE) == 0, "Winter: nicht an der Oberflaeche");
        h.assertTrue(gewicht(h, baer, "sommer", Biomes.FOREST, Spawner.Lage.OBERFLAECHE) > 0, "Sommer: im Wald");
        h.assertTrue(gewicht(h, baer, "sommer", Biomes.FOREST, Spawner.Lage.UNTERGRUND) == 0, "Sommer: nicht im Untergrund");
        h.assertTrue(gewicht(h, baer, null, Biomes.FOREST, Spawner.Lage.OBERFLAECHE) > 0, "Ohne Jahreszeiten: im Wald");
        // Glutschakal: Sommer zieht ihn nach innen, im Winter weicht er zurueck
        final WesenDefinition schakal = WesenRegister.get(Fremde.id("glutschakal"));
        h.assertTrue(Spawner.gewicht(schakal, 3, 1.0, new Spawner.Umstaende(2, Stufe.STILL, 0, "sommer", biom(h, Biomes.DESERT),
                Spawner.Lage.OBERFLAECHE, 4, true), 0, 0.3, 0.03) > 0, "Sommer: Glutschakal schon in Ring 2");
        h.assertTrue(Spawner.gewicht(schakal, 3, 1.0, new Spawner.Umstaende(2, Stufe.STILL, 0, "winter", biom(h, Biomes.DESERT),
                Spawner.Lage.OBERFLAECHE, 4, true), 0, 0.3, 0.03) == 0, "Winter: nicht in Ring 2");
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void horntraegerAnsturmUndLasttier(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 1, 1, Blocks.GRASS_BLOCK, 4, false);
        final Horntraeger horn = FremdeEntities.HORNTRAEGER.get().spawn(h.getLevel(), p, MobSpawnType.EVENT);
        h.assertTrue(horn != null, "Horntraeger gespawnt");
        horn.setPersistenceRequired();
        h.assertTrue(horn.getMaxHealth() == 45f, "feste 45 Leben statt Pferdewuerfel: " + horn.getMaxHealth());
        final ServerPlayer spieler = FakePlayerFactory.getMinecraft(h.getLevel());
        spieler.moveTo(p.getX() + 2.5, p.getY(), p.getZ() + 0.5);
        spieler.getCooldowns().removeCooldown(Items.SHIELD);
        spieler.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHIELD));
        spieler.startUsingItem(InteractionHand.MAIN_HAND);
        try
        {
            // Der Schild hebt sich erst nach 5 Ticks: Restzeit von Hand vorstellen (FakePlayer tickt nicht)
            final var feld = LivingEntity.class.getDeclaredField("useItemRemaining");
            feld.setAccessible(true);
            feld.setInt(spieler, spieler.getUseItem().getUseDuration(spieler) - 10);
        }
        catch (final ReflectiveOperationException e)
        {
            throw new IllegalStateException(e);
        }
        h.assertTrue(spieler.isBlocking(), "Schild erhoben");
        horn.rammen(spieler);
        h.assertTrue(spieler.getCooldowns().isOnCooldown(Items.SHIELD), "Ansturm bricht den Schild (Abklingzeit)");
        h.assertFalse(spieler.isUsingItem(), "Schild gesenkt");
        spieler.getCooldowns().removeCooldown(Items.SHIELD);
        spieler.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);

        h.assertFalse(horn.isTamed(), "wild");
        horn.zaehmversuch(spieler, true);
        h.assertTrue(horn.isTamed() && !horn.wild(), "mit Heu gezaehmt");
        horn.setTarget(spieler);
        h.assertTrue(horn.getTarget() == null, "zahm greift er nicht an");
        horn.setChest(true);
        h.assertTrue(horn.getInventoryColumns() == 5, "Truhe mit 15 Plaetzen");
        abbauen(h, p, 4);
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void aschbaerWinterschlafUndHonig(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 2, 2, Blocks.STONE, 4, true);
        final Aschbaer baer;
        Jahreszeit.erzwinge("winter");
        try
        {
            baer = FremdeEntities.ASCHBAER.get().spawn(h.getLevel(), p, MobSpawnType.EVENT);
        }
        finally
        {
            Jahreszeit.erzwinge(null);
        }
        h.assertTrue(baer != null && baer.schlaeft(), "im Winter ohne Himmel: schlaeft");
        baer.setPersistenceRequired();
        BlockPos vorrat = null;
        for (final BlockPos q : BlockPos.betweenClosed(p.offset(-2, -1, -2), p.offset(2, 1, 2)))
        {
            if (h.getLevel().getBlockState(q).is(FremdeItems.HONIGVORRAT.get()))
            {
                vorrat = q.immutable();
            }
        }
        h.assertTrue(vorrat != null, "Honigvorrat neben dem Baeren");
        baer.setTarget(FakePlayerFactory.getMinecraft(h.getLevel()));
        h.assertTrue(baer.getTarget() == null, "schlafend kein Ziel");

        final ServerPlayer spieler = FakePlayerFactory.getMinecraft(h.getLevel());
        spieler.setShiftKeyDown(true);
        h.assertTrue(Aschbaer.weckchance(spieler) == Aschbaer.WECKCHANCE_LEISE, "schleichend seltener");
        spieler.setShiftKeyDown(false);
        h.assertTrue(Aschbaer.weckchance(spieler) == Aschbaer.WECKCHANCE, "sonst oft");
        h.assertTrue(Aschbaer.weckchance(null) == 0f, "ohne Spieler nie");

        HonigvorratBlock.pluendern(h.getLevel(), vorrat, spieler);
        h.assertTrue(h.getLevel().getBlockState(vorrat).isAir(), "Vorrat gepluendert");
        h.assertTrue(!h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(vorrat).inflate(2),
                e -> e.getItem().is(Items.HONEYCOMB)).isEmpty(), "Waben fallen");

        // Winter vorbei: wacht ohne Wut auf
        Jahreszeit.erzwinge("sommer");
        boolean wach;
        try
        {
            if (baer.schlaeft())
            {
                wach = baer.winterendePruefen();
                h.assertTrue(wach && !baer.schlaeft() && !baer.hasEffect(MobEffects.DAMAGE_BOOST), "Sommer: wacht friedlich auf");
            }
        }
        finally
        {
            Jahreszeit.erzwinge(null);
        }
        // Geweckt: wuetend
        baer.einschlafen();
        baer.aufwachen(spieler, true);
        h.assertTrue(!baer.schlaeft() && baer.hasEffect(MobEffects.DAMAGE_BOOST) && baer.getTarget() == spieler, "geweckt wuetend");
        // Fruehlingshunger
        Jahreszeit.erzwinge("fruehling");
        try
        {
            h.assertTrue(baer.hungrig(), "Fruehling: hungrig");
        }
        finally
        {
            Jahreszeit.erzwinge("herbst");
        }
        h.assertFalse(baer.hungrig(), "Herbst: satt");
        Jahreszeit.erzwinge(null);
        abbauen(h, p, 4);
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void bernsteinkaeferFrisstUndIgeltSichEin(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 3, 1, Blocks.SAND, 3, false);
        final Bernsteinkaefer kaefer = setze(h, FremdeEntities.BERNSTEINKAEFER.get(), p);
        kaefer.hurt(h.getLevel().damageSources().magic(), 6f);
        h.assertTrue(kaefer.eingeigelt(), "getroffen: eingeigelt");
        h.assertTrue(Math.abs(kaefer.getHealth() - 8f) < 0.01f, "erster Treffer voll: " + kaefer.getHealth());
        kaefer.invulnerableTime = 0;
        kaefer.hurt(h.getLevel().damageSources().magic(), 6f);
        h.assertTrue(Math.abs(kaefer.getHealth() - 6f) < 0.01f, "eingeigelt nur ein Drittel: " + kaefer.getHealth());

        final ServerPlayer spieler = FakePlayerFactory.getMinecraft(h.getLevel());
        kaefer.zaehmversuch(spieler, true);
        h.assertTrue(kaefer.isTame(), "mit Bruchstein gezaehmt");
        final ItemStack stein = new ItemStack(Items.COBBLESTONE, 4);
        h.assertTrue(kaefer.fuettern(stein, true) && stein.getCount() == 3, "frisst Bruchstein");
        h.assertTrue(kaefer.futterPause() == Bernsteinkaefer.FUTTER_PAUSE, "dann satt");
        h.assertFalse(kaefer.fuettern(stein, true), "satt frisst er nicht");
        h.assertTrue(stein.getCount() == 3, "kein Stein verbraucht");
        for (int i = 0; i < 20; i++)
        {
            final ItemStack fund = kaefer.fund();
            h.assertTrue(fund.is(Items.IRON_NUGGET) || fund.is(Items.GOLD_NUGGET)
                    || fund.is(net.minecraft.tags.TagKey.create(Registries.ITEM, net.minecraft.resources.ResourceLocation.parse("c:nuggets/copper"))),
                    "Fund ist ein Erz-Nugget: " + fund);
        }
        abbauen(h, p, 3);
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void glutschakalBrenntUndWeicht(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 1, 3, Blocks.SAND, 3, false);
        final Glutschakal schakal = setze(h, FremdeEntities.GLUTSCHAKAL.get(), p);
        final var schwein = setze(h, EntityType.PIG, p.east(1));
        h.assertTrue(schakal.fireImmune(), "feuerfest");
        h.assertTrue(schakal.doHurtTarget(schwein), "Biss trifft");
        h.assertTrue(schwein.getRemainingFireTicks() > 0, "Biss setzt in Brand");
        h.assertTrue(schakal.rueckzug() > 0, "danach Rueckzug");
        abbauen(h, p, 3);
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void glutmadenTauchenGemeinsamAuf(final GameTestHelper h)
    {
        // Fester Boden, der Sand kommt erst danach: Schwebender Sand faellt, bevor die Chunks geladen sind
        final BlockPos p = plattform(h, 3, 3, Blocks.STONE, 4, false);
        // Die Umkreissuche findet Wesen erst in geladenen Chunks
        TestHilfe.sobaldGeladen(h, p, 6, () -> {
            for (final BlockPos q : java.util.List.of(p, p.east(3), p.south(3)))
            {
                h.getLevel().setBlock(q.below(), Blocks.SAND.defaultBlockState(), 2);
            }
            final Glutmade a = setze(h, FremdeEntities.GLUTMADE.get(), p);
            final Glutmade b = setze(h, FremdeEntities.GLUTMADE.get(), p.east(3));
            final Glutmade c = setze(h, FremdeEntities.GLUTMADE.get(), p.south(3));
            h.assertTrue(a.grabbarerBoden(), "Sand ist heisser Boden");
            a.eingraben();
            b.eingraben();
            c.eingraben();
            h.assertTrue(a.eingegraben() && b.eingegraben() && c.eingegraben(), "alle eingegraben");
            final var schwein = setze(h, EntityType.PIG, p.west(2));
            a.auftauchen(schwein);
            h.assertTrue(!a.eingegraben() && !b.eingegraben() && !c.eingegraben(), "die ganze Gruppe taucht auf");
            h.assertTrue(b.getTarget() == schwein, "und greift dasselbe Ziel an");
            h.assertTrue(a.fireImmune() && a.isSensitiveToWater(), "feuerfest, Wasser verbrennt sie");
            abbauen(h, p, 4);
            h.succeed();
        });
    }
}
