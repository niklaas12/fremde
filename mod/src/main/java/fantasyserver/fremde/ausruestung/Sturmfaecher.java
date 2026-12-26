package fantasyserver.fremde.ausruestung;

import fantasyserver.fremde.inhalt.FremdeItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Sturmfaecher: Rechtsklick wirft alle Monster und Angreifer im Umkreis von {@link #UMKREIS} Bloecken zurueck, ohne sie zu
 * verletzen. Ein Fluchtmittel. Spieler, Haustiere und friedliche Tiere bleiben verschont, Rueckstossfestigkeit zaehlt.
 */
public class Sturmfaecher extends Item
{
    public static final double UMKREIS = 6;
    public static final double STAERKE = 2.2;
    public static final int ABKLING = 160;

    public Sturmfaecher(final Properties eigenschaften)
    {
        super(eigenschaften);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(final Level level, final Player spieler, final InteractionHand hand)
    {
        final ItemStack stack = spieler.getItemInHand(hand);
        if (level instanceof ServerLevel sl)
        {
            faecher(sl, spieler);
            spieler.getCooldowns().addCooldown(this, ABKLING);
            stack.hurtAndBreak(1, spieler, LivingEntity.getSlotForHand(hand));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    /** @return Anzahl der zurueckgeworfenen Wesen */
    public static int faecher(final ServerLevel level, final Player spieler)
    {
        int n = 0;
        for (final Mob m : level.getEntitiesOfClass(Mob.class, spieler.getBoundingBox().inflate(UMKREIS),
                m -> m.distanceTo(spieler) <= UMKREIS && (StachelfallenBlock.istGegner(m) || m.getTarget() == spieler)))
        {
            m.knockback(STAERKE, spieler.getX() - m.getX(), spieler.getZ() - m.getZ());
            m.hurtMarked = true;
            n++;
        }
        level.sendParticles(ParticleTypes.GUST_EMITTER_SMALL, spieler.getX(), spieler.getY() + 1, spieler.getZ(), 1, 0, 0, 0, 0);
        level.playSound(null, spieler.blockPosition(), SoundEvents.WIND_CHARGE_BURST.value(), SoundSource.PLAYERS, 1f, 0.8f);
        return n;
    }

    @Override
    public boolean isValidRepairItem(final ItemStack stack, final ItemStack material)
    {
        return material.is(FremdeItems.WINDFEDER.get());
    }

    @Override
    public int getEnchantmentValue(final ItemStack stack)
    {
        return 10;
    }
}
