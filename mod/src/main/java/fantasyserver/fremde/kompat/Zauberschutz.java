package fantasyserver.fremde.kompat;

import fantasyserver.fremde.Fremde;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/**
 * Iron's Spellbooks (docs/fremde/11-kompatibilitaet.md, Abschnitt 4): Frostwesen widerstehen Eiszaubern und fuerchten Feuerzauber,
 * Glutwesen umgekehrt. Iron's gibt jedem Lebewesen je Schule ein Attribut mit dem Grundwert 1. Ohne Iron's fehlt das Attribut, dann
 * passiert nichts.
 */
public final class Zauberschutz
{
    public static final TagKey<EntityType<?>> FROSTWESEN = TagKey.create(Registries.ENTITY_TYPE, Fremde.id("frostwesen"));
    public static final TagKey<EntityType<?>> GLUTWESEN = TagKey.create(Registries.ENTITY_TYPE, Fremde.id("glutwesen"));
    public static final ResourceLocation EIS = ResourceLocation.fromNamespaceAndPath("irons_spellbooks", "ice_magic_resist");
    public static final ResourceLocation FEUER = ResourceLocation.fromNamespaceAndPath("irons_spellbooks", "fire_magic_resist");
    /** Startwerte: halber Schaden aus der eigenen Schule, ein Viertel mehr aus der anderen. */
    public static final double EIGENE = 0.5;
    public static final double ANDERE = -0.25;
    private static final ResourceLocation ID = Fremde.id("zauberschutz");

    private Zauberschutz()
    {
    }

    public static void onJoin(final EntityJoinLevelEvent event)
    {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof LivingEntity wer))
        {
            return;
        }
        final boolean frost = wer.getType().is(FROSTWESEN);
        if (frost || wer.getType().is(GLUTWESEN))
        {
            setze(wer, frost ? EIS : FEUER, EIGENE);
            setze(wer, frost ? FEUER : EIS, ANDERE);
        }
    }

    private static void setze(final LivingEntity wer, final ResourceLocation attribut, final double wert)
    {
        BuiltInRegistries.ATTRIBUTE.getHolder(attribut).ifPresent(a -> {
            final AttributeInstance i = wer.getAttribute(a);
            if (i != null)
            {
                i.addOrUpdateTransientModifier(new AttributeModifier(ID, wert, AttributeModifier.Operation.ADD_VALUE));
            }
        });
    }
}
