package fantasyserver.fremde.test;

import fantasyserver.fremde.Config;
import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.Dornenkoenigin;
import fantasyserver.fremde.entity.Dornenranke;
import fantasyserver.fremde.entity.Dornling;
import fantasyserver.fremde.entity.Eisnetz;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Fremdfuerst;
import fantasyserver.fremde.entity.Frostwolf;
import fantasyserver.fremde.entity.Glutwurm;
import fantasyserver.fremde.entity.Kraehenfuerst;
import fantasyserver.fremde.entity.Leitwolf;
import fantasyserver.fremde.fuerst.Fuersten;
import fantasyserver.fremde.inhalt.FremdeEffekte;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.Fuerstenschatz;
import fantasyserver.fremde.spawn.Spawner;
import fantasyserver.fremde.unruhe.Stufe;
import fantasyserver.fremde.unruhe.UnruheDaten;
import fantasyserver.fremde.welt.FremdeDaten;
import fantasyserver.fremde.wesen.Vorkommen;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.wesen.WesenRegister;
import fantasyserver.fremde.wesen.Zurueckdraengen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Map;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.setze;
import static fantasyserver.fremde.test.TestHilfe.starr;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.weg;

/**
 * Welle 4e: die vier Fremdfuersten, ihr Gefolge und ihre Schaetze (docs/fremde/02-wesen.md, Abschnitt "Fremdfuersten").
 */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class Welle4eTests
{
    private static final String TEMPLATE = "leer";
    /** Eigener Durchlauf: Fuersten sehen weit, und die Kammern wuerden anderen Tests den Himmel verstellen. */
    private static final String BATCH = "fuersten";
    private static final Map<String, String> SAISON = Map.of("dornenkoenigin", "fruehling", "glutwurm", "sommer", "kraehenfuerst", "herbst",
            "leitwolf", "winter");

    private static Holder<Biome> biom(final GameTestHelper h, final ResourceKey<Biome> key)
    {
        return h.getLevel().registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(key);
    }

    private static List<String> kandidaten(final GameTestHelper h, final String saison, final ResourceKey<Biome> biom)
    {
        return Fuersten.kandidaten(saison, biom(h, biom)).stream().map(d -> d.id().getPath()).toList();
    }

    private static void traegt(final ServerPlayer s, final Item item)
    {
        s.setItemInHand(InteractionHand.OFF_HAND, item == null ? ItemStack.EMPTY : new ItemStack(item));
    }

    @GameTest(batch = BATCH, template = TEMPLATE)
    public static void fuerstenDatenUndRegeln(final GameTestHelper h)
    {
        for (final String n : SAISON.keySet())
        {
            final WesenDefinition def = WesenRegister.get(Fremde.id(n));
            h.assertTrue(def != null && Fuersten.istFuerst(def), n + " fehlt oder ist kein Fuerst");
            h.assertTrue(def.pruefe().isEmpty(), n + ": " + def.pruefe());
            h.assertTrue(def.heimatring() == 4 && def.grenze() == 4 && def.wanderzeit() == 0, n + " wandert nicht");
            for (final String saison : WesenDefinition.SAISONS)
            {
                h.assertTrue(Vorkommen.aktiv(def, saison) == saison.equals(SAISON.get(n)), n + " im " + saison);
            }
            h.assertTrue(h.getLevel().getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Fremde.id("entities/" + n)))
                    != LootTable.EMPTY, "Loot-Tabelle fehlt: " + n);
            h.assertFalse(Zurueckdraengen.zaehlt(def, 4, 4), n + ": Kills draengen nicht zurueck");
            for (final Spawner.Lage lage : Spawner.Lage.values())
            {
                h.assertFalse(Spawner.lagePasst(def, Vorkommen.Grund.JA, lage, SAISON.get(n)), n + " kommt nie aus dem normalen Spawner");
            }
        }
        h.assertTrue(kandidaten(h, "fruehling", Biomes.FOREST).equals(List.of("dornenkoenigin")), "Fruehling im Wald");
        h.assertTrue(kandidaten(h, "sommer", Biomes.DESERT).equals(List.of("glutwurm")), "Sommer in der Wueste");
        h.assertTrue(kandidaten(h, "herbst", Biomes.PLAINS).equals(List.of("kraehenfuerst")), "Herbst in der Ebene");
        h.assertTrue(kandidaten(h, "winter", Biomes.SNOWY_PLAINS).equals(List.of("leitwolf")), "Winter im Schnee");
        h.assertTrue(kandidaten(h, "sommer", Biomes.FOREST).isEmpty() && kandidaten(h, "winter", Biomes.DESERT).isEmpty(), "sonst keiner");
        h.succeed();
    }

    @GameTest(batch = BATCH, template = TEMPLATE)
    public static void fuerstenErscheinenNurInErwachterWildnis(final GameTestHelper h)
    {
        h.assertTrue(Fuersten.amSpieler(4, Stufe.ERWACHT, 0, 20, 20) == Fuersten.Grund.JA, "Ring 4, erwacht, unbewohnt, Abklingzeit vorbei");
        h.assertTrue(Fuersten.amSpieler(3, Stufe.ERWACHT, 0, 20, 0) == Fuersten.Grund.RING, "nicht in Ring 3");
        h.assertTrue(Fuersten.amSpieler(4, Stufe.AUFGEWUEHLT, 0, 20, 0) == Fuersten.Grund.UNRUHE, "nicht unter Erwacht");
        h.assertTrue(Fuersten.amSpieler(4, Stufe.ERWACHT, 1, 20, 0) == Fuersten.Grund.BEWOHNT, "nie an bewohnten Orten");
        h.assertTrue(Fuersten.amSpieler(4, Stufe.ERWACHT, 0, 19, 20) == Fuersten.Grund.ABKLINGZEIT, "nicht in der Abklingzeit");
        // Auch der Hinterhalt des roten Irrlichts ruft nie einen. Geprueft an der Auswahl, nicht in der Welt: Dort stehen die Fuersten
        // der Kampftests (Hoehe 96 bis 144) in der Naehe, und die Gerufenen landen auf der hoechsten Plattform der Spalte.
        for (int ring = 0; ring <= 4; ring++)
        {
            h.assertTrue(fantasyserver.fremde.entity.Irrlicht.hinterhaltFeinde(h.getLevel(), ring).stream().noneMatch(Fuersten::istFuerst),
                    "Hinterhalt ruft einen Fuersten in Ring " + ring);
        }
        h.assertTrue(Config.FUERSTEN_AKTIV.get() && Config.FUERSTEN_ABKLING.get() == 10, "Startwerte");
        h.succeed();
    }

    @GameTest(batch = BATCH, template = TEMPLATE)
    public static void fuerstFaelltUndRegionWirdStill(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 210, Blocks.GRASS_BLOCK, 5, 5, true);
        final var server = h.getLevel().getServer();
        final FremdeDaten daten = FremdeDaten.get(server);
        final UnruheDaten unruhe = UnruheDaten.get(server);
        // Eigene, weit entfernte Region: stoert keine anderen Tests
        final long region = UnruheDaten.region(77_001, -77_001);
        unruhe.setze(region, 90, daten.aktiveTicks());
        h.assertFalse(Fuersten.lebtHier(h.getLevel(), p) && h.getLevel().getEntitiesOfClass(Fremdfuerst.class, new AABB(p).inflate(4)).size() > 0, "noch keiner da");
        final Fremdfuerst koenigin = Fuersten.erscheine(h.getLevel(), WesenRegister.get(Fremde.id("dornenkoenigin")), p, region);
        h.assertTrue(koenigin instanceof Dornenkoenigin && koenigin.isAlive(), "erschienen");
        koenigin.setNoAi(true);
        h.assertTrue(koenigin.region() == region, "kennt ihre Region");
        h.assertTrue(Fuersten.lebtHier(h.getLevel(), p), "zweiter in der Naehe gesperrt");
        h.assertTrue(daten.fuerstAbklingBis(region) == daten.spieltag() + Fuersten.ABKLING_ERSCHIENEN, "nach dem Erscheinen gesperrt");
        h.assertFalse(koenigin.removeWhenFarAway(10_000), "despawnt nicht");

        final ServerPlayer s = ueberlebender(h, p.offset(3, 0, 0));
        h.assertTrue(koenigin.rufeGefolge(h.getLevel(), null) > 0, "Gefolge gerufen");
        final List<Mob> gefolge = koenigin.gefolge();
        // An seiner Mindestdauer vorbei
        koenigin.hurt(h.getLevel().damageSources().source(net.minecraft.world.damagesource.DamageTypes.GENERIC_KILL, s), 100_000f);
        h.assertFalse(koenigin.isAlive(), "gefallen");
        h.assertTrue(gefolge.stream().allMatch(Entity::isRemoved), "Gefolge zerstreut sich");
        h.assertTrue(unruhe.eintrag(region) == null || unruhe.eintrag(region).wert() == 0, "Region ist still");
        h.assertTrue(daten.fuerstAbklingBis(region) == daten.spieltag() + 10, "10 Spieltage Abklingzeit");
        final CompoundTag tag = daten.save(new CompoundTag(), h.getLevel().registryAccess());
        h.assertTrue(tag.getList("fuersten", Tag.TAG_COMPOUND).stream().anyMatch(e -> ((CompoundTag) e).getLong("region") == region), "Abklingzeit gespeichert");
        h.assertTrue(h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(p).inflate(5)).stream()
                .anyMatch(i -> i.getItem().is(FremdeItems.DORNENKRONE.get())), "laesst die Dornenkrone fallen");
        daten.setzeFuerstAbkling(region, 0);
        weg(h, s);
        abbauen(h, p, 5, 5);
        h.succeed();
    }

    @GameTest(batch = BATCH, template = TEMPLATE)
    public static void fuerstGefolgeUndPhasen(final GameTestHelper h)
    {
        h.assertTrue(Fremdfuerst.phaseFuer(1f) == 1 && Fremdfuerst.phaseFuer(0.6f) == 2 && Fremdfuerst.phaseFuer(0.3f) == 3, "drei Phasen");
        final BlockPos p = plattform(h, 218, Blocks.GRASS_BLOCK, 6, 5, true);
        final Leitwolf leitwolf = starr(h, FremdeEntities.LEITWOLF.get(), p);
        for (int i = 0; i < 5; i++)
        {
            leitwolf.rufeGefolge(h.getLevel(), null);
            leitwolf.gefolge().forEach(m -> m.setNoAi(true));
        }
        final List<Mob> rudel = leitwolf.gefolge();
        h.assertTrue(rudel.size() == 6, "hoechstens 6 Frostwoelfe: " + rudel.size());
        h.assertTrue(rudel.stream().allMatch(m -> m instanceof Frostwolf w && !w.isBaby() && Fremdfuerst.istGefolge(w)), "erwachsene Frostwoelfe");
        h.assertTrue(rudel.stream().allMatch(m -> m.hasEffect(MobEffects.MOVEMENT_SPEED)), "Rudelruf macht schnell");
        h.assertTrue(leitwolf.isAlliedTo(rudel.get(0)), "schaden einander nicht");
        rudel.get(0).discard();
        h.assertTrue(leitwolf.rufeGefolge(h.getLevel(), null) == 1, "fuellt nur auf");
        leitwolf.weiterziehen();
        h.assertTrue(leitwolf.isRemoved() && rudel.stream().allMatch(Entity::isRemoved), "zieht weiter, das Gefolge auch");
        abbauen(h, p, 6, 5);
        h.succeed();
    }

    @GameTest(batch = BATCH, template = TEMPLATE, timeoutTicks = 200)
    public static void dornenkoeniginRankenUndPflanzen(final GameTestHelper h)
    {
        h.assertTrue(Dornenkoenigin.heilung(0) == 0 && Dornenkoenigin.heilung(3) == 1.5f && Dornenkoenigin.heilung(50) == 4f, "Heilung je Pflanze, gedeckelt");
        final BlockPos p = plattform(h, 226, Blocks.GRASS_BLOCK, 6, 5, true);
        final Dornenkoenigin koenigin = starr(h, FremdeEntities.DORNENKOENIGIN.get(), p.offset(-3, 0, -3));
        final int vorher = koenigin.pflanzen();
        h.getLevel().setBlock(p.offset(-4, 0, -4), Blocks.POPPY.defaultBlockState(), 2);
        h.getLevel().setBlock(p.offset(-5, 0, -4), Blocks.SHORT_GRASS.defaultBlockState(), 2);
        h.getLevel().setBlock(p.offset(-5, 0, -5), Blocks.OAK_LEAVES.defaultBlockState(), 2);
        h.assertTrue(koenigin.pflanzen() == vorher + 2, "Blume und Gras naehren sie, Laub nicht: " + koenigin.pflanzen());

        // Feuer schadet mehr. Ohne Ruestung verglichen: inFire wird von Ruestung gemindert, magic nicht, und Apothic Attributes rechnet Ruestung staerker an
        koenigin.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR).setBaseValue(0);
        koenigin.hurt(h.getLevel().damageSources().inFire(), 8f);
        final float feuer = koenigin.getMaxHealth() - koenigin.getHealth();
        koenigin.setHealth(koenigin.getMaxHealth());
        koenigin.invulnerableTime = 0;
        koenigin.hurt(h.getLevel().damageSources().magic(), 8f);
        h.assertTrue(feuer > koenigin.getMaxHealth() - koenigin.getHealth(), "Feuer schadet mehr: " + feuer);
        koenigin.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR).setBaseValue(6);

        // Die Ranke haelt, sticht und laesst nach 3 Sekunden los
        final Pig schwein = setze(h, EntityType.PIG, p.offset(3, 0, 3));
        final Eisnetz ranke = Eisnetz.fesseln(h.getLevel(), schwein, FremdeEntities.DORNENRANKE.get());
        h.assertTrue(ranke instanceof Dornenranke && Eisnetz.gefesselt(schwein), "gefesselt");
        final boolean[] gestochen = new boolean[1];
        h.succeedWhen(() -> {
            gestochen[0] |= schwein.getHealth() < schwein.getMaxHealth();
            h.assertTrue(ranke.isRemoved(), "haelt noch");
            h.assertTrue(gestochen[0] && ranke.tickCount >= Dornenranke.HALTEDAUER, "sticht und haelt 3 Sekunden: " + ranke.tickCount);
            h.assertFalse(Eisnetz.gefesselt(schwein), "laesst los");
            abbauen(h, p, 6, 5);
        });
    }

    @GameTest(batch = BATCH, template = TEMPLATE)
    public static void glutwurmGraebtUndBrichtAus(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 234, Blocks.SAND, 6, 5, true);
        h.getLevel().setBlock(p.below(2), Blocks.STONE.defaultBlockState(), 2);
        final Glutwurm wurm = starr(h, FremdeEntities.GLUTWURM.get(), p);
        wurm.eingraben(h.getLevel());
        h.assertTrue(wurm.eingegraben() && !wurm.isPickable(), "eingegraben, nicht anzuvisieren");
        h.assertFalse(wurm.hurt(h.getLevel().damageSources().magic(), 50f), "unten unverwundbar");
        final Pig nah = setze(h, EntityType.PIG, p.offset(2, 0, 0));
        final Pig fern = setze(h, EntityType.PIG, p.offset(5, 0, 5));
        h.assertFalse(wurm.doHurtTarget(nah), "beisst unten nicht");
        nah.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 2));
        wurm.ausbrechen(h.getLevel());
        h.assertFalse(wurm.eingegraben(), "oben");
        h.assertTrue(nah.getHealth() < nah.getMaxHealth() && nah.getDeltaMovement().y > 0.5, "schleudert hoch: " + nah.getDeltaMovement());
        h.assertTrue(fern.getHealth() == fern.getMaxHealth(), "nur im Umkreis");
        h.assertTrue(wurm.hurt(h.getLevel().damageSources().magic(), 50f), "oben verwundbar");
        h.assertTrue(wurm.fireImmune(), "feuerfest");
        wurm.discard();
        abbauen(h, p, 6, 5);
        h.getLevel().setBlock(p.below(2), Blocks.AIR.defaultBlockState(), 2);
        h.succeed();
    }

    @GameTest(batch = BATCH, template = TEMPLATE, timeoutTicks = 200)
    public static void kraehenfuerstNebelUndSchwarm(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 278, Blocks.GRASS_BLOCK, 10, 5, true);
        final Kraehenfuerst fuerst = starr(h, FremdeEntities.KRAEHENFUERST.get(), p.offset(-8, 0, -8));
        final Pig schwein = setze(h, EntityType.PIG, p);
        schwein.setNoAi(true);
        h.assertTrue(fuerst.schwarm(h.getLevel(), schwein), "Platz gefunden");
        final double weit = fuerst.distanceTo(schwein);
        h.assertTrue(weit > 2 && weit < 10, "steht wieder beim Ziel: " + weit);
        h.assertTrue(h.getLevel().noCollision(fuerst), "nicht in der Wand");
        final AreaEffectCloud wolke = fuerst.nebel(h.getLevel(), schwein.position());
        h.assertTrue(wolke.isAlive() && wolke.getRadius() == Kraehenfuerst.NEBEL_RADIUS, "Nebel liegt am Ziel");
        h.assertFalse(schwein.hasEffect(MobEffects.BLINDNESS), "wirkt nicht sofort");
        h.succeedWhen(() -> {
            h.assertTrue(schwein.hasEffect(MobEffects.BLINDNESS), "noch nicht blind");
            abbauen(h, p, 10, 5);
        });
    }

    @GameTest(batch = BATCH, template = TEMPLATE)
    public static void leitwolfSchneesturm(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 286, Blocks.SNOW_BLOCK, 7, 5, true);
        final Leitwolf leitwolf = starr(h, FremdeEntities.LEITWOLF.get(), p.offset(-4, 0, -4));
        h.assertFalse(leitwolf.canFreeze(), "friert nicht");
        h.assertFalse(leitwolf.addEffect(new MobEffectInstance(FremdeEffekte.UNTERKUEHLUNG, 100)), "unterkuehlt nicht");
        final ServerPlayer s = ueberlebender(h, p);
        leitwolf.sturm(h.getLevel());
        h.assertTrue(s.hasEffect(FremdeEffekte.UNTERKUEHLUNG) && s.getTicksFrozen() == Leitwolf.FROST_JE_SEKUNDE, "unterkuehlt und friert: " + s.getTicksFrozen());

        // Ein brennendes Lagerfeuer in der Naehe schuetzt
        s.removeAllEffects();
        s.setTicksFrozen(0);
        h.getLevel().setBlock(p.offset(2, 0, 2), Blocks.CAMPFIRE.defaultBlockState(), 2);
        leitwolf.sturm(h.getLevel());
        h.assertTrue(!s.hasEffect(FremdeEffekte.UNTERKUEHLUNG) && s.getTicksFrozen() == 0, "am Lagerfeuer sicher");
        h.getLevel().setBlock(p.offset(2, 0, 2), Blocks.AIR.defaultBlockState(), 2);

        // Der Leitwolfzahn auch
        traegt(s, FremdeItems.LEITWOLFZAHN.get());
        leitwolf.sturm(h.getLevel());
        h.assertTrue(!s.hasEffect(FremdeEffekte.UNTERKUEHLUNG) && s.getTicksFrozen() == 0, "mit Leitwolfzahn sicher");
        weg(h, s);
        abbauen(h, p, 7, 5);
        h.succeed();
    }

    @GameTest(batch = BATCH, template = TEMPLATE)
    public static void fuerstenschaetzeWirkenGetragen(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 204, Blocks.STONE, 4, 4, true);
        final ServerPlayer s = ueberlebender(h, p);
        final var quellen = h.getLevel().damageSources();
        h.assertFalse(Fuerstenschatz.schuetzt(s, quellen.cactus()) || Fuerstenschatz.schuetzt(s, quellen.onFire()) || Fuerstenschatz.schuetzt(s, quellen.freeze()),
                "ohne Schatz kein Schutz");
        traegt(s, FremdeItems.DORNENKRONE.get());
        h.assertTrue(Fuerstenschatz.schuetzt(s, quellen.cactus()) && Fuerstenschatz.schuetzt(s, quellen.sweetBerryBush()), "Dornenkrone gegen Dornen");
        h.assertFalse(Fuerstenschatz.schuetzt(s, quellen.onFire()), "aber nicht gegen Feuer");
        traegt(s, FremdeItems.GLUTKERN.get());
        h.assertTrue(Fuerstenschatz.schuetzt(s, quellen.onFire()) && Fuerstenschatz.schuetzt(s, quellen.inFire()), "Glutkern gegen Feuer");
        h.assertFalse(Fuerstenschatz.schuetzt(s, quellen.lava()), "Lava schadet weiter");
        traegt(s, FremdeItems.KRAEHENAUGE.get());
        h.assertFalse(s.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100)), "Kraehenauge: keine Blindheit");
        h.assertFalse(s.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100)), "keine Dunkelheit");
        h.assertTrue(s.addEffect(new MobEffectInstance(MobEffects.POISON, 1)), "Gift schon");
        traegt(s, FremdeItems.LEITWOLFZAHN.get());
        h.assertTrue(Fuerstenschatz.schuetzt(s, quellen.freeze()), "Leitwolfzahn gegen Frost");
        h.assertFalse(s.addEffect(new MobEffectInstance(FremdeEffekte.UNTERKUEHLUNG, 100)), "keine Unterkuehlung");

        // Die Familie des Fuersten achtet den Traeger, sein Gefolge nicht
        final Dornling dornling = setze(h, FremdeEntities.DORNLING.get(), p.offset(2, 0, 2));
        dornling.setNoAi(true);
        h.assertFalse(Fuerstenschatz.geachtet(dornling, s), "Wolfszahn beeindruckt Dornlinge nicht");
        traegt(s, FremdeItems.DORNENKRONE.get());
        h.assertTrue(Fuerstenschatz.geachtet(dornling, s), "Dornling achtet die Krone");
        dornling.setTarget(s);
        h.assertTrue(dornling.getTarget() == null, "greift nicht an");
        dornling.setLastHurtByMob(s);
        dornling.setTarget(s);
        h.assertTrue(dornling.getTarget() == s, "wehrt sich");
        dornling.setTarget(null);
        dornling.setLastHurtByMob(null);
        final Dornenkoenigin koenigin = starr(h, FremdeEntities.DORNENKOENIGIN.get(), p.offset(-2, 0, -2));
        h.assertFalse(Fuerstenschatz.geachtet(koenigin, s), "die Koenigin nicht");
        koenigin.rufeGefolge(h.getLevel(), null);
        h.assertTrue(!koenigin.gefolge().isEmpty() && koenigin.gefolge().stream().noneMatch(m -> Fuerstenschatz.geachtet(m, s)), "ihr Gefolge nicht");
        weg(h, s);
        abbauen(h, p, 4, 4);
        h.succeed();
    }

    /**
     * Alle vier kaempfen in einer geschlossenen Kammer gegen ein zaehes Ziel: Faehigkeiten laufen von selbst an.
     * Die Kammern liegen 14 Bloecke auseinander, sonst raeumt ein fertiger Test den Fuersten des Nachbarn mit weg.
     */
    private static <T extends Fremdfuerst> void kampf(final GameTestHelper h, final int oben, final Block boden, final EntityType<T> typ,
                                                       final java.util.function.BiPredicate<T, Pig> erreicht)
    {
        final BlockPos p = plattform(h, oben, boden, 8, 6, true);
        final T fuerst = setze(h, typ, p.offset(-5, 0, 0));
        final Pig ziel = setze(h, EntityType.PIG, p.offset(4, 0, 0));
        ziel.setNoAi(true);
        ziel.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(1000);
        ziel.setHealth(1000);
        fuerst.setTarget(ziel);
        // Unter zwei Drittel: Phase 2 beginnt und ruft Gefolge
        fuerst.setHealth(fuerst.getMaxHealth() * 0.5f);
        final boolean[] gesehen = new boolean[2];
        h.succeedWhen(() -> {
            fuerst.setTarget(ziel);
            gesehen[0] |= !fuerst.gefolge().isEmpty();
            gesehen[1] |= erreicht.test(fuerst, ziel);
            h.assertTrue(fuerst.phase() == 2, "Phase 2");
            h.assertTrue(gesehen[0], "kein Gefolge");
            h.assertTrue(gesehen[1], "Faehigkeit noch nicht gesehen, Fuerst entfernt: " + fuerst.getRemovalReason());
            h.assertTrue(ziel.getHealth() < ziel.getMaxHealth(), "Ziel noch unverletzt");
            fuerst.weiterziehen();
            abbauen(h, p, 8, 6);
        });
    }

    @GameTest(batch = BATCH, template = TEMPLATE, timeoutTicks = 500)
    public static void kampfDornenkoenigin(final GameTestHelper h)
    {
        kampf(h, 96, Blocks.GRASS_BLOCK, FremdeEntities.DORNENKOENIGIN.get(), (f, ziel) -> Eisnetz.gefesselt(ziel));
    }

    @GameTest(batch = BATCH, template = TEMPLATE, timeoutTicks = 500)
    public static void kampfGlutwurm(final GameTestHelper h)
    {
        final boolean[] unten = new boolean[1];
        kampf(h, 110, Blocks.TERRACOTTA, FremdeEntities.GLUTWURM.get(), (f, ziel) -> {
            unten[0] |= f.eingegraben();
            return unten[0] && !f.eingegraben();
        });
    }

    @GameTest(batch = BATCH, template = TEMPLATE, timeoutTicks = 500)
    public static void kampfKraehenfuerst(final GameTestHelper h)
    {
        kampf(h, 124, Blocks.GRASS_BLOCK, FremdeEntities.KRAEHENFUERST.get(), (f, ziel) -> ziel.hasEffect(MobEffects.BLINDNESS));
    }

    @GameTest(batch = BATCH, template = TEMPLATE, timeoutTicks = 500)
    public static void kampfLeitwolf(final GameTestHelper h)
    {
        kampf(h, 138, Blocks.SNOW_BLOCK, FremdeEntities.LEITWOLF.get(), (f, ziel) -> ziel.hasEffect(FremdeEffekte.UNTERKUEHLUNG));
    }

    /** Ohne Modell erscheint ein Gegenstand im Spiel als lila-schwarze Kachel. */
    @GameTest(batch = BATCH, template = TEMPLATE)
    public static void alleGegenstaendeHabenEinModell(final GameTestHelper h)
    {
        final List<String> fehlt = BuiltInRegistries.ITEM.keySet().stream().filter(id -> id.getNamespace().equals(Fremde.MOD_ID))
                .map(ResourceLocation::getPath).filter(n -> Fremde.class.getResource("/assets/fremde/models/item/" + n + ".json") == null).sorted().toList();
        h.assertTrue(fehlt.isEmpty(), "Item-Modell fehlt: " + fehlt);
        h.succeed();
    }
}
