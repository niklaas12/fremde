package fantasyserver.fremde.drache;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.inhalt.Fuerstenschatz;
import fantasyserver.fremde.inhalt.FremdeEffekte;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.welt.FremdeDaten;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.List;

/**
 * Drachenblut (Siegfried, docs/fremde/12-drachen.md, Abschnitt 12): getrunken 5 Minuten Resistenz II, Feuerresistenz und die Sprache der
 * Voegel. Das Lindenblatt bleibt: Treffer von hinten machen in dieser Zeit mehr Schaden. Hier steht auch die Wirkung des Drachenherzens.
 */
public class Drachenblut extends Item
{
    public static final int DAUER = 6000;
    public static final float LINDENBLATT = 1.5f;
    public static final double VOGEL_WEITE = 24;
    public static final int VOGEL_TAKT = 100;
    public static final float HERZ_LEBEN = 4f;
    /** So viele Spieltage muss das Herz ruhen, bis es wieder schlaegt. Es zaehlt je Spieler, ein zweites Herz hilft nicht. */
    public static final int HERZ_RUHE = 5;
    /** So lange bleibt der Gerettete geschwaecht. */
    public static final int HERZ_SCHWAECHE = 400;
    private static final String HERZ = "fremde.drachenherz";

    public Drachenblut(final Properties eigenschaften)
    {
        super(eigenschaften.stacksTo(16));
    }

    public static void register(final IEventBus bus)
    {
        bus.addListener(Drachenblut::onSchaden);
        bus.addListener(EventPriority.HIGH, Drachenblut::onTod);
        bus.addListener(Drachenblut::onSpielerTick);
    }

    // ---------------------------------------------------------------- Trinken

    @Override
    public int getUseDuration(final ItemStack stack, final LivingEntity wer)
    {
        return 32;
    }

    @Override
    public UseAnim getUseAnimation(final ItemStack stack)
    {
        return UseAnim.DRINK;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(final Level level, final Player spieler, final InteractionHand hand)
    {
        return ItemUtils.startUsingInstantly(level, spieler, hand);
    }

    @Override
    public ItemStack finishUsingItem(final ItemStack stack, final Level level, final LivingEntity wer)
    {
        if (!level.isClientSide())
        {
            wer.addEffect(new MobEffectInstance(FremdeEffekte.DRACHENBLUT, DAUER));
            wer.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, DAUER, 1));
            wer.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, DAUER));
        }
        if (wer instanceof Player p)
        {
            return ItemUtils.createFilledResult(stack, p, new ItemStack(Items.GLASS_BOTTLE), false);
        }
        stack.shrink(1);
        return stack;
    }

    @Override
    public void appendHoverText(final ItemStack stack, final TooltipContext ctx, final List<Component> zeilen, final TooltipFlag flag)
    {
        zeilen.add(Component.translatable(getDescriptionId() + ".hinweis").withStyle(ChatFormatting.GRAY));
    }

    // ---------------------------------------------------------------- Lindenblatt

    /** Kommt dieser Schaden von hinten? */
    public static boolean vonHinten(final LivingEntity opfer, final DamageSource quelle)
    {
        final Vec3 woher = quelle.getSourcePosition();
        return woher != null && woher.subtract(opfer.position()).multiply(1, 0, 1).normalize().dot(Vec3.directionFromRotation(0, opfer.getYRot())) < -0.4;
    }

    private static void onSchaden(final LivingIncomingDamageEvent e)
    {
        if (!e.getEntity().level().isClientSide() && e.getEntity().hasEffect(FremdeEffekte.DRACHENBLUT) && vonHinten(e.getEntity(), e.getSource()))
        {
            e.setAmount(e.getAmount() * LINDENBLATT);
        }
    }

    // ---------------------------------------------------------------- Sprache der Voegel

    private static void onSpielerTick(final PlayerTickEvent.Post e)
    {
        if (e.getEntity() instanceof ServerPlayer p && p.tickCount % VOGEL_TAKT == 0 && p.hasEffect(FremdeEffekte.DRACHENBLUT))
        {
            voegel(p);
        }
    }

    private static boolean vogel(final Mob m)
    {
        final EntityType<?> t = m.getType();
        return m.isAlive() && (t == FremdeEntities.ASCHKRAEHEN.get() || t == FremdeEntities.GLANZELSTER.get() || t == FremdeEntities.STURMFALKE.get()
                || t == EntityType.PARROT);
    }

    /** Ein Vogel in der Naehe zeigt auf das naechste Versteck: einen Behaelter, den noch niemand geoeffnet hat. @return wohin, oder null */
    public static BlockPos voegel(final ServerPlayer p)
    {
        final ServerLevel level = p.serverLevel();
        final Mob vogel = level.getNearestEntity(level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(VOGEL_WEITE), Drachenblut::vogel),
                net.minecraft.world.entity.ai.targeting.TargetingConditions.forNonCombat().ignoreLineOfSight().range(VOGEL_WEITE * 2), p, p.getX(), p.getY(), p.getZ());
        final BlockPos ziel = vogel == null ? null : versteck(level, vogel.blockPosition());
        if (ziel == null)
        {
            return null;
        }
        final Vec3 von = vogel.position().add(0, vogel.getBbHeight() + 0.3, 0);
        final Vec3 weg = Vec3.atCenterOf(ziel).subtract(von);
        final int n = (int) Math.min(12, weg.length() * 2);
        for (int i = 0; i <= n; i++)
        {
            final Vec3 q = von.add(weg.normalize().scale(i * 0.5));
            level.sendParticles(p, ParticleTypes.HAPPY_VILLAGER, true, q.x, q.y, q.z, 1, 0, 0, 0, 0);
        }
        vogel.playAmbientSound();
        return ziel;
    }

    private static BlockPos versteck(final ServerLevel level, final BlockPos um)
    {
        BlockPos bestes = null;
        final int r = (int) VOGEL_WEITE;
        for (int cx = um.getX() - r >> 4; cx <= um.getX() + r >> 4; cx++)
        {
            for (int cz = um.getZ() - r >> 4; cz <= um.getZ() + r >> 4; cz++)
            {
                if (!level.hasChunk(cx, cz))
                {
                    continue;
                }
                for (final BlockEntity be : level.getChunk(cx, cz).getBlockEntities().values())
                {
                    if (be instanceof RandomizableContainerBlockEntity c && c.getLootTable() != null && be.getBlockPos().closerThan(um, VOGEL_WEITE)
                            && (bestes == null || be.getBlockPos().distSqr(um) < bestes.distSqr(um)))
                    {
                        bestes = be.getBlockPos();
                    }
                }
            }
        }
        return bestes;
    }

    // ---------------------------------------------------------------- Drachenherz

    /** Hoechstens alle {@link #HERZ_RUHE} Spieltage schlaegt das Drachenherz fuer seinen Traeger weiter. */
    private static void onTod(final LivingDeathEvent e)
    {
        if (e.getEntity() instanceof ServerPlayer p && !e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && Fuerstenschatz.traegt(p, FremdeItems.DRACHENHERZ.get()) && herzSchlaegt(p))
        {
            e.setCanceled(true);
        }
    }

    public static boolean herzSchlaegt(final ServerPlayer p)
    {
        final long heute = FremdeDaten.get(p.server).spieltag();
        final CompoundTag bleibt = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (bleibt.contains(HERZ) && heute - bleibt.getLong(HERZ) < HERZ_RUHE)
        {
            return false;
        }
        bleibt.putLong(HERZ, heute);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, bleibt);
        p.setHealth(HERZ_LEBEN);
        p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 100));
        p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, HERZ_SCHWAECHE, 1));
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, HERZ_SCHWAECHE / 4, 0));
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 2f, 0.8f);
        p.serverLevel().sendParticles(ParticleTypes.FLAME, p.getX(), p.getY() + 1, p.getZ(), 30, 0.4, 0.6, 0.4, 0.05);
        p.displayClientMessage(Component.translatable("item.fremde.drachenherz.schlaegt").withStyle(ChatFormatting.GOLD), true);
        Fremde.LOGGER.debug("Drachenherz rettet {}", p.getGameProfile().getName());
        return true;
    }
}
