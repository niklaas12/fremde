package fantasyserver.fremde.test;

import com.mojang.authlib.GameProfile;
import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.bestiarium.Art;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Himmelsjaeger;
import fantasyserver.fremde.entity.Windreisser;
import fantasyserver.fremde.flug.Flugbann;
import fantasyserver.fremde.inhalt.FremdeEffekte;
import fantasyserver.fremde.spawn.Spawner;
import fantasyserver.fremde.unruhe.Stufe;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.wesen.WesenRegister;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static fantasyserver.fremde.test.TestHilfe.kreativer;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;

/**
 * Welle 2e: Flugbann und Windreisser (docs/fremde/06-flugbann.md).
 * Im Testserver nicht pruefbar: das Zusammenspiel mit Apotheosis (Trank, Charms) und NeoOrigins (Sword Immortal).
 * Das Attribut {@code neoforge:creative_flight} und die Flugfaehigkeit werden hier nachgestellt.
 */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class Welle2eTests
{
    private static final String TEMPLATE = "leer";

    private static FakePlayer flieger(final GameTestHelper h, final String name)
    {
        final FakePlayer p = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.nameUUIDFromBytes(name.getBytes()), name));
        p.removeAllEffects();
        p.getAbilities().mayfly = false;
        p.getAbilities().flying = false;
        p.stopFallFlying();
        return p;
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

    private static void aufraeumen(final GameTestHelper h, final BlockPos p)
    {
        h.getLevel().getEntitiesOfClass(Entity.class, new AABB(p).inflate(24, 16, 24),
                e -> e instanceof Himmelsjaeger || e.getType() == EntityType.PIG).forEach(Entity::discard);
    }

    @GameTest(template = TEMPLATE)
    public static void datenUndRegeln(final GameTestHelper h)
    {
        final WesenDefinition def = WesenRegister.get(Fremde.id("windreisser"));
        h.assertTrue(def != null && def.heimatring() == 2 && def.grenze() == 1, "Windreisser: Ring 2, Grenze 1");
        h.assertTrue(Flugbann.himmelsjaeger(def), "Windreisser ist Himmelsjaeger");
        h.assertTrue(def.daten().familie().equals(Fremde.id("greifvoegel")), "Familie Greifvoegel");
        h.assertTrue(Art.get(Fremde.id("windreisser")) != null, "Eintrag im Bestiarium");
        final LootTable t = h.getLevel().getServer().reloadableRegistries()
                .getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Fremde.id("entities/windreisser")));
        h.assertTrue(t != LootTable.EMPTY, "Loot-Tabelle fehlt");

        // Der normale Spawner laesst Himmelsjaeger aus, ueberall
        final var ebene = h.getLevel().registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.PLAINS);
        for (final Spawner.Lage lage : Spawner.Lage.values())
        {
            final double g = Spawner.gewicht(def, def.heimatring(), 1.0, new Spawner.Umstaende(2, Stufe.ERWACHT, 0, "herbst", ebene, lage, 0, false), 0, 0.3, 0.03);
            h.assertTrue(g == 0, "Normaler Spawner nimmt den Windreisser nicht (" + lage + ")");
        }

        // Frei: Ring 0 und bewohnte Orte
        h.assertTrue(Flugbann.frei(0, 0), "Ring 0 ist frei");
        h.assertFalse(Flugbann.frei(2, 0), "Ring 2 in der Wildnis ist Jagdgebiet");
        h.assertTrue(Flugbann.frei(3, 0.5), "Bewohnte Orte sind frei");

        // Chance steigt mit Ring und Flugzeit, hoechstens 40 %
        h.assertTrue(Flugbann.jagdChance(4, 0) > Flugbann.jagdChance(1, 0), "Chance steigt mit dem Ring");
        h.assertTrue(Flugbann.jagdChance(2, 30) > Flugbann.jagdChance(2, 0), "Chance steigt mit der Flugzeit");
        h.assertTrue(Flugbann.jagdChance(4, 10_000) <= 0.4, "Hoechstens 40 %");

        // Versuche erst ab der Schwelle, dann alle 5 Sekunden
        h.assertFalse(Flugbann.versuchFaellig(380, 400, 20), "Vor der Schwelle kein Versuch");
        h.assertTrue(Flugbann.versuchFaellig(400, 400, 20), "An der Schwelle ein Versuch");
        h.assertFalse(Flugbann.versuchFaellig(420, 400, 20), "Danach Pause");
        h.assertTrue(Flugbann.versuchFaellig(500, 400, 20), "Nach 5 Sekunden der naechste");

        // Weitere Treffer verlaengern den Bann, hoechstens auf das Vierfache
        h.assertTrue(Flugbann.neueDauer(100, 300) == 400, "Verlaengert um die volle Dauer");
        h.assertTrue(Flugbann.neueDauer(1100, 300) == 1200, "Hoechstens das Vierfache");
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void flugzeitUndBodenzeit(final GameTestHelper h)
    {
        final Flugbann.Zustand z = new Flugbann.Zustand();
        for (int i = 0; i < 10; i++)
        {
            z.schritt(true, 20, 600);
        }
        h.assertTrue(z.flugTicks() == 200, "10 Sekunden Flug: " + z.flugTicks());
        z.schritt(false, 20 * 20, 600);
        h.assertTrue(z.flugTicks() == 200, "20 Sekunden am Boden behalten die Flugzeit");
        z.schritt(true, 20, 600);
        h.assertTrue(z.flugTicks() == 220 && z.bodenTicks() == 0, "Weiterfliegen setzt die Bodenzeit zurueck");
        z.schritt(false, 30 * 20, 600);
        h.assertTrue(z.flugTicks() == 0, "Nach 30 Sekunden am Boden beginnt die Flugzeit bei 0");

        // Nach einer Jagd ist Ruhe: Die Flugzeit waechst erst nach der Pause wieder
        z.schritt(true, 20, 600);
        z.gejagt(60);
        for (int i = 0; i < 3; i++)
        {
            z.schritt(true, 20, 600);
        }
        h.assertTrue(z.flugTicks() == 0, "In der Jagdpause keine Flugzeit: " + z.flugTicks());
        z.schritt(true, 20, 600);
        h.assertTrue(z.flugTicks() == 20, "Danach waechst sie wieder");

        // Die Testwelt liegt Millionen Bloecke vom Spawn entfernt (Ring 4): Wer dort fliegt, sammelt Flugzeit und ist Beute.
        // Machen Zivilisationsbloecke anderer Tests den Ort bewohnt, gilt das Gegenteil.
        final FakePlayer p = flieger(h, "flugtest_wildnis");
        final BlockPos pos = h.absolutePos(new BlockPos(1, 40, 1));
        p.moveTo(pos.getCenter());
        p.getAbilities().mayfly = true;
        p.getAbilities().flying = true;
        h.assertTrue(Flugbann.fliegt(p, false), "Kreativflug zaehlt als Fliegen");
        final int ring = fantasyserver.fremde.welt.Ringe.ring(fantasyserver.fremde.welt.Ringe.ringWert(h.getLevel(), pos));
        h.assertTrue(ring >= 1, "Testwelt ausserhalb des Heimatlands: Ring " + ring);
        final boolean frei = Flugbann.frei(ring, fantasyserver.fremde.zivil.Zivilisation.grad(h.getLevel(), pos));
        Flugbann.pruefe(h.getLevel(), p, 20);
        h.assertTrue(Flugbann.zustand(p).ring() == ring && Flugbann.zustand(p).frei() == frei, "Ort bewertet");
        h.assertTrue(Flugbann.zustand(p).flugTicks() == (frei ? 0 : 20), "Flugzeit nur ausserhalb freier Orte: " + Flugbann.zustand(p).flugTicks());
        h.assertTrue(Flugbann.beute(p) == !frei, "Beute nur ausserhalb freier Orte");
        p.getAbilities().flying = false;
        Flugbann.pruefe(h.getLevel(), p, 20);
        h.assertFalse(Flugbann.beute(p), "Am Boden keine Beute");
        p.getAbilities().flying = false;
        p.getAbilities().mayfly = false;
        Flugbann.abgemeldet(p.getUUID());
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void bannBeendetJedenFlug(final GameTestHelper h)
    {
        // Apotheosis: Trank und Charms setzen das Attribut neoforge:creative_flight
        final FakePlayer trank = flieger(h, "flugtest_trank");
        final var attribut = trank.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
        final var modifikator = new AttributeModifier(Fremde.id("test.flug"), 1.0, AttributeModifier.Operation.ADD_VALUE);
        attribut.addOrReplacePermanentModifier(modifikator);
        trank.getAbilities().flying = true;
        h.assertTrue(trank.mayFly() && Flugbann.fliegt(trank, false), "Mit Trank des Fliegens");
        Flugbann.bannen(trank, 15);
        h.assertTrue(trank.hasEffect(FremdeEffekte.FLUGBANN) && !trank.hasEffect(MobEffects.SLOW_FALLING), "Flugbann ohne Langsamen Fall");
        h.assertTrue(trank.getAttributeValue(NeoForgeMod.CREATIVE_FLIGHT) == 0, "Das Attribut ist abgeschaltet");
        h.assertFalse(trank.mayFly(), "Darf nicht mehr fliegen");
        h.assertFalse(trank.getAbilities().flying, "Fliegt nicht mehr");
        final int dauer = trank.getEffect(FremdeEffekte.FLUGBANN).getDuration();
        Flugbann.bannen(trank, 15);
        h.assertTrue(trank.getEffect(FremdeEffekte.FLUGBANN).getDuration() > dauer, "Ein weiterer Treffer verlaengert den Bann");
        trank.removeEffect(FremdeEffekte.FLUGBANN);
        h.assertTrue(trank.mayFly(), "Nach dem Bann darf er wieder fliegen");
        attribut.removeModifier(modifikator.id());

        // NeoOrigins (Sword Immortal) setzt die Flugfaehigkeit direkt: der Effekt beendet den Flug jeden Tick
        final FakePlayer schwert = flieger(h, "flugtest_schwert");
        schwert.getAbilities().mayfly = true;
        schwert.getAbilities().flying = true;
        Flugbann.bannen(schwert, 15);
        h.assertFalse(schwert.getAbilities().flying, "Flug beendet");
        schwert.getAbilities().flying = true;
        FremdeEffekte.FLUGBANN.value().applyEffectTick(schwert, 0);
        h.assertFalse(schwert.getAbilities().flying, "Auch wer wieder abhebt, faellt im naechsten Tick");

        // Gleitflug (Elytra, Engelsfluegel)
        schwert.getAbilities().mayfly = false;
        schwert.startFallFlying();
        h.assertTrue(Flugbann.fliegt(schwert, true) && !Flugbann.fliegt(schwert, false), "Gleitflug zaehlt nur mit flugbann.gleitflug");
        h.assertTrue(Flugbann.durchsetzen(schwert), "Gleitflug beendet");
        h.assertFalse(schwert.isFallFlying(), "Elytra zugeklappt");
        schwert.removeAllEffects();

        // Kreativspieler sind nie betroffen
        final ServerPlayer kreativ = kreativer(h);
        kreativ.getAbilities().flying = true;
        h.assertFalse(Flugbann.fliegt(kreativ, true), "Kreativflug im Kreativmodus zaehlt nicht");
        h.assertFalse(Flugbann.durchsetzen(kreativ), "Kreativspieler fliegen weiter");
        h.getLevel().getServer().getPlayerList().remove(kreativ);
        h.succeed();
    }

    /** Allein: Fliegende Spieler anderer Tests waeren sonst sein Ziel. */
    @GameTest(template = TEMPLATE, batch = "windreisser_allein", timeoutTicks = 2000)
    public static void windreisserStoesstUndSchwebt(final GameTestHelper h)
    {
        // Hoch ueber dem Testfeld: ausserhalb der Aufraeumzonen anderer Tests
        final BlockPos p = h.absolutePos(new BlockPos(1, 120, 1));
        // Er kreist in die Nachbarchunks, auch die muessen ticken
        sobaldGeladen(h, p, 20, () -> {
            final Windreisser vogel = setze(h, FremdeEntities.WINDREISSER.get(), p);
            final Pig ziel = setze(h, EntityType.PIG, p.offset(0, 0, 1));
            ziel.setNoGravity(true);
            h.assertTrue(vogel.inReichweite(ziel), "Ziel in Reichweite");
            h.assertTrue(vogel.stossen(ziel), "Stoss trifft");
            h.assertTrue(ziel.hasEffect(FremdeEffekte.FLUGBANN), "Treffer gibt Flugbann");
            h.assertFalse(ziel.hasEffect(MobEffects.SLOW_FALLING), "Kein Langsamer Fall vom Windreisser");
            h.assertTrue(vogel.stossPause() > 0, "Nach dem Stoss steigt er wieder auf");
            ziel.discard();

            final double y = vogel.getY();
            h.runAfterDelay(20, () -> {
                h.assertTrue(vogel.isAlive() && vogel.getY() > y - 1, "Faellt nicht wie ein Stein");
                h.assertTrue(vogel.getTarget() == null && vogel.ohneZiel() >= 15, "Ohne Fliegende kein Ziel: " + vogel.getTarget() + ", " + vogel.ohneZiel());
                aufraeumen(h, p);
                TestChunks.freigeben(h, p, 20);
                h.succeed();
            });
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 400)
    public static void eigeneObergrenze(final GameTestHelper h)
    {
        final BlockPos p = h.absolutePos(new BlockPos(1, 80, 1));
        sobaldGeladen(h, p, 24, () -> {
            final FakePlayer spieler = flieger(h, "flugtest_cap");
            spieler.moveTo(p.getCenter());
            // Alles im selben Tick, damit Wesen anderer Tests die Zaehlung nicht veraendern
            final int normalVorher = Spawner.anzahlNahe(h.getLevel(), p);
            final int feindVorher = Spawner.anzahlFeindlichNahe(h.getLevel(), p);
            final List<Windreisser> neu = new ArrayList<>();
            for (int i = Flugbann.anzahlNahe(h.getLevel(), p); i < fantasyserver.fremde.Config.FLUGBANN_CAP_SPIELER.get(); i++)
            {
                neu.add(setze(h, FremdeEntities.WINDREISSER.get(), p.offset(2 * i, 0, 0)));
            }
            h.assertTrue(Spawner.anzahlNahe(h.getLevel(), p) == normalVorher, "Himmelsjaeger zaehlen nicht fuer das normale Cap");
            h.assertTrue(Spawner.anzahlFeindlichNahe(h.getLevel(), p) == feindVorher, "... und nicht fuer das feindliche Cap");
            final WesenDefinition def = WesenRegister.get(Fremde.id("windreisser"));
            h.assertTrue(Flugbann.rufe(h.getLevel(), spieler, def, h.getLevel().getRandom()) == 0, "Obergrenze erreicht: keine weiteren");

            // Gerufene Himmelsjaeger haben den Spieler sofort im Ziel
            neu.forEach(Entity::discard);
            final Mob gerufen = Spawner.spawne(h.getLevel(), FremdeEntities.WINDREISSER.get(), p.offset(0, 4, 6), net.minecraft.world.entity.MobSpawnType.EVENT,
                    m -> m.setTarget(spieler));
            h.assertTrue(gerufen != null && gerufen.getTarget() == spieler, "Ziel gesetzt");
            aufraeumen(h, p);
            h.succeed();
        });
    }
}
