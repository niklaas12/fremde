package fantasyserver.fremde.welt;

import fantasyserver.fremde.Config;
import fantasyserver.fremde.Fremde;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Meldet einem Spieler, dass er einen Ring betreten hat (docs/fremde/01-grundlagen.md, Abschnitt 3): Sein Name erscheint gross auf dem
 * Bildschirm. Im Nether auch bei der Ankunft durch das Portal. Beim Einloggen erscheint nichts, und wer an einer Grenze hin und her laeuft, sieht denselben Namen nicht staendig.
 */
public final class Ringwechsel
{
    /** So viele Pruefungen (eine je Sekunde) muss er im neuen Ring sein. */
    public static final int DAUER = 2;
    /** So viele Sekunden lang erscheint derselbe Name nicht noch einmal. */
    public static final int PAUSE = 60;
    private static final Map<UUID, Reisender> STAENDE = new HashMap<>();

    /** Wo ein Spieler zuletzt war, und je Welt sein Stand. */
    private static final class Reisender
    {
        private Welt welt;
        private final Map<Welt, Stand> staende = new EnumMap<>(Welt.class);

        private boolean schritt(final Welt hier, final int ring)
        {
            final Stand s = staende.computeIfAbsent(hier, k -> new Stand());
            if (welt != null && welt != hier && !hier.wandert())
            {
                s.ankunft();
            }
            welt = hier;
            return s.schritt(ring);
        }
    }

    private Ringwechsel()
    {
    }

    /** Zustand eines Spielers. */
    public static final class Stand
    {
        private static final int ANGEKOMMEN = -2;
        private int ring = -1;
        private int neu = -1;
        private int seit;
        private int zeit;
        private final int[] zuletzt = new int[Ringe.ANZAHL];

        public Stand()
        {
            java.util.Arrays.fill(zuletzt, -PAUSE);
        }

        /** Er kommt aus einer anderen Welt: Auch der Ring, in dem er landet, wird angesagt. */
        public void ankunft()
        {
            ring = ANGEKOMMEN;
            neu = -1;
            seit = 0;
        }

        /** Eine Pruefung je Sekunde. @return ob der Name dieses Rings jetzt erscheint */
        public boolean schritt(final int hier)
        {
            zeit++;
            if (ring == -1 || hier == ring)
            {
                ring = hier;
                neu = -1;
                seit = 0;
                return false;
            }
            seit = hier == neu ? seit + 1 : 1;
            neu = hier;
            if (seit < DAUER)
            {
                return false;
            }
            final boolean zeigen = zeit - zuletzt[hier] >= PAUSE;
            if (ring >= 0)
            {
                zuletzt[ring] = zeit;
            }
            zuletzt[hier] = zeit;
            ring = hier;
            neu = -1;
            seit = 0;
            return zeigen;
        }
    }

    /** An den Client: Diesen Ring hat er betreten. */
    public record Betreten(int welt, int ring) implements CustomPacketPayload
    {
        public static final Type<Betreten> TYP = new Type<>(Fremde.id("ring_betreten"));
        public static final StreamCodec<ByteBuf, Betreten> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Betreten::welt, ByteBufCodecs.VAR_INT, Betreten::ring, Betreten::new);

        @Override
        public Type<Betreten> type()
        {
            return TYP;
        }
    }

    public static void register(final IEventBus modBus, final IEventBus bus)
    {
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("2").playToClient(Betreten.TYP, Betreten.CODEC, (b, ctx) -> ctx.enqueueWork(() -> {
            if (FMLEnvironment.dist.isClient())
            {
                fantasyserver.fremde.client.RingSchriftzug.zeige(Welt.values()[Math.floorMod(b.welt(), Welt.values().length)], b.ring());
            }
        })));
        bus.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer p && p.tickCount % 20 == 0 && Welt.von(p.level()) != null)
            {
                final Welt welt = Welt.von(p.level());
                final int ring = Ringe.ring(Ringe.ringWert(p.serverLevel(), p.blockPosition()));
                if (STAENDE.computeIfAbsent(p.getUUID(), k -> new Reisender()).schritt(welt, ring) && Config.RING_SCHRIFTZUG.get())
                {
                    zeige(p, welt, ring);
                }
            }
        });
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> STAENDE.remove(e.getEntity().getUUID()));
    }

    public static void zeige(final ServerPlayer p, final Welt welt, final int ring)
    {
        PacketDistributor.sendToPlayer(p, new Betreten(welt.ordinal(), ring));
    }
}
