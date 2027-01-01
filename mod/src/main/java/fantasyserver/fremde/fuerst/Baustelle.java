package fantasyserver.fremde.fuerst;

import fantasyserver.fremde.fuerst.BauplatteBlock.Zustand;
import fantasyserver.fremde.fuerst.BauwerkBlock.Art;
import fantasyserver.fremde.inhalt.FremdeItems;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Ein Umbau des Bauplatzes, vom leuchtenden Grundriss bis zum Abriss. Was er den Spielern tut, entscheidet der Erbauer selbst, hier geht es nur um
 * Bloecke. Ab der zweiten Phase baut er schief, in der dritten bleiben Loecher.
 * <ol>
 *     <li>{@link Stand#ANSAGE}: Der Grundriss leuchtet, hell ist sicher, rot nicht. Gegen Ende wachsen Mauern, Tuerme und Decke.</li>
 *     <li>{@link Stand#STEHT}: Es ist geschehen ({@link #tick} meldet das einmal), das Bauwerk bleibt eine Weile.</li>
 *     <li>{@link Stand#ABBAU}: Von oben nach unten verschwindet alles, der Boden schliesst sich.</li>
 * </ol>
 */
public final class Baustelle
{
    public enum Stand
    {
        LEER,
        ANSAGE,
        STEHT,
        ABBAU
    }

    /** Alle, an denen gerade gebaut wird. Bloecke fragen hier nach, ob sie noch gebraucht werden. */
    private static final Set<Baustelle> AKTIVE = Collections.newSetFromMap(new WeakHashMap<>());
    public static final int STEHEN = 160;
    private static final int MAUER_HOCH = 4;
    private static final int TURM_HOCH = Bauplatz.GERUEST - Bauplatz.BODEN;
    /** Auf dieser Hoehe liegt die Decke, oben ist sie so hoch wie das Geruest. */
    private static final int DECKE = Bauplatz.GERUEST - 1;
    /** So lange vor dem Schlag haengt sie schon da. */
    private static final int DECKE_VORHER = 24;

    private final Entity erbauer;
    private final Bauplatz platz;
    private Stand stand = Stand.LEER;
    private Bauplan plan = Bauplan.MAUERN;
    private int uhr;
    private int ansage;
    private int phase;
    /** Platten, auf denen man sicher ist, in Weltkoordinaten. */
    private final Set<BlockPos> hell = new HashSet<>();
    private final Set<BlockPos> rot = new HashSet<>();
    private final Set<BlockPos> loecher = new HashSet<>();
    /** Bauteile je Schicht (Hoehe im Entwurf). */
    private final TreeMap<Integer, Map<BlockPos, Art>> schichten = new TreeMap<>();

    public Baustelle(final Entity erbauer, final Bauplatz platz)
    {
        this.erbauer = erbauer;
        this.platz = platz;
    }

    public static boolean aktiv(final ServerLevel sl, final BlockPos pos)
    {
        AKTIVE.removeIf(b -> b.erbauer.isRemoved() || !b.erbauer.isAlive());
        return AKTIVE.stream().anyMatch(b -> b.stand != Stand.LEER && b.erbauer.level() == sl && b.platz.raum().contains(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5));
    }

    public Stand stand()
    {
        return stand;
    }

    public Bauplan plan()
    {
        return plan;
    }

    public Set<BlockPos> hell()
    {
        return Collections.unmodifiableSet(hell);
    }

    public Set<BlockPos> rot()
    {
        return Collections.unmodifiableSet(rot);
    }

    /** Gibt es an dieser Stelle des Feldes gerade ein Loch? */
    public boolean offen(final ServerLevel sl, final BlockPos platte)
    {
        final BlockState z = sl.getBlockState(platte);
        return z.getBlock() instanceof BauplatteBlock && z.getValue(BauplatteBlock.ZUSTAND) == Zustand.OFFEN;
    }

    // ---------------------------------------------------------------- Zeichnen

    public void beginne(final ServerLevel sl, final Bauplan was, final int inPhase, final int ticks)
    {
        raeume(sl);
        final RandomSource zufall = sl.getRandom();
        plan = was;
        phase = inPhase;
        ansage = ticks;
        uhr = 0;
        stand = Stand.ANSAGE;
        AKTIVE.add(this);
        final int karte = zufall.nextInt(was.karten());
        final boolean gespiegelt = zufall.nextBoolean();
        final int n = Bauplatz.PARZELLEN * Bauplatz.PARZELLE;
        final boolean[][] sicher = new boolean[n][n];
        for (int s = 0; s < Bauplatz.PARZELLEN; s++)
        {
            for (int r = 0; r < Bauplatz.PARZELLEN; r++)
            {
                if (was.hell(karte, s, r, gespiegelt))
                {
                    // Der Weg muss zusammenhaengen, alles andere darf verrutschen
                    final boolean schief = phase > 1 && was != Bauplan.BRUECKE;
                    parzelle(was, sicher, s * Bauplatz.PARZELLE + (schief ? zufall.nextInt(3) - 1 : 0), r * Bauplatz.PARZELLE + (schief ? zufall.nextInt(3) - 1 : 0), zufall);
                }
            }
        }
        for (int x = 0; x < n; x++)
        {
            for (int z = 0; z < n; z++)
            {
                final BlockPos entwurf = Bauplatz.FELD.offset(x, 0, z);
                final BlockPos p = platz.feld(entwurf);
                // In der dritten Phase fehlen im Weg selbst einzelne Platten
                final boolean luecke = phase > 2 && was == Bauplan.BRUECKE && zufall.nextInt(7) == 0;
                (sicher[x][z] && !luecke ? hell : rot).add(p);
                if (was == Bauplan.DECKE && !sicher[x][z])
                {
                    teil(new BlockPos(entwurf.getX(), DECKE, entwurf.getZ()), (x + z) % 7 == 0 ? Art.PURPUR : Art.ZIEGEL);
                }
            }
        }
        if (phase > 2 && was != Bauplan.BRUECKE)
        {
            reisseAuf(zufall, n);
        }
        hell.forEach(p -> BauplatteBlock.setze(sl, p, Zustand.HELL));
        rot.forEach(p -> BauplatteBlock.setze(sl, p, Zustand.ROT));
    }

    /** Was auf einer hellen Parzelle entsteht. x und z zaehlen in Platten des Feldes. */
    private void parzelle(final Bauplan was, final boolean[][] sicher, final int x0, final int z0, final RandomSource zufall)
    {
        final int g = Bauplatz.PARZELLE;
        final int n = sicher.length;
        final int hoch = was == Bauplan.TUERME ? TURM_HOCH - (phase > 1 ? zufall.nextInt(2) : 0) : MAUER_HOCH;
        for (int dx = 0; dx < g; dx++)
        {
            for (int dz = 0; dz < g; dz++)
            {
                final int x = x0 + dx;
                final int z = z0 + dz;
                if (x < 0 || z < 0 || x >= n || z >= n)
                {
                    continue;
                }
                final BlockPos boden = Bauplatz.FELD.offset(x, 1, z);
                final boolean rand = dx == 0 || dx == g - 1;
                if (was == Bauplan.MAUERN)
                {
                    // Die Mauer steht hinten, davor ist Platz im Schatten
                    if (dz == g - 1)
                    {
                        // Schief heisst: oben fehlt etwas. Unten bleibt sie dicht, sonst waere sie keine Deckung
                        final int h = hoch - (phase > 1 && zufall.nextInt(3) == 0 ? 1 : 0);
                        for (int y = 0; y < h; y++)
                        {
                            teil(boden.above(y), rand ? Art.PFEILER : y == hoch - 1 ? Art.PURPUR : Art.ZIEGEL);
                        }
                    }
                    if (dz == g - 1 || dz == 0)
                    {
                        // Wer auf die Mauer gehoben wird, steht im Freien
                        continue;
                    }
                }
                else if (was == Bauplan.TUERME)
                {
                    final boolean ecke = rand && (dz == 0 || dz == g - 1);
                    for (int y = 0; y < hoch; y++)
                    {
                        teil(boden.above(y), ecke ? Art.PFEILER : y == hoch - 1 ? Art.PURPUR : Art.ZIEGEL);
                    }
                }
                sicher[x][z] = true;
            }
        }
    }

    private void teil(final BlockPos entwurf, final Art art)
    {
        schichten.computeIfAbsent(entwurf.getY(), k -> new HashMap<>()).put(platz.feld(entwurf), art);
    }

    /** Nach dem Schlag brechen noch einige rote Stellen weg. */
    private void reisseAuf(final RandomSource zufall, final int n)
    {
        for (int i = 0; i < 6; i++)
        {
            final int x0 = zufall.nextInt(n - 4);
            final int z0 = zufall.nextInt(n - 4);
            final List<BlockPos> stelle = new ArrayList<>();
            for (int x = x0; x < x0 + 4; x++)
            {
                for (int z = z0; z < z0 + 4; z++)
                {
                    stelle.add(platz.feld(Bauplatz.FELD.offset(x, 0, z)));
                }
            }
            if (rot.containsAll(stelle))
            {
                loecher.addAll(stelle);
            }
        }
    }

    // ---------------------------------------------------------------- Bauen

    /** Ein Tick. @return ob genau jetzt der Schlag faellt */
    public boolean tick(final ServerLevel sl)
    {
        if (stand == Stand.LEER)
        {
            return false;
        }
        uhr++;
        switch (stand)
        {
            case ANSAGE ->
            {
                wachsen(sl);
                if (uhr >= ansage)
                {
                    stand = Stand.STEHT;
                    uhr = 0;
                    geschieht(sl);
                    return true;
                }
            }
            case STEHT ->
            {
                if (uhr == 20)
                {
                    hell.forEach(p -> BauplatteBlock.setze(sl, p, Zustand.FEST));
                }
                if (uhr >= STEHEN)
                {
                    stand = Stand.ABBAU;
                    uhr = 0;
                }
            }
            case ABBAU ->
            {
                if (!schichten.isEmpty())
                {
                    if (uhr % 3 == 0)
                    {
                        schichten.pollLastEntry().getValue().keySet().forEach(p -> BauwerkBlock.weg(sl, p));
                    }
                }
                else if (schliesse(sl))
                {
                    stand = Stand.LEER;
                    hell.clear();
                    rot.clear();
                    loecher.clear();
                }
            }
            default ->
            {
            }
        }
        return false;
    }

    private void wachsen(final ServerLevel sl)
    {
        final int noch = ansage - uhr;
        if (plan == Bauplan.DECKE)
        {
            if (noch == DECKE_VORHER)
            {
                setzeSchicht(sl, DECKE, true);
            }
            return;
        }
        // Jede zweite Zeiteinheit eine Schicht, die letzte kurz vor dem Schlag
        final int hoch = schichten.size();
        final int fertig = hoch - noch / 2 + 1;
        if (noch % 2 == 0 && fertig > 0 && fertig <= hoch)
        {
            setzeSchicht(sl, Bauplatz.BODEN + fertig - 1, true);
        }
    }

    private void setzeSchicht(final ServerLevel sl, final int y, final boolean heben)
    {
        final Map<BlockPos, Art> schicht = schichten.get(y);
        if (schicht == null)
        {
            return;
        }
        if (heben)
        {
            hebe(sl, schicht.keySet());
        }
        schicht.forEach((p, art) -> BauwerkBlock.setze(sl, p, FremdeItems.BAUWERK.get().defaultBlockState().setValue(BauwerkBlock.ART, art), STEHEN));
    }

    /** Wer im Weg steht, kommt obenauf. */
    private void hebe(final ServerLevel sl, final Set<BlockPos> wo)
    {
        for (final LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, platz.raum(), e -> e != erbauer && !e.isSpectator()))
        {
            final AABB b = e.getBoundingBox().deflate(0.01);
            final int oben = BlockPos.betweenClosedStream(b).filter(wo::contains).mapToInt(p -> p.getY() + 1).max().orElse(Integer.MIN_VALUE);
            if (oben > e.getY() && oben - e.getY() < 2.5)
            {
                e.teleportRelative(0, oben - e.getY(), 0);
                e.resetFallDistance();
            }
        }
    }

    private void geschieht(final ServerLevel sl)
    {
        switch (plan)
        {
            case BRUECKE -> rot.forEach(p -> BauplatteBlock.setze(sl, p, Zustand.OFFEN));
            case DECKE ->
            {
                final Map<BlockPos, Art> decke = schichten.remove(DECKE);
                if (decke != null)
                {
                    decke.keySet().forEach(p -> {
                        final BlockState z = sl.getBlockState(p);
                        BauwerkBlock.weg(sl, p);
                        if (z.getBlock() instanceof BauwerkBlock && Math.floorMod(p.getX() * 2 + p.getZ(), 5) == 0)
                        {
                            // Nur jeder fuenfte Block faellt sichtbar, und keiner bleibt liegen
                            FallingBlockEntity.fall(sl, p, z).disableDrop();
                        }
                    });
                    sl.getEntitiesOfClass(LivingEntity.class, platz.raum()).forEach(LivingEntity::resetFallDistance);
                }
            }
            default ->
            {
            }
        }
        if (plan != Bauplan.BRUECKE)
        {
            rot.forEach(p -> BauplatteBlock.setze(sl, p, loecher.contains(p) ? Zustand.OFFEN : Zustand.FEST));
        }
    }

    private boolean schliesse(final ServerLevel sl)
    {
        boolean zu = true;
        for (final BlockPos p : plan == Bauplan.BRUECKE ? rot : loecher)
        {
            zu &= BauplatteBlock.setze(sl, p, Zustand.FEST);
        }
        return zu || uhr > 200;
    }

    /** Steht dieser Spieler unter der Decke, die gerade faellt? */
    public boolean unterDerDecke(final Entity e)
    {
        final double y = platz.hoehe(e.getY());
        return plan == Bauplan.DECKE && y > Bauplatz.BODEN - 1 && y < DECKE - 0.5 && rot.contains(BlockPos.containing(e.getX(), platz.feld(Bauplatz.FELD).getY(), e.getZ()));
    }

    /** Sofort alles weg, der Boden ist wieder ganz. */
    public void raeume(final ServerLevel sl)
    {
        schichten.values().forEach(s -> s.keySet().forEach(p -> BauwerkBlock.weg(sl, p)));
        schichten.clear();
        hell.forEach(p -> BauplatteBlock.setze(sl, p, Zustand.FEST));
        rot.forEach(p -> BauplatteBlock.setze(sl, p, Zustand.FEST));
        hell.clear();
        rot.clear();
        loecher.clear();
        stand = Stand.LEER;
    }

    /** Anteil der Ansage, der schon um ist. */
    public float fortschritt()
    {
        return stand == Stand.ANSAGE ? Mth.clamp(uhr / (float) ansage, 0, 1) : 1;
    }
}
