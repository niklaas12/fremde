package fantasyserver.fremde.inhalt;

import fantasyserver.fremde.Fremde;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

import java.util.List;

/**
 * Flusskiesel (vom Flusskiesler): Rechtsklick bricht ihn auf. Meist steckt nur Kies darin, mit kleiner Chance ein
 * Erz-Nugget oder ein Edelstein (Loot-Tabelle fremde:gameplay/flusskiesel, Glueck zaehlt).
 */
public class Flusskiesel extends Item
{
    public static final ResourceKey<LootTable> LOOT = ResourceKey.create(Registries.LOOT_TABLE, Fremde.id("gameplay/flusskiesel"));

    public Flusskiesel(final Properties eigenschaften)
    {
        super(eigenschaften);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(final Level level, final Player spieler, final InteractionHand hand)
    {
        final ItemStack stack = spieler.getItemInHand(hand);
        if (level instanceof ServerLevel server)
        {
            for (final ItemStack s : aufbrechen(server, spieler))
            {
                if (!spieler.getInventory().add(s))
                {
                    spieler.drop(s, false);
                }
            }
            server.playSound(null, spieler.blockPosition(), SoundEvents.STONE_BREAK, SoundSource.PLAYERS, 0.8f, 1.3f);
            stack.consume(1, spieler);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    public static List<ItemStack> aufbrechen(final ServerLevel level, final Player spieler)
    {
        final LootTable tabelle = level.getServer().reloadableRegistries().getLootTable(LOOT);
        final LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, spieler.position())
                .withParameter(LootContextParams.THIS_ENTITY, spieler).withLuck(spieler.getLuck()).create(LootContextParamSets.GIFT);
        return tabelle.getRandomItems(params);
    }
}
