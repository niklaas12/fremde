package fantasyserver.fremde.bestiarium;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.selten.SeltenDefinition;
import fantasyserver.fremde.selten.SeltenRegister;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.wesen.WesenRegister;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Was man beim Erlegen lernt (docs/fremde/03-bestiarium.md, Abschnitt 1.4): Beute und Koerperbau, aus den Daten des Wesens gelesen. */
public final class Anatomie
{
    private static final int BEUTE_MAX = 6;

    private Anatomie()
    {
    }

    /** Wesen hinter einer Art: bei seltenen Arten wie dem Silberbock das der Grundform. */
    public static EntityType<?> typ(final Art art)
    {
        for (final WesenDefinition def : WesenRegister.alle())
        {
            if (def.id().equals(art.id()) || def.id().getNamespace().equals(art.id().getNamespace())
                    && def.daten().varianten().stream().anyMatch(v -> v.id().equals(art.id().getPath())))
            {
                return BuiltInRegistries.ENTITY_TYPE.get(def.entity());
            }
        }
        final SeltenDefinition selten = SeltenRegister.get(art.id());
        return selten == null ? null : BuiltInRegistries.ENTITY_TYPE.get(selten.entity());
    }

    /** Uebersetzungsschluessel aller Gegenstaende in der Beutetabelle, hoechstens {@link #BEUTE_MAX}. */
    public static List<String> beute(final MinecraftServer server, final Art art)
    {
        ResourceKey<LootTable> schluessel = ResourceKey.create(Registries.LOOT_TABLE, art.id().withPrefix("entities/"));
        LootTable tabelle = server.reloadableRegistries().getLootTable(schluessel);
        if (tabelle == LootTable.EMPTY)
        {
            final EntityType<?> typ = typ(art);
            if (typ == null)
            {
                return List.of();
            }
            schluessel = typ.getDefaultLootTable();
            tabelle = server.reloadableRegistries().getLootTable(schluessel);
        }
        if (tabelle == LootTable.EMPTY)
        {
            return List.of();
        }
        final Set<String> namen = new LinkedHashSet<>();
        LootTable.DIRECT_CODEC.encodeStart(RegistryOps.create(JsonOps.INSTANCE, server.registryAccess()), tabelle)
                .resultOrPartial(f -> Fremde.LOGGER.warn("Beute von {} nicht lesbar: {}", art.id(), f)).ifPresent(j -> sammle(j, namen));
        return namen.stream().limit(BEUTE_MAX).toList();
    }

    private static void sammle(final JsonElement j, final Set<String> namen)
    {
        if (j.isJsonArray())
        {
            j.getAsJsonArray().forEach(e -> sammle(e, namen));
        }
        else if (j.isJsonObject())
        {
            final JsonObject o = j.getAsJsonObject();
            if (o.has("type") && o.has("name") && "minecraft:item".equals(o.get("type").getAsString()))
            {
                namen.add(BuiltInRegistries.ITEM.get(ResourceLocation.parse(o.get("name").getAsString())).getDescriptionId());
            }
            for (final String feld : List.of("pools", "entries", "children"))
            {
                if (o.has(feld))
                {
                    sammle(o.get(feld), namen);
                }
            }
        }
    }

    /** Grundwerte: Leben, Ruestung, Angriff (0, wenn es nicht angreift) und 1, wenn Feuer ihm nichts tut. Leer, wenn es keine gibt. */
    public static List<Integer> koerper(final Art art)
    {
        final EntityType<?> typ = typ(art);
        if (typ == null || !DefaultAttributes.hasSupplier(typ))
        {
            return List.of();
        }
        @SuppressWarnings("unchecked")
        final AttributeSupplier werte = DefaultAttributes.getSupplier((EntityType<? extends LivingEntity>) typ);
        return List.of(wert(werte, Attributes.MAX_HEALTH), wert(werte, Attributes.ARMOR), wert(werte, Attributes.ATTACK_DAMAGE), typ.fireImmune() ? 1 : 0);
    }

    private static int wert(final AttributeSupplier werte, final Holder<Attribute> attribut)
    {
        return werte.hasAttribute(attribut) ? Math.max(0, (int) Math.round(werte.getBaseValue(attribut))) : 0;
    }
}
