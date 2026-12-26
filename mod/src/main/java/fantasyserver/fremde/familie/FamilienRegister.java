package fantasyserver.fremde.familie;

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
import java.util.Map;
import java.util.TreeMap;

/**
 * Laedt die Familien aus data/&lt;namespace&gt;/fremde/familien/*.json. Wesen mit unbekannter oder fehlender Familie
 * landen in {@link FamilienDefinition#UNBESTIMMT}.
 */
public class FamilienRegister extends SimpleJsonResourceReloadListener
{
    private static final Gson GSON = new GsonBuilder().create();
    private static final FamilienDefinition RESERVE = new FamilienDefinition(FamilienDefinition.UNBESTIMMT, Integer.MAX_VALUE, "unbestimmt", "");
    private static volatile Map<ResourceLocation, FamilienDefinition> familien = Map.of();

    public FamilienRegister()
    {
        super(GSON, "fremde/familien");
    }

    public static Collection<FamilienDefinition> alle()
    {
        return familien.values();
    }

    /**
     * @return die Familie oder die Familie "unbestimmt", nie {@code null}
     */
    public static FamilienDefinition get(final ResourceLocation id)
    {
        final FamilienDefinition f = familien.get(id);
        if (f != null)
        {
            return f;
        }
        return familien.getOrDefault(FamilienDefinition.UNBESTIMMT, RESERVE);
    }

    public static boolean bekannt(final ResourceLocation id)
    {
        return familien.containsKey(id);
    }

    @Override
    protected void apply(final Map<ResourceLocation, JsonElement> dateien, final ResourceManager manager, final ProfilerFiller profiler)
    {
        final Map<ResourceLocation, FamilienDefinition> neu = new TreeMap<>();
        dateien.forEach((id, json) -> FamilienDefinition.Daten.CODEC.parse(JsonOps.INSTANCE, json)
                .ifError(e -> Fremde.LOGGER.error("Familie {} ungueltig: {}", id, e.message()))
                .ifSuccess(d -> neu.put(id, new FamilienDefinition(id, d.ordnung(), d.klasse(), d.fachname()))));
        familien = Collections.unmodifiableMap(neu);
        Fremde.LOGGER.info("Wesen der Fremde: {} Familien geladen", neu.size());
    }
}
