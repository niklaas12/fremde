package fantasyserver.fremde.drache;

import fantasyserver.fremde.inhalt.FremdeItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/** Alle Schuppentotems einer Dimension, und wem ihr Lager bis zu welchem Spieltag grollt. */
public class LagerDaten extends SavedData
{
    private static final String NAME = "fremde_lager";

    /** Totem -> Spieler -> erster Spieltag ohne Groll. */
    private final Map<Long, Map<UUID, Long>> lager = new HashMap<>();

    public static LagerDaten get(final ServerLevel level)
    {
        return level.getDataStorage().computeIfAbsent(new Factory<>(LagerDaten::new, LagerDaten::laden), NAME);
    }

    public static LagerDaten laden(final CompoundTag tag, final HolderLookup.Provider provider)
    {
        final LagerDaten d = new LagerDaten();
        for (final Tag t : tag.getList("lager", Tag.TAG_COMPOUND))
        {
            final CompoundTag l = (CompoundTag) t;
            final Map<UUID, Long> groll = new HashMap<>();
            for (final Tag g : l.getList("groll", Tag.TAG_COMPOUND))
            {
                groll.put(((CompoundTag) g).getUUID("wer"), ((CompoundTag) g).getLong("bis"));
            }
            d.lager.put(l.getLong("pos"), groll);
        }
        return d;
    }

    @Override
    public CompoundTag save(final CompoundTag tag, final HolderLookup.Provider provider)
    {
        final ListTag liste = new ListTag();
        lager.forEach((pos, groll) -> {
            final CompoundTag l = new CompoundTag();
            l.putLong("pos", pos);
            final ListTag g = new ListTag();
            groll.forEach((wer, bis) -> {
                final CompoundTag e = new CompoundTag();
                e.putUUID("wer", wer);
                e.putLong("bis", bis);
                g.add(e);
            });
            l.put("groll", g);
            liste.add(l);
        });
        tag.put("lager", liste);
        return tag;
    }

    public void totem(final BlockPos pos, final boolean steht)
    {
        if (steht)
        {
            lager.putIfAbsent(pos.asLong(), new HashMap<>());
        }
        else
        {
            lager.remove(pos.asLong());
        }
        setDirty();
    }

    /** Das naechste Totem im waagerechten Umkreis, oder null. Totems, die ohne Meldung verschwunden sind, werden dabei vergessen. */
    public BlockPos naechstes(final ServerLevel level, final BlockPos um, final double r)
    {
        BlockPos bestes = null;
        double weite = r * r;
        for (final Iterator<Long> it = lager.keySet().iterator(); it.hasNext(); )
        {
            final BlockPos p = BlockPos.of(it.next());
            final double dx = p.getX() - um.getX();
            final double dz = p.getZ() - um.getZ();
            if (dx * dx + dz * dz > weite)
            {
                continue;
            }
            if (level.isLoaded(p) && !level.getBlockState(p).is(FremdeItems.SCHUPPENTOTEM.get()))
            {
                it.remove();
                setDirty();
                continue;
            }
            bestes = p;
            weite = dx * dx + dz * dz;
        }
        return bestes;
    }

    public void grolle(final BlockPos totem, final UUID wer, final long bis)
    {
        final Map<UUID, Long> g = lager.get(totem.asLong());
        if (g != null)
        {
            g.merge(wer, bis, Math::max);
            setDirty();
        }
    }

    public boolean grollt(final BlockPos totem, final UUID wer, final long heute)
    {
        final Map<UUID, Long> g = lager.get(totem.asLong());
        final Long bis = g == null ? null : g.get(wer);
        if (bis != null && bis <= heute)
        {
            g.remove(wer);
            setDirty();
            return false;
        }
        return bis != null;
    }
}
