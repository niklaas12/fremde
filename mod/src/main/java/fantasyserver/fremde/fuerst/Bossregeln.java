package fantasyserver.fremde.fuerst;

import fantasyserver.fremde.Config;
import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.Eisnetz;
import fantasyserver.fremde.spawn.Staerke;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;

/**
 * Kampfregeln der grossen Gegner gegen sehr starke Ausruestung (docs/fremde/02-wesen.md, Abschnitt "Bossregeln"). Vorbild sind die Bosse
 * unseres Mods Kataklysmen: Gegen Apotheosis hilft mehr Leben allein nicht.
 * <ul>
 *     <li><b>Mindestdauer:</b> Sein Leben haelt so viele Sekunden, egal wie viel Schaden ankommt ({@link #begrenze}).</li>
 *     <li><b>Hinrichten:</b> Was ihn ohne Treffer toeten will (Affix "Executing" setzt das Leben auf 0), wirkt nicht ({@link #wehrtAb}).</li>
 *     <li><b>Mindesttreffer:</b> Kommt sein Treffer durch, merkt man ihn, egal wie gut die Ruestung ist.</li>
 *     <li><b>Wunde:</b> Kurz nach seinem Treffer heilt man nur langsam, auch Schutzherzen.</li>
 *     <li><b>Schutzherzen</b> (nur Drachen): Nach ihrem Treffer kommen eine Weile gar keine dazu, danach bis zum Ende des Kampfs nur langsam.</li>
 *     <li><b>Stehenbleiben:</b> Wer auf einem Fleck bleibt, bekommt dort nach einer Warnung einen Einschlag ab.</li>
 * </ul>
 * Alles waechst mit der Welt-Stufe und mit {@link Boss#gewicht()}. Schaden als Anteil am Leben begrenzt schon
 * {@link fantasyserver.fremde.kompat.Riesentoeter}. Nichts davon wird gespeichert.
 */
public final class Bossregeln
{
    /** Ein grosser Gegner, fuer den die Regeln gelten. */
    public interface Boss
    {
        Bossregeln regeln();

        /** Anteil an der Haerte der Bosse aus Kataklysmen: 1 = genauso, 0 = keine Regeln. */
        double gewicht();

        /** Kaempft er gegen diesen Spieler? */
        boolean kaempftGegen(Player p);

        /** Zaehlt Stehenbleiben gerade? Nicht, wenn sein Kampf verlangt, an einer Stelle zu bleiben. */
        default boolean stehenZaehlt()
        {
            return true;
        }

        /** Sperren seine Treffer Schutzherzen wie die der Bosse aus Kataklysmen? Dann reisst auch ein Treffer eine Wunde, den sie ganz schlucken. */
        default boolean sperrtSchutz()
        {
            return false;
        }

        /** So viel schneller geht es, solange er wehrlos ist. */
        default double verwundbar()
        {
            return 1;
        }
    }

    public static final ResourceKey<DamageType> BEDRAENGT = ResourceKey.create(Registries.DAMAGE_TYPE, Fremde.id("bedraengt"));
    /** So viel seines Lebens darf bei vollem Gewicht auf einmal fallen. */
    public static final double VORRAT = 0.04;
    public static final int WUNDE_TICKS = 80;
    public static final double STEHEN_RADIUS = 2.2;
    public static final double STEHEN_HOEHE = 2.4;
    public static final int STEHEN_WARNUNG = 24;
    private static final double WEITE = 48;
    /** Mehr als so viele volle Mindesttreffer je Sekunde legt die Regel nicht drauf: Dauerschaden soll nicht im Nu toeten. */
    private static final double TREFFER_JE_SEKUNDE = 2.5;
    private static final DustParticleOptions ROT = new DustParticleOptions(new Vector3f(0.95f, 0.1f, 0.08f), 1.6f);

    private static final class Wunde
    {
        long bis;
        double heilung;
        double frei;
        float schutz;
    }

    /** Schutzherzen seit dem ersten Treffer: so viele sind uebrig, bis dahin kommt keins dazu, so viele duerfen gerade nachwachsen. */
    private static final class Schutz
    {
        Bossregeln von;
        float da;
        long sperreBis;
        double nachwuchs;
        double frei;

        /** Der Kampf ist vorbei: Der Gegner ist fort, oder die Sperre lief ab und er hat von ihm abgelassen. */
        boolean vorbei(final Player p, final long jetzt)
        {
            return !von.boss.isAlive() || von.boss.isRemoved() || jetzt >= sperreBis
                    && (von.boss.getTarget() == null || von.boss.level() != p.level() || von.boss.distanceTo(p) > WEITE);
        }
    }

    private static final class Stand
    {
        Vec3 ort;
        long seit;
        /** Tick des angekuendigten Einschlags, 0 = keiner */
        long einschlag;
        int getroffen;
        long gesehen;
    }

    private static final class Fenster
    {
        long ab;
        double summe;
    }

    private static final Map<UUID, Wunde> WUNDEN = new HashMap<>();
    private static final Map<UUID, Schutz> SCHUTZ = new HashMap<>();

    private final Mob boss;
    private final Boss wer;
    private final Map<UUID, Stand> staende = new HashMap<>();
    private final Map<UUID, Fenster> fenster = new HashMap<>();
    /** Anteil seines Lebens, den er gerade verlieren darf, -1 = noch voll */
    private double vorrat = -1;
    private boolean imTreffer;
    private int abgewehrt = -1;

    public <T extends Mob & Boss> Bossregeln(final T boss)
    {
        this.boss = boss;
        wer = boss;
    }

    public static void register(final IEventBus bus)
    {
        // Nach allen anderen Mods: Was auch immer den Schaden vergroessert oder verkleinert, hier steht er fest
        bus.addListener(EventPriority.LOWEST, Bossregeln::vorSchaden);
        bus.addListener(Bossregeln::nachSchaden);
        bus.addListener(EventPriority.LOWEST, Bossregeln::beimHeilen);
        // Was seit dem letzten Tick an Schutzherzen nachwuchs, darf den naechsten Treffer nicht mehr abfangen
        bus.addListener(EventPriority.HIGHEST, (LivingIncomingDamageEvent e) -> {
            if (!SCHUTZ.isEmpty() && e.getEntity() instanceof ServerPlayer p)
            {
                schutzHalten(p);
            }
        });
    }

    // ---------------------------------------------------------------- Werte

    private boolean gilt()
    {
        return Config.BOSS_REGELN.get() && wer.gewicht() > 0;
    }

    /** Welt-Stufe, mit der er erschienen ist (0 Haven bis 4 Pinnacle, ohne Apotheosis 0). */
    private int stufe()
    {
        return Staerke.stufe(boss);
    }

    public double mindestSekunden()
    {
        return Staerke.stufenWert(Config.BOSS_MINDEST_SEK.get(), stufe(), 0) * wer.gewicht();
    }

    /** So viel des Lebens nimmt ein voller Treffer wenigstens. */
    public double mindestTreffer()
    {
        return Staerke.stufenWert(Config.BOSS_MINDEST_TREFFER.get(), stufe(), 0) * wer.gewicht();
    }

    /** So viel des Lebens kommt nach einem Treffer je Sekunde hoechstens zurueck, 1 = ohne Grenze. */
    public double wundHeilung()
    {
        return Math.min(1, Staerke.stufenWert(Config.BOSS_WUNDE.get(), stufe(), 1) / wer.gewicht());
    }

    /** So viele Ticks kommen nach seinem Treffer keine Schutzherzen dazu. */
    public long schutzSperre()
    {
        return Math.round(Staerke.stufenWert(Config.DRACHE_SCHUTZ_SPERRE.get(), stufe(), 0) * 20 * wer.gewicht());
    }

    /** So viel des Lebens an Schutzherzen waechst danach je Sekunde hoechstens nach, 1 = ohne Grenze. */
    public double schutzNachwuchs()
    {
        return Math.min(1, Staerke.stufenWert(Config.DRACHE_SCHUTZ_NACHWUCHS.get(), stufe(), 1) / wer.gewicht());
    }

    public double stehenSchaden()
    {
        return Staerke.stufenWert(Config.BOSS_STEHEN_SCHADEN.get(), stufe(), 0) * wer.gewicht();
    }

    // ---------------------------------------------------------------- Treffer gegen ihn

    /** Umschliesst jeden echten Treffer: Nur in ihm darf er sterben. */
    public boolean treffer(final BooleanSupplier hurt)
    {
        final boolean vorher = imTreffer;
        imTreffer = true;
        try
        {
            return hurt.getAsBoolean();
        }
        finally
        {
            imTreffer = vorher;
        }
    }

    /** Das Leben faellt auf 0, ohne dass ihn etwas getroffen hat: Das gilt nicht. Beim Laden der Welt schon. */
    public boolean wehrtAb(final float leben)
    {
        if (leben > 0 || imTreffer || boss.level().isClientSide() || !boss.isAddedToLevel() || boss.getHealth() <= 0 || !gilt())
        {
            return false;
        }
        abgewehrt = boss.tickCount;
        return true;
    }

    /** Der Aufruf von die(), der auf {@link #wehrtAb} folgt. */
    public boolean wehrtTodAb()
    {
        return abgewehrt == boss.tickCount && !imTreffer && boss.getHealth() > 0;
    }

    /** So viel von diesem Schaden geht gerade durch. */
    public float begrenze(final float menge)
    {
        if (!gilt() || mindestSekunden() <= 0)
        {
            return menge;
        }
        final double darf = vorrat < 0 ? VORRAT / wer.gewicht() : vorrat;
        final float durch = (float) Math.max(0, Math.min(menge, darf * boss.getMaxHealth()));
        // Nie unter 0, auch nicht durch Rundung: Das hiesse "noch voll"
        vorrat = Math.max(0, darf - durch / boss.getMaxHealth());
        return durch;
    }

    /** Als haette ihn eine Weile nichts getroffen. */
    public void erhole()
    {
        vorrat = -1;
    }

    private static void vorSchaden(final LivingDamageEvent.Pre e)
    {
        if (e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY))
        {
            return;
        }
        if (e.getEntity() instanceof Boss b)
        {
            e.setNewDamage(b.regeln().begrenze(e.getNewDamage()));
        }
        else if (e.getEntity() instanceof Player p && e.getSource().getEntity() instanceof Boss b && !e.getSource().is(BEDRAENGT))
        {
            e.setNewDamage(b.regeln().wenigstens(p, e.getContainer().getOriginalDamage(), e.getNewDamage()));
        }
    }

    // ---------------------------------------------------------------- Treffer von ihm

    /** Ausgewichenes und Geblocktes bleibt bei 0. Schwaechere Treffer heben sich entsprechend weniger. */
    public float wenigstens(final Player p, final float roh, final float menge)
    {
        final double voll = boss.getAttributeValue(Attributes.ATTACK_DAMAGE);
        if (menge <= 0 || voll <= 0 || !gilt() || mindestTreffer() <= 0)
        {
            return menge;
        }
        final double soll = mindestTreffer() * Math.min(1.2, roh / voll) * p.getMaxHealth();
        if (soll <= menge)
        {
            return menge;
        }
        final long jetzt = boss.level().getGameTime();
        final Fenster f = fenster.computeIfAbsent(p.getUUID(), id -> new Fenster());
        if (jetzt - f.ab >= 20)
        {
            f.ab = jetzt;
            f.summe = 0;
        }
        final double dazu = Math.max(0, Math.min(soll - menge, TREFFER_JE_SEKUNDE * mindestTreffer() * p.getMaxHealth() - f.summe));
        f.summe += dazu;
        return (float) (menge + dazu);
    }

    private static void nachSchaden(final LivingDamageEvent.Post e)
    {
        if (e.getEntity() instanceof ServerPlayer p && e.getSource().getEntity() instanceof Boss b
                && (e.getNewDamage() > 0 || b.sperrtSchutz() && e.getReduction(DamageContainer.Reduction.ABSORPTION) > 0))
        {
            b.regeln().verwunde(p);
        }
    }

    public void verwunde(final ServerPlayer p)
    {
        if (gilt() && wer.sperrtSchutz())
        {
            sperreSchutz(p);
        }
        if (!gilt() || wundHeilung() >= 1)
        {
            return;
        }
        final Wunde alt = WUNDEN.get(p.getUUID());
        final Wunde w = alt != null ? alt : new Wunde();
        w.heilung = alt != null ? Math.min(alt.heilung, wundHeilung()) : wundHeilung();
        w.schutz = alt != null ? Math.min(alt.schutz, p.getAbsorptionAmount()) : p.getAbsorptionAmount();
        w.bis = p.server.overworld().getGameTime() + WUNDE_TICKS;
        WUNDEN.put(p.getUUID(), w);
    }

    private void sperreSchutz(final ServerPlayer p)
    {
        if (schutzNachwuchs() >= 1)
        {
            return;
        }
        final Schutz alt = SCHUTZ.get(p.getUUID());
        final Schutz s = alt != null ? alt : new Schutz();
        final long bis = p.server.overworld().getGameTime() + schutzSperre();
        s.da = alt != null ? Math.min(alt.da, p.getAbsorptionAmount()) : p.getAbsorptionAmount();
        // Kaempfen mehrere gegen ihn, gilt die strengste Regel
        s.nachwuchs = alt != null ? Math.min(alt.nachwuchs, schutzNachwuchs()) : schutzNachwuchs();
        s.von = alt != null && !alt.vorbei(p, p.server.overworld().getGameTime()) && alt.von.wer.gewicht() > wer.gewicht() ? alt.von : this;
        s.sperreBis = Math.max(s.sperreBis, bis);
        s.frei = 0;
        SCHUTZ.put(p.getUUID(), s);
    }

    /** Schutzherzen, die schneller nachwuchsen als erlaubt, verfallen. Was noch da war, bleibt. */
    private static void schutzHalten(final ServerPlayer p)
    {
        final Schutz s = SCHUTZ.get(p.getUUID());
        if (s == null)
        {
            return;
        }
        final float darf = s.da + (p.server.overworld().getGameTime() < s.sperreBis ? 0 : (float) s.frei);
        if (p.getAbsorptionAmount() > darf)
        {
            p.setAbsorptionAmount(darf);
        }
        s.frei = Math.max(0, s.frei - Math.max(0, p.getAbsorptionAmount() - s.da));
        s.da = p.getAbsorptionAmount();
    }

    /** Sind seine Schutzherzen gerade gesperrt oder gebremst? */
    public static boolean schutzGesperrt(final Player p)
    {
        return SCHUTZ.containsKey(p.getUUID());
    }

    private static void schutzTick(final MinecraftServer server, final long jetzt)
    {
        SCHUTZ.entrySet().removeIf(e -> {
            final Schutz s = e.getValue();
            final ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            if (p == null || !p.isAlive() || s.vorbei(p, jetzt))
            {
                return true;
            }
            if (jetzt >= s.sperreBis)
            {
                final double je = p.getMaxHealth() * s.nachwuchs;
                s.frei = Math.min(je, s.frei + je / 20);
            }
            schutzHalten(p);
            return false;
        });
    }

    public static boolean verwundet(final Player p)
    {
        return WUNDEN.containsKey(p.getUUID());
    }

    private static void beimHeilen(final LivingHealEvent e)
    {
        if (!WUNDEN.isEmpty() && e.getEntity() instanceof ServerPlayer p)
        {
            e.setAmount(freigeben(p, e.getAmount(), p.getMaxHealth() - p.getHealth()));
        }
    }

    /** @param platz so viel kann er ueberhaupt brauchen: Bei vollem Leben verbraucht Heilung nichts */
    private static float freigeben(final Player p, final float menge, final float platz)
    {
        final Wunde w = WUNDEN.get(p.getUUID());
        if (w == null || menge <= 0)
        {
            return menge;
        }
        final float durch = (float) Math.min(menge, w.frei);
        w.frei = Math.max(0, w.frei - Math.min(durch, platz));
        return durch;
    }

    /** Fuellt auf, was heilen darf (hoechstens eine Sekunde voraus). Neue Schutzherzen zaehlen als Heilung. */
    public static void onServerTick(final MinecraftServer server)
    {
        final long jetzt = server.overworld().getGameTime();
        schutzTick(server, jetzt);
        if (WUNDEN.isEmpty())
        {
            return;
        }
        WUNDEN.entrySet().removeIf(e -> {
            final Wunde w = e.getValue();
            final ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            if (p == null || !p.isAlive() || jetzt >= w.bis)
            {
                return true;
            }
            if (p.getAbsorptionAmount() > w.schutz && !SCHUTZ.containsKey(p.getUUID()))
            {
                p.setAbsorptionAmount(w.schutz + freigeben(p, p.getAbsorptionAmount() - w.schutz, Float.MAX_VALUE));
            }
            w.schutz = p.getAbsorptionAmount();
            w.frei = Math.min(p.getMaxHealth() * w.heilung, w.frei + p.getMaxHealth() * w.heilung / 20);
            return false;
        });
    }

    /** Server beendet: Nichts davon darf in die naechste Welt. */
    public static void vergessen()
    {
        WUNDEN.clear();
        SCHUTZ.clear();
    }

    // ---------------------------------------------------------------- Takt

    /** Jeden Tick auf dem Server, solange er lebt. */
    public void tick(final ServerLevel level)
    {
        if (!gilt())
        {
            staende.clear();
            return;
        }
        final double sek = mindestSekunden();
        final double voll = VORRAT / wer.gewicht();
        vorrat = sek <= 0 || vorrat < 0 ? voll : Math.min(voll, vorrat + wer.verwundbar() / (sek * 20));
        stehen(level);
    }

    /** Wer auf einem Fleck bleibt, bekommt einen roten Kreis unter die Fuesse und gut eine Sekunde spaeter einen Einschlag. */
    private void stehen(final ServerLevel level)
    {
        final int lange = (int) Math.round(Config.BOSS_STEHEN_SEK.get() * 20);
        final LivingEntity ziel = boss.getTarget();
        if (lange <= 0 || ziel == null || !ziel.isAlive() || !wer.stehenZaehlt())
        {
            staende.clear();
            return;
        }
        final long jetzt = level.getGameTime();
        for (final ServerPlayer p : level.players())
        {
            if (!p.isAlive() || p.isCreative() || p.isSpectator() || p.distanceTo(boss) > WEITE || !wer.kaempftGegen(p))
            {
                continue;
            }
            final Stand s = staende.computeIfAbsent(p.getUUID(), id -> neu(p, jetzt));
            s.gesehen = jetzt;
            if (s.einschlag > 0)
            {
                kreis(level, s, p);
                if (jetzt >= s.einschlag)
                {
                    einschlag(level, s, p, jetzt);
                }
            }
            else if (Eisnetz.gefesselt(p))
            {
                // Er kann nicht weg
                s.seit = jetzt;
            }
            else if (!imKreis(s, p))
            {
                s.ort = p.position();
                s.seit = jetzt;
                // Jeder eigene Schritt weg nimmt eine Stufe zurueck
                s.getroffen = Math.max(0, s.getroffen - 1);
            }
            else if (jetzt - s.seit >= lange)
            {
                s.ort = p.position();
                s.einschlag = jetzt + STEHEN_WARNUNG;
                level.playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_BASEDRUM.value(), SoundSource.HOSTILE, 1.2f, 0.6f);
            }
        }
        staende.values().removeIf(s -> s.gesehen != jetzt);
    }

    private static Stand neu(final Player p, final long jetzt)
    {
        final Stand s = new Stand();
        s.ort = p.position();
        s.seit = jetzt;
        return s;
    }

    private static boolean imKreis(final Stand s, final Player p)
    {
        return p.position().subtract(s.ort).horizontalDistance() <= STEHEN_RADIUS && Math.abs(p.getY() - s.ort.y) <= STEHEN_HOEHE;
    }

    private static void kreis(final ServerLevel level, final Stand s, final ServerPlayer p)
    {
        if (level.getGameTime() % 3 != 0)
        {
            return;
        }
        ring(level, p, ROT, s.ort, STEHEN_RADIUS);
    }

    /** Kreis am Boden. @param nur der einzige, der ihn sieht, null = alle in der Naehe */
    public static void ring(final ServerLevel level, final ServerPlayer nur, final DustParticleOptions farbe, final Vec3 mitte, final double radius)
    {
        final List<ServerPlayer> wer = nur != null ? List.of(nur) : level.players();
        for (int i = 0; i < 20; i++)
        {
            final double w = Math.PI * 2 * i / 20;
            for (final ServerPlayer p : wer)
            {
                level.sendParticles(p, farbe, true, mitte.x + Math.cos(w) * radius, mitte.y + 0.15, mitte.z + Math.sin(w) * radius, 1, 0, 0, 0, 0);
            }
        }
    }

    private void einschlag(final ServerLevel level, final Stand s, final ServerPlayer p, final long jetzt)
    {
        s.einschlag = 0;
        s.seit = jetzt;
        level.sendParticles(ParticleTypes.EXPLOSION, s.ort.x, s.ort.y + 0.3, s.ort.z, 3, 0.8, 0.1, 0.8, 0);
        level.playSound(null, p.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 0.8f, 1.4f);
        if (!imKreis(s, p) || Eisnetz.gefesselt(p))
        {
            s.getroffen = 0;
            return;
        }
        final double anteil = stehenSchaden() * (1 + 0.5 * s.getroffen);
        s.getroffen++;
        p.invulnerableTime = 0;
        p.hurt(new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(BEDRAENGT), boss), (float) (p.getMaxHealth() * anteil));
    }
}
