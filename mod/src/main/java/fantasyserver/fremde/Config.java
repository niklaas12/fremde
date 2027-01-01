package fantasyserver.fremde;

import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;

/**
 * Startwerte laut docs/fremde/01-grundlagen.md, Abschnitt 14. Werte kommen mit den Meilensteinen dazu, die sie nutzen.
 */
public final class Config
{
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.IntValue RINGE_BREITE;
    public static final ModConfigSpec.ConfigValue<List<? extends Integer>> RINGE_GRENZEN;
    public static final ModConfigSpec.BooleanValue NETHER_AKTIV;
    public static final ModConfigSpec.ConfigValue<List<? extends Integer>> NETHER_GRENZEN;
    public static final ModConfigSpec.IntValue NETHER_CAP_SPIELER;
    public static final ModConfigSpec.IntValue NETHER_CAP_FEINDLICH;
    public static final ModConfigSpec.IntValue NETHER_CAP_GLOBAL;
    public static final ModConfigSpec.DoubleValue NETHER_ZIVIL_PUNKTE_VOLL;
    public static final ModConfigSpec.BooleanValue NETHER_HUND_NUR_RENNENDE;
    public static final ModConfigSpec.IntValue NETHER_KRAEHE_SUCHWEITE;
    public static final ModConfigSpec.BooleanValue END_AKTIV;
    public static final ModConfigSpec.ConfigValue<List<? extends Integer>> END_GRENZEN;
    public static final ModConfigSpec.IntValue END_CAP_SPIELER;
    public static final ModConfigSpec.IntValue END_CAP_FEINDLICH;
    public static final ModConfigSpec.IntValue END_CAP_GLOBAL;
    public static final ModConfigSpec.DoubleValue END_ZIVIL_PUNKTE_VOLL;
    public static final ModConfigSpec.ConfigValue<List<? extends Double>> RINGE_LEBEN;
    public static final ModConfigSpec.ConfigValue<List<? extends Double>> RINGE_SCHADEN;
    public static final ModConfigSpec.ConfigValue<List<? extends Double>> RINGE_HEIMAT;
    public static final ModConfigSpec.DoubleValue HAEUFIGKEIT_ABFALL;
    public static final ModConfigSpec.DoubleValue RAND_HAEUFIGKEIT;

    public static final ModConfigSpec.IntValue UNRUHE_REGION_CHUNKS;
    public static final ModConfigSpec.DoubleValue UNRUHE_PUNKTE_RUDEL;
    public static final ModConfigSpec.DoubleValue UNRUHE_PUNKTE_EINZEL;
    public static final ModConfigSpec.DoubleValue UNRUHE_PUNKTE_GROSS;
    public static final ModConfigSpec.DoubleValue UNRUHE_PUNKTE_PRO_BLOCK;
    public static final ModConfigSpec.DoubleValue UNRUHE_ABBAU_PRO_MINUTE;
    public static final ModConfigSpec.ConfigValue<List<? extends Double>> UNRUHE_FAKTOR_RING;
    public static final ModConfigSpec.DoubleValue UNRUHE_SCHONFRIST;
    public static final ModConfigSpec.DoubleValue UNRUHE_HALBWERTSZEIT;
    public static final ModConfigSpec.ConfigValue<List<? extends Integer>> UNRUHE_STUFEN;
    public static final ModConfigSpec.DoubleValue UNRUHE_ANTEIL_NACHBARN;
    public static final ModConfigSpec.DoubleValue UNRUHE_ANTEIL_FERN;

    public static final ModConfigSpec.DoubleValue ZIVIL_MAX_FRONT;
    public static final ModConfigSpec.DoubleValue ZIVIL_PUNKTE_VOLL;
    public static final ModConfigSpec.DoubleValue ZIVIL_KOLONIE_BASIS;
    public static final ModConfigSpec.DoubleValue ZIVIL_KOLONIE_PRO_LEVEL;

    public static final ModConfigSpec.IntValue SPAWNER_INTERVALL;
    public static final ModConfigSpec.IntValue SPAWNER_CAP_SPIELER;
    public static final ModConfigSpec.IntValue SPAWNER_CAP_GLOBAL;
    public static final ModConfigSpec.ConfigValue<List<? extends Double>> SPAWNER_CHANCEN;
    public static final ModConfigSpec.ConfigValue<List<? extends Double>> SPAWNER_FAKTOR_RING;
    public static final ModConfigSpec.DoubleValue SPAWNER_BELEBUNG;
    public static final ModConfigSpec.BooleanValue SPAWNER_HEIMAT;
    public static final ModConfigSpec.IntValue SPAWNER_ABSTAND_MIN;
    public static final ModConfigSpec.IntValue SPAWNER_ABSTAND_MAX;

    public static final ModConfigSpec.ConfigValue<List<? extends Double>> ELITE_CHANCEN;
    public static final ModConfigSpec.DoubleValue ELITE_FAKTOR_RING0;
    public static final ModConfigSpec.BooleanValue STUFEN_AKTIV;
    public static final ModConfigSpec.ConfigValue<List<? extends Double>> STUFEN_LEBEN;
    public static final ModConfigSpec.ConfigValue<List<? extends Double>> STUFEN_SCHADEN;
    public static final ModConfigSpec.ConfigValue<List<? extends Double>> FUERST_LEBEN;
    public static final ModConfigSpec.ConfigValue<List<? extends Double>> FUERST_SCHADEN;
    public static final ModConfigSpec.ConfigValue<List<? extends Double>> FUERST_RUESTUNGSDURCHSCHLAG;
    public static final ModConfigSpec.ConfigValue<List<? extends Double>> FUERST_SCHUTZDURCHSCHLAG;
    public static final ModConfigSpec.DoubleValue RIESENTOETER_BEZUG;
    public static final ModConfigSpec.ConfigValue<List<? extends Double>> ERST_LEBEN;
    public static final ModConfigSpec.ConfigValue<List<? extends Double>> ERST_SCHADEN;
    public static final ModConfigSpec.ConfigValue<List<? extends Double>> ERST_NACHSETZEN;
    public static final ModConfigSpec.ConfigValue<List<? extends Double>> ERST_PAUSEN;
    public static final ModConfigSpec.DoubleValue ERST_GRUPPE_LEBEN;
    public static final ModConfigSpec.DoubleValue ERST_GRUPPE_SCHADEN;
    public static final ModConfigSpec.BooleanValue BOSS_REGELN;
    public static final ModConfigSpec.ConfigValue<List<? extends Double>> BOSS_MINDEST_SEK;
    public static final ModConfigSpec.ConfigValue<List<? extends Double>> BOSS_MINDEST_TREFFER;
    public static final ModConfigSpec.ConfigValue<List<? extends Double>> BOSS_WUNDE;
    public static final ModConfigSpec.ConfigValue<List<? extends Double>> DRACHE_SCHUTZ_SPERRE;
    public static final ModConfigSpec.ConfigValue<List<? extends Double>> DRACHE_SCHUTZ_NACHWUCHS;
    public static final ModConfigSpec.DoubleValue BOSS_STEHEN_SEK;
    public static final ModConfigSpec.ConfigValue<List<? extends Double>> BOSS_STEHEN_SCHADEN;

    public static final ModConfigSpec.BooleanValue BEZIEHUNGEN;
    public static final ModConfigSpec.BooleanValue LEBENSWEISE;
    public static final ModConfigSpec.BooleanValue AUFRUHR;
    public static final ModConfigSpec.DoubleValue RUHE_SCHWELLE;
    public static final ModConfigSpec.DoubleValue RUHE_FEIND_PRO_GRAD;
    public static final ModConfigSpec.DoubleValue RUHE_FEIND_MIN;
    public static final ModConfigSpec.IntValue RUHE_CAP_FEINDLICH;

    public static final ModConfigSpec.DoubleValue RUECK_HALBWERTSZEIT;
    public static final ModConfigSpec.IntValue RUECK_RUDEL;
    public static final ModConfigSpec.IntValue RUECK_EINZEL;
    public static final ModConfigSpec.IntValue RUECK_GROSS;
    public static final ModConfigSpec.DoubleValue RUECK_FAKTOR_FRIEDLICH;

    public static final ModConfigSpec.IntValue VOGELSCHEUCHE_RADIUS;
    public static final ModConfigSpec.IntValue STROHWAECHTERKOPF_RADIUS;

    public static final ModConfigSpec.BooleanValue SELTEN_AKTIV;
    public static final ModConfigSpec.DoubleValue SELTEN_FAKTOR_VERBORGEN;
    public static final ModConfigSpec.DoubleValue SELTEN_FAKTOR_LEGENDEN;

    public static final ModConfigSpec.BooleanValue FUERSTEN_AKTIV;
    public static final ModConfigSpec.DoubleValue FUERSTEN_CHANCE;
    public static final ModConfigSpec.IntValue FUERSTEN_ABKLING;
    public static final ModConfigSpec.BooleanValue HORT_AKTIV;
    public static final ModConfigSpec.DoubleValue HORT_CHANCE;
    public static final ModConfigSpec.IntValue HORT_ABKLING;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> HORT_ORIGINS;

    /** Hoechste Stufe eines bezwungenen Drachen (docs/fremde/13-echte-drachen.md, Abschnitt 5). */
    public enum WildHoechstens
    {
        ERWACHSEN(fantasyserver.fremde.drache.Drachenstufe.ERWACHSEN), ALT(fantasyserver.fremde.drache.Drachenstufe.ALT);

        public final fantasyserver.fremde.drache.Drachenstufe stufe;

        WildHoechstens(final fantasyserver.fremde.drache.Drachenstufe stufe)
        {
            this.stufe = stufe;
        }
    }

    public static final ModConfigSpec.IntValue DRACHE_JE_SPIELER;
    public static final ModConfigSpec.EnumValue<WildHoechstens> DRACHE_WILD;
    public static final ModConfigSpec.BooleanValue DRACHE_FLIEGEN;
    public static final ModConfigSpec.DoubleValue DRACHE_LEBEN;
    public static final ModConfigSpec.DoubleValue DRACHE_SCHADEN;
    public static final ModConfigSpec.IntValue DRACHE_RUHE;

    public static final ModConfigSpec.BooleanValue FLUGBANN_AKTIV;
    public static final ModConfigSpec.BooleanValue FLUGBANN_GLEITFLUG;
    public static final ModConfigSpec.IntValue FLUGBANN_DAUER;
    public static final ModConfigSpec.IntValue FLUGBANN_FLUGZEIT;
    public static final ModConfigSpec.IntValue FLUGBANN_BODENZEIT;
    public static final ModConfigSpec.IntValue FLUGBANN_JAGDPAUSE;
    public static final ModConfigSpec.IntValue FLUGBANN_CAP_SPIELER;
    public static final ModConfigSpec.IntValue FLUGBANN_BANNFELD;
    public static final ModConfigSpec.DoubleValue HORST_CHANCE;
    public static final ModConfigSpec.IntValue HORST_CAP;
    public static final ModConfigSpec.IntValue HORST_PAUSE;
    public static final ModConfigSpec.BooleanValue RING_SCHRIFTZUG;

    public static final ModConfigSpec.DoubleValue BESTIARIUM_ABSTAND;
    public static final ModConfigSpec.IntValue BESTIARIUM_DAUER;
    public static final ModConfigSpec.DoubleValue BESTIARIUM_BLICK;
    public static final ModConfigSpec.DoubleValue BESTIARIUM_NAH;
    public static final ModConfigSpec.DoubleValue BESTIARIUM_FERNROHR;
    public static final ModConfigSpec.IntValue BESTIARIUM_BEOBACHTET_AB;
    public static final ModConfigSpec.IntValue BESTIARIUM_ERFORSCHT_AB;
    public static final ModConfigSpec.IntValue BESTIARIUM_JE_WESEN;
    public static final ModConfigSpec.IntValue BESTIARIUM_VERTRAUT_AB;
    public static final ModConfigSpec.ConfigValue<List<? extends Integer>> BESTIARIUM_ERLEGT;

    static
    {
        BUILDER.comment("Ringe um den Weltspawn (horizontale Distanz in Bloecken)").push("ringe");
        RINGE_BREITE = BUILDER
                .comment("Einheitliche Breite jedes Rings. Ring 0 reicht von 0 bis breite, Ring 4 beginnt bei 4 x breite.")
                .defineInRange("breite", 3000, 100, 1_000_000);
        RINGE_GRENZEN = BUILDER
                .comment("Optional: vier aufsteigende Grenzen (Beginn von Ring 1, 2, 3, 4). Leer = 'breite' gilt.")
                .defineListAllowEmpty("grenzen", List.of(), () -> 3000, o -> o instanceof Integer i && i > 0);
        // Bis 0.5.0 ein fester Wert je Ring (bonusProRing)
        RINGE_LEBEN = BUILDER
                .comment("Ringbonus auf das Leben am Spawnort (0,5 = +50 %): Beginn von Ring 0, 1, 2, 3, 4 und eine Ringbreite nach Beginn von Ring 4. Dazwischen steigt er gleichmaessig, im Heimatland gilt immer der erste Wert")
                .defineList("bonusLeben", List.of(0.0, 0.1, 0.3, 0.65, 1.1, 1.6), () -> 0.0, o -> o instanceof Double d && d >= 0 && d <= 100);
        RINGE_SCHADEN = BUILDER
                .comment("Ringbonus auf den Schaden, gleiche Reihenfolge")
                .defineList("bonusSchaden", List.of(0.0, 0.1, 0.25, 0.5, 0.8, 1.1), () -> 0.0, o -> o instanceof Double d && d >= 0 && d <= 100);
        RINGE_HEIMAT = BUILDER
                .comment("Welchen Anteil des Ringbonus ein Wesen bekommt, nach seinem Heimatring 0 bis 4: Wer von Haus aus weit draussen lebt, ist schon stark")
                .defineList("bonusAnteilHeimat", List.of(1.0, 1.0, 0.8, 0.65, 0.5), () -> 1.0, o -> o instanceof Double d && d >= 0 && d <= 1);
        BUILDER.pop();

        BUILDER.comment("Verbreitung der Wesen").push("wanderung");
        HAEUFIGKEIT_ABFALL = BUILDER
                .comment("Abfall der Haeufigkeit je Ring Abstand zum Heimatring (0,3 = je Ring 30 % weniger, multiplikativ)")
                .defineInRange("haeufigkeitAbfallProRing", 0.30, 0.0, 0.95);
        RAND_HAEUFIGKEIT = BUILDER
                .comment("Haeufigkeit einen Ring ueber die effektive Front hinaus (Rand)")
                .defineInRange("randHaeufigkeit", 0.03, 0.0, 1.0);
        BUILDER.pop();

        BUILDER.comment("Unruhe pro Region: steigt durch Taten (Wesen der Fremde toeten, Abbauen in der Wildnis), nie im Heimatland oder an bewohnten Orten. "
                + "Fuer Spieler unsichtbar, nur ueber /fremde status").push("unruhe");
        UNRUHE_REGION_CHUNKS = BUILDER
                .comment("Kantenlaenge einer Region in Chunks. Aenderungen gelten erst nach Neustart, bestehende Werte passen dann nicht mehr zu den Orten.")
                .worldRestart()
                .defineInRange("regionGroesseChunks", 8, 1, 64);
        UNRUHE_PUNKTE_RUDEL = BUILDER
                .comment("Punkte je getoetetem Rudelwesen in Ring 4 (Wertebereich der Unruhe 0 bis 100)")
                .defineInRange("punkteRudel", 2.0, 0.0, 100.0);
        UNRUHE_PUNKTE_EINZEL = BUILDER
                .comment("Punkte je getoetetem Einzelwesen in Ring 4")
                .defineInRange("punkteEinzel", 6.0, 0.0, 100.0);
        UNRUHE_PUNKTE_GROSS = BUILDER
                .comment("Punkte je getoetetem Grosswesen in Ring 4")
                .defineInRange("punkteGross", 12.0, 0.0, 100.0);
        UNRUHE_PUNKTE_PRO_BLOCK = BUILDER
                .comment("Punkte je abgebautem Block in Ring 4")
                .defineInRange("punkteProBlock", 0.01, 0.0, 10.0);
        UNRUHE_ABBAU_PRO_MINUTE = BUILDER
                .comment("Hoechstens so viele Punkte je Spieler und Minute durch Abbauen")
                .defineInRange("abbauMaxProMinute", 0.25, 0.0, 100.0);
        UNRUHE_FAKTOR_RING = BUILDER
                .comment("Faktor auf alle Punkte in Ring 1, 2, 3 und 4. Im Heimatland (Ring 0) steigt die Unruhe nie")
                .defineList("faktorProRing", List.of(0.4, 0.6, 0.8, 1.0), () -> 1.0, o -> o instanceof Double d && d >= 0 && d <= 100);
        UNRUHE_SCHONFRIST = BUILDER
                .comment("Spieltage nach der letzten Tat, in denen der Wert unveraendert bleibt")
                .defineInRange("schonfristTage", 1.0, 0.0, 365.0);
        UNRUHE_HALBWERTSZEIT = BUILDER
                .comment("Danach sinkt der Wert, in so vielen Spieltagen auf die Haelfte")
                .defineInRange("abklingHalbwertszeitTage", 3.0, 0.1, 3650.0);
        UNRUHE_STUFEN = BUILDER
                .comment("Beginn der Stufen Wachsam, Unruhig, Aufgewuehlt, Erwacht (aufsteigend)")
                .defineList("stufen", List.of(10, 30, 55, 80), () -> 50, o -> o instanceof Integer i && i > 0 && i <= 100);
        UNRUHE_ANTEIL_NACHBARN = BUILDER
                .comment("Anteil des Anstiegs, den jede der 8 Nachbarregionen abbekommt")
                .defineInRange("anteilAngrenzend", 0.5, 0.0, 1.0);
        UNRUHE_ANTEIL_FERN = BUILDER
                .comment("Anteil des Anstiegs, den jede der 16 Regionen dahinter abbekommt")
                .defineInRange("anteilDahinter", 0.2, 0.0, 1.0);
        BUILDER.pop();

        BUILDER.comment("Zivilisation (Bloecke aus data/*/fremde/zivilisation, MineColonies-Kolonien)").push("zivilisation");
        ZIVIL_MAX_FRONT = BUILDER
                .comment("Hoechste Bremse der Front in Ringen bei voller Zivilisation")
                .defineInRange("maxFrontBremse", 1.5, 0.0, 5.0);
        ZIVIL_PUNKTE_VOLL = BUILDER
                .comment("Punkte (nach abnehmendem Nutzen und Mischung), ab denen eine Region voll zivilisiert ist")
                .defineInRange("punkteFuerVoll", 60.0, 1.0, 10000.0);
        ZIVIL_KOLONIE_BASIS = BUILDER
                .comment("Zivilisation im Gebiet einer MineColonies-Kolonie ohne Rathauslevel")
                .defineInRange("kolonieBasis", 0.5, 0.0, 1.0);
        ZIVIL_KOLONIE_PRO_LEVEL = BUILDER
                .comment("Zusaetzlich je Rathauslevel")
                .defineInRange("kolonieProRathauslevel", 0.1, 0.0, 1.0);
        BUILDER.pop();

        BUILDER.comment("Eigener Spawner der Fremde (unabhaengig von den Vanilla-Spawns)").push("spawner");
        SPAWNER_INTERVALL = BUILDER
                .comment("Sekunden zwischen zwei Spawnversuchen je Spieler")
                .defineInRange("intervallSekunden", 10, 1, 600);
        SPAWNER_CAP_SPIELER = BUILDER
                .comment("Hoechstens so viele Wesen im Umkreis von 128 Bloecken um einen Spieler, je Ring mehr (faktorJeRing, halb gerechnet). An bewohnten Orten hoechstens 12")
                .defineInRange("wesenJeSpieler", 14, 0, 100);
        SPAWNER_CAP_GLOBAL = BUILDER
                .comment("Hoechstens so viele geladene Wesen in der Oberwelt")
                .defineInRange("wesenWeltweit", 160, 0, 1000);
        SPAWNER_CHANCEN = BUILDER
                .comment("Chance je Versuch nach Unruhe-Stufe: Still, Wachsam, Unruhig, Aufgewuehlt, Erwacht. An bewohnten Orten hoechstens 0,15 bis 0,54")
                .defineList("chanceNachUnruhe", List.of(0.35, 0.5, 0.7, 0.85, 1.0), () -> 0.5, o -> o instanceof Double d && d >= 0 && d <= 1);
        SPAWNER_FAKTOR_RING = BUILDER
                .comment("Faktor auf die Spawnchance in Ring 0, 1, 2, 3 und 4, in Oberwelt, Nether und End: Je weiter weg vom Heimatland, desto mehr lebt dort. "
                        + "Ueber 100 % Chance gibt es weitere Versuche. Die Obergrenzen wachsen halb so stark mit (Faktor 3 -> doppelt so viele). "
                        + "Gilt nicht an bewohnten Orten und nicht fuer Himmelsjaeger")
                .defineList("faktorJeRing", List.of(1.0, 1.1, 1.5, 2.1, 3.0), () -> 1.0, o -> o instanceof Double d && d >= 0 && d <= 10);
        SPAWNER_BELEBUNG = BUILDER
                .comment("Wesen leben schon in einer Gegend, wenn sie geladen wird: Anteil der Spawnchance, mit dem ein frisch geladener Chunk belebt wird. 0 = nie")
                .defineInRange("belebungBeimLaden", 0.17, 0.0, 1.0);
        SPAWNER_HEIMAT = BUILDER
                .comment("Jede Art hat ein Lieblingsbiom (Feld biome.heimat): Dort und ringsum kommt sie oefter vor, anderswo seltener, und wer sich verlaeuft, geht zurueck")
                .define("heimatbiome", true);
        SPAWNER_ABSTAND_MIN = BUILDER
                .comment("Mindestabstand zum naechsten Spieler beim Spawnen")
                .defineInRange("abstandMin", 24, 8, 128);
        SPAWNER_ABSTAND_MAX = BUILDER
                .comment("Hoechster Abstand zum Spieler beim Spawnen")
                .defineInRange("abstandMax", 48, 16, 128);
        BUILDER.pop();

        BUILDER.comment("Die Fremde im Nether: eigene Ringe um den Punkt unter dem Weltspawn, eigene Arten, eigene Unruhe").push("nether");
        NETHER_AKTIV = BUILDER
                .comment("Aus = im Nether gibt es weder Ringe noch Wesen der Fremde")
                .define("aktiv", true);
        NETHER_GRENZEN = BUILDER
                .comment("Beginn von Ring 1, 2, 3 und 4 in Netherbloecken, aufsteigend. Davor liegt die Schwelle, dort lebt nichts aus der Fremde")
                .defineList("ringGrenzen", List.of(500, 1500, 2500, 3500), () -> 500, o -> o instanceof Integer i && i > 0);
        NETHER_CAP_SPIELER = BUILDER
                .comment("Hoechstens so viele Wesen im Umkreis von 128 Bloecken um einen Spieler")
                .defineInRange("wesenJeSpieler", 10, 0, 100);
        NETHER_CAP_FEINDLICH = BUILDER
                .comment("Davon hoechstens so viele feindliche")
                .defineInRange("feindeJeSpieler", 4, 0, 100);
        NETHER_CAP_GLOBAL = BUILDER
                .comment("Hoechstens so viele geladene Wesen im ganzen Nether")
                .defineInRange("wesenGesamt", 80, 0, 1000);
        NETHER_ZIVIL_PUNKTE_VOLL = BUILDER
                .comment("Punkte, ab denen eine Region im Nether voll zivilisiert ist. Weniger als in der Oberwelt: Dort baut man kleiner")
                .defineInRange("zivilPunkteFuerVoll", 30.0, 1.0, 10000.0);
        NETHER_HUND_NUR_RENNENDE = BUILDER
                .comment("Kettenhunde greifen nur an, wer rennt, reitet, gleitet oder zuschlaegt. false: Sie greifen jeden an, den sie bemerken")
                .define("kettenhundJagtNurRennende", true);
        NETHER_KRAEHE_SUCHWEITE = BUILDER
                .comment("So viele Felder rundum kennt eine Pechkraehe die Festungen und Bastionen, ein Feld ist etwa 430 Bloecke breit. 0: nur im eigenen")
                .defineInRange("kraeheSuchweite", 1, 0, 3);
        BUILDER.pop();

        BUILDER.comment("Die Fremde im End: eigene Ringe um die Dracheninsel, eigene Arten, eigene Unruhe").push("end");
        END_AKTIV = BUILDER
                .comment("Aus = im End gibt es weder Ringe noch Wesen der Fremde")
                .define("aktiv", true);
        END_GRENZEN = BUILDER
                .comment("Beginn von Ring 1, 2, 3 und 4 in Bloecken ab der Mitte der Dracheninsel, aufsteigend. Auf der Dracheninsel lebt nichts aus der Fremde")
                .defineList("ringGrenzen", List.of(1000, 4000, 7000, 10000), () -> 1000, o -> o instanceof Integer i && i > 0);
        END_CAP_SPIELER = BUILDER
                .comment("Hoechstens so viele Wesen im Umkreis von 128 Bloecken um einen Spieler")
                .defineInRange("wesenJeSpieler", 10, 0, 100);
        END_CAP_FEINDLICH = BUILDER
                .comment("Davon hoechstens so viele feindliche")
                .defineInRange("feindeJeSpieler", 4, 0, 100);
        END_CAP_GLOBAL = BUILDER
                .comment("Hoechstens so viele geladene Wesen im ganzen End")
                .defineInRange("wesenGesamt", 80, 0, 1000);
        END_ZIVIL_PUNKTE_VOLL = BUILDER
                .comment("Punkte, ab denen eine Region im End voll zivilisiert ist")
                .defineInRange("zivilPunkteFuerVoll", 30.0, 1.0, 10000.0);
        BUILDER.pop();

        BUILDER.comment("Eliten ueber Apotheosis (nur wenn Apotheosis installiert ist und das Wesen ein 'elite' im Datapack hat)").push("eliten");
        ELITE_CHANCEN = BUILDER
                .comment("Chance je Spawn eines feindlichen oder neutralen Wesens nach Unruhe-Stufe: Still, Wachsam, Unruhig, Aufgewuehlt, Erwacht")
                .defineList("chanceProStufe", List.of(0.0, 0.0, 0.03, 0.06, 0.10), () -> 0.0, o -> o instanceof Double d && d >= 0 && d <= 1);
        ELITE_FAKTOR_RING0 = BUILDER
                .comment("Faktor auf die Elite-Chance im Heimatland (Ring 0)")
                .defineInRange("faktorRing0", 0.5, 0.0, 1.0);
        BUILDER.pop();

        BUILDER.comment("Apotheosis World Tiers: Staerke nach der Welt-Stufe des naechsten Spielers (Haven, Frontier, Ascent, Summit, Pinnacle). "
                + "Gilt nur mit Apotheosis. Ruestung, Schadensminderung und Durchschlag aller Monster liefert Apotheosis selbst.").push("weltstufen");
        STUFEN_AKTIV = BUILDER
                .comment("Feindliche und neutrale Wesen und Fuersten skalieren mit der Welt-Stufe")
                .define("aktiv", true);
        STUFEN_LEBEN = BUILDER
                .comment("Feindliche und neutrale Wesen: Zuschlag auf das Leben je Stufe (0,5 = +50 %), Reihenfolge Haven bis Pinnacle")
                .defineList("lebenZuschlag", List.of(0.0, 0.25, 0.6, 1.2, 2.5), () -> 0.0, o -> o instanceof Double d && d >= 0 && d <= 100);
        STUFEN_SCHADEN = BUILDER
                .comment("Feindliche und neutrale Wesen: Zuschlag auf den Schaden je Stufe")
                .defineList("schadenZuschlag", List.of(0.0, 0.15, 0.35, 0.7, 1.2), () -> 0.0, o -> o instanceof Double d && d >= 0 && d <= 100);
        FUERST_LEBEN = BUILDER
                .comment("Fremdfuersten: Vielfaches des Grundlebens je Stufe (45 = 45-fach, bei 300 Leben also 13500 auf Pinnacle)")
                .defineList("fuerstLebenFaktor", List.of(1.0, 3.0, 8.0, 20.0, 45.0), () -> 1.0, o -> o instanceof Double d && d >= 1 && d <= 1000);
        FUERST_SCHADEN = BUILDER
                .comment("Fremdfuersten: Vielfaches des Grundschadens je Stufe (gilt auch fuer ihre Faehigkeiten)")
                .defineList("fuerstSchadenFaktor", List.of(1.0, 1.5, 2.5, 4.0, 7.0), () -> 1.0, o -> o instanceof Double d && d >= 1 && d <= 1000);
        FUERST_RUESTUNGSDURCHSCHLAG = BUILDER
                .comment("Fremdfuersten: zusaetzlicher Ruestungsdurchschlag (Apothic Attributes, armor_pierce) je Stufe, zusaetzlich zu dem von Apotheosis")
                .defineList("fuerstRuestungsdurchschlag", List.of(0.0, 0.0, 5.0, 10.0, 15.0), () -> 0.0, o -> o instanceof Double d && d >= 0 && d <= 1000);
        FUERST_SCHUTZDURCHSCHLAG = BUILDER
                .comment("Fremdfuersten: zusaetzlicher Schutzdurchschlag (Apothic Attributes, prot_pierce) je Stufe")
                .defineList("fuerstSchutzdurchschlag", List.of(0.0, 0.0, 0.0, 5.0, 10.0), () -> 0.0, o -> o instanceof Double d && d >= 0 && d <= 1000);
        RIESENTOETER_BEZUG = BUILDER
                .comment("Current HP Damage (Apothic Attributes, z. B. Affix Riesentoeter) richtet sich bei Wesen der Fremde hoechstens nach so viel Leben. 0 = kein Deckel")
                .defineInRange("currentHpDeckel", 100.0, 0.0, 1000000.0);
        BUILDER.pop();

        BUILDER.comment("Erstgeborene Drachen: 90 % der Bosse aus dem Mod Kataklysmen. Die Listen gelten je Welt-Stufe (Haven bis Pinnacle)").push("erstgeborene");
        ERST_LEBEN = BUILDER
                .comment("Vielfaches des Grundlebens (2230) je Stufe")
                .defineList("lebenFaktor", List.of(1.0, 2.43, 6.5, 16.1, 36.3), () -> 1.0, o -> o instanceof Double d && d >= 1 && d <= 1000);
        ERST_SCHADEN = BUILDER
                .comment("Vielfaches des Grundschadens (35) je Stufe, gilt auch fuer Faehigkeiten")
                .defineList("schadenFaktor", List.of(1.0, 1.4, 2.3, 3.7, 6.4), () -> 1.0, o -> o instanceof Double d && d >= 1 && d <= 1000);
        ERST_NACHSETZEN = BUILDER
                .comment("Nachsetzen: So oft (Sekunden) schlagen zusaetzlich drei weisse Kreise bei den Spielern ein. 0 = nie")
                .defineList("nachsetzenSekunden", List.of(0.0, 11.0, 9.0, 7.8, 6.7), () -> 0.0, o -> o instanceof Double d && d >= 0 && d <= 600);
        ERST_PAUSEN = BUILDER
                .comment("Pausen vor dem naechsten Odem, Schwanzhieb und Sturzflug: 1 = normal, 0.5 = halb so lang")
                .defineList("pausenFaktor", List.of(1.0, 0.96, 0.81, 0.7, 0.59), () -> 1.0, o -> o instanceof Double d && d >= 0.1 && d <= 10);
        ERST_GRUPPE_LEBEN = BUILDER
                .comment("Mehr Leben je weiterem Mitkaempfer (0.675 = 67,5 %), ab dem sechsten zwei Drittel davon")
                .defineInRange("lebenJeSpieler", 0.675, 0.0, 10.0);
        ERST_GRUPPE_SCHADEN = BUILDER
                .comment("Mehr Schaden je weiterem Mitkaempfer, hoechstens das Doppelte")
                .defineInRange("schadenJeSpieler", 0.09, 0.0, 10.0);
        BUILDER.pop();

        BUILDER.comment("Bossregeln gegen sehr starke Ausruestung, wie im Mod Kataklysmen. Die Listen gelten je Welt-Stufe (Haven bis Pinnacle) fuer den "
                + "Koenig in Gelb. Andere bekommen einen Teil davon: Erstgeborene 90 %, Fremdfuersten die Haelfte.").push("bossregeln");
        BOSS_REGELN = BUILDER
                .comment("Alle Regeln dieses Abschnitts, auch der Schutz vor Effekten, die ohne Treffer toeten (Affix Executing)")
                .define("aktiv", true);
        BOSS_MINDEST_SEK = BUILDER
                .comment("So viele Sekunden haelt sein Leben wenigstens, egal wie stark die Gruppe ist. 0 = keine Grenze")
                .defineList("mindestSekunden", List.of(90.0, 105.0, 120.0, 135.0, 150.0), () -> 0.0, o -> o instanceof Double d && d >= 0 && d <= 3600);
        BOSS_MINDEST_TREFFER = BUILDER
                .comment("Ein voller Treffer nimmt wenigstens diesen Anteil am Leben des Spielers, ein schwaecherer entsprechend weniger. Ausgewichenes und Geblocktes nimmt nichts")
                .defineList("mindestTreffer", List.of(0.0, 0.03, 0.06, 0.1, 0.15), () -> 0.0, o -> o instanceof Double d && d >= 0 && d <= 1);
        BOSS_WUNDE = BUILDER
                .comment("Wunde: Vier Sekunden nach einem Treffer kommt je Sekunde hoechstens dieser Anteil am Leben zurueck, Schutzherzen eingeschlossen. 1 = ohne Grenze")
                .defineList("wundHeilung", List.of(1.0, 0.4, 0.15, 0.06, 0.03), () -> 1.0, o -> o instanceof Double d && d >= 0 && d <= 1);
        DRACHE_SCHUTZ_SPERRE = BUILDER
                .comment("Nur wilde Drachen: So viele Sekunden kommen nach jedem ihrer Treffer gar keine Schutzherzen dazu. Was noch da ist, bleibt. Mal dem Anteil der Drachenstufe (jung 25 %, erstgeboren 90 %)")
                .defineList("drachenSchutzherzenSperreSek", List.of(0.0, 6.0, 10.0, 15.0, 20.0), () -> 0.0, o -> o instanceof Double d && d >= 0 && d <= 600);
        DRACHE_SCHUTZ_NACHWUCHS = BUILDER
                .comment("Nur wilde Drachen: Danach wachsen Schutzherzen bis zum Ende des Kampfs hoechstens so schnell nach, als Anteil am Leben je Sekunde, geteilt durch den Anteil der Drachenstufe. 1 = ohne Grenze")
                .defineList("drachenSchutzherzenNachwuchs", List.of(1.0, 0.04, 0.02, 0.01, 0.005), () -> 1.0, o -> o instanceof Double d && d >= 0 && d <= 1);
        BOSS_STEHEN_SEK = BUILDER
                .comment("Wer im Kampf so viele Sekunden auf einem Fleck bleibt, bekommt dort einen Einschlag ab (roter Kreis, gut eine Sekunde vorher). 0 = nie")
                .defineInRange("stehenSekunden", 3.0, 0.0, 60.0);
        BOSS_STEHEN_SCHADEN = BUILDER
                .comment("Schaden dieses Einschlags als Anteil am Leben des Spielers, Ruestung hilft nicht. Jeder weitere in Folge ist um die Haelfte staerker")
                .defineList("stehenSchaden", List.of(0.1, 0.12, 0.15, 0.18, 0.2), () -> 0.0, o -> o instanceof Double d && d >= 0 && d <= 1);
        BUILDER.pop();

        BUILDER.comment("Ruhe fuer Bauende: Zivilisation schuetzt vor feindlichen Wesen, dort steigt die Unruhe nie").push("ruhe");
        BEZIEHUNGEN = BUILDER
                .comment("Die Wesen der Fremde jagen, bekaempfen und besuchen einander (Entity-Tags fremde:beute/..., rivalen/..., freunde/...)")
                .define("beziehungen", true);
        LEBENSWEISE = BUILDER
                .comment("Die Wesen haben einen Alltag: Sie grasen, trinken, schlafen, liegen in der Sonne und bleiben bei ihrer Herde (Tags fremde:lebensweise/..., fremde:futter/von/...)")
                .define("lebensweise", true);
        AUFRUHR = BUILDER
                .comment("Im Ausbruch eines Kataklysmus verhalten sich die Wesen anders: Die passenden werden schneller, angriffslustig und ziehen zum Spawn, die uebrigen verkriechen sich")
                .define("aufruhrImKataklysmus", true);
        RUHE_SCHWELLE = BUILDER
                .comment("Ab diesem Zivilisationsgrad gilt ein Ort als bewohnt: keine Eliten, keine feindlichen Wesen bei Licht, die Unruhe steigt nicht")
                .defineInRange("bewohntAb", 0.3, 0.0, 1.0);
        RUHE_FEIND_PRO_GRAD = BUILDER
                .comment("Feindliche Spawns werden je Zivilisationsgrad seltener: Anteil = 1 - Grad x Wert (1,5: Grad 0,3 -> 55 %, Grad 0,6 -> Minimum)")
                .defineInRange("feindAbschlagProGrad", 1.5, 0.0, 10.0);
        RUHE_FEIND_MIN = BUILDER
                .comment("Mindestanteil feindlicher Spawns in voller Zivilisation")
                .defineInRange("feindMinimum", 0.1, 0.0, 1.0);
        RUHE_CAP_FEINDLICH = BUILDER
                .comment("Hoechstens so viele feindliche Wesen im Umkreis von 128 Bloecken um einen Spieler (Teil von wesenJeSpieler), je Ring mehr wie dort, an bewohnten Orten hoechstens 4")
                .defineInRange("feindeJeSpieler", 7, 0, 100);
        BUILDER.pop();

        BUILDER.comment("Zurueckdraengen: Kills im vordersten Ring schieben die Front eines Wesens nach aussen").push("rueckdraengen");
        RUECK_HALBWERTSZEIT = BUILDER
                .comment("Halbwertszeit der Kill-Zaehler in Spieltagen")
                .defineInRange("halbwertszeitTage", 30.0, 0.5, 3650.0);
        RUECK_RUDEL = BUILDER
                .comment("Kills fuer Rudelwesen (Datapack-Feld rueckdraengen_kills ueberschreibt)")
                .defineInRange("schwelleRudel", 60, 1, 100_000);
        RUECK_EINZEL = BUILDER
                .comment("Kills fuer Einzelwesen")
                .defineInRange("schwelleEinzel", 30, 1, 100_000);
        RUECK_GROSS = BUILDER
                .comment("Kills fuer Grosswesen und Fremdfuersten")
                .defineInRange("schwelleGross", 8, 1, 100_000);
        RUECK_FAKTOR_FRIEDLICH = BUILDER
                .comment("Faktor auf die Schwelle fuer neutrale und passive Wesen")
                .defineInRange("faktorNeutralPassiv", 2.0, 1.0, 100.0);
        BUILDER.pop();

        BUILDER.comment("Aschkraehen und Vogelscheuchen").push("kraehen");
        VOGELSCHEUCHE_RADIUS = BUILDER
                .comment("Im Umkreis von so vielen Bloecken um eine Vogelscheuche picken Aschkraehen nicht an Feldern")
                .defineInRange("vogelscheucheRadius", 16, 1, 64);
        STROHWAECHTERKOPF_RADIUS = BUILDER
                .comment("Umkreis eines Strohwaechterkopfs in Bloecken: keine gepickten Felder und keine Aschkraehen-Spawns")
                .defineInRange("strohwaechterkopfRadius", 48, 1, 128);
        BUILDER.pop();

        BUILDER.comment("Seltene Arten (docs/fremde/03-bestiarium.md, Abschnitt 2). Varianten stehen in den Wesen-Dateien.").push("selten");
        SELTEN_AKTIV = BUILDER
                .comment("Verborgene und legendaere Arten spawnen")
                .define("aktiv", true);
        SELTEN_FAKTOR_VERBORGEN = BUILDER
                .comment("Faktor auf die Chance aller verborgenen Arten (1 = Werte aus dem Datapack)")
                .defineInRange("faktorVerborgen", 1.0, 0.0, 100.0);
        SELTEN_FAKTOR_LEGENDEN = BUILDER
                .comment("Faktor auf die Tageschance aller legendaeren Arten (1 = Werte aus dem Datapack)")
                .defineInRange("faktorLegenden", 1.0, 0.0, 100.0);
        BUILDER.pop();

        BUILDER.push("anzeige");
        RING_SCHRIFTZUG = BUILDER
                .comment("Wer einen Ring betritt, sieht dessen Namen gross auf dem Bildschirm")
                .define("ringSchriftzug", true);
        BUILDER.pop();

        BUILDER.comment("Flugbann und Himmelsjaeger (docs/fremde/06-flugbann.md). Ring 0 und bewohnte Orte bleiben immer frei.").push("flugbann");
        FLUGBANN_AKTIV = BUILDER
                .comment("Himmelsjaeger jagen Fliegende, ihre Treffer geben Flugbann")
                .define("aktiv", true);
        FLUGBANN_GLEITFLUG = BUILDER
                .comment("Auch Gleitflug (Elytra, Engelsfluegel aus Iron's Spellbooks) zaehlt als Fliegen und wird gebannt")
                .define("gleitflug", true);
        FLUGBANN_DAUER = BUILDER
                .comment("Dauer des Flugbanns je Treffer in Sekunden (weitere Treffer verlaengern ihn, hoechstens auf das Vierfache)")
                .defineInRange("dauerSekunden", 15, 1, 600);
        FLUGBANN_FLUGZEIT = BUILDER
                .comment("So viele Sekunden Flug (Ring 1 und weiter, ausserhalb bewohnter Orte), bis Himmelsjaeger auftauchen koennen")
                .defineInRange("flugzeitSekunden", 60, 0, 3600);
        FLUGBANN_JAGDPAUSE = BUILDER
                .comment("Nach einer Jagd tauchen so viele Sekunden lang keine neuen Himmelsjaeger auf")
                .defineInRange("jagdpauseSekunden", 300, 0, 7200);
        FLUGBANN_BODENZEIT = BUILDER
                .comment("Nach so vielen Sekunden ohne Flug beginnt die Flugzeit wieder bei 0")
                .defineInRange("bodenzeitReset", 30, 1, 3600);
        FLUGBANN_CAP_SPIELER = BUILDER
                .comment("Hoechstens so viele Himmelsjaeger im Umkreis von 128 Bloecken um einen Spieler (zaehlen nicht zu den uebrigen Caps)")
                .defineInRange("hoechstensJaeger", 2, 0, 20);
        FLUGBANN_BANNFELD = BUILDER
                .comment("Radius des Bannfelds um einen Wolkenrochen in Bloecken: Wer darin fliegt, verliert den Flug")
                .defineInRange("bannfeldRadius", 24, 1, 64);
        HORST_CHANCE = BUILDER
                .comment("Chance je Versuch (alle 10 Sekunden je Spieler, ausserhalb des Heimatlands), dass in der Umgebung ein Greifenhorst entsteht")
                .defineInRange("horstChanceJeVersuch", 0.15, 0.0, 1.0);
        HORST_CAP = BUILDER
                .comment("Hoechstens so viele Greifenhorste im Umkreis von 128 Bloecken um einen Spieler")
                .defineInRange("horsteProSpieler", 3, 0, 20);
        HORST_PAUSE = BUILDER
                .comment("So viele Minuten entsteht im Umkreis von 128 Bloecken kein neuer Greifenhorst, nachdem dort ein Vogel getoetet oder ein Horst zerstoert wurde")
                .defineInRange("horstPauseMinuten", 20, 0, 1440);
        BUILDER.pop();

        BUILDER.comment("Fremdfuersten: Minibosse in erwachten Regionen von Ring 4").push("fuersten");
        FUERSTEN_AKTIV = BUILDER
                .comment("Ob Fremdfuersten von selbst erscheinen")
                .define("aktiv", true);
        FUERSTEN_CHANCE = BUILDER
                .comment("Chance je Spieler und Durchgang (spawner.intervall), wenn alle Bedingungen erfuellt sind")
                .defineInRange("chance", 0.05, 0.0, 1.0);
        FUERSTEN_ABKLING = BUILDER
                .comment("So viele Spieltage erscheint in einer Region kein Fuerst mehr, nachdem dort einer besiegt wurde")
                .defineInRange("abklingTage", 10, 0, 10_000);
        BUILDER.pop();

        BUILDER.comment("Drachenhorte: echte Drachen in grossen Hoehlen unter Bergen, in erwachten Regionen von Ring 4").push("drachenhort");
        HORT_AKTIV = BUILDER
                .comment("Ob Drachenhorte von selbst entstehen")
                .define("aktiv", true);
        HORT_CHANCE = BUILDER
                .comment("Chance je Spieler und Durchgang (spawner.intervall), dass eine Hoehle gesucht wird, wenn alle Bedingungen erfuellt sind")
                .defineInRange("chance", 0.05, 0.0, 1.0);
        HORT_ABKLING = BUILDER
                .comment("So viele Spieltage entsteht in einer Region kein neuer Hort, nachdem dort ein Drache gefallen ist")
                .defineInRange("abklingTage", 30, 0, 10_000);
        HORT_ORIGINS = BUILDER
                .comment("NeoOrigins: Wer eine dieser Herkuenfte hat, wird von Schupplingen und Hortwaechtern nicht angegriffen, und der Drache wacht fuer ihn nur bei Diebstahl oder einem Schlag auf")
                .defineListAllowEmpty("drachenHerkuenfte", List.of("neoorigins:draconic", "neoorigins:sea_dragon", "neoorigins:cave_dragon", "neoorigins:forest_dragon"),
                        () -> "neoorigins:draconic", o -> o instanceof String s && net.minecraft.resources.ResourceLocation.tryParse(s) != null);
        BUILDER.pop();

        BUILDER.comment("Eigene Drachen: aus dem Ei oder bezwungen (docs/fremde/13-echte-drachen.md)").push("eigeneDrachen");
        DRACHE_JE_SPIELER = BUILDER
                .comment("So viele echte Drachen darf ein Spieler zugleich haben, ruhende eingeschlossen. 0 = beliebig viele")
                // Bis 0.5.0 hiess der Wert jeSpieler und stand auf 1. Der neue Name laesst die alte 1 in bestehenden Dateien verfallen
                .defineInRange("hoechstensJeSpieler", 0, 0, 1000);
        DRACHE_WILD = BUILDER
                .comment("Hoechste Stufe eines bezwungenen Drachen. Drachen aus dem Ei haben diese Grenze nicht")
                .defineEnum("wildHoechstens", WildHoechstens.ALT);
        DRACHE_FLIEGEN = BUILDER
                .comment("Ob Drachen mit Reiter wirklich fliegen. Aus: Sie gleiten nur von Hoehen herab")
                .define("fliegen", true);
        DRACHE_LEBEN = BUILDER
                .comment("Leben des eigenen Drachen als Anteil eines wilden derselben Stufe")
                .defineInRange("lebenAnteil", 0.3334, 0.01, 10.0);
        DRACHE_SCHADEN = BUILDER
                .comment("Schaden des eigenen Drachen als Anteil eines wilden derselben Stufe")
                .defineInRange("schadenAnteil", 0.5, 0.01, 10.0);
        DRACHE_RUHE = BUILDER
                .comment("So viele Spieltage ruht ein gefallener Drache, bevor er zurueckkehrt")
                .defineInRange("ruheTage", 5, 0, 1000);
        BUILDER.pop();

        BUILDER.comment("Bestiarium: was Ansehen, Beobachten, Erlegen und Zaehmen verraten").push("bestiarium");
        BESTIARIUM_ABSTAND = BUILDER
                .comment("Hoechstens so viele Bloecke darf das Wesen entfernt sein (Sichtlinie noetig)")
                .defineInRange("fundAbstand", 8.0, 1.0, 64.0);
        BESTIARIUM_DAUER = BUILDER
                .comment("So viele Ticks muss das Wesen ununterbrochen in der Naehe sein (20 = 1 Sekunde)")
                .defineInRange("fundDauerTicks", 20, 0, 1200);
        BESTIARIUM_BLICK = BUILDER
                .comment("So weit weg genuegt es auch, das Wesen anzusehen, um es zu sichten")
                .defineInRange("blickAbstand", 24.0, 1.0, 64.0);
        BESTIARIUM_NAH = BUILDER
                .comment("Beobachten aus der Naehe: hoechstens so viele Bloecke entfernt, den Blick auf dem Wesen")
                .defineInRange("beobachtenNah", 12.0, 1.0, 64.0);
        BESTIARIUM_FERNROHR = BUILDER
                .comment("Sichten und Beobachten durchs Fernrohr: hoechstens so viele Bloecke entfernt")
                .defineInRange("beobachtenFernrohr", 96.0, 1.0, 128.0);
        BESTIARIUM_BEOBACHTET_AB = BUILDER
                .comment("So viele Sekunden muss man eine Art insgesamt beobachten, bis Lebensraum und Notizen bekannt sind")
                .defineInRange("beobachtetAbSekunden", 10, 1, 3600);
        BESTIARIUM_ERFORSCHT_AB = BUILDER
                .comment("So viele Sekunden, bis auch bekannt ist, wie man mit ihr umgeht")
                .defineInRange("erforschtAbSekunden", 60, 1, 36000);
        BESTIARIUM_JE_WESEN = BUILDER
                .comment("Ein einzelnes Wesen bringt hoechstens so viele Sekunden, dann braucht es ein anderes. Gilt nicht fuer seltene Arten, Fuersten und Wesen ausserhalb der Stufen")
                .defineInRange("hoechstensSekundenJeWesen", 30, 1, 36000);
        BESTIARIUM_VERTRAUT_AB = BUILDER
                .comment("So viele Sekunden muss ein eigenes, gezaehmtes Wesen in der Naehe sein, bis man mit der Art vertraut ist und alles ueber sie weiss")
                .defineInRange("vertrautAbSekunden", 600, 1, 360000);
        BESTIARIUM_ERLEGT = BUILDER
                .comment("So viele muss man erlegen, bis der Koerperbau bekannt ist: Rudelwesen, Einzelwesen, Grosswesen, Kryptiden. Bei seltenen Arten, Fuersten und Wesen ausserhalb der Stufen reicht eines")
                .defineList("koerperbauAbErlegten", List.of(6, 4, 2, 2), () -> 1, o -> o instanceof Integer i && i >= 1 && i <= 1000);
        BUILDER.pop();
    }

    public static final ModConfigSpec SPEC = BUILDER.build();

    private Config()
    {
    }

    /**
     * Die vier Ringgrenzen (Beginn von Ring 1 bis 4). Ungueltige Listen fallen auf die einheitliche Breite zurueck.
     */
    public static int[] ringGrenzen()
    {
        final List<? extends Integer> liste = RINGE_GRENZEN.get();
        if (liste.size() == 4)
        {
            final int[] g = liste.stream().mapToInt(Integer::intValue).toArray();
            if (g[0] < g[1] && g[1] < g[2] && g[2] < g[3])
            {
                return g;
            }
            Fremde.LOGGER.warn("ringe.grenzen ist nicht aufsteigend, es gilt ringe.breite");
        }
        else if (!liste.isEmpty())
        {
            Fremde.LOGGER.warn("ringe.grenzen braucht genau 4 Werte, es gilt ringe.breite");
        }
        final int b = RINGE_BREITE.get();
        return new int[] {b, 2 * b, 3 * b, 4 * b};
    }

    /** Die vier Ringgrenzen im Nether. Ungueltige Listen fallen auf die Startwerte zurueck. */
    public static int[] netherGrenzen()
    {
        return grenzen(NETHER_GRENZEN, "nether");
    }

    /** Die vier Ringgrenzen im End. Ungueltige Listen fallen auf die Startwerte zurueck. */
    public static int[] endGrenzen()
    {
        return grenzen(END_GRENZEN, "end");
    }

    private static int[] grenzen(final ModConfigSpec.ConfigValue<List<? extends Integer>> wert, final String welt)
    {
        final int[] g = wert.get().stream().mapToInt(Integer::intValue).toArray();
        if (g.length == 4 && g[0] < g[1] && g[1] < g[2] && g[2] < g[3])
        {
            return g;
        }
        Fremde.LOGGER.warn("{}.ringGrenzen braucht genau 4 aufsteigende Werte, es gelten die Startwerte", welt);
        return wert.getDefault().stream().mapToInt(Integer::intValue).toArray();
    }
}
