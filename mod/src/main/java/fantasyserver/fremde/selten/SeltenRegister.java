package fantasyserver.fremde.selten;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import fantasyserver.fremde.Fremde;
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
 * Laedt verborgene und legendaere Arten aus data/&lt;namespace&gt;/fremde/selten/*.json. Ungueltige Dateien werden mit
 * Fehlermeldung im Log uebersprungen.
 */
public class SeltenRegister extends SimpleJsonResourceReloadListener
{
    private static final Gson GSON = new GsonBuilder().create();
    private static volatile Map<ResourceLocation, SeltenDefinition> arten = Map.of();

    public SeltenRegister()
    {
        super(GSON, "fremde/selten");
    }

    public static Collection<SeltenDefinition> alle()
    {
        return arten.values();
    }

    public static SeltenDefinition get(final ResourceLocation id)
    {
        return arten.get(id);
    }

    /**
     * @return die Art zu einem Entity-Typ oder {@code null}
     */
    public static SeltenDefinition vonEntity(final ResourceLocation entity)
    {
        for (final SeltenDefinition d : arten.values())
        {
            if (d.entity().equals(entity))
            {
                return d;
            }
        }
        return null;
    }

    @Override
    protected void apply(final Map<ResourceLocation, JsonElement> dateien, final ResourceManager manager, final ProfilerFiller profiler)
    {
        final Map<ResourceLocation, SeltenDefinition> neu = new TreeMap<>();
        dateien.forEach((id, json) -> SeltenDefinition.Daten.CODEC.parse(JsonOps.INSTANCE, json)
                .ifError(e -> Fremde.LOGGER.error("Seltene Art {} ungueltig: {}", id, e.message()))
                .ifSuccess(daten -> {
                    final SeltenDefinition def = new SeltenDefinition(id, daten.wesen().orElse(id), daten);
                    final List<String> fehler = def.pruefe();
                    if (fehler.isEmpty())
                    {
                        neu.put(id, def);
                    }
                    else
                    {
                        Fremde.LOGGER.error("Seltene Art {} ungueltig: {}", id, String.join("; ", fehler));
                    }
                }));
        arten = Collections.unmodifiableMap(neu);
        Fremde.LOGGER.info("Wesen der Fremde: {} seltene Arten geladen", neu.size());
    }
}
