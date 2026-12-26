package fantasyserver.fremde.ausruestung;

import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/** Pfeil als Gegenstand, fuer Bogen, Armbrust und Werfer. */
public class FederpfeilItem extends ArrowItem
{
    private final Supplier<EntityType<Federpfeil>> typ;

    public FederpfeilItem(final Supplier<EntityType<Federpfeil>> typ, final Properties eigenschaften)
    {
        super(eigenschaften);
        this.typ = typ;
    }

    @Override
    public AbstractArrow createArrow(final Level level, final ItemStack pfeil, final LivingEntity schuetze, @Nullable final ItemStack waffe)
    {
        return new Federpfeil(typ.get(), schuetze, level, pfeil.copyWithCount(1), waffe);
    }

    @Override
    public Projectile asProjectile(final Level level, final Position pos, final ItemStack pfeil, final Direction richtung)
    {
        final Federpfeil f = new Federpfeil(typ.get(), pos.x(), pos.y(), pos.z(), level, pfeil.copyWithCount(1));
        f.pickup = AbstractArrow.Pickup.ALLOWED;
        return f;
    }
}
