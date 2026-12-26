package fantasyserver.fremde.test;

import com.mojang.authlib.GameProfile;
import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.bestiarium.Bestiarium;

import fantasyserver.fremde.entity.Felsbrocken;
import fantasyserver.fremde.entity.Firnbaer;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Riese;
import fantasyserver.fremde.entity.Riesenlaeufer;
import fantasyserver.fremde.entity.Wanderer;
import fantasyserver.fremde.familie.FamilienRegister;
import fantasyserver.fremde.inhalt.FremdeEffekte;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.spawn.Spawner;
import fantasyserver.fremde.unruhe.Stufe;
import fantasyserver.fremde.unruhe.Unruhe;
import fantasyserver.fremde.unruhe.UnruheDaten;
import fantasyserver.fremde.welt.FremdeDaten;
import fantasyserver.fremde.welt.Jahreszeit;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.wesen.WesenRegister;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.UUID;

import static fantasyserver.fremde.test.TestHilfe.kreativer;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;

/**
 * Welle 4a (Das Unbekannte, Landwesen): Riese, Riesenlaeufer, Wanderer der Weite und Firnbaer
 * (docs/fremde/02-wesen.md und 05-systematik.md).
 */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class Welle4aTests
{
    private static final String TEMPLATE = "leer";

    /** Plattform hoch ueber dem Testfeld, optional mit Dach (kein Himmel, wie in einer Hoehle). */
    private static BlockPos plattform(final GameTestHelper h, final int oben, final int x, final int z, final Block boden, final int r, final int hoehe,
                                      final boolean dach)
    {
        final BlockPos p = h.absolutePos(new BlockPos(x, 0, z)).above(oben);
        TestChunks.laden(h, p, r + 4);
        for (int dx = -r; dx <= r; dx++)
        {
            for (int dz = -r; dz <= r; dz++)
            {
                h.getLevel().setBlock(p.offset(dx, -1, dz), boden.defaultBlockState(), 3);
                for (int dy = 0; dy < hoehe; dy++)
                {
                    h.getLevel().setBlock(p.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 3);
                }
                h.getLevel().setBlock(p.offset(dx, hoehe, dz), (dach ? Blocks.STONE : Blocks.AIR).defaultBlockState(), 3);
            }
        }
        return p;
    }

    private static void abbauen(final GameTestHelper h, final BlockPos p, final int r, final int hoehe)
    {
        for (int dx = -r; dx <= r; dx++)
        {
            for (int dz = -r; dz <= r; dz++)
            {
                for (int dy = -1; dy <= hoehe; dy++)
                {
                    h.getLevel().setBlock(p.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
    }

    private static <T extends Entity> T setze(final GameTestHelper h, final EntityType<T> typ, final BlockPos p)
    {
        final T e = typ.create(h.getLevel());
        e.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 0, 0);
        h.getLevel().addFreshEntity(e);
        return e;
    }

    /** Wie {@link GameTestHelper#makeMockServerPlayerInLevel()}, aber im Ueberlebensmodus. */
    private static ServerPlayer ueberlebender(final GameTestHelper h)
    {
        final CommonListenerCookie keks = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "test-ueberlebender"), false);
        final ServerPlayer s = new ServerPlayer(h.getLevel().getServer(), h.getLevel(), keks.gameProfile(), keks.clientInformation());
        TestHilfe.anmelden(h, s, keks);
        s.setGameMode(GameType.SURVIVAL);
        return s;
    }

    private static void weg(final GameTestHelper h, final ServerPlayer s)
    {
        Bestiarium.abgemeldet(s.getUUID());
        h.getLevel().getServer().getPlayerList().remove(s);
    }

    private static Holder<Biome> biom(final GameTestHelper h, final ResourceKey<Biome> key)
    {
        return h.getLevel().registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(key);
    }

    private static double gewicht(final GameTestHelper h, final WesenDefinition d, final int ring, final String saison,
                                  final ResourceKey<Biome> biom, final Spawner.Lage lage, final boolean tag)
    {
        return Spawner.gewicht(d, d.heimatring(), 1.0, new Spawner.Umstaende(ring, Stufe.STILL, 0, saison, biom(h, biom), lage, 8, tag),
                0, 0.3, 0.03);
    }

    private static boolean loot(final GameTestHelper h, final String pfad)
    {
        return h.getLevel().getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Fremde.id(pfad)))
                != LootTable.EMPTY;
    }

    @GameTest(template = TEMPLATE)
    public static void datenUndRegeln(final GameTestHelper h)
    {
        for (final String n : List.of("riese", "riesenlaeufer", "wanderer", "firnbaer"))
        {
            final var def = WesenRegister.get(Fremde.id(n));
            h.assertTrue(def != null && def.heimatring() == 4, n + " fehlt oder nicht in Ring 4");
            h.assertTrue(def.pruefe().isEmpty(), n + ": " + def.pruefe());
            h.assertTrue(loot(h, "entities/" + n), "Loot-Tabelle fehlt: " + n);
        }
        h.assertTrue(loot(h, "gameplay/wanderer_ernte"), "Ernte-Tabelle des Wanderers fehlt");
        h.assertTrue(loot(h, "blocks/riesenknochenblock"), "Riesenknochenblock droppt sich");
        h.assertTrue(WesenRegister.get(Fremde.id("riese")).daten().familie().equals(Fremde.id("huenen")), "Riese bei den Huenen");
        h.assertTrue(WesenRegister.get(Fremde.id("riesenlaeufer")).daten().familie().equals(Fremde.id("laufvoegel")), "Riesenlaeufer bei den Laufvoegeln");
        h.assertTrue(WesenRegister.get(Fremde.id("wanderer")).daten().familie().equals(Fremde.id("kolosse")), "Wanderer bei den Kolossen");
        h.assertTrue(WesenRegister.get(Fremde.id("firnbaer")).daten().familie().equals(Fremde.id("baeren")), "Firnbaer bei den Baeren");
        for (final String f : List.of("huenen", "laufvoegel", "kolosse"))
        {
            h.assertTrue(FamilienRegister.bekannt(Fremde.id(f)), "Familie geladen: " + f);
        }
        h.assertTrue(FremdeSounds.SOUNDS.getEntries().size() >= 191, "Sounds registriert: " + FremdeSounds.SOUNDS.getEntries().size());
        h.assertTrue(new ItemStack(FremdeItems.RIESENKNOCHENBLOCK_ITEM.get()).is(FremdeItems.RIESENKNOCHENBLOCK_ITEM.get()), "Riesenknochenblock als Item");

        // Firnbaer: im Winter auf dem Schnee, im Sommer nur im Untergrund (schlafend), Fruehling und Herbst gar nicht
        final WesenDefinition firn = WesenRegister.get(Fremde.id("firnbaer"));
        h.assertTrue(gewicht(h, firn, 4, "winter", Biomes.SNOWY_PLAINS, Spawner.Lage.OBERFLAECHE, true) > 0, "Winter: Firnbaer im Schnee");
        h.assertTrue(gewicht(h, firn, 4, "winter", Biomes.PLAINS, Spawner.Lage.OBERFLAECHE, true) == 0, "nicht ohne Schnee");
        h.assertTrue(gewicht(h, firn, 4, "sommer", Biomes.SNOWY_PLAINS, Spawner.Lage.OBERFLAECHE, true) == 0, "Sommer: nicht an der Oberflaeche");
        h.assertTrue(gewicht(h, firn, 4, "sommer", Biomes.SNOWY_PLAINS, Spawner.Lage.UNTERGRUND, true) > 0, "Sommer: im Untergrund");
        h.assertTrue(gewicht(h, firn, 4, "herbst", Biomes.SNOWY_PLAINS, Spawner.Lage.OBERFLAECHE, true) == 0, "Herbst: nicht aktiv");
        h.assertTrue(gewicht(h, firn, 3, "winter", Biomes.SNOWY_PLAINS, Spawner.Lage.OBERFLAECHE, true) > 0, "Winter: stoesst nach Ring 3 vor");
        // Riesenlaeufer: tags in Savanne und Wueste, nur Fruehling und Sommer
        final WesenDefinition laeufer = WesenRegister.get(Fremde.id("riesenlaeufer"));
        h.assertTrue(gewicht(h, laeufer, 4, "sommer", Biomes.SAVANNA, Spawner.Lage.OBERFLAECHE, true) > 0, "Sommer: in der Savanne");
        h.assertTrue(gewicht(h, laeufer, 4, "fruehling", Biomes.DESERT, Spawner.Lage.OBERFLAECHE, true) > 0, "Fruehling: in der Wueste");
        h.assertTrue(gewicht(h, laeufer, 4, "sommer", Biomes.SAVANNA, Spawner.Lage.OBERFLAECHE, false) == 0, "nicht nachts");
        h.assertTrue(gewicht(h, laeufer, 4, "winter", Biomes.SAVANNA, Spawner.Lage.OBERFLAECHE, true) == 0, "Winter: nicht aktiv");
        h.assertTrue(gewicht(h, laeufer, 4, "sommer", Biomes.FOREST, Spawner.Lage.OBERFLAECHE, true) == 0, "nicht im Wald");
        // Riese und Wanderer: ganzjaehrig, nur im Unbekannten
        final WesenDefinition riese = WesenRegister.get(Fremde.id("riese"));
        h.assertTrue(gewicht(h, riese, 4, "winter", Biomes.JAGGED_PEAKS, Spawner.Lage.OBERFLAECHE, false) > 0, "Riese in den Bergen");
        h.assertTrue(riese.grenze() == 0 && WesenRegister.get(Fremde.id("wanderer")).grenze() == 2, "Grenzen laut 02-wesen.md");
        final WesenDefinition wanderer = WesenRegister.get(Fremde.id("wanderer"));
        h.assertTrue(gewicht(h, wanderer, 4, "herbst", Biomes.PLAINS, Spawner.Lage.OBERFLAECHE, true) > 0, "Wanderer in der Ebene");
        h.assertTrue(gewicht(h, wanderer, 4, "herbst", Biomes.PLAINS, Spawner.Lage.OBERFLAECHE, false) == 0, "Wanderer nur tags");
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void rieseStampftUndWirft(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 296, 2, 2, Blocks.STONE, 8, 7, false);
        final Riese riese = setze(h, FremdeEntities.RIESE.get(), p);
        riese.setPersistenceRequired();
        // Unruhe: erst still, dann aufgewuehlt
        final long region = Unruhe.region(riese.blockPosition());
        final UnruheDaten unruhe = UnruheDaten.get(h.getLevel().getServer());
        final long jetzt = FremdeDaten.get(h.getLevel().getServer()).aktiveTicks();
        unruhe.setze(region, 0, jetzt);
        riese.ortPruefen();
        h.assertFalse(riese.feindlich(), "bei Ruhe nicht feindlich");
        unruhe.setze(region, 70, jetzt);
        riese.ortPruefen();
        final boolean feindlich = riese.feindlich();
        unruhe.setze(region, 0, jetzt);
        h.assertTrue(Unruhe.stufe(h.getLevel().getServer(), riese.blockPosition()) == Stufe.STILL, "Unruhe zurueckgesetzt");
        h.assertTrue(feindlich, "ab Unruhig feindlich");

        // Stampfen: trifft das Schwein, nicht das Wesen der Fremde
        final Pig schwein = setze(h, EntityType.PIG, p.offset(2, 0, 0));
        final Riesenlaeufer laeufer = setze(h, FremdeEntities.RIESENLAEUFER.get(), p.offset(-2, 0, 0));
        final Pig fern = setze(h, EntityType.PIG, p.offset(0, 0, 8));
        final int n = riese.stampfen(h.getLevel());
        h.assertTrue(n == 1, "trifft genau das nahe Schwein: " + n);
        h.assertTrue(schwein.getHealth() < schwein.getMaxHealth() || !schwein.isAlive(), "Schwein getroffen");
        h.assertTrue(laeufer.getHealth() == laeufer.getMaxHealth(), "Wesen der Fremde verschont");
        h.assertTrue(fern.getHealth() == fern.getMaxHealth(), "zu weit weg");

        // Werfen: ein Felsbrocken fliegt in Richtung Ziel. Ausholen und Pausen prueft AusholenTests
        final Felsbrocken brocken = riese.werfen(fern);
        h.assertTrue(brocken != null && brocken.isAlive(), "Felsbrocken geworfen");
        h.assertTrue(brocken.getDeltaMovement().z > 0.5 && Math.abs(brocken.getDeltaMovement().x) < 0.4, "fliegt zum Ziel: " + brocken.getDeltaMovement());
        riese.pausenZuruecksetzen();
        h.assertTrue(riese.wurfPause() == 0, "Pause zurueckgesetzt");
        h.assertTrue(riese.getMaxHealth() >= 150 && riese.getAttributeValue(Attributes.ARMOR) >= 8, "Riese zaeh");
        brocken.discard();
        for (final Entity e : List.of(riese, schwein, laeufer, fern))
        {
            e.discard();
        }
        abbauen(h, p, 8, 7);
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void riesenlaeuferZaehmen(final GameTestHelper h)
    {
        final ServerPlayer spieler = kreativer(h);
        final Riesenlaeufer laeufer = h.spawn(FremdeEntities.RIESENLAEUFER.get(), new BlockPos(1, 2, 1));
        h.assertTrue(laeufer.wild() && !laeufer.isSaddleable(), "wild kein Sattel");
        h.assertTrue(laeufer.isFood(new ItemStack(net.minecraft.world.item.Items.MELON_SLICE)), "frisst Melone");
        laeufer.zaehmversuch(spieler, true);
        h.assertTrue(laeufer.isTamed() && laeufer.isSaddleable() && !laeufer.wild(), "gezaehmt, sattelbar");
        h.assertTrue(laeufer.getAttributeValue(Attributes.MOVEMENT_SPEED) >= Riesenlaeufer.TEMPO, "schnellstes Reittier: "
                + laeufer.getAttributeValue(Attributes.MOVEMENT_SPEED));
        h.assertTrue(laeufer.getAttributeValue(Attributes.SAFE_FALL_DISTANCE) >= 6, "faellt tief ohne Schaden");
        laeufer.discard();
        h.getLevel().getServer().getPlayerList().remove(spieler);
        h.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 400)
    public static void wandererTraegtUndSchenkt(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 306, 2, 2, Blocks.GRASS_BLOCK, 6, 7, false);
        sobaldGeladen(h, p, 10, () -> {
            final Wanderer w = setze(h, FremdeEntities.WANDERER.get(), p);
            w.setPersistenceRequired();
            h.assertTrue(w.canBeCollidedWith() && !w.isPushable(), "begehbar wie ein Block, nicht schiebbar");
            h.assertTrue(w.getMaxHealth() >= 1000, "fast unverwundbar: " + w.getMaxHealth());
            final ServerPlayer s = ueberlebender(h);
            // Zu weit weg: klettert nicht (halbe Breite 3,6 plus Kletterweite 2,5)
            s.teleportTo(p.getX() + 0.5, p.getY(), p.getZ() + 9.0);
            h.assertFalse(w.hinaufklettern(s), "zu weit weg zum Klettern");
            // An der Flanke: klettert hinauf
            s.teleportTo(p.getX() + 0.5, p.getY(), p.getZ() + 5.0);
            h.assertTrue(w.hinaufklettern(s), "klettert hinauf");
            h.assertTrue(w.aufDemRuecken(s) && w.traegtSpieler(), "steht auf dem Ruecken");
            // Ernte: Saaten, danach Wartezeit fuer diesen Spieler
            final List<ItemStack> ernte = w.ernten(s);
            h.assertTrue(!ernte.isEmpty(), "erntet etwas");
            h.assertTrue(w.ernten(s).isEmpty(), "danach abgeerntet");
            h.assertTrue(Bestiarium.wissen(s).stufe(Fremde.id("wanderer")) > 0, "zaehlt im Bestiarium");
            // Ein anderer Spieler darf auch
            final ServerPlayer zweiter = ueberlebender(h);
            zweiter.teleportTo(s.getX(), s.getY(), s.getZ());
            h.assertTrue(!w.ernten(zweiter).isEmpty(), "anderer Spieler erntet eigenes");
            s.teleportTo(p.getX() + 0.5, p.getY(), p.getZ() + 9.0);
            zweiter.teleportTo(p.getX() + 0.5, p.getY(), p.getZ() + 9.0);
            h.assertFalse(w.traegtSpieler(), "niemand mehr oben");
            w.discard();
            weg(h, s);
            weg(h, zweiter);
            abbauen(h, p, 6, 7);
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE)
    public static void firnbaerSommerschlafUndKaelte(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 316, 2, 2, Blocks.STONE, 4, 4, true);
        final Firnbaer baer;
        Jahreszeit.erzwinge("sommer");
        try
        {
            baer = FremdeEntities.FIRNBAER.get().spawn(h.getLevel(), p, MobSpawnType.EVENT);
        }
        finally
        {
            Jahreszeit.erzwinge(null);
        }
        h.assertTrue(baer != null && baer.schlaeft(), "im Sommer ohne Himmel: schlaeft");
        baer.setPersistenceRequired();
        h.assertFalse(baer.hungrig(), "nie hungrig");
        boolean vorrat = false;
        for (final BlockPos q : BlockPos.betweenClosed(p.offset(-2, -1, -2), p.offset(2, 1, 2)))
        {
            vorrat |= h.getLevel().getBlockState(q).is(FremdeItems.HONIGVORRAT.get());
        }
        h.assertFalse(vorrat, "kein Honigvorrat");

        // Lauschen: schleichend bleibt er liegen, laut wacht er wuetend auf
        final ServerPlayer s = ueberlebender(h);
        s.teleportTo(p.getX() + 2.5, p.getY(), p.getZ() + 0.5);
        s.setShiftKeyDown(true);
        h.assertFalse(baer.lauschen(h.getLevel(), 0f), "schleichend: schlaeft weiter");
        s.setShiftKeyDown(false);
        h.assertFalse(baer.lauschen(h.getLevel(), 0.9f), "Wurf verfehlt: schlaeft weiter");
        h.assertTrue(baer.schlaeft(), "noch im Schlaf");
        h.assertTrue(baer.lauschen(h.getLevel(), 0f), "laut: wacht auf");
        h.assertTrue(!baer.schlaeft() && baer.getTarget() == s, "wuetend auf den Stoerenfried");

        // Prankenhieb kuehlt aus (am Schwein: der frische Spieler ist noch kurz unverwundbar)
        final Pig schwein = setze(h, EntityType.PIG, p.offset(1, 0, 0));
        h.assertTrue(baer.doHurtTarget(schwein), "Hieb trifft");
        h.assertTrue(schwein.hasEffect(FremdeEffekte.UNTERKUEHLUNG), "Unterkuehlung nach dem Hieb");
        schwein.discard();
        h.assertFalse(baer.canFreeze(), "friert nicht im Pulverschnee");
        baer.discard();
        weg(h, s);
        abbauen(h, p, 4, 4);
        h.succeed();
    }
}
