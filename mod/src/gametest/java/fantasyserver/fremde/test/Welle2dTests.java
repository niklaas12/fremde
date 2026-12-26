package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.bestiarium.Art;
import fantasyserver.fremde.bestiarium.Bestiarium;
import fantasyserver.fremde.bestiarium.BestiariumWissen;
import fantasyserver.fremde.entity.Duenenfuchs;
import fantasyserver.fremde.entity.Erzschnecke;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Frostmotte;
import fantasyserver.fremde.entity.Glutfalter;
import fantasyserver.fremde.entity.Haintraeger;
import fantasyserver.fremde.entity.Sandlaeufer;
import fantasyserver.fremde.entity.Varianten;
import fantasyserver.fremde.entity.Variantentraeger;
import fantasyserver.fremde.entity.Wabenhummel;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.HainbluetenBlock;
import fantasyserver.fremde.selten.Selten;
import fantasyserver.fremde.selten.SeltenDefinition;
import fantasyserver.fremde.selten.SeltenRegister;
import fantasyserver.fremde.spawn.Spawner;
import fantasyserver.fremde.unruhe.Stufe;
import fantasyserver.fremde.unruhe.Unruhe;
import fantasyserver.fremde.unruhe.UnruheDaten;
import fantasyserver.fremde.welt.FremdeDaten;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.wesen.WesenRegister;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Map;

import static fantasyserver.fremde.test.TestHilfe.kreativer;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;

/**
 * Welle 2d: seltene Arten der Wildnis (docs/fremde/03-bestiarium.md, Abschnitt 5b).
 */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class Welle2dTests
{
    private static final String TEMPLATE = "leer";

    /** Eigene Hoehe, damit sich die Tests nicht mit anderen Wellen ueberschneiden. */
    private static BlockPos hoch(final GameTestHelper h, final int x, final int z)
    {
        final BlockPos p = h.absolutePos(new BlockPos(x, 0, z)).above(132);
        // Wesen stehen hier einige Bloecke auseinander, je nach Testposition in Nachbarchunks
        TestChunks.laden(h, p, 24);
        return p;
    }

    private static ServerPlayer spieler(final GameTestHelper h, final BlockPos pos)
    {
        final ServerPlayer s = kreativer(h);
        s.teleportTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        Bestiarium.wissen(s).leeren();
        Bestiarium.wissen(s).setzeBuchErhalten(true);
        s.getInventory().clearContent();
        return s;
    }

    private static Mob wesen(final GameTestHelper h, final EntityType<?> typ, final BlockPos pos)
    {
        final Mob m = Spawner.spawne(h.getLevel(), typ, pos, MobSpawnType.EVENT);
        h.assertTrue(m != null, "Wesen gespawnt: " + typ);
        m.setNoAi(true);
        m.setNoGravity(true);
        return m;
    }

    private static void ende(final GameTestHelper h, final ServerPlayer s, final BlockPos mitte, final Mob... wesen)
    {
        for (final Mob m : wesen)
        {
            if (m != null)
            {
                m.discard();
            }
        }
        h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(mitte).inflate(8)).forEach(ItemEntity::discard);
        if (s != null)
        {
            Bestiarium.abgemeldet(s.getUUID());
            h.getLevel().getServer().getPlayerList().remove(s);
        }
        h.succeed();
    }

    private static SeltenDefinition selten(final String name)
    {
        final SeltenDefinition d = SeltenRegister.get(Fremde.id(name));
        if (d == null)
        {
            throw new IllegalStateException("seltene Art fehlt im Datapack: " + name);
        }
        return d;
    }

    @GameTest(template = TEMPLATE)
    public static void datenVollstaendig(final GameTestHelper h)
    {
        final Map<String, String> varianten = Map.of("frostwolf", "nordlichtwolf", "wabenhummel", "koeniginhummel", "erzschnecke", "kristallschnecke",
                "glutfalter", "sternfalter", "steinschild", "moosschild");
        varianten.forEach((wesen, var) -> {
            final WesenDefinition def = WesenRegister.get(Fremde.id(wesen));
            h.assertTrue(def.daten().varianten().stream().anyMatch(v -> v.id().equals(var)), var + " als seltene Art von " + wesen);
        });
        h.assertFalse(selten("duenenfuchs").legendaer(), "Duenenfuchs verborgen");
        h.assertFalse(selten("frostmotte").legendaer(), "Frostmotte verborgen");
        h.assertTrue(selten("haintraeger").legendaer() && "regen".equals(selten("haintraeger").daten().wetter()), "Haintraeger legendaer, bei Regen");
        final Map<String, String> familien = Map.of("nordlichtwolf", "wolfsartige", "koeniginhummel", "kerfe", "kristallschnecke", "tiefenwesen",
                "sternfalter", "kerfe", "moosschild", "kolosse", "duenenfuchs", "wolfsartige", "frostmotte", "kerfe", "haintraeger", "kolosse");
        familien.forEach((art, familie) -> {
            final Art a = Art.get(Fremde.id(art));
            h.assertTrue(a != null && a.familie().equals(Fremde.id(familie)), art + " gehoert zu " + familie);
        });
        final ServerLevel level = h.getLevel();
        for (final String t : List.of("entities/nordlichtwolf", "entities/koeniginhummel", "entities/kristallschnecke", "entities/sternfalter",
                "entities/moosschild", "entities/duenenfuchs", "entities/frostmotte", "entities/haintraeger", "gameplay/duenenfuchs_fund",
                "blocks/reiflaterne", "blocks/hainbluete"))
        {
            h.assertTrue(level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Fremde.id(t))) != LootTable.EMPTY,
                    "Loot-Tabelle fehlt: " + t);
        }
        h.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 400)
    public static void selteneArtenVerhalten(final GameTestHelper h)
    {
        final BlockPos pos = hoch(h, 1, 1);
        sobaldGeladen(h, pos, 24, () -> {
            final ServerLevel level = h.getLevel();
            final WesenDefinition wolf = WesenRegister.get(Fremde.id("frostwolf"));
            h.assertTrue("nordlichtwolf".equals(Varianten.waehle(wolf, "winter", 0.005)), "Nordlichtwolf im Winter");
            h.assertTrue(Varianten.waehle(wolf, "sommer", 0.005).isEmpty(), "kein Nordlichtwolf im Sommer");
            final Mob nordlicht = wesen(h, FremdeEntities.FROSTWOLF.get(), pos);
            ((Variantentraeger) nordlicht).setzeVariante("nordlichtwolf");
            h.assertTrue(nordlicht.getLootTable().location().equals(Fremde.id("entities/nordlichtwolf")), "Nordlichtwolf mit eigener Beute");

            final Wabenhummel koenigin = (Wabenhummel) wesen(h, FremdeEntities.WABENHUMMEL.get(), pos.east(2));
            koenigin.setzeVariante(Wabenhummel.KOENIGINHUMMEL);
            h.assertTrue(koenigin.fuettern(), "gefuettert");
            h.assertFalse(level.getEntitiesOfClass(ItemEntity.class, koenigin.getBoundingBox().inflate(2), e -> e.getItem().is(FremdeItems.GELEE_ROYALE.get())).isEmpty(),
                    "Koeniginhummel gibt Gelee royale");

            final Glutfalter stern = (Glutfalter) wesen(h, FremdeEntities.GLUTFALTER.get(), pos.east(4).above(2));
            stern.setzeVariante(Glutfalter.STERNFALTER);
            level.setBlockAndUpdate(stern.blockPosition().below(2), Blocks.SAND.defaultBlockState());
            h.assertTrue(stern.glutSetzen(level) == null, "Sternfalter setzt kein Glutfeuer");

            final BlockPos erz = pos.south(6);
            level.setBlockAndUpdate(erz.east(2), Blocks.IRON_ORE.defaultBlockState());
            level.setBlockAndUpdate(erz.east(6), Blocks.DIAMOND_ORE.defaultBlockState());
            final Erzschnecke normal = (Erzschnecke) wesen(h, FremdeEntities.ERZSCHNECKE.get(), erz);
            final Erzschnecke kristall = (Erzschnecke) wesen(h, FremdeEntities.ERZSCHNECKE.get(), erz);
            kristall.setzeVariante(Erzschnecke.KRISTALLSCHNECKE);
            h.assertTrue(normal.naechsteAder().map(erz.east(2)::equals).orElse(false), "Erzschnecke zeigt zum naechsten Erz");
            h.assertTrue(kristall.naechsteAder().map(erz.east(6)::equals).orElse(false), "Kristallschnecke zeigt zum Diamanten");
            level.setBlockAndUpdate(erz.east(2), Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(erz.east(6), Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(stern.blockPosition().below(2), Blocks.AIR.defaultBlockState());
            ende(h, null, pos, nordlicht, koenigin, stern, normal, kristall);
        });
    }

    @GameTest(template = TEMPLATE)
    public static void wetterBedingung(final GameTestHelper h)
    {
        final SeltenDefinition hain = selten("haintraeger");
        h.assertTrue(Selten.amSpieler(hain, new Selten.Umstaende(2, Stufe.STILL, 0, "sommer", 6_000, 3, true)) == Selten.Grund.JA, "Regen am Tag");
        h.assertTrue(Selten.amSpieler(hain, new Selten.Umstaende(3, Stufe.STILL, 0, "sommer", 6_000, 3, true)) == Selten.Grund.JA, "auch Ring 3");
        h.assertTrue(Selten.amSpieler(hain, new Selten.Umstaende(2, Stufe.STILL, 0, "sommer", 6_000, 3, false)) == Selten.Grund.WETTER, "ohne Regen nicht");
        h.assertTrue(Selten.amSpieler(hain, new Selten.Umstaende(2, Stufe.STILL, 0, "sommer", 18_000, 3, true)) == Selten.Grund.ZEIT, "nachts nicht");
        h.assertTrue(Selten.amSpieler(selten("frostmotte"), new Selten.Umstaende(2, Stufe.STILL, 0, "sommer", 18_000, 3)) == Selten.Grund.SAISON,
                "Frostmotte nur im Winter");
        h.assertTrue(Selten.amSpieler(selten("duenenfuchs"), new Selten.Umstaende(2, Stufe.STILL, 0, "sommer", 18_000, 3)) == Selten.Grund.JA,
                "Duenenfuchs nachts");
        h.succeed();
    }

    /** Eigener Batch und erst, wenn alles geladen ist: Im Nachbarchunk findet die Umkreissuche den frisch gesetzten Sandlaeufer sonst nicht. */
    @GameTest(template = TEMPLATE, batch = "welle2d_lauschen", timeoutTicks = 200)
    public static void duenenfuchsLauschtUndGraebt(final GameTestHelper h)
    {
        final BlockPos pos = hoch(h, 4, 4);
        sobaldGeladen(h, pos, 24, () -> duenenfuchsPruefen(h, pos));
    }

    private static void duenenfuchsPruefen(final GameTestHelper h, final BlockPos pos)
    {
        final ServerLevel level = h.getLevel();
        final ServerPlayer s = spieler(h, pos);
        final Duenenfuchs fuchs = (Duenenfuchs) wesen(h, FremdeEntities.DUENENFUCHS.get(), pos.east(2));
        h.assertFalse(fuchs.wild(), "zaehlt nicht fuer Obergrenzen");
        fuchs.zaehmversuch(s, true);
        h.assertTrue(fuchs.isTame() && fuchs.zahm(), "gezaehmt");
        h.assertTrue(Bestiarium.wissen(s).stufe(Fremde.id("duenenfuchs")) == BestiariumWissen.ERFORSCHT, "gezaehmt = erforscht");
        // Nur das naehere Umfeld: In der ganzen Region (128 Bloecke) leben die seltenen Arten anderer Tests
        h.assertFalse(Selten.seltenesImUmkreis(level, fuchs.blockPosition(), 6), "zahmer Fuchs sperrt die Region nicht");
        final Sandlaeufer laeufer = (Sandlaeufer) wesen(h, FremdeEntities.SANDLAEUFER.get(), pos.east(8));
        laeufer.eingraben();
        final int gehoert = fuchs.lauschen();
        h.assertTrue(gehoert == 1, "hoert den eingegrabenen Sandlaeufer, gehoert: " + gehoert);
        h.assertTrue(laeufer.hasEffect(MobEffects.GLOWING), "Sandlaeufer leuchtet auf");
        h.assertFalse(fuchs.graben(level).isEmpty(), "graebt ein Fundstueck aus");
        ende(h, s, pos, fuchs, laeufer);
    }

    @GameTest(template = TEMPLATE)
    public static void frostmotteUndReiflaterne(final GameTestHelper h)
    {
        final BlockPos pos = hoch(h, 8, 1);
        final ServerLevel level = h.getLevel();
        final BlockPos laterne = pos.east(5);
        level.setBlockAndUpdate(laterne.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(laterne, FremdeItems.REIFLATERNE.get().defaultBlockState());
        h.assertTrue(level.getBlockState(laterne).getLightEmission(level, laterne) == 11, "Reiflaterne leuchtet mit Stufe 11");
        final Frostmotte motte = (Frostmotte) wesen(h, FremdeEntities.FROSTMOTTE.get(), pos);
        h.assertTrue(laterne.equals(motte.sucheLicht()), "Frostmotte findet die Laterne");
        h.assertFalse(motte.wild(), "zaehlt nicht fuer Obergrenzen");
        level.setBlockAndUpdate(laterne, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(laterne.below(), Blocks.AIR.defaultBlockState());
        h.assertTrue(motte.sucheLicht() == null, "ohne Licht kein Ziel");
        ende(h, null, pos, motte);
    }

    @GameTest(template = TEMPLATE)
    public static void haintraegerPflueckenUndErlegen(final GameTestHelper h)
    {
        final BlockPos pos = hoch(h, 1, 10);
        final ServerLevel level = h.getLevel();
        final ServerPlayer s = spieler(h, pos);
        final Haintraeger hain = (Haintraeger) wesen(h, FremdeEntities.HAINTRAEGER.get(), pos.east(4));
        h.assertTrue(hain.pfluecken(s), "erste Bluete");
        h.assertFalse(hain.pfluecken(s), "nur einmal je Erscheinen");
        h.assertTrue(s.getInventory().countItem(FremdeItems.HAINBLUETE_ITEM.get()) == 1, "genau eine Hainbluete");
        h.assertTrue(Bestiarium.wissen(s).stufe(Fremde.id("haintraeger")) == BestiariumWissen.ERFORSCHT, "gepflueckt = erforscht");
        final float leben = hain.getHealth();
        final DamageSource pfeil = new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DamageTypes.ARROW));
        h.assertFalse(hain.hurt(pfeil, 10f), "Pfeile prallen ab");
        h.assertTrue(hain.getHealth() == leben, "kein Schaden durch Pfeile");
        final long region = Unruhe.region(hain.blockPosition());
        UnruheDaten.get(level.getServer()).setze(region, 0, FremdeDaten.get(level.getServer()).aktiveTicks());
        hain.die(s.damageSources().playerAttack(s));
        h.assertTrue(FremdeDaten.get(level.getServer()).verwirkt(Fremde.id("haintraeger"), s.getUUID()), "kehrt fuer diesen Spieler nie wieder");
        h.assertTrue(Unruhe.stufe(level.getServer(), hain.blockPosition()) == Stufe.ERWACHT, "Region erwacht");
        UnruheDaten.get(level.getServer()).setze(region, 0, FremdeDaten.get(level.getServer()).aktiveTicks());
        ende(h, s, pos, hain);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public static void hainblueteFoerdertWachstum(final GameTestHelper h)
    {
        final BlockPos pos = hoch(h, 10, 10);
        final ServerLevel level = h.getLevel();
        final BlockPos feld = pos.east(2);
        level.setBlockAndUpdate(pos.below(), Blocks.GRASS_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(pos, FremdeItems.HAINBLUETE.get().defaultBlockState());
        level.setBlockAndUpdate(feld.below(), Blocks.FARMLAND.defaultBlockState());
        level.setBlockAndUpdate(feld, Blocks.WHEAT.defaultBlockState());
        h.assertTrue(level.getBlockState(pos).is(FremdeItems.HAINBLUETE.get()), "Hainbluete steht auf Gras");
        int gefoerdert = 0;
        for (int i = 0; i < 400 && level.getBlockState(feld).getValue(CropBlock.AGE) == 0; i++)
        {
            gefoerdert += HainbluetenBlock.foerdern(level, pos, level.getRandom());
        }
        h.assertTrue(gefoerdert > 0, "Weizen in Reichweite wird gefoerdert");
        h.assertTrue(level.getBlockState(feld).getValue(CropBlock.AGE) > 0, "Weizen ist gewachsen");
        for (final BlockPos p : List.of(pos, pos.below(), feld, feld.below()))
        {
            level.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
        }
        h.succeed();
    }
}
