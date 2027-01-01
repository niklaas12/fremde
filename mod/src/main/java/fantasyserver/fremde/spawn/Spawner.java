package fantasyserver.fremde.spawn;

import fantasyserver.fremde.Config;
import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.FremdWesen;
import fantasyserver.fremde.entity.Himmelsjaeger;
import fantasyserver.fremde.unruhe.Stufe;
import fantasyserver.fremde.unruhe.Unruhe;
import fantasyserver.fremde.welt.Jahreszeit;
import fantasyserver.fremde.welt.Ringe;
import fantasyserver.fremde.welt.Welt;
import fantasyserver.fremde.wesen.Front;
import fantasyserver.fremde.wesen.Vorkommen;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.wesen.WesenRegister;
import fantasyserver.fremde.zivil.Zivilisation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.EventHooks;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Eigener Spawner der Fremde (docs/fremde/01-grundlagen.md, Abschnitt 10).
 * <ul>
 *     <li>Alle {@code spawner.intervallSekunden} je Spieler ein Versuch, Chance nach Unruhe-Stufe und Ring ({@link #ringFaktor}).</li>
 *     <li>Ring, Unruhe und Zivilisation gelten am Spieler, Biom, Licht und Tageszeit am Spawnort.</li>
 *     <li>Auswahl gewichtet nach Haeufigkeit (Vorkommen) mal Spawngewicht. Im Heimatland zaehlt die Haeufigkeit auch absolut:
 *     Was gerade erst einwandert, kommt dort wirklich selten.</li>
 *     <li>Im Nether und im End laeuft er getrennt, mit eigener Ortssuche ({@link Netherboden}, {@link Endboden}), eigenen Arten und eigenen Obergrenzen.</li>
 *     <li>Caps je Spieler (128 Bloecke) und global. Vanilla-Spawns bleiben unberuehrt. Himmelsjaeger zaehlen nicht mit,
 *     sie kommen ueber den Flugbann.</li>
 * </ul>
 */
public final class Spawner
{
    public static final double CAP_RADIUS = 128;
    private static final int VERSUCHE_ORT = 6;
    /** An bewohnten Orten kommt hoechstens so viel wie vor den Erhoehungen vom 2026-12-27 und 2026-12-29. Je Unruhe-Stufe. */
    private static final double[] BEWOHNT_CHANCE = {0.15, 0.24, 0.36, 0.45, 0.54};
    private static final int BEWOHNT_GESAMT = 12;
    private static final int BEWOHNT_CAP = 4;
    private static int ticks;

    /**
     * Lage eines Spawnorts. WASSER ist Wasser an der Oberflaeche in Meer, Fluss oder Strand, SEE stehendes Wasser an Land
     * (alle anderen Biome, auch Sumpf), HOEHLENSEE Wasser unter Tage mit Hoehlenluft darueber. NETHERBODEN ist natuerlicher Boden im
     * Nether, LAVAUFER derselbe dicht an der Lava, LAVASEE die offene Oberflaeche eines Lavasees. ENDBODEN ist natuerlicher Boden im End,
     * LEERE die Luft zwischen seinen Inseln.
     */
    public enum Lage
    {
        OBERFLAECHE, UNTERGRUND, TIEFER_UNTERGRUND, WASSER, SEE, HOEHLENSEE, NETHERBODEN, LAVAUFER, LAVASEE, ENDBODEN, LEERE
    }

    /** Ort "see": nur stehendes Wasser an Land (Lage {@link Lage#SEE}). */
    public static final String ORT_SEE = "see";
    /** Ort "hoehlensee": nur Wasser in Hoehlen (Lage {@link Lage#HOEHLENSEE}). */
    public static final String ORT_HOEHLENSEE = "hoehlensee";
    /**
     * Ort "hoehle": nie an der Oberflaeche. Allein heisst er Untergrund und tiefer Untergrund, zusammen mit "tiefer_untergrund" nur
     * unter Hoehe 0 ("untergrund" allein laesst ein Wesen weiter auch an der Oberflaeche spawnen).
     */
    public static final String ORT_HOEHLE = "hoehle";
    /** Ort "lavaufer": nur dicht an der Lava im Nether (Lage {@link Lage#LAVAUFER}). */
    public static final String ORT_LAVAUFER = "lavaufer";
    /** Ort "lavasee": nur in der Lava eines offenen Sees (Lage {@link Lage#LAVASEE}). */
    public static final String ORT_LAVASEE = "lavasee";
    /** Ort "leere": nur in der Luft zwischen den Inseln des Endes (Lage {@link Lage#LEERE}). */
    public static final String ORT_LEERE = "leere";
    /** Biome, deren Wasser kein See ist. */
    private static final List<String> KEIN_SEE = List.of("#fremde:ozean", "#fremde:tiefsee", "#fremde:fluss", "#fremde:strand");

    /** Ist Wasser in diesem Biom ein See (stehendes Wasser an Land)? */
    public static boolean seeBiom(final Holder<Biome> biom)
    {
        return !Vorkommen.passt(biom, KEIN_SEE);
    }

    /**
     * Alles, was ueber einen Spawn an einem Ort entscheidet.
     *
     * @param ring       Ring am Spieler
     * @param stufe      Unruhe-Stufe am Spieler
     * @param zivilGrad  Zivilisation am Spieler (0 bis 1)
     * @param saison     Jahreszeit oder null
     * @param biom       Biom am Spawnort
     * @param lage       Lage des Spawnorts
     * @param helligkeit Licht am Spawnort (0 bis 15, mit Tageszeit)
     * @param tag        Tag oder Nacht
     * @param niederschlag Es regnet oder schneit am Spawnort
     */
    public record Umstaende(int ring, Stufe stufe, double zivilGrad, String saison, Holder<Biome> biom, Lage lage, int helligkeit, boolean tag,
                            boolean niederschlag)
    {
        public Umstaende(final int ring, final Stufe stufe, final double zivilGrad, final String saison, final Holder<Biome> biom, final Lage lage,
                         final int helligkeit, final boolean tag)
        {
            this(ring, stufe, zivilGrad, saison, biom, lage, helligkeit, tag, false);
        }
    }

    private Spawner()
    {
    }

    // ---------------------------------------------------------------- Regeln (testbar)

    /**
     * Gewicht eines Wesens fuer einen Spawnort, 0 = kommt hier nicht in Frage.
     */
    public static double gewicht(final WesenDefinition def, final int grundfront, final double einwanderung, final Umstaende u,
                                 final double zivilBremse, final double abfall, final double rand)
    {
        final Vorkommen.Ergebnis e = Vorkommen.berechne(def, grundfront, einwanderung, u.saison(), u.biom(), u.ring(), zivilBremse, abfall, rand);
        if (e.anteil() <= 0 || !lagePasst(def, e.grund(), u.lage(), u.saison()))
        {
            return 0;
        }
        if (!zeitPasst(def, u.tag()) || !lichtPasst(def, u))
        {
            return 0;
        }
        // Spawn-Feld "niederschlag": Faktor bei Regen oder Schnee (Schneegeist bei Neuschnee)
        final double wetter = u.niederschlag() ? def.daten().spawn().niederschlag() : 1.0;
        return e.anteil() * def.daten().spawn().gewicht() * wetter;
    }

    /** Ort und Biom passen, und das Wesen kommt aus dem normalen Spawner (nicht ausserhalb der Stufen, siehe {@link Einbruch}). */
    public static boolean lagePasst(final WesenDefinition def, final Vorkommen.Grund grund, final Lage lage, final String saison)
    {
        return !def.ausserhalb() && ortPasst(def, grund, lage, saison);
    }

    /** Ort und Biom passen (ohne die Pruefung auf Wesen ausserhalb der Stufen). */
    public static boolean ortPasst(final WesenDefinition def, final Vorkommen.Grund grund, final Lage lage, final String saison)
    {
        // Fremdfuersten kommen nur ueber fantasyserver.fremde.fuerst.Fuersten
        if (fantasyserver.fremde.fuerst.Fuersten.istFuerst(def))
        {
            return false;
        }
        final List<String> orte = def.orteIn(saison);
        // Schwingdrache: Himmelsjaeger, der auch am Boden jagt. Er kommt aus dem Flugbann und dazu von selbst an der Oberflaeche
        if (orte.contains("himmel") && orte.contains(WesenDefinition.OBERFLAECHE))
        {
            return lage == Lage.OBERFLAECHE && grund == Vorkommen.Grund.JA;
        }
        // Himmelsjaeger kommen nur ueber den Flugbann (fantasyserver.fremde.flug.Flugbann), Wolkenbewohner ueber das Wolkenmeer,
        // Ereigniswesen ueber fantasyserver.fremde.kryptid.Vorzeichen
        if (orte.contains("himmel") || orte.contains(Wolkenmeer.ORT_WOLKEN) || orte.contains(fantasyserver.fremde.kryptid.Vorzeichen.ORT))
        {
            return false;
        }
        // Hoehlenseen und Seen: nur dort (Hoehlenaal, Glockenweberin)
        if (orte.contains(ORT_HOEHLENSEE))
        {
            return lage == Lage.HOEHLENSEE && grund == Vorkommen.Grund.JA;
        }
        if (orte.contains(ORT_SEE))
        {
            return lage == Lage.SEE && grund == Vorkommen.Grund.JA;
        }
        // Wasserwesen: nur im Wasser an der Oberflaeche (Meer, Fluss oder See), und nur dort, wo das Biom passt (Moorgaenger im Sumpf, nicht in jedem Fluss)
        if (orte.contains("wasser"))
        {
            return (lage == Lage.WASSER || lage == Lage.SEE) && grund == Vorkommen.Grund.JA;
        }
        return switch (lage)
        {
            // Saisonliste der Orte (orte_saison): Oberflaeche nur, wenn sie darin steht
            case OBERFLAECHE -> grund == Vorkommen.Grund.JA && !orte.contains(ORT_HOEHLE)
                    && (!def.nurSaisonOrte(saison) || orte.contains(WesenDefinition.OBERFLAECHE));
            case UNTERGRUND -> orte.contains("untergrund") || orte.contains(ORT_HOEHLE) && !orte.contains("tiefer_untergrund");
            case TIEFER_UNTERGRUND -> orte.contains("untergrund") || orte.contains("tiefer_untergrund") || orte.contains(ORT_HOEHLE);
            case WASSER, SEE, HOEHLENSEE -> false;
            case NETHERBODEN -> grund == Vorkommen.Grund.JA && !orte.contains(ORT_LAVAUFER) && !orte.contains(ORT_LAVASEE);
            case LAVAUFER -> grund == Vorkommen.Grund.JA && orte.contains(ORT_LAVAUFER);
            case LAVASEE -> grund == Vorkommen.Grund.JA && orte.contains(ORT_LAVASEE);
            case ENDBODEN -> grund == Vorkommen.Grund.JA && !orte.contains(ORT_LEERE);
            case LEERE -> grund == Vorkommen.Grund.JA && orte.contains(ORT_LEERE);
        };
    }

    /** Nur fuer "daemmerung" (Seehals): passt die Uhr? Andere Tageszeiten prueft {@link #zeitPasst}. */
    public static boolean uhrPasst(final WesenDefinition def, final long tageszeit)
    {
        return !"daemmerung".equals(def.daten().spawn().tageszeit()) || fantasyserver.fremde.selten.Selten.zeitPasst("daemmerung", tageszeit);
    }

    static boolean zeitPasst(final WesenDefinition def, final boolean tag)
    {
        return switch (def.daten().spawn().tageszeit())
        {
            case "tag" -> tag;
            case "nacht" -> !tag;
            default -> true;
        };
    }

    /**
     * Ab "Aufgewuehlt" spawnen feindliche Wesen auch bei Licht, aber nie an bewohnten Orten (Ruhe.bewohnt).
     */
    static boolean lichtPasst(final WesenDefinition def, final Umstaende u)
    {
        // Ruhe fuer Bauende (01, Abschnitt 10a): an bewohnten Orten kommt Feindliches nur im Dunkeln, auch wenn ihm Licht sonst egal ist
        if (Ruhe.feindlich(def) && Ruhe.bewohnt(u.zivilGrad()) && u.helligkeit() > 7)
        {
            return false;
        }
        final String licht = def.daten().spawn().licht();
        if ("egal".equals(licht))
        {
            return true;
        }
        if ("dunkel".equals(licht))
        {
            if (u.helligkeit() <= 7)
            {
                return true;
            }
            return Ruhe.feindlich(def) && u.stufe().ordinal() >= Stufe.AUFGEWUEHLT.ordinal();
        }
        return u.helligkeit() >= 8;
    }

    /**
     * Gruppengroesse aus dem Datapack. Rudel wachsen mit der Unruhe: ab Unruhig +1, ab Aufgewuehlt +2.
     */
    public static int gruppe(final WesenDefinition def, final Stufe stufe, final RandomSource zufall)
    {
        final List<Integer> g = def.daten().spawn().gruppe();
        int n = g.get(0) + (g.get(1) > g.get(0) ? zufall.nextInt(g.get(1) - g.get(0) + 1) : 0);
        if ("rudel".equals(def.daten().typ()))
        {
            n += stufe.ordinal() >= Stufe.AUFGEWUEHLT.ordinal() ? 2 : stufe.ordinal() >= Stufe.UNRUHIG.ordinal() ? 1 : 0;
            // Im Kataklysmus sammeln sich die Rudel der passenden Arten
            n += getrieben(def) ? 1 : 0;
        }
        return n;
    }

    /** Stoesst die Art im laufenden Kataklysmus vor? Dann kommt sie auch oefter ({@link #GETRIEBEN}). */
    private static boolean getrieben(final WesenDefinition def)
    {
        return Config.AUFRUHR.get() && Vorkommen.kataklysmusVorstoss(def, fantasyserver.fremde.welt.Kataklysmus.aktuell()) > 0;
    }

    /** So viel haeufiger als sonst wird eine passende Art im Kataklysmus gewaehlt, im Verhaeltnis zu den uebrigen. Startwert. */
    public static final double GETRIEBEN = 2.0;

    public static double chance(final Stufe stufe)
    {
        final List<? extends Double> c = Config.SPAWNER_CHANCEN.get();
        return c.size() == Stufe.values().length ? c.get(stufe.ordinal()) : 0.25;
    }

    /** Je weiter aussen, desto dichter leben sie, am dichtesten im Unbekannten. */
    public static double ringFaktor(final int ring)
    {
        final List<? extends Double> f = Config.SPAWNER_FAKTOR_RING.get();
        return f.isEmpty() ? 1 : f.get(Math.min(ring, f.size() - 1));
    }

    /** Erwartete Spawnversuche je Takt, die weitergehen. Ueber 1: einer sicher, der Rest ist die Chance auf einen weiteren. */
    public static double chance(final Stufe stufe, final int ring, final boolean bewohnt)
    {
        return bewohnt ? Math.min(chance(stufe), BEWOHNT_CHANCE[stufe.ordinal()]) : chance(stufe) * ringFaktor(ring);
    }

    /** Die Obergrenzen wachsen halb so stark wie die Chance: aussen kommt schnell nach, wer fehlt, aber es wird nicht zu voll. */
    public static double grenzFaktor(final int ring)
    {
        return Math.max(0, 1 + (ringFaktor(ring) - 1) / 2);
    }

    /** Ringfaktoren bis 0.13. Fuer Himmelsjaeger und Einbrueche gelten sie weiter: Davon soll es aussen nicht mehr geben als bisher. */
    private static final double[] BISHER = {1, 1, 1, 1.2, 1.7};

    /** Anteil, um den Himmelsjaeger und Einbrueche seltener gewaehlt werden, damit die hoehere Spawnrate sie nicht mitzieht. */
    public static double ausgleich(final int ring)
    {
        return Math.min(1, BISHER[Math.min(ring, BISHER.length - 1)] / Math.max(0.01, ringFaktor(ring)));
    }

    /** Hoechstens so viele Wesen um einen Spieler in dieser Welt. */
    public static int obergrenze(final Welt welt, final int ring, final boolean bewohnt)
    {
        return welt != Welt.OBERWELT ? (int) Math.round(welt.obergrenze() * (bewohnt ? 1 : grenzFaktor(ring))) : obergrenze(ring, bewohnt);
    }

    /** Hoechstens so viele davon feindlich. */
    public static int obergrenzeFeindlich(final Welt welt, final int ring, final boolean bewohnt)
    {
        return welt != Welt.OBERWELT ? (int) Math.round(welt.obergrenzeFeindlich() * (bewohnt ? 1 : grenzFaktor(ring))) : obergrenzeFeindlich(ring, bewohnt);
    }

    /** Hoechstens so viele geladene Wesen in dieser Welt. */
    public static int obergrenzeGesamt(final Welt welt)
    {
        return welt.obergrenzeGesamt();
    }

    /** Hoechstens so viele Wesen um einen Spieler (Oberwelt). */
    public static int obergrenze(final int ring, final boolean bewohnt)
    {
        final int cap = Config.SPAWNER_CAP_SPIELER.get();
        return bewohnt ? Math.min(BEWOHNT_GESAMT, cap) : (int) Math.round(cap * grenzFaktor(ring));
    }

    /** Hoechstens so viele davon feindlich (Oberwelt). */
    public static int obergrenzeFeindlich(final int ring, final boolean bewohnt)
    {
        final int cap = Config.RUHE_CAP_FEINDLICH.get();
        return bewohnt ? Math.min(BEWOHNT_CAP, cap) : (int) Math.round(cap * grenzFaktor(ring));
    }

    /**
     * Gewichtete Auswahl. {@code null}, wenn kein Wesen in Frage kommt.
     */
    public static <T> T waehle(final List<T> eintraege, final List<Double> gewichte, final RandomSource zufall)
    {
        double summe = 0;
        for (final double g : gewichte) summe += g;
        if (summe <= 0) return null;
        double r = zufall.nextDouble() * summe;
        for (int i = 0; i < eintraege.size(); i++)
        {
            r -= gewichte.get(i);
            if (r < 0) return eintraege.get(i);
        }
        return eintraege.get(eintraege.size() - 1);
    }

    // ---------------------------------------------------------------- Ablauf

    public static void onServerTick(final MinecraftServer server)
    {
        if (++ticks < Config.SPAWNER_INTERVALL.get() * 20)
        {
            return;
        }
        ticks = 0;
        for (final Welt welt : Welt.values())
        {
            if (welt.level(server) != null)
            {
                takt(welt.level(server), welt);
            }
        }
    }

    private static void takt(final ServerLevel level, final Welt welt)
    {
        if (WesenRegister.alle().isEmpty() || level.players().isEmpty() || !level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING))
        {
            return;
        }
        int global = anzahl(level);
        for (final ServerPlayer p : level.players())
        {
            if (p.isSpectator() || global >= obergrenzeGesamt(welt))
            {
                continue;
            }
            final BlockPos pos = p.blockPosition();
            final Stufe stufe = Unruhe.stufe(level, pos);
            final double zivil = Zivilisation.grad(level, pos);
            double chance = chance(stufe, Ringe.ring(Ringe.ringWert(level, pos)), Ruhe.bewohnt(zivil));
            // Im Nether und im End ist fuer Minecraft immer Nacht, dort gaelte der Zuschlag staendig
            if (welt == Welt.OBERWELT && stufe.ordinal() >= Stufe.AUFGEWUEHLT.ordinal() && !level.isDay())
            {
                chance *= 1.3;
            }
            for (; chance > 0; chance--)
            {
                if (level.getRandom().nextDouble() < chance)
                {
                    global += versuche(level, welt, p, global, stufe, zivil);
                }
            }
        }
    }

    /** Wesen mit eigenem Spawner und eigener Obergrenze: Sie nehmen den uebrigen keinen Platz weg. Der Schwingdrache nutzt beide Spawner und zaehlt mit. */
    public static boolean eigenerSpawner(final Entity e)
    {
        return e instanceof Himmelsjaeger && !(e instanceof fantasyserver.fremde.entity.Schwingdrache) || e instanceof fantasyserver.fremde.entity.Wolkenbewohner
                || e instanceof fantasyserver.fremde.entity.Ereigniswesen;
    }

    public static int anzahl(final ServerLevel level)
    {
        int n = 0;
        for (final Entity e : level.getAllEntities())
        {
            if (e instanceof FremdWesen w && w.wild() && e.isAlive() && !eigenerSpawner(e))
            {
                n++;
            }
        }
        return n;
    }

    public static int anzahlFeindlichNahe(final ServerLevel level, final BlockPos pos)
    {
        return level.getEntitiesOfClass(Mob.class, new AABB(pos).inflate(CAP_RADIUS),
                e -> e instanceof FremdWesen w && w.wild() && e.isAlive() && !eigenerSpawner(e) && feindlich(e)).size();
    }

    /** Feindlich nach Klasse oder Wesen-Datei: Der Frostwolf ist zaehmbar und deshalb kein {@code Enemy}, zaehlt aber mit. */
    static boolean feindlich(final Mob mob)
    {
        if (mob instanceof net.minecraft.world.entity.monster.Enemy)
        {
            return true;
        }
        final WesenDefinition def = fantasyserver.fremde.wesen.Zurueckdraengen.definition(mob.getType());
        return def != null && Ruhe.feindlich(def);
    }

    public static int anzahlNahe(final ServerLevel level, final BlockPos pos)
    {
        return level.getEntitiesOfClass(Mob.class, new AABB(pos).inflate(CAP_RADIUS), e -> e instanceof FremdWesen w && w.wild() && e.isAlive() && !eigenerSpawner(e)).size();
    }

    /**
     * @return Anzahl gespawnter Wesen
     */
    private static int versuche(final ServerLevel level, final Welt welt, final ServerPlayer spieler, final int global, final Stufe stufe, final double zivil)
    {
        final RandomSource zufall = level.getRandom();
        final BlockPos ppos = spieler.blockPosition();
        final int ringSpieler = Ringe.ring(Ringe.ringWert(level, ppos));
        final int frei = Math.min(obergrenze(welt, ringSpieler, Ruhe.bewohnt(zivil)) - anzahlNahe(level, ppos), obergrenzeGesamt(welt) - global);
        if (frei <= 0)
        {
            return 0;
        }
        final String saison = Jahreszeit.aktuell(level);
        // Ein Wurf fuer alle Orte dieses Versuchs, sonst kaeme Seltenes durch die Wiederholungen oefter
        final double wurf = zufall.nextDouble();
        for (int v = 0; v < VERSUCHE_ORT; v++)
        {
            final Optional<Ort> ort = ort(level, spieler, zufall);
            if (ort.isEmpty())
            {
                continue;
            }
            final Ort o = ort.get();
            final int ring = ringAmOrt(ringSpieler, Ringe.ring(Ringe.ringWert(level, o.pos())));
            final Umstaende u = new Umstaende(ring, stufe, zivil, saison, level.getBiome(o.pos()), o.lage(),
                    level.getMaxLocalRawBrightness(o.pos()), level.isDay(),
                    level.isRaining() && level.getBiome(o.pos()).value().getPrecipitationAt(o.pos()) != Biome.Precipitation.NONE);
            // Wesen ausserhalb der Stufen: eigene Chance je Wurf, vor der normalen Auswahl
            final int eingebrochen = welt == Welt.OBERWELT && zufall.nextDouble() < ausgleich(ringSpieler) ? Einbruch.versuch(level, ppos, o, u, zufall) : 0;
            if (eingebrochen > 0)
            {
                return eingebrochen;
            }
            final WesenDefinition def = auswahl(level, o.pos(), u, zivil, wurf);
            // Kryptiden sind scheu: nie an bewohnten Orten (10-kryptiden.md, Abschnitt 2)
            if (def == null || Ruhe.bewohnt(zivil) && fantasyserver.fremde.kryptid.Kryptiden.kryptid(def))
            {
                continue;
            }
            int platz = frei;
            if (Ruhe.feindlich(def))
            {
                platz = Math.min(platz, obergrenzeFeindlich(welt, ringSpieler, Ruhe.bewohnt(zivil)) - anzahlFeindlichNahe(level, ppos));
                if (platz <= 0 || zufall.nextDouble() >= Ruhe.feindAnteil(zivil))
                {
                    return 0;
                }
            }
            return spawneGruppe(level, def, o, Math.min(platz, gruppe(def, stufe, zufall)), zufall, ring, stufe, zivil);
        }
        return 0;
    }

    /** Es gilt der Ring am Spieler. Liegt der Spawnort schon im Heimatland, gilt dessen Schutz auch fuer Spieler knapp ausserhalb. */
    public static int ringAmOrt(final int ringSpieler, final int ringOrt)
    {
        return ringOrt == 0 ? 0 : ringSpieler;
    }

    /**
     * Ob ein Versuch bei dieser Haeufigkeit stattfindet. Im Heimatland zaehlt sie absolut (10 % eingewandert heisst 10 % der Spawns),
     * in den uebrigen Ringen nur im Verhaeltnis der Arten zueinander.
     *
     * @param groesste groesste Haeufigkeit unter den Arten, die in Frage kommen
     */
    public static boolean findetStatt(final int ring, final double groesste, final double wurf)
    {
        return ring != 0 || wurf < groesste;
    }

    /** Ohne Blick auf die Lieblingsbiome. */
    public static WesenDefinition auswahl(final ServerLevel level, final Umstaende u, final double zivil, final double wurf)
    {
        return auswahl(level, null, u, zivil, wurf);
    }

    /**
     * @param ort  Spawnort fuer die Lieblingsbiome ({@link fantasyserver.fremde.wesen.Heimat}) oder null
     * @param wurf Zufallszahl 0 bis 1 fuer {@link #findetStatt}, eine je Spawnversuch
     */
    public static WesenDefinition auswahl(final ServerLevel level, final BlockPos ort, final Umstaende u, final double zivil, final double wurf)
    {
        final List<Holder<Biome>> umgebung = ort == null ? List.of() : fantasyserver.fremde.wesen.Heimat.umgebung(level, ort);
        double groesste = 0;
        final List<WesenDefinition> kandidaten = new ArrayList<>();
        final List<Double> gewichte = new ArrayList<>();
        final double bremse = Zivilisation.frontBremse(zivil);
        final boolean friedlich = level.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL;
        final Welt welt = Welt.von(level);
        for (final WesenDefinition def : WesenRegister.alle())
        {
            if (def.welt() != welt)
            {
                continue;
            }
            // Auf "Friedlich" verschwaende Feindliches im naechsten Tick wieder und naehme den anderen den Platz weg
            if (friedlich && Ruhe.feindlich(def))
            {
                continue;
            }
            // "daemmerung" kennt die Umstaende nicht (dort nur Tag oder Nacht): hier nach der Uhr
            if (!BuiltInRegistries.ENTITY_TYPE.containsKey(def.entity()) || !uhrPasst(def, level.getDayTime()))
            {
                continue;
            }
            final double g = gewicht(def, Front.grundfront(level.getServer(), def), Front.einwanderung(level.getServer(), def), u, bremse,
                    Config.HAEUFIGKEIT_ABFALL.get(), Config.RAND_HAEUFIGKEIT.get());
            if (g > 0)
            {
                kandidaten.add(def);
                gewichte.add(g * (getrieben(def) ? GETRIEBEN : 1) * (def.daten().orte().contains("himmel") ? ausgleich(u.ring()) : 1)
                        * (ort == null ? 1 : fantasyserver.fremde.wesen.Heimat.faktor(def, u.biom(), umgebung)));
                groesste = Math.max(groesste, g / def.daten().spawn().gewicht());
            }
        }
        return !findetStatt(u.ring(), groesste, wurf) ? null : waehle(kandidaten, gewichte, level.getRandom());
    }

    public record Ort(BlockPos pos, Lage lage)
    {
    }

    /**
     * Zufaelliger Ort im Ring um den Spieler: meist an der Oberflaeche, ab und zu unter Tage.
     */
    public static Optional<Ort> ort(final ServerLevel level, final ServerPlayer spieler, final RandomSource zufall)
    {
        final int min = Config.SPAWNER_ABSTAND_MIN.get();
        final int max = Math.max(min + 1, Config.SPAWNER_ABSTAND_MAX.get());
        final double winkel = zufall.nextDouble() * Math.PI * 2;
        final double abstand = min + zufall.nextDouble() * (max - min);
        final int x = (int) Math.floor(spieler.getX() + Math.cos(winkel) * abstand);
        final int z = (int) Math.floor(spieler.getZ() + Math.sin(winkel) * abstand);
        return ort(level, x, z, spieler.getBlockY(), zufall);
    }

    /** Ein Ort in dieser Saeule. {@code hoehe}: Hoehe des Spielers, zaehlt nur im Nether und im End. */
    static Optional<Ort> ort(final ServerLevel level, final int x, final int z, final int hoehe, final RandomSource zufall)
    {
        if (!level.isLoaded(new BlockPos(x, 0, z)) || !level.isPositionEntityTicking(new BlockPos(x, hoehe, z)))
        {
            return Optional.empty();
        }
        if (Welt.von(level) == Welt.NETHER)
        {
            // Im Bruch des Suendenbocks stoert niemand
            return Netherboden.ort(level, x, z, hoehe, zufall).filter(o -> !fantasyserver.fremde.fuerst.Suendenbruch.darin(level, o.pos()));
        }
        if (Welt.von(level) == Welt.END)
        {
            return Endboden.ort(level, x, z, hoehe, zufall).filter(o -> !fantasyserver.fremde.fuerst.UnfertigeStadt.darin(level, o.pos()));
        }
        final BlockPos oben = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x, 0, z));
        if (zufall.nextInt(4) == 0)
        {
            final Optional<Ort> hoehle = hoehle(level, x, z, oben.getY(), zufall);
            if (hoehle.isPresent())
            {
                return hoehle;
            }
        }
        if (level.getFluidState(oben.below()).is(FluidTags.WATER) || level.getFluidState(oben).is(FluidTags.WATER))
        {
            return Optional.of(new Ort(oben, seeBiom(level.getBiome(oben)) ? Lage.SEE : Lage.WASSER));
        }
        if (!level.getBlockState(oben.below()).isFaceSturdy(level, oben.below(), net.minecraft.core.Direction.UP))
        {
            return Optional.empty();
        }
        return Optional.of(new Ort(oben, Lage.OBERFLAECHE));
    }

    /**
     * Freier Platz unter Tage: Luft mit festem Boden (Untergrund, unter Hoehe 0 tiefer Untergrund) oder Wasser, ueber dem
     * Hoehlenluft ohne Himmel steht (Hoehlensee). Wasser unter dem Meer zaehlt nicht, denn darueber steht offener Himmel.
     */
    private static Optional<Ort> hoehle(final ServerLevel level, final int x, final int z, final int oberflaeche, final RandomSource zufall)
    {
        final int unten = level.getMinBuildHeight() + 2;
        final int bis = oberflaeche - 8;
        if (bis <= unten)
        {
            return Optional.empty();
        }
        final int start = unten + zufall.nextInt(bis - unten);
        for (int y = start; y < Math.min(bis, start + 24); y++)
        {
            final BlockPos p = new BlockPos(x, y, z);
            if (level.getFluidState(p).is(FluidTags.WATER) && level.getFluidState(p.below()).is(FluidTags.WATER))
            {
                if (hoehlensee(level, p))
                {
                    return Optional.of(new Ort(p, Lage.HOEHLENSEE));
                }
                continue;
            }
            if (level.getBlockState(p).isAir() && level.getBlockState(p.above()).isAir()
                    && level.getBlockState(p.below()).isFaceSturdy(level, p.below(), net.minecraft.core.Direction.UP) && !level.canSeeSky(p))
            {
                return Optional.of(new Ort(p, p.getY() < 0 ? Lage.TIEFER_UNTERGRUND : Lage.UNTERGRUND));
            }
        }
        return Optional.empty();
    }

    /** Wasser unter Tage: Ueber der Wassersaeule steht Luft ohne Himmel (Hoehle), nicht offener Himmel wie ueber dem Meer. */
    public static boolean hoehlensee(final ServerLevel level, final BlockPos wasser)
    {
        BlockPos q = wasser;
        for (int i = 0; i < 24 && level.getFluidState(q.above()).is(FluidTags.WATER); i++)
        {
            q = q.above();
        }
        final BlockPos luft = q.above();
        return level.getBlockState(luft).isAir() && !level.canSeeSky(luft);
    }

    /**
     * Spawnt eine Gruppe um den Ort. Haelt Abstand zu Spielern und braucht freien Platz.
     *
     * @return Anzahl gespawnter Wesen
     */
    public static int spawneGruppe(final ServerLevel level, final WesenDefinition def, final Ort ort, final int anzahl, final RandomSource zufall,
                                   final int ring, final Stufe stufe, final double zivil)
    {
        return spawneGruppe(level, def, ort, anzahl, zufall, ring, stufe, zivil, mob -> {
        });
    }

    /** @param jedes laeuft fuer jedes Wesen der Gruppe, bevor es in die Welt kommt */
    static int spawneGruppe(final ServerLevel level, final WesenDefinition def, final Ort ort, final int anzahl, final RandomSource zufall,
                            final int ring, final Stufe stufe, final double zivil, final java.util.function.Consumer<Mob> jedes)
    {
        final EntityType<?> typ = BuiltInRegistries.ENTITY_TYPE.get(def.entity());
        final int abstand = Config.SPAWNER_ABSTAND_MIN.get();
        final String saison = Jahreszeit.aktuell(level);
        int n = 0;
        for (int i = 0; i < anzahl * 3 && n < anzahl; i++)
        {
            BlockPos p = i == 0 ? ort.pos() : ort.pos().offset(zufall.nextInt(7) - 3, 0, zufall.nextInt(7) - 3);
            if (ort.lage() == Lage.OBERFLAECHE)
            {
                p = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p);
            }
            if (i > 0)
            {
                p = boden(level, p, ort.lage());
                if (p == null)
                {
                    continue;
                }
            }
            if (level.getNearestPlayer(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, abstand, false) != null)
            {
                continue;
            }
            // Seltene Varianten zuerst; sie werden nie Elite (docs/fremde/03-bestiarium.md, Abschnitt 2.1)
            if (spawne(level, typ, p, MobSpawnType.EVENT, mob -> {
                jedes.accept(mob);
                if (!fantasyserver.fremde.entity.Varianten.wuerfeln(mob, def, saison))
                {
                    Staerke.eliteWuerfeln(level, mob, def, stufe, ring, zivil, zufall);
                }
            }) != null)
            {
                n++;
            }
        }
        return n;
    }

    /**
     * Platz fuer ein weiteres Gruppenmitglied neben dem geprueften Ort: nur mit festem Boden, nicht ueber Lava, Wasser oder einem Abgrund.
     * Unter Tage darf der Boden bis zu 4 Bloecke tiefer liegen. Im Wasser gilt der Platz unveraendert.
     *
     * @return der Platz oder null
     */
    private static BlockPos boden(final ServerLevel level, final BlockPos p, final Lage lage)
    {
        if (lage == Lage.WASSER || lage == Lage.SEE || lage == Lage.HOEHLENSEE)
        {
            return p;
        }
        if (lage == Lage.NETHERBODEN || lage == Lage.LAVAUFER || lage == Lage.LAVASEE)
        {
            return Netherboden.nebenan(level, p, lage);
        }
        if (lage == Lage.ENDBODEN || lage == Lage.LEERE)
        {
            return Endboden.nebenan(level, p, lage);
        }
        final int tiefe = lage == Lage.OBERFLAECHE ? 0 : 4;
        BlockPos q = p;
        for (int i = 0; i <= tiefe; i++)
        {
            final BlockPos unten = q.below();
            // Auch Acker, Weg und tiefer Schnee tragen, obwohl ihre Oberseite nicht als fest gilt
            if (!level.getBlockState(unten).getCollisionShape(level, unten).isEmpty())
            {
                return q;
            }
            if (!level.getBlockState(unten).isAir())
            {
                return null;
            }
            q = unten;
        }
        return null;
    }

    public static Mob spawne(final ServerLevel level, final EntityType<?> typ, final BlockPos p, final MobSpawnType grund)
    {
        return spawne(level, typ, p, grund, mob -> {
        });
    }

    /**
     * Ein Wesen an einer Stelle, mit FinalizeSpawnEvent (damit die Apotheosis World Tiers greifen) und Ringbonus.
     * Der Spawner nutzt {@link MobSpawnType#EVENT}: Apotheosis loest an diesen Spawns keine zusaetzlichen Invader aus,
     * und seine eigene Elite-Wuerfelung ist fuer Wesen der Fremde abgeschaltet (Eliten wuerfelt {@link Staerke}).
     *
     * @param vorbereiten laeuft nach dem FinalizeSpawnEvent und vor dem Hinzufuegen zur Welt
     */
    public static Mob spawne(final ServerLevel level, final EntityType<?> typ, final BlockPos p, final MobSpawnType grund,
                             final java.util.function.Consumer<Mob> vorbereiten)
    {
        final BlockPos ziel = grund == MobSpawnType.EVENT && wasserwesen(typ) ? imWasser(level, p) : p;
        if (ziel == null)
        {
            return null;
        }
        return spawneHier(level, typ, ziel, grund, vorbereiten);
    }

    /** Wesen, die nur im Wasser spawnen. */
    public static boolean wasserwesen(final EntityType<?> typ)
    {
        return typ == fantasyserver.fremde.entity.FremdeEntities.LICHTQUALLE.get() || typ == fantasyserver.fremde.entity.FremdeEntities.UFERSCHLINGER.get()
                || typ == fantasyserver.fremde.entity.FremdeEntities.MOORGAENGER.get()
                || typ == fantasyserver.fremde.entity.FremdeEntities.GEZEITENSCHLINGE.get() || typ == fantasyserver.fremde.entity.FremdeEntities.GLIMMAAL.get()
                || typ == fantasyserver.fremde.entity.FremdeEntities.TIEFENNAUTILUS.get() || typ == fantasyserver.fremde.entity.FremdeEntities.NEUMONDQUALLE.get()
                || typ == fantasyserver.fremde.entity.FremdeEntities.TIEFENCHOR.get() || typ == fantasyserver.fremde.entity.FremdeEntities.SEEHALS.get()
                || typ == fantasyserver.fremde.entity.FremdeEntities.HOEHLENAAL.get() || typ == fantasyserver.fremde.entity.FremdeEntities.RIFFSCHLINGER.get()
                || typ == fantasyserver.fremde.entity.FremdeEntities.GRUNDROCHEN.get() || typ == fantasyserver.fremde.entity.FremdeEntities.GLOCKENWEBERIN.get()
                || typ == fantasyserver.fremde.entity.FremdeEntities.LINDWURM.get();
    }

    /**
     * Ein Platz unter der Wasseroberflaeche an dieser Stelle (bis zu 2 Bloecke tief), oder null ohne Wasser.
     */
    public static BlockPos imWasser(final ServerLevel level, final BlockPos p)
    {
        BlockPos w = p;
        if (!level.getFluidState(w).is(FluidTags.WATER) && level.getFluidState(w.below()).is(FluidTags.WATER))
        {
            w = w.below();
        }
        if (!level.getFluidState(w).is(FluidTags.WATER))
        {
            return null;
        }
        for (int i = 0; i < 2 && level.getFluidState(w.below()).is(FluidTags.WATER); i++)
        {
            w = w.below();
        }
        return w;
    }

    private static Mob spawneHier(final ServerLevel level, final EntityType<?> typ, final BlockPos p, final MobSpawnType grund,
                                  final java.util.function.Consumer<Mob> vorbereiten)
    {
        final double x = p.getX() + 0.5;
        final double z = p.getZ() + 0.5;
        final double y = p.getY() + (typ == fantasyserver.fremde.entity.FremdeEntities.IRRLICHT.get() ? 1.0
                : typ == fantasyserver.fremde.entity.FremdeEntities.SCHWINGDRACHE.get() && grund == MobSpawnType.EVENT ? fantasyserver.fremde.entity.Schwingdrache.SPAWN_HOEHE : 0.0);
        if (!level.noCollision(typ.getSpawnAABB(x, y, z)) || level.getFluidState(p).is(FluidTags.LAVA) && typ != fantasyserver.fremde.entity.FremdeEntities.GLUTROCHEN.get())
        {
            return null;
        }
        if (typ == fantasyserver.fremde.entity.FremdeEntities.ASCHKRAEHEN.get()
                && fantasyserver.fremde.inhalt.StrohwaechterkopfBlock.imUmkreis(level, p))
        {
            return null;
        }
        // Der Steinschild ruht an Erzadern: nur mit Erz in der Naehe
        if (typ == fantasyserver.fremde.entity.FremdeEntities.STEINSCHILD.get() && grund == MobSpawnType.EVENT
                && !fantasyserver.fremde.entity.Steinschild.erzInDerNaehe(level, p, 6))
        {
            return null;
        }
        // Klagewurze stehen allein: Sonst waere man zwischen zwei Rufen gefangen
        if (typ == fantasyserver.fremde.entity.FremdeEntities.KLAGEWURZ.get() && !level.getEntitiesOfClass(fantasyserver.fremde.entity.Klagewurz.class,
                new net.minecraft.world.phys.AABB(p).inflate(fantasyserver.fremde.entity.Klagewurz.ABSTAND)).isEmpty())
        {
            return null;
        }
        // Der Seelenschlinger kann nur im Seelensand schwimmen
        if (typ == fantasyserver.fremde.entity.FremdeEntities.SEELENSCHLINGER.get() && grund == MobSpawnType.EVENT
                && !fantasyserver.fremde.entity.Seelenschlinger.seelenboden(level, x, y, z))
        {
            return null;
        }
        // Der Glutsalamander lebt an der Lava
        if (typ == fantasyserver.fremde.entity.FremdeEntities.GLUTSALAMANDER.get() && grund == MobSpawnType.EVENT
                && !fantasyserver.fremde.entity.Glutsalamander.lavaInDerNaehe(level, p, fantasyserver.fremde.entity.Glutsalamander.LAVA_WEITE))
        {
            return null;
        }
        // Der Lindwurm braucht tiefes, offenes Wasser
        if (typ == fantasyserver.fremde.entity.FremdeEntities.LINDWURM.get() && grund == MobSpawnType.EVENT
                && !fantasyserver.fremde.entity.Lindwurm.spawnOrt(level, p))
        {
            return null;
        }
        // Der Seehals braucht einen grossen See oder breiten Fluss
        if (typ == fantasyserver.fremde.entity.FremdeEntities.SEEHALS.get() && grund == MobSpawnType.EVENT
                && !fantasyserver.fremde.entity.Seehals.spawnOrt(level, p))
        {
            return null;
        }
        final Entity e = typ.create(level);
        if (!(e instanceof Mob mob))
        {
            if (e != null) e.discard();
            Fremde.LOGGER.warn("Wesen der Fremde: {} ist kein Mob und kann nicht gespawnt werden", typ);
            return null;
        }
        mob.moveTo(x, y, z, level.getRandom().nextFloat() * 360f, 0f);
        EventHooks.finalizeMobSpawn(mob, level, level.getCurrentDifficultyAt(p), grund, null);
        Staerke.ringBonusAnwenden(mob, Ringe.ringWert(level, p));
        vorbereiten.accept(mob);
        level.addFreshEntityWithPassengers(mob);
        return mob;
    }
}
