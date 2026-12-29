package fantasyserver.fremde.drache;

import fantasyserver.fremde.Config;
import fantasyserver.fremde.entity.FremdeEntities;
import fantasyserver.fremde.entity.Jungdrache;
import net.minecraft.world.entity.TamableAnimal;
import fantasyserver.fremde.welt.FremdeDaten;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Welche Drachen wem gehoeren (docs/fremde/13-echte-drachen.md, Abschnitt 5). Daran haengen die Obergrenze je Spieler (ab Werk keine) und die Rueckkehr:
 * Ein gefallener Drache ruht einige Spieltage und erscheint dann bei seinem Besitzer, sobald der unter freiem Himmel steht.
 * Ausserdem merkt es sich, wo folgende Drachen zuletzt waren. Reist ihr Besitzer weit fort (Waystone, Befehl, Flug), wird ihr Gebiet entladen
 * und sie selbst koennen nichts mehr tun: Dann laedt {@link #nachholen} die Stelle kurz und holt sie zu ihm.
 * Zahme Drachenverwandte stehen hier nur, solange sie ruhen, und zaehlen nie fuer die Obergrenze.
 */
public class EigeneDrachen extends SavedData
{
    private static final String NAME = "fremde_eigene_drachen";
    private static final int TAKT = 100;
    private static int ticks;

    /** @param zurueck Spieltag der Rueckkehr, -1 solange er lebt  @param verwandt ein Drachenverwandter, kein echter Drache */
    private record Eintrag(UUID herr, long zurueck, CompoundTag daten, boolean verwandt)
    {
    }

    /** Naeher als so viele Bloecke kommt er selbst. */
    public static final double NACHHOLEN_AB = 48;
    private static final int SUCHEN = 20;
    private static final int VERSUCHE = 15;
    private static final TicketType<ChunkPos> TICKET = TicketType.create("fremde_gefaehrte", Comparator.comparingLong(ChunkPos::toLong), 60);

    /** Wo ein folgender Drache zuletzt war. Masse, damit der Platz schon feststeht, bevor er geladen wird. */
    private record Ort(UUID herr, ResourceKey<Level> welt, BlockPos pos, float breite, float hoehe)
    {
    }

    private final Map<UUID, Eintrag> drachen = new HashMap<>();
    private final Map<UUID, Ort> orte = new HashMap<>();
    private final Map<UUID, Integer> gesucht = new HashMap<>();

    public static EigeneDrachen get(final MinecraftServer server)
    {
        return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(EigeneDrachen::new, EigeneDrachen::laden), NAME);
    }

    public static EigeneDrachen laden(final CompoundTag tag, final HolderLookup.Provider provider)
    {
        final EigeneDrachen e = new EigeneDrachen();
        for (final Tag t : tag.getList("drachen", Tag.TAG_COMPOUND))
        {
            final CompoundTag c = (CompoundTag) t;
            e.drachen.put(c.getUUID("drache"), new Eintrag(c.getUUID("herr"), c.getLong("zurueck"), c.getCompound("daten"), c.getBoolean("verwandt")));
        }
        for (final Tag t : tag.getList("orte", Tag.TAG_COMPOUND))
        {
            final CompoundTag c = (CompoundTag) t;
            final ResourceLocation welt = ResourceLocation.tryParse(c.getString("welt"));
            if (welt != null)
            {
                e.orte.put(c.getUUID("drache"), new Ort(c.getUUID("herr"), ResourceKey.create(Registries.DIMENSION, welt), BlockPos.of(c.getLong("pos")),
                        c.getFloat("breite"), c.getFloat("hoehe")));
            }
        }
        return e;
    }

    @Override
    public CompoundTag save(final CompoundTag tag, final HolderLookup.Provider provider)
    {
        final ListTag liste = new ListTag();
        drachen.forEach((id, e) -> {
            final CompoundTag c = new CompoundTag();
            c.putUUID("drache", id);
            c.putUUID("herr", e.herr);
            c.putLong("zurueck", e.zurueck);
            c.put("daten", e.daten);
            c.putBoolean("verwandt", e.verwandt);
            liste.add(c);
        });
        tag.put("drachen", liste);
        final ListTag wo = new ListTag();
        orte.forEach((id, o) -> {
            final CompoundTag c = new CompoundTag();
            c.putUUID("drache", id);
            c.putUUID("herr", o.herr);
            c.putString("welt", o.welt.location().toString());
            c.putLong("pos", o.pos.asLong());
            c.putFloat("breite", o.breite);
            c.putFloat("hoehe", o.hoehe);
            wo.add(c);
        });
        tag.put("orte", wo);
        return tag;
    }

    /** Lebende und ruhende echte Drachen dieses Spielers. */
    public int anzahl(final UUID herr)
    {
        return (int) drachen.values().stream().filter(e -> !e.verwandt && e.herr.equals(herr)).count();
    }

    public boolean ruht(final UUID drache)
    {
        final Eintrag e = drachen.get(drache);
        return e != null && e.zurueck >= 0;
    }

    /** Darf er noch einen haben? Ohne Grenze in der Config immer. */
    public static boolean platz(final Player p)
    {
        final int grenze = Config.DRACHE_JE_SPIELER.get();
        return p.getServer() != null && (grenze == 0 || get(p.getServer()).anzahl(p.getUUID()) < grenze);
    }

    public void melde(final UUID herr, final UUID drache)
    {
        final Eintrag alt = drachen.get(drache);
        if (alt == null || alt.zurueck < 0 && !alt.herr.equals(herr))
        {
            drachen.put(drache, new Eintrag(herr, -1, new CompoundTag(), false));
            setDirty();
        }
    }

    public void streiche(final UUID drache)
    {
        vergissOrt(drache);
        if (drachen.remove(drache) != null)
        {
            setDirty();
        }
    }

    /** Vergisst alle Drachen eines Spielers, auch ruhende (Testbefehl). */
    public int vergiss(final UUID herr)
    {
        final int n = (int) drachen.values().stream().filter(e -> e.herr.equals(herr)).count();
        drachen.values().removeIf(e -> e.herr.equals(herr));
        orte.values().removeIf(o -> o.herr.equals(herr));
        setDirty();
        return n;
    }

    /**
     * Er ist gefallen, zieht sich zurueck und sagt seinem Besitzer, wann er wiederkommt. Ohne Besitzer geschieht nichts.
     *
     * @param stand er selbst, kurz vor dem Tod
     */
    public static void gefallen(final TamableAnimal drache, final CompoundTag stand)
    {
        if (drache.getOwnerUUID() == null || !(drache.level() instanceof ServerLevel sl))
        {
            return;
        }
        // Wer alle Erstgeborenen bezwungen hat, wartet nur einen Spieltag
        final ServerPlayer herr = sl.getServer().getPlayerList().getPlayer(drache.getOwnerUUID());
        final int ruhe = herr != null && fantasyserver.fremde.bestiarium.Bestiarium.wissen(herr).alleErstgeborenen()
                ? Math.min(1, Config.DRACHE_RUHE.get()) : Config.DRACHE_RUHE.get();
        final EigeneDrachen alle = get(sl.getServer());
        alle.drachen.put(drache.getUUID(), new Eintrag(drache.getOwnerUUID(), FremdeDaten.get(sl.getServer()).spieltag() + ruhe,
                stand, !(drache instanceof Jungdrache)));
        alle.setDirty();
        if (herr != null)
        {
            herr.displayClientMessage(Component.translatable("drache.fremde.ruht", drache.getDisplayName(), ruhe).withStyle(ChatFormatting.GOLD), false);
        }
    }

    // ---------------------------------------------------------------- Nachkommen

    /** Merkt sich, wo er ist, solange er folgt. Wer sitzt oder getragen wird, bleibt, wo er ist. */
    public void merkeOrt(final Jungdrache d)
    {
        if (!d.folgt() || d.getOwnerUUID() == null)
        {
            vergissOrt(d.getUUID());
            return;
        }
        gesucht.remove(d.getUUID());
        final Ort alt = orte.get(d.getUUID());
        if (alt == null || !alt.herr.equals(d.getOwnerUUID()) || alt.welt != d.level().dimension() || alt.breite != d.getBbWidth()
                || alt.pos.distSqr(d.blockPosition()) > 16)
        {
            orte.put(d.getUUID(), new Ort(d.getOwnerUUID(), d.level().dimension(), d.blockPosition(), d.getBbWidth(), d.getBbHeight()));
            setDirty();
        }
    }

    public void vergissOrt(final UUID drache)
    {
        gesucht.remove(drache);
        if (orte.remove(drache) != null)
        {
            setDirty();
        }
    }

    /** Freie Stelle auf festem Boden nahe dem Spieler, oder null (Hoehle, enger Raum, in der Luft). */
    public static BlockPos platzBei(final ServerPlayer p, final float breite, final float hoehe)
    {
        final int ab = Mth.ceil(breite / 2) + 1;
        return Drachenhort.platz(p.serverLevel(), p.blockPosition(), EntityDimensions.scalable(breite, hoehe), ab, ab + 8);
    }

    /**
     * Holt alle folgenden Drachen dieses Spielers, die in derselben Welt weit zurueckgeblieben sind. Ist einer nicht geladen, haelt ein Ticket seine
     * Stelle kurz offen, bis er da ist. Ohne Platz beim Spieler geschieht nichts, bis er woanders steht.
     */
    public void nachholen(final ServerPlayer p)
    {
        if (!p.isAlive() || p.isSpectator())
        {
            return;
        }
        final ServerLevel level = p.serverLevel();
        for (final Map.Entry<UUID, Ort> e : List.copyOf(orte.entrySet()))
        {
            final Ort o = e.getValue();
            if (!o.herr.equals(p.getUUID()) || o.welt != level.dimension())
            {
                continue;
            }
            final Entity da = level.getEntity(e.getKey());
            if ((da == null ? Vec3.atBottomCenterOf(o.pos) : da.position()).distanceToSqr(p.position()) < NACHHOLEN_AB * NACHHOLEN_AB && (da != null || level.isLoaded(o.pos)))
            {
                continue;
            }
            final BlockPos platz = platzBei(p, o.breite, o.hoehe);
            if (platz == null)
            {
                continue;
            }
            if (da instanceof Jungdrache d)
            {
                if (d.folgt() && d.isOwnedBy(p))
                {
                    d.komme(platz);
                }
                merkeOrt(d);
                continue;
            }
            if (gesucht.merge(e.getKey(), 1, Integer::sum) > VERSUCHE)
            {
                // Er ist nicht mehr dort (die Welt wurde zurueckgesetzt oder ein anderer Mod hat ihn bewegt)
                fantasyserver.fremde.Fremde.LOGGER.warn("Drache {} von {} ist bei {} nicht zu finden", e.getKey(), p.getGameProfile().getName(), o.pos.toShortString());
                vergissOrt(e.getKey());
                continue;
            }
            final ChunkPos c = new ChunkPos(o.pos);
            level.getChunkSource().addRegionTicket(TICKET, c, 2, c);
        }
    }

    // ---------------------------------------------------------------- Rueckkehr

    public static void onServerTick(final MinecraftServer server)
    {
        ++ticks;
        if (ticks % SUCHEN == 0)
        {
            final EigeneDrachen e = get(server);
            if (!e.orte.isEmpty())
            {
                server.getPlayerList().getPlayers().forEach(e::nachholen);
            }
        }
        if (ticks < TAKT)
        {
            return;
        }
        ticks = 0;
        final EigeneDrachen alle = get(server);
        final long heute = FremdeDaten.get(server).spieltag();
        for (final ServerPlayer p : server.getPlayerList().getPlayers())
        {
            alle.zurueck(p, heute);
        }
    }

    /** Bringt einen ausgeruhten Drachen zurueck, wenn um den Besitzer Platz ist. */
    public TamableAnimal zurueck(final ServerPlayer p, final long heute)
    {
        if (!p.isAlive() || p.isSpectator() || p.isPassenger() || !p.onGround() || !p.serverLevel().canSeeSky(p.blockPosition()))
        {
            return null;
        }
        final UUID id = drachen.entrySet().stream().filter(e -> e.getValue().herr.equals(p.getUUID()) && e.getValue().zurueck >= 0 && e.getValue().zurueck <= heute)
                .map(Map.Entry::getKey).findFirst().orElse(null);
        return id == null ? null : bringe(p, id);
    }

    private TamableAnimal bringe(final ServerPlayer p, final UUID id)
    {
        final ServerLevel level = p.serverLevel();
        final boolean verwandt = drachen.get(id).verwandt;
        final TamableAnimal d = verwandt ? FremdeEntities.VERWANDTER.get().create(level) : FremdeEntities.JUNGDRACHE.get().create(level);
        if (d == null)
        {
            return null;
        }
        final CompoundTag daten = drachen.get(id).daten.copy();
        // Todeszustand und alte Kennung bleiben zurueck
        for (final String weg : new String[] {"UUID", "DeathTime", "HurtTime", "Health", "Fire", "FallDistance", "Motion", "Passengers", "Leash", "leash", "Ausstieg"})
        {
            daten.remove(weg);
        }
        d.load(daten);
        d.setHealth(d.getMaxHealth());
        final BlockPos platz = Drachenhort.platz(level, p.blockPosition(), d.getDimensions(d.getPose()), 2, 7);
        if (platz == null)
        {
            return null;
        }
        d.moveTo(platz.getX() + 0.5, platz.getY(), platz.getZ() + 0.5, p.getYRot(), 0);
        if (!level.addFreshEntity(d))
        {
            return null;
        }
        drachen.remove(id);
        if (!verwandt)
        {
            melde(p.getUUID(), d.getUUID());
        }
        setDirty();
        level.sendParticles(ParticleTypes.POOF, d.getX(), d.getY() + 1, d.getZ(), 30, 1, 0.8, 1, 0.03);
        p.displayClientMessage(Component.translatable("drache.fremde.zurueck", d.getDisplayName()).withStyle(ChatFormatting.GOLD), false);
        return d;
    }
}
