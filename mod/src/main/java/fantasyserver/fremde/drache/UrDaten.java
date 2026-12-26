package fantasyserver.fremde.drache;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;

/** Je Element hoechstens ein gerufener Erstgeborener ({@link Urkampf}), mit dem Altar, an dem er kaempft. */
public class UrDaten extends SavedData
{
    private static final String NAME = "fremde_erstgeborene";

    public record Eintrag(UUID drache, BlockPos altar)
    {
    }

    private final Map<Drachenelement, Eintrag> gerufen = new EnumMap<>(Drachenelement.class);

    public static UrDaten get(final ServerLevel level)
    {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(new Factory<>(UrDaten::new, UrDaten::laden), NAME);
    }

    public static UrDaten laden(final CompoundTag tag, final HolderLookup.Provider provider)
    {
        final UrDaten d = new UrDaten();
        for (final Tag t : tag.getList("gerufen", Tag.TAG_COMPOUND))
        {
            final CompoundTag c = (CompoundTag) t;
            d.gerufen.put(Drachenelement.von(c.getString("element")), new Eintrag(c.getUUID("drache"), BlockPos.of(c.getLong("altar"))));
        }
        return d;
    }

    @Override
    public CompoundTag save(final CompoundTag tag, final HolderLookup.Provider provider)
    {
        final ListTag liste = new ListTag();
        gerufen.forEach((element, e) -> {
            final CompoundTag c = new CompoundTag();
            c.putString("element", element.getSerializedName());
            c.putUUID("drache", e.drache);
            c.putLong("altar", e.altar.asLong());
            liste.add(c);
        });
        tag.put("gerufen", liste);
        return tag;
    }

    public void setze(final Drachenelement element, final UUID drache, final BlockPos altar)
    {
        gerufen.put(element, new Eintrag(drache, altar.immutable()));
        setDirty();
    }

    /** Vergisst ihn, wenn noch er eingetragen ist und nicht schon ein anderer. */
    public void loese(final Drachenelement element, final UUID drache)
    {
        if (istEr(element, drache))
        {
            gerufen.remove(element);
            setDirty();
        }
    }

    public boolean istEr(final Drachenelement element, final UUID drache)
    {
        final Eintrag e = gerufen.get(element);
        return e != null && e.drache.equals(drache);
    }

    /** Kaempft gerade einer dieses Elements? Einer in ungeladenem Gelaende zaehlt nicht: Er verschwindet, sobald er wieder da ist. */
    public boolean lebt(final ServerLevel level, final Drachenelement element)
    {
        final Eintrag e = gerufen.get(element);
        final Entity drache = e == null ? null : level.getEntity(e.drache);
        return drache != null && drache.isAlive();
    }
}
