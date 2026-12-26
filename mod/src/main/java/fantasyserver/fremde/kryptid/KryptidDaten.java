package fantasyserver.fremde.kryptid;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Gespeicherter Stand der Kryptiden (docs/fremde/10-kryptiden.md, Abschnitt 3.2): Gaben je Lichtnische (fuer die Gunst),
 * Kreuzstuempfe, offene Totenwachen, wer schon eine eigene Lichtnische bekommen hat, und die Spaene der Holzweibel je Spieler und Spieltag.
 */
public class KryptidDaten extends SavedData
{
    private static final String NAME = "fremde_kryptiden";
    /** Wer so nah an einer offenen Totenwache noch einmal stirbt, bekommt keine zweite. Startwert. */
    private static final double WACHE_ABSTAND = 8.0;

    /** Gaben je Nische: Dimension -> Position -> Spieltage der Gaben. */
    private final Map<String, Map<Long, List<Long>>> gaben = new HashMap<>();
    private final Map<String, Set<Long>> stuempfe = new HashMap<>();
    private final List<Totenwache> wachen = new ArrayList<>();
    private final Map<UUID, Long> spaene = new HashMap<>();
    private final Set<UUID> beschenkt = new HashSet<>();

    private final List<Brotstelle> brote = new ArrayList<>();

    /** Pfennigbrot des Bergmoenchs ({@link Bergbrot}): Tage in Folge und der Spieltag des letzten Brots (ohne Brot: der Sichtung). */
    public record Brotstelle(String dim, long pos, int folge, long tag)
    {
    }

    /** Offene Totenwache: wo ein Spieler gestorben ist, bis wann (aktive Ticks). */
    public record Totenwache(String dim, long pos, long bis)
    {
    }

    public static KryptidDaten get(final MinecraftServer server)
    {
        return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(KryptidDaten::new, KryptidDaten::laden, null), NAME);
    }

    static String dim(final ServerLevel level)
    {
        return level.dimension().location().toString();
    }

    private static KryptidDaten laden(final CompoundTag tag, final HolderLookup.Provider provider)
    {
        final KryptidDaten d = new KryptidDaten();
        final ListTag g = tag.getList("gaben", Tag.TAG_COMPOUND);
        for (int i = 0; i < g.size(); i++)
        {
            final CompoundTag c = g.getCompound(i);
            final List<Long> tage = new ArrayList<>();
            for (final long l : c.getLongArray("tage"))
            {
                tage.add(l);
            }
            d.gaben.computeIfAbsent(c.getString("dim"), k -> new HashMap<>()).put(c.getLong("pos"), tage);
        }
        final CompoundTag s = tag.getCompound("stuempfe");
        for (final String k : s.getAllKeys())
        {
            final Set<Long> menge = new HashSet<>();
            for (final long l : s.getLongArray(k))
            {
                menge.add(l);
            }
            d.stuempfe.put(k, menge);
        }
        final ListTag w = tag.getList("wachen", Tag.TAG_COMPOUND);
        for (int i = 0; i < w.size(); i++)
        {
            final CompoundTag c = w.getCompound(i);
            d.wachen.add(new Totenwache(c.getString("dim"), c.getLong("pos"), c.getLong("bis")));
        }
        final ListTag sp = tag.getList("spaene", Tag.TAG_COMPOUND);
        for (int i = 0; i < sp.size(); i++)
        {
            d.spaene.put(sp.getCompound(i).getUUID("spieler"), sp.getCompound(i).getLong("tag"));
        }
        final ListTag br = tag.getList("brote", Tag.TAG_COMPOUND);
        for (int i = 0; i < br.size(); i++)
        {
            final CompoundTag c = br.getCompound(i);
            d.brote.add(new Brotstelle(c.getString("dim"), c.getLong("pos"), c.getInt("folge"), c.getLong("tag")));
        }
        for (final Tag b : tag.getList("beschenkt", Tag.TAG_INT_ARRAY))
        {
            d.beschenkt.add(NbtUtils.loadUUID(b));
        }
        return d;
    }

    @Override
    public CompoundTag save(final CompoundTag tag, final HolderLookup.Provider provider)
    {
        final ListTag g = new ListTag();
        gaben.forEach((dim, m) -> m.forEach((pos, tage) -> {
            final CompoundTag c = new CompoundTag();
            c.putString("dim", dim);
            c.putLong("pos", pos);
            c.put("tage", new LongArrayTag(tage.stream().mapToLong(Long::longValue).toArray()));
            g.add(c);
        }));
        tag.put("gaben", g);
        final CompoundTag s = new CompoundTag();
        stuempfe.forEach((k, m) -> s.put(k, new LongArrayTag(m.stream().mapToLong(Long::longValue).toArray())));
        tag.put("stuempfe", s);
        final ListTag w = new ListTag();
        for (final Totenwache t : wachen)
        {
            final CompoundTag c = new CompoundTag();
            c.putString("dim", t.dim());
            c.putLong("pos", t.pos());
            c.putLong("bis", t.bis());
            w.add(c);
        }
        tag.put("wachen", w);
        final ListTag sp = new ListTag();
        spaene.forEach((u, t) -> {
            final CompoundTag c = new CompoundTag();
            c.putUUID("spieler", u);
            c.putLong("tag", t);
            sp.add(c);
        });
        tag.put("spaene", sp);
        final ListTag b = new ListTag();
        beschenkt.forEach(u -> b.add(NbtUtils.createUUID(u)));
        tag.put("beschenkt", b);
        final ListTag br = new ListTag();
        for (final Brotstelle stelle : brote)
        {
            final CompoundTag c = new CompoundTag();
            c.putString("dim", stelle.dim());
            c.putLong("pos", stelle.pos());
            c.putInt("folge", stelle.folge());
            c.putLong("tag", stelle.tag());
            br.add(c);
        }
        tag.put("brote", br);
        return tag;
    }

    // ---------------------------------------------------------------- Lichtnischen

    /** Eine Gabe an diese Nische an diesem Spieltag. Alte Gaben (mehr als {@code fenster} Tage) fallen weg. */
    public void gabe(final ServerLevel level, final BlockPos nische, final long tag, final int fenster)
    {
        final List<Long> tage = gaben.computeIfAbsent(dim(level), k -> new HashMap<>()).computeIfAbsent(nische.asLong(), k -> new ArrayList<>());
        tage.removeIf(t -> t <= tag - fenster);
        tage.add(tag);
        setDirty();
    }

    /** Anzahl der Gaben in den letzten {@code fenster} Spieltagen. */
    public int gaben(final ServerLevel level, final BlockPos nische, final long heute, final int fenster)
    {
        return (int) gaben.getOrDefault(dim(level), Map.of()).getOrDefault(nische.asLong(), List.of()).stream()
                .filter(t -> t > heute - fenster).count();
    }

    /** Alle Nischen dieser Dimension mit Gaben (Position als long). */
    public Set<Long> nischen(final ServerLevel level)
    {
        return Set.copyOf(gaben.getOrDefault(dim(level), Map.of()).keySet());
    }

    public void nischeWeg(final ServerLevel level, final BlockPos nische)
    {
        final Map<Long, List<Long>> m = gaben.get(dim(level));
        if (m != null && m.remove(nische.asLong()) != null)
        {
            setDirty();
        }
    }

    /** Vermerkt das Geschenk der eigenen Nische. Liefert false, wenn der Spieler schon eine bekommen hat. */
    public boolean beschenke(final UUID spieler)
    {
        if (!beschenkt.add(spieler))
        {
            return false;
        }
        setDirty();
        return true;
    }

    // ---------------------------------------------------------------- Kreuzstuempfe

    public void stumpf(final ServerLevel level, final BlockPos pos, final boolean da)
    {
        final Set<Long> s = stuempfe.computeIfAbsent(dim(level), k -> new HashSet<>());
        if (da ? s.add(pos.asLong()) : s.remove(pos.asLong()))
        {
            setDirty();
        }
    }

    /** Liegt ein Kreuzstumpf hoechstens {@code weite} Bloecke von pos entfernt? */
    public boolean stumpfNahe(final ServerLevel level, final BlockPos pos, final double weite)
    {
        for (final long l : stuempfe.getOrDefault(dim(level), Set.of()))
        {
            if (BlockPos.of(l).distSqr(pos) <= weite * weite)
            {
                return true;
            }
        }
        return false;
    }

    // ---------------------------------------------------------------- Totenwachen

    /** Oeffnet eine Totenwache. Eine aeltere an derselben Stelle faellt weg: Mehrere Tode dort ergeben nur eine. */
    public void wache(final ServerLevel level, final BlockPos pos, final long bis)
    {
        final String dim = dim(level);
        wachen.removeIf(w -> w.dim().equals(dim) && BlockPos.of(w.pos()).distSqr(pos) <= WACHE_ABSTAND * WACHE_ABSTAND);
        wachen.add(new Totenwache(dim(level), pos.asLong(), bis));
        setDirty();
    }

    public List<Totenwache> wachen()
    {
        return List.copyOf(wachen);
    }

    public void wacheWeg(final Totenwache w)
    {
        if (wachen.remove(w))
        {
            setDirty();
        }
    }

    // ---------------------------------------------------------------- Pfennigbrot

    public List<Brotstelle> brotstellen()
    {
        return List.copyOf(brote);
    }

    /** Neue Stelle, falls keine im Umkreis von {@code weite} bekannt ist. Zu viele: Die aelteste ohne Brot faellt weg. */
    public void brotstelle(final ServerLevel level, final BlockPos pos, final long heute, final double weite, final int hoechstens)
    {
        final String dim = dim(level);
        if (brote.stream().anyMatch(b -> b.dim().equals(dim) && BlockPos.of(b.pos()).distSqr(pos) <= weite * weite))
        {
            return;
        }
        if (brote.size() >= hoechstens)
        {
            brote.remove(brote.stream().filter(b -> b.folge() == 0).findFirst().orElse(brote.getFirst()));
        }
        brote.add(new Brotstelle(dim, pos.asLong(), 0, heute));
        setDirty();
    }

    /** Ersetzt eine Stelle, mit null faellt sie weg. */
    public void ersetze(final Brotstelle alt, final Brotstelle neu)
    {
        if (brote.remove(alt))
        {
            if (neu != null)
            {
                brote.add(neu);
            }
            setDirty();
        }
    }

    // ---------------------------------------------------------------- Holzweibel

    /** Hat der Spieler an diesem Spieltag schon Spaene bekommen? Sonst wird der Tag vermerkt und false geliefert. */
    public boolean spaeneSchonHeute(final UUID spieler, final long tag)
    {
        final Long alt = spaene.get(spieler);
        if (alt != null && alt == tag)
        {
            return true;
        }
        spaene.put(spieler, tag);
        setDirty();
        return false;
    }

    public void spaeneZuruecksetzen(final UUID spieler)
    {
        if (spaene.remove(spieler) != null)
        {
            setDirty();
        }
    }
}
