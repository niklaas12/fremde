package fantasyserver.fremde.flug;

import fantasyserver.fremde.entity.EchterDrache;
import fantasyserver.fremde.entity.Himmelsjaeger;
import fantasyserver.fremde.entity.Schwingdrache;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Sichere Landung (docs/fremde/06-flugbann.md, Abschnitt 9): Wen ein Himmelsjaeger oder ein Drache aus der Luft holt, der landet an der
 * Oberflaeche und nicht in einer Hoehle oder Schlucht. Vom Treffer bis zur Landung merkt sie sich den letzten Ort im Freien. Geraet der
 * Fallende unter die Erde, setzt sie ihn daneben auf den Boden. Wer schon in einer Hoehle getroffen wurde oder selbst weiterfliegt, bleibt,
 * wo er ist.
 */
public final class Landung
{
    /** So viele Bloecke unter der Oberflaeche zaehlt als Hoehle. */
    private static final int TIEFE = 3;
    /** So tief muss ein Loch sein, damit es als Schlucht zaehlt. */
    private static final int LOCH_TIEFE = 6;
    private static final int LOCH_WEITE = 5;
    private static final int SUCHWEITE = 24;
    /** Spaetestens dann endet die Aufsicht. */
    private static final int FRIST = 1200;
    /** Wer nach dem Treffer so lange selbst weiterfliegt, bestimmt seinen Weg wieder allein. */
    private static final int FLIEGT_WEITER = 100;

    private static final Map<UUID, Fall> FAELLE = new HashMap<>();

    private static final class Fall
    {
        private Vec3 frei;
        private int ticks;
        private int fliegt;
    }

    private Landung()
    {
    }

    public static void register(final IEventBus bus)
    {
        bus.addListener(Landung::onTreffer);
        bus.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer p && FAELLE.containsKey(p.getUUID()))
            {
                pruefe(p);
            }
        });
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> FAELLE.remove(e.getEntity().getUUID()));
        bus.addListener((PlayerEvent.PlayerChangedDimensionEvent e) -> FAELLE.remove(e.getEntity().getUUID()));
        bus.addListener((PlayerEvent.PlayerRespawnEvent e) -> FAELLE.remove(e.getEntity().getUUID()));
    }

    public static void zuruecksetzen()
    {
        FAELLE.clear();
    }

    private static void onTreffer(final LivingDamageEvent.Post e)
    {
        final Entity von = e.getSource().getEntity();
        if (!(von instanceof Himmelsjaeger || von instanceof EchterDrache || von instanceof Schwingdrache))
        {
            return;
        }
        // Auch wer auf dem getroffenen Drachen sitzt
        final Entity wer = e.getEntity() instanceof Player ? e.getEntity() : e.getEntity().getFirstPassenger();
        if (wer instanceof ServerPlayer p)
        {
            beginne(p);
        }
    }

    /** Ab jetzt bis zur Landung. Am Boden, im Wasser oder unter der Erde passiert nichts. */
    public static void beginne(final ServerPlayer p)
    {
        if (p.isCreative() || p.isSpectator() || p.getRootVehicle().onGround() || p.isInWater() || !p.level().dimensionType().hasSkyLight())
        {
            return;
        }
        final Fall alt = FAELLE.get(p.getUUID());
        if (alt != null)
        {
            alt.ticks = 0;
            alt.fliegt = 0;
        }
        else if (oben(p.serverLevel(), p.blockPosition()))
        {
            final Fall f = new Fall();
            f.frei = p.position();
            FAELLE.put(p.getUUID(), f);
        }
    }

    public static boolean beaufsichtigt(final Player p)
    {
        return FAELLE.containsKey(p.getUUID());
    }

    /** Ein Tick der Aufsicht. @return ob der Spieler an die Oberflaeche gesetzt wurde */
    public static boolean pruefe(final ServerPlayer p)
    {
        final Fall f = FAELLE.get(p.getUUID());
        if (f == null)
        {
            return false;
        }
        f.fliegt = Flugbann.fliegt(p, true) ? f.fliegt + 1 : 0;
        if (!p.isAlive() || p.isCreative() || p.isSpectator() || ++f.ticks > FRIST || f.fliegt > FLIEGT_WEITER)
        {
            FAELLE.remove(p.getUUID());
            return false;
        }
        if (oben(p.serverLevel(), p.blockPosition()))
        {
            f.frei = p.position();
        }
        else if (f.fliegt == 0 && !p.isPassenger())
        {
            FAELLE.remove(p.getUUID());
            return setzeAb(p, f.frei);
        }
        if (p.getRootVehicle().onGround() || p.isInWater())
        {
            FAELLE.remove(p.getUUID());
        }
        return false;
    }

    /** Weder unter der Erde noch in einem engen, tiefen Loch. */
    public static boolean oben(final ServerLevel level, final BlockPos pos)
    {
        if (!Flugbann.imFreien(level, pos) && pos.getY() < hoehe(level, pos.getX(), pos.getZ()) - TIEFE)
        {
            return false;
        }
        int waende = 0;
        for (int i = 0; i < 8; i++)
        {
            final double w = Math.PI / 4 * i;
            final int x = pos.getX() + (int) Math.round(Math.cos(w) * LOCH_WEITE);
            final int z = pos.getZ() + (int) Math.round(Math.sin(w) * LOCH_WEITE);
            if (hoehe(level, x, z) > pos.getY() + LOCH_TIEFE)
            {
                waende++;
            }
        }
        return waende < 6;
    }

    private static int hoehe(final ServerLevel level, final int x, final int z)
    {
        return level.hasChunk(x >> 4, z >> 4) ? level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) : level.getMinBuildHeight();
    }

    /** Der naechste freie Platz an der Oberflaeche rund um den letzten Ort im Freien. */
    private static boolean setzeAb(final ServerPlayer p, final Vec3 mitte)
    {
        final ServerLevel level = p.serverLevel();
        for (int r = 0; r <= SUCHWEITE; r++)
        {
            final int n = Math.max(1, r * 6);
            for (int i = 0; i < n; i++)
            {
                final double w = Math.PI * 2 * i / n;
                final int x = Mth.floor(mitte.x + Math.cos(w) * r);
                final int z = Mth.floor(mitte.z + Math.sin(w) * r);
                final BlockPos ziel = new BlockPos(x, hoehe(level, x, z), z);
                if (ziel.getY() < p.getY() + TIEFE || level.getFluidState(ziel.below()).is(FluidTags.LAVA) || !oben(level, ziel))
                {
                    continue;
                }
                final Vec3 v = Vec3.atBottomCenterOf(ziel);
                if (level.noCollision(p, p.getDimensions(p.getPose()).makeBoundingBox(v)))
                {
                    p.teleportTo(v.x, v.y, v.z);
                    p.setDeltaMovement(Vec3.ZERO);
                    p.hurtMarked = true;
                    p.resetFallDistance();
                    return true;
                }
            }
        }
        return false;
    }
}
