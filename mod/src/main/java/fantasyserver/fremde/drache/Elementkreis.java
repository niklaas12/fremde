package fantasyserver.fremde.drache;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.EchterDrache;
import fantasyserver.fremde.entity.Jungdrache;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.EnumMap;
import java.util.Map;
import java.util.Set;

/**
 * Kreis der Elemente (docs/fremde/13-echte-drachen.md, Abschnitt 4): Trifft einen echten Drachen das Element, das seines schlaegt, nimmt
 * er {@link #FAKTOR} mal so viel Schaden. Das Element eines Angriffs kommt vom Drachen, der zuschlaegt, sonst von der Waffe (Item-Tag
 * {@code fremde:element/<name>} oder Verzauberung), sonst von der Schadensart (Tag {@code fremde:element/<name>}, auch fuer Zauber).
 */
public final class Elementkreis
{
    public static final float FAKTOR = 1.25f;
    private static final Map<Drachenelement, TagKey<Item>> WAFFEN = new EnumMap<>(Drachenelement.class);
    private static final Map<Drachenelement, TagKey<DamageType>> ARTEN = new EnumMap<>(Drachenelement.class);

    static
    {
        for (final Drachenelement e : Drachenelement.values())
        {
            WAFFEN.put(e, TagKey.create(Registries.ITEM, Fremde.id("element/" + e.getSerializedName())));
            ARTEN.put(e, TagKey.create(Registries.DAMAGE_TYPE, Fremde.id("element/" + e.getSerializedName())));
        }
    }

    private Elementkreis()
    {
    }

    public static void register(final IEventBus bus)
    {
        bus.addListener(Elementkreis::onSchaden);
    }

    /** Element eines Drachen, auch eines eigenen, sonst null. */
    public static Drachenelement von(final Entity e)
    {
        return e instanceof EchterDrache d ? d.element() : e instanceof Jungdrache j ? j.element() : null;
    }

    /** Element einer Waffe, oder null. */
    public static Drachenelement von(final ItemStack waffe)
    {
        if (waffe == null || waffe.isEmpty())
        {
            return null;
        }
        for (final Map.Entry<Drachenelement, TagKey<Item>> e : WAFFEN.entrySet())
        {
            if (waffe.is(e.getValue()))
            {
                return e.getKey();
            }
        }
        final Set<Holder<Enchantment>> verzaubert = waffe.getEnchantments().keySet();
        if (verzaubert.stream().anyMatch(v -> v.is(Enchantments.FIRE_ASPECT) || v.is(Enchantments.FLAME)))
        {
            return Drachenelement.FEUER;
        }
        return verzaubert.stream().anyMatch(v -> v.is(Enchantments.SMITE)) ? Drachenelement.LICHT : null;
    }

    /** Element eines Angriffs, oder null. */
    public static Drachenelement von(final DamageSource quelle)
    {
        final Drachenelement drache = von(quelle.getEntity());
        if (drache != null)
        {
            return drache;
        }
        for (final Map.Entry<Drachenelement, TagKey<DamageType>> e : ARTEN.entrySet())
        {
            if (quelle.is(e.getValue()))
            {
                return e.getKey();
            }
        }
        return von(quelle.getWeaponItem());
    }

    private static void onSchaden(final LivingIncomingDamageEvent e)
    {
        final Drachenelement opfer = von(e.getEntity());
        if (opfer == null || !(e.getEntity().level() instanceof ServerLevel level))
        {
            return;
        }
        final Drachenelement angriff = von(e.getSource());
        if (angriff != null && angriff.schlaegt(opfer))
        {
            e.setAmount(e.getAmount() * FAKTOR);
            level.sendParticles(ParticleTypes.ENCHANTED_HIT, e.getEntity().getX(), e.getEntity().getY(0.6), e.getEntity().getZ(), 10, 0.8, 0.6, 0.8, 0.2);
        }
    }
}
