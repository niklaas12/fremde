package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.bestiarium.Bestiarium;
import fantasyserver.fremde.bestiarium.BestiariumWissen;

import fantasyserver.fremde.entity.Aschbaer;
import fantasyserver.fremde.entity.Bernsteinkaefer;
import fantasyserver.fremde.entity.Felsenmurmel;
import fantasyserver.fremde.entity.FremdWesen;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Gezeitenschlinge;
import fantasyserver.fremde.entity.Horntraeger;
import fantasyserver.fremde.entity.Moosmorchel;
import fantasyserver.fremde.entity.Neumondqualle;
import fantasyserver.fremde.entity.Sturmfalke;
import fantasyserver.fremde.entity.Tiefennautilus;
import fantasyserver.fremde.entity.Varianten;
import fantasyserver.fremde.inhalt.FalkeneiBlock;
import fantasyserver.fremde.inhalt.FalkennestBlock;
import fantasyserver.fremde.inhalt.FremdeEffekte;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.inhalt.HonigvorratBlock;
import fantasyserver.fremde.inhalt.MorchelsporenItem;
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
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static fantasyserver.fremde.test.TestHilfe.kreativer;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;

/**
 * Welle 3d (seltene Arten der Tiefen Fremde): Goldhorn, Honigbaer, Juwelkaefer, Weissfalke, Perlmuttschlinge, die verborgenen
 * Arten Felsenmurmel, Tiefennautilus und Moosmorchel und die Legende Neumondqualle (docs/fremde/03-bestiarium.md, Abschnitt 5c).
 */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class Welle3dTests
{
    private static final String TEMPLATE = "leer";

    /** Plattform in eigener Hoehe je Test (246 bis 290): darunter liegen die Tests der frueheren Wellen. */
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

    /** Becken: Steinboden, darueber {@code tiefe} Bloecke Wasser mit Steinrand. */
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
                for (int dy = 0; dy < tiefe + 2; dy++)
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
                for (int dy = -2; dy <= hoehe; dy++)
                {
                    h.getLevel().setBlock(p.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
        h.getLevel().getEntitiesOfClass(Entity.class, new AABB(p).inflate(r + 3, hoehe + 3, r + 3),
                e -> e instanceof FremdWesen || e instanceof ItemEntity || e.getType() == EntityType.PIG || e.getType() == EntityType.ZOMBIE)
                .forEach(Entity::discard);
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

    private static void weg(final GameTestHelper h, final ServerPlayer s)
    {
        Bestiarium.abgemeldet(s.getUUID());
        h.getLevel().getServer().getPlayerList().remove(s);
    }

    private static Holder<Biome> biom(final GameTestHelper h, final ResourceKey<Biome> key)
    {
        return h.getLevel().registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(key);
    }

    private static boolean loot(final GameTestHelper h, final String pfad)
    {
        return h.getLevel().getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Fremde.id(pfad))) != LootTable.EMPTY;
    }

    private static Selten.Umstaende umstaende(final String saison, final long zeit, final int mond)
    {
        return new Selten.Umstaende(3, Stufe.STILL, 0, saison, zeit, mond);
    }

    @GameTest(template = TEMPLATE)
    public static void datenUndRegeln(final GameTestHelper h)
    {
        // Seltene Arten: je 1 % anstelle der verwandten Art
        for (final String[] paar : List.of(new String[] {"horntraeger", "goldhorn"}, new String[] {"aschbaer", "honigbaer"},
                new String[] {"bernsteinkaefer", "juwelkaefer"}, new String[] {"sturmfalke", "weissfalke"},
                new String[] {"gezeitenschlinge", "perlmuttschlinge"}))
        {
            final WesenDefinition def = WesenRegister.get(Fremde.id(paar[0]));
            h.assertTrue(def.daten().varianten().stream().anyMatch(v -> v.id().equals(paar[1]) && Math.abs(v.chance() - 0.01) < 1e-9),
                    paar[1] + " mit 1 % bei " + paar[0]);
            h.assertTrue(paar[1].equals(Varianten.waehle(def, "sommer", 0.005)), paar[1] + " beim kleinen Wurf");
            h.assertTrue(Varianten.waehle(def, "sommer", 0.5).isEmpty(), "sonst die Grundform");
            h.assertTrue(loot(h, "entities/" + paar[1]), "Loot-Tabelle " + paar[1]);
        }
        // Verborgene Arten und Legende im Datapack
        for (final String n : List.of("felsenmurmel", "tiefennautilus", "moosmorchel", "neumondqualle"))
        {
            final SeltenDefinition d = SeltenRegister.get(Fremde.id(n));
            h.assertTrue(d != null && d.pruefe().isEmpty(), n + ": " + (d == null ? "fehlt" : d.pruefe()));
            h.assertTrue(d.daten().ringe().equals(List.of(3)), n + " nur in Ring 3");
            h.assertTrue(d.legendaer() == n.equals("neumondqualle"), n + " Seltenheit");
            h.assertTrue(loot(h, "entities/" + n), "Loot-Tabelle " + n);
        }
        // Felsenmurmel: Berge, Sommer, tagsueber
        final SeltenDefinition murmel = SeltenRegister.get(Fremde.id("felsenmurmel"));
        h.assertTrue(Selten.amSpieler(murmel, umstaende("sommer", 6000, 2)) == Selten.Grund.JA, "Felsenmurmel im Sommer am Tag");
        h.assertTrue(Selten.amSpieler(murmel, umstaende("winter", 6000, 2)) == Selten.Grund.SAISON, "nicht im Winter");
        h.assertTrue(Selten.amSpieler(murmel, umstaende("sommer", 18000, 2)) == Selten.Grund.ZEIT, "nicht nachts");
        h.assertTrue(Selten.amOrt(murmel, biom(h, Biomes.STONY_PEAKS), Spawner.Lage.OBERFLAECHE) == Selten.Grund.JA, "in den Bergen");
        h.assertTrue(Selten.amOrt(murmel, biom(h, Biomes.PLAINS), Spawner.Lage.OBERFLAECHE) == Selten.Grund.BIOM, "nicht in der Ebene");
        // Tiefennautilus: nachts im Wasser der Tiefsee
        final SeltenDefinition nautilus = SeltenRegister.get(Fremde.id("tiefennautilus"));
        h.assertTrue(Selten.amSpieler(nautilus, umstaende("herbst", 18000, 2)) == Selten.Grund.JA, "Nautilus nachts");
        h.assertTrue(Selten.amSpieler(nautilus, umstaende("herbst", 6000, 2)) == Selten.Grund.ZEIT, "nicht am Tag");
        h.assertTrue(Selten.amOrt(nautilus, biom(h, Biomes.DEEP_OCEAN), Spawner.Lage.WASSER) == Selten.Grund.JA, "in der Tiefsee");
        h.assertTrue(Selten.amOrt(nautilus, biom(h, Biomes.DEEP_OCEAN), Spawner.Lage.OBERFLAECHE) == Selten.Grund.LAGE, "nur im Wasser");
        h.assertTrue(Spawner.wasserwesen(FremdeEntities.TIEFENNAUTILUS.get()) && Spawner.wasserwesen(FremdeEntities.NEUMONDQUALLE.get()),
                "Nautilus und Qualle spawnen unter Wasser");
        // Moosmorchel: neue Lage "untergrund", Ueppige Hoehlen
        final SeltenDefinition morchel = SeltenRegister.get(Fremde.id("moosmorchel"));
        h.assertTrue(Selten.amOrt(morchel, biom(h, Biomes.LUSH_CAVES), Spawner.Lage.UNTERGRUND) == Selten.Grund.JA, "Morchel in Ueppigen Hoehlen");
        h.assertTrue(Selten.amOrt(morchel, biom(h, Biomes.LUSH_CAVES), Spawner.Lage.TIEFER_UNTERGRUND) == Selten.Grund.JA, "auch tiefer");
        h.assertTrue(Selten.amOrt(morchel, biom(h, Biomes.LUSH_CAVES), Spawner.Lage.OBERFLAECHE) == Selten.Grund.LAGE, "nicht an der Oberflaeche");
        h.assertTrue(Selten.amOrt(morchel, biom(h, Biomes.DRIPSTONE_CAVES), Spawner.Lage.UNTERGRUND) == Selten.Grund.BIOM, "nicht in Tropfsteinhoehlen");
        // Neumondqualle: neue Mondphase "neu", Gegenstueck zum Mondhirsch
        final SeltenDefinition qualle = SeltenRegister.get(Fremde.id("neumondqualle"));
        h.assertTrue(Selten.amSpieler(qualle, umstaende("winter", 18000, Selten.NEUMOND)) == Selten.Grund.JA, "Qualle bei Neumond");
        h.assertTrue(Selten.amSpieler(qualle, umstaende("winter", 18000, 0)) == Selten.Grund.MOND, "nicht bei Vollmond");
        h.assertTrue(Selten.amSpieler(qualle, umstaende("winter", 6000, Selten.NEUMOND)) == Selten.Grund.ZEIT, "nicht am Tag");
        h.assertTrue(Math.abs(qualle.daten().chanceProTag() - 0.15) < 1e-9 && qualle.daten().abklingzeitTage() == 20, "Tageswurf 15 %, 20 Tage Pause");
        h.assertTrue(Selten.amSpieler(SeltenRegister.get(Fremde.id("mondhirsch")), umstaende("winter", 18000, 0)) != Selten.Grund.MOND,
                "Mondhirsch weiter bei Vollmond");
        // Gegenstaende und Rezept
        final ItemStack spaene = new ItemStack(FremdeItems.GOLDHORNSPAENE.get());
        h.assertTrue(h.getLevel().getRecipeManager().getAllRecipesFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING).stream()
                .anyMatch(r -> r.value().getResultItem(h.getLevel().registryAccess()).is(Items.GOLD_NUGGET)
                        && r.value().getResultItem(h.getLevel().registryAccess()).getCount() == 2
                        && r.value().getIngredients().size() == 1 && r.value().getIngredients().get(0).test(spaene)), "Goldhornspaene ergeben 2 Goldnuggets");
        h.assertTrue(loot(h, "blocks/perlmutt") && loot(h, "blocks/weissfalkenei"), "Block-Loot Perlmutt und Weissfalkenei");
        h.assertTrue(FremdeSounds.SOUNDS.getEntries().size() >= 172, "Sounds registriert: " + FremdeSounds.SOUNDS.getEntries().size());
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void seltenesVerhalten(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 246, Blocks.STONE, 5);
        // Goldhorn: schneller und sprungkraeftiger
        final Horntraeger horn = setze(h, FremdeEntities.HORNTRAEGER.get(), p.offset(-3, 0, -3));
        final double tempo = horn.getAttributeBaseValue(Attributes.MOVEMENT_SPEED);
        horn.setzeVariante(Horntraeger.GOLDHORN);
        h.assertTrue(horn.getAttributeBaseValue(Attributes.MOVEMENT_SPEED) > tempo, "Goldhorn ist schneller");
        h.assertTrue(Math.abs(horn.getAttributeBaseValue(Attributes.JUMP_STRENGTH) - Horntraeger.GOLD_SPRUNG) < 1e-9, "und springt hoeher");
        // Honigbaer: nie hungrig, sein Vorrat wird gross
        final BlockPos vorrat = p.offset(3, 0, 1);
        h.getLevel().setBlock(vorrat, FremdeItems.HONIGVORRAT.get().defaultBlockState(), 3);
        h.assertFalse(h.getLevel().getBlockState(vorrat).getValue(HonigvorratBlock.GROSS), "normaler Vorrat ist klein");
        final Aschbaer baer = setze(h, FremdeEntities.ASCHBAER.get(), p.offset(3, 0, 0));
        baer.setzeVariante(Aschbaer.HONIGBAER);
        h.assertTrue(baer.honigbaer() && !baer.hungrig(), "Honigbaer ist nie hungrig");
        h.assertTrue(h.getLevel().getBlockState(vorrat).getValue(HonigvorratBlock.GROSS), "Vorrat des Honigbaeren ist gross");
        // Juwelkaefer: nur Lapislazuli, Quarz und Smaragd
        final Bernsteinkaefer kaefer = setze(h, FremdeEntities.BERNSTEINKAEFER.get(), p.offset(-3, 0, 3));
        kaefer.setzeVariante(Bernsteinkaefer.JUWELKAEFER);
        final Set<Item> funde = new HashSet<>();
        for (int i = 0; i < 60; i++)
        {
            funde.add(kaefer.fund().getItem());
        }
        h.assertTrue(Set.of(Items.LAPIS_LAZULI, Items.QUARTZ, Items.EMERALD).containsAll(funde), "nur Edelsteine: " + funde);
        h.assertTrue(funde.contains(Items.LAPIS_LAZULI) && funde.contains(Items.QUARTZ), "Lapislazuli und Quarz kommen vor");
        // Perlmuttschlinge: eigene Beute
        final Gezeitenschlinge schlinge = setze(h, FremdeEntities.GEZEITENSCHLINGE.get(), p.offset(0, 0, 4));
        schlinge.setzeVariante(Gezeitenschlinge.PERLMUTTSCHLINGE);
        h.assertTrue(schlinge.getLootTable().location().equals(Fremde.id("entities/perlmuttschlinge")), "Beute der Perlmuttschlinge: " + schlinge.getLootTable());
        abbauen(h, p, 5, 5);
        h.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public static void weissfalkeNestUndEi(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 254, Blocks.STONE, 5);
        // Der Zombie steht 28 Bloecke entfernt: Auch dort muss die Welt schon geladen sein
        TestHilfe.sobaldGeladen(h, p, 32, () -> {
            h.getLevel().setBlock(p, FremdeItems.FALKENNEST.get().defaultBlockState(), 3);
            final Sturmfalke falke = setze(h, FremdeEntities.STURMFALKE.get(), p.above(2));
            falke.setzeNest(p);
            h.assertFalse(h.getLevel().getBlockState(p).getValue(FalkennestBlock.WEISS), "Nest eines Sturmfalken ist normal");
            falke.setzeVariante(Sturmfalke.WEISSFALKE);
            final BlockState nest = h.getLevel().getBlockState(p);
            h.assertTrue(nest.getValue(FalkennestBlock.WEISS) && nest.getValue(FalkennestBlock.EI), "Weissfalke macht sein Nest weiss");
            final ServerPlayer herr = spieler(h, p.offset(2, 0, 0));
            FalkennestBlock.eiNehmen(h.getLevel(), p, nest, herr);
            h.assertTrue(herr.getInventory().countItem(FremdeItems.WEISSFALKENEI_ITEM.get()) == 1, "Weissfalkenei im Inventar");
            h.assertTrue(herr.getInventory().countItem(FremdeItems.FALKENEI_ITEM.get()) == 0, "kein normales Ei");
            falke.setTarget(null);
            falke.discard();
            // Das weisse Ei schluepft als zahmer Weissfalke
            final BlockPos ei = p.offset(-3, 0, 0);
            h.getLevel().setBlock(ei, FremdeItems.WEISSFALKENEI.get().defaultBlockState(), 3);
            for (int i = 0; i < 3; i++)
            {
                h.assertTrue(FalkeneiBlock.brueten(h.getLevel(), ei, h.getLevel().getBlockState(ei)), "brutet");
            }
            h.assertTrue(h.getLevel().getBlockState(ei).isAir(), "geschluepft");
            final List<Sturmfalke> kueken = h.getLevel().getEntitiesOfClass(Sturmfalke.class, new AABB(ei).inflate(2));
            h.assertTrue(kueken.size() == 1 && kueken.get(0).weissfalke() && kueken.get(0).isOwnedBy(herr), "zahmer Weissfalke");
            // Zahm markiert er in 32 statt 24 Bloecken, dazu wilde verborgene Arten, aber keine Legende
            final Sturmfalke weiss = kueken.get(0);
            weiss.setAge(0);
            final Zombie fern = setze(h, EntityType.ZOMBIE, p.offset(28, 0, 0));
            fern.setNoAi(true);
            final Felsenmurmel murmel = setze(h, FremdeEntities.FELSENMURMEL.get(), p.offset(0, 0, 4));
            final Neumondqualle qualle = setze(h, FremdeEntities.NEUMONDQUALLE.get(), p.offset(0, 0, -5));
            final Pig schwein = setze(h, EntityType.PIG, p.offset(4, 0, 4));
            h.assertTrue(weiss.markieren(herr) >= 2, "markiert");
            h.assertTrue(fern.hasEffect(MobEffects.GLOWING), "Feind in 28 Bloecken leuchtet");
            h.assertTrue(murmel.hasEffect(MobEffects.GLOWING), "verborgene Art leuchtet");
            h.assertFalse(qualle.hasEffect(MobEffects.GLOWING), "Legende nicht");
            h.assertFalse(schwein.hasEffect(MobEffects.GLOWING), "Schwein nicht");
            h.assertFalse(Sturmfalke.MARKIER_WEITE >= 28, "ein normaler Falke reicht nicht so weit");
            fern.discard();
            qualle.discard();
            weiss.discard();
            weg(h, herr);
            abbauen(h, p, 6, 5);
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public static void felsenmurmelBauUndWarnung(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 262, Blocks.STONE, 6);
        sobaldGeladen(h, p, 10, () -> {
            final Felsenmurmel murmel = setze(h, FremdeEntities.FELSENMURMEL.get(), p);
            h.assertFalse(murmel.wild(), "zaehlt nicht fuer Caps");
            final ServerPlayer herr = spieler(h, p.offset(3, 0, 0));
            h.assertFalse(murmel.verscheucht(herr), "Kreativ verscheucht nicht");
            // Bau: pfeift und taucht ein Stueck weiter wieder auf
            final BlockPos vorher = murmel.blockPosition();
            if (murmel.inDenBau(h.getLevel()))
            {
                final double weite = Math.sqrt(Math.pow(murmel.getX() - (vorher.getX() + 0.5), 2) + Math.pow(murmel.getZ() - (vorher.getZ() + 0.5), 2));
                h.assertTrue(weite >= 7, "ein Stueck weiter: " + weite);
            }
            murmel.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
            // Zahm warnt es vor feindlichen Wesen der Fremde in 16 Bloecken, nicht vor Vanilla-Monstern
            murmel.tame(herr);
            h.assertTrue(murmel.zahm() && murmel.gefahr() == 0, "zahm, noch keine Gefahr");
            final Zombie zombie = setze(h, EntityType.ZOMBIE, p.offset(-4, 0, 0));
            zombie.setNoAi(true);
            h.assertTrue(murmel.gefahr() == 0, "Vanilla-Monster zaehlen nicht");
            final Mob dorn = setze(h, FremdeEntities.DORNLING.get(), p.offset(0, 0, 5));
            dorn.setNoAi(true);
            h.assertTrue(murmel.gefahr() == 1, "Dornling in der Naehe: " + murmel.gefahr());
            murmel.warnen();
            h.assertTrue(murmel.warnPause() == Felsenmurmel.WARN_PAUSE, "danach eine Weile Ruhe");
            dorn.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 20.5);
            h.assertTrue(murmel.gefahr() == 0, "20 Bloecke entfernt keine Gefahr");
            dorn.discard();
            zombie.discard();
            murmel.discard();
            weg(h, herr);
            abbauen(h, p, 6, 5);
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE)
    public static void moosmorchelUndSporen(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 270, Blocks.MOSS_BLOCK, 4);
        final Moosmorchel morchel = setze(h, FremdeEntities.MOOSMORCHEL.get(), p.offset(-3, 0, -3));
        h.assertFalse(morchel.versteckt() || morchel.wild(), "zeigt sich, zaehlt nicht fuer Caps");
        morchel.verstecken();
        h.assertTrue(morchel.versteckt() && !morchel.isPushable(), "versteckt als Moosblock");
        morchel.invulnerableTime = 0;
        morchel.hurt(h.getLevel().damageSources().generic(), 1f);
        h.assertFalse(morchel.versteckt(), "Treffer holt sie hervor");
        morchel.discard();
        // Morchelsporen auf Moos: ringsum waechst es
        final int gewachsen = MorchelsporenItem.begruenen(h.getLevel(), p.below(), RandomSource.create(42));
        h.assertTrue(gewachsen > 0, "es waechst etwas: " + gewachsen);
        int pflanzen = 0;
        for (final BlockPos q : BlockPos.betweenClosed(p.offset(-3, 0, -3), p.offset(3, 0, 3)))
        {
            final BlockState b = h.getLevel().getBlockState(q);
            if (b.is(Blocks.MOSS_CARPET) || b.is(Blocks.AZALEA) || b.is(Blocks.FLOWERING_AZALEA))
            {
                pflanzen++;
            }
            h.assertFalse(!b.isAir() && !b.is(Blocks.MOSS_CARPET) && !b.is(Blocks.AZALEA) && !b.is(Blocks.FLOWERING_AZALEA), "nur Moospflanzen: " + b);
        }
        h.assertTrue(pflanzen > 0, "Moosteppich oder Azaleen auf dem Moos");
        h.getLevel().setBlock(p.offset(10, -1, 0), Blocks.STONE.defaultBlockState(), 3);
        h.assertTrue(MorchelsporenItem.begruenen(h.getLevel(), p.offset(10, -1, 0), RandomSource.create(1)) >= 0, "Aufruf ohne Moos ringsum ist sicher");
        h.getLevel().setBlock(p.offset(10, -1, 0), Blocks.AIR.defaultBlockState(), 3);
        abbauen(h, p, 4, 5);
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void tiefennautilusFuettern(final GameTestHelper h)
    {
        final BlockPos p = becken(h, 278, 3, 4);
        final Tiefennautilus nautilus = setze(h, FremdeEntities.TIEFENNAUTILUS.get(), p.above());
        final ServerPlayer s = spieler(h, p.offset(0, 5, 2));
        h.assertTrue(nautilus.fuettern(s), "frisst");
        h.assertFalse(nautilus.fuettern(s), "nur einmal pro Spieler");
        h.assertTrue(nautilus.gefuettert(s.getUUID()), "merkt sich den Spieler");
        h.assertTrue(Bestiarium.wissen(s).stufe(Fremde.id("tiefennautilus")) == BestiariumWissen.ERFORSCHT, "gefuettert = erforscht");
        // Im Gehaeuse frisst er nicht und nimmt nur ein Viertel Schaden
        nautilus.verbergen();
        h.assertTrue(nautilus.verborgen(), "im Gehaeuse");
        final float leben = nautilus.getHealth();
        nautilus.invulnerableTime = 0;
        nautilus.hurt(h.getLevel().damageSources().generic(), 4f);
        h.assertTrue(Math.abs(leben - nautilus.getHealth() - 1f) < 0.01, "ein Viertel Schaden: " + (leben - nautilus.getHealth()));
        h.runAfterDelay(2, () -> {
            final List<ItemEntity> schalen = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(p).inflate(4),
                    e -> e.getItem().is(Items.NAUTILUS_SHELL));
            h.assertTrue(schalen.size() == 1, "eine Nautilusschale: " + schalen.size());
            nautilus.discard();
            weg(h, s);
            abbauen(h, p, 4, 6);
            h.succeed();
        });
    }

    @GameTest(template = TEMPLATE)
    public static void neumondqualleSegenUndErlegen(final GameTestHelper h)
    {
        final BlockPos p = becken(h, 286, 4, 4);
        // Sofort pruefen, bevor sie tickt: tagsueber zieht sie weiter
        final Neumondqualle qualle = setze(h, FremdeEntities.NEUMONDQUALLE.get(), p.above());
        qualle.setNoAi(true);
        h.assertFalse(qualle.wild(), "zaehlt nicht fuer Caps");
        final ServerPlayer s = spieler(h, p.offset(0, 6, 0));
        h.assertTrue(qualle.segne(s), "erster Segen");
        h.assertTrue(s.hasEffect(FremdeEffekte.TIEFENSEGEN) && s.hasEffect(MobEffects.WATER_BREATHING), "Tiefensegen und Wasseratmung");
        h.assertTrue(s.getEffect(FremdeEffekte.TIEFENSEGEN).getDuration() >= 24000 - 5, "einen Tag lang");
        h.assertFalse(qualle.segne(s), "nur einmal je Erscheinen");
        h.assertTrue(s.getInventory().countItem(FremdeItems.TIEFENPERLE.get()) == 1, "genau eine Tiefenperle");
        h.assertTrue(Bestiarium.wissen(s).stufe(Fremde.id("neumondqualle")) == BestiariumWissen.ERFORSCHT, "beruehrt = erforscht");
        // Nesseln: wer sie beruehrt, aber keine Wesen der Fremde
        final Pig schwimmer = setze(h, EntityType.PIG, p.offset(0, 1, 0));
        final Mob fremd = setze(h, FremdeEntities.UFERSCHLINGER.get(), p.offset(1, 1, 0));
        final float fremdLeben = fremd.getHealth();
        h.assertTrue(qualle.nesseln() >= 1, "nesselt");
        h.assertTrue(schwimmer.getHealth() < schwimmer.getMaxHealth() && schwimmer.hasEffect(MobEffects.POISON), "Schwimmer genesselt");
        h.assertTrue(fremd.getHealth() == fremdLeben, "Wesen der Fremde nicht");
        // Erlegen: Region erwacht, kehrt fuer den Spieler nie wieder
        final long region = Unruhe.region(qualle.blockPosition());
        UnruheDaten.get(h.getLevel().getServer()).setze(region, 0, FremdeDaten.get(h.getLevel().getServer()).aktiveTicks());
        qualle.die(s.damageSources().playerAttack(s));
        h.assertTrue(FremdeDaten.get(h.getLevel().getServer()).verwirkt(Fremde.id("neumondqualle"), s.getUUID()), "kehrt fuer diesen Spieler nie wieder");
        h.assertTrue(Unruhe.stufe(h.getLevel().getServer(), qualle.blockPosition()) == Stufe.ERWACHT, "Region erwacht");
        UnruheDaten.get(h.getLevel().getServer()).setze(region, 0, FremdeDaten.get(h.getLevel().getServer()).aktiveTicks());
        qualle.discard();
        schwimmer.discard();
        fremd.discard();
        weg(h, s);
        abbauen(h, p, 5, 6);
        h.succeed();
    }
}
