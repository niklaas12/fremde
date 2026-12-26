package fantasyserver.fremde.koenig;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.inhalt.Stueck;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * Das Stueck als ein durchgehendes Buch: Der Server schickt mit {@link Oeffnen} die Seite, auf der der zweite Akt beginnt,
 * der Client meldet mit {@link ZweiterAkt}, sobald der Leser dort umblaettert. Die Buchansicht laeuft nur auf dem Client,
 * ohne diese Meldung wuesste der Server nicht, wie weit gelesen wurde.
 */
public final class StueckLeser
{
    private StueckLeser()
    {
    }

    /** Server an Client: Buch in dieser Hand oeffnen, der zweite Akt beginnt auf Seite {@code akt2} (ab 0). */
    public record Oeffnen(boolean nebenhand, int akt2) implements CustomPacketPayload
    {
        public static final Type<Oeffnen> TYP = new Type<>(Fremde.id("stueck_oeffnen"));
        public static final StreamCodec<ByteBuf, Oeffnen> CODEC = StreamCodec.composite(
                ByteBufCodecs.BOOL, Oeffnen::nebenhand, ByteBufCodecs.VAR_INT, Oeffnen::akt2, Oeffnen::new);

        @Override
        public Type<Oeffnen> type()
        {
            return TYP;
        }
    }

    /** Client an Server: Der Leser hat die erste Seite des zweiten Akts aufgeschlagen. */
    public record ZweiterAkt() implements CustomPacketPayload
    {
        public static final ZweiterAkt EINS = new ZweiterAkt();
        public static final Type<ZweiterAkt> TYP = new Type<>(Fremde.id("stueck_zweiter_akt"));
        public static final StreamCodec<ByteBuf, ZweiterAkt> CODEC = StreamCodec.unit(EINS);

        @Override
        public Type<ZweiterAkt> type()
        {
            return TYP;
        }
    }

    public static void register(final IEventBus modBus)
    {
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1")
                .playToClient(Oeffnen.TYP, Oeffnen.CODEC, (daten, ctx) -> ctx.enqueueWork(() -> {
                    if (FMLEnvironment.dist.isClient())
                    {
                        fantasyserver.fremde.client.StueckOeffner.oeffne(daten.nebenhand(), daten.akt2());
                    }
                }))
                .playToServer(ZweiterAkt.TYP, ZweiterAkt.CODEC, (daten, ctx) -> ctx.enqueueWork(() -> {
                    if (ctx.player() instanceof ServerPlayer sp)
                    {
                        Stueck.zweiterAkt(sp);
                    }
                })));
    }
}
