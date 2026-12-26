package fantasyserver.fremde.kompat;

import fantasyserver.fremde.Config;
import fantasyserver.fremde.Fremde;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * Apothic Attributes (docs/fremde/11-kompatibilitaet.md, Abschnitt 4b): "Current HP Damage" (Affix Riesentoeter, Edelsteine) trifft
 * mit einem Anteil der aktuellen Lebenspunkte. Grosse Wesen fielen damit in wenigen Schlaegen, Ruestung hilft kaum (Apothics
 * Ruestungsformel wird bei grossen Treffern schwach). Bei Wesen der Fremde zaehlt deshalb hoechstens {@code currentHpDeckel} Leben:
 * Der Treffer wird um Deckel / Leben gekuerzt. Ohne Apothic Attributes gibt es den Schadenstyp nicht, dann passiert nichts.
 */
public final class Riesentoeter
{
    public static final ResourceKey<DamageType> CURRENT_HP = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath("apothic_attributes", "current_hp_damage"));

    private Riesentoeter()
    {
    }

    /** Gekuerzter Schaden: so, als haette das Ziel hoechstens {@code deckel} Leben. */
    public static float gedeckelt(final float schaden, final float leben, final double deckel)
    {
        if (deckel <= 0 || leben <= deckel)
        {
            return schaden;
        }
        return (float) (schaden * deckel / leben);
    }

    public static void onSchaden(final LivingIncomingDamageEvent e)
    {
        if (!e.getSource().is(CURRENT_HP))
        {
            return;
        }
        final LivingEntity ziel = e.getEntity();
        if (!EntityType.getKey(ziel.getType()).getNamespace().equals(Fremde.MOD_ID))
        {
            return;
        }
        e.setAmount(gedeckelt(e.getAmount(), ziel.getHealth(), Config.RIESENTOETER_BEZUG.get()));
    }
}
