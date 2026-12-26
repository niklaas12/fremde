package fantasyserver.fremde.ausruestung;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.drache.Erstgeborene;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;

import java.util.List;

/**
 * Ein Ruestungsteil der Fremde: gehoert zu einem {@link Satz} und kann zusaetzliche Attribute geben. Alles andere (Dornen,
 * Kaelteschutz, Tarnung) steht in {@link AusruestungEreignisse}.
 */
public class Ruestung extends ArmorItem
{
    /** Zuschlag je Teil mit eingearbeiteter Urschuppe. */
    public static final double UR_HAERTE = 1;
    public static final double UR_LEBEN = 2;
    private static final EquipmentSlot[] PLAETZE = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    /** Zusaetzliches Attribut je Teil. */
    public record Zusatz(Holder<Attribute> attribut, double wert, AttributeModifier.Operation art)
    {
    }

    private final Satz satz;
    private final List<Zusatz> zusaetze;
    private ItemAttributeModifiers werte;

    public Ruestung(final Satz satz, final Type teil, final Properties eigenschaften, final Zusatz... zusaetze)
    {
        super(satz.material(), teil, eigenschaften.durability(teil.getDurability(satz.haltbarkeit())));
        this.satz = satz;
        this.zusaetze = List.of(zusaetze);
    }

    public Satz satz()
    {
        return satz;
    }

    @Override
    public ItemAttributeModifiers getDefaultAttributeModifiers()
    {
        if (werte == null)
        {
            ItemAttributeModifiers w = super.getDefaultAttributeModifiers();
            final EquipmentSlotGroup platz = EquipmentSlotGroup.bySlot(type.getSlot());
            for (int i = 0; i < zusaetze.size(); i++)
            {
                final Zusatz z = zusaetze.get(i);
                w = w.withModifierAdded(z.attribut(), new AttributeModifier(Fremde.id("ruestung." + type.getName() + "." + i), z.wert(), z.art()), platz);
            }
            werte = w;
        }
        return werte;
    }

    /** Ist eine Urschuppe eingearbeitet (Schmiedetisch)? */
    public static boolean ur(final ItemStack stack)
    {
        return stack.getOrDefault(Erstgeborene.URKRAFT, false);
    }

    /** Mit einer Urschuppe: haerter und mehr Leben. Dass sie sich nicht abnutzt, steht im Rezept (unbreakable). */
    @Override
    public ItemAttributeModifiers getDefaultAttributeModifiers(final ItemStack stack)
    {
        final ItemAttributeModifiers w = getDefaultAttributeModifiers();
        if (!ur(stack))
        {
            return w;
        }
        final EquipmentSlotGroup platz = EquipmentSlotGroup.bySlot(type.getSlot());
        return w.withModifierAdded(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(Fremde.id("ruestung." + type.getName() + ".ur_haerte"), UR_HAERTE, AttributeModifier.Operation.ADD_VALUE), platz)
                .withModifierAdded(Attributes.MAX_HEALTH, new AttributeModifier(Fremde.id("ruestung." + type.getName() + ".ur_leben"), UR_LEBEN, AttributeModifier.Operation.ADD_VALUE), platz);
    }

    @Override
    public Component getName(final ItemStack stack)
    {
        return ur(stack) ? Component.translatable("item.fremde.urkraft", super.getName(stack)) : super.getName(stack);
    }

    @Override
    public void appendHoverText(final ItemStack stack, final TooltipContext ctx, final List<Component> zeilen, final TooltipFlag flag)
    {
        super.appendHoverText(stack, ctx, zeilen, flag);
        if (ur(stack))
        {
            zeilen.add(Component.translatable("item.fremde.urkraft.hinweis").withStyle(ChatFormatting.GOLD));
        }
    }

    @Override
    public ResourceLocation getArmorTexture(final ItemStack stack, final Entity traeger, final EquipmentSlot slot, final ArmorMaterial.Layer lage, final boolean innen)
    {
        return ur(stack) ? Fremde.id("textures/models/armor/" + satz.pfad() + "_ur_layer_" + (innen ? 2 : 1) + ".png") : super.getArmorTexture(stack, traeger, slot, lage, innen);
    }

    /** Anzahl der getragenen Teile dieses Satzes. */
    public static int teile(final LivingEntity wer, final Satz satz)
    {
        int n = 0;
        for (final EquipmentSlot platz : PLAETZE)
        {
            if (wer.getItemBySlot(platz).getItem() instanceof Ruestung r && r.satz == satz)
            {
                n++;
            }
        }
        return n;
    }
}
