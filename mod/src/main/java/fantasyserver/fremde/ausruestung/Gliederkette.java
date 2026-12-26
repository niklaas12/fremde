package fantasyserver.fremde.ausruestung;

import fantasyserver.fremde.Fremde;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.Optional;

/**
 * Gliederkette aus Gliederknochen (docs/fremde/08-aberrationen-und-jenseitige.md, Abschnitt 6.2): eine Waffe mit
 * {@link #REICHWEITE} Block mehr Reichweite. Jeder Treffer trifft auch den naechsten Gegner, der bis zu {@link #LINIE} Bloecke
 * hinter dem Ziel in derselben Linie steht. Spieler und eigene Tiere werden nie mitgetroffen.
 * <p>
 * Mit Better Combat trifft schon der gerade Hieb die ganze Linie (data/fremde/weapon_attributes), der zweite Treffer entfaellt dann.
 */
public class Gliederkette extends SwordItem
{
    public static final double REICHWEITE = 1.0;
    public static final double LINIE = 2.5;
    /** Seitlicher Abstand zur Linie, in dem der zweite Gegner noch getroffen wird. */
    public static final double BREITE = 1.0;
    private static final boolean BETTER_COMBAT = net.neoforged.fml.ModList.get().isLoaded("bettercombat");

    public Gliederkette(final Tier stufe, final Properties eigenschaften)
    {
        super(stufe, eigenschaften.attributes(attribute(stufe)));
    }

    public static ItemAttributeModifiers attribute(final Tier stufe)
    {
        return SwordItem.createAttributes(stufe, 3, -2.6f).withModifierAdded(Attributes.ENTITY_INTERACTION_RANGE,
                new AttributeModifier(Fremde.id("gliederkette_reichweite"), REICHWEITE, AttributeModifier.Operation.ADD_VALUE),
                EquipmentSlotGroup.MAINHAND);
    }

    @Override
    public boolean hurtEnemy(final ItemStack stack, final LivingEntity ziel, final LivingEntity angreifer)
    {
        final boolean ok = super.hurtEnemy(stack, ziel, angreifer);
        if (!BETTER_COMBAT && !angreifer.level().isClientSide())
        {
            zweiter(ziel, angreifer).ifPresent(z -> {
                final DamageSource quelle = angreifer instanceof Player p ? angreifer.damageSources().playerAttack(p)
                        : angreifer.damageSources().mobAttack(angreifer);
                z.hurt(quelle, (float) angreifer.getAttributeValue(Attributes.ATTACK_DAMAGE));
            });
        }
        return ok;
    }

    /** Der naechste Gegner hinter dem Ziel in der Linie vom Angreifer aus. */
    public static Optional<LivingEntity> zweiter(final LivingEntity ziel, final LivingEntity angreifer)
    {
        final Vec3 richtung = ziel.position().subtract(angreifer.position()).multiply(1, 0, 1);
        if (richtung.lengthSqr() < 1e-4)
        {
            return Optional.empty();
        }
        final Vec3 r = richtung.normalize();
        return ziel.level().getEntitiesOfClass(LivingEntity.class, ziel.getBoundingBox().inflate(LINIE + 1, 1.5, LINIE + 1), e -> {
            if (e == ziel || e == angreifer || !e.isAlive() || !StachelfallenBlock.istGegner(e))
            {
                return false;
            }
            final Vec3 d = e.position().subtract(ziel.position()).multiply(1, 0, 1);
            final double vor = d.dot(r);
            return vor > 0 && vor <= LINIE && d.subtract(r.scale(vor)).length() <= BREITE;
        }).stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(ziel)));
    }
}
