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
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Welche Drachen wem gehoeren (docs/fremde/13-echte-drachen.md, Abschnitt 5). Daran haengen die Obergrenze je Spieler und die Rueckkehr:
 * Ein gefallener Drache ruht einige Spieltage und erscheint dann bei seinem Besitzer, sobald der unter freiem Himmel steht.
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

    private final Map<UUID, Eintrag> drachen = new HashMap<>();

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

    /** Darf er noch einen haben? */
    public static boolean platz(final Player p)
    {
        return p.getServer() != null && get(p.getServer()).anzahl(p.getUUID()) < Config.DRACHE_JE_SPIELER.get();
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

    // ---------------------------------------------------------------- Rueckkehr

    public static void onServerTick(final MinecraftServer server)
    {
        if (++ticks < TAKT)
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
