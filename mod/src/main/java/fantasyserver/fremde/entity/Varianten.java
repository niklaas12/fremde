package fantasyserver.fremde.entity;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.wesen.WesenDefinition;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * Wuerfeln und Loot der seltenen Varianten.
 */
public final class Varianten
{
    private Varianten()
    {
    }

    /**
     * Waehlt eine Variante fuer einen Wurf zwischen 0 und 1. Die Chancen der Varianten liegen hintereinander:
     * Bei 1 % Silberbock heisst jeder Wurf unter 0,01 Silberbock.
     *
     * @param saison aktuelle Jahreszeit oder null (dann gelten alle Varianten)
     * @return ID der Variante oder leerer Text
     */
    public static String waehle(final WesenDefinition def, final String saison, final double wurf)
    {
        double summe = 0;
        for (final WesenDefinition.Variante v : def.daten().varianten())
        {
            if (saison != null && !v.aktiv().contains(saison))
            {
                continue;
            }
            summe += v.chance();
            if (wurf < summe)
            {
                return v.id();
            }
        }
        return "";
    }

    /**
     * Wuerfelt beim Spawn eine Variante.
     *
     * @return true, wenn das Wesen eine seltene Variante geworden ist
     */
    public static boolean wuerfeln(final Mob mob, final WesenDefinition def, final String saison)
    {
        if (!(mob instanceof Variantentraeger t) || def.daten().varianten().isEmpty())
        {
            return false;
        }
        final String v = waehle(def, saison, mob.getRandom().nextDouble());
        if (v.isEmpty())
        {
            return false;
        }
        t.setzeVariante(v);
        return true;
    }

    /**
     * @return ID des Farbschlags (Albino, Kohlgams ...) oder {@code null}, wenn das Wesen die Grundform oder eine eigene
     * seltene Art ist. Nur auf dem Server, der Client kennt die Wesen-Dateien nicht.
     */
    public static net.minecraft.resources.ResourceLocation farbschlag(final net.minecraft.world.entity.Entity wesen)
    {
        if (!(wesen instanceof Variantentraeger t) || !t.selten())
        {
            return null;
        }
        final WesenDefinition def = fantasyserver.fremde.wesen.Zurueckdraengen.definition(wesen.getType());
        return def != null && def.daten().varianten().stream().anyMatch(v -> v.farbschlag() && v.id().equals(t.variante()))
                ? def.id().withPath(t.variante()) : null;
    }

    /** Farbschlaege und seltene Arten haben denselben Aufbau des Namens. */
    public static String nameSchluessel(final net.minecraft.resources.ResourceLocation variante)
    {
        return "variante." + variante.getNamespace() + "." + variante.getPath();
    }

    public static ResourceKey<LootTable> loot(final Variantentraeger wesen, final ResourceKey<LootTable> grundform)
    {
        return wesen.selten() && farbschlag((net.minecraft.world.entity.Entity) wesen) == null ? ResourceKey.create(Registries.LOOT_TABLE, Fremde.id("entities/" + wesen.variante())) : grundform;
    }
}
