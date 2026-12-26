package fantasyserver.fremde.koenig;

import com.mojang.serialization.MapCodec;
import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.FahlerGast;
import fantasyserver.fremde.entity.Jenseitiges;
import fantasyserver.fremde.entity.KoenigInGelb;
import fantasyserver.fremde.inhalt.Fuerstenschatz;
import fantasyserver.fremde.spawn.Einbruch;
import fantasyserver.fremde.welt.FremdeDaten;
import fantasyserver.fremde.welt.Ringe;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.wesen.Zurueckdraengen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Rund um den Koenig in Gelb (docs/fremde/08-aberrationen-und-jenseitige.md, Abschnitte 5.1 und 6.2): die Loot-Bedingung
 * fuer das Stueck und die Wirkung des Gelben Zeichens.
 */
public final class Koenig
{
    /** So viele Spieltage ist das Stueck nach einem Sieg fuer die Sieger nicht zu finden (andere finden es weiter). */
    public static final long RUHE_TAGE = 30;

    public static final DeferredRegister<LootItemConditionType> BEDINGUNGEN = DeferredRegister.create(Registries.LOOT_CONDITION_TYPE, Fremde.MOD_ID);
    public static final DeferredHolder<LootItemConditionType, LootItemConditionType> STUECK_MOEGLICH =
            BEDINGUNGEN.register("stueck_moeglich", () -> new LootItemConditionType(StueckMoeglich.CODEC));

    private Koenig()
    {
    }

    public static void register(final IEventBus modBus)
    {
        BEDINGUNGEN.register(modBus);
        NeoForge.EVENT_BUS.addListener(Koenig::onZiel);
        // Nach allen anderen: Was auch immer den Schaden vergroessert, mehr als ein Bruchteil geht beim Koenig nicht durch
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (LivingDamageEvent.Pre e) -> {
            if (e.getEntity() instanceof KoenigInGelb k && !e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY))
            {
                e.setNewDamage(k.begrenzt(e.getNewDamage()));
            }
        });
    }

    /** Ob das Stueck hier liegen kann: Ring 4. Ob es fuer einen Spieler ruht, sagt {@link #ruht}. */
    public static boolean stueckMoeglich(final ServerLevel level, final BlockPos pos)
    {
        return Ringe.ring(Ringe.ringWert(level, pos)) >= 4;
    }

    /** Ruht das Stueck fuer diesen Spieler, weil er den Koenig besiegt hat? */
    public static boolean ruht(final ServerPlayer p)
    {
        return KoenigDaten.get(p.server).stueckRuht(p.getUUID(), FremdeDaten.get(p.server).aktiveTicks());
    }

    /** Loot-Bedingung {@code fremde:stueck_moeglich}: {@link #stueckMoeglich}, und fuer den oeffnenden Spieler nicht {@link #ruht}. */
    public record StueckMoeglich() implements LootItemCondition
    {
        public static final MapCodec<StueckMoeglich> CODEC = MapCodec.unit(new StueckMoeglich());

        @Override
        public LootItemConditionType getType()
        {
            return STUECK_MOEGLICH.get();
        }

        @Override
        public boolean test(final LootContext ctx)
        {
            final Vec3 ort = ctx.getParamOrNull(LootContextParams.ORIGIN);
            return ort != null && stueckMoeglich(ctx.getLevel(), BlockPos.containing(ort))
                    && !(ctx.getParamOrNull(LootContextParams.THIS_ENTITY) instanceof ServerPlayer p && ruht(p));
        }
    }

    // ---------------------------------------------------------------- Gelbes Zeichen

    /** Traegt der Spieler das Gelbe Zeichen (Nebenhand oder Talisman) oder hat er es im Blut (Gelber Absinth)? */
    public static boolean zeichen(final Player p)
    {
        return p.hasEffect(fantasyserver.fremde.inhalt.FremdeEffekte.GELBER_RAUSCH)
                || Fuerstenschatz.traegt(p, fantasyserver.fremde.inhalt.FremdeItems.GELBES_ZEICHEN.get());
    }

    /** Aberrationen und Jenseitige greifen den Traeger des Zeichens nicht an, bis er sie angreift. Der Koenig und sein Hof schon. */
    public static boolean verschont(final Mob m, final Player p)
    {
        if (m instanceof KoenigInGelb || m instanceof FahlerGast g && g.hof() || !zeichen(p) || m.getLastHurtByMob() == p)
        {
            return false;
        }
        if (m instanceof Jenseitiges)
        {
            return true;
        }
        final WesenDefinition def = Zurueckdraengen.definition(m.getType());
        return def != null && Einbruch.aberration(def);
    }

    private static void onZiel(final LivingChangeTargetEvent event)
    {
        if (event.getNewAboutToBeSetTarget() instanceof Player p && event.getEntity() instanceof Mob m && verschont(m, p))
        {
            event.setCanceled(true);
        }
    }
}
