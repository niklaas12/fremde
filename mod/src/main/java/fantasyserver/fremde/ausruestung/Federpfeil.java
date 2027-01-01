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
    /** Pechpfeil: so lange (Ticks) und so stark. Stufe 5 bremst um 90 Prozent. */
    public static final int PECH_DAUER = 60;
    public static final int PECH_STUFE = 5;
    /** Wirrpfeil: So weit versetzt er den Getroffenen. */
    public static final int WIRR_MIN = 4;
    public static final int WIRR_MAX = 8;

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
        return getType() == Ausruestung.WINDPFEIL_ENTITY.get() ? FALL_WIND : getType() == Ausruestung.KRAEHENPFEIL_ENTITY.get() ? FALL_KRAEHE : super.getDefaultGravity();
    }

    @Override
    protected ItemStack getDefaultPickupItem()
    {
        return new ItemStack(getType() == Ausruestung.WINDPFEIL_ENTITY.get() ? Ausruestung.WINDPFEIL.get()
                : getType() == Ausruestung.PECHPFEIL_ENTITY.get() ? Ausruestung.PECHPFEIL.get()
                : getType() == Ausruestung.WIRRPFEIL_ENTITY.get() ? Ausruestung.WIRRPFEIL.get() : Ausruestung.KRAEHENPFEIL.get());
    }

    /** Pech: Der Getroffene klebt fest und kommt kaum voran. Wirrgeweih: Er steht einige Bloecke weiter. Bosse nicht. */
    @Override
    protected void doPostHurtEffects(final LivingEntity ziel)
    {
        super.doPostHurtEffects(ziel);
        if (getType() == Ausruestung.PECHPFEIL_ENTITY.get() && !ziel.getType().is(net.neoforged.neoforge.common.Tags.EntityTypes.BOSSES))
        {
            ziel.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, PECH_DAUER, PECH_STUFE), getEffectSource());
        }
        if (getType() == Ausruestung.WIRRPFEIL_ENTITY.get() && ziel.isAlive() && ziel.level() instanceof net.minecraft.server.level.ServerLevel sl
                && !(ziel instanceof fantasyserver.fremde.entity.Fremdfuerst) && !ziel.getType().is(net.neoforged.neoforge.common.Tags.EntityTypes.BOSSES)
                && !ziel.getType().is(net.neoforged.neoforge.common.Tags.EntityTypes.TELEPORTING_NOT_SUPPORTED))
        {
            final net.minecraft.world.phys.Vec3 platz = fantasyserver.fremde.entity.Wirrhirsch.platz(sl, ziel, WIRR_MIN, WIRR_MAX, null);
            if (platz != null)
            {
                fantasyserver.fremde.entity.Wirrhirsch.versetze(sl, ziel, platz);
            }
        }
    }
}
