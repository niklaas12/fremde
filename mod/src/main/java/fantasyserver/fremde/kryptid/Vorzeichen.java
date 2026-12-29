package fantasyserver.fremde.kryptid;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.Brockengespenst;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Rotauge;
import fantasyserver.fremde.entity.WilderJaeger;
import fantasyserver.fremde.fuerst.Fuersten;
import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.spawn.Ruhe;
import fantasyserver.fremde.spawn.Spawner;
import fantasyserver.fremde.unruhe.Stufe;
import fantasyserver.fremde.unruhe.Unruhe;
import fantasyserver.fremde.welt.FremdeDaten;
import fantasyserver.fremde.welt.Jahreszeit;
import fantasyserver.fremde.welt.Ringe;
import fantasyserver.fremde.wesen.Front;
import fantasyserver.fremde.wesen.FrontStand;
import fantasyserver.fremde.wesen.Vorkommen;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.wesen.WesenRegister;
import fantasyserver.fremde.zivil.Zivilisation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Ereignisse der Kryptiden (docs/fremde/10-kryptiden.md, Abschnitte 3.5 und 3.6): bringt die Wesen mit dem Ort "ereignis". Laeuft alle
 * {@link #TAKT} Ticks in der Oberwelt, nie an bewohnten Orten. Front, Biom und Jahreszeit gelten wie ueberall, der Anteil am Ort
 * mindert die Chance. Alle Zahlen sind Startwerte.
 * <ul>
 *     <li>Rotauge: nachts, wenn in den naechsten {@link #VORAUS} Spieltagen eine feindliche Art neu in den Ring einrueckt oder ein
 *     Fremdfuerst droht. Sitzt auf dem hoechsten Punkt der Umgebung.</li>
 *     <li>Brockengespenst: auf Gipfeln ab Hoehe {@link #GIPFEL} bei Regen, Schnee oder Fruehnebel.</li>
 *     <li>Wilde Jagd: nachts im Wald, {@link #JAGD_ANSAGE} Ticks vorher ertoent der Ruf. Der Ritt fuehrt durch die Stelle, an der der
 *     Spieler beim Ruf stand: Wer beiseitegeht, dem geschieht nichts.</li>
 * </ul>
 * Rotauge und Brockengespenst kommen hoechstens einmal je Spieler und Spieltag.
 */
public final class Vorzeichen
{
    public static final String ORT = "ereignis";
    public static final int TAKT = 200;
    public static final int VORAUS = 2;
    public static final double ROTAUGE_CHANCE = 0.05;
    public static final double ROTAUGE_FREI = 128.0;
    public static final double BROCKEN_CHANCE = 0.05;
    public static final int GIPFEL = 120;
    /** Eine Nacht hat rund 55 Takte: 0,0019 je Takt sind etwa 10 % je Nacht. */
    public static final double JAGD_CHANCE = 0.0019;
    public static final int JAGD_ANSAGE = 100;
    private static final double RUF_ABSTAND = 12.0;

    private record Jagd(ServerLevel level, Vec3 mitte, Vec3 richtung, long tick)
    {
    }

    private static final List<Jagd> JAGDEN = new ArrayList<>();
    private static final Map<UUID, Long> ROTAUGE_TAG = new HashMap<>();
    private static final Map<UUID, Long> BROCKEN_TAG = new HashMap<>();

    private Vorzeichen()
    {
    }

    public static void onServerTick(final MinecraftServer server)
    {
        final long tick = server.getTickCount();
        if (!JAGDEN.isEmpty())
        {
            final List<Jagd> faellig = JAGDEN.stream().filter(j -> tick >= j.tick()).toList();
            JAGDEN.removeAll(faellig);
            faellig.forEach(j -> reite(j.level(), j.mitte(), j.richtung()));
        }
        if (tick % TAKT != 0)
        {
            return;
        }
        final ServerLevel level = server.overworld();
        if (!level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING))
        {
            return;
        }
        for (final ServerPlayer p : List.copyOf(level.players()))
        {
            if (!p.isSpectator() && !Ruhe.bewohnt(Zivilisation.grad(level, p.blockPosition())))
            {
                pruefe(level, p);
            }
        }
    }

    private static void pruefe(final ServerLevel level, final ServerPlayer p)
    {
        final RandomSource zufall = level.getRandom();
        final long tag = FremdeDaten.get(level.getServer()).spieltag();
        final BlockPos pos = p.blockPosition();
        if (!level.isDay())
        {
            if (!Long.valueOf(tag).equals(ROTAUGE_TAG.get(p.getUUID())) && zufall.nextDouble() < ROTAUGE_CHANCE * anteil(level, "rotauge", pos)
                    && omen(level, pos) && rotauge(level, pos, zufall) != null)
            {
                ROTAUGE_TAG.put(p.getUUID(), tag);
            }
            if (level.getDifficulty() != Difficulty.PEACEFUL && JAGDEN.isEmpty() && level.canSeeSky(pos.above(24))
                    && zufall.nextDouble() < JAGD_CHANCE * anteil(level, "wilder_jaeger", pos))
            {
                rufeJagd(level, p);
            }
        }
        if (pos.getY() >= GIPFEL && !Long.valueOf(tag).equals(BROCKEN_TAG.get(p.getUUID())) && nebel(level, pos)
                && zufall.nextDouble() < BROCKEN_CHANCE * anteil(level, "brockengespenst", pos) && brockengespenst(level, pos, zufall) != null)
        {
            BROCKEN_TAG.put(p.getUUID(), tag);
        }
    }

    /** 0 bis 1: wie stark die Art an diesem Ort vorkommt (Front, Biom, Jahreszeit, Zivilisation). */
    public static double anteil(final ServerLevel level, final String art, final BlockPos pos)
    {
        final WesenDefinition def = WesenRegister.get(Fremde.id(art));
        if (def == null)
        {
            return 0;
        }
        final Vorkommen.Ergebnis e = Vorkommen.berechne(def, Front.grundfront(level.getServer(), def), Front.einwanderung(level.getServer(), def),
                Jahreszeit.aktuell(level), level.getBiome(pos), Ringe.ring(Ringe.ringWert(level, pos)), Zivilisation.frontBremse(Zivilisation.grad(level, pos)));
        return e.grund() == Vorkommen.Grund.JA ? e.anteil() : 0;
    }

    // ---------------------------------------------------------------- Rotauge

    /** Steht hier in den naechsten {@link #VORAUS} Spieltagen ein Vorstoss bevor, oder droht ein Fremdfuerst? */
    public static boolean omen(final ServerLevel level, final BlockPos pos)
    {
        final int ring = Ringe.ring(Ringe.ringWert(level, pos));
        final FremdeDaten daten = FremdeDaten.get(level.getServer());
        final String saison = Jahreszeit.aktuell(level);
        for (final WesenDefinition def : WesenRegister.alle())
        {
            if (Ruhe.feindlich(def) && !def.ausserhalb() && !Fuersten.istFuerst(def) && Vorkommen.aktiv(def, saison)
                    && vorstoss(def, daten.frontStand(def.id()), daten.spieltag(), ring))
            {
                return true;
            }
        }
        return fuerstDroht(level, pos, ring, saison);
    }

    /** Rueckt die Art binnen {@link #VORAUS} Tagen neu in diesen Ring ein? */
    public static boolean vorstoss(final WesenDefinition def, final FrontStand stand, final long tag, final int ring)
    {
        final int dann = Front.grundfront(def, stand, tag + VORAUS);
        return dann == ring && dann < Front.grundfront(def, stand, tag);
    }

    private static boolean fuerstDroht(final ServerLevel level, final BlockPos pos, final int ring, final String saison)
    {
        if (ring != Fuersten.RING || Unruhe.stufe(level.getServer(), pos).ordinal() < Stufe.AUFGEWUEHLT.ordinal())
        {
            return false;
        }
        final FremdeDaten daten = FremdeDaten.get(level.getServer());
        final Holder<Biome> biom = level.getBiome(pos);
        return daten.fuerstAbklingBis(Unruhe.region(pos)) <= daten.spieltag() + VORAUS && !Fuersten.kandidaten(saison, biom).isEmpty()
                && !Fuersten.lebtHier(level, pos);
    }

    /** Setzt ein Rotauge auf den hoechsten Punkt 24 bis 48 Bloecke entfernt. Nur eines im Umkreis von {@link #ROTAUGE_FREI} Bloecken. */
    public static Entity rotauge(final ServerLevel level, final BlockPos um, final RandomSource zufall)
    {
        if (!level.getEntitiesOfClass(Rotauge.class, new AABB(um).inflate(ROTAUGE_FREI), Entity::isAlive).isEmpty())
        {
            return null;
        }
        BlockPos best = null;
        for (int i = 0; i < 16; i++)
        {
            final BlockPos p = stelle(level, um, 24, 48, Heightmap.Types.MOTION_BLOCKING, zufall);
            if (p != null && level.getFluidState(p.below()).isEmpty() && (best == null || p.getY() > best.getY()))
            {
                best = p;
            }
        }
        return best == null ? null : Spawner.spawne(level, FremdeEntities.ROTAUGE.get(), best, MobSpawnType.EVENT);
    }

    /** Zufaellige Stelle im Ring um {@code um}, an der Oberflaeche, in einem tickenden Chunk, nicht bewohnt. Sonst null. */
    private static BlockPos stelle(final ServerLevel level, final BlockPos um, final int von, final int bis, final Heightmap.Types karte, final RandomSource zufall)
    {
        final double winkel = zufall.nextDouble() * Math.PI * 2;
        final double abstand = von + zufall.nextDouble() * (bis - von);
        final BlockPos p = um.offset((int) Math.round(Math.cos(winkel) * abstand), 0, (int) Math.round(Math.sin(winkel) * abstand));
        if (!level.isPositionEntityTicking(p))
        {
            return null;
        }
        final BlockPos oben = level.getHeightmapPos(karte, p);
        return Ruhe.bewohnt(Zivilisation.grad(level, oben)) ? null : oben;
    }

    // ---------------------------------------------------------------- Brockengespenst

    /** Regen oder Schnee, oder Fruehnebel (Tageszeit 22500 bis 1000). */
    public static boolean nebel(final ServerLevel level, final BlockPos pos)
    {
        final long zeit = level.getDayTime() % 24_000;
        return zeit >= 22_500 || zeit <= 1000 || level.isRaining() && level.getBiome(pos).value().getPrecipitationAt(pos) != Biome.Precipitation.NONE;
    }

    public static Entity brockengespenst(final ServerLevel level, final BlockPos um, final RandomSource zufall)
    {
        if (!level.getEntitiesOfClass(Brockengespenst.class, new AABB(um).inflate(ROTAUGE_FREI), Entity::isAlive).isEmpty())
        {
            return null;
        }
        for (int i = 0; i < 12; i++)
        {
            final BlockPos p = stelle(level, um, 40, 64, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, zufall);
            if (p != null && p.getY() >= GIPFEL && level.getFluidState(p.below()).isEmpty() && level.noCollision(FremdeEntities.BROCKENGESPENST.get().getSpawnAABB(p.getX() + 0.5, p.getY(), p.getZ() + 0.5).move(0, 0.5, 0).deflate(0.6, 0.5, 0.6)))
            {
                return Spawner.spawne(level, FremdeEntities.BROCKENGESPENST.get(), p, MobSpawnType.EVENT);
            }
        }
        return null;
    }

    // ---------------------------------------------------------------- Wilde Jagd

    /** Kuendigt die Jagd an: Der Ruf kommt aus der Richtung, aus der sie reiten wird. */
    public static void rufeJagd(final ServerLevel level, final ServerPlayer p)
    {
        final Vec3 richtung = Vec3.directionFromRotation(0, level.getRandom().nextFloat() * 360f);
        JAGDEN.add(new Jagd(level, p.position(), richtung, level.getServer().getTickCount() + JAGD_ANSAGE));
        final long keim = level.getRandom().nextLong();
        for (final ServerPlayer h : level.players())
        {
            if (h.distanceToSqr(p) <= WilderJaeger.STRECKE * WilderJaeger.STRECKE / 4)
            {
                final Vec3 von = h.getEyePosition().subtract(richtung.scale(RUF_ABSTAND));
                h.connection.send(new ClientboundSoundPacket(FremdeSounds.WILDER_JAEGER_RUF, SoundSource.HOSTILE, von.x, von.y, von.z, 1.5f, 1f, keim));
            }
        }
    }

    /** Laesst die Jagd durch {@code mitte} reiten. Start 100 Bloecke davor, naeher, falls dort nichts geladen ist. Null, wenn kein Platz ist. */
    public static WilderJaeger reite(final ServerLevel level, final Vec3 mitte, final Vec3 richtung)
    {
        for (double vor = WilderJaeger.STRECKE / 2; vor >= 32; vor -= 16)
        {
            final Vec3 start = mitte.subtract(richtung.scale(vor));
            final BlockPos block = BlockPos.containing(start);
            if (!level.isPositionEntityTicking(block) || Ruhe.bewohnt(Zivilisation.grad(level, block)))
            {
                continue;
            }
            final BlockPos p = new BlockPos(block.getX(), WilderJaeger.boden(level, start.x, start.z), block.getZ());
            if (!(Spawner.spawne(level, FremdeEntities.WILDER_JAEGER.get(), p, MobSpawnType.EVENT) instanceof WilderJaeger j))
            {
                // Verbaut: naeher heran versuchen
                continue;
            }
            j.setPos(start.x, p.getY(), start.z);
            j.reite(richtung, vor + WilderJaeger.STRECKE / 2);
            return j;
        }
        return null;
    }

    public static void zuruecksetzen()
    {
        JAGDEN.clear();
        ROTAUGE_TAG.clear();
        BROCKEN_TAG.clear();
    }
}
