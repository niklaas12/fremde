package fantasyserver.fremde.inhalt;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.Fremdfuerst;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.List;

/**
 * Fuersten-Items (docs/fremde/02-wesen.md, Abschnitt "Fremdfuersten"). Wirken getragen: Curios-Talisman oder Nebenhand.
 * <ul>
 *     <li>Dornenkrone: Dornen (Kaktus, Beerenbusch) stechen nicht, Ranken fesseln nicht.</li>
 *     <li>Glutkern: Feuer und Glut schaden nicht. Lava schon.</li>
 *     <li>Kraehenauge: keine Blindheit, keine Dunkelheit.</li>
 *     <li>Leitwolfzahn: keine Unterkuehlung, kein Erfrieren.</li>
 * </ul>
 * Ausserdem achten die Wesen aus der Familie des Fuersten den Traeger (Entity-Tag {@code fremde:achtet_<item>}): Sie greifen
 * ihn erst an, wenn er sie angreift. Das Gefolge eines lebenden Fuersten schert sich nicht darum.
 */
public class Fuerstenschatz extends Item
{
    private static final boolean CURIOS = ModList.get() != null && ModList.get().isLoaded("curios");

    private final TagKey<EntityType<?>> achtet;
    private final String name;

    public Fuerstenschatz(final String name, final Properties eigenschaften)
    {
        super(eigenschaften);
        this.name = name;
        achtet = TagKey.create(Registries.ENTITY_TYPE, Fremde.id("achtet_" + name));
    }

    @Override
    public void appendHoverText(final ItemStack stack, final TooltipContext ctx, final List<Component> zeilen, final TooltipFlag flag)
    {
        zeilen.add(Component.translatable("item.fremde." + name + ".hinweis").withStyle(ChatFormatting.GRAY));
        zeilen.add(Component.translatable("item.fremde." + name + ".hinweis2").withStyle(ChatFormatting.GRAY));
    }

    /** Ob der Spieler diesen Gegenstand traegt (Nebenhand oder Curios-Talisman). */
    public static boolean traegt(final Player spieler, final Item item)
    {
        return spieler.getOffhandItem().is(item) || CURIOS && CuriosAnbindung.traegt(spieler, item);
    }

    // ---------------------------------------------------------------- Wirkung

    /** Ob ein Fuersten-Item diesen Schaden ganz abhaelt. */
    public static boolean schuetzt(final Player p, final DamageSource quelle)
    {
        if (quelle.is(DamageTypes.CACTUS) || quelle.is(DamageTypes.SWEET_BERRY_BUSH))
        {
            return traegt(p, FremdeItems.DORNENKRONE.get());
        }
        if (quelle.is(DamageTypeTags.IS_FIRE) && !quelle.is(DamageTypes.LAVA))
        {
            return traegt(p, FremdeItems.GLUTKERN.get());
        }
        return quelle.is(DamageTypes.FREEZE) && traegt(p, FremdeItems.LEITWOLFZAHN.get());
    }

    /** Ob ein Fuersten-Item diesen Effekt abhaelt. */
    public static boolean schuetzt(final Player p, final MobEffectInstance effekt)
    {
        if (effekt.is(MobEffects.BLINDNESS) || effekt.is(MobEffects.DARKNESS))
        {
            return traegt(p, FremdeItems.KRAEHENAUGE.get());
        }
        return effekt.is(FremdeEffekte.UNTERKUEHLUNG) && traegt(p, FremdeItems.LEITWOLFZAHN.get());
    }

    /** Ob dieses Wesen den Spieler achtet, weil er das Item seines Fuersten traegt. */
    public static boolean geachtet(final LivingEntity wesen, final Player p)
    {
        if (wesen instanceof Fremdfuerst || Fremdfuerst.istGefolge(wesen) || wesen.getLastHurtByMob() == p)
        {
            return false;
        }
        return FremdeItems.FUERSTENSCHAETZE.stream().anyMatch(s -> wesen.getType().is(s.get().achtet) && traegt(p, s.get()));
    }

    public static void register(final IEventBus bus)
    {
        bus.addListener((LivingIncomingDamageEvent e) -> {
            if (e.getEntity() instanceof Player p && !p.level().isClientSide() && schuetzt(p, e.getSource()))
            {
                e.setCanceled(true);
            }
        });
        bus.addListener((MobEffectEvent.Applicable e) -> {
            if (e.getEntity() instanceof Player p && e.getEffectInstance() != null && schuetzt(p, e.getEffectInstance()))
            {
                e.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
            }
        });
        bus.addListener((LivingChangeTargetEvent e) -> {
            if (e.getNewAboutToBeSetTarget() instanceof Player p && geachtet(e.getEntity(), p))
            {
                e.setCanceled(true);
            }
        });
        bus.addListener((PlayerTickEvent.Post e) -> {
            final Player p = e.getEntity();
            if (!p.level().isClientSide() && p.getTicksFrozen() > 0 && p.tickCount % 10 == 0 && traegt(p, FremdeItems.LEITWOLFZAHN.get()))
            {
                p.setTicksFrozen(0);
            }
        });
    }
}
