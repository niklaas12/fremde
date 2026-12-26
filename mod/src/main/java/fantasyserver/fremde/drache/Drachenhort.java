package fantasyserver.fremde.drache;

import fantasyserver.fremde.Config;
import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.EchterDrache;
import fantasyserver.fremde.entity.Hortwaechter;
import fantasyserver.fremde.inhalt.FremdeItems;
import fantasyserver.fremde.kompat.Herkunft;
import fantasyserver.fremde.spawn.Einbruch;
import fantasyserver.fremde.spawn.Ruhe;
import fantasyserver.fremde.spawn.Spawner;
import fantasyserver.fremde.unruhe.Stufe;
import fantasyserver.fremde.unruhe.Unruhe;
import fantasyserver.fremde.welt.FremdeDaten;
import fantasyserver.fremde.welt.Ringe;
import fantasyserver.fremde.wesen.Vorkommen;
import fantasyserver.fremde.zivil.Zivilisation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Drachenhorte (docs/fremde/12-drachen.md, Abschnitt 12). Sie entstehen nicht mit der Welt, sondern als Ereignis: In einer erwachten
 * Region von Ring 4 sucht sich ein echter Drache eine grosse Hoehle unter Bergen oder Badlands. Element und Stufe entscheiden sich dabei
 * ({@link #waehleElement}, {@link #waehleStufe}). So geht es auch auf vorgenerierten Welten.
 */
public final class Drachenhort
{
    /** So weit liegen zwei Horte mindestens auseinander. */
    public static final double ABSTAND = 512;
    public static final int SUCHE_VON = 40;
    public static final int SUCHE_BIS = 112;
    /** So viele Bloecke Fels liegen mindestens ueber der Hoehle. */
    public static final int DECKE = 14;
    /** So nah weckt ein bekannter Dieb den Drachen, sobald er wiederkommt. */
    public static final double DIEB_WEITE = 32;
    public static final int DIEB_TAGE = 3;
    public static final double RAUCH_WEITE = 256;
    public static final double KARTE_WEITE = 2048;
    /** So weit liegen zwei uralte Drachen mindestens auseinander. */
    public static final double ABSTAND_URALT = 1024;
    /** Unter dieser Hoehe wohnt meist ein Erddrache. */
    public static final int TIEFE = 0;
    public static final double CHANCE_ALT = 0.25;
    public static final double CHANCE_URALT = 0.08;
    private static final List<String> BIOME = List.of("#fremde:berge", "#fremde:badlands", "#fremde:dunkelwald");
    /** Unter dieser Hoehe wohnen auch Schattendrachen. */
    public static final int FINSTER = -32;
    /** Ab dieser Hoehe kann auf einem Berg ein Luftdrache horsten. */
    public static final int GIPFEL = 130;
    /** So weit ist es vom Hort am Ufer hoechstens bis zu tiefem Wasser. */
    public static final int UFER_WEITE = 12;
    private static final List<String> UFER_BIOME = List.of("#fremde:strand", "#fremde:fluss", "#fremde:ozean");
    /** Pruefungen (je 5 Sekunden), nach denen ein verschwundener Drache ersetzt wird. */
    private static final int FEHLT_BIS = 6;
    private static final int VERSUCHE = 48;
    private static int ticks;

    public enum Grund
    {
        JA, RING, UNRUHE, BEWOHNT, RUHE, NAH
    }

    /** Wo ein Hort liegt: in einer Hoehle (Feuer, Erde, Dunkelheit), am Ufer (Wasser), auf einem Gipfel (Luft) oder zwischen Blueten (Licht). */
    public enum Lage
    {
        HOEHLE, UFER, GIPFEL, BLUETE
    }

    public record Fund(BlockPos pos, Lage lage)
    {
    }

    private Drachenhort()
    {
    }

    public static void register(final IEventBus bus)
    {
        bus.addListener(EventPriority.LOWEST, Drachenhort::onAbbau);
        bus.addListener(Drachenhort::onZiel);
    }

    // ---------------------------------------------------------------- Regeln

    public static Grund pruefe(final ServerLevel level, final BlockPos pos)
    {
        if (Ringe.ring(Ringe.ringWert(level, pos)) < 4)
        {
            return Grund.RING;
        }
        if (Unruhe.stufe(level.getServer(), pos) != Stufe.ERWACHT)
        {
            return Grund.UNRUHE;
        }
        if (Ruhe.bewohnt(Zivilisation.grad(level, pos)))
        {
            return Grund.BEWOHNT;
        }
        final HortDaten daten = HortDaten.get(level);
        if (daten.ruhtBis(Unruhe.region(pos)) > FremdeDaten.get(level.getServer()).spieltag())
        {
            return Grund.RUHE;
        }
        return daten.naechster(pos, ABSTAND) != null ? Grund.NAH : Grund.JA;
    }

    public static void onServerTick(final MinecraftServer server)
    {
        ticks++;
        final ServerLevel level = server.overworld();
        if (level.players().isEmpty())
        {
            return;
        }
        if (ticks % 20 == 0)
        {
            waechterDienst(level, ticks % 100 == 0);
        }
        if (ticks % (Config.SPAWNER_INTERVALL.get() * 20) != 0 || !Config.HORT_AKTIV.get() || level.getDifficulty() == Difficulty.PEACEFUL
                || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING))
        {
            return;
        }
        for (final ServerPlayer p : List.copyOf(level.players()))
        {
            if (!p.isSpectator() && level.getRandom().nextDouble() < Config.HORT_CHANCE.get() && pruefe(level, p.blockPosition()) == Grund.JA)
            {
                suche(level, p.blockPosition(), level.getRandom()).ifPresent(ort -> entstehe(level, ort.pos(), ort.lage(), Unruhe.region(p.blockPosition())));
            }
        }
    }

    /** Rauch im Fernrohr, wiederkehrende Diebe, und Ersatz fuer einen Drachen, der ohne zu sterben verschwunden ist. */
    private static void waechterDienst(final ServerLevel level, final boolean nachsehen)
    {
        final HortDaten daten = HortDaten.get(level);
        final long heute = FremdeDaten.get(level.getServer()).spieltag();
        for (final Map.Entry<Long, HortDaten.Hort> e : daten.alle().entrySet())
        {
            final BlockPos pos = BlockPos.of(e.getKey());
            for (final ServerPlayer p : level.players())
            {
                if (p.isScoping() && p.blockPosition().atY(0).distSqr(pos.atY(0)) <= RAUCH_WEITE * RAUCH_WEITE)
                {
                    rauch(level, pos, p, e.getValue().stufe() == Drachenstufe.HEILIG);
                }
            }
            if (!level.isPositionEntityTicking(pos))
            {
                continue;
            }
            final EchterDrache drache = drache(level, pos);
            if (drache != null && drache.schlaeft())
            {
                level.players().stream().filter(p -> p.isAlive() && !p.isCreative() && !p.isSpectator() && e.getValue().dieb(p.getUUID(), heute)
                        && p.distanceToSqr(Vec3.atCenterOf(pos)) <= DIEB_WEITE * DIEB_WEITE).findFirst().ifPresent(drache::verfolge);
            }
            if (nachsehen && e.getValue().fehlt(drache != null) >= FEHLT_BIS)
            {
                final EchterDrache neu = setzeDrachen(level, pos, e.getValue().region(), e.getValue().element(), e.getValue().stufe());
                if (neu != null)
                {
                    daten.neuerDrache(pos, neu.getUUID());
                }
            }
        }
    }

    /** Rauch ueber dem Berg, ueber einem Heiligtum eine Lichtsaeule, nur fuer den, der durchs Fernrohr sieht. */
    private static void rauch(final ServerLevel level, final BlockPos pos, final ServerPlayer p, final boolean heilig)
    {
        if (!level.isLoaded(pos))
        {
            return;
        }
        final int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ());
        if (heilig)
        {
            level.sendParticles(p, ParticleTypes.END_ROD, true, pos.getX() + 0.5, y + 12, pos.getZ() + 0.5, 40, 0.4, 8, 0.4, 0.01);
            return;
        }
        level.sendParticles(p, ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, true, pos.getX() + 0.5, y + 1, pos.getZ() + 0.5, 4, 1.2, 0.5, 1.2, 0.01);
    }

    /** Der Drache dieses Horts, wenn er geladen ist und lebt. */
    public static EchterDrache drache(final ServerLevel level, final BlockPos pos)
    {
        final HortDaten.Hort hort = HortDaten.get(level).hort(pos);
        return hort != null && level.getEntity(hort.drache()) instanceof EchterDrache d && d.isAlive() ? d : null;
    }

    // ---------------------------------------------------------------- Ort

    /** Sucht eine grosse Hoehle unter Bergen, ein flaches Ufer oder einen Gipfel, nicht zu nah am Spieler und nicht in der Naehe bewohnter Orte. */
    public static Optional<Fund> suche(final ServerLevel level, final BlockPos um, final RandomSource zufall)
    {
        for (int i = 0; i < VERSUCHE; i++)
        {
            final double winkel = zufall.nextDouble() * Math.PI * 2;
            final double r = SUCHE_VON + zufall.nextDouble() * (SUCHE_BIS - SUCHE_VON);
            final BlockPos spalte = um.offset((int) (Math.cos(winkel) * r), 0, (int) (Math.sin(winkel) * r));
            if (!level.isLoaded(spalte) || !level.isPositionEntityTicking(spalte))
            {
                continue;
            }
            final int oben = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spalte.getX(), spalte.getZ());
            final BlockPos oberflaeche = spalte.atY(oben);
            final Lage lage = lage(level.getBiome(oberflaeche), oben, zufall);
            if (lage != Lage.HOEHLE)
            {
                if (offen(level, oberflaeche) && (lage != Lage.UFER || ufer(level, oberflaeche)) && !Einbruch.bewohntNahe(level, oberflaeche, Einbruch.ABSTAND_BEWOHNT)
                        && bett(level, oberflaeche) != null)
                {
                    return Optional.of(new Fund(oberflaeche, lage));
                }
                continue;
            }
            final int spanne = oben - DECKE - (level.getMinBuildHeight() + 12);
            if (spanne <= 0 || !Vorkommen.passt(level.getBiome(spalte.atY(oben)), BIOME))
            {
                continue;
            }
            BlockPos p = spalte.atY(oben - DECKE - zufall.nextInt(spanne));
            for (int tiefer = 0; tiefer < 24 && level.getBlockState(p.below()).isAir(); tiefer++)
            {
                p = p.below();
            }
            if (hoehle(level, p) && !Einbruch.bewohntNahe(level, p, Einbruch.ABSTAND_BEWOHNT) && bett(level, p) != null)
            {
                return Optional.of(new Fund(p, Lage.HOEHLE));
            }
        }
        return Optional.empty();
    }

    /** Wonach in dieser Spalte gesucht wird. Unter Bluetenwiesen und Gipfeln liegen auch Hoehlen, deshalb entscheidet der Zufall mit. */
    private static Lage lage(final net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> biom, final int oben, final RandomSource zufall)
    {
        if (Vorkommen.passt(biom, UFER_BIOME))
        {
            return Lage.UFER;
        }
        if (Vorkommen.passt(biom, List.of("#fremde:bluetenhain")) && zufall.nextInt(2) == 0)
        {
            return Lage.BLUETE;
        }
        return oben >= GIPFEL && zufall.nextInt(3) == 0 && Vorkommen.passt(biom, List.of("#fremde:berge")) ? Lage.GIPFEL : Lage.HOEHLE;
    }

    /** Grosse Hoehle: in 9 x 9 Bloecken zu zwei Dritteln begehbarer Boden mit vier Bloecken Luft, in der Mitte sechs. */
    public static boolean hoehle(final ServerLevel level, final BlockPos p)
    {
        if (!level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP) || luft(level, p) < 6 || level.canSeeSky(p))
        {
            return false;
        }
        int gut = 0;
        for (int dx = -4; dx <= 4; dx++)
        {
            for (int dz = -4; dz <= 4; dz++)
            {
                for (int dy = 2; dy >= -2; dy--)
                {
                    final BlockPos q = p.offset(dx, dy, dz);
                    if (level.getBlockState(q.below()).isFaceSturdy(level, q.below(), Direction.UP) && luft(level, q) >= 4)
                    {
                        gut++;
                        break;
                    }
                }
            }
        }
        return gut >= 54;
    }

    /** Freier Platz unter offenem Himmel: in 9 x 9 Bloecken gut die Haelfte begehbar, hoechstens zwei Bloecke hoeher oder tiefer. */
    public static boolean offen(final ServerLevel level, final BlockPos p)
    {
        if (!level.canSeeSky(p) || !begehbar(level, p))
        {
            return false;
        }
        int gut = 0;
        for (int dx = -4; dx <= 4; dx++)
        {
            for (int dz = -4; dz <= 4; dz++)
            {
                for (int dy = 2; dy >= -2; dy--)
                {
                    if (begehbar(level, p.offset(dx, dy, dz)))
                    {
                        gut++;
                        break;
                    }
                }
            }
        }
        return gut >= 45;
    }

    /** Fester Boden, darueber drei Bloecke frei. Schnee und Gras stoeren nicht. */
    private static boolean begehbar(final ServerLevel level, final BlockPos p)
    {
        if (!level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP))
        {
            return false;
        }
        for (int i = 0; i < 3; i++)
        {
            if (!level.getBlockState(p.above(i)).canBeReplaced() || !level.getFluidState(p.above(i)).isEmpty())
            {
                return false;
            }
        }
        return true;
    }

    /** Liegt in {@link #UFER_WEITE} Bloecken genug Wasser, das mindestens zwei Bloecke tief ist? */
    public static boolean ufer(final ServerLevel level, final BlockPos p)
    {
        int n = 0;
        for (int dx = -UFER_WEITE; dx <= UFER_WEITE; dx += 2)
        {
            for (int dz = -UFER_WEITE; dz <= UFER_WEITE; dz += 2)
            {
                for (int dy = 0; dy >= -4; dy--)
                {
                    final BlockPos q = p.offset(dx, dy, dz);
                    if (level.getFluidState(q).is(FluidTags.WATER))
                    {
                        n += level.getFluidState(q.below()).is(FluidTags.WATER) ? 1 : 0;
                        break;
                    }
                }
            }
        }
        return n >= 20;
    }

    private static int luft(final ServerLevel level, final BlockPos p)
    {
        int n = 0;
        while (n < 6 && level.getBlockState(p.above(n)).isAir())
        {
            n++;
        }
        return n;
    }

    /** Schlafplatz des Drachen neben dem Gold: frei, mit festem Boden unter der Mitte. Grosse Drachen brauchen mehr Platz. */
    public static BlockPos bett(final ServerLevel level, final BlockPos hort, final Drachenelement element, final Drachenstufe stufe)
    {
        return platzFuer(level, hort, typ(element), stufe, 2, 7);
    }

    private static BlockPos bett(final ServerLevel level, final BlockPos hort)
    {
        return bett(level, hort, Drachenelement.FEUER, Drachenstufe.ERWACHSEN);
    }

    public static EntityType<? extends EchterDrache> typ(final Drachenelement element)
    {
        return switch (element)
        {
            case FEUER -> FremdeEntities.FEUERDRACHE.get();
            case ERDE -> FremdeEntities.ERDDRACHE.get();
            case WASSER -> FremdeEntities.WASSERDRACHE.get();
            case LUFT -> FremdeEntities.LUFTDRACHE.get();
            case LICHT -> FremdeEntities.LICHTDRACHE.get();
            case DUNKELHEIT -> FremdeEntities.SCHATTENDRACHE.get();
        };
    }

    /** Ein Klang des wilden Drachen dieses Elements: ambient, odem und so weiter. */
    public static net.minecraft.sounds.SoundEvent klang(final Drachenelement element, final String art)
    {
        final var typ = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(typ(element));
        return net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.get(typ.withPath("entity." + typ.getPath() + "." + art));
    }

    /** Freier Platz fuer einen Drachen dieser Stufe, oder null. */
    public static BlockPos platzFuer(final ServerLevel level, final BlockPos um, final EntityType<?> typ, final Drachenstufe stufe, final int von, final int bis)
    {
        return platz(level, um, typ.getDimensions().scale((float) stufe.groesse), von, bis);
    }

    static BlockPos platz(final ServerLevel level, final BlockPos um, final EntityDimensions masse, final int von, final int bis)
    {
        for (int r = von; r <= bis; r++)
        {
            for (int i = 0; i < 16; i++)
            {
                final double w = Math.PI * i / 8;
                for (int dy = 1; dy >= -1; dy--)
                {
                    final BlockPos p = um.offset((int) Math.round(Math.cos(w) * r), dy, (int) Math.round(Math.sin(w) * r));
                    final AABB raum = masse.makeBoundingBox(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
                    if (level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP) && level.noCollision(raum) && !raum.intersects(new AABB(um))
                            && level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, raum).isEmpty() && level.getFluidState(p).isEmpty())
                    {
                        return p;
                    }
                }
            }
        }
        return null;
    }

    // ---------------------------------------------------------------- Errichten

    /** In Hoehlen: in Badlands immer Feuer, unter Dunkelwald immer Dunkelheit, ganz unten Erde oder Dunkelheit, in der Tiefe meist Erde, sonst ueberwiegend Feuer. */
    public static Drachenelement waehleElement(final boolean badlands, final boolean dunkelwald, final int y, final double wurf)
    {
        if (!badlands && (dunkelwald || y < FINSTER && wurf >= 0.5 && wurf < 0.9))
        {
            return Drachenelement.DUNKELHEIT;
        }
        return !badlands && wurf < (y < TIEFE ? 0.8 : 0.3) ? Drachenelement.ERDE : Drachenelement.FEUER;
    }

    /** @param uraltNah ob in {@link #ABSTAND_URALT} Bloecken schon ein uralter wohnt, dann hoechstens alt */
    public static Drachenstufe waehleStufe(final boolean uraltNah, final double wurf)
    {
        return wurf < CHANCE_URALT && !uraltNah ? Drachenstufe.URALT : wurf < CHANCE_URALT + CHANCE_ALT ? Drachenstufe.ALT : Drachenstufe.ERWACHSEN;
    }

    /** Ein Hort entsteht von selbst: Element nach dem Ort, Stufe nach dem Zufall, aber nie groesser, als die Hoehle Platz hat. */
    private static void entstehe(final ServerLevel level, final BlockPos pos, final Lage lage, final long region)
    {
        final Drachenelement element = switch (lage)
        {
            case UFER -> Drachenelement.WASSER;
            case GIPFEL -> Drachenelement.LUFT;
            case BLUETE -> Drachenelement.LICHT;
            case HOEHLE ->
            {
                final var biom = level.getBiome(pos.atY(level.getSeaLevel() + 40));
                yield waehleElement(Vorkommen.passt(biom, List.of("#fremde:badlands")), Vorkommen.passt(biom, List.of("#fremde:dunkelwald")), pos.getY(), level.getRandom().nextDouble());
            }
        };
        Drachenstufe stufe = waehleStufe(HortDaten.get(level).wohnt(Drachenstufe.URALT, pos, ABSTAND_URALT), level.getRandom().nextDouble());
        if (level.getRandom().nextDouble() < Heiligtum.CHANCE && !HortDaten.get(level).wohnt(Drachenstufe.HEILIG, pos, Heiligtum.ABSTAND)
                && Heiligtum.plaetze(level, pos).size() >= Heiligtum.MINDESTENS)
        {
            stufe = Drachenstufe.HEILIG;
        }
        while (stufe != Drachenstufe.ERWACHSEN && bett(level, pos, element, stufe) == null)
        {
            stufe = Drachenstufe.values()[stufe.ordinal() - 1];
        }
        errichte(level, pos, region, element, stufe);
    }

    /** Legt den Hort an, dazu den schlafenden Drachen und zwei bis drei Hortwaechter, bei einem Heiligen statt ihrer die Siegelsteine. Junge Drachen haben keinen Hort. */
    public static EchterDrache errichte(final ServerLevel level, final BlockPos pos, final long region, final Drachenelement element, final Drachenstufe stufe)
    {
        final boolean heilig = stufe == Drachenstufe.HEILIG;
        if (heilig && Heiligtum.plaetze(level, pos).size() < Heiligtum.MINDESTENS)
        {
            return null;
        }
        final EchterDrache drache = setzeDrachen(level, pos, region, element, stufe);
        if (drache == null)
        {
            return null;
        }
        level.setBlock(pos, FremdeItems.DRACHENHORT.get().defaultBlockState().setValue(DrachenhortBlock.BEWACHT, true), Block.UPDATE_ALL);
        if (level.getBlockEntity(pos) instanceof DrachenhortBlockEntity hort)
        {
            hort.setLootTable(DrachenhortBlockEntity.beute(element, stufe), level.getRandom().nextLong());
        }
        HortDaten.get(level).neu(pos, region, drache.getUUID(), element, stufe);
        if (heilig)
        {
            // Erst jetzt: Der Drache liegt schon, kein Stein steht in ihm
            final List<BlockPos> steine = Heiligtum.plaetze(level, pos).stream().filter(p -> !new AABB(p).expandTowards(0, 1, 0).intersects(drache.getBoundingBox())).toList();
            Heiligtum.setzeSteine(level, steine, element);
            HortDaten.get(level).setzeSiegel(pos, steine);
        }
        final int anzahl = heilig ? 0 : 2 + level.getRandom().nextInt(2);
        for (int i = 0; i < anzahl; i++)
        {
            final BlockPos p = platz(level, pos, FremdeEntities.HORTWAECHTER.get().getDimensions(), 3, 6);
            if (p != null && Spawner.spawne(level, FremdeEntities.HORTWAECHTER.get(), p, MobSpawnType.EVENT) instanceof Hortwaechter w)
            {
                w.setzeHort(pos);
                drache.nimmWaechter(w);
            }
        }
        Fremde.LOGGER.info("Drachenhort bei {}: {}, {}", pos, element, stufe);
        return drache;
    }

    private static EchterDrache setzeDrachen(final ServerLevel level, final BlockPos hort, final long region, final Drachenelement element, final Drachenstufe stufe)
    {
        final BlockPos bett = bett(level, hort, element, stufe);
        if (bett == null || !(Spawner.spawne(level, typ(element), bett, MobSpawnType.EVENT) instanceof EchterDrache d))
        {
            return null;
        }
        d.setzeStufe(stufe);
        d.setzeRegion(region);
        d.setzeHort(hort, bett);
        return d;
    }

    /** Der Drache ist gefallen: Der Hort gehoert dem Sieger, und in der Region entsteht lange kein neuer. */
    public static void gefallen(final ServerLevel level, final BlockPos pos)
    {
        final HortDaten daten = HortDaten.get(level);
        final HortDaten.Hort hort = daten.hort(pos);
        if (hort == null)
        {
            return;
        }
        daten.setzeRuhe(hort.region(), FremdeDaten.get(level.getServer()).spieltag() + Config.HORT_ABKLING.get());
        Heiligtum.erloesche(level, hort);
        daten.entferne(pos);
        if (level.getBlockState(pos).is(FremdeItems.DRACHENHORT.get()))
        {
            level.setBlock(pos, level.getBlockState(pos).setValue(DrachenhortBlock.BEWACHT, false), Block.UPDATE_ALL);
        }
    }

    // ---------------------------------------------------------------- Frevel und Laerm

    /** Ein Spieler nimmt etwas aus einem bewachten Hort. Der Drache wacht auf und merkt sich den Dieb {@link #DIEB_TAGE} Spieltage. */
    public static void frevel(final ServerLevel level, final BlockPos pos, final Player dieb)
    {
        final HortDaten daten = HortDaten.get(level);
        if (dieb.isCreative() || dieb.isSpectator() || daten.hort(pos) == null)
        {
            return;
        }
        final long heute = FremdeDaten.get(level.getServer()).spieltag();
        final boolean neu = !daten.hort(pos).dieb(dieb.getUUID(), heute);
        daten.merkeDieb(pos, dieb.getUUID(), heute + DIEB_TAGE);
        if (neu)
        {
            final Drachenelement element = daten.hort(pos).element();
            final boolean offen = element == Drachenelement.WASSER || element == Drachenelement.LUFT || element == Drachenelement.LICHT;
            dieb.displayClientMessage(Component.translatable("drache.fremde.frevel" + (offen ? ".offen" : "")), true);
            level.playSound(null, pos, klang(element, "ambient"), SoundSource.HOSTILE, 3f, 0.7f);
        }
        final EchterDrache drache = drache(level, pos);
        if (drache != null)
        {
            drache.verfolge(dieb);
        }
    }

    private static void onAbbau(final BlockEvent.BreakEvent e)
    {
        if (e.isCanceled() || !(e.getLevel() instanceof ServerLevel level) || e.getPlayer().isCreative() || e.getPlayer().isSpectator()
                || Herkunft.drachenblut(e.getPlayer()))
        {
            return;
        }
        level.getEntitiesOfClass(EchterDrache.class, new AABB(e.getPos()).inflate(EchterDrache.LAERM_WEITE), EchterDrache::schlaeft)
                .forEach(d -> d.laerm(e.getPlayer()));
    }

    /** Drakonoide greifen niemanden mit Drachenblut in den Adern an (NeoOrigins), ausser er hat angefangen. */
    private static void onZiel(final LivingChangeTargetEvent e)
    {
        if (e.getNewAboutToBeSetTarget() instanceof Player p && e.getEntity().getLastHurtByMob() != p
                && (e.getEntity() instanceof Hortwaechter || e.getEntity() instanceof fantasyserver.fremde.entity.Schuppling) && Herkunft.drachenblut(p))
        {
            e.setCanceled(true);
        }
    }

    // ---------------------------------------------------------------- Karte

    /** Der Hort, zu dem ein Schuppling an dieser Stelle den Weg kennt: nur in Ring 3 und 4. */
    public static BlockPos fuerKarte(final ServerLevel level, final BlockPos pos)
    {
        return Ringe.ring(Ringe.ringWert(level, pos)) >= 3 ? HortDaten.get(level).naechster(pos, KARTE_WEITE) : null;
    }

    /** Eine Karte zum Hort gegen Gold und einen Kompass, wie beim Kartografen. */
    public static MerchantOffer karte(final ServerLevel level, final BlockPos hort)
    {
        final ItemStack karte = MapItem.create(level, hort.getX(), hort.getZ(), (byte) 2, true, true);
        MapItem.renderBiomePreviewMap(level, karte);
        MapItemSavedData.addTargetDecoration(karte, hort, "+", MapDecorationTypes.RED_X);
        karte.set(net.minecraft.core.component.DataComponents.ITEM_NAME, Component.translatable("item.fremde.hortkarte"));
        return new MerchantOffer(new ItemCost(Items.GOLD_INGOT, 12), Optional.of(new ItemCost(Items.COMPASS)), karte, 1, 5, 0f);
    }

    public static void zuruecksetzen()
    {
        ticks = 0;
    }
}
