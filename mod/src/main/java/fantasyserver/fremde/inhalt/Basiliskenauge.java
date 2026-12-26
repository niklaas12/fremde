package fantasyserver.fremde.inhalt;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Basiliskenauge: laesst ein angesehenes Wesen kurz erstarren. Bosse, Spieler und zahme Tiere nicht. Startwerte. */
public class Basiliskenauge extends Item
{
    public static final double WEITE = 12.0;
    public static final int STARRE = 100;
    public static final int PAUSE = 600;
    private static final TagKey<EntityType<?>> BOSSE = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("c", "bosses"));

    public Basiliskenauge(final Properties eigenschaften)
    {
        super(eigenschaften.durability(24));
    }

    public static boolean wirktAuf(final LivingEntity e)
    {
        return e instanceof Mob && e.isAlive() && !e.getType().is(BOSSE) && !(e instanceof TamableAnimal t && t.isTame());
    }

    /** Das Wesen, das der Spieler ansieht: das mit dem kleinsten Winkel zum Blick, hoechstens 15 Grad daneben. */
    public static LivingEntity ziel(final Player p)
    {
        LivingEntity bestes = null;
        double winkel = 0.966;
        for (final LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(WEITE), Basiliskenauge::wirktAuf))
        {
            final Vec3 zu = e.getBoundingBox().getCenter().subtract(p.getEyePosition());
            final double w = p.getViewVector(1f).dot(zu.normalize());
            if (zu.length() <= WEITE && w > winkel && p.hasLineOfSight(e))
            {
                bestes = e;
                winkel = w;
            }
        }
        return bestes;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(final Level level, final Player spieler, final InteractionHand hand)
    {
        final ItemStack stack = spieler.getItemInHand(hand);
        final LivingEntity ziel = ziel(spieler);
        if (ziel == null)
        {
            return InteractionResultHolder.pass(stack);
        }
        if (level instanceof ServerLevel sl)
        {
            ziel.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, STARRE, 9), spieler);
            ziel.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, STARRE, 3), spieler);
            sl.sendParticles(ParticleTypes.ASH, ziel.getX(), ziel.getY() + ziel.getBbHeight() / 2, ziel.getZ(), 40, 0.4, 0.5, 0.4, 0.01);
            sl.playSound(null, ziel.blockPosition(), SoundEvents.STONE_PLACE, SoundSource.PLAYERS, 1f, 0.6f);
            stack.hurtAndBreak(1, spieler, LivingEntity.getSlotForHand(hand));
            spieler.getCooldowns().addCooldown(this, PAUSE);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(final ItemStack stack, final TooltipContext ctx, final List<Component> zeilen, final TooltipFlag art)
    {
        zeilen.add(Component.translatable("item.fremde.basiliskenauge.hinweis").withStyle(ChatFormatting.GRAY));
    }
}
