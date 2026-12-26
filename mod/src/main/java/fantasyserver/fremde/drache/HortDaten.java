package fantasyserver.fremde.drache;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Alle bewachten Drachenhorte einer Dimension: wer sie bewacht, wer daraus gestohlen hat, und welche Region ruht. */
public class HortDaten extends SavedData
{
    private static final String NAME = "fremde_horte";

    /** Ein bewachter Hort. Faellt der Drache, verschwindet der Eintrag. */
    public static final class Hort
    {
        private final long region;
        private final Drachenelement element;
        private final Drachenstufe stufe;
        private UUID drache;
        /** Dieb -> erster Spieltag, an dem der Drache ihn vergessen hat. */
        private final Map<UUID, Long> diebe = new HashMap<>();
        /** Plaetze der Siegelsteine eines Heiligtums, sonst leer. */
        private java.util.List<BlockPos> siegel = java.util.List.of();
        /** So viele Pruefungen in Folge war der Drache nicht zu finden (nicht gespeichert). */
        private int fehlt;

        private Hort(final long region, final UUID drache, final Drachenelement element, final Drachenstufe stufe)
        {
            this.region = region;
            this.element = element;
            this.stufe = stufe;
            this.drache = drache;
        }

        public long region()
        {
            return region;
        }

        public Drachenelement element()
        {
            return element;
        }

        public Drachenstufe stufe()
        {
            return stufe;
        }

        public java.util.List<BlockPos> siegel()
        {
            return siegel;
        }

        public UUID drache()
        {
            return drache;
        }

        public boolean dieb(final UUID wer, final long heute)
        {
            diebe.values().removeIf(bis -> bis <= heute);
            return diebe.containsKey(wer);
        }

        int fehlt(final boolean da)
        {
            fehlt = da ? 0 : fehlt + 1;
            return fehlt;
        }
    }

    private final Map<Long, Hort> horte = new HashMap<>();
    /** Region -> erster Spieltag, an dem dort wieder ein Hort entstehen darf. */
    private final Map<Long, Long> ruhe = new HashMap<>();

    public static HortDaten get(final ServerLevel level)
    {
        return level.getDataStorage().computeIfAbsent(new Factory<>(HortDaten::new, HortDaten::laden), NAME);
    }

    public static HortDaten laden(final CompoundTag tag, final HolderLookup.Provider provider)
    {
        final HortDaten d = new HortDaten();
        for (final Tag t : tag.getList("horte", Tag.TAG_COMPOUND))
        {
            final CompoundTag c = (CompoundTag) t;
            final Hort hort = new Hort(c.getLong("region"), c.getUUID("drache"), Drachenelement.von(c.getString("element")), Drachenstufe.von(c.getString("stufe")));
            for (final Tag g : c.getList("diebe", Tag.TAG_COMPOUND))
            {
                hort.diebe.put(((CompoundTag) g).getUUID("wer"), ((CompoundTag) g).getLong("bis"));
            }
            hort.siegel = java.util.Arrays.stream(c.getLongArray("siegel")).mapToObj(BlockPos::of).toList();
            d.horte.put(c.getLong("pos"), hort);
        }
        for (final Tag t : tag.getList("ruhe", Tag.TAG_COMPOUND))
        {
            d.ruhe.put(((CompoundTag) t).getLong("region"), ((CompoundTag) t).getLong("bis"));
        }
        return d;
    }

    @Override
    public CompoundTag save(final CompoundTag tag, final HolderLookup.Provider provider)
    {
        final ListTag liste = new ListTag();
        horte.forEach((pos, hort) -> {
            final CompoundTag c = new CompoundTag();
            c.putLong("pos", pos);
            c.putLong("region", hort.region);
            c.putUUID("drache", hort.drache);
            c.putString("element", hort.element.getSerializedName());
            c.putString("stufe", hort.stufe.getSerializedName());
            final ListTag diebe = new ListTag();
            hort.diebe.forEach((wer, bis) -> {
                final CompoundTag e = new CompoundTag();
                e.putUUID("wer", wer);
                e.putLong("bis", bis);
                diebe.add(e);
            });
            c.put("diebe", diebe);
            c.putLongArray("siegel", hort.siegel.stream().mapToLong(BlockPos::asLong).toArray());
            liste.add(c);
        });
        tag.put("horte", liste);
        final ListTag r = new ListTag();
        ruhe.forEach((region, bis) -> {
            final CompoundTag e = new CompoundTag();
            e.putLong("region", region);
            e.putLong("bis", bis);
            r.add(e);
        });
        tag.put("ruhe", r);
        return tag;
    }

    public void neu(final BlockPos pos, final long region, final UUID drache, final Drachenelement element, final Drachenstufe stufe)
    {
        horte.put(pos.asLong(), new Hort(region, drache, element, stufe));
        setDirty();
    }

    public void setzeSiegel(final BlockPos pos, final java.util.List<BlockPos> siegel)
    {
        hort(pos).siegel = java.util.List.copyOf(siegel);
        setDirty();
    }

    /** Der Hort, zu dem dieser Siegelstein gehoert, oder null. */
    public BlockPos hortMitSiegel(final BlockPos stein)
    {
        return horte.entrySet().stream().filter(e -> e.getValue().siegel.contains(stein)).map(e -> BlockPos.of(e.getKey())).findFirst().orElse(null);
    }

    /** Der bewachte Hort an dieser Stelle, oder null. */
    public Hort hort(final BlockPos pos)
    {
        return horte.get(pos.asLong());
    }

    public Map<Long, Hort> alle()
    {
        return Map.copyOf(horte);
    }

    public void entferne(final BlockPos pos)
    {
        if (horte.remove(pos.asLong()) != null)
        {
            setDirty();
        }
    }

    public void neuerDrache(final BlockPos pos, final UUID drache)
    {
        final Hort hort = hort(pos);
        if (hort != null)
        {
            hort.drache = drache;
            hort.fehlt = 0;
            setDirty();
        }
    }

    public void merkeDieb(final BlockPos pos, final UUID wer, final long bis)
    {
        final Hort hort = hort(pos);
        if (hort != null)
        {
            hort.diebe.merge(wer, bis, Math::max);
            setDirty();
        }
    }

    /** Der naechste bewachte Hort im waagerechten Umkreis, oder null. */
    public BlockPos naechster(final BlockPos um, final double r)
    {
        BlockPos bester = null;
        double weite = r * r;
        for (final long l : horte.keySet())
        {
            final BlockPos p = BlockPos.of(l);
            final double d = p.atY(0).distSqr(um.atY(0));
            if (d <= weite)
            {
                bester = p;
                weite = d;
            }
        }
        return bester;
    }

    /** Ob im waagerechten Umkreis schon ein Drache dieser Stufe wohnt. */
    public boolean wohnt(final Drachenstufe stufe, final BlockPos um, final double r)
    {
        return horte.entrySet().stream().anyMatch(e -> e.getValue().stufe == stufe && BlockPos.of(e.getKey()).atY(0).distSqr(um.atY(0)) <= r * r);
    }

    public long ruhtBis(final long region)
    {
        return ruhe.getOrDefault(region, 0L);
    }

    public void setzeRuhe(final long region, final long bis)
    {
        ruhe.put(region, bis);
        setDirty();
    }
}
