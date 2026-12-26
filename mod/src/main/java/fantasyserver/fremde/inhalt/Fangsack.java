package fantasyserver.fremde.inhalt;

import fantasyserver.fremde.bestiarium.Art;
import fantasyserver.fremde.bestiarium.Bestiarium;
import fantasyserver.fremde.bestiarium.BestiariumWissen;
import fantasyserver.fremde.entity.KryptidWesen;
import fantasyserver.fremde.entity.Wolpertinger;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;

import java.util.List;

/**
 * Fangsack (docs/fremde/10-kryptiden.md, Abschnitt 3.3). Leer: Rechtsklick auf einen Wolpertinger (auch Elwetritsch) faengt ihn,
 * das zaehlt als erforscht. Voll: Rechtsklick auf einen Block laesst ihn frei; der Freigelassene ist zahm und bleibt in der Naehe.
 */
public class Fangsack extends Item
{
    private final boolean voll;

    public Fangsack(final Properties eigenschaften, final boolean voll)
    {
        super(eigenschaften.stacksTo(voll ? 1 : 16));
        this.voll = voll;
    }

    @Override
    public InteractionResult interactLivingEntity(final ItemStack stack, final Player spieler, final LivingEntity ziel, final InteractionHand hand)
    {
        if (voll || !(ziel instanceof Wolpertinger w) || !w.isAlive())
        {
            return InteractionResult.PASS;
        }
        if (spieler instanceof ServerPlayer sp)
        {
            fange(sp, w, stack);
        }
        return InteractionResult.sidedSuccess(spieler.level().isClientSide());
    }

    /** Faengt das Wesen in einen vollen Sack (oeffentlich fuer Tests). */
    public static ItemStack fange(final ServerPlayer sp, final KryptidWesen w, final ItemStack leer)
    {
        final CompoundTag t = new CompoundTag();
        w.saveWithoutId(t);
        t.putString("id", BuiltInRegistries.ENTITY_TYPE.getKey(w.getType()).toString());
        t.remove("UUID");
        final ItemStack sack = new ItemStack(FremdeItems.FANGSACK_VOLL.get());
        sack.set(DataComponents.ENTITY_DATA, CustomData.of(t));
        final Art art = Art.von(w);
        if (art != null)
        {
            Bestiarium.hebe(sp, art, BestiariumWissen.ERFORSCHT);
            sack.set(DataComponents.CUSTOM_NAME, Component.translatable("item.fremde.fangsack_voll.mit", art.anzeigename())
                    .withStyle(s -> s.withItalic(false)));
        }
        w.level().playSound(null, w.getX(), w.getY(), w.getZ(), SoundEvents.BUNDLE_INSERT, SoundSource.PLAYERS, 1f, 0.8f);
        w.discard();
        leer.consume(1, sp);
        // Inventory.add leert den uebergebenen Stapel (copyAndClear), darum eine Kopie zurueckgeben
        final ItemStack ergebnis = sack.copy();
        if (!sp.getInventory().add(sack))
        {
            sp.drop(sack, false);
        }
        return ergebnis;
    }

    @Override
    public InteractionResult useOn(final UseOnContext ctx)
    {
        if (!voll)
        {
            return InteractionResult.PASS;
        }
        if (ctx.getLevel() instanceof ServerLevel sl)
        {
            final BlockPos ort = ctx.getClickedPos().relative(ctx.getClickedFace());
            if (lasseFrei(sl, ctx.getItemInHand(), ort) != null && ctx.getPlayer() != null)
            {
                final ItemStack leer = new ItemStack(FremdeItems.FANGSACK.get());
                ctx.getItemInHand().consume(1, ctx.getPlayer());
                if (!ctx.getPlayer().getInventory().add(leer))
                {
                    ctx.getPlayer().drop(leer, false);
                }
            }
        }
        return InteractionResult.sidedSuccess(ctx.getLevel().isClientSide());
    }

    /** Laesst das Wesen aus dem Sack an ort frei, zahm. Liefert es oder null. */
    public static Entity lasseFrei(final ServerLevel sl, final ItemStack sack, final BlockPos ort)
    {
        final CustomData daten = sack.get(DataComponents.ENTITY_DATA);
        if (daten == null)
        {
            return null;
        }
        final Entity e = EntityType.loadEntityRecursive(daten.copyTag(), sl, x -> {
            x.moveTo(ort.getX() + 0.5, ort.getY(), ort.getZ() + 0.5, x.getYRot(), 0f);
            return x;
        });
        if (e == null)
        {
            return null;
        }
        if (e instanceof KryptidWesen k)
        {
            k.setzeZahm(true);
        }
        sl.addFreshEntity(e);
        sl.playSound(null, ort, SoundEvents.BUNDLE_DROP_CONTENTS, SoundSource.PLAYERS, 1f, 1f);
        return e;
    }

    @Override
    public void appendHoverText(final ItemStack stack, final TooltipContext ctx, final List<Component> zeilen, final TooltipFlag flag)
    {
        zeilen.add(Component.translatable(getDescriptionId() + ".hinweis").withStyle(ChatFormatting.GRAY));
    }
}
