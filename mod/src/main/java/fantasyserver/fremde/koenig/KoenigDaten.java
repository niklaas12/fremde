package fantasyserver.fremde.koenig;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Gespeicherter Stand rund um den Koenig in Gelb (docs/fremde/08-aberrationen-und-jenseitige.md, Abschnitte 5.1 und 5.2):
 * bekannte Knochenhorte je Dimension, Einladungen (Hort -> Spieler), Ruhe des Stuecks fuer die Sieger und das Leben eines
 * Koenigs, der das Buch zugeklappt hat.
 */
public class KoenigDaten extends SavedData
{
    private static final String NAME = "fremde_koenig";

    private final Map<String, Set<Long>> horte = new HashMap<>();
    private final Map<String, Map<Long, UUID>> einladungen = new HashMap<>();
    /** Zugesagte Horte, die es noch nicht gibt: Sie entstehen, wenn der Eingeladene hinkommt ({@link fantasyserver.fremde.inhalt.Einladung}). */
    private final Map<String, Set<Long>> zugesagt = new HashMap<>();
    private final Map<UUID, Long> stueckRuheBis = new HashMap<>();
    private float koenigRest = 1f;

    public static KoenigDaten get(final MinecraftServer server)
    {
        return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(KoenigDaten::new, KoenigDaten::laden, null), NAME);
    }

    private static String dim(final ServerLevel level)
    {
        return level.dimension().location().toString();
    }

    private static KoenigDaten laden(final CompoundTag tag, final HolderLookup.Provider provider)
    {
        final KoenigDaten d = new KoenigDaten();
        stellen(tag.getCompound("horte"), d.horte);
        stellen(tag.getCompound("zugesagt"), d.zugesagt);
        final ListTag e = tag.getList("einladungen", Tag.TAG_COMPOUND);
        for (int i = 0; i < e.size(); i++)
        {
            final CompoundTag c = e.getCompound(i);
            d.einladungen.computeIfAbsent(c.getString("dim"), k -> new HashMap<>()).put(c.getLong("hort"), c.getUUID("spieler"));
        }
        final ListTag r = tag.getList("stueckRuhe", Tag.TAG_COMPOUND);
        for (int i = 0; i < r.size(); i++)
        {
            d.stueckRuheBis.put(r.getCompound(i).getUUID("spieler"), r.getCompound(i).getLong("bis"));
        }
        d.koenigRest = tag.contains("koenigRest") ? tag.getFloat("koenigRest") : 1f;
        return d;
    }

    private static void stellen(final CompoundTag tag, final Map<String, Set<Long>> in)
    {
        for (final String k : tag.getAllKeys())
        {
            final Set<Long> s = new HashSet<>();
            for (final long l : tag.getLongArray(k))
            {
                s.add(l);
            }
            in.put(k, s);
        }
    }

    private static CompoundTag stellen(final Map<String, Set<Long>> aus)
    {
        final CompoundTag tag = new CompoundTag();
        aus.forEach((k, s) -> tag.put(k, new LongArrayTag(s.stream().mapToLong(Long::longValue).toArray())));
        return tag;
    }

    @Override
    public CompoundTag save(final CompoundTag tag, final HolderLookup.Provider provider)
    {
        tag.put("horte", stellen(horte));
        tag.put("zugesagt", stellen(zugesagt));
        final ListTag e = new ListTag();
        einladungen.forEach((k, m) -> m.forEach((hort, spieler) -> {
            final CompoundTag c = new CompoundTag();
            c.putString("dim", k);
            c.putLong("hort", hort);
            c.putUUID("spieler", spieler);
            e.add(c);
        }));
        tag.put("einladungen", e);
        final ListTag r = new ListTag();
        stueckRuheBis.forEach((spieler, bis) -> {
            final CompoundTag c = new CompoundTag();
            c.putUUID("spieler", spieler);
            c.putLong("bis", bis);
            r.add(c);
        });
        tag.put("stueckRuhe", r);
        tag.putFloat("koenigRest", koenigRest);
        return tag;
    }

    // ---------------------------------------------------------------- Horte

    public void hortDa(final ServerLevel level, final BlockPos pos)
    {
        if (horte.computeIfAbsent(dim(level), k -> new HashSet<>()).add(pos.asLong()))
        {
            setDirty();
        }
    }

    /** Der Hort ist fort: auch seine Einladung verfaellt. */
    public void hortWeg(final ServerLevel level, final BlockPos pos)
    {
        final Set<Long> s = horte.get(dim(level));
        if (s != null && s.remove(pos.asLong()))
        {
            setDirty();
        }
        einladungWeg(level, pos);
    }

    public Set<Long> horte(final ServerLevel level)
    {
        return Set.copyOf(horte.getOrDefault(dim(level), Set.of()));
    }

    // ---------------------------------------------------------------- Einladungen

    /** Wer zu diesem Hort eingeladen ist, sonst null. */
    public UUID eingeladen(final ServerLevel level, final BlockPos hort)
    {
        return einladungen.getOrDefault(dim(level), Map.of()).get(hort.asLong());
    }

    /** Hort, zu dem dieser Spieler in dieser Dimension eingeladen ist, sonst null. */
    public BlockPos einladungVon(final ServerLevel level, final UUID spieler)
    {
        return einladungen.getOrDefault(dim(level), Map.of()).entrySet().stream().filter(e -> e.getValue().equals(spieler))
                .map(e -> BlockPos.of(e.getKey())).findFirst().orElse(null);
    }

    public void lade(final ServerLevel level, final BlockPos hort, final UUID spieler)
    {
        einladungen.computeIfAbsent(dim(level), k -> new HashMap<>()).put(hort.asLong(), spieler);
        setDirty();
    }

    public void einladungWeg(final ServerLevel level, final BlockPos hort)
    {
        final Map<Long, UUID> m = einladungen.get(dim(level));
        if (m != null && m.remove(hort.asLong()) != null)
        {
            setDirty();
        }
        final Set<Long> z = zugesagt.get(dim(level));
        if (z != null && z.remove(hort.asLong()))
        {
            setDirty();
        }
    }

    /** Laedt an eine Stelle ein, an der noch kein Hort steht. */
    public void sageZu(final ServerLevel level, final BlockPos stelle, final UUID spieler)
    {
        lade(level, stelle, spieler);
        zugesagt.computeIfAbsent(dim(level), k -> new HashSet<>()).add(stelle.asLong());
    }

    /** Ob der Hort an dieser Stelle nur zugesagt ist und noch entstehen muss. */
    public boolean zugesagt(final ServerLevel level, final BlockPos stelle)
    {
        return zugesagt.getOrDefault(dim(level), Set.of()).contains(stelle.asLong());
    }

    // ---------------------------------------------------------------- Stueck und Koenig

    /** Ruht das Stueck fuer diesen Spieler (nach seinem Sieg), gemessen in aktiven Ticks? */
    public boolean stueckRuht(final UUID spieler, final long aktiveTicks)
    {
        return aktiveTicks < stueckRuheBis.getOrDefault(spieler, 0L);
    }

    /** Ruhe des Stuecks fuer einen Sieger bis {@code bis} (aktive Ticks), 0 hebt sie auf. Abgelaufene Eintraege fallen weg. */
    public void setzeStueckRuhe(final UUID spieler, final long bis, final long aktiveTicks)
    {
        stueckRuheBis.values().removeIf(b -> b <= aktiveTicks);
        if (bis > aktiveTicks)
        {
            stueckRuheBis.put(spieler, bis);
        }
        else
        {
            stueckRuheBis.remove(spieler);
        }
        setDirty();
    }

    /** Anteil des Lebens, mit dem der Koenig das naechste Mal erscheint. */
    public float koenigRest()
    {
        return koenigRest;
    }

    public void setzeKoenigRest(final float anteil)
    {
        koenigRest = Math.max(0.05f, Math.min(1f, anteil));
        setDirty();
    }
}
