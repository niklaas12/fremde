package fantasyserver.fremde.drache;

import fantasyserver.fremde.Fremde;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Was der Reiter seinem Drachen per Taste befiehlt (docs/fremde/13-echte-drachen.md, Abschnitte 6 und 20): Odem, Sturzangriff oder Biss. */
public record Drachenbefehl(Art art) implements CustomPacketPayload
{
    public enum Art
    {
        ODEM, STURZ, BISS
    }

    public static final Type<Drachenbefehl> TYPE = new Type<>(Fremde.id("drachenbefehl"));
    public static final StreamCodec<ByteBuf, Drachenbefehl> CODEC = ByteBufCodecs.VAR_INT.map(i -> new Drachenbefehl(Art.values()[Math.floorMod(i, Art.values().length)]), b -> b.art.ordinal());

    public Drachenbefehl(final boolean sturz)
    {
        this(sturz ? Art.STURZ : Art.ODEM);
    }

    public static void register(final IEventBus modBus)
    {
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("2").playToServer(TYPE, CODEC, (b, ctx) -> b.ausfuehren(ctx.player())));
    }

    /** Gilt nur fuer den, der den Drachen lenkt. @return ob der Drache gehorcht */
    public boolean ausfuehren(final Player reiter)
    {
        return reiter.getVehicle() instanceof Reitdrache d && d.reiter() == reiter && (art == Art.BISS ? d.beissen() : d.befehl(art == Art.STURZ));
    }

    @Override
    public Type<Drachenbefehl> type()
    {
        return TYPE;
    }
}
