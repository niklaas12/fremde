package fantasyserver.fremde.test;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.bestiarium.BestiariumWissen;
import fantasyserver.fremde.drache.EigeneDrachen;
import fantasyserver.fremde.drache.HortDaten;
import fantasyserver.fremde.drache.LagerDaten;
import fantasyserver.fremde.drache.UrDaten;
import fantasyserver.fremde.koenig.KoenigDaten;
import fantasyserver.fremde.kryptid.KryptidDaten;
import fantasyserver.fremde.unruhe.UnruheDaten;
import fantasyserver.fremde.welt.FremdeDaten;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.io.InputStream;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeSet;

/**
 * Schlaegt Alarm, wenn ein Update alte Welten beschaedigen wuerde: Eine ID verschwindet, oder ein gespeicherter Stand ist nicht mehr lesbar.
 * <p>
 * Ist hier etwas rot, ist fast immer der Mod falsch und nicht der Test. Neue IDs kommen dazu, indem man die Datei
 * {@code fremde-ids.txt} aus dem Laufordner ueber {@code src/gametest/resources/altewelten/ids.txt} kopiert (IDs, die es nur mit den
 * Let's-Do-Mods gibt, nach {@code ids-kompat.txt}). Eine Zeile dort zu streichen
 * oder eine Probe zu aendern heisst: Alte Welten verlieren das.
 */
@GameTestHolder(Fremde.MOD_ID)
@PrefixGameTestTemplate(false)
public class AlteWeltenTests
{
    private static final String TEMPLATE = "leer";
    private static final Map<String, Class<? extends SavedData>> PROBEN = new LinkedHashMap<>();

    static
    {
        PROBEN.put("eigene_drachen", EigeneDrachen.class);
        PROBEN.put("horte", HortDaten.class);
        PROBEN.put("lager", LagerDaten.class);
        PROBEN.put("erstgeborene", UrDaten.class);
        PROBEN.put("koenig", KoenigDaten.class);
        PROBEN.put("kryptiden", KryptidDaten.class);
        PROBEN.put("unruhe", UnruheDaten.class);
        PROBEN.put("fremde", FremdeDaten.class);
    }

    private static String lies(final String datei) throws Exception
    {
        try (InputStream in = AlteWeltenTests.class.getResourceAsStream("/altewelten/" + datei))
        {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @GameTest(template = TEMPLATE, batch = "altewelten")
    public static void keineIdVerschwindet(final GameTestHelper h) throws Exception
    {
        final TreeSet<String> da = new TreeSet<>();
        h.getLevel().registryAccess().registries().forEach(e -> {
            final Registry<?> r = e.value();
            r.keySet().stream().filter(id -> id.getNamespace().equals(Fremde.MOD_ID)).forEach(id -> da.add(e.key().location() + " " + id));
        });
        Files.write(Path.of("fremde-ids.txt"), da);
        final TreeSet<String> bekannt = new TreeSet<>(lies("ids.txt").lines().filter(z -> !z.isBlank()).toList());
        // Getraenke und Tees meldet fremde nur mit den Let's-Do-Mods an, wie im Modpack
        if (ModList.get().isLoaded("brewery") && ModList.get().isLoaded("herbalbrews"))
        {
            bekannt.addAll(lies("ids-kompat.txt").lines().filter(z -> !z.isBlank()).toList());
        }
        final TreeSet<String> weg = new TreeSet<>(bekannt);
        weg.removeAll(da);
        h.assertTrue(weg.isEmpty(), "Alte Welten verlieren: " + weg);
        da.removeAll(bekannt);
        h.assertTrue(da.isEmpty(), da.size() + " neue IDs, bitte fremde-ids.txt uebernehmen: " + da.stream().limit(5).toList());
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "altewelten")
    public static void alteStaendeBleibenLesbar(final GameTestHelper h) throws Exception
    {
        for (final Map.Entry<String, Class<? extends SavedData>> e : PROBEN.entrySet())
        {
            final CompoundTag probe = TagParser.parseTag(lies(e.getKey() + ".snbt"));
            final Method laden = e.getValue().getDeclaredMethod("laden", CompoundTag.class, HolderLookup.Provider.class);
            laden.setAccessible(true);
            final SavedData daten = (SavedData) laden.invoke(null, probe.copy(), h.getLevel().registryAccess());
            final CompoundTag wieder = daten.save(new CompoundTag(), h.getLevel().registryAccess());
            for (final String k : probe.getAllKeys())
            {
                h.assertTrue(NbtUtils.compareNbt(probe.get(k), wieder.get(k), true), e.getKey() + "." + k + " ging verloren: " + probe.get(k) + " wurde " + wieder.get(k));
            }
        }
        final CompoundTag probe = TagParser.parseTag(lies("bestiarium.snbt"));
        final BestiariumWissen w = BestiariumWissen.CODEC.parse(NbtOps.INSTANCE, probe).getOrThrow();
        final Tag wieder = BestiariumWissen.CODEC.encodeStart(NbtOps.INSTANCE, w).getOrThrow();
        h.assertTrue(NbtUtils.compareNbt(probe, wieder, true), "Bestiarium ging verloren: " + probe + " wurde " + wieder);
        h.succeed();
    }
}
