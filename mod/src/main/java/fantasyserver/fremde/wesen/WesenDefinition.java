package fantasyserver.fremde.wesen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import fantasyserver.fremde.unruhe.Stufe;
import fantasyserver.fremde.welt.Welt;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Ein Wesen aus dem Datapack: data/&lt;namespace&gt;/fremde/wesen/&lt;name&gt;.json
 * (Format: docs/fremde/01-grundlagen.md, Abschnitt 13; Werte: docs/fremde/02-wesen.md).
 *
 * @param id     Dateiname als ID, z. B. fremde:moosbock
 * @param entity Entity-Typ, der gespawnt wird (Feld "wesen", Standard = id)
 */
public record WesenDefinition(ResourceLocation id, ResourceLocation entity, Daten daten)
{
    public static final Set<String> TYPEN = Set.of("rudel", "einzel", "gross", "fuerst");
    public static final Set<String> VERHALTEN = Set.of("feindlich", "neutral", "passiv");
    public static final List<String> SAISONS = List.of("fruehling", "sommer", "herbst", "winter");
    /** Ids der Kataklysmen (Mod Kataklysmen), Schluessel fuer {@code vorstoss.kataklysmus}. */
    public static final List<String> KATAKLYSMEN = List.of("ewiger_winter", "aschesommer", "sturmfront", "wucherung", "ewige_nacht");
    public static final Set<String> ORTE = Set.of("untergrund", "tiefer_untergrund", "wasser", "see", "hoehlensee", "hoehle", "himmel", "wolken", "ereignis", "lavaufer", "lavasee", "leere");
    /** In {@code orte_saison}, und in {@code orte} nur neben "himmel" (Schwingdrache): Oberflaeche. Sonst gilt sie bei {@code orte} immer ueber die Biome. */
    public static final String OBERFLAECHE = "oberflaeche";
    public static final Set<String> LICHT = Set.of("dunkel", "hell", "egal");
    public static final Set<String> TAGESZEIT = Set.of("tag", "nacht", "immer", "daemmerung");

    public int heimatring()
    {
        return daten.heimatring();
    }

    public int wanderzeit()
    {
        return daten.wanderzeit();
    }

    /** Ausserhalb der Stufen (Aberrationen, Jenseitige): kein Heimatring, keine Wanderung, eigener Einbruch. */
    public boolean ausserhalb()
    {
        return daten.einbruch().isPresent();
    }

    public int grenze()
    {
        return daten.grenze();
    }

    /** Die Welt, in der die Art lebt. */
    public Welt welt()
    {
        final Welt w = Welt.mitSchluessel(daten.welt());
        return w == null ? Welt.OBERWELT : w;
    }

    /**
     * Orte, an denen das Wesen in dieser Jahreszeit vorkommt: die Liste aus {@code orte_saison}, falls es fuer die
     * Jahreszeit eine gibt, sonst {@code orte}. Eine Saisonliste ersetzt alles: Die Oberflaeche gilt dann nur, wenn
     * "oberflaeche" darin steht (Aschbaer: im Winter nur schlafend im Untergrund).
     */
    public List<String> orteIn(final String saison)
    {
        if (saison != null && daten.orteSaison().containsKey(saison))
        {
            return daten.orteSaison().get(saison);
        }
        return daten.orte();
    }

    /** Ob in dieser Jahreszeit eine Saisonliste der Orte gilt (dann nur diese Orte, siehe {@link #orteIn}). */
    public boolean nurSaisonOrte(final String saison)
    {
        return saison != null && daten.orteSaison().containsKey(saison);
    }

    /**
     * Prueft die Regeln, die der Codec nicht abdeckt.
     *
     * @return Liste der Fehler, leer wenn gueltig
     */
    public List<String> pruefe()
    {
        final List<String> fehler = new ArrayList<>();
        final Daten d = daten;
        if (!TYPEN.contains(d.typ())) fehler.add("typ '" + d.typ() + "' unbekannt, erlaubt: " + TYPEN);
        if (!VERHALTEN.contains(d.verhalten())) fehler.add("verhalten '" + d.verhalten() + "' unbekannt, erlaubt: " + VERHALTEN);
        if (d.heimatring() < 0 || d.heimatring() > 4) fehler.add("heimatring muss 0 bis 4 sein");
        if (d.grenze() < 0 || d.grenze() > d.heimatring()) fehler.add("grenze muss zwischen 0 und heimatring liegen");
        if (d.wanderzeit() < 0) fehler.add("wanderzeit darf nicht negativ sein (0 = wandert nicht)");
        d.aktiv().stream().filter(s -> !SAISONS.contains(s)).forEach(s -> fehler.add("aktiv: Jahreszeit '" + s + "' unbekannt"));
        d.biome().saison().keySet().stream().filter(s -> !SAISONS.contains(s)).forEach(s -> fehler.add("biome.saison: '" + s + "' unbekannt"));
        d.vorstoss().saison().keySet().stream().filter(s -> !SAISONS.contains(s)).forEach(s -> fehler.add("vorstoss.saison: '" + s + "' unbekannt"));
        d.vorstoss().kataklysmus().keySet().stream().filter(k -> !KATAKLYSMEN.contains(k))
                .forEach(k -> fehler.add("vorstoss.kataklysmus: '" + k + "' unbekannt, erlaubt: " + KATAKLYSMEN));
        d.orte().stream().filter(o -> !ORTE.contains(o) && !(OBERFLAECHE.equals(o) && d.orte().contains("himmel"))).forEach(o -> fehler.add("orte: '" + o + "' unbekannt, erlaubt: " + ORTE));
        d.orteSaison().forEach((saison, liste) -> {
            if (!SAISONS.contains(saison)) fehler.add("orte_saison: Jahreszeit '" + saison + "' unbekannt");
            liste.stream().filter(o -> !ORTE.contains(o) && !OBERFLAECHE.equals(o))
                    .forEach(o -> fehler.add("orte_saison." + saison + ": '" + o + "' unbekannt, erlaubt: " + ORTE + " und " + OBERFLAECHE));
        });
        if (d.biome().basis().isEmpty() && d.orte().isEmpty()) fehler.add("biome.basis oder orte muss gesetzt sein");
        final List<String> biomEintraege = new ArrayList<>(d.biome().basis());
        d.biome().saison().values().forEach(biomEintraege::addAll);
        biomEintraege.addAll(d.biome().heimat());
        biomEintraege.addAll(d.vorstoss().biom().keySet());
        biomEintraege.stream().filter(e -> ResourceLocation.tryParse(e.startsWith("#") ? e.substring(1) : e) == null)
                .forEach(e -> fehler.add("Biom-Eintrag '" + e + "' ist kein gueltiges Biom oder Tag"));
        if (!LICHT.contains(d.spawn().licht())) fehler.add("spawn.licht '" + d.spawn().licht() + "' unbekannt");
        if (!TAGESZEIT.contains(d.spawn().tageszeit())) fehler.add("spawn.tageszeit '" + d.spawn().tageszeit() + "' unbekannt");
        final List<Integer> g = d.spawn().gruppe();
        if (g.size() != 2 || g.get(0) < 1 || g.get(1) < g.get(0)) fehler.add("spawn.gruppe muss [min, max] mit 1 <= min <= max sein");
        if (d.spawn().gewicht() <= 0) fehler.add("spawn.gewicht muss groesser 0 sein");
        if (d.spawn().niederschlag() < 0) fehler.add("spawn.niederschlag darf nicht negativ sein");
        if (Welt.mitSchluessel(d.welt()) == null) fehler.add("welt '" + d.welt() + "' unbekannt");
        else if (!welt().wandert())
        {
            // Ausserhalb der Oberwelt steht die Front fest, und es gibt weder Jahreszeit noch Tag und Nacht
            if (d.heimatring() < 1) fehler.add("heimatring: Ring 0 bleibt ausserhalb der Oberwelt frei");
            if (d.wanderzeit() != 0) fehler.add("wanderzeit: nur in der Oberwelt wandern Arten (0)");
            if (!d.vorstoss().equals(Vorstoss.LEER)) fehler.add("vorstoss: nur in der Oberwelt");
            if (!d.aktiv().equals(SAISONS) || !d.biome().saison().isEmpty() || !d.orteSaison().isEmpty()) fehler.add("Jahreszeiten gibt es nur in der Oberwelt");
            if (!"immer".equals(d.spawn().tageszeit())) fehler.add("spawn.tageszeit: nur in der Oberwelt");
            if (d.einbruch().isPresent()) fehler.add("einbruch: nur in der Oberwelt");
        }
        if (d.elite().isPresent() && "passiv".equals(d.verhalten())) fehler.add("elite: passive Wesen werden nie Elite");
        d.einbruch().ifPresent(e -> {
            if (e.chance().isEmpty()) fehler.add("einbruch.chance braucht mindestens einen Ring");
            e.chance().forEach((ring, c) -> {
                if (!List.of("0", "1", "2", "3", "4").contains(ring)) fehler.add("einbruch.chance: Ring '" + ring + "' unbekannt (0 bis 4)");
                if (c < 0 || c > 1) fehler.add("einbruch.chance: Ring " + ring + " muss zwischen 0 und 1 liegen");
            });
            if (e.abStufe().isEmpty()) fehler.add("einbruch.ab: Stufe '" + e.ab() + "' unbekannt");
            if (d.elite().isPresent()) fehler.add("einbruch: Wesen ausserhalb der Stufen werden nie Elite");
            if (d.wanderzeit() != 0) fehler.add("einbruch: Wesen ausserhalb der Stufen wandern nicht (wanderzeit 0)");
            if (!d.varianten().isEmpty()) fehler.add("einbruch: keine Varianten");
        });
        for (final Variante v : d.varianten())
        {
            if (ResourceLocation.tryParse("fremde:" + v.id()) == null || v.id().contains(":")) fehler.add("variante '" + v.id() + "': ungueltige ID");
            if (v.chance() <= 0 || v.chance() > 1) fehler.add("variante '" + v.id() + "': chance muss zwischen 0 und 1 liegen");
            v.aktiv().stream().filter(s -> !SAISONS.contains(s)).forEach(s -> fehler.add("variante '" + v.id() + "': Jahreszeit '" + s + "' unbekannt"));
        }
        return fehler;
    }

    // ---------------------------------------------------------------- JSON-Struktur

    /**
     * @param heimat Lieblingsbiome, Teil der Basisliste. Leer: der erste Eintrag der Basisliste, siehe {@link Heimat}
     */
    public record Biome(List<String> basis, Map<String, List<String>> saison, List<String> heimat)
    {
        public Biome(final List<String> basis, final Map<String, List<String>> saison)
        {
            this(basis, saison, List.of());
        }

        public static final Codec<Biome> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.listOf().optionalFieldOf("basis", List.of()).forGetter(Biome::basis),
                Codec.unboundedMap(Codec.STRING, Codec.STRING.listOf()).optionalFieldOf("saison", Map.of()).forGetter(Biome::saison),
                Codec.STRING.listOf().optionalFieldOf("heimat", List.of()).forGetter(Biome::heimat)
        ).apply(i, Biome::new));
        public static final Biome LEER = new Biome(List.of(), Map.of());
    }

    public record Vorstoss(Map<String, Double> saison, Map<String, Double> biom, Map<String, Double> kataklysmus)
    {
        private static final Codec<Map<String, Double>> MAP = Codec.unboundedMap(Codec.STRING, Codec.DOUBLE);
        public static final Codec<Vorstoss> CODEC = RecordCodecBuilder.create(i -> i.group(
                MAP.optionalFieldOf("saison", Map.of()).forGetter(Vorstoss::saison),
                MAP.optionalFieldOf("biom", Map.of()).forGetter(Vorstoss::biom),
                MAP.optionalFieldOf("kataklysmus", Map.of()).forGetter(Vorstoss::kataklysmus)
        ).apply(i, Vorstoss::new));
        public static final Vorstoss LEER = new Vorstoss(Map.of(), Map.of(), Map.of());
    }

    /**
     * @param niederschlag Faktor fuers Gewicht, solange es am Spawnort regnet oder schneit (Standard 1)
     */
    public record Spawn(String licht, String tageszeit, List<Integer> gruppe, int gewicht, double niederschlag)
    {
        public Spawn(final String licht, final String tageszeit, final List<Integer> gruppe, final int gewicht)
        {
            this(licht, tageszeit, gruppe, gewicht, 1.0);
        }

        public static final Codec<Spawn> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.optionalFieldOf("licht", "egal").forGetter(Spawn::licht),
                Codec.STRING.optionalFieldOf("tageszeit", "immer").forGetter(Spawn::tageszeit),
                Codec.INT.listOf().optionalFieldOf("gruppe", List.of(1, 1)).forGetter(Spawn::gruppe),
                Codec.INT.optionalFieldOf("gewicht", 10).forGetter(Spawn::gewicht),
                Codec.DOUBLE.optionalFieldOf("niederschlag", 1.0).forGetter(Spawn::niederschlag)
        ).apply(i, Spawn::new));
        public static final Spawn STANDARD = new Spawn("egal", "immer", List.of(1, 1), 10);
    }

    /**
     * Mit {@code farbschlag} ist sie nur eine andere Farbe derselben Art: gleiche Drops, kein eigener Eintrag im
     * Bestiarium, nur ein Vermerk bei der Grundform (Abschnitt 2.3).
     * <p>
     * Seltene Variante eines Wesens (docs/fremde/03-bestiarium.md, Abschnitt 2): wird beim Spawn mit {@code chance}
     * gewuerfelt, nur in den Jahreszeiten aus {@code aktiv}. Eigene Textur, eigene Loot-Tabelle, eigener Bestiarium-Eintrag.
     */
    public record Variante(String id, double chance, List<String> aktiv, boolean farbschlag)
    {
        public static final Codec<Variante> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("id").forGetter(Variante::id),
                Codec.DOUBLE.fieldOf("chance").forGetter(Variante::chance),
                Codec.STRING.listOf().optionalFieldOf("aktiv", SAISONS).forGetter(Variante::aktiv),
                Codec.BOOL.optionalFieldOf("farbschlag", false).forGetter(Variante::farbschlag)
        ).apply(i, Variante::new));
    }

    /**
     * Einbruch eines Wesens ausserhalb der Stufen (docs/fremde/08-aberrationen-und-jenseitige.md, Abschnitt 2).
     *
     * @param chance Chance je Spawn-Wurf nach Ring, Schluessel "0" bis "4"
     * @param ab     Unruhe-Stufe, ab der das Wesen einbricht (unruhig)
     */
    public record Einbruch(Map<String, Double> chance, String ab)
    {
        public static final Codec<Einbruch> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.unboundedMap(Codec.STRING, Codec.DOUBLE).fieldOf("chance").forGetter(Einbruch::chance),
                Codec.STRING.optionalFieldOf("ab", "unruhig").forGetter(Einbruch::ab)
        ).apply(i, Einbruch::new));

        public double chance(final int ring)
        {
            return chance.getOrDefault(String.valueOf(ring), 0.0);
        }

        /** "aufgewuehlt" -> AUFGEWUEHLT, leer bei unbekannter Stufe. */
        public Optional<Stufe> abStufe()
        {
            for (final Stufe s : Stufe.values())
            {
                if (s.name().equals(ab.toUpperCase(Locale.ROOT)))
                {
                    return Optional.of(s);
                }
            }
            return Optional.empty();
        }
    }

    public record Daten(Optional<ResourceLocation> wesen, String typ, String verhalten, int heimatring, int wanderzeit, int grenze,
                        Optional<Integer> rueckdraengenKills, List<String> aktiv, Biome biome, List<String> orte,
                        Vorstoss vorstoss, Spawn spawn, Optional<ResourceLocation> elite, List<Variante> varianten, ResourceLocation familie,
                        Map<String, List<String>> orteSaison, Optional<Einbruch> einbruch, String welt, Optional<ResourceLocation> herkunft)
    {
        /** Art der Oberwelt ohne Herkunft. */
        public Daten(final Optional<ResourceLocation> wesen, final String typ, final String verhalten, final int heimatring, final int wanderzeit,
                     final int grenze, final Optional<Integer> rueckdraengenKills, final List<String> aktiv, final Biome biome, final List<String> orte,
                     final Vorstoss vorstoss, final Spawn spawn, final Optional<ResourceLocation> elite, final List<Variante> varianten,
                     final ResourceLocation familie, final Map<String, List<String>> orteSaison, final Optional<Einbruch> einbruch)
        {
            this(wesen, typ, verhalten, heimatring, wanderzeit, grenze, rueckdraengenKills, aktiv, biome, orte, vorstoss, spawn, elite, varianten,
                    familie, orteSaison, einbruch, Welt.OBERWELT.schluessel(), Optional.empty());
        }

        /** Ohne Einbruch (alle Wesen innerhalb der Stufen). */
        public Daten(final Optional<ResourceLocation> wesen, final String typ, final String verhalten, final int heimatring, final int wanderzeit,
                     final int grenze, final Optional<Integer> rueckdraengenKills, final List<String> aktiv, final Biome biome, final List<String> orte,
                     final Vorstoss vorstoss, final Spawn spawn, final Optional<ResourceLocation> elite, final List<Variante> varianten,
                     final ResourceLocation familie, final Map<String, List<String>> orteSaison)
        {
            this(wesen, typ, verhalten, heimatring, wanderzeit, grenze, rueckdraengenKills, aktiv, biome, orte, vorstoss, spawn, elite, varianten,
                    familie, orteSaison, Optional.empty());
        }

        public Daten mitEinbruch(final Optional<Einbruch> e)
        {
            return mitRest(e, welt, herkunft);
        }

        /**
         * @param w Welt, in der die Art lebt ({@link Welt#schluessel})
         * @param h Art, aus der sie hervorgegangen ist (Zeile im Bestiarium)
         */
        public Daten mitRest(final Optional<Einbruch> e, final String w, final Optional<ResourceLocation> h)
        {
            return new Daten(wesen, typ, verhalten, heimatring, wanderzeit, grenze, rueckdraengenKills, aktiv, biome, orte, vorstoss, spawn, elite,
                    varianten, familie, orteSaison, e, w, h);
        }

        /** Ohne Elite (fuer Tests und Wesen, die nie Elite werden). */
        public Daten(final Optional<ResourceLocation> wesen, final String typ, final String verhalten, final int heimatring, final int wanderzeit,
                     final int grenze, final Optional<Integer> rueckdraengenKills, final List<String> aktiv, final Biome biome, final List<String> orte,
                     final Vorstoss vorstoss, final Spawn spawn)
        {
            this(wesen, typ, verhalten, heimatring, wanderzeit, grenze, rueckdraengenKills, aktiv, biome, orte, vorstoss, spawn, Optional.empty(),
                    List.of(), fantasyserver.fremde.familie.FamilienDefinition.UNBESTIMMT, Map.of());
        }

        /** Der Codec kennt hoechstens 16 Felder: die uebrigen Felder kommen in {@link #CODEC} dazu. */
        private static final MapCodec<Daten> BASIS = RecordCodecBuilder.mapCodec(i -> i.group(
                ResourceLocation.CODEC.optionalFieldOf("wesen").forGetter(Daten::wesen),
                Codec.STRING.fieldOf("typ").forGetter(Daten::typ),
                Codec.STRING.fieldOf("verhalten").forGetter(Daten::verhalten),
                Codec.INT.fieldOf("heimatring").forGetter(Daten::heimatring),
                Codec.INT.fieldOf("wanderzeit").forGetter(Daten::wanderzeit),
                Codec.INT.optionalFieldOf("grenze", 0).forGetter(Daten::grenze),
                Codec.INT.optionalFieldOf("rueckdraengen_kills").forGetter(Daten::rueckdraengenKills),
                Codec.STRING.listOf().optionalFieldOf("aktiv", SAISONS).forGetter(Daten::aktiv),
                Biome.CODEC.optionalFieldOf("biome", Biome.LEER).forGetter(Daten::biome),
                Codec.STRING.listOf().optionalFieldOf("orte", List.of()).forGetter(Daten::orte),
                Vorstoss.CODEC.optionalFieldOf("vorstoss", Vorstoss.LEER).forGetter(Daten::vorstoss),
                Spawn.CODEC.optionalFieldOf("spawn", Spawn.STANDARD).forGetter(Daten::spawn),
                ResourceLocation.CODEC.optionalFieldOf("elite").forGetter(Daten::elite),
                Variante.CODEC.listOf().optionalFieldOf("varianten", List.of()).forGetter(Daten::varianten),
                ResourceLocation.CODEC.optionalFieldOf("familie", fantasyserver.fremde.familie.FamilienDefinition.UNBESTIMMT).forGetter(Daten::familie),
                Codec.unboundedMap(Codec.STRING, Codec.STRING.listOf()).optionalFieldOf("orte_saison", Map.of()).forGetter(Daten::orteSaison)
        ).apply(i, Daten::new));

        public static final Codec<Daten> CODEC = RecordCodecBuilder.create(i -> i.group(
                BASIS.forGetter(d -> d),
                Einbruch.CODEC.optionalFieldOf("einbruch").forGetter(Daten::einbruch),
                Codec.STRING.optionalFieldOf("welt", Welt.OBERWELT.schluessel()).forGetter(Daten::welt),
                ResourceLocation.CODEC.optionalFieldOf("herkunft").forGetter(Daten::herkunft)
        ).apply(i, Daten::mitRest));
    }
}
