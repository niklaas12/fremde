package fantasyserver.fremde.test;

import com.mojang.authlib.GameProfile;
import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.FremdWesen;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Gezeitenschlinge;
import fantasyserver.fremde.entity.Glimmaal;
import fantasyserver.fremde.entity.Sturmfalke;
import fantasyserver.fremde.entity.Uferschlinger;
import fantasyserver.fremde.entity.Wolkenrochen;
import fantasyserver.fremde.familie.FamilienRegister;
import fantasyserver.fremde.flug.Flugbann;
import fantasyserver.fremde.inhalt.FalkeneiBlock;
import fantasyserver.fremde.inhalt.FalkennestBlock;
import fantasyserver.fremde.inhalt.FremdeEffekte;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.spawn.Ruhe;
import fantasyserver.fremde.spawn.Spawner;
import fantasyserver.fremde.unruhe.Stufe;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.wesen.WesenRegister;
import fantasyserver.fremde.zivil.Zivilisation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.UUID;

import static fantasyserver.fremde.test.TestHilfe.kreativer;

/**
 * Welle 3c (Tiefe Fremde, Wasser und Himmel): Gezeitenschlinge, Glimmaal, Sturmfalke und Wolkenrochen
 * (docs/fremde/02-wesen.md, 05-systematik.md und 06-flugbann.md).
 */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class Welle3cTests
{
    private static final String TEMPLATE = "leer";

    /** Plattform in eigener Hoehe je Test (190 bis 240): darunter liegen die Tests der frueheren Wellen. */
    private static BlockPos plattform(final GameTestHelper h, final int hoehe, final Block boden, final int r)
    {
        final BlockPos p = h.absolutePos(new BlockPos(1, 0, 1)).above(hoehe);
        TestChunks.laden(h, p, r + 4);
        for (int dx = -r; dx <= r; dx++)
        {
            for (int dz = -r; dz <= r; dz++)
            {
                h.getLevel().setBlock(p.offset(dx, -1, dz), boden.defaultBlockState(), 3);
                for (int dy = 0; dy < 5; dy++)
                {
                    h.getLevel().setBlock(p.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
        return p;
    }

    /** Becken: Steinboden, darueber {@code tiefe} Bloecke Wasser mit Steinrand, darueber Luft. */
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

    private static void abbauen(final GameTestHelper h, final BlockPos p, final int r, final int hoehe)
    {
        for (int dx = -r - 1; dx <= r + 1; dx++)
        {
            for (int dz = -r - 1; dz <= r + 1; dz++)
            {
                for (int dy = -1; dy <= hoehe; dy++)
                {
                    h.getLevel().setBlock(p.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
        h.getLevel().getEntitiesOfClass(Entity.class, new AABB(p).inflate(r + 3, hoehe + 3, r + 3),
                e -> e instanceof FremdWesen || e instanceof ItemEntity || e instanceof Boat || e.getType() == EntityType.PIG
                        || e.getType() == EntityType.ZOMBIE).forEach(Entity::discard);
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

    private static FakePlayer spieler(final GameTestHelper h, final String name)
    {
        final FakePlayer p = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.nameUUIDFromBytes(name.getBytes()), name));
        p.removeAllEffects();
        p.getAbilities().mayfly = false;
        p.getAbilities().flying = false;
        p.getInventory().clearContent();
        return p;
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

    private static Holder<Biome> biom(final GameTestHelper h, final ResourceKey<Biome> key)
    {
        return h.getLevel().registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(key);
    }

    private static double gewicht(final GameTestHelper h, final WesenDefinition d, final String saison, final ResourceKey<Biome> biom,
                                  final Spawner.Lage lage, final int licht, final boolean tag)
    {
        return Spawner.gewicht(d, d.heimatring(), 1.0, new Spawner.Umstaende(3, Stufe.STILL, 0, saison, biom(h, biom), lage, licht, tag),
                0, 0.3, 0.03);
    }

    @GameTest(template = TEMPLATE)
    public static void datenUndRegeln(final GameTestHelper h)
    {
        for (final String n : List.of("gezeitenschlinge", "glimmaal", "sturmfalke", "wolkenrochen"))
        {
            final var def = WesenRegister.get(Fremde.id(n));
            h.assertTrue(def != null && def.heimatring() == 3, n + " fehlt oder nicht in Ring 3");
            h.assertTrue(def.pruefe().isEmpty(), n + ": " + def.pruefe());
            final LootTable t = h.getLevel().getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Fremde.id("entities/" + n)));
            h.assertTrue(t != LootTable.EMPTY, "Loot-Tabelle fehlt: " + n);
        }
        h.assertTrue(WesenRegister.get(Fremde.id("gezeitenschlinge")).daten().familie().equals(Fremde.id("fangarmwesen")), "Gezeitenschlinge bei den Fangarmwesen");
        h.assertTrue(WesenRegister.get(Fremde.id("glimmaal")).daten().familie().equals(Fremde.id("schlinger")), "Glimmaal bei den Schlingern");
        h.assertTrue(WesenRegister.get(Fremde.id("sturmfalke")).daten().familie().equals(Fremde.id("greifvoegel")), "Sturmfalke bei den Greifvoegeln");
        h.assertTrue(WesenRegister.get(Fremde.id("wolkenrochen")).daten().familie().equals(Fremde.id("himmelsrochen")), "Wolkenrochen bei den Himmelsrochen");
        h.assertTrue(FamilienRegister.bekannt(Fremde.id("himmelsrochen")), "neue Familie Himmelsrochen geladen");
        h.assertTrue(FremdeSounds.SOUNDS.getEntries().size() >= 156, "Sounds registriert: " + FremdeSounds.SOUNDS.getEntries().size());

        // Gezeitenschlinge und Glimmaal: nur im Wasser der Tiefsee, der Glimmaal nur nachts
        final WesenDefinition schlinge = WesenRegister.get(Fremde.id("gezeitenschlinge"));
        h.assertTrue(gewicht(h, schlinge, "sommer", Biomes.DEEP_OCEAN, Spawner.Lage.WASSER, 8, true) > 0, "Gezeitenschlinge in der Tiefsee");
        h.assertTrue(gewicht(h, schlinge, "sommer", Biomes.OCEAN, Spawner.Lage.WASSER, 8, true) == 0, "nicht im flachen Ozean");
        h.assertTrue(gewicht(h, schlinge, "sommer", Biomes.DEEP_OCEAN, Spawner.Lage.OBERFLAECHE, 8, true) == 0, "nicht an Land");
        final WesenDefinition aal = WesenRegister.get(Fremde.id("glimmaal"));
        h.assertTrue(gewicht(h, aal, "winter", Biomes.DEEP_COLD_OCEAN, Spawner.Lage.WASSER, 0, false) > 0, "Glimmaal nachts in der Tiefsee");
        h.assertTrue(gewicht(h, aal, "winter", Biomes.DEEP_COLD_OCEAN, Spawner.Lage.WASSER, 15, true) == 0, "nicht am Tag");
        h.assertTrue(Spawner.wasserwesen(FremdeEntities.GEZEITENSCHLINGE.get()) && Spawner.wasserwesen(FremdeEntities.GLIMMAAL.get()),
                "beide spawnen unter der Wasseroberflaeche");
        // Sturmfalke: tagsueber im Gebirge, im Sommer und Herbst
        final WesenDefinition falke = WesenRegister.get(Fremde.id("sturmfalke"));
        h.assertTrue(gewicht(h, falke, "sommer", Biomes.STONY_PEAKS, Spawner.Lage.OBERFLAECHE, 15, true) > 0, "Sturmfalke im Gebirge");
        h.assertTrue(gewicht(h, falke, "sommer", Biomes.STONY_PEAKS, Spawner.Lage.OBERFLAECHE, 4, false) == 0, "nicht nachts");
        h.assertTrue(gewicht(h, falke, "winter", Biomes.STONY_PEAKS, Spawner.Lage.OBERFLAECHE, 15, true) == 0, "nicht im Winter");
        h.assertTrue(gewicht(h, falke, "sommer", Biomes.PLAINS, Spawner.Lage.OBERFLAECHE, 15, true) == 0, "nicht in der Ebene");
        // Wolkenrochen: Himmelsjaeger, den nimmt der normale Spawner nie
        final WesenDefinition rochen = WesenRegister.get(Fremde.id("wolkenrochen"));
        h.assertTrue(Flugbann.himmelsjaeger(rochen), "Wolkenrochen ist Himmelsjaeger");
        for (final Spawner.Lage lage : Spawner.Lage.values())
        {
            h.assertTrue(gewicht(h, rochen, "sommer", Biomes.PLAINS, lage, 15, true) == 0, "Normaler Spawner nimmt den Wolkenrochen nicht (" + lage + ")");
        }
        // Wolkenhaut: Zutat fuer den Trank des Langsamen Falls
        final ItemStack seltsam = PotionContents.createItemStack(Items.POTION, Potions.AWKWARD);
        final ItemStack haut = new ItemStack(FremdeItems.WOLKENHAUT.get());
        h.assertTrue(h.getLevel().potionBrewing().hasMix(seltsam, haut), "Wolkenhaut braut im seltsamen Trank");
        final ItemStack trank = h.getLevel().potionBrewing().mix(haut, seltsam);
        h.assertTrue(trank.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).is(Potions.SLOW_FALLING), "ergibt Langsamen Fall");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public static void gezeitenschlingeZiehtInDieTiefe(final GameTestHelper h)
    {
        final BlockPos p = becken(h, 206, 3, 5);
        final Gezeitenschlinge schlinge = setze(h, FremdeEntities.GEZEITENSCHLINGE.get(), p.above());
        // Ein FakePlayer kann nicht in Boote steigen, der Testspieler des Frameworks ist fest im Kreativmodus
        final ServerPlayer opfer = ueberlebender(h);
        opfer.moveTo(p.getX() + 0.5, p.getY() + 4, p.getZ() + 2.5);
        final Boat boot = setze(h, EntityType.BOAT, p.offset(0, 5, 2));
        opfer.startRiding(boot, true);
        h.assertTrue(opfer.getVehicle() == boot, "sitzt im Boot");
        h.assertTrue(schlinge.packen(opfer), "packt zu");
        h.assertTrue(opfer.getVehicle() == null, "reisst aus dem Boot");
        h.assertTrue(schlinge.haelt(opfer), "haelt fest");
        final FakePlayer zweiter = spieler(h, "gezeitentest_zweiter");
        h.assertFalse(schlinge.packen(zweiter), "haelt nur einen zugleich");
        opfer.setDeltaMovement(0, 0, 0);
        schlinge.ziehen(opfer);
        h.assertTrue(opfer.getDeltaMovement().y < 0, "zieht nach unten: " + opfer.getDeltaMovement());
        // Wer sie trifft, kommt frei; danach greift sie eine Weile nicht zu
        schlinge.invulnerableTime = 0;
        schlinge.hurt(h.getLevel().damageSources().playerAttack(opfer), 1f);
        h.assertFalse(schlinge.haelt(opfer), "Treffer befreit");
        h.assertTrue(schlinge.griffAbklingen() > 0, "Abklingzeit nach dem Griff");
        h.assertFalse(schlinge.packen(opfer), "waehrend der Abklingzeit kein Griff");
        // Beute wie beim Uferschlinger: nur im Wasser oder im Boot
        final Pig schwimmer = setze(h, EntityType.PIG, p.offset(1, 2, 0));
        final Pig anLand = setze(h, EntityType.PIG, p.offset(0, 6, 5));
        h.startSequence().thenWaitUntil(() -> TestHilfe.lichtDa(h, Uferschlinger.beute(schwimmer), "Schwimmer ist Beute")).thenExecute(() -> {
            h.assertFalse(Uferschlinger.beute(anLand), "an Land sicher");
            abbauen(h, p, 4, 8);
            h.getLevel().getServer().getPlayerList().remove(opfer);
        }).thenSucceed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public static void glimmaalSchlaegtImWasser(final GameTestHelper h)
    {
        final BlockPos p = becken(h, 218, 3, 3);
        final Glimmaal aal = setze(h, FremdeEntities.GLIMMAAL.get(), p.above());
        final Pig imWasser = setze(h, EntityType.PIG, p.offset(2, 1, 0));
        final Pig anLand = setze(h, EntityType.PIG, p.offset(0, 4, 0));
        final Uferschlinger fremd = setze(h, FremdeEntities.UFERSCHLINGER.get(), p.offset(-2, 1, 0));
        // Niemand schwimmt umher: Beruehrt ihn das Schwein vorher, schlaegt der Aal von selbst und ist schon in der Abklingzeit
        aal.setNoAi(true);
        imWasser.setNoAi(true);
        // Sonst faellt es ins Becken, waehrend der Nachbarchunk noch laedt
        anLand.setNoAi(true);
        fremd.setNoAi(true);
        // Erst wenn das Becken tickt, gilt das Schwein als im Wasser
        h.startSequence().thenIdle(3).thenWaitUntil(() -> h.assertTrue(imWasser.isInWater() && aal.isInWater(), "noch nicht im Wasser")).thenExecute(() -> {
            final float vorher = imWasser.getHealth();
            final float fremdVorher = fremd.getHealth();
            h.assertTrue(aal.abklingen() == 0, "noch nicht geschlagen");
            h.assertTrue(aal.schlagen() >= 1, "Stromschlag trifft");
            h.assertTrue(imWasser.getHealth() < vorher && imWasser.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "Schaden und Langsamkeit im Wasser");
            h.assertTrue(anLand.getHealth() == anLand.getMaxHealth(), "an Land nicht getroffen");
            h.assertTrue(fremd.getHealth() == fremdVorher, "Wesen der Fremde nicht getroffen");
            h.assertTrue(aal.abklingen() > 0 && aal.schlagen() == 0, "danach Abklingzeit");
            abbauen(h, p, 4, 6);
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE)
    public static void sturmfalkeNistetUndVerteidigt(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 190, Blocks.STONE, 6);
        final boolean bewohnt = Ruhe.bewohnt(Zivilisation.grad(h.getLevel(), p));
        final Mob m = Spawner.spawne(h.getLevel(), FremdeEntities.STURMFALKE.get(), p, MobSpawnType.EVENT);
        h.assertTrue(m instanceof Sturmfalke, "Sturmfalke gespawnt");
        final Sturmfalke falke = (Sturmfalke) m;
        falke.setPersistenceRequired();
        if (bewohnt)
        {
            // Zivilisationsbloecke anderer Tests machen den Ort bewohnt: dort baut er kein Nest
            h.assertTrue(falke.nest() == null, "kein Nest an bewohnten Orten");
            h.getLevel().setBlock(p, FremdeItems.FALKENNEST.get().defaultBlockState(), 3);
            falke.setzeNest(p);
        }
        final BlockState nest = h.getLevel().getBlockState(p);
        h.assertTrue(nest.is(FremdeItems.FALKENNEST.get()) && nest.getValue(FalkennestBlock.EI), "Nest mit Ei");
        h.assertTrue(p.equals(falke.nest()), "Falke kennt sein Nest");
        if (!bewohnt)
        {
            final Mob partner = Spawner.spawne(h.getLevel(), FremdeEntities.STURMFALKE.get(), p.east(3), MobSpawnType.EVENT);
            h.assertTrue(partner instanceof Sturmfalke s && p.equals(s.nest()), "Partner bezieht dasselbe Nest");
            h.assertTrue(h.getLevel().getBlockState(p.east(3)).isAir(), "kein zweites Nest");
            partner.discard();
        }
        // Revier: zu Fuss 12 Bloecke, Fliegende 24
        final FakePlayer wanderer = spieler(h, "falkentest_wanderer");
        wanderer.moveTo(p.getX() + 5.5, p.getY(), p.getZ() + 0.5);
        h.assertTrue(falke.imRevier(wanderer), "nah am Nest im Revier");
        wanderer.moveTo(p.getX() + 20.5, p.getY(), p.getZ() + 0.5);
        h.assertFalse(falke.imRevier(wanderer), "20 Bloecke entfernt zu Fuss nicht");
        wanderer.getAbilities().mayfly = true;
        wanderer.getAbilities().flying = true;
        h.assertTrue(falke.imRevier(wanderer), "fliegend schon aus 20 Bloecken");
        h.assertTrue(Sturmfalke.bannt(wanderer), "Fliegende trifft er mit Flugbann");
        wanderer.getAbilities().flying = false;
        wanderer.getAbilities().mayfly = false;
        h.assertFalse(Sturmfalke.bannt(wanderer), "Wer laeuft, bekommt keinen Bann");
        // Stoss aus dem Sturzflug
        final Pig ziel = setze(h, EntityType.PIG, p.offset(0, 1, 1));
        ziel.setNoGravity(true);
        h.assertTrue(falke.stossen(ziel), "Stoss trifft");
        h.assertFalse(ziel.hasEffect(FremdeEffekte.FLUGBANN), "kein Flugbann fuer Nichtflieger");
        // Ei nehmen: die Falken des Nests werden wuetend
        wanderer.moveTo(p.getX() + 2.5, p.getY(), p.getZ() + 0.5);
        falke.setTarget(null);
        FalkennestBlock.eiNehmen(h.getLevel(), p, nest, wanderer);
        h.assertTrue(wanderer.getInventory().countItem(FremdeItems.FALKENEI_ITEM.get()) == 1, "Ei im Inventar");
        h.assertFalse(h.getLevel().getBlockState(p).getValue(FalkennestBlock.EI), "Nest leer");
        h.assertTrue(falke.getTarget() == wanderer && falke.zornZeit() > 0, "Falke verfolgt den Dieb");
        falke.setTarget(null);
        wanderer.getInventory().clearContent();
        abbauen(h, p, 6, 5);
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void falkeneiSchluepftZahm(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 198, Blocks.STONE, 4);
        // Ohne Spieler in der Naehe reift es nicht (hoch ueber allen anderen Tests)
        final BlockPos einsam = p.above(40);
        h.getLevel().setBlock(einsam.below(), Blocks.STONE.defaultBlockState(), 3);
        h.getLevel().setBlock(einsam, FremdeItems.FALKENEI.get().defaultBlockState(), 3);
        h.assertFalse(FalkeneiBlock.brueten(h.getLevel(), einsam, h.getLevel().getBlockState(einsam)), "ohne Spieler kein Brueten");
        h.getLevel().setBlock(einsam, Blocks.AIR.defaultBlockState(), 3);
        h.getLevel().setBlock(einsam.below(), Blocks.AIR.defaultBlockState(), 3);

        final ServerPlayer herr = kreativer(h);
        herr.moveTo(p.getX() + 2.5, p.getY(), p.getZ() + 0.5);
        h.getLevel().setBlock(p, FremdeItems.FALKENEI.get().defaultBlockState(), 3);
        for (int stufe = 1; stufe <= 2; stufe++)
        {
            h.assertTrue(FalkeneiBlock.brueten(h.getLevel(), p, h.getLevel().getBlockState(p)), "brutet");
            h.assertTrue(h.getLevel().getBlockState(p).getValue(FalkeneiBlock.SCHLUPF) == stufe, "Stufe " + stufe);
        }
        h.assertTrue(FalkeneiBlock.brueten(h.getLevel(), p, h.getLevel().getBlockState(p)), "schluepft");
        h.assertTrue(h.getLevel().getBlockState(p).isAir(), "Ei ist fort");
        final List<Sturmfalke> kueken = h.getLevel().getEntitiesOfClass(Sturmfalke.class, new AABB(p).inflate(2));
        h.assertTrue(kueken.size() == 1, "ein Kueken: " + kueken.size());
        final Sturmfalke k = kueken.get(0);
        h.assertTrue(k.isBaby() && k.isTame() && k.isOwnedBy(herr), "zahmes Kueken des naechsten Spielers");
        h.assertFalse(k.wild(), "zaehlt nicht fuer Caps und Zurueckdraengen");
        // Spaeher: erwachsen markiert er feindliche Wesen in der Naehe des Besitzers
        k.setAge(0);
        final Zombie feind = setze(h, EntityType.ZOMBIE, p.offset(-3, 0, 0));
        final Pig schwein = setze(h, EntityType.PIG, p.offset(0, 0, 3));
        h.assertTrue(k.markieren(herr) >= 1, "markiert");
        h.assertTrue(feind.hasEffect(MobEffects.GLOWING), "Feind leuchtet");
        h.assertFalse(schwein.hasEffect(MobEffects.GLOWING), "Schwein nicht");
        k.discard();
        abbauen(h, p, 4, 5);
        h.getLevel().getServer().getPlayerList().remove(herr);
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void wolkenrochenBanntImFeld(final GameTestHelper h)
    {
        final BlockPos p = h.absolutePos(new BlockPos(1, 230, 1));
        final Wolkenrochen rochen = setze(h, FremdeEntities.WOLKENROCHEN.get(), p);
        final FakePlayer flieger = spieler(h, "rochentest_flieger");
        flieger.moveTo(p.getX() + 10.5, p.getY(), p.getZ() + 0.5);
        flieger.getAbilities().mayfly = true;
        flieger.getAbilities().flying = true;
        Flugbann.pruefe(h.getLevel(), flieger, 20);
        final boolean frei = Flugbann.zustand(flieger).frei();
        h.assertTrue(Flugbann.imBannfeld(flieger) == !frei, "Bannfeld nur ausserhalb freier Orte");
        // Wolkenrochen.bannfeld() sucht Spieler in der Welt, FakePlayer stehen dort nicht: Feldwirkung direkt
        if (!frei)
        {
            Flugbann.bannfeld(flieger);
            h.assertFalse(flieger.getAbilities().flying, "Flug erloschen");
            h.assertTrue(flieger.hasEffect(FremdeEffekte.FLUGBANN) && !flieger.hasEffect(MobEffects.SLOW_FALLING), "Bann ohne Langsamen Fall");
            h.assertTrue(flieger.getEffect(FremdeEffekte.FLUGBANN).getDuration() <= Flugbann.BANNFELD_TICKS, "kurzer Bann im Feld");
            flieger.getAbilities().flying = true;
            Flugbann.bannfeld(flieger);
            h.assertTrue(flieger.getEffect(FremdeEffekte.FLUGBANN).getDuration() <= Flugbann.BANNFELD_TICKS, "wird aufgefrischt, nicht verlaengert");
        }
        flieger.removeAllEffects();
        flieger.getAbilities().flying = false;
        h.assertFalse(Flugbann.imBannfeld(flieger), "wer nicht fliegt, steht in keinem Bannfeld");
        h.assertTrue(rochen.bannfeld() == 0, "ohne echte Flieger in der Naehe kein Bann");
        // Nur fuer hoch Fliegende: das Feld reicht von Y 140 nicht weiter hinab als sein Radius
        final WesenDefinition def = WesenRegister.get(Fremde.id("wolkenrochen"));
        flieger.moveTo(p.getX() + 0.5, 100, p.getZ() + 0.5);
        h.assertFalse(Flugbann.hochGenug(def, flieger), "zu tief fuer den Wolkenrochen");
        flieger.moveTo(p.getX() + 0.5, Wolkenrochen.MIN_HOEHE, p.getZ() + 0.5);
        h.assertTrue(Flugbann.hochGenug(def, flieger), "hoch genug");
        h.assertTrue(Flugbann.hochGenug(WesenRegister.get(Fremde.id("windreisser")), flieger), "fuer andere Himmelsjaeger egal");
        // Vertreiben: ein Treffer verscheucht ihn
        rochen.hurt(h.getLevel().damageSources().playerAttack(flieger), 1f);
        h.assertTrue(rochen.vertrieben(), "vertrieben");
        h.assertTrue(rochen.getTarget() == null, "greift nie an");
        flieger.getAbilities().flying = false;
        flieger.getAbilities().mayfly = false;
        Flugbann.abgemeldet(flieger.getUUID());
        rochen.discard();
        h.succeed();
    }
}
