package fantasyserver.fremde.inhalt;

import fantasyserver.fremde.Fremde;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Eigener Tab im Kreativmenue mit allem aus dem Mod: Gegenstaende, Bloecke, Ausruestung und Spawn-Eier.
 * Gesammelt wird ueber den Namensraum, neue Gegenstaende erscheinen also ohne Eintrag hier. Die Eintraege in den
 * Vanilla-Tabs (Spawn-Eier, Kampf, Werkzeuge) bleiben zusaetzlich bestehen.
 */
public final class FremdeTab
{
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Fremde.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> FREMDE = TABS.register("fremde", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.fremde"))
            .icon(() -> new ItemStack(FremdeItems.BESTIARIUM.get()))
            .displayItems((parameter, ausgabe) -> {
                for (final Item item : BuiltInRegistries.ITEM)
                {
                    if (item == fantasyserver.fremde.drache.Erstgeborene.URSCHUPPE.get())
                    {
                        for (final fantasyserver.fremde.drache.Drachenelement e : fantasyserver.fremde.drache.Drachenelement.values())
                        {
                            ausgabe.accept(fantasyserver.fremde.drache.Erstgeborene.urschuppe(e));
                        }
                        continue;
                    }
                    if (Fremde.MOD_ID.equals(BuiltInRegistries.ITEM.getKey(item).getNamespace()))
                    {
                        ausgabe.accept(item);
                    }
                }
            })
            .build());

    private FremdeTab()
    {
    }

    public static void register(final IEventBus modBus)
    {
        TABS.register(modBus);
    }
}
