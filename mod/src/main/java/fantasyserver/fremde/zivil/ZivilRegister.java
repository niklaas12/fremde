package fantasyserver.fremde.zivil;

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
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Predicate;

/**
 * Laedt die Zivilisationsbloecke aus data/&lt;namespace&gt;/fremde/zivilisation/*.json.
 * Nach jedem Neuladen werden alle Chunk-Zaehler verworfen und bei Bedarf neu gezaehlt.
 */
public class ZivilRegister extends SimpleJsonResourceReloadListener
{
    private static final Gson GSON = new GsonBuilder().create();

    /**
     * Geladene Gruppen in fester Reihenfolge (Index = Position im Zaehler-Array).
     */
    public record Gruppe(ResourceLocation id, ZivilEintrag eintrag, Predicate<BlockState> passt)
    {
    }

    /** Je Welt ihre Gruppen und eine Pruefung, ob ein Block zu irgendeiner davon gehoert. */
    private record Satz(List<Gruppe> gruppen, Predicate<BlockState> irgendeine)
    {
    }

    private static final Satz LEER = new Satz(List.of(), s -> false);
    private static volatile Map<Welt, Satz> saetze = Map.of();

    public ZivilRegister()
    {
        super(GSON, "fremde/zivilisation");
    }

    /** Die Gruppen der Oberwelt. */
    public static List<Gruppe> gruppen()
    {
        return gruppen(Welt.OBERWELT);
    }

    public static List<Gruppe> gruppen(final Welt welt)
    {
        return saetze.getOrDefault(welt, LEER).gruppen();
    }

    public static Predicate<BlockState> irgendeine(final Welt welt)
    {
        return saetze.getOrDefault(welt, LEER).irgendeine();
    }

    /**
     * Fuer Tests: Gruppen direkt setzen.
     */
    public static void setze(final Map<ResourceLocation, ZivilEintrag> eintraege)
    {
        final Map<Welt, Satz> alleWelten = new EnumMap<>(Welt.class);
        for (final Welt welt : Welt.values())
        {
            final List<Gruppe> neu = new ArrayList<>();
            new TreeMap<>(eintraege).forEach((id, e) -> {
                if (e.welten().contains(welt.schluessel()))
                {
                    neu.add(new Gruppe(id, e, e.praedikat()));
                }
            });
            Predicate<BlockState> alle = s -> false;
            for (final Gruppe g : neu)
            {
                alle = alle.or(g.passt());
            }
            alleWelten.put(welt, new Satz(List.copyOf(neu), alle));
        }
        saetze = Map.copyOf(alleWelten);
        Zivilisation.allesNeuZaehlen();
    }

    @Override
    protected void apply(final Map<ResourceLocation, JsonElement> dateien, final ResourceManager manager, final ProfilerFiller profiler)
    {
        final Map<ResourceLocation, ZivilEintrag> neu = new TreeMap<>();
        dateien.forEach((id, json) -> ZivilEintrag.CODEC.parse(JsonOps.INSTANCE, json)
                .ifError(e -> Fremde.LOGGER.error("Zivilisation {} ungueltig: {}", id, e.message()))
                .ifSuccess(e -> {
                    final List<String> fehler = e.pruefe();
                    if (fehler.isEmpty())
                    {
                        neu.put(id, e);
                    }
                    else
                    {
                        Fremde.LOGGER.error("Zivilisation {} ungueltig: {}", id, String.join("; ", fehler));
                    }
                }));
        setze(neu);
        Fremde.LOGGER.info("Wesen der Fremde: {} Gruppen von Zivilisationsbloecken geladen", neu.size());
    }
}
