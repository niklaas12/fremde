package fantasyserver.fremde.flug;

import fantasyserver.fremde.Config;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Himmelsjaeger;
import fantasyserver.fremde.entity.Wolkenrochen;
import fantasyserver.fremde.inhalt.FremdeEffekte;
import fantasyserver.fremde.spawn.Ruhe;
import fantasyserver.fremde.spawn.Spawner;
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
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Flugbann (docs/fremde/06-flugbann.md): Wer ueber die Fremde hinwegfliegt, soll die Eskalation nicht einfach ueberspringen.
 * <ul>
 *     <li><b>Fliegen</b> heisst Kreativflug im Ueberlebensmodus (Apotheosis-Trank und -Charms ueber das Attribut
 *     {@code neoforge:creative_flight}, NeoOrigins Sword Immortal ueber die Flugfaehigkeit) und, wenn
 *     {@code flugbann.gleitflug} an ist, Gleitflug (Elytra, Engelsfluegel). Kreativ- und Zuschauermodus nie.</li>
 *     <li><b>Frei</b> sind Ring 0 und bewohnte Orte ({@link Ruhe#bewohnt}): dort keine Flugzeit und keine Jagd.</li>
 *     <li><b>Flugzeit</b> waechst nur ausserhalb der freien Orte. Ab {@code flugzeitBisJagd} Sekunden wuerfelt alle
 *     {@link #VERSUCH_TICKS} Ticks ein Versuch, ob Himmelsjaeger auftauchen. Nach {@code bodenzeitReset} Sekunden ohne
 *     zaehlenden Flug beginnt sie wieder bei 0. Die Unruhe spielt keine Rolle.</li>
 *     <li><b>Himmelsjaeger</b> sind Wesen mit {@code "orte": ["himmel"]}: Der normale Spawner laesst sie aus, hier gelten
 *     Wanderung, Biom und Jahreszeit wie bei allen Wesen. Eigene Obergrenze {@code capSpieler}.</li>
 *     <li><b>Der Bann</b> (Effekt {@link FremdeEffekte#FLUGBANN}) schaltet das Flug-Attribut ab, beendet jeden Tick den
 *     Flug ({@link #durchsetzen}) und gibt beim Treffer Langsamen Fall: Der Bann holt herunter, er toetet nicht. Wer nach dem Langsamen
 *     Fall noch hoch in der Luft ist, sinkt deshalb sanft weiter ({@link #sanftWeiter}).</li>
 *     <li>Greifvoegel jagen nicht mehr aus dem Nichts: Sie haben einen Horst und verteidigen ihn ({@link Horste}). Aus der Flugzeit
 *     kommt nur noch der Wolkenrochen.</li>
 *     <li>Nach einer Jagd ist {@code jagdpauseSekunden} lang Ruhe.</li>
 *     <li>Unter der Erde jagt niemand ({@link #imFreien}): Wer in eine Hoehle fliegt, ist dort sicher.</li>
 *     <li>Auf Friedlich jagt niemand.</li>
 * </ul>
 */
public final class Flugbann
{
    /** Abstand zwischen zwei Jagdversuchen, sobald genug Flugzeit gesammelt ist. */
    public static final int VERSUCH_TICKS = 100;
    /** Langsamer Fall nach einem Treffer. */
    public static final int LANGSAMER_FALL_TICKS = 160;
    public static final String ORT_HIMMEL = "himmel";
    /** Bann im Bannfeld des Wolkenrochens: wird aufgefrischt, solange man im Feld fliegt, und endet kurz danach. */
    public static final int BANNFELD_TICKS = 60;
    private static final int PRUEF_TICKS = 20;
    /** So viele Ticks vor dem Ende des Langsamen Falls wird geprueft, ob er weiter noetig ist. */
    private static final int FALL_REST = 20;
    /** Aus dieser Hoehe tut ein Sturz noch nichts. */
    private static final int STURZ_FREI = 3;
    /** Ab diesem Himmelslicht gilt ein Ort als im Freien. Hoehleneingaenge, Baeume und Vordaecher zaehlen noch dazu. */
    private static final int LICHT_FREI = 8;

    private static final Map<UUID, Zustand> ZUSTAND = new HashMap<>();
    private static int ticks;
    private static int horstZaehler;

    private Flugbann()
    {
    }

    /**
     * Flugzeit eines Spielers in Ticks.
     */
    public static final class Zustand
    {
        private int flug;
        private int boden;
        private int pause;
        private boolean frei = true;
        private int ring;

        /**
         * Ein Pruefschritt.
         *
         * @param zaehlt Spieler fliegt ausserhalb der freien Orte
         * @param schritt vergangene Ticks
         * @param resetTicks Bodenzeit, nach der die Flugzeit verfaellt
         */
        public void schritt(final boolean zaehlt, final int schritt, final int resetTicks)
        {
            if (pause > 0)
            {
                pause = Math.max(0, pause - schritt);
                flug = 0;
                return;
            }
            if (zaehlt)
            {
                flug += schritt;
                boden = 0;
                return;
            }
            boden += schritt;
            if (boden >= resetTicks)
            {
                flug = 0;
            }
        }

        /** Nach einer Jagd: So lange waechst keine Flugzeit. */
        public void gejagt(final int pauseTicks)
        {
            pause = pauseTicks;
            flug = 0;
            boden = 0;
        }

        public int flugTicks()
        {
            return flug;
        }

        public int bodenTicks()
        {
            return boden;
        }

        public boolean frei()
        {
            return frei;
        }

        public int ring()
        {
            return ring;
        }
    }

    // ---------------------------------------------------------------- Regeln (testbar)

    /**
     * @return ob der Spieler fliegt (Kreativflug im Ueberlebensmodus, mit {@code gleitflug} auch Elytra und Engelsfluegel).
     * Wer auf etwas sitzt (Wolkenwal), fliegt nicht selbst, auch wenn der Kreativflug noch eingeschaltet ist.
     */
    public static boolean fliegt(final Player spieler, final boolean gleitflug)
    {
        if (spieler.isCreative() || spieler.isSpectator())
        {
            return false;
        }
        if (spieler.isPassenger())
        {
            // Der eigene Drache fliegt wirklich, gleitend zaehlt er wie Elytren
            return spieler.getVehicle() instanceof fantasyserver.fremde.drache.Reitdrache d && d.zaehltAlsFlug(gleitflug);
        }
        return spieler.getAbilities().flying || gleitflug && spieler.isFallFlying();
    }

    public static boolean fliegt(final Player spieler)
    {
        return fliegt(spieler, Config.FLUGBANN_GLEITFLUG.get());
    }

    /** Ring 0 und bewohnte Orte sind frei: keine Flugzeit, keine Himmelsjaeger, keine Bannfelder. */
    public static boolean frei(final int ring, final double zivilGrad)
    {
        return ring <= 0 || Ruhe.bewohnt(zivilGrad);
    }

    /**
     * Chance je Versuch: steigt mit dem Ring und mit der Flugzeit ueber der Schwelle, hoechstens 40 %.
     * Ring 1 beginnt bei 5 %, Ring 4 bei 11 %; je 5 weitere Sekunden Flug +1 Prozentpunkt.
     */
    public static double jagdChance(final int ring, final double sekundenUeber)
    {
        return Math.min(0.4, 0.03 + 0.02 * ring + 0.002 * Math.max(0, sekundenUeber));
    }

    /**
     * @return ob in diesem Pruefschritt ein Jagdversuch faellig ist
     */
    public static boolean versuchFaellig(final int flugTicks, final int schwelleTicks, final int schritt)
    {
        if (flugTicks < schwelleTicks)
        {
            return false;
        }
        return (flugTicks - schwelleTicks) % VERSUCH_TICKS < schritt;
    }

    /** Neue Dauer des Banns: verbleibende plus neue Dauer, hoechstens das Vierfache einer einzelnen Dauer. */
    public static int neueDauer(final int restTicks, final int dauerTicks)
    {
        return Math.min(Math.max(0, restTicks) + dauerTicks, 4 * dauerTicks);
    }

    /** Nicht unter der Erde. Geprueft wird das Himmelslicht: Es haengt nicht von der Tageszeit ab. */
    public static boolean imFreien(final Level level, final BlockPos pos)
    {
        return level.getBrightness(LightLayer.SKY, pos) >= LICHT_FREI;
    }

    public static boolean imFreien(final Player spieler)
    {
        return imFreien(spieler.level(), BlockPos.containing(spieler.getX(), spieler.getY(0.5), spieler.getZ()));
    }

    /** Worum ein Himmelsjaeger kreist: Steckt die Beute unter der Erde, bleibt er ueber der Oberflaeche. */
    public static Vec3 kreismitte(final LivingEntity ziel)
    {
        if (!(ziel instanceof Player p) || imFreien(p))
        {
            return ziel.position();
        }
        return new Vec3(p.getX(), Math.max(p.getY(), p.level().getHeight(Heightmap.Types.MOTION_BLOCKING, p.getBlockX(), p.getBlockZ())), p.getZ());
    }

    // ---------------------------------------------------------------- Zustand

    public static Zustand zustand(final Player spieler)
    {
        return ZUSTAND.computeIfAbsent(spieler.getUUID(), k -> new Zustand());
    }

    /**
     * Beute der Himmelsjaeger: fliegt, im Ueberlebensmodus, in der Oberwelt, nicht auf Friedlich und nicht ueber einem freien Ort.
     * Der freie Ort kommt aus der letzten Pruefung (einmal pro Sekunde).
     */
    public static boolean beute(final Player spieler)
    {
        if (!spieler.isAlive() || !fliegt(spieler) || spieler.level().dimension() != net.minecraft.world.level.Level.OVERWORLD
                || spieler.level().getDifficulty() == Difficulty.PEACEFUL || gesegnet(spieler) || gefuerchtet(spieler) || !imFreien(spieler))
        {
            return false;
        }
        final Zustand z = ZUSTAND.get(spieler.getUUID());
        return z != null && !z.frei;
    }

    /** Himmelssegen (Sternenrochen): Himmelsjaeger beachten den Spieler nicht, Bannfelder wirken nicht. */
    public static boolean gesegnet(final Player spieler)
    {
        return spieler.hasEffect(FremdeEffekte.HIMMELSSEGEN);
    }

    /** Auf einem alten Drachen wagt sich kein Himmelsjaeger heran. Bannfelder wirken trotzdem. */
    public static boolean gefuerchtet(final Player spieler)
    {
        return spieler.getVehicle() instanceof fantasyserver.fremde.drache.Reitdrache d && d.gefuerchtet();
    }

    public static void abgemeldet(final UUID spieler)
    {
        ZUSTAND.remove(spieler);
    }

    public static void zuruecksetzen()
    {
        ZUSTAND.clear();
        ticks = 0;
    }

    // ---------------------------------------------------------------- Ablauf

    public static void onServerTick(final MinecraftServer server)
    {
        if (++ticks < PRUEF_TICKS)
        {
            return;
        }
        ticks = 0;
        if (!Config.FLUGBANN_AKTIV.get())
        {
            ZUSTAND.clear();
            return;
        }
        final ServerLevel level = server.overworld();
        for (final ServerPlayer p : level.players())
        {
            pruefe(level, p, PRUEF_TICKS);
        }
        if (++horstZaehler >= Horste.VERSUCH_TICKS / PRUEF_TICKS)
        {
            horstZaehler = 0;
            level.players().forEach(p -> Horste.versuch(level, p, level.getRandom()));
        }
    }

    /**
     * Ein Pruefschritt fuer einen Spieler: Ort bewerten, Flugzeit fuehren, bei Bedarf Himmelsjaeger rufen.
     *
     * @return Anzahl gerufener Himmelsjaeger
     */
    public static int pruefe(final ServerLevel level, final ServerPlayer spieler, final int schritt)
    {
        final Zustand z = zustand(spieler);
        final boolean fliegt = fliegt(spieler);
        if (fliegt)
        {
            final BlockPos pos = spieler.blockPosition();
            z.ring = Ringe.ring(Ringe.ringWert(level, pos));
            z.frei = frei(z.ring, Zivilisation.grad(level, pos));
        }
        final boolean zaehlt = fliegt && !z.frei && !gesegnet(spieler) && !gefuerchtet(spieler) && imFreien(spieler);
        z.schritt(zaehlt, schritt, Config.FLUGBANN_BODENZEIT.get() * 20);
        final int schwelle = Config.FLUGBANN_FLUGZEIT.get() * 20;
        if (!zaehlt || !versuchFaellig(z.flug, schwelle, schritt) || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)
                || level.getDifficulty() == Difficulty.PEACEFUL)
        {
            return 0;
        }
        final RandomSource zufall = level.getRandom();
        final Auswahl auswahl = auswahl(level, spieler, z.ring, def -> !Horste.nistet(def));
        if (auswahl == null)
        {
            return 0;
        }
        final double chance = jagdChance(z.ring, (z.flug - schwelle) / 20.0) * Math.min(1.0, auswahl.anteil());
        if (zufall.nextDouble() >= chance)
        {
            return 0;
        }
        final int n = rufe(level, spieler, auswahl.def(), zufall);
        if (n > 0)
        {
            z.gejagt(Config.FLUGBANN_JAGDPAUSE.get() * 20);
        }
        return n;
    }

    /**
     * @param anteil groesster Anteil (Vorkommen) unter den moeglichen Himmelsjaegern
     */
    public record Auswahl(WesenDefinition def, double anteil)
    {
    }

    public static boolean himmelsjaeger(final WesenDefinition def)
    {
        return def.daten().orte().contains(ORT_HIMMEL);
    }

    /**
     * Welcher Himmelsjaeger hier jagt: gewichtet nach Vorkommen (Front, Biom und Jahreszeit am Spieler) mal Spawngewicht.
     */
    public static Auswahl auswahl(final ServerLevel level, final Player spieler, final int ring, final java.util.function.Predicate<WesenDefinition> wer)
    {
        final List<WesenDefinition> kandidaten = new ArrayList<>();
        final List<Double> gewichte = new ArrayList<>();
        final String saison = Jahreszeit.aktuell(level);
        final double bremse = Zivilisation.frontBremse(Zivilisation.grad(level, spieler.blockPosition()));
        double groesster = 0;
        for (final WesenDefinition def : WesenRegister.alle())
        {
            if (!himmelsjaeger(def) || !wer.test(def) || !BuiltInRegistries.ENTITY_TYPE.containsKey(def.entity()) || !hochGenug(def, spieler))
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
        final WesenDefinition def = Spawner.waehle(kandidaten, gewichte, level.getRandom());
        return def == null ? null : new Auswahl(def, groesster);
    }

    /**
     * Der Wolkenrochen segelt erst ab Y {@link Wolkenrochen#MIN_HOEHE}: Er kommt nur fuer Spieler in Frage, die sein
     * Bannfeld von dort noch erreichen kann.
     */
    public static boolean hochGenug(final WesenDefinition def, final Player spieler)
    {
        return !def.entity().equals(BuiltInRegistries.ENTITY_TYPE.getKey(FremdeEntities.WOLKENROCHEN.get()))
                || spieler.getY() >= Wolkenrochen.MIN_HOEHE - Config.FLUGBANN_BANNFELD.get();
    }

    /**
     * Ein Wolkenrochen vor dem Spieler: 28 bis 40 Bloecke voraus in Flugrichtung, ab Y {@link Wolkenrochen#MIN_HOEHE}.
     * Er hat kein Ziel, er versperrt nur den Weg.
     */
    public static Mob rufeWolkenrochen(final ServerLevel level, final Player spieler, final RandomSource zufall)
    {
        final Vec3 blick = spieler.getLookAngle();
        final Vec3 richtung = blick.horizontalDistanceSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : new Vec3(blick.x, 0, blick.z).normalize();
        final double abstand = 28 + zufall.nextDouble() * 12;
        final int y = Math.min(level.getMaxBuildHeight() - 4, Math.max(Wolkenrochen.MIN_HOEHE, (int) spieler.getY() + 2 + zufall.nextInt(5)));
        final BlockPos p = BlockPos.containing(spieler.getX() + richtung.x * abstand, y, spieler.getZ() + richtung.z * abstand);
        if (!level.isLoaded(p))
        {
            return null;
        }
        return Spawner.spawne(level, FremdeEntities.WOLKENROCHEN.get(), p, MobSpawnType.EVENT, m -> m.setYRot(spieler.getYRot()));
    }

    /**
     * Ruft eine Gruppe Himmelsjaeger in die Luft um den Spieler (20 bis 32 Bloecke entfernt, 6 bis 14 Bloecke hoeher),
     * bis zur Obergrenze {@code capSpieler}. Sie haben den Spieler sofort im Ziel.
     *
     * @return Anzahl gerufener Himmelsjaeger
     */
    public static int rufe(final ServerLevel level, final Player spieler, final WesenDefinition def, final RandomSource zufall)
    {
        final int frei = Config.FLUGBANN_CAP_SPIELER.get() - anzahlNahe(level, spieler.blockPosition());
        final EntityType<?> typ = BuiltInRegistries.ENTITY_TYPE.get(def.entity());
        if (typ == FremdeEntities.WOLKENROCHEN.get())
        {
            return frei > 0 && rufeWolkenrochen(level, spieler, zufall) != null ? 1 : 0;
        }
        final int anzahl = Math.min(frei, Spawner.gruppe(def, Stufe.STILL, zufall));
        int n = 0;
        for (int i = 0; i < anzahl * 4 && n < anzahl; i++)
        {
            final double winkel = zufall.nextDouble() * Math.PI * 2;
            final double abstand = 20 + zufall.nextDouble() * 12;
            final int y = Math.min(level.getMaxBuildHeight() - 3, (int) spieler.getY() + 6 + zufall.nextInt(9));
            final BlockPos p = BlockPos.containing(spieler.getX() + Math.cos(winkel) * abstand, y, spieler.getZ() + Math.sin(winkel) * abstand);
            if (!level.isLoaded(p))
            {
                continue;
            }
            final Mob mob = Spawner.spawne(level, typ, p, MobSpawnType.EVENT, m -> m.setTarget(spieler));
            if (mob != null)
            {
                n++;
            }
        }
        return n;
    }

    public static int anzahlNahe(final ServerLevel level, final BlockPos pos)
    {
        return level.getEntitiesOfClass(Mob.class, new AABB(pos).inflate(Spawner.CAP_RADIUS),
                e -> e instanceof Himmelsjaeger && e.isAlive() && !(e instanceof Horst.Vogel v && v.horst().nest() != null)).size();
    }

    // ---------------------------------------------------------------- Der Bann

    /**
     * Trifft einen Spieler mit dem Flugbann: verlaengert einen laufenden Bann, gibt Langsamen Fall und beendet den Flug sofort.
     */
    public static void bannen(final LivingEntity ziel, final int sekunden)
    {
        final MobEffectInstance alt = ziel.getEffect(FremdeEffekte.FLUGBANN);
        final int dauer = neueDauer(alt == null ? 0 : alt.getDuration(), sekunden * 20);
        // Eine laengere Dauer ersetzt die laufende (MobEffectInstance.update)
        ziel.addEffect(new MobEffectInstance(FremdeEffekte.FLUGBANN, dauer, 0, false, false, true));
        ziel.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, LANGSAMER_FALL_TICKS, 0, false, false, true));
        if (ziel instanceof Player spieler)
        {
            if (spieler instanceof ServerPlayer p)
            {
                Landung.beginne(p);
            }
            durchsetzen(spieler);
        }
    }

    public static void bannen(final LivingEntity ziel)
    {
        bannen(ziel, Config.FLUGBANN_DAUER.get());
    }

    /**
     * Ob der Spieler im Bannfeld eines Wolkenrochens gebannt wird: Er fliegt und ist nicht ueber einem freien Ort
     * (aus der letzten Pruefung, sonst hier bewertet).
     */
    public static boolean imBannfeld(final Player spieler)
    {
        if (!fliegt(spieler) || gesegnet(spieler) || !imFreien(spieler))
        {
            return false;
        }
        final Zustand z = ZUSTAND.get(spieler.getUUID());
        if (z != null)
        {
            return !z.frei;
        }
        if (!(spieler.level() instanceof ServerLevel level))
        {
            return false;
        }
        final BlockPos pos = spieler.blockPosition();
        return !frei(Ringe.ring(Ringe.ringWert(level, pos)), Zivilisation.grad(level, pos));
    }

    /**
     * Bann im Bannfeld: frischt Flugbann und Langsamen Fall auf {@link #BANNFELD_TICKS} auf (ohne sie zu verlaengern)
     * und beendet den Flug.
     */
    public static void bannfeld(final Player spieler)
    {
        final MobEffectInstance bann = spieler.getEffect(FremdeEffekte.FLUGBANN);
        if (bann == null || bann.getDuration() < BANNFELD_TICKS)
        {
            spieler.addEffect(new MobEffectInstance(FremdeEffekte.FLUGBANN, BANNFELD_TICKS, 0, false, false, true));
        }
        final MobEffectInstance fall = spieler.getEffect(MobEffects.SLOW_FALLING);
        if (fall == null || fall.getDuration() < LANGSAMER_FALL_TICKS)
        {
            spieler.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, LANGSAMER_FALL_TICKS, 0, false, false, true));
        }
        if (spieler instanceof ServerPlayer p)
        {
            Landung.beginne(p);
        }
        durchsetzen(spieler);
    }

    /**
     * Beendet den Flug, solange der Bann wirkt (jeden Tick aus dem Effekt). Kreativflug ueber die Flugfaehigkeit (NeoOrigins)
     * und, mit {@code gleitflug}, Gleitflug. Das Attribut {@code neoforge:creative_flight} schaltet der Effekt selbst ab.
     *
     * @return ob ein Flug beendet wurde
     */
    public static boolean durchsetzen(final Player spieler)
    {
        if (spieler.isCreative() || spieler.isSpectator())
        {
            return false;
        }
        boolean beendet = false;
        if (spieler.getAbilities().flying)
        {
            spieler.getAbilities().flying = false;
            spieler.onUpdateAbilities();
            beendet = true;
        }
        if (Config.FLUGBANN_GLEITFLUG.get() && spieler.isFallFlying())
        {
            spieler.stopFallFlying();
            beendet = true;
        }
        sanftWeiter(spieler);
        return beendet;
    }

    /**
     * Der Langsame Fall nach einem Treffer reicht fuer gut 50 Bloecke. Wer hoeher getroffen wurde, stuerzte danach zu Tode, noch waehrend
     * der Bann wirkt. Deshalb laeuft er weiter, solange der Gebannte noch hoch in der Luft ist.
     */
    private static void sanftWeiter(final Player spieler)
    {
        final MobEffectInstance fall = spieler.getEffect(MobEffects.SLOW_FALLING);
        if (fall == null || fall.isInfiniteDuration() || fall.getDuration() > FALL_REST || spieler.onGround() || spieler.isInWater()
                || !spieler.hasEffect(FremdeEffekte.FLUGBANN))
        {
            return;
        }
        final int boden = spieler.level().getHeight(Heightmap.Types.MOTION_BLOCKING, spieler.getBlockX(), spieler.getBlockZ());
        if (spieler.getY() - boden > STURZ_FREI)
        {
            spieler.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, BANNFELD_TICKS, 0, false, false, true));
        }
    }
}
