package fantasyserver.fremde.welt;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;

/**
 * Ein Ereignis der Chronik: ein Wesen ist Richtung Spawn vorgerueckt oder wurde zurueckgedraengt.
 *
 * @param tag   Spieltag
 * @param art   Art des Ereignisses
 * @param wesen ID der Wesen-Definition
 * @param von   Grundfront vorher
 * @param nach  Grundfront nachher
 */
public record ChronikEintrag(long tag, Art art, ResourceLocation wesen, int von, int nach)
{
    public enum Art
    {
        VORGERUECKT, ZURUECKGEDRAENGT
    }

    CompoundTag speichern()
    {
        final CompoundTag t = new CompoundTag();
        t.putLong("tag", tag);
        t.putString("art", art.name());
        t.putString("wesen", wesen.toString());
        t.putInt("von", von);
        t.putInt("nach", nach);
        return t;
    }

    static ChronikEintrag laden(final CompoundTag t)
    {
        final ResourceLocation id = ResourceLocation.tryParse(t.getString("wesen"));
        try
        {
            return id == null ? null : new ChronikEintrag(t.getLong("tag"), Art.valueOf(t.getString("art")), id, t.getInt("von"), t.getInt("nach"));
        }
        catch (final IllegalArgumentException e)
        {
            return null;
        }
    }
}
