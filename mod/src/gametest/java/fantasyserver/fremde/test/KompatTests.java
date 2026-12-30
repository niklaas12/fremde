package fantasyserver.fremde.test;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.ausruestung.Ausruestung;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Jenseitiges;
import fantasyserver.fremde.inhalt.Entrueckung;
import fantasyserver.fremde.inhalt.FremdeEffekte;
import fantasyserver.fremde.koenig.Koenig;
import fantasyserver.fremde.kompat.Getraenk;
import fantasyserver.fremde.spawn.Einbruch;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.wesen.Zurueckdraengen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Path;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static fantasyserver.fremde.test.TestHilfe.abbauen;
import static fantasyserver.fremde.test.TestHilfe.plattform;
import static fantasyserver.fremde.test.TestHilfe.sobaldGeladen;
import static fantasyserver.fremde.test.TestHilfe.starr;
import static fantasyserver.fremde.test.TestHilfe.ueberlebender;
import static fantasyserver.fremde.test.TestHilfe.weg;

/**
 * Anbindungen an andere Mods (docs/fremde/11-kompatibilitaet.md), soweit sie sich ohne diese Mods pruefen lassen: Listen der Wesen,
 * Waffendaten, Rezepte, Bilder und Texte, Gelber Rausch. Mit den echten Mods prueft {@link KompatModTests}.
 */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public final class KompatTests
{
    private static final String TEMPLATE = "leer";
    private static final String BATCH = "kompat";

    private KompatTests()
    {
    }

    private static TagKey<EntityType<?>> liste(final String id)
    {
        return TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.parse(id));
    }

    private static JsonObject daten(final GameTestHelper h, final String id)
    {
        try (Reader r = h.getLevel().getServer().getResourceManager().openAsReader(ResourceLocation.parse(id)))
        {
            return JsonParser.parseReader(r).getAsJsonObject();
        }
        catch (final IOException | RuntimeException e)
        {
            h.fail(id + ": " + e);
            return new JsonObject();
        }
    }

    /** Alle Mobs des Mods samt Teilen und Gefolge ohne eigene Art. */
    private static List<Mob> alle(final GameTestHelper h)
    {
        final List<Mob> mobs = new ArrayList<>();
        for (final EntityType<?> typ : BuiltInRegistries.ENTITY_TYPE)
        {
            if (BuiltInRegistries.ENTITY_TYPE.getKey(typ).getNamespace().equals(Fremde.MOD_ID) && typ.create(h.getLevel()) instanceof Mob m)
            {
                mobs.add(m);
            }
        }
        return mobs;
    }

    @GameTest(batch = BATCH, template = TEMPLATE)
    public static void listenDerWesen(final GameTestHelper h)
    {
        final List<String> fehler = new ArrayList<>();
        int tragbar = 0;
        int wachen = 0;
        for (final Mob m : alle(h))
        {
            final EntityType<?> typ = m.getType();
            final String name = EntityType.getKey(typ).getPath();
            final WesenDefinition def = Zurueckdraengen.definition(typ);
            final boolean fuerst = def != null && def.daten().typ().equals("fuerst");
            final boolean fremd = def != null && (def.daten().einbruch().isPresent() || Einbruch.aberration(def));
            final boolean feindlich = def != null && def.daten().verhalten().equals("feindlich");
            if (!typ.is(liste("carryon:entity_blacklist")))
            {
                tragbar++;
                if (def == null || !def.daten().verhalten().equals("passiv") || fuerst || fremd || m instanceof Jenseitiges || m.getBbWidth() > 1
                        || m.getBbHeight() > 1.3f)
                {
                    fehler.add(name + " ist tragbar");
                }
            }
            if (typ == FremdeEntities.FLUGDRACHE.get())
            {
                // Schleichen und leere Hand setzen ihn auf die Schulter, Carry On nimmt dieselbe Geste. Fangen darf man ihn
                if (!typ.is(liste("carryon:entity_blacklist")) || typ.is(liste("c:capturing_not_supported")))
                {
                    fehler.add(name + " muss fangbar sein, aber nicht tragbar");
                }
            }
            else if (typ.is(liste("carryon:entity_blacklist")) != typ.is(liste("c:capturing_not_supported")))
            {
                fehler.add(name + " tragbar und fangbar widersprechen sich");
            }
            if (typ.is(liste("minecolonies:hostile")))
            {
                wachen++;
                if (!feindlich || fuerst || fremd || m instanceof TamableAnimal || m instanceof AbstractHorse || typ == FremdeEntities.WANDLER.get())
                {
                    fehler.add(name + " ist Ziel der Wachen");
                }
            }
            if ((fuerst || m instanceof Jenseitiges j && j.fuerstenProfil()) && !typ.is(liste("c:bosses")))
            {
                fehler.add(name + " fehlt bei den Bossen");
            }
            // an die Oberwelt gebunden: Bosse und Abkoemmlinge ohne eigene Art (Dornenranke, Eisnetz)
            final boolean gebunden = typ.is(liste("c:bosses")) || m instanceof fantasyserver.fremde.entity.Abkoemmling
                    || List.of("dornenranke", "eisnetz").contains(name);
            // Wilde Arten des Nethers bleiben dort, ihre Liste ist das Feld welt
            final boolean nether = def != null && def.welt() != fantasyserver.fremde.welt.Welt.OBERWELT;
            if (gebunden != typ.is(liste("c:teleporting_not_supported")))
            {
                fehler.add(name + (gebunden ? " darf die Dimension wechseln" : " ist ohne Grund an die Oberwelt gebunden"));
            }
            if (net.neoforged.neoforge.common.CommonHooks.onTravelToDimension(m, net.minecraft.world.level.Level.NETHER) == (gebunden || nether))
            {
                fehler.add(name + (gebunden || nether ? " geht trotz Liste durchs Portal" : " kommt nicht durchs Portal"));
            }
            if (typ.is(liste("fremde:nur_gezielt")) && feindlich)
            {
                fehler.add(name + " ist feindlich und wird vom Schwung verschont");
            }
            for (final String art : List.of("aggressive", "defensive", "neutral"))
            {
                if (typ.is(liste("wildernature:bounty_huntable/" + art)) && (def == null || def.daten().heimatring() > 2 || nether || fuerst || fremd
                        || m.isInvulnerableTo(h.getLevel().damageSources().generic())))
                {
                    fehler.add(name + " taugt nicht als Kopfgeld");
                }
            }
        }
        h.assertTrue(fehler.isEmpty(), String.join(", ", fehler));
        h.assertTrue(tragbar >= 3 && wachen >= 10, "Listen gefuellt: " + tragbar + " tragbar, " + wachen + " Ziele der Wachen");
        h.succeed();
    }

    @GameTest(batch = BATCH, template = TEMPLATE)
    public static void jedeNahkampfwaffeHatSchlaege(final GameTestHelper h)
    {
        int n = 0;
        for (final var eintrag : Ausruestung.alle())
        {
            final Item item = eintrag.asItem();
            if (!(item instanceof SwordItem || item instanceof AxeItem))
            {
                continue;
            }
            n++;
            final JsonObject d = daten(h, "fremde:weapon_attributes/" + BuiltInRegistries.ITEM.getKey(item).getPath() + ".json");
            h.assertTrue(d.has("parent") || d.getAsJsonObject("attributes").getAsJsonArray("attacks").size() >= 2, item + ": Vorlage oder Folge");
        }
        h.assertTrue(n >= 5, "Waffen gefunden: " + n);
        daten(h, "fremde:weapon_attributes/riesenhammer.json");
        // LiteMiner soll mit dem Riesenhammer nicht noch einmal abbauen (11-kompatibilitaet.md, Abschnitt 2)
        h.assertTrue(daten(h, "liteminer:tags/item/excluded_tools.json").toString().contains("\"fremde:riesenhammer\""), "LiteMiner: Riesenhammer ausgenommen");
        h.succeed();
    }

    @GameTest(batch = BATCH, template = TEMPLATE)
    public static void getraenkeUndTeesVollstaendig(final GameTestHelper h)
    {
        for (final Getraenk g : Getraenk.values())
        {
            vollstaendig(h, g.pfad(), "brauen");
            h.assertTrue(g.effekt() != null || g.wirkung().getNamespace().equals("brewery"), g + ": Wirkung " + g.wirkung() + " gibt es nicht");
            h.assertTrue(!g.hinweis() || Language.getInstance().has("block.fremde." + g.pfad() + ".hinweis"), g + ": Hinweis fehlt");
        }
        // Die Namen stehen hier noch einmal: Ohne Herbal Brews laesst sich Teekueche nicht laden
        for (final String tee : List.of("hainbluetentee", "morcheltee", "ruebezahls_kraeutertee"))
        {
            vollstaendig(h, tee, "tee");
        }
        h.succeed();
    }

    /** Rezept mit vorhandenen Zutaten, Text, Modell, Blockzustand und beide Bilder. */
    private static void vollstaendig(final GameTestHelper h, final String name, final String ordner)
    {
        final JsonObject rezept = daten(h, "fremde:recipe/" + ordner + "/" + name + ".json");
        h.assertTrue(rezept.getAsJsonObject("result").get("id").getAsString().equals("fremde:" + name), name + ": Ergebnis");
        h.assertTrue(rezept.getAsJsonArray("neoforge:conditions").size() == 1, name + ": nur mit der passenden Mod");
        for (final JsonElement zutat : rezept.getAsJsonArray("ingredients"))
        {
            final ResourceLocation id = ResourceLocation.parse(zutat.getAsJsonObject().get("item").getAsString());
            h.assertTrue(!List.of("fremde", "minecraft").contains(id.getNamespace()) || BuiltInRegistries.ITEM.containsKey(id), name + ": Zutat " + id);
        }
        h.assertTrue(Language.getInstance().has("block.fremde." + name), name + ": Text fehlt");
        for (final String datei : List.of("models/item/%s.json", "models/block/%s.json", "blockstates/%s.json", "textures/item/%s.png", "textures/block/%s.png"))
        {
            h.assertTrue(Fremde.class.getResource("/assets/fremde/" + datei.formatted(name)) != null, name + ": " + datei + " fehlt");
        }
    }

    /** Gelber Rausch wirkt wie das Gelbe Zeichen: Aberrationen und Jenseitige lassen einen in Ruhe, der Preis ist Entrueckung I. */
    @GameTest(batch = BATCH, template = TEMPLATE, timeoutTicks = 300)
    public static void gelberRausch(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 100, Blocks.STONE, 5, 4, true);
        sobaldGeladen(h, p, 7, () -> {
            final ServerPlayer s = ueberlebender(h, p);
            final Mob aberration = starr(h, FremdeEntities.STUECKWERK.get(), p.east(3));
            h.assertFalse(Koenig.zeichen(s) || Koenig.verschont(aberration, s), "nuechtern nicht verschont");
            s.addEffect(new MobEffectInstance(FremdeEffekte.GELBER_RAUSCH, 400));
            h.assertTrue(Koenig.zeichen(s) && Koenig.verschont(aberration, s), "im Rausch verschont");
            aberration.setTarget(s);
            h.assertTrue(aberration.getTarget() == null, "Zielwahl abgewiesen");
            h.startSequence().thenWaitUntil(() -> h.assertTrue(Entrueckung.stufe(s) == 1, "Preis: Entrueckung I, ist " + Entrueckung.stufe(s)))
                    .thenExecute(() -> {
                        weg(h, s);
                        abbauen(h, p, 5, 4);
                        h.succeed();
                    });
        });
    }

    /**
     * Licht fuer LambDynamicLights (Abschnitt 8): Jede Datei meint ein Wesen oder einen Gegenstand des Mods, die Helligkeit liegt
     * zwischen 1 und 15, und "so hell wie der Block" steht nur bei Bloecken, die leuchten. Die Dateien schreibt werkzeuge/kompat.py.
     */
    @GameTest(batch = BATCH, template = TEMPLATE)
    public static void lichtFuerLambDynamicLights(final GameTestHelper h)
    {
        int wesen = 0;
        int dinge = 0;
        for (final String art : List.of("entity", "item"))
        {
            final Path ordner = ModList.get().getModFileById(Fremde.MOD_ID).getFile().findResource("assets", Fremde.MOD_ID, "dynamiclights", art);
            try (Stream<Path> dateien = Files.list(ordner))
            {
                for (final Path datei : dateien.toList())
                {
                    final JsonObject d = JsonParser.parseString(Files.readString(datei)).getAsJsonObject();
                    final JsonElement hell = d.get("luminance");
                    if (art.equals("entity"))
                    {
                        final ResourceLocation id = ResourceLocation.parse(d.getAsJsonObject("match").get("type").getAsString());
                        h.assertTrue(id.getNamespace().equals(Fremde.MOD_ID) && BuiltInRegistries.ENTITY_TYPE.containsKey(id), datei + ": Wesen " + id);
                        final int wert = hell.isJsonPrimitive() ? hell.getAsInt() : hell.getAsJsonObject().get("dry").getAsInt();
                        h.assertTrue(wert >= 1 && wert <= 15, datei + ": Helligkeit " + wert);
                        wesen++;
                    }
                    else
                    {
                        final ResourceLocation id = ResourceLocation.parse(d.getAsJsonObject("match").get("items").getAsString());
                        h.assertTrue(id.getNamespace().equals(Fremde.MOD_ID) && BuiltInRegistries.ITEM.containsKey(id), datei + ": Gegenstand " + id);
                        final Item item = BuiltInRegistries.ITEM.get(id);
                        h.assertTrue(hell.isJsonPrimitive() ? hell.getAsInt() >= 1 && hell.getAsInt() <= 15
                                : item instanceof BlockItem b && b.getBlock().defaultBlockState().getLightEmission() > 0, datei + ": Helligkeit " + hell);
                        dinge++;
                    }
                }
            }
            catch (final IOException | RuntimeException e)
            {
                h.fail(art + ": " + e);
            }
        }
        h.assertTrue(wesen >= 9 && dinge >= 15, "Lichtdaten: " + wesen + " Wesen, " + dinge + " Gegenstaende");
        h.succeed();
    }

    /**
     * VeinMiner (Abschnitt 2): Bricht eine andere Mod mit dem Riesenhammer einen Block, auf den der Spieler nicht blickt, bleibt es bei
     * diesem einen. Sonst schluege er an jedem Block einer Erzader noch einmal 3 mal 3.
     */
    @GameTest(batch = BATCH, template = TEMPLATE)
    public static void riesenhammerNurWoDerSpielerHinsieht(final GameTestHelper h)
    {
        final BlockPos p = plattform(h, 140, Blocks.STONE, 4, 5, false);
        for (int dx = -2; dx <= 2; dx++)
        {
            for (int dy = 0; dy <= 3; dy++)
            {
                h.getLevel().setBlock(p.offset(dx, dy, 2), Blocks.STONE.defaultBlockState(), 2);
            }
        }
        final ServerPlayer s = ueberlebender(h, p);
        final ItemStack hammer = new ItemStack(Ausruestung.RIESENHAMMER.get());
        s.setItemInHand(InteractionHand.MAIN_HAND, hammer);
        // Blick geradeaus auf p + (0, 1, 2), gebrochen wird p + (2, 2, 2)
        final BlockPos daneben = p.offset(2, 2, 2);
        s.gameMode.destroyBlock(daneben);
        h.assertTrue(h.getLevel().isEmptyBlock(daneben), "der Block selbst ist ab");
        for (final BlockPos n : List.of(daneben.below(), daneben.above(), daneben.west(), daneben.west().below()))
        {
            h.assertFalse(h.getLevel().isEmptyBlock(n), "kein 3 mal 3 abseits des Blicks: " + n);
        }
        h.assertTrue(hammer.getDamageValue() == 1, "nur ein Block Haltbarkeit: " + hammer.getDamageValue());
        weg(h, s);
        abbauen(h, p, 4, 5);
        h.succeed();
    }
}
