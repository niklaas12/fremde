package fantasyserver.fremde.wesen;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.welt.Welt;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Laedt alle Wesen aus data/&lt;namespace&gt;/fremde/wesen/*.json. Ungueltige Dateien werden mit Fehlermeldung
 * im Log uebersprungen, damit ein Tippfehler im Datapack nicht den Server anhaelt.
 */
public class WesenRegister extends SimpleJsonResourceReloadListener
{
    private static final Gson GSON = new GsonBuilder().create();
    private static volatile Map<ResourceLocation, WesenDefinition> wesen = Map.of();

    public WesenRegister()
    {
        super(GSON, "fremde/wesen");
    }

    public static Collection<WesenDefinition> alle()
    {
        return wesen.values();
    }

    /** Nur die Arten dieser Welt. */
    public static Collection<WesenDefinition> alle(final Welt welt)
    {
        return wesen.values().stream().filter(d -> d.welt() == welt).toList();
    }

    public static WesenDefinition get(final ResourceLocation id)
    {
        return wesen.get(id);
    }

    @Override
    protected void apply(final Map<ResourceLocation, JsonElement> dateien, final ResourceManager manager, final ProfilerFiller profiler)
    {
        final Map<ResourceLocation, WesenDefinition> neu = new TreeMap<>();
        dateien.forEach((id, json) -> WesenDefinition.Daten.CODEC.parse(JsonOps.INSTANCE, json)
                .ifError(e -> Fremde.LOGGER.error("Wesen {} ungueltig: {}", id, e.message()))
                .ifSuccess(daten -> {
                    final WesenDefinition def = new WesenDefinition(id, daten.wesen().orElse(id), daten);
                    final List<String> fehler = def.pruefe();
                    if (fehler.isEmpty())
                    {
                        neu.put(id, def);
                    }
                    else
                    {
                        Fremde.LOGGER.error("Wesen {} ungueltig: {}", id, String.join("; ", fehler));
                    }
                }));
        wesen = Collections.unmodifiableMap(neu);
        Fremde.LOGGER.info("Wesen der Fremde: {} Wesen geladen", neu.size());
    }
}
