package fantasyserver.fremde.inhalt;

import fantasyserver.fremde.koenig.StueckLeser;
import fantasyserver.fremde.koenig.StueckText;
import fantasyserver.fremde.koenig.Vorhang;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Das Stueck "Der Koenig in Gelb" (docs/fremde/08-aberrationen-und-jenseitige.md, Abschnitt 5.1): ein Buch in zwei Akten,
 * die wie in einem gewoehnlichen Buch aufeinander folgen.
 * <ul>
 *     <li>Wer das Buch aufschlaegt, liest den ersten Akt: Entrueckung I fuer {@link #AKT1_TICKS} Ticks.</li>
 *     <li>Wer weiterblaettert, liest den zweiten Akt: Sobald die erste Seite des zweiten Akts aufgeschlagen ist, meldet der
 *     Client das ({@link StueckLeser}), und es gibt Entrueckung III fuer {@link #AKT2_TICKS} Ticks. Unter den Bedingungen aus
 *     {@link Vorhang#bereit} beginnt der Dunst, und der Koenig kommt. Das gilt einmal je Aufschlagen.</li>
 * </ul>
 * Der Text steht in der Buchdatei ({@link StueckText}), er wird bei jedem Lesen frisch ins Buch gelegt.
 */
public class Stueck extends Item
{
    public static final int AKT1_TICKS = 1200;
    public static final int AKT2_TICKS = 2400;
    /** Wer das Buch aufgeschlagen und den zweiten Akt noch nicht erreicht hat. Schuetzt vor wiederholten Meldungen. */
    private static final Set<UUID> AUFGESCHLAGEN = new HashSet<>();

    public Stueck(final Properties eigenschaften)
    {
        super(eigenschaften.stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(final Level level, final Player spieler, final InteractionHand hand)
    {
        final ItemStack buch = spieler.getItemInHand(hand);
        if (spieler instanceof ServerPlayer sp)
        {
            final int akt2 = schlageAuf(sp, buch);
            PacketDistributor.sendToPlayer(sp, new StueckLeser.Oeffnen(hand == InteractionHand.OFF_HAND, akt2));
        }
        return InteractionResultHolder.sidedSuccess(buch, level.isClientSide());
    }

    /**
     * Legt beide Akte ins Buch, der Leser beginnt den ersten Akt.
     *
     * @return die Seite (ab 0), mit der der zweite Akt beginnt
     */
    public static int schlageAuf(final ServerPlayer sp, final ItemStack buch)
    {
        final StueckText.Gebunden gebunden = StueckText.binde(StueckText.lies(sp.server));
        buch.set(DataComponents.WRITTEN_BOOK_CONTENT, StueckText.buch(gebunden));
        sp.containerMenu.broadcastChanges();
        sp.awardStat(Stats.ITEM_USED.get(buch.getItem()));
        Entrueckung.steigere(sp, 1, AKT1_TICKS);
        AUFGESCHLAGEN.add(sp.getUUID());
        return gebunden.akt2();
    }

    /**
     * Der Leser ist im zweiten Akt angekommen. Zaehlt nur, wenn er das Buch aufgeschlagen hat und es noch in der Hand haelt.
     *
     * @return ob der Vorhang aufgeht
     */
    public static boolean zweiterAkt(final ServerPlayer sp)
    {
        if (!AUFGESCHLAGEN.remove(sp.getUUID())
                || !(sp.getMainHandItem().getItem() instanceof Stueck || sp.getOffhandItem().getItem() instanceof Stueck))
        {
            return false;
        }
        Entrueckung.steigere(sp, 3, AKT2_TICKS, true);
        final Vorhang.Grund grund = Vorhang.bereit(sp);
        if (grund != Vorhang.Grund.BEREIT)
        {
            // Der Leser soll wissen, woran es liegt, sonst haelt er das Stueck fuer kaputt
            sp.displayClientMessage(Component.translatable("stueck.fremde.grund." + grund.name().toLowerCase(java.util.Locale.ROOT)).withStyle(ChatFormatting.ITALIC, ChatFormatting.GRAY), false);
            return false;
        }
        Vorhang.beginne(sp);
        return true;
    }

    @Override
    public void appendHoverText(final ItemStack stack, final TooltipContext ctx, final List<Component> zeilen, final TooltipFlag flag)
    {
        zeilen.add(Component.translatable("item.fremde.stueck.hinweis").withStyle(ChatFormatting.GRAY));
    }
}
