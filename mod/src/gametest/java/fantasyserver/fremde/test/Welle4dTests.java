package fantasyserver.fremde.test;

import com.mojang.authlib.GameProfile;
import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.bestiarium.Art;
import fantasyserver.fremde.bestiarium.Bestiarium;
import fantasyserver.fremde.bestiarium.BestiariumWissen;
import fantasyserver.fremde.entity.Echoschnecke;
import fantasyserver.fremde.entity.Eiskauz;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Riese;
import fantasyserver.fremde.entity.Riesenlaeufer;
import fantasyserver.fremde.entity.Sternenrochen;
import fantasyserver.fremde.entity.Sternling;
import fantasyserver.fremde.entity.Wanderer;
import fantasyserver.fremde.flug.Flugbann;
import fantasyserver.fremde.inhalt.FremdeEffekte;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.selten.Selten;
import fantasyserver.fremde.selten.SeltenDefinition;
import fantasyserver.fremde.selten.SeltenRegister;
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
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.UUID;

import static fantasyserver.fremde.test.TestHilfe.kreativer;

/**
 * Welle 4d (seltene Arten des Unbekannten): Prachtlaeufer, Gletscherbaer, Prismenhaeuter, Bluetenwanderer, Moosriese, die
 * verborgenen Arten Eiskauz, Echoschnecke und Sternling und die Legende Sternenrochen (docs/fremde/03-bestiarium.md,
 * Abschnitt 5d). Jeder Test hat seine eigene Hoehe (138, 144, 240, 372, 376), die keine andere Testklasse nutzt.
 */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class Welle4dTests
{
    private static final String TEMPLATE = "leer";
    private static final List<String> VARIANTEN = List.of("prachtlaeufer", "gletscherbaer", "prismenhaeuter", "bluetenwanderer", "moosriese");
    private static final List<String> NEU = List.of("eiskauz", "echoschnecke", "sternling", "sternenrochen");

    private static BlockPos plattform(final GameTestHelper h, final int oben, final Block boden, final int r)
    {
        final BlockPos p = h.absolutePos(new BlockPos(1, 0, 1)).above(oben);
        TestChunks.laden(h, p, r + 4);
        for (int dx = -r; dx <= r; dx++)
        {
            for (int dz = -r; dz <= r; dz++)
            {
                h.getLevel().setBlock(p.offset(dx, -1, dz), boden.defaultBlockState(), 3);
                for (int dy = 0; dy < 3; dy++)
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
                h.getLevel().setBlock(p.offset(dx, -1, dz), Blocks.AIR.defaultBlockState(), 3);
            }
        }
        h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(p).inflate(r + 2, 4, r + 2)).forEach(Entity::discard);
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

    /** Testspieler des Frameworks (Kreativ): fuer Segen, Fuettern und Besitz. */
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

    /** Wie {@link #spieler}, aber im Ueberlebensmodus: Kreative verscheuchen nichts. */
    private static ServerPlayer ueberlebender(final GameTestHelper h, final BlockPos pos)
    {
        final CommonListenerCookie keks = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "test-4d"), false);
        final ServerPlayer s = new ServerPlayer(h.getLevel().getServer(), h.getLevel(), keks.gameProfile(), keks.clientInformation());
        TestHilfe.anmelden(h, s, keks);
        s.setGameMode(GameType.SURVIVAL);
        s.teleportTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        Bestiarium.wissen(s).leeren();
        Bestiarium.wissen(s).setzeBuchErhalten(true);
        return s;
    }

    private static void weg(final GameTestHelper h, final ServerPlayer s)
    {
        Bestiarium.abgemeldet(s.getUUID());
        h.getLevel().getServer().getPlayerList().remove(s);
    }

    private static boolean loot(final GameTestHelper h, final String pfad)
    {
        return h.getLevel().getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Fremde.id(pfad))) != LootTable.EMPTY;
    }

    private static Selten.Umstaende umstaende(final long zeit, final boolean regen)
    {
        return new Selten.Umstaende(4, Stufe.STILL, 0, "winter", zeit, 2, regen);
    }

    @GameTest(template = TEMPLATE)
    public static void datenUndRegeln(final GameTestHelper h)
    {
        // Seltene Arten: an ihrer Grundart, etwa eine von hundert, mit eigener Beute und eigenem Eintrag
        final String[][] traeger = {{"riesenlaeufer", "prachtlaeufer"}, {"firnbaer", "gletscherbaer"}, {"kristallhaeuter", "prismenhaeuter"},
                {"wanderer", "bluetenwanderer"}, {"riese", "moosriese"}};
        for (final String[] t : traeger)
        {
            final WesenDefinition def = WesenRegister.get(Fremde.id(t[0]));
            h.assertTrue(def != null && def.daten().varianten().stream().anyMatch(v -> v.id().equals(t[1]) && Math.abs(v.chance() - 0.01) < 1e-9),
                    t[0] + " traegt " + t[1] + " mit 1 %");
            h.assertTrue(loot(h, "entities/" + t[1]), "Beute " + t[1]);
            h.assertTrue(Art.get(Fremde.id(t[1])) != null, "Eintrag " + t[1]);
        }
        h.assertTrue(loot(h, "gameplay/bluetenwanderer_ernte"), "Ernte des Bluetenwanderers");
        h.assertTrue(loot(h, "blocks/prismenkristall"), "Prismenkristall laesst sich abbauen");
        h.assertTrue(FremdeItems.PRISMENKRISTALL.get().defaultBlockState().getLightEmission() == 12, "Prismenkristall leuchtet (12)");

        // Verborgene Arten und Legende
        for (final String n : NEU)
        {
            final SeltenDefinition def = SeltenRegister.get(Fremde.id(n));
            h.assertTrue(def != null && def.daten().ringe().equals(List.of(4)), n + ": nur Ring 4");
            h.assertTrue(loot(h, "entities/" + n), "Beute " + n);
            h.assertTrue(Art.get(Fremde.id(n)) != null, "Eintrag " + n);
        }
        h.assertTrue(SeltenRegister.get(Fremde.id("sternenrochen")).legendaer(), "Sternenrochen ist legendaer");
        h.assertTrue(FremdeSounds.STERNENROCHEN_SEGEN.get() != null && FremdeSounds.ECHOSCHNECKE_FRESSEN.get() != null, "Sounds registriert");

        // Wetter "klar": Sternling und Sternenrochen nur nachts ohne Regen
        final SeltenDefinition sternling = SeltenRegister.get(Fremde.id("sternling"));
        h.assertTrue(Selten.amSpieler(sternling, umstaende(18000, false)) == Selten.Grund.JA, "Sternling in klarer Nacht");
        h.assertTrue(Selten.amSpieler(sternling, umstaende(18000, true)) == Selten.Grund.WETTER, "nicht bei Regen");
        h.assertTrue(Selten.amSpieler(sternling, umstaende(6000, false)) == Selten.Grund.ZEIT, "nicht am Tag");
        h.assertTrue(Selten.amSpieler(sternling, new Selten.Umstaende(3, Stufe.STILL, 0, "winter", 18000, 2, false)) == Selten.Grund.RING,
                "nicht in Ring 3");
        // Schnee ohne Regen am Spieler ist nicht klar (Schneefall)
        h.assertTrue(Selten.amSpieler(sternling, new Selten.Umstaende(4, Stufe.STILL, 0, "winter", 18000, 2, false, false)) == Selten.Grund.WETTER,
                "nicht bei Schneefall");
        final SeltenDefinition kauz = SeltenRegister.get(Fremde.id("eiskauz"));
        h.assertTrue(Selten.amSpieler(kauz, umstaende(18000, true)) == Selten.Grund.JA, "Eiskauz ist das Wetter gleich");
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void seltenesVerhalten(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 138, Blocks.STONE, 4);
        // Reittiere wuerfeln ihre Werte nicht mehr aus: der Riesenlaeufer hat sein festes Tempo
        final Riesenlaeufer laeufer = setze(h, FremdeEntities.RIESENLAEUFER.get(), p);
        laeufer.finalizeSpawn(h.getLevel(), new DifficultyInstance(h.getLevel().getDifficulty(), 0, 0, 0), MobSpawnType.EVENT, null);
        h.assertTrue(Math.abs(laeufer.getAttributeBaseValue(Attributes.MOVEMENT_SPEED) - Riesenlaeufer.TEMPO) < 1e-9,
                "festes Tempo nach dem Spawnen: " + laeufer.getAttributeBaseValue(Attributes.MOVEMENT_SPEED));
        h.assertTrue(laeufer.getMaxHealth() == 30, "festes Leben: " + laeufer.getMaxHealth());
        laeufer.setzeVariante(Riesenlaeufer.PRACHTLAEUFER);
        h.assertTrue(laeufer.getAttributeBaseValue(Attributes.MOVEMENT_SPEED) == Riesenlaeufer.PRACHT_TEMPO
                && laeufer.getAttributeBaseValue(Attributes.JUMP_STRENGTH) == Riesenlaeufer.PRACHT_SPRUNG, "Prachtlaeufer schneller und sprungkraeftiger");
        h.assertTrue(laeufer.getLootTable().location().equals(Fremde.id("entities/prachtlaeufer")), "Prachtlaeufer hat eigene Beute");

        // Bluetenwanderer: Blueten statt Saaten
        final Wanderer wanderer = setze(h, FremdeEntities.WANDERER.get(), p.offset(0, 0, 3));
        h.assertTrue(wanderer.ernteTabelle() != Wanderer.BLUETEN_ERNTE, "normaler Wanderer: Saaten");
        wanderer.setzeVariante(Wanderer.BLUETENWANDERER);
        h.assertTrue(wanderer.ernteTabelle() == Wanderer.BLUETEN_ERNTE, "Bluetenwanderer: Blueten");
        h.assertTrue(wanderer.getLootTable().location().equals(Fremde.id("entities/bluetenwanderer")), "Bluetenwanderer hat eigene Beute");

        // Moosriese: auch bei Unruhe nie feindlich
        final Riese riese = setze(h, FremdeEntities.RIESE.get(), p.offset(-3, 0, 0));
        riese.setzeVariante(Riese.MOOSRIESE);
        final long region = Unruhe.region(riese.blockPosition());
        final UnruheDaten unruhe = UnruheDaten.get(h.getLevel().getServer());
        final long jetzt = FremdeDaten.get(h.getLevel().getServer()).aktiveTicks();
        unruhe.setze(region, 70, jetzt);
        riese.ortPruefen();
        final boolean feindlich = riese.feindlich();
        unruhe.setze(region, 0, jetzt);
        h.assertFalse(feindlich, "Moosriese bei Unruhe nicht feindlich");
        h.assertTrue(riese.getLootTable().location().equals(Fremde.id("entities/moosriese")), "Moosriese hat eigene Beute");

        // Die Variante bleibt beim Speichern erhalten (Reittier und Wanderer tragen sie jetzt auch)
        final Riesenlaeufer kopie = FremdeEntities.RIESENLAEUFER.get().create(h.getLevel());
        kopie.load(laeufer.saveWithoutId(new net.minecraft.nbt.CompoundTag()));
        h.assertTrue(Riesenlaeufer.PRACHTLAEUFER.equals(kopie.variante()), "Variante gespeichert");
        for (final Entity e : List.of(laeufer, wanderer, riese))
        {
            e.discard();
        }
        abbauen(h, p, 4);
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void eiskauzScheuUndZahm(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 372, Blocks.SNOW_BLOCK, 4);
        final Eiskauz kauz = setze(h, FremdeEntities.EISKAUZ.get(), p);
        h.assertFalse(kauz.wild(), "zaehlt nicht fuer Caps");
        final ServerPlayer wanderer = ueberlebender(h, p.offset(3, 0, 0));
        h.assertTrue(kauz.verscheucht(wanderer), "wer aufrecht geht, verscheucht ihn");
        wanderer.setShiftKeyDown(true);
        h.assertFalse(kauz.verscheucht(wanderer), "wer schleicht, nicht");
        wanderer.setShiftKeyDown(false);
        wanderer.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.SALMON));
        h.assertFalse(kauz.verscheucht(wanderer), "wer Fisch zeigt, nicht");

        // Zaehmen: nur mit Kabeljau oder Lachs
        h.assertTrue(kauz.isFood(new ItemStack(Items.COD)) == false, "nicht zuechtbar");
        kauz.zaehmversuch(wanderer, true);
        h.assertTrue(kauz.isTame() && kauz.zahm(), "gezaehmt");
        h.assertTrue(Bestiarium.wissen(wanderer).stufe(Fremde.id("eiskauz")) == BestiariumWissen.ERFORSCHT, "gezaehmt = erforscht");
        // Nachtsicht nur nachts und nur in der Naehe
        h.assertFalse(kauz.nachtsicht(false), "am Tag keine Nachtsicht");
        h.assertTrue(kauz.nachtsicht(true) && wanderer.hasEffect(MobEffects.NIGHT_VISION), "nachts Nachtsicht");
        h.assertTrue(wanderer.getEffect(MobEffects.NIGHT_VISION).getDuration() >= 200, "flackert nicht");
        wanderer.removeAllEffects();
        wanderer.teleportTo(p.getX() + 30.5, p.getY(), p.getZ() + 0.5);
        h.assertFalse(kauz.nachtsicht(true), "zu weit weg");
        kauz.discard();
        weg(h, wanderer);
        abbauen(h, p, 4);
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void echoschneckeFuettern(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 144, Blocks.SCULK, 3);
        final Echoschnecke schnecke = setze(h, FremdeEntities.ECHOSCHNECKE.get(), p);
        final ServerPlayer s = spieler(h, p.offset(2, 0, 0));
        h.assertTrue(schnecke.fuettern(s), "frisst");
        h.assertFalse(schnecke.fuettern(s), "nur einmal pro Spieler");
        h.assertTrue(schnecke.gefuettert(s.getUUID()), "merkt sich den Spieler");
        h.assertTrue(Bestiarium.wissen(s).stufe(Fremde.id("echoschnecke")) == BestiariumWissen.ERFORSCHT, "gefuettert = erforscht");
        // Im Gehaeuse nimmt sie nur ein Viertel Schaden
        schnecke.verbergen();
        h.assertTrue(schnecke.verborgen(), "im Gehaeuse");
        final float leben = schnecke.getHealth();
        schnecke.invulnerableTime = 0;
        schnecke.hurt(h.getLevel().damageSources().generic(), 4f);
        h.assertTrue(Math.abs(leben - schnecke.getHealth() - 1f) < 0.01, "ein Viertel Schaden: " + (leben - schnecke.getHealth()));
        h.runAfterDelay(2, () -> {
            final List<ItemEntity> scherben = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(p).inflate(4),
                    e -> e.getItem().is(Items.ECHO_SHARD));
            h.assertTrue(scherben.size() == 1, "eine Echoscherbe: " + scherben.size());
            schnecke.discard();
            weg(h, s);
            abbauen(h, p, 3);
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 120)
    public static void sternlingWunsch(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 376, Blocks.GRASS_BLOCK, 3);
        final Sternling stern = setze(h, FremdeEntities.STERNLING.get(), p);
        // benannt: bleibt auch am Tag (der Testserver hat keine feste Uhrzeit)
        stern.setCustomName(Component.literal("Teststern"));
        final ServerPlayer s = spieler(h, p.offset(1, 0, 0));
        h.assertFalse(stern.wuensche(s), "nur schleichend");
        s.setShiftKeyDown(true);
        Bestiarium.wissen(s).leeren();
        h.assertTrue(stern.wuensche(s), "Wunsch erfuellt");
        h.assertFalse(s.hasEffect(MobEffects.LUCK), "verraet eine Art statt Glueck");
        final Sternling zweiter = setze(h, FremdeEntities.STERNLING.get(), p);
        zweiter.setCustomName(Component.literal("Zweiter Teststern"));
        fantasyserver.fremde.bestiarium.Art.alle().forEach(a -> Bestiarium.wissen(s).setze(a.id(),
                new BestiariumWissen.Eintrag(1, BestiariumWissen.GESICHTET, 0)));
        s.getInventory().clearContent();
        h.assertTrue(zweiter.wuensche(s), "zweiter Wunsch");
        zweiter.discard();
        h.assertTrue(s.hasEffect(MobEffects.LUCK) && s.getEffect(MobEffects.LUCK).getDuration() >= Sternling.GLUECK_TICKS - 5, "Sternenglueck fuer einen Tag");
        final int staub = s.getInventory().countItem(FremdeItems.STERNSTAUB.get());
        h.assertTrue(staub >= Sternling.STAUB_MIN && staub <= Sternling.STAUB_MAX, "etwas Sternstaub: " + staub);
        h.assertTrue(Bestiarium.wissen(s).stufe(Fremde.id("sternling")) == BestiariumWissen.ERFORSCHT, "beruehrt = erforscht");
        h.assertTrue(stern.steigtAuf(), "steigt auf");
        h.assertFalse(stern.wuensche(s), "nur ein Wunsch");
        final double y = stern.getY();
        h.succeedWhen(() -> {
            h.assertTrue(stern.isRemoved(), "noch da, Hoehe +" + (stern.getY() - y));
            weg(h, s);
            abbauen(h, p, 3);
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 160, batch = "welle4d_rochen")
    public static void sternenrochenSegenUndErlegen(final GameTestHelper h)
    {
        final BlockPos p = h.absolutePos(new BlockPos(1, 0, 1)).above(240);
        TestChunks.laden(h, p, 8);
        final Sternenrochen rochen = setze(h, FremdeEntities.STERNENROCHEN.get(), p);
        rochen.setCustomName(Component.literal("Testrochen"));
        h.assertFalse(rochen.wild(), "zaehlt nicht fuer Caps");
        final ServerPlayer s = spieler(h, p.offset(0, -2, 0));
        h.assertTrue(rochen.segne(s), "erster Segen");
        h.assertTrue(s.hasEffect(FremdeEffekte.HIMMELSSEGEN) && s.getEffect(FremdeEffekte.HIMMELSSEGEN).getDuration() >= 24000 - 5,
                "Himmelssegen fuer einen Tag");
        h.assertFalse(rochen.segne(s), "nur einmal je Erscheinen");
        h.assertTrue(s.getInventory().countItem(FremdeItems.STERNENSCHUPPE.get()) == 1, "genau eine Sternenschuppe");
        h.assertTrue(Bestiarium.wissen(s).stufe(Fremde.id("sternenrochen")) == BestiariumWissen.ERFORSCHT, "beruehrt = erforscht");

        // Himmelssegen: keine Beute der Himmelsjaeger, kein Bannfeld, keine Sturzschaeden
        final FakePlayer flieger = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.nameUUIDFromBytes("rochentest".getBytes()), "rochentest"));
        flieger.removeAllEffects();
        flieger.getAbilities().mayfly = true;
        flieger.getAbilities().flying = true;
        flieger.addEffect(new net.minecraft.world.effect.MobEffectInstance(FremdeEffekte.HIMMELSSEGEN, 200));
        Flugbann.pruefe(h.getLevel(), flieger, 20);
        h.assertTrue(Flugbann.gesegnet(flieger), "gesegnet");
        h.assertFalse(Flugbann.beute(flieger), "keine Beute der Himmelsjaeger");
        h.assertFalse(Flugbann.imBannfeld(flieger), "kein Bannfeld");
        final float[] sturz = CommonHooks.onLivingFall(flieger, 20f, 1f);
        h.assertTrue(sturz != null && sturz[1] == 0f, "keine Sturzschaeden");
        flieger.removeAllEffects();
        final float[] ohne = CommonHooks.onLivingFall(flieger, 20f, 1f);
        h.assertTrue(ohne != null && ohne[1] == 1f, "ohne Segen Sturzschaeden");
        flieger.getAbilities().flying = false;
        flieger.getAbilities().mayfly = false;
        Flugbann.abgemeldet(flieger.getUUID());

        // Getroffen steigt er auf
        rochen.invulnerableTime = 0;
        rochen.hurt(h.getLevel().damageSources().generic(), 1f);
        h.assertTrue(rochen.steigtAuf(), "getroffen steigt er auf");

        // Erlegen: Region erwacht, kehrt fuer den Spieler nie wieder
        final long region = Unruhe.region(rochen.blockPosition());
        UnruheDaten.get(h.getLevel().getServer()).setze(region, 0, FremdeDaten.get(h.getLevel().getServer()).aktiveTicks());
        rochen.die(s.damageSources().playerAttack(s));
        h.assertTrue(FremdeDaten.get(h.getLevel().getServer()).verwirkt(Fremde.id("sternenrochen"), s.getUUID()), "kehrt fuer diesen Spieler nie wieder");
        h.assertTrue(Unruhe.stufe(h.getLevel().getServer(), rochen.blockPosition()) == Stufe.ERWACHT, "Region erwacht");
        UnruheDaten.get(h.getLevel().getServer()).setze(region, 0, FremdeDaten.get(h.getLevel().getServer()).aktiveTicks());
        rochen.discard();
        weg(h, s);

        // Neugier: ein zweiter Rochen sinkt zum stillen Schleicher herab
        final Sternenrochen neugierig = setze(h, FremdeEntities.STERNENROCHEN.get(), p.above(12));
        neugierig.setCustomName(Component.literal("Testrochen"));
        final ServerPlayer still = spieler(h, p);
        still.setShiftKeyDown(true);
        final double start = neugierig.getY();
        h.onEachTick(() -> still.teleportTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5));
        h.succeedWhen(() -> {
            h.assertTrue(neugierig.neugierig() == still, "noch nicht neugierig (Tick " + neugierig.tickCount + ")");
            h.assertTrue(neugierig.getY() < start - 1, "sinkt herab: " + (neugierig.getY() - start));
            neugierig.discard();
            weg(h, still);
        });
    }
}
