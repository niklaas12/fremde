package fantasyserver.fremde.fluch;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.ausruestung.Ausruestung;
import fantasyserver.fremde.bestiarium.Bestiarium;
import fantasyserver.fremde.entity.Aschkraehe;
import fantasyserver.fremde.entity.Buesser;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Frostwolf;
import fantasyserver.fremde.entity.Moosbock;
import fantasyserver.fremde.entity.Namenloser;
import fantasyserver.fremde.entity.Ziele;
import fantasyserver.fremde.inhalt.FremdeItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Erloesen (docs/fremde/16-welle10b-nether.md, Abschnitt 4): Einem geschwaechten Verfluchten Seelenbalsam geben. Er steht {@link #DAUER} Ticks
 * lang zitternd da, greift niemanden an und nimmt keinen Schaden. Danach steht dort das Tier, das er einmal war, oder er geht und laesst sein
 * Material zurueck.
 * <p>
 * Das Zittern ist Minecrafts eigenes: Wer durchgefroren ist ({@code TicksFrozen}), zittert beim Zeichnen. Der Wert wird ohnehin uebertragen.
 */
public final class Erloesung
{
    public static final int DAUER = 1200;
    /** Hoechstens so viel seiner Leben darf er noch haben. */
    public static final float SCHWACH = 0.5f;
    /** So lange vor dem Ende verneigen sich die, die es koennen. */
    private static final int VERNEIGUNG = Namenloser.ABSCHIED;
    private static final String TAG = "fremde.erloesung";
    /** Merkmal der Erloesten: eine Aenderung um 0. Sie wird gespeichert und zum Client uebertragen, wo sie die Russspur zeigt. */
    private static final ResourceLocation ERLOEST = Fremde.id("erloest");
    private static final Set<Mob> LAUFEND = new LinkedHashSet<>();

    private static Map<EntityType<?>, Supplier<? extends EntityType<? extends Mob>>> tiere;
    private static Map<EntityType<?>, Supplier<? extends ItemLike>> material;

    private Erloesung()
    {
    }

    public static void register(final IEventBus bus)
    {
        bus.addListener(EventPriority.HIGH, Erloesung::onInteract);
        bus.addListener(Erloesung::onTick);
        bus.addListener(Erloesung::onJoin);
        bus.addListener(Erloesung::onSchaden);
        bus.addListener(Erloesung::onZiel);
        bus.addListener((ServerStoppedEvent e) -> LAUFEND.clear());
    }

    /** Wer zu welchem Tier wird. */
    private static Map<EntityType<?>, Supplier<? extends EntityType<? extends Mob>>> tiere()
    {
        if (tiere == null)
        {
            tiere = Map.ofEntries(Map.entry(FremdeEntities.RUSSBOCK.get(), FremdeEntities.MOOSBOCK), Map.entry(FremdeEntities.SCHLACKENKROETE.get(), FremdeEntities.NEBELKROETE),
                    Map.entry(FremdeEntities.PECHKRAEHE.get(), FremdeEntities.ASCHKRAEHEN), Map.entry(FremdeEntities.RAUCHFALTER.get(), FremdeEntities.GLUTFALTER),
                    Map.entry(FremdeEntities.KETTENHUND.get(), FremdeEntities.FROSTWOLF), Map.entry(FremdeEntities.ASCHENHASE.get(), FremdeEntities.DISTELHASE),
                    Map.entry(FremdeEntities.WARZLING.get(), FremdeEntities.PILZLING), Map.entry(FremdeEntities.SCHWAMMBAER.get(), FremdeEntities.MOORBAER),
                    Map.entry(FremdeEntities.WIRRHIRSCH.get(), FremdeEntities.SPORENHIRSCH), Map.entry(FremdeEntities.GLUTREIHER.get(), FremdeEntities.RIESENLAEUFER));
        }
        return tiere;
    }

    /** Wer geht, und was er zuruecklaesst. */
    private static Map<EntityType<?>, Supplier<? extends ItemLike>> material()
    {
        if (material == null)
        {
            material = Map.of(FremdeEntities.GLUTROCHEN.get(), FremdeItems.GLUTHAUT, FremdeEntities.SAEULENGAENGER.get(), FremdeItems.BASALTKERN,
                    FremdeEntities.KLAGEWURZ.get(), FremdeItems.KLAGEWURZEL, FremdeEntities.VERSUNKENER.get(), FremdeItems.SCHWARZGLUT,
                    FremdeEntities.BUESSER.get(), FremdeItems.BUSSSTEIN, FremdeEntities.NAMENLOSER.get(), FremdeItems.GELIEHENE_STIMME,
                    FremdeEntities.SEELENSCHLINGER.get(), FremdeItems.SCHLINGERZAHN);
        }
        return material;
    }

    public static boolean verflucht(final Entity wer)
    {
        return tiere().containsKey(wer.getType()) || material().containsKey(wer.getType());
    }

    /** Wird er gerade erloest? Nur auf dem Server. */
    public static boolean laeuft(final Entity wer)
    {
        return wer instanceof Mob m && LAUFEND.contains(m);
    }

    /** Ein erloestes Tier, auf beiden Seiten bekannt. */
    public static boolean erloest(final Entity wer)
    {
        final AttributeInstance a = wer instanceof LivingEntity l ? l.getAttribute(Attributes.MAX_HEALTH) : null;
        return a != null && a.getModifier(ERLOEST) != null;
    }

    // ---------------------------------------------------------------- Beginn

    private static void onInteract(final PlayerInteractEvent.EntityInteract e)
    {
        final ItemStack stack = e.getItemStack();
        if (!stack.is(Ausruestung.SEELENBALSAM.get()) || !(e.getTarget() instanceof Mob mob) || !mob.isAlive() || !verflucht(mob))
        {
            return;
        }
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.sidedSuccess(e.getLevel().isClientSide()));
        if (e.getLevel().isClientSide() || laeuft(mob))
        {
            return;
        }
        if (mob.getHealth() > mob.getMaxHealth() * SCHWACH)
        {
            e.getEntity().displayClientMessage(Component.translatable("item.fremde.seelenbalsam.zu_stark"), true);
            return;
        }
        beginne(mob, e.getEntity());
        stack.consume(1, e.getEntity());
    }

    public static void beginne(final Mob mob, final Player retter)
    {
        final CompoundTag tag = new CompoundTag();
        tag.putInt("Rest", DAUER);
        tag.putUUID("Retter", retter.getUUID());
        mob.getPersistentData().put(TAG, tag);
        mob.ejectPassengers();
        mob.stopRiding();
        mob.setPersistenceRequired();
        halte(mob);
        LAUFEND.add(mob);
        mob.level().playSound(null, mob.blockPosition(), SoundEvents.ZOMBIE_VILLAGER_CURE, SoundSource.NEUTRAL, 1f, 0.8f);
    }

    private static void halte(final Mob mob)
    {
        Ziele.vergessen(mob);
        mob.getNavigation().stop();
        mob.setNoAi(true);
        mob.clearFire();
    }

    /** Nach dem Laden weitermachen. */
    private static void onJoin(final EntityJoinLevelEvent e)
    {
        if (!e.getLevel().isClientSide() && e.getEntity() instanceof Mob m && m.getPersistentData().contains(TAG))
        {
            LAUFEND.add(m);
        }
    }

    // ---------------------------------------------------------------- Waehrenddessen

    private static void onTick(final ServerTickEvent.Post e)
    {
        if (LAUFEND.isEmpty())
        {
            return;
        }
        for (final Mob m : List.copyOf(LAUFEND))
        {
            if (m.isRemoved() || !m.isAlive())
            {
                LAUFEND.remove(m);
            }
            else if (m.level() instanceof ServerLevel sl && sl.isPositionEntityTicking(m.blockPosition()))
            {
                tick(sl, m);
            }
        }
    }

    private static void tick(final ServerLevel sl, final Mob m)
    {
        final CompoundTag tag = m.getPersistentData().getCompound(TAG);
        final int rest = tag.getInt("Rest") - 1;
        tag.putInt("Rest", rest);
        m.setTicksFrozen(m.getTicksRequiredToFreeze() + 10);
        if (rest % 25 == 0)
        {
            sl.sendParticles(ParticleTypes.SOUL, m.getX(), m.getY() + m.getBbHeight() * 0.6, m.getZ(), 2, m.getBbWidth() * 0.4, m.getBbHeight() * 0.3, m.getBbWidth() * 0.4, 0.02);
        }
        if (rest == VERNEIGUNG)
        {
            // Die Verneigung soll niemand verzittern
            if (m instanceof Namenloser n)
            {
                n.verneige();
            }
            else if (m instanceof Buesser b)
            {
                b.knie();
            }
        }
        if (rest < VERNEIGUNG)
        {
            m.setTicksFrozen(0);
        }
        if (rest <= 0)
        {
            beende(sl, m, tag.hasUUID("Retter") ? tag.getUUID("Retter") : null);
        }
    }

    /** Wer erloest wird, nimmt keinen Schaden, auch nicht vom Retter. */
    private static void onSchaden(final LivingIncomingDamageEvent e)
    {
        if (!LAUFEND.isEmpty() && laeuft(e.getEntity()) && !e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY))
        {
            e.setCanceled(true);
        }
    }

    /** Erloeste wehren sich nicht gegen Spieler. Der Frostwolf gehoert dem Retter und hoert auf ihn. */
    private static void onZiel(final LivingChangeTargetEvent e)
    {
        if (e.getNewAboutToBeSetTarget() instanceof Player && !(e.getEntity() instanceof TamableAnimal) && erloest(e.getEntity()))
        {
            e.setCanceled(true);
        }
    }

    // ---------------------------------------------------------------- Ende

    /** Fuer Tests: die Wartezeit abkuerzen. */
    public static void verkuerze(final Mob m, final int rest)
    {
        m.getPersistentData().getCompound(TAG).putInt("Rest", rest);
    }

    /** @return das Tier, oder {@code null}, wenn er gegangen ist */
    private static Mob beende(final ServerLevel sl, final Mob m, final UUID retter)
    {
        LAUFEND.remove(m);
        m.getPersistentData().remove(TAG);
        m.setTicksFrozen(0);
        final ServerPlayer p = retter == null ? null : sl.getServer().getPlayerList().getPlayer(retter);
        if (p != null)
        {
            Bestiarium.gezaehmt(m, p);
        }
        for (final EquipmentSlot s : EquipmentSlot.values())
        {
            // Eliten koennen etwas tragen
            if (!m.getItemBySlot(s).isEmpty())
            {
                m.spawnAtLocation(m.getItemBySlot(s).copy());
                m.setItemSlot(s, ItemStack.EMPTY);
            }
        }
        sl.playSound(null, m.blockPosition(), SoundEvents.ZOMBIE_VILLAGER_CONVERTED, SoundSource.NEUTRAL, 1f, 1f);
        final Supplier<? extends EntityType<? extends Mob>> art = tiere().get(m.getType());
        final Mob tier = art == null ? null : art.get().create(sl);
        if (tier == null)
        {
            sl.sendParticles(ParticleTypes.SOUL, m.getX(), m.getY() + m.getBbHeight() / 2, m.getZ(), 30, m.getBbWidth() * 0.4, m.getBbHeight() * 0.4, m.getBbWidth() * 0.4, 0.04);
            if (m instanceof Namenloser n)
            {
                n.gibZurueck();
            }
            m.spawnAtLocation(new ItemStack(material().get(m.getType()).get()));
            m.discard();
            return null;
        }
        tier.moveTo(m.getX(), m.getY(), m.getZ(), m.getYRot(), 0);
        tier.yHeadRot = tier.yBodyRot = m.getYRot();
        tier.setPersistenceRequired();
        if (m.hasCustomName() && !elite(m))
        {
            tier.setCustomName(m.getCustomName());
        }
        final AttributeInstance leben = tier.getAttribute(Attributes.MAX_HEALTH);
        if (leben != null)
        {
            leben.addPermanentModifier(new AttributeModifier(ERLOEST, 0, AttributeModifier.Operation.ADD_VALUE));
        }
        // Die meisten sind nicht mehr feuerfest: Zeit, sie aus dem Nether zu fuehren
        tier.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 6000));
        m.discard();
        sl.addFreshEntity(tier);
        zaehme(tier, retter, p);
        sl.sendParticles(ParticleTypes.HEART, tier.getX(), tier.getY() + tier.getBbHeight() + 0.2, tier.getZ(), 5, 0.4, 0.2, 0.4, 0);
        return tier;
    }

    /** Traegt er den Namen seiner Elite? Den soll das Tier nicht erben. */
    private static boolean elite(final Mob m)
    {
        return m.getCustomName() != null && m.getCustomName().getContents() instanceof TranslatableContents t && t.getKey().startsWith("elite.");
    }

    private static void zaehme(final Mob tier, final UUID retter, final ServerPlayer p)
    {
        if (tier instanceof Moosbock b)
        {
            b.setzeZahm(true);
        }
        else if (tier instanceof Frostwolf w && retter != null)
        {
            // Auch wenn der Retter gerade nicht da ist
            w.setOwnerUUID(retter);
            w.setTame(true, true);
            w.setHealth(w.getMaxHealth());
        }
        else if (tier instanceof Aschkraehe k && retter != null)
        {
            k.gehoere(retter);
        }
        if (p != null)
        {
            Bestiarium.gezaehmt(tier, p);
        }
    }
}
