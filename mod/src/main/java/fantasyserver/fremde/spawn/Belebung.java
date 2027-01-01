package fantasyserver.fremde.spawn;

import fantasyserver.fremde.Config;
import fantasyserver.fremde.entity.FremdWesen;
import fantasyserver.fremde.unruhe.Stufe;
import fantasyserver.fremde.unruhe.Unruhe;
import fantasyserver.fremde.welt.Jahreszeit;
import fantasyserver.fremde.welt.Ringe;
import fantasyserver.fremde.welt.Welt;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.wesen.WesenRegister;
import fantasyserver.fremde.zivil.Zivilisation;
import it.unimi.dsi.fastutil.longs.Long2LongMap;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.entity.living.MobDespawnEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;

/**
 * Wer in eine neue Gegend kommt, findet sie schon bewohnt vor (docs/fremde/18-nether-eigene.md, Abschnitt 2). Der {@link Spawner} setzt Wesen nur dicht
 * um den Spieler aus, hier kommen sie mit dem Laden der Chunks dazu, lange bevor man sie sieht.
 * <ul>
 *     <li>Jeder geladene Chunk wuerfelt einmal, hoechstens einmal je Spieltag. Es gelten dieselben Regeln wie im Spawner: Ring, Unruhe, Biom, Licht.</li>
 *     <li>Bewohnte Orte bleiben aussen vor, Kryptiden und Himmelsjaeger auch.</li>
 *     <li>Angestrebt ist {@link #ANTEIL} der Obergrenze, gezaehlt auf {@link #UMKREIS} Bloecke. Den Rest fuellt der Spawner.</li>
 *     <li>Wer so entsteht, ist hier ansaessig: Er verschwindet nicht nach einer halben Minute wie andere, sondern bleibt, solange die Gegend geladen ist.</li>
 * </ul>
 */
public final class Belebung
{
    /** Naeher am Spieler entsteht nichts: Dafuer ist der Spawner da. */
    public static final int NAH = 40;
    /** Weiter weg wartet ein Chunk noch. */
    public static final int FERN = 144;
    /** So viel der Obergrenze lebt schon da. Startwert. */
    public static final double ANTEIL = 0.6;
    public static final int UMKREIS = 64;
    /** Ein Chunk wird hoechstens einmal je Spieltag belebt. */
    public static final long RUHE = 24000;
    /** Ansaessige verschwinden erst jenseits davon. */
    public static final int BLEIBT = 176;
    /** Bis zu dieser Entfernung lebt ein Ansaessiger seinen Alltag weiter, auch wenn niemand dicht dabei ist. */
    public static final int REGT_SICH = 72;
    public static final String ANSAESSIG = "fremde_ansaessig";
    private static final int TAKT = 10;
    /** Hoechstens so viele Chunks je Takt und Welt. */
    private static final int JE_TAKT = 6;
    private static final int VERSUCHE = 3;

    private record Neu(Welt welt, long chunk)
    {
    }

    private static final ConcurrentLinkedQueue<Neu> NEU = new ConcurrentLinkedQueue<>();
    private static final Map<Welt, Long2LongOpenHashMap> WARTET = new EnumMap<>(Welt.class);
    private static final Map<Welt, Long2LongOpenHashMap> GEWUERFELT = new EnumMap<>(Welt.class);
    private static int ticks;

    private Belebung()
    {
    }

    /** Nur vormerken: Waehrend des Ladens darf niemand auf den Chunk zugreifen. */
    public static void onLaden(final ChunkEvent.Load event)
    {
        if (event.getLevel() instanceof ServerLevel level && Config.SPAWNER_BELEBUNG.get() > 0)
        {
            final Welt welt = Welt.von(level);
            if (welt != null)
            {
                NEU.add(new Neu(welt, event.getChunk().getPos().toLong()));
            }
        }
    }

    public static void zuruecksetzen()
    {
        NEU.clear();
        WARTET.clear();
        GEWUERFELT.clear();
    }

    /** Frisch geladene Chunks, die noch auf ihren Augenblick warten (fuer Tests). */
    public static int wartend(final Welt welt)
    {
        return WARTET.containsKey(welt) ? WARTET.get(welt).size() : 0;
    }

    public static void onServerTick(final MinecraftServer server)
    {
        if (++ticks % TAKT != 0)
        {
            return;
        }
        final RandomSource zufall = server.overworld().getRandom();
        for (Neu n = NEU.poll(); n != null; n = NEU.poll())
        {
            final ServerLevel level = n.welt().level(server);
            if (level != null)
            {
                merke(level, n.welt(), new ChunkPos(n.chunk()), zufall);
            }
        }
        for (final Map.Entry<Welt, Long2LongOpenHashMap> e : WARTET.entrySet())
        {
            final ServerLevel level = e.getKey().level(server);
            if (level != null && !e.getValue().isEmpty())
            {
                takt(level, e.getKey(), e.getValue(), zufall);
            }
        }
        if (ticks % 6000 == 0)
        {
            final long jetzt = server.overworld().getGameTime();
            GEWUERFELT.values().forEach(m -> m.long2LongEntrySet().removeIf(e -> jetzt - e.getLongValue() > RUHE));
        }
    }

    /** Wie wahrscheinlich ein frisch geladener Chunk belebt wird. */
    public static double chance(final Stufe stufe, final int ring)
    {
        return Config.SPAWNER_BELEBUNG.get() * Spawner.chance(stufe, ring, false);
    }

    private static void merke(final ServerLevel level, final Welt welt, final ChunkPos chunk, final RandomSource zufall)
    {
        final long jetzt = level.getServer().overworld().getGameTime();
        final Long2LongOpenHashMap gewuerfelt = GEWUERFELT.computeIfAbsent(welt, w -> new Long2LongOpenHashMap());
        if (gewuerfelt.containsKey(chunk.toLong()) && jetzt - gewuerfelt.get(chunk.toLong()) < RUHE)
        {
            return;
        }
        gewuerfelt.put(chunk.toLong(), jetzt);
        final BlockPos mitte = chunk.getMiddleBlockPosition(64);
        if (zufall.nextDouble() < chance(Unruhe.stufe(level, mitte), Ringe.ring(Ringe.ringWert(level, mitte))))
        {
            WARTET.computeIfAbsent(welt, w -> new Long2LongOpenHashMap()).put(chunk.toLong(), jetzt);
        }
    }

    private static void takt(final ServerLevel level, final Welt welt, final Long2LongOpenHashMap wartet, final RandomSource zufall)
    {
        if (WesenRegister.alle().isEmpty() || level.players().isEmpty() || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING))
        {
            return;
        }
        int gesamt = -1;
        int n = 0;
        for (final var it = wartet.long2LongEntrySet().iterator(); it.hasNext() && n < JE_TAKT;)
        {
            final Long2LongMap.Entry e = it.next();
            final ChunkPos chunk = new ChunkPos(e.getLongKey());
            if (!level.hasChunk(chunk.x, chunk.z))
            {
                // Wieder entladen, bevor jemand nah genug war: Beim naechsten Mal darf er neu wuerfeln
                GEWUERFELT.get(welt).remove(e.getLongKey());
                it.remove();
                continue;
            }
            final BlockPos mitte = chunk.getMiddleBlockPosition(64);
            final ServerPlayer naechster = naechster(level, mitte);
            final double weit = naechster == null ? Double.MAX_VALUE : weit(naechster, mitte);
            if (weit > FERN || !level.isPositionEntityTicking(mitte) || !level.areEntitiesLoaded(e.getLongKey()))
            {
                continue;
            }
            it.remove();
            if (weit < NAH)
            {
                continue;
            }
            n++;
            gesamt = gesamt < 0 ? Spawner.anzahl(level) : gesamt;
            if (gesamt < Spawner.obergrenzeGesamt(welt))
            {
                gesamt += belebe(level, welt, chunk, naechster.getBlockY(), zufall);
            }
        }
    }

    private static double weit(final ServerPlayer p, final BlockPos pos)
    {
        return Mth.length(p.getX() - pos.getX(), p.getZ() - pos.getZ());
    }

    private static ServerPlayer naechster(final ServerLevel level, final BlockPos pos)
    {
        ServerPlayer wer = null;
        for (final ServerPlayer p : level.players())
        {
            if (!p.isSpectator() && (wer == null || weit(p, pos) < weit(wer, pos)))
            {
                wer = p;
            }
        }
        return wer;
    }

    /** So viele Wesen sollen im {@link #UMKREIS} schon da sein. */
    public static int ziel(final int obergrenze)
    {
        // Der Umkreis ist halb so weit wie der, fuer den die Obergrenze gilt, also ein Viertel der Flaeche
        return Math.max(1, (int) Math.round(obergrenze * ANTEIL / 4));
    }

    /**
     * Belebt einen Chunk.
     *
     * @param hoehe Hoehe des naechsten Spielers, zaehlt im Nether und ueber der Leere des Ends
     * @return Anzahl der Wesen
     */
    public static int belebe(final ServerLevel level, final Welt welt, final ChunkPos chunk, final int hoehe, final RandomSource zufall)
    {
        final BlockPos mitte = chunk.getMiddleBlockPosition(hoehe);
        final double zivil = Zivilisation.grad(level, mitte);
        if (Ruhe.bewohnt(zivil))
        {
            return 0;
        }
        final int ring = Ringe.ring(Ringe.ringWert(level, mitte));
        final AABB um = new AABB(mitte).inflate(UMKREIS, level.getHeight(), UMKREIS);
        final var schonDa = level.getEntitiesOfClass(Mob.class, um, m -> m instanceof FremdWesen w && w.wild() && m.isAlive() && !Spawner.eigenerSpawner(m));
        final int frei = frei(ziel(Spawner.obergrenze(welt, ring, false)), schonDa.size());
        if (frei <= 0)
        {
            return 0;
        }
        final Stufe stufe = Unruhe.stufe(level, mitte);
        final double wurf = zufall.nextDouble();
        for (int v = 0; v < VERSUCHE; v++)
        {
            final Optional<Spawner.Ort> ort = Spawner.ort(level, chunk.getMinBlockX() + zufall.nextInt(16), chunk.getMinBlockZ() + zufall.nextInt(16), hoehe, zufall);
            if (ort.isEmpty())
            {
                continue;
            }
            final BlockPos p = ort.get().pos();
            final var biom = level.getBiome(p);
            final Spawner.Umstaende u = new Spawner.Umstaende(ring, stufe, zivil, Jahreszeit.aktuell(level), biom, ort.get().lage(), level.getMaxLocalRawBrightness(p),
                    level.isDay(), level.isRaining() && biom.value().getPrecipitationAt(p) != Biome.Precipitation.NONE);
            final WesenDefinition def = Spawner.auswahl(level, p, u, zivil, wurf);
            if (def == null)
            {
                continue;
            }
            if (fantasyserver.fremde.kryptid.Kryptiden.kryptid(def) || def.daten().orte().contains("himmel"))
            {
                return 0;
            }
            int platz = frei;
            if (Ruhe.feindlich(def))
            {
                final int feinde = (int) schonDa.stream().filter(Spawner::feindlich).count();
                platz = Math.min(platz, frei(ziel(Spawner.obergrenzeFeindlich(welt, ring, false)), feinde));
                if (platz <= 0 || zufall.nextDouble() >= Ruhe.feindAnteil(zivil))
                {
                    return 0;
                }
            }
            return Spawner.spawneGruppe(level, def, ort.get(), Math.min(platz, Spawner.gruppe(def, stufe, zufall)), zufall, ring, stufe, zivil,
                    m -> m.getPersistentData().putBoolean(ANSAESSIG, true));
        }
        return 0;
    }

    /** Ist noch niemand da, darf eine Herde das Ziel ueberschreiten: Sie kommt ganz oder gar nicht. */
    private static int frei(final int ziel, final int da)
    {
        return da == 0 ? ziel * 2 : ziel - da;
    }

    /** Ansaessige bleiben, solange jemand in der weiteren Umgebung ist. */
    public static void onVerschwinden(final MobDespawnEvent event)
    {
        final Mob m = event.getEntity();
        // Wen jemand an der Leine nach Hause gebracht hat, der bleibt da
        if (m instanceof FremdWesen && m.getPersistentData().getBoolean(fantasyserver.fremde.entity.Lebensweise.UMGEZOGEN) && !(m instanceof net.minecraft.world.entity.monster.Enemy))
        {
            event.setResult(MobDespawnEvent.Result.DENY);
            return;
        }
        if (!(m instanceof FremdWesen) || !m.getPersistentData().getBoolean(ANSAESSIG) || m.level().getDifficulty() == Difficulty.PEACEFUL)
        {
            return;
        }
        // Waagerecht gemessen: Wer hoch darueber fliegt, soll unten niemanden verschwinden sehen
        final ServerPlayer p = m.level() instanceof ServerLevel level ? naechster(level, m.blockPosition()) : null;
        final double weit = p == null ? Double.MAX_VALUE : weit(p, m.blockPosition());
        if (weit <= BLEIBT)
        {
            event.setResult(MobDespawnEvent.Result.DENY);
            if (weit < REGT_SICH)
            {
                m.setNoActionTime(0);
            }
        }
    }
}
