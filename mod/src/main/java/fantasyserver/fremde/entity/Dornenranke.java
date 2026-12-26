package fantasyserver.fremde.entity;

import fantasyserver.fremde.inhalt.FremdeSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;

/**
 * Dornenranke der Dornenkoenigin: haelt fest wie ein {@link Eisnetz}, aber kuerzer, und sticht dabei.
 * Drei Schlaege zerreissen sie, Feuer verbrennt sie.
 */
public class Dornenranke extends Eisnetz
{
    public static final int HALTEDAUER = 60;
    public static final float STICH = 2f;
    /** Bricht aus dem Boden und schliesst sich, danach winden sich die Ranken. */
    private static final RawAnimation WACHSEN = RawAnimation.begin().thenPlay("misc.wachsen").thenLoop("misc.idle");

    /** Stich je Sekunde; die Koenigin setzt ihn nach ihrer Staerke (Welt-Stufe). */
    private float stich = STICH;

    public Dornenranke(final EntityType<? extends Dornenranke> typ, final Level level)
    {
        super(typ, level);
    }

    public void stich(final float menge)
    {
        stich = menge;
    }

    @Override
    protected int dauer()
    {
        return HALTEDAUER;
    }

    @Override
    protected BlockState splitter()
    {
        return Blocks.ROSE_BUSH.defaultBlockState();
    }

    @Override
    protected SoundEvent reissKlang()
    {
        return FremdeSounds.DORNENRANKE_REISSEN.get();
    }

    @Override
    protected SoundEvent fangKlang()
    {
        return FremdeSounds.DORNENRANKE_FANGEN.get();
    }

    @Override
    protected void halten(final ServerLevel level, final LivingEntity gefangener)
    {
        if (tickCount % 20 == 0)
        {
            // Dornengift: umgeht die Ruestung
            gefangener.hurt(damageSources().magic(), stich);
        }
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(new AnimationController<>(this, "zittern", 0, state -> state.setAndContinue(WACHSEN)));
    }
}
