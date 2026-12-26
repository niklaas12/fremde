package fantasyserver.fremde.spawn;

import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Wolkenbewohner;
import fantasyserver.fremde.entity.Wolkenwal;
import fantasyserver.fremde.unruhe.Stufe;
import fantasyserver.fremde.welt.Jahreszeit;
import fantasyserver.fremde.welt.Ringe;
import fantasyserver.fremde.wesen.Front;
import fantasyserver.fremde.wesen.Vorkommen;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.wesen.WesenRegister;
import fantasyserver.fremde.zivil.Zivilisation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;

/**
 * Spawner fuer Wesen ueber der Wolkendecke ({@code "orte": ["wolken"]}, docs/fremde/02-wesen.md, Abschnitt "Ueber den Wolken").
 * <p>
 * Er arbeitet nur fuer Spieler, die hoch genug stehen oder fliegen ({@link #SPIELER_HOEHE}): Vom Boden aus verdecken die Wolken
 * die Sicht. Welche Art kommt, entscheiden wie ueberall Front, Biom, Jahreszeit und Zivilisation.
 */
public final class Wolkenmeer
{
    public static final String ORT_WOLKEN = "wolken";
    public static final int SPIELER_HOEHE = 120;
    public static final int VERSUCH_TICKS = 100;
    public static final double CHANCE = 0.2;
    public static final int CAP_GROSS = 1;
    public static final int CAP_HERDE = 6;
    private static int ticks;

    private Wolkenmeer()
    {
    }

    public static boolean wolkenwesen(final WesenDefinition def)
    {
        return def.daten().orte().contains(ORT_WOLKEN);
    }

    /** Obergrenze je Art im Umkreis von {@link Spawner#CAP_RADIUS} Bloecken um einen Spieler. */
    public static int cap(final WesenDefinition def)
    {
        return "gross".equals(def.daten().typ()) ? CAP_GROSS : CAP_HERDE;
    }

    public static void zuruecksetzen()
    {
        ticks = 0;
    }

    public static void onServerTick(final MinecraftServer server)
    {
        if (++ticks < VERSUCH_TICKS)
        {
            return;
        }
        ticks = 0;
        final ServerLevel level = server.overworld();
        if (!level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING))
        {
            return;
        }
        final RandomSource zufall = level.getRandom();
        for (final ServerPlayer p : level.players())
        {
            if (p.isSpectator() || p.getY() < SPIELER_HOEHE || zufall.nextDouble() >= CHANCE)
            {
                continue;
            }
            final WesenDefinition def = auswahl(level, p, Ringe.ring(Ringe.ringWert(level, p.blockPosition())), level.isDay(), zufall);
            if (def != null)
            {
                rufe(level, p, def, zufall);
            }
        }
    }

    public static int anzahlNahe(final ServerLevel level, final BlockPos pos, final EntityType<?> typ)
    {
        return level.getEntitiesOfClass(Mob.class, new AABB(pos).inflate(Spawner.CAP_RADIUS),
                e -> e instanceof Wolkenbewohner && e.getType() == typ && e.isAlive()).size();
    }

    /**
     * Art fuer einen Versuch, gewichtet nach Vorkommen mal Spawngewicht. Ist das Vorkommen gering (Rand des Gebiets), kommt
     * entsprechend oft nichts.
     */
    public static WesenDefinition auswahl(final ServerLevel level, final Player spieler, final int ring, final boolean tag, final RandomSource zufall)
    {
        final List<WesenDefinition> kandidaten = new ArrayList<>();
        final List<Double> gewichte = new ArrayList<>();
        final String saison = Jahreszeit.aktuell(level);
        final double bremse = Zivilisation.frontBremse(Zivilisation.grad(level, spieler.blockPosition()));
        double groesster = 0;
        for (final WesenDefinition def : WesenRegister.alle())
        {
            if (!wolkenwesen(def) || !Spawner.zeitPasst(def, tag) || !BuiltInRegistries.ENTITY_TYPE.containsKey(def.entity())
                    || anzahlNahe(level, spieler.blockPosition(), BuiltInRegistries.ENTITY_TYPE.get(def.entity())) >= cap(def))
            {
                continue;
            }
            final Vorkommen.Ergebnis e = Vorkommen.berechne(def, Front.grundfront(level.getServer(), def), Front.einwanderung(level.getServer(), def),
                    saison, level.getBiome(spieler.blockPosition()), ring, bremse);
            if (e.anteil() > 0)
            {
                kandidaten.add(def);
                gewichte.add(e.anteil() * def.daten().spawn().gewicht());
                groesster = Math.max(groesster, e.anteil());
            }
        }
        return zufall.nextDouble() < Math.min(1.0, groesster) ? Spawner.waehle(kandidaten, gewichte, zufall) : null;
    }

    /**
     * Setzt eine Gruppe 40 bis 64 Bloecke vom Spieler entfernt auf oder ueber die Wolkendecke, ueber hohen Bergen entsprechend hoeher.
     *
     * @return Anzahl gespawnter Wesen
     */
    public static int rufe(final ServerLevel level, final Player spieler, final WesenDefinition def, final RandomSource zufall)
    {
        final EntityType<?> typ = BuiltInRegistries.ENTITY_TYPE.get(def.entity());
        final int anzahl = Math.min(cap(def) - anzahlNahe(level, spieler.blockPosition(), typ), Spawner.gruppe(def, Stufe.STILL, zufall));
        final BlockPos mitte = platz(level, spieler, typ == FremdeEntities.WOLKENWAL.get() ? Wolkenwal.MIN_HOEHE : Wolkenbewohner.WOLKENDECKE, zufall);
        if (mitte == null)
        {
            return 0;
        }
        int n = 0;
        for (int i = 0; i < anzahl * 4 && n < anzahl; i++)
        {
            final BlockPos p = anzahl == 1 ? mitte : mitte.offset(zufall.nextInt(11) - 5, 0, zufall.nextInt(11) - 5);
            if (level.isLoaded(p) && Spawner.spawne(level, typ, p, MobSpawnType.EVENT) != null)
            {
                n++;
            }
        }
        return n;
    }

    /**
     * Himmelsambra: ruft einen Wolkenwal zum Spieler. Ist schon einer in Sichtweite, kommt dieser (weiter weg wuerde er den Ruf sofort
     * wieder vergessen, siehe {@link Wolkenwal}).
     *
     * @return der Wal oder null, wenn kein Platz ist
     */
    public static Wolkenwal rufeWal(final ServerLevel level, final Player spieler, final RandomSource zufall)
    {
        Wolkenwal wal = level.getEntitiesOfClass(Wolkenwal.class, new AABB(spieler.blockPosition()).inflate(Spawner.CAP_RADIUS),
                        w -> w.isAlive() && !w.isVehicle() && !w.flieht() && w.distanceToSqr(spieler) < Wolkenbewohner.SICHTWEITE_QUADRAT).stream()
                .min((a, b) -> Double.compare(a.distanceToSqr(spieler), b.distanceToSqr(spieler))).orElse(null);
        for (int i = 0; i < 6 && wal == null; i++)
        {
            final BlockPos p = platz(level, spieler, spieler.getY() + 20, zufall);
            if (p != null && Spawner.spawne(level, FremdeEntities.WOLKENWAL.get(), p, MobSpawnType.EVENT) instanceof Wolkenwal w)
            {
                wal = w;
            }
        }
        if (wal != null)
        {
            wal.komm(spieler);
        }
        return wal;
    }

    private static BlockPos platz(final ServerLevel level, final Player spieler, final double hoehe, final RandomSource zufall)
    {
        final double winkel = zufall.nextDouble() * Math.PI * 2;
        final double abstand = 40 + zufall.nextDouble() * 24;
        final BlockPos p = BlockPos.containing(spieler.getX() + Math.cos(winkel) * abstand, hoehe, spieler.getZ() + Math.sin(winkel) * abstand);
        if (!level.isLoaded(p))
        {
            return null;
        }
        final int boden = level.getHeight(Heightmap.Types.MOTION_BLOCKING, p.getX(), p.getZ());
        return p.atY(Math.min(level.getMaxBuildHeight() - 12, Math.max(Mth.floor(hoehe), boden + 10)));
    }
}
