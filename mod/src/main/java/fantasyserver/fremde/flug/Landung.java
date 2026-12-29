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
 * Sichere Landung (docs/fremde/06-flugbann.md, Abschnitt 9): Wen ein Himmelsjaeger oder ein Drache aus der Luft holt, fallen laesst
 * oder am Boden wegstoesst, der landet an der Oberflaeche und nicht in einer Hoehle oder Schlucht. Vom Treffer bis zur Landung merkt sie sich
 * den letzten Ort im Freien. Geraet der Fallende unter die Erde, setzt sie ihn daneben auf den Boden. Wer schon in einer Hoehle getroffen wurde
 * oder selbst weiterfliegt, bleibt, wo er ist.
 */
public final class Landung
{
    /** So viele Bloecke unter der Oberflaeche zaehlt als Hoehle. */
    private static final int TIEFE = 3;
    /** So tief muss ein Loch sein, damit es als Schlucht zaehlt. */
    private static final int LOCH_TIEFE = 6;
    private static final int LOCH_WEITE = 5;
    /** Weite Schaechte und Dolinen: Himmelslicht faellt bis zum Grund, das Licht allein verraet sie nicht. */
    private static final int SCHACHT_TIEFE = 10;
    private static final int[] SCHACHT_WEITEN = {5, 10, 16};
    private static final int SUCHWEITE = 40;
    /**
     * So lange nach einem Treffer beendet Bodenberuehrung die Aufsicht noch nicht: Der Rueckstoss hebt erst ab, und bei einem, der getragen
     * wurde, stimmt der Bodenkontakt auf dem Server nicht, bis sein Client sich wieder meldet.
     */
    public static final int STOSS_TICKS = 15;
    /** Spaetestens dann endet die Aufsicht. */
    private static final int FRIST = 1200;
    /** Wer nach dem Treffer so lange selbst weiterfliegt, bestimmt seinen Weg wieder allein. */
    private static final int FLIEGT_WEITER = 100;

    private static final Map<UUID, Fall> FAELLE = new HashMap<>();

    private static final class Fall
    {
        private Vec3 frei;
        /** Wo er zuletzt sicher am Boden stand, bevor es ihn erwischte, oder null. */
        private Vec3 boden;
        private int ticks;
        private int fliegt;
        private int unten;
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
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p)
            {
                abgemeldet(p);
            }
        });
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

    /** Ab jetzt bis zur Landung, auch wenn er gerade noch steht: Der Stoss kann ihn in ein Loch werfen. Im Wasser oder unter der Erde passiert nichts. */
    public static void beginne(final ServerPlayer p)
    {
        if (p.isCreative() || p.isSpectator() || p.isInWater() || !p.level().dimensionType().hasSkyLight())
        {
            return;
        }
        final Fall alt = FAELLE.get(p.getUUID());
        if (alt != null)
        {
            alt.ticks = 0;
            alt.fliegt = 0;
            if (p.onGround() && !p.isPassenger() && oben(p.serverLevel(), p.blockPosition()))
            {
                alt.boden = p.position();
            }
        }
        else if (oben(p.serverLevel(), p.blockPosition()))
        {
            final Fall f = new Fall();
            f.frei = p.position();
            f.boden = p.onGround() && !p.isPassenger() ? p.position() : null;
            FAELLE.put(p.getUUID(), f);
        }
    }

    /** Darf ein Schwingdrache ihn hier packen? Nur, wo die Aufsicht greift: nicht in Schluchten, Schaechten oder Hoehleneingaengen. */
    public static boolean sicher(final ServerPlayer p)
    {
        return p.level().dimensionType().hasSkyLight() && oben(p.serverLevel(), p.blockPosition());
    }

    /** Ein Schwingdrache packt ihn: Aufsicht vom Boden an, auch aus flachem Wasser und ohne Schaden. */
    public static void gepackt(final ServerPlayer p, final Vec3 stand)
    {
        final Fall f = new Fall();
        f.frei = stand;
        f.boden = stand;
        FAELLE.put(p.getUUID(), f);
    }

    /** Meldet er sich im Griff oder im Fallen ab, steht er beim naechsten Mal dort, wo es ihn erwischt hat. */
    private static void abgemeldet(final ServerPlayer p)
    {
        if (p.getVehicle() instanceof Schwingdrache d && d.haelt(p))
        {
            d.loslassen();
        }
        final Fall f = FAELLE.remove(p.getUUID());
        if (f != null && p.isAlive() && !(f.boden != null && zurueck(p, f.boden)) && !oben(p.serverLevel(), p.blockPosition()))
        {
            setzeAb(p, f.frei);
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
            // Oben kein Platz: dorthin, wo er vorher stand. Geht auch das nicht, bald noch einmal, auch wenn er unten schon liegt
            f.unten++;
            if (f.unten % 10 == 1 && (setzeAb(p, f.frei) || f.boden != null && zurueck(p, f.boden)))
            {
                FAELLE.remove(p.getUUID());
                return true;
            }
            return false;
        }
        if (p.getVehicle() instanceof Schwingdrache d && d.haelt(p))
        {
            return false;
        }
        if (f.ticks > STOSS_TICKS && p.getRootVehicle().onGround() || p.isInWater())
        {
            FAELLE.remove(p.getUUID());
            // Flach unter der Oberflaeche zaehlt noch als oben: Wer unter dem Ort des Griffs im Dunkeln landet, ist durch den Boden gerutscht
            return f.boden != null && !p.isPassenger() && f.fliegt == 0 && p.getY() < f.boden.y - 1 && !Flugbann.imFreien(p)
                    && p.position().subtract(f.boden).horizontalDistance() < 8 && zurueck(p, f.boden);
        }
        return false;
    }

    private static boolean zurueck(final ServerPlayer p, final Vec3 v)
    {
        if (!p.level().noCollision(p, p.getDimensions(p.getPose()).makeBoundingBox(v)))
        {
            return false;
        }
        stelle(p, v);
        return true;
    }

    private static void stelle(final ServerPlayer p, final Vec3 v)
    {
        p.teleportTo(v.x, v.y, v.z);
        p.setDeltaMovement(Vec3.ZERO);
        p.hurtMarked = true;
        p.resetFallDistance();
    }

    /** Weder unter der Erde noch in einem Loch oder Schacht. Ein Tal, das nach zwei Seiten offen ist, zaehlt als oben. */
    public static boolean oben(final ServerLevel level, final BlockPos pos)
    {
        if (!Flugbann.imFreien(level, pos) && pos.getY() < hoehe(level, pos.getX(), pos.getZ()) - TIEFE)
        {
            return false;
        }
        int waende = 0;
        int schacht = 0;
        for (int i = 0; i < 8; i++)
        {
            final double w = Math.PI / 4 * i;
            final int x = pos.getX() + (int) Math.round(Math.cos(w) * LOCH_WEITE);
            final int z = pos.getZ() + (int) Math.round(Math.sin(w) * LOCH_WEITE);
            if (hoehe(level, x, z) > pos.getY() + LOCH_TIEFE)
            {
                waende++;
            }
            for (final int weit : SCHACHT_WEITEN)
            {
                if (hoehe(level, pos.getX() + (int) Math.round(Math.cos(w) * weit), pos.getZ() + (int) Math.round(Math.sin(w) * weit)) > pos.getY() + SCHACHT_TIEFE)
                {
                    schacht++;
                    break;
                }
            }
        }
        return waende < 6 && schacht < 7;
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
                    stelle(p, v);
                    return true;
                }
            }
        }
        return false;
    }
}
