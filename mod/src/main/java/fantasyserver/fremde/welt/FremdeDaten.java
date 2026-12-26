package fantasyserver.fremde.welt;

import fantasyserver.fremde.wesen.FrontStand;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Weltweiter Zustand der Fremde, gespeichert an der Oberwelt (data/fremde.dat).
 * <ul>
 *     <li>aktiveTicks: Ticks, in denen mindestens ein Spieler online war. Daraus ergibt sich der Spieltag.</li>
 *     <li>fronten: pro Wesen der Stand, von dem aus die Wanderung gerechnet wird. Fehlt ein Eintrag,
 *         startet das Wesen in seinem Heimatring an Tag 0.</li>
 *     <li>kills: pro Wesen der zerfallende Kill-Zaehler fuers Zurueckdraengen.</li>
 *     <li>bekannteFronten: zuletzt gesehene Grundfront je Wesen, um das Vorruecken fuer die Chronik zu erkennen.</li>
 *     <li>chronik: die letzten Ereignisse (hoechstens {@link #CHRONIK_MAX}).</li>
 *     <li>legenden: pro legendaerer Art, ob sie unterwegs ist und bis zu welchem Spieltag die Abklingzeit laeuft.</li>
 *     <li>verwirkt: Spieler, die eine legendaere Art erlegt haben. Sie kehrt fuer sie nie wieder.</li>
 *     <li>fuersten: pro Region der Spieltag, ab dem dort wieder ein Fremdfuerst erscheinen kann.</li>
 * </ul>
 */
public class FremdeDaten extends SavedData
{
    public static final long TICKS_PRO_TAG = 24_000L;
    private static final String NAME = "fremde";

    private long aktiveTicks;
    public static final int CHRONIK_MAX = 200;

    private final Map<ResourceLocation, FrontStand> fronten = new HashMap<>();
    private final Map<ResourceLocation, KillZaehler> kills = new HashMap<>();
    private final Map<ResourceLocation, Integer> bekannteFronten = new HashMap<>();
    private final List<ChronikEintrag> chronik = new ArrayList<>();
    private final Map<ResourceLocation, LegendenStand> legenden = new HashMap<>();
    private final Map<ResourceLocation, Set<UUID>> verwirkt = new HashMap<>();
    private final Map<Long, Long> fuersten = new HashMap<>();
    /** Region -> aktive Ticks, bis zu denen dort kein Wesen ausserhalb der Stufen einbricht. */
    private final Map<Long, Long> einbrueche = new HashMap<>();
    /** Traumruhe nach dem Tod eines Traumschlaefers: Mitte (BlockPos als long) bis aktive Ticks. */
    private final Map<Long, Long> traumruhe = new HashMap<>();

    /**
     * @param unterwegs  die Art erscheint beim naechsten Spieler, der die Bedingungen erfuellt
     * @param abklingBis Spieltag, ab dem wieder gewuerfelt wird
     */
    public record LegendenStand(boolean unterwegs, long abklingBis)
    {
        public static final LegendenStand START = new LegendenStand(false, 0);
    }

    /** Kill-Zaehler: Wert und Zeitpunkt (aktive Ticks) der letzten Aenderung. Der Zerfall wird beim Lesen gerechnet. */
    public record KillZaehler(double wert, long tick)
    {
    }

    public static FremdeDaten get(final MinecraftServer server)
    {
        final ServerLevel overworld = server.overworld();
        return overworld.getDataStorage().computeIfAbsent(new Factory<>(FremdeDaten::new, FremdeDaten::laden, null), NAME);
    }

    private static FremdeDaten laden(final CompoundTag tag, final HolderLookup.Provider provider)
    {
        final FremdeDaten daten = new FremdeDaten();
        daten.aktiveTicks = tag.getLong("aktiveTicks");
        final CompoundTag f = tag.getCompound("fronten");
        for (final String key : f.getAllKeys())
        {
            final ResourceLocation id = ResourceLocation.tryParse(key);
            if (id != null)
            {
                final CompoundTag e = f.getCompound(key);
                daten.fronten.put(id, new FrontStand(e.getInt("front"), e.getLong("seitTag")));
            }
        }
        final CompoundTag k = tag.getCompound("kills");
        for (final String key : k.getAllKeys())
        {
            final ResourceLocation id = ResourceLocation.tryParse(key);
            if (id != null)
            {
                daten.kills.put(id, new KillZaehler(k.getCompound(key).getDouble("wert"), k.getCompound(key).getLong("tick")));
            }
        }
        final CompoundTag b = tag.getCompound("bekannteFronten");
        for (final String key : b.getAllKeys())
        {
            final ResourceLocation id = ResourceLocation.tryParse(key);
            if (id != null)
            {
                daten.bekannteFronten.put(id, b.getInt(key));
            }
        }
        final ListTag c = tag.getList("chronik", Tag.TAG_COMPOUND);
        for (int i = 0; i < c.size(); i++)
        {
            final ChronikEintrag e = ChronikEintrag.laden(c.getCompound(i));
            if (e != null)
            {
                daten.chronik.add(e);
            }
        }
        final CompoundTag l = tag.getCompound("legenden");
        for (final String key : l.getAllKeys())
        {
            final ResourceLocation id = ResourceLocation.tryParse(key);
            if (id != null)
            {
                daten.legenden.put(id, new LegendenStand(l.getCompound(key).getBoolean("unterwegs"), l.getCompound(key).getLong("abklingBis")));
            }
        }
        final CompoundTag v = tag.getCompound("verwirkt");
        for (final String key : v.getAllKeys())
        {
            final ResourceLocation id = ResourceLocation.tryParse(key);
            if (id != null)
            {
                final Set<UUID> spieler = new HashSet<>();
                v.getList(key, Tag.TAG_INT_ARRAY).forEach(e -> spieler.add(NbtUtils.loadUUID(e)));
                daten.verwirkt.put(id, spieler);
            }
        }
        final ListTag r = tag.getList("fuersten", Tag.TAG_COMPOUND);
        for (int i = 0; i < r.size(); i++)
        {
            daten.fuersten.put(r.getCompound(i).getLong("region"), r.getCompound(i).getLong("bis"));
        }
        final ListTag tr = tag.getList("traumruhe", Tag.TAG_COMPOUND);
        for (int i = 0; i < tr.size(); i++)
        {
            daten.traumruhe.put(tr.getCompound(i).getLong("mitte"), tr.getCompound(i).getLong("bis"));
        }
        final ListTag eb = tag.getList("einbrueche", Tag.TAG_COMPOUND);
        for (int i = 0; i < eb.size(); i++)
        {
            daten.einbrueche.put(eb.getCompound(i).getLong("region"), eb.getCompound(i).getLong("bis"));
        }
        return daten;
    }

    @Override
    public CompoundTag save(final CompoundTag tag, final HolderLookup.Provider provider)
    {
        tag.putLong("aktiveTicks", aktiveTicks);
        final CompoundTag f = new CompoundTag();
        fronten.forEach((id, stand) -> {
            final CompoundTag e = new CompoundTag();
            e.putInt("front", stand.basisFront());
            e.putLong("seitTag", stand.basisTag());
            f.put(id.toString(), e);
        });
        tag.put("fronten", f);
        final CompoundTag k = new CompoundTag();
        kills.forEach((id, z) -> {
            final CompoundTag e = new CompoundTag();
            e.putDouble("wert", z.wert());
            e.putLong("tick", z.tick());
            k.put(id.toString(), e);
        });
        tag.put("kills", k);
        final CompoundTag b = new CompoundTag();
        bekannteFronten.forEach((id, ring) -> b.putInt(id.toString(), ring));
        tag.put("bekannteFronten", b);
        final ListTag c = new ListTag();
        chronik.forEach(e -> c.add(e.speichern()));
        tag.put("chronik", c);
        final CompoundTag l = new CompoundTag();
        legenden.forEach((id, s) -> {
            final CompoundTag e = new CompoundTag();
            e.putBoolean("unterwegs", s.unterwegs());
            e.putLong("abklingBis", s.abklingBis());
            l.put(id.toString(), e);
        });
        tag.put("legenden", l);
        final CompoundTag v = new CompoundTag();
        verwirkt.forEach((id, spieler) -> {
            final ListTag liste = new ListTag();
            spieler.forEach(u -> liste.add(NbtUtils.createUUID(u)));
            v.put(id.toString(), liste);
        });
        tag.put("verwirkt", v);
        final ListTag r = new ListTag();
        fuersten.forEach((region, bis) -> {
            // Abgelaufene Eintraege nicht mehr speichern
            if (bis > spieltag())
            {
                final CompoundTag e = new CompoundTag();
                e.putLong("region", region);
                e.putLong("bis", bis);
                r.add(e);
            }
        });
        tag.put("fuersten", r);
        final ListTag eb = new ListTag();
        einbrueche.forEach((region, bis) -> {
            if (bis > aktiveTicks)
            {
                final CompoundTag e = new CompoundTag();
                e.putLong("region", region);
                e.putLong("bis", bis);
                eb.add(e);
            }
        });
        tag.put("einbrueche", eb);
        final ListTag tr = new ListTag();
        traumruhe.forEach((mitte, bis) -> {
            if (bis > aktiveTicks)
            {
                final CompoundTag e = new CompoundTag();
                e.putLong("mitte", mitte);
                e.putLong("bis", bis);
                tr.add(e);
            }
        });
        tag.put("traumruhe", tr);
        return tag;
    }

    public long aktiveTicks()
    {
        return aktiveTicks;
    }

    public long spieltag()
    {
        return aktiveTicks / TICKS_PRO_TAG;
    }

    void tick()
    {
        aktiveTicks++;
        setDirty();
    }

    public void setzeSpieltag(final long tag)
    {
        aktiveTicks = Math.max(0, tag) * TICKS_PRO_TAG;
        setDirty();
    }

    /**
     * @return gespeicherter Stand oder {@code null}, wenn das Wesen noch nie verschoben wurde
     */
    public FrontStand frontStand(final ResourceLocation wesen)
    {
        return fronten.get(wesen);
    }

    public void setzeFrontStand(final ResourceLocation wesen, final FrontStand stand)
    {
        fronten.put(wesen, stand);
        setDirty();
    }

    public KillZaehler killZaehler(final ResourceLocation wesen)
    {
        return kills.get(wesen);
    }

    public void setzeKillZaehler(final ResourceLocation wesen, final KillZaehler zaehler)
    {
        if (zaehler == null)
        {
            kills.remove(wesen);
        }
        else
        {
            kills.put(wesen, zaehler);
        }
        setDirty();
    }

    public Integer bekannteFront(final ResourceLocation wesen)
    {
        return bekannteFronten.get(wesen);
    }

    public void setzeBekannteFront(final ResourceLocation wesen, final int ring)
    {
        bekannteFronten.put(wesen, ring);
        setDirty();
    }

    public List<ChronikEintrag> chronik()
    {
        return Collections.unmodifiableList(chronik);
    }

    public void chronikEintragen(final ChronikEintrag eintrag)
    {
        chronik.add(eintrag);
        while (chronik.size() > CHRONIK_MAX)
        {
            chronik.remove(0);
        }
        setDirty();
    }

    public LegendenStand legende(final ResourceLocation art)
    {
        return legenden.getOrDefault(art, LegendenStand.START);
    }

    public void setzeLegende(final ResourceLocation art, final LegendenStand stand)
    {
        legenden.put(art, stand);
        setDirty();
    }

    /** Spieltag, ab dem in dieser Region wieder ein Fremdfuerst erscheinen kann (0: jederzeit). */
    public long fuerstAbklingBis(final long region)
    {
        return fuersten.getOrDefault(region, 0L);
    }

    public void setzeFuerstAbkling(final long region, final long bis)
    {
        fuersten.put(region, bis);
        setDirty();
    }

    /** Aktive Ticks, bis zu denen in dieser Region kein Wesen ausserhalb der Stufen einbricht (0: jederzeit). */
    public long einbruchRuhtBis(final long region)
    {
        return einbrueche.getOrDefault(region, 0L);
    }

    /** Ruht hier der Traum eines erschlagenen Traumschlaefers (Mitte hoechstens {@code r} Bloecke entfernt)? */
    public boolean traumRuht(final net.minecraft.core.BlockPos pos, final double r)
    {
        for (final Map.Entry<Long, Long> e : traumruhe.entrySet())
        {
            if (e.getValue() > aktiveTicks && net.minecraft.core.BlockPos.of(e.getKey()).distSqr(pos) <= r * r)
            {
                return true;
            }
        }
        return false;
    }

    public void setzeTraumRuhe(final net.minecraft.core.BlockPos mitte, final long bis)
    {
        traumruhe.put(mitte.asLong(), bis);
        setDirty();
    }

    public void setzeEinbruchRuhe(final long region, final long bis)
    {
        einbrueche.put(region, bis);
        setDirty();
    }

    public boolean verwirkt(final ResourceLocation art, final UUID spieler)
    {
        return verwirkt.getOrDefault(art, Set.of()).contains(spieler);
    }

    public int anzahlVerwirkt(final ResourceLocation art)
    {
        return verwirkt.getOrDefault(art, Set.of()).size();
    }

    public void verwirke(final ResourceLocation art, final UUID spieler)
    {
        verwirkt.computeIfAbsent(art, k -> new HashSet<>()).add(spieler);
        setDirty();
    }
}
