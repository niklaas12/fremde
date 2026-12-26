package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.bestiarium.Art;
import fantasyserver.fremde.bestiarium.Bestiarium;
import fantasyserver.fremde.bestiarium.BestiariumWissen;
import fantasyserver.fremde.entity.Aschkraehe;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Flusskiesler;
import fantasyserver.fremde.entity.Irrlicht;
import fantasyserver.fremde.entity.Mondhirsch;
import fantasyserver.fremde.entity.Moosbock;
import fantasyserver.fremde.entity.Strohwaechter;
import fantasyserver.fremde.entity.Varianten;
import fantasyserver.fremde.inhalt.FremdeEffekte;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.Flusskiesel;
import fantasyserver.fremde.inhalt.VogelscheucheBlock;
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
import fantasyserver.fremde.wesen.Zurueckdraengen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static fantasyserver.fremde.test.TestHilfe.kreativer;

/**
 * M10: Seltene Arten (docs/fremde/03-bestiarium.md, Abschnitte 2 und 5).
 */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class SeltenTests
{
    private static final String TEMPLATE = "leer";

    private static BlockPos hoch(final GameTestHelper h, final int x, final int z)
    {
        return h.absolutePos(new BlockPos(x, 0, z)).above(90);
    }

    private static ServerPlayer spieler(final GameTestHelper h, final BlockPos pos)
    {
        final ServerPlayer s = kreativer(h);
        s.teleportTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        Bestiarium.wissen(s).leeren();
        Bestiarium.wissen(s).setzeBuchErhalten(true);
        s.getInventory().clearContent();
        s.removeAllEffects();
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

    private static void ende(final GameTestHelper h, final ServerPlayer s, final Mob... wesen)
    {
        for (final Mob m : wesen)
        {
            if (m != null)
            {
                m.discard();
            }
        }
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

    private static Holder<Biome> biom(final GameTestHelper h, final ResourceKey<Biome> key)
    {
        return h.getLevel().registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(key);
    }

    @GameTest(template = TEMPLATE)
    public static void datapackVollstaendig(final GameTestHelper h)
    {
        h.assertTrue(SeltenRegister.alle().size() == TestHilfe.dateien(h, "selten"), "Alle verborgenen und legendaeren Arten geladen, sind " + SeltenRegister.alle().size());
        for (final String n : List.of("strohwaechter", "nebelkroete", "flusskiesler"))
        {
            h.assertFalse(selten(n).legendaer(), n + " ist verborgen");
        }
        h.assertTrue(selten("mondhirsch").legendaer(), "Mondhirsch ist legendaer");
        final ServerLevel level = h.getLevel();
        for (final String t : List.of("entities/silberbock", "entities/bluetendornling", "entities/weisse_kraehe", "entities/glimmpilzling",
                "entities/strohwaechter", "entities/nebelkroete", "entities/flusskiesler", "entities/mondhirsch", "gameplay/flusskiesel",
                "gameplay/kraehen_mitbringsel_weiss", "versteck/gruen", "blocks/strohwaechterkopf", "blocks/glimmsporen"))
        {
            final LootTable tabelle = level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Fremde.id(t)));
            h.assertTrue(tabelle != LootTable.EMPTY, "Loot-Tabelle fehlt: " + t);
        }
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void variantenWuerfeln(final GameTestHelper h)
    {
        final WesenDefinition bock = WesenRegister.get(Fremde.id("moosbock"));
        h.assertTrue("silberbock".equals(Varianten.waehle(bock, "sommer", 0.005)), "Wurf unter 1 % = Silberbock");
        h.assertTrue(Varianten.waehle(bock, "sommer", 0.5).isEmpty(), "Wurf 50 % = Grundform");
        final WesenDefinition dorn = WesenRegister.get(Fremde.id("dornling"));
        h.assertTrue("bluetendornling".equals(Varianten.waehle(dorn, "fruehling", 0.005)), "Bluetendornling im Fruehling");
        h.assertTrue(Varianten.waehle(dorn, "sommer", 0.005).isEmpty(), "kein Bluetendornling im Sommer");
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void varianteAmWesen(final GameTestHelper h)
    {
        final BlockPos pos = hoch(h, 1, 1);
        final ServerLevel level = h.getLevel();
        final Moosbock bock = (Moosbock) wesen(h, FremdeEntities.MOOSBOCK.get(), pos);
        bock.setzeVariante(Moosbock.SILBERBOCK);
        h.assertTrue(bock.getLootTable().location().equals(Fremde.id("entities/silberbock")), "eigene Loot-Tabelle");
        final List<ItemStack> schur = bock.onSheared(null, new ItemStack(Items.SHEARS), level, bock.blockPosition());
        h.assertTrue(schur.stream().anyMatch(s -> s.is(FremdeItems.SILBERMOOS.get())), "Scheren gibt Silbermoos");
        final CompoundTag tag = new CompoundTag();
        bock.saveWithoutId(tag);
        final Moosbock kopie = FremdeEntities.MOOSBOCK.get().create(level);
        kopie.load(tag);
        h.assertTrue(Moosbock.SILBERBOCK.equals(kopie.variante()), "Variante gespeichert");
        final Art art = Art.von(bock);
        h.assertTrue(art != null && art.id().equals(Fremde.id("silberbock")) && art.seltenheit() == Art.SELTEN && art.familie().equals(Fremde.id("hufwild")) && art.ring() == 1,
                "Bestiarium-Eintrag der seltenen Art: " + art);

        final Irrlicht licht = (Irrlicht) wesen(h, FremdeEntities.IRRLICHT.get(), pos.east(3));
        licht.setzeVariante(Irrlicht.GRUENES_IRRLICHT);
        h.assertTrue(licht.farbe() == Irrlicht.GRUEN && licht.selten(), "gruenes Irrlicht");
        licht.setzeVariante("");
        h.assertTrue(licht.farbe() == Irrlicht.BLAU && !licht.selten(), "zurueck zur Grundform");
        kopie.discard();
        ende(h, null, bock, licht);
    }

    @GameTest(template = TEMPLATE)
    public static void verborgenBedingungen(final GameTestHelper h)
    {
        final SeltenDefinition stroh = selten("strohwaechter");
        final long daemmerung = 12_500;
        h.assertTrue(Selten.amSpieler(stroh, new Selten.Umstaende(1, Stufe.STILL, 0, "herbst", daemmerung, 3)) == Selten.Grund.JA, "passt");
        h.assertTrue(Selten.amSpieler(stroh, new Selten.Umstaende(2, Stufe.STILL, 0, "herbst", daemmerung, 3)) == Selten.Grund.RING, "Ring");
        h.assertTrue(Selten.amSpieler(stroh, new Selten.Umstaende(1, Stufe.STILL, 0, "winter", daemmerung, 3)) == Selten.Grund.SAISON, "Saison");
        h.assertTrue(Selten.amSpieler(stroh, new Selten.Umstaende(1, Stufe.STILL, 0, "herbst", 6_000, 3)) == Selten.Grund.ZEIT, "Mittag");
        h.assertTrue(Selten.amSpieler(stroh, new Selten.Umstaende(1, Stufe.WACHSAM, 0, "herbst", daemmerung, 3)) == Selten.Grund.JA, "Wachsam geht");
        h.assertTrue(Selten.amSpieler(stroh, new Selten.Umstaende(1, Stufe.UNRUHIG, 0, "herbst", daemmerung, 3)) == Selten.Grund.UNRUHE,
                "nie in unruhigen Gegenden");
        h.assertTrue(Selten.amSpieler(stroh, new Selten.Umstaende(1, Stufe.STILL, 0.5, "herbst", daemmerung, 3)) == Selten.Grund.BEWOHNT,
                "nie in bewohnten Gegenden");
        h.assertTrue(Selten.amOrt(stroh, biom(h, Biomes.PLAINS), Spawner.Lage.OBERFLAECHE) == Selten.Grund.JA, "Ebene");
        h.assertTrue(Selten.amOrt(stroh, biom(h, Biomes.DESERT), Spawner.Lage.OBERFLAECHE) == Selten.Grund.BIOM, "Wueste");
        h.assertTrue(Selten.amOrt(stroh, biom(h, Biomes.PLAINS), Spawner.Lage.UNTERGRUND) == Selten.Grund.LAGE, "nie unter Tage");

        final SeltenDefinition hirsch = selten("mondhirsch");
        h.assertTrue(Selten.amSpieler(hirsch, new Selten.Umstaende(2, Stufe.STILL, 0, "sommer", 18_000, 0)) == Selten.Grund.JA, "Vollmondnacht");
        h.assertTrue(Selten.amSpieler(hirsch, new Selten.Umstaende(2, Stufe.STILL, 0, "sommer", 18_000, 4)) == Selten.Grund.MOND, "Neumond");
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void legendeAbklingzeit(final GameTestHelper h)
    {
        final var server = h.getLevel().getServer();
        final SeltenDefinition hirsch = selten("mondhirsch");
        final FremdeDaten daten = FremdeDaten.get(server);
        final FremdeDaten.LegendenStand vorher = daten.legende(hirsch.id());
        daten.setzeLegende(hirsch.id(), FremdeDaten.LegendenStand.START);
        h.assertFalse(Selten.neuerTag(server, hirsch, 0.99), "hoher Wurf: nicht unterwegs");
        h.assertTrue(Selten.neuerTag(server, hirsch, 0.01), "niedriger Wurf: unterwegs");
        h.assertTrue(daten.legende(hirsch.id()).unterwegs(), "gespeichert");
        Selten.erschienen(server, hirsch);
        h.assertFalse(daten.legende(hirsch.id()).unterwegs(), "nach dem Erscheinen nicht mehr unterwegs");
        h.assertTrue(daten.legende(hirsch.id()).abklingBis() == daten.spieltag() + 20, "20 Spieltage Abklingzeit");
        h.assertFalse(Selten.neuerTag(server, hirsch, 0.0), "waehrend der Abklingzeit nie");
        daten.setzeLegende(hirsch.id(), vorher);
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void mondhirschSegen(final GameTestHelper h)
    {
        final BlockPos pos = hoch(h, 3, 1);
        final ServerPlayer s = spieler(h, pos);
        final Mondhirsch hirsch = (Mondhirsch) wesen(h, FremdeEntities.MONDHIRSCH.get(), pos.east(3));
        h.assertTrue(hirsch.segne(s), "erster Segen");
        h.assertTrue(s.hasEffect(FremdeEffekte.MONDSEGEN) && s.hasEffect(MobEffects.NIGHT_VISION), "Mondsegen und Nachtsicht");
        h.assertTrue(s.getLuck() >= 1, "Glueck");
        h.assertFalse(hirsch.segne(s), "nur einmal je Erscheinen");
        h.assertTrue(s.getInventory().countItem(FremdeItems.MONDSPLITTER.get()) == 1, "genau ein Mondsplitter");
        h.assertTrue(Bestiarium.wissen(s).stufe(Fremde.id("mondhirsch")) == BestiariumWissen.ERFORSCHT, "beruehrt = erforscht");
        ende(h, s, hirsch);
    }

    @GameTest(template = TEMPLATE)
    public static void mondhirschErlegt(final GameTestHelper h)
    {
        final BlockPos pos = hoch(h, 5, 1);
        final ServerLevel level = h.getLevel();
        final ServerPlayer s = spieler(h, pos);
        final Mondhirsch hirsch = (Mondhirsch) wesen(h, FremdeEntities.MONDHIRSCH.get(), pos.east(3));
        final long region = Unruhe.region(hirsch.blockPosition());
        UnruheDaten.get(level.getServer()).setze(region, 0, FremdeDaten.get(level.getServer()).aktiveTicks());
        hirsch.die(s.damageSources().playerAttack(s));
        h.assertTrue(FremdeDaten.get(level.getServer()).verwirkt(Fremde.id("mondhirsch"), s.getUUID()), "kehrt fuer diesen Spieler nie wieder");
        h.assertTrue(Unruhe.stufe(level.getServer(), hirsch.blockPosition()) == Stufe.ERWACHT, "Region erwacht");
        UnruheDaten.get(level.getServer()).setze(region, 0, FremdeDaten.get(level.getServer()).aktiveTicks());
        ende(h, s, hirsch);
    }

    @GameTest(template = TEMPLATE)
    public static void unbemerktUndFriedlich(final GameTestHelper h)
    {
        final BlockPos pos = hoch(h, 7, 1);
        final ServerPlayer s = spieler(h, pos);
        final Mob dorn = wesen(h, FremdeEntities.DORNLING.get(), pos.east(3));
        dorn.setTarget(s);
        h.assertTrue(dorn.getTarget() == s, "ohne Trank: greift an");
        dorn.setTarget(null);
        s.addEffect(new MobEffectInstance(FremdeEffekte.UNBEMERKT, 600));
        dorn.setTarget(s);
        h.assertTrue(dorn.getTarget() == null, "unbemerkt: kein Ziel");
        dorn.setLastHurtByMob(s);
        dorn.setTarget(s);
        h.assertTrue(dorn.getTarget() == s, "wer angreift, wird bemerkt");
        final ItemStack seltsam = PotionContents.createItemStack(Items.POTION, Potions.AWKWARD);
        final ItemStack druese = new ItemStack(FremdeItems.NEBELDRUESE.get());
        h.assertTrue(h.getLevel().potionBrewing().hasMix(seltsam, druese), "Braurezept mit Nebeldruese");
        final ItemStack trank = h.getLevel().potionBrewing().mix(druese, seltsam);
        h.assertTrue(trank.get(net.minecraft.core.component.DataComponents.POTION_CONTENTS).is(FremdeEffekte.UNBEMERKT_TRANK), "ergibt Unbemerkt");
        ende(h, s, dorn);
    }

    @GameTest(template = TEMPLATE)
    public static void flusskieslerFuettern(final GameTestHelper h)
    {
        final BlockPos pos = hoch(h, 9, 1);
        final ServerPlayer s = spieler(h, pos);
        final Flusskiesler kiesler = (Flusskiesler) wesen(h, FremdeEntities.FLUSSKIESLER.get(), pos.east(3));
        final ItemEntity kiesel = kiesler.fuettern(s, true);
        h.assertTrue(kiesel != null && kiesel.getItem().is(FremdeItems.FLUSSKIESEL.get()), "legt einen Flusskiesel ab");
        h.assertTrue(kiesler.zahm(), "gezaehmt");
        h.assertTrue(kiesler.fuettern(s, false) == null, "danach erst nach der Abklingzeit");
        h.assertFalse(Flusskiesel.aufbrechen(h.getLevel(), s).isEmpty(), "Kiesel enthaelt etwas");
        kiesel.discard();
        ende(h, s, kiesler);
    }

    @GameTest(template = TEMPLATE)
    public static void strohwaechterUndKopf(final GameTestHelper h)
    {
        final BlockPos pos = hoch(h, 11, 1);
        final ServerLevel level = h.getLevel();
        final ServerPlayer s = spieler(h, pos.west(6));
        final Strohwaechter stroh = (Strohwaechter) wesen(h, FremdeEntities.STROHWAECHTER.get(), pos);
        final int n = stroh.rufeKraehen(level, s);
        h.assertTrue(n >= 1, "ruft Kraehen, sind " + n);
        final List<Aschkraehe> kraehen = level.getEntitiesOfClass(Aschkraehe.class, stroh.getBoundingBox().inflate(8));
        h.assertTrue(kraehen.stream().allMatch(k -> k.getTarget() == s), "Kraehen greifen den Angreifer an");
        h.assertTrue(stroh.rufeKraehen(level, s) == 0, "Abklingzeit");
        kraehen.forEach(Mob::discard);
        h.assertTrue(Zurueckdraengen.definition(stroh.getType()) == null, "seltene Arten zaehlen nicht fuers Zurueckdraengen");
        h.assertFalse(stroh.wild(), "und nicht fuer die Obergrenzen");

        final BlockPos kopf = pos.south(4);
        level.setBlockAndUpdate(kopf, FremdeItems.STROHWAECHTERKOPF.get().defaultBlockState());
        h.assertTrue(Spawner.spawne(level, FremdeEntities.ASCHKRAEHEN.get(), kopf.east(20).above(2), MobSpawnType.EVENT) == null,
                "keine Aschkraehen im Umkreis des Kopfes");
        h.assertTrue(VogelscheucheBlock.schuetzt(level, kopf.east(40)), "Felder im Umkreis von 48 geschuetzt");
        level.setBlockAndUpdate(kopf, Blocks.AIR.defaultBlockState());
        h.assertFalse(VogelscheucheBlock.schuetzt(level, kopf.east(40)), "ohne Kopf kein Schutz");
        ende(h, s, stroh);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public static void bestiariumSeltene(final GameTestHelper h)
    {
        final List<Art> alle = Art.alle();
        final int bock = alle.indexOf(Art.get(Fremde.id("moosbock")));
        h.assertTrue(alle.get(bock + 1).id().equals(Fremde.id("silberbock")), "Variante direkt nach dem Grundwesen");
        final Art stroh = Art.get(Fremde.id("strohwaechter"));
        h.assertTrue(stroh.seltenheit() == Art.VERBORGEN && stroh.familie().equals(Fremde.id("wandelgewaechse")) && stroh.ring() == 1,
                "verborgene Art in ihrer Familie");
        final Art hirsch = Art.get(Fremde.id("mondhirsch"));
        h.assertTrue(hirsch.seltenheit() == Art.LEGENDAER && hirsch.familie().equals(Fremde.id("hufwild")), "Legende in ihrer Familie");
        // Jede Datei in wesen/ und selten/ ist eine Art, dazu jede Variante, die kein blosser Farbschlag ist
        final int arten = TestHilfe.dateien(h, "wesen") + TestHilfe.dateien(h, "selten")
                + WesenRegister.alle().stream().mapToInt(w -> (int) w.daten().varianten().stream().filter(v -> !v.farbschlag()).count()).sum();
        h.assertTrue(alle.size() == arten, "Jede Art geladen: " + alle.size() + " von " + arten);

        final BlockPos pos = hoch(h, 13, 1);
        TestHilfe.sobaldGeladen(h, pos, 5, () -> {
            final ServerPlayer s = spieler(h, pos);
            final Moosbock silber = (Moosbock) wesen(h, FremdeEntities.MOOSBOCK.get(), pos.east(3));
            silber.setzeVariante(Moosbock.SILBERBOCK);
            Bestiarium.pruefe(s, 1000);
            Bestiarium.pruefe(s, 1030);
            final BestiariumWissen w = Bestiarium.wissen(s);
            h.assertTrue(w.stufe(Fremde.id("silberbock")) == BestiariumWissen.GESICHTET, "Silberbock eingetragen");
            h.assertTrue(w.stufe(Fremde.id("moosbock")) == BestiariumWissen.UNBEKANNT, "nicht als Moosbock");
            h.assertTrue(Bestiarium.daten(s).seiten().size() == arten, "Buch hat eine Seite je Art");
            ende(h, s, silber);
        });
    }
}
