package fantasyserver.fremde.drache;

import fantasyserver.fremde.entity.EchterDrache;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/**
 * Ansage vor dem Drachenruf und dem letzten Atem: Beide sind kaum zu ueberleben, wenn der Drache einen sieht. Grosse Schrift sagt, was zu tun
 * ist, und die Zeile ueber der Schnellleiste sagt bis zuletzt, ob die Deckung reicht. Sie prueft dasselbe wie der Schaden.
 */
public final class Deckung
{
    private static final int TAKT = 4;

    public enum Lage
    {
        SIEHT, GEDECKT, WEIT
    }

    private Deckung()
    {
    }

    public static Lage lage(final EchterDrache drache, final ServerPlayer p, final double weite)
    {
        return drache.distanceTo(p) > weite ? Lage.WEIT : drache.hasLineOfSight(p) ? Lage.SIEHT : Lage.GEDECKT;
    }

    /** Grosse Schrift zu Beginn. */
    public static void ansage(final ServerPlayer p, final String titel, final int ticks)
    {
        p.connection.send(new ClientboundSetTitlesAnimationPacket(3, Math.max(20, ticks - 20), 10));
        p.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("drache.fremde.deckung.wie").withStyle(ChatFormatting.YELLOW)));
        p.connection.send(new ClientboundSetTitleTextPacket(Component.translatable(titel).withStyle(ChatFormatting.RED, ChatFormatting.BOLD)));
    }

    /** Laufend: Reicht die Deckung? @param rest Ticks bis zum Schlag */
    public static void zeige(final EchterDrache drache, final ServerPlayer p, final double weite, final int rest)
    {
        if (rest % TAKT != 0)
        {
            return;
        }
        final Lage l = lage(drache, p, weite);
        final String sek = String.format(java.util.Locale.ROOT, "%.1f", rest / 20.0);
        p.displayClientMessage(Component.translatable("drache.fremde.deckung." + l.name().toLowerCase(java.util.Locale.ROOT), sek)
                .withStyle(l == Lage.SIEHT ? ChatFormatting.RED : ChatFormatting.GREEN, ChatFormatting.BOLD), true);
        if (l == Lage.SIEHT && rest % (2 * TAKT) == 0)
        {
            p.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.HOSTILE, 0.7f, 0.8f);
        }
    }
}
