package fantasyserver.fremde.spawn;

import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.FremdWesen;
import fantasyserver.fremde.unruhe.Unruhe;
import fantasyserver.fremde.welt.FremdeDaten;
import fantasyserver.fremde.wesen.Vorkommen;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.wesen.WesenRegister;
import fantasyserver.fremde.zivil.Zivilisation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;

/**
 * Einbruch der Wesen ausserhalb der Stufen (Aberrationen, spaeter die Jenseitigen), docs/fremde/08-aberrationen-und-jenseitige.md,
 * Abschnitt 2. Sie haben keinen Heimatring und wandern nicht. Statt der Spawn-Gewichte hat jedes eine eigene Chance je Spawn-Wurf
 * (Datapack-Feld {@code einbruch}).
 * <ul>
 *     <li>Hoechstens eines im Umkreis von {@link #UMKREIS} Bloecken um den Spieler.</li>
 *     <li>Nie an bewohnten Orten und nie naeher als {@link #ABSTAND_BEWOHNT} Bloecke daran (Ruhe fuer Bauende, ohne Ausnahme).</li>
 *     <li>Nach einem Einbruch ruht die Region einen Spieltag ({@link #RUHE_TICKS}). Im Traum eines Traumschlaefers gilt das nicht.</li>
 *     <li>Nie Elite (Pruefung in {@link WesenDefinition#pruefe()}).</li>
 * </ul>
 */
public final class Einbruch
{
    public static final double UMKREIS = 128;
    public static final int ABSTAND_BEWOHNT = 64;
    public static final long RUHE_TICKS = FremdeDaten.TICKS_PRO_TAG;

    private Einbruch()
    {
    }

    // ---------------------------------------------------------------- Regeln (testbar)

    /**
     * Chance je Spawn-Wurf fuer dieses Wesen bei diesen Umstaenden, 0 = kommt hier nicht in Frage. Prueft Ring, Unruhe-Stufe,
     * Jahreszeit, Biom und Ort, Tageszeit und Licht, nicht aber Ruhe, Umkreis und Abklingzeit (siehe {@link #erlaubt}).
     */
    public static double chance(final WesenDefinition def, final Spawner.Umstaende u)
    {
        return chance(def, u, -1);
    }

    /**
     * Wie {@link #chance(WesenDefinition, Spawner.Umstaende)}, mit der Tageszeit der Welt fuer Wesen der Daemmerung
     * ({@code tageszeit} &lt; 0: unbekannt, dann kommt keines).
     */
    public static double chance(final WesenDefinition def, final Spawner.Umstaende u, final long tageszeit)
    {
        final WesenDefinition.Einbruch e = def.daten().einbruch().orElse(null);
        if (e == null || e.abStufe().isEmpty() || u.stufe().ordinal() < e.abStufe().get().ordinal())
        {
            return 0;
        }
        final double c = e.chance(u.ring());
        if (c <= 0 || !Vorkommen.aktiv(def, u.saison()))
        {
            return 0;
        }
        final boolean biom = Vorkommen.passt(u.biom(), Vorkommen.biomListe(def, u.saison()));
        if (!Spawner.ortPasst(def, biom ? Vorkommen.Grund.JA : Vorkommen.Grund.FALSCHES_BIOM, u.lage(), u.saison()))
        {
            return 0;
        }
        final boolean zeit = "daemmerung".equals(def.daten().spawn().tageszeit())
                ? tageszeit >= 0 && fantasyserver.fremde.selten.Selten.zeitPasst("daemmerung", tageszeit) : Spawner.zeitPasst(def, u.tag());
        return zeit && Spawner.lichtPasst(def, u) ? c : 0;
    }

    /**
     * Ob an diesem Spieler und Spawnort ueberhaupt ein Einbruch stattfinden darf.
     */
    public static boolean erlaubt(final ServerLevel level, final BlockPos spieler, final BlockPos ort)
    {
        return erlaubt(level, spieler, ort, false);
    }

    /** Wie {@link #erlaubt(ServerLevel, BlockPos, BlockPos)}; im Traum ({@code traum}) ohne Abklingzeit der Region. */
    public static boolean erlaubt(final ServerLevel level, final BlockPos spieler, final BlockPos ort, final boolean traum)
    {
        if (bewohntNahe(level, spieler, 0) || bewohntNahe(level, ort, ABSTAND_BEWOHNT))
        {
            return false;
        }
        if (!traum && FremdeDaten.get(level.getServer()).einbruchRuhtBis(Unruhe.region(ort)) > FremdeDaten.get(level.getServer()).aktiveTicks())
        {
            return false;
        }
        return !imUmkreis(level, spieler, UMKREIS);
    }

    /**
     * Bewohnter Ort an {@code pos} oder im Abstand {@code r}: geprueft an der Stelle selbst und an acht Punkten im Abstand r.
     * Die Zivilisation gilt je Region, die Punkte liegen damit in allen Nachbarregionen.
     */
    public static boolean bewohntNahe(final ServerLevel level, final BlockPos pos, final int r)
    {
        for (int dx = -1; dx <= 1; dx++)
        {
            for (int dz = -1; dz <= 1; dz++)
            {
                if ((dx != 0 || dz != 0) && r == 0)
                {
                    continue;
                }
                if (Ruhe.bewohnt(Zivilisation.grad(level, pos.offset(dx * r, 0, dz * r))))
                {
                    return true;
                }
            }
        }
        return false;
    }

    /** Ob ein wildes Wesen ausserhalb der Stufen im Umkreis lebt. */
    public static boolean imUmkreis(final ServerLevel level, final BlockPos pos, final double r)
    {
        return !level.getEntitiesOfClass(Mob.class, new AABB(pos).inflate(r),
                e -> e instanceof FremdWesen w && w.wild() && e.isAlive() && ausserhalb(e.getType())
                        && !(e instanceof fantasyserver.fremde.entity.Traumschlaefer)).isEmpty();
    }

    /** Gehoert das Wesen zur Klasse der Aberrationen? */
    public static boolean aberration(final WesenDefinition def)
    {
        final fantasyserver.fremde.familie.FamilienDefinition f = fantasyserver.fremde.familie.FamilienRegister.get(def.daten().familie());
        return f != null && "aberrationen".equals(f.klasse());
    }

    public static boolean ausserhalb(final EntityType<?> typ)
    {
        final ResourceLocation key = BuiltInRegistries.ENTITY_TYPE.getKey(typ);
        for (final WesenDefinition def : WesenRegister.alle())
        {
            if (def.ausserhalb() && def.entity().equals(key))
            {
                return true;
            }
        }
        return false;
    }

    public static boolean ausserhalb(final Entity e)
    {
        return ausserhalb(e.getType());
    }

    /**
     * Wuerfelt fuer jedes passende Wesen seine Chance, in zufaelliger Reihenfolge. Das erste, das trifft, bricht ein.
     *
     * @return das Wesen oder null
     */
    public static WesenDefinition wuerfeln(final Spawner.Umstaende u, final RandomSource zufall)
    {
        return wuerfeln(u, -1, zufall);
    }

    public static WesenDefinition wuerfeln(final Spawner.Umstaende u, final long tageszeit, final RandomSource zufall)
    {
        return wuerfeln(u, tageszeit, zufall, 1, false);
    }

    /**
     * @param faktorAberrationen Vielfaches der Chance fuer Aberrationen (Traum eines Traumschlaefers)
     * @param ohneAberrationen   keine Aberrationen (Traumruhe nach dem Tod eines Traumschlaefers)
     */
    public static WesenDefinition wuerfeln(final Spawner.Umstaende u, final long tageszeit, final RandomSource zufall, final double faktorAberrationen,
                                           final boolean ohneAberrationen)
    {
        final List<WesenDefinition> kandidaten = new ArrayList<>();
        for (final WesenDefinition def : WesenRegister.alle())
        {
            if (def.ausserhalb() && BuiltInRegistries.ENTITY_TYPE.containsKey(def.entity()) && !(ohneAberrationen && aberration(def)))
            {
                kandidaten.add(def);
            }
        }
        while (!kandidaten.isEmpty())
        {
            final WesenDefinition def = kandidaten.remove(zufall.nextInt(kandidaten.size()));
            final double c = chance(def, u, tageszeit) * (aberration(def) ? faktorAberrationen : 1);
            if (c > 0 && zufall.nextDouble() < c)
            {
                return def;
            }
        }
        return null;
    }

    // ---------------------------------------------------------------- Ablauf

    /**
     * Ein Spawn-Wurf am Spieler. Wird vom {@link Spawner} vor der normalen Auswahl aufgerufen.
     *
     * @return Anzahl gespawnter Wesen (0 oder 1)
     */
    public static int versuch(final ServerLevel level, final BlockPos spieler, final Spawner.Ort ort, final Spawner.Umstaende u,
                              final RandomSource zufall)
    {
        final net.minecraft.world.phys.Vec3 bei = net.minecraft.world.phys.Vec3.atCenterOf(spieler);
        final boolean traumRuht = FremdeDaten.get(level.getServer()).traumRuht(spieler, fantasyserver.fremde.entity.Traumschlaefer.TRAUM);
        final boolean traum = !traumRuht && fantasyserver.fremde.entity.Traumschlaefer.traeumtNahe(level, bei);
        final WesenDefinition def = wuerfeln(u, level.getDayTime(), zufall,
                traum ? fantasyserver.fremde.entity.Traumschlaefer.TRAUM_FAKTOR : 1, traumRuht);
        if (def == null || !erlaubt(level, spieler, ort.pos(), traum && aberration(def)))
        {
            return 0;
        }
        // Auf "Friedlich" verschwaende Feindliches sofort wieder und sperrte trotzdem die Region
        if (Ruhe.feindlich(def) && (level.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL
                || Spawner.anzahlFeindlichNahe(level, spieler) >= Spawner.obergrenzeFeindlich(u.ring(), Ruhe.bewohnt(u.zivilGrad()))))
        {
            return 0;
        }
        final int n = Spawner.spawneGruppe(level, def, ort, 1, zufall, u.ring(), u.stufe(), u.zivilGrad());
        if (n > 0)
        {
            final FremdeDaten daten = FremdeDaten.get(level.getServer());
            daten.setzeEinbruchRuhe(Unruhe.region(ort.pos()), daten.aktiveTicks() + RUHE_TICKS);
            Fremde.LOGGER.debug("Einbruch {} bei {}", def.id(), ort.pos());
        }
        return n;
    }
}
