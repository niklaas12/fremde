package fantasyserver.fremde.selten;

import fantasyserver.fremde.Config;
import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.SeltenesWesen;
import fantasyserver.fremde.spawn.Ruhe;
import fantasyserver.fremde.spawn.Spawner;
import fantasyserver.fremde.unruhe.Stufe;
import fantasyserver.fremde.unruhe.Unruhe;
import fantasyserver.fremde.unruhe.UnruheDaten;
import fantasyserver.fremde.welt.FremdeDaten;
import fantasyserver.fremde.welt.Jahreszeit;
import fantasyserver.fremde.welt.Ringe;
import fantasyserver.fremde.wesen.Vorkommen;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.AABB;

import java.util.Optional;

/**
 * Spawnen der verborgenen und legendaeren Arten (docs/fremde/03-bestiarium.md, Abschnitt 2).
 * <ul>
 *     <li>Erkundung statt Lager: nur bei wenig Unruhe (hoechstens {@code max_unruhe}, Startwert "wachsam") und nie in
 *     bewohnten Gegenden.</li>
 *     <li>Verborgen: je Spawner-Intervall und Spieler ein eigener Wurf mit {@code chance}, zusaetzlich zu den normalen
 *     Spawns und ausserhalb der Obergrenzen. Hoechstens eine seltene Art je Region.</li>
 *     <li>Legendaer: einmal je Spieltag wird gewuerfelt, ob die Art unterwegs ist. Dann erscheint sie beim naechsten
 *     Spieler, der die Bedingungen erfuellt, und die Abklingzeit beginnt.</li>
 * </ul>
 */
public final class Selten
{
    private static final int VERSUCHE_ORT = 6;
    /** Mondphase von Level#getMoonPhase bei Neumond. */
    public static final int NEUMOND = 4;
    private static int ticks;

    /**
     * Warum eine seltene Art (nicht) erscheinen kann.
     */
    public enum Grund
    {
        JA, RING, SAISON, ZEIT, MOND, WETTER, UNRUHE, BEWOHNT, BIOM, LAGE
    }

    /**
     * Umstaende am Spieler.
     *
     * @param tageszeit  Tageszeit der Welt (0 bis 23999)
     * @param mondphase  0 = Vollmond, 4 = Neumond
     * @param regen      ob es am Spieler regnet
     * @param klar       ob der Himmel klar ist (kein Regen, kein Schnee, kein Gewitter)
     */
    public record Umstaende(int ring, Stufe stufe, double zivilGrad, String saison, long tageszeit, int mondphase, boolean regen, boolean klar)
    {
        public Umstaende(final int ring, final Stufe stufe, final double zivilGrad, final String saison, final long tageszeit, final int mondphase)
        {
            this(ring, stufe, zivilGrad, saison, tageszeit, mondphase, false, true);
        }

        public Umstaende(final int ring, final Stufe stufe, final double zivilGrad, final String saison, final long tageszeit, final int mondphase,
                         final boolean regen)
        {
            this(ring, stufe, zivilGrad, saison, tageszeit, mondphase, regen, !regen);
        }
    }

    /** Lage unter Hoehe 0 (Bergmoench). */
    public static final String TIEFE = "tiefer_untergrund";
    public static final int TIEFE_AB = 8;

    private Selten()
    {
    }

    // ---------------------------------------------------------------- Regeln (testbar)

    public static boolean zeitPasst(final String zeit, final long tageszeit)
    {
        final long t = Math.floorMod(tageszeit, 24000L);
        return switch (zeit)
        {
            case "tag" -> t < 12000;
            case "nacht" -> t >= 13000 && t < 23000;
            case "daemmerung" -> t >= 11500 && t < 13500 || t >= 22500;
            default -> true;
        };
    }

    /**
     * Bedingungen am Spieler: Ring, Jahreszeit, Tageszeit, Mond, Wetter, Unruhe, Zivilisation.
     */
    public static Grund amSpieler(final SeltenDefinition def, final Umstaende u)
    {
        final SeltenDefinition.Daten d = def.daten();
        if (!d.ringe().contains(u.ring()))
        {
            return Grund.RING;
        }
        if (u.saison() != null && !d.aktiv().contains(u.saison()))
        {
            return Grund.SAISON;
        }
        if (!zeitPasst(d.zeit(), u.tageszeit()))
        {
            return Grund.ZEIT;
        }
        if ("voll".equals(d.mondphase()) && u.mondphase() != 0 || "neu".equals(d.mondphase()) && u.mondphase() != NEUMOND)
        {
            return Grund.MOND;
        }
        if ("regen".equals(d.wetter()) && !u.regen() || "klar".equals(d.wetter()) && !u.klar())
        {
            return Grund.WETTER;
        }
        if (u.stufe().ordinal() > def.maxUnruhe().ordinal())
        {
            return Grund.UNRUHE;
        }
        if (Ruhe.bewohnt(u.zivilGrad()))
        {
            return Grund.BEWOHNT;
        }
        return Grund.JA;
    }

    /**
     * Bedingungen am Spawnort: Biom und Lage (Oberflaeche, Wasser unter freiem Himmel oder Untergrund).
     */
    public static Grund amOrt(final SeltenDefinition def, final Holder<Biome> biom, final Spawner.Lage lage)
    {
        final String l = switch (lage)
        {
            case OBERFLAECHE -> "oberflaeche";
            case WASSER, SEE -> "wasser";
            // Hoehlenwasser ist kein Fluss und kein Meer: Der Tiefennautilus kaeme sonst in einer Hoehle unter der Tiefsee
            case HOEHLENSEE -> Spawner.ORT_HOEHLENSEE;
            case UNTERGRUND, TIEFER_UNTERGRUND -> "untergrund";
            // Seltene Arten leben bisher nur in der Oberwelt
            case NETHERBODEN, LAVAUFER, LAVASEE -> "nether";
            case ENDBODEN, LEERE -> "end";
        };
        if (!def.daten().lage().contains(l) && !(lage == Spawner.Lage.TIEFER_UNTERGRUND && def.daten().lage().contains(TIEFE)))
        {
            return Grund.LAGE;
        }
        return Vorkommen.passt(biom, def.daten().biome()) ? Grund.JA : Grund.BIOM;
    }

    public static Umstaende umstaende(final ServerLevel level, final BlockPos pos)
    {
        return new Umstaende(Ringe.ring(Ringe.ringWert(level, pos)), Unruhe.stufe(level, pos),
                fantasyserver.fremde.zivil.Zivilisation.grad(level, pos), Jahreszeit.aktuell(level), level.getDayTime(), level.getMoonPhase(),
                level.isRaining() && level.getBiome(pos).value().getPrecipitationAt(pos) == net.minecraft.world.level.biome.Biome.Precipitation.RAIN,
                !level.isRaining());
    }

    // ---------------------------------------------------------------- Legenden

    /**
     * Neuer Spieltag: fuer jede legendaere Art, die nicht unterwegs ist und deren Abklingzeit vorbei ist, wird gewuerfelt.
     */
    public static void neuerTag(final MinecraftServer server)
    {
        final RandomSource zufall = server.overworld().getRandom();
        for (final SeltenDefinition def : SeltenRegister.alle())
        {
            if (def.legendaer())
            {
                neuerTag(server, def, zufall.nextDouble());
            }
        }
    }

    /**
     * @return true, wenn die Art jetzt unterwegs ist
     */
    public static boolean neuerTag(final MinecraftServer server, final SeltenDefinition def, final double wurf)
    {
        final FremdeDaten daten = FremdeDaten.get(server);
        final FremdeDaten.LegendenStand stand = daten.legende(def.id());
        if (stand.unterwegs())
        {
            return true;
        }
        if (daten.spieltag() < stand.abklingBis() || wurf >= def.daten().chanceProTag() * Config.SELTEN_FAKTOR_LEGENDEN.get())
        {
            return false;
        }
        daten.setzeLegende(def.id(), new FremdeDaten.LegendenStand(true, stand.abklingBis()));
        Fremde.LOGGER.info("Legende {} ist unterwegs", def.id());
        return true;
    }

    /**
     * Die Art ist erschienen: nicht mehr unterwegs, Abklingzeit ab heute.
     */
    public static void erschienen(final MinecraftServer server, final SeltenDefinition def)
    {
        final FremdeDaten daten = FremdeDaten.get(server);
        daten.setzeLegende(def.id(), new FremdeDaten.LegendenStand(false, daten.spieltag() + def.daten().abklingzeitTage()));
    }

    /**
     * Ein Spieler hat eine legendaere Art erlegt: Die Region faellt auf "Erwacht", und die Art kehrt fuer ihn nie wieder.
     */
    public static void legendeErlegt(final ServerLevel level, final Mob wesen, final ServerPlayer spieler)
    {
        final SeltenDefinition def = SeltenRegister.vonEntity(BuiltInRegistries.ENTITY_TYPE.getKey(wesen.getType()));
        final MinecraftServer server = level.getServer();
        if (def != null)
        {
            FremdeDaten.get(server).verwirke(def.id(), spieler.getUUID());
        }
        UnruheDaten.get(server).setze(Unruhe.region(wesen.blockPosition()), UnruheDaten.MAX, FremdeDaten.get(server).aktiveTicks());
        spieler.sendSystemMessage(Component.translatable("selten.fremde.legende_erlegt", wesen.getDisplayName())
                .withStyle(ChatFormatting.DARK_PURPLE));
    }

    // ---------------------------------------------------------------- Ablauf

    public static void onServerTick(final MinecraftServer server)
    {
        if (++ticks < Config.SPAWNER_INTERVALL.get() * 20)
        {
            return;
        }
        ticks = 0;
        final ServerLevel level = server.overworld();
        if (!Config.SELTEN_AKTIV.get() || SeltenRegister.alle().isEmpty() || level.players().isEmpty()
                || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING))
        {
            return;
        }
        for (final ServerPlayer p : level.players())
        {
            if (!p.isSpectator())
            {
                versuche(level, p);
            }
        }
    }

    private static void versuche(final ServerLevel level, final ServerPlayer spieler)
    {
        final RandomSource zufall = level.getRandom();
        final FremdeDaten daten = FremdeDaten.get(level.getServer());
        Umstaende u = null;
        for (final SeltenDefinition def : SeltenRegister.alle())
        {
            if (def.legendaer())
            {
                if (!daten.legende(def.id()).unterwegs() || daten.verwirkt(def.id(), spieler.getUUID()))
                {
                    continue;
                }
            }
            else if (zufall.nextDouble() >= def.daten().chance() * Config.SELTEN_FAKTOR_VERBORGEN.get())
            {
                continue;
            }
            if (u == null)
            {
                u = umstaende(level, spieler.blockPosition());
            }
            if (amSpieler(def, u) != Grund.JA)
            {
                continue;
            }
            // Wer nur in der Tiefe lebt, kommt nur zu Spielern, die selbst dort sind
            if (def.daten().lage().equals(java.util.List.of(TIEFE)) && spieler.getY() > TIEFE_AB)
            {
                continue;
            }
            final Mob wesen = spawnen(level, spieler, def, zufall);
            if (wesen != null && def.legendaer())
            {
                erschienen(level.getServer(), def);
            }
        }
    }

    private static Mob spawnen(final ServerLevel level, final ServerPlayer spieler, final SeltenDefinition def, final RandomSource zufall)
    {
        final Optional<EntityType<?>> typ = BuiltInRegistries.ENTITY_TYPE.getOptional(def.entity());
        if (typ.isEmpty())
        {
            return null;
        }
        for (int v = 0; v < VERSUCHE_ORT; v++)
        {
            final Optional<Spawner.Ort> ort = Spawner.ort(level, spieler, zufall);
            if (ort.isEmpty() || amOrt(def, level.getBiome(ort.get().pos()), ort.get().lage()) != Grund.JA)
            {
                continue;
            }
            if (seltenesInRegion(level, ort.get().pos()))
            {
                return null;
            }
            // Der Ort liegt weit genug von diesem Spieler weg, aber vielleicht direkt neben einem anderen
            final BlockPos p = ort.get().pos();
            if (level.getNearestPlayer(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, Config.SPAWNER_ABSTAND_MIN.get(), false) != null)
            {
                continue;
            }
            final Mob m = Spawner.spawne(level, typ.get(), ort.get().pos(), MobSpawnType.EVENT);
            if (m != null)
            {
                Fremde.LOGGER.debug("Seltene Art {} bei {}", def.id(), ort.get().pos());
                return m;
            }
        }
        return null;
    }

    public static boolean seltenesInRegion(final ServerLevel level, final BlockPos pos)
    {
        return seltenesImUmkreis(level, pos, Unruhe.regionGroesse() * 16.0);
    }

    /**
     * @return ob eine wilde seltene Art (nicht zahm) im Umkreis von {@code r} Bloecken lebt
     */
    public static boolean seltenesImUmkreis(final ServerLevel level, final BlockPos pos, final double r)
    {
        return !level.getEntitiesOfClass(Mob.class, new AABB(pos).inflate(r), e -> e instanceof SeltenesWesen s && !s.zahm() && e.isAlive()).isEmpty();
    }

    public static void zuruecksetzen()
    {
        ticks = 0;
    }
}
