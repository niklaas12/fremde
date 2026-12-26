package fantasyserver.fremde.test;

import fantasyserver.fremde.Config;
import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.Aschkraehe;
import fantasyserver.fremde.entity.FremdWesen;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Irrlicht;
import fantasyserver.fremde.entity.Knochensammler;
import fantasyserver.fremde.entity.Moosbock;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.inhalt.KnochenhortBlockEntity;
import fantasyserver.fremde.inhalt.Sporenbeutel;
import fantasyserver.fremde.inhalt.VogelscheucheBlock;
import fantasyserver.fremde.spawn.Spawner;
import fantasyserver.fremde.wesen.Front;
import fantasyserver.fremde.wesen.WesenRegister;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.setze;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;

/**
 * Welle 1 (Grenzland): Scheren, Zaehmen, Nest, Irrlicht-Fuehrung, Pluendern, Gegenstaende, Loot und Sounds
 * (docs/fremde/02-wesen.md, Abschnitt 3). Bloecke liegen 70 bis 80 Bloecke ueber der Teststruktur, damit sich Tests nicht stoeren.
 */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class Welle1Tests
{
    private static final String TEMPLATE = "leer";

    private static BlockPos hoch(final GameTestHelper h, final int x, final int z)
    {
        return h.absolutePos(new BlockPos(x, 0, z)).above(75);
    }

    @GameTest(template = TEMPLATE)
    public static void moosbockScheren(final GameTestHelper h)
    {
        final Moosbock bock = h.spawn(FremdeEntities.MOOSBOCK.get(), new BlockPos(1, 2, 1));
        final ItemStack schere = new ItemStack(Items.SHEARS);
        h.assertTrue(bock.isShearable(null, schere, h.getLevel(), bock.blockPosition()), "frischer Bock laesst sich scheren");
        final List<ItemStack> drops = bock.onSheared(null, schere, h.getLevel(), bock.blockPosition());
        h.assertTrue(drops.size() == 1 && drops.get(0).is(FremdeItems.MOOSFELL.get()) && drops.get(0).getCount() >= 1, "Scheren gibt Moosfell");
        h.assertTrue(bock.geschoren(), "danach geschoren");
        h.assertFalse(bock.isShearable(null, schere, h.getLevel(), bock.blockPosition()), "geschoren nicht nochmal scheren");
        bock.discard();
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void zahmeZaehlenNicht(final GameTestHelper h)
    {
        final BlockPos mitte = h.absolutePos(BlockPos.ZERO);
        final Moosbock bock = h.spawn(FremdeEntities.MOOSBOCK.get(), new BlockPos(1, 2, 1));
        final Aschkraehe kraehe = h.spawn(FremdeEntities.ASCHKRAEHEN.get(), new BlockPos(2, 2, 2));
        final int vorher = Spawner.anzahlNahe(h.getLevel(), mitte);
        bock.zaehmversuch(true);
        final Player spieler = h.makeMockPlayer(GameType.SURVIVAL);
        kraehe.zaehmversuch(spieler, true);
        h.assertTrue(bock.zahm() && !bock.wild() && bock.isPersistenceRequired(), "Bock zahm und bleibt");
        h.assertTrue(kraehe.zahm() && spieler.getUUID().equals(kraehe.besitzer()), "Kraehe gehoert dem Spieler");
        h.assertFalse(kraehe.canAttack(spieler), "zahme Kraehe greift ihren Besitzer nie an");
        h.assertTrue(kraehe.isAlliedTo(spieler), "Besitzer ist Verbuendeter (Schwarm-Alarm laesst sie aus)");
        h.assertTrue(Spawner.anzahlNahe(h.getLevel(), mitte) == vorher - 2, "Zahme zaehlen nicht fuer das Cap");
        h.assertFalse(bock.removeWhenFarAway(200) || kraehe.removeWhenFarAway(200), "Zahme despawnen nicht");
        bock.discard();
        kraehe.discard();
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void kraeheBringtMit(final GameTestHelper h)
    {
        final Aschkraehe kraehe = h.spawn(FremdeEntities.ASCHKRAEHEN.get(), new BlockPos(1, 2, 1));
        final ItemStack geschenk = kraehe.mitbringselWuerfeln(h.getLevel());
        h.assertFalse(geschenk.isEmpty(), "Mitbringsel-Tabelle liefert etwas");
        kraehe.discard();
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void kraehePluendert(final GameTestHelper h)
    {
        final ServerLevel level = h.getLevel();
        final BlockPos feld = hoch(h, 1, 1);
        level.setBlockAndUpdate(feld.below(), Blocks.FARMLAND.defaultBlockState());
        final CropBlock weizen = (CropBlock) Blocks.WHEAT;
        level.setBlockAndUpdate(feld, weizen.getStateForAge(weizen.getMaxAge()));
        // Zivilisation schuetzt nicht: Werkbank und Lagerfeuer direkt daneben
        final BlockPos werkbank = feld.east(2);
        final BlockPos feuer = feld.west(2);
        level.setBlockAndUpdate(werkbank, Blocks.CRAFTING_TABLE.defaultBlockState());
        level.setBlockAndUpdate(feuer, Blocks.CAMPFIRE.defaultBlockState());
        h.assertTrue(Aschkraehe.pluenderbar(level, feld), "reifer Weizen ist auch in Zivilisation pluenderbar");

        // Vogelscheuche in 6 Bloecken schuetzt das Feld, abgebaut nicht mehr
        final BlockPos scheuche = feld.north(6);
        level.setBlockAndUpdate(scheuche, FremdeItems.VOGELSCHEUCHE.get().defaultBlockState());
        h.assertTrue(VogelscheucheBlock.schuetzt(level, feld), "Vogelscheuche wird gefunden");
        h.assertFalse(Aschkraehe.pluenderbar(level, feld), "Feld bei der Vogelscheuche ist geschuetzt");
        h.assertTrue(VogelscheucheBlock.schuetzt(level, feld.south(Config.VOGELSCHEUCHE_RADIUS.get() - 7)), "innerhalb des Radius geschuetzt");
        h.assertFalse(VogelscheucheBlock.schuetzt(level, scheuche.south(Config.VOGELSCHEUCHE_RADIUS.get() + 2)), "ausserhalb des Radius nicht");
        level.setBlockAndUpdate(scheuche, Blocks.AIR.defaultBlockState());
        h.assertTrue(Aschkraehe.pluenderbar(level, feld), "ohne Vogelscheuche wieder pluenderbar");

        Aschkraehe.pluendere(level, feld);
        final int alter = weizen.getAge(level.getBlockState(feld));
        h.assertTrue(alter == weizen.getMaxAge() - Aschkraehe.ZURUECKSETZEN, "Weizen faellt zurueck, ist " + alter);
        h.assertTrue(level.getBlockState(feld).is(Blocks.WHEAT), "Pflanze bleibt stehen");
        h.assertFalse(Aschkraehe.pluenderbar(level, feld), "unreif nicht mehr pluenderbar");
        for (final BlockPos p : List.of(feld, feld.below(), werkbank, feuer))
        {
            level.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
        }
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void sporenbeutelDuengt(final GameTestHelper h)
    {
        final BlockPos feld = hoch(h, 3, 1);
        final CropBlock weizen = (CropBlock) Blocks.WHEAT;
        h.getLevel().setBlockAndUpdate(feld.below(), Blocks.FARMLAND.defaultBlockState());
        h.getLevel().setBlockAndUpdate(feld, weizen.getStateForAge(0));
        h.getLevel().setBlockAndUpdate(feld.east(3).below(), Blocks.FARMLAND.defaultBlockState());
        h.getLevel().setBlockAndUpdate(feld.east(3), weizen.getStateForAge(0));
        final int n = Sporenbeutel.duenge(h.getLevel(), feld.below());
        h.assertTrue(n == 1, "nur die Pflanze im Umkreis 2 wird geduengt, waren " + n);
        h.assertTrue(weizen.getAge(h.getLevel().getBlockState(feld)) > 0, "Weizen ist gewachsen");
        h.assertTrue(weizen.getAge(h.getLevel().getBlockState(feld.east(3))) == 0, "ausserhalb bleibt unveraendert");
        for (final BlockPos p : List.of(feld, feld.below(), feld.east(3), feld.east(3).below()))
        {
            h.getLevel().setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
        }
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void knochensammlerFuelltNest(final GameTestHelper h)
    {
        final BlockPos nest = hoch(h, 5, 1);
        h.getLevel().setBlockAndUpdate(nest, FremdeItems.KNOCHENHORT.get().defaultBlockState());
        final Knochensammler k = h.spawn(FremdeEntities.KNOCHENSAMMLER.get(), new BlockPos(1, 2, 1));
        k.setzeNest(nest);
        k.beute().add(new ItemStack(Items.BONE, 5));
        k.beute().add(new ItemStack(Items.IRON_INGOT, 2));
        k.beute().add(new ItemStack(Items.BONE, 3));
        h.assertTrue(k.ablegen(), "Nest gefunden");
        h.assertTrue(k.beute().isEmpty(), "alles abgelegt");
        final KnochenhortBlockEntity hort = (KnochenhortBlockEntity) h.getLevel().getBlockEntity(nest);
        h.assertTrue(hort != null && hort.countItem(Items.BONE) == 8 && hort.countItem(Items.IRON_INGOT) == 2, "Beute im Hort");
        // Leeren laesst den Hort zerfallen
        hort.clearContent();
        hort.stopOpen(h.makeMockPlayer(GameType.SURVIVAL));
        h.assertTrue(h.getLevel().getBlockState(nest).isAir(), "leerer Hort zerfaellt");
        h.assertFalse(k.ablegen(), "ohne Hort kein Ablegen");
        h.assertTrue(k.nest() == null, "Nest vergessen");
        k.discard();
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void hortBleibtNichtNebeneinander(final GameTestHelper h)
    {
        final BlockPos nest = hoch(h, 7, 1);
        h.getLevel().setBlockAndUpdate(nest, FremdeItems.KNOCHENHORT.get().defaultBlockState());
        h.assertTrue(Knochensammler.hortInNaehe(h.getLevel(), nest.east(10), Knochensammler.HORT_ABSTAND), "Hort in 10 Bloecken wird erkannt");
        h.getLevel().setBlockAndUpdate(nest, Blocks.AIR.defaultBlockState());
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void irrlichtFuehrtZumVersteck(final GameTestHelper h)
    {
        final BlockPos ziel = hoch(h, 1, 4);
        h.getLevel().setBlockAndUpdate(ziel.below(), Blocks.STONE.defaultBlockState());
        final Irrlicht licht = h.spawn(FremdeEntities.IRRLICHT.get(), new BlockPos(1, 3, 1));
        licht.setzeVariante(Irrlicht.BLAU);
        licht.setzeZiel(ziel);
        licht.ankommen(h.getLevel(), h.makeMockPlayer(GameType.SURVIVAL));
        h.assertTrue(licht.isRemoved(), "Irrlicht verlischt am Ziel");
        h.assertTrue(h.getLevel().getBlockEntity(ziel) instanceof ChestBlockEntity kiste && kiste.getLootTable() != null,
                "am Ziel steht eine Kiste mit Loot-Tabelle");
        h.getLevel().setBlockAndUpdate(ziel, Blocks.AIR.defaultBlockState());
        h.getLevel().setBlockAndUpdate(ziel.below(), Blocks.AIR.defaultBlockState());
        h.succeed();
    }

    /**
     * Eigener Batch auf eigener Plattform ganz oben: Der Hinterhalt steht auf der Hoehenkarte. Neben anderen Tests waere das deren Plattform,
     * weit ueber dem Ziel, und deren Aufraeumen naehme die Feinde mit.
     */
    @GameTest(template = TEMPLATE, batch = "welle1_hinterhalt", timeoutTicks = 200)
    public static void rotesIrrlichtFuehrtInDenHinterhalt(final GameTestHelper h)
    {
        final BlockPos ziel = plattform(h, 366, Blocks.STONE, 10, 5, false);
        sobaldGeladen(h, ziel, 12, () -> {
            // Die Testwelt liegt im Heimatland: Dort lauert nur, was schon bis Ring 0 gewandert ist
            final var dornling = WesenRegister.get(Fremde.id("dornling"));
            Front.setze(h.getLevel().getServer(), dornling, 1);
            h.assertTrue(Irrlicht.hinterhaltFeinde(h.getLevel(), 0).stream().noneMatch(d -> d == dornling), "Heimatland: kein Hinterhalt vor der Wanderung");
            Front.setze(h.getLevel().getServer(), dornling, 0);
            final Irrlicht licht = setze(h, FremdeEntities.IRRLICHT.get(), ziel.above());
            licht.setzeVariante(Irrlicht.ROT);
            licht.setzeZiel(ziel);
            licht.ankommen(h.getLevel(), null);
            // Der Hinterhalt waehlt zufaellig eine feindliche Art, deren Front hierher reicht (seit Welle 2 nicht nur Dornlinge)
            final int feinde = h.getLevel().getEntitiesOfClass(Mob.class, new AABB(ziel).inflate(12, 5, 12),
                    e -> e instanceof FremdWesen && e.getType() != FremdeEntities.IRRLICHT.get()).size();
            Front.setze(h.getLevel().getServer(), dornling, 1);
            h.assertTrue(feinde >= 2, "Hinterhalt aus mindestens 2 feindlichen Wesen, waren " + feinde);
            abbauen(h, ziel, 10, 5);
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE)
    public static void lootUndSoundsVorhanden(final GameTestHelper h)
    {
        final var registries = h.getLevel().getServer().reloadableRegistries();
        for (final String pfad : List.of("entities/moosbock", "entities/dornling", "entities/distelhase", "entities/aschkraehen", "entities/pilzling",
                "entities/knochensammler", "gameplay/kraehen_mitbringsel", "hort/knochensammler", "versteck/ring_1", "versteck/ring_2",
                "versteck/ring_3", "versteck/ring_4", "blocks/vogelscheuche"))
        {
            final LootTable t = registries.getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Fremde.id(pfad)));
            h.assertTrue(t != LootTable.EMPTY, "Loot-Tabelle fehlt: " + pfad);
        }
        h.assertTrue(FremdeSounds.SOUNDS.getEntries().size() >= 24, "Sounds registriert");
        h.assertTrue(h.getLevel().getRecipeManager().byKey(Fremde.id("vogelscheuche")).isPresent(), "Rezept Vogelscheuche");
        h.assertTrue(FremdeEntities.MOOSBOCK.get().getDefaultLootTable().location().equals(Fremde.id("entities/moosbock")), "Loot-Pfad Moosbock");
        h.succeed();
    }
}
