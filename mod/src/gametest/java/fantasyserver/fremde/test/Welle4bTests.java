package fantasyserver.fremde.test;

import com.mojang.authlib.GameProfile;
import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.bestiarium.Bestiarium;
import fantasyserver.fremde.entity.Eisnetz;
import fantasyserver.fremde.entity.EisnetzGeschoss;
import fantasyserver.fremde.entity.Eisweber;
import fantasyserver.fremde.entity.FremdWesen;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Kristallhaeuter;
import fantasyserver.fremde.entity.Schattenlaeufer;
import fantasyserver.fremde.entity.Wandler;
import fantasyserver.fremde.familie.FamilienRegister;
import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.spawn.Spawner;
import fantasyserver.fremde.unruhe.Stufe;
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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.UUID;

/**
 * Welle 4b (Das Unbekannte, Schemen und Tiefe): Wandler, Schattenlaeufer, Eisweber und Kristallhaeuter
 * (docs/fremde/02-wesen.md, Ring 4).
 */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class Welle4bTests
{
    private static final String TEMPLATE = "leer";

    /** Plattform hoch ueber dem Testfeld, optional mit Dach (kein Himmel, kein Licht). */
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

    /** Plattform mit Dach und Waenden: kein Himmelslicht, auch nicht von der Seite. */
    private static BlockPos kammer(final GameTestHelper h, final int r, final int hoehe)
    {
        final BlockPos p = plattform(h, 336, 2, 2, Blocks.STONE, r, hoehe, true);
        for (int dx = -r; dx <= r; dx++)
        {
            for (int dz = -r; dz <= r; dz++)
            {
                if (Math.abs(dx) == r || Math.abs(dz) == r)
                {
                    for (int dy = 0; dy < hoehe; dy++)
                    {
                        h.getLevel().setBlock(p.offset(dx, dy, dz), Blocks.STONE.defaultBlockState(), 3);
                    }
                }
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

    private static double gewicht(final GameTestHelper h, final WesenDefinition d, final String saison, final ResourceKey<Biome> biom,
                                  final Spawner.Lage lage, final int licht, final boolean tag)
    {
        return Spawner.gewicht(d, d.heimatring(), 1.0, new Spawner.Umstaende(4, Stufe.STILL, 0, saison, biom(h, biom), lage, licht, tag),
                0, 0.3, 0.03);
    }

    @GameTest(template = TEMPLATE)
    public static void datenUndRegeln(final GameTestHelper h)
    {
        for (final String n : List.of("wandler", "schattenlaeufer", "eisweber", "kristallhaeuter"))
        {
            final var def = WesenRegister.get(Fremde.id(n));
            h.assertTrue(def != null && def.heimatring() == 4, n + " fehlt oder nicht in Ring 4");
            h.assertTrue(def.pruefe().isEmpty(), n + ": " + def.pruefe());
            h.assertTrue(h.getLevel().getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE,
                    Fremde.id("entities/" + n))) != LootTable.EMPTY, "Loot-Tabelle fehlt: " + n);
        }
        h.assertTrue(WesenRegister.get(Fremde.id("wandler")).daten().familie().equals(Fremde.id("schemen")), "Wandler bei den Schemen");
        h.assertTrue(WesenRegister.get(Fremde.id("schattenlaeufer")).daten().familie().equals(Fremde.id("schemen")), "Schattenlaeufer bei den Schemen");
        h.assertTrue(WesenRegister.get(Fremde.id("eisweber")).daten().familie().equals(Fremde.id("spinnentiere")), "Eisweber bei den Spinnentieren");
        h.assertTrue(WesenRegister.get(Fremde.id("kristallhaeuter")).daten().familie().equals(Fremde.id("tiefenwesen")), "Kristallhaeuter bei den Tiefenwesen");
        h.assertTrue(FamilienRegister.bekannt(Fremde.id("schemen")), "Familie Schemen geladen");
        h.assertTrue(FremdeSounds.SOUNDS.getEntries().size() >= 210, "Sounds registriert: " + FremdeSounds.SOUNDS.getEntries().size());
        h.assertTrue(WesenRegister.get(Fremde.id("wandler")).daten().elite().isEmpty(), "Wandler wird nie Elite (der Name verriete ihn)");

        // Eisweber: nur im Winter, im Schnee, im Dunkeln
        final WesenDefinition weber = WesenRegister.get(Fremde.id("eisweber"));
        h.assertTrue(gewicht(h, weber, "winter", Biomes.SNOWY_PLAINS, Spawner.Lage.OBERFLAECHE, 4, false) > 0, "Winter: Eisweber im Schnee");
        h.assertTrue(gewicht(h, weber, "winter", Biomes.SNOWY_PLAINS, Spawner.Lage.OBERFLAECHE, 12, true) == 0, "nicht im Hellen");
        h.assertTrue(gewicht(h, weber, "sommer", Biomes.SNOWY_PLAINS, Spawner.Lage.OBERFLAECHE, 4, false) == 0, "Sommer: nicht aktiv");
        h.assertTrue(gewicht(h, weber, "winter", Biomes.PLAINS, Spawner.Lage.OBERFLAECHE, 4, false) == 0, "nicht ohne Schnee");
        // Schattenlaeufer: ueberall, nur nachts
        final WesenDefinition schatten = WesenRegister.get(Fremde.id("schattenlaeufer"));
        h.assertTrue(gewicht(h, schatten, "sommer", Biomes.DESERT, Spawner.Lage.OBERFLAECHE, 4, false) > 0, "nachts in der Wueste");
        h.assertTrue(gewicht(h, schatten, "sommer", Biomes.DESERT, Spawner.Lage.OBERFLAECHE, 4, true) == 0, "nicht am Tag");
        // Kristallhaeuter: nur unter Y 0
        final WesenDefinition kristall = WesenRegister.get(Fremde.id("kristallhaeuter"));
        h.assertTrue(gewicht(h, kristall, "herbst", Biomes.DRIPSTONE_CAVES, Spawner.Lage.TIEFER_UNTERGRUND, 0, true) > 0, "tief unten");
        h.assertTrue(gewicht(h, kristall, "herbst", Biomes.PLAINS, Spawner.Lage.UNTERGRUND, 0, true) == 0, "nicht im oberen Untergrund");
        h.assertTrue(gewicht(h, kristall, "herbst", Biomes.PLAINS, Spawner.Lage.OBERFLAECHE, 12, true) == 0, "nicht an der Oberflaeche");
        // Wandler: ueberall an der Oberflaeche, zu jeder Zeit
        final WesenDefinition wandler = WesenRegister.get(Fremde.id("wandler"));
        h.assertTrue(gewicht(h, wandler, "winter", Biomes.PLAINS, Spawner.Lage.OBERFLAECHE, 12, true) > 0, "Wandler am Tag");
        h.assertTrue(gewicht(h, wandler, "winter", Biomes.PLAINS, Spawner.Lage.OBERFLAECHE, 0, false) > 0, "Wandler in der Nacht");
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void wandlerTarntUndVerraetSich(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 324, 2, 2, Blocks.GRASS_BLOCK, 6, 4, false);
        final Wandler w = setze(h, FremdeEntities.WANDLER.get(), p);
        w.setPersistenceRequired();
        h.assertFalse(w.getarnt(), "ohne Spawn-Wurf zuerst in wahrer Gestalt");
        w.tarnen("kuh");
        h.assertTrue(w.getarnt() && w.tarnTyp() == EntityType.COW, "als Kuh getarnt");
        h.assertTrue(Math.abs(w.getBbHeight() - EntityType.COW.getHeight()) < 0.01, "so gross wie eine Kuh: " + w.getBbHeight());
        h.assertTrue(w.falscherLaut() == SoundEvents.SHEEP_AMBIENT, "die Kuh bloekt wie ein Schaf");
        h.assertTrue(((FremdWesen) w).getarnt(), "getarnt nicht im Bestiarium");
        w.tarnen("einhorn");
        h.assertTrue(w.tarnTyp() == EntityType.COW, "unbekannte Form wird ignoriert");

        final ServerPlayer s = ueberlebender(h);
        s.teleportTo(p.getX() + 0.5, p.getY(), p.getZ() + 6.5);
        h.assertFalse(Wandler.nahGenug(w, s), "6 Bloecke: bleibt getarnt");
        s.teleportTo(p.getX() + 0.5, p.getY(), p.getZ() + 3.0);
        h.assertTrue(Wandler.nahGenug(w, s), "unter 4 Bloecken: zeigt sich");
        s.setGameMode(GameType.CREATIVE);
        h.assertFalse(Wandler.nahGenug(w, s), "Kreativ: bleibt getarnt");
        s.setGameMode(GameType.SURVIVAL);

        // Anfassen (Melken, Scheren) verraet ihn
        w.interact(s, InteractionHand.MAIN_HAND);
        h.assertTrue(!w.getarnt() && w.getTarget() == s, "angefasst: wahre Gestalt, greift an");
        h.assertTrue(w.getBbHeight() > 2, "wieder gross: " + w.getBbHeight());
        // Treffer verraet ihn
        w.tarnen("schaf");
        h.assertTrue(w.getTarget() == null, "getarnt ohne Ziel");
        w.hurt(s.damageSources().playerAttack(s), 1f);
        h.assertTrue(!w.getarnt() && w.getTarget() == s, "getroffen: wahre Gestalt");
        w.discard();
        weg(h, s);
        abbauen(h, p, 6, 4);
        h.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public static void wandlerZeigtSichWerNaheKommt(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 330, 2, 2, Blocks.GRASS_BLOCK, 4, 4, false);
        final Wandler w = setze(h, FremdeEntities.WANDLER.get(), p);
        w.setPersistenceRequired();
        w.tarnen("pferd");
        final ServerPlayer s = ueberlebender(h);
        h.succeedWhen(() -> {
            if (w.getarnt())
            {
                // der Spieler bleibt dicht beim Wandler, auch wenn der Wandler umherlaeuft
                s.teleportTo(w.getX() + 2, w.getY(), w.getZ());
            }
            h.assertTrue(Wandler.nahGenug(w, s), "Spieler nicht nah genug: " + s.distanceTo(w) + " " + s.gameMode.getGameModeForPlayer() + " lebt " + s.isAlive() + " wandler " + w.isAlive());
            h.assertFalse(w.getarnt(), "noch getarnt, Wandler tickt " + w.tickCount);
            w.discard();
            weg(h, s);
            abbauen(h, p, 4, 4);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public static void schattenlaeuferSpringtInsDunkle(final GameTestHelper h)
    {
        final BlockPos p = kammer(h, 7, 4);
        // Eine helle Ecke
        h.getLevel().setBlock(p.offset(-5, 3, -5), Blocks.GLOWSTONE.defaultBlockState(), 3);
        final Schattenlaeufer sl = setze(h, FremdeEntities.SCHATTENLAEUFER.get(), p.offset(-5, 0, -5));
        sl.setPersistenceRequired();
        final Pig opfer = setze(h, EntityType.PIG, p.offset(4, 0, 4));
        // Unter Last braucht die Lichtberechnung der frisch gebauten Kammer unterschiedlich lang: warten, bis sie fertig ist
        h.startSequence().thenIdle(5).thenWaitUntil(() -> TestHilfe.lichtDa(h, Schattenlaeufer.hell(h.getLevel(), p.offset(-5, 0, -5))
                && sl.schatten(p.offset(4, 0, 0)), "Licht noch nicht berechnet")).thenExecute(() -> {
            h.assertTrue(Schattenlaeufer.hell(h.getLevel(), p.offset(-5, 0, -5)), "unter dem Leuchtstein ist es hell: "
                    + h.getLevel().getBrightness(LightLayer.BLOCK, p.offset(-5, 0, -5)));
            h.assertFalse(sl.schatten(p.offset(-5, 0, -5)), "dorthin springt er nicht");
            h.assertTrue(sl.schatten(p.offset(4, 0, 0)), "unter dem Dach in der anderen Ecke ist Schatten");
            sl.sprungPauseSetzen(0);
            h.assertTrue(sl.springen(opfer), "springt zum Ziel");
            h.assertTrue(sl.sprungPause() == Schattenlaeufer.SPRUNG_PAUSE, "Sprungpause gesetzt");
            h.assertFalse(Schattenlaeufer.hell(h.getLevel(), sl.blockPosition()), "landet im Dunkeln");
            h.assertTrue(sl.distanceTo(opfer) < 6, "nahe beim Ziel: " + sl.distanceTo(opfer));
            h.assertTrue(sl.doHurtTarget(opfer) && opfer.hasEffect(MobEffects.DARKNESS), "Schlag huellt in Dunkelheit");
            // Ins Licht gestellt: brennt und flieht
            sl.teleportTo(p.getX() - 4.5, p.getY(), p.getZ() - 4.5);
            sl.setTarget(null);
            final float leben = sl.getHealth();
            final int takt = sl.tickCount;
            final int schonzeit = sl.invulnerableTime;
            h.runAfterDelay(25, () -> {
                h.assertTrue(sl.getHealth() < leben, "Licht brennt ihn: Leben " + leben + " -> " + sl.getHealth() + ", Ticks " + takt + " -> " + sl.tickCount
                        + ", Schonzeit " + schonzeit + ", tickt " + h.getLevel().isPositionEntityTicking(p) + ", Ort " + sl.blockPosition().subtract(p)
                        + ", Ziel " + sl.getTarget());
                h.assertFalse(Schattenlaeufer.hell(h.getLevel(), sl.blockPosition()), "aus dem Licht geflohen");
                sl.discard();
                opfer.discard();
                abbauen(h, p, 7, 4);
                h.succeed();
            });
        });
    }

    @GameTest(template = TEMPLATE)
    public static void eisnetzFesseltUndReisst(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 342, 2, 2, Blocks.SNOW_BLOCK, 5, 4, false);
        final Pig schwein = setze(h, EntityType.PIG, p);
        final Eisnetz netz = Eisnetz.fesseln(h.getLevel(), schwein);
        h.assertTrue(netz != null && Eisnetz.gefesselt(schwein), "gefesselt");
        h.assertTrue(schwein.getAttributeValue(Attributes.MOVEMENT_SPEED) == 0 && schwein.getAttributeValue(Attributes.JUMP_STRENGTH) == 0,
                "kein Laufen, kein Springen");
        h.assertTrue(Eisnetz.fesseln(h.getLevel(), schwein) == null, "nicht doppelt");
        final ServerPlayer s = ueberlebender(h);
        netz.hurt(s.damageSources().playerAttack(s), 1f);
        netz.hurt(s.damageSources().playerAttack(s), 1f);
        h.assertTrue(netz.isAlive() && Eisnetz.gefesselt(schwein), "zwei Schlaege halten");
        netz.hurt(s.damageSources().playerAttack(s), 1f);
        h.assertTrue(netz.isRemoved() && !Eisnetz.gefesselt(schwein), "drei Schlaege: frei");
        h.assertTrue(schwein.getAttributeValue(Attributes.MOVEMENT_SPEED) > 0, "laeuft wieder");
        final Eisnetz zweites = Eisnetz.fesseln(h.getLevel(), schwein);
        zweites.hurt(s.damageSources().inFire(), 1f);
        h.assertTrue(zweites.isRemoved() && !Eisnetz.gefesselt(schwein), "Feuer schmilzt es sofort");
        final Eisnetz drittes = Eisnetz.fesseln(h.getLevel(), schwein);
        drittes.discard();
        h.assertFalse(Eisnetz.gefesselt(schwein), "verschwindet das Netz, ist es frei");
        schwein.discard();
        weg(h, s);
        abbauen(h, p, 5, 4);
        h.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public static void eisweberSchiesstNetze(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 348, 2, 2, Blocks.SNOW_BLOCK, 6, 4, false);
        final Eisweber weber = setze(h, FremdeEntities.EISWEBER.get(), p.offset(0, 0, -4));
        weber.setPersistenceRequired();
        h.assertFalse(weber.canFreeze(), "friert nicht");
        final Pig schwein = setze(h, EntityType.PIG, p.offset(0, 0, 3));
        final EisnetzGeschoss geschoss = weber.schiessen(schwein);
        h.assertTrue(geschoss.getDeltaMovement().z > 0.5, "fliegt zum Ziel: " + geschoss.getDeltaMovement());
        h.succeedWhen(() -> {
            h.assertTrue(Eisnetz.gefesselt(schwein), "Schwein noch nicht gefesselt");
            weber.discard();
            for (final Eisnetz n : h.getLevel().getEntitiesOfClass(Eisnetz.class, schwein.getBoundingBox().inflate(3)))
            {
                n.discard();
            }
            schwein.discard();
            abbauen(h, p, 6, 4);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public static void kristallhaeuterSpiegeltGeschosse(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 354, 2, 2, Blocks.STONE, 7, 5, false);
        final Kristallhaeuter k = setze(h, FremdeEntities.KRISTALLHAEUTER.get(), p);
        k.setPersistenceRequired();
        final Pig schuetze = setze(h, EntityType.PIG, p.offset(0, 0, 7));
        final Arrow pfeil = new Arrow(h.getLevel(), schuetze, new ItemStack(Items.ARROW), null);
        h.assertTrue(k.deflection(pfeil) == Kristallhaeuter.SPIEGEL, "spiegelt Pfeile");
        // Direkt: zurueck zum Schuetzen, und der Schuetze hat ihn gereizt
        pfeil.setPos(k.getX(), k.getY() + 1.2, k.getZ() + 1.5);
        pfeil.setDeltaMovement(0, 0, -2);
        Kristallhaeuter.SPIEGEL.deflect(pfeil, k, h.getLevel().getRandom());
        h.assertTrue(pfeil.getDeltaMovement().z > 1, "fliegt zurueck zum Schuetzen: " + pfeil.getDeltaMovement());
        h.assertTrue(k.getTarget() == schuetze, "Schuetze ist sein Ziel");
        k.setTarget(null);
        k.setLastHurtByMob(null);
        // Ohne Schuetzen: einfach umgedreht
        final Arrow herrenlos = new Arrow(EntityType.ARROW, h.getLevel());
        herrenlos.setDeltaMovement(0, 0, -2);
        Kristallhaeuter.SPIEGEL.deflect(herrenlos, k, h.getLevel().getRandom());
        h.assertTrue(herrenlos.getDeltaMovement().z > 0, "ohne Schuetzen umgedreht");
        // Im Flug: ein echter Pfeil prallt ab, ohne Schaden
        final Arrow echt = new Arrow(h.getLevel(), schuetze, new ItemStack(Items.ARROW), null);
        echt.setPos(k.getX(), k.getY() + 1.2, k.getZ() + 4);
        echt.shoot(0, 0, -1, 2.0f, 0f);
        h.getLevel().addFreshEntity(echt);
        h.succeedWhen(() -> {
            h.assertTrue(echt.getDeltaMovement().z > 0 || echt.isRemoved(), "Pfeil noch nicht abgeprallt");
            h.assertTrue(k.getHealth() == k.getMaxHealth(), "Kristallhaeuter unverletzt");
            echt.discard();
            k.discard();
            schuetze.discard();
            abbauen(h, p, 7, 5);
        });
    }
}
