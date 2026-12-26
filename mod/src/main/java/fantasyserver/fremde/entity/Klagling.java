package fantasyserver.fremde.entity;

import fantasyserver.fremde.bestiarium.Art;
import fantasyserver.fremde.bestiarium.Bestiarium;
import fantasyserver.fremde.bestiarium.BestiariumWissen;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.kryptid.SpurBlock;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animation.AnimatableManager;

/**
 * Klagling (docs/fremde/10-kryptiden.md, Abschnitt 3.2): passiv, langsam und scheu. Rechtsklick mit einer Glasflasche faengt ihn:
 * Er zerfliesst, und in der Flasche sind Klagtraenen. Das zaehlt als erforscht. Getoetet zerfliesst er ohne Drop.
 */
public class Klagling extends KryptidWesen
{
    public Klagling(final EntityType<? extends Klagling> type, final Level level)
    {
        super(type, level);
        xpReward = 3;
    }

    public static AttributeSupplier.Builder attribute()
    {
        return net.minecraft.world.entity.PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 8)
                .add(Attributes.MOVEMENT_SPEED, 0.18)
                .add(Attributes.ATTACK_DAMAGE, 1)
                .add(Attributes.FOLLOW_RANGE, 16);
    }

    @Override
    protected void registerGoals()
    {
        ziele(1.3);
    }

    @Override
    public int spurForm()
    {
        return SpurBlock.KLEIN;
    }

    @Override
    protected InteractionResult mobInteract(final Player spieler, final InteractionHand hand)
    {
        final ItemStack stack = spieler.getItemInHand(hand);
        if (!stack.is(Items.GLASS_BOTTLE))
        {
            return super.mobInteract(spieler, hand);
        }
        if (spieler instanceof ServerPlayer sp)
        {
            stack.consume(1, spieler);
            final ItemStack traenen = new ItemStack(FremdeItems.KLAGTRAENEN.get());
            if (!sp.getInventory().add(traenen))
            {
                sp.drop(traenen, false);
            }
            final Art art = Art.von(this);
            if (art != null)
            {
                Bestiarium.hebe(sp, art, BestiariumWissen.ERFORSCHT);
            }
            zerfliesse();
            discard();
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    private void zerfliesse()
    {
        if (level() instanceof ServerLevel sl)
        {
            sl.sendParticles(ParticleTypes.FALLING_WATER, getX(), getY() + 0.4, getZ(), 30, 0.35, 0.3, 0.35, 0.0);
            sl.sendParticles(ParticleTypes.SPLASH, getX(), getY() + 0.1, getZ(), 20, 0.4, 0.05, 0.4, 0.1);
            sl.playSound(null, getX(), getY(), getZ(), SoundEvents.BUCKET_EMPTY, SoundSource.NEUTRAL, 0.7f, 1.4f);
        }
    }

    @Override
    public void die(final DamageSource quelle)
    {
        zerfliesse();
        super.die(quelle);
    }

    @Override
    public void registerControllers(final AnimatableManager.ControllerRegistrar controllers)
    {
        controllers.add(Animationen.fliegenLaufen(this));
    }
}
