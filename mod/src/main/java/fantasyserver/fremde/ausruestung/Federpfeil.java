package fantasyserver.fremde.ausruestung;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Pfeile mit besonderen Federn: Kraehenfedern lassen ihn langsamer fallen (er fliegt weiter), Windfedern fast gar nicht.
 * Der Schaden ist der eines normalen Pfeils.
 */
public class Federpfeil extends AbstractArrow
{
    public static final double FALL_KRAEHE = 0.03;
    public static final double FALL_WIND = 0.012;

    public Federpfeil(final EntityType<? extends Federpfeil> typ, final Level level)
    {
        super(typ, level);
    }

    public Federpfeil(final EntityType<? extends Federpfeil> typ, final LivingEntity schuetze, final Level level, final ItemStack pfeil,
                      @Nullable final ItemStack waffe)
    {
        super(typ, schuetze, level, pfeil, waffe);
    }

    public Federpfeil(final EntityType<? extends Federpfeil> typ, final double x, final double y, final double z, final Level level, final ItemStack pfeil)
    {
        super(typ, x, y, z, level, pfeil, null);
    }

    @Override
    protected double getDefaultGravity()
    {
        return getType() == Ausruestung.WINDPFEIL_ENTITY.get() ? FALL_WIND : FALL_KRAEHE;
    }

    @Override
    protected ItemStack getDefaultPickupItem()
    {
        return new ItemStack(getType() == Ausruestung.WINDPFEIL_ENTITY.get() ? Ausruestung.WINDPFEIL.get() : Ausruestung.KRAEHENPFEIL.get());
    }
}
