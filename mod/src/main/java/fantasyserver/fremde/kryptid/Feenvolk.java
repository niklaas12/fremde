package fantasyserver.fremde.kryptid;

import fantasyserver.fremde.bestiarium.BestiariumWissen;
import fantasyserver.fremde.entity.Elfentanz;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Gnom;
import fantasyserver.fremde.entity.Klabautermann;
import fantasyserver.fremde.entity.Mahr;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.inhalt.FremdeSounds;
import fantasyserver.fremde.spawn.Ruhe;
import fantasyserver.fremde.unruhe.Unruhe;
import fantasyserver.fremde.welt.FremdeDaten;
import fantasyserver.fremde.zivil.Zivilisation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.entity.vehicle.ChestBoat;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Wann Gnom, Mahr und Klabautermann erscheinen. Alle drei kommen nicht ueber den normalen Spawner ({@code orte: ereignis}), sondern
 * an ihren eigenen Orten: Gnome nachts an den Feldern bewohnter Orte, die Mahr bei Schlafenden fern von Siedlungen, der
 * Klabautermann in Booten auf dem Meer. Die Fee spawnt normal. Alle Zahlen sind Startwerte (10-kryptiden.md, Abschnitt Feenvolk).
 */
public final class Feenvolk
{
    public static final int TAKT = 200;
    /** Eine Nacht hat etwa 55 Pruefungen: im Schnitt ein Gnom je Nacht, in jeder dritten keiner. */
    public static final double GNOM_CHANCE = 0.02;
    public static final int GNOM_MAX = 2;
    public static final double GNOM_WEITE = 48.0;
    public static final int GNOM_SUCHE = 24;
    /** So viele Spieltage bleiben die Gnome einer Region fern, wenn einer geschlagen wurde. */
    public static final int GROLL_TAGE = 3;
    public static final double MAHR_CHANCE = 0.25;
    /** Nach so vielen Ticks im Bett kommt die Mahr (der Schlaf dauert 100 Ticks, bis die Nacht vorbei ist). */
    public static final int MAHR_SCHLAF = 60;
    public static final int MAHR_UEBEL = 200;
    public static final int MAHR_SCHWACH = 1200;
    public static final double KLABAUTER_CHANCE = 0.03;
    /** Je Pruefung bei Vollmond auf passender Wiese; hoechstens ein Ring je Spieler und Nacht. */
    public static final double ELFEN_CHANCE = 0.02;
    public static final int ELFEN_NAH = 16;
    public static final int ELFEN_FERN = 28;
    /** In diesem Umkreis gibt es hoechstens einen Ring. */
    public static final double ELFEN_ABSTAND = 128.0;
    private static final Map<Long, Long> GROLL = new HashMap<>();
    private static final Map<UUID, Long> MAHR_NACHT = new HashMap<>();
    private static final Map<UUID, Long> KLABAUTER_TAG = new HashMap<>();
    private static final Map<UUID, Long> ELFEN_NACHT = new HashMap<>();

    private Feenvolk()
    {
    }

    public static void onServerTick(final MinecraftServer server)
    {
        final long tick = server.getTickCount();
        final ServerLevel level = server.overworld();
        if (!level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING))
        {
            return;
        }
        for (final ServerPlayer p : List.copyOf(level.players()))
        {
            if (p.isSpectator())
            {
                continue;
            }
            if (p.isSleeping() && p.getSleepTimer() == MAHR_SCHLAF)
            {
                pruefeMahr(level, p);
            }
            if (tick % TAKT != 0)
            {
                continue;
            }
            if (p.getVehicle() instanceof Boat boot)
            {
                pruefeKlabautermann(level, p, boot);
            }
            else
            {
                pruefeGnom(level, p);
                pruefeElfentanz(level, p);
            }
        }
    }

    // ---------------------------------------------------------------- Gnom

    private static void pruefeGnom(final ServerLevel level, final ServerPlayer p)
    {
        final BlockPos pos = p.blockPosition();
        final RandomSource zufall = level.getRandom();
        if (level.isDay() || !Ruhe.bewohnt(Zivilisation.grad(level, pos)) || groll(level, pos) || zufall.nextDouble() >= GNOM_CHANCE
                || level.getEntitiesOfClass(Gnom.class, new AABB(pos).inflate(GNOM_WEITE)).size() >= GNOM_MAX)
        {
            return;
        }
        final BlockPos feld = feld(level, pos, zufall);
        if (feld != null)
        {
            rufeGnom(level, feld);
        }
    }

    /** Ein Feld mit Feldfrucht unter freiem Himmel in der Naehe, sonst null. */
    public static BlockPos feld(final ServerLevel level, final BlockPos um, final RandomSource zufall)
    {
        for (int i = 0; i < 24; i++)
        {
            final BlockPos p = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    um.offset(zufall.nextInt(2 * GNOM_SUCHE + 1) - GNOM_SUCHE, 0, zufall.nextInt(2 * GNOM_SUCHE + 1) - GNOM_SUCHE));
            if (level.getBlockState(p).getBlock() instanceof CropBlock)
            {
                return p;
            }
        }
        return null;
    }

    public static Gnom rufeGnom(final ServerLevel level, final BlockPos feld)
    {
        final Gnom g = FremdeEntities.GNOM.get().create(level);
        if (g == null)
        {
            return null;
        }
        g.moveTo(feld.getX() + 0.5, feld.getY(), feld.getZ() + 0.5, level.getRandom().nextFloat() * 360f, 0);
        g.setzeZuhause(feld);
        level.addFreshEntity(g);
        return g;
    }

    /** Sind die Gnome dieser Region gerade gekraenkt? */
    public static boolean groll(final ServerLevel level, final BlockPos pos)
    {
        final Long bis = GROLL.get(Unruhe.region(pos));
        return bis != null && FremdeDaten.get(level.getServer()).spieltag() < bis;
    }

    /** Ein Gnom wurde geschlagen: Alle Gnome der Gegend verschwinden, und die Region bleibt {@link #GROLL_TAGE} Spieltage ohne Gnome. */
    public static void vertreibe(final ServerLevel level, final BlockPos pos)
    {
        GROLL.put(Unruhe.region(pos), FremdeDaten.get(level.getServer()).spieltag() + GROLL_TAGE);
        for (final Gnom g : level.getEntitiesOfClass(Gnom.class, new AABB(pos).inflate(GNOM_WEITE)))
        {
            level.sendParticles(ParticleTypes.POOF, g.getX(), g.getY() + 0.4, g.getZ(), 8, 0.2, 0.3, 0.2, 0.02);
            g.discard();
        }
    }

    // ---------------------------------------------------------------- Mahr

    private static void pruefeMahr(final ServerLevel level, final ServerPlayer p)
    {
        final long tag = FremdeDaten.get(level.getServer()).spieltag();
        if (Long.valueOf(tag).equals(MAHR_NACHT.get(p.getUUID())))
        {
            return;
        }
        MAHR_NACHT.put(p.getUUID(), tag);
        final BlockPos pos = p.blockPosition();
        if (!Ruhe.bewohnt(Zivilisation.grad(level, pos)) && level.getRandom().nextDouble() < MAHR_CHANCE * Vorzeichen.anteil(level, "mahr", pos))
        {
            drueckt(level, p);
        }
    }

    public static boolean traegtHuehnergott(final Player p)
    {
        return p.getInventory().hasAnyMatching(s -> s.is(FremdeItems.HUEHNERGOTT.get()));
    }

    /**
     * Die Mahr setzt sich auf den Schlaefer: Er erwacht vor dem Morgen, mit Uebelkeit und Schwaeche.
     *
     * @return die Mahr, oder null, wenn ein Huehnergott sie fernhaelt
     */
    public static Mahr drueckt(final ServerLevel level, final ServerPlayer p)
    {
        if (traegtHuehnergott(p))
        {
            return null;
        }
        final Mahr mahr = FremdeEntities.MAHR.get().create(level);
        if (mahr == null)
        {
            return null;
        }
        mahr.moveTo(p.getX(), p.getY() + 0.3, p.getZ(), p.getYRot() + 180f, 0);
        level.addFreshEntity(mahr);
        if (p.isSleeping())
        {
            p.stopSleepInBed(true, true);
        }
        p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, MAHR_UEBEL));
        p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, MAHR_SCHWACH));
        p.displayClientMessage(Component.translatable("mahr.fremde.erwacht"), true);
        level.playSound(null, p.blockPosition(), FremdeSounds.MAHR_RUF.get(), SoundSource.HOSTILE, 1f, 0.6f);
        Kryptiden.erfahren(p, mahr, BestiariumWissen.GESICHTET);
        return mahr;
    }

    // ---------------------------------------------------------------- Klabautermann

    private static void pruefeKlabautermann(final ServerLevel level, final ServerPlayer p, final Boat boot)
    {
        final long tag = FremdeDaten.get(level.getServer()).spieltag();
        final BlockPos pos = p.blockPosition();
        if (boot.getControllingPassenger() != p || Long.valueOf(tag).equals(KLABAUTER_TAG.get(p.getUUID())) || !anheuerbar(boot)
                || Ruhe.bewohnt(Zivilisation.grad(level, pos)) || level.getRandom().nextDouble() >= KLABAUTER_CHANCE * Vorzeichen.anteil(level, "klabautermann", pos))
        {
            return;
        }
        KLABAUTER_TAG.put(p.getUUID(), tag);
        anheuern(level, boot);
    }

    /** Ein Boot mit freiem Platz und ohne Klabautermann (Kistenboote haben nur einen Platz). */
    public static boolean anheuerbar(final Boat boot)
    {
        return !(boot instanceof ChestBoat) && boot.getPassengers().size() < 2 && boot.getPassengers().stream().noneMatch(e -> e instanceof Klabautermann);
    }

    /** Setzt einen Klabautermann ins Boot. */
    public static Klabautermann anheuern(final ServerLevel level, final Boat boot)
    {
        if (!anheuerbar(boot))
        {
            return null;
        }
        final Klabautermann k = FremdeEntities.KLABAUTERMANN.get().create(level);
        if (k == null)
        {
            return null;
        }
        k.moveTo(boot.getX(), boot.getY(), boot.getZ(), boot.getYRot(), 0);
        k.setInvisible(true);
        level.addFreshEntity(k);
        if (!k.startRiding(boot, true))
        {
            k.discard();
            return null;
        }
        return k;
    }

    // ---------------------------------------------------------------- Elfentanz

    private static void pruefeElfentanz(final ServerLevel level, final ServerPlayer p)
    {
        final long tag = FremdeDaten.get(level.getServer()).spieltag();
        final BlockPos pos = p.blockPosition();
        if (level.isDay() || level.getMoonPhase() != 0 || Long.valueOf(tag).equals(ELFEN_NACHT.get(p.getUUID())) || Ruhe.bewohnt(Zivilisation.grad(level, pos))
                || level.getRandom().nextDouble() >= ELFEN_CHANCE * Vorzeichen.anteil(level, "elfentanz", pos)
                || !level.getEntitiesOfClass(Elfentanz.class, new AABB(pos).inflate(ELFEN_ABSTAND)).isEmpty())
        {
            return;
        }
        final BlockPos platz = wiese(level, pos, level.getRandom());
        if (platz != null && rufeElfentanz(level, platz) != null)
        {
            ELFEN_NACHT.put(p.getUUID(), tag);
        }
    }

    /** Der ebenste von einigen Plaetzen auf Gras in {@link #ELFEN_NAH} bis {@link #ELFEN_FERN} Bloecken Abstand, sonst null. */
    public static BlockPos wiese(final ServerLevel level, final BlockPos um, final RandomSource zufall)
    {
        BlockPos best = null;
        int beste = Integer.MAX_VALUE;
        for (int i = 0; i < 16 && beste > 0; i++)
        {
            final double w = zufall.nextDouble() * 2 * Math.PI;
            final double r = ELFEN_NAH + zufall.nextDouble() * (ELFEN_FERN - ELFEN_NAH);
            final BlockPos p = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    um.offset((int) Math.round(Math.sin(w) * r), 0, (int) Math.round(Math.cos(w) * r)));
            if (level.getBlockState(p.below()).is(Blocks.GRASS_BLOCK) && level.getFluidState(p).isEmpty())
            {
                final int u = unebenheit(level, p);
                if (u < beste)
                {
                    beste = u;
                    best = p;
                }
            }
        }
        return best;
    }

    /** Summe der Hoehenunterschiede am Rand des Rings: Am Hang steckten die Elfen halb im Boden. */
    private static int unebenheit(final ServerLevel level, final BlockPos mitte)
    {
        int summe = 0;
        for (int dx = -3; dx <= 3; dx += 3)
        {
            for (int dz = -3; dz <= 3; dz += 3)
            {
                summe += Math.abs(level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, mitte.getX() + dx, mitte.getZ() + dz) - mitte.getY());
            }
        }
        return summe;
    }

    public static Elfentanz rufeElfentanz(final ServerLevel level, final BlockPos platz)
    {
        final Elfentanz e = FremdeEntities.ELFENTANZ.get().create(level);
        if (e == null)
        {
            return null;
        }
        e.moveTo(platz.getX() + 0.5, platz.getY(), platz.getZ() + 0.5, 0, 0);
        level.addFreshEntity(e);
        return e;
    }

    public static void zuruecksetzen()
    {
        ELFEN_NACHT.clear();
        Reigen.zuruecksetzen();
        GROLL.clear();
        MAHR_NACHT.clear();
        KLABAUTER_TAG.clear();
    }
}
