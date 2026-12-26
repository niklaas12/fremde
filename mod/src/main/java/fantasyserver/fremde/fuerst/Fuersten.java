package fantasyserver.fremde.fuerst;

import fantasyserver.fremde.Config;
import fantasyserver.fremde.Fremde;
import fantasyserver.fremde.entity.Fremdfuerst;
import fantasyserver.fremde.spawn.Ruhe;
import fantasyserver.fremde.spawn.Spawner;
import fantasyserver.fremde.unruhe.Stufe;
import fantasyserver.fremde.unruhe.Unruhe;
import fantasyserver.fremde.unruhe.UnruheDaten;
import fantasyserver.fremde.welt.FremdeDaten;
import fantasyserver.fremde.welt.Jahreszeit;
import fantasyserver.fremde.welt.Ringe;
import fantasyserver.fremde.wesen.Vorkommen;
import fantasyserver.fremde.wesen.WesenDefinition;
import fantasyserver.fremde.wesen.WesenRegister;
import fantasyserver.fremde.zivil.Zivilisation;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Erscheinen und Fall der Fremdfuersten (docs/fremde/02-wesen.md, Abschnitt "Fremdfuersten").
 * <ul>
 *     <li>Fuersten sind Wesen vom Typ {@code fuerst} im Datapack. Sie wandern nicht, und der normale Spawner nimmt sie nie.</li>
 *     <li>Ein Fuerst erscheint nur im aeussersten Ring, in einer Region auf "Erwacht", nie an bewohnten Orten, in seiner
 *     Jahreszeit und seinem Biom.</li>
 *     <li>Je Region lebt hoechstens einer. Nach seinem Tod ruht die Region {@code fuersten.abklingTage} Spieltage.</li>
 *     <li>Faellt er durch einen Spieler, sinkt die Unruhe seiner Region auf 0.</li>
 * </ul>
 */
public final class Fuersten
{
    public static final String TYP = "fuerst";
    /** So viele Spieltage ruht die Region mindestens, nachdem ein Fuerst erschienen ist (auch wenn er weiterzieht). */
    public static final int ABKLING_ERSCHIENEN = 1;
    /** Fremdfuersten erscheinen ab diesem Ring. */
    public static final int RING = 4;
    private static final int VERSUCHE_ORT = 8;
    private static int ticks;

    public enum Grund
    {
        JA, RING, UNRUHE, BEWOHNT, ABKLINGZEIT, LEBT
    }

    private Fuersten()
    {
    }

    // ---------------------------------------------------------------- Regeln (testbar)

    public static boolean istFuerst(final WesenDefinition def)
    {
        return TYP.equals(def.daten().typ());
    }

    public static Grund amSpieler(final int ring, final Stufe stufe, final double zivilGrad, final long spieltag, final long abklingBis)
    {
        if (ring < RING)
        {
            return Grund.RING;
        }
        if (stufe != Stufe.ERWACHT)
        {
            return Grund.UNRUHE;
        }
        if (Ruhe.bewohnt(zivilGrad))
        {
            return Grund.BEWOHNT;
        }
        return spieltag < abklingBis ? Grund.ABKLINGZEIT : Grund.JA;
    }

    /** Fuersten, die in dieser Jahreszeit in diesem Biom erscheinen koennen. */
    public static List<WesenDefinition> kandidaten(final String saison, final Holder<Biome> biom)
    {
        final List<WesenDefinition> liste = new ArrayList<>();
        for (final WesenDefinition def : WesenRegister.alle())
        {
            if (istFuerst(def) && Vorkommen.aktiv(def, saison) && Vorkommen.passt(biom, Vorkommen.biomListe(def, saison)))
            {
                liste.add(def);
            }
        }
        return liste;
    }

    /** Ob im Umkreis einer Regionskante schon ein Fuerst lebt. */
    public static boolean lebtHier(final ServerLevel level, final BlockPos pos)
    {
        return !level.getEntitiesOfClass(Fremdfuerst.class, new AABB(pos).inflate(Unruhe.regionGroesse() * 16.0), Mob::isAlive).isEmpty();
    }

    public static Grund pruefe(final ServerLevel level, final BlockPos pos)
    {
        final FremdeDaten daten = FremdeDaten.get(level.getServer());
        final Grund g = amSpieler(Ringe.ring(Ringe.ringWert(level, pos)), Unruhe.stufe(level.getServer(), pos), Zivilisation.grad(level, pos),
                daten.spieltag(), daten.fuerstAbklingBis(Unruhe.region(pos)));
        return g == Grund.JA && lebtHier(level, pos) ? Grund.LEBT : g;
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
        if (!Config.FUERSTEN_AKTIV.get() || level.players().isEmpty() || level.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL
                || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING))
        {
            return;
        }
        for (final ServerPlayer p : List.copyOf(level.players()))
        {
            if (!p.isSpectator() && level.getRandom().nextDouble() < Config.FUERSTEN_CHANCE.get() && pruefe(level, p.blockPosition()) == Grund.JA)
            {
                versuche(level, p);
            }
        }
    }

    private static void versuche(final ServerLevel level, final ServerPlayer spieler)
    {
        final RandomSource zufall = level.getRandom();
        final String saison = Jahreszeit.aktuell(level);
        for (int v = 0; v < VERSUCHE_ORT; v++)
        {
            final Optional<Spawner.Ort> ort = Spawner.ort(level, spieler, zufall);
            if (ort.isEmpty() || ort.get().lage() != Spawner.Lage.OBERFLAECHE || Ruhe.bewohnt(Zivilisation.grad(level, ort.get().pos())))
            {
                continue;
            }
            final List<WesenDefinition> liste = kandidaten(saison, level.getBiome(ort.get().pos()));
            if (!liste.isEmpty()
                    && erscheine(level, liste.get(zufall.nextInt(liste.size())), ort.get().pos(), Unruhe.region(spieler.blockPosition())) != null)
            {
                return;
            }
        }
    }

    /**
     * Laesst einen Fuersten erscheinen und sperrt die Region.
     *
     * @return der Fuerst oder null, wenn kein Platz war
     */
    public static Fremdfuerst erscheine(final ServerLevel level, final WesenDefinition def, final BlockPos pos, final long region)
    {
        final Mob mob = BuiltInRegistries.ENTITY_TYPE.getOptional(def.entity())
                .map(typ -> Spawner.spawne(level, typ, pos, MobSpawnType.EVENT)).orElse(null);
        if (!(mob instanceof Fremdfuerst fuerst))
        {
            return null;
        }
        fuerst.setzeRegion(region);
        final FremdeDaten daten = FremdeDaten.get(level.getServer());
        daten.setzeFuerstAbkling(region, daten.spieltag() + ABKLING_ERSCHIENEN);
        fuerst.playAmbientSound();
        Fremde.LOGGER.info("Fremdfuerst {} erscheint bei {}", def.id(), pos);
        return fuerst;
    }

    /** Ein Spieler hat den Fuersten besiegt: Seine Region wird still und ruht. */
    public static void besiegt(final ServerLevel level, final Fremdfuerst fuerst)
    {
        final FremdeDaten daten = FremdeDaten.get(level.getServer());
        if (level.dimension() == net.minecraft.world.level.Level.OVERWORLD)
        {
            UnruheDaten.get(level.getServer()).setze(fuerst.region(), 0, daten.aktiveTicks());
            daten.setzeFuerstAbkling(fuerst.region(), daten.spieltag() + Config.FUERSTEN_ABKLING.get());
        }
        final Component text = Component.translatable("fuerst.fremde.besiegt", fuerst.getDisplayName()).withStyle(ChatFormatting.GOLD);
        for (final ServerPlayer p : level.players())
        {
            if (p.distanceToSqr(fuerst) < 96 * 96)
            {
                p.sendSystemMessage(text);
            }
        }
    }

    public static void zuruecksetzen()
    {
        ticks = 0;
    }
}
